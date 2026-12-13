package com.goodoldtimes.ic2;

import java.util.Locale;
import java.util.Random;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.brew.BarrelRule;
import com.goodoldtimes.ic2.brew.Booze;
import com.goodoldtimes.ic2.construction.ScaffoldRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The booze barrel of IndustrialCraft 2 (the rules are {@link BarrelRule}). A right-click with a
 * water bucket, a water cell, wheat, hops or sugar cane fills it (a sneaking player gives one
 * item); hitting it hands the barrel back as an item with its contents and leaves the wooden
 * scaffold it was made from. Broken any other way, it drops a scaffold and an empty barrel.
 * An unworn treetap used on a side face goes in there ({@link #TREETAP}): ageing stops, an empty
 * mug draws from that face, and hitting the barrel then gives the treetap back and spills a litre.
 */
public class BarrelBlock extends BaseEntityBlock {
	/** The side face holding a treetap, if any. */
	public enum Tap implements StringRepresentable {
		NONE(null), NORTH(Direction.NORTH), SOUTH(Direction.SOUTH), WEST(Direction.WEST), EAST(Direction.EAST);

		private final @Nullable Direction face;

		Tap(@Nullable Direction face) {
			this.face = face;
		}

		/** The face, or {@code null} for {@link #NONE}. */
		public @Nullable Direction face() {
			return face;
		}

		/** The tap of a face; top and bottom have none. */
		public static Tap of(Direction face) {
			for (Tap tap : values()) {
				if (tap.face == face) {
					return tap;
				}
			}
			return NONE;
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Tap> TREETAP = EnumProperty.create("treetap", Tap.class);

	public BarrelBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(TREETAP, Tap.NONE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(TREETAP);
	}

	/**
	 * {@code UseBlockCallback} listener, registered by {@link Ic2Brewing#register()}: it runs before
	 * the game skips the block for a sneaking player, so a sneaking fill reaches the barrel. The
	 * client tries the fill on a copy of the contents it was sent and answers a refusal when nothing
	 * would go in; otherwise success, and the server decides.
	 */
	static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		if (player.isSpectator() || !level.getBlockState(pos).is(Ic2Brewing.BARREL)) {
			return InteractionResult.PASS;
		}
		ItemStack stack = player.getItemInHand(hand);
		if (stack.is(Ic2Resources.TREETAP)) {
			return putTreetap(player, level, pos, hand, hit.getDirection());
		}
		BarrelRule.Input input = inputOf(stack);
		if (input == null) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return clientGuess(level, pos, input, stack, player);
		}
		if (!(level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel)) {
			return InteractionResult.PASS;
		}
		int taken = barrel.rule().fill(input, stack.getCount(), player.isShiftKeyDown(), new Random(level.getRandom().nextLong()));
		if (taken <= 0) {
			return InteractionResult.PASS;
		}
		if (input == BarrelRule.Input.WATER_BUCKET) {
			player.setItemInHand(hand, new ItemStack(Items.BUCKET));
		} else {
			stack.shrink(taken);
		}
		barrel.changed();
		return InteractionResult.SUCCESS;
	}

	/** The client's answer to a fill: the fill tried on a copy of the contents it last received. */
	private static InteractionResult clientGuess(Level level, BlockPos pos, BarrelRule.Input input, ItemStack stack, Player player) {
		if (!(level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel)) {
			return InteractionResult.SUCCESS;
		}
		BarrelRule seen = barrel.rule();
		BarrelRule copy = BarrelRule.restore(seen.type(), seen.amount(), seen.age(), seen.detailed(), seen.treetapSide(), seen.wheat(),
				seen.hops(), seen.solidRatio(), seen.hopsRatio(), seen.timeRatio());
		return copy.fill(input, stack.getCount(), player.isShiftKeyDown(), new Random(0L)) > 0 ? InteractionResult.SUCCESS : InteractionResult.FAIL;
	}

	/** An unworn treetap goes into a side face; one is used up unless the player has infinite materials. */
	private static InteractionResult putTreetap(Player player, Level level, BlockPos pos, InteractionHand hand, Direction face) {
		ItemStack stack = player.getItemInHand(hand);
		if (stack.getDamageValue() != 0 || Tap.of(face) == Tap.NONE) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (!(level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel)) {
			return InteractionResult.PASS;
		}
		barrel.rule().setTreetapSide(face.get3DDataValue());
		barrel.changed();
		level.setBlock(pos, level.getBlockState(pos).setValue(TREETAP, Tap.of(face)), Block.UPDATE_ALL);
		if (!player.hasInfiniteMaterials()) {
			stack.shrink(1);
		}
		return InteractionResult.SUCCESS;
	}

	/** The barrel input an item is, or {@code null}. */
	static BarrelRule.@Nullable Input inputOf(ItemStack stack) {
		if (stack.is(Items.WATER_BUCKET)) {
			return BarrelRule.Input.WATER_BUCKET;
		}
		if (stack.is(Ic2Materials.WATER_CELL)) {
			return BarrelRule.Input.WATER_CELL;
		}
		if (stack.is(Items.WHEAT)) {
			return BarrelRule.Input.WHEAT;
		}
		if (stack.is(Ic2Crops.HOPS)) {
			return BarrelRule.Input.HOPS;
		}
		if (stack.is(Items.SUGAR_CANE)) {
			return BarrelRule.Input.SUGAR_CANE;
		}
		return null;
	}

	/**
	 * Hitting a tapped barrel drops the treetap, takes it out and spills one litre; hitting any
	 * other barrel drops it as an item holding its drink and turns the block back into a wooden scaffold.
	 */
	@Override
	protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
		if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel)) {
			return;
		}
		if (barrel.rule().hasTreetap()) {
			popResource(level, pos, new ItemStack(Ic2Resources.TREETAP));
			barrel.rule().setTreetapSide(0);
			barrel.rule().drain(1);
			barrel.changed();
			level.setBlock(pos, state.setValue(TREETAP, Tap.NONE), Block.UPDATE_ALL);
			return;
		}
		popResource(level, pos, BarrelItem.of(Booze.of(barrel.rule())));
		level.setBlock(pos, Ic2Construction.SCAFFOLD.defaultBlockState(), Block.UPDATE_ALL);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new BarrelBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, Ic2Brewing.BARREL_ENTITY, BarrelBlockEntity::serverTick);
	}

	/**
	 * The barrel item: put on a wooden scaffold that is not reinforced, it turns the scaffold into a
	 * barrel holding its drink. Named "Empty Booze Barrel" or "&lt;litres&gt;L Booze Barrel".
	 */
	public static class BarrelItem extends Item {
		/** Name of a barrel item with litres in it; the argument is the litres. */
		public static final String FILLED_NAME = "item." + GoodOldTimes.MOD_ID + ".booze_barrel.filled";

		public BarrelItem(Item.Properties properties) {
			super(properties);
		}

		/** A barrel item holding {@code booze}. */
		public static ItemStack of(Booze booze) {
			ItemStack stack = new ItemStack(Ic2Brewing.BARREL_ITEM);
			stack.set(Ic2Brewing.BOOZE, booze);
			return stack;
		}

		@Override
		public InteractionResult useOn(UseOnContext context) {
			Level level = context.getLevel();
			BlockPos pos = context.getClickedPos();
			BlockState state = level.getBlockState(pos);
			if (!state.is(Ic2Construction.SCAFFOLD) || state.getValue(ScaffoldBlock.STRENGTH) >= ScaffoldRule.Kind.WOOD.reinforced()) {
				return InteractionResult.PASS;
			}
			if (!level.isClientSide()) {
				ItemStack stack = context.getItemInHand();
				level.setBlock(pos, Ic2Brewing.BARREL.defaultBlockState(), Block.UPDATE_ALL);
				if (level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel) {
					barrel.setRule(BarrelRule.placed(stack.getOrDefault(Ic2Brewing.BOOZE, Booze.EMPTY)));
				}
				Player player = context.getPlayer();
				if (player == null || !player.hasInfiniteMaterials()) {
					stack.shrink(1);
				}
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		public Component getName(ItemStack stack) {
			int amount = stack.getOrDefault(Ic2Brewing.BOOZE, Booze.EMPTY).amount();
			return amount > 0 ? Component.translatable(FILLED_NAME, amount) : super.getName(stack);
		}
	}
}
