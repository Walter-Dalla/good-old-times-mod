package com.goodoldtimes.ic2;

import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

import com.goodoldtimes.ic2.construction.FoamRule;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * IndustrialCraft 2's construction foam sprayer: its damage is the foam spent, 100 a spray out of
 * 1602; it sprays foam beside the clicked face by {@link FoamRule}, or turns a group of wooden
 * scaffolds into foam. Spec: {@code docs/modpack/industrialcraft-2-espuma.md}.
 */
public class SprayerItem extends Item {
	/** Damage points of a sprayer; an empty one sits at {@link #EMPTY}. */
	public static final int MAX_DAMAGE = 1602;
	/** Damage of an empty sprayer, as a new one is born. */
	public static final int EMPTY = 1601;
	/** Damage one spray costs. */
	public static final int SPRAY_COST = 100;
	/** Above this damage the sprayer has no foam for a spray of its own. */
	public static final int LAST_SPRAY = 1501;

	public SprayerItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null) {
			return InteractionResult.PASS;
		}
		ItemStack stack = context.getItemInHand();
		if (!(context.getLevel() instanceof ServerLevel level)) {
			return clientGuess(context, player, stack);
		}
		boolean packPaid = payFromPack(player);
		if (!packPaid && stack.getDamageValue() > LAST_SPRAY) {
			return InteractionResult.FAIL;
		}
		boolean[] directions = FoamRule.directions(player.getYRot(), player.getXRot());
		BlockPos clicked = context.getClickedPos();
		boolean sprayed = level.getBlockState(clicked).is(Ic2Construction.SCAFFOLD)
				? spray(level, clicked, directions, true)
				: spray(level, clicked.relative(context.getClickedFace()), directions, false);
		if (!sprayed) {
			return InteractionResult.FAIL;
		}
		if (!packPaid) {
			stack.setDamageValue(stack.getDamageValue() + SPRAY_COST);
		}
		return InteractionResult.SUCCESS_SERVER;
	}

	/**
	 * The client's answer, from what it sees without changing anything: a refusal when neither the
	 * sprayer nor a worn pack has foam, or when the spray's start takes no foam; otherwise success.
	 * The spread itself is drawn on the server, so the client does not foresee it.
	 */
	private static InteractionResult clientGuess(UseOnContext context, Player player, ItemStack stack) {
		ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
		boolean packCanPay = chest.getItem() instanceof CfPackItem && chest.getDamageValue() < chest.getMaxDamage() - 1;
		if (!packCanPay && stack.getDamageValue() > LAST_SPRAY) {
			return InteractionResult.FAIL;
		}
		BlockPos clicked = context.getClickedPos();
		boolean starts = context.getLevel().getBlockState(clicked).is(Ic2Construction.SCAFFOLD)
				|| takesFoam(context.getLevel().getBlockState(clicked.relative(context.getClickedFace())));
		return starts ? InteractionResult.SUCCESS : InteractionResult.FAIL;
	}

	/**
	 * Whether a plain spray takes the place where {@code state} is: where foam may be put, or a cable
	 * without hard foam (1.2.5's cable block of a metadata other than 13).
	 */
	private static boolean takesFoam(BlockState state) {
		return FoamBlock.canReplace(state) || state.getBlock() instanceof CableBlock && state.getValue(CableBlock.FOAM) != CableBlock.Foam.HARD;
	}

	/** Whether a CF pack worn on the chest gives this spray its foam (taking one pellet from it). */
	private static boolean payFromPack(Player player) {
		ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
		return chest.getItem() instanceof CfPackItem pack && pack.takePellet(chest);
	}

	/**
	 * One spray from {@code start}: on scaffold every taken wooden scaffold drops itself and turns
	 * into foam; otherwise foam goes where foam may be put, and a taken cable gets soft foam (one
	 * that has it already stays as it is). False when the start takes nothing.
	 */
	private static boolean spray(ServerLevel level, BlockPos start, boolean[] directions, boolean onScaffold) {
		Predicate<int[]> fits = onScaffold
				? p -> level.getBlockState(new BlockPos(p[0], p[1], p[2])).is(Ic2Construction.SCAFFOLD)
				: p -> takesFoam(level.getBlockState(new BlockPos(p[0], p[1], p[2])));
		List<int[]> taken = FoamRule.spread(start.getX(), start.getY(), start.getZ(), directions, onScaffold, fits,
				new Random(level.getRandom().nextLong()));
		if (taken.isEmpty()) {
			return false;
		}
		BlockState foam = Ic2Foam.CONSTRUCTION_FOAM.defaultBlockState();
		for (int[] p : taken) {
			BlockPos pos = new BlockPos(p[0], p[1], p[2]);
			BlockState state = level.getBlockState(pos);
			if (state.getBlock() instanceof CableBlock) {
				CableBlock.foam(level, pos);
				continue;
			}
			if (state.is(Ic2Construction.SCAFFOLD)) {
				Block.dropResources(state, level, pos);
			}
			level.setBlock(pos, foam, Block.UPDATE_ALL);
		}
		return true;
	}
}
