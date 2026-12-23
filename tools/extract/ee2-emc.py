#!/usr/bin/env python3
"""Runs, IN ORDER, the addEMC statements of the original EE2 and writes the value table.

Usage (from the repository root, or any folder):
    python3 -I tools/extract/ee2-emc.py [--reference <dir>] --minecraft-jar <26.4 common jar> <out dir>

<dir> holds decompiled-named/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so pass the
main checkout's folder). When it is absent the script says so and exits 0. The jar is the
minecraft-common-*-26.4.jar under .gradle/loom-cache/minecraftMaven/ of a checkout that has compiled once;
its recipes and item tags are read only to list the vanilla ids seen in neither.

Files written in <out dir> (created if missing):
    emc.tsv   one line per legacy entry, in the order of the original: ordem, legado, meta, EMC, id_26.4, origem
    emc.json  26.4 id -> EMC (with the values of the Iron Chests and of the variants that share a value)

No Java is run: the few forms the original uses (addEMC, for dmg, if/else dmg) are translated. The ids of the
project come from docs/modpack/ids.md. Python 3 standard library only.
"""
import argparse, json, os, re, sys, zipfile
root = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
parser.add_argument('--reference', default=root + '/.reference/ftb-retro', help='folder with decompiled-named/')
parser.add_argument('--minecraft-jar', required=True, help='the 26.4 common jar')
parser.add_argument('out', help='folder for emc.tsv and emc.json')
options = parser.parse_args()
if not os.path.isdir(options.reference):
    print('no reference at %s: nothing extracted' % options.reference)
    sys.exit(0)
out = options.out
os.makedirs(out, exist_ok=True)
EE = options.reference + '/decompiled-named/EE2ClientV1.4.6.7/ee/'

def text(path):
    with open(path, encoding='utf-8') as f: return f.read()

# ---------- 1. legacy values ----------
table, order, notes = {}, [], []
def get(i, j=0):
    v = table.get((i, j), 0)
    if v == 0: notes.append((cur[0], 'reads 0 from %s:%s' % (i, j)))
    return v
cur = [None]
class Sym(str):
    def __mul__(self, n): return Sym('id(%s)x%d' % (self, n))   # arithmetic on the id, not on the value
def add(line, src, i, *a):
    j, v = (0, a[0]) if len(a) == 1 else a
    if (i, j) in table and table[(i, j)] != v: notes.append((line, 'redefines %s:%s %d -> %d' % (i, j, table[(i, j)], v)))
    if v == 0: notes.append((line, 'ZERO VALUE %s:%s' % (i, j)))
    table[(i, j)] = v; order.append((i, j, v, src, line))

def body(path, name):
    L = text(path).split('\n'); r = []; s = None
    for n, l in enumerate(L, 1):
        if s is None:
            if re.search(r'static void %s\(' % name, l): s = 1
            continue
        if l.startswith('   }'): break
        r.append((n, l))
    return r

def run(path, name):
    src = os.path.basename(path); py = []; ind = 0; buf = ''; start = 0; skipped = 0
    for n, l in body(path, name):
        t = l.strip()
        if not buf: start = n
        if buf or (re.match(r'(EEMaps\.)?(addEMC|addAlchemicalValue)\(', t)):
            buf += ' ' + t
            if not t.endswith(';'): continue
            t = buf.strip(); buf = ''
            t = t.rstrip(';').replace('EEMaps.', '')
            t = re.sub(r'Items\.getItem\("(\w+)"\)', r'Sym("IC2.\1")', t)
            t = re.sub(r'new ItemStack\((\w+\.\w+)\)', r'Sym("\1")', t)
            t = re.sub(r'(?<![\w"])((?:Block|Item|PlantBlock|EEItem|EEBlock)\.\w+)\.id', r'Sym("\1")', t)
            t = re.sub(r'(?<![\w".])(rp2\w+|bc\w+)\.id', r'Sym("\1")', t)
            t = t.replace('PlantBlock.', 'Block.').replace('getEMC', 'get').replace('/', '//')
            t = re.sub(r'^(addEMC|addAlchemicalValue)\(', 'add(%d,"%s",' % (start, src), t)
            py.append('  ' * ind + 'cur[0]=%d;' % start + t)
            continue
        m = re.match(r'for \(int dmg = 0; dmg < (\d+); dmg\+\+\) \{', t)
        if m: py.append('  ' * ind + 'for dmg in range(%s):' % m[1]); ind += 1; continue
        m = re.match(r'if \((dmg == \d+)\) \{', t)
        if m: py.append('  ' * ind + 'if %s:' % m[1]); ind += 1; continue
        m = re.match(r'\} else if \((dmg == \d+)\) \{', t)
        if m: py.append('  ' * (ind - 1) + 'elif %s:' % m[1]); continue
        if t == '} else {' and ind: py.append('  ' * (ind - 1) + 'else:'); continue
        if t == '}' and ind: ind -= 1; continue
        if 'EMC(' in t or 'lchemicalValue(' in t: notes.append((n, src + ' NOT TRANSLATED: ' + t))
    exec('\n'.join(py), {'__builtins__': {}, 'Sym': Sym, 'get': get, 'add': add, 'cur': cur, 'range': range})

