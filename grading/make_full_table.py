"""Build the combined score table (A-K from the 11/30 regrade + L-O hidden-test tasks), easy -> hard.

Run: python -I make_full_table.py   -> writes <ARCHIVE>\\model-bench\\總評分表_完整.md
Re-run whenever new runs land; the latest graded run per (label, task) wins.
"""
import json
from pathlib import Path

BENCH = Path(r'<ARCHIVE>\model-bench')
ROOTS = [BENCH, Path(r'<HOME>\llm\eval\bench\pending-archive')]
OUT = BENCH / '總評分表_完整.md'
REGRADE = json.loads((BENCH / '重評_20261130.json').read_text(encoding='utf-8'))
TIERS = [('基礎（A～F）', 'ABCDEF', 10), ('實作（G～K）', 'GHIJK', 10),
         ('隱藏測試小題（L～N）', 'LMN', 10), ('魔王題（O，真實專案）', 'O', 30)]
MAX = {t: m for _, ts, m in TIERS for t in ts}
TASKS = ''.join(ts for _, ts, _ in TIERS)
NAMES = {'A': '照原版規則小改', 'B': '翻譯鍵對照', 'C': '常數對照', 'D': '能力接口', 'E': '單點 bug', 'F': '看日誌找失敗',
         'G': '新增兩種方塊', 'H': '五種機器輸入面', 'I': '依目的地選登陸', 'J': '解合併衝突', 'K': '星球日夜還原',
         'L': '8 個植入 bug', 'M': '太陽能延後光照', 'N': '骷髏王隔牆', 'O': '真實回歸：太陽能＋骷髏王'}
# 12/4 user: astra -hint/-deep were the user's own prompt experiment, not official scores.
SKIP = ('-ref', 'gemini-check', 'inkling', 'astra-high-hint', 'astra-high-deep')
# Runs that did not produce an answer (agent stopped or ran out of quota). 12/3 user decision: they count as 0,
# so INCOMPLETE (shown as 未完成, no score) is empty; the reasons stay in UNANSWERED for the site import notes.
# 12/4: Hydrogen L/M and Neon O were rerun with the same tool setting as Codex (agy auto); the reruns are official.
UNANSWERED = {('gemini-4-carbon-high', 'O'): '未完成（額度內沒作答完）'}
# Not the model's fault and to be retried, so not counted as 0: the free Grok quota ran out before N started.
INCOMPLETE = {('grok-4.7-high', 'O'): '未完成（12/8 做到一半免費額度用完，約 103 萬 token／0.83 美元；N 已於 12/8 重跑完成）'}
# 12/7 使用者指示：分數之外的歷史意義，顯示在總覽下方。
MODEL_NOTES = {'5.6-sol': '使用者第一個開始用 agent 的模型，也是第一個讓人感受到真的好用的模型。Galacticraft 移植專案由它開始，專案的規劃、執行流程與規則（AGENTS.md 的核心要求：原版細節不得降格、保留原始 FAIL、GameTest PASS 不等於實機驗收等）都是它訂的，第 21 輪以前的開發都由它執行。測驗分數反映的是與後來新一代模型的比較，不代表它在專案中的貢獻。'}
SHORT = {'gpt-6.2-sol': '6.2-sol', 'gpt-6-sol': '6-sol', 'claude-opus-5': 'Opus 5', 'gpt-5.6-terra': '5.6-terra', 'gpt-6-astra': '6-astra', 'claude-sonnet-5-5': 'Sonnet', 'gpt-6.1-terra': '6.1-terra',
         'gpt-6.2-astra': '6.2-astra', 'gpt-6.1-sol': '6.1-sol', 'gemini-4-neon': 'Neon', 'claude-opus-5-5': 'Opus',
         'gemini-4-hydrogen': 'Hydrogen', 'gpt-6-luna': '6-luna', 'gpt-5.6-luna': '5.6-luna', 'gpt-5.6-sol': '5.6-sol',
         'gemini-4-carbon': 'Carbon', 'gemini-4-argon': 'Argon', 'gemini-3.8-flash': 'Flash', 'grok-4.7': 'Grok', 'qwen4-35b-a3b': 'Qwen4 XL（本地）', 'qwen4-35b-a3b-iq4xs': 'Qwen4 XS（本地）', 'claude-haiku-5-5': 'Haiku'}


