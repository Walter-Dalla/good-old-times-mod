#!/usr/bin/env python3
"""Cuts the bee genetics of the pack's Forestry out of .reference/ into a throwaway folder, with stubs of the
classes they name, so that Compare.java can run them beside our rules. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

forestry = Path(sys.argv[1]) / "forestry-client-A-1.4.4.5-FTB/forestry"
out = Path(sys.argv[2])


def swap(text, old, new):
    """Replaces a text that must be there exactly once."""
    assert text.count(old) == 1, old
    return text.replace(old, new)


def whole(path):
    put(out, "forestry/" + path, (forestry / path).read_text())


def cut(path, heads):
    text = (forestry / path).read_text()
    return "\n".join(block(text, head) for head in heads)


for name in ["EnumTemperature", "EnumHumidity", "EnumTolerance", "IAllele", "IAlleleFlowers", "IFlowerProvider", "IMutation"]:
    whole(f"api/apiculture/{name}.java")
for name in ["EnumChromosome", "Chromosome", "ClimateHelper", "Mutation", "AlleleTolerance", "AlleleArea", "AlleleFlowers",
             "AlleleBoolean", "AlleleInteger", "AlleleFloat", "IJubilanceProvider", "JubilanceDefault", "JubilanceReqRes",
             "MutationReqRes", "MutationEMC"]:
    whole(f"apiculture/genetics/{name}.java")
for name in ["FlowerProviderNetherwart", "FlowerProviderWheat"]:
    whole(f"apiculture/{name}.java")
whole("utils/Vect.java")
whole("EnumErrorCode.java")
whole("EnumBreedingMode.java")

# The date comes from the case, not from the clock: the stub below stands in for java.util.Calendar.
put(out, "forestry/apiculture/genetics/MutationTimeLimited.java",
    swap((forestry / "apiculture/genetics/MutationTimeLimited.java").read_text(), "import java.util.Calendar;\n", ""))
put(out, "forestry/apiculture/genetics/Calendar.java", """package forestry.apiculture.genetics;
public class Calendar {
  public static int day, month;
  public static Calendar getInstance() { return new Calendar(); }
  public int get(int field) {
    if (field == java.util.Calendar.DAY_OF_MONTH) return day;
    if (field == java.util.Calendar.MONTH) return month - 1;
    throw new IllegalArgumentException("field " + field);
  }
}""")

bee = cut("apiculture/genetics/Bee.java", [
    "private boolean checkBiomeHazard(", "public boolean hasFlower(", "private boolean advancePosition(",
    "public int isWorking(",
    "public ItemStack[] produceStacks(", "public void plantFlowerRandom(", "public int getMeta()", "private IBee createOffspring(", "private Chromosome[] mutateSpecies(", "private IChromosome inheritChromosome("])
# The original shuffles its one list again and again; here each shuffle starts from the order of the table and
# draws from the seeded source, as ours does.
bee = swap(bee, "Collections.shuffle(BeeManager.beeMutations);", "BeeManager.shuffle(world.random);")
# The decompiler lost the element types.
bee = swap(bee, "ArrayList toleratedTemperatures", "ArrayList<EnumTemperature> toleratedTemperatures")
bee = swap(bee, "ArrayList toleratedHumidity", "ArrayList<EnumHumidity> toleratedHumidity")
bee = swap(bee, "ArrayList products", "ArrayList<ItemStack> products")
bee = bee.replace("private ", "public ")
put(out, "forestry/apiculture/genetics/Bee.java", """package forestry.apiculture.genetics;
import forestry.EnumErrorCode; import forestry.api.apiculture.*; import forestry.utils.Vect; import java.util.*;
import java.util.Map.Entry; import net.minecraft.item.ItemStack; import net.minecraft.world.World; import net.minecraft.world.biome.Biome;
public class Bee implements IBee {
  public IGenome genome, mate;
  public Bee(IGenome genome) { this.genome = genome; }
""" + bee + "\n}\n")

put(out, "forestry/apiculture/genetics/Genome.java", """package forestry.apiculture.genetics;
import forestry.api.apiculture.*; import forestry.utils.Vect;
public class Genome implements IGenome {
  private IChromosome[] chromosomes;
""" + cut("apiculture/genetics/Genome.java", [
    "public Genome(IChromosome[] chromosomes)", "public IChromosome[] getChromosomes()", "public IAllele getActiveAllele(",
    "public IAllele getInactiveAllele(", "public IAlleleSpecies getPrimary()", "public IAlleleSpecies getSecondary()",
    "public EnumTolerance getToleranceTemp()", "public EnumTolerance getToleranceHumid()",
    "public IFlowerProvider getFlowerProvider()", "public int[] getTerritory()", "public float getSpeed()",
    "public int getFlowering()", "public boolean getNocturnal()", "public boolean getTolerantFlyer()", "public boolean getCaveDwelling()"]) + "\n}\n")
put(out, "forestry/apiculture/genetics/SpeciesTemplates.java",
    "package forestry.apiculture.genetics; import forestry.api.apiculture.IAllele; public class SpeciesTemplates {\n"
    + cut("apiculture/genetics/SpeciesTemplates.java", ["public static Chromosome[] templateAsChromosomes(IAllele[] template)"]) + "\n}\n")

put(out, "forestry/apiculture/genetics/Allele.java", """package forestry.apiculture.genetics;
public class Allele implements forestry.api.apiculture.IAllele {
  int id; boolean isDominant;
  public Allele(int id, boolean isDominant) { this.id = id; this.isDominant = isDominant; }
  public int getId() { return id; }
  public boolean isDominant() { return isDominant; }
}""")
put(out, "forestry/api/apiculture/IGenome.java", """package forestry.api.apiculture;
public interface IGenome {
  IChromosome[] getChromosomes(); IAllele getActiveAllele(int gene); IAllele getInactiveAllele(int gene);
  IAlleleSpecies getPrimary(); IAlleleSpecies getSecondary();
  EnumTolerance getToleranceTemp(); EnumTolerance getToleranceHumid(); IFlowerProvider getFlowerProvider(); int[] getTerritory();
  float getSpeed(); int getFlowering(); boolean getNocturnal(); boolean getTolerantFlyer(); boolean getCaveDwelling();
}""")
put(out, "forestry/api/apiculture/IChromosome.java", """package forestry.api.apiculture;
import net.minecraft.nbt.NbtCompound;
public interface IChromosome {
  void readFromNBT(NbtCompound tag); void writeToNBT(NbtCompound tag);
  IAllele getPrimaryAllele(); IAllele getSecondaryAllele(); IAllele getInactiveAllele(); IAllele getActiveAllele();
}""")
put(out, "forestry/api/apiculture/IAlleleSpecies.java", """package forestry.api.apiculture;
import java.util.HashMap; import net.minecraft.item.ItemStack;
public interface IAlleleSpecies extends IAllele {
  EnumTemperature getTemperature(); EnumHumidity getHumidity();
  HashMap<ItemStack, Integer> getProducts(); HashMap<ItemStack, Integer> getSpecialty();
  boolean isJubilant(net.minecraft.world.World world, int biome, int x, int y, int z);
}""")
put(out, "forestry/api/apiculture/IBee.java", "package forestry.api.apiculture; public interface IBee { }")
put(out, "forestry/api/apiculture/IBreedingTracker.java",
    "package forestry.api.apiculture; public interface IBreedingTracker { void registerMutation(IMutation mutation); }")
put(out, "forestry/api/apiculture/IBreedingManager.java",
    "package forestry.api.apiculture; public interface IBreedingManager { IBreedingTracker getTracker(net.minecraft.world.World world); }")
put(out, "forestry/api/apiculture/BeeManager.java", """package forestry.api.apiculture;
import java.util.*;
public class BeeManager {
  public static IAllele[] alleleList;
  public static IBreedingManager breedingManager;
  public static ArrayList<IMutation> beeMutations = new ArrayList<>();
  private static List<IMutation> table;
  public static void shuffle(Random random) {
    if (table == null) table = List.copyOf(beeMutations);
    beeMutations = new ArrayList<>(table);
    Collections.shuffle(beeMutations, random);
  }
}""")
put(out, "forestry/config/Config.java", """package forestry.config;
public class Config { public static forestry.EnumBreedingMode beeBreedingHardcore = forestry.EnumBreedingMode.NORMAL; }""")
put(out, "net/minecraft/nbt/NbtCompound.java", """package net.minecraft.nbt;
public class NbtCompound { public int getInt(String key) { return 0; } public void putInt(String key, int value) { } }""")
put(out, "net/minecraft/world/World.java", """package net.minecraft.world;
public class World {
  public java.util.Random random;
  public boolean raining, sunny = true, sky;
  public int light, block, metadata, blockBelow, metadataBelow;
  /** What stands on the four sides, by the offsets in x and z. */
  public java.util.Map<java.util.List<Integer>, net.minecraft.block.entity.BlockEntity> beside = new java.util.HashMap<>();
  public boolean isRaining() { return raining; }
  public boolean isSunny() { return sunny; }
  public boolean hasSkyAccess(int x, int y, int z) { return sky; }
  /** The light is known only one block above the apiary, which stands at 0, 0, 0. */
  public int getRawBrightness(int x, int y, int z) {
    if (x != 0 || y != 1 || z != 0) throw new IllegalArgumentException(x + " " + y + " " + z);
    return light;
  }
  /** The apiary stands at 0, 0, 0. */
  public int getBlock(int x, int y, int z) { return y == -1 ? blockBelow : block; }
  public int getBlockMetadata(int x, int y, int z) { return y == -1 ? metadataBelow : metadata; }
  public boolean isChunkLoaded(int x, int y, int z) { return true; }
  public net.minecraft.block.entity.BlockEntity getBlockEntity(int x, int y, int z) {
    return y == 0 ? beside.get(java.util.List.of(x, z)) : null;
  }
  public void setBlockMetadata(int x, int y, int z, int value) { metadata = value; }
}""")
put(out, "net/minecraft/block/entity/BlockEntity.java", "package net.minecraft.block.entity; public class BlockEntity { }")
# The mutations find the stock of the three relays by reflection.
for relay in ["TileRelay", "TileRelay2", "TileRelay3"]:
    put(out, f"ee/{relay}.java", f"""package ee;
public class {relay} extends net.minecraft.block.entity.BlockEntity {{ public int scaledEnergy; }}""")
put(out, "forestry/apiculture/genetics/ModLoader.java", """package forestry.apiculture.genetics;
class ModLoader {
  static final java.util.logging.Logger LOGGER = java.util.logging.Logger.getAnonymousLogger();
  static { LOGGER.setLevel(java.util.logging.Level.OFF); }
  static java.util.logging.Logger getLogger() { return LOGGER; }
}""")
put(out, "net/minecraft/world/biome/Biome.java", """package net.minecraft.world.biome;
public class Biome { public int id; public static final Biome DESERT = new Biome(), DESERT_HILLS = new Biome(); }""")
put(out, "net/minecraft/block/Block.java", """package net.minecraft.block;
public class Block {
  public final int id;
  private Block(int id) { this.id = id; }
  public static final Block WHEAT = new Block(59), NETHER_WART = new Block(115);
}""")
put(out, "net/minecraft/item/ItemStack.java", """package net.minecraft.item;
public class ItemStack {
  public final int id; private final int metadata; public final Object row;
  public ItemStack(int id, int metadata, Object row) { this.id = id; this.metadata = metadata; this.row = row; }
  public int getMetadata() { return metadata; }
  public ItemStack copy() { return new ItemStack(id, metadata, row); }
}""")
