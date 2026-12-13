package com.goodoldtimes.ic2;

import java.util.function.Consumer;

import com.goodoldtimes.GoodOldTimes;
import com.mojang.serialization.Codec;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * IndustrialCraft 2's painter of one colour: 32 uses. Used on a foam wall, a cable or wool of
 * another colour, it gives its colour for one use; the last use leaves a blank painter, unless the
 * refill mode is on and the inventory holds a dye of its colour, which it eats to start again.
 * Right-click with the IC2 mode key held toggles the refill mode. Spec:
 * {@code docs/modpack/industrialcraft-2-espuma.md} § Pintor.
 */
public class PainterItem extends Item {
	/** Uses of a painter, its damage points. */
	public static final int USES = 32;
	/** The refill mode, absent = off. Saved with the stack and sent to the client. */
	public static final DataComponentType<Boolean> REFILL = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("painter_refill"),
			DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	private static final String REFILL_ON = "message." + GoodOldTimes.MOD_ID + ".painter_refill_on";
	private static final String REFILL_OFF = "message." + GoodOldTimes.MOD_ID + ".painter_refill_off";

	private final DyeColor colour;

	public PainterItem(DyeColor colour, Item.Properties properties) {
		super(properties);
		this.colour = colour;
	}

	public DyeColor colour() {
		return colour;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();
		if (player == null || !paint(level, pos)) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			spend(context.getItemInHand(), player, context.getHand());
			Ic2Sounds.play(level, player, Ic2Sounds.PAINTER);
		}
		return InteractionResult.SUCCESS;
	}

	/** Gives the block at {@code pos} this painter's colour; false when the block takes no paint or already has it. */
	private boolean paint(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof CableBlock cable) {
			return cable.paint(level, pos, colour);
		}
		if (state.getBlock() instanceof FoamWallBlock) {
			if (state.getValue(FoamWallBlock.COLOR) == colour) {
				return false;
			}
			if (!level.isClientSide()) {
				level.setBlock(pos, state.setValue(FoamWallBlock.COLOR, colour), Block.UPDATE_ALL);
			}
			return true;
		}
		Block wool = Blocks.WOOL.pick(colour);
		if (Blocks.WOOL.asList().contains(state.getBlock()) && !state.is(wool)) {
			if (!level.isClientSide()) {
				level.setBlock(pos, wool.defaultBlockState(), Block.UPDATE_ALL);
			}
			return true;
		}
		return false;
	}

	/**
	 * One use of {@code stack}, held in {@code hand}: one damage point, or at the last use the refill
	 * from a dye or the blank painter. A player with infinite materials spends nothing.
	 */
	private void spend(ItemStack stack, Player player, InteractionHand hand) {
		if (player.hasInfiniteMaterials()) {
			return;
		}
		if (stack.getDamageValue() < USES - 1) {
			stack.setDamageValue(stack.getDamageValue() + 1);
			return;
		}
		int dye = stack.getOrDefault(REFILL, false) ? dyeSlot(player.getInventory()) : -1;
		if (dye < 0) {
			player.setItemInHand(hand, new ItemStack(Ic2Foam.PAINTER));
		} else {
			player.getInventory().getItem(dye).shrink(1);
			stack.setDamageValue(0);
		}
	}

	/** The first slot of the main inventory holding a dye of this painter's colour; -1 for none. */
	private int dyeSlot(Inventory inventory) {
		Item dye = Items.DYE.pick(colour);
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			if (inventory.getItem(slot).is(dye)) {
				return slot;
			}
		}
		return -1;
	}

	/** With the IC2 mode key held: the refill mode turns over and the player is told. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide() || !Ic2Keys.isDown(player, Ic2Keys.Key.MODE_SWITCH)) {
			return InteractionResult.PASS;
		}
		ItemStack stack = player.getItemInHand(hand);
		boolean refill = !stack.getOrDefault(REFILL, false);
		stack.set(REFILL, refill);
		player.sendSystemMessage(Component.translatable(refill ? REFILL_ON : REFILL_OFF));
		return InteractionResult.SUCCESS;
	}

	/** The name of the painter's dye. */
	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder,
			TooltipFlag flag) {
		builder.accept(Component.translatable(Items.DYE.pick(colour).getDescriptionId()).withStyle(ChatFormatting.GRAY));
	}
}
