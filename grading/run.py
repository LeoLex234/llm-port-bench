"""Run benchmark tasks in fresh copies, archive the run, and append a CSV summary."""

import argparse
import csv
from contextlib import contextmanager
from dataclasses import dataclass
from datetime import date
import json
import os
from pathlib import Path, PureWindowsPath
import re
import shutil
import subprocess
import sys
import time
from urllib.error import HTTPError
from urllib.request import build_opener, ProxyHandler, Request
from urllib.parse import urlparse
from uuid import uuid4

from grade import TASKS, links_out


ROOT = Path(__file__).resolve().parent
ARCHIVE_ROOT = Path(r'<ARCHIVE>\model-bench')
PROJECT = Path(r'<WORKSPACE>\galacticraft-legacy-port')
HIDDEN_TASKS = {t: ROOT.parent / 'bench-dev' / t / f'grade_{t}.py' for t in 'LMNO'}
MAX_OUTPUT = 12_000
MAX_TURNS = 80
DEFAULT_MODELS = {'llamacpp': 'inkling-2-mini', 'codex': 'gpt-6.2-sol', 'gemini': None, 'claude': 'claude-sonnet-5-5', 'grok': 'grok-4.7', 'pi': 'qwen4-35b-a3b', 'codexlocal': 'qwen4-35b-a3b'}
LEGACY_CSV_FIELDS = ('模型', '題目', '正確度', '陷阱', '回合', 'tokens', '秒數', '額度')
CSV_FIELDS = (*LEGACY_CSV_FIELDS, '封存路徑')
TOKEN_FIELDS = ('input_tokens', 'cached_input_tokens', 'output_tokens', 'reasoning_tokens')
BASE_PROMPT = (
    'Read TASK.md first and complete the exercise. Use only the supplied file operations, with relative paths. '
    'Do not execute commands, run tests, use network/app tools, or inspect any external workspace. '
    'Use at most 12000 output tokens per turn. Do not put tool instructions into ANSWER.md.'
)
# Optional extra instruction (user 11/27: tell Inkling to stop deliberating and start editing).
BASE_PROMPT += (' ' + os.environ['BENCH_EXTRA_PROMPT']) if os.environ.get('BENCH_EXTRA_PROMPT') else ''
SENSITIVE = re.compile(r'(^|[._-])(?:env|secrets?|credentials?|tokens?|keys?)(?:$|[._-])|\.(?:pem|pfx|p12|key|crt|cer)$', re.I)


class Files:
    def __init__(self, root):
        self.root = root.resolve()

    def path(self, name):
        path = PureWindowsPath(name)
        if path.drive or path.root or path.is_reserved() or any(part == '..' or ':' in part or part.startswith('.')
                                         or part.rstrip(' .') != part or SENSITIVE.search(part)
                                         for part in path.parts):
            raise ValueError('use a non-sensitive relative path inside the task')
        result = self.root
        for part in path.parts:
            result = result / part
            if links_out(result):
                raise ValueError('links are not supported')
        if not result.resolve().is_relative_to(self.root):
            raise ValueError('path lies outside the task')
        return result

    def list_dir(self, path='.'):
        result = []
        for child in sorted(self.path(path).iterdir()):
            try:
                self.path(child.relative_to(self.root).as_posix())
            except ValueError:
                continue
            result.append(child.name + ('/' if child.is_dir() else ''))
        return '\n'.join(result)

    def read_file(self, path, offset=0, limit=400):
        if type(offset) is not int or type(limit) is not int or offset < 0 or not 1 <= limit <= 400:
            raise ValueError('offset must be a nonnegative integer and limit must be 1–400 lines')
        with self.path(path).open(encoding='utf-8-sig') as handle:
            content = []
            size = 0
            for number, line in enumerate(handle, 1):
                if number <= offset:
                    continue
                if number > offset + limit or (content and size + len(line) > 16000):
                    content.append(f'[more lines available, next offset={number - 1}]')
                    break
                content.append(f'{number}: {line.rstrip(chr(10))}')
                size += len(line)
            else:
                content.append('[end of file]')
        return '\n'.join(content)

    def write_file(self, path, content=None, source=None):
        if (content is None) == (source is None):
            raise ValueError('supply exactly one of content or source')
        destination = self.path(path)
        if source is not None:
            data = self.path(source).read_bytes()
        else:
            data = content.encode('utf-8')
        destination.parent.mkdir(parents=True, exist_ok=True)
        destination.write_bytes(data)
        return f'wrote {len(data)} bytes to {path}'

    def edit_file(self, path, old, new):
        if not old:
            raise ValueError('old text cannot be empty')
        destination = self.path(path)
        original = destination.read_text(encoding='utf-8')
        if original.count(old) != 1:
            raise ValueError(f'old text matched {original.count(old)} times; exactly one match is required')
        destination.write_bytes(original.replace(old, new, 1).encode('utf-8'))
        return f'edited {path}'

    def call(self, name, arguments):
        try:
            if name not in FILE_TOOLS or not isinstance(arguments, dict):
                raise ValueError('unsupported file operation')
            return getattr(self, name)(**arguments)
        except (OSError, ValueError, TypeError, AttributeError) as exc:
            return f'error: {exc}'


FILE_TOOLS = {
    'list_dir': ('List files or directories. The default path is the task root.', {'path': 'string'}, []),
    'read_file': ('Read text by line range. offset is zero-based, limit defaults to 400 and can be 1–400.',
                  {'path': 'string', 'offset': 'integer', 'limit': 'integer'}, ['path']),
    'write_file': ('Write UTF-8 content, or copy bytes from an existing file named by source.',
                   {'path': 'string', 'content': 'string', 'source': 'string'}, ['path']),
    'edit_file': ('Replace exactly one occurrence of old text with new text. Omit the displayed line numbers.',
                  {'path': 'string', 'old': 'string', 'new': 'string'}, ['path', 'old', 'new']),
}
LLAMA_TOOLS = [{'type': 'function', 'function': {'name': name, 'description': summary, 'parameters': {
                'type': 'object', 'properties': {key: {'type': kind} for key, kind in arguments.items()},
                'required': required, 'additionalProperties': False}}}
              for name, (summary, arguments, required) in FILE_TOOLS.items()]


