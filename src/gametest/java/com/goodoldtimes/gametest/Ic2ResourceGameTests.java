package com.goodoldtimes.gametest;

import java.util.List;
import java.util.function.Predicate;

import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.RubberWoodBlock;
import com.goodoldtimes.ic2.TreetapItem;
import com.goodoldtimes.ic2.RubberWoodBlock.Resin;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.clock.ClockTimeMarker;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the IndustrialCraft 2 resources: the treetap, the resin sheet, the rubber tree. */
public class Ic2ResourceGameTests {
	/** The rubber wood or the resin sheet's support under test. */
	private static final BlockPos BLOCK = new BlockPos(3, 1, 3);

	/** A wet hole tapped on its side turns dry, gives 1 to 3 resin and wears the treetap by one. */
	@GameTest
	public void treetapDrainsAWetHole(GameTestHelper helper) {
		helper.setBlock(BLOCK, hole(Resin.WET, Direction.NORTH));
		ItemStack treetap = new ItemStack(Ic2Resources.TREETAP);
		useOn(helper, treetap, BLOCK, Direction.NORTH);
		BlockState state = helper.getBlockState(BLOCK);
		check(helper, state.getValue(RubberWoodBlock.RESIN) == Resin.DRY, "the hole is " + state);
		int resin = resin(helper);
		check(helper, resin >= 1 && resin <= 3, "resin popped out: " + resin);
		check(helper, treetap.getDamageValue() == 1, "treetap damage " + treetap.getDamageValue());
		check(helper, helper.getLevel().getBlockTicks().hasScheduledTick(helper.absolutePos(BLOCK), Ic2Resources.RUBBER_WOOD),
				"no look at the dry hole was scheduled");
		helper.succeed();
	}

	/** On a side with no hole the treetap gets nothing, the hole stays wet, and the tool still wears by one. */
	@GameTest
	public void treetapOnTheWrongSideOnlyWearsTheTool(GameTestHelper helper) {
		helper.setBlock(BLOCK, hole(Resin.WET, Direction.NORTH));
		ItemStack treetap = new ItemStack(Ic2Resources.TREETAP);
		useOn(helper, treetap, BLOCK, Direction.EAST);
		BlockState state = helper.getBlockState(BLOCK);
		check(helper, state.getValue(RubberWoodBlock.RESIN) == Resin.WET, "the hole is " + state);
		check(helper, resin(helper) == 0, "resin popped out: " + resin(helper));
		check(helper, treetap.getDamageValue() == 1, "treetap damage " + treetap.getDamageValue());
		helper.succeed();
	}

	/** A dry hole: 1 in 5 closes it, and apart 1 in 5 gives one resin; here both. */
	@GameTest
	public void treetapOnADryHoleClosesItAndGetsResin(GameTestHelper helper) {
		dryHole(helper, true, true);
	}

	@GameTest
	public void treetapOnADryHoleClosesItWithoutResin(GameTestHelper helper) {
		dryHole(helper, true, false);
	}

	@GameTest
	public void treetapOnADryHoleGetsResinAndLeavesItOpen(GameTestHelper helper) {
		dryHole(helper, false, true);
	}

	@GameTest
	public void treetapOnADryHoleOftenGetsNothing(GameTestHelper helper) {
		dryHole(helper, false, false);
	}

	/**
	 * Taps a dry hole with a random seeded so that the closing roll (first) and the resin roll
	 * (second) come out as asked, and checks the hole and the resin.
	 */
	private static void dryHole(GameTestHelper helper, boolean closes, boolean gives) {
		helper.setBlock(BLOCK, hole(Resin.DRY, Direction.NORTH));
		long seed = seedWhere(random -> (random.nextInt(TreetapItem.CLOSE_CHANCE) == 0) == closes
				&& (random.nextInt(TreetapItem.DRY_RESIN_CHANCE) == 0) == gives);
		TreetapItem.extract(helper.getLevel(), helper.absolutePos(BLOCK), helper.getBlockState(BLOCK), Direction.NORTH, RandomSource.create(seed));
		Resin resin = helper.getBlockState(BLOCK).getValue(RubberWoodBlock.RESIN);
		check(helper, resin == (closes ? Resin.NATURAL : Resin.DRY), "the hole is " + resin);
		check(helper, resin(helper) == (gives ? 1 : 0), "resin popped out: " + resin(helper));
		helper.succeed();
	}

