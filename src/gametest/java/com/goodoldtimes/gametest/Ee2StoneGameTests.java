package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.Ee2Stone;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.PhilosopherEssenceEntity;
import com.goodoldtimes.ee2.PhilosophersStoneItem;
import com.goodoldtimes.ee2.charge.ChargeRule;
import com.goodoldtimes.ee2.stone.MobTransmuteRule.Outcome;
import com.mojang.authlib.GameProfile;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.advancements.predicates.BlockPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.AdventureModePredicate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the Philosopher's Stone of Equivalent Exchange 2, and of the extra key on a Klein star. */
public class Ee2StoneGameTests {
	private static final BlockPos FROM = new BlockPos(1, 1, 1);
	private static final BlockPos TO = new BlockPos(5, 5, 5);
	private static final BlockPos TOP = new BlockPos(3, 5, 3);

	@GameTest
	public void aCubeOfDirtBecomesSandByTheCharge(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		int[] sand = new int[2];
		for (int charge = 0; charge < 2; charge++) {
			fill(helper, FROM, TO, Blocks.DIRT);
			useOn(helper, player, stone(charge), TOP, Direction.UP);
			sand[charge] = count(helper, FROM, TO, Blocks.SAND);
			check(helper, count(helper, FROM, TO, Blocks.DIRT) == 125 - sand[charge], "something else than sand at charge " + charge);
		}
		check(helper, count(helper, new BlockPos(2, 3, 2), new BlockPos(4, 5, 4), Blocks.SAND) == 27, "the cube is not below the clicked face");
		leave(player);
		check(helper, sand[0] == 1 && sand[1] == 27, "sand " + sand[0] + " and " + sand[1]);
		helper.succeed();
	}