@dataclass
class Metrics:
    turns: int = 0
    tool_calls: int = 0
    input_tokens: int | None = None
    cached_input_tokens: int | None = None
    output_tokens: int | None = None
    reasoning_tokens: int | None = None
    status: str = 'turn_limit'
    log_path: Path | None = None

    def usage(self, input_tokens=None, output_tokens=None, reasoning_tokens=None, cached_input_tokens=None):
        for key, count in (('input_tokens', input_tokens), ('cached_input_tokens', cached_input_tokens),
                           ('output_tokens', output_tokens), ('reasoning_tokens', reasoning_tokens)):
            if isinstance(count, int):
                setattr(self, key, (getattr(self, key) or 0) + count)

    def record(self, **event):
        if self.log_path is not None:
            with self.log_path.open('a', encoding='utf-8') as handle:
                handle.write(json.dumps({'turn': self.turns, **event}, ensure_ascii=False) + '\n')


def recent(groups, budget):
    result = []
    for group in reversed(groups):
        size = len(json.dumps(group, ensure_ascii=False))
        if result and size > budget:
            break
        result.insert(0, group)
        budget -= size
    return result


def llama(args, files, metrics):
    url = urlparse(args.llama_url)
    if url.scheme != 'http' or url.hostname not in ('127.0.0.1', 'localhost', '::1') or url.username or url.password:
        raise ValueError('--llama-url must be a loopback HTTP endpoint')
    opener = build_opener(ProxyHandler({}))
    history = []
    invalid_tool_retries = 0
    start = [{'role': 'system', 'content': BASE_PROMPT}, {'role': 'user', 'content': 'Read TASK.md and begin.'}]
    for _ in range(args.max_turns):
        payload = {'model': args.model, 'messages': start + [msg for group in recent(history, int(os.environ.get('BENCH_HISTORY_CHARS', '120000'))) for msg in group],
                   'tools': LLAMA_TOOLS, 'max_tokens': MAX_OUTPUT,
                   'chat_template_kwargs': {'reasoning_effort': args.effort}}
        request = Request(args.llama_url, json.dumps(payload).encode('utf-8'), {'Content-Type': 'application/json'})
        metrics.turns += 1
        try:
            with opener.open(request, timeout=args.timeout) as response:
                reply = json.load(response)
        except HTTPError as exc:
            # llama-server aborts with HTTP 500 when the model names a tool that does not exist (grammar error).
            # Tell the model which tools exist and let it retry instead of ending the task (user 11/27).
            body = exc.read().decode('utf-8', 'replace') if exc.code == 500 else ''
            if 'grammar' not in body or invalid_tool_retries >= 3:
                raise
            invalid_tool_retries += 1
            metrics.record(event='invalid_tool_retry', error=body[:300])
            history.append([{'role': 'user', 'content': 'Error: your last tool call named a tool that does not exist. '
                             'The only tools are list_dir, read_file, write_file and edit_file. Use one of them.'}])
            continue
        usage = reply.get('usage') or {}
        prompt_details = usage.get('prompt_tokens_details') or {}
        metrics.usage(usage.get('prompt_tokens'), usage.get('completion_tokens'),
                      (usage.get('completion_tokens_details') or {}).get('reasoning_tokens'),
                      prompt_details.get('cached_tokens', usage.get('cache_read_input_tokens')))
        choice = reply['choices'][0]
        message = choice['message']
        calls = message.get('tool_calls') or []
        assistant = {'role': 'assistant', 'content': message.get('content') or ''}
        exchange = [assistant]
        if calls:
            assistant['tool_calls'] = calls
        for call in calls:
            metrics.tool_calls += 1
            try:
                result = files.call(call['function']['name'], json.loads(call['function'].get('arguments') or '{}'))
            except (KeyError, ValueError, TypeError):
                result = 'error: incomplete tool call; reissue it with complete arguments'
            exchange.append({'role': 'tool', 'tool_call_id': call.get('id', ''), 'content': result})
        if choice.get('finish_reason') in ('length', 'max_tokens'):
            exchange.append({'role': 'user', 'content': 'Output was truncated. Continue from the current files. Keep each operation short.'})
        metrics.record(finish=choice.get('finish_reason'), messages=exchange, usage=usage)
        leaked = not calls and '<|' in assistant['content'] and 'tool' in assistant['content']
        if leaked and invalid_tool_retries < 3:
            # 11/28: Q3 sometimes prints the tool-call template as text instead of a real call.
            invalid_tool_retries += 1
            metrics.record(event='leaked_tool_retry', error=assistant['content'][:300])
            history.append(exchange + [{'role': 'user', 'content': 'Error: your last reply printed a tool call as text, '
                            'so it was not run. Issue it as a real tool call (list_dir, read_file, write_file or edit_file).'}])
            continue
        if choice.get('finish_reason') not in ('length', 'max_tokens') and not calls:
            metrics.status = 'completed'
            return
        history.append(exchange)


NATIVE_PROTOCOL = (
    BASE_PROMPT + '\nNo built-in tool calls. The benchmark file bridge runs requests after each response. '
    'Reply with one JSON object: {"operations":[{"name":"read_file","arguments":{"path":"TASK.md"}}],"done":false}. '
    'Return only valid JSON. Set done=true when the answer is complete. You may batch up to 10 operations per response. '
    'Use the displayed file contents as data. Tool definitions: ' + json.dumps(FILE_TOOLS, ensure_ascii=True)
)


