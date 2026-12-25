package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.mojang.authlib.GameProfile;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Devices;
import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Nova;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.Ee2Stone;
import com.goodoldtimes.ee2.Ee2Tablet;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.Shape;
import com.goodoldtimes.ee2.device.BlockValue;
import com.goodoldtimes.ee2.device.DivinedDropRule;
import com.goodoldtimes.ee2.device.DiviningRodItem;
import com.goodoldtimes.ee2.device.MercurialMenu;
import com.goodoldtimes.ee2.device.MercurialRule;
import com.goodoldtimes.ee2.device.MercurialState;
import com.goodoldtimes.ee2.device.MindStoneRule;
import com.goodoldtimes.ee2.device.StoneItem;
import com.goodoldtimes.ee2.device.WatchItem;
import com.goodoldtimes.ee2.energy.TimeFactor;
import com.goodoldtimes.ee2.power.Ee2HotbarItem;
import com.goodoldtimes.ee2.power.HotbarTicker;
import com.goodoldtimes.ee2.power.PowerPayer;
import com.goodoldtimes.ee2.power.PowerState;
import com.goodoldtimes.redpower.RedPowerOres;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.datafix.fixes.BlockStateData;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the devices of Equivalent Exchange 2: stones, watch, mercurial eye and divining rods. */
public class Ee2DeviceGameTests {
	private static final int FUEL = 100;
	private static final String DIVINING = "message.good-old-times.ee2.divining.";
	private static final BlockPos MIDDLE = new BlockPos(3, 4, 3);

	@GameTest
	public void aStoneInTheHandServesWhatItsKindDoes(GameTestHelper helper) {
		for (boolean release : new boolean[] {false, true}) {
			assertServed(helper, Ee2Devices.BODY_STONE, release, 11, 10.0F, FUEL - 4);
			assertServed(helper, Ee2Devices.SOUL_STONE, release, 10, 12.0F, FUEL - 4);
			assertServed(helper, Ee2Devices.LIFE_STONE, release, 11, 12.0F, FUEL - 8);
		}
		helper.succeed();
	}

	@GameTest
	public void aStoneWithoutFuelOrNeedDoesNothing(GameTestHelper helper) {
		withPlayer(helper, player -> {
			ItemStack stone = hold(player, Ee2Devices.LIFE_STONE, 3);
			shorten(player, 10, 10.0F);
			Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
			check(helper, player.getFoodData().getFoodLevel() == 10 && player.getHealth() == 10.0F && PowerPayer.fuel(stone) == 3,
					"an unpaid stone gave " + need(player) + " and has " + PowerPayer.fuel(stone));
			PowerPayer.setFuel(stone, FUEL);
			shorten(player, 19, 20.0F);
			Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
			check(helper, player.getFoodData().getFoodLevel() == 19 && PowerPayer.fuel(stone) == FUEL,
					"a stone nobody needs gave " + need(player) + " and has " + PowerPayer.fuel(stone));
		});
		helper.succeed();
	}

	/** Nine ticks give nothing, the tenth the first serving; the time it stays on costs nothing. */
	@GameTest
	public void aStoneThatIsOnServesEveryTenTicks(GameTestHelper helper) {
		assertByItself(helper, Ee2Devices.BODY_STONE, 11, 10.0F, FUEL - 4);
		assertByItself(helper, Ee2Devices.SOUL_STONE, 10, 11.0F, FUEL - 4);
		// Both are short, so the life stone has two turns.
		assertByItself(helper, Ee2Devices.LIFE_STONE, 12, 12.0F, FUEL - 16);
		helper.succeed();
	}

