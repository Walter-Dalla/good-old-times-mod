#!/usr/bin/env python3
"""Compares the EMC table with recipes: (a) the original 1.2.5 ones, (b) vanilla 26.4, (c) those the project generates;
then (d) the villager trades of 26.4.

Usage (from the repository root, or any folder), after tools/extract/ee2-emc.py wrote emc.tsv and emc.json:
    python3 -I tools/extract/ee2-emc-check.py [--reference <dir>] --minecraft-jar <26.4 common jar>
                                              --conventions-jar <fabric-convention-tags-v2 jar> <dir with emc.tsv and emc.json>

<dir> of --reference holds decompiled-named/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so
pass the main checkout's folder). When it is absent the script says so and exits 0. The conventions jar is in the
Gradle cache (modules-2/files-2.1/net.fabricmc.fabric-api/fabric-convention-tags-v2/).

Writes check.txt beside the table: what each recipe gains or loses against the table. A report to read, not a gate:
a gain does not change the exit code. Python 3 standard library only.
"""
import argparse, collections, glob, json, os, re, sys, zipfile
root = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
parser.add_argument('--reference', default=root + '/.reference/ftb-retro', help='folder with decompiled-named/')
parser.add_argument('--minecraft-jar', required=True, help='the 26.4 common jar')
parser.add_argument('--conventions-jar', required=True, help='the fabric-convention-tags-v2 jar')
parser.add_argument('table', help='folder with emc.tsv and emc.json; check.txt is written there')
options = parser.parse_args()
if not os.path.isdir(options.reference):
    print('no reference at %s: nothing checked' % options.reference)
    sys.exit(0)
P = options.table
def text(path):
    with open(path, encoding='utf-8') as f: return f.read()
def zipped(path):
    """The JSON files under data/ of a jar: entry name -> content, in name order."""
    with zipfile.ZipFile(path) as z:
        return {n: json.loads(z.read(n)) for n in sorted(z.namelist()) if re.match(r'data/[^/]+/(recipe|tags/item|villager_trade)/.*\.json$', n)}
def project(tree, pattern):
    """The project's JSON files that match under src/main/<tree>/data: path from data/ on -> content, in name order."""
    base = root + '/src/main/' + tree + '/'
    return {f[len(base):]: json.loads(text(f)) for f in sorted(glob.glob(base + 'data/' + pattern, recursive=True))}
F = open(P + '/check.txt', 'w', encoding='utf-8')
def say(*a):
    print(*a, file=F)
# ---------- (a) 1.2.5 ----------
T = {}
for l in text(P + '/emc.tsv').split('\n')[1:]:
    if l: c = l.split('\t'); T[(c[1], int(c[2]))] = int(c[3])
B = options.reference + '/decompiled-named/minecraft-1.2.5-forge/net/minecraft/crafting/'
rec = []
def key(e):
    e = e.strip().replace('PlantBlock.', 'Block.')
    m = re.match(r'new ItemStack\(([\w.]+)(?:, (\d+))?(?:, (\d+))?\)', e)
    if m: return (m[1], int(m[3] or 0)), int(m[2] or 1)
    return (e, 0), 1
def args(s):
    r, d, b, q = [], 0, '', False
    for ch in s:
        if ch in '"\'': q = not q
        if not q and ch == '(': d += 1
        if not q and ch == ')': d -= 1
        if ch == ',' and d == 0 and not q: r.append(b); b = ''
        else: b += ch
    return r + [b]
for f in ('CraftingManager', 'BlockRecipes', 'FoodRecipes', 'ToolRecipes', 'DyeRecipes', 'WeaponRecipes', 'MineralRecipes'):
    src = re.sub(r'\n\s+', ' ', text(B + f + '.java'))
    for m in re.finditer(r'register(Shaped|Shapeless)\(\s*(new ItemStack\(.*?)\s*\);', src):
        a = [x.strip() for x in args(m[2])]
        if 'var' in a[0]: continue
        o, n = key(a[0])
        if m[1] == 'Shapeless': ing = [key(x)[0] for x in a[1:]]
        else:
            pat = [x[1:-1] for x in a[1:] if x.startswith('"')]; k = [x for x in a[1 + len(pat):]]
            mp = {k[i][1]: key(k[i + 1])[0] for i in range(0, len(k), 2)}
            ing = [mp[c] for c in ''.join(pat) if c != ' ']
        rec.append((o, n, ing))
for mat, x in (('Block.PLANKS', 'WOODEN'), ('Block.COBBLESTONE', 'STONE'), ('Item.IRON_INGOT', 'IRON'), ('Item.DIAMOND', 'DIAMOND'), ('Item.GOLD_INGOT', 'GOLDEN')):
    for t, n, s in (('PICKAXE', 3, 2), ('SHOVEL', 1, 2), ('AXE', 3, 2), ('HOE', 2, 2), ('SWORD', 2, 1)):
        rec.append((('Item.%s_%s' % (x, t), 0), 1, [(mat, 0)] * n + [('Item.STICK', 0)] * s))
