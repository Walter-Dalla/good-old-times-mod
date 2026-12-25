package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.wiring.WireKind;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A wire or a cable: it goes in front of the clicked block, on the face that touches it, when that block holds one.
 * Spec: {@code RedPowerWiring-2.0pr5b2/eloraam/wiring/MicroPlacementWire.java}.
 */
public final class WireItem extends Item {
	private static final String NO_JACKET = "";

	private final WireKind kind;
	private final int colour;

	/** @param colour 0-15; -1 for none */
	public WireItem(Properties properties, WireKind kind, int colour) {
		super(properties);
		this.kind = kind;
		this.colour = colour;
	}

	public WireKind kind() {
		return kind;
	}

	/** 0-15; -1 for none. */
	public int colour() {
		return colour;
	}

	@Override
	public InteractionResult useOn(UseOnContext click) {
		Level level = click.getLevel();
		BlockPos pos = click.getClickedPos().relative(click.getClickedFace());
		Direction side = click.getClickedFace().getOpposite();
		int face = side.get3DDataValue();
		if (level.getBlockEntity(pos) instanceof MicroHostBlockEntity host && host.core() instanceof WireCore wire) {
			if (!wire.canAdd(kind, colour, face)) {
				return InteractionResult.FAIL;
			}
			if (!level.isClientSide()) {
				wire.addFace(face);
			}
			return placed(click, pos);
		}
		if (!WireSupport.holds(level, pos, side) || !enters(level, pos, new WireCore(kind, colour, 1 << face, NO_JACKET))) {
			return InteractionResult.FAIL;
		}
		return placed(click, pos);
	}

	/** Puts a new core in a block without one; the client only answers whether it would go there. */
	static boolean enters(Level level, BlockPos pos, WireCore core) {
		return level.isClientSide() ? MicroHostSwap.canPlace(level, pos, core) : MicroHostSwap.place(level, pos, RedPowerWiring.WIRE_BLOCK, core);
	}

	/** What follows a wire that was placed: the block's sound, lower, and one item less, except in creative. */
	static InteractionResult placed(UseOnContext click, BlockPos pos) {
		Level level = click.getLevel();
		if (!level.isClientSide()) {
			Player player = click.getPlayer();
			BlockSoundSet sounds = RedPowerWiring.WIRE_BLOCK.defaultBlockState().getSounds(level);
			sounds.placeSound().ifPresent(sound -> level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound,
					SoundSource.BLOCKS, (sounds.volume() + 1.0F) / 2.0F, sounds.pitch() * 0.8F));
			level.gameEvent(player, GameEvent.BLOCK_PLACE, pos);
			click.getItemInHand().consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}
}
