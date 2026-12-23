package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.silicon.LaserRule;
import com.goodoldtimes.buildcraft.silicon.PowerAverage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The laser in the world: ties a {@link LaserRule} to the level. The rule's store is what the MJ
 * lookup finds on every face. The search reads the block entities of the volume in front of the
 * laser, loaded chunks only; the target table is looked up again by position on every use, so a
 * table that went away is simply not found.
 * <p>
 * Saves {@code mj} only: the aim and the beam come back with the next search. The client gets the
 * target ({@code target}, absent with the beam off), the beam's end ({@code beam_x}, {@code beam_y},
 * {@code beam_z}) and the MJ handed over on the last tick ({@code power}), for the renderer; there
 * is no entity for the beam.
 */
public class LaserBlockEntity extends BlockEntity {
	/** The beam leaves the laser this far in front of the block's centre. */
	public static final double BEAM_START = 0.3;
	/** The beam's end sits this high on the table: the table's height. */
	public static final double BEAM_HEIGHT = AssemblyTableBlock.HEIGHT / 16.0;
	/** The beam's end wanders up to this far from the table's centre on x and z. */
	public static final double BEAM_WANDER = 0.1;
	private static final String TARGET_TAG = "target";
	private static final String BEAM_X_TAG = "beam_x";
	private static final String BEAM_Y_TAG = "beam_y";
	private static final String BEAM_Z_TAG = "beam_z";
	private static final String POWER_TAG = "power";

	private final LaserRule<BlockPos> rule = new LaserRule<>();
	private final MjReceiver receiver = FactoryMachine.receiver(rule.store(), rule::powerRequest);
	/** The table aimed at: the rule's on the server, as last synced on the client. */
	private @Nullable BlockPos target;
	private double beamX;
	private double beamY;
	private double beamZ;
	private float power;
	/** Client side: the power of the last ticks of this beam; a beam that went off starts a new one, as the original's entity did. */
	private PowerAverage average = new PowerAverage();
	/** Server side: the target and power the client was last sent, and whether the beam's end moved since. */
	private @Nullable BlockPos syncedTarget;
	private float syncedPower;
	private boolean beamMoved;

	public LaserBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftSilicon.LASER_BLOCK_ENTITY, pos, state);
	}

	/** What the MJ lookup finds on every face: the rule's store. */
	public MjReceiver mjReceiver() {
		return receiver;
	}

	/** The rule (gametests read it). */
	public LaserRule<BlockPos> rule() {
		return rule;
	}

	/** The table the beam aims at, or {@code null} with the beam off; on the client, as last synced. */
	public @Nullable BlockPos target() {
		return target;
	}

	/** The beam's end, x. */
	public double beamX() {
		return beamX;
	}

	/** The beam's end, y. */
	public double beamY() {
		return beamY;
	}

	/** The beam's end, z. */
	public double beamZ() {
		return beamZ;
	}

	/** The MJ handed to the table on the last tick; on the client, as last synced. */
	public float power() {
		return power;
	}

	/** Client side: the mean of {@link #power()} over the last {@link PowerAverage#TICKS} ticks of the beam. */
	public float meanPower() {
		if (level != null && target != null) {
			average.advance(level.getGameTime(), power);
		}
		return average.mean();
	}

	/** Server ticker: one tick of the rule, then saving and syncing what changed. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, LaserBlockEntity laser) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		float before = laser.rule.store().stored();
		RandomSource random = server.getRandom();
		laser.rule.tick(server.getGameTime(), random::nextInt, laser.new Surroundings(server, state.getValue(LaserBlock.FACING)));
		laser.target = laser.rule.target();
		laser.power = laser.rule.power();
		if (laser.rule.store().stored() != before) {
			laser.setChanged();
		}
		if (laser.beamMoved || !Objects.equals(laser.target, laser.syncedTarget) || laser.power != laser.syncedPower) {
			laser.beamMoved = false;
			laser.syncedTarget = laser.target;
			laser.syncedPower = laser.power;
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
		}
	}

	/** The assembly table at {@code pos} when it is loaded and still there. */
	private static @Nullable AssemblyTableBlockEntity table(Level level, BlockPos pos) {
		if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof AssemblyTableBlockEntity table && !table.isRemoved()) {
			return table;
		}
		return null;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		FactoryMachine.loadMj(input, rule.store());
		// The power changes only here: the ticks since the last look had the old one.
		meanPower();
		// Only the update tag carries the beam; the server finds its aim again.
		target = input.getIntArray(TARGET_TAG).filter(v -> v.length == 3).map(v -> new BlockPos(v[0], v[1], v[2])).orElse(null);
		beamX = input.getDoubleOr(BEAM_X_TAG, 0);
		beamY = input.getDoubleOr(BEAM_Y_TAG, 0);
		beamZ = input.getDoubleOr(BEAM_Z_TAG, 0);
		power = input.getFloatOr(POWER_TAG, 0);
		if (target == null) {
			average = new PowerAverage();
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		FactoryMachine.saveMj(output, rule.store());
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** The target, the beam's end and the last tick's power only. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			if (target != null) {
				output.putIntArray(TARGET_TAG, new int[] { target.getX(), target.getY(), target.getZ() });
				output.putDouble(BEAM_X_TAG, beamX);
				output.putDouble(BEAM_Y_TAG, beamY);
				output.putDouble(BEAM_Z_TAG, beamZ);
			}
			output.putFloat(POWER_TAG, power);
			return output.buildResult();
		}
	}

	/** The level around the laser as the rule sees it. */
	private final class Surroundings implements LaserRule.Surroundings<BlockPos> {
		private final ServerLevel level;
		private final Direction facing;

		Surroundings(ServerLevel level, Direction facing) {
			this.level = level;
			this.facing = facing;
		}

		@Override
		public List<BlockPos> tablesWithRecipe() {
			LaserRule.Volume volume = LaserRule.searchVolume(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
					facing.getStepX(), facing.getStepY(), facing.getStepZ());
			List<BlockPos> found = new ArrayList<>();
			for (int x = volume.minX(); x <= volume.maxX(); x++) {
				for (int y = volume.minY(); y <= volume.maxY(); y++) {
					for (int z = volume.minZ(); z <= volume.maxZ(); z++) {
						BlockPos pos = new BlockPos(x, y, z);
						AssemblyTableBlockEntity table = table(level, pos);
						if (table != null && table.hasCurrentRecipe()) {
							found.add(pos);
						}
					}
				}
			}
			return found;
		}

		@Override
		public boolean hasRecipe(BlockPos pos) {
			AssemblyTableBlockEntity table = table(level, pos);
			return table != null && table.hasCurrentRecipe();
		}

		@Override
		public void pointBeam(BlockPos pos) {
			RandomSource random = level.getRandom();
			beamX = pos.getX() + 0.5 + (random.nextFloat() - 0.5) * 2 * BEAM_WANDER;
			beamY = pos.getY() + BEAM_HEIGHT;
			beamZ = pos.getZ() + 0.5 + (random.nextFloat() - 0.5) * 2 * BEAM_WANDER;
			beamMoved = true;
		}

		@Override
		public void give(BlockPos pos, float mj) {
			AssemblyTableBlockEntity table = table(level, pos);
			if (table != null) {
				table.receiveLaserEnergy(mj);
			}
		}
	}
}
