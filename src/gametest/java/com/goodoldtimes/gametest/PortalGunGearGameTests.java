package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.portalgun.GunPedestalEntity;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.PortalGunGear;
import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.PortalProjectileEntity;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.PedestalRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Portal Gun: the gun pedestal and the fall boots. */
public class PortalGunGearGameTests {
	/** The block most pedestals here stand on; the pedestal is in the cell above. */
	private static final BlockPos SUPPORT = new BlockPos(3, 1, 3);

	/**
	 * The item places a pedestal in the middle of the cell above stone, glowstone and soul sand, and
	 * of the cell of a snow layer on stone, and is used up. A side face, glass, short grass, a fern, a second pedestal in the same
	 * place and a full block two cells up refuse it and keep the item.
	 */
	@GameTest
	public void pedestalStandsOnlyOnASolidTop(GameTestHelper helper) {
		int x = 0;
		for (Block block : List.of(Blocks.STONE, Blocks.GLOWSTONE, Blocks.SOUL_SAND)) {
			BlockPos support = new BlockPos(x, 1, 1);
			helper.setBlock(support, block);
			check(helper, use(helper, support, Direction.UP, 0.0F), "refused on " + block);
			check(helper, pedestalAt(helper, support.above()).position().distanceTo(helper.absoluteVec(new Vec3(x + 0.5, 2.0, 1.5))) < 1.0E-3,
					"not in the middle of the cell on " + block);
			x += 2;
		}
		BlockPos snow = new BlockPos(6, 2, 1);
		helper.setBlock(snow.below(), Blocks.STONE);
		helper.setBlock(snow, Blocks.SNOW);
		check(helper, use(helper, snow, Direction.UP, 0.0F), "refused on a snow layer");
		check(helper, pedestalAt(helper, snow).getY() == helper.absolutePos(snow).getY(), "not at the foot of the snow layer");

		check(helper, !use(helper, new BlockPos(0, 1, 1), Direction.UP, 0.0F), "a second pedestal in the same place");
		helper.setBlock(new BlockPos(0, 1, 5), Blocks.GLASS);
		refused(helper, new BlockPos(0, 1, 5), Direction.UP, new BlockPos(0, 2, 5));
		x = 2;
		for (Block plant : List.of(Blocks.SHORT_GRASS, Blocks.FERN)) {
			BlockPos cell = new BlockPos(x, 2, 5);
			helper.setBlock(cell.below(), Blocks.GRASS_BLOCK);
			helper.setBlock(cell, plant);
			refused(helper, cell, Direction.UP, cell);
			x += 2;
		}
		helper.setBlock(new BlockPos(6, 1, 5), Blocks.STONE);
		helper.setBlock(new BlockPos(6, 1, 4), Blocks.STONE);
		helper.setBlock(new BlockPos(6, 2, 5), Blocks.STONE);
		refused(helper, new BlockPos(6, 2, 5), Direction.NORTH, new BlockPos(6, 2, 4));
		helper.setBlock(new BlockPos(6, 3, 4), Blocks.STONE);
		refused(helper, new BlockPos(6, 1, 4), Direction.UP, new BlockPos(6, 2, 4));
		helper.succeed();
	}

	/**
	 * A sea lantern and shroomlight, full opaque blocks of today's game, take a pedestal and keep it.
	 * TNT takes none, but a pedestal whose support becomes TNT stays.
	 */
	@GameTest
	public void placingAndStayingAskForTheSameSupport(GameTestHelper helper) {
		for (Block block : List.of(Blocks.SEA_LANTERN, Blocks.SHROOMLIGHT)) {
			helper.setBlock(SUPPORT, block);
			check(helper, use(helper, SUPPORT, Direction.UP, 0.0F), "refused on " + block);
			GunPedestalEntity pedestal = pedestalAt(helper, SUPPORT.above());
			pedestal.tick();
			check(helper, !pedestal.isRemoved(), "it did not stay on " + block);
			helper.setBlock(SUPPORT, Blocks.TNT);
			pedestal.tick();
			check(helper, !pedestal.isRemoved(), "it did not stay on TNT");
			pedestal.discard();
			refused(helper, SUPPORT, Direction.UP, SUPPORT.above());
		}
		helper.setBlock(SUPPORT, Blocks.AIR);
		helper.succeed();
	}

