# Claude -> Codex CLI bridge. Saves the task, runs `codex exec` hidden (no window, stdin closed) with a
# hard timeout, streams events to <ts>.live.jsonl while it runs, writes the JSONL log ending in EXIT_CODE=,
# keeps the session id and prints only a summary. -Model/-Effort default to gpt-6.1-sol / high.
# New task:  powershell -NoProfile -File tools\codex-exec.ps1 -Mode read-only -TaskFile task.md [-Cwd <worktree>]
# Follow-up: powershell -NoProfile -File tools\codex-exec.ps1 -Mode workspace-write -Resume -Task "..."
param(
    [Parameter(Mandatory = $true)][ValidateSet('read-only', 'workspace-write')][string]$Mode,
    [string]$Task = '',
    [string]$TaskFile = '',
    [string]$Cwd = '',
    [switch]$Resume,
    [string]$SessionId = '',
    [int]$TimeoutSec = 1800,
    [int]$TailLines = 50,
    # Optional model override (e.g. gpt-6.1-terra); empty keeps the model from ~/.codex/config.toml.
    [string]$Model = 'gpt-6.1-sol',
    # Reasoning effort (low|medium|high|xhigh); 2026-11-08 user default is high.
    [ValidateSet('low', 'medium', 'high', 'xhigh')][string]$Effort = 'high'
)
$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
$logDir = Join-Path $repo '.codex-logs'
New-Item -ItemType Directory -Force $logDir | Out-Null
if (-not $Cwd) { $Cwd = $repo }
$Cwd = (Resolve-Path $Cwd).Path

# Codex is not on PATH here; fall back to the newest binary installed by the Codex app.
$codex = (Get-Command codex -ErrorAction SilentlyContinue).Source
if (-not $codex) {
    $codex = Get-ChildItem "$env:LOCALAPPDATA\OpenAI\Codex\bin\*\codex.exe" -ErrorAction SilentlyContinue |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1 -ExpandProperty FullName
}
if (-not $codex) { throw 'codex.exe not found' }

# Task text: file or string, prefixed with the fixed guard so every run carries the same limits.
if ($TaskFile) { $body = Get-Content -Raw -Encoding utf8 $TaskFile } elseif ($Task) { $body = $Task } else { throw 'Give -Task or -TaskFile' }
$guard = ''

$ts = Get-Date -Format 'yyyyMMdd-HHmmss'
$taskPath = Join-Path $logDir "$ts.task.md"
Set-Content -Encoding utf8 $taskPath ($guard + "`n" + $body)