	@GameTest
	public void theSoulStoneHitsForNothing(GameTestHelper helper) {
		for (Item item : new Item[] {Ee2Devices.SOUL_STONE, Ee2Devices.LIFE_STONE, Ee2Devices.BODY_STONE}) {
			Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
			ItemStack stone = new ItemStack(item);
			Multimap<Holder<Attribute>, AttributeModifier> modifiers = HashMultimap.create();
			stone.forEachModifier(EquipmentSlot.MAINHAND, modifiers::put);
			player.getAttributes().addTransientAttributeModifiers(modifiers);
			player.setItemInHand(InteractionHand.MAIN_HAND, stone);
			player.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1024.0);
			Cow cow = helper.spawn(EntityTypes.COW, 1, 2, 1);
			float before = cow.getHealth();
			player.attack(cow);
			float lost = before - cow.getHealth();
			cow.discard();
			float expected = item == Ee2Devices.BODY_STONE ? 1.0F : 0.0F;
			check(helper, Math.abs(lost - expected) < 0.001F, item + " took " + lost);
		}
		helper.succeed();
	}

	@GameTest
	public void theMindStoneTakesExperienceAndGivesALevelBack(GameTestHelper helper) {
		withPlayer(helper, player -> {
			ItemStack stone = hold(player, Ee2Devices.MIND_STONE, 0);
			experience(player, 5, 0.0F);
			stone.set(Ee2Components.ACTIVE, true);
			ticks(player, 2);
			check(helper, player.experienceLevel == 3 && stored(stone) == MindStoneRule.cost(4) + MindStoneRule.cost(3),
					"after two ticks: level " + player.experienceLevel + ", stored " + stored(stone));
			stone.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			check(helper, player.experienceLevel == 4 && stored(stone) == MindStoneRule.cost(4),
					"after a use: level " + player.experienceLevel + ", stored " + stored(stone));
		});
		helper.succeed();
	}

	@GameTest
	public void theCostOfALevelIsTheGames(GameTestHelper helper) {
		withPlayer(helper, player -> {
			for (int level = 0; level <= 40; level++) {
				player.experienceLevel = level;
				check(helper, MindStoneRule.cost(level) == player.getXpNeededForNextLevel(), "level " + level);
			}
		});
		helper.succeed();
	}

	/** The stone at level 0 stores what is not there; experience gained pays that first. */
	@GameTest
	public void gainedExperiencePaysTheDebtFirst(GameTestHelper helper) {
		withPlayer(helper, player -> {
			ItemStack stone = hold(player, Ee2Devices.MIND_STONE, 0);
			experience(player, 0, 0.0F);
			stone.set(Ee2Components.ACTIVE, true);
			ticks(player, 10);
			check(helper, stored(stone) == 10, "stored " + stored(stone));
			assertPoints(helper, player, -10);
			player.giveExperiencePoints(4);
			assertPoints(helper, player, -6);
			check(helper, player.totalExperience == 4, "total " + player.totalExperience);
			player.giveExperiencePoints(10);
			assertPoints(helper, player, 4);
			check(helper, player.totalExperience == 14, "total " + player.totalExperience);
		});
		helper.succeed();
	}

	@GameTest
	public void theStonePaysTheDebtItMade(GameTestHelper helper) {
		withPlayer(helper, player -> {
			ItemStack stone = hold(player, Ee2Devices.MIND_STONE, 0);
			experience(player, 0, 0.0F);
			stone.set(Ee2Components.ACTIVE, true);
			ticks(player, 10);
			stone.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			check(helper, stored(stone) == 0, "stored " + stored(stone));
			assertPoints(helper, player, 0);
		});
		helper.succeed();
	}

	/** Without a debt the game's own rule runs, also when points are taken. */
	@GameTest
	public void withoutADebtExperienceIsTheGames(GameTestHelper helper) {
		withPlayer(helper, player -> {
			experience(player, 0, 0.0F);
			player.giveExperiencePoints(4);
			assertPoints(helper, player, 4);
			player.giveExperiencePoints(-6);
			assertPoints(helper, player, 0);
			check(helper, player.totalExperience == 0, "total " + player.totalExperience);
			player.giveExperiencePoints(8);
			check(helper, player.experienceLevel == 1, "level " + player.experienceLevel);
		});
		helper.succeed();
	}

	/** The divisor of each charge, and what is spared; the vertical speed stays. */
	@GameTest
	public void theWatchSlowsWhatIsAround(GameTestHelper helper) {
		int[] divisors = {2, 6, 12, 257, 626};
		withPlayer(helper, player -> {
			ItemStack watch = hold(player, Ee2Devices.WATCH_OF_FLOWING_TIME, 0);
			Cow cow = helper.spawn(EntityTypes.COW, 1, 2, 1);
			ItemEntity item = new ItemEntity(helper.getLevel(), cow.getX(), cow.getY(), cow.getZ(), new ItemStack(Items.STICK));
			helper.getLevel().addFreshEntity(item);
			try {
				for (int charge = 0; charge < divisors.length; charge++) {
					watch.set(Ee2Components.CHARGE, charge);
					cow.setDeltaMovement(1.0, -1.0, -2.0);
					cow.needsSync = false;
					item.setDeltaMovement(1.0, -1.0, -2.0);
					ticks(player, 1);
					Vec3 expected = new Vec3(1.0 / divisors[charge], -1.0, -2.0 / divisors[charge]);
					check(helper, cow.getDeltaMovement().distanceTo(expected) < 1.0E-6, "charge " + charge + ": " + cow.getDeltaMovement());
					check(helper, cow.needsSync, "the client is not told");
					check(helper, item.getDeltaMovement().equals(new Vec3(1.0, -1.0, -2.0)), "the item goes at " + item.getDeltaMovement());
				}
				cow.snapTo(player.getX() + 12.0, player.getY(), player.getZ());
				cow.setDeltaMovement(1.0, 0.0, 0.0);
				ticks(player, 1);
				check(helper, cow.getDeltaMovement().x == 1.0, "slowed 12 blocks away: " + cow.getDeltaMovement());
			} finally {
				cow.discard();
				item.discard();
			}
		});
		helper.succeed();
	}

	/** The first press only says that the time stands still; then forwards, backwards and off again. */
	@GameTest
	public void theWatchMovesTheTimeOfDay(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Holder<WorldClock> clock = level.getServer().overworld().dimensionType().defaultClock().orElseThrow();
		long before = level.clockManager().getInstance(clock).totalTicks();
		try {
			withPlayer(helper, player -> {
				hold(player, Ee2Devices.WATCH_OF_FLOWING_TIME, 0).set(Ee2Components.CHARGE, 3);
				level.clockManager().setTotalTicks(clock, 1000);
				for (long expected : new long[] {1000, 1012, 1000, 1000}) {
					Ee2Power.handle(player, Ee2Power.KEY_EXTRA);
					ticks(player, 2);
					long now = level.clockManager().getInstance(clock).totalTicks();
					check(helper, now == expected, "the time is " + now + ", not " + expected);
				}
				PowerState.of(player.getUUID()).next(PowerState.Mode.WATCH);
				PowerState.of(player.getUUID()).next(PowerState.Mode.WATCH);
				level.clockManager().setTotalTicks(clock, 2);
				ticks(player, 1);
				long now = level.clockManager().getInstance(clock).totalTicks();
				check(helper, now == 8 * 24000 - 4, "backwards from 2 the time is " + now);
			});
		} finally {
			level.clockManager().setTotalTicks(clock, before);
		}
		helper.succeed();
	}

	@GameTest
	public void theWatchHurriesTheMachinesWhileItIsPaid(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		try {
			withPlayer(helper, player -> {
				ItemStack watch = hold(player, Ee2Devices.WATCH_OF_FLOWING_TIME, 0);
				watch.set(Ee2Components.CHARGE, 4);
				TimeFactor.setWatches(level, 0);
				float none = TimeFactor.of(level);
				watch.set(Ee2Components.ACTIVE, true);
				WatchItem.tellTimeFactor(level);
				check(helper, TimeFactor.of(level) == none, "an unpaid watch counts");
				PowerPayer.setDuration(player, watch.getItem(), 60);
				ticks(player, 1);
				check(helper, PowerPayer.duration(player, watch.getItem()) == 35, "left " + PowerPayer.duration(player, watch.getItem()));
				WatchItem.tellTimeFactor(level);
				float ratio = none / TimeFactor.of(level);
				check(helper, Math.abs(ratio - 0.59049F) < 1.0E-5F, "0.9^5 is not " + ratio);
				ticks(player, 2);
				check(helper, !watch.getOrDefault(Ee2Components.ACTIVE, false), "still on without anything to pay with");
			});
		} finally {
			TimeFactor.setWatches(level, 0);
		}
		helper.succeed();
	}

	/** Expected states from stepping the loop of ItemWatchOfTime.java:64-72 over the hotbar. */
	@GameTest
	public void onlyOneWatchStaysOn(GameTestHelper helper) {
		boolean[][] cases = {{true, true}, {true, false}, {true, true, true}, {false, true, true}, {true, true, false}, {true, true, true, true}};
		List<List<Boolean>> expected = List.of(List.of(false, true), List.of(true, false), List.of(true, false, false), List.of(true, false, false),
				List.of(false, true, false), List.of(false, true, false, false));
		withPlayer(helper, player -> {
			PowerPayer.setDuration(player, Ee2Devices.WATCH_OF_FLOWING_TIME, 1000);
			for (int i = 0; i < cases.length; i++) {
				List<Boolean> after = watchesOn(player, cases[i]);
				check(helper, after.equals(expected.get(i)), "case " + i + ": " + after);
			}
		});
		helper.succeed();
	}

	private static List<Boolean> watchesOn(ServerPlayer player, boolean... on) {
		player.getInventory().clearContent();
		for (int slot = 0; slot < on.length; slot++) {
			ItemStack watch = new ItemStack(Ee2Devices.WATCH_OF_FLOWING_TIME);
			if (on[slot]) {
				watch.set(Ee2Components.ACTIVE, true);
			}
			player.getInventory().setItem(slot, watch);
		}
		ticks(player, 1);
		List<Boolean> after = new ArrayList<>();
		for (int slot = 0; slot < on.length; slot++) {
			after.add(player.getInventory().getItem(slot).getOrDefault(Ee2Components.ACTIVE, false));
		}
		return after;
	}

	/** Looking south at the face in front: the wall stands around the clicked block, one paid block for each free cell. */
	@GameTest
	public void theEyeExtendsAWall(GameTestHelper helper) {
		withEye(helper, MercurialRule.EXTEND, 1, Blocks.COBBLESTONE, 100, (player, star) -> {
			helper.setBlock(MIDDLE, Blocks.STONE);
			helper.setBlock(MIDDLE.above(), Blocks.GLASS);
			helper.setBlock(MIDDLE.east(), Blocks.WATER);
			useEye(helper, player, Direction.NORTH);
			for (int x = -1; x <= 1; x++) {
				for (int y = -1; y <= 1; y++) {
					Block expected = x == 0 && y == 0 ? Blocks.STONE : x == 0 && y == 1 ? Blocks.GLASS : Blocks.COBBLESTONE;
					helper.assertBlockPresent(expected, MIDDLE.offset(x, y, 0));
				}
			}
			assertStar(helper, star, 93);
		});
		helper.succeed();
	}

	@GameTest
	public void theEyeStopsPayingWithTheStar(GameTestHelper helper) {
		withEye(helper, MercurialRule.EXTEND, 1, Blocks.COBBLESTONE, 3, (player, star) -> {
			helper.setBlock(MIDDLE, Blocks.STONE);
			useEye(helper, player, Direction.NORTH);
			check(helper, count(helper, Blocks.COBBLESTONE) == 3, count(helper, Blocks.COBBLESTONE) + " blocks for 3 EMC");
			assertStar(helper, star, 0);
		});
		helper.succeed();
	}

	@GameTest
	public void theEyeCreatesInFrontOfTheFace(GameTestHelper helper) {
		withEye(helper, MercurialRule.CREATE, 0, Blocks.OBSIDIAN, 100, (player, star) -> {
			helper.setBlock(MIDDLE, Blocks.STONE);
			useEye(helper, player, Direction.NORTH);
			helper.assertBlockPresent(Blocks.OBSIDIAN, MIDDLE.north());
			check(helper, count(helper, Blocks.OBSIDIAN) == 1, count(helper, Blocks.OBSIDIAN) + " blocks");
			assertStar(helper, star, 36);
		});
		helper.succeed();
	}

	/** The difference is paid or given back, and air is left alone; what does not fit in the star is not changed. */
	@GameTest
	public void theEyeTransmutesForTheDifference(GameTestHelper helper) {
		withEye(helper, MercurialRule.TRANSMUTE, 1, Blocks.OBSIDIAN, 100, (player, star) -> {
			helper.setBlock(MIDDLE, Blocks.COBBLESTONE);
			useEye(helper, player, Direction.NORTH);
			helper.assertBlockPresent(Blocks.OBSIDIAN, MIDDLE);
			check(helper, count(helper, Blocks.OBSIDIAN) == 1, count(helper, Blocks.OBSIDIAN) + " blocks");
			assertStar(helper, star, 37);
		});
		withEye(helper, MercurialRule.TRANSMUTE, 0, Blocks.COBBLESTONE, 50_000 - 63, (player, star) -> {
			useEye(helper, player, Direction.NORTH);
			helper.assertBlockPresent(Blocks.COBBLESTONE, MIDDLE);
			assertStar(helper, star, 50_000);
			helper.setBlock(MIDDLE, Blocks.OBSIDIAN);
			useEye(helper, player, Direction.NORTH);
			helper.assertBlockPresent(Blocks.OBSIDIAN, MIDDLE);
			assertStar(helper, star, 50_000);
		});
		helper.succeed();
	}

	/**
	 * Over the registry: a block the eye sets gives back what was paid when it is taken whole, by silk touch or shears;
	 * and in no state is a block worth more to the eye than what it gives back, as the half of a bed or a door would be.
	 */
	@GameTest
	public void noBlockOfTheEyeMakesOrLosesEmc(GameTestHelper helper) {
		List<ItemStack> tools = wholeTools(helper);
		List<String> wrong = new ArrayList<>();
		int seen = 0;
		for (Block block : BuiltInRegistries.BLOCK) {
			int value = BlockValue.of(block);
			if (value == 0 || block.defaultBlockState().hasBlockEntity()) {
				continue;
			}
			seen++;
			List<Integer> whole = whole(helper, block.defaultBlockState(), tools);
			if (!whole.contains(value)) {
				wrong.add(block + " set for " + value + " gives " + whole);
			}
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				// TNT set to go off when broken gives nothing, and is still one TNT.
				if (Collections.max(whole(helper, state, tools)) < BlockValue.asSource(state) && !state.getOptionalValue(BlockStateProperties.UNSTABLE).orElse(false)) {
					wrong.add(state + " changed for " + value + " gives " + whole(helper, state, tools));
				}
			}
		}
		check(helper, seen > 100, "only " + seen + " blocks");
		check(helper, wrong.isEmpty(), wrong.size() + " wrong: " + wrong.stream().limit(20).toList());
		helper.succeed();
	}

	/** Over the registry, with a value or not: a state that gives back several of the block's item is none the eye changes. */
	@GameTest
	public void theEyeChangesNoBlockThatHoldsSeveral(GameTestHelper helper) {
		List<ItemStack> tools = wholeTools(helper);
		List<String> wrong = new ArrayList<>();
		int several = 0;
		for (Block block : BuiltInRegistries.BLOCK) {
			if (!BlockValue.isTheBlock(block)) {
				continue;
			}
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				int most = tools.stream().mapToInt(tool -> drops(helper, state, tool).stream().filter(drop -> drop.is(block.asItem()))
						.mapToInt(ItemStack::getCount).sum()).max().orElse(0);
				if (most > 1) {
					several++;
					if (!BlockValue.holdsSeveral(state)) {
						wrong.add(state + " gives " + most);
						break;
					}
				}
			}
		}
		check(helper, several > 0, "no block holds several");
		check(helper, wrong.isEmpty(), wrong.size() + " wrong: " + wrong.stream().limit(20).toList());
		helper.succeed();
	}

	@GameTest
	public void theEyeLeavesADoubleSlabAlone(GameTestHelper helper) {
		withEye(helper, MercurialRule.TRANSMUTE, 0, Blocks.COBBLESTONE, 100, (player, star) -> {
			BlockState slab = Blocks.SANDSTONE_SLAB.defaultBlockState();
			helper.setBlock(MIDDLE, slab.setValue(BlockStateProperties.SLAB_TYPE, SlabType.DOUBLE));
			useEye(helper, player, Direction.NORTH);
			helper.assertBlockPresent(Blocks.SANDSTONE_SLAB, MIDDLE);
			assertStar(helper, star, 100);
			helper.setBlock(MIDDLE, slab);
			useEye(helper, player, Direction.NORTH);
			helper.assertBlockPresent(Blocks.COBBLESTONE, MIDDLE);
			assertStar(helper, star, 101);
		});
		helper.succeed();
	}

	/** Silk touch and shears: one of them takes a block whole. */
	private static List<ItemStack> wholeTools(GameTestHelper helper) {
		ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
		pickaxe.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
		return List.of(pickaxe, new ItemStack(Items.SHEARS));
	}

	private static List<ItemStack> drops(GameTestHelper helper, BlockState state, ItemStack tool) {
		return Block.getDrops(state, helper.getLevel(), helper.absolutePos(MIDDLE), null, null, tool);
	}

	/** The EMC each tool gets out of the block; one of them takes it whole, the other may draw something else. */
	private static List<Integer> whole(GameTestHelper helper, BlockState state, List<ItemStack> tools) {
		return tools.stream().map(tool -> drops(helper, state, tool).stream()
				.mapToInt(drop -> Ee2Emc.of(drop) * drop.getCount()).sum()).toList();
	}

	/** A bed was an item apart: it is not built, and a placed one is not changed. */
	@GameTest
	public void theEyeLeavesABedAlone(GameTestHelper helper) {
		withEye(helper, MercurialRule.CREATE, 0, redBed().getBlock(), 1000, (player, star) -> {
			helper.setBlock(MIDDLE, Blocks.STONE);
			useEye(helper, player, Direction.NORTH);
			helper.assertBlockPresent(Blocks.AIR, MIDDLE.north());
			assertStar(helper, star, 1000);
		});
		withEye(helper, MercurialRule.TRANSMUTE, 0, Blocks.COBBLESTONE, 1000, (player, star) -> {
			helper.setBlock(MIDDLE, redBed());
			useEye(helper, player, Direction.NORTH);
			helper.assertBlockPresent(redBed().getBlock(), MIDDLE);
			assertStar(helper, star, 1000);
		});
		helper.succeed();
	}

	/** Asks the item itself: through the stack the game would refuse the use before the eye checks each block. */
	@GameTest
	public void theEyeChangesNothingInAdventureMode(GameTestHelper helper) {
		for (int mode : new int[] {MercurialRule.EXTEND, MercurialRule.CREATE, MercurialRule.TRANSMUTE, MercurialRule.PILLAR}) {
			withEye(helper, mode, 1, Blocks.COBBLESTONE, 100, (player, star) -> {
				helper.setBlock(MIDDLE, Blocks.OBSIDIAN);
				player.setGameMode(GameType.ADVENTURE);
				player.getMainHandItem().getItem().useOn(context(helper, player, MIDDLE, Direction.NORTH));
				helper.assertBlockPresent(Blocks.OBSIDIAN, MIDDLE);
				check(helper, count(helper, Blocks.COBBLESTONE) == 0, "mode " + mode + " placed " + count(helper, Blocks.COBBLESTONE));
				assertStar(helper, star, 100);
			});
		}
		helper.succeed();
	}

	@GameTest
	public void theEyeLeavesAContainerAlone(GameTestHelper helper) {
		withEye(helper, MercurialRule.TRANSMUTE, 0, Blocks.COBBLESTONE, 100, (player, star) -> {
			helper.setBlock(MIDDLE, Blocks.CHEST);
			useEye(helper, player, Direction.NORTH);
			helper.assertBlockPresent(Blocks.CHEST, MIDDLE);
			assertStar(helper, star, 100);
		});
		helper.succeed();
	}

	/** Three deep into the clicked face, past the solid blocks of the first layers. */
	@GameTest
	public void theEyeBuildsAPillar(GameTestHelper helper) {
		withEye(helper, MercurialRule.PILLAR, 0, Blocks.COBBLESTONE, 100, (player, star) -> {
			helper.setBlock(MIDDLE, Blocks.STONE);
			useEye(helper, player, Direction.UP);
			for (int x = -1; x <= 1; x++) {
				for (int y = 0; y < 3; y++) {
					for (int z = -1; z <= 1; z++) {
						helper.assertBlockPresent(x == 0 && y == 0 && z == 0 ? Blocks.STONE : Blocks.COBBLESTONE, MIDDLE.offset(x, -y, z));
					}
				}
			}
			assertStar(helper, star, 100 - 26);
		});
		helper.succeed();
	}

	/** ItemMercurialEye.java:158-176: a nova is a block like the others for the eye, as the target and as what it changes. */
	@GameTest
	public void theEyeBuildsAndChangesANova(GameTestHelper helper) {
		long value = Ee2Emc.of(new ItemStack(Ee2Nova.NOVA_CATALYST));
		withEye(helper, MercurialRule.CREATE, 0, Ee2Nova.NOVA_CATALYST, value, (player, star) -> {
			helper.setBlock(MIDDLE, Blocks.STONE);
			useEye(helper, player, Direction.NORTH);
			helper.assertBlockPresent(Ee2Nova.NOVA_CATALYST, MIDDLE.north());
			assertStar(helper, star, 0);
		});
		withEye(helper, MercurialRule.TRANSMUTE, 0, Blocks.COBBLESTONE, 0, (player, star) -> {
			helper.setBlock(MIDDLE, Ee2Nova.NOVA_CATALYST);
			useEye(helper, player, Direction.NORTH);
			helper.assertBlockPresent(Blocks.COBBLESTONE, MIDDLE);
			assertStar(helper, star, value - 1);
		});
		helper.succeed();
	}

	/** A torch with nothing under it falls as an item, as it did when a block was only set. */
	@GameTest
	public void aBlockThatCannotStayFalls(GameTestHelper helper) {
		withEye(helper, MercurialRule.CREATE, 0, Blocks.TORCH, 100, (player, star) -> {
			helper.setBlock(MIDDLE, Blocks.STONE);
			useEye(helper, player, Direction.NORTH);
			helper.assertBlockPresent(Blocks.AIR, MIDDLE.north());
			helper.assertItemEntityPresent(Items.TORCH, MIDDLE.north(), 2.0);
			helper.killAllEntitiesOfClass(ItemEntity.class);
		});
		helper.succeed();
	}

	@GameTest
	public void theEyesSlotsAreSavedByPlayer(GameTestHelper helper) {
		MercurialState state = new MercurialState();
		UUID player = new UUID(1, 2);
		state.eye(player).setItem(MercurialState.STAR, star(77));
		state.eye(player).setItem(MercurialState.TARGET, new ItemStack(Blocks.OBSIDIAN, 5));
		check(helper, state.isDirty(), "a change is not saved");
		check(helper, state.eye(new UUID(1, 3)).isEmpty(), "two players share the slots");
		RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		Tag saved = MercurialState.TYPE.codec().encodeStart(ops, state).getOrThrow();
		MercurialState read = MercurialState.TYPE.codec().parse(ops, saved).getOrThrow();
		check(helper, ItemStack.matches(read.eye(player).getItem(MercurialState.STAR), star(77)), "the star came back as " + read.eye(player).getItem(0));
		check(helper, ItemStack.matches(read.eye(player).getItem(MercurialState.TARGET), new ItemStack(Blocks.OBSIDIAN, 5)),
				"the target came back as " + read.eye(player).getItem(1));
		helper.succeed();
	}

	/** The extra key opens the screen; the target takes only what has a value, or the tome. */
	@GameTest
	public void theExtraKeyOpensTheEyesSlots(GameTestHelper helper) {
		withEye(helper, MercurialRule.EXTEND, 0, Blocks.COBBLESTONE, 100, (player, star) -> {
			Ee2Power.handle(player, Ee2Power.KEY_EXTRA);
			check(helper, player.containerMenu instanceof MercurialMenu, "opened " + player.containerMenu);
			MercurialMenu menu = (MercurialMenu) player.containerMenu;
			check(helper, menu.star() == star, "the star shown is " + menu.star());
			check(helper, menu.slots.size() == 38 && menu.getSlot(0).x == 51 && menu.getSlot(1).x == 105 && menu.getSlot(2).y == 55
					&& menu.getSlot(29).y == 113, "slots out of place");
			check(helper, menu.getSlot(0).mayPlace(new ItemStack(Ee2Devices.MERCURIAL_EYE)), "the first slot refuses an item");
			check(helper, !menu.getSlot(1).mayPlace(new ItemStack(Ee2Devices.MERCURIAL_EYE)), "the target takes an item without a value");
			check(helper, menu.getSlot(1).mayPlace(new ItemStack(Ee2Tablet.ALCHEMICAL_TOME)), "the target refuses the tome");
			check(helper, menu.quickMoveStack(player, 0).isEmpty() && menu.star() == star, "a quick move took the star");
			player.closeContainer();
		});
		helper.succeed();
	}

	/** An own value, a drop, and what an ore without either is smelted into: 1, 64, 128 and 256 in the order they are read. */
	@GameTest
	public void theRodsTellTheValuesOfTheColumn(GameTestHelper helper) {
		helper.setBlock(MIDDLE.offset(-1, 0, -1), Blocks.STONE);
		helper.setBlock(MIDDLE.below(2), Blocks.OBSIDIAN);
		helper.setBlock(MIDDLE.below(), Blocks.COAL_ORE);
		helper.setBlock(MIDDLE, Blocks.IRON_ORE);
		helper.setBlock(MIDDLE.offset(2, 0, 0), Blocks.DIAMOND_BLOCK);
		helper.setBlock(MIDDLE.above(2), Blocks.DIAMOND_BLOCK);
		String average = DIVINING + "average [112.0]";
		assertDivined(helper, Ee2Devices.LOW_DIVINING_ROD, FUEL, 98, List.of(average));
		assertDivined(helper, Ee2Devices.MEDIUM_DIVINING_ROD, FUEL, 98, List.of(average, DIVINING + "best [256]"));
		assertDivined(helper, Ee2Devices.HIGH_DIVINING_ROD, FUEL, 98, List.of(average, DIVINING + "best_three [256, 128, 64]"));
		helper.succeed();
	}

	/** Each block alone in the column over bedrock, which has no value. */
	@GameTest
	public void theRodReadsADropByTheOriginalsNumbers(GameTestHelper helper) {
		helper.setBlock(MIDDLE.below(), Blocks.BEDROCK);
		assertAverage(helper, Blocks.LAPIS_ORE.defaultBlockState(), 32, 64);
		assertAverage(helper, Blocks.REDSTONE_ORE.defaultBlockState(), 256, 320);
		assertAverage(helper, Blocks.DIAMOND_ORE.defaultBlockState(), 8192, 8192);
		assertAverage(helper, Blocks.SANDSTONE_SLAB.defaultBlockState(), 2, 2);
		assertAverage(helper, Blocks.SANDSTONE_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.DOUBLE), 4, 4);
		assertAverage(helper, Blocks.REDSTONE_WIRE.defaultBlockState(), 64, 64);
		assertAverage(helper, Blocks.FARMLAND.defaultBlockState(), 1, 1);
		assertAverage(helper, Blocks.BREWING_STAND.defaultBlockState(), 1539, 1539);
		assertAverage(helper, RedPowerOres.SILVER_ORE.defaultBlockState(), 512, 512);
		// Every state of a block with a value of its own has it.
		assertAverage(helper, Blocks.TORCH.defaultBlockState(), 9, 9);
		assertAverage(helper, Blocks.OAK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST), 12, 12);
		for (BlockState worthless : List.of(Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7), redBed(),
				Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7), RedPowerOres.RUBY_ORE.defaultBlockState(),
				RedPowerOres.SAPPHIRE_ORE.defaultBlockState(), RedPowerOres.NIKOLITE_ORE.defaultBlockState())) {
			check(helper, "NaN".equals(average(helper, worthless)), worthless + " reads " + average(helper, worthless));
		}
		helper.succeed();
	}

	/** The state the rule takes for metadata 0 is the one the game itself turns that metadata into. */
	@GameTest
	public void theRulesStatesAreThoseOfMetadataZero(GameTestHelper helper) {
		Map<String, Map<String, String>> named = DivinedDropRule.named();
		named.forEach((id, state) -> {
			Block block = BuiltInRegistries.BLOCK.getOptional(Identifier.parse(id)).orElse(null);
			check(helper, block != null, "no block " + id);
			state.forEach((name, value) -> {
				Property<?> property = block.getStateDefinition().getProperty(name);
				check(helper, property != null && property.getValue(value).isPresent(), id + " has no " + name + "=" + value);
			});
		});
		Map<String, Integer> numbers = Map.of("farmland", 60, "redstone_wire", 55, "repeater", 93, "oak_door", 64, "iron_door", 71, "oak_sign", 63,
				"sugar_cane", 83, "brown_mushroom_block", 99, "red_mushroom_block", 100);
		numbers.forEach((name, number) -> {
			String tag = String.valueOf(BlockStateData.getTag(number << 4).getValue());
			named.get("minecraft:" + name).forEach((property, value) -> check(helper, tag.contains(property + ":\"" + value + "\""),
					name + " wants " + property + "=" + value + ", metadata 0 is " + tag));
		});
		helper.succeed();
	}

	@GameTest
	public void theRodReadsWithoutFuelAndWithoutAnythingToTell(GameTestHelper helper) {
		helper.setBlock(MIDDLE, Blocks.BEDROCK);
		assertDivined(helper, Ee2Devices.MEDIUM_DIVINING_ROD, 0, -2, List.of(DIVINING + "average [NaN]", DIVINING + "best [0]"));
		helper.succeed();
	}

	/** The wait is of the stack: nothing is said, read or paid before it is over. */
	@GameTest
	public void theRodWaitsBetweenReadings(GameTestHelper helper) {
		helper.setBlock(MIDDLE, Blocks.STONE);
		long now = helper.getLevel().getGameTime();
		int[] waits = {60, 30, 20};
		Item[] rods = {Ee2Devices.LOW_DIVINING_ROD, Ee2Devices.MEDIUM_DIVINING_ROD, Ee2Devices.HIGH_DIVINING_ROD};
		for (int kind = 0; kind < rods.length; kind++) {
			Listener player = new Listener(helper);
			ItemStack rod = hold(player, rods[kind], FUEL);
			useOn(helper, player, MIDDLE, Direction.UP);
			check(helper, rod.getOrDefault(Ee2Stone.READY, 0L) == now + waits[kind], "ready at " + rod.get(Ee2Stone.READY) + ", now " + now);
			int lines = player.heard.size();
			useOn(helper, player, MIDDLE, Direction.UP);
			check(helper, player.heard.size() == lines && PowerPayer.fuel(rod) == 98, "read again: " + player.heard);
			rod.set(Ee2Stone.READY, now);
			useOn(helper, player, MIDDLE, Direction.UP);
			check(helper, player.heard.size() == 2 * lines && PowerPayer.fuel(rod) == 96, "still waiting: " + player.heard);
			Ee2Power.forget(player);
		}
		helper.succeed();
	}

	@GameTest
	public void theToggleKeyChangesTheRodsRange(GameTestHelper helper) {
		String low = DIVINING + "range.short [3, 3, 3]";
		String mid = DIVINING + "range.mid [16, 3, 3]";
		String far = DIVINING + "range.long [64, 3, 3]";
		assertRanges(helper, Ee2Devices.LOW_DIVINING_ROD, List.of(low, low, low, low));
		assertRanges(helper, Ee2Devices.MEDIUM_DIVINING_ROD, List.of(mid, low, mid, low));
		assertRanges(helper, Ee2Devices.HIGH_DIVINING_ROD, List.of(mid, far, low, mid));
		helper.succeed();
	}

	/** The longer range costs more and finds what is five blocks in. */
	@GameTest
	public void theMidRangeReadsDeeper(GameTestHelper helper) {
		BlockPos clicked = new BlockPos(3, 4, 1);
		helper.setBlock(clicked, Blocks.STONE);
		helper.setBlock(clicked.south(5), Blocks.OBSIDIAN);
		Listener player = new Listener(helper);
		ItemStack rod = hold(player, Ee2Devices.HIGH_DIVINING_ROD, FUEL);
		useOn(helper, player, clicked, Direction.NORTH);
		check(helper, player.heard.getLast().equals(DIVINING + "best_three [1, 0, 0]"), "short: " + player.heard);
		rod.remove(Ee2Stone.READY);
		Ee2Power.handle(player, Ee2Power.KEY_TOGGLE);
		useOn(helper, player, clicked, Direction.NORTH);
		check(helper, PowerPayer.fuel(rod) == FUEL - 2 - 4, "fuel " + PowerPayer.fuel(rod));
		int best = Integer.parseInt(player.heard.getLast().replaceAll(".*\\[(\\d+),.*", "$1"));
		check(helper, best >= 64, "mid: " + player.heard);
		Ee2Power.forget(player);
		helper.succeed();
	}

	private static BlockState redBed() {
		return BuiltInRegistries.BLOCK.getValue(Identifier.parse("minecraft:red_bed")).defaultBlockState();
	}

	private static void assertAverage(GameTestHelper helper, BlockState state, double least, double most) {
		String average = average(helper, state);
		double value = Double.parseDouble(average);
		check(helper, value >= least && value <= most && (state.getBlock() != Blocks.LAPIS_ORE || value % 8 == 0), state + " reads " + average);
	}

	private static String average(GameTestHelper helper, BlockState state) {
		helper.getLevel().setBlock(helper.absolutePos(MIDDLE), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
		return DiviningRodItem.read(helper.getLevel(), Shape.rod(AreaBinding.cell(helper.absolutePos(MIDDLE)), Shape.Face.UP, 3)).average();
	}

	private static void assertDivined(GameTestHelper helper, Item item, int fuel, int left, List<String> heard) {
		Listener player = new Listener(helper);
		ItemStack rod = hold(player, item, fuel);
		useOn(helper, player, MIDDLE, Direction.UP);
		check(helper, player.heard.equals(heard), item + " told " + player.heard);
		check(helper, PowerPayer.fuel(rod) == left, item + " has " + PowerPayer.fuel(rod));
	}

	private static void assertRanges(GameTestHelper helper, Item item, List<String> heard) {
		Listener player = new Listener(helper);
		hold(player, item, 0);
		for (int press = 0; press < heard.size(); press++) {
			Ee2Power.handle(player, Ee2Power.KEY_TOGGLE);
		}
		check(helper, player.heard.equals(heard), item + " told " + player.heard);
	}

	/** A player outside the world who writes down what the chat says to them: the key and its values. */
	private static final class Listener extends ServerPlayer {
		private final List<String> heard = new ArrayList<>();

		private Listener(GameTestHelper helper) {
			super(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "listener"), ClientInformation.createDefault());
		}

		@Override
		public void sendSystemMessage(Component message) {
			TranslatableContents text = (TranslatableContents) message.getContents();
			heard.add(text.getKey() + " " + List.of(text.getArgs()));
		}
	}

	/** Runs with a player who looks south and holds an eye in this mode, with a star of these points and this target. */
	private static void withEye(GameTestHelper helper, int mode, int charge, Block target, long points, BiConsumer<ServerPlayer, ItemStack> test) {
		withPlayer(helper, player -> {
			player.setXRot(0.0F);
			player.setYRot(0.0F);
			hold(player, Ee2Devices.MERCURIAL_EYE, 0).set(Ee2Components.CHARGE, charge);
			for (int press = 0; press <= mode; press++) {
				Ee2Power.handle(player, Ee2Power.KEY_TOGGLE);
			}
			MercurialState.Eye eye = MercurialState.of(helper.getLevel().getServer()).eye(player.getUUID());
			eye.setItem(MercurialState.STAR, star(points));
			eye.setItem(MercurialState.TARGET, new ItemStack(target));
			try {
				test.accept(player, eye.getItem(MercurialState.STAR));
			} finally {
				eye.clearContent();
			}
		});
	}

	private static ItemStack star(long points) {
		ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_EIN);
		KleinStarItem.setPoints(star, points);
		return star;
	}

	private static void useEye(GameTestHelper helper, ServerPlayer player, Direction face) {
		useOn(helper, player, MIDDLE, face);
	}

	private static InteractionResult useOn(GameTestHelper helper, ServerPlayer player, BlockPos pos, Direction face) {
		return player.getMainHandItem().useOn(context(helper, player, pos, face));
	}

	private static UseOnContext context(GameTestHelper helper, ServerPlayer player, BlockPos pos, Direction face) {
		BlockPos at = helper.absolutePos(pos);
		return new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, player.getMainHandItem(),
				new BlockHitResult(Vec3.atCenterOf(at), face, at, false));
	}

	private static int count(GameTestHelper helper, Block block) {
		int count = 0;
		for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-2, -2, -2), MIDDLE.offset(2, 2, 2))) {
			if (helper.getBlockState(pos).is(block)) {
				count++;
			}
		}
		return count;
	}

	private static void assertStar(GameTestHelper helper, ItemStack star, long points) {
		check(helper, KleinStarItem.points(star) == points, "the star has " + KleinStarItem.points(star) + ", not " + points);
	}

	private static void assertServed(GameTestHelper helper, Item item, boolean release, int food, float health, int fuel) {
		withPlayer(helper, player -> {
			ItemStack stone = hold(player, item, FUEL);
			shorten(player, 10, 10.0F);
			if (release) {
				Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
			} else {
				stone.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			}
			assertState(helper, player, stone, food, health, fuel);
		});
	}

	private static void assertByItself(GameTestHelper helper, Item item, int food, float health, int fuel) {
		withPlayer(helper, player -> {
			ItemStack stone = hold(player, item, FUEL);
			shorten(player, 10, 10.0F);
			ticks(player, StoneItem.INTERVAL);
			assertState(helper, player, stone, 10, 10.0F, FUEL);
			Ee2Power.handle(player, Ee2Power.KEY_TOGGLE);
			ticks(player, StoneItem.INTERVAL - 1);
			assertState(helper, player, stone, 10, 10.0F, FUEL);
			ticks(player, 1);
			assertState(helper, player, stone, food, health, fuel);
		});
	}

	private static void assertState(GameTestHelper helper, ServerPlayer player, ItemStack stone, int food, float health, int fuel) {
		check(helper, player.getFoodData().getFoodLevel() == food && player.getHealth() == health && PowerPayer.fuel(stone) == fuel,
				stone + ": " + need(player) + ", fuel " + PowerPayer.fuel(stone));
	}

	private static String need(ServerPlayer player) {
		return "food " + player.getFoodData().getFoodLevel() + ", health " + player.getHealth();
	}

	private static void assertPoints(GameTestHelper helper, ServerPlayer player, int points) {
		check(helper, player.experienceLevel == 0 && Math.abs(player.experienceProgress * 7.0F - points) < 0.001F,
				"level " + player.experienceLevel + ", bar " + player.experienceProgress + ", not " + points + " points");
	}

	private static long stored(ItemStack stone) {
		return stone.getOrDefault(Ee2Devices.STORED_EXPERIENCE, 0L);
	}

	private static void experience(ServerPlayer player, int level, float progress) {
		player.experienceLevel = level;
		player.experienceProgress = progress;
		player.totalExperience = 0;
	}

	private static void shorten(ServerPlayer player, int food, float health) {
		player.getFoodData().setFoodLevel(food);
		player.setHealth(health);
	}

	private static ItemStack hold(ServerPlayer player, Item item, int fuel) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		ItemStack stack = player.getMainHandItem();
		PowerPayer.setFuel(stack, fuel);
		return stack;
	}

	/** Turns of the hotbar, all within this tick. */
	private static void ticks(ServerPlayer player, int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			HotbarTicker.tick(player, stack -> stack.getItem() instanceof Ee2HotbarItem item ? item : null);
		}
	}

	/** Runs with a player in the structure, who leaves again whatever happens. */
	@SuppressWarnings("removal")
	private static void withPlayer(GameTestHelper helper, Consumer<ServerPlayer> test) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
			player.getInventory().clearContent();
			test.accept(player);
		} finally {
			player.level().getServer().getPlayerList().remove(player);
			Ee2Power.forget(player);
		}
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
