package com.goodoldtimes.portalgun;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.CubeRule;
import com.goodoldtimes.portalgun.rule.CubeRule.Kind;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A cube vent's kind, its cycle ({@link CubeRule.Vent}) and its two cubes: the one it stores and the
 * one it released last. Saved: {@code kind} ({@link Kind#serialName()}) and {@code powered}; the
 * cycle is not, and each cube finds its vent again by itself ({@link #keeps}).
 */
public class CubeVentBlockEntity extends BlockEntity {
	private static final String KIND = "kind";
	private static final String POWERED = "powered";
	private static final int DESTROY_PUFFS = 5;
	/** A puff appears this many ticks behind the cube on its way. */
	private static final double PUFF_BEHIND = 0.25;

	private Kind kind = Kind.WEIGHT;
	private boolean powered;
	private int timer = CubeRule.Vent.IDLE;
	private @Nullable CubeEntity stored;
	private @Nullable CubeEntity released;
	/** Where the cube released last is, or was when it went, and its speed there. */
	private @Nullable Vec3 releasedAt;
	private Vec3 releasedSpeed = Vec3.ZERO;

	public CubeVentBlockEntity(BlockPos pos, BlockState state) {
		super(PortalGunCubes.CUBE_VENT_BLOCK_ENTITY, pos, state);
	}

	/** The kind of the cubes it makes. */
	public Kind kind() {
		return kind;
	}

	void setKind(Kind kind) {
		this.kind = kind;
		setChanged();
	}

	/** Waits for the saved entities of its chunk, so that its own cubes are not made twice. */
	static void serverTick(Level level, BlockPos pos, BlockState state, CubeVentBlockEntity vent) {
		if (level instanceof ServerLevel server && server.areEntitiesLoaded(ChunkPos.pack(pos))) {
			vent.tick(server);
		}
	}

	private void tick(ServerLevel level) {
		follow();
		boolean signal = level.hasNeighborSignal(worldPosition);
		boolean signalAppeared = timer == CubeRule.Vent.IDLE && signal && !powered;
		CubeRule.Vent.Step step = CubeRule.Vent.step(timer, signal, powered, exists(released));
		if (signalAppeared) {
			puff(level);
		}
		if (step.destroyReleased()) {
			remove(released);
			released = null;
		}
		timer = step.timer();
		if (step.powered() != powered) {
			powered = step.powered();
			setChanged();
		}
		switch (step.event()) {
			case OPEN -> {
				play(level, PortalGunSounds.VENT_OPEN, PortalGunSounds.VOLUME_VENT_OPEN);
				refill(level);
			}
			case RELEASE -> release();
			case CLOSE -> play(level, PortalGunSounds.VENT_CLOSE, PortalGunSounds.VOLUME_VENT_CLOSE);
			case REFILL -> refill(level);
			case NONE -> {
				if (timer == CubeRule.Vent.IDLE) {
					refill(level);
				}
			}
		}
		if (getBlockState().getValue(CubeVentBlock.OPEN) != step.open()) {
			level.setBlock(worldPosition, getBlockState().setValue(CubeVentBlock.OPEN, step.open()), Block.UPDATE_CLIENTS);
		}
	}

	/** Remembers where the released cube is, for the puffs of when it is gone. */
	private void follow() {
		if (released != null && !released.isRemoved()) {
			releasedAt = released.getBoundingBox().getCenter();
			releasedSpeed = released.getDeltaMovement();
		}
	}

	private void refill(ServerLevel level) {
		if (!exists(stored)) {
			stored = CubeEntity.store(level, worldPosition, kind);
		}
	}

	/** The stored cube falls. A cube released before that came back from an unloaded chunk during the cycle gives way to it. */
	private void release() {
		if (stored == null) {
			return;
		}
		remove(released);
		released = stored;
		stored = null;
		released.letGo();
		follow();
	}

	/**
	 * Whether {@code cube}, of this vent by its data, is one of its two. A loaded cube the vent does not
	 * know takes the place it is in, {@code inside} the vent or out of it, unless that is taken.
	 */
	boolean keeps(CubeEntity cube, boolean inside) {
		if (isSame(stored, cube)) {
			stored = cube;
			return true;
		}
		if (isSame(released, cube)) {
			released = cube;
			return true;
		}
		if (inside) {
			if (exists(stored)) {
				return false;
			}
			stored = cube;
			return true;
		}
		if (exists(released)) {
			return false;
		}
		released = cube;
		return true;
	}

	boolean stores(CubeEntity cube) {
		return stored == cube;
	}

	private static boolean isSame(@Nullable CubeEntity known, CubeEntity cube) {
		return known != null && known.getUUID().equals(cube.getUUID());
	}

	/** Whether {@code cube} is in the world, be it in a chunk that is not loaded. */
	private static boolean exists(@Nullable CubeEntity cube) {
		return cube != null && (!cube.isRemoved() || cube.getRemovalReason() == Entity.RemovalReason.UNLOADED_TO_CHUNK);
	}

	private static void remove(@Nullable CubeEntity cube) {
		if (cube != null && !cube.isRemoved()) {
			cube.discard();
		}
	}

	/** Five puffs where the cube released last is or was; none when there was none since the vent was loaded. */
	private void puff(ServerLevel level) {
		if (releasedAt == null) {
			return;
		}
		Vec3 at = releasedAt.subtract(releasedSpeed.scale(PUFF_BEHIND));
		for (int i = 0; i < DESTROY_PUFFS; i++) {
			level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 0, releasedSpeed.x, releasedSpeed.y, releasedSpeed.z, 1.0);
		}
	}

	private void play(ServerLevel level, SoundEvent sound, float volume) {
		level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, volume, 1.0F);
	}

	/** However the block goes, by a creative player too: its item drops and both its cubes go, the released one in puffs. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level instanceof ServerLevel server) {
			Block.popResource(server, pos, new ItemStack(PortalGunCubes.vent(kind)));
			follow();
			puff(server);
			remove(stored);
			remove(released);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		kind = CubeEntity.kindOf(input.getStringOr(KIND, ""));
		powered = input.getBooleanOr(POWERED, false);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putString(KIND, kind.serialName());
		output.putBoolean(POWERED, powered);
	}
}
