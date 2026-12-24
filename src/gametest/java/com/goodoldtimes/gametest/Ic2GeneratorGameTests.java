package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.forestry.ForestryContainers;
import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.GeneratorBlock;
import com.goodoldtimes.ic2.GeneratorBlockEntity;
import com.goodoldtimes.ic2.GeneratorMenu;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Generators;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.generator.GeneratorKind;
import com.goodoldtimes.ic2.generator.GeothermalTank;
import com.goodoldtimes.ic2.generator.WaterMillRule;
import com.goodoldtimes.ic2.generator.WindMillRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * In-world checks of the IndustrialCraft 2 generators. A BatBox stands beside the generator, its
 * input face touching: a path of loss 0.1 with no cable, so every packet arrives whole.
 */
public class Ic2GeneratorGameTests {
	/** The middle of the empty 8 × 8 × 8 structure, two blocks above its floor. */
	private static final BlockPos A = new BlockPos(3, 2, 3);
	/** East of {@link #A}: the BatBox. */
	private static final BlockPos B = A.east();
	private static final int TICKS = 10;
	/** In the menu of a generator with a fuel slot: after its two slots and the 27 of the inventory. */
	private static final int FIRST_HOTBAR_SLOT = 2 + 27;
	/** The test-only height of the wind mills that should produce. */
	private static final int MILL_HEIGHT = 300;

