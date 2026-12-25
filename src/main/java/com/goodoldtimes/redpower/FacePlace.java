package com.goodoldtimes.redpower;

import com.goodoldtimes.portalgun.CheckpointBlock;
import com.goodoldtimes.redpower.logic.FaceFrame;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * The click that puts a {@link FacePartCore} on a face of a block.
 * Spec: {@code RedPowerLogic-2.0pr5b2/eloraam/logic/ItemLogic.java:49-125}.
 */
public final class FacePlace {
	/** The pitch, in degrees down, from which a player looks down rather than ahead. */
	private static final float LOOKS_DOWN = 45;

	/** Makes the part of the item in hand. */
	public interface Maker {
		/**
		 * @param face the face, 0 to 5, on which the part lies in its own block
		 * @param rotation 0 to 3
		 */
		FacePartCore make(int face, int rotation);
	}

	private FacePlace() {
	}

	/**
	 * Places the part on the clicked face, turned by the player's look; false when the support refuses or the cell is
	 * taken. It is the whole click: it also plays the sound and takes one item from the hand, except in creative. The
	 * part always goes in front of the clicked block, also when that one could be replaced, as grass. On the client it
	 * only answers whether the part would go there, and changes nothing.
	 *
	 * @param block the block of that kind of core, a {@link MicroHostBlock}
	 */
	public static boolean place(UseOnContext context, Block block, Maker maker) {
		Level level = context.getLevel();
		Direction clicked = context.getClickedFace();
		BlockPos pos = context.getClickedPos().relative(clicked);
		if (!takes(level, context.getClickedPos(), clicked)) {
			return false;
		}
		Direction face = clicked.getOpposite();
		Player player = context.getPlayer();
		int rotation = rotation(face, context.getRotation(), player == null ? 0 : player.getXRot());
		FacePartCore part = maker.make(face.get3DDataValue(), rotation);
		if (level.isClientSide()) {
			return MicroHostSwap.canPlace(level, pos, part);
		}
		if (!MicroHostSwap.place(level, pos, (MicroHostBlock) block, part)) {
			return false;
		}
		playSound(level, pos, block);
		level.gameEvent(player, GameEvent.BLOCK_PLACE, pos);
		context.getItemInHand().consume(1, player);
		return true;
	}

	/**
	 * Whether a block takes a new part on a side: a full cube or an opaque cover. Narrower than {@link WireSupport},
	 * which says what a part already there may stay on: the slab, the stairs, the farmland, the scaffold, the piston and
	 * the checkpoint hold one on some sides and are no full cube of 1.2.5 ({@code RedPowerLib.isSideNormal} against
	 * {@code canSupportWire}).
	 */
	private static boolean takes(Level level, BlockPos pos, Direction side) {
		if (!WireSupport.holds(level, pos.relative(side), side.getOpposite())) {
			return false;
		}
		if (level.getBlockEntity(pos) instanceof MicroHostBlockEntity) {
			return true;
		}
		BlockState state = level.getBlockState(pos);
		Block block = state.getBlock();
		return !(block instanceof PistonBaseBlock || block == Blocks.MOVING_PISTON || block instanceof CheckpointBlock)
				&& Block.isShapeFullBlock(state.getBlockSupportShape(level, pos));
	}

	/**
	 * The first rotation of a part: its front goes the way the player looks. The case of each face
	 * ({@code ItemLogic.java:78-104}), with the front the part gets:
	 *
	 * <table>
	 * <caption>Front of a new part</caption>
	 * <tr><th>Lies on</th><th>Player looks (yaw)</th><th>Front</th></tr>
	 * <tr><td>0, the floor</td><td>any of the four ways</td><td>that way</td></tr>
	 * <tr><td>1, the ceiling</td><td>any of the four ways</td><td>that way</td></tr>
	 * <tr><td>2, the wall to the north</td><td>east or west; north or south</td><td>that way; up, or down from a pitch of 45</td></tr>
	 * <tr><td>3, the wall to the south</td><td>east or west; north or south</td><td>that way; up, or down from a pitch of 45</td></tr>
	 * <tr><td>4, the wall to the west</td><td>north or south; east or west</td><td>that way; up, or down from a pitch of 45</td></tr>
	 * <tr><td>5, the wall to the east</td><td>north or south; east or west</td><td>that way; up, or down from a pitch of 45</td></tr>
	 * </table>
	 */
	static int rotation(Direction face, float yaw, float pitch) {
		Direction front = Direction.fromYRot(yaw);
		if (front.getAxis() == face.getAxis()) {
			front = pitch >= LOOKS_DOWN ? Direction.DOWN : Direction.UP;
		}
		int rotation = 0;
		while (FaceFrame.worldFace(face.get3DDataValue(), rotation, FaceFrame.FRONT) != front.get3DDataValue()) {
			rotation++;
		}
		return rotation;
	}

	/** The block's own sound, lower, as {@code ItemLogic.java:17-20}. */
	private static void playSound(Level level, BlockPos pos, Block block) {
		BlockSoundSet sounds = block.defaultBlockState().getSounds(level);
		sounds.placeSound().ifPresent(sound -> level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound,
				SoundSource.BLOCKS, (sounds.volume() + 1.0F) / 2.0F, sounds.pitch() * 0.8F));
	}
}
