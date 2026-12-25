package com.goodoldtimes.gametest;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.stream.IntStream;

import com.goodoldtimes.ee2.CollectorBlockEntity;
import com.goodoldtimes.ee2.Ee2Devices;
import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.Ee2Energy;
import com.goodoldtimes.ee2.Ee2Passive;
import com.goodoldtimes.ee2.Ee2Pedestal;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.Ee2Rings;
import com.goodoldtimes.ee2.LootBallEntity;
import com.goodoldtimes.ee2.LootBallItem;
import com.goodoldtimes.ee2.energy.CollectorRule;
import com.goodoldtimes.ee2.energy.EnergySlots;
import com.goodoldtimes.ee2.energy.EnergyStack;
import com.goodoldtimes.ee2.energy.TimeFactor;
import com.goodoldtimes.ee2.energy.TimeFactorRule;
import com.goodoldtimes.ee2.pedestal.PedestalBlockEntity;
import com.goodoldtimes.ee2.pedestal.effect.StormEffect;
import com.goodoldtimes.ee2.ring.GrimArrowEntity;
import com.goodoldtimes.gametest.Ee2RingGameTests.Weather;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of the effects on the pedestal of Equivalent Exchange 2. Each runs its pedestal by hand, all in one tick
 * of the game, so that no creature moves meanwhile and nothing acts on the tests beside, which also share the weather and
 * the time factor.
 */
public class Ee2PedestalEffectGameTests {
	private static final BlockPos PEDESTAL = new BlockPos(3, 1, 3);
	/** The effects reach 10 blocks; the structures of other tests stay out of it. */
	private static final int PADDING = 16;
	/** Run once, at the end of the next tick of the Overworld, before and after every other listener. */
	private static final Queue<Runnable> BEFORE_END_OF_TICK = new ArrayDeque<>();
	private static final Queue<Runnable> AFTER_END_OF_TICK = new ArrayDeque<>();

	static {
		Identifier before = Identifier.fromNamespaceAndPath("good-old-times-gametest", "before");
		Identifier after = Identifier.fromNamespaceAndPath("good-old-times-gametest", "after");
		ServerTickEvents.END_LEVEL_TICK.addPhaseOrdering(before, Event.DEFAULT_PHASE);
		ServerTickEvents.END_LEVEL_TICK.addPhaseOrdering(Event.DEFAULT_PHASE, after);
		ServerTickEvents.END_LEVEL_TICK.register(before, level -> runAll(level, BEFORE_END_OF_TICK));
		ServerTickEvents.END_LEVEL_TICK.register(after, level -> runAll(level, AFTER_END_OF_TICK));
	}

	private static void runAll(ServerLevel level, Queue<Runnable> steps) {
		while (level.dimension() == Level.OVERWORLD && !steps.isEmpty()) {
			steps.remove().run();
		}
	}

	// Attraction.

	/** A creature is pulled 1.4 and 1.2 times the limit of 0.1, an item 1.2 times and a loot ball twice; players are not. */
	@GameTest(padding = PADDING)
	public void theBandPullsCreaturesItemsAndLootBalls(GameTestHelper helper) {
		inWorld(helper, (player, things) -> {
			Mob zombie = still(helper, things, EntityTypes.ZOMBIE, new Vec3(6.5, 1.5, 3.5));
			Mob cow = still(helper, things, EntityTypes.COW, new Vec3(3.5, 4.5, 3.5));
			Mob far = still(helper, things, EntityTypes.COW, new Vec3(3.5, 1.5, 9.75));
			ItemEntity item = drop(helper, things, new Vec3(0.5, 1.5, 3.5), new ItemStack(Items.APPLE));
			LootBallEntity ball = ball(helper, things, new Vec3(3.5, 1.5, 6.5), new ItemStack(Items.APPLE));
			player.setDeltaMovement(Vec3.ZERO);
			PedestalBlockEntity pedestal = switchedOn(helper, player, Ee2Passive.BLACK_HOLE_BAND);
			run(helper, pedestal, 1);
			moves(helper, zombie, new Vec3(-0.14, 0.0, 0.0));
			moves(helper, cow, new Vec3(0.0, -0.12, 0.0));
			moves(helper, far, Vec3.ZERO);
			moves(helper, item, new Vec3(0.12, 0.0, 0.0));
			moves(helper, ball, new Vec3(0.0, 0.0, -0.24));
			moves(helper, player, Vec3.ZERO);
		});
	}