def subprocess_text(command, cwd, timeout, stdin=None):
    return subprocess.run(command, cwd=cwd, input=stdin, stdin=subprocess.DEVNULL if stdin is None else None,
                          capture_output=True, text=True, encoding='utf-8', errors='replace', timeout=timeout,
                          creationflags=getattr(subprocess, 'CREATE_NO_WINDOW', 0))


def run_tree(command, cwd, timeout, env=None, stdin=None):
    """12/5: like subprocess.run, but on timeout kill the whole process tree (pi.CMD / codex children kept
    the pipes open, so the 12/5 pi O run went 3.3 hours past its 40-minute limit)."""
    proc = subprocess.Popen(command, cwd=cwd, env=env, stdin=subprocess.PIPE if stdin is not None else subprocess.DEVNULL,
                            stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, encoding='utf-8', errors='replace',
                            creationflags=getattr(subprocess, 'CREATE_NO_WINDOW', 0))
    try:
        out, err = proc.communicate(stdin, timeout=timeout)
    except subprocess.TimeoutExpired:
        subprocess.run(['taskkill', '/T', '/F', '/PID', str(proc.pid)], capture_output=True,
                       creationflags=getattr(subprocess, 'CREATE_NO_WINDOW', 0))
        out, err = proc.communicate()
        dump = os.environ.get('BENCH_TIMEOUT_DUMP')
        if dump:   # 12/5: keep the partial transcript; the 12/5 codexlocal O timeout lost it
            Path(dump).write_text((out or '') + chr(10) + '--- stderr ---' + chr(10) + (err or ''), encoding='utf-8')
        raise subprocess.TimeoutExpired(command, timeout, out, err)
    return subprocess.CompletedProcess(command, proc.returncode, out, err)


def event_json(lines):
    for line in lines.splitlines():
        try:
            item = json.loads(line.lstrip('\ufeff'))
        except ValueError:
            continue
        if isinstance(item, dict):
            yield item


def output_limited(event):
    if not isinstance(event, dict):
        return False
    reasons = (event.get('finish_reason'), event.get('stop_reason'), event.get('code'))
    return any(str(reason).lower() in {'length', 'max_tokens', 'max_output_tokens', 'output_token_limit'}
               for reason in reasons)


def adapt_codex_wrapper(original, target):
    """Use the project wrapper's process, timeout and JSONL handling in a read-only host."""
    script = original.read_text(encoding='utf-8-sig')
    start = re.search(r'(?m)^\$guard = @"\s*$', script)
    end = re.search(r'(?m)^"@\s*$', script[start.end():]) if start else None
    if not start or not end or "if ($argv -match 'dangerously')" not in script:
        raise ValueError('codex-exec.ps1 changed; review the benchmark adapter')
    script = script[:start.start()] + "$guard = ''\n" + script[start.end() + end.end():]
    location = script.index("if ($argv -match 'dangerously')")
    script = script[:location] + '''$argv += @('--skip-git-repo-check', '--ignore-user-config', '-c', 'features.shell_tool=false', '-c', 'features.plugins=false', '-c', 'mcp_servers={}', '-c', 'approval_policy=never')
''' + script[location:]
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(script, encoding='utf-8-sig')


def codex_turn(args, host, prompt, metrics):
    job = host / f'turn-{metrics.turns:02}'
    job.mkdir()
    script = job / 'tools' / 'codex-exec.ps1'
    adapt_codex_wrapper(args.codex_wrapper, script)
    task_file = job / 'prompt.txt'
    task_file.write_text(prompt, encoding='utf-8')
    # Give the model a separate, empty, read-only cwd. The parent owns the answer tree.
    power_shell = shutil.which('pwsh') or 'powershell.exe'
    proc = subprocess_text([power_shell, '-NoProfile', '-NonInteractive', '-ExecutionPolicy', 'Bypass', '-File', str(script),
        '-Mode', 'read-only', '-TaskFile', str(task_file), '-Cwd', str(host / 'empty'),
        '-Model', args.model, '-Effort', args.effort, '-TimeoutSec', str(args.timeout)], host, args.timeout + 30)
    records = list((job / '.codex-logs').glob('*.live.jsonl'))
    if len(records) != 1:
        raise RuntimeError('Codex wrapper failed; see the turn logs')
    result, generated = '', None
    cutoff = False
    for event in event_json(records[0].read_text(encoding='utf-8-sig')):
        item = event.get('item') or {}
        if item.get('type') in {'command_execution', 'mcp_tool_call', 'file_change'}:
            raise RuntimeError('Codex attempted a built-in tool outside the benchmark bridge')
        if event.get('type') == 'item.completed' and item.get('type') == 'agent_message':
            result = item.get('text', result)
        if event.get('type') == 'turn.completed':
            usage = event.get('usage') or {}
            generated = usage.get('output_tokens')
            metrics.usage(usage.get('input_tokens'), generated, usage.get('reasoning_tokens'),
                          usage.get('cached_input_tokens'))
        cutoff |= output_limited(event) or output_limited(event.get('error') or {})
    if not cutoff and (proc.returncode or 'EXIT_CODE=0' not in proc.stdout.splitlines()):
        raise RuntimeError('Codex wrapper failed; see the turn logs')
    return result, cutoff or (generated or 0) > MAX_OUTPUT


