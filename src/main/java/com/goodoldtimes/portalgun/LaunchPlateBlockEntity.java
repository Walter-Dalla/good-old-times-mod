package com.goodoldtimes.portalgun;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.PlateRule;
import com.goodoldtimes.portalgun.rule.PortalPlane;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * One cell of a launch plate ({@code docs/modpack/portal-gun-dispositivos.md}, section "Plataforma de
 * salto"): its plane, where the other cell is and the plate's three options, which both cells hold
 * alike. Saved with the world and sent to the client.
 */
public class LaunchPlateBlockEntity extends BlockEntity {
	private static final String SET = "set";
	private static final String TYPE = "type";
	private static final String TOP = "top";
	private static final String PAIR = "pair";
	private static final String HORIZONTAL = "horizontal";
	private static final String VERTICAL = "vertical";
	private static final String NEEDS_POWER = "needs_power";

	private PortalPlane plane = new PortalPlane(PortalPlane.FLOOR, 1, false);
	private @Nullable BlockPos pair;
	private int horizontal = PlateRule.DEFAULT_HORIZONTAL;
	private int vertical = PlateRule.DEFAULT_VERTICAL;
	private boolean needsPower;

	public LaunchPlateBlockEntity(BlockPos pos, BlockState state) {
		super(PortalGunFixtures.LAUNCH_PLATE_BLOCK_ENTITY, pos, state);
	}

	/** Makes the cell one half of a plate, with {@code pair} as the other. */
	void setup(PortalPlane plane, BlockPos pair) {
		this.plane = plane;
		this.pair = pair.immutable();
		changed();
	}

	/** Writes the plate's options in this cell only; the caller writes the other cell too. */
	public void setOptions(int horizontal, int vertical, boolean needsPower) {
		this.horizontal = horizontal;
		this.vertical = vertical;
		this.needsPower = needsPower;
		changed();
	}

	public PortalPlane plane() {
		return plane;
	}

	/** The plate's other cell, or null before the item set the cell up. */
	public @Nullable BlockPos pair() {
		return pair;
	}

	/** The entity of the other cell, when that one still is a plate that points back here. */
	public @Nullable LaunchPlateBlockEntity other() {
		return pair != null && level != null && level.getBlockEntity(pair) instanceof LaunchPlateBlockEntity other
				&& worldPosition.equals(other.pair) ? other : null;
	}

	/** Horizontal strength, 0 to {@link PlateRule#MAX}. */
	public int horizontal() {
		return horizontal;
	}

	/** Vertical strength, 0 to {@link PlateRule#MAX}. */
	public int vertical() {
		return vertical;
	}

	/** Whether the plate launches only with a redstone signal. */
	public boolean needsPower() {
		return needsPower;
	}

	/** A cell with no other one (placed by a command) goes away. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, LaunchPlateBlockEntity plate) {
		if (plate.pair == null) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	/** Whatever removes the plate, its top cell drops the one item; the other cell follows by the neighbour change. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null && pair != null && plane.top()) {
			Block.popResource(level, pos, new ItemStack(PortalGunFixtures.LAUNCH_PLATE_ITEM));
		}
	}

	private void changed() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		plane = new PortalPlane(input.getIntOr(SET, PortalPlane.FLOOR), input.getIntOr(TYPE, 1), input.getBooleanOr(TOP, false));
		pair = input.read(PAIR, BlockPos.CODEC).orElse(null);
		horizontal = input.getIntOr(HORIZONTAL, PlateRule.DEFAULT_HORIZONTAL);
		vertical = input.getIntOr(VERTICAL, PlateRule.DEFAULT_VERTICAL);
		needsPower = input.getBooleanOr(NEEDS_POWER, false);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(SET, plane.set());
		output.putInt(TYPE, plane.type());
		output.putBoolean(TOP, plane.top());
		output.storeNullable(PAIR, BlockPos.CODEC, pair);
		output.putInt(HORIZONTAL, horizontal);
		output.putInt(VERTICAL, vertical);
		output.putBoolean(NEEDS_POWER, needsPower);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}
}
