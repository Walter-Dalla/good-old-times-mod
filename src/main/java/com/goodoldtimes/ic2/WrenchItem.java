package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.item.ElectricSpec;
import com.goodoldtimes.ic2.item.WrenchRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * The IndustrialCraft 2 wrench ({@code docs/modpack/industrialcraft-2-ferramentas.md} § Chave
 * inglesa). Used on a {@link Wrenchable} block, before the block's own use, it does what
 * {@link WrenchRule#click} says: turns the block, takes it out (whole or as its normal drops, its
 * contents spilling, its energy lost) or nothing. The plain wrench pays in durability and always
 * pays, breaking when a use takes it past its last point.
 */
public class WrenchItem extends Item implements Wrenchable.UsedFirst {
	public WrenchItem(Item.Properties properties) {
		super(properties);
	}

	/** Which wrench this is, for {@link WrenchRule}. */
	protected WrenchRule.Wrench kind() {
		return WrenchRule.Wrench.PLAIN;
	}

	/** The charge {@link WrenchRule} reads; the plain wrench has none. */
	protected int charge(ItemStack stack) {
		return 0;
	}

	/** Whether the lossless mode is on; never for the plain wrench. */
	protected boolean lossless(ItemStack stack) {
		return false;
	}

	/** Whether the wrench leaves blocks alone for this click; never for the plain wrench. */
	protected boolean holdsBack(Player player) {
		return false;
	}

