package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.Ee2Tablet;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.TransmutationGeometry;
import com.goodoldtimes.ee2.TransmutationMenu;
import com.goodoldtimes.ee2.TransmutationState;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Lock;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.HashedStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.inventory.RemoteSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the transmutation tablet of Equivalent Exchange 2. */
public class Ee2TabletGameTests {
	private static final BlockPos TABLET = new BlockPos(2, 2, 2);
	private static final UUID ALICE = new UUID(1, 2);
	private static final UUID BOB = new UUID(3, 4);
	private static final Set<String> KNOWN = Set.of("minecraft:cobblestone", "minecraft:iron_ingot", "good-old-times:red_matter");

	@GameTest
	public void theStateOfAPlayerSurvivesASave(GameTestHelper helper) {
		TransmutationState state = new TransmutationState();
		state.entry(ALICE).keep(grid(5_000_000_000L, Lock.FUEL, KNOWN, true));
		check(helper, state.isDirty(), "the change is not marked to be saved");
		TransmutationState.Entry read = decode(encode(state)).entry(ALICE);
		check(helper, read.latent() == 5_000_000_000L, "latent " + read.latent());
		check(helper, read.lock() == Lock.FUEL, "lock " + read.lock());
		check(helper, read.known().equals(KNOWN), "known " + read.known());
		check(helper, read.tomeRead(), "the tome was forgotten");
		helper.succeed();
	}

	/** The keys of the file, which a saved world depends on. */
	@GameTest
	public void theSavedFormHasItsKeys(GameTestHelper helper) {
		TransmutationState state = new TransmutationState();
		state.entry(ALICE).keep(grid(7, Lock.MATTER, KNOWN, false));
		CompoundTag document = (CompoundTag) encode(state);
		check(helper, document.keySet().equals(Set.of("players")), "keys " + document.keySet());
		CompoundTag player = document.getListOrEmpty("players").getCompoundOrEmpty(0);
		check(helper, player.keySet().equals(Set.of("uuid", "latent", "lock", "known", "tome")), "keys of a player " + player.keySet());
		check(helper, player.getStringOr("lock", "").equals("matter"), "lock " + player.get("lock"));
		helper.succeed();
	}

	@GameTest
	public void anItemThatNoLongerExistsIsForgotten(GameTestHelper helper) {
		TransmutationState state = new TransmutationState();
		state.entry(ALICE).keep(grid(7, Lock.NONE, KNOWN, false));
		CompoundTag document = (CompoundTag) encode(state);
		var known = document.getListOrEmpty("players").getCompoundOrEmpty(0).getListOrEmpty("known");
		known.add(StringTag.valueOf("good-old-times:removed_long_ago"));
		known.add(StringTag.valueOf("Not an id"));
		TransmutationState.Entry read = decode(document).entry(ALICE);
		check(helper, read.known().equals(KNOWN) && read.latent() == 7, "known " + read.known() + ", latent " + read.latent());
		helper.succeed();
	}

	@GameTest
	public void twoPlayersShareNothing(GameTestHelper helper) {
		TransmutationState state = new TransmutationState();
		state.entry(ALICE).keep(grid(100, Lock.MATTER, KNOWN, true));
		TransmutationState.Entry bob = state.entry(BOB);
		check(helper, bob.latent() == 0 && bob.lock() == Lock.NONE && bob.known().isEmpty() && !bob.tomeRead(), "Bob starts with what is Alice's");
		bob.keep(grid(5, Lock.FUEL, Set.of("minecraft:coal"), false));
		TransmutationState read = decode(encode(state));
		check(helper, read.entry(ALICE).latent() == 100 && read.entry(ALICE).known().equals(KNOWN), "Alice changed with Bob");
		check(helper, read.entry(BOB).latent() == 5 && read.entry(BOB).known().equals(Set.of("minecraft:coal")), "Bob's state is lost");
		helper.succeed();
	}

	/** A player at the tablet, with the portable one in the hand; {@link #close} takes the player out of the world. */
	private record Table(GameTestHelper helper, ServerPlayer player, TransmutationMenu menu) implements AutoCloseable {
		private void put(int slot, ItemStack stack) {
			menu.setCarried(stack);
			click(slot, 0, ContainerInput.PICKUP);
		}

		private void click(int slot, int button, ContainerInput input) {
			menu.clicked(slot, button, input, player);
		}

		private ItemStack at(int slot) {
			return menu.getSlot(slot).getItem();
		}

		/** The slot of the result that shows {@code item}. */
		private int result(Item item) {
			for (int slot = TransmutationGrid.FIRST_RESULT; slot < TransmutationGrid.SLOTS; slot++) {
				if (at(slot).is(item)) {
					return slot;
				}
			}
			throw helper.assertionException(Component.literal("no result shows " + item + ": " + shown()));
		}

