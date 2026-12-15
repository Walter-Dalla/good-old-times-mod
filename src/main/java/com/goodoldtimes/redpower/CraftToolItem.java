package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.world.PaintRule;

import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

/**
 * A tool that stays in the crafting grid with one use less, and is gone after its last.
 *
 * <p>The wear is saved as the game's damage, but the item has no maximum damage component: with one,
 * the game would join two of them in the grid, the grindstone or the anvil, and the grid would also
 * leave both behind, giving a third for free. The bar of the item is therefore drawn from here.
 */
public class CraftToolItem extends Item {
	private static final float BAR_WIDTH = 13.0F;

	private final int uses;

	public CraftToolItem(Item.Properties properties, int uses) {
		super(properties.stacksTo(1));
		this.uses = uses;
	}

	/** How many uses {@code tool} has spent. */
	public static int damage(ItemStack tool) {
		return tool.getOrDefault(DataComponents.DAMAGE, 0);
	}

	/** What {@code tool} becomes after one more use: itself, more worn, or {@link #spent} after its last. */
	public final ItemStack afterUse(ItemStack tool) {
		int damage = PaintRule.afterUse(damage(tool), uses);
		if (damage == PaintRule.EMPTY) {
			return spent();
		}
		ItemStack worn = tool.copyWithCount(1);
		worn.set(DataComponents.DAMAGE, damage);
		return worn;
	}

	/** What the last use leaves; nothing, unless the tool is the container of something. */
	protected ItemStack spent() {
		return ItemStack.EMPTY;
	}

	@Override
	public ItemStackTemplate getCraftingRemainder(ItemStack tool) {
		ItemStack left = afterUse(tool);
		return left.isEmpty() ? null : ItemStackTemplate.fromNonEmptyStack(left);
	}

	@Override
	public boolean isBarVisible(ItemStack tool) {
		return damage(tool) > 0;
	}

	@Override
	public int getBarWidth(ItemStack tool) {
		return Math.round(BAR_WIDTH * left(tool));
	}

	@Override
	public int getBarColor(ItemStack tool) {
		return Mth.hsvToRgb(left(tool) / 3.0F, 1.0F, 1.0F);
	}

	/** The share of uses left, 0 to 1. */
	private float left(ItemStack tool) {
		return Math.clamp(1.0F - (float) damage(tool) / uses, 0.0F, 1.0F);
	}
}
