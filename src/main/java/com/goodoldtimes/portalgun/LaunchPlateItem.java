package com.goodoldtimes.portalgun;

import com.goodoldtimes.portalgun.rule.PlacementRule;
import com.goodoldtimes.portalgun.rule.PlateRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Places the two cells of a launch plate on a block's face, or nothing when either does not fit. */
public class LaunchPlateItem extends Item {
	public LaunchPlateItem(Item.Properties properties) {
		super(properties);
	}

	/** The first cell is the one in front of the clicked face; a clicked snow layer stands for the block under it. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getLevel() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		Direction clickedFace = context.getClickedFace();
		BlockPos hit = context.getClickedPos();
		BlockPos first = (level.getBlockState(hit).is(Blocks.SNOW) ? hit.below() : hit).relative(clickedFace);
		Player player = context.getPlayer();
		float yaw = player == null ? 0.0F : player.getYRot();
		float pitch = player == null ? 0.0F : player.getXRot();
		int face = clickedFace.get3DDataValue();
		PlacementRule.Pos other = PlateRule.secondCell(face, new PlacementRule.Pos(first.getX(), first.getY(), first.getZ()), yaw, pitch);
		BlockPos second = new BlockPos(other.x(), other.y(), other.z());
		Direction support = clickedFace.getOpposite();
		if (!fits(level, first, support) || !fits(level, second, support)) {
			return InteractionResult.FAIL;
		}
		BlockState plate = PortalGunFixtures.LAUNCH_PLATE.defaultBlockState().setValue(LaunchPlateBlock.FACE, support);
		level.setBlock(first, plate, Block.UPDATE_ALL);
		level.setBlock(second, plate, Block.UPDATE_ALL);
		if (!(level.getBlockEntity(first) instanceof LaunchPlateBlockEntity firstPlate)
				|| !(level.getBlockEntity(second) instanceof LaunchPlateBlockEntity secondPlate)) {
			level.setBlock(first, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(second, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			return InteractionResult.FAIL;
		}
		int yawDirection = PlateRule.yawDirection(yaw);
		firstPlate.setup(PlateRule.plane(face, yawDirection, true), second);
		secondPlate.setup(PlateRule.plane(face, yawDirection, false), first);
		context.getItemInHand().consume(1, player);
		return InteractionResult.SUCCESS;
	}

	/** Air, fire, a snow layer, a vine or anything a block may replace, with the plate's support and no liquid. */
	private static boolean fits(Level level, BlockPos cell, Direction support) {
		BlockState state = level.getBlockState(cell);
		return (state.canBeReplaced() || state.is(BlockTags.FIRE) || state.is(Blocks.SNOW) || state.is(Blocks.VINE))
				&& level.isInWorldBounds(cell) && LaunchPlateBlock.canStay(level, cell, support);
	}
}
