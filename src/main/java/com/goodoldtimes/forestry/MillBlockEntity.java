package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.cultivation.AreaCursor;
import com.goodoldtimes.forestry.cultivation.MillRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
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
 * the original, and {@code Speed}, which the original did not save. A mill that searches an area also
 * saves {@code IsFinished}, named as in the original, and {@code Cursor} ({@code x}, {@code y},
 * {@code z}), which the original did not save.
 */
public abstract class MillBlockEntity extends FactoryMachineBlockEntity {
	private static final int UPDATES_PER_TICK = 2;
	private static final String CHARGE_TAG = "Charge";
	private static final String PROGRESS_TAG = "Progress";
	private static final String STAGE_TAG = "Stage";
	private static final String SPEED_TAG = "Speed";
	private static final String FINISHED_TAG = "IsFinished";
	private static final String CURSOR_TAG = "Cursor";
	/** How far from the middle of the block its puffs come out, just outside each side. */
	private static final double PUFF_DISTANCE = 0.52;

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

	/** One particle out of each side of the block, at one random height and one random shift along the side. */
	protected void puff(ServerLevel server, ParticleOptions particle) {
		RandomSource random = server.getRandom();
		double x = worldPosition.getX() + 0.5;
		double y = worldPosition.getY() + random.nextDouble() * 6.0 / 16.0;
		double z = worldPosition.getZ() + 0.5;
		double shift = random.nextDouble() * 0.6 - 0.3;
		puff(server, particle, x - PUFF_DISTANCE, y, z + shift);
		puff(server, particle, x + PUFF_DISTANCE, y, z + shift);
		puff(server, particle, x + shift, y, z - PUFF_DISTANCE);
		puff(server, particle, x + shift, y, z + PUFF_DISTANCE);
	}

	private static void puff(ServerLevel server, ParticleOptions particle, double x, double y, double z) {
		server.sendParticles(particle, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
	}

	/** The walk over the area as {@link #saveWalk} wrote it; none saved = a new walk. */
	protected static AreaCursor.Saved loadWalk(ValueInput input) {
		ValueInput cursor = input.childOrEmpty(CURSOR_TAG);
		return new AreaCursor.Saved(cursor.getIntOr("x", 0), cursor.getIntOr("y", 0), cursor.getIntOr("z", 0),
				input.getBooleanOr(FINISHED_TAG, false));
	}

	protected static void saveWalk(ValueOutput output, AreaCursor.Saved walk) {
		output.putBoolean(FINISHED_TAG, walk.finished());
		ValueOutput cursor = output.child(CURSOR_TAG);
		cursor.putInt("x", walk.x());
		cursor.putInt("y", walk.y());
		cursor.putInt("z", walk.z());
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
