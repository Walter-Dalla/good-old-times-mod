package com.goodoldtimes.ee2;

import java.util.Optional;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.transmutation.TransmutationGrid;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Lock;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Piece;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Result;
import com.goodoldtimes.ee2.transmutation.TransmutationRule;
import com.goodoldtimes.ee2.transmutation.TransmutationRule.Reading;
import com.goodoldtimes.ee2.transmutation.TransmutationRule.Rejected;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The transmutation tablet in use ({@code docs/modpack/equivalent-exchange-2-mesa.md}): {@link TransmutationRule} over the
 * real stacks in the slots and the {@link TransmutationState} of the player who opened it. The slots have the numbers of
 * {@link TransmutationGrid}, followed by the player's 36. Only the server applies the rule; the client is told the energy,
 * the lock and whether something was just learned.
 */
public class TransmutationMenu extends AbstractContainerMenu {
	/** How long the screen says that something was learned: about the second of the original, which counted 60 drawn frames. */
	public static final int LEARNED_TICKS = 20;

	/** The energy is sent in parts of 16 bits, the lowest first: a data slot carries no more. */
	private static final int ENERGY_PARTS = 4;
	private static final int PART_BITS = 16;
	private static final int PART_MASK = 0xFFFF;
	private static final int DATA_LOCK = ENERGY_PARTS;
	private static final int DATA_LEARNED = DATA_LOCK + 1;
	private static final int DATA_COUNT = DATA_LEARNED + 1;

	/** Where a rejected piece appears, below the eyes, and the ticks before it can be picked up. */
	private static final double THROWN_BELOW_EYES = 0.5;
	private static final int THROWN_PICKUP_DELAY = 1;

	private final TransmutationRule rule = new TransmutationRule(EmcTable.get(), id -> Ee2Emc.isFuel(new ItemStack(item(id))));
	private final TransmutationGrid grid = new TransmutationGrid();
	private final Player player;
	/** The saved state of the player; null on the client. */
	private final TransmutationState.@Nullable Entry entry;
	private final Predicate<Player> valid;
	/** The inputs and the target. */
	private final SimpleContainer placed = new SimpleContainer(TransmutationGrid.TARGET + 1) {
		@Override
		public void setChanged() {
			super.setChanged();
			recalculate();
		}
	};
	private final SimpleContainer results = new SimpleContainer(TransmutationGrid.SLOTS - TransmutationGrid.FIRST_RESULT);
	private final ContainerData data;
	/** While true the slots are being written, or are gone: their changes start no recalculation. */
	private boolean writing;
	/** Game time until which something counts as just learned. */
	private long learnedUntil;

	private TransmutationMenu(int containerId, Inventory inventory, TransmutationState.@Nullable Entry entry, Predicate<Player> valid) {
		super(Ee2Tablet.TRANSMUTATION_MENU, containerId);
		this.player = inventory.player;
		this.entry = entry;
		this.valid = valid;
		this.data = entry == null ? new SimpleContainerData(DATA_COUNT) : new ServerData();
		for (int slot = 0; slot < TransmutationGrid.SLOTS; slot++) {
			TransmutationGeometry.Position at = TransmutationGeometry.SLOTS.get(slot);
			if (slot < TransmutationGrid.INPUTS) {
				addSlot(new PlacedSlot(slot, at, Slot.Section.INPUT));
			} else if (slot == TransmutationGrid.TARGET) {
				addSlot(new PlacedSlot(slot, at, Slot.Section.SECOND_INPUT));
			} else if (slot == TransmutationGrid.BURN) {
				addSlot(new BurnSlot(at));
			} else {
				addSlot(new ResultSlot(slot, at));
			}
		}
		addStandardInventorySlots(inventory, TransmutationGeometry.INVENTORY_X, TransmutationGeometry.INVENTORY_Y);
		addDataSlots(data);
		if (entry != null) {
			entry.restore(grid);
			recalculate();
		}
	}

