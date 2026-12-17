package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.cultivation.MillRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What Forestry's three mills share in the world: the turn of their {@link MillRule}, run on the
 * server; a subclass says what arms it and what it does when it fires. The turn is sent to the
 * clients whenever the charge changes. Between two sendings the client runs the same turn, only to
 * draw it: the next sending replaces whatever it got to.
 * <p>
 * Besides what every machine saves: {@code Charge}, {@code Progress} and {@code Stage}, named as in
 * the original, and {@code Speed}, which the original did not save.
 */
public abstract class MillBlockEntity extends FactoryMachineBlockEntity {
	private static final int UPDATES_PER_TICK = 2;
	private static final String CHARGE_TAG = "Charge";
	private static final String PROGRESS_TAG = "Progress";
	private static final String STAGE_TAG = "Stage";
	private static final String SPEED_TAG = "Speed";

	private final MillRule mill = new MillRule();
	/** Server side: the charge the clients were last sent. */
	private int sentCharge;

	protected MillBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slotCount, MjBuffer mj) {
		super(type, pos, state, slotCount, mj);
	}

	/** What the mill does at the end of its last turn; server side. Its charge is already 0. */
	protected abstract void fire();

	/** A click without sneaking; server side. */
	protected void clicked(Player player) {
	}

	/** The turn (gametests read it). */
	public MillRule mill() {
		return mill;
	}

	/** 0 at rest; from 1 to {@link MillRule#FULL_CHARGE} once armed. Valid on the client. */
	public int charge() {
		return mill.charge();
	}

	/** The part of the turn made, from 0 to 1. Valid on the client. */
	public float progress() {
		return mill.progress();
	}

	/** What each of the two updates of a tick adds to the progress; 0 at rest. Valid on the client. */
	public float speed() {
		return mill.charge() > 0 || mill.stage() > 0 ? mill.speed() : 0.0F;
	}

	@Override
	protected void update() {
		if (turn()) {
			fire();
		}
		if (level != null && mill.charge() != sentCharge) {
			sentCharge = mill.charge();
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** Client ticker: the turn alone, whose firing is the server's. */
	void clientTick() {
		turn();
	}

	/** One tick of the turn; whether it fires. */
	private boolean turn() {
		boolean fires = false;
		for (int update = 0; update < UPDATES_PER_TICK; update++) {
			fires |= mill.update();
		}
		return fires;
	}

	@Override
	protected int workState() {
		return mill.save().hashCode();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		mill.load(new MillRule.Saved(input.getIntOr(CHARGE_TAG, 0), input.getFloatOr(PROGRESS_TAG, 0.0F), input.getIntOr(STAGE_TAG, 0),
				input.getFloatOr(SPEED_TAG, 0.0F)));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		MillRule.Saved saved = mill.save();
		output.putInt(CHARGE_TAG, saved.charge());
		output.putFloat(PROGRESS_TAG, saved.progress());
		output.putInt(STAGE_TAG, saved.stage());
		output.putFloat(SPEED_TAG, saved.speed());
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = super.getUpdateTag(registries);
		MillRule.Saved saved = mill.save();
		tag.putInt(CHARGE_TAG, saved.charge());
		tag.putFloat(PROGRESS_TAG, saved.progress());
		tag.putInt(STAGE_TAG, saved.stage());
		tag.putFloat(SPEED_TAG, saved.speed());
		return tag;
	}

	/** The block's own name: a mill's screen has no title of its own. */
	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
	}

	/** None, unless the mill has a screen. */
	@Override
	protected @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return null;
	}
}
