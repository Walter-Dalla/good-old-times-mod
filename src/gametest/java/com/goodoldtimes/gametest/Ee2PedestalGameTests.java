package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.Ee2Pedestal;
import com.goodoldtimes.ee2.PhilosopherEssenceEntity;
import com.goodoldtimes.ee2.pedestal.PedestalBlock;
import com.goodoldtimes.ee2.pedestal.PedestalBlockEntity;
import com.goodoldtimes.ee2.pedestal.PedestalContext;
import com.goodoldtimes.ee2.pedestal.PedestalEffects;
import com.goodoldtimes.ee2.pedestal.PedestalMenu;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the pedestal of Equivalent Exchange 2, with an effect of their own on an item nothing else puts there. */
public class Ee2PedestalGameTests {
	private static final BlockPos PEDESTAL = new BlockPos(3, 1, 3);
	private static final BlockPos BESIDE = PEDESTAL.east();
	/** The item whose effect only writes down what it sees. */
	private static final Item RECORDED = Items.HEART_OF_THE_SEA;
	private static final int COOLDOWN = 20;
	private static final Map<BlockPos, Recorder> RECORDERS = new ConcurrentHashMap<>();

	static {
		PedestalEffects.register(RECORDED, context -> {
			Recorder recorder = RECORDERS.get(context.pos());
			if (recorder != null) {
				recorder.see(context);
			}
		});
	}

	/** What an effect saw, tick by tick. */
	private static final class Recorder {
		final List<String> changes = new ArrayList<>();
		int ticks;
		int on;
		@Nullable ServerPlayer activator;
		boolean stopAtOnce;

		void see(PedestalContext context) {
			ticks++;
			on += context.activated() ? 1 : 0;
			activator = context.activator();
			if (context.justActivated() || context.justDeactivated()) {
				changes.add((context.justActivated() ? "+" : "") + (context.justDeactivated() ? "-" : "") + (context.activated() ? "on" : "off"));
				context.setCooldown(COOLDOWN);
			}
			if (context.activated()) {
				context.setTimer(context.timer() + 1);
				if (stopAtOnce) {
					context.deactivate();
				}
			}
		}
	}

