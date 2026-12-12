package com.goodoldtimes.gametest;

import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.GeneratorBlock;
import com.goodoldtimes.ic2.GeneratorBlockEntity;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Generators;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.generator.GeneratorKind;
import com.goodoldtimes.ic2.generator.GeothermalTank;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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

	/** The tank lost some of its 1000 units, and the BatBox plus the buffer hold 20 EU for each. */
	private static void assertTwentyEuPerUnit(GameTestHelper helper, GeneratorBlockEntity generator, EuStorageBlockEntity batBox) {
		int lost = GeothermalTank.PORTION - generator.fuel();
		int made = batBox.buffer().energy() + generator.buffer().stored();
		check(helper, lost > 0 && lost < GeothermalTank.PORTION, "the tank holds " + generator.fuel());
		check(helper, made == GeneratorKind.GEOTHERMAL.packet() * lost, made + " EU made for " + lost + " units of lava");
		check(helper, batBox.buffer().energy() > 0, "the BatBox received nothing");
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