	/** The player's yaw, to the nearest quarter turn, less a quarter turn. */
	@GameTest
	public void pedestalFacesTheQuarterTurnOfThePlayer(GameTestHelper helper) {
		float[][] yaws = {{10.0F, -90.0F}, {45.0F, 0.0F}, {-170.0F, 90.0F}, {-60.0F, 180.0F}};
		for (int i = 0; i < yaws.length; i++) {
			BlockPos support = new BlockPos(2 * i, 1, 3);
			helper.setBlock(support, Blocks.STONE);
			check(helper, use(helper, support, Direction.UP, yaws[i][0]), "refused at player yaw " + yaws[i][0]);
			float yaw = pedestalAt(helper, support.above()).getYRot();
			check(helper, yaw == yaws[i][1], "player at " + yaws[i][0] + ", pedestal at " + yaw + ", not " + yaws[i][1]);
		}
		helper.succeed();
	}

	/** The stack with its components, the owner, the firing cycle and the yaw come back under their keys. */
	@GameTest
	public void pedestalDataSurvivesSaving(GameTestHelper helper) {
		GunPedestalEntity pedestal = pedestal(helper);
		CompoundTag empty = save(helper, pedestal);
		check(helper, !empty.contains("gun") && !empty.contains("owner"), "an empty pedestal saved " + empty);
		check(helper, !empty.getBooleanOr("firing", true) && empty.getIntOr("firing_timer", -1) == 0, "a new pedestal saved " + empty);

		ItemStack gun = orangeCoopGun();
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		pedestal.setYRot(91.5F);
		pedestal.saveWithoutId(output);
		output.store("gun", ItemStack.CODEC, gun);
		output.putString("owner", "Keeper");
		output.putBoolean("firing", true);
		output.putInt("firing_timer", 33);
		GunPedestalEntity loaded = load(helper, output.buildResult());
		check(helper, ItemStack.matches(loaded.gun(), gun), "loaded gun " + loaded.gun().getComponents());
		check(helper, loaded.getYRot() == 91.5F, "loaded yaw " + loaded.getYRot());
		CompoundTag again = save(helper, loaded);
		check(helper, ItemStack.matches(load(helper, again).gun(), gun), "saved gun " + again.get("gun"));
		check(helper, again.getStringOr("owner", "").equals("Keeper"), "saved owner " + again.get("owner"));
		check(helper, again.getBooleanOr("firing", false) && again.getIntOr("firing_timer", -1) == 33, "saved cycle " + again);
		helper.succeed();
	}

	/** A full block in its cell or in the one above removes it, and its gun, in one tick, with no item left; glass does not. */
	@GameTest
	public void buriedPedestalVanishesAtOnceWithItsGun(GameTestHelper helper) {
		GunPedestalEntity pedestal = pedestal(helper);
		for (BlockPos cell : List.of(SUPPORT.above(), SUPPORT.above(2))) {
			helper.setBlock(cell, Blocks.GLASS);
			GunPedestalEntity loaded = withGun(helper, pedestal, orangeCoopGun());
			loaded.tick();
			check(helper, !loaded.isRemoved(), "glass at " + cell + " removed it");
			helper.setBlock(cell, Blocks.STONE);
			loaded.tick();
			check(helper, loaded.isRemoved(), "still there with stone at " + cell);
			helper.setBlock(cell, Blocks.AIR);
		}
		check(helper, items(helper).isEmpty(), "it left " + items(helper));
		helper.succeed();
	}