def short(label):
    base, _, effort = label.rpartition('-')
    return SHORT.get(base, base) + ('' if effort == 'high' else f' {effort}')


def stamp_key(name):
    # run_20261203-10 must sort after run_20261203-9.
    date, _, n = name.removeprefix('run_').partition('-')
    return date, int(n or 0)


# Tasks repeated on purpose (12/3: O ran 3 times for the top models): the table shows the mean of all runs.
AVERAGED = 'O'
# Earlier failed tries that were simply retried (not planned repeats): only the retry counts.
# 12/4 user: runs spoiled by a setup problem (Gemini had no list/search tool) are replaced by the equal-setting rerun.
RETRIED = {('gemini-4-carbon-high', 'run_20261202-1'), ('gemini-4-neon-high', 'run_20261203-3'),
           ('gemini-4-neon-high', 'run_20261203-4'), ('qwen4-35b-a3b-high', 'run_20261205-2')}


def scan():
    """(label, task) -> (stamp of latest run, score, hidden_grade of latest run, all scores oldest first)."""
    found = {}
    for root in ROOTS:
        for g in root.glob('*/run_*/grade.json'):
            label = g.parent.parent.name
            if any(s in label for s in SKIP) or (label, g.parent.name) in RETRIED:
                continue
            try:
                data = json.loads(g.read_text(encoding='utf-8'))
            except (OSError, ValueError):
                continue
            for task, v in data.items():
                if isinstance(v, dict) and task in TASKS and v.get('correctness') is not None:
                    found.setdefault((label, task), []).append((g.parent.name, float(v['correctness']), v.get('hidden_grade')))
    runs = {}
    for key, items in found.items():
        items.sort(key=lambda it: stamp_key(it[0]))
        scores = [s for _, s, _ in items]
        stamp, latest, h = items[-1]
        score = round(sum(scores) / len(scores), 2) if key[1] in AVERAGED else latest
        runs[key] = (stamp, score, h, items)
    return runs


