package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.AssemblyTableBlockEntity;
import com.goodoldtimes.buildcraft.BuildCraftSilicon;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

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

	/**
	 * A result of 8 handed out beside a chest with room for 4: the chest takes 4 and only the other
	 * 4 drop, above the table's centre at the drop height (the 3.1.5 table dropped the whole result
	 * again).
	 */
	@GameTest(maxTicks = 20)
	public void tableDropsOnlyWhatTheChestRefuses(GameTestHelper helper) {
		AssemblyTableBlockEntity table = table(helper);
		helper.setBlock(TABLE.east(), Blocks.CHEST);
		ChestBlockEntity chest = BuildCraftItemPipeGameTests.chest(helper, TABLE.east());
		for (int i = 0; i < chest.getContainerSize() - 1; i++) {
			chest.setItem(i, new ItemStack(Items.DIRT, 64));
		}
		chest.setItem(chest.getContainerSize() - 1, new ItemStack(Items.REDSTONE, 60));
		table.deliver(helper.getLevel(), new ItemStack(Items.REDSTONE, 8));
		int stored = chest.countItem(Items.REDSTONE);
		check(helper, stored == 64, "the chest holds " + stored + " redstone");
		List<ItemEntity> dropped = helper.getEntities(EntityTypes.ITEM);
		check(helper, dropped.size() == 1, dropped.size() + " item entities");
		ItemEntity entity = dropped.get(0);
		check(helper, entity.getItem().is(Items.REDSTONE) && entity.getItem().getCount() == 4, "dropped " + entity.getItem());
		BlockPos at = helper.absolutePos(TABLE);
		check(helper, entity.getX() == at.getX() + 0.5 && entity.getZ() == at.getZ() + 0.5
				&& entity.getY() == at.getY() + AssemblyTableBlockEntity.DROP_HEIGHT,
				"dropped at " + entity.position() + ", table at " + at);
		helper.succeed();
	}

	/** A table with a plan, a current recipe and some MJ comes back the same from its saved data. */
	@GameTest(maxTicks = 20)
	public void tableKeepsItsPlanThroughSaveAndLoad(GameTestHelper helper) {
		AssemblyTableBlockEntity table = table(helper);
		table.setItem(0, new ItemStack(Items.REDSTONE));
		table.setItem(1, new ItemStack(Items.IRON_INGOT));
		helper.runAfterDelay(2, () -> {
			int chipset = chipsetIndex(table);
			check(helper, chipset >= 0 && table.potentialOutputs().size() == 2, "potential: " + table.potentialOutputs());
			check(helper, table.toggle(1 - chipset) && table.toggle(chipset), "the plan was refused");
			table.receiveLaserEnergy(1234.5F);
			HolderLookup.Provider registries = helper.getLevel().registryAccess();
			CompoundTag saved = table.saveWithFullMetadata(registries);
			BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(TABLE), table.getBlockState(), saved, registries);
			check(helper, loaded instanceof AssemblyTableBlockEntity, "loaded " + loaded);
			AssemblyTableBlockEntity copy = (AssemblyTableBlockEntity) loaded;
			check(helper, copy.plannedRecipes().equals(table.plannedRecipes()) && copy.plannedRecipes().size() == 2,
					"planned " + copy.plannedRecipes() + " instead of " + table.plannedRecipes());
			check(helper, copy.currentRecipe() != null && copy.currentRecipe().equals(table.currentRecipe()),
					"current " + copy.currentRecipe() + " instead of " + table.currentRecipe());
			check(helper, copy.energyStored() == 1234.5F, "energy " + copy.energyStored());
			check(helper, copy.getItem(1).is(Items.IRON_INGOT), "slot 1 holds " + copy.getItem(1));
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