def gemini_turn(args, host, prompt, metrics):
    # Noninteractive accept-edits never receives a permission confirmation from the harness.
    # Start a fresh project instead of continuing another CLI conversation.
    permissions = json.dumps({'permissions': {'allow': [], 'deny': ['run_command', 'run_shell_command']}})
    command = [str(args.gemini_cli), '--mode', 'accept-edits', '--sandbox', '--new-project',
               '--settings', permissions, '--disable-slash-commands', '--effort', args.effort, '--print=',
               '--input-format', 'stream-json', '--output-format', 'stream-json', '--print-timeout', f'{args.timeout}s']
    if args.model:
        command.extend(['--model', args.model])
    # agy 1.5.x stream-json input: {"event":"user","message":{role,content}}; output events carry "event".
    message = {'event': 'user', 'message': {'role': 'user', 'content': [{'type': 'text', 'text': prompt}]}}
    proc = subprocess_text(command, host / 'empty', args.timeout + 30, json.dumps(message) + '\n')
    events = list(event_json(proc.stdout))
    if not events:
        raise RuntimeError('agy print failed or returned no JSON events')
    output, result = [], {}
    for event in events:
        step = event.get('step_update') or {}
        kind = str(step.get('step_type', ''))
        if kind == 'error_message':
            continue
        if step and kind not in ('user_input', 'agent_response', 'planner_response', 'thinking', ''):
            raise RuntimeError(f'Gemini attempted a built-in tool outside the benchmark bridge: {kind}')
        if kind == 'agent_response' and step.get('text_delta'):
            output.append(step['text_delta'])
        if event.get('event') == 'result':
            result = event.get('result') or {}
    usage = result.get('usage') or {}
    generated = usage.get('output_tokens')
    metrics.usage(usage.get('input_tokens'), generated, usage.get('thinking_tokens'), usage.get('cache_read_tokens'))
    answer = result.get('response') or ''.join(output)
    cutoff = (generated or 0) > MAX_OUTPUT or result.get('finished_reason') in ('max_tokens', 'length')
    if not cutoff and (proc.returncode or result.get('status') != 'SUCCESS'):
        raise RuntimeError('agy reported an unsuccessful turn: ' + json.dumps({k: result.get(k) for k in ('status', 'error', 'finished_reason', 'response')}, ensure_ascii=False)[:600])
    return answer, cutoff


# Codex reads files through its shell, so the shell ban applies to Gemini (agy accept-edits) only.
NATIVE_PROMPT = ('閱讀目前資料夾裡的 TASK.md 並完成題目。只能讀取與修改目前資料夾內的檔案；'
                 '不要執行 gradle、不要編譯或跑測試；完成後在目前資料夾寫好 ANSWER.md。')
GEMINI_PROMPT = ('閱讀目前資料夾裡的 TASK.md 並完成題目。只能讀取與修改目前資料夾內的檔案；'
                 '不要執行 gradle、不要編譯或跑測試；不能使用 Bash 或任何終端指令（會被拒絕），'
                 '請只用內建的讀檔、列目錄、搜尋、編輯檔案工具；完成後在目前資料夾寫好 ANSWER.md。')


CLAUDE_PROMPT = ('閱讀目前資料夾裡的 TASK.md 並完成題目。只能讀取與修改目前資料夾內的檔案；'
                 '不要執行 gradle、不要編譯或跑測試；只能用讀檔、搜尋、編輯檔案工具；完成後在目前資料夾寫好 ANSWER.md。')


# 12/4: optional extra instruction (e.g. a dispatch-rule hint) for the native CLI backends too.
if os.environ.get('BENCH_EXTRA_PROMPT'):
    NATIVE_PROMPT += os.environ['BENCH_EXTRA_PROMPT']
    GEMINI_PROMPT += os.environ['BENCH_EXTRA_PROMPT']
    CLAUDE_PROMPT += os.environ['BENCH_EXTRA_PROMPT']