	/** One coal burns 400 ticks at 10 EU: when it is out, the BatBox holds 4000 EU. */
	@GameTest(maxTicks = 450)
	public void generatorBurnsOneCoalInto4000Eu(GameTestHelper helper) {
		GeneratorBlockEntity generator = generator(helper, A, GeneratorKind.GENERATOR);
		EuStorageBlockEntity batBox = batBox(helper, B);
		generator.setItem(GeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL));
		helper.succeedWhen(() -> {
			check(helper, generator.getItem(GeneratorBlockEntity.FUEL_SLOT).isEmpty(), "the coal is still in the slot");
			check(helper, generator.fuel() == 0, "fuel left: " + generator.fuel());
			check(helper, batBox.buffer().energy() == 4000, "the BatBox holds " + batBox.buffer().energy());
		});
	}

	/** With nobody taking the energy, the coal is still burnt and the buffer stays at its capacity. */
	@GameTest
	public void generatorBurnsOnWithAFullBuffer(GameTestHelper helper) {
		GeneratorBlockEntity generator = generator(helper, A, GeneratorKind.GENERATOR);
		int capacity = GeneratorKind.GENERATOR.buffer();
		generator.buffer().setStored(capacity - GeneratorKind.GENERATOR.packet());
		generator.setItem(GeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL));
		int[] fuelThen = new int[1];
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					check(helper, generator.getItem(GeneratorBlockEntity.FUEL_SLOT).isEmpty(), "the coal was not taken");
					fuelThen[0] = generator.fuel();
				})
				.thenExecuteAfter(TICKS, () -> {
					check(helper, generator.fuel() == fuelThen[0] - TICKS,
							"fuel went from " + fuelThen[0] + " to " + generator.fuel() + " in " + TICKS + " ticks");
					check(helper, generator.buffer().stored() == capacity, "the buffer holds " + generator.buffer().stored());
				})
				.thenSucceed();
	}

	/**
	 * A generator reloaded with 200 fuel ticks left (the flame's full mark is not saved, as in
	 * 1.2.5): the fuel at the first reading becomes the mark, so the flame starts full and goes
	 * down as the fuel burns. Only fuel, storage and the slots are saved (beside the vanilla components).
	 */
	@GameTest
	public void reloadedGeneratorShowsItsFuelLeftAsAFullFlame(GameTestHelper helper) {
		GeneratorBlockEntity generator = generator(helper, A, GeneratorKind.GENERATOR);
		CompoundTag tag = generator.saveWithoutMetadata(helper.getLevel().registryAccess());
		tag.putInt("fuel", 200);
		generator.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		check(helper, generator.gaugeFull() == 200 && generator.gauge() == 200, "after the reload the flame is "
				+ generator.gauge() + " of " + generator.gaugeFull());
		helper.runAfterDelay(TICKS, () -> {
			int gauge = generator.gauge();
			check(helper, generator.gaugeFull() == 200, "the full mark moved to " + generator.gaugeFull());
			check(helper, gauge > 0 && gauge < 200, "the flame shows " + gauge + " of 200");
			CompoundTag saved = generator.saveWithoutMetadata(helper.getLevel().registryAccess());
			check(helper, saved.keySet().stream().allMatch(key -> List.of("fuel", "storage", "Items", "components").contains(key)),
					"saved keys " + saved.keySet());
			helper.succeed();
		});
	}

	/** A lava bucket is never burnt: it stays in the slot and nothing is produced. */
	@GameTest
	public void generatorRefusesALavaBucket(GameTestHelper helper) {
		GeneratorBlockEntity generator = generator(helper, A, GeneratorKind.GENERATOR);
		EuStorageBlockEntity batBox = batBox(helper, B);
		generator.setItem(GeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.LAVA_BUCKET));
		helper.runAfterDelay(TICKS, () -> {
			check(helper, generator.getItem(GeneratorBlockEntity.FUEL_SLOT).is(Items.LAVA_BUCKET), "the lava bucket left the slot");
			check(helper, generator.fuel() == 0, "fuel: " + generator.fuel());
			check(helper, batBox.buffer().energy() == 0, "the BatBox holds " + batBox.buffer().energy());
			helper.succeed();
		});
	}

	/**
	 * The charge slot takes its share before the packet goes out: a generator holding exactly 100 EU
	 * fills an RE battery with all of it (its transfer limit) and sends the BatBox nothing; one
	 * holding more gives 100 a tick to the battery and its packet of 10 to the BatBox.
	 */
	@GameTest
	public void generatorChargesABatteryBeforeEmitting(GameTestHelper helper) {
		GeneratorBlockEntity exact = generator(helper, A, GeneratorKind.GENERATOR);
		EuStorageBlockEntity exactBatBox = batBox(helper, B);
		exact.buffer().setStored(100);
		exact.setItem(GeneratorBlockEntity.CHARGE_SLOT, new ItemStack(Ic2ElectricItems.RE_BATTERY));
		BlockPos more = A.south(3);
		GeneratorBlockEntity generator = generator(helper, more, GeneratorKind.GENERATOR);
		EuStorageBlockEntity batBox = batBox(helper, more.east());
		generator.buffer().setStored(GeneratorKind.GENERATOR.buffer());
		generator.setItem(GeneratorBlockEntity.CHARGE_SLOT, new ItemStack(Ic2ElectricItems.RE_BATTERY));
		helper.runAfterDelay(TICKS, () -> {
			check(helper, Ic2Electric.charge(exact.getItem(GeneratorBlockEntity.CHARGE_SLOT)) == 100,
					"the battery holds " + Ic2Electric.charge(exact.getItem(GeneratorBlockEntity.CHARGE_SLOT)));
			check(helper, exactBatBox.buffer().energy() == 0, "the BatBox got " + exactBatBox.buffer().energy());
			check(helper, exact.buffer().stored() == 0, "the generator kept " + exact.buffer().stored());
			int charge = Ic2Electric.charge(generator.getItem(GeneratorBlockEntity.CHARGE_SLOT));
			int sent = batBox.buffer().energy();
			check(helper, charge > 0 && charge * GeneratorKind.GENERATOR.packet() == sent * 100, "battery " + charge + " against BatBox " + sent);
			check(helper, charge + sent + generator.buffer().stored() == GeneratorKind.GENERATOR.buffer(),
					"battery " + charge + " + BatBox " + sent + " + generator " + generator.buffer().stored());
			helper.succeed();
		});
	}

	/**
	 * A generator is a tier-1 source: its charge slot refuses an energy crystal (tier 2), and one set
	 * there anyway takes nothing. A drill, which provides no energy, is still charged.
	 */
	@GameTest
	public void generatorRefusesACrystal(GameTestHelper helper) {
		check(helper, !GeneratorBlockEntity.acceptsInSlot(GeneratorKind.GENERATOR, GeneratorBlockEntity.CHARGE_SLOT, new ItemStack(Ic2ElectricItems.ENERGY_CRYSTAL)),
				"the charge slot takes the crystal");
		check(helper, GeneratorBlockEntity.acceptsInSlot(GeneratorKind.GENERATOR, GeneratorBlockEntity.CHARGE_SLOT, new ItemStack(Ic2Tools.MINING_DRILL)),
				"the charge slot refuses a drill");
		check(helper, !GeneratorBlockEntity.acceptsInSlot(GeneratorKind.GENERATOR, GeneratorBlockEntity.CHARGE_SLOT, new ItemStack(Items.COAL)),
				"the charge slot takes coal");
		GeneratorBlockEntity generator = generator(helper, A, GeneratorKind.GENERATOR);
		generator.buffer().setStored(1000);
		generator.setItem(GeneratorBlockEntity.CHARGE_SLOT, new ItemStack(Ic2ElectricItems.ENERGY_CRYSTAL));
		helper.runAfterDelay(TICKS, () -> {
			check(helper, Ic2Electric.charge(generator.getItem(GeneratorBlockEntity.CHARGE_SLOT)) == 0, "the crystal was charged");
			check(helper, generator.buffer().stored() == 1000, "the generator holds " + generator.buffer().stored());
			helper.succeed();
		});
	}

	/**
	 * A lava bucket pours 1000 units into the tank and leaves an empty bucket; each unit burnt is
	 * 20 EU in the BatBox (the first tick only fills the tank: burning starts on the next).
	 */
	@GameTest
	public void geothermalDrinksALavaBucket(GameTestHelper helper) {
		GeneratorBlockEntity generator = generator(helper, A, GeneratorKind.GEOTHERMAL);
		EuStorageBlockEntity batBox = batBox(helper, B);
		generator.setItem(GeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.LAVA_BUCKET));
		helper.runAfterDelay(TICKS, () -> {
			check(helper, generator.getItem(GeneratorBlockEntity.FUEL_SLOT).is(Items.BUCKET), "the slot does not hold an empty bucket");
			assertTwentyEuPerUnit(helper, generator, batBox);
			helper.succeed();
		});
	}

	/** A lava cell pours 1000 units too, and is consumed: no empty cell comes back. */
	@GameTest
	public void geothermalTakesALavaCell(GameTestHelper helper) {
		GeneratorBlockEntity generator = generator(helper, A, GeneratorKind.GEOTHERMAL);
		EuStorageBlockEntity batBox = batBox(helper, B);
		generator.setItem(GeneratorBlockEntity.FUEL_SLOT, new ItemStack(Ic2Materials.LAVA_CELL));
		helper.runAfterDelay(TICKS, () -> {
			check(helper, generator.getItem(GeneratorBlockEntity.FUEL_SLOT).isEmpty(),
					"the slot holds " + generator.getItem(GeneratorBlockEntity.FUEL_SLOT));
			assertTwentyEuPerUnit(helper, generator, batBox);
			helper.succeed();
		});
	}

	/**
	 * Lava from a pipe enters by any face, one unit per 81 droplets, and stops at the full tank;
	 * water is refused, nothing comes out, an aborted transfer leaves the tank as it was. The other
	 * kinds, the water mill included, have no storage. All in one tick, so nothing burns meanwhile.
	 */
	@GameTest
	public void geothermalTakesLavaFromAPipeSide(GameTestHelper helper) {
		GeneratorBlockEntity generator = generator(helper, A, GeneratorKind.GEOTHERMAL);
		FluidVariant lava = FluidVariant.of(Fluids.LAVA);
		int fuel = 0;
		for (Direction side : new Direction[] {Direction.WEST, Direction.UP}) {
			long taken = insert(sided(helper, A, side), lava, FluidConstants.BUCKET, true);
			fuel += GeothermalTank.PORTION;
			check(helper, taken == FluidConstants.BUCKET && generator.fuel() == fuel,
					side + ": took " + taken + " droplets, the tank holds " + generator.fuel());
		}
		Storage<FluidVariant> storage = sided(helper, A, Direction.NORTH);
		check(helper, insert(storage, FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, true) == 0, "water was taken");
		check(helper, insert(storage, lava, FluidConstants.BUCKET, false) == FluidConstants.BUCKET, "the aborted transfer took less");
		check(helper, generator.fuel() == fuel, "after an aborted transfer the tank holds " + generator.fuel());
		try (Transaction transaction = Transaction.openOuter()) {
			check(helper, storage.extract(lava, FluidConstants.BUCKET, transaction) == 0, "lava came out");
			transaction.commit();
		}
		long unit = GeneratorBlockEntity.DROPLETS_PER_UNIT;
		check(helper, insert(storage, lava, unit - 1, true) == 0, "less than one unit was taken");
		check(helper, insert(storage, lava, 2 * unit - 1, true) == unit, "one unit and a part did not give one unit");
		fuel++;
		long room = (GeothermalTank.TANK - fuel) * unit;
		check(helper, insert(storage, lava, room + FluidConstants.BUCKET, true) == room, "the tank did not take just its room");
		check(helper, generator.fuel() == GeothermalTank.TANK, "the full tank holds " + generator.fuel());
		check(helper, insert(storage, lava, FluidConstants.BUCKET, true) == 0, "a full tank took lava");
		for (GeneratorKind kind : GeneratorKind.values()) {
			if (kind != GeneratorKind.GEOTHERMAL) {
				generator(helper, B, kind);
				check(helper, sided(helper, B, Direction.UP) == null, kind.id() + " has a fluid storage");
			}
		}
		helper.succeed();
	}

	/**
	 * What a gate or another block reads through the lookup, on every face: one tank of 24000 units,
	 * blank while empty, then lava with the amount inside, up to the full tank; asking for lava
	 * back gives nothing and leaves the reading as it was.
	 */
	@GameTest
	public void geothermalShowsItsLavaToOtherBlocks(GameTestHelper helper) {
		GeneratorBlockEntity generator = generator(helper, A, GeneratorKind.GEOTHERMAL);
		FluidVariant lava = FluidVariant.of(Fluids.LAVA);
		long unit = GeneratorBlockEntity.DROPLETS_PER_UNIT;
		checkReads(helper, FluidVariant.blank(), 0);
		insert(sided(helper, A, Direction.WEST), lava, FluidConstants.BUCKET, true);
		checkReads(helper, lava, FluidConstants.BUCKET);
		insert(sided(helper, A, Direction.WEST), lava, 5 * unit, true);
		checkReads(helper, lava, FluidConstants.BUCKET + 5 * unit);
		insert(sided(helper, A, Direction.WEST), lava, GeothermalTank.TANK * unit, true);
		checkReads(helper, lava, GeothermalTank.TANK * unit);
		check(helper, generator.fuel() == GeothermalTank.TANK, "the tank holds " + generator.fuel());
		helper.succeed();
	}

	/** Every face of the generator at {@link #A} shows one tank with this content, before and after a refused extraction. */
	private static void checkReads(GameTestHelper helper, FluidVariant resource, long droplets) {
		for (Direction side : Direction.values()) {
			Storage<FluidVariant> storage = sided(helper, A, side);
			checkView(helper, storage, side, resource, droplets);
			check(helper, !storage.supportsExtraction(), side + ": says it can be drained");
			try (Transaction transaction = Transaction.openOuter()) {
				long out = storage.extract(FluidVariant.of(Fluids.LAVA), FluidConstants.BUCKET, transaction);
				check(helper, out == 0, side + ": " + out + " droplets came out");
				transaction.commit();
			}
			checkView(helper, storage, side, resource, droplets);
		}
	}

	private static void checkView(GameTestHelper helper, Storage<FluidVariant> storage, Direction side, FluidVariant resource, long droplets) {
		int views = 0;
		for (StorageView<FluidVariant> view : storage) {
			views++;
			check(helper, view.getResource().equals(resource) && view.isResourceBlank() == resource.isBlank(),
					side + ": shows " + view.getResource() + " instead of " + resource);
			check(helper, view.getAmount() == droplets, side + ": shows " + view.getAmount() + " droplets instead of " + droplets);
			check(helper, view.getCapacity() == GeothermalTank.TANK * GeneratorBlockEntity.DROPLETS_PER_UNIT,
					side + ": shows a capacity of " + view.getCapacity());
		}
		check(helper, views == 1, side + ": shows " + views + " tanks");
	}

	private static Storage<FluidVariant> sided(GameTestHelper helper, BlockPos pos, Direction side) {
		return FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), side);
	}

	/** Offers {@code droplets} of {@code fluid}, kept only with {@code commit}; answers what was taken. */
	private static long insert(Storage<FluidVariant> storage, FluidVariant fluid, long droplets, boolean commit) {
		try (Transaction transaction = Transaction.openOuter()) {
			long taken = storage.insert(fluid, droplets, transaction);
			if (commit) {
				transaction.commit();
			}
			return taken;
		}
	}

	/** The tank lost some of its 1000 units, and the BatBox plus the buffer hold 20 EU for each. */
	private static void assertTwentyEuPerUnit(GameTestHelper helper, GeneratorBlockEntity generator, EuStorageBlockEntity batBox) {
		int lost = GeothermalTank.PORTION - generator.fuel();
		int made = batBox.buffer().energy() + generator.buffer().stored();
		check(helper, lost > 0 && lost < GeothermalTank.PORTION, "the tank holds " + generator.fuel());
		check(helper, made == GeneratorKind.GEOTHERMAL.packet() * lost, made + " EU made for " + lost + " units of lava");
		check(helper, batBox.buffer().energy() > 0, "the BatBox received nothing");
	}

	/** A water bucket pours 500 units and leaves an empty bucket; each unit burnt is 2 EU in the BatBox. */
	@GameTest
	public void waterMillRunsOnABucket(GameTestHelper helper) {
		GeneratorBlockEntity mill = generator(helper, A, GeneratorKind.WATER_MILL);
		EuStorageBlockEntity batBox = batBox(helper, B);
		mill.setItem(GeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.WATER_BUCKET));
		helper.runAfterDelay(TICKS, () -> {
			check(helper, mill.getItem(GeneratorBlockEntity.FUEL_SLOT).is(Items.BUCKET), "the slot does not hold an empty bucket");
			int lost = WaterMillRule.PORTION - mill.fuel();
			int made = batBox.buffer().energy() + mill.buffer().stored();
			check(helper, lost > 0 && lost < WaterMillRule.PORTION, "the tank holds " + mill.fuel());
			check(helper, made == WaterMillRule.BUCKET_PACKET * lost, made + " EU made for " + lost + " units of water");
			check(helper, batBox.buffer().energy() > 0, "the BatBox received nothing");
			helper.succeed();
		});
	}

	/**
	 * A dry tank and water sources in the rest of the 3 × 3 × 3 (25 blocks: the BatBox takes one
	 * spot), held in by a glass shell: the water around trickles. The doc's rate is about 0.2 EU
	 * per tick with 26 blocks, so 40 ticks give at least 1 EU and at most what 26 blocks would add,
	 * 26 × 40 ÷ 100.
	 */
	@GameTest(maxTicks = 60)
	public void waterMillSurroundedByWaterTrickles(GameTestHelper helper) {
		int ticks = 40;
		for (BlockPos pos : BlockPos.betweenClosed(A.offset(-2, -2, -2), A.offset(2, 2, 2))) {
			boolean shell = Math.abs(pos.getX() - A.getX()) == 2 || Math.abs(pos.getY() - A.getY()) == 2
					|| Math.abs(pos.getZ() - A.getZ()) == 2;
			helper.setBlock(pos.immutable(), shell ? Blocks.GLASS : Blocks.WATER);
		}
		GeneratorBlockEntity mill = generator(helper, A, GeneratorKind.WATER_MILL);
		EuStorageBlockEntity batBox = batBox(helper, B);
		helper.runAfterDelay(ticks, () -> {
			int gained = batBox.buffer().energy();
			check(helper, gained >= 1, "the BatBox received nothing");
			check(helper, gained <= 26 * ticks / WaterMillRule.FLOW_DIVISOR, "the BatBox received " + gained + " in " + ticks + " ticks");
			check(helper, mill.fuel() <= 1, "the tank holds " + mill.fuel());
			helper.succeed();
		});
	}

	/** No water in the tank and none around: nothing at all. */
	@GameTest
	public void dryWaterMillGivesNothing(GameTestHelper helper) {
		GeneratorBlockEntity mill = generator(helper, A, GeneratorKind.WATER_MILL);
		EuStorageBlockEntity batBox = batBox(helper, B);
		helper.runAfterDelay(TICKS, () -> {
			check(helper, batBox.buffer().energy() == 0, "the BatBox holds " + batBox.buffer().energy());
			check(helper, mill.buffer().stored() == 0, "the mill holds " + mill.buffer().stored());
			helper.succeed();
		});
	}

	/**
	 * Under the open sky by day, with no rain, the panel gives 1 EU every tick once it has looked at
	 * the sun. The gametest world is kept between runs, so its time drifts: the test moves the
	 * overworld clock to noon and clears the weather first (no other test reads them; the sky has
	 * no other dimension to go to), then places the panel one tick later, once the sky is lit.
	 */
	@GameTest(maxTicks = 30)
	public void solarPanelUnderOpenSkyByDayGivesOneEuPerTick(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		level.dimensionType().defaultClock().ifPresent(clock -> level.clockManager().moveToTimeMarker(clock, ClockTimeMarkers.NOON));
		level.getWeatherData().setRaining(false);
		level.getWeatherData().setThundering(false);
		level.setRainLevel(0.0F);
		level.setThunderLevel(0.0F);
		GeneratorBlockEntity[] panel = new GeneratorBlockEntity[1];
		EuStorageBlockEntity[] batBox = new EuStorageBlockEntity[1];
		int[] then = new int[1];
		helper.startSequence()
				.thenExecuteAfter(1, () -> {
					check(helper, level.isBrightOutside(), "the test level is not in daylight at noon");
					check(helper, !level.isRaining(), "it still rains on the test level");
					panel[0] = generator(helper, A, GeneratorKind.SOLAR_PANEL);
					batBox[0] = batBox(helper, B);
				})
				.thenExecuteAfter(5, () -> then[0] = batBox[0].buffer().energy() + panel[0].buffer().stored())
				.thenExecuteAfter(TICKS, () -> {
					int made = batBox[0].buffer().energy() + panel[0].buffer().stored() - then[0];
					check(helper, made == TICKS, made + " EU in " + TICKS + " ticks");
					check(helper, batBox[0].buffer().energy() > 0, "the BatBox received nothing");
				})
				.thenSucceed();
	}

	/**
	 * A stone two blocks above the panel takes the sky from the block over it: nothing, whatever
	 * the time and the weather of the test level.
	 */
	@GameTest
	public void roofedSolarPanelGivesNothing(GameTestHelper helper) {
		helper.setBlock(A.above(2), Blocks.STONE);
		GeneratorBlockEntity panel = generator(helper, A, GeneratorKind.SOLAR_PANEL);
		EuStorageBlockEntity batBox = batBox(helper, B);
		helper.runAfterDelay(TICKS, () -> {
			check(helper, batBox.buffer().energy() == 0, "the BatBox holds " + batBox.buffer().energy());
			check(helper, panel.buffer().stored() == 0 && panel.fuel() == 0, "the panel gathered sun");
			helper.succeed();
		});
	}

	/*
	 * The wind mill tests. The gametest structures sit near the ground, far below Y 64, so each
	 * mill is given a test-only height (GeneratorBlockEntity.setHeightForTest) instead of a pillar;
	 * its obstruction is still counted around the real block, and there the barrier walls the
	 * framework builds around the structure count too (about 120 blocks of the 9 × 7 × 9 box,
	 * measured).
	 */

	/**
	 * At height 300, with the barriers and the BatBox around: value = strength × (300 − 64 −
	 * about 121) ÷ 750, about 1.5 to 3.1 for the usual strengths 10 to 20, so it produces (and
	 * stays far from the break risk above 5).
	 */
	@GameTest(maxTicks = 40)
	public void windMillHighUpProduces(GameTestHelper helper) {
		GeneratorBlockEntity mill = generator(helper, A, GeneratorKind.WIND_MILL);
		mill.setHeightForTest(MILL_HEIGHT);
		EuStorageBlockEntity batBox = batBox(helper, B);
		helper.runAfterDelay(30, () -> {
			check(helper, batBox.buffer().energy() > 0, "the BatBox received nothing");
			check(helper, mill.maxOutput() > 0, "the mill's packet is " + mill.maxOutput());
			helper.succeed();
		});
	}

	/**
	 * At height 64 the value is 0 or below: nothing is produced, and the packet the mill declares
	 * to the network is 0, never below (the rule's own packet may go negative).
	 */
	@GameTest
	public void windMillAtSeaLevelGivesNothing(GameTestHelper helper) {
		GeneratorBlockEntity mill = generator(helper, A, GeneratorKind.WIND_MILL);
		mill.setHeightForTest(WindMillRule.BASE_HEIGHT);
		EuStorageBlockEntity batBox = batBox(helper, B);
		helper.runAfterDelay(TICKS, () -> {
			check(helper, batBox.buffer().energy() == 0, "the BatBox holds " + batBox.buffer().energy());
			check(helper, mill.maxOutput() == 0, "the mill declares a packet of " + mill.maxOutput());
			helper.succeed();
		});
	}

	/**
	 * The mill of {@link #windMillHighUpProduces}, same height, with five layers of stone in its
	 * box (two below it, three above: 320 blocks): the obstruction passes the height above the
	 * base, and nothing is produced.
	 */
	@GameTest
	public void walledInWindMillGivesNothing(GameTestHelper helper) {
		for (int y : new int[] {0, 1, 4, 5, 6}) {
			for (int x = 0; x < 8; x++) {
				for (int z = 0; z < 8; z++) {
					helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
				}
			}
		}
		GeneratorBlockEntity mill = generator(helper, A, GeneratorKind.WIND_MILL);
		mill.setHeightForTest(MILL_HEIGHT);
		EuStorageBlockEntity batBox = batBox(helper, B);
		helper.runAfterDelay(TICKS, () -> {
			check(helper, batBox.buffer().energy() == 0, "the BatBox holds " + batBox.buffer().energy());
			check(helper, mill.fuel() == 0, "the mill gathered wind: " + mill.fuel());
			helper.succeed();
		});
	}

	/**
	 * At a test-only height of 2000 the value is far above 5 (at least 24 for strength 10), and the
	 * injected rolls make the break roll 0 and the ingot count 3: on its first tick the mill turns
	 * into a fuel generator with the same facing, and three iron ingots drop.
	 */
	@GameTest
	public void brokenWindMillBecomesAGeneratorAndDropsIron(GameTestHelper helper) {
		GeneratorBlockEntity mill = generator(helper, A, GeneratorKind.WIND_MILL);
		mill.setHeightForTest(2000);
		mill.setRollForTest(bound -> bound == 5 ? 3 : 0);
		helper.runAfterDelay(TICKS, () -> {
			helper.assertBlockPresent(Ic2Generators.block(GeneratorKind.GENERATOR), A);
			helper.assertBlockProperty(A, GeneratorBlock.FACING, Direction.NORTH);
			GeneratorBlockEntity generator = helper.getBlockEntity(A, GeneratorBlockEntity.class);
			check(helper, generator.kind() == GeneratorKind.GENERATOR && generator.fuel() == 0, "the generator is not an empty fuel generator");
			int ingots = 0;
			for (ItemEntity item : helper.getEntities(EntityTypes.ITEM, A, 3.0)) {
				if (item.getItem().is(Items.IRON_INGOT)) {
					ingots += item.getItem().getCount();
				}
			}
			check(helper, ingots == 3, ingots + " iron ingots dropped");
			helper.succeed();
		});
	}

	/**
	 * Any item holding a bucket of the machine's fluid pours one portion, one item a tick: Forestry's
	 * cans and capsules and the cells are used up, the last one included. A can of the other fluid, a
	 * bucket of milk and a bottle of water (less than a bucket) stay in the slot, and so does a can
	 * whose portion does not fit.
	 */
	@GameTest
	public void fuelSlotTakesAnyContainerOfItsLiquid(GameTestHelper helper) {
		Item lavaCan = ForestryContainers.filled(ForestryContainers.CAN, Fluids.LAVA);
		Item waterCan = ForestryContainers.filled(ForestryContainers.CAN, Fluids.WATER);
		checkUsedUp(helper, GeneratorKind.GEOTHERMAL, lavaCan, GeothermalTank.PORTION);
		checkUsedUp(helper, GeneratorKind.GEOTHERMAL, ForestryContainers.filled(ForestryContainers.REFRACTORY_CAPSULE, Fluids.LAVA),
				GeothermalTank.PORTION);
		checkUsedUp(helper, GeneratorKind.GEOTHERMAL, Ic2Materials.LAVA_CELL, GeothermalTank.PORTION);
		checkUsedUp(helper, GeneratorKind.WATER_MILL, waterCan, WaterMillRule.PORTION);
		checkUsedUp(helper, GeneratorKind.WATER_MILL, ForestryContainers.filled(ForestryContainers.WAX_CAPSULE, Fluids.WATER),
				WaterMillRule.PORTION);
		checkUsedUp(helper, GeneratorKind.WATER_MILL, Ic2Materials.WATER_CELL, WaterMillRule.PORTION);
		checkStays(helper, GeneratorKind.GEOTHERMAL, new ItemStack(waterCan));
		checkStays(helper, GeneratorKind.GEOTHERMAL, new ItemStack(Items.MILK_BUCKET));
		checkStays(helper, GeneratorKind.WATER_MILL, new ItemStack(lavaCan));
		checkStays(helper, GeneratorKind.WATER_MILL, new ItemStack(Items.MILK_BUCKET));
		checkStays(helper, GeneratorKind.WATER_MILL, PotionContents.createItemStack(Items.POTION, Potions.WATER));
		GeneratorBlockEntity full = emptyGenerator(helper, GeneratorKind.GEOTHERMAL);
		Storage<FluidVariant> storage = sided(helper, A, Direction.UP);
		insert(storage, FluidVariant.of(Fluids.LAVA), storage.iterator().next().getCapacity(), true);
		full.setItem(GeneratorBlockEntity.FUEL_SLOT, new ItemStack(lavaCan));
		tick(helper, full);
		check(helper, full.getItem(GeneratorBlockEntity.FUEL_SLOT).is(lavaCan) && full.fuel() <= GeothermalTank.TANK,
				"a full tank took the can and holds " + full.fuel());
		helper.succeed();
	}

	/** Two of {@code container} in the fuel slot of an empty machine: each tick one is used up and pours {@code portion}. */
	private static void checkUsedUp(GameTestHelper helper, GeneratorKind kind, Item container, int portion) {
		GeneratorBlockEntity generator = emptyGenerator(helper, kind);
		generator.setItem(GeneratorBlockEntity.FUEL_SLOT, new ItemStack(container, 2));
		for (int left = 1; left >= 0; left--) {
			int before = generator.fuel();
			tick(helper, generator);
			ItemStack slot = generator.getItem(GeneratorBlockEntity.FUEL_SLOT);
			check(helper, left == 0 ? slot.isEmpty() : slot.is(container) && slot.getCount() == left, container + ": the slot holds " + slot);
			// from the second tick on, one unit may burn
			int gained = generator.fuel() - before;
			check(helper, gained == portion || left == 0 && gained == portion - 1, container + " poured " + gained);
		}
	}

	private static void checkStays(GameTestHelper helper, GeneratorKind kind, ItemStack container) {
		GeneratorBlockEntity generator = emptyGenerator(helper, kind);
		generator.setItem(GeneratorBlockEntity.FUEL_SLOT, container.copy());
		tick(helper, generator);
		ItemStack slot = generator.getItem(GeneratorBlockEntity.FUEL_SLOT);
		check(helper, ItemStack.matches(slot, container), kind.id() + " turned " + container + " into " + slot);
		check(helper, generator.fuel() == 0, kind.id() + " took " + generator.fuel() + " from " + container);
	}

	/**
	 * The fuel slot takes only what its generator uses, by hand, on shift-click and by the bottom face
	 * alike; what an older save left there stays and can be taken out.
	 */
	@GameTest
	public void fuelSlotTakesOnlyFuel(GameTestHelper helper) {
		Item lavaCan = ForestryContainers.filled(ForestryContainers.CAN, Fluids.LAVA);
		Item waterCan = ForestryContainers.filled(ForestryContainers.CAN, Fluids.WATER);
		checkFuelSlot(helper, GeneratorKind.GENERATOR, List.of(Items.COAL, Items.OAK_PLANKS, Ic2Materials.SCRAP),
				List.of(Items.COBBLESTONE, Items.LAVA_BUCKET, Items.BUCKET));
		checkFuelSlot(helper, GeneratorKind.GEOTHERMAL, List.of(Items.LAVA_BUCKET, Ic2Materials.LAVA_CELL, lavaCan),
				List.of(Items.COAL, Items.WATER_BUCKET, Items.BUCKET, Ic2Materials.WATER_CELL, waterCan));
		checkFuelSlot(helper, GeneratorKind.WATER_MILL, List.of(Items.WATER_BUCKET, Ic2Materials.WATER_CELL, waterCan),
				List.of(Items.COAL, Items.LAVA_BUCKET, Items.BUCKET, Ic2Materials.LAVA_CELL, lavaCan));
		for (GeneratorKind kind : List.of(GeneratorKind.SOLAR_PANEL, GeneratorKind.WIND_MILL)) {
			check(helper, !GeneratorBlockEntity.acceptsInSlot(kind, GeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL)),
					kind.id() + " takes coal");
		}
		GeneratorBlockEntity older = emptyGenerator(helper, GeneratorKind.GENERATOR);
		older.setItem(GeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COBBLESTONE, 3));
		tick(helper, older);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		GeneratorMenu menu = GeneratorMenu.server(0, player.getInventory(), older);
		check(helper, menu.getSlot(GeneratorBlockEntity.FUEL_SLOT).mayPickup(player), "the old cobblestone cannot be picked up");
		menu.quickMoveStack(player, GeneratorBlockEntity.FUEL_SLOT);
		check(helper, older.getItem(GeneratorBlockEntity.FUEL_SLOT).isEmpty() && player.getInventory().countItem(Items.COBBLESTONE) == 3,
				"the old cobblestone did not come out");
		helper.succeed();
	}

	/**
	 * A shift-click onto a like stack asks the slot too: the empty bucket a tank leaves and the cobblestone
	 * of an older save take no more of their kind, while coal still goes onto coal.
	 */
	@GameTest
	public void shiftClickOntoALikeStackAsksTheFuelSlot(GameTestHelper helper) {
		checkShiftClickOnto(helper, GeneratorKind.GEOTHERMAL, Items.BUCKET, 1);
		checkShiftClickOnto(helper, GeneratorKind.WATER_MILL, Items.BUCKET, 1);
		checkShiftClickOnto(helper, GeneratorKind.GENERATOR, Items.COBBLESTONE, 1);
		checkShiftClickOnto(helper, GeneratorKind.GENERATOR, Items.COAL, 4);
		helper.succeed();
	}

	/** One {@code item} in the fuel slot, three in the hotbar: after a shift-click on the three the slot holds {@code expected}. */
	private static void checkShiftClickOnto(GameTestHelper helper, GeneratorKind kind, Item item, int expected) {
		GeneratorBlockEntity generator = emptyGenerator(helper, kind);
		generator.setItem(GeneratorBlockEntity.FUEL_SLOT, new ItemStack(item));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(0, new ItemStack(item, 3));
		GeneratorMenu.server(0, player.getInventory(), generator).quickMoveStack(player, FIRST_HOTBAR_SLOT);
		int held = generator.getItem(GeneratorBlockEntity.FUEL_SLOT).getCount();
		check(helper, held == expected, kind.id() + ": the slot holds " + held + " of " + item + ", not " + expected);
		int left = player.getInventory().countItem(item);
		check(helper, left == 4 - expected, kind.id() + ": the player keeps " + left + " of " + item);
	}

	private static void checkFuelSlot(GameTestHelper helper, GeneratorKind kind, List<Item> taken, List<Item> refused) {
		GeneratorBlockEntity generator = emptyGenerator(helper, kind);
		for (Item item : taken) {
			checkFuelSlot(helper, generator, new ItemStack(item), true);
		}
		for (Item item : refused) {
			checkFuelSlot(helper, generator, new ItemStack(item), false);
		}
	}

	private static void checkFuelSlot(GameTestHelper helper, GeneratorBlockEntity generator, ItemStack stack, boolean taken) {
		int slot = GeneratorBlockEntity.FUEL_SLOT;
		String what = generator.kind().id() + " with " + stack + ": ";
		check(helper, GeneratorBlockEntity.acceptsInSlot(generator.kind(), slot, stack) == taken, what + "the rule says " + !taken);
		check(helper, generator.canPlaceItemThroughFace(slot, stack, Direction.DOWN) == taken, what + "the bottom face says " + !taken);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(0, stack.copy());
		GeneratorMenu menu = GeneratorMenu.server(0, player.getInventory(), generator);
		check(helper, menu.getSlot(slot).mayPlace(stack) == taken, what + "the screen's slot says " + !taken);
		menu.quickMoveStack(player, FIRST_HOTBAR_SLOT);
		check(helper, generator.getItem(slot).is(stack.getItem()) == taken, what + "after a shift-click the slot holds " + generator.getItem(slot));
		generator.setItem(slot, ItemStack.EMPTY);
	}

	/** A new generator at {@link #A}, in place of the one before. */
	private static GeneratorBlockEntity emptyGenerator(GameTestHelper helper, GeneratorKind kind) {
		helper.setBlock(A, Blocks.AIR);
		return generator(helper, A, kind);
	}

	private static void tick(GameTestHelper helper, GeneratorBlockEntity generator) {
		GeneratorBlockEntity.serverTick(helper.getLevel(), generator.getBlockPos(), generator.getBlockState(), generator);
	}

	/** Places a generator of {@code kind} facing north. */
	private static GeneratorBlockEntity generator(GameTestHelper helper, BlockPos pos, GeneratorKind kind) {
		helper.setBlock(pos, Ic2Generators.block(kind).defaultBlockState().setValue(GeneratorBlock.FACING, Direction.NORTH));
		return helper.getBlockEntity(pos, GeneratorBlockEntity.class);
	}

	/** An empty BatBox whose output faces up: every other face takes energy in. */
	private static EuStorageBlockEntity batBox(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.UP));
		return helper.getBlockEntity(pos, EuStorageBlockEntity.class);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
