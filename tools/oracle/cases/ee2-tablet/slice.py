#!/usr/bin/env python3
"""Cuts the transmutation tablet of the pack's Equivalent Exchange 2 out of .reference/ into a throwaway folder, with
stubs of the classes it names, so that Compare.java can run it beside TransmutationRule, which is copied there too:
once as it is and once per wrong rule of FAULTS. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import re
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

original = Path(sys.argv[1]) / "EE2ClientV1.4.6.7/ee"
out = Path(sys.argv[2])
ours = Path(__file__).resolve().parents[4] / "src/main/java/com/goodoldtimes/ee2"


def swap(text, old, new):
    """Replaces a text that must be there exactly once."""
    assert text.count(old) == 1, old
    return text.replace(old, new)


# What a wrong rule says, then the edits that plant it.
FAULTS = [
    ("a worn target is handed over new", [("target.star() ? 0 : target.damage()", "0")]),
    ("a worn target costs what a new one does", [("target.damage(), target.value())", "target.damage(), table.base(target.id()))")]),
    ("results in three passes: clean, target, fill", [
        ("\t\t\tif (slot == TransmutationGrid.FIRST_RESULT &&",
         "\t\t}\n\t\tfor (int slot = TransmutationGrid.FIRST_RESULT; slot < TransmutationGrid.SLOTS; slot++) {\n"
         "\t\t\tif (slot == TransmutationGrid.FIRST_RESULT &&"),
        ("\t\t\tfillWithTheBest(",
         "\t\t}\n\t\tfor (int slot = TransmutationGrid.FIRST_RESULT; slot < TransmutationGrid.SLOTS; slot++) {\n\t\t\tfillWithTheBest(")]),
    ("a star is spent as any other input", [("if (piece != null && !piece.star()) {", "if (piece != null) {")]),
    ("the last star pays first", [("for (int input = 0; input < TransmutationGrid.INPUTS && balance < 0; input++)",
                                   "for (int input = TransmutationGrid.INPUTS - 1; input >= 0 && balance < 0; input--)")]),
    ("burning a stack gives the value of one item", [("(long) piece.value() * piece.count()", "piece.value()")]),
    ("of two equal values the last one is shown", [("entry.emc() <= best", "entry.emc() < best")]),
    ("a star is filled past its capacity", [("Math.min(star.capacity() - star.points(), grid.latent())", "grid.latent()")]),
    ("an input counts its whole stack", [("piece.points() : piece.value();", "piece.points() : piece.value() * piece.count();")]),
    ("a rejected piece is not learned", [("if (piece.value() > 0) {\n\t\t\t\tlearned",
                                          "if (piece.value() > 0 && (piece.star() || fits(grid, piece.fuel()))) {\n\t\t\t\tlearned")]),
    ("an unknown target is not shown", [("&& fits(grid, target.fuel())) {", "&& fits(grid, target.fuel()) && grid.knows(target.id())) {")]),
    ("a tablet without energy keeps its lock", [("if (energy(grid) == 0) {", "if (false) {")]),
]

grid = (ours / "transmutation/TransmutationGrid.java").read_text()
put(out, "com/goodoldtimes/ee2/transmutation/TransmutationGrid.java", grid)
rule = (ours / "transmutation/TransmutationRule.java").read_text()
names = []
for number, (name, edits) in enumerate([("", [])] + FAULTS):
    text = swap(rule, "package com.goodoldtimes.ee2.transmutation;",
                f"package fault{number};\nimport com.goodoldtimes.ee2.transmutation.TransmutationGrid;")
    for old, new in edits:
        text = swap(text, old, new)
    put(out, f"fault{number}/TransmutationRule.java", text)
    put(out, f"fault{number}/Ours.java", f"""package fault{number};
import com.goodoldtimes.ee2.EmcTable; import com.goodoldtimes.ee2.transmutation.TransmutationGrid;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Piece; import java.util.function.Predicate;
public class Ours implements ee.Rules {{ final TransmutationRule rule;
  public Ours(EmcTable table, Predicate<String> fuel) {{ rule = new TransmutationRule(table, fuel); }}
  static Answer answer(TransmutationRule.Reading r) {{ return new Answer(r.learned(), r.rejected().stream().map(x -> x.slot()).toList()); }}
  public long energy(TransmutationGrid grid) {{ return rule.energy(grid); }}
  public boolean accepts(TransmutationGrid grid, Piece piece) {{ return rule.accepts(grid, piece); }}
  public boolean acceptsToBurn(TransmutationGrid grid, Piece piece) {{ return rule.acceptsToBurn(grid, piece); }}
  public boolean burn(TransmutationGrid grid, Piece piece) {{ return rule.burn(grid, piece); }}
  public Answer update(TransmutationGrid grid) {{ return answer(rule.update(grid)); }}
  public Answer take(TransmutationGrid grid, int slot) {{ return rule.take(grid, slot).map(Ours::answer).orElse(null); }} }}