	/**
	 * Two dropped stacks at once on a chest with room for 2 of them: the count stays right, only equal components stack,
	 * and a second chest is not tried.
	 */
	@GameTest(padding = PADDING)
	public void theBandFillsTheFirstChestItemByItem(GameTestHelper helper) {
		inWorld(helper, (player, things) -> {
			ChestBlockEntity above = chest(helper, PEDESTAL.above());
			ChestBlockEntity beside = chest(helper, PEDESTAL.east());
			for (int slot = 0; slot < above.getContainerSize(); slot++) {
				above.setItem(slot, new ItemStack(Items.STONE, 64));
			}
			above.setItem(5, named(62));
			ItemEntity one = drop(helper, things, new Vec3(3.5, 1.5, 3.5), named(3));
			ItemEntity two = drop(helper, things, new Vec3(3.5, 1.5, 3.5), named(3));
			ItemEntity plain = drop(helper, things, new Vec3(3.5, 1.5, 3.5), new ItemStack(Items.DIAMOND));
			PedestalBlockEntity pedestal = switchedOn(helper, player, Ee2Passive.BLACK_HOLE_BAND);
			run(helper, pedestal, 2);
			int left = (one.isRemoved() ? 0 : one.getItem().getCount()) + (two.isRemoved() ? 0 : two.getItem().getCount());
			check(helper, ItemStack.matches(above.getItem(5), named(64)) && left == 4, "in the chest " + above.getItem(5) + ", outside " + left);
			check(helper, !plain.isRemoved() && plain.getItem().getCount() == 1, "a plain diamond went in");
			check(helper, beside.isEmpty(), "the second chest was used");
			above.setItem(9, ItemStack.EMPTY);
			above.setItem(10, ItemStack.EMPTY);
			run(helper, pedestal, 1);
			check(helper, one.isRemoved() && two.isRemoved() && plain.isRemoved(), "with room, something stays outside");
			check(helper, count(above, Items.DIAMOND) == 69, "in the chest " + count(above, Items.DIAMOND) + " diamonds");
		});
	}

	/** A ball lying as an item goes in closed; the entity is emptied, whole stacks only. Without a chest both stay. */
	@GameTest(padding = PADDING)
	public void theBandEmptiesTheBallButNotTheItem(GameTestHelper helper) {
		inWorld(helper, (player, things) -> {
			ItemStack closed = LootBallItem.of(List.of(new ItemStack(Items.EMERALD, 7)));
			ItemEntity item = drop(helper, things, new Vec3(3.5, 1.5, 3.5), closed.copy());
			LootBallEntity ball = ball(helper, things, new Vec3(3.5, 1.5, 3.5), new ItemStack(Items.STONE, 10), new ItemStack(Items.APPLE, 5));
			PedestalBlockEntity pedestal = switchedOn(helper, player, Ee2Passive.BLACK_HOLE_BAND);
			run(helper, pedestal, 1);
			check(helper, !item.isRemoved() && !ball.isRemoved() && ball.items().size() == 2, "taken without a chest");
			ChestBlockEntity chest = chest(helper, PEDESTAL.north());
			for (int slot = 2; slot < chest.getContainerSize(); slot++) {
				chest.setItem(slot, new ItemStack(Items.STONE, 60));
			}
			run(helper, pedestal, 1);
			check(helper, chest.getItem(0).is(Items.STONE) && chest.getItem(0).getCount() == 10, "a ball's stack was split: " + chest.getItem(0));
			check(helper, chest.getItem(1).is(Items.APPLE) && ball.isRemoved(), "the ball kept " + ball.items());
			check(helper, !item.isRemoved(), "the closed ball went into a full chest");
			chest.setItem(0, ItemStack.EMPTY);
			run(helper, pedestal, 1);
			check(helper, item.isRemoved() && ItemStack.matches(chest.getItem(0), closed), "the ball in the chest: " + chest.getItem(0));
		});
	}

	// Repair and healing.

	/** Every 2 ticks, one point off what is carried and none off what is worn; of two players only one is served. */
	@GameTest(padding = PADDING)
	public void theTalismanRepairsWhatOnePlayerCarries(GameTestHelper helper) {
		inWorld(helper, (player, things) -> {
			ItemStack pick = worn(Items.IRON_PICKAXE);
			ItemStack sword = worn(Items.IRON_SWORD);
			ItemStack helmet = worn(Items.IRON_HELMET);
			player.getInventory().setItem(3, pick);
			player.getInventory().setItem(30, sword);
			player.setItemSlot(EquipmentSlot.HEAD, helmet);
			PedestalBlockEntity pedestal = switchedOn(helper, player, Ee2Passive.TALISMAN_OF_REPAIR);
			run(helper, pedestal, 2);
			check(helper, pick.getDamageValue() == 50, "repaired after 2 ticks");
			run(helper, pedestal, 5);
			check(helper, pick.getDamageValue() == 47 && sword.getDamageValue() == 47, "after 7 ticks " + pick.getDamageValue() + ", " + sword.getDamageValue());
			check(helper, helmet.getDamageValue() == 50, "the helmet is at " + helmet.getDamageValue());

			ServerPlayer second = join(helper);
			try {
				ItemStack other = worn(Items.IRON_PICKAXE);
				second.getInventory().setItem(3, other);
				run(helper, pedestal, 10);
				int one = 47 - pick.getDamageValue();
				int two = 50 - other.getDamageValue();
				check(helper, Math.min(one, two) == 0 && Math.max(one, two) >= 9, "two players in 10 ticks: " + one + " and " + two);
			} finally {
				leave(second);
			}
		});
	}

