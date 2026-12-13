package com.goodoldtimes.ic2;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The personal safe ({@code docs/modpack/industrialcraft-2-pessoais.md} § Cofre pessoal): 54
 * stacks behind the game's large chest screen, and an owner, the first player let in. No side is
 * open to hoppers or pipes. Saved as the vanilla container ({@code Items}) plus {@code owner}
 * (the account id) and {@code owner_name}.
 */
public class PersonalSafeBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	public static final int SLOTS = 54;
	private static final int[] NO_SLOTS = new int[0];
	private static final String OWNER = "owner";
	private static final String OWNER_NAME = "owner_name";

	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	private @Nullable UUID owner;
	private String ownerName = "";

	public PersonalSafeBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Personal.PERSONAL_SAFE_ENTITY, pos, state);
	}

	/** The owner's account id; {@code null} while nobody has opened the safe. */
	public @Nullable UUID owner() {
		return owner;
	}

	/** The owner's name when the safe was claimed; empty while it has no owner. */
	public String ownerName() {
		return ownerName;
	}

	/**
	 * Whether {@code player} may use the safe. A safe with no owner takes {@code player} as its
	 * owner and lets them in; the owner and an operator are let in; anyone else is told whose safe
	 * it is.
	 */
	public boolean canAccess(Player player) {
		if (owner == null) {
			owner = player.getUUID();
			ownerName = player.getScoreboardName();
			setChanged();
			return true;
		}
		if (PersonalBlock.isOwner(player, owner)) {
			return true;
		}
		player.sendSystemMessage(Component.translatable("message." + GoodOldTimes.MOD_ID + ".personal_safe_owned", ownerName));
		return false;
	}

	/** Whether the wrench may take the safe out for {@code player}: only for whom {@link #canAccess} lets in, only empty. */
	public boolean wrenchCanRemove(Player player) {
		if (!canAccess(player)) {
			return false;
		}
		if (!isEmpty()) {
			player.sendSystemMessage(Component.translatable("message." + GoodOldTimes.MOD_ID + ".personal_safe_not_empty"));
			return false;
		}
		return true;
	}

	@Override
	public int getContainerSize() {
		return SLOTS;
	}

	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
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
		return ChestMenu.sixRows(containerId, inventory, this);
	}

	/** No side shows a slot: hoppers and pipes never reach the content. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return NO_SLOTS;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return false;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return false;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		owner = input.read(OWNER, UUIDUtil.CODEC).orElse(null);
		ownerName = input.getStringOr(OWNER_NAME, "");
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.storeNullable(OWNER, UUIDUtil.CODEC, owner);
		output.putString(OWNER_NAME, ownerName);
	}
}