	/** Client side: built by the menu type, over slots and data the server fills. */
	public static TransmutationMenu client(int containerId, Inventory inventory) {
		return new TransmutationMenu(containerId, inventory, null, player -> true);
	}

	/** Server side: open while the block is there and within reach. */
	public static TransmutationMenu block(int containerId, Inventory inventory, ServerPlayer opener, BlockPos pos) {
		ContainerLevelAccess access = ContainerLevelAccess.create(opener.level(), pos);
		return new TransmutationMenu(containerId, inventory, entry(opener), player -> stillValid(access, player, Ee2Tablet.TRANSMUTATION_TABLET));
	}

	/** Server side: open while the player holds a portable tablet, in either hand. */
	public static TransmutationMenu portable(int containerId, Inventory inventory, ServerPlayer opener) {
		return new TransmutationMenu(containerId, inventory, entry(opener), player -> player.isHolding(Ee2Tablet.PORTABLE_TRANSMUTATION_TABLET));
	}

	static void openBlock(ServerPlayer player, BlockPos pos) {
		open(player, (containerId, inventory, opener) -> block(containerId, inventory, player, pos));
	}

	static void openPortable(ServerPlayer player) {
		open(player, (containerId, inventory, opener) -> portable(containerId, inventory, player));
	}

	private static void open(ServerPlayer player, MenuConstructor menu) {
		player.openMenu(new SimpleMenuProvider(menu, Ee2Tablet.TRANSMUTATION_TABLET.getName()));
	}

	private static TransmutationState.Entry entry(ServerPlayer player) {
		return TransmutationState.of(player.level().getServer()).entry(player.getUUID());
	}

	/** The energy shown: the inputs' plus the latent one. */
	public long energy() {
		long energy = 0;
		for (int part = 0; part < ENERGY_PARTS; part++) {
			energy |= (long) (data.get(part) & PART_MASK) << part * PART_BITS;
		}
		return energy;
	}

	/** The kind of item the tablet works with now. */
	public Lock lock() {
		return Lock.values()[data.get(DATA_LOCK)];
	}

	/** Ticks left of saying that something was learned; 0 = nothing to say. */
	public int learnedTicks() {
		return data.get(DATA_LEARNED);
	}

	/** Reads the slots again and brings the lock, the stars, the knowledge and the results up to date. */
	private void recalculate() {
		if (entry == null || writing) {
			return;
		}
		writing = true;
		readSlots();
		write(rule.update(grid));
		writing = false;
	}

	private void readSlots() {
		for (int slot = 0; slot < TransmutationGrid.INPUTS; slot++) {
			grid.setInput(slot, piece(placed.getItem(slot)));
		}
		grid.setTarget(piece(placed.getItem(TransmutationGrid.TARGET)));
	}

	/** Puts what the rule answered into the slots and the player's state. */
	private void write(Reading reading) {
		for (Rejected rejected : reading.rejected()) {
			ItemStack stack = placed.removeItemNoUpdate(rejected.slot());
			stack.setCount(rejected.piece().count());
			throwBack(stack);
		}
		for (int slot = 0; slot < TransmutationGrid.INPUTS; slot++) {
			Piece piece = grid.input(slot);
			ItemStack stack = placed.getItem(slot);
			if (piece == null) {
				placed.setItem(slot, ItemStack.EMPTY);
				continue;
			}
			stack.setCount(piece.count());
			if (piece.star() && piece.points() != KleinStarItem.points(stack)) {
				KleinStarItem.setPoints(stack, piece.points());
			}
		}
		for (int slot = TransmutationGrid.FIRST_RESULT; slot < TransmutationGrid.SLOTS; slot++) {
			results.setItem(slot - TransmutationGrid.FIRST_RESULT, stack(grid.result(slot)));
		}
		keep(reading.learned());
	}

	private void keep(boolean learned) {
		if (learned) {
			learnedUntil = player.level().getGameTime() + LEARNED_TICKS;
		}
		entry.keep(grid);
	}

