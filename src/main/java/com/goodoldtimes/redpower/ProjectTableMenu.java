package com.goodoldtimes.redpower;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.micro.BenchRefillRule;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * The project table's screen: the nine grid slots, the result, the 18 stock slots, then the 27 slots of
 * the player inventory and the 9 of the hotbar.
 *
 * <p>The grid is the block entity's, so it stays when the screen closes. The server works the result out
 * around every click and, while the screen is open, whenever the grid changed; the client only shows what
 * it receives. Taking the result refills the grid from the stock as {@link BenchRefillRule} says.
 */
public class ProjectTableMenu extends AbstractContainerMenu {
	public static final int RESULT_SLOT = BenchRefillRule.GRID;
	public static final int STOCK_FIRST = RESULT_SLOT + 1;
	public static final int INVENTORY_FIRST = STOCK_FIRST + BenchRefillRule.STOCK;
	/** The button of a throw with the control key: the whole stack, over and over. */
	private static final int THROW_ALL = 1;
	private static final int GRID_SIDE = 3;
	private static final int STOCK_ROWS = 2;
	private static final int GRID_X = 30;
	private static final int GRID_Y = 18;
	private static final int RESULT_X = 124;
	private static final int RESULT_Y = 36;
	private static final int STOCK_X = 8;
	private static final int STOCK_Y = 90;
	private static final int INVENTORY_X = 8;
	private static final int INVENTORY_Y = 140;

	private final Container table;
	private final Grid grid;
	private final ResultContainer result = new ResultContainer();
	private final TableResultSlot resultSlot;
	/** Who crafts, on the server; null on the client. */
	private final @Nullable ServerPlayer crafter;
	/** The recipe of the result shown; null when the grid makes nothing. */
	private @Nullable RecipeHolder<CraftingRecipe> recipe;
	/** The grid the result was worked out for. */
	private List<ItemStack> shownFor = List.of();

	private ProjectTableMenu(int containerId, Inventory inventory, Container table) {
		super(RedPowerBench.PROJECT_TABLE_MENU, containerId);
		checkContainerSize(table, ProjectTableBlockEntity.SLOTS);
		this.table = table;
		this.grid = new Grid(table);
		this.crafter = inventory.player instanceof ServerPlayer player ? player : null;
		table.startOpen(inventory.player);
		for (int row = 0; row < GRID_SIDE; row++) {
			for (int column = 0; column < GRID_SIDE; column++) {
				addSlot(new Slot(table, column + row * GRID_SIDE, GRID_X + SLOT_SIZE * column, GRID_Y + SLOT_SIZE * row, Slot.Section.INPUT));
			}
		}
		resultSlot = new TableResultSlot(inventory.player);
		addSlot(resultSlot);
		for (int row = 0; row < STOCK_ROWS; row++) {
			for (int column = 0; column < SLOTS_PER_ROW; column++) {
				addSlot(new Slot(table, ProjectTableBlockEntity.STOCK_FIRST + column + row * SLOTS_PER_ROW, STOCK_X + SLOT_SIZE * column,
						STOCK_Y + SLOT_SIZE * row, Slot.Section.CONTAINER));
			}
		}
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		refreshResult();
	}

	/** Server side: the menu over a placed project table. */
	public static ProjectTableMenu server(int containerId, Inventory inventory, ProjectTableBlockEntity table) {
		return new ProjectTableMenu(containerId, inventory, table);
	}

	/** Client side: built by the menu type, over empty slots the server fills. */
	public static ProjectTableMenu client(int containerId, Inventory inventory) {
		return new ProjectTableMenu(containerId, inventory, new SimpleContainer(ProjectTableBlockEntity.SLOTS));
	}

	@Override
	public boolean stillValid(Player player) {
		return table.stillValid(player);
	}

