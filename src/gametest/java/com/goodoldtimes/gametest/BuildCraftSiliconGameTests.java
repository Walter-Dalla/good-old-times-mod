package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.AssemblyTableBlockEntity;
import com.goodoldtimes.buildcraft.BuildCraftSilicon;
import com.goodoldtimes.buildcraft.LaserBlock;
import com.goodoldtimes.buildcraft.LaserBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.silicon.LaserRule;

import java.util.Arrays;
import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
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
	/** MJ put into a laser on each tick of the laser tests. */
	private static final int LASER_FEED = 25;
	/**
	 * Ticks by which a search surely ran after the plan: the first waits for world time 200; on an
	 * older world it runs at once, before the plan, and the next comes at most 209 ticks later. The
	 * longer of the two (210 against 200) plus a margin: 240. Written without Math.max because
	 * {@code maxTicks} needs a constant expression.
	 */
	private static final int LASER_SEARCH_TICKS = LaserRule.SEARCH_DELAY + LaserRule.SEARCH_SPREAD + 30;
	/** The first search, then the redstone chipset's 10000 MJ at 4 a tick, plus a margin. */
	private static final int LASER_CHIPSET_TICKS = LASER_SEARCH_TICKS + 10000 / 4 + 100;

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

	/** A laser at {@code pos} pointing {@code facing}, fed {@link #LASER_FEED} MJ every tick. */
	private static LaserBlockEntity feedingLaser(GameTestHelper helper, BlockPos pos, Direction facing) {
		helper.setBlock(pos, BuildCraftSilicon.LASER.defaultBlockState().setValue(LaserBlock.FACING, facing));
		LaserBlockEntity laser = helper.getBlockEntity(pos, LaserBlockEntity.class);
		helper.onEachTick(() -> laser.mjReceiver().receive(LASER_FEED, MjSide.UP));
		return laser;
	}

	/** Redstone in the table and the redstone chipset planned two ticks later. */
	private static AssemblyTableBlockEntity plannedTable(GameTestHelper helper) {
		AssemblyTableBlockEntity table = table(helper);
		table.setItem(0, new ItemStack(Items.REDSTONE));
		helper.runAfterDelay(2, () -> {
			int index = chipsetIndex(table);
			check(helper, index >= 0 && table.toggle(index), "the chipset could not be planned: " + table.potentialOutputs());
		});
		return table;
	}

	/**
	 * A laser two blocks west of a table with the redstone chipset planned, pointing east and fed
	 * 25 MJ a tick: the table's energy never grows by more than 4 MJ a tick, the beam's end sits on
	 * the table, and a chipset comes out into the chest beside the table. Up to 200 ticks pass
	 * before the first search, then 10000 MJ at 4 a tick.
	 */
	@GameTest(maxTicks = LASER_CHIPSET_TICKS)
	public void laserFeedsTheTableInFrontOfIt(GameTestHelper helper) {
		AssemblyTableBlockEntity table = plannedTable(helper);
		helper.setBlock(TABLE.east(), Blocks.CHEST);
		LaserBlockEntity laser = feedingLaser(helper, TABLE.west(2), Direction.EAST);
		BlockPos at = helper.absolutePos(TABLE);
		float[] last = { 0 };
		helper.onEachTick(() -> {
			float energy = table.energyStored();
			check(helper, energy - last[0] <= LaserRule.MAX_POWER, "the table got " + (energy - last[0]) + " MJ in one tick");
			last[0] = energy;
			if (laser.target() != null) {
				check(helper, laser.target().equals(at), "aiming at " + laser.target() + ", table at " + at);
				check(helper, Math.abs(laser.beamX() - (at.getX() + 0.5)) <= LaserBlockEntity.BEAM_WANDER
						&& Math.abs(laser.beamZ() - (at.getZ() + 0.5)) <= LaserBlockEntity.BEAM_WANDER
						&& laser.beamY() == at.getY() + LaserBlockEntity.BEAM_HEIGHT,
						"beam end " + laser.beamX() + " " + laser.beamY() + " " + laser.beamZ() + ", table at " + at);
			}
		});
		helper.succeedWhen(() -> {
			int made = BuildCraftItemPipeGameTests.chest(helper, TABLE.east()).countItem(BuildCraftSilicon.REDSTONE_CHIPSET);
			check(helper, made == 1, "the chest holds " + made + " chipsets");
		});
	}

	/** A table behind the laser (two blocks west of a laser pointing east) is never aimed at and gets nothing. */
	@GameTest(maxTicks = LASER_SEARCH_TICKS + 20)
	public void laserIgnoresATableBehindIt(GameTestHelper helper) {
		AssemblyTableBlockEntity table = plannedTable(helper);
		LaserBlockEntity laser = feedingLaser(helper, TABLE.east(2), Direction.EAST);
		helper.onEachTick(() -> check(helper, laser.target() == null, "the laser aims at " + laser.target()));
		helper.runAfterDelay(LASER_SEARCH_TICKS, () -> {
			check(helper, table.hasCurrentRecipe(), "the table has no current recipe");
			check(helper, table.energyStored() == 0, "the table got " + table.energyStored() + " MJ");
			check(helper, laser.rule().store().stored() > 0, "the laser holds nothing");
			helper.succeed();
		});
	}

	/**
	 * A laser aiming at a table whose redstone is then taken away: the table loses its recipe, the
	 * beam goes off and the table's energy stops growing.
	 */
	@GameTest(maxTicks = LASER_SEARCH_TICKS + 40)
	public void laserStopsWhenTheTableHasNoRecipe(GameTestHelper helper) {
		AssemblyTableBlockEntity table = plannedTable(helper);
		LaserBlockEntity laser = feedingLaser(helper, TABLE.west(2), Direction.EAST);
		float[] energy = { 0 };
		helper.runAfterDelay(LASER_SEARCH_TICKS, () -> {
			check(helper, helper.absolutePos(TABLE).equals(laser.target()), "the laser aims at " + laser.target());
			check(helper, table.energyStored() > 0, "the table got nothing");
			BlockPos at = helper.absolutePos(TABLE);
			CompoundTag update = laser.getUpdateTag(helper.getLevel().registryAccess());
			check(helper, Arrays.equals(update.getIntArray("target").orElse(null), new int[] { at.getX(), at.getY(), at.getZ() })
					&& update.getDouble("beam_x").isPresent() && update.getDoubleOr("beam_y", 0) == at.getY() + LaserBlockEntity.BEAM_HEIGHT
					&& update.getDouble("beam_z").isPresent() && update.getFloat("power").isPresent() && !update.contains("mj"),
					"update tag while aiming: " + update);
			table.setItem(0, ItemStack.EMPTY);
		});
		helper.runAfterDelay(LASER_SEARCH_TICKS + 5, () -> {
			check(helper, !table.hasCurrentRecipe(), "the table still has a recipe");
			check(helper, laser.target() == null, "the laser still aims at " + laser.target());
			CompoundTag update = laser.getUpdateTag(helper.getLevel().registryAccess());
			check(helper, !update.contains("target") && !update.contains("beam_x") && update.getFloatOr("power", -1) == 0,
					"update tag with the beam off: " + update);
			energy[0] = table.energyStored();
		});
		helper.runAfterDelay(LASER_SEARCH_TICKS + 15, () -> {
			check(helper, table.energyStored() == energy[0], "the energy moved from " + energy[0] + " to " + table.energyStored());
			helper.succeed();
		});
	}

	/** A laser saves only its stored MJ, under {@code mj}, and comes back with it; the aim is not saved. */
	@GameTest(maxTicks = 20)
	public void laserKeepsItsEnergyThroughSaveAndLoad(GameTestHelper helper) {
		helper.setBlock(TABLE, BuildCraftSilicon.LASER.defaultBlockState().setValue(LaserBlock.FACING, Direction.NORTH));
		LaserBlockEntity laser = helper.getBlockEntity(TABLE, LaserBlockEntity.class);
		laser.rule().store().setStored(123.5F);
		HolderLookup.Provider registries = helper.getLevel().registryAccess();
		CompoundTag saved = laser.saveWithFullMetadata(registries);
		check(helper, saved.getFloatOr("mj", -1) == 123.5F && !saved.contains("target") && !saved.contains("power"), "saved " + saved);
		BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(TABLE), laser.getBlockState(), saved, registries);
		check(helper, loaded instanceof LaserBlockEntity, "loaded " + loaded);
		LaserBlockEntity copy = (LaserBlockEntity) loaded;
		check(helper, copy.rule().store().stored() == 123.5F, "stored " + copy.rule().store().stored());
		check(helper, copy.target() == null, "the copy aims at " + copy.target());
		helper.succeed();
	}

	/** A laser placed against each face of a stone block points away from that face. */
	@GameTest(maxTicks = 20)
	public void laserPointsAwayFromTheClickedFace(GameTestHelper helper) {
		helper.setBlock(TABLE, Blocks.STONE);
		BlockPos support = helper.absolutePos(TABLE);
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		for (Direction face : Direction.values()) {
			ItemStack held = new ItemStack(BuildCraftSilicon.LASER_ITEM);
			player.setItemInHand(InteractionHand.MAIN_HAND, held);
			Vec3 hit = Vec3.atCenterOf(support).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
			InteractionResult result = held.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, held,
					new BlockHitResult(hit, face, support, false)));
			check(helper, result.consumesAction(), "placing on " + face + ": " + result);
			BlockState placed = helper.getLevel().getBlockState(support.relative(face));
			check(helper, placed.is(BuildCraftSilicon.LASER) && placed.getValue(LaserBlock.FACING) == face,
					"placed on " + face + ": " + placed);
		}
		helper.succeed();
	}

	/**
	 * A laser that reads update tags, as the client's does: the mean of its power grows by one tick's
	 * value a tick, keeps what it has when the power changes, and starts again once the beam goes off.
	 */
	@GameTest(maxTicks = 60)
	public void laserMeanPowerStartsAgainWithTheBeam(GameTestHelper helper) {
		LaserBlockEntity laser = new LaserBlockEntity(helper.absolutePos(TABLE), BuildCraftSilicon.LASER.defaultBlockState());
		laser.setLevel(helper.getLevel());
		beamTag(helper, laser, true, 4);
		meanPower(helper, laser, 0.04F);
		helper.startSequence().thenIdle(30)
				.thenExecute(() -> {
					// The thirty ticks had 4 MJ, though nobody looked before the power changed.
					beamTag(helper, laser, true, 0);
					meanPower(helper, laser, 1.24F);
					beamTag(helper, laser, false, 0);
					meanPower(helper, laser, 0);
					beamTag(helper, laser, true, 4);
					meanPower(helper, laser, 0.04F);
				}).thenSucceed();
	}

	/** Loads what the server sends of a laser: with a target or none, and the power of its last tick. */
	private static void beamTag(GameTestHelper helper, LaserBlockEntity laser, boolean on, float power) {
		CompoundTag tag = new CompoundTag();
		if (on) {
			BlockPos at = helper.absolutePos(TABLE.east(2));
			tag.putIntArray("target", new int[] {at.getX(), at.getY(), at.getZ()});
		}
		tag.putFloat("power", power);
		laser.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		check(helper, (laser.target() != null) == on && laser.power() == power, "read target " + laser.target() + " and " + laser.power() + " MJ");
	}

	private static void meanPower(GameTestHelper helper, LaserBlockEntity laser, float expected) {
		float mean = laser.meanPower();
		check(helper, Math.abs(mean - expected) < 1.0e-3F, "the mean power is " + mean + ", not " + expected);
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