""")
    names.append(name)
put(out, "ee/Rules.java", """package ee;
import com.goodoldtimes.ee2.EmcTable; import com.goodoldtimes.ee2.transmutation.TransmutationGrid;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Piece; import java.util.List; import java.util.function.Predicate;
/** Our rule, or one of its wrong copies. */
public interface Rules { record Answer(boolean learned, List<Integer> rejected) { }
  String[] NAMES = {""" + ", ".join(f'"{name}"' for name in names) + """};
  static Rules of(int fault, EmcTable table, Predicate<String> fuel) { return switch (fault) {
""" + "\n".join(f"    case {n} -> new fault{n}.Ours(table, fuel);" for n in range(len(names))) + """
    default -> throw new IllegalArgumentException("no fault " + fault); }; }
  long energy(TransmutationGrid grid); boolean accepts(TransmutationGrid grid, Piece piece); boolean acceptsToBurn(TransmutationGrid grid, Piece piece);
  boolean burn(TransmutationGrid grid, Piece piece); Answer update(TransmutationGrid grid); Answer take(TransmutationGrid grid, int slot); }
""")

# The table without its reader, which needs a library: only its arithmetic, and the entries given by the case.
table = (ours / "EmcTable.java").read_text()
put(out, "com/goodoldtimes/ee2/EmcTable.java", """package com.goodoldtimes.ee2;
import java.util.List;
public final class EmcTable {
  private final List<Entry> entries;
  public EmcTable(List<Entry> entries) { this.entries = entries; }
  public int base(String id) { return entries.stream().filter(e -> e.id().equals(id)).mapToInt(Entry::emc).findFirst().orElse(0); }
  public List<Entry> listed() { return LISTED.computeIfAbsent(this, t -> t.entries.stream().filter(Entry::listed)
      .sorted(java.util.Comparator.comparingInt(Entry::legacyId).thenComparingInt(Entry::legacyMeta)).toList()); }
  private static final java.util.Map<EmcTable, List<Entry>> LISTED = new java.util.HashMap<>();
""" + re.search(r"private static final int KLEIN_MAX_DAMAGE = \d+;", table).group()
    + "\n".join(block(table, head) for head in ["public record Entry(", "public static int worn(", "public static int klein("]) + "\n}\n")

# Three classes of the original whole, and the tablet without its saving. The decompiled markDirty calls itself.
for name in ["SlotTransmute", "SlotConsume", "SlotTransmuteInput", "ItemKleinStar"]:
    put(out, f"ee/{name}.java", (original / f"{name}.java").read_text())
tablet = (original / "TransTabletData.java").read_text()
for head in ["public void readNbt(", "public void writeNbt("]:
    tablet = swap(tablet, block(tablet, head), "")
tablet = swap(tablet, block(tablet, "public void markDirty("), "public void markDirty() { }")
put(out, "ee/TransTabletData.java", re.sub(r"import net\.minecraft\.nbt\..*\n", "", tablet))

maps = (original / "EEMaps.java").read_text()
put(out, "ee/EEMaps.java", """package ee; import java.util.*; import net.minecraft.item.*;
public class EEMaps { static HashMap alchemicalValues = new HashMap(), fuelItemRegistry = new HashMap(), metaMappings = new HashMap();
""" + "\n".join(block(maps, head) for head in [
    "public static boolean isFuel(ItemStack", "public static boolean isFuel(int i, int j", "public static void addFuelItem(int i, int k",
    "public static int getEMC(ItemStack", "public static int getEMC(int i)", "public static int getEMC(int i, int j",
    "public static void addEMC(int i, int j, int k", "public static int getMeta(", "public static void addMeta("]) + "\n}\n")
base = (original / "EEBase.java").read_text()
put(out, "ee/EEBase.java", """package ee; import net.minecraft.item.*; import net.minecraft.entity.mob.player.PlayerEntity;
/** The original finds the player's tablet by name; here there is one at a time. */
public class EEBase { public static TransTabletData tablet;
  static boolean playerKnows(PlayerEntity p, ItemStack s) { return tablet.playerKnows(s.id, s.getMetadata()); }
  static void addPlayerTome(PlayerEntity p) { tablet.pushTome(); }
  static void addPlayerKnowledge(PlayerEntity p, ItemStack s) { tablet.pushKnowledge(s.id, s.getMetadata()); }
""" + "\n".join(block(base, head) for head in [
    "public static boolean isKleinStar(", "public static int getKleinLevel(", "public static boolean addKleinStarPoints(ItemStack ist, int i) {"]) + "\n}\n")

stubs = {
    "ee/EEProxy": "public class EEProxy { static boolean isClient(Object world) { return false; } }",
    "ee/EEItem": """import net.minecraft.item.Item;
public class EEItem { public static final Item alchemyTome = new Item(3000), kleinStar1 = new ItemKleinStar(2557, 1), kleinStar2 = new ItemKleinStar(2558, 2),
  kleinStar3 = new ItemKleinStar(2559, 3), kleinStar4 = new ItemKleinStar(2560, 4), kleinStar5 = new ItemKleinStar(2561, 5), kleinStar6 = new ItemKleinStar(2562, 6); }""",
    "ee/ItemEECharged": """import net.minecraft.entity.Entity; import net.minecraft.entity.mob.player.PlayerEntity; import net.minecraft.item.*; import net.minecraft.world.World;
public abstract class ItemEECharged extends Item { ItemEECharged(int id, int charge) { super(id); }
  int getInteger(ItemStack s, String key) { return s.points; } void setInteger(ItemStack s, String key, int points) { s.points = points; }
  public abstract void doChargeTick(ItemStack s, World w, PlayerEntity p); public abstract void doUncharge(ItemStack s, World w, PlayerEntity p);
  public abstract void doToggle(ItemStack s, World w, PlayerEntity p); public abstract void doAlternate(ItemStack s, World w, PlayerEntity p);
  public abstract void tick(ItemStack s, World w, Entity e, int slot, boolean selected); }""",
    "net/minecraft/item/Item": """public class Item { public static final Item[] BY_ID = new Item[3100]; public final int id; int maxDamage; public int maxStackSize = 64;
  public Item(int id) { this.id = id; BY_ID[id] = this; } public Item setMaxDamage(int max) { maxDamage = max; return this; }
  public boolean isDamageable() { return maxDamage > 0; } }""",
    "net/minecraft/item/ItemStack": """public class ItemStack { public int id, size, points; private int metadata;
  public ItemStack(int id, int size, int metadata) { this.id = id; this.size = size; this.metadata = metadata; }
  public Item getItem() { return Item.BY_ID[id]; } public int getMetadata() { return metadata; } public void setDamage(int d) { metadata = d; }
  public boolean isDamageable() { return getItem().isDamageable(); } public int getMaxDamage() { return getItem().maxDamage; }
  public boolean matchesItem(ItemStack o) { return id == o.id && metadata == o.metadata; }
  public ItemStack split(int n) { size -= n; return new ItemStack(id, n, metadata); } }""",
    "net/minecraft/entity/Entity": "public class Entity { }",
    "net/minecraft/entity/ItemEntity": """public class ItemEntity extends Entity { public int pickUpDelay;
  public ItemEntity(Object world, double x, double y, double z, net.minecraft.item.ItemStack item) { } }""",
    "net/minecraft/entity/mob/player/PlayerEntity": """public class PlayerEntity { public net.minecraft.world.World world = new net.minecraft.world.World();
  public double x, y, z; public void addMessage(String text) { } }""",
    "net/minecraft/world/World": "public class World { public int thrown; public void addEntity(Object entity) { thrown++; } }",
    "net/minecraft/world/saveddata/SavedData": "public class SavedData { public SavedData(String name) { } }",
    "net/minecraft/inventory/Inventory": "public interface Inventory { }",
    "net/minecraft/inventory/slot/InventorySlot": """public class InventorySlot { public InventorySlot(net.minecraft.inventory.Inventory inventory, int slot, int x, int y) { }
  public void onItemRemoved(net.minecraft.item.ItemStack item) { } public boolean isItemAllowed(net.minecraft.item.ItemStack item) { return true; } }""",
}
for name, body in stubs.items():
    put(out, name + ".java", f"package {name.rpartition('/')[0].replace('/', '.')};\n{body}\n")
