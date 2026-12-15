package com.goodoldtimes.enderstorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The frequency of one ender chest, saved as {@code freq} and sent to clients; the item carries it
 * as {@link EnderStorage#FREQUENCY}, so placing the item sets it and breaking the chest keeps it.
 * The contents live in {@link EnderStorageState}, never in the chest.
 */
public class EnderChestBlockEntity extends BlockEntity {
	private static final String FREQUENCY_TAG = "freq";

	private int frequency;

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

	/**
	 * Nothing: the contents belong to the frequency and stay there when the chest goes (the default
	 * would scatter them once the chest is a {@code Container}).
	 */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
	}
}