	/** One point at the 21st tick, then every 20. */
	@GameTest(padding = PADDING)
	public void theSoulStoneHealsEveryTwentyTicks(GameTestHelper helper) {
		inWorld(helper, (player, things) -> {
			player.setHealth(10.0F);
			PedestalBlockEntity pedestal = switchedOn(helper, player, Ee2Devices.SOUL_STONE);
			List<Float> health = new ArrayList<>();
			for (int ticks : new int[] {20, 1, 19, 1}) {
				run(helper, pedestal, ticks);
				health.add(player.getHealth());
			}
			check(helper, health.equals(List.of(10.0F, 11.0F, 11.0F, 12.0F)), "after 20, 21, 40 and 41 ticks: " + health);
		});
	}

	// Ignition and zero.

	/** Monsters only, for 3 points and 40 seconds; no block burns. */
	@GameTest(padding = PADDING)
	public void theRingOfIgnitionBurnsMonsters(GameTestHelper helper) {
		inWorld(helper, (player, things) -> {
			// A creeper wears no armour. All ticks fall in one, so it is hurt only once.
			Mob creeper = still(helper, things, EntityTypes.CREEPER, new Vec3(6.5, 2.0, 3.5));
			Mob cow = still(helper, things, EntityTypes.COW, new Vec3(1.5, 2.0, 3.5));
			helper.setBlock(new BlockPos(5, 1, 5), Blocks.NETHERRACK);
			PedestalBlockEntity pedestal = switchedOn(helper, player, Ee2Elements.RING_OF_IGNITION);
			run(helper, pedestal, 100);
			check(helper, creeper.getHealth() == 17.0F && creeper.getRemainingFireTicks() == 800,
					"the creeper has " + creeper.getHealth() + " and burns for " + creeper.getRemainingFireTicks());
			check(helper, cow.getHealth() == cow.getMaxHealth() && cow.getRemainingFireTicks() <= 0, "the cow burns");
			for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(7, 7, 7))) {
				check(helper, !helper.getBlockState(pos).is(Blocks.FIRE), "fire at " + pos);
			}
		});
	}

	/** It switches on, does nothing, and can be switched again at once. */
	@GameTest(padding = PADDING)
	public void theZeroRingDoesNothing(GameTestHelper helper) {
		inWorld(helper, (player, things) -> {
			Mob zombie = still(helper, things, EntityTypes.ZOMBIE, new Vec3(5.5, 2.0, 3.5));
			zombie.setDeltaMovement(0.5, 0.0, 0.5);
			for (int x = 4; x <= 6; x++) {
				helper.setBlock(new BlockPos(x, 0, 5), Blocks.STONE);
				helper.getLevel().setBlock(helper.absolutePos(new BlockPos(x, 1, 5)), Blocks.WATER.defaultBlockState(), 18);
			}
			PedestalBlockEntity pedestal = switchedOn(helper, player, Ee2Elements.ZERO_RING);
			run(helper, pedestal, 1);
			pedestal.activate(player);
			check(helper, !pedestal.isActivated(), "it waits after it goes on");
			run(helper, pedestal, 1);
			pedestal.activate(player);
			check(helper, pedestal.isActivated(), "it waits after it goes off");
			run(helper, pedestal, 60);
			moves(helper, zombie, new Vec3(0.5, 0.0, 0.5));
			for (int x = 4; x <= 6; x++) {
				check(helper, helper.getBlockState(new BlockPos(x, 1, 5)).is(Blocks.WATER), "the water froze");
				helper.getLevel().setBlock(helper.absolutePos(new BlockPos(x, 1, 5)), Blocks.AIR.defaultBlockState(), 18);
			}
		});
	}

	// Archangel's Smite.

	/** One arrow for each creature, not for players: ticks 37 to 40, then 76 to 79. */
	@GameTest(padding = PADDING)
	public void theArchangelShootsInFourTicksOfThirtyNine(GameTestHelper helper) {
		inWorld(helper, (player, things) -> {
			still(helper, things, EntityTypes.ZOMBIE, new Vec3(6.5, 2.0, 3.5));
			still(helper, things, EntityTypes.COW, new Vec3(1.5, 2.0, 3.5));
			things.add(helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(3.5, 2.0, 6.5)));
			PedestalBlockEntity pedestal = switchedOn(helper, player, Ee2Rings.ARCHANGELS_SMITE);
			List<Integer> shooting = new ArrayList<>();
			for (int tick = 1; tick <= 80; tick++) {
				run(helper, pedestal, 1);
				List<GrimArrowEntity> arrows = helper.getLevel().getEntitiesOfClass(GrimArrowEntity.class, helper.getBounds().inflate(4.0));
				arrows.forEach(Entity::discard);
				if (!arrows.isEmpty()) {
					shooting.add(tick);
					check(helper, arrows.size() == 2, arrows.size() + " arrows for 2 creatures");
					check(helper, arrows.getFirst().getOwner() == player, "shot by " + arrows.getFirst().getOwner());
					Vec3 from = helper.absoluteVec(new Vec3(3.0, 3.5, 3.0));
					check(helper, arrows.getFirst().position().distanceTo(from) < 1e-6, "shot from " + arrows.getFirst().position());
				}
			}
			List<Integer> expected = IntStream.concat(IntStream.rangeClosed(37, 40), IntStream.rangeClosed(76, 79)).boxed().toList();
			check(helper, shooting.equals(expected), "it shoots in the ticks " + shooting);
			leave(player);
			run(helper, pedestal, 45);
			check(helper, helper.getLevel().getEntitiesOfClass(GrimArrowEntity.class, helper.getBounds().inflate(4.0)).isEmpty(), "it shoots for nobody");
		});
	}

	/** Redstone does not switch it, while a click does; the ring of ignition beside the same signal obeys it. */
	@GameTest(padding = PADDING)
	public void redstoneDoesNotSwitchTheArchangel(GameTestHelper helper) {
		inWorld(helper, (player, things) -> {
			PedestalBlockEntity pedestal = pedestal(helper, PEDESTAL, Ee2Rings.ARCHANGELS_SMITE);
			helper.setBlock(PEDESTAL.east(), Blocks.REDSTONE_BLOCK);
			check(helper, !pedestal.isActivated(), "redstone switched it on");
			BlockPos pos = helper.absolutePos(PEDESTAL);
			player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
			check(helper, pedestal.isActivated(), "a click did not switch it on");
			run(helper, pedestal, 25);
			helper.setBlock(PEDESTAL.west(), Blocks.STONE);
			check(helper, pedestal.isActivated(), "redstone switched it off");
			pedestal.setItem(0, new ItemStack(Ee2Elements.RING_OF_IGNITION));
			helper.setBlock(PEDESTAL.west(), Blocks.AIR);
			check(helper, pedestal.isActivated(), "the signal does not reach the pedestal");
		});
	}

	// Weather.

	/** Rain for 6000 ticks, or 6000 more; it goes off by itself after 60 ticks, and at once when it comes back with the world. */
	@GameTest(padding = PADDING)
	public void theEvertideBringsRainAndGoesOff(GameTestHelper helper) {
		Weather before = new Weather(helper);
		try {
			inWorld(helper, (player, things) -> {
				WeatherData weather = helper.getLevel().getWeatherData();
				weather.setRaining(false);
				weather.setClearWeatherTime(500);
				PedestalBlockEntity pedestal = switchedOn(helper, player, Ee2Elements.EVERTIDE_AMULET);
				run(helper, pedestal, 60);
				check(helper, weather.isRaining() && weather.getRainTime() == 6000 && weather.getClearWeatherTime() == 0, "rain for " + weather.getRainTime());
				check(helper, pedestal.isActivated(), "off before the wait is over");
				run(helper, pedestal, 1);
				check(helper, !pedestal.isActivated(), "still on after 61 ticks");
				pedestal.activate(player);
				run(helper, pedestal, 1);
				check(helper, weather.getRainTime() == 12000, "with rain already, " + weather.getRainTime());
				PedestalBlockEntity loaded = reload(helper, pedestal);
				check(helper, loaded.isActivated(), "it came back off");
				run(helper, loaded, 1);
				check(helper, !loaded.isActivated() && weather.getRainTime() == 12000, "back with the world, on " + loaded.isActivated() + ", rain " + weather.getRainTime());
			});
		} finally {
			before.restore();
		}
	}

	@GameTest(padding = PADDING)
	public void theVolcaniteClearsTheSky(GameTestHelper helper) {
		Weather before = new Weather(helper);
		try {
			inWorld(helper, (player, things) -> {
				WeatherData weather = helper.getLevel().getWeatherData();
				weather.setRaining(true);
				weather.setRainTime(700);
				weather.setThundering(true);
				weather.setThunderTime(700);
				PedestalBlockEntity pedestal = switchedOn(helper, player, Ee2Elements.VOLCANITE_AMULET);
				run(helper, pedestal, 60);
				check(helper, !weather.isRaining() && !weather.isThundering() && weather.getRainTime() == 0 && weather.getThunderTime() == 0, "the weather stays");
				check(helper, pedestal.isActivated(), "off before the wait is over");
				run(helper, pedestal, 1);
				check(helper, !pedestal.isActivated(), "still on after 61 ticks");
			});
		} finally {
			before.restore();
		}
	}

	/** One bolt on a monster in fine weather, 2 or 3 in rain, 2 to 4 in a storm; the loose ones fall at the corner 5 blocks away. */
	@GameTest(padding = PADDING, skyAccess = true)
	public void theGaleStrikesMoreInBadWeather(GameTestHelper helper) {
		Weather before = new Weather(helper);
		BlockPos corner = PEDESTAL.offset(-5, 5, -5);
		try {
			inWorld(helper, (player, things) -> {
				WeatherData weather = helper.getLevel().getWeatherData();
				Mob zombie = still(helper, things, EntityTypes.ZOMBIE, new Vec3(6.5, 2.0, 3.5));
				still(helper, things, EntityTypes.COW, new Vec3(1.5, 2.0, 3.5));
				helper.setBlock(corner, Blocks.STONE);
				PedestalBlockEntity pedestal = switchedOn(helper, player, Ee2Elements.SWIFTWOLFS_RENDING_GALE);
				Vec3 loose = Vec3.atLowerCornerOf(helper.absolutePos(corner));
				int looseBolts = 0;
				List<Set<Integer>> seen = new ArrayList<>();
				for (int sky = 0; sky < 3; sky++) {
					weather.setRaining(sky > 0);
					weather.setThundering(sky > 1);
					Set<Integer> together = new TreeSet<>();
					for (int tick = 0; tick < 6000; tick++) {
						run(helper, pedestal, 1);
						List<LightningBolt> bolts = helper.getLevel().getEntitiesOfClass(LightningBolt.class, helper.getBounds().inflate(12.0));
						bolts.forEach(Entity::discard);
						int onZombie = (int) bolts.stream().filter(bolt -> bolt.position().equals(zombie.position())).count();
						int onCorner = (int) bolts.stream().filter(bolt -> bolt.position().equals(loose)).count();
						check(helper, onZombie + onCorner == bolts.size(), "a bolt fell elsewhere, not at " + loose);
						looseBolts += onCorner;
						if (onZombie > 0) {
							together.add(onZombie);
						}
					}
					seen.add(together);
				}
				check(helper, seen.equals(List.of(Set.of(1), Set.of(2, 3), Set.of(2, 3, 4))), "bolts at once: " + seen);
				check(helper, looseBolts > 0, "no loose bolt in 18000 ticks");
			});
		} finally {
			helper.setBlock(corner, Blocks.AIR);
			before.restore();
		}
	}

	/** With every column around empty nothing is struck; the first block found is. In a chunk far from any test, emptied for this. */
	@GameTest(dimension = "minecraft:the_end")
	public void theLooseBoltNeedsABlock(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos over = new BlockPos(600, 60, 8);
		level.getChunkAt(over);
		check(helper, level.hasChunkAt(over), "the chunk is not there");
		check(helper, over.offset(-5, 0, -5).equals(StormEffect.looseTarget(level, over).atY(over.getY())), "over the ground it strikes " + StormEffect.looseTarget(level, over));
		for (BlockPos pos : BlockPos.betweenClosed(over.offset(-5, 0, -5).atY(level.getMinY()), over.offset(5, 0, 5))) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
		check(helper, StormEffect.looseTarget(level, over) == null, "over nothing it strikes " + StormEffect.looseTarget(level, over));
		BlockPos only = over.offset(2, 10, -1);
		level.setBlockAndUpdate(only, Blocks.STONE.defaultBlockState());
		BlockPos struck = StormEffect.looseTarget(level, over);
		level.setBlockAndUpdate(only, Blocks.AIR.defaultBlockState());
		check(helper, only.equals(struck), "it strikes " + struck);
		helper.succeed();
	}

	// Harvest.

	@GameTest(padding = PADDING)
	public void theHarvestBandReapsAroundThePedestal(GameTestHelper helper) {
		inWorld(helper, (player, things) -> {
			BlockPos near = PEDESTAL.offset(3, 0, 0);
			BlockPos wheat = PEDESTAL.offset(0, 0, 3);
			helper.setBlock(near.below(), Blocks.GRASS_BLOCK);
			helper.setBlock(near, Blocks.DANDELION);
			helper.setBlock(wheat.below(), Blocks.FARMLAND);
			helper.setBlock(wheat, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE));
			PedestalBlockEntity pedestal = pedestal(helper, PEDESTAL, Ee2Rings.HARVEST_GODDESS_BAND);
			run(helper, pedestal, 1);
			check(helper, helper.getBlockState(near).is(Blocks.DANDELION), "it reaps while switched off");
			pedestal.activate(player);
			run(helper, pedestal, 1);
			check(helper, helper.getBlockState(near).isAir() && helper.getBlockState(wheat).isAir(), "not reaped");
			int crops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).stream()
					.filter(item -> item.getItem().is(Items.WHEAT) || item.getItem().is(Items.DANDELION)).mapToInt(item -> item.getItem().getCount()).sum();
			check(helper, crops >= 2, "dropped " + crops);
		});
	}

	// The watch and the time factor.

	/** Sideways by 257 and a fall by 1.034, once; what rises, items and players are left alone. */
	@GameTest(padding = PADDING)
	public void theWatchSlowsWhatMoves(GameTestHelper helper) {
		inWorld(helper, (player, things) -> {
			Mob falling = still(helper, things, EntityTypes.COW, new Vec3(6.5, 2.0, 3.5));
			Mob rising = still(helper, things, EntityTypes.COW, new Vec3(1.5, 2.0, 3.5));
			ItemEntity item = drop(helper, things, new Vec3(3.5, 3.5, 6.5), new ItemStack(Items.APPLE));
			for (Entity entity : List.of(falling, item, player)) {
				entity.setDeltaMovement(0.5, -0.5, 0.25);
			}
			rising.setDeltaMovement(0.5, 0.5, 0.25);
			PedestalBlockEntity pedestal = switchedOn(helper, player, Ee2Devices.WATCH_OF_FLOWING_TIME);
			run(helper, pedestal, 1);
			moves(helper, falling, new Vec3(0.5 / 257, -0.5 / 1.034, 0.25 / 257));
			moves(helper, rising, new Vec3(0.5 / 257, 0.5, 0.25 / 257));
			moves(helper, item, new Vec3(0.5, -0.5, 0.25));
			moves(helper, player, new Vec3(0.5, -0.5, 0.25));
		});
	}

	/**
	 * Two on: 0.81. The first off: 1, because the second is past the size. A third on fills the gap: 0.81. One broken goes.
	 * Twenty-five: the floor of 0.1.
	 */
	@GameTest(padding = PADDING)
	public void theTimeFactorCountsThePedestals(GameTestHelper helper) {
		inWorld(helper, (player, things) -> {
			TimeFactor.setWatches(helper.getLevel(), 0);
			factor(helper, 1.0, "with none");
			PedestalBlockEntity first = watch(helper, player, new BlockPos(1, 1, 1));
			PedestalBlockEntity second = watch(helper, player, new BlockPos(2, 1, 1));
			factor(helper, 0.81, "with two");
			switchOff(helper, player, first);
			factor(helper, 1.0, "with the first off");
			watch(helper, player, new BlockPos(3, 1, 1));
			factor(helper, 0.81, "with a third");
			switchOff(helper, player, second);
			factor(helper, 0.9, "with the second off");
			helper.destroyBlock(new BlockPos(3, 1, 1));
			factor(helper, 1.0, "with the last one broken");

			List<PedestalBlockEntity> many = new ArrayList<>();
			for (int i = 0; i < 25; i++) {
				many.add(watch(helper, player, new BlockPos(1 + i % 5, 3, 1 + i / 5)));
			}
			factor(helper, 0.1, "with twenty-five");
			// The last ones first, so that no gap hides an entry from the walk.
			for (PedestalBlockEntity pedestal : many.reversed()) {
				switchOff(helper, player, pedestal);
			}
			factor(helper, 1.0, "with all off");
		});
	}

	/** One in a chunk that is not loaded stays and counts, and is not loaded for it; once the chunk is there without a pedestal it goes. */
	@GameTest(padding = PADDING)
	public void aPedestalInAnUnloadedChunkCounts(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		TimeFactor.setWatches(level, 0);
		BlockPos far = helper.absolutePos(PEDESTAL).offset(20_000, 0, 20_000);
		check(helper, !level.hasChunkAt(far), "the chunk is loaded");
		TimeFactor.pedestalOn(level, far);
		TimeFactor.validate(level);
		float kept = TimeFactor.of(level);
		boolean loaded = level.hasChunkAt(far);
		level.getChunkAt(far);
		check(helper, close(kept, 0.9) && !loaded, "factor " + 1 / kept + ", loaded " + loaded);
		factor(helper, 1.0, "in a loaded chunk with no pedestal");
		helper.succeed();
	}

	/**
	 * The collector makes what its rule makes at 0.9. After a server stop nothing is left for the next world, and the
	 * pedestal, saved and loaded, counts again from its first tick. In the End, where no other test reads what the stop
	 * makes the whole mod forget.
	 */
	@GameTest(padding = PADDING, dimension = "minecraft:the_end")
	public void theWatchHurriesACollectorAlsoAfterAReload(GameTestHelper helper) {
		inWorld(helper, (player, things) -> {
			ServerLevel level = helper.getLevel();
			TimeFactor.setWatches(level, 0);
			BlockPos place = new BlockPos(6, 1, 6);
			helper.setBlock(place, Ee2Energy.ENERGY_COLLECTOR_MK3);
			CollectorBlockEntity collector = helper.getBlockEntity(place, CollectorBlockEntity.class);
			int plain = made(helper, collector, 1.0F);
			PedestalBlockEntity pedestal = watch(helper, player, PEDESTAL);
			int hurried = made(helper, collector, 0.9F);
			check(helper, hurried > plain, "at 0.9 it makes " + hurried + ", without the watch " + plain);

			ServerLifecycleEvents.SERVER_STOPPED.invoker().onServerStopped(level.getServer());
			ServerLifecycleEvents.SERVER_STARTED.invoker().onServerStarted(level.getServer());
			check(helper, pedestal.isActivated(), "the pedestal is off");
			factor(helper, 1.0, "after the server stopped");

			PedestalBlockEntity loaded = reload(helper, pedestal);
			CollectorBlockEntity again = new CollectorBlockEntity(collector.getBlockPos(), collector.getBlockState());
			load(helper, again, collector.saveWithFullMetadata(level.registryAccess()));
			check(helper, again.store() == collector.store(), "the collector came back with " + again.store());
			factor(helper, 1.0, "before the first tick");
			run(helper, loaded, 1);
			made(helper, again, 0.9F);
			run(helper, loaded, 20);
			switchOff(helper, player, loaded);
			factor(helper, 1.0, "switched off");
		});
	}

	/**
	 * The end of the tick forgets a pedestal that was switched off without a word: switched on again behind its back, it
	 * does not count. It counts right before the mod's own listeners of that event and is looked at right after them, so
	 * nothing else, as a server stop told by another test, can have forgotten it.
	 */
	@GameTest(padding = PADDING)
	public void theEndOfTheTickForgetsAPedestal(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = join(helper);
		PedestalBlockEntity pedestal = pedestal(helper, PEDESTAL, Ee2Devices.WATCH_OF_FLOWING_TIME);
		CompoundTag[] on = new CompoundTag[1];
		float[] factors = new float[2];
		BEFORE_END_OF_TICK.add(() -> {
			TimeFactor.setWatches(level, 0);
			pedestal.activate(player);
			run(helper, pedestal, 1);
			factors[0] = TimeFactor.of(level);
			on[0] = pedestal.saveWithFullMetadata(level.registryAccess());
			pedestal.clearContent();
			pedestal.setChanged();
		});
		AFTER_END_OF_TICK.add(() -> {
			boolean off = !pedestal.isActivated();
			PedestalBlockEntity back = new PedestalBlockEntity(pedestal.getBlockPos(), pedestal.getBlockState());
			load(helper, back, on[0]);
			factors[1] = off && back.isActivated() ? TimeFactor.of(level) : Float.NaN;
			back.clearContent();
			back.setChanged();
		});
		helper.runAfterDelay(2, () -> {
			leave(player);
			check(helper, close(factors[0], 0.9), "before the end of the tick the factor is " + 1 / factors[0]);
			check(helper, close(factors[1], 1.0), "after it the factor is " + 1 / factors[1]);
			helper.succeed();
		});
	}

	// Helpers.

	/** A pedestal with the watch, switched on, after its first tick. */
	private static PedestalBlockEntity watch(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		PedestalBlockEntity pedestal = pedestal(helper, pos, Ee2Devices.WATCH_OF_FLOWING_TIME);
		pedestal.activate(player);
		run(helper, pedestal, 1);
		return pedestal;
	}

	private static void switchOff(GameTestHelper helper, ServerPlayer player, PedestalBlockEntity pedestal) {
		run(helper, pedestal, 20);
		pedestal.activate(player);
		check(helper, !pedestal.isActivated(), "not switched off");
		run(helper, pedestal, 1);
	}

	private static void factor(GameTestHelper helper, double expected, String when) {
		float reciprocal = TimeFactor.of(helper.getLevel());
		check(helper, close(reciprocal, expected), when + " the factor is " + 1 / reciprocal + ", not " + expected);
	}

	/** Whether the reciprocal is that of {@code factor}. */
	private static boolean close(float reciprocal, double factor) {
		return Math.abs(reciprocal * factor - 1.0) < 1e-5;
	}

	/** What the collector makes in one tick, which must be what its rule makes of the same light at {@code factor}. */
	private static int made(GameTestHelper helper, CollectorBlockEntity collector, float factor) {
		int before = collector.store();
		run(helper, collector, 1);
		int made = collector.store() - before;
		EnergyStack[] items = new EnergyStack[collector.collectorLevel().slots()];
		CollectorRule rule = new CollectorRule(collector.collectorLevel(), new EnergySlots() {
			@Override
			public EnergyStack get(int slot) {
				return items[slot];
			}

			@Override
			public void set(int slot, EnergyStack stack) {
				items[slot] = stack;
			}
		}, side -> null, null, null);
		// In the End a collector sees only the light of blocks.
		rule.tick(helper.getLevel().getBrightness(LightLayer.BLOCK, collector.getBlockPos().above()), false, TimeFactorRule.reciprocal(factor));
		check(helper, made == rule.store() && made > 0, "it made " + made + ", the rule " + rule.store());
		return made;
	}

	/** Saved, and loaded in its place. */
	private static PedestalBlockEntity reload(GameTestHelper helper, PedestalBlockEntity pedestal) {
		PedestalBlockEntity loaded = new PedestalBlockEntity(pedestal.getBlockPos(), pedestal.getBlockState());
		load(helper, loaded, pedestal.saveWithFullMetadata(helper.getLevel().registryAccess()));
		return loaded;
	}

	private static void load(GameTestHelper helper, BlockEntity into, CompoundTag saved) {
		into.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		helper.getLevel().setBlockEntity(into);
	}

	private static ItemStack named(int count) {
		ItemStack stack = new ItemStack(Items.DIAMOND, count);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal("one of a kind"));
		return stack;
	}

	private static ItemStack worn(Item item) {
		ItemStack stack = new ItemStack(item);
		stack.setDamageValue(50);
		return stack;
	}

	private static int count(ChestBlockEntity chest, Item item) {
		int count = 0;
		for (ItemStack stack : chest) {
			count += stack.is(item) ? stack.getCount() : 0;
		}
		return count;
	}

	private static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Blocks.CHEST);
		return helper.getBlockEntity(pos, ChestBlockEntity.class);
	}

	private static Mob still(GameTestHelper helper, List<Entity> things, EntityType<? extends Mob> type, Vec3 pos) {
		Mob mob = helper.spawn(type, pos);
		mob.setNoAi(true);
		mob.setDeltaMovement(Vec3.ZERO);
		things.add(mob);
		return mob;
	}

	/** At rest, with its middle at {@code centre}. */
	private static ItemEntity drop(GameTestHelper helper, List<Entity> things, Vec3 centre, ItemStack stack) {
		Vec3 at = helper.absoluteVec(centre);
		ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y - 0.125, at.z, stack, 0.0, 0.0, 0.0);
		helper.getLevel().addFreshEntity(item);
		things.add(item);
		return item;
	}

	private static LootBallEntity ball(GameTestHelper helper, List<Entity> things, Vec3 centre, ItemStack... stacks) {
		Vec3 at = helper.absoluteVec(centre);
		LootBallEntity ball = new LootBallEntity(helper.getLevel(), at.x, at.y, at.z, List.of(stacks));
		ball.setDeltaMovement(Vec3.ZERO);
		helper.getLevel().addFreshEntity(ball);
		things.add(ball);
		return ball;
	}

	private static void moves(GameTestHelper helper, Entity entity, Vec3 expected) {
		check(helper, entity.getDeltaMovement().distanceTo(expected) < 1e-6, entity.getType() + " moves at " + entity.getDeltaMovement() + ", not " + expected);
	}

	private static PedestalBlockEntity pedestal(GameTestHelper helper, BlockPos pos, Item item) {
		helper.setBlock(pos, Ee2Pedestal.DARK_MATTER_PEDESTAL);
		PedestalBlockEntity pedestal = helper.getBlockEntity(pos, PedestalBlockEntity.class);
		pedestal.setItem(0, new ItemStack(item));
		check(helper, pedestal.held().is(item), item + " is no pedestal item");
		return pedestal;
	}

	private static PedestalBlockEntity switchedOn(GameTestHelper helper, ServerPlayer player, Item item) {
		PedestalBlockEntity pedestal = pedestal(helper, PEDESTAL, item);
		pedestal.activate(player);
		check(helper, pedestal.isActivated(), "not switched on with " + item);
		return pedestal;
	}

	/** The block entity's own ticks, now. */
	@SuppressWarnings("unchecked")
	private static void run(GameTestHelper helper, BlockEntity entity, int ticks) {
		BlockEntityTicker<BlockEntity> ticker = (BlockEntityTicker<BlockEntity>) entity.getBlockState().getTicker(helper.getLevel(), entity.getType());
		for (int i = 0; i < ticks; i++) {
			ticker.tick(helper.getLevel(), entity.getBlockPos(), entity.getBlockState(), entity);
		}
	}

	/** Runs the test in one tick, with a player beside the pedestal; afterwards every block and every listed entity goes. */
	private static void inWorld(GameTestHelper helper, BiConsumer<ServerPlayer, List<Entity>> test) {
		ServerPlayer player = join(helper);
		List<Entity> things = new ArrayList<>();
		try {
			test.accept(player, things);
		} finally {
			things.forEach(Entity::discard);
			for (BlockPos pos : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(7, 7, 7))) {
				if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof PedestalBlockEntity pedestal) {
					pedestal.clearContent();
				}
				helper.setBlock(pos, Blocks.AIR);
			}
			helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0)).forEach(Entity::discard);
			leave(player);
		}
		helper.succeed();
	}

	@SuppressWarnings("removal")
	private static ServerPlayer join(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().clearContent();
		player.snapTo(helper.absoluteVec(new Vec3(4.5, 3.0, 4.5)));
		return player;
	}

	private static void leave(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
		Ee2Power.forget(player);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
