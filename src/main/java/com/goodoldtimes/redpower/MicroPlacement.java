package com.goodoldtimes.redpower;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroGeometry;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

/** A click with a microblock: {@link Micro#tries} says where it may go, and the first block that takes it gets it. */
public final class MicroPlacement {
	/** Where a click puts a part. */
	public record Target(BlockPos pos, int place) {
	}

	private MicroPlacement() {
	}

	/** Where the click puts the part in hand, the same on the client and on the server; null when it fits nowhere. */
	public static @Nullable Target find(UseOnContext click) {
		MicroPart part = click.getItemInHand().get(RedPowerMicro.PART);
		if (part == null) {
			return null;
		}
		Level level = click.getLevel();
		BlockPos clicked = click.getClickedPos();
		int face = click.getClickedFace().get3DDataValue();
		Vec3 at = click.getClickLocation().subtract(Vec3.atLowerCornerOf(clicked));
		int hit = level.getBlockEntity(clicked) instanceof MicroHostBlockEntity host ? host.clicked(face, at) : -1;
		for (Micro.Try attempt : Micro.tries(part.shape().family(), face, at.x, at.y, at.z, hit)) {
			BlockPos pos = attempt.next() ? clicked.relative(click.getClickedFace()) : clicked;
			if (accepts(click, pos, attempt.place(), part.shape())) {
				return new Target(pos, attempt.place());
			}
		}
		return null;
	}

	/** A block of microblocks takes what fits; a replaceable one gives its place when no creature is in the new part's box. */
	private static boolean accepts(UseOnContext click, BlockPos pos, int place, Micro.Shape shape) {
		Level level = click.getLevel();
		if (level.getBlockEntity(pos) instanceof MicroHostBlockEntity host) {
			return host.canAdd(place, shape);
		}
		MicroGeometry.Box box = MicroGeometry.bounds(place, shape);
		return level.isInWorldBounds(pos) && level.getBlockState(pos).canBeReplaced(new BlockPlaceContext(click))
				&& level.isUnobstructed(null, Shapes.box(box.x0(), box.y0(), box.z0(), box.x1(), box.y1(), box.z1()).move(pos));
	}

	/** Places on the server alone: a block the client placed ahead, and the server refused, would stay there without its parts. */
	static InteractionResult use(UseOnContext click) {
		Target target = find(click);
		if (target == null) {
			return InteractionResult.FAIL;
		}
		Level level = click.getLevel();
		if (!level.isClientSide()) {
			ItemStack stack = click.getItemInHand();
			MicroPart part = stack.get(RedPowerMicro.PART);
			if (!put(level, target, part)) {
				return InteractionResult.FAIL;
			}
			Player player = click.getPlayer();
			playSound(level, target.pos, part);
			level.gameEvent(player, GameEvent.BLOCK_PLACE, target.pos);
			stack.consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}

	/** The neighbours hear of a new block only once it has its part: an empty one would leave at their first notice. */
	private static boolean put(Level level, Target target, MicroPart part) {
		if (level.getBlockEntity(target.pos) instanceof MicroHostBlockEntity host) {
			return host.add(target.place, part);
		}
		BlockState state = RedPowerMicro.BLOCK.defaultBlockState();
		if (!level.setBlock(target.pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)
				|| !(level.getBlockEntity(target.pos) instanceof MicroHostBlockEntity host) || !host.add(target.place, part)) {
			return false;
		}
		state.updateNeighbourShapes(level, target.pos, Block.UPDATE_ALL);
		return true;
	}

	/** The sound of stone, with the volume and the pitch of the material's block. */
	private static void playSound(Level level, BlockPos pos, MicroPart part) {
		Block block = part.block();
		BlockSoundSet sounds = (block == null ? RedPowerMicro.BLOCK : block).defaultBlockState().getSounds(level);
		Blocks.STONE.defaultBlockState().getSounds(level).placeSound().ifPresent(sound -> level.playSound(null, pos.getX() + 0.5,
				pos.getY() + 0.5, pos.getZ() + 0.5, sound, SoundSource.BLOCKS, (sounds.volume() + 1.0F) / 2.0F, sounds.pitch() * 0.8F));
	}
}