	@GameTest
	public void sneakingMakesCobblestoneAndAnotherBlockStays(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		fill(helper, FROM, TO, Blocks.DIRT);
		helper.setBlock(new BlockPos(3, 4, 3), Blocks.OAK_PLANKS);
		helper.setBlock(new BlockPos(2, 5, 3), Blocks.COARSE_DIRT);
		player.setShiftKeyDown(true);
		useOn(helper, player, stone(1), TOP, Direction.UP);
		leave(player);
		check(helper, count(helper, FROM, TO, Blocks.COBBLESTONE) == 25, "cobblestone: " + count(helper, FROM, TO, Blocks.COBBLESTONE));
		helper.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(3, 4, 3));
		helper.assertBlockPresent(Blocks.COARSE_DIRT, new BlockPos(2, 5, 3));
		helper.succeed();
	}

	/** The stone never ticks in an inventory here: past its time it works at once. */
	@GameTest(maxTicks = 40)
	public void theSecondUseWaitsTenTicks(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		BlockPos first = new BlockPos(1, 1, 1);
		BlockPos second = new BlockPos(3, 1, 1);
		helper.setBlock(first, Blocks.NETHERRACK);
		helper.setBlock(second, Blocks.NETHERRACK);
		ItemStack stone = stone(0);
		useOn(helper, player, stone, first, Direction.UP);
		useOn(helper, player, stone, second, Direction.UP);
		helper.assertBlockPresent(Blocks.COBBLESTONE, first);
		helper.assertBlockPresent(Blocks.NETHERRACK, second);
		helper.runAfterDelay(9, () -> {
			useOn(helper, player, stone, second, Direction.UP);
			helper.assertBlockPresent(Blocks.NETHERRACK, second);
		});
		helper.runAfterDelay(10, () -> {
			useOn(helper, player, stone, second, Direction.UP);
			leave(player);
			helper.assertBlockPresent(Blocks.COBBLESTONE, second);
			helper.succeed();
		});
	}

	/** A game time further away than one cooldown was written in another world. */
	@GameTest
	public void aReadyTimeOfAnotherWorldDoesNotCount(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		helper.setBlock(FROM, Blocks.NETHERRACK);
		ItemStack stone = stone(0);
		stone.set(Ee2Stone.READY, helper.getLevel().getGameTime() + 1000);
		useOn(helper, player, stone, FROM, Direction.UP);
		leave(player);
		helper.assertBlockPresent(Blocks.COBBLESTONE, FROM);
		helper.succeed();
	}

	/** The inventory tick clears the cooldown, and neither that nor the charge bobs the hand or stops the digging. */
	@GameTest(maxTicks = 40)
	public void theCooldownEndsWithoutMovingTheHand(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		helper.setBlock(FROM, Blocks.NETHERRACK);
		ItemStack stone = stone(0);
		useOn(helper, player, stone, FROM, Direction.UP);
		ItemStack used = stone.copy();
		stone.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
		check(helper, stone.has(Ee2Stone.READY), "the cooldown ended at once");
		helper.runAfterDelay(10, () -> {
			stone.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
			leave(player);
			check(helper, ItemStack.matches(stone, stone(0)), "left on the stone: " + stone.getComponentsPatch());
			ItemStack named = stone.copy();
			named.set(DataComponents.CUSTOM_NAME, Component.literal("Other"));
			PhilosophersStoneItem item = Ee2Stone.PHILOSOPHERS_STONE;
			for (ItemStack before : List.of(used, stone(1))) {
				check(helper, !item.allowComponentsUpdateAnimation(player, InteractionHand.MAIN_HAND, before, stone), "the hand bobs");
				check(helper, item.allowContinuingBlockBreaking(player, before, stone), "the digging stops");
			}
			check(helper, item.allowComponentsUpdateAnimation(player, InteractionHand.MAIN_HAND, stone, named), "another stone does not bob");
			check(helper, !item.allowContinuingBlockBreaking(player, stone, named), "another stone goes on digging");
			helper.succeed();
		});
	}

	@GameTest
	public void theChargeRisesInTheInventory(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		ItemStack stone = stone(0);
		player.setItemInHand(InteractionHand.MAIN_HAND, stone);
		for (int press = 0; press < 5; press++) {
			Ee2Power.handle(player, Ee2Power.KEY_CHARGE);
		}
		for (int tick = 0; tick < 60; tick++) {
			stone.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
		}
		int width = stone.getBarWidth();
		leave(player);
		check(helper, ChargeRule.level(stone) == 4, "charge " + ChargeRule.level(stone));
		check(helper, width == 13 && stone(0).getBarWidth() == 0 && stone(0).isBarVisible(), "bar of " + width);
		helper.succeed();
	}

	@GameTest
	public void aLogAndALeafChangeAlone(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		BlockState log = Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
		BlockState leaves = Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true).setValue(LeavesBlock.DISTANCE, 1);
		BlockPos logs = new BlockPos(1, 1, 1);
		BlockPos crown = new BlockPos(1, 2, 1);
		for (int x = 0; x < 3; x++) {
			helper.setBlock(logs.east(x), log);
			helper.setBlock(crown.east(x), leaves);
		}
		useOn(helper, player, stone(4), logs.east(), Direction.UP);
		useOn(helper, player, stone(4), crown.east(), Direction.UP);
		leave(player);
		check(helper, helper.getBlockState(logs.east()) == Blocks.SPRUCE_LOG.withPropertiesOf(log), "the log is " + helper.getBlockState(logs.east()));
		BlockState leaf = helper.getBlockState(crown.east());
		check(helper, leaf.is(Blocks.OAK_LEAVES) && !leaf.getValue(LeavesBlock.PERSISTENT) && leaf.getValue(LeavesBlock.DISTANCE) == 1, "the leaves are " + leaf);
		check(helper, count(helper, logs, logs.east(2), Blocks.OAK_LOG) == 2 && count(helper, crown, crown.east(2), Blocks.JUNGLE_LEAVES) == 2,
				"the neighbours changed");
		helper.succeed();
	}

	/** A leaf placed far from any trunk stays; beside one, it no longer counts as placed. */
	@GameTest
	public void aPlacedLeafWithoutATrunkDoesNotVanish(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		BlockState placed = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		BlockPos hedge = new BlockPos(1, 1, 1);
		BlockPos wild = new BlockPos(1, 4, 1);
		BlockPos crown = new BlockPos(5, 1, 5);
		helper.setBlock(hedge, placed);
		helper.setBlock(wild, placed.setValue(LeavesBlock.PERSISTENT, false));
		helper.setBlock(crown.below(), Blocks.OAK_LOG);
		helper.setBlock(crown, placed.setValue(LeavesBlock.DISTANCE, 1));
		for (BlockPos pos : List.of(hedge, wild, crown)) {
			useOn(helper, player, stone(0), pos, Direction.UP);
			helper.assertBlockPresent(Blocks.SPRUCE_LEAVES, pos);
			helper.randomTick(pos);
		}
		leave(player);
		check(helper, helper.getBlockState(hedge).is(Blocks.SPRUCE_LEAVES), "the hedge vanished");
		check(helper, helper.getBlockState(wild).isAir(), "a leaf nobody placed stayed without a trunk");
		BlockState leaf = helper.getBlockState(crown);
		check(helper, leaf.is(Blocks.SPRUCE_LEAVES) && !leaf.getValue(LeavesBlock.PERSISTENT), "beside the trunk: " + leaf);
		helper.succeed();
	}

	/** Neither the plant nor its soil falls while the two change. */
	@GameTest
	public void aPlantChangesWithItsSoil(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		BlockPos soil = new BlockPos(2, 1, 2);
		BlockPos plant = soil.above();
		helper.setBlock(soil, Blocks.SAND);
		helper.setBlock(plant, Blocks.DEAD_BUSH);
		List<String> seen = new ArrayList<>();
		for (BlockPos clicked : List.of(soil, soil, plant, plant)) {
			useOn(helper, player, stone(0), clicked, Direction.NORTH);
			seen.add(helper.getBlockState(soil).getBlock().getDescriptionId() + " " + helper.getBlockState(plant).getBlock().getDescriptionId());
		}
		leave(player);
		String green = "block.minecraft.grass_block block.minecraft.short_grass";
		String dry = "block.minecraft.sand block.minecraft.dead_bush";
		check(helper, seen.equals(List.of(green, dry, green, dry)), "seen " + seen);
		helper.assertEntityNotPresent(EntityTypes.ITEM);
		helper.succeed();
	}

	@GameTest
	public void theTopOfASnowLayerCountsForTheBlockBelow(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		helper.setBlock(FROM, Blocks.STONE);
		helper.setBlock(FROM.above(), Blocks.SNOW);
		useOn(helper, player, stone(0), FROM.above(), Direction.UP);
		leave(player);
		helper.assertBlockPresent(Blocks.COBBLESTONE, FROM);
		helper.succeed();
	}

	@GameTest
	public void whoMayNotBuildChangesNothing(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.getAbilities().mayBuild = false;
		helper.setBlock(FROM, Blocks.DIRT);
		Ee2Stone.PHILOSOPHERS_STONE.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stone(0), hit(helper, FROM, Direction.UP)));
		leave(player);
		helper.assertBlockPresent(Blocks.DIRT, FROM);
		helper.succeed();
	}

	/** In adventure mode the stone may only touch what has planks to the south: the clicked block, not the one beside it. */
	@GameTest
	public void aPlantAndItsSoilChangeTogetherOrNotAtAll(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.getAbilities().mayBuild = false;
		BlockPos soil = new BlockPos(2, 1, 2);
		BlockPos plant = soil.above();
		for (BlockPos clicked : List.of(soil, plant)) {
			helper.setBlock(soil, Blocks.GRASS_BLOCK);
			helper.setBlock(plant, Blocks.SHORT_GRASS);
			helper.setBlock(soil.south(), clicked == soil ? Blocks.OAK_PLANKS : Blocks.STONE);
			helper.setBlock(plant.south(), clicked == plant ? Blocks.OAK_PLANKS : Blocks.STONE);
			ItemStack stone = stone(0);
			stone.set(DataComponents.CAN_PLACE_ON, new AdventureModePredicate(List.of(
					BlockPredicate.Builder.block().of(helper.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK), Blocks.OAK_PLANKS).build())));
			Ee2Stone.PHILOSOPHERS_STONE.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stone, hit(helper, clicked, Direction.NORTH)));
			check(helper, stone.has(Ee2Stone.READY), "the stone was not used on " + clicked);
			helper.assertBlockPresent(Blocks.GRASS_BLOCK, soil);
			helper.assertBlockPresent(Blocks.SHORT_GRASS, plant);
		}
		leave(player);
		helper.succeed();
	}

	/** A pool of three by three, one of its blocks covered. */
	@GameTest
	public void aUseInTheAirFreezesWaterWithAirAbove(GameTestHelper helper) {
		int[] changed = new int[2];
		for (int charge = 0; charge < 2; charge++) {
			changed[charge] = hardened(helper, Blocks.WATER, Blocks.ICE, charge, true);
		}
		helper.assertBlockPresent(Blocks.WATER, new BlockPos(2, 1, 2));
		check(helper, changed[0] == 1 && changed[1] == 8, "ice " + changed[0] + " and " + changed[1]);
		helper.succeed();
	}

	@GameTest
	public void aUseInTheAirHardensLava(GameTestHelper helper) {
		int changed = hardened(helper, Blocks.LAVA, Blocks.OBSIDIAN, 1, true);
		// Nothing hot stays behind.
		fill(helper, new BlockPos(2, 1, 2), new BlockPos(4, 1, 4), Blocks.STONE);
		check(helper, changed == 8, "obsidian " + changed);
		helper.succeed();
	}

	@GameTest
	public void whoMayNotBuildFreezesNothing(GameTestHelper helper) {
		int changed = hardened(helper, Blocks.WATER, Blocks.ICE, 1, false);
		check(helper, changed == 0, "ice " + changed);
		helper.succeed();
	}

	@GameTest
	public void theToggleGoesRoundTheModesAndSaysSo(GameTestHelper helper) {
		Listener player = new Listener(helper);
		ItemStack stone = stone(0);
		List<Integer> modes = new ArrayList<>();
		for (int press = 0; press < 3; press++) {
			Ee2Stone.PHILOSOPHERS_STONE.onToggle(stone, helper.getLevel(), player);
			modes.add(stone.get(Ee2Components.MODE));
		}
		check(helper, modes.equals(List.of(1, 2, 0)), "modes " + modes);
		String key = "message.good-old-times.ee2.stone_mode.";
		check(helper, player.heard.equals(List.of(key + "line []", key + "panel []", key + "cube []")), "heard " + player.heard);
		helper.succeed();
	}

	@GameTest
	public void theModeShapesTheArea(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		int[] sand = new int[3];
		for (int mode = 1; mode < 3; mode++) {
			fill(helper, FROM, TO, Blocks.DIRT);
			ItemStack stone = stone(1);
			stone.set(Ee2Components.MODE, mode);
			useOn(helper, player, stone, TOP, Direction.UP);
			sand[mode] = count(helper, FROM, TO, Blocks.SAND);
		}
		leave(player);
		check(helper, sand[1] == 18 && sand[2] == 9, "line " + sand[1] + ", panel " + sand[2]);
		helper.succeed();
	}

	@GameTest
	public void theExtraKeyTellsWhatAKleinStarHolds(GameTestHelper helper) {
		Listener player = new Listener(helper);
		ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_EIN);
		Ee2Klein.KLEIN_STAR_EIN.onExtra(star, helper.getLevel(), player);
		KleinStarItem.setPoints(star, 1234);
		Ee2Klein.KLEIN_STAR_EIN.onExtra(star, helper.getLevel(), player);
		String key = "message.good-old-times.ee2.klein_points ";
		check(helper, player.heard.equals(List.of(key + "[0]", key + "[1234]")), "heard " + player.heard);
		helper.succeed();
	}

	/** As the original: what comes back is a new stone, without the charge and the mode. */
	@GameTest
	public void craftingGivesANewStoneBack(GameTestHelper helper) {
		ItemStack stone = stone(3);
		stone.set(Ee2Components.MODE, 2);
		ItemStackTemplate left = stone.getCraftingRemainder();
		check(helper, left != null && ItemStack.matches(left.create(), stone(0)), "left " + left);
		check(helper, !stone.isDamageableItem(), "the stone wears, so repair recipes take it");
		helper.succeed();
	}

	/** The original asks whether water evaporates in the dimension. */
	@GameTest
	public void waterEvaporatesInTheNetherAlone(GameTestHelper helper) {
		for (ResourceKey<Level> dimension : List.of(Level.OVERWORLD, Level.NETHER, Level.END)) {
			boolean evaporates = helper.getLevel().getServer().getLevel(dimension).environmentAttributes()
					.getValue(EnvironmentAttributes.WATER_EVAPORATES, new BlockPos(0, 64, 0));
			check(helper, evaporates == (dimension == Level.NETHER), dimension + " " + evaporates);
		}
		helper.succeed();
	}

	/** How many blocks of the pool become {@code hard} at a use looking down on its middle. */
	private static int hardened(GameTestHelper helper, Block liquid, Block hard, int charge, boolean mayBuild) {
		fill(helper, FROM, new BlockPos(5, 1, 5), Blocks.STONE);
		BlockPos corner = new BlockPos(2, 1, 2);
		BlockPos end = new BlockPos(4, 1, 4);
		fill(helper, corner, end, liquid);
		helper.setBlock(corner.above(), Blocks.STONE);
		ServerPlayer player = join(helper);
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 3.0, 3.5)), 0.0F, 90.0F);
		player.getAbilities().mayBuild = mayBuild;
		ItemStack stone = stone(charge);
		player.setItemInHand(InteractionHand.MAIN_HAND, stone);
		player.gameMode.useItem(player, helper.getLevel(), stone, InteractionHand.MAIN_HAND);
		leave(player);
		return count(helper, corner, end, hard);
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

	@GameTest(maxTicks = 40)
	public void aPaidShotReplacesTheCowWhereItStood(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(1, new ItemStack(Items.GLOWSTONE_DUST));
		Mob cow = target(helper, EntityTypes.COW, 5.5);
		cow.setYRot(90.0F);
		afterTheShot(helper, player, () -> {
			check(helper, cow.isRemoved(), "the cow is still there");
			Mob made = onlyMobNear(helper, cow.position());
			check(helper, Set.of(EntityTypes.WOLF, EntityTypes.CHICKEN, EntityTypes.PIG, EntityTypes.SHEEP, EntityTypes.VILLAGER, EntityTypes.MOOSHROOM,
					EntityTypes.OCELOT).contains(made.getType()), "it became " + made.getType());
			check(helper, player.getInventory().getItem(1).isEmpty(), "the dust was not taken");
			helper.assertEntityNotPresent(EntityTypes.ITEM);
		});
	}

	@GameTest(maxTicks = 40)
	public void anUnpaidShotChangesNothing(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(1, new ItemStack(Items.GUNPOWDER));
		Mob cow = target(helper, EntityTypes.COW, 5.5);
		afterTheShot(helper, player, () -> {
			check(helper, !cow.isRemoved() && onlyMobNear(helper, cow.position()) == cow, "the cow changed");
			check(helper, player.getInventory().getItem(1).getCount() == 1, "the gunpowder was taken");
		});
	}

	@GameTest(maxTicks = 40)
	public void aKleinStarPaysBeforeTheDust(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(1, new ItemStack(Items.GLOWSTONE_DUST));
		player.getInventory().setItem(20, star(384));
		Mob cow = target(helper, EntityTypes.COW, 5.5);
		afterTheShot(helper, player, () -> {
			check(helper, cow.isRemoved(), "the cow is still there");
			check(helper, player.getInventory().getItem(1).getCount() == 1, "the dust was taken");
			check(helper, ItemStack.matches(player.getInventory().getItem(20), new ItemStack(Ee2Klein.KLEIN_STAR_EIN)), "the star is not empty");
		});
	}

	@GameTest(maxTicks = 40)
	public void aSnowGolemCostsTwentyFourTimesAsMuch(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(1, star(24 * 384));
		Mob golem = target(helper, EntityTypes.SNOW_GOLEM, 5.5);
		afterTheShot(helper, player, () -> {
			check(helper, golem.isRemoved() && onlyMobNear(helper, golem.position()).getType() == EntityTypes.IRON_GOLEM, "no iron golem");
			check(helper, KleinStarItem.points(player.getInventory().getItem(1)) == 0, "points are left");
		});
	}

	@GameTest(maxTicks = 40)
	public void aSnowGolemStaysForOnePointLess(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(1, star(24 * 384 - 1));
		Mob golem = target(helper, EntityTypes.SNOW_GOLEM, 5.5);
		afterTheShot(helper, player, () -> check(helper, !golem.isRemoved() && KleinStarItem.points(player.getInventory().getItem(1)) == 24 * 384 - 1,
				"paid with too little"));
	}

	/** Bed, workstation, workstation on the way to it and bell: a removed villager would keep them taken for ever. */
	@GameTest(maxTicks = 40)
	public void anOldVillagerFreesItsPlaces(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(1, new ItemStack(Items.GLOWSTONE_DUST));
		Villager villager = (Villager) target(helper, EntityTypes.VILLAGER, 5.5);
		villager.setVillagerData(villager.getVillagerData().withProfession(helper.getLevel().registryAccess(), VillagerProfession.FARMER));
		List<BlockPos> places = List.of(new BlockPos(1, 1, 1), new BlockPos(3, 1, 1), new BlockPos(5, 1, 1), new BlockPos(7, 1, 1));
		helper.setBlock(places.get(0), Blocks.BED.pick(DyeColor.RED).defaultBlockState().setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
		helper.setBlock(places.get(1), Blocks.COMPOSTER);
		helper.setBlock(places.get(2), Blocks.LECTERN);
		helper.setBlock(places.get(3), Blocks.BELL);
		helper.runAfterDelay(2, () -> {
			hold(helper, villager, MemoryModuleType.HOME, places.get(0));
			hold(helper, villager, MemoryModuleType.JOB_SITE, places.get(1));
			hold(helper, villager, MemoryModuleType.POTENTIAL_JOB_SITE, places.get(2));
			hold(helper, villager, MemoryModuleType.MEETING_POINT, places.get(3));
			List<Long> taken = places.stream().map(place -> tickets(helper, place)).toList();
			afterTheShot(helper, player, () -> {
				check(helper, villager.isRemoved(), "the villager is still there");
				for (int i = 0; i < places.size(); i++) {
					check(helper, tickets(helper, places.get(i)) == taken.get(i) + 1, "still taken: " + helper.getBlockState(places.get(i)));
				}
			});
		});
	}

	/** A shot at a villager already dying must not free the place another one took in between. */
	@GameTest(maxTicks = 40)
	public void aDyingVillagerDoesNotFreeItsPlaceTwice(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(1, new ItemStack(Items.GLOWSTONE_DUST));
		Villager villager = (Villager) target(helper, EntityTypes.VILLAGER, 5.5);
		villager.setPermanentlyInvulnerable(false);
		BlockPos bell = new BlockPos(1, 1, 1);
		helper.setBlock(bell, Blocks.BELL);
		helper.runAfterDelay(2, () -> {
			hold(helper, villager, MemoryModuleType.MEETING_POINT, bell);
			villager.kill(helper.getLevel());
			// Another villager takes the bell.
			Villager other = (Villager) target(helper, EntityTypes.VILLAGER, 1.5);
			other.snapTo(helper.absoluteVec(new Vec3(1.5, 1.0, 6.0)));
			hold(helper, other, MemoryModuleType.MEETING_POINT, bell);
			long free = tickets(helper, bell);
			check(helper, villager.isDeadOrDying() && !villager.isRemoved(), "not dying");
			afterTheShot(helper, player, () -> {
				check(helper, villager.isRemoved() && player.getInventory().countItem(Items.GLOWSTONE_DUST) == 0, "the shot missed the dying villager");
				check(helper, tickets(helper, bell) == free, "tickets free " + tickets(helper, bell) + ", were " + free);
			});
		});
	}

	/** Gives the villager the place at {@code pos}, as its own search for one does. */
	private static void hold(GameTestHelper helper, Villager villager, MemoryModuleType<GlobalPos> memory, BlockPos pos) {
		BlockPos absolute = helper.absolutePos(pos);
		check(helper, helper.getLevel().getPoiManager().take(type -> true, (type, at) -> at.equals(absolute), absolute, 1).isPresent(), "no place at " + pos);
		villager.getBrain().setMemory(memory, GlobalPos.of(helper.getLevel().dimension(), absolute));
	}

	/** How many more villagers may take the place at {@code pos}. */
	private static long tickets(GameTestHelper helper, BlockPos pos) {
		BlockPos absolute = helper.absolutePos(pos);
		return helper.getLevel().getPoiManager().getInRange(type -> true, absolute, 1, PoiManager.Occupancy.ANY)
				.filter(place -> place.getPos().equals(absolute)).mapToLong(PoiRecord::getFreeTickets).sum();
	}

	/** The sword it picked up falls, the helmet it was born with does not. */
	@GameTest(maxTicks = 40)
	public void anOldZombieDropsWhatItPickedUp(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(1, new ItemStack(Items.GLOWSTONE_DUST));
		Mob zombie = target(helper, EntityTypes.ZOMBIE, 5.5);
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		sword.set(DataComponents.CUSTOM_NAME, Component.literal("Sting"));
		zombie.setItemSlot(EquipmentSlot.MAINHAND, sword.copy());
		zombie.setGuaranteedDrop(EquipmentSlot.MAINHAND);
		zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		afterTheShot(helper, player, () -> dropped(helper, zombie, sword));
	}

	@GameTest(maxTicks = 40)
	public void anOldPigDropsItsSaddle(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(1, new ItemStack(Items.GLOWSTONE_DUST));
		Mob pig = saddledPig(helper, player);
		afterTheShot(helper, player, () -> dropped(helper, pig, new ItemStack(Items.SADDLE)));
	}

	@GameTest(maxTicks = 40)
	public void anUnpaidShotLeavesTheSaddleOn(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		Mob pig = saddledPig(helper, player);
		afterTheShot(helper, player, () -> {
			check(helper, !pig.isRemoved() && pig.getItemBySlot(EquipmentSlot.SADDLE).is(Items.SADDLE), "the pig lost its saddle");
			check(helper, itemsNear(helper, pig).stream().noneMatch(stack -> stack.is(Items.SADDLE)), "a saddle fell");
		});
	}

	@GameTest(maxTicks = 40)
	public void anOldWolfDropsItsArmor(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(1, new ItemStack(Items.GLOWSTONE_DUST));
		Mob wolf = raised(target(helper, EntityTypes.WOLF, 5.5));
		wolf.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.WOLF_ARMOR));
		wolf.setGuaranteedDrop(EquipmentSlot.BODY);
		afterTheShot(helper, player, () -> dropped(helper, wolf, new ItemStack(Items.WOLF_ARMOR)));
	}

	@GameTest(maxTicks = 40)
	public void anOldCowDropsItsLead(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(1, new ItemStack(Items.GLOWSTONE_DUST));
		Mob cow = target(helper, EntityTypes.COW, 5.5);
		cow.setLeashedTo(player, true);
		afterTheShot(helper, player, () -> dropped(helper, cow, new ItemStack(Items.LEAD)));
	}

	/** A small mob one block up, in the way of a shot fired straight ahead. */
	private static Mob raised(Mob mob) {
		mob.snapTo(mob.position().add(0.0, 1.0, 0.0));
		return mob;
	}

	private static Mob saddledPig(GameTestHelper helper, ServerPlayer player) {
		Mob pig = raised(target(helper, EntityTypes.PIG, 5.5));
		new ItemStack(Items.SADDLE).interactLivingEntity(player, pig, InteractionHand.MAIN_HAND);
		check(helper, pig.getItemBySlot(EquipmentSlot.SADDLE).is(Items.SADDLE), "the pig has no saddle");
		return pig;
	}

	/** The old mob is gone and {@code expected} is the only item in the world around it. */
	private static void dropped(GameTestHelper helper, Mob old, ItemStack expected) {
		List<ItemStack> items = itemsNear(helper, old);
		check(helper, old.isRemoved(), "the old mob is still there");
		check(helper, items.size() == 1 && ItemStack.matches(items.getFirst(), expected), "items: " + items);
	}

	private static List<ItemStack> itemsNear(GameTestHelper helper, Mob mob) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, AABB.ofSize(mob.position(), 5.0, 5.0, 5.0)).stream().map(ItemEntity::getItem).toList();
	}

	/** As in the original: the block in the way is nearer, and the new mob stands where the old one did, not in the wall. */
	@GameTest(maxTicks = 40)
	public void aMobRightBehindAThinWallIsHit(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(1, new ItemStack(Items.GLOWSTONE_DUST));
		helper.setBlock(new BlockPos(5, 1, 3), Blocks.STONE);
		helper.setBlock(new BlockPos(5, 2, 3), Blocks.STONE);
		Mob cow = target(helper, EntityTypes.COW, 6.9);
		afterTheShot(helper, player, () -> {
			check(helper, cow.isRemoved(), "the cow is still there");
			onlyMobNear(helper, cow.position());
		});
	}

	/** The way before the second tick of flight, almost four blocks, is not looked at. */
	@GameTest(maxTicks = 100)
	public void aMobTooNearIsFlownThrough(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(1, new ItemStack(Items.GLOWSTONE_DUST));
		helper.setBlock(new BlockPos(7, 1, 3), Blocks.STONE);
		helper.setBlock(new BlockPos(7, 2, 3), Blocks.STONE);
		Mob cow = target(helper, EntityTypes.COW, 2.5);
		afterTheShot(helper, player, () -> check(helper, !cow.isRemoved(), "the cow was hit"));
	}

	@GameTest(maxTicks = 100, skyAccess = true)
	public void theShotEndsAfterSixtyTicksInOpenAir(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.setXRot(-90.0F);
		PhilosopherEssenceEntity shot = fire(helper, player);
		Vec3 start = shot.position();
		helper.succeedWhen(() -> {
			check(helper, shot.isRemoved(), "still flying");
			leave(player);
			check(helper, shot.tickCount == PhilosopherEssenceEntity.LIFE && PhilosopherEssenceEntity.LIFE == 60, "it flew " + shot.tickCount + " ticks");
			check(helper, Math.abs(shot.getY() - start.y - 60 * 1.991) < 0.01, "it flew " + (shot.getY() - start.y) + " blocks");
		});
	}

	@GameTest(maxTicks = 40, skyAccess = true)
	public void theShotGoesWithItsShooter(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.setXRot(-90.0F);
		PhilosopherEssenceEntity shot = fire(helper, player);
		leave(player);
		helper.runAfterDelay(3, () -> {
			check(helper, shot.isRemoved() && shot.tickCount <= 1, "the shot flies on");
			helper.succeed();
		});
	}

	/** A source ahead stops the shot as a block does, from the second tick on; water it is already in ends it at once. */
	@GameTest(maxTicks = 40)
	public void waterEndsTheShot(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		walled(helper, new BlockPos(5, 1, 3), Blocks.WATER.defaultBlockState());
		PhilosopherEssenceEntity ahead = fire(helper, player);
		helper.runAfterDelay(4, () -> {
			check(helper, ahead.isRemoved() && ahead.tickCount == 2, "source ahead: " + ahead.tickCount + " ticks");
			walled(helper, new BlockPos(0, 1, 3), Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 2));
			PhilosopherEssenceEntity inside = fire(helper, player);
			helper.runAfterDelay(4, () -> {
				leave(player);
				check(helper, inside.isRemoved() && inside.tickCount == 1, "in water: " + inside.tickCount + " ticks");
				helper.succeed();
			});
		});
	}

	@GameTest
	public void theNewMobIsWhatTheRuleDrew(GameTestHelper helper) {
		check(helper, made(helper, "skeleton", 0).getMainHandItem().is(Items.BOW), "a skeleton without its bow");
		check(helper, made(helper, "zombified_piglin", 0).getMainHandItem().is(Items.GOLDEN_SWORD), "a zombified piglin without its sword");
		check(helper, made(helper, "zombie", 0).getMainHandItem().isEmpty(), "an armed zombie");
		check(helper, made(helper, "sheep", 11) instanceof Sheep sheep && sheep.getColor() == DyeColor.byId(11), "the colour of the sheep");
		check(helper, made(helper, "slime", 4) instanceof AbstractCubeMob slime && slime.getSize() == 4 && slime.getHealth() == 16.0F, "the size of the slime");
		check(helper, made(helper, "magma_cube", 2) instanceof AbstractCubeMob cube && cube.getSize() == 2, "the size of the magma cube");
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void theExtraKeyOpensAGridThatNeedsNoTable(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		CraftingMenu menu = openGrid(helper, player);
		player.snapTo(helper.absoluteVec(new Vec3(100.0, 1.0, 3.5)));
		menu.getInputGridSlots().get(4).set(new ItemStack(Items.OAK_LOG, 3));
		helper.runAfterDelay(5, () -> {
			check(helper, player.containerMenu == menu && menu.stillValid(player), "the grid closed far from where it was opened");
			check(helper, menu.getResultSlot().getItem().is(Items.OAK_PLANKS), "the grid makes " + menu.getResultSlot().getItem());
			player.closeContainer();
			int logs = player.getInventory().countItem(Items.OAK_LOG);
			leave(player);
			check(helper, logs == 3, logs + " logs came back");
			helper.succeed();
		});
	}

	@GameTest
	public void theStoneStaysInTheGridOfTheCoal(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		CraftingMenu menu = openGrid(helper, player);
		List<Slot> grid = menu.getInputGridSlots();
		for (int slot = 0; slot < 4; slot++) {
			grid.get(slot).set(new ItemStack(Items.COAL));
		}
		grid.get(8).set(stone(2));
		menu.clicked(CraftingMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
		ItemStack made = menu.getCarried().copy();
		boolean stays = ItemStack.matches(grid.get(8).getItem(), stone(0));
		boolean spent = grid.stream().limit(8).noneMatch(Slot::hasItem);
		leave(player);
		check(helper, made.is(Ee2Materials.ALCHEMICAL_COAL) && made.getCount() == 1, "the grid made " + made);
		check(helper, stays && spent, "in the grid: " + grid.stream().map(Slot::getItem).toList());
		helper.succeed();
	}

	/** The player is saved before the grid closes: what is in it stays in the world. */
	@GameTest
	public void leavingTheGameDropsTheGrid(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		CraftingMenu menu = openGrid(helper, player);
		menu.getInputGridSlots().get(4).set(new ItemStack(Items.OAK_LOG, 3));
		player.disconnect();
		leave(player);
		check(helper, player.getInventory().countItem(Items.OAK_LOG) == 0, "the logs went to an inventory already saved");
		helper.assertItemEntityCountIs(Items.OAK_LOG, new BlockPos(0, 2, 3), 3.0, 3);
		helper.succeed();
	}

	private static CraftingMenu openGrid(GameTestHelper helper, ServerPlayer player) {
		Ee2Power.handle(player, Ee2Power.KEY_EXTRA);
		check(helper, player.containerMenu instanceof CraftingMenu, "no grid opened");
		return (CraftingMenu) player.containerMenu;
	}

	private static Mob made(GameTestHelper helper, String mob, int detail) {
		return (Mob) PhilosopherEssenceEntity.make(helper.getLevel(), new Outcome("minecraft:" + mob, detail, 1));
	}

	/** Two blocks of {@code liquid}, one above the other, held by glass. */
	private static void walled(GameTestHelper helper, BlockPos pos, BlockState liquid) {
		for (int y = 0; y < 2; y++) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				helper.setBlock(pos.above(y).relative(side), side.getAxis() == Direction.Axis.Z ? Blocks.GLASS : Blocks.AIR);
			}
			helper.getLevel().setBlock(helper.absolutePos(pos.above(y)), liquid, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	/** A player at the west side who looks east, along the row of the targets, with the stone in the hand and nothing else. */
	private static ServerPlayer shooter(GameTestHelper helper) {
		fill(helper, new BlockPos(0, 0, 0), new BlockPos(7, 0, 6), Blocks.STONE);
		ServerPlayer player = join(helper);
		player.getInventory().clearContent();
		player.setItemInHand(InteractionHand.MAIN_HAND, stone(0));
		player.setNoGravity(true);
		player.snapTo(helper.absoluteVec(new Vec3(0.5, 1.0, 3.5)), -90.0F, 0.0F);
		return player;
	}

	private static Mob target(GameTestHelper helper, EntityType<? extends Mob> type, double x) {
		Mob mob = helper.spawn(type, new Vec3(x, 1.0, 3.5));
		mob.setNoAi(true);
		mob.setNoGravity(true);
		mob.setPermanentlyInvulnerable(true);
		return mob;
	}

	/** Presses the release key and gives the shot it fired. */
	private static PhilosopherEssenceEntity fire(GameTestHelper helper, ServerPlayer player) {
		Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
		List<PhilosopherEssenceEntity> shots = helper.getLevel().getEntitiesOfClass(PhilosopherEssenceEntity.class, player.getBoundingBox().inflate(1.0));
		check(helper, shots.size() == 1, shots.size() + " shots");
		return shots.getFirst();
	}

	/** Fires, and once the shot is gone runs {@code then} and ends the test. */
	private static void afterTheShot(GameTestHelper helper, ServerPlayer player, Runnable then) {
		PhilosopherEssenceEntity shot = fire(helper, player);
		helper.runAfterDelay(8, () -> {
			leave(player);
			check(helper, shot.isRemoved() && shot.tickCount <= 4, "the shot did not end: " + shot.tickCount);
			then.run();
			helper.succeed();
		});
	}

	private static Mob onlyMobNear(GameTestHelper helper, Vec3 pos) {
		List<Mob> mobs = helper.getLevel().getEntitiesOfClass(Mob.class, AABB.ofSize(pos, 1.0, 1.0, 1.0), Entity::isAlive);
		check(helper, mobs.size() == 1 && mobs.getFirst().position().distanceTo(pos) < 0.5, "mobs near: " + mobs);
		return mobs.getFirst();
	}

	private static ItemStack star(long points) {
		ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_EIN);
		KleinStarItem.setPoints(star, points);
		return star;
	}

	private static ItemStack stone(int charge) {
		ItemStack stack = new ItemStack(Ee2Stone.PHILOSOPHERS_STONE);
		if (charge > 0) {
			stack.set(Ee2Components.CHARGE, charge);
		}
		return stack;
	}

	private static void useOn(GameTestHelper helper, ServerPlayer player, ItemStack stone, BlockPos pos, Direction face) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stone);
		player.gameMode.useItemOn(player, helper.getLevel(), stone, InteractionHand.MAIN_HAND, hit(helper, pos, face));
	}

	private static BlockHitResult hit(GameTestHelper helper, BlockPos pos, Direction face) {
		BlockPos absolute = helper.absolutePos(pos);
		return new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false);
	}

	private static void fill(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
		BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, block));
	}

	private static int count(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
		int count = 0;
		for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
			if (helper.getBlockState(pos).is(block)) {
				count++;
			}
		}
		return count;
	}

	/** A player in creative, standing in the structure. */
	@SuppressWarnings("removal")
	private static ServerPlayer join(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 6.0, 3.5)));
		return player;
	}

	private static void leave(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