	private static @Nullable Piece piece(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		long capacity = Ee2Emc.kleinCapacity(id);
		return new Piece(id, stack.getCount(), stack.getDamageValue(), Ee2Emc.of(stack), Ee2Emc.isFuel(stack), capacity > 0,
				Ee2Emc.kleinPoints(stack), capacity, stack.is(Ee2Tablet.ALCHEMICAL_TOME));
	}

	/** A new item, with nothing of the target it may show but its wear. */
	private static ItemStack stack(@Nullable Result result) {
		if (result == null) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = new ItemStack(item(result.id()));
		if (result.damage() > 0) {
			stack.setDamageValue(result.damage());
		}
		return stack;
	}

	private static Item item(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
	}

	private void throwBack(ItemStack stack) {
		ItemEntity thrown = new ItemEntity(player.level(), player.getX(), player.getEyeY() - THROWN_BELOW_EYES, player.getZ(), stack);
		thrown.setPickUpDelay(THROWN_PICKUP_DELAY);
		player.level().addFreshEntity(thrown);
	}

	/** Whether the inputs and the target take the stack. */
	private boolean accepts(ItemStack stack) {
		Piece piece = piece(stack);
		return piece != null && rule.accepts(lockedGrid(), piece);
	}

	private boolean acceptsToBurn(ItemStack stack) {
		Piece piece = piece(stack);
		return piece != null && rule.acceptsToBurn(lockedGrid(), piece);
	}

	/** The grid, which on the client knows only the lock the server sent: enough to tell what a slot takes. */
	private TransmutationGrid lockedGrid() {
		if (entry == null) {
			grid.setLock(lock());
		}
		return grid;
	}

	/** The whole stack becomes energy, or knowledge if it is the tome. */
	private void burn(ItemStack stack) {
		if (!acceptsToBurn(stack)) {
			throwBack(stack);
			return;
		}
		keep(rule.burn(grid, piece(stack)));
		recalculate();
	}

	private boolean canTake(int slot) {
		readSlots();
		return rule.canTake(grid, slot);
	}

	/** Pays for one item of a result and returns it; empty = it cannot be paid for, and nothing changed. */
	private ItemStack take(int slot) {
		readSlots();
		ItemStack taken = stack(grid.result(slot));
		Optional<Reading> reading = rule.take(grid, slot);
		if (reading.isEmpty()) {
			return ItemStack.EMPTY;
		}
		writing = true;
		write(reading.get());
		writing = false;
		recalculate();
		return taken;
	}

	/** Shift-click on a result: one item after another, up to one stack, while each can be paid for and has room. */
	private void takeStack(int slot) {
		Result wanted = grid.result(slot);
		int most = stack(wanted).getMaxStackSize();
		for (int taken = 0; taken < most && wanted.equals(grid.result(slot)) && hasRoom(stack(wanted)); taken++) {
			ItemStack one = take(slot);
			if (one.isEmpty()) {
				return;
			}
			moveItemStackTo(one, TransmutationGrid.SLOTS, slots.size(), false);
		}
	}