		private List<ItemStack> shown() {
			return menu.slots.subList(TransmutationGrid.FIRST_RESULT, TransmutationGrid.SLOTS).stream().map(Slot::getItem).filter(stack -> !stack.isEmpty()).toList();
		}

		private TransmutationState.Entry state() {
			return state(helper, player);
		}

		private static TransmutationState.Entry state(GameTestHelper helper, ServerPlayer player) {
			return TransmutationState.of(helper.getLevel().getServer()).entry(player.getUUID());
		}

		/** The stacks lying around, which are taken away. */
		private List<ItemStack> thrown() {
			List<ItemStack> thrown = new ArrayList<>();
			for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(4))) {
				thrown.add(entity.getItem().copy());
				entity.discard();
			}
			return thrown;
		}

		/** Every slot of the inventory full of dirt, the tablet in the hand kept. */
		private void fillInventory() {
			for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
				if (player.getInventory().getItem(slot).isEmpty()) {
					player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
				}
			}
		}

		@Override
		public void close() {
			player.level().getServer().getPlayerList().remove(player);
			thrown();
		}
	}

	/** The menu's number of a slot of the inventory, 9 to 35. */
	private static int inventorySlot(int slot) {
		return TransmutationGrid.SLOTS + slot - Inventory.SELECTION_SIZE;
	}

	@SuppressWarnings("removal")
	private static ServerPlayer join(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(4.5, 2, 4.5)));
		return player;
	}

	private static Table open(GameTestHelper helper, long latent, Lock lock, Item... known) {
		ServerPlayer player = join(helper);
		Set<String> ids = Stream.of(known).map(item -> BuiltInRegistries.ITEM.getKey(item).toString()).collect(Collectors.toSet());
		Table.state(helper, player).keep(grid(latent, lock, ids, false));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ee2Tablet.PORTABLE_TRANSMUTATION_TABLET));
		player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		return new Table(helper, player, menu(helper, player));
	}

	private static TransmutationMenu menu(GameTestHelper helper, ServerPlayer player) {
		if (player.containerMenu instanceof TransmutationMenu menu) {
			return menu;
		}
		throw helper.assertionException(Component.literal("the tablet did not open: " + player.containerMenu));
	}

	@GameTest
	public void theSlotsAreWhereTheScreenDrawsThem(GameTestHelper helper) {
		try (Table table = open(helper, 0, Lock.NONE)) {
			for (int slot = 0; slot < TransmutationGrid.SLOTS; slot++) {
				checkPosition(helper, table, slot, TransmutationGeometry.SLOTS.get(slot).x(), TransmutationGeometry.SLOTS.get(slot).y());
			}
			for (int cell = 0; cell < Inventory.INVENTORY_SIZE; cell++) {
				int row = cell / Inventory.SELECTION_SIZE;
				checkPosition(helper, table, TransmutationGrid.SLOTS + cell,
						TransmutationGeometry.INVENTORY_X + cell % Inventory.SELECTION_SIZE * TransmutationGeometry.SLOT_STEP,
						row == 3 ? TransmutationGeometry.HOTBAR_Y : TransmutationGeometry.INVENTORY_Y + row * TransmutationGeometry.SLOT_STEP);
			}
		}
		helper.succeed();
	}

	private static void checkPosition(GameTestHelper helper, Table table, int index, int x, int y) {
		Slot slot = table.menu.getSlot(index);
		check(helper, slot.x == x && slot.y == y, "slot " + index + " is at " + slot.x + ", " + slot.y);
	}

	@GameTest
	public void anInputTeachesItsItemAndOffersIt(GameTestHelper helper) {
		try (Table table = open(helper, 0, Lock.NONE)) {
			table.put(0, new ItemStack(Items.COBBLESTONE, 5));
			check(helper, table.at(0).getCount() == 5 && table.menu.getCarried().isEmpty(), "input " + table.at(0));
			check(helper, table.state().known().equals(Set.of("minecraft:cobblestone")), "known " + table.state().known());
			check(helper, table.menu.energy() == 1 && table.menu.lock() == Lock.MATTER, "energy " + table.menu.energy() + ", " + table.menu.lock());
			check(helper, table.at(table.result(Items.COBBLESTONE)).getCount() == 1, "result " + table.shown());
		}
		helper.succeed();
	}

	@GameTest
	public void aBurnedStackBecomesLatentEnergy(GameTestHelper helper) {
		try (Table table = open(helper, 0, Lock.NONE)) {
			table.put(TransmutationGrid.BURN, new ItemStack(Ee2Materials.RED_MATTER, 64));
			check(helper, table.menu.getCarried().isEmpty() && table.at(TransmutationGrid.BURN).isEmpty(), "the stack was not consumed");
			check(helper, table.menu.energy() == 29_884_416 && table.state().latent() == 29_884_416, "energy " + table.menu.energy());
			check(helper, table.state().known().contains("good-old-times:red_matter"), "not learned");
			check(helper, table.thrown().isEmpty(), "something was thrown");
		}
		helper.succeed();
	}

	/** Each of the four parts the energy is sent in reaches the client's menu, through the 16 bits a data slot has. */
	@GameTest
	public void theClientReadsTheWholeEnergy(GameTestHelper helper) {
		for (long energy : new long[] {29_884_416L, 5_000_000_000L, 0x7ABC_8DEF_9123_F456L}) {
			try (Table table = open(helper, energy, Lock.MATTER)) {
				TransmutationMenu client = TransmutationMenu.client(1, table.player.getInventory());
				table.menu.setSynchronizer(sendTo(client));
				check(helper, client.energy() == energy, "sent " + energy + ", read " + client.energy());
				check(helper, client.lock() == Lock.MATTER, "lock " + client.lock());
				check(helper, client.getSlot(0).mayPlace(new ItemStack(Items.GOLD_INGOT)) && !client.getSlot(0).mayPlace(new ItemStack(Items.CHARCOAL)),
						"the client's slots do not follow the lock");
			}
		}
		helper.succeed();
	}

	private static ContainerSynchronizer sendTo(TransmutationMenu client) {
		return new ContainerSynchronizer() {
			@Override
			public void sendInitialData(AbstractContainerMenu menu, List<ItemStack> items, ItemStack carried, int[] data) {
				for (int index = 0; index < data.length; index++) {
					sendDataChange(menu, index, data[index]);
				}
			}

			@Override
			public void sendDataChange(AbstractContainerMenu menu, int index, int value) {
				client.setData(index, (short) value);
			}

			@Override
			public void sendSlotChange(AbstractContainerMenu menu, int slot, ItemStack stack) {
			}

			@Override
			public void sendCarriedChange(AbstractContainerMenu menu, ItemStack stack) {
			}

			@Override
			public RemoteSlot createSlot() {
				return RemoteSlot.PLACEHOLDER;
			}
		};
	}

	@GameTest
	public void takingAResultPaysWithTheInput(GameTestHelper helper) {
		try (Table table = open(helper, 0, Lock.NONE)) {
			table.put(0, new ItemStack(Items.GOLD_INGOT));
			table.put(TransmutationGrid.TARGET, new ItemStack(Items.IRON_INGOT));
			table.click(TransmutationGrid.FIRST_RESULT, 0, ContainerInput.PICKUP);
			check(helper, ItemStack.matches(table.menu.getCarried(), new ItemStack(Items.IRON_INGOT)), "in the hand " + table.menu.getCarried());
			check(helper, table.at(0).isEmpty() && table.at(TransmutationGrid.TARGET).getCount() == 1, "the gold or the target is wrong");
			check(helper, table.state().latent() == 1792 && table.menu.energy() == 1792, "latent " + table.state().latent());
			table.click(TransmutationGrid.FIRST_RESULT, 0, ContainerInput.PICKUP);
			check(helper, table.menu.getCarried().getCount() == 2 && table.state().latent() == 1536, "the second one: " + table.menu.getCarried());
		}
		helper.succeed();
	}

	/** The gold is taken out before the iron is clicked: it no longer pays for it. */
	@GameTest
	public void aResultWithoutEnergyIsRefused(GameTestHelper helper) {
		try (Table table = open(helper, 0, Lock.NONE)) {
			table.put(TransmutationGrid.TARGET, new ItemStack(Items.IRON_INGOT));
			table.put(0, new ItemStack(Items.GOLD_INGOT));
			check(helper, table.at(TransmutationGrid.FIRST_RESULT).is(Items.IRON_INGOT), "shown " + table.shown());
			table.menu.getSlot(0).set(ItemStack.EMPTY);
			check(helper, table.shown().isEmpty(), "still shown " + table.shown());
			table.click(TransmutationGrid.FIRST_RESULT, 0, ContainerInput.PICKUP);
			table.click(TransmutationGrid.FIRST_RESULT, 0, ContainerInput.QUICK_MOVE);
			check(helper, table.menu.getCarried().isEmpty() && !table.player.getInventory().contains(new ItemStack(Items.IRON_INGOT)), "iron for nothing");
			check(helper, table.state().latent() == 0, "latent " + table.state().latent());
		}
		helper.succeed();
	}

	@GameTest
	public void theFuelLockRefusesMatter(GameTestHelper helper) {
		try (Table table = open(helper, 100, Lock.FUEL)) {
			for (int slot = 0; slot <= TransmutationGrid.BURN; slot++) {
				table.put(slot, new ItemStack(Items.GOLD_INGOT));
				check(helper, table.menu.getCarried().is(Items.GOLD_INGOT) && table.at(slot).isEmpty(), "slot " + slot + " took gold");
			}
			table.menu.setCarried(ItemStack.EMPTY);
			table.player.getInventory().setItem(9, new ItemStack(Items.GOLD_INGOT));
			table.click(inventorySlot(9), 0, ContainerInput.QUICK_MOVE);
			check(helper, table.player.getInventory().getItem(9).is(Items.GOLD_INGOT) && table.thrown().isEmpty(), "a shift-click moved gold");
			table.put(0, new ItemStack(Items.CHARCOAL));
			check(helper, table.at(0).is(Items.CHARCOAL), "charcoal refused");
			check(helper, table.state().latent() == 100, "latent " + table.state().latent());
		}
		helper.succeed();
	}

	@GameTest
	public void theTomeBurnedUnderTheFuelLockTeachesEverything(GameTestHelper helper) {
		try (Table table = open(helper, 5000, Lock.FUEL)) {
			table.put(TransmutationGrid.BURN, new ItemStack(Ee2Tablet.ALCHEMICAL_TOME));
			check(helper, table.menu.getCarried().isEmpty() && table.thrown().isEmpty(), "the tome was not consumed");
			check(helper, table.state().tomeRead() && table.state().latent() == 5000, "tome " + table.state().tomeRead());
			check(helper, table.menu.lock() == Lock.FUEL && table.shown().size() > 1, "shown " + table.shown());
			table.result(Items.CHARCOAL);
		}
		helper.succeed();
	}

	@GameTest
	public void theTomeInAnInputIsThrownBackUnread(GameTestHelper helper) {
		try (Table table = open(helper, 5000, Lock.MATTER, Items.IRON_INGOT)) {
			table.put(0, new ItemStack(Ee2Tablet.ALCHEMICAL_TOME));
			List<ItemStack> thrown = table.thrown();
			check(helper, table.at(0).isEmpty() && thrown.size() == 1 && thrown.getFirst().is(Ee2Tablet.ALCHEMICAL_TOME), "thrown " + thrown);
			check(helper, !table.state().tomeRead(), "the tome was read");
			table.put(TransmutationGrid.TARGET, new ItemStack(Ee2Tablet.ALCHEMICAL_TOME));
			check(helper, table.at(TransmutationGrid.TARGET).is(Ee2Tablet.ALCHEMICAL_TOME) && table.shown().isEmpty(), "with a target worth 0, shown " + table.shown());
		}
		helper.succeed();
	}

	/** Closed, by death or by a disconnection, each stack is in the world once, and the energy it stood for is not kept. */
	@GameTest
	public void closingThrowsWhatIsOnTheTablet(GameTestHelper helper) {
		closing(helper, ServerPlayer::closeContainer);
		closing(helper, player -> player.die(helper.getLevel().damageSources().genericKill()));
		closing(helper, player -> {
			player.disconnect();
			player.level().getServer().getPlayerList().remove(player);
		});
		helper.succeed();
	}

	private static void closing(GameTestHelper helper, Consumer<ServerPlayer> end) {
		Table table = open(helper, 7, Lock.NONE);
		table.player.getInventory().clearContent();
		List<Item> items = List.of(Items.COBBLESTONE, Items.DIRT, Items.SAND, Items.GRAVEL, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.LAPIS_LAZULI, Items.OBSIDIAN);
		for (int slot = 0; slot < items.size(); slot++) {
			table.put(slot, new ItemStack(items.get(slot), 3));
			check(helper, table.at(slot).getCount() == 3, "slot " + slot + " refused " + items.get(slot));
		}
		end.accept(table.player);
		if (table.player.hasContainerOpen()) {
			table.player.closeContainer();
		}
		table.menu.removed(table.player); // a second closing finds the slots empty
		List<ItemStack> thrown = table.thrown();
		for (Item item : items) {
			check(helper, thrown.stream().filter(stack -> stack.is(item) && stack.getCount() == 3).count() == 1, item + " in " + thrown);
		}
		check(helper, thrown.size() == items.size() && table.player.getInventory().isEmpty(), "thrown " + thrown);
		check(helper, table.state().latent() == 7, "latent " + table.state().latent());
		check(helper, table.state().known().size() == items.size() - 1, "the target was learned: " + table.state().known());
		if (!table.player.hasDisconnected()) {
			table.close();
		}
	}

	/**
	 * Killed with a stack on the cursor: the game empties the hands but not the cursor, and the menu must not hand it to an
	 * inventory that is lost with the dead player. The player is only ticked, as the game does, until the game removes the body.
	 */
	@GameTest(maxTicks = 60)
	public void aDeadPlayersTabletLosesNothing(GameTestHelper helper) {
		Table table = dying(helper);
		helper.runAfterDelay(3, () -> {
			check(helper, table.player.containerMenu == table.menu, "the tablet closed before the body left");
			long latent = table.state().latent();
			table.player.connection.handleContainerClick(new ServerboundContainerClickPacket(table.menu.containerId, table.menu.getStateId(),
					(short) table.result(Items.IRON_INGOT), (byte) 0, ContainerInput.QUICK_MOVE, Int2ObjectMaps.emptyMap(), HashedStack.EMPTY));
			check(helper, table.state().latent() == latent && table.player.getInventory().isEmpty(), "a dead player took a result");
		});
		helper.onEachTick(() -> {
			if (!table.player.isRemoved()) {
				table.player.doTick();
			}
		});
		helper.runAfterDelay(40, () -> {
			check(helper, table.player.isRemoved(), "the body is still there");
			checkNothingLost(helper, table);
			helper.succeed();
		});
	}

	/** The client may close the screen before it knows that the player died: that request has no check for the living. */
	@GameTest
	public void closingTheTabletOfADeadPlayerLosesNothing(GameTestHelper helper) {
		Table table = dying(helper);
		table.player.doCloseContainer();
		checkNothingLost(helper, table);
		helper.succeed();
	}

	/** A player killed with a charged star on the cursor, gold in an input, iron as the target and diamonds in the inventory. */
	private static Table dying(GameTestHelper helper) {
		Table table = open(helper, 1000, Lock.MATTER, Items.IRON_INGOT);
		table.put(0, new ItemStack(Items.GOLD_INGOT, 3));
		table.put(TransmutationGrid.TARGET, new ItemStack(Items.IRON_INGOT, 2));
		table.player.getInventory().setItem(9, new ItemStack(Items.DIAMOND, 5));
		table.menu.setCarried(star(500));
		// What a fatal hit does; the mock player, whose client never finishes loading, takes no damage.
		table.player.setHealth(0.0F);
		table.player.die(helper.getLevel().damageSources().genericKill());
		check(helper, table.player.isDeadOrDying() && table.player.getInventory().isEmpty(), "the player is alive or kept the inventory");
		return table;
	}

	/** Everything {@link #dying} had is in the world, once. */
	private static void checkNothingLost(GameTestHelper helper, Table table) {
		List<ItemStack> thrown = table.thrown();
		boolean emptied = table.menu.getCarried().isEmpty() && table.player.getInventory().isEmpty();
		table.close();
		check(helper, emptied, "the dead player kept something");
		check(helper, thrown.stream().filter(stack -> ItemStack.matches(stack, star(500))).count() == 1, "the star of the cursor is not in " + thrown);
		check(helper, total(thrown, Items.GOLD_INGOT) == 3 && total(thrown, Items.IRON_INGOT) == 2 && total(thrown, Items.DIAMOND) == 5
				&& total(thrown, Ee2Tablet.PORTABLE_TRANSMUTATION_TABLET) == 1, "lost or doubled: " + thrown);
		check(helper, thrown.stream().mapToInt(ItemStack::getCount).sum() == 12, "too much in " + thrown);
	}

	private static int total(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	@GameTest
	public void twoPlayersAtOneBlockHaveTheirOwnEnergy(GameTestHelper helper) {
		helper.setBlock(TABLET, Ee2Tablet.TRANSMUTATION_TABLET);
		ServerPlayer alice = join(helper);
		ServerPlayer bob = join(helper);
		helper.useBlock(TABLET, alice);
		helper.useBlock(TABLET, bob);
		Table hers = new Table(helper, alice, menu(helper, alice));
		Table his = new Table(helper, bob, menu(helper, bob));
		try (hers; his) {
			hers.put(TransmutationGrid.BURN, new ItemStack(Items.GOLD_INGOT));
			check(helper, hers.menu.energy() == 2048 && his.menu.energy() == 0, "energy " + hers.menu.energy() + " and " + his.menu.energy());
			check(helper, his.state().known().isEmpty() && his.shown().isEmpty(), "Bob knows " + his.state().known());
			check(helper, hers.menu.stillValid(alice), "closed at the block");
			alice.snapTo(helper.absoluteVec(new Vec3(40, 2, 2)));
			check(helper, !hers.menu.stillValid(alice), "open far from the block");
			helper.setBlock(TABLET, Blocks.AIR);
			check(helper, !his.menu.stillValid(bob), "open without the block");
		}
		helper.succeed();
	}

	@GameTest
	public void theBlockIsALowPlateThatPistonsDoNotMove(GameTestHelper helper) {
		helper.setBlock(TABLET, Ee2Tablet.TRANSMUTATION_TABLET);
		var state = helper.getBlockState(TABLET);
		var bounds = state.getShape(helper.getLevel(), helper.absolutePos(TABLET)).bounds();
		check(helper, Math.abs(bounds.maxY - 0.2) < 1.0e-9 && bounds.minX == 0 && bounds.maxX == 1 && bounds.minZ == 0 && bounds.maxZ == 1, "shape " + bounds);
		check(helper, state.getDestroySpeed(helper.getLevel(), helper.absolutePos(TABLET)) == 1.5F && state.getBlock().getExplosionResistance() == 0, "hardness or resistance");
		check(helper, state.requiresCorrectToolForDrops() && !state.canOcclude() && state.getPistonPushReaction() == PushReaction.IMMOVEABLE, "tool, occlusion or piston");
		helper.succeed();
	}

	/** With the extra key too, as in the original; it closes when no hand holds the tablet. */
	@GameTest
	public void thePortableTabletOpensTheSameState(GameTestHelper helper) {
		try (Table table = open(helper, 300, Lock.NONE)) {
			check(helper, table.menu.energy() == 300 && table.menu.stillValid(table.player), "energy " + table.menu.energy());
			table.player.closeContainer();
			Ee2Power.handle(table.player, 0);
			TransmutationMenu again = menu(helper, table.player);
			check(helper, again != table.menu && again.energy() == 300, "energy with the key " + again.energy());
			table.player.setItemInHand(InteractionHand.OFF_HAND, table.player.getMainHandItem());
			table.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			check(helper, again.stillValid(table.player), "closed with the tablet in the other hand");
			table.player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
			check(helper, !again.stillValid(table.player), "open without the tablet");
		}
		helper.succeed();
	}

	@GameTest
	public void aStarInAnInputIsFilledAndPays(GameTestHelper helper) {
		try (Table table = open(helper, 60_000, Lock.MATTER, Items.IRON_INGOT)) {
			table.put(3, star(1000));
			check(helper, KleinStarItem.points(table.at(3)) == 50_000 && table.state().latent() == 11_000, "points " + KleinStarItem.points(table.at(3)));
			check(helper, table.menu.energy() == 61_000, "energy " + table.menu.energy());
			table.click(3, 0, ContainerInput.PICKUP);
			check(helper, KleinStarItem.points(table.menu.getCarried()) == 50_000 && table.menu.energy() == 11_000, "taken with " + table.menu.getCarried());
		}
		try (Table table = open(helper, 0, Lock.NONE, Items.IRON_INGOT)) {
			table.put(0, star(1000));
			table.click(table.result(Items.IRON_INGOT), 0, ContainerInput.PICKUP);
			check(helper, table.menu.getCarried().is(Items.IRON_INGOT) && KleinStarItem.points(table.at(0)) == 744, "points left " + KleinStarItem.points(table.at(0)));
		}
		helper.succeed();
	}

	/** The worn tool is offered as worn, so buying and burning it neither makes nor loses energy. */
	@GameTest
	public void aWornTargetIsSoldWornAtItsWornPrice(GameTestHelper helper) {
		ItemStack worn = new ItemStack(Items.DIAMOND_PICKAXE);
		worn.setDamageValue(1000);
		int price = Ee2Emc.of(worn);
		check(helper, price > 0 && price < Ee2Emc.of(new ItemStack(Items.DIAMOND_PICKAXE)), "price " + price);
		try (Table table = open(helper, price, Lock.MATTER)) {
			table.put(TransmutationGrid.TARGET, worn.copy());
			check(helper, ItemStack.matches(table.at(TransmutationGrid.FIRST_RESULT), worn), "shown " + table.shown());
			table.click(TransmutationGrid.FIRST_RESULT, 0, ContainerInput.PICKUP);
			check(helper, ItemStack.matches(table.menu.getCarried(), worn) && table.state().latent() == 0, "latent " + table.state().latent());
			table.click(TransmutationGrid.BURN, 0, ContainerInput.PICKUP);
			check(helper, table.menu.getCarried().isEmpty() && table.state().latent() == price, "burned for " + table.state().latent() + ", bought for " + price);
		}
		helper.succeed();
	}

	/** At the price of the charged star, as the original; the tablet never sells points. */
	@GameTest
	public void aStarAsTargetIsSoldEmpty(GameTestHelper helper) {
		try (Table table = open(helper, 100, Lock.NONE)) {
			table.put(TransmutationGrid.TARGET, star(50));
			table.click(TransmutationGrid.FIRST_RESULT, 0, ContainerInput.PICKUP);
			check(helper, ItemStack.matches(table.menu.getCarried(), star(0)), "in the hand " + table.menu.getCarried());
			check(helper, table.state().latent() == 76 && KleinStarItem.points(table.at(TransmutationGrid.TARGET)) == 50, "latent " + table.state().latent());
		}
		helper.succeed();
	}

	@GameTest
	public void aShiftClickPaysOnlyForWhatFits(GameTestHelper helper) {
		try (Table table = open(helper, 100, Lock.MATTER, Items.COBBLESTONE)) {
			table.fillInventory();
			int cobblestone = table.result(Items.COBBLESTONE);
			table.click(cobblestone, 0, ContainerInput.QUICK_MOVE);
			check(helper, table.state().latent() == 100 && count(table, Items.COBBLESTONE) == 0 && table.thrown().isEmpty(), "with no room, latent " + table.state().latent());
			table.player.getInventory().setItem(20, new ItemStack(Items.COBBLESTONE, 40));
			table.click(cobblestone, 0, ContainerInput.QUICK_MOVE);
			check(helper, table.state().latent() == 76 && table.player.getInventory().getItem(20).getCount() == 64, "with room for 24, latent " + table.state().latent());
			check(helper, table.thrown().isEmpty(), "something was thrown");
		}
		helper.succeed();
	}

	/** The clicks the game repeats while a slot shows the same item do not empty the tablet. */
	@GameTest
	public void aClickOnAResultGivesOneStackAtMost(GameTestHelper helper) {
		try (Table table = open(helper, 29_884_416, Lock.MATTER, Items.COBBLESTONE)) {
			int cobblestone = table.result(Items.COBBLESTONE);
			table.click(cobblestone, 0, ContainerInput.QUICK_MOVE);
			check(helper, count(table, Items.COBBLESTONE) == 64 && table.state().latent() == 29_884_352, "a shift-click gave " + count(table, Items.COBBLESTONE));
			table.click(cobblestone, 0, ContainerInput.THROW);
			table.click(cobblestone, 1, ContainerInput.THROW);
			table.click(cobblestone, 5, ContainerInput.SWAP);
			table.click(cobblestone, 0, ContainerInput.PICKUP_ALL);
			check(helper, table.state().latent() == 29_884_352 && table.thrown().isEmpty(), "a refused click cost " + (29_884_352 - table.state().latent()));
			table.menu.setCarried(new ItemStack(Items.COBBLESTONE));
			table.click(inventorySlot(35), 0, ContainerInput.PICKUP_ALL);
			check(helper, table.state().latent() == 29_884_352 && table.menu.getCarried().getCount() == 64, "a double click gathered a result");
		}
		helper.succeed();
	}

	/** With energy for ten: were the click let through, the game would throw all ten and stop, so this test fails instead of hanging. */
	@GameTest
	public void throwingAResultIsRefused(GameTestHelper helper) {
		try (Table table = open(helper, 10, Lock.MATTER, Items.COBBLESTONE)) {
			table.click(table.result(Items.COBBLESTONE), 1, ContainerInput.THROW);
			List<ItemStack> thrown = table.thrown();
			check(helper, table.state().latent() == 10 && thrown.isEmpty(), "latent " + table.state().latent() + ", thrown " + total(thrown, Items.COBBLESTONE));
		}
		helper.succeed();
	}

	@GameTest
	public void aShiftClickOutOfAnInputLosesNothing(GameTestHelper helper) {
		try (Table table = open(helper, 0, Lock.NONE)) {
			table.put(0, star(500));
			table.fillInventory();
			table.click(0, 0, ContainerInput.QUICK_MOVE);
			check(helper, ItemStack.matches(table.at(0), star(500)), "left in the slot " + table.at(0));
			table.player.getInventory().setItem(20, ItemStack.EMPTY);
			table.click(0, 0, ContainerInput.QUICK_MOVE);
			check(helper, table.at(0).isEmpty() && ItemStack.matches(table.player.getInventory().getItem(20), star(500)), "not moved");
			check(helper, table.menu.energy() == 0 && table.thrown().isEmpty(), "energy " + table.menu.energy());
		}
		helper.succeed();
	}

	/** The inputs full, a ninth stack stays in the inventory: neither the target nor the burn slot takes it. */
	@GameTest
	public void aShiftClickInFillsOnlyTheInputs(GameTestHelper helper) {
		try (Table table = open(helper, 0, Lock.NONE)) {
			for (int slot = 0; slot <= TransmutationGrid.INPUTS; slot++) {
				table.player.getInventory().setItem(9 + slot, new ItemStack(Items.GOLD_INGOT, 64));
				table.click(inventorySlot(9 + slot), 0, ContainerInput.QUICK_MOVE);
			}
			for (int slot = 0; slot < TransmutationGrid.INPUTS; slot++) {
				check(helper, table.at(slot).getCount() == 64, "input " + slot + " has " + table.at(slot));
			}
			check(helper, table.at(TransmutationGrid.TARGET).isEmpty() && table.state().latent() == 0, "the target or the burn slot took gold");
			check(helper, count(table, Items.GOLD_INGOT) == 64, "gold left " + count(table, Items.GOLD_INGOT));
			table.click(0, 0, ContainerInput.QUICK_MOVE);
			table.player.getInventory().setItem(9, new ItemStack(Ee2Tablet.ALCHEMICAL_TOME));
			table.click(inventorySlot(9), 0, ContainerInput.QUICK_MOVE);
			check(helper, table.player.getInventory().getItem(9).is(Ee2Tablet.ALCHEMICAL_TOME) && table.thrown().isEmpty(), "the tome moved");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void learningIsSaidForOneSecond(GameTestHelper helper) {
		Table table = open(helper, 0, Lock.NONE);
		check(helper, table.menu.learnedTicks() == 0, "said at the start");
		table.put(0, new ItemStack(Items.COBBLESTONE));
		check(helper, table.menu.learnedTicks() == TransmutationMenu.LEARNED_TICKS && TransmutationMenu.LEARNED_TICKS == 20, "starts at " + table.menu.learnedTicks());
		helper.runAfterDelay(10, () -> {
			table.put(1, new ItemStack(Items.COBBLESTONE));
			check(helper, table.menu.learnedTicks() == 10, "after 10 ticks " + table.menu.learnedTicks());
		});
		helper.runAfterDelay(25, () -> {
			int left = table.menu.learnedTicks();
			table.close();
			check(helper, left == 0, "after 25 ticks " + left);
			helper.succeed();
		});
	}

	@GameTest
	public void theTomeAsksForTwoFullStars(GameTestHelper helper) {
		long full = Ee2Klein.KLEIN_STAR_OMEGA.capacity();
		for (boolean mirrored : new boolean[] {false, true}) {
			check(helper, tome(helper, mirrored, full, full).is(Ee2Tablet.ALCHEMICAL_TOME), "no tome from two full stars");
			check(helper, tome(helper, mirrored, full, full - 1).isEmpty(), "a tome with a star 1 EMC short");
			check(helper, tome(helper, mirrored, 0, full).isEmpty(), "a tome with an empty star");
		}
		helper.succeed();
	}

	private static ItemStack tome(GameTestHelper helper, boolean mirrored, long left, long right) {
		Item first = mirrored ? Ee2Materials.HIGH_COVALENCE_DUST : Ee2Materials.LOW_COVALENCE_DUST;
		Item last = mirrored ? Ee2Materials.LOW_COVALENCE_DUST : Ee2Materials.HIGH_COVALENCE_DUST;
		ItemStack leftStar = new ItemStack(Ee2Klein.KLEIN_STAR_OMEGA);
		KleinStarItem.setPoints(leftStar, left);
		ItemStack rightStar = new ItemStack(Ee2Klein.KLEIN_STAR_OMEGA);
		KleinStarItem.setPoints(rightStar, right);
		CraftingInput input = CraftingInput.of(3, 3, List.of(
				new ItemStack(first), new ItemStack(Ee2Materials.MEDIUM_COVALENCE_DUST), new ItemStack(last),
				leftStar, new ItemStack(Items.BOOK), rightStar,
				new ItemStack(last), new ItemStack(Ee2Materials.MEDIUM_COVALENCE_DUST), new ItemStack(first)));
		return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	/** An Ein. */
	private static ItemStack star(long points) {
		ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_EIN);
		KleinStarItem.setPoints(star, points);
		return star;
	}

	private static int count(Table table, Item item) {
		return table.player.getInventory().countItem(item);
	}

	private static TransmutationGrid grid(long latent, Lock lock, Set<String> known, boolean tomeRead) {
		TransmutationGrid grid = new TransmutationGrid();
		grid.setLatent(latent);
		grid.setLock(lock);
		known.forEach(grid::learn);
		grid.setTomeRead(tomeRead);
		return grid;
	}

	private static Tag encode(TransmutationState state) {
		return TransmutationState.TYPE.codec().encodeStart(NbtOps.INSTANCE, state).getOrThrow();
	}

	private static TransmutationState decode(Tag document) {
		return TransmutationState.TYPE.codec().parse(NbtOps.INSTANCE, document).getOrThrow();
	}

	private static void check(GameTestHelper helper, boolean holds, String otherwise) {
		if (!holds) {
			throw helper.assertionException(Component.literal(otherwise));
		}
	}
}