	/** A dry hole refills on one look in 200, on its scheduled tick and on a random tick alike. */
	@GameTest
	public void dryHoleRefillsOnOneLookIn200(GameTestHelper helper) {
		BlockPos absolute = helper.absolutePos(BLOCK);
		long refill = seedWhere(random -> random.nextInt(RubberWoodBlock.REFILL_CHANCE) == 0);
		long stay = seedWhere(random -> random.nextInt(RubberWoodBlock.REFILL_CHANCE) != 0);

		helper.setBlock(BLOCK, hole(Resin.DRY, Direction.NORTH));
		helper.getBlockState(BLOCK).tick(helper.getLevel(), absolute, RandomSource.create(refill));
		check(helper, helper.getBlockState(BLOCK).getValue(RubberWoodBlock.RESIN) == Resin.WET, "scheduled look: " + helper.getBlockState(BLOCK));

		helper.setBlock(BLOCK, hole(Resin.DRY, Direction.NORTH));
		helper.getBlockState(BLOCK).randomTick(helper.getLevel(), absolute, RandomSource.create(refill));
		check(helper, helper.getBlockState(BLOCK).getValue(RubberWoodBlock.RESIN) == Resin.WET, "random look: " + helper.getBlockState(BLOCK));

		helper.setBlock(BLOCK, hole(Resin.DRY, Direction.NORTH));
		helper.getBlockState(BLOCK).tick(helper.getLevel(), absolute, RandomSource.create(stay));
		check(helper, helper.getBlockState(BLOCK).getValue(RubberWoodBlock.RESIN) == Resin.DRY, "missed look: " + helper.getBlockState(BLOCK));
		check(helper, helper.getLevel().getBlockTicks().hasScheduledTick(absolute, Ic2Resources.RUBBER_WOOD), "no next look scheduled");
		helper.succeed();
	}

	/** The first seed whose fresh random passes {@code rolls}. */
	private static long seedWhere(Predicate<RandomSource> rolls) {
		for (long seed = 0; ; seed++) {
			if (rolls.test(RandomSource.create(seed))) {
				return seed;
			}
		}
	}

	/**
	 * Resin used on top of stone lays a sheet; an entity in the sheet keeps 60 % of its horizontal
	 * speed, 85 % of its vertical speed and 75 % of its fall distance; the sheet goes with the stone.
	 */
	@GameTest
	public void resinSheetSlowsAndBreaksWithItsSupport(GameTestHelper helper) {
		helper.setBlock(BLOCK, Blocks.STONE);
		ItemStack resin = new ItemStack(Ic2Resources.STICKY_RESIN, 2);
		useOn(helper, resin, BLOCK, Direction.UP);
		BlockPos sheet = BLOCK.above();
		check(helper, helper.getBlockState(sheet).is(Ic2Resources.RESIN_SHEET), "no sheet: " + helper.getBlockState(sheet));
		check(helper, resin.getCount() == 1, "resin left: " + resin.getCount());

		ItemEntity entity = helper.spawnItem(Items.STONE, Vec3.atBottomCenterOf(sheet));
		entity.setDeltaMovement(1.0, -1.0, 0.5);
		entity.fallDistance = 4.0;
		helper.getBlockState(sheet).entityInside(helper.getLevel(), helper.absolutePos(sheet), entity, InsideBlockEffectApplier.NOOP, false);
		Vec3 speed = entity.getDeltaMovement();
		check(helper, near(speed.x, 0.6) && near(speed.y, -0.85) && near(speed.z, 0.3), "speed in the sheet: " + speed);
		check(helper, near(entity.fallDistance, 3.0), "fall distance in the sheet: " + entity.fallDistance);
		entity.discard();

		helper.setBlock(BLOCK, Blocks.AIR);
		check(helper, helper.getBlockState(sheet).isAir(), "the sheet outlived its support: " + helper.getBlockState(sheet));
		helper.succeed();
	}

