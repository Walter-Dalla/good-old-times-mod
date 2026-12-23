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
for name in ["EnumChromosome", "Chromosome", "ClimateHelper", "Mutation", "AlleleTolerance", "AlleleArea", "AlleleFlowers"]:
    whole(f"apiculture/genetics/{name}.java")
whole("utils/Vect.java")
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
    "private IBee createOffspring(", "private Chromosome[] mutateSpecies(", "private IChromosome inheritChromosome("])
# The original shuffles its one list again and again; here each shuffle starts from the order of the table and
# draws from the seeded source, as ours does.
bee = swap(bee, "Collections.shuffle(BeeManager.beeMutations);", "BeeManager.shuffle(world.random);")
# The decompiler lost the element types.
bee = swap(bee, "ArrayList toleratedTemperatures", "ArrayList<EnumTemperature> toleratedTemperatures")
bee = swap(bee, "ArrayList toleratedHumidity", "ArrayList<EnumHumidity> toleratedHumidity")
bee = bee.replace("private ", "public ")
put(out, "forestry/apiculture/genetics/Bee.java", """package forestry.apiculture.genetics;
import forestry.api.apiculture.*; import forestry.utils.Vect; import java.util.*; import net.minecraft.world.World;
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
    "public IFlowerProvider getFlowerProvider()", "public int[] getTerritory()"]) + "\n}\n")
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
}""")
put(out, "forestry/api/apiculture/IChromosome.java", """package forestry.api.apiculture;
import net.minecraft.nbt.NbtCompound;
public interface IChromosome {
  void readFromNBT(NbtCompound tag); void writeToNBT(NbtCompound tag);
  IAllele getPrimaryAllele(); IAllele getSecondaryAllele(); IAllele getInactiveAllele(); IAllele getActiveAllele();
}""")
put(out, "forestry/api/apiculture/IAlleleSpecies.java", """package forestry.api.apiculture;
public interface IAlleleSpecies extends IAllele { EnumTemperature getTemperature(); EnumHumidity getHumidity(); }""")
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
public class World { public java.util.Random random; public boolean isSunny() { return true; } }""")