run(EE + 'EEMaps.java', 'InitAlchemicalValues'); run(EE + 'EEMaps.java', 'InitModBlockValues')
base = len(table)
# EEAddonForestry stays out: it fails in the pack. It looks for forestry.core.config.ForestryItem (EEAddonForestry.java:8,24), and
# the pack's Forestry 1.4.4.5 declares the package forestry.config (forestry/config/ForestryItem.java:1); the exception leaves
# before the first addEMC.
for f in ('IC2', 'RP2', 'BC'):
    p = EE + 'EEAddon%s.java' % f
    for m in re.findall(r'static void (\w+)\(', text(p)): run(p, m)

# ---------- 2. modern id ----------
DYES = 'black red green brown blue purple cyan light_gray gray pink lime yellow light_blue magenta orange white'.split()
WOOD = 'oak spruce birch jungle'.split()
multi = {
 'Block.LEAVES': {i: w + '_leaves' for i, w in enumerate(WOOD)}, 'Block.LOG': {i: w + '_log' for i, w in enumerate(WOOD)},
 'Block.SAPLING': {i: w + '_sapling' for i, w in enumerate(WOOD)}, 'Block.PLANKS': {0: 'oak_planks'},
 'Item.COAL': {0: 'coal', 1: 'charcoal'}, 'Block.WOOL': {i: d + '_wool' for i, d in enumerate(reversed(DYES))},
 'Item.DYE': {i: d + '_dye' for i, d in enumerate(DYES)} | {0: 'ink_sac', 3: 'cocoa_beans', 4: 'lapis_lazuli', 15: 'bone_meal'},
 'Block.STONE_SLAB': {0: 'smooth_stone_slab', 1: 'sandstone_slab', 2: 'oak_slab', 3: 'cobblestone_slab', 4: 'brick_slab', 5: 'stone_brick_slab'},
 'Block.STONE_BRICKS': {0: 'stone_bricks', 1: 'mossy_stone_bricks', 2: 'cracked_stone_bricks', 3: 'chiseled_stone_bricks'},
}
ren = {'WOODEN_DOOR': 'oak_door', 'BOAT': 'oak_boat', 'WOODEN_PRESSURE_PLATE': 'oak_pressure_plate', 'TRAPDOOR': 'oak_trapdoor', 'FENCE': 'oak_fence',
 'FENCE_GATE': 'oak_fence_gate', 'SIGN': 'oak_sign', 'YELLOW_FLOWER': 'dandelion', 'RED_FLOWER': 'poppy', 'GRASS': 'grass_block', 'TALLGRASS': 'short_grass',
 'DEADBUSH': 'dead_bush', 'WEB': 'cobweb', 'SLIMEBALL': 'slime_ball', 'REEDS': 'sugar_cane', 'MELON': 'melon_slice', 'MELON_BLOCK': 'melon', 'STONE_STAIRS': 'cobblestone_stairs',
 'LIT_PUMPKIN': 'jack_o_lantern', 'BED': 'red_bed', 'EYE_OF_ENDER': 'ender_eye', 'FISH': 'cod', 'COOKED_FISH': 'cooked_cod', 'CLAY': 'clay_ball', 'NOTEBLOCK': 'note_block',
 'SNOW': 'snow_block', 'SPECKLED_MELON': 'glistering_melon_slice', 'SADDLE': 'saddle', 'STONE_PRESSURE_PLATE': 'stone_pressure_plate', 'MAP': 'map'}
renB = {'Block.CLAY': 'clay', 'Block.SNOW': 'snow_block', 'Block.MELON_BLOCK': 'melon'}
G = 'good-old-times:'
other = {'IC2.copperIngot': 'minecraft:copper_ingot', 'IC2.resin': G + 'sticky_resin', 'rp2IndigoDye': G + 'indigo_dye', 'bcItemBucketOil': G + 'oil_bucket',
 'IC2.tinIngot': G + 'tin_ingot', 'IC2.bronzeIngot': G + 'bronze_ingot'}
