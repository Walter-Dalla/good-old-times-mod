package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.AssemblyTableBlockEntity;
import com.goodoldtimes.buildcraft.BuildCraftSilicon;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** In-world checks of the assembly table and the chipsets of BuildCraft Silicon. */
public class BuildCraftSiliconGameTests {
	private static final BlockPos TABLE = new BlockPos(2, 2, 2);
	private static final String CHIPSET_RECIPE = GoodOldTimes.id("assembly/redstone_chipset").toString();

	private static AssemblyTableBlockEntity table(GameTestHelper helper) {
		helper.setBlock(TABLE, BuildCraftSilicon.ASSEMBLY_TABLE);
		return helper.getBlockEntity(TABLE, AssemblyTableBlockEntity.class);
	}

	/** The index of the redstone chipset among the table's potential outputs, or -1. */
	private static int chipsetIndex(AssemblyTableBlockEntity table) {
		List<AssemblyTableBlockEntity.Potential> potential = table.potentialOutputs();
		for (int i = 0; i < potential.size(); i++) {
			if (potential.get(i).recipe().identifier().toString().equals(CHIPSET_RECIPE)) {
				return i;
			}
		}
		return -1;
	}

	/**
	 * Redstone in the table, the redstone chipset planned, a chest east of it: 9999 MJ make nothing;
	 * 1 MJ more makes a chipset in the chest and takes the redstone.
	 */
	@GameTest(maxTicks = 40)
	public void tableMakesAChipsetAtTenThousand(GameTestHelper helper) {
		AssemblyTableBlockEntity table = table(helper);
		helper.setBlock(TABLE.east(), Blocks.CHEST);
		table.setItem(0, new ItemStack(Items.REDSTONE));
		helper.runAfterDelay(2, () -> {
			int index = chipsetIndex(table);
			check(helper, index >= 0, "the chipset is not a potential output: " + table.potentialOutputs());
			check(helper, table.toggle(index), "the plan was refused");
			check(helper, table.hasCurrentRecipe(), "no current recipe after planning");
			table.receiveLaserEnergy(9999);
		});
		helper.runAfterDelay(5, () -> {
			check(helper, BuildCraftItemPipeGameTests.chest(helper, TABLE.east()).isEmpty(), "a chipset came at 9999 MJ");
			check(helper, table.getItem(0).is(Items.REDSTONE), "the redstone went at 9999 MJ");
			table.receiveLaserEnergy(1);
		});
		helper.runAfterDelay(8, () -> {
			int made = BuildCraftItemPipeGameTests.chest(helper, TABLE.east()).countItem(BuildCraftSilicon.REDSTONE_CHIPSET);
			check(helper, made == 1, "the chest holds " + made + " chipsets");
			check(helper, table.getItem(0).isEmpty(), "the redstone is still there");
			check(helper, table.energyStored() == 0, "energy left: " + table.energyStored());
			check(helper, !table.hasCurrentRecipe(), "a recipe is still current without redstone");
			helper.succeed();
		});
	}

	/** Redstone in a table with no plan and 20000 MJ handed: nothing is made, the redstone and the MJ stay. */
	@GameTest(maxTicks = 40)
	public void tableWithoutAPlanKeepsItsItems(GameTestHelper helper) {
		AssemblyTableBlockEntity table = table(helper);
		helper.setBlock(TABLE.east(), Blocks.CHEST);
		table.setItem(0, new ItemStack(Items.REDSTONE, 3));
		table.receiveLaserEnergy(20000);
		helper.runAfterDelay(10, () -> {
			check(helper, !table.hasCurrentRecipe(), "a recipe is current without a plan");
			check(helper, BuildCraftItemPipeGameTests.chest(helper, TABLE.east()).isEmpty(), "something was made");
			check(helper, table.getItem(0).is(Items.REDSTONE) && table.getItem(0).getCount() == 3,
					"the redstone moved: " + table.getItem(0));
			check(helper, table.energyStored() == 20000, "energy: " + table.energyStored());
			helper.succeed();
		});
	}

	/** A table broken with items in it drops none of them, as in 3.1.5 (owner's choice). */
	@GameTest(maxTicks = 20)
	public void tableBrokenWithItemsDropsNothing(GameTestHelper helper) {
		AssemblyTableBlockEntity table = table(helper);
		table.setItem(0, new ItemStack(Items.REDSTONE, 5));
		table.setItem(7, new ItemStack(Items.DIAMOND, 2));
		helper.destroyBlock(TABLE);
		helper.runAfterDelay(2, () -> {
			check(helper, BuildCraftItemPipeGameTests.groundCount(helper, Items.REDSTONE) == 0, "redstone dropped");
			check(helper, BuildCraftItemPipeGameTests.groundCount(helper, Items.DIAMOND) == 0, "diamonds dropped");
			helper.succeed();
		});
	}
}