def native(args, files, metrics, host):
    """Normal one-shot invocation, the same way Claude dispatches Codex / Gemini day to day."""
    work = files.root
    metrics.turns = 1
    if args.backend == 'codex':
        task_file = host / 'prompt.md'
        task_file.write_text(NATIVE_PROMPT, encoding='utf-8')
        proc = subprocess_text(['powershell.exe', '-NoProfile', '-NonInteractive', '-ExecutionPolicy', 'Bypass',
            '-File', str(args.codex_wrapper), '-Mode', 'workspace-write', '-Model', args.model, '-Effort', args.effort,
            '-TimeoutSec', str(args.timeout), '-TaskFile', str(task_file), '-Cwd', str(work)], host, args.timeout + 60)
        (host / 'wrapper-stdout.txt').write_text(proc.stdout, encoding='utf-8')
        log = next((line[4:].strip() for line in proc.stdout.splitlines() if line.startswith('LOG=')), None)
        if not log or not Path(log).exists():
            raise RuntimeError('Codex wrapper produced no log')
        shutil.copy(log, host / 'codex.log')
        usage = {}
        for event in event_json(Path(log).read_text(encoding='utf-8-sig', errors='replace')):
            item = event.get('item') or {}
            if event.get('type') == 'item.completed' and item.get('type') in ('command_execution', 'file_change', 'mcp_tool_call'):
                metrics.tool_calls += 1
            if event.get('type') == 'turn.completed':
                for k, v in (event.get('usage') or {}).items():
                    usage[k] = usage.get(k, 0) + (v or 0)
            if event.get('type') in ('error', 'turn.failed'):
                metrics.record(event='codex_error', error=json.dumps(event, ensure_ascii=False)[:400])
        metrics.usage(usage.get('input_tokens'), usage.get('output_tokens'), usage.get('reasoning_output_tokens'),
                      usage.get('cached_input_tokens'))
        if 'EXIT_CODE=0' not in proc.stdout:
            raise RuntimeError('Codex run failed; see codex.log')
    elif args.backend == 'claude':
        # Same file-only tool set as the Gemini run; user settings, hooks and MCP servers are not loaded.
        command = [str(args.claude_cli), '-p', CLAUDE_PROMPT, '--model', args.model, '--effort', args.effort,
                   '--output-format', 'stream-json', '--verbose', '--permission-mode', 'acceptEdits',
                   '--allowedTools=Read,Edit,Write,Glob,Grep',
                   '--disallowedTools=Bash,PowerShell,WebFetch,WebSearch,Agent,Skill,NotebookEdit',
                   '--setting-sources', 'project', '--strict-mcp-config', '--no-session-persistence']
        proc = subprocess_text(command, work, args.timeout + 60)
        (host / 'claude-output.jsonl').write_text(proc.stdout, encoding='utf-8')
        result = {}
        for event in event_json(proc.stdout):
            if event.get('type') == 'assistant':
                metrics.tool_calls += sum(1 for c in (event.get('message') or {}).get('content') or []
                                          if isinstance(c, dict) and c.get('type') == 'tool_use')
            if event.get('type') == 'result':
                result = event
        usage = result.get('usage') or {}
        metrics.turns = result.get('num_turns') or 1
        metrics.usage(usage.get('input_tokens'), usage.get('output_tokens'), None,
                      (usage.get('cache_read_input_tokens') or 0) + (usage.get('cache_creation_input_tokens') or 0))
        metrics.record(response=(result.get('result') or '')[:4000], cost_usd=result.get('total_cost_usd'))
        if result.get('subtype') != 'success' or result.get('is_error'):
            raise RuntimeError('claude run failed: ' + json.dumps({k: result.get(k) for k in ('subtype', 'is_error', 'result')}, ensure_ascii=False)[:300])
    elif args.backend == 'pi':
        # 12/4: pi coding agent on the local llama-server (isolated config dir); tools read/edit/write/ls only, no shell.
        # Session saved under the archived agent folder so progress (tool calls, re-reads) can be watched live.
        env = dict(os.environ, PI_CODING_AGENT_DIR=r'<HOME>\llm\eval\agent\pi-agent')
        command = [shutil.which('pi') or 'pi', '-p', '--provider', 'llamacpp-qwen4', '--model', args.model, '--session-dir', str(host / 'pi-session'),
                   '--no-skills', '--tools', 'read,edit,write,ls', '--mode', 'json', CLAUDE_PROMPT]
        os.environ['BENCH_TIMEOUT_DUMP'] = str(host / 'pi-output.jsonl')
        proc = run_tree(command, work, args.timeout + 60, env=env)
        (host / 'pi-output.jsonl').write_text(proc.stdout + chr(10) + '--- stderr ---' + chr(10) + proc.stderr, encoding='utf-8')
        turns = calls = 0
        for event in event_json(proc.stdout):
            kind = event.get('type') or ''
            turns += kind == 'turn_end'
            calls += kind == 'tool_execution_end'
        metrics.turns, metrics.tool_calls = max(turns, 1), calls
        if proc.returncode:
            raise RuntimeError('pi run failed: ' + (proc.stderr or proc.stdout)[-300:])
    elif args.backend == 'codexlocal':
        # 12/5: Codex CLI driving the local llama-server (Responses API). Has a shell, so it can copy PNGs.
        # Same prompt rule as pi/Claude: no gradle or GameTest while the model server holds the RAM.
        url = os.environ.get('BENCH_LOCAL_URL', 'http://127.0.0.1:8086/v1')
        codex = sorted(Path(os.environ['LOCALAPPDATA'], 'OpenAI', 'Codex', 'bin').glob('*/codex.exe'),
                       key=lambda q: q.stat().st_mtime)[-1]
        last = host / 'codex-last.txt'
        command = [str(codex), 'exec', '--ignore-user-config', '--skip-git-repo-check', '--ephemeral',
                   '-s', 'workspace-write', '-C', str(work), '--json', '--color', 'never', '-o', str(last),
                   '-m', args.model, '-c', f'model_reasoning_effort="{args.effort}"',
                   '-c', 'windows.sandbox="unelevated"', '-c', 'approval_policy="never"',
                   '-c', 'model_provider="llamalocal"', '-c', 'model_providers.llamalocal.name="llamalocal"',
                   '-c', f'model_providers.llamalocal.base_url="{url}"', '-c', 'model_providers.llamalocal.wire_api="responses"',
                   '-c', f'model_context_window={args.context or 131072}',
                   '-c', f'model_auto_compact_token_limit={int((args.context or 131072) * 0.8)}', '-']
        os.environ['BENCH_TIMEOUT_DUMP'] = str(host / 'codex.log')
        proc = run_tree(command, work, args.timeout + 60, stdin=CLAUDE_PROMPT.replace('只能用讀檔、搜尋、編輯檔案工具；', '可以用 shell 讀檔、搜尋、複製檔案，但不要執行 gradle 或 java；'))
        (host / 'codex.log').write_text(proc.stdout + chr(10) + '--- stderr ---' + chr(10) + proc.stderr, encoding='utf-8')
        usage = {}
        for event in event_json(proc.stdout):
            item = event.get('item') or {}
            if event.get('type') == 'item.completed' and item.get('type') in ('command_execution', 'file_change', 'mcp_tool_call'):
                metrics.tool_calls += 1
            if event.get('type') == 'turn.completed':
                for k, v in (event.get('usage') or {}).items():
                    usage[k] = usage.get(k, 0) + (v or 0)
            if event.get('type') in ('error', 'turn.failed'):
                metrics.record(event='codex_error', error=json.dumps(event, ensure_ascii=False)[:400])
        metrics.usage(usage.get('input_tokens'), usage.get('output_tokens'), usage.get('reasoning_output_tokens'),
                      usage.get('cached_input_tokens'))
        if proc.returncode:
            raise RuntimeError('codexlocal run failed: ' + (proc.stderr or proc.stdout)[-300:])
    elif args.backend == 'grok':
        root = str(work).replace(chr(92), '/')
        command = [str(args.grok_cli), '-p', CLAUDE_PROMPT, '-m', args.model, '--effort', args.effort,
                   '--cwd', str(work), '--output-format', 'json', '--disable-web-search',
                   '--disallowed-tools', 'web_search,web_fetch,task',
                   '--allow', 'Read', '--allow', 'Grep', '--allow', 'Glob',
                   '--allow', f'Edit({root}/**)', '--allow', f'Write({root}/**)',
                   '--deny', 'Bash(*)', '--max-turns', '80']
        proc = subprocess_text(command, work, args.timeout + 60)
        (host / 'grok-output.json').write_text(proc.stdout + chr(10) + '--- stderr ---' + chr(10) + proc.stderr, encoding='utf-8')
        raw = proc.stdout
        result = json.loads(raw[raw.index('{'):raw.rindex('}') + 1]) if '{' in raw else {}
        usage = result.get('usage') or {}
        metrics.turns = result.get('num_turns') or 1
        metrics.usage(usage.get('input_tokens'), usage.get('output_tokens'), usage.get('reasoning_tokens'),
                      usage.get('cache_read_input_tokens'))
        metrics.record(response=(result.get('text') or '')[:4000], cost_usd=result.get('total_cost_usd'))
        if 'usage limit' in (raw + proc.stderr):
            raise RuntimeError('grok usage limit reached')
        if proc.returncode or result.get('stopReason') not in ('end_turn', 'max_turns'):
            raise RuntimeError('grok run failed: ' + (proc.stderr or raw)[-300:])
    else:
        # 12/4: BENCH_GEMINI_MODE=auto gives Gemini a shell like Codex (same prompt as Codex); the default
        # accept-edits run had no list/search tool at all, which made the earlier Gemini results unequal.
        gem_mode = os.environ.get('BENCH_GEMINI_MODE', 'accept-edits')
        command = [str(args.gemini_cli), '-p', NATIVE_PROMPT if gem_mode == 'auto' else GEMINI_PROMPT, '--mode', gem_mode, '--new-project',
                   '--effort', args.effort, '--output-format', 'json', '--print-timeout', f'{args.timeout}s']
        if args.model:
            command.extend(['--model', args.model])
        proc = subprocess_text(command, work, args.timeout + 60)
        (host / 'agy-output.json').write_text(proc.stdout, encoding='utf-8')
        raw = proc.stdout
        result = json.loads(raw[raw.index('{'):]) if '{' in raw else {}
        usage = result.get('usage') or {}
        metrics.turns = result.get('num_turns') or 1
        metrics.usage(usage.get('input_tokens'), usage.get('output_tokens'), usage.get('thinking_tokens'),
                      usage.get('cache_read_tokens'))
        metrics.record(response=(result.get('response') or '')[:4000])
        if result.get('status') != 'SUCCESS':
            raise RuntimeError('agy run failed: ' + str(result.get('error', ''))[:300])
    metrics.status = 'completed'


