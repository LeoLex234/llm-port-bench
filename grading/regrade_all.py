"""Regrade every archived benchmark answer with the current grade.py (11/30 v2) and write per-model and overall results.
Usage: python regrade_all.py [archive_root]  -> writes <root>/重評_20261130.json and each model's 重評_20261130.md"""
import json, subprocess, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent
ARCH = Path(sys.argv[1] if len(sys.argv) > 1 else r'<ARCHIVE>\model-bench')
RUNS = ARCH / '_bench-runs-20261130'
TASKS = 'ABCDEFGHIJK'


def br(prefix):
    return next(RUNS.glob(f'.bench-run-{prefix}*'))


# Answers that only exist as temp run folders (Gemini archive to D: failed; Sonnet A-G batch was stopped at H).
EXPLICIT = {
    'gemini-4-argon-high': dict(zip(TASKS, ['2c0a3954', 'ead15446', 'f51fed3b', '9eea9f55', 'eabecd08', 'e45397e6',
                                            '72c2c273', 'ad4a526c', '0f1bfb1b', '4f476266', '75b410a4'])),
    'gemini-4-carbon-high': dict(zip(TASKS, ['5b693899', 'b6e479f6', '503bda51', 'fc97e222', 'bd1820dc', 'f27a098a',
                                             '2c851063', '3fab0d1e', '16953ca6', '47304ae5', 'e892ca7d'])),
    'claude-sonnet-5-5-high': dict(zip('ABCDEFG', ['afed2905'] * 7)),
    'inkling-2-mini-poly-q4-64k': dict(zip('EFGHIJK', ['afa5ee4f', 'ba281818', 'b6e99960', '8d8c3e82', '56d7b919',
                                                       '9a7ca977', '32684445'])),
}


def answers(model_dir):
    found = {}
    for run in sorted(model_dir.glob('run_*')):
        for task in TASKS:
            if (run / task).is_dir():
                found[task] = run / task  # later runs (re-runs of a task) win
    for task, prefix in EXPLICIT.get(model_dir.name, {}).items():
        found.setdefault(task, br(prefix) / task)
    return found


def grade(task, folder):
    out = subprocess.run([sys.executable, '-B', str(ROOT / 'grade.py'), str(ROOT / 'tasks' / task), str(folder)],
                         capture_output=True, encoding='utf-8')
    g = json.loads(out.stdout)
    return {'score': g['correctness'], 'failed': [k for k, v in g['checks'].items() if not v],
            'trap': g.get('trap_hit'), 'answer_md': g.get('answer_md'), 'unauthorized': g.get('unauthorized_files'),
            'folder': str(folder)}


results = {}
models = sorted({p.name for p in ARCH.iterdir() if p.is_dir() and not p.name.startswith('_')} | set(EXPLICIT))
for model in models:
    found = answers(ARCH / model)
    if not found:
        continue
    results[model] = {task: grade(task, found[task]) for task in sorted(found)}
    total = round(sum(r['score'] for r in results[model].values()), 2)
    lines = [f'# {model} 全部重評（11/30，grade.py v2）', '', f'題數 {len(found)}，總分 **{total}**', '',
             '| 題 | 分數 | 未通過檢查 | 作答資料夾 |', '|---|---:|---|---|']
    for task, r in results[model].items():
        lines.append(f"| {task} | {r['score']} | {', '.join(r['failed']) or '—'} | `{r['folder']}` |")
    if (ARCH / model).is_dir():
        (ARCH / model / '重評_20261130.md').write_text('\n'.join(lines) + '\n', encoding='utf-8')
    print(model, len(found), total)
(ARCH / '重評_20261130.json').write_text(json.dumps(results, ensure_ascii=False, indent=1), encoding='utf-8')