	/**
	 * A gun goes from the hand to the pedestal and comes back equal by a click with another item and
	 * by a blow of the hand; an arrow of the player leaves it there, and so does a full inventory.
	 */
	@GameTest
	public void pedestalStoresAndGivesBackTheGunWithItsComponents(GameTestHelper helper) {
		GunPedestalEntity pedestal = pedestal(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		check(helper, click(player, pedestal, new ItemStack(Items.STICK)) == InteractionResult.PASS, "a stick did something to an empty pedestal");
		ItemStack gun = orangeCoopGun();
		click(player, pedestal, gun.copy());
		check(helper, player.getMainHandItem().isEmpty(), "the gun is still in the hand");
		check(helper, ItemStack.matches(pedestal.gun(), gun), "stored " + pedestal.gun());
		check(helper, save(helper, pedestal).getStringOr("owner", "").equals(player.getName().getString()), "the owner was not kept");

		Arrow arrow = new Arrow(EntityTypes.ARROW, helper.getLevel());
		pedestal.hurtServer(helper.getLevel(), helper.getLevel().damageSources().arrow(arrow, player), 1.0F);
		check(helper, !pedestal.gun().isEmpty(), "an arrow took the gun");
		click(player, pedestal, new ItemStack(Items.STICK));
		check(helper, pedestal.gun().isEmpty(), "a click left the gun");
		check(helper, guns(player).size() == 1 && ItemStack.matches(guns(player).getFirst(), gun), "given back " + guns(player));

		player.getInventory().clearContent();
		click(player, pedestal, gun.copy());
		fillInventory(player);
		check(helper, !hit(helper, pedestal, player) && !pedestal.gun().isEmpty(), "a full inventory took the gun");
		player.getInventory().clearContent();
		check(helper, hit(helper, pedestal, player) && pedestal.gun().isEmpty(), "a blow left the gun");
		check(helper, guns(player).size() == 1 && ItemStack.matches(guns(player).getFirst(), gun), "the blow gave " + guns(player));
		helper.succeed();
	}

	/** With nothing in the main hand the game clicks again with the off hand, and a gun there is stored too. */
	@GameTest
	public void pedestalStoresAGunFromTheOffHand(GameTestHelper helper) {
		GunPedestalEntity pedestal = pedestal(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack gun = orangeCoopGun();
		player.setItemInHand(InteractionHand.OFF_HAND, gun.copy());
		check(helper, click(player, pedestal, ItemStack.EMPTY) == InteractionResult.PASS, "the empty main hand did something");
		check(helper, pedestal.interact(player, InteractionHand.OFF_HAND, Vec3.ZERO) == InteractionResult.SUCCESS, "the off hand did nothing");
		check(helper, ItemStack.matches(pedestal.gun(), gun), "stored " + pedestal.gun());
		check(helper, player.getOffhandItem().isEmpty(), "the gun is still in the off hand");
		helper.succeed();
	}

	/** With no room in the inventory, a click and a touch leave the gun in the pedestal; with room, the next touch gives it. */
	@GameTest
	public void fullInventoryLeavesTheGunOnClickAndTouch(GameTestHelper helper) {
		GunPedestalEntity pedestal = pedestal(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.snapTo(pedestal.position());
		ItemStack gun = orangeCoopGun();
		click(player, pedestal, gun.copy());
		fillInventory(player);
		check(helper, pedestal.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO) == InteractionResult.PASS, "the click did something");
		pedestal.playerTouch(player);
		check(helper, ItemStack.matches(pedestal.gun(), gun), "the pedestal holds " + pedestal.gun());
		check(helper, guns(player).isEmpty() && items(helper).isEmpty(), "given " + guns(player) + ", on the ground " + items(helper));
		player.getInventory().clearContent();
		pedestal.playerTouch(player);
		check(helper, pedestal.gun().isEmpty() && guns(player).size() == 1, "not given once there was room");
		helper.succeed();
	}

	/**
	 * Saved ten ticks into its firing cycle and loaded with the power cut, the pedestal fires at the
	 * tick that was due, once, and ends the cycle.
	 */
	@GameTest
	public void reloadedPedestalFinishesItsFiringCycle(GameTestHelper helper) {
		GunPedestalEntity placed = pedestal(helper);
		GunPedestalEntity saved = withGun(helper, placed, orangeCoopGun());
		placed.discard();
		helper.setBlock(SUPPORT.south(), Blocks.REDSTONE_BLOCK);
		int before = 10;
		for (int i = 0; i < before; i++) {
			saved.tick();
		}
		CompoundTag tag = save(helper, saved);
		int timer = tag.getIntOr("firing_timer", -1);
		check(helper, tag.getBooleanOr("firing", false) && timer == before - 1, "saved " + tag);
		helper.setBlock(SUPPORT.south(), Blocks.AIR);
		GunPedestalEntity loaded = load(helper, tag);
		for (int tick = timer; tick < PedestalRule.FIRE_AT; tick++) {
			loaded.tick();
		}
		check(helper, shots(helper).isEmpty(), "it fired too early");
		for (int tick = PedestalRule.FIRE_AT; tick <= PedestalRule.CYCLE + 100; tick++) {
			loaded.tick();
			check(helper, shots(helper).size() == 1, shots(helper).size() + " shots at tick " + tick + " of the cycle");
		}
		shots(helper).forEach(PortalProjectileEntity::discard);
		check(helper, !save(helper, loaded).getBooleanOr("firing", true), "the cycle did not end");
		helper.succeed();
	}

	/** The shots at the pedestal; those launched in this game tick have not moved yet. */
	private static List<PortalProjectileEntity> shots(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(PortalProjectileEntity.class, new AABB(helper.absolutePos(SUPPORT)).inflate(2.0));
	}

	/** Sticks in every slot of the main inventory, the hand included. */
	private static void fillInventory(Player player) {
		for (int slot = 0; slot < player.getInventory().getNonEquipmentItems().size(); slot++) {
			player.getInventory().setItem(slot, new ItemStack(Items.STICK, 64));
		}
	}

	/** A player against the pedestal gets the gun; one 1.2 blocks to the side, its eyes farther than the distance, does not. */
	@GameTest
	public void walkingUpToAPedestalTakesTheGun(GameTestHelper helper) {
		for (int x = 2; x <= 5; x++) {
			helper.setBlock(new BlockPos(x, 1, 3), Blocks.STONE);
		}
		GunPedestalEntity pedestal = pedestal(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		click(player, pedestal, orangeCoopGun());
		player.snapTo(helper.absoluteVec(new Vec3(4.7, 2.0, 3.5)));
		player.aiStep();
		check(helper, !pedestal.gun().isEmpty() && guns(player).isEmpty(), "taken from 1.2 blocks away");
		player.snapTo(helper.absoluteVec(new Vec3(4.0, 2.0, 3.5)));
		player.aiStep();
		check(helper, pedestal.gun().isEmpty(), "still there with the player against it");
		check(helper, guns(player).size() == 1, "the player has " + guns(player));
		helper.succeed();
	}

	/**
	 * The fifth hit inside the window drops the pedestal and its gun, not to be picked up at once;
	 * four hits, a pause as long as the window and a fifth do not. Fire is no hit.
	 */
	@GameTest
	public void fiveQuickHitsDropPedestalAndGun(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ItemStack gun = orangeCoopGun();
		GunPedestalEntity placed = pedestal(helper);
		GunPedestalEntity pedestal = withGun(helper, placed, gun);
		placed.discard();
		for (int i = 1; i < PedestalRule.HITS; i++) {
			check(helper, pedestal.hurtServer(level, level.damageSources().generic(), 1.0F), "hit " + i + " did not count");
		}
		for (int i = 0; i < PedestalRule.HIT_WINDOW; i++) {
			pedestal.tick();
		}
		check(helper, !pedestal.hurtServer(level, level.damageSources().inFire(), 1.0F), "fire counted as a hit");
		for (int i = 1; i < PedestalRule.HITS; i++) {
			pedestal.hurtServer(level, level.damageSources().generic(), 1.0F);
			check(helper, !pedestal.isRemoved(), "down at hit " + i + " after the pause");
		}
		check(helper, items(helper).isEmpty(), "it left " + items(helper) + " too early");
		pedestal.hurtServer(level, level.damageSources().generic(), 1.0F);
		dropped(helper, pedestal, gun);
		helper.succeed();
	}

	/**
	 * In the tick in which the fifth hit drops it, two more hits, a tick, a touch and a click add
	 * nothing to its one item and one gun, and a gun in the hand stays there.
	 */
	@GameTest
	public void removedPedestalDropsAndGivesNothingMore(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ItemStack gun = orangeCoopGun();
		GunPedestalEntity pedestal = pedestal(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.snapTo(pedestal.position());
		click(player, pedestal, gun.copy());
		for (int i = 0; i < PedestalRule.HITS + 2; i++) {
			pedestal.hurtServer(level, level.damageSources().generic(), 1.0F);
		}
		helper.setBlock(SUPPORT, Blocks.AIR);
		pedestal.tick();
		pedestal.playerTouch(player);
		click(player, pedestal, new ItemStack(Items.STICK));
		hit(helper, pedestal, player);
		check(helper, guns(player).isEmpty(), "the removed pedestal gave " + guns(player));
		dropped(helper, pedestal, gun);

		helper.setBlock(SUPPORT, Blocks.STONE);
		GunPedestalEntity buried = pedestal(helper);
		helper.setBlock(SUPPORT.above(), Blocks.STONE);
		buried.tick();
		check(helper, buried.isRemoved(), "the buried pedestal still stands");
		click(player, buried, gun.copy());
		check(helper, ItemStack.matches(player.getMainHandItem(), gun), "the removed pedestal took the gun");
		dropped(helper, buried, gun);
		helper.succeed();
	}

	/** A touch, a click and a blow in the same tick give one gun between them. */
	@GameTest
	public void touchAndClickInTheSameTickGiveOneGun(GameTestHelper helper) {
		GunPedestalEntity pedestal = pedestal(helper);
		Player first = helper.makeMockPlayer(GameType.SURVIVAL);
		Player second = helper.makeMockPlayer(GameType.SURVIVAL);
		first.snapTo(pedestal.position());
		click(first, pedestal, orangeCoopGun());
		pedestal.playerTouch(first);
		click(second, pedestal, new ItemStack(Items.STICK));
		hit(helper, pedestal, second);
		check(helper, guns(first).size() == 1 && guns(second).isEmpty(), "given " + guns(first) + " and " + guns(second));
		helper.succeed();
	}

	/** With stone turned to glass under it, the pedestal becomes its item, beside its gun. */
	@GameTest
	public void pedestalDropsWhenItsSupportGoes(GameTestHelper helper) {
		ItemStack gun = orangeCoopGun();
		GunPedestalEntity pedestal = pedestal(helper);
		click(helper.makeMockPlayer(GameType.SURVIVAL), pedestal, gun.copy());
		helper.runAfterDelay(3, () -> {
			check(helper, !pedestal.isRemoved(), "gone with its support there");
			helper.setBlock(SUPPORT, Blocks.GLASS);
		});
		helper.runAfterDelay(5, () -> {
			dropped(helper, pedestal, gun);
			helper.succeed();
		});
	}

	/**
	 * Powered at yaw -90 it fires one step later, the opposite way of its yaw: an orange portal of the
	 * pair of whoever stored the gun opens on the wall to the west. There is no wall to the east, so a
	 * reversed shot opens nothing.
	 */
	@GameTest(maxTicks = 60)
	public void poweredPedestalOpensAPortalOnTheWallItFaces(GameTestHelper helper) {
		// A pair of its own: the mock players of every test have the same name.
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "pedestal-keeper");
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		network.closeKey(helper.getLevel(), key);
		for (int y = 1; y <= 4; y++) {
			helper.setBlock(new BlockPos(0, y, 3), Blocks.STONE);
		}
		ItemStack gun = orangeCoopGun();
		gun.set(PortalGun.CHANNEL, PortalChannel.SELF);
		GunPedestalEntity placed = pedestal(helper);
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		placed.saveWithoutId(output);
		output.store("gun", ItemStack.CODEC, gun);
		output.putString("owner", key.player());
		placed.discard();
		helper.getLevel().addFreshEntity(load(helper, output.buildResult()));
		helper.setBlock(SUPPORT.south(), Blocks.REDSTONE_BLOCK);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, network.mask(key) != 0, "no portal yet"))
				.thenExecute(() -> {
					int mask = network.mask(key);
					boolean onTheWall = helper.getBlockState(new BlockPos(1, 3, 3)).is(PortalGun.PORTAL);
					network.closeKey(helper.getLevel(), key);
					check(helper, mask == PortalColour.ORANGE.bit(), "mask " + mask);
					check(helper, onTheWall, "the portal is not on the wall");
				})
				.thenSucceed();
	}

	/** With a gun and no power it turns to the next quarter turn, stops there and starts no cycle. */
	@GameTest
	public void unpoweredPedestalRestsAtAQuarterTurn(GameTestHelper helper) {
		restsAtAQuarterTurn(helper, withGun(helper, pedestal(helper), orangeCoopGun()));
		helper.succeed();
	}

	/** With power and no gun it does the same. */
	@GameTest
	public void poweredPedestalWithoutAGunOnlyAligns(GameTestHelper helper) {
		GunPedestalEntity pedestal = pedestal(helper);
		helper.setBlock(SUPPORT.south(), Blocks.REDSTONE_BLOCK);
		restsAtAQuarterTurn(helper, pedestal);
		helper.succeed();
	}

	/** 15 degrees short of 90 are ten steps. */
	private static void restsAtAQuarterTurn(GameTestHelper helper, GunPedestalEntity pedestal) {
		pedestal.setYRot(75.0F);
		for (int i = 1; i <= 30; i++) {
			pedestal.tick();
			float expected = Math.min(75.0F + i * PedestalRule.TURN, 90.0F);
			check(helper, pedestal.getYRot() == expected, "yaw " + pedestal.getYRot() + " after " + i + " ticks, not " + expected);
		}
		check(helper, !save(helper, pedestal).getBooleanOr("firing", true), "a firing cycle started");
	}

	/** A player of the server keeps a fall distance until the boots are on; then it is 0 at the next tick, and no fall hurts. */
	@GameTest
	public void fallBootsClearTheFallDistance(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 3.5)));
		player.fallDistance = 10.0;
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					check(helper, player.fallDistance == 10.0, "without boots: " + player.fallDistance);
					player.setItemSlot(EquipmentSlot.FEET, new ItemStack(PortalGunGear.FALL_BOOTS));
				})
				.thenExecuteAfter(2, () -> {
					double left = player.fallDistance;
					level.getServer().getPlayerList().remove(player);
					check(helper, left == 0.0, "with boots: " + left);
					Player faller = helper.makeMockPlayer(GameType.SURVIVAL);
					faller.setItemSlot(EquipmentSlot.FEET, new ItemStack(PortalGunGear.FALL_BOOTS));
					check(helper, !faller.hurtServer(level, level.damageSources().fall(), 4.0F), "a fall hurt with boots");
					faller.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
					check(helper, faller.hurtServer(level, level.damageSources().fall(), 4.0F), "a fall did not hurt without boots");
				})
				.thenSucceed();
	}

	/** With the boots on, a mace in the main hand keeps the fall distance, so it can smash; a sword in its place loses it. */
	@GameTest
	public void fallBootsKeepTheFallDistanceWithAMace(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 3.5)));
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(PortalGunGear.FALL_BOOTS));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MACE));
		player.fallDistance = 10.0;
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					check(helper, player.fallDistance > 1.5 && MaceItem.canSmashAttack(player), "with a mace: " + player.fallDistance);
					player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
				})
				.thenExecuteAfter(2, () -> {
					double left = player.fallDistance;
					helper.getLevel().getServer().getPlayerList().remove(player);
					check(helper, left == 0.0, "with a sword: " + left);
				})
				.thenSucceed();
	}

	/** With a mace in hand too, no landing hurts a wearer, on dripstone neither; the ender pearl's blow does, as in 1.2.5. */
	@GameTest
	public void fallBootsTakeNoFallDamageWithAMace(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MACE));
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(PortalGunGear.FALL_BOOTS));
		float whole = player.getHealth();
		player.causeFallDamage(20.0, 1.0F, level.damageSources().fall());
		check(helper, player.getHealth() == whole, "a fall left " + player.getHealth());
		player.causeFallDamage(20.0, 1.0F, level.damageSources().stalagmite());
		check(helper, player.getHealth() == whole, "a fall on dripstone left " + player.getHealth());
		check(helper, player.hurtServer(level, level.damageSources().enderPearl(), 5.0F) && player.getHealth() < whole, "the ender pearl did not hurt");
		Player bare = helper.makeMockPlayer(GameType.SURVIVAL);
		bare.causeFallDamage(20.0, 1.0F, level.damageSources().fall());
		check(helper, bare.getHealth() < whole, "the same fall did not hurt without boots");
		helper.succeed();
	}

	/** A falling player with a mace hits a cow for half as much again, and with the boots on for the plain damage. */
	@GameTest
	public void fallBootsStillBlockTheCriticalHit(GameTestHelper helper) {
		check(helper, fallingHit(helper, ItemStack.EMPTY) == 6.0F, "no critical hit without boots");
		float worn = fallingHit(helper, new ItemStack(PortalGunGear.FALL_BOOTS));
		check(helper, worn == 4.0F, "with boots the hit took " + worn);
		helper.succeed();
	}

	/** What a cow loses to a player of attack damage 4 with a mace who fell one block, too little for the smash. */
	private static float fallingHit(GameTestHelper helper, ItemStack boots) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 3.0, 3.5)));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MACE));
		player.setItemSlot(EquipmentSlot.FEET, boots);
		player.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(4.0);
		// A mock player never ticks, so its cooldown would never end.
		player.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1000.0);
		player.setOnGround(false);
		player.fallDistance = 1.0;
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 2, 4));
		player.attack(cow);
		float lost = cow.getMaxHealth() - cow.getHealth();
		cow.discard();
		return lost;
	}

	/** A blow that armour counts against leaves the boots as new, where iron ones wear; they give 3 of armour and no toughness. */
	@GameTest
	public void fallBootsNeverWear(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (Item boots : List.of(PortalGunGear.FALL_BOOTS, Items.IRON_BOOTS)) {
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemSlot(EquipmentSlot.FEET, new ItemStack(boots));
			check(helper, player.hurtServer(level, level.damageSources().cactus(), 8.0F), "the blow did not land");
			ItemStack worn = player.getItemBySlot(EquipmentSlot.FEET);
			check(helper, worn.isDamaged() == (boots == Items.IRON_BOOTS), boots + " after the blow: " + worn.getDamageValue());
		}
		ItemAttributeModifiers modifiers = new ItemStack(PortalGunGear.FALL_BOOTS).get(DataComponents.ATTRIBUTE_MODIFIERS);
		check(helper, modifiers.compute(Attributes.ARMOR, 0.0, EquipmentSlot.FEET) == 3.0, "armour " + modifiers);
		check(helper, modifiers.compute(Attributes.ARMOR_TOUGHNESS, 0.0, EquipmentSlot.FEET) == 0.0, "toughness " + modifiers);
		helper.succeed();
	}

	/** The pedestal is gone and left its item and {@code gun}, both still waiting to be picked up. */
	private static void dropped(GameTestHelper helper, GunPedestalEntity pedestal, ItemStack gun) {
		check(helper, pedestal.isRemoved(), "the pedestal still stands");
		List<ItemStack> items = items(helper);
		check(helper, items.size() == 2 && items.stream().anyMatch(stack -> stack.is(PortalGunGear.PEDESTAL_ITEM))
				&& items.stream().anyMatch(stack -> ItemStack.matches(stack, gun)), "it left " + items);
		check(helper, itemEntities(helper).stream().allMatch(ItemEntity::hasPickUpDelay), "its items can be picked up at once");
	}

	/** {@code player} clicks with {@code stack} in the main hand. */
	private static InteractionResult click(Player player, GunPedestalEntity pedestal, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return pedestal.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	private static boolean hit(GameTestHelper helper, GunPedestalEntity pedestal, Player player) {
		return pedestal.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1.0F);
	}

	private static List<ItemStack> guns(Player player) {
		return player.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(PortalGun.PORTAL_GUN)).toList();
	}

	/** A pedestal at yaw -90 on stone at {@link #SUPPORT}. */
	private static GunPedestalEntity pedestal(GameTestHelper helper) {
		helper.setBlock(SUPPORT, Blocks.STONE);
		check(helper, use(helper, SUPPORT, Direction.UP, 0.0F), "the pedestal was refused");
		return pedestalAt(helper, SUPPORT.above());
	}

	/** A single orange gun of a shared pair: no component has its default value. */
	private static ItemStack orangeCoopGun() {
		ItemStack gun = new ItemStack(PortalGun.PORTAL_GUN);
		gun.set(PortalGun.CHANNEL, PortalChannel.COOP_A);
		gun.set(PortalGun.SINGLE, GunRule.Single.of(PortalColour.ORANGE));
		gun.set(PortalGun.LAST, PortalColour.ORANGE);
		return gun;
	}

	/** A copy of {@code pedestal} that holds {@code gun}, not added to the level. */
	private static GunPedestalEntity withGun(GameTestHelper helper, GunPedestalEntity pedestal, ItemStack gun) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		pedestal.saveWithoutId(output);
		output.store("gun", ItemStack.CODEC, gun);
		return load(helper, output.buildResult());
	}

	private static CompoundTag save(GameTestHelper helper, GunPedestalEntity pedestal) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		pedestal.saveWithoutId(output);
		return output.buildResult();
	}

	/** A pedestal with the data of {@code tag}, not added to the level. */
	private static GunPedestalEntity load(GameTestHelper helper, CompoundTag tag) {
		GunPedestalEntity loaded = new GunPedestalEntity(PortalGunGear.PEDESTAL, helper.getLevel());
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		return loaded;
	}

	/** A survival player with {@code yaw} uses one pedestal item on a face; whether the item was used up. */
	private static boolean use(GameTestHelper helper, BlockPos clicked, Direction face, float yaw) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setYRot(yaw);
		ItemStack stack = new ItemStack(PortalGunGear.PEDESTAL_ITEM);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos pos = helper.absolutePos(clicked);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false)));
		return stack.isEmpty();
	}

	private static void refused(GameTestHelper helper, BlockPos clicked, Direction face, BlockPos cell) {
		check(helper, !use(helper, clicked, face, 0.0F), "the item was used up on " + clicked);
		check(helper, pedestals(helper, cell).isEmpty(), "a pedestal stands at " + cell);
	}

	private static List<GunPedestalEntity> pedestals(GameTestHelper helper, BlockPos cell) {
		return helper.getLevel().getEntitiesOfClass(GunPedestalEntity.class, new AABB(helper.absolutePos(cell)));
	}

	private static GunPedestalEntity pedestalAt(GameTestHelper helper, BlockPos cell) {
		List<GunPedestalEntity> found = pedestals(helper, cell);
		check(helper, found.size() == 1, found.size() + " pedestals at " + cell);
		return found.getFirst();
	}

	/** The items lying around {@link #SUPPORT}. */
	private static List<ItemStack> items(GameTestHelper helper) {
		return itemEntities(helper).stream().map(ItemEntity::getItem).toList();
	}

	private static List<ItemEntity> itemEntities(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(SUPPORT)).inflate(3.0));
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
