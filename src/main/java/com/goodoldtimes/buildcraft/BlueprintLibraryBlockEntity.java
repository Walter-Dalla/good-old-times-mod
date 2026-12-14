package com.goodoldtimes.buildcraft;

import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The blueprint library in the world ({@code docs/modpack/buildcraft-plantas.md}). Four slots: a
 * template or blueprint put in {@link #IN_SLOT} counts {@link #PROGRESS_TICKS} ticks, moves to
 * {@link #STORED_SLOT} once that slot is free, and its entry joins the library of the player
 * using the block (the last one who opened it, else the owner). A template or blueprint put in
 * {@link #BLANK_SLOT} counts the same, then comes out as a single item in {@link #OUT_SLOT}
 * written with the selected entry, or blank when nothing is selected or the selected entry is of
 * the other kind.
 *
 * <p>Saves the slots ({@code Items}), {@code owner} (absent when none) and {@code locked}. The
 * selection, the counts and the user are not saved, as in the original.
 */
public class BlueprintLibraryBlockEntity extends BaseContainerBlockEntity implements ExtendedMenuProvider<BlockPos> {
	public static final int SLOTS = 4;
	public static final int IN_SLOT = 0;
	public static final int STORED_SLOT = 1;
	public static final int BLANK_SLOT = 2;
	public static final int OUT_SLOT = 3;
	/** Ticks a move from slot 0 to 1, or a writing from slot 2 to 3, takes. */
	public static final int PROGRESS_TICKS = 100;
	private static final String OWNER_TAG = "owner";
	private static final String LOCKED_TAG = "locked";

	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	private int progressIn;
	private int progressOut;
	private @Nullable UUID owner;
	private boolean locked;
	/** The selected entry's number; 0 for none. */
	private int selected;
	private @Nullable UUID user;

	public BlueprintLibraryBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftBlueprints.BLUEPRINT_LIBRARY_BLOCK_ENTITY, pos, state);
	}

	/** Ticks counted toward moving slot 0 to slot 1, 0 to {@link #PROGRESS_TICKS}. */
	public int progressIn() {
		return progressIn;
	}

	/** Ticks counted toward writing slot 2 into slot 3, 0 to {@link #PROGRESS_TICKS}. */
	public int progressOut() {
		return progressOut;
	}

	public @Nullable UUID owner() {
		return owner;
	}

	public void setOwner(@Nullable UUID owner) {
		this.owner = owner;
		setChanged();
	}

	public boolean locked() {
		return locked;
	}

	/** Locks or unlocks the library: locked, only the owner opens it. */
	public void toggleLocked() {
		locked = !locked;
		setChanged();
	}

	/** Whether a player may open the screen: anyone while unlocked, only the owner while locked. */
	public boolean mayOpen(UUID player) {
		return !locked || player.equals(owner);
	}

	/** The selected entry's number, 0 for none. */
	public int selected() {
		return selected;
	}

	/** Selects an entry by number; 0 clears the selection. */
	public void setSelected(int number) {
		selected = Math.max(0, number);
	}

	/** The player whose list the library fills: the last one who opened it. */
	public void setUser(@Nullable UUID user) {
		this.user = user;
	}

	/** The player whose list the library fills: the last one who opened it, else the owner; null when neither is known. */
	public @Nullable UUID user() {
		return user != null ? user : owner;
	}

	/** Server ticker: counts both ways, then moves the stored item and writes the blank one. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, BlueprintLibraryBlockEntity library) {
		if (level instanceof ServerLevel server) {
			library.tick(server);
		}
	}

	private void tick(ServerLevel server) {
		if (progressIn > 0 && progressIn < PROGRESS_TICKS) {
			progressIn++;
		}
		if (progressOut > 0 && progressOut < PROGRESS_TICKS) {
			progressOut++;
		}
		if (progressIn == PROGRESS_TICKS && items.get(STORED_SLOT).isEmpty()) {
			ItemStack stored = items.get(IN_SLOT);
			setItem(STORED_SLOT, stored);
			setItem(IN_SLOT, ItemStack.EMPTY);
			UUID player = user();
			Optional<BlueprintItem.Written> written = BlueprintItem.written(stored);
			if (player != null && written.isPresent()) {
				BlueprintStore.get(server.getServer()).addToLibrary(player, written.get().number());
			}
		}
		if (progressOut == PROGRESS_TICKS && items.get(OUT_SLOT).isEmpty()) {
			ItemStack out = new ItemStack(items.get(BLANK_SLOT).getItem());
			if (out.getItem() instanceof BlueprintItem item && selected > 0) {
				BlueprintStore.get(server.getServer()).get(selected).filter(entry -> entry.kind() == item.kind())
						.ifPresent(entry -> BlueprintItem.write(out, entry.number(), entry.name()));
			}
			setItem(OUT_SLOT, out);
			setItem(BLANK_SLOT, ItemStack.EMPTY);
		}
	}

	/** A template or blueprint put in slot 0 or 2 starts that slot's count; anything else stops it. */
	private void slotChanged(int slot) {
		boolean holdsBlueprint = items.get(slot).getItem() instanceof BlueprintItem;
		if (slot == IN_SLOT) {
			progressIn = holdsBlueprint ? 1 : 0;
		} else if (slot == BLANK_SLOT) {
			progressOut = holdsBlueprint ? 1 : 0;
		}
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		super.setItem(slot, stack);
		slotChanged(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		ItemStack removed = super.removeItem(slot, amount);
		if (items.get(slot).isEmpty()) {
			slotChanged(slot);
		}
		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		ItemStack removed = super.removeItemNoUpdate(slot);
		slotChanged(slot);
		return removed;
	}

	/**
	 * The slots vanish with the library, as in BuildCraft 3.1.5, whose library had no removal
	 * hook: the vanilla container drop is skipped.
	 */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
	}

	@Override
	public int getContainerSize() {
		return SLOTS;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("container." + GoodOldTimes.MOD_ID + "." + BuildCraftBlueprints.BLUEPRINT_LIBRARY_ID);
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return BlueprintLibraryMenu.server(containerId, inventory, this);
	}

	/** The screen finds the library by its position. */
	@Override
	public BlockPos getScreenOpeningData(ServerPlayer player) {
		return worldPosition;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		owner = input.read(OWNER_TAG, UUIDUtil.CODEC).orElse(null);
		locked = input.getBooleanOr(LOCKED_TAG, false);
		slotChanged(IN_SLOT);
		slotChanged(BLANK_SLOT);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		if (owner != null) {
			output.store(OWNER_TAG, UUIDUtil.CODEC, owner);
		}
		output.putBoolean(LOCKED_TAG, locked);
	}
}