	/**
	 * The game itself applies the sheet (QA-resources-01). As in 1.2.5, which called the block for
	 * every cell an entity's box overlapped whatever the block's shape, an entity anywhere in the
	 * sheet's cell is slowed, also above the 2 pixel sheet; one in the cell above is not. Three
	 * floating items move east for one tick: in the sheet, in the sheet's cell above the sheet, and
	 * in the cell above the sheet's; a fourth over bare stone is the reference.
	 */
	@GameTest
	public void resinSheetSlowsWhateverIsInItsCell(GameTestHelper helper) {
		helper.setBlock(BLOCK, Blocks.STONE);
		helper.setBlock(BLOCK.south(3), Blocks.STONE);
		BlockPos sheet = BLOCK.above();
		helper.setBlock(sheet, Ic2Resources.RESIN_SHEET);
		ItemEntity touching = floating(helper, sheet, 0.02);
		ItemEntity aboveSheet = floating(helper, sheet, 0.5);
		ItemEntity cellAbove = floating(helper, sheet, 1.3);
		ItemEntity reference = floating(helper, sheet.south(3), 0.5);
		helper.runAfterDelay(1, () -> {
			double free = reference.getDeltaMovement().x;
			check(helper, free > 0.3, "the reference item stopped: " + free);
			check(helper, near3(touching.getDeltaMovement().x / free, 0.6), "touching the sheet: " + touching.getDeltaMovement().x + " vs " + free);
			check(helper, near3(aboveSheet.getDeltaMovement().x / free, 0.6), "in the cell above the sheet: " + aboveSheet.getDeltaMovement().x + " vs " + free);
			check(helper, near3(cellAbove.getDeltaMovement().x / free, 1.0), "one cell up: " + cellAbove.getDeltaMovement().x + " vs " + free);
			helper.succeed();
		});
	}

	/** A stone item with no gravity at {@code height} over the bottom of {@code cell}, moving east. */
	private static ItemEntity floating(GameTestHelper helper, BlockPos cell, double height) {
		ItemEntity item = helper.spawnItem(Items.STONE, Vec3.atBottomCenterOf(cell).add(0.0, height, 0.0));
		item.setNoGravity(true);
		item.setPickUpDelay(100);
		item.setDeltaMovement(0.4, 0.0, 0.0);
		return item;
	}

	private static boolean near3(double value, double expected) {
		return Math.abs(value - expected) < 1.0E-3;
	}