	/** Shows what the grid makes now (server side). */
	private void refreshResult() {
		if (crafter == null) {
			return;
		}
		ServerLevel level = crafter.level();
		CraftingInput input = grid.asCraftInput();
		RecipeHolder<CraftingRecipe> found = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level, recipe).orElse(null);
		ItemStack made = ItemStack.EMPTY;
		if (found != null && result.setRecipeUsed(crafter, found)) {
			made = found.value().assemble(input);
			if (!made.isItemEnabled(level.enabledFeatures())) {
				made = ItemStack.EMPTY;
			}
		}
		recipe = made.isEmpty() ? null : found;
		result.setItem(0, made);
		shownFor = grid.getItems().stream().map(ItemStack::copy).toList();
	}

	private void refreshResultIfTheGridChanged() {
		if (!ItemStack.listMatches(shownFor, grid.getItems())) {
			refreshResult();
		}
	}

	/** Another player at the same table may have changed the grid since the last look. */
	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		refreshResultIfTheGridChanged();
		if (crafter != null && slotIndex == RESULT_SLOT && input == ContainerInput.THROW && button == THROW_ALL) {
			throwCrafts(crafter);
		} else {
			super.clicked(slotIndex, button, input, player);
		}
		refreshResultIfTheGridChanged();
	}

	@Override
	public void broadcastChanges() {
		refreshResultIfTheGridChanged();
		super.broadcastChanges();
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
		return target != resultSlot && super.canTakeItemForPickAll(carried, target);
	}

	/**
	 * The result: crafts over and over. The grid and the player's items go to the stock, the stock to the
	 * player, the hotbar from its end first.
	 */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		if (slotIndex == RESULT_SLOT) {
			if (crafter != null) {
				shiftCraft(crafter);
			}
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		boolean fromStock = slotIndex >= STOCK_FIRST && slotIndex < INVENTORY_FIRST;
		boolean done = fromStock
				? moveItemStackTo(stack, INVENTORY_FIRST, slots.size(), true)
				: moveItemStackTo(stack, STOCK_FIRST, INVENTORY_FIRST, false);
		if (!done) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return moved;
	}

	/** Crafts into the player's inventory while the result fits there and the rule lets it go on. */
	private void shiftCraft(ServerPlayer player) {
		craftRepeatedly(player, this::fitsInInventory, made -> {
			moveItemStackTo(made, INVENTORY_FIRST, slots.size(), false);
			if (!made.isEmpty()) {
				player.drop(made, false, Prediction.SERVER_ONLY);
			}
		});
	}

	/**
	 * Crafts onto the ground, stopping where a shift-craft does. The game's own loop would go on while the
	 * result is the same item, through the whole stock and the last use.
	 */
	private void throwCrafts(ServerPlayer player) {
		if (!getCarried().isEmpty() || !resultSlot.hasItem()) {
			return;
		}
		craftRepeatedly(player, next -> player.canDropItems(), made -> {
			player.drop(made, true, Prediction.PREDICTED);
			player.handleCreativeModeItemDrop(made);
		});
	}

	/** Crafts while {@code accepts} takes the next result and the rule lets it go on; {@code deliver} takes each one. */
	private void craftRepeatedly(ServerPlayer player, Predicate<ItemStack> accepts, Consumer<ItemStack> deliver) {
		ItemStack next = resultSlot.getItem();
		BenchRefillRule.Stack first = ruleStack(next, ItemStack.EMPTY);
		int limit = BenchRefillRule.shiftCraftLimit(next.getMaxStackSize());
		int crafted = 0;
		do {
			if (!accepts.test(next)) {
				return;
			}
			crafted += next.getCount();
			ItemStack made = resultSlot.remove(next.getCount());
			made.getItem().onCraftedBy(made, player);
			ItemStack taken = made.copy();
			deliver.accept(made);
			resultSlot.onTake(player, taken);
			next = resultSlot.getItem();
		} while (BenchRefillRule.shiftCraftGoesOn(crafted, limit, BenchRefillRule.lastUse(gridStacks(), stockStacks()),
				ruleStack(next, ItemStack.EMPTY), first));
	}

	private boolean fitsInInventory(ItemStack stack) {
		int room = 0;
		for (Slot slot : slots.subList(INVENTORY_FIRST, slots.size())) {
			ItemStack held = slot.getItem();
			if (held.isEmpty()) {
				return true;
			}
			if (ItemStack.isSameItemSameComponents(held, stack)) {
				room += held.getMaxStackSize() - held.getCount();
			}
		}
		return room >= stack.getCount();
	}

	/**
	 * Spends one of each ingredient of the recipe shown and refills the grid. What an ingredient leaves goes
	 * to the player's inventory and only without room there stays in the grid, as in 1.2.5; a tool that
	 * crafting wears stays in its slot.
	 */
	private void craft(ServerPlayer player, RecipeHolder<CraftingRecipe> used) {
		ItemStack[] left = remainders(used.value());
		boolean[] stays = new boolean[BenchRefillRule.GRID];
		BenchRefillRule.@Nullable Stack[] before = new BenchRefillRule.Stack[BenchRefillRule.GRID];
		for (int slot = 0; slot < before.length; slot++) {
			ItemStack ingredient = grid.getItem(slot);
			stays[slot] = ingredient.getItem() instanceof CraftToolItem || ItemStack.isSameItem(ingredient, left[slot]);
			before[slot] = ruleStack(ingredient, stays[slot] ? ItemStack.EMPTY : left[slot]);
		}
		for (int slot = 0; slot < before.length; slot++) {
			if (before[slot] != null) {
				grid.removeItem(slot, 1);
				placeRemainder(player, slot, left[slot], stays[slot]);
			}
		}
		for (BenchRefillRule.Move move : BenchRefillRule.afterTake(before, gridStacks(), stockStacks())) {
			int from = ProjectTableBlockEntity.STOCK_FIRST + move.stock();
			if (move.swap()) {
				ItemStack full = table.getItem(from);
				table.setItem(from, table.getItem(move.grid()));
				table.setItem(move.grid(), full);
			} else {
				table.setItem(move.grid(), table.removeItem(from, 1));
			}
		}
	}

	/** What each grid slot is left with by {@code used}; the recipe sees the grid without its empty edges. */
	private ItemStack[] remainders(CraftingRecipe used) {
		ItemStack[] left = new ItemStack[BenchRefillRule.GRID];
		Arrays.fill(left, ItemStack.EMPTY);
		CraftingInput.Positioned positioned = grid.asPositionedCraftInput();
		CraftingInput input = positioned.input();
		List<ItemStack> remaining = used.getRemainingItems(input);
		for (int index = 0; index < remaining.size(); index++) {
			int column = positioned.left() + index % input.width();
			int row = positioned.top() + index / input.width();
			left[column + row * GRID_SIDE] = remaining.get(index);
		}
		return left;
	}

	private void placeRemainder(ServerPlayer player, int slot, ItemStack remainder, boolean stays) {
		if (!stays) {
			player.getInventory().add(remainder);
		}
		if (remainder.isEmpty()) {
			return;
		}
		if (grid.getItem(slot).isEmpty()) {
			grid.setItem(slot, remainder);
			return;
		}
		player.getInventory().add(remainder);
		if (!remainder.isEmpty()) {
			player.drop(remainder, false, Prediction.SERVER_ONLY);
		}
	}

	private BenchRefillRule.@Nullable Stack[] gridStacks() {
		return ruleStacks(0, BenchRefillRule.GRID);
	}

	private BenchRefillRule.@Nullable Stack[] stockStacks() {
		return ruleStacks(ProjectTableBlockEntity.STOCK_FIRST, BenchRefillRule.STOCK);
	}

	private BenchRefillRule.@Nullable Stack[] ruleStacks(int from, int count) {
		BenchRefillRule.@Nullable Stack[] stacks = new BenchRefillRule.Stack[count];
		for (int slot = 0; slot < count; slot++) {
			stacks[slot] = ruleStack(table.getItem(from + slot), ItemStack.EMPTY);
		}
		return stacks;
	}

	/** {@code stack} as the rule sees it, null when empty; {@code container} is what crafting leaves of it. */
	private static BenchRefillRule.@Nullable Stack ruleStack(ItemStack stack, ItemStack container) {
		return stack.isEmpty() ? null
				: new BenchRefillRule.Stack(key(stack), stack.getCount(), stack.isStackable(), container.isEmpty() ? null : key(container));
	}

	/** What makes two stacks the same thing: the item, and its variant when it is not one that wears. */
	private static Key key(ItemStack stack) {
		if (stack.getMaxDamage() > 0) {
			return new Key(stack.getItem(), DataComponentPatch.EMPTY);
		}
		ItemStack unworn = stack.copyWithCount(1);
		unworn.remove(DataComponents.DAMAGE);
		return new Key(unworn.getItem(), unworn.getComponentsPatch());
	}

	private record Key(Item item, DataComponentPatch variant) {
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		table.stopOpen(player);
	}

	/** The result; taking it crafts, on the server. */
	private final class TableResultSlot extends ResultSlot {
		TableResultSlot(Player player) {
			super(player, grid, result, 0, RESULT_X, RESULT_Y);
		}

		@Override
		public void onTake(Player player, ItemStack stack) {
			RecipeHolder<CraftingRecipe> used = recipe;
			checkTakeAchievements(stack);
			if (crafter != null && used != null) {
				craft(crafter, used);
				refreshResult();
			}
		}
	}

	/** The first nine slots of the table, as the game's recipes read them. */
	private record Grid(Container table) implements CraftingContainer {
		@Override
		public int getWidth() {
			return GRID_SIDE;
		}

		@Override
		public int getHeight() {
			return GRID_SIDE;
		}

		@Override
		public int getContainerSize() {
			return BenchRefillRule.GRID;
		}

		@Override
		public List<ItemStack> getItems() {
			return IntStream.range(0, BenchRefillRule.GRID).mapToObj(table::getItem).toList();
		}

		@Override
		public boolean isEmpty() {
			return getItems().stream().allMatch(ItemStack::isEmpty);
		}

		@Override
		public ItemStack getItem(int slot) {
			return table.getItem(slot);
		}

		@Override
		public ItemStack removeItem(int slot, int count) {
			return table.removeItem(slot, count);
		}

		@Override
		public ItemStack removeItemNoUpdate(int slot) {
			return table.removeItemNoUpdate(slot);
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
			table.setItem(slot, stack);
		}

		@Override
		public void setChanged() {
			table.setChanged();
		}

		@Override
		public boolean stillValid(Player player) {
			return table.stillValid(player);
		}

		@Override
		public void clearContent() {
			for (int slot = 0; slot < BenchRefillRule.GRID; slot++) {
				table.setItem(slot, ItemStack.EMPTY);
			}
		}

		@Override
		public void fillStackedContents(StackedItemContents contents) {
			getItems().forEach(contents::accountSimpleStack);
		}
	}
}
