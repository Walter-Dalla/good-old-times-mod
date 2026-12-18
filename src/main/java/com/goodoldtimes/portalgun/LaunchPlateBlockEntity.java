package com.goodoldtimes.portalgun;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.PlateRule;
import com.goodoldtimes.portalgun.rule.PortalPlane;
import com.goodoldtimes.portalgun.rule.TravelRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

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
	/** Ticks since the launch the cell shows; not saved: a world loaded meanwhile shows it from the start. */
	private int shown;
	/** Entities launched from this cell that still rise; not saved. */
	private final List<Entity> rising = new ArrayList<>();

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

	/**
	 * An entity touches the cell. When the plate may launch and the entity is well placed
	 * ({@link PlateRule#suitable}), one that stands on the ground at a floor or wall plate is lifted
	 * off it, and the next contact launches it; any other is launched now.
	 */
	void touch(ServerLevel level, Entity entity) {
		LaunchPlateBlockEntity other = other();
		if (other == null || !PlateRule.needsPowerMet(needsPower, level.hasNeighborSignal(worldPosition) || level.hasNeighborSignal(other.worldPosition))) {
			return;
		}
		if (!suits(other, entity)) {
			return;
		}
		double lift = PlateRule.lift(plane.set(), entity.onGround());
		if (lift > 0.0) {
			// For a player this tells the client, which keeps its own position.
			entity.teleportTo(entity.getX(), entity.getY() + lift, entity.getZ());
			entity.setOnGround(false);
			return;
		}
		launch(level, entity);
		show(level);
		other.show(level);
	}

	/** Whether {@code entity} is where the plate launches it from; its signal is not asked. */
	boolean suits(Entity entity) {
		LaunchPlateBlockEntity other = other();
		return other != null && suits(other, entity);
	}

	private boolean suits(LaunchPlateBlockEntity other, Entity entity) {
		Vec3 speed = PortalTravel.movement(entity);
		AABB box = entity.getBoundingBox();
		TravelRule.Body body = new TravelRule.Body(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, speed.x, speed.y, speed.z);
		return PlateRule.suitable(plane, worldPosition.getY() > other.worldPosition.getY(), worldPosition.getX(), worldPosition.getY(),
				worldPosition.getZ(), body);
	}

	private void launch(ServerLevel level, Entity entity) {
		PlateRule.Launch launch = PlateRule.launch(plane.set(), plane.type(), horizontal, vertical, PortalTravel.isCreature(entity));
		// The radio's own tick drags it after the contact, as the original did, so it takes the launch as it is.
		if (entity instanceof LivingEntity && !entity.isInWater() && !entity.isInLava()) {
			launch = PlateRule.afterAirTick(launch);
		}
		entity.setDeltaMovement(launch.vx(), launch.vy(), launch.vz());
		entity.needsSync = true;
		if (entity instanceof TurretEntity turret && plane.set() != PortalPlane.CEILING) {
			turret.setLaunched();
		}
		if (entity instanceof FallingBlockEntity falling) {
			// Its age starts again, so that a long flight does not break it.
			falling.time = 2;
		}
		if (entity instanceof ServerPlayer player) {
			player.connection.send(new ClientboundSetEntityMotionPacket(player));
			// Until the client reports again, the server reads the launch, not the speed the player came with.
			player.setKnownMovement(player.getDeltaMovement());
		}
		level.playSound(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, PortalGunSounds.PLATE_LAUNCH,
				SoundSource.BLOCKS, PortalGunSounds.VOLUME_PLATE_LAUNCH, 1.0F);
		if (!rising.contains(entity)) {
			rising.add(entity);
		}
	}

	/** Shows a launch from its first tick, also when one is being shown. */
	private void show(ServerLevel level) {
		shown = 0;
		setLaunching(level, true);
	}

	private void setLaunching(Level level, boolean launching) {
		if (getBlockState().getValue(LaunchPlateBlock.LAUNCHING) != launching) {
			level.setBlock(worldPosition, getBlockState().setValue(LaunchPlateBlock.LAUNCHING, launching), Block.UPDATE_CLIENTS);
		}
	}

	/**
	 * A cell with no other one goes away: one placed by a command, or one whose other cell was taken
	 * without a neighbour update. An other cell in an unloaded chunk is not gone. The shown launch ends after
	 * {@link PlateRule#ANIMATION} ticks, and each launched entity has its fall distance cleared once,
	 * when it stops rising.
	 */
	public static void serverTick(Level level, BlockPos pos, BlockState state, LaunchPlateBlockEntity plate) {
		if (plate.pair == null || level.hasChunkAt(plate.pair) && plate.other() == null) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			return;
		}
		if (state.getValue(LaunchPlateBlock.LAUNCHING) && ++plate.shown >= PlateRule.ANIMATION) {
			plate.setLaunching(level, false);
		}
		plate.rising.removeIf(entity -> {
			boolean done = entity.isRemoved() || PortalTravel.movement(entity).y <= 0.0;
			if (done) {
				entity.resetFallDistance();
			}
			return done;
		});
	}

	/** Whatever removes the plate, its top cell drops the one item; the other cell follows by the neighbour change. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null && pair != null && plane.top()) {
			RemovalDrop.drop(level, pos, PortalGunFixtures.LAUNCH_PLATE_ITEM);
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
