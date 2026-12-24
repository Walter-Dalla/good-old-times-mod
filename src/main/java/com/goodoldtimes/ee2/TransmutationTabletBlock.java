package com.goodoldtimes.ee2;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The transmutation tablet, a plate on the floor ({@code docs/modpack/equivalent-exchange-2-mesa.md} § Bloco).
 * It holds nothing: what is on it belongs to the player who uses it.
 */
public class TransmutationTabletBlock extends Block {
	/** Height of the plate in pixels: a fifth of a block. */
	public static final double HEIGHT = 0.2 * 16;
	private static final VoxelShape SHAPE = box(0, 0, 0, 16, HEIGHT, 16);

	public TransmutationTabletBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (player instanceof ServerPlayer server) {
			TransmutationMenu.openBlock(server, pos);
		}
		return InteractionResult.SUCCESS;
	}
}