for mat, x in (('LEATHER', 'LEATHER'), ('IRON_INGOT', 'IRON'), ('DIAMOND', 'DIAMOND'), ('GOLD_INGOT', 'GOLDEN')):
    for t, n in (('HELMET', 5), ('CHESTPLATE', 8), ('LEGGINGS', 7), ('BOOTS', 4)):
        rec.append((('Item.%s_%s' % (x, t), 0), 1, [('Item.' + mat, 0)] * n))
for b, i, j in (('GOLD_BLOCK', 'GOLD_INGOT', 0), ('IRON_BLOCK', 'IRON_INGOT', 0), ('DIAMOND_BLOCK', 'DIAMOND', 0), ('LAPIS_BLOCK', 'DYE', 4)):
    rec.append((('Block.' + b, 0), 1, [('Item.' + i, j)] * 9)); rec.append((('Item.' + i, j), 9, [('Block.' + b, 0)]))
for m in re.finditer(r'register\(([\w.]+)\.id, (new ItemStack\(.*?\))\);', text(B + 'SmeltingManager.java')):
    o, n = key(m[2]); rec.append((o, n, [(m[1], 0)]))
rem = {'Item.MILK_BUCKET': T[('Item.BUCKET', 0)]}
nz = gain = diff = same = 0; noval = []
say('== 1.2.5: recipes read', len(rec)); det = []
for o, n, ing in rec:
    vi = [T.get(i, T.get((i[0], 0), 0)) for i in ing]; vo = T.get(o, T.get((o[0], 0), 0))
    if not vo: noval.append(o); continue
    if 0 in vi: nz += 1; say('  ingredient without EMC:', o, vo, '<-', sorted({i for i, v in zip(ing, vi) if not v})); continue
    c = sum(vi) - sum(rem.get(i[0], 0) for i in ing); d = c // n
    if vo * n > c: gain += 1
    if d == vo: same += 1
    else: diff += 1
    if d != vo or vo * n > c: det.append((vo * n - c, o, n, vo, d, c))
say('  equal to sum//n:', same, '| different:', diff, '| result worth more than the ingredients:', gain, '| result without EMC:', len(noval), sorted(set(noval)), '| with an ingredient without EMC:', nz)
for g, o, n, vo, d, c in sorted(det, reverse=True): say('   %+d  %s:%d x%d table=%d recipe=%d (cost %d)' % (g, o[0], o[1], n, vo, d, c))
# ---------- (b)(c) modern ----------
mc, E = zipped(options.minecraft_jar), json.loads(text(P + '/emc.json')); tags = collections.defaultdict(set)
def addtag(ns, path, d):
    for v in d.get('values', []):
        v = v if isinstance(v, str) else v['id']; tags['#%s:%s' % (ns, path)].add(v)
for files in (mc, project('generated', '*/tags/item/**/*.json'), project('resources', '*/tags/item/**/*.json'),
              zipped(options.conventions_jar)):
    for n, d in files.items():
        m = re.fullmatch(r'data/([^/]+)/tags/item/(.*)\.json', n)
        if m: addtag(m[1], m[2], d)
def res(x, seen=()):
    if isinstance(x, list): return set().union(*[res(y) for y in x]) if x else set()
    if isinstance(x, dict): return res(x.get('ingredient') or x.get('item') or x.get('items') or x.get('id') or ('#' + x['tag'] if 'tag' in x else []))
    if x.startswith('#'):
        if x in seen: return set()
        return set().union(*[res(y, seen + (x,)) for y in tags.get(x, ())]) if tags.get(x) else set()
    return {x if ':' in x else 'minecraft:' + x}
REM = {'minecraft:milk_bucket': 'minecraft:bucket', 'minecraft:water_bucket': 'minecraft:bucket', 'minecraft:lava_bucket': 'minecraft:bucket', 'minecraft:honey_bottle': 'minecraft:glass_bottle'}
def load(files, label):
    R, skip = [], collections.Counter()
    for f, d in files.items():
        t = d['type'].split(':')[1]; r = d.get('result')
        if not r: skip[t] += 1; continue
        if isinstance(r, str): r = {'id': r}
        if 'id' not in r: skip[t] += 1; continue
        n = r.get('count', 1)
        if 'pattern' in d: ing = [d['key'][c] for c in ''.join(d['pattern']) if c != ' ']
        elif 'ingredients' in d:
            ing = []
            for i in d['ingredients']: ing += [i] * (i.get('count', 1) if isinstance(i, dict) else 1)
        elif 'ingredient' in d: ing = [d['ingredient']]
        elif t == 'smithing_transform': ing = [d[k] for k in ('template', 'base', 'addition') if k in d]
        elif t == 'crafting_transmute': ing = [d['input'], d['material']]
        else: skip[t] += 1; continue
        R.append((os.path.basename(f)[:-5], label, t, r['id'], n, [res(i) for i in ing], d.get('fluid')))
    say('  %s: %d recipes, not counted: %s' % (label, len(R), dict(skip))); return R