	/**
	 * Bone meal on a rubber sapling on grass, until it grows: the trunk is 1 to 8 rubber wood that
	 * grew with the tree (natural or a wet hole), with rubber leaves around it.
	 */
	@GameTest
	public void rubberSaplingGrowsATree(GameTestHelper helper) {
		helper.setBlock(BLOCK, Blocks.GRASS_BLOCK);
		BlockPos base = BLOCK.above();
		helper.setBlock(base, Ic2Resources.RUBBER_SAPLING);
		ItemStack boneMeal = new ItemStack(Items.BONE_MEAL, 64);
		for (int i = 0; i < 64 && helper.getBlockState(base).is(Ic2Resources.RUBBER_SAPLING); i++) {
			BoneMealItem.growCrop(boneMeal, helper.getLevel(), helper.absolutePos(base));
		}
		int trunk = 0;
		while (helper.getBlockState(base.above(trunk)).is(Ic2Resources.RUBBER_WOOD)) {
			Resin resin = helper.getBlockState(base.above(trunk)).getValue(RubberWoodBlock.RESIN);
			check(helper, resin == Resin.NATURAL || resin == Resin.WET, "trunk block " + trunk + " is " + resin);
			trunk++;
		}
		check(helper, trunk >= 1 && trunk <= 8, "trunk of " + trunk + " rubber wood; at the base: " + helper.getBlockState(base));
		int leaves = 0;
		for (int dy = 0; dy <= trunk + 3; dy++) {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					if (helper.getBlockState(base.offset(dx, dy, dz)).is(Ic2Resources.RUBBER_LEAVES)) {
						leaves++;
					}
				}
			}
		}
		check(helper, leaves > 0, "no rubber leaves around the trunk");
		// The spike only replaces air: a trunk that reached the test structure's barrier ceiling has none.
		BlockState top = helper.getBlockState(base.above(trunk));
		check(helper, top.is(Ic2Resources.RUBBER_LEAVES) || top.is(Blocks.BARRIER), "no leaf spike on a trunk of " + trunk + ": " + top);
		helper.succeed();
	}

	/**
	 * In a dark shaft with room for a tree, 200 random ticks leave the sapling as it was; grown by
	 * hand there, it does make a tree, so only the light held it.
	 */
	@GameTest(maxTicks = 100)
	public void rubberSaplingWaitsForLight(GameTestHelper helper) {
		BlockPos base = BLOCK.above();
		helper.setBlock(BLOCK, Blocks.GRASS_BLOCK);
		for (int dy = 0; dy < 5; dy++) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				helper.setBlock(base.above(dy).relative(side), Blocks.STONE);
			}
		}
		helper.setBlock(base.above(5), Blocks.STONE);
		helper.setBlock(base, Ic2Resources.RUBBER_SAPLING);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, lightAbove(helper, base) < 9, "light above the sapling: " + lightAbove(helper, base)))
				.thenExecute(() -> {
					BlockPos absolute = helper.absolutePos(base);
					RandomSource random = RandomSource.create(30);
					for (int i = 0; i < 200; i++) {
						helper.getBlockState(base).randomTick(helper.getLevel(), absolute, random);
						check(helper, helper.getBlockState(base).equals(Ic2Resources.RUBBER_SAPLING.defaultBlockState()),
								"tick " + i + " in the dark: " + helper.getBlockState(base));
					}
					Ic2Resources.RUBBER_SAPLING.advanceTree(helper.getLevel(), absolute, helper.getBlockState(base).setValue(SaplingBlock.STAGE, 1), random);
					check(helper, helper.getBlockState(base).is(Ic2Resources.RUBBER_WOOD), "no room for a tree in the shaft");
				})
				.thenSucceed();
	}

	/** Under the open sky with no lamp, 200 random ticks at midnight leave the sapling as it was; at noon it grows. */
	@GameTest(maxTicks = 100)
	public void rubberSaplingUnderTheSkyWaitsForTheDay(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos base = BLOCK.above();
		BlockPos above = helper.absolutePos(base.above());
		helper.setBlock(BLOCK, Blocks.GRASS_BLOCK);
		helper.setBlock(base, Ic2Resources.RUBBER_SAPLING);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, level.getBrightness(LightLayer.SKY, above) >= 9 && level.getBrightness(LightLayer.BLOCK, above) == 0,
						"sky light " + level.getBrightness(LightLayer.SKY, above) + ", block light " + level.getBrightness(LightLayer.BLOCK, above)))
				.thenExecute(() -> {
					RandomSource random = RandomSource.create(30);
					atTime(level, ClockTimeMarkers.MIDNIGHT, () -> {
						check(helper, lightAbove(helper, base) < 9, "light at midnight: " + lightAbove(helper, base));
						for (int i = 0; i < 200; i++) {
							helper.getBlockState(base).randomTick(level, helper.absolutePos(base), random);
							check(helper, helper.getBlockState(base).equals(Ic2Resources.RUBBER_SAPLING.defaultBlockState()),
									"tick " + i + " at midnight: " + helper.getBlockState(base));
						}
					});
					atTime(level, ClockTimeMarkers.NOON, () -> ticksToGrow(helper, base, random));
				})
				.thenSucceed();
	}

	/**
	 * Runs {@code action} with the level's clock at {@code marker} and the sky's light to match, and
	 * puts both back within the same tick: they are everyone's.
	 */
	private static void atTime(ServerLevel level, ResourceKey<ClockTimeMarker> marker, Runnable action) {
		Holder<WorldClock> clock = level.dimensionType().defaultClock().orElseThrow();
		long before = level.clockManager().getInstance(clock).totalTicks();
		level.clockManager().moveToTimeMarker(clock, marker);
		level.environmentAttributes().invalidateTickCache();
		level.updateSkyBrightness();
		try {
			action.run();
		} finally {
			level.clockManager().setTotalTicks(clock, before);
			level.environmentAttributes().invalidateTickCache();
			level.updateSkyBrightness();
		}
	}

	/** In light, 20 saplings one after the other: a random tick grows the whole tree about once in 30, with no stage between. */
	@GameTest(maxTicks = 400)
	public void rubberSaplingGrowsAboutOnceInThirtyTicks(GameTestHelper helper) {
		int saplings = 20;
		BlockPos base = BLOCK.above();
		helper.setBlock(BLOCK, Blocks.GRASS_BLOCK);
		helper.setBlock(base.above().east(), Blocks.GLOWSTONE);
		RandomSource random = RandomSource.create(30);
		int[] ticks = {0};
		GameTestSequence sequence = helper.startSequence();
		for (int i = 0; i < saplings; i++) {
			sequence.thenWaitUntil(() -> check(helper, lightAbove(helper, base) >= 9, "light above the sapling: " + lightAbove(helper, base)))
					.thenExecute(() -> {
						ticks[0] += ticksToGrow(helper, base, random);
						clearTree(helper, base);
					});
		}
		sequence.thenExecute(() -> {
			double mean = ticks[0] / (double) saplings;
			check(helper, mean > 15 && mean < 60, "a tree every " + mean + " random ticks");
		}).thenSucceed();
	}

	/** Random ticks a new rubber sapling at {@code base} takes to become a tree. */
	private static int ticksToGrow(GameTestHelper helper, BlockPos base, RandomSource random) {
		helper.setBlock(base, Ic2Resources.RUBBER_SAPLING);
		int ticks = 0;
		while (!helper.getBlockState(base).is(Ic2Resources.RUBBER_WOOD)) {
			check(helper, helper.getBlockState(base).equals(Ic2Resources.RUBBER_SAPLING.defaultBlockState()), "a stage between: " + helper.getBlockState(base));
			check(helper, ticks < 1000, "no tree after 1000 random ticks");
			helper.getBlockState(base).randomTick(helper.getLevel(), helper.absolutePos(base), random);
			ticks++;
		}
		return ticks;
	}

	/** Takes away the rubber wood and leaves over {@code base}. */
	private static void clearTree(GameTestHelper helper, BlockPos base) {
		for (BlockPos pos : BlockPos.betweenClosed(base.offset(-2, 0, -2), base.offset(2, 12, 2))) {
			BlockState state = helper.getBlockState(pos);
			if (state.is(Ic2Resources.RUBBER_WOOD) || state.is(Ic2Resources.RUBBER_LEAVES)) {
				helper.setBlock(pos, Blocks.AIR);
			}
		}
	}

	/** The light the sapling at {@code base} reads: above it, the night counted. */
	private static int lightAbove(GameTestHelper helper, BlockPos base) {
		return helper.getLevel().getRawBrightness(helper.absolutePos(base.above()), helper.getLevel().getSkyDarken());
	}

	/** The fire's odds of 1.95b: rubber wood 4 to catch and 20 to burn away, rubber leaves 30 and 20. */
	@GameTest
	public void rubberBurnOdds(GameTestHelper helper) {
		burnOdds(helper, Ic2Resources.RUBBER_WOOD, 4, 20);
		burnOdds(helper, Ic2Resources.RUBBER_LEAVES, 30, 20);
		helper.succeed();
	}

	private static void burnOdds(GameTestHelper helper, Block block, int ignite, int burn) {
		FlammableBlockRegistry.Entry entry = FlammableBlockRegistry.getDefaultInstance().get(block);
		check(helper, entry.getIgniteOdds() == ignite && entry.getBurnOdds() == burn,
				block + " burns with " + entry.getIgniteOdds() + "/" + entry.getBurnOdds());
	}

	private static BlockState hole(Resin resin, Direction side) {
		return Ic2Resources.RUBBER_WOOD.defaultBlockState().setValue(RubberWoodBlock.RESIN, resin).setValue(RubberWoodBlock.FACING, side);
	}

	/** A survival player uses {@code stack} on face {@code face} of {@code pos}. */
	private static void useOn(GameTestHelper helper, ItemStack stack, BlockPos pos, Direction face) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos absolute = helper.absolutePos(pos);
		Vec3 hit = Vec3.atCenterOf(absolute).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
		stack.getItem().useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack,
				new BlockHitResult(hit, face, absolute, false)));
	}

	/** Sticky resin lying around {@link #BLOCK}. */
	private static int resin(GameTestHelper helper) {
		List<ItemEntity> items = helper.getEntities(EntityTypes.ITEM, BLOCK, 2.0);
		return items.stream().map(ItemEntity::getItem).filter(stack -> stack.is(Ic2Resources.STICKY_RESIN)).mapToInt(ItemStack::getCount).sum();
	}

	private static boolean near(double value, double expected) {
		return Math.abs(value - expected) < 1.0E-6;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
