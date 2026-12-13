package com.goodoldtimes.ic2;

import java.util.Locale;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.item.WrenchRule;
import com.goodoldtimes.ic2.machine.VoltageTier;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Every IndustrialCraft 2 machine block: one class, the machine given by the block entity it
 * makes. Its {@link #FACING} is the side turned to the player at placement, always horizontal; it
 * is {@link #ACTIVE} while the machine works. Right click without sneaking opens the machine's
 * screen. What it drops is the loot table's (the machine itself or a casing); the content spills
 * as any container's.
 */
public class MachineBlock extends BaseEntityBlock implements Wrenchable {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	/** A block entity of a machine that runs a server tick. */
	public interface Ticking {
		void serverTick(ServerLevel level);
	}

	/** How far out of the front face the flames of a burning furnace appear, in blocks from the centre. */
	private static final double FLAME_OUT = 0.52;

	private final BiFunction<BlockPos, BlockState, ? extends BlockEntity> factory;
	private final boolean flames;

	/**
	 * @param factory makes the machine's block entity; one that implements {@link Ticking} is
	 *                ticked on the server
	 */
	public MachineBlock(BiFunction<BlockPos, BlockState, ? extends BlockEntity> factory, Properties properties) {
		this(factory, properties, false);
	}

	/**
	 * @param flames whether smoke and flames come out of the front while the machine is active (the
	 *               iron furnace)
	 */
	public MachineBlock(BiFunction<BlockPos, BlockState, ? extends BlockEntity> factory, Properties properties, boolean flames) {
		super(properties);
		this.factory = factory;
		this.flames = flames;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ACTIVE, false));
	}

	/**
	 * Client side: while a furnace burns, one puff of smoke and one flame at a random spot of the
	 * lower part of its front, just outside the face, as in 1.2.5.
	 */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!flames || !state.getValue(ACTIVE)) {
			return;
		}
		Direction front = state.getValue(FACING);
		double along = random.nextDouble() * 0.6 - 0.3;
		double x = pos.getX() + 0.5 + front.getStepX() * FLAME_OUT + front.getStepZ() * along;
		double y = pos.getY() + random.nextDouble() * 6.0 / 16.0;
		double z = pos.getZ() + 0.5 + front.getStepZ() * FLAME_OUT + front.getStepX() * along;
		level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.0, 0.0);
		level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.0, 0.0);
	}

	/** The front faces the player: placed while looking north, it faces south. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	/** The target named as the block's id ({@code macerator} is {@link WrenchRule.Target#MACERATOR}); {@code null} for a machine the rule does not list. */
	@Override
	public WrenchRule.@Nullable Target wrenchTarget() {
		String path = BuiltInRegistries.BLOCK.getKey(this).getPath().toUpperCase(Locale.ROOT);
		for (WrenchRule.Target target : WrenchRule.Target.values()) {
			if (target.name().equals(path)) {
				return target;
			}
		}
		return null;
	}

	@Override
	public EnumProperty<Direction> wrenchFacing() {
		return FACING;
	}

	/** A wrench acts before the machine's screen. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hitResult) {
		return Wrenchable.useItemOn(stack, level, pos, player, hand, hitResult);
	}

	/** Right click without sneaking opens the machine's screen. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel) {
			MenuProvider provider = getMenuProvider(state, level, pos);
			if (provider != null) {
				player.openMenu(provider);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return factory.apply(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (level.isClientSide()) {
			return null;
		}
		return (tickLevel, pos, tickState, blockEntity) -> {
			if (blockEntity instanceof Ticking ticking && tickLevel instanceof ServerLevel serverLevel) {
				ticking.serverTick(serverLevel);
			}
		};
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
		builder.add(FACING, ACTIVE);
	}

	/**
	 * The mass fabricator's block: three looks, idle ({@link #ACTIVE} false), running ({@link #ACTIVE})
	 * and running with amplifier from scrap ({@link #ACTIVE} and {@link #SCRAP}). {@link #SCRAP} is
	 * false whenever the machine is idle.
	 */
	public static class Fabricator extends MachineBlock {
		public static final BooleanProperty SCRAP = BooleanProperty.create("scrap");

		public Fabricator(BiFunction<BlockPos, BlockState, ? extends BlockEntity> factory, Properties properties) {
			super(factory, properties);
			registerDefaultState(defaultBlockState().setValue(SCRAP, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(SCRAP);
		}
	}

	/**
	 * The item of an electric machine: its tooltip names the largest packet the machine takes
	 * without upgrades and the voltage level of that packet,
	 * {@code tooltip.good-old-times.max_input} with {@code tooltip.good-old-times.voltage.<level>}.
	 */
	public static class MachineItem extends BlockItem {
		private final int maxInput;

		public MachineItem(Block block, int maxInput, Item.Properties properties) {
			super(block, properties);
			this.maxInput = maxInput;
		}

		public int maxInput() {
			return maxInput;
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip,
				TooltipFlag flag) {
			Component level = Component.translatable("tooltip.good-old-times.voltage." + VoltageTier.of(maxInput).id());
			tooltip.accept(Component.translatable("tooltip.good-old-times.max_input", maxInput, level).withStyle(ChatFormatting.GRAY));
		}
	}

	/**
	 * Takes {@code count} items from {@code slot} of a machine. An item with a crafting remainder
	 * leaves one per item taken, as {@link #leave} says. In 1.2.5 the remainder replaced the whole
	 * slot, which was the same thing while such items never stacked.
	 */
	public static void consume(Level level, BlockPos pos, NonNullList<ItemStack> items, int slot, int count) {
		ItemStack stack = items.get(slot);
		ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
		stack.shrink(count);
		if (remainder == null) {
			return;
		}
		ItemStack rest = remainder.create();
		rest.setCount(rest.getCount() * count);
		leave(level, pos, items, slot, rest);
	}

	/**
	 * What an input leaves behind ({@code rest}): into {@code slot} when the slot is empty, at most
	 * one full stack; everything else dropped as item entities on top of the block, one stack each.
	 */
	static void leave(Level level, BlockPos pos, NonNullList<ItemStack> items, int slot, ItemStack rest) {
		if (items.get(slot).isEmpty()) {
			items.set(slot, rest.split(rest.getMaxStackSize()));
		}
		while (!rest.isEmpty()) {
			Block.popResourceFromFace(level, pos, Direction.UP, rest.split(rest.getMaxStackSize()));
		}
	}

	/** Sets {@link #ACTIVE} on the machine's block when it changed. */
	public static void setActive(Level level, BlockPos pos, boolean active) {
		BlockState state = level.getBlockState(pos);
		if (state.hasProperty(ACTIVE) && state.getValue(ACTIVE) != active) {
			level.setBlock(pos, state.setValue(ACTIVE, active), Block.UPDATE_ALL);
		}
	}
}