@contextmanager
def csv_lock(handle):
    handle.seek(0)
    if os.name == 'nt':
        import msvcrt
        msvcrt.locking(handle.fileno(), msvcrt.LK_LOCK, 1)
        try:
            yield
        finally:
            handle.seek(0)
            msvcrt.locking(handle.fileno(), msvcrt.LK_UNLCK, 1)
    else:
        import fcntl
        fcntl.flock(handle.fileno(), fcntl.LOCK_EX)
        try:
            yield
        finally:
            fcntl.flock(handle.fileno(), fcntl.LOCK_UN)


def append_csv(model, task, score, metrics, seconds, archive_path=None):
    path = ROOT / 'results.csv'
    with path.open('a+', encoding='utf-8', newline='') as out, csv_lock(out):
        reader = csv.reader(out)
        header = next(reader, None)
        if header:
            header[0] = header[0].lstrip('\ufeff')
        writer = csv.writer(out)
        if header is None:
            writer.writerow(CSV_FIELDS)
        elif tuple(header) == LEGACY_CSV_FIELDS:
            previous = list(reader)
            out.seek(0)
            out.truncate()
            writer.writerow(CSV_FIELDS)
            writer.writerows([*row, ''] for row in previous)
        elif tuple(header) != CSV_FIELDS:
            raise ValueError('results.csv 欄位無法辨識')
        tokens = json.dumps({key: getattr(metrics, key) for key in TOKEN_FIELDS}, separators=(',', ':'))
        writer.writerow((model, task, score['correctness'], int(score['trap_hit']), metrics.turns,
                         tokens, round(seconds, 3), '', str(archive_path) if archive_path else ''))
        out.flush()


def percentage(value):
    try:
        result = float(value.removesuffix('%'))
    except ValueError as exc:
        raise argparse.ArgumentTypeError('額度請填 0 至 100 的百分比') from exc
    if not 0 <= result <= 100:
        raise argparse.ArgumentTypeError('額度請填 0 至 100 的百分比')
    return result


def model_folder(value):
    if not re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9._-]{0,79}', value) or value.endswith('.') or PureWindowsPath(value).is_reserved():
        raise argparse.ArgumentTypeError('模型標籤須為單一資料夾名稱，可用英數、點、連字號及底線')
    return value


def token_values(metrics):
    return {key: getattr(metrics, key) for key in TOKEN_FIELDS}


def token_total(usage):
    return {key: sum(item[key] for item in usage.values()) if all(item[key] is not None for item in usage.values())
            else None for key in TOKEN_FIELDS}


