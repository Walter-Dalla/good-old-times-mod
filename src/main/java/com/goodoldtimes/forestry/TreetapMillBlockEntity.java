package com.goodoldtimes.forestry;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.cultivation.TreetapMillRule;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.RubberWoodBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The treetap mill in the world: the energy and the rubber trees around it of its
 * {@link TreetapMillRule}. It has no slot: its resin falls on the ground, and nothing enters or
 * leaves by pipe.
 */
public class TreetapMillBlockEntity extends MillBlockEntity {
	private final TreetapMillRule rule = new TreetapMillRule(new Host());

	public TreetapMillBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryMills.TREETAP_ENTITY, pos, state, 0, new MjBuffer(10, 50, 200, 500));
	}

	/** The rule's turn and trees. */
	private final class Host implements TreetapMillRule.Host {
		@Override
		public int charge() {
			return mill().charge();
		}

		@Override
		public void arm(float speed) {
			mill().arm(speed);
		}

		@Override
		public @Nullable String resinAt(int dx, int dy, int dz) {
			BlockState state = server().getBlockState(worldPosition.offset(dx, dy, dz));
			return state.is(Ic2Resources.RUBBER_WOOD) ? state.getValue(RubberWoodBlock.RESIN).getSerializedName() : null;
		}

		@Override
		public void empty(int dx, int dy, int dz) {
			BlockPos pos = worldPosition.offset(dx, dy, dz);
			server().setBlock(pos, server().getBlockState(pos).setValue(RubberWoodBlock.RESIN, RubberWoodBlock.Resin.NONE), Block.UPDATE_ALL);
		}

		@Override
		public void throwResin(int dx, int dy, int dz, int count) {
			BlockPos pos = worldPosition.offset(dx, dy, dz);
			for (int resin = 0; resin < count; resin++) {
				server().addFreshEntity(new ItemEntity(server(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
						new ItemStack(Ic2Resources.STICKY_RESIN)));
			}
		}

		@Override
		public int nextInt(int bound) {
			return server().getRandom().nextInt(bound);
		}
	}

	/** The rule runs on the server only. */
	private ServerLevel server() {
		return (ServerLevel) Objects.requireNonNull(level);
	}

	@Override
	protected boolean work() {
		return rule.work();
	}

	@Override
	protected void fire() {
		rule.fire();
	}

	@Override
	protected int workState() {
		return Objects.hash(super.workState(), rule.save());
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return false;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return false;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		rule.load(loadWalk(input));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		saveWalk(output, rule.save());
	}
}
