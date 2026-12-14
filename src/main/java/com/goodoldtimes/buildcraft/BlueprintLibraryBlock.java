package com.goodoldtimes.buildcraft;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The blueprint library of BuildCraft Builders 3.1.5 in the world, {@code good-old-times:blueprint_library}
 * ({@code docs/modpack/buildcraft-plantas.md}). The player who places it is its owner. A click
 * opens its screen, unless the library is locked and the player is not the owner; the player who
 * opens it is the one whose list the library reads and fills. The work runs in
 * {@link BlueprintLibraryBlockEntity}, on the server.
 */
public class BlueprintLibraryBlock extends BaseEntityBlock {
	public BlueprintLibraryBlock(Properties properties) {
		super(properties);
	}

	/** The player who places the library owns it. */
	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (placer instanceof Player player && level.getBlockEntity(pos) instanceof BlueprintLibraryBlockEntity library) {
			library.setOwner(player.getUUID());
		}
	}

	/** Opens the screen for the owner, or for anyone while the library is not locked. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof BlueprintLibraryBlockEntity library
				&& library.mayOpen(player.getUUID())) {
			library.setUser(player.getUUID());
			player.openMenu(library);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new BlueprintLibraryBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null
				: createTickerHelper(type, BuildCraftBlueprints.BLUEPRINT_LIBRARY_BLOCK_ENTITY, BlueprintLibraryBlockEntity::serverTick);
	}
}