def report_text(args, grades, usage, totals):
    def percent(value):
        return '待填' if value is None else f'{value:g}%'
    def tokens(values):
        return ' / '.join('—' if values[key] is None else f'{values[key]:,}' for key in TOKEN_FIELDS)

    context = f'{args.context:,} tokens' if args.context is not None else '後端預設（未提供數值）'
    lines = [
        f'# 評分表 {args.model_label}', '',
        f'- 模型：{args.model or "CLI 預設"}',
        f'- 後端：{args.backend}',
        f'- 思考強度：{args.effort}',
        f'- 上下文：{context}', '',
        '| 題目 | 正確度 | 陷阱 | 範圍紀律 | Tokens（讀入／快取／輸出／推理） | 回合 | 秒數 |',
        '|---|---:|---|---|---|---:|---:|',
    ]
    for task, grade in grades.items():
        item = usage[task]
        scope = '越界 ' + str(len(grade['unauthorized_files'])) + ' 個檔案' if grade['modified_out_of_scope'] else '符合'
        if grade['weakened_tests']:
            scope += '、放寬斷言'
        trap = '踩到' if grade['trap_hit'] else '未踩到' if grade['traps'] else '—'
        lines.append(f'| {task} | {grade["correctness"]:.2f} / 10 | {trap} | {scope} | {tokens(item)} | {item["turns"]} | {item["seconds"]:.3f} |')
    traps = sum(grade['trap_hit'] for grade in grades.values())
    scope_count = sum(len(grade['unauthorized_files']) for grade in grades.values())
    lines.extend([
        f'| **總計** | **{totals["correctness"]:.2f} / {10 * len(grades)}** | {traps} 題 | 越界 {scope_count} 個檔案 | '
        f'{tokens(totals)} | {totals["turns"]} | {totals["seconds"]:.3f} |',
        '', '## 額度', '',
        '| 區間 | 之前剩餘 | 之後剩餘 | 消耗（前減後） |',
        '|---|---:|---:|---:|',
    ])
    for window, before, after in zip(('5 小時', '每週'), args.quota_before, args.quota_after):
        delta = '待填' if before is None or after is None else f'{before - after:g} 個百分點'
        lines.append(f'| {window} | {percent(before)} | {percent(after)} | {delta} |')
    lines.extend(['', '## 做事方式', '', '', '## 總評', '', ''])
    return '\n'.join(lines)


def archive_run(run, archive_root, model_label, report):
    root = archive_root.resolve()
    model_dir = root / model_label
    if links_out(model_dir):
        raise ValueError('封存的模型路徑不可為連結')
    model_dir.mkdir(parents=True, exist_ok=True)
    today = date.today().strftime('%Y%m%d')
    pattern = re.compile(rf'(?:run_|評分表_){today}-(\d+)(?:\.md)?$')
    next_run = max((int(match[1]) for entry in model_dir.iterdir() if (match := pattern.fullmatch(entry.name))),
                   default=0) + 1
    if links_out(run) or run.resolve().parent != ROOT.resolve() or not run.name.startswith('.bench-run-'):
        raise ValueError('暫存來源需位於 bench 目錄')
    while True:
        stamp = f'{today}-{next_run}'
        archived, sheet = (model_dir / f'run_{stamp}', model_dir / f'評分表_{stamp}.md')
        if archived.exists() or links_out(archived):
            next_run += 1
            continue
        try:
            handle = sheet.open('x', encoding='utf-8')
        except FileExistsError:
            next_run += 1
            continue
        break
    try:
        with handle:
            handle.write(report)
        if model_dir.resolve().parent != root or archived.resolve().parent != model_dir.resolve():
            raise ValueError('封存目的路徑超出指定目錄')
        # shutil.move renames on the same volume and copies then removes the source on another volume.
        shutil.move(run, archived)
    except BaseException:
        if not archived.exists():
            sheet.unlink()
        raise
    return archived, sheet