say('== modern')
V = load({n: d for n, d in mc.items() if re.fullmatch(r'data/minecraft/recipe/[^/]+\.json', n)}, 'vanilla')
M = load(project('generated', '*/recipe/**/*.json'), 'project')
def analyse(R, title):
    cost = dict(E); via = {}
    INF = float('inf')
    for _ in range(40):
        ch = False
        for name, lab, t, o, n, ing, fl in R:
            c = 0
            for s in ing:
                b = min(((cost.get(i, INF) - cost.get(REM.get(i), 0), i) for i in s), default=(INF, None)); c += b[0]
            if c == INF: continue
            if o not in E and c / n < cost.get(o, INF) - 1e-9: cost[o] = c / n; via[o] = name; ch = True
        if not ch: break
    G = []; nobuy = 0
    for name, lab, t, o, n, ing, fl in R:
        if o not in E: continue
        c, used = 0, []
        for s in ing:
            b = min(((cost.get(i, INF) - cost.get(REM.get(i), 0), i) for i in s), default=(INF, None)); c += b[0]; used.append(b[1])
        if c == INF: nobuy += 1; continue
        if E[o] * n > c + 1e-9: G.append((E[o] * n - c, name, lab, t, o, n, c, collections.Counter(used), [u for u in used if u not in E]))
    say('-- %s: %d recipes gain EMC; result with EMC but an ingredient nothing can buy: %d' % (title, len(G), nobuy))
    for g, name, lab, t, o, n, c, u, ind in sorted(G, key=lambda x: -x[0]):
        say('   %+.1f (%.2fx) %s [%s %s] %s x%d <- %s cost %.1f%s' % (g, E[o] * n / c if c else 0, name, lab, t, o, n, dict(u), c, ' INDIRECT' if ind else ''))
    global COST; COST = cost; return G
analyse(V, 'vanilla 26.4'); G = analyse(V + M, 'vanilla + project')
# if the value came down to the 26.4 recipe, how many entries would change?
keep = dict(E); known = {'minecraft:ladder', 'minecraft:gold_ingot', 'minecraft:cobblestone_slab', 'minecraft:smooth_stone_slab', 'minecraft:stone_brick_slab'}
F_, quiet = F, open(os.devnull, 'w'); ch = {}
for _ in range(20):
    F = quiet; G2 = [g for g in analyse(V, 'x') if g[4] not in known]; F = F_
    if not G2: break
    for g in G2:
        v = int(g[6] // g[5]); E[g[4]] = min(E[g[4]], v); ch[g[4]] = E[g[4]]
say('== lowering only what 26.4 opened (not what already gained in 1.2.5):', {k: (keep[k], v) for k, v in ch.items()})
F = quiet; left = [g[1] for g in analyse(V, 'x')]; F = F_; say('   gain left:', left)
E.clear(); E.update(keep)
F = quiet; analyse(V + M, 'x'); F = F_
ids = sorted(set(re.findall(r'^\| `(good-old-times:\w+)` \| item \|', text(root + '/docs/modpack/ids.md'), re.M)))
ex = [i for i in ids if i in E]; de = [i for i in ids if i not in E and COST.get(i, 0) not in (0, float('inf'))]; no = [i for i in ids if i not in E and i not in COST]
say('== items the project registers: %d | value from the pack: %d | derivable from a recipe: %d (exact recipe, fluids not counted) | no path: %d' % (len(ids), len(ex), len(de), len(no)))
say('  no path:', no); say('  derived:', {i[15:]: int(COST[i]) for i in de})
# ---------- (d) villager trades ----------
tr = {n: d for n, d in mc.items() if n.startswith('data/minecraft/villager_trade/')}; say('== villager trades read:', len(tr))
def side(d):
    if not d: return None
    i = d.get('id') or d.get('item'); n = d.get('count', 1)
    return (i, n) if isinstance(i, str) else None
for f, d in tr.items():
    a, b = side(d.get('wants')), side(d.get('gives')); e = side(d.get('additional_wants'))
    if not a or not b or not isinstance(a[1], (int, float)) or not isinstance(b[1], (int, float)): continue
    if a[0] not in E or b[0] not in E or (e and e[0] not in E): continue
    ca = E[a[0]] * a[1] + (E[e[0]] * e[1] if e else 0); cb = E[b[0]] * b[1]
    if cb > ca: say('   +%d %s -> %s max_uses=%s %s' % (cb - ca, a, b, d.get('max_uses'), f.split('villager_trade/')[1]))
F.close(); quiet.close()
print('ok', len(G))