	@GameTest
	public void theFrontFacesThePlayerWhoPlacesIt(GameTestHelper helper) {
		helper.setBlock(PEDESTAL.below(), Blocks.STONE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (Direction look : Direction.Plane.HORIZONTAL) {
			helper.setBlock(PEDESTAL, Blocks.AIR);
			player.setYRot(look.toYRot());
			helper.placeAt(player, new ItemStack(Ee2Pedestal.DARK_MATTER_PEDESTAL_ITEM), PEDESTAL.below(), Direction.UP);
			helper.assertBlockProperty(PEDESTAL, PedestalBlock.FACING, player.getDirection().getOpposite());
		}
		helper.succeed();
	}

	@GameTest
	public void itIsClickedAsOneBoxAndShinesOnlyWithTheTorch(GameTestHelper helper) {
		pedestal(helper);
		BlockState state = helper.getBlockState(PEDESTAL);
		BlockPos pos = helper.absolutePos(PEDESTAL);
		check(helper, state.getShape(helper.getLevel(), pos).toAabbs().size() == 1, "the outline is not one box");
		check(helper, state.getCollisionShape(helper.getLevel(), pos).max(Direction.Axis.Y) == 0.7, "the plate is not at 0.7");
		check(helper, state.getLightEmission() == 0 && state.setValue(PedestalBlock.LIT, true).getLightEmission() == 15, "the light");
		helper.succeed();
	}

	/** On, a click during the cooldown, off: each change is told to the effect in one tick only. */
	@GameTest(maxTicks = 60)
	public void aClickSwitchesItOnceTheCooldownIsOver(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		Recorder recorder = record(helper);
		pedestal.setItem(0, new ItemStack(RECORDED));
		ServerPlayer player = join(helper);
		click(helper, player, new ItemStack(Items.STICK));
		check(helper, pedestal.isActivated(), "the click did not switch it on");
		helper.runAfterDelay(5, () -> {
			check(helper, recorder.changes.equals(List.of("+on")), "after the click: " + recorder.changes);
			check(helper, recorder.activator == player, "activated by " + recorder.activator);
			click(helper, player, ItemStack.EMPTY);
			check(helper, pedestal.isActivated(), "the cooldown did not hold");
		});
		helper.runAfterDelay(25, () -> {
			click(helper, player, ItemStack.EMPTY);
			check(helper, !pedestal.isActivated(), "the second click did not switch it off");
		});
		helper.runAfterDelay(30, () -> {
			leave(player);
			check(helper, recorder.changes.equals(List.of("+on", "-off")), "at the end: " + recorder.changes);
			check(helper, recorder.on > 15 && recorder.ticks > recorder.on, "the effect does not run while it is off");
			helper.succeed();
		});
	}

	@GameTest
	public void anEmptyPedestalStaysOff(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		ServerPlayer player = join(helper);
		click(helper, player, ItemStack.EMPTY);
		leave(player);
		check(helper, !pedestal.isActivated(), "an empty pedestal is on");
		helper.succeed();
	}

	/** Also with something in the hand, which the game of today would use instead. */
	@GameTest
	public void aSneakingClickOpensTheSlot(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		pedestal.setItem(0, new ItemStack(RECORDED));
		ServerPlayer player = join(helper);
		player.setShiftKeyDown(true);
		for (ItemStack hand : List.of(ItemStack.EMPTY, new ItemStack(Items.COBBLESTONE))) {
			click(helper, player, hand);
			check(helper, player.containerMenu instanceof PedestalMenu, "no menu with " + hand);
			player.closeContainer();
		}
		leave(player);
		check(helper, !pedestal.isActivated(), "the sneaking click switched it on");
		helper.succeed();
	}

	/** The places of ContainerPedestal, and a quick move that moves nothing. */
	@GameTest
	public void theMenuHasTheOriginalPlacesAndNoQuickMove(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(9, new ItemStack(RECORDED));
		PedestalMenu menu = new PedestalMenu(1, player.getInventory(), pedestal);
		check(helper, menu.slots.size() == 37, "slots: " + menu.slots.size());
		checkSlot(helper, menu.slots.get(0), 0, 80, 20);
		checkSlot(helper, menu.slots.get(1), 9, 8, 54);
		checkSlot(helper, menu.slots.get(27), 35, 152, 90);
		checkSlot(helper, menu.slots.get(28), 0, 8, 112);
		checkSlot(helper, menu.slots.get(36), 8, 152, 112);
		menu.clicked(1, 0, ContainerInput.QUICK_MOVE, player);
		check(helper, pedestal.isEmpty() && player.getInventory().getItem(9).is(RECORDED), "a quick move moved the item");
		player.setPos(helper.absoluteVec(new Vec3(3.5, 1.5, 63.5)));
		check(helper, menu.stillValid(player), "closed 60 blocks away");
		player.setPos(helper.absoluteVec(new Vec3(3.5, 1.5, 68.5)));
		check(helper, !menu.stillValid(player), "open 65 blocks away");
		helper.succeed();
	}

	@GameTest
	public void anItemWithoutAnEffectIsThrownOut(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		PedestalMenu menu = new PedestalMenu(1, player.getInventory(), pedestal);
		menu.setCarried(new ItemStack(Items.APPLE, 13));
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		check(helper, pedestal.isEmpty() && menu.getCarried().isEmpty(), "in the slot: " + pedestal.held() + ", in the hand: " + menu.getCarried());
		List<ItemEntity> thrown = helper.getEntities(EntityTypes.ITEM, PEDESTAL, 2.0);
		check(helper, thrown.size() == 1 && thrown.getFirst().getItem().getCount() == 13 && thrown.getFirst().hasPickUpDelay(), "thrown: " + thrown);
		thrown.getFirst().discard();
		helper.succeed();
	}

	/** Even a click that leaves the slot as it was. */
	@GameTest
	public void aClickOnTheSlotSwitchesItOff(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		pedestal.setItem(0, new ItemStack(RECORDED));
		ServerPlayer player = join(helper);
		click(helper, player, ItemStack.EMPTY);
		check(helper, pedestal.isActivated(), "not on");
		PedestalMenu menu = new PedestalMenu(1, player.getInventory(), pedestal);
		menu.setCarried(new ItemStack(RECORDED));
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		leave(player);
		check(helper, !pedestal.isActivated() && pedestal.held().is(RECORDED), "still on, or lost: " + pedestal.held());
		helper.succeed();
	}

	/** Every notice of a powered neighbour counts, also while the signal lasts. */
	@GameTest(maxTicks = 60)
	public void redstoneSwitchesItAtEveryNotice(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		Recorder recorder = record(helper);
		pedestal.setItem(0, new ItemStack(RECORDED));
		helper.setBlock(BESIDE, Blocks.REDSTONE_BLOCK);
		check(helper, pedestal.isActivated(), "the signal did not switch it on");
		helper.runAfterDelay(5, () -> {
			helper.setBlock(PEDESTAL.west(), Blocks.STONE);
			check(helper, pedestal.isActivated(), "the cooldown did not hold");
			check(helper, recorder.activator == null, "redstone has a player");
		});
		helper.runAfterDelay(25, () -> {
			helper.setBlock(PEDESTAL.west(), Blocks.AIR);
			check(helper, !pedestal.isActivated(), "a notice while powered did not switch it off");
		});
		helper.runAfterDelay(50, () -> {
			helper.setBlock(BESIDE, Blocks.AIR);
			check(helper, !pedestal.isActivated(), "the end of the signal switched it");
			helper.succeed();
		});
	}

	/** A lever tells its neighbours twice when it goes on, as in 1.2.5: on and off in the same tick. */
	@GameTest(maxTicks = 40)
	public void aLeverBesideItSwitchesItOnAndOff(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		Recorder recorder = record(helper);
		pedestal.setItem(0, new ItemStack(RECORDED));
		helper.setBlock(BESIDE.below(), Blocks.STONE);
		helper.setBlock(BESIDE, Blocks.LEVER.defaultBlockState()
				.setValue(LeverBlock.FACE, AttachFace.FLOOR));
		helper.pullLever(BESIDE);
		check(helper, !pedestal.isActivated(), "the lever left it on");
		helper.runAfterDelay(5, () -> {
			check(helper, recorder.changes.equals(List.of("+-off")), "the effect saw " + recorder.changes);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void anEffectSwitchesItOffInSilence(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		Recorder recorder = record(helper);
		recorder.stopAtOnce = true;
		pedestal.setItem(0, new ItemStack(RECORDED));
		helper.setBlock(BESIDE, Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(5, () -> {
			check(helper, !pedestal.isActivated() && recorder.changes.equals(List.of("+on")) && recorder.on == 1, "saw " + recorder.changes);
			helper.succeed();
		});
	}

	/** Switched on, with its item and the effect's number, it goes on as if just switched on; the player is forgotten. */
	@GameTest(maxTicks = 40)
	public void itComesBackSwitchedOn(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		Recorder recorder = record(helper);
		pedestal.setItem(0, new ItemStack(RECORDED));
		ServerPlayer player = join(helper);
		click(helper, player, ItemStack.EMPTY);
		helper.runAfterDelay(5, () -> {
			CompoundTag saved = pedestal.saveWithFullMetadata(helper.getLevel().registryAccess());
			int timer = saved.getIntOr("timer", -1);
			check(helper, timer > 0, "timer " + timer);
			PedestalBlockEntity loaded = new PedestalBlockEntity(pedestal.getBlockPos(), pedestal.getBlockState());
			loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
			helper.getLevel().setBlockEntity(loaded);
			check(helper, loaded.isActivated() && loaded.held().is(RECORDED), "came back off, or with " + loaded.held());
			recorder.changes.clear();
			helper.runAfterDelay(3, () -> {
				leave(player);
				check(helper, recorder.changes.equals(List.of("+on")) && recorder.activator == null, "saw " + recorder.changes + " by " + recorder.activator);
				check(helper, loaded.saveWithFullMetadata(helper.getLevel().registryAccess()).getIntOr("timer", -1) > timer, "the timer started over");
				helper.succeed();
			});
		});
	}

	/** From every side; what a pipe only tries changes nothing, and what it puts in counts as put in by hand. */
	@GameTest
	public void pipesReachTheSlotFromEverySide(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		pedestal.setItem(0, new ItemStack(RECORDED));
		helper.setBlock(BESIDE, Blocks.REDSTONE_BLOCK);
		for (Direction side : Direction.values()) {
			Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(PEDESTAL), side);
			check(helper, storage != null, "no storage on " + side);
			try (Transaction transaction = Transaction.openOuter()) {
				check(helper, storage.extract(ItemVariant.of(RECORDED), 1, transaction) == 1, side + " gives nothing");
				check(helper, storage.insert(ItemVariant.of(Items.APPLE), 65, transaction) == 64, side + " does not take 64");
			}
			check(helper, pedestal.isActivated() && pedestal.held().is(RECORDED), "a try from " + side + " changed it");
		}
		check(helper, helper.getEntities(EntityTypes.ITEM, PEDESTAL, 2.0).isEmpty(), "a try threw something out");
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(PEDESTAL), Direction.UP);
		try (Transaction transaction = Transaction.openOuter()) {
			storage.extract(ItemVariant.of(RECORDED), 1, transaction);
			storage.insert(ItemVariant.of(Items.APPLE), 5, transaction);
			transaction.commit();
		}
		List<ItemEntity> thrown = helper.getEntities(EntityTypes.ITEM, PEDESTAL, 2.0);
		check(helper, pedestal.isEmpty() && !pedestal.isActivated(), "holds " + pedestal.held());
		check(helper, thrown.size() == 1 && thrown.getFirst().getItem().is(Items.APPLE) && thrown.getFirst().getItem().getCount() == 5, "thrown: " + thrown);
		thrown.getFirst().discard();
		helper.succeed();
	}

	/** The stone's shot counts as one click of who fired it, and ends there. */
	@GameTest(maxTicks = 60)
	public void theStonesShotSwitchesItOnce(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		Recorder recorder = record(helper);
		pedestal.setItem(0, new ItemStack(RECORDED));
		ServerPlayer player = join(helper);
		player.setNoGravity(true);
		// From four blocks above and beside, down to the middle of the pedestal's box.
		Vec3 target = helper.absoluteVec(new Vec3(3.5, 1.35, 3.5));
		player.snapTo(target.x - 3.5, target.y + 3.5 - player.getEyeHeight(), target.z, -90.0F, 45.0F);
		PhilosopherEssenceEntity shot = PhilosopherEssenceEntity.fire(helper.getLevel(), player);
		helper.runAfterDelay(8, () -> {
			leave(player);
			check(helper, shot.isRemoved() && shot.tickCount <= 4, "the shot did not end: " + shot.tickCount);
			check(helper, pedestal.isActivated() && recorder.changes.equals(List.of("+on")), "the effect saw " + recorder.changes);
			check(helper, recorder.on > 0, "it was never on");
			helper.succeed();
		});
	}

	@GameTest
	public void breakingItDropsTheItemOnce(GameTestHelper helper) {
		pedestal(helper).setItem(0, new ItemStack(RECORDED, 3));
		helper.destroyBlock(PEDESTAL);
		helper.assertBlockPresent(Blocks.AIR, PEDESTAL);
		int count = 0;
		for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM, PEDESTAL, 3.0)) {
			count += entity.getItem().is(RECORDED) ? entity.getItem().getCount() : 0;
			entity.discard();
		}
		check(helper, count == 3, "dropped " + count);
		helper.succeed();
	}

	private static PedestalBlockEntity pedestal(GameTestHelper helper) {
		helper.setBlock(PEDESTAL, Ee2Pedestal.DARK_MATTER_PEDESTAL);
		return helper.getBlockEntity(PEDESTAL, PedestalBlockEntity.class);
	}

	private static Recorder record(GameTestHelper helper) {
		Recorder recorder = new Recorder();
		RECORDERS.put(helper.absolutePos(PEDESTAL), recorder);
		return recorder;
	}

	private static void click(GameTestHelper helper, ServerPlayer player, ItemStack hand) {
		player.setItemInHand(InteractionHand.MAIN_HAND, hand);
		BlockPos pos = helper.absolutePos(PEDESTAL);
		player.gameMode.useItemOn(player, helper.getLevel(), hand, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	private static ServerPlayer join(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 4.0, 3.5)));
		return player;
	}

	private static void leave(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}

	private static void checkSlot(GameTestHelper helper, Slot slot, int index, int x, int y) {
		check(helper, slot.getContainerSlot() == index && slot.x == x && slot.y == y,
				"slot " + slot.getContainerSlot() + " at " + slot.x + ", " + slot.y + " instead of " + index + " at " + x + ", " + y);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
