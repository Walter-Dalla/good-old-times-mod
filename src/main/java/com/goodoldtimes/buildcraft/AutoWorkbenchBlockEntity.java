package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.factory.AutoWorkbenchRule;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The automatic crafting table in the world, {@code good-old-times:auto_workbench}: nine saved
 * slots that hold the pattern as real items, worked by {@link AutoWorkbenchRule}. Recipes come
 * from the level's crafting recipes. Pipes and hoppers insert on every face by the rule's top-up
 * and take nothing out; a wooden pipe pulls whole crafts through {@link WoodSpecialSource}; the
 * menu shows the grid through {@link #grid()}.
 */
public class AutoWorkbenchBlockEntity extends BlockEntity implements WoodSpecialSource {
	/** Columns and rows of the pattern grid. */
	public static final int GRID_SIDE = 3;

	/** Item facts the rule asks: stack size and the crafting remainder of one item, which may depend on its wear. */
	private static final AutoWorkbenchRule.Items<ItemVariant> ITEMS = new AutoWorkbenchRule.Items<>() {
		@Override
		public int maxStack(ItemVariant item) {
			return item.toStack().getMaxStackSize();
		}

		@Override
		public @Nullable ItemVariant remainder(ItemVariant item) {
			ItemStackTemplate remainder = item.toStack().getCraftingRemainder();
			if (remainder == null) {
				return null;
			}
			ItemStack stack = remainder.create();
			return stack.isEmpty() ? null : ItemVariant.of(stack);
		}
	};

	/** The grid as saved and as the menu sees it; the rule is loaded from it before each use. */
	private final NonNullList<ItemStack> items = NonNullList.withSize(AutoWorkbenchRule.SLOTS, ItemStack.EMPTY);
	private final AutoWorkbenchRule<ItemVariant, ItemStack> rule = new AutoWorkbenchRule<>(ITEMS, this::result);
	private final Grid grid = new Grid();
	private final Entry entry = new Entry();

	public AutoWorkbenchBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftFactoryMachines.AUTO_WORKBENCH_BLOCK_ENTITY, pos, state);
	}

	/** The nine grid slots, row by row, as a container for the menu. */
	public Container grid() {
		return grid;
	}

	/** What the grid crafts as it stands; empty on the client or when no recipe matches. */
	public ItemStack preview() {
		load();
		ItemStack result = rule.preview();
		return result == null ? ItemStack.EMPTY : result;
	}

	/**
	 * A player took the result: one item of every slot is used (a slot may end empty), remainders
	 * go back to the slot they came from or are dropped at the table.
	 *
	 * @return what was crafted, or empty when nothing was
	 */
	public ItemStack craftByHand() {
		load();
		AutoWorkbenchRule.Craft<ItemVariant, ItemStack> craft = rule.craftByHand();
		if (craft == null) {
			return ItemStack.EMPTY;
		}
		store();
		setChanged();
		drop(craft.leftovers());
		return craft.result();
	}

	/**
	 * A wooden pipe's pull: one craft that keeps one item in every slot, a slot down to its last
	 * item taking it from a neighbour container instead; remainders with no slot are dropped at
	 * the table.
	 */
	@Override
	public ItemStack extractForPipe(Direction pipeSide) {
		load();
		List<Container> touched = new ArrayList<>();
		AutoWorkbenchRule.Craft<ItemVariant, ItemStack> craft = rule.craftForPipe(side -> neighbour(side, touched), true);
		if (craft == null) {
			return ItemStack.EMPTY;
		}
		store();
		setChanged();
		touched.forEach(Container::setChanged);
		drop(craft.leftovers());
		return craft.result();
	}

	/** What the item lookup finds on every face: insertion by the top-up, no extraction. */
	public Storage<ItemVariant> itemStorage(@Nullable Direction side) {
		return entry;
	}

	/** The recipe result of a pattern, one item per slot; null when none matches or off the server. */
	private @Nullable ItemStack result(List<ItemVariant> pattern) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return null;
		}
		List<ItemStack> stacks = new ArrayList<>(pattern.size());
		for (ItemVariant item : pattern) {
			stacks.add(item == null ? ItemStack.EMPTY : item.toStack(1));
		}
		CraftingInput input = CraftingInput.of(GRID_SIDE, GRID_SIDE, stacks);
		ItemStack result = serverLevel.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, serverLevel)
				.map(holder -> holder.value().assemble(input))
				.orElse(ItemStack.EMPTY);
		return result.isEmpty() ? null : result;
	}

	/** Copies the saved grid into the rule. */
	private void load() {
		for (int i = 0; i < AutoWorkbenchRule.SLOTS; i++) {
			ItemStack stack = items.get(i);
			rule.set(i, stack.isEmpty() ? null : ItemVariant.of(stack), stack.getCount());
		}
	}

	/** Copies the rule's grid back, keeping the stacks whose item did not change. */
	private void store() {
		for (int i = 0; i < AutoWorkbenchRule.SLOTS; i++) {
			ItemVariant item = rule.item(i);
			ItemStack now = items.get(i);
			if (item == null) {
				if (!now.isEmpty()) {
					items.set(i, ItemStack.EMPTY);
				}
			} else if (item.matches(now)) {
				now.setCount(rule.count(i));
			} else {
				items.set(i, item.toStack(rule.count(i)));
			}
		}
	}

	/** Drops the remainders of a craft that found no slot, as item entities at the table. */
	private void drop(List<ItemVariant> leftovers) {
		if (level == null) {
			return;
		}
		for (ItemVariant item : leftovers) {
			Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), item.toStack(1));
		}
	}

	/** The neighbour inventory beside {@code side}: a container that is not another crafting table, else null. */
	private AutoWorkbenchRule.@Nullable Inventory<ItemVariant> neighbour(MjSide side, List<Container> touched) {
		if (level == null) {
			return null;
		}
		BlockEntity there = level.getBlockEntity(worldPosition.relative(ItemPipeBlockEntity.direction(side)));
		if (!(there instanceof Container container) || there instanceof AutoWorkbenchBlockEntity) {
			return null;
		}
		touched.add(container);
		return new ContainerSlots(container);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null) {
			Containers.dropContents(level, pos, items);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		for (int i = 0; i < items.size(); i++) {
			items.set(i, ItemStack.EMPTY);
		}
		ContainerHelper.loadAllItems(input, items);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
	}

	/** A neighbour's container as the rule sees it. */
	private record ContainerSlots(Container container) implements AutoWorkbenchRule.Inventory<ItemVariant> {
		@Override
		public int size() {
			return container.getContainerSize();
		}

		@Override
		public @Nullable ItemVariant item(int slot) {
			ItemStack stack = container.getItem(slot);
			return stack.isEmpty() ? null : ItemVariant.of(stack);
		}

		@Override
		public int count(int slot) {
			return container.getItem(slot).getCount();
		}

		@Override
		public void set(int slot, @Nullable ItemVariant item, int count) {
			container.setItem(slot, item == null || count <= 0 ? ItemStack.EMPTY : item.toStack(count));
		}
	}

	/** The grid slots for the menu: any item goes in, as in a chest. */
	private final class Grid implements Container {
		@Override
		public int getContainerSize() {
			return AutoWorkbenchRule.SLOTS;
		}

		@Override
		public int getMaxStackSize() {
			return AutoWorkbenchRule.SLOT_LIMIT;
		}

		@Override
		public boolean isEmpty() {
			return items.stream().allMatch(ItemStack::isEmpty);
		}

		@Override
		public ItemStack getItem(int slot) {
			return items.get(slot);
		}

		@Override
		public ItemStack removeItem(int slot, int count) {
			ItemStack removed = ContainerHelper.removeItem(items, slot, count);
			if (!removed.isEmpty()) {
				setChanged();
			}
			return removed;
		}

		@Override
		public ItemStack removeItemNoUpdate(int slot) {
			return ContainerHelper.takeItem(items, slot);
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
			items.set(slot, stack);
			stack.limitSize(getMaxStackSize(stack));
			setChanged();
		}

		@Override
		public void setChanged() {
			AutoWorkbenchBlockEntity.this.setChanged();
		}

		@Override
		public boolean stillValid(Player player) {
			return Container.stillValidBlockEntity(AutoWorkbenchBlockEntity.this, player);
		}

		@Override
		public void clearContent() {
			for (int i = 0; i < items.size(); i++) {
				items.set(i, ItemStack.EMPTY);
			}
			setChanged();
		}
	}

	/**
	 * The table's item entry on every face: an insert tops up the slots that hold the same item
	 * (the rule's {@link AutoWorkbenchRule#insert}); an aborted transaction puts the counts back.
	 */
	private final class Entry extends SnapshotParticipant<int[]> implements InsertionOnlyStorage<ItemVariant> {
		@Override
		public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			load();
			int count = rule.insert(resource, (int) Math.min(maxAmount, Integer.MAX_VALUE), false);
			if (count <= 0) {
				return 0;
			}
			updateSnapshots(transaction);
			rule.insert(resource, count, true);
			store();
			return count;
		}

		@Override
		protected int[] createSnapshot() {
			int[] counts = new int[AutoWorkbenchRule.SLOTS];
			for (int i = 0; i < counts.length; i++) {
				counts[i] = items.get(i).getCount();
			}
			return counts;
		}

		@Override
		protected void readSnapshot(int[] snapshot) {
			for (int i = 0; i < snapshot.length; i++) {
				items.get(i).setCount(snapshot[i]);
			}
		}

		@Override
		protected void onFinalCommit() {
			setChanged();
		}
	}
}
