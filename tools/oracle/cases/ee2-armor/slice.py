#!/usr/bin/env python3
"""Cuts the armour step of the pack's Forge and the three armour classes of Equivalent Exchange 2 out of .reference/
into a throwaway folder, with stubs of the game classes they name, so that Compare.java can run them beside
MatterArmorRule and ArmorRule. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import runpy
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
# The step and most stubs are those of the case armor.
runpy.run_path(str(Path(__file__).resolve().parents[1] / "armor/slice.py"), run_name="__main__")

put(out, "net/minecraft/entity/damage/DamageSource.java", """package net.minecraft.entity.damage;
public class DamageSource {
  public static final DamageSource FALL = new DamageSource(true);
  public static final DamageSource PAST_ARMOR = new DamageSource(true);
  public static final DamageSource OTHER = new DamageSource(false);
  private final boolean bypasses;
  private DamageSource(boolean bypasses) { this.bypasses = bypasses; }
  public boolean bypassesArmor() { return bypasses; }
}""")
imports = """package ee;
import forge.*; import net.minecraft.entity.damage.DamageSource; import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.player.PlayerEntity; import net.minecraft.item.*;
"""
heads = ["public void damageArmor(", "public ArmorProperties getProperties(", "public int getArmorDisplay("]
for name, parent in (("ItemDarkArmor", "ArmorItem implements ISpecialArmor"), ("ItemRedArmor", "ItemDarkArmor"), ("ItemRedArmorPlus", "ItemRedArmor")):
    text = (named / "EE2ClientV1.4.6.7/ee" / (name + ".java")).read_text()
    assert " extends " + parent.split()[0] in text
    cut = [head for head in heads if head in text]
    assert len(cut) == (3 if name == "ItemDarkArmor" else 1), cut  # a red class that overrode more would need more cut
    put(out, "ee/" + name + ".java", imports + "public class " + name + " extends " + parent + " {\n"
        + "\n".join(block(text, head) for head in cut) + "\n}\n")