	/** Pays {@code cost} from the wrench: durability points for the plain one. */
	protected void pay(ItemStack stack, int cost, Player player, InteractionHand hand) {
		stack.hurtAndBreak(cost, player, hand);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null) {
			return InteractionResult.PASS;
		}
		return wrench(context.getItemInHand(), context.getLevel(), context.getClickedPos(), player, context.getHand(), context.getClickedFace());
	}

	@Override
	public InteractionResult useFirst(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand, Direction face) {
		return wrench(stack, level, pos, player, hand, face);
	}

	/** The wrench used by {@code player} on face {@code face} of the block at {@code pos}. */
	public InteractionResult wrench(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand, Direction face) {
		BlockState state = level.getBlockState(pos);
		WrenchRule.Target target = Wrenchable.targetOf(state);
		if (target == null || holdsBack(player)) {
			return InteractionResult.PASS;
		}
		if (level.getBlockEntity(pos) instanceof TerraformerBlockEntity terraformer && !terraformer.blueprint().isEmpty()) {
			return takeBlueprint(terraformer, stack, level, player, hand);
		}
		if (!(level instanceof ServerLevel serverLevel)) {
			return clientAnswer(state);
		}
		EnumProperty<Direction> facing = ((Wrenchable) state.getBlock()).wrenchFacing();
		Direction current = facing != null ? state.getValue(facing) : face;
		WrenchRule.Click click = WrenchRule.click(kind(), charge(stack), lossless(stack), target, Ic2Energy.euSide(face),
				Ic2Energy.euSide(current), player.isSecondaryUseActive(), Ic2Keys.isDown(player, Ic2Keys.Key.ALT), level.getRandom().nextFloat());
		switch (click.kind()) {
			case TURN -> {
				Direction to = Ic2Energy.direction(click.face());
				if (facing == null || !facing.getPossibleValues().contains(to)) {
					return InteractionResult.PASS;
				}
				level.setBlock(pos, state.setValue(facing, to), Block.UPDATE_ALL);
				pay(stack, click.cost(), player, hand);
				Ic2Sounds.play(level, player, Ic2Sounds.WRENCH);
			}
			case REMOVE -> {
				if (!((Wrenchable) state.getBlock()).wrenchCanRemove(level, pos, player)) {
					return InteractionResult.PASS;
				}
				remove(serverLevel, pos, state, click.wholeBlock(), player);
				pay(stack, click.cost(), player, hand);
				Ic2Sounds.play(level, player, Ic2Sounds.WRENCH);
			}
			case NOT_ENOUGH_ENERGY ->
				player.sendSystemMessage(Component.translatable("message." + GoodOldTimes.MOD_ID + ".wrench_not_enough_energy"));
			case NONE -> {
				return InteractionResult.PASS;
			}
		}
		if (clientAnswer(state) == InteractionResult.CONSUME) {
			// The client did not swing the arm, not knowing whether the wrench would act: it did.
			player.swingAndResetAttackStrength(hand, stack.getInteractAnimation(), true);
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * What the client answers for a wrench on {@code state}, before the server acts. A personal block
	 * comes out only for its owner, whom the client does not know, and asking there would make the
	 * player its owner: the click is taken without swinging the arm, and the server decides.
	 */
	public static InteractionResult clientAnswer(BlockState state) {
		return state.getBlock() instanceof PersonalBlock ? InteractionResult.CONSUME : InteractionResult.SUCCESS;
	}

	/**
	 * A terraformer holding a blueprint: the wrench throws the blueprint out instead of acting on
	 * the block, for one use (the price of a turn); a wrench that cannot pay it does nothing.
	 */
	private InteractionResult takeBlueprint(TerraformerBlockEntity terraformer, ItemStack stack, Level level, Player player,
			InteractionHand hand) {
		if (!WrenchRule.canPay(kind(), WrenchRule.Act.TURN, charge(stack))) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		terraformer.ejectBlueprint();
		pay(stack, WrenchRule.cost(kind(), WrenchRule.Act.TURN), player, hand);
		Ic2Sounds.play(level, player, Ic2Sounds.WRENCH);
		return InteractionResult.SUCCESS;
	}

	/**
	 * The electric wrench: pays {@link WrenchRule#EU_PER_USE} EU per use from its charge, only with
	 * the whole cost there. Right-click with the mode switch key held toggles the lossless mode
	 * ({@link Ic2Tools#LOSSLESS}), and with that key held it leaves blocks alone.
	 */
	public static class Electric extends WrenchItem implements ElectricItem {
		private static final ElectricSpec SPEC = new ElectricSpec(WrenchRule.ELECTRIC_CAPACITY, WrenchRule.ELECTRIC_LIMIT,
				WrenchRule.ELECTRIC_TIER, false);

		public Electric(Item.Properties properties) {
			super(properties);
		}

		@Override
		public ElectricSpec spec() {
			return SPEC;
		}

		@Override
		protected WrenchRule.Wrench kind() {
			return WrenchRule.Wrench.ELECTRIC;
		}

		@Override
		protected int charge(ItemStack stack) {
			return Ic2Electric.charge(stack);
		}

		@Override
		protected boolean lossless(ItemStack stack) {
			return isLossless(stack);
		}

		public static boolean isLossless(ItemStack stack) {
			return stack.getOrDefault(Ic2Tools.LOSSLESS, false);
		}

		@Override
		protected boolean holdsBack(Player player) {
			return Ic2Keys.isDown(player, Ic2Keys.Key.MODE_SWITCH);
		}

		@Override
		protected void pay(ItemStack stack, int cost, Player player, InteractionHand hand) {
			Ic2Electric.use(stack, cost, player);
		}

		/** With the mode switch key held: lossless mode on or off, and the line that says which. */
		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (level.isClientSide() || !Ic2Keys.isDown(player, Ic2Keys.Key.MODE_SWITCH)) {
				return InteractionResult.PASS;
			}
			ItemStack stack = player.getItemInHand(hand);
			boolean on = !isLossless(stack);
			if (on) {
				stack.set(Ic2Tools.LOSSLESS, true);
			} else {
				stack.remove(Ic2Tools.LOSSLESS);
			}
			String key = on ? "lossless_enabled" : "lossless_disabled";
			player.sendSystemMessage(Component.translatable("message." + GoodOldTimes.MOD_ID + "." + key));
			return InteractionResult.SUCCESS;
		}

		@Override
		public boolean isBarVisible(ItemStack stack) {
			return Ic2Electric.barVisible(stack);
		}

		@Override
		public int getBarWidth(ItemStack stack) {
			return Ic2Electric.barWidth(stack);
		}

		@Override
		public int getBarColor(ItemStack stack) {
			return Ic2Electric.barColor(stack);
		}
	}

	/**
	 * Takes the block out: its normal drops, the first of them replaced by the block itself when
	 * {@code whole}; the contents spill as when it is broken, and the energy it held is lost.
	 */
	private static void remove(ServerLevel level, BlockPos pos, BlockState state, boolean whole, @Nullable Player player) {
		BlockEntity blockEntity = level.getBlockEntity(pos);
		List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, pos, blockEntity, player, ItemStack.EMPTY));
		if (whole) {
			ItemStack self = new ItemStack(state.getBlock());
			if (drops.isEmpty()) {
				drops.add(self);
			} else {
				drops.set(0, self);
			}
		}
		level.removeBlock(pos, false);
		for (ItemStack drop : drops) {
			Block.popResource(level, pos, drop);
		}
	}
}
