package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.machine.TubeKind;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A tube in hand: it goes in the middle of the block in front of the one clicked, with the covers that are there. Nothing
 * needs to hold it. Spec: {@code RedPowerMachine-2.0pr5b2/eloraam/machine/MicroPlacementTube.java}.
 */
public final class TubeBlockItem extends Item {
	private final TubeKind kind;

	public TubeBlockItem(Properties properties, TubeKind kind) {
		super(properties);
		this.kind = kind;
	}

	public TubeKind kind() {
		return kind;
	}

	@Override
	public InteractionResult useOn(UseOnContext click) {
		Level level = click.getLevel();
		BlockPos pos = click.getClickedPos().relative(click.getClickedFace());
		TubeCore core = new TubeCore(kind);
		boolean enters = level.isClientSide() ? MicroHostSwap.canPlace(level, pos, core)
				: MicroHostSwap.place(level, pos, RedPowerTubes.TUBE_BLOCK, core);
		// The sound is the one of every block of covers.
		return enters ? WireItem.placed(click, pos) : InteractionResult.FAIL;
	}
}
