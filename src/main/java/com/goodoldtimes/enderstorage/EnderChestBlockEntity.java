package com.goodoldtimes.enderstorage;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The frequency of one ender chest, saved as {@code freq} and sent to clients; the item carries it
 * as {@link EnderStorage#FREQUENCY}, so placing the item sets it and breaking the chest keeps it.
 * The contents live in {@link EnderStorageState}, never in the chest. The lid follows the number
 * of players with the frequency open; its angle is not saved (a loaded chest starts closed).
 *
 * <p>For hoppers and pipes the chest is its frequency's inventory: on the server every
 * {@link Container} method goes to {@link EnderInventory}; on the client it is an empty view of 27
 * slots. Only menus count as opening the frequency, so {@code startOpen}/{@code stopOpen} do
 * nothing here.
 */
public class EnderChestBlockEntity extends BlockEntity implements Container {
	private static final String FREQUENCY_TAG = "freq";
	/** Block event carrying the number of players with the frequency open. */
	private static final int EVENT_USERS = 1;

	private int frequency;
	private float lidAngle;
	private float previousLidAngle;
	/** Client: the count the server last sent. */
	private int receivedUsers;
	/** Server: ticks counted towards the periodic sync, and the count last sent. */
	private int ticksSinceSync;
	private int sentUsers;

	public EnderChestBlockEntity(BlockPos pos, BlockState state) {
		super(EnderStorage.ENDER_CHEST_BLOCK_ENTITY, pos, state);
	}

	/** The chest's frequency, 0…{@link EnderFrequency#MAX}. */
	public int frequency() {
		return frequency;
	}

	/** Sets the frequency (masked to 12 bits) and sends it to clients. */
	public void setFrequency(int frequency) {
		this.frequency = EnderFrequency.masked(frequency);
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** Lid angle of this tick, 0 closed to 1 open ({@link EnderLid}). */
	public float lidAngle() {
		return lidAngle;
	}

	/** Lid angle of the previous tick, for drawing between ticks. */
	public float previousLidAngle() {
		return previousLidAngle;
	}

	/**
	 * One tick on either side: the server reads how many players have the frequency open, sends it to
	 * clients when it changed or every 20 ticks, and plays the lid sounds; both sides move the lid
	 * by {@link EnderLid#step}, so every chest of a frequency opens together.
	 */
	public static void tick(Level level, BlockPos pos, BlockState state, EnderChestBlockEntity chest) {
		int users;
		if (level instanceof ServerLevel server) {
			users = EnderStorageState.get(server.getServer()).inventory(chest.frequency).openCount();
			chest.ticksSinceSync++;
			if (EnderLid.syncDue(chest.ticksSinceSync, chest.sentUsers, users)) {
				level.blockEvent(pos, state.getBlock(), EVENT_USERS, users);
				chest.sentUsers = users;
			}
		} else {
			users = chest.receivedUsers;
		}
		chest.previousLidAngle = chest.lidAngle;
		EnderLid.Step step = EnderLid.step(chest.lidAngle, users);
		chest.lidAngle = step.angle();
		if (level instanceof ServerLevel) {
			if (step.openSound()) {
				playLidSound(level, pos, SoundEvents.CHEST_OPEN);
			}
			if (step.closeSound()) {
				playLidSound(level, pos, SoundEvents.CHEST_CLOSE);
			}
		}
	}

	private static void playLidSound(Level level, BlockPos pos, SoundEvent sound) {
		level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, SoundSource.BLOCKS, EnderLid.SOUND_VOLUME,
				0.9F + level.getRandom().nextFloat() * 0.1F);
	}

	@Override
	public boolean triggerEvent(int id, int value) {
		if (id == EVENT_USERS) {
			receivedUsers = value;
			return true;
		}
		return super.triggerEvent(id, value);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		frequency = EnderFrequency.masked(input.getIntOr(FREQUENCY_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(FREQUENCY_TAG, frequency);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter components) {
		super.applyImplicitComponents(components);
		frequency = EnderFrequency.masked(components.getOrDefault(EnderStorage.FREQUENCY, frequency));
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		components.set(EnderStorage.FREQUENCY, frequency);
	}

	@Override
	public void removeComponentsFromTag(ValueOutput output) {
		super.removeComponentsFromTag(output);
		output.discard(FREQUENCY_TAG);
	}

	/** The frequency's inventory on the server; null on the client. */
	private @Nullable EnderInventory shared() {
		return level instanceof ServerLevel server ? EnderStorageState.get(server.getServer()).inventory(frequency) : null;
	}

	@Override
	public int getContainerSize() {
		return EnderInventory.SIZE;
	}

	@Override
	public int getMaxStackSize() {
		return 64;
	}

	@Override
	public boolean isEmpty() {
		EnderInventory shared = shared();
		return shared == null || shared.isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		EnderInventory shared = shared();
		return shared == null ? ItemStack.EMPTY : shared.getItem(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		EnderInventory shared = shared();
		return shared == null ? ItemStack.EMPTY : shared.removeItem(slot, count);
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		EnderInventory shared = shared();
		return shared == null ? ItemStack.EMPTY : shared.removeItemNoUpdate(slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		EnderInventory shared = shared();
		if (shared != null) {
			shared.setItem(slot, stack);
		}
	}

	/**
	 * Nothing: the chest owns no contents. Commands and structures that replace a block clear its
	 * block entity first ({@code Clearable.tryClear}); that must not empty the frequency.
	 */
	@Override
	public void clearContent() {
	}

	/** Marks the chest and the frequency's store as changed. */
	@Override
	public void setChanged() {
		super.setChanged();
		EnderInventory shared = shared();
		if (shared != null) {
			shared.setChanged();
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	/**
	 * Nothing: the contents belong to the frequency and stay there when the chest goes (the default
	 * would scatter them once the chest is a {@code Container}).
	 */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
	}
}
