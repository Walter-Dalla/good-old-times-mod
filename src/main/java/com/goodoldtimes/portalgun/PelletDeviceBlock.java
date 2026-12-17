package com.goodoldtimes.portalgun;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.PelletRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The pellet launcher, a full cube, and the pellet catcher, a slab on its support that is
 * {@link #ACTIVE} while it holds a pellet ({@code docs/modpack/portal-gun-energia.md}, section
 * "Esfera de energia"). Built by {@link #launcher} and {@link #catcher}.
 */
public class PelletDeviceBlock extends FaceDeviceBlock {
	/** Which of the two devices a block is. */
	public enum Kind { LAUNCHER, CATCHER }

	/** How far the catcher stands out of its support. */
	private static final double CATCHER_DEPTH = 0.25;
	private static final Map<Direction, VoxelShape> CATCHER_SHAPES = shapes(1.0, CATCHER_DEPTH);

	private final Kind kind;

	private PelletDeviceBlock(Kind kind, Properties properties) {
		super(properties);
		this.kind = kind;
	}

	static PelletDeviceBlock launcher(Properties properties) {
		return new PelletDeviceBlock(Kind.LAUNCHER, properties);
	}

	/** The block reads its properties before {@link #kind} is set, so the catcher adds its own by overriding. */
	static PelletDeviceBlock catcher(Properties properties) {
		return new PelletDeviceBlock(Kind.CATCHER, properties) {
			@Override
			protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
				super.createBlockStateDefinition(builder);
				builder.add(ACTIVE);
			}
		};
	}

	public Kind kind() {
		return kind;
	}

	/**
	 * {@code UseBlockCallback} listener: a sneaking click on a catcher that holds a pellet lets it go,
	 * whatever the player holds. The game does not offer the block the click of a player who sneaks
	 * with something in hand, hence the event.
	 */
	static InteractionResult sneakingClick(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		if (!PelletRule.CAN_BE_RELEASED || player.isSpectator() || !player.isSecondaryUseActive()
				|| !(level.getBlockEntity(pos) instanceof PelletDeviceBlockEntity device) || !isActive(device.getBlockState())) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			device.release(server);
		}
		return InteractionResult.SUCCESS;
	}

	/** The shape of the collision too. */
	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return kind == Kind.CATCHER ? CATCHER_SHAPES.get(state.getValue(FACING)) : Shapes.block();
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PelletDeviceBlockEntity(pos, state);
	}

	/** Only a launcher ticks. */
	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() || kind != Kind.LAUNCHER ? null
				: createTickerHelper(type, PortalGunEnergy.PELLET_DEVICE, PelletDeviceBlockEntity::launcherTick);
	}
}