rp2res = [G + 'ruby', 'minecraft:emerald', G + 'sapphire', G + 'silver_ingot', G + 'tin_ingot', 'minecraft:copper_ingot', G + 'nikolite']
rp2stone = [G + x for x in ('marble', 'basalt', 'marble_brick', 'basalt_cobblestone', 'basalt_brick')]
ids = set(re.findall(r'^\| `(good-old-times:\w+)` \| item \|', text(root + '/docs/modpack/ids.md'), re.M))
def snake(s): return re.sub(r'(?<!^)(?=[A-Z])', '_', s).lower()
def modern(i, j):
    p, _, n = i.partition('.')
    if p in ('EEItem', 'EEBlock'): return 'ee2:%s:%d' % (n, j)
    if i in multi: return 'minecraft:' + multi[i][j] if j in multi[i] else None
    if i in renB: return 'minecraft:' + renB[i]
    if p in ('Block', 'Item', 'PlantBlock'):
        n2 = ren.get(n)
        if n.startswith('RECORD_'): n2 = 'music_disc_' + n[7:].lower()
        return 'minecraft:' + (n2 or n.lower())
    if i in other: return other[i]
    if i == 'rp2Resources': return rp2res[j]
    if i == 'rp2Stone': return rp2stone[j]
    if i == 'rp2Ores': return G + 'tungsten_ore'
    if i == 'rp2Plants': return G + 'indigo_flower'
    if i == 'rp2Seeds': return G + 'flax_seeds'
    if p == 'IC2': c = G + snake(n)
    else:
        m = re.match(r'rp2(Pickaxe|Axe|Shovel|Sword|Hoe|Sickle)(\w+)', i)
        c = G + '%s_%s' % ({'Wood': 'wooden', 'Gold': 'golden'}.get(m[2], m[2].lower()), m[1].lower()) if m else None
    return c if c in ids else None
allmc = set()
with zipfile.ZipFile(options.minecraft_jar) as jar:
    for n in jar.namelist():
        if re.fullmatch(r'data/minecraft/(recipe/[^/]+|tags/item/.+)\.json', n):
            allmc.update(re.findall(r'"(minecraft:\w+)"', jar.read(n).decode('utf-8')))

emc, conflicts, unmapped = {}, [], []
with open(out + '/emc.tsv', 'w', encoding='utf-8') as fo:
    fo.write('ordem\tlegado\tmeta\tEMC\tid_26.4\torigem\n')
    last = {}
    for k, (i, j, v, src, line) in enumerate(order): last[(i, j)] = (k, v, src, line)
    for (i, j), (k, v, src, line) in sorted(last.items(), key=lambda x: x[1][0]):
        m = modern(i, j)
        if not m: unmapped.append('%s:%d' % (i, j))
        elif m in emc and emc[m][0] != v: conflicts.append((m, emc[m], (v, src, line)))
        else: emc.setdefault(m, (v, src, line))
        fo.write('%d\t%s\t%d\t%d\t%s\t%s:%d\n' % (k, i, j, v, m or '-', src, line))
# variants without a value of their own: getEMC(ItemStack) falls back to the value of meta 0
for a, b in (('spruce_planks', 'oak_planks'), ('birch_planks', 'oak_planks'), ('jungle_planks', 'oak_planks'), ('chiseled_sandstone', 'sandstone'),
             ('cut_sandstone', 'sandstone'), ('fern', 'short_grass')): emc['minecraft:' + a] = (emc['minecraft:' + b][0], 'variant', 0)
# Iron Chests (mod_IronChest.java:90); the copper one is the game's own copper chest (docs/OBJETIVO.md)
for n, v in dict(iron=2112, gold=18496, diamond=34886, silver=4840, crystal=34894).items(): emc[G + n + '_chest'] = (v, 'ironchests', 90)
emc['minecraft:copper_chest'] = (744, 'ironchests', 90)
with open(out + '/emc.json', 'w', encoding='utf-8') as fo: json.dump({k: v[0] for k, v in emc.items()}, fo, indent=1, sort_keys=True)
print('entries in the base map:', base, '| with addons:', len(table), '| distinct 26.4 ids (with Iron Chests):', len(emc))
print('statements run:', len(order))
print('no id in 26.4 or in the project:', len(unmapped), unmapped)
print('conflicts:', conflicts)
miss = [m for m in emc if m.startswith('minecraft:') and m not in allmc]
print('vanilla id seen in no recipe or tag (check by hand):', miss)
print('notes:'); [print('  ', n) for n in dict.fromkeys(notes)]
