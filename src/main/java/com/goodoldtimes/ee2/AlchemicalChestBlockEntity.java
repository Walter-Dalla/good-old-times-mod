package com.goodoldtimes.ee2;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.storage.AttractRule;
import com.goodoldtimes.ee2.storage.RepairRule;
import com.goodoldtimes.ee2.storage.StorageAdapter;
import com.goodoldtimes.ee2.storage.StorageEffects;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The 104 slots of an alchemical chest and what the items in them do each tick ({@link StorageEffects}). Only the
 * items are saved: the effects are read again from them, and the repair counter and the lid start over.
 */
public class AlchemicalChestBlockEntity extends BaseContainerBlockEntity implements LidBlockEntity {
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	private static final int EVENT_OPEN_COUNT = 1;
	/** How far the lid moves in a tick, 0 being closed and 1 open. */
	private static final float LID_SPEED = 0.1F;
	/** A closing lid sounds when it falls below this. */
	private static final float LID_CLOSING = 0.5F;

	private final RepairRule repair = new RepairRule();
	private NonNullList<ItemStack> items = NonNullList.withSize(AlchemicalStorageGeometry.SLOTS, ItemStack.EMPTY);
	/** What the content does; null when it has to be read again, by the next tick. */
	private @Nullable StorageEffects effects;
	private float lid;
	private float previousLid;
	/** Client side: how many players have the chest open, as the server last said. */
	private int shownOpenCount;
	/** Server side: who has the chest open. The sounds come from the lid, not from here. */
	private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
		@Override
		protected void onOpen(Level level, BlockPos pos, BlockState state) {
		}

		@Override
		protected void onClose(Level level, BlockPos pos, BlockState state) {
		}

		@Override
		protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int previous, int current) {
			level.blockEvent(pos, state.getBlock(), EVENT_OPEN_COUNT, current);
		}

		@Override
		public boolean isOwnContainer(Player player) {
			return player.containerMenu instanceof AlchemicalStorageMenu menu && menu.storage() == AlchemicalChestBlockEntity.this;
		}
	};

	public AlchemicalChestBlockEntity(BlockPos pos, BlockState state) {
		super(Ee2Chest.ALCHEMICAL_CHEST_BLOCK_ENTITY, pos, state);
	}

	static void serverTick(Level level, BlockPos pos, BlockState state, AlchemicalChestBlockEntity chest) {
		chest.moveLid(chest.openCount() > 0);
		if (chest.previousLid == 0 && chest.lid > 0) {
			playSound(level, pos, SoundEvents.CHEST_OPEN);
		} else if (chest.previousLid >= LID_CLOSING && chest.lid < LID_CLOSING) {
			playSound(level, pos, SoundEvents.CHEST_CLOSE);
		}
		if (chest.repair.tick(chest.effects().repair())) {
			StorageAdapter.repair(chest, AlchemicalStorageGeometry.SLOTS);
		}
		if (chest.effects().attract() && level instanceof ServerLevel server) {
			StorageAdapter.attract(server, Vec3.atLowerCornerOf(pos), chest, AttractRule.CHEST);
		}
		if (chest.effects().condense()) {
			StorageAdapter.condense(chest, AlchemicalStorageGeometry.SLOTS);
		}
	}

	static void clientTick(Level level, BlockPos pos, BlockState state, AlchemicalChestBlockEntity chest) {
		chest.moveLid(chest.shownOpenCount > 0);
	}

	private void moveLid(boolean open) {
		previousLid = lid;
		lid = Math.clamp(lid + (open ? LID_SPEED : -LID_SPEED), 0.0F, 1.0F);
	}

	private static void playSound(Level level, BlockPos pos, SoundEvent sound) {
		level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, SoundSource.BLOCKS, 0.5F,
				level.getRandom().nextFloat() * 0.1F + 0.9F);
	}

	/** Where the lid is between the last two ticks, 0 closed to 1 open, without easing. */
	@Override
	public float getOpenNess(float partialTicks) {
		return Mth.lerp(partialTicks, previousLid, lid);
	}

	/** How many players have the chest open (server side). */
	public int openCount() {
		return openers.getOpenerCount();
	}

	@Override
	public boolean triggerEvent(int id, int value) {
		if (id == EVENT_OPEN_COUNT) {
			shownOpenCount = value;
			return true;
		}
		return super.triggerEvent(id, value);
	}

	@Override
	public void startOpen(ContainerUser user) {
		if (!remove && !user.getLivingEntity().isSpectator() && level != null) {
			openers.incrementOpeners(user.getLivingEntity(), level, worldPosition, getBlockState(), user.getContainerInteractionRange());
		}
	}

	@Override
	public void stopOpen(ContainerUser user) {
		if (!remove && !user.getLivingEntity().isSpectator() && level != null) {
			openers.decrementOpeners(user.getLivingEntity(), level, worldPosition, getBlockState());
		}
	}

	@Override
	public List<ContainerUser> getEntitiesWithContainerOpen() {
		return level == null ? List.of() : openers.getEntitiesWithContainerOpen(level, worldPosition);
	}

	/** Called by the block's scheduled tick while someone has the chest open: forgets players who left without closing it. */
	void recheckOpen() {
		if (!remove && level != null) {
			openers.recheckOpeners(level, worldPosition, getBlockState());
		}
	}

	private StorageEffects effects() {
		if (effects == null) {
			effects = readContent();
		}
		return effects;
	}

	@Override
	public void setChanged() {
		super.setChanged();
		if (level != null && !level.isClientSide()) {
			effects = readContent();
		}
	}

	/** What the content does each tick; it also lights the block up or puts it out. */
	private StorageEffects readContent() {
		BlockState state = getBlockState();
		boolean lit = hasAnyMatching(stack -> stack.is(Ee2Torch.INTERDICTION_TORCH_ITEM));
		// The content also changes while the block is being removed, and setting the block then would bring it back.
		if (level != null && state.getValue(AlchemicalChestBlock.LIT) != lit && level.getBlockState(worldPosition) == state) {
			level.setBlock(worldPosition, state.setValue(AlchemicalChestBlock.LIT, lit), Block.UPDATE_CLIENTS);
		}
		return StorageAdapter.effects(this, AlchemicalStorageGeometry.SLOTS);
	}

	// The game changes the content in the ways below without calling setChanged: the next tick reads the effects again.

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		effects = null;
		return super.removeItemNoUpdate(slot);
	}

	@Override
	public void clearContent() {
		super.clearContent();
		effects = null;
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter components) {
		super.applyImplicitComponents(components);
		effects = null;
	}

	@Override
	public int getContainerSize() {
		return AlchemicalStorageGeometry.SLOTS;
	}

	@Override
	public int getMaxStackSize() {
		return 64;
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
		effects = null;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new AlchemicalStorageMenu(containerId, inventory, this, this::stillValid);
	}

	@Override
	public boolean stillValid(Player player) {
		return level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= MAX_USE_DISTANCE_SQR;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(AlchemicalStorageGeometry.SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		effects = null;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
	}
}
