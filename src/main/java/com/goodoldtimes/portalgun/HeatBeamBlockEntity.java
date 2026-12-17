package com.goodoldtimes.portalgun;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.BeamRule;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;
import com.goodoldtimes.portalgun.rule.TravelRule.Cell;
import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The state of a heat beam device, saved with the world: whether an emitter had a signal, and how long
 * a receiver or a sensor stays lit ({@link BeamRule.Receiver}). While it has a signal an emitter walks
 * its beam every tick ({@link BeamRule#walk}) and does what the walk answers; the segments go to the
 * client for the renderer and are never saved.
 */
public class HeatBeamBlockEntity extends BlockEntity {
	private static final String ACTIVE = "active";
	private static final String POWERED = "powered";
	private static final String TIMEOUT = "timeout";
	/** Only in the data sent to the client. */
	private static final String SEGMENTS = "segments";
	/** Colour of the spark a beam ends in, opaque white. */
	private static final int SPARK = 0xFFFFFFFF;
	/** Coordinates in a segment: three for each of its two ends. */
	private static final int COORDINATES = 6;
	private static final Codec<List<BeamRule.Segment>> SEGMENTS_CODEC = Codec.DOUBLE.listOf()
			.xmap(HeatBeamBlockEntity::segments, HeatBeamBlockEntity::coordinates);

	/** Whether the emitter had a signal on its last tick. */
	private boolean powered;
	/** The state of a receiver or a sensor; off in an emitter. */
	private BeamRule.Receiver receiver = BeamRule.Receiver.OFF;
	private List<BeamRule.Segment> segments = List.of();

	public HeatBeamBlockEntity(BlockPos pos, BlockState state) {
		super(PortalGunEnergy.HEAT_BEAM_DEVICE, pos, state);
	}

	/** The pieces of the emitter's beam, in order; empty without a signal. Known to the client. */
	public List<BeamRule.Segment> segments() {
		return segments;
	}

	/** One tick of an emitter, on the server. */
	static void emitterTick(Level level, BlockPos pos, BlockState state, HeatBeamBlockEntity emitter) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		boolean signal = level.hasNeighborSignal(pos);
		if (signal && !emitter.powered) {
			level.playSound(null, pos, PortalGunSounds.BEAM_START, SoundSource.BLOCKS, PortalGunSounds.VOLUME_BEAM_START, 1.0F);
		}
		if (signal != emitter.powered || signal != state.getValue(HeatBeamEmitterBlock.POWERED)) {
			emitter.powered = signal;
			emitter.setChanged();
			level.setBlock(pos, state.setValue(HeatBeamEmitterBlock.POWERED, signal), Block.UPDATE_CLIENTS);
		}
		List<BeamRule.Segment> walked = List.of();
		if (signal) {
			int facing = state.getValue(FaceDeviceBlock.FACING).get3DDataValue();
			BeamRule.Walk walk = BeamRule.walk(BeamRule.emitter(facing, pos.getX(), pos.getY(), pos.getZ()), new LevelWorld(server));
			walk.effects().forEach(effect -> apply(server, effect));
			walked = walk.segments();
		}
		if (!walked.equals(emitter.segments)) {
			emitter.segments = walked;
			level.sendBlockUpdated(pos, emitter.getBlockState(), emitter.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** Does one effect of a walk; the rule already decided it. */
	private static void apply(ServerLevel level, BeamRule.Effect effect) {
		switch (effect) {
			case BeamRule.Effect.Activate activate -> {
			}
			case BeamRule.Effect.Ignite ignite -> {
				Entity entity = level.getEntity(ignite.entity());
				if (entity != null) {
					entity.igniteForSeconds(BeamRule.TURRET_FIRE_SECONDS);
				}
			}
			case BeamRule.Effect.Push push -> {
			}
			case BeamRule.Effect.FadePellet fade -> {
				if (level.getEntity(fade.entity()) instanceof PelletEntity pellet) {
					pellet.beamTouch();
				}
			}
			case BeamRule.Effect.LightPrism prism -> {
				// LevelWorld reports no prism cube yet, so no walk answers this.
			}
			case BeamRule.Effect.Spark spark -> level.sendParticles(ColorParticleOption.create(PortalGun.PORTAL_SPARK, SPARK),
					spark.at().x(), spark.at().y(), spark.at().z(), 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	/** What the walk asks of the game. No portal and no prism cube sends the beam on yet. */
	private record LevelWorld(ServerLevel level) implements BeamRule.World {
		@Override
		public BeamRule.Trace trace(Point from, Point direction, double length) {
			List<Cell> sensors = new ArrayList<>();
			Vec3 start = vector(from);
			Optional<BlockHitResult> hit = PortalGunEnergy.trace(level, start, start.add(vector(direction).scale(length)),
					(state, face) -> {
						if (kindOf(state) == HeatBeamReceiverBlock.Kind.SENSOR && face.getDirection() != state.getValue(FaceDeviceBlock.FACING)) {
							sensors.add(cell(face.getBlockPos()));
							return true;
						}
						return isTransparent(state);
					});
			return new BeamRule.Trace(hit.map(face -> new BeamRule.Hit(point(face.getLocation()), cell(face.getBlockPos()),
					face.getDirection().get3DDataValue())), sensors);
		}

		@Override
		public List<BeamRule.Touched> entities(Point from, Point to) {
			Vec3 start = vector(from);
			return PortalGunEnergy.entitiesOnTheWay(level, null, start, vector(to)).stream()
					.map(met -> new BeamRule.Touched(met.entity().getId(), kind(met.entity()), met.at().distanceTo(start), point(met.at()),
							met.entity().onGround()))
					.toList();
		}

		@Override
		public Optional<BeamRule.Link> portal(BeamRule.Hit hit) {
			return Optional.empty();
		}

		@Override
		public Optional<BeamRule.Start> prism(BeamRule.Touched cube) {
			return Optional.empty();
		}

		@Override
		public BeamRule.Target target(BeamRule.Hit hit) {
			HeatBeamReceiverBlock.Kind kind = kindOf(level.getBlockState(pos(hit.outside())));
			if (kind == null) {
				return BeamRule.Target.NONE;
			}
			return kind == HeatBeamReceiverBlock.Kind.RECEIVER ? BeamRule.Target.RECEIVER : BeamRule.Target.SENSOR;
		}

		private static BeamRule.Kind kind(Entity entity) {
			if (entity instanceof PelletEntity) {
				return BeamRule.Kind.PELLET;
			}
			return entity instanceof LivingEntity ? BeamRule.Kind.LIVING : BeamRule.Kind.SOLID;
		}

		/** Which of the two a receiver or a sensor is, null for any other block. */
		private static HeatBeamReceiverBlock.@Nullable Kind kindOf(BlockState state) {
			return state.getBlock() instanceof HeatBeamReceiverBlock device ? device.kind() : null;
		}

		/** Iron bars, glass and glass panes; the stained ones, which 1.2.5 did not have, are glass too. */
		private static boolean isTransparent(BlockState state) {
			Block block = state.getBlock();
			return block == Blocks.IRON_BARS || block == Blocks.GLASS || block == Blocks.GLASS_PANE
					|| block instanceof StainedGlassBlock || block instanceof StainedGlassPaneBlock;
		}
	}

	private static Vec3 vector(Point point) {
		return new Vec3(point.x(), point.y(), point.z());
	}

	private static Point point(Vec3 vector) {
		return new Point(vector.x, vector.y, vector.z);
	}

	private static Cell cell(BlockPos pos) {
		return new Cell(pos.getX(), pos.getY(), pos.getZ());
	}

	private static BlockPos pos(Cell cell) {
		return new BlockPos(cell.x(), cell.y(), cell.z());
	}

	private static List<Double> coordinates(List<BeamRule.Segment> segments) {
		List<Double> coordinates = new ArrayList<>();
		for (BeamRule.Segment segment : segments) {
			for (Point end : List.of(segment.from(), segment.to())) {
				coordinates.addAll(List.of(end.x(), end.y(), end.z()));
			}
		}
		return coordinates;
	}

	private static List<BeamRule.Segment> segments(List<Double> coordinates) {
		List<BeamRule.Segment> segments = new ArrayList<>();
		for (int i = 0; i + COORDINATES <= coordinates.size(); i += COORDINATES) {
			segments.add(new BeamRule.Segment(new Point(coordinates.get(i), coordinates.get(i + 1), coordinates.get(i + 2)),
					new Point(coordinates.get(i + 3), coordinates.get(i + 4), coordinates.get(i + 5))));
		}
		return List.copyOf(segments);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		powered = input.getBooleanOr(POWERED, false);
		receiver = new BeamRule.Receiver(input.getBooleanOr(ACTIVE, false), input.getIntOr(TIMEOUT, 0));
		segments = input.read(SEGMENTS, SEGMENTS_CODEC).orElse(List.of());
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean(ACTIVE, receiver.active());
		output.putBoolean(POWERED, powered);
		output.putInt(TIMEOUT, receiver.timeout());
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** The saved fields and the segments, which are not saved. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = saveCustomOnly(registries);
		tag.store(SEGMENTS, SEGMENTS_CODEC, segments);
		return tag;
	}
}
