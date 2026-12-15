package com.goodoldtimes.enderstorage;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColorCollection;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The ender chest ({@code docs/modpack/enderstorage.md} § Baú): a full block that faces the player
 * who placed it and opens the inventory of its frequency in the game's three-row chest screen,
 * with no chest title. Drawn by a block entity renderer, so its block model is invisible.
 */
public class EnderChestBlock extends BaseEntityBlock {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

	public EnderChestBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof EnderChestBlockEntity chest) {
			EnderInventory inventory = EnderStorageState.get(server.getServer()).inventory(chest.frequency());
			player.openMenu(new SimpleMenuProvider((containerId, playerInventory, opener) -> ChestMenu.threeRows(containerId, playerInventory, inventory),
					Component.empty()));
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * A dye on one of the lid's buttons ({@code docs/modpack/enderstorage.md} § Botões de corante):
	 * the server traces the player's view itself, as the original; another colour recolours the
	 * button and uses one dye, the same colour does nothing at all. Off the buttons, or without a
	 * dye, the click opens the chest. The client answers the same from the synced frequency.
	 * An ender pouch, first of all, takes the chest's frequency and opens nothing.
	 */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hitResult) {
		if (stack.getItem() instanceof EnderPouchItem) {
			InteractionResult taken = EnderPouchItem.takeFrequency(stack, level, pos);
			return taken.consumesAction() ? taken : InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		int colour = dyeColour(stack);
		if (colour < 0 || hitResult.getDirection() != Direction.UP || !(level.getBlockEntity(pos) instanceof EnderChestBlockEntity chest)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(player.blockInteractionRange()));
		int button = EnderButtons.hit(local(eye, pos), local(end, pos), quarterTurns(state.getValue(FACING)), chest.lidAngle());
		if (button < 0) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (EnderFrequency.colour(chest.frequency(), button) == colour) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			chest.setFrequency(EnderFrequency.withColour(chest.frequency(), button, colour));
			stack.consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}

	/** The colour index ({@link DyeColor#getId()}) of a stack in one of the {@code c:dyes/<colour>} tags, or −1. */
	private static int dyeColour(ItemStack stack) {
		for (DyeColor dye : ColorCollection.VALUES.asList()) {
			if (stack.is(ConventionalItemTags.COLOR_DYES.pick(dye))) {
				return dye.getId();
			}
		}
		return -1;
	}

	/** Quarter turns of the chest for {@link EnderButtons}: SOUTH 0, WEST 1, NORTH 2, EAST 3. */
	private static int quarterTurns(Direction facing) {
		return facing.get2DDataValue();
	}

	private static double[] local(Vec3 point, BlockPos pos) {
		return new double[] {point.x - pos.getX(), point.y - pos.getY(), point.z - pos.getZ()};
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	/** Unbreakable while the lid is open even a little, as the original (bedrock's strength then). */
	@Override
	protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof EnderChestBlockEntity chest && chest.lidAngle() > 0.0F) {
			return 0.0F;
		}
		return super.getDestroyProgress(state, player, level, pos);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new EnderChestBlockEntity(pos, state);
	}

	/** The lid moves on both sides. */
	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return createTickerHelper(type, EnderStorage.ENDER_CHEST_BLOCK_ENTITY, EnderChestBlockEntity::tick);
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