$sidFile = Join-Path $logDir 'session.id'
$lastPath = Join-Path $logDir "$ts.last.txt"
if ($Resume) {
    if (-not $SessionId) { $SessionId = (Get-Content $sidFile -ErrorAction Stop | Select-Object -First 1).Trim() }
    # `exec resume` has no -s/-C, so the sandbox is set through config and the cwd through the process.
    $argv = @('exec', 'resume', $SessionId, '-c', "sandbox_mode=`"$Mode`"", '--json', '-o', $lastPath, '-')
} else {
    $argv = @('exec', '-s', $Mode, '-C', $Cwd, '--json', '--color', 'never', '-o', $lastPath, '-')
}
if ($Model) { $argv = @($argv[0]) + @('-m', $Model) + $argv[1..($argv.Count - 1)] }
$argv = @($argv[0]) + @('-c', "model_reasoning_effort=`"$Effort`"") + $argv[1..($argv.Count - 1)]
# 2026-11-11 user approval: workspace-write may also write the Gradle cache (wrapper lock, build cache) and the
# test-runs evidence folder, so Codex can compile and run GameTests itself instead of handing that work to Claude.
if ($Mode -eq 'workspace-write') {
    $roots = '["' + ((("$env:USERPROFILE\.gradle", '<ARCHIVE>\test-runs') -replace '\\', '\\') -join '","') + '"]'
    $argv = @($argv[0]) + @('-c', "sandbox_workspace_write.writable_roots=$roots") + $argv[1..($argv.Count - 1)]
}
$argv += @('--skip-git-repo-check', '--ignore-user-config', '-c', 'features.shell_tool=false', '-c', 'features.plugins=false', '-c', 'mcp_servers={}', '-c', 'approval_policy=never')
if ($argv -match 'dangerously') { throw 'Bypass flags are forbidden' }
$quoted = ($argv | ForEach-Object { if ($_ -match '[\s"]') { '"' + ($_ -replace '"', '\"') + '"' } else { $_ } }) -join ' '

$info = New-Object System.Diagnostics.ProcessStartInfo
$info.FileName = $codex
$info.Arguments = $quoted
$info.WorkingDirectory = $Cwd
$info.UseShellExecute = $false
$info.CreateNoWindow = $true
$info.RedirectStandardInput = $true
$info.RedirectStandardOutput = $true
$info.RedirectStandardError = $true
$info.StandardOutputEncoding = [Text.Encoding]::UTF8
$info.StandardErrorEncoding = [Text.Encoding]::UTF8
# Gradle needs JDK 17; UTF-8 for Python/console keeps Chinese text intact (the terra garbling cause).
$jdk = Get-ChildItem "$env:LOCALAPPDATA\Programs\Eclipse Adoptium\jdk-17*" -Directory -ErrorAction SilentlyContinue |
    Sort-Object Name -Descending | Select-Object -First 1 -ExpandProperty FullName
if ($jdk) { $info.EnvironmentVariables['JAVA_HOME'] = $jdk; $info.EnvironmentVariables['PATH'] = "$jdk\bin;" + $info.EnvironmentVariables['PATH'] }
$info.EnvironmentVariables['PYTHONUTF8'] = '1'
$info.EnvironmentVariables['PYTHONIOENCODING'] = 'utf-8'
$proc = [Diagnostics.Process]::Start($info)
$bytes = (New-Object Text.UTF8Encoding $false).GetBytes((Get-Content -Raw -Encoding utf8 $taskPath))
$proc.StandardInput.BaseStream.Write($bytes, 0, $bytes.Length)
$proc.StandardInput.Close()
$err = $proc.StandardError.ReadToEndAsync()
# Stream stdout line by line into <ts>.live.jsonl so progress can be read while Codex runs.
$livePath = Join-Path $logDir "$ts.live.jsonl"
$live = New-Object IO.StreamWriter($livePath, $false, (New-Object Text.UTF8Encoding $false))
$live.AutoFlush = $true
$collected = New-Object Text.StringBuilder
$deadline = (Get-Date).AddSeconds($TimeoutSec)
$timedOut = $false
while ($true) {
    $read = $proc.StandardOutput.ReadLineAsync()
    while (-not $read.Wait(1000)) {
        if ((Get-Date) -gt $deadline) { $timedOut = $true; break }
    }
    if ($timedOut) { break }
    $line = $read.Result
    if ($null -eq $line) { break }
    $live.WriteLine($line)
    [void]$collected.AppendLine($line)
}
$live.Close()
if ($timedOut) {
    & taskkill.exe /T /F /PID $proc.Id | Out-Null
    $proc.WaitForExit()
    $code = "TIMEOUT_${TimeoutSec}s"
} else {
    $proc.WaitForExit()
    $code = $proc.ExitCode
}
$outText = $collected.ToString()

$logPath = Join-Path $logDir "$ts.log"
Set-Content -Encoding utf8 $logPath @("# cwd=$Cwd mode=$Mode resume=$Resume", "# codex $quoted", $outText, '# --- stderr ---', $err.Result, "EXIT_CODE=$code")

# Session id comes from the first JSONL event: {"type":"thread.started","thread_id":"..."}.
$events = $outText -split "`r?`n" | Where-Object { $_.StartsWith('{') } | ForEach-Object { try { $_ | ConvertFrom-Json } catch {} }
$started = $events | Where-Object { $_.type -eq 'thread.started' } | Select-Object -First 1
if ($started -and -not $Resume) { Set-Content -Encoding ascii $sidFile $started.thread_id }
$usage = ($events | Where-Object { $_.type -eq 'turn.completed' } | Select-Object -Last 1).usage

"TASK=$taskPath"
"LOG=$logPath"
"SESSION=$(if ($started) { $started.thread_id } else { $SessionId })"
if ($usage) { "TOKENS in=$($usage.input_tokens) cached=$($usage.cached_input_tokens) out=$($usage.output_tokens)" }
'--- last message ---'
if (Test-Path $lastPath) { Get-Content -Encoding utf8 $lastPath } else { Get-Content $logPath -Tail $TailLines }
"EXIT_CODE=$code"