def main():
    runs = scan()
    labels = sorted({k[0] for k in runs} | {k for k in REGRADE if not any(s in k for s in SKIP)})
    table = {}
    for label in labels:
        row = {}
        for t in TASKS:
            if (label, t) in INCOMPLETE:
                row[t] = INCOMPLETE[(label, t)]
            elif t in 'ABCDEFGHIJK' and label in REGRADE and t in REGRADE[label]:
                row[t] = float(REGRADE[label][t]['score'])
            elif (label, t) in runs:
                row[t] = runs[(label, t)][1]
        table[label] = row
    high = [l for l in labels if l.endswith('-high')]
    effort = [l for l in labels if not l.endswith('-high') and not l.startswith('inkling')]

    def tier_sum(row, ts):
        vals = [row.get(t) for t in ts]
        if any(not isinstance(v, float) for v in vals):
            done = [v for v in vals if isinstance(v, float)]
            return None, sum(done), len(done)
        return sum(vals), sum(vals), len(vals)

    def fmt(v):
        if v is None:
            return '—'
        if isinstance(v, str):
            return '未完成'
        return f'{v:g}'

    lines = ['# 模型測驗完整評分表（由簡單到難，強度 high）', '',
             '由 `<HOME>\\llm\\eval\\make_full_table.py` 產生，新結果進來後重跑即可更新。',
             'A～K 用 11/30 新腳本重評分（`重評_20261130.json`）；L～O 是 12/1 之後加的隱藏測試題，取每個模型最新一次評分。',
             f'滿分：基礎 60、實作 50、隱藏小題 30、魔王 30，共 {sum(MAX.values())}。「—」是還沒跑，「未完成」是有跑但沒作答完。', '']
    # Tier overview: percentage per tier makes the easy->hard drop visible.
    lines += ['## 一、分層總覽（各層得分率）', '',
              '| 模型 | ' + ' | '.join(f'{n}' for n, _, _ in TIERS) + ' | 已完成總分 |',
              '|---|' + '---:|' * (len(TIERS) + 1)]

    def overview(label):
        row, cells, total, full = table[label], [], 0.0, True
        for _, ts, m in TIERS:
            s, partial, n = tier_sum(row, ts)
            cap = m * len(ts)
            if s is None:
                full = False
                incomplete = any(isinstance(row.get(t), str) for t in ts)
                cells.append(('未完成' if incomplete else '—') if n == 0 else f'{partial:g}/{m * n}（缺 {len(ts) - n}）')
                total += partial
            else:
                cells.append(f'{s:g}/{cap}（{round(100 * s / cap)}%）')
                total += s
        return cells, total, full

    def order(ls):
        return sorted(ls, key=lambda l: -overview(l)[1])

    for label in order(high):
        cells, total, full = overview(label)
        lines.append(f'| {short(label)} | ' + ' | '.join(cells) + f' | {total:g}{"" if full else "＊"} |')
    lines += ['', '＊ 有題目還沒跑或未完成，總分只算已完成的部分，排名僅供參考。', '']
    if MODEL_NOTES:
        lines += ['### 模型備註', ''] + [f'- **{k}**：{v}' for k, v in MODEL_NOTES.items()] + ['']
    # Per-task detail.
    cols = order(high)
    lines += ['## 二、逐題（high）', '', '| 題 | 滿分 | ' + ' | '.join(short(l) for l in cols) + ' |',
              '|---|---:|' + '---|' * len(cols)]
    for name, ts, m in TIERS:
        lines.append(f'| **{name}** | | ' + ' | '.join('' for _ in cols) + ' |')
        for t in ts:
            lines.append(f'| {t} {NAMES[t]} | {m} | ' + ' | '.join(fmt(table[l].get(t)) for l in cols) + ' |')
    # Weak spots: tasks under 70 % of the max.
    lines += ['', '## 三、各模型弱項（得分低於該題 70%）', '', '| 模型 | 弱項 |', '|---|---|']
    for label in cols:
        weak = [f'{t}（{fmt(v)}/{MAX[t]}）' for t, v in table[label].items()
                if isinstance(v, str) or (isinstance(v, float) and v < 0.7 * MAX[t])]
        lines.append(f'| {short(label)} | {"、".join(weak) or "無"} |')
    if effort:
        ecols = sorted(effort)
        lines += ['', '## 四、強度比較（medium／low）', '', '| 題 | 滿分 | ' + ' | '.join(short(l) for l in ecols) + ' |',
                  '|---|---:|' + '---|' * len(ecols)]
        for t in TASKS:
            lines.append(f'| {t} | {MAX[t]} | ' + ' | '.join(fmt(table[l].get(t)) for l in ecols) + ' |')
    # O breakdown.
    lines += ['', '## 五、魔王題 O 細項', '',
              'O 有跑多次的模型，總表用平均；這裡列出每一次（最高／最低差距大代表結果不穩）。', '',
              '| 模型 | 平均 | 次數 | 最高／最低 | 每次：總分（太陽能＋骷髏王，回歸） |', '|---|---:|---:|---|---|']
    for (label, t), (_, score, _, items) in sorted(runs.items(), key=lambda kv: -kv[1][1]):
        if t != 'O':
            continue
        if (label, 'O') in INCOMPLETE:
            lines.append(f'| {short(label)} | 未完成 | — | — | — |')
            continue
        each = []
        for _, s, h in items:
            h = h or {}
            regs = h.get('regressions') or []
            each.append(f'{s:g}（{h.get("solar", "?")}＋{h.get("skeleton", "?")}' + (f'，-{3 * len(regs)}' if regs else '') + '）')
        scores = [s for _, s, _ in items]
        lines.append(f'| {short(label)} | {score:g} | {len(items)} | {max(scores):g}／{min(scores):g} | {"、".join(each)} |')
    regs_seen = sorted({r for (_, t), v in runs.items() if t == 'O' for _, _, h in v[3] for r in ((h or {}).get('regressions') or [])})
    if regs_seen:
        lines += ['', '回歸扣分項目：' + '、'.join(regs_seen) + '（每項 -3）。']
    OUT.write_text('\n'.join(lines) + '\n', encoding='utf-8')
    print(OUT)


if __name__ == '__main__':
    main()
