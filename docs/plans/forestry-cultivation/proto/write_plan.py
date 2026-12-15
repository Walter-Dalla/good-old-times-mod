"""Writes PLAN.md and the lane files of forestry-cultivation from plan_data1/2. Run: python3 -I write_plan.py
(from any folder). A scope granted later is edited in the lane file; this script is then never rerun."""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import plan_data2 as d  # noqa: E402

OUT = os.path.dirname(HERE)
RUN = ('Run: Forestry 1.4.4.5-FTB, part 3 of 5: humus, seven planters, nine harvesters, three mills, on BuildCraft MJ. Owner decisions (2026-12-14): '
       'rubber is in this run (`rubber_germling`, the treetap mill `forestry_treetap`); the rainmaker keeps the original effect and, with `iodine_charge` and `dissipation_charge`, is creative-only for now; '
       '`rubber_plantation` and `rubber_harvester` are creative-only blocks with one conversion recipe each; every recipe that needs an item of another Forestry part belongs to the later run forestry-storage and is not written; '
       'original crops only: the arboretum grows the Forestry small tree from any sapling, the logger cuts every natural overworld log and gives that log\'s own drops.')
RULES = ('Rules of the repo: behaviour is read from the reference (absolute paths in the items, read-only; nothing of its code or texts is copied: the layout tables and numbers are behaviour, the Java is not); ids are contract and never renamed; '
         'a comment in code never carries a plan or item id; a doubt the reference and the docs do not settle, or a mechanism that would change what the player perceives, is a QUESTION, not a guess. '
         'The parallel run forestry-factory is not merged here: use nothing it creates (cans, capsules, hardened machine, carpenter, its helpers in `ForestryClient`).')
POINTERS = ('Analysis (only the sections an item names): `' + d.IMPL + 'ANALYSIS.md` (`grep -n \'^##\' <file>` then `sed -n`). API sheet: `' + d.IMPL + 'api.md`. Names of every block, item and tag: `' + d.IMPL + 'PLAN.md` § Names.')
WORLD = {'shell', 'soil', 'harvest', 'planters', 'mills', 'closing'}


def owns_text(owns):
    out = []
    for path, mark in owns:
        if mark == 'glob':
            out.append('`%s`' % path)
        elif mark == 'new':
            out.append('`%s` (new)' % path)
        elif isinstance(mark, int):
            out.append('`%s` (%d)' % (path, mark))
        else:
            out.append('`%s` (written in %s)' % (path, mark))
    return ' '.join(out)


def counts(owns):
    files = [o for o in owns if o[1] != 'glob']
    lines = sum(o[1] for o in owns if isinstance(o[1], int))
    return len(files), lines


def item_files(lane, body):
    names = []
    for path, mark in lane['owns']:
        if mark == 'glob':
            continue
        base = os.path.basename(path)
        stem = base.rsplit('.', 1)[0]
        if stem in body or base in body:
            names.append(base)
    return ', '.join(names) if names else 'see lane ' + lane['name']


def main():
    n = 0
    rows, waves = [], []
    for lane in d.LANES:
        nfiles, nlines = counts(lane['owns'])
        first = n + 1
        head = ['# %s · %s · wave W%d · port — · %d items · %d files (~%d lines today)' % (lane['name'], d.SLUG, lane['wave'], len(lane['items']), nfiles, nlines),
                'Kind: ' + lane['kind'], 'Context: ' + lane['context'], RUN, RULES, POINTERS,
                'Owns: ' + owns_text(lane['owns']),
                'May touch the minimum of: ' + lane['may'],
                'Union: ' + (d.UNION if lane['name'] in WORLD else '—'),
                'Pair: ' + lane['pair']]
        if lane['note']:
            head.append(lane['note'])
        text = ['\n'.join(head), '']
        for title, kind, body, cmd in lane['items']:
            n += 1
            assert '`' not in cmd and '|' not in cmd, (n, cmd)
            assert '|' not in title, title
            iid = '%s-%d' % (d.SLUG, n)
            text.append('## %s · %s · %s' % (iid, title, kind))
            text.append(body + ' Acceptance: `' + cmd + '`.')
            text.append('')
            rows.append('| %s | %s (%s) | %s | %s | `%s` |' % (iid, title, lane['name'], item_files(lane, body), kind, cmd))
        with open(os.path.join(OUT, lane['name'] + '.md'), 'w', encoding='utf-8') as f:
            f.write('\n'.join(text))
        waves.append('| W%d | %s (%s) | %d–%d (%d) | — | %d (%d) | %s |' % (lane['wave'], lane['name'], lane['kind'], first, n, len(lane['items']), nfiles, nlines, lane['estimate']))
    head = open(os.path.join(HERE, 'plan_head.md'), encoding='utf-8').read().rstrip('\n')
    tail = open(os.path.join(HERE, 'plan_tail.md'), encoding='utf-8').read().rstrip('\n')
    plan = [head.replace('@ITEMS@', str(n)).replace('@LANES@', str(len(d.LANES))), '',
            '| Id | Item | Files (symbol) | Type (internal/contract) | Acceptance (command) |', '|---|---|---|---|---|'] + rows + ['',
            '| Wave | Lane | Items | Port | Files (lines) | Estimate |', '|---|---|---|---|---|---|'] + waves + ['', tail, '']
    with open(os.path.join(OUT, 'PLAN.md'), 'w', encoding='utf-8') as f:
        f.write('\n'.join(plan))
    print('items', n, 'lanes', len(d.LANES))


main()
