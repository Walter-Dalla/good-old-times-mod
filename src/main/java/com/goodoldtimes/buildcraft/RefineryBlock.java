package com.goodoldtimes.buildcraft;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The refinery of BuildCraft Factory 3.1.5 in the world, {@code good-old-times:refinery}. Placed,
 * its {@link #FACING} (horizontal) turns the front towards the player. A click with the wrench
 * turns it a quarter (west to south, south to east, east to north, north to west); a click with a
 * container holding a fluid pours into its inputs; any other click opens its screen. The work runs
 * in {@link RefineryBlockEntity}.
 */
public class RefineryBlock extends BaseEntityBlock {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

	public RefineryBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	/**
	 * The wrench turns the refinery; a container holding a fluid pours into it (the click is used
	 * even when nothing fitted, as the original's); anything else goes on to the click that opens the
	 * screen. Only the server pours, since the client does not know the filters; both sides use the
	 * click, so the client does not go on to use the item.
	 */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hitResult) {
		if (stack.is(BuildCraftItems.WRENCH)) {
			if (level instanceof ServerLevel) {
				level.setBlock(pos, state.setValue(FACING, state.getValue(FACING).getCounterClockWise()), Block.UPDATE_ALL);
			}
			return InteractionResult.SUCCESS;
		}
		if (holdsFluid(player, hand) && level.getBlockEntity(pos) instanceof RefineryBlockEntity refinery) {
			if (level instanceof ServerLevel) {
				pour(refinery, stack, player, hand);
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	/**
	 * Pours what the hand holds into the inputs. Fabric plays the sound to everyone but the player,
	 * whose own client would have played it by pouring too: the server sends it to that player.
	 */
	private static void pour(RefineryBlockEntity refinery, ItemStack stack, Player player, InteractionHand hand) {
		FluidVariant fluid = heldFluid(player, hand);
		SoundEvent sound = stack.is(Items.POTION) ? SoundEvents.BOTTLE_EMPTY : FluidVariantAttributes.getEmptySound(fluid);
		if (FluidStorageUtil.interactWithFluidStorage(refinery.fillOnlyStorage(), player, hand) && player instanceof ServerPlayer serverPlayer) {
			serverPlayer.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.PLAYERS,
					player.getX(), player.getEyeY(), player.getZ(), 1.0F, 1.0F, player.getRandom().nextLong()));
		}
	}

	private static boolean holdsFluid(Player player, InteractionHand hand) {
		return heldFluid(player, hand) != null;
	}

	/** The fluid in the item of the hand, or null. */
	private static @Nullable FluidVariant heldFluid(Player player, InteractionHand hand) {
		Storage<FluidVariant> held = ContainerItemContext.forPlayerInteraction(player, hand).find(FluidStorage.ITEM);
		return held == null ? null : StorageUtil.findStoredResource(held);
	}

	/** Opens the screen. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof RefineryBlockEntity refinery) {
			player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> RefineryMenu.server(containerId, inventory, refinery),
					Component.translatable("container." + GoodOldTimes.MOD_ID + "." + BuildCraftFactoryMachines.REFINERY_ID)));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new RefineryBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return createTickerHelper(type, BuildCraftFactoryMachines.REFINERY_BLOCK_ENTITY,
				level.isClientSide() ? RefineryBlockEntity::clientTick : RefineryBlockEntity::serverTick);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}
}
