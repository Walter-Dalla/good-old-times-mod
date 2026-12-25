package com.goodoldtimes.ee2.tool;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Pedestal;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.area.Shape.Face;
import com.goodoldtimes.ee2.charge.ChargeRule;
import com.goodoldtimes.ee2.power.Ee2HotbarItem;

import net.fabricmc.fabric.api.item.v1.EnchantingContext;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A tool of dark or red matter ({@code docs/modpack/equivalent-exchange-2-ferramentas.md}): it is charged with the charge
 * key, digs faster with it, never wears out and takes no enchantment. In the original a click on a block was often also a
 * use in the air, so a kind that acts in both ways calls {@link #air} itself at the end of its {@link #click}.
 */
public abstract class MatterToolItem extends Item implements Ee2HotbarItem {
	/** The digging speed on blocks of matter, which nothing else breaks in a useful time. */
	protected static final float MATTER_SPEED = 1_200_000.0F;
	/** What a key, a use or a tick writes on the tool. */
	private static final List<DataComponentType<?>> WORK = List.of(Ee2Components.CHARGE, Ee2Components.CHARGE_GOAL, Ee2Components.CHARGE_TICKS,
			Ee2Components.FUEL);

	protected final ToolSpec spec;

	protected MatterToolItem(Item.Properties properties, ToolSpec spec) {
		super(properties.stacksTo(1).attributes(ItemAttributeModifiers.builder()
				.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, spec.damage() - 1.0, AttributeModifier.Operation.ADD_VALUE),
						EquipmentSlotGroup.MAINHAND)
				.add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, spec.attackSpeed(), AttributeModifier.Operation.ADD_VALUE),
						EquipmentSlotGroup.MAINHAND)
				.build()));
		this.spec = spec;
	}

	@Override
	public final int maxCharge() {
		return spec.maxCharge();
	}

	/** The charge level of {@code stack}, never over the highest of its tool; 0 for any other item. */
	static int charge(ItemStack stack) {
		return stack.getItem() instanceof MatterToolItem tool ? Math.min(ChargeRule.level(stack), tool.maxCharge()) : 0;
	}

	@Override
	public abstract float getDestroySpeed(ItemStack stack, BlockState state);

	/** Whether {@code state} is a block of matter that this tool, a pickaxe, digs at {@link #MATTER_SPEED}. */
	protected final boolean breaksMatter(BlockState state) {
		return state.is(Ee2Materials.DARK_MATTER_BLOCK) || state.is(Ee2Pedestal.DARK_MATTER_PEDESTAL) || spec.red() && state.is(Ee2Materials.RED_MATTER_BLOCK);
	}

	/** Runs on both sides: whether a use on a block is the tool's; if not, the game goes on to the use in the air. */
	protected boolean answersClick(ItemStack stack, UseOnContext context) {
		return charge(stack) > 0;
	}

	/** A use on a block. */
	protected void click(ToolUse use, BlockPos pos, Face face) {
	}

	/** What a use on a block that was the tool's comes to: done, or {@code PASS} for the game to go on to the use in the air. */
	protected InteractionResult afterClick() {
		// The server swings the arm when the tool works.
		return InteractionResult.CONSUME;
	}

	/** Runs on both sides: whether the tool does anything in the air. */
	protected boolean answersAir(ItemStack stack) {
		return false;
	}

	/** A use in the air. */
	protected void air(ToolUse use) {
	}

	/** The player broke a block with the tool; what it gives has not fallen yet. */
	protected void mined(ToolUse use, BlockPos pos, BlockState state) {
	}

	@Override
	public final InteractionResult useOn(UseOnContext context) {
		ItemStack stack = context.getItemInHand();
		if (!answersClick(stack, context)) {
			return InteractionResult.PASS;
		}
		if (context.getLevel() instanceof ServerLevel level && context.getPlayer() instanceof ServerPlayer player) {
			click(new ToolUse(level, player, stack, context.getHand()), context.getClickedPos(), Face.values()[context.getClickedFace().get3DDataValue()]);
		}
		return afterClick();
	}

	@Override
	public final InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!answersAir(stack)) {
			return super.use(level, player, hand);
		}
		if (level instanceof ServerLevel server && player instanceof ServerPlayer user) {
			air(new ToolUse(server, user, stack, hand));
		}
		return InteractionResult.CONSUME;
	}

	@Override
	public final boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
		if (level instanceof ServerLevel server && miner instanceof ServerPlayer player) {
			mined(new ToolUse(server, player, stack, InteractionHand.MAIN_HAND), pos, state);
		}
		return true;
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (owner instanceof ServerPlayer player) {
			Ee2Power.play(level, player, ChargeRule.tickStack(stack, maxCharge()));
		}
	}

	/** Its tags would let an anvil enchant it. */
	@Override
	public boolean canBeEnchantedWith(ItemStack stack, Holder<Enchantment> enchantment, EnchantingContext context) {
		return false;
	}

	/** Digging goes on while the tool charges or spends its fuel. */
	@Override
	public boolean allowContinuingBlockBreaking(Player player, ItemStack before, ItemStack after) {
		return ItemStack.matches(withoutItsWork(before), withoutItsWork(after));
	}

	private static ItemStack withoutItsWork(ItemStack stack) {
		ItemStack bare = stack.copy();
		WORK.forEach(bare::remove);
		return bare;
	}

	/** The bar shows the charge, empty on a tool without any. */
	@Override
	public boolean isBarVisible(ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(fill(stack) * Item.MAX_BAR_WIDTH);
	}

	/** The durability bar's colours: green full, red empty. */
	@Override
	public int getBarColor(ItemStack stack) {
		return Mth.hsvToRgb(fill(stack) / 3.0F, 1.0F, 1.0F);
	}

	private float fill(ItemStack stack) {
		return Math.min(ChargeRule.fill(ChargeRule.state(stack), maxCharge()), 1.0F);
	}
}