	private boolean hasRoom(ItemStack one) {
		for (Slot slot : slots.subList(TransmutationGrid.SLOTS, slots.size())) {
			ItemStack held = slot.getItem();
			if (held.isEmpty() || ItemStack.isSameItemSameComponents(held, one) && held.getCount() < slot.getMaxStackSize(held)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isResult(int slotIndex) {
		return slotIndex >= TransmutationGrid.FIRST_RESULT && slotIndex < TransmutationGrid.SLOTS;
	}

	/**
	 * A result fills itself again as it is taken, so the clicks that repeat while it shows the same item would not end.
	 * 1.2.5 had only the two mouse buttons there.
	 */
	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		if (isResult(slotIndex) && (input == ContainerInput.THROW || input == ContainerInput.SWAP || input == ContainerInput.PICKUP_ALL)) {
			return;
		}
		super.clicked(slotIndex, button, input, player);
	}

	/** A double click gathers no results. */
	@Override
	public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
		return slot.container != results && super.canTakeItemForPickAll(stack, slot);
	}

	/**
	 * From a result, {@link #takeStack}; from the inputs and the target to the inventory, what does not fit staying; from
	 * the inventory to the inputs only, and only what has a value or is a star.
	 */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		if (isResult(slotIndex)) {
			if (entry != null) {
				takeStack(slotIndex);
			}
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved = slotIndex < TransmutationGrid.SLOTS ? moveItemStackTo(stack, TransmutationGrid.SLOTS, slots.size(), true)
				: !stack.is(Ee2Tablet.ALCHEMICAL_TOME) && accepts(stack) && moveItemStackTo(stack, 0, TransmutationGrid.INPUTS, false);
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return before;
	}

	/** A dead player's stays open until the game removes the body: the hands are empty by then, and the block may be gone. */
	@Override
	public boolean stillValid(Player player) {
		return player.isDeadOrDying() || valid.test(player);
	}

	/**
	 * The inputs and the target are thrown in the world, never put in the inventory: at a disconnection the player is
	 * already saved. The energy they stood for goes with them. Each leaves its slot first, so closing twice throws it once.
	 * The stack on the cursor of a dead player goes the same way: the game would put it in an inventory already emptied.
	 */
	@Override
	public void removed(Player player) {
		if (entry != null && player.isDeadOrDying()) {
			ItemStack carried = getCarried();
			setCarried(ItemStack.EMPTY);
			drop(player, carried);
		}
		super.removed(player);
		if (entry == null) {
			return;
		}
		writing = true;
		for (int slot = 0; slot < placed.getContainerSize(); slot++) {
			drop(player, placed.removeItemNoUpdate(slot));
		}
	}

	private static void drop(Player player, ItemStack stack) {
		if (!stack.isEmpty()) {
			player.drop(stack, false, Prediction.SERVER_ONLY);
		}
	}

	/** An input or the target. */
	private final class PlacedSlot extends Slot {
		private PlacedSlot(int slot, TransmutationGeometry.Position at, Section section) {
			super(placed, slot, at.x(), at.y(), section);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return accepts(stack);
		}
	}

	/** Always empty: what is put here is burned at once. */
	private final class BurnSlot extends Slot {
		private BurnSlot(TransmutationGeometry.Position at) {
			super(new SimpleContainer(1), 0, at.x(), at.y(), Section.FUEL);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return acceptsToBurn(stack);
		}

		@Override
		public void set(ItemStack stack) {
			if (entry != null && !stack.isEmpty()) {
				burn(stack);
			}
		}
	}

	/** One item on offer: taking it out pays for it. */
	private final class ResultSlot extends Slot {
		private final int slot;

		private ResultSlot(int slot, TransmutationGeometry.Position at) {
			super(results, slot - TransmutationGrid.FIRST_RESULT, at.x(), at.y(), Section.RESULT);
			this.slot = slot;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public boolean mayPickup(Player player) {
			return entry == null ? hasItem() : canTake(slot);
		}

		/** The client only guesses the item in the hand: the server answers with the slots as they are. */
		@Override
		public ItemStack remove(int amount) {
			return entry == null ? getItem().copy() : take(slot);
		}
	}

	/** What the screen is told, read at each look. */
	private final class ServerData implements ContainerData {
		@Override
		public int get(int index) {
			return switch (index) {
				case DATA_LOCK -> grid.lock().ordinal();
				case DATA_LEARNED -> (int) Math.max(0, learnedUntil - player.level().getGameTime());
				default -> (int) (rule.energy(grid) >>> index * PART_BITS) & PART_MASK;
			};
		}

		@Override
		public void set(int index, int value) {
		}

		@Override
		public int getCount() {
			return DATA_COUNT;
		}
	}
}