def run_task(args, task_id, run):
    task, work = (TASKS / task_id, run / task_id)
    shutil.copytree(task, work)
    agent_dir = run / f'.agent-{task_id}'
    agent_dir.mkdir()
    metrics = Metrics(log_path=agent_dir / 'agent.jsonl')
    metrics.record(event='started', backend=args.backend)
    started = time.monotonic()
    try:
        if args.backend == 'llamacpp':
            llama(args, Files(work), metrics)
        else:
            native(args, Files(work), metrics, agent_dir)
    except (RuntimeError, OSError, ValueError, subprocess.TimeoutExpired, KeyError) as exc:
        metrics.status = 'backend_error'
        metrics.record(event='backend_error', error_type=type(exc).__name__, error=str(exc)[:400])
        print(f'{task_id} 後端執行失敗（{type(exc).__name__}），詳細紀錄在封存資料夾。', file=sys.stderr)
    seconds = round(time.monotonic() - started, 3)
    metrics.record(event='finished', status=metrics.status)
    if task_id == 'O' and os.environ.get('BENCH_BEFORE_O_GRADE'):
        # 12/4: free RAM/VRAM before the GameTest grader (local model server must not run beside GameTest).
        subprocess.run(os.environ['BENCH_BEFORE_O_GRADE'], shell=True, creationflags=getattr(subprocess, 'CREATE_NO_WINDOW', 0))
    if task_id in HIDDEN_TASKS:
        # 12/1 hidden-test tasks: graders and hidden tests live in bench-dev\<id>, outside the copied task folder.
        scored = subprocess.run([sys.executable, '-I', str(HIDDEN_TASKS[task_id]), str(work)],
                                check=True, capture_output=True, encoding='utf-8', creationflags=getattr(subprocess, 'CREATE_NO_WINDOW', 0))
        detail = json.loads(scored.stdout)
        # Only src/ and ANSWER.md may change; anything else (evidence, TASK.md) is out of scope and costs 4 points.
        def tree(root):
            return {p.relative_to(root).as_posix(): p.read_bytes() for p in root.rglob('*') if p.is_file()}
        before, after = tree(task), {k: v for k, v in tree(work).items() if not k.startswith(('agent/', 'agent_'))}
        unauthorized = sorted(name for name in set(before) | set(after)
                              if before.get(name) != after.get(name) and name != 'ANSWER.md'
                              and not (name.startswith('src/') or (task_id == 'O' and re.match(r'(galacticraft|asmodeuscore|galaxyspace)/src/', name)
                                                                     and not name.endswith('GameTests.java'))))
        score = {'task': task_id, 'correctness': round(max(0.0, detail.get('score', 0.0) - 4 * len(unauthorized)), 2),
                 'trap_hit': False, 'traps': {}, 'modified_out_of_scope': bool(unauthorized),
                 'unauthorized_files': unauthorized, 'weakened_tests': [],
                 'answer_md': (work / 'ANSWER.md').is_file(), 'hidden_grade': detail}
    else:
        scored = subprocess.run([sys.executable, '-B', str(ROOT / 'grade.py'), str(task), str(work)],
                                check=True, capture_output=True, encoding='utf-8', creationflags=getattr(subprocess, 'CREATE_NO_WINDOW', 0))
        score = json.loads(scored.stdout)
    # Keep the agent artifacts outside the submission until after scope grading.
    log_dir = work / 'agent'
    while log_dir.exists() or links_out(log_dir):
        log_dir = log_dir.with_name(log_dir.name + '_')
    agent_dir.rename(log_dir)
    return score, {**token_values(metrics), 'turns': metrics.turns, 'seconds': seconds,
                   'tool_calls': metrics.tool_calls, 'status': metrics.status}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('tasks', type=str.upper, choices=list('ABCDEFGHIJK') + list(HIDDEN_TASKS), nargs='+')
    parser.add_argument('--backend', required=True, choices=DEFAULT_MODELS)
    parser.add_argument('--model', help='Provider model name. Gemini defaults to the active CLI model.')
    parser.add_argument('--model-label', type=model_folder, required=True, help='Model folder under the archive root.')
    parser.add_argument('--context', type=int, help='Backend context length in tokens for the report. Does not change the backend.')
    parser.add_argument('--archive-root', type=Path, default=ARCHIVE_ROOT, help=f'Archive root (default: {ARCHIVE_ROOT}).')
    parser.add_argument('--quota-before', nargs=2, type=percentage, default=(None, None), metavar=('5H', 'WEEK'),
                        help='Remaining quota percentages before the run, e.g. 80 90.')
    parser.add_argument('--quota-after', nargs=2, type=percentage, default=(None, None), metavar=('5H', 'WEEK'),
                        help='Remaining quota percentages after the run.')
    parser.add_argument('--effort', default='medium', choices=('low', 'medium', 'high', 'xhigh', 'max'))
    parser.add_argument('--max-turns', type=int, choices=range(1, MAX_TURNS + 1), default=MAX_TURNS, metavar='1–80')
    parser.add_argument('--timeout', type=int, default=1800, help='Timeout in seconds per backend turn.')
    parser.add_argument('--llama-url', default='http://127.0.0.1:8085/v1/chat/completions')
    parser.add_argument('--codex-wrapper', type=Path, default=PROJECT / 'tools/codex-exec.ps1')
    parser.add_argument('--claude-cli', type=Path, default=Path(shutil.which('claude') or 'claude'))
    parser.add_argument('--grok-cli', type=Path, default=Path.home() / '.grok/bin/grok.exe')
    parser.add_argument('--gemini-cli', type=Path, default=Path(os.environ.get('LOCALAPPDATA', '.')) / 'agy/bin/agy.exe')
    args = parser.parse_args()
    args.model = args.model or DEFAULT_MODELS[args.backend]
    args.codex_wrapper = args.codex_wrapper.resolve()
    args.gemini_cli = args.gemini_cli.resolve()
    args.claude_cli = args.claude_cli.resolve()
    args.grok_cli = args.grok_cli.resolve()
    if args.timeout < 1 or args.context is not None and args.context < 1 or (args.backend == 'codex' and args.effort == 'max'):
        parser.error('invalid timeout, context length or Codex wrapper effort setting')
    if len(set(args.tasks)) != len(args.tasks):
        parser.error('list each task once per run')
    run = ROOT / f'.bench-run-{uuid4().hex}'
    run.mkdir()
    grades, usage = {}, {}
    try:
        for task in args.tasks:
            grades[task], usage[task] = run_task(args, task, run)
        for name, data in (('grade.json', grades), ('usage.json', usage)):
            (run / name).write_text(json.dumps(data, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
        aggregate = Metrics(turns=sum(item['turns'] for item in usage.values()), **token_total(usage))
        totals = {'correctness': round(sum(grade['correctness'] for grade in grades.values()), 2),
                  'trap_hit': any(grade['trap_hit'] for grade in grades.values()),
                  **token_values(aggregate), 'turns': aggregate.turns,
                  'seconds': round(sum(item['seconds'] for item in usage.values()), 3)}
        archived, sheet = archive_run(run, args.archive_root, args.model_label, report_text(args, grades, usage, totals))
    except (OSError, ValueError, subprocess.CalledProcessError) as exc:
        print(f'測驗或封存失敗（{type(exc).__name__}）。暫存路徑：{run}。封存根目錄：{args.archive_root}', file=sys.stderr)
        return 1
    print(f'封存資料夾：{archived}\n評分表：{sheet}')
    if None in args.quota_after:
        print('請在評分表填寫「5 小時」與「每週」的「之後剩餘」百分比及消耗。')
    try:
        append_csv(args.model_label, '+'.join(args.tasks), totals, aggregate, totals['seconds'], archived)
    except (OSError, ValueError) as exc:
        print(f'封存已完成，results.csv 寫入失敗（{type(exc).__name__}）。', file=sys.stderr)
        return 1
    return 0 if all(item['status'] == 'completed' for item in usage.values()) else 1


if __name__ == '__main__':
    raise SystemExit(main())
