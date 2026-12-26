package com.goodoldtimes.redpower;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.redpower.world.PaintRule;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Registration of the RedPower 2 paint area; the creative tab lists the items in this order. */
public final class RedPowerPaint {
	/** Draws copper and iron into fine wire. */
	public static final CraftToolItem DIAMOND_DRAWPLATE = CoreItems.register("diamond_drawplate",
			properties -> new CraftToolItem(properties, PaintRule.DRAWPLATE_USES), new Item.Properties());
	/** Cards wool into string. */
	public static final CraftToolItem WOOL_CARD = CoreItems.register("wool_card",
			properties -> new CraftToolItem(properties, PaintRule.WOOL_CARD_USES), new Item.Properties());
	/** The empty can. */
	public static final Item PAINT_CAN = CoreItems.register("paint_can", Item::new, new Item.Properties());
	/** The dry brush. */
	public static final Item PAINT_BRUSH = CoreItems.register("paint_brush", Item::new, new Item.Properties());

	private static final Map<DyeColor, Item> PAINT_CANS = new EnumMap<>(DyeColor.class);
	private static final Map<DyeColor, Item> PAINT_BRUSHES = new EnumMap<>(DyeColor.class);

	static {
		for (DyeColor colour : DyeColor.values()) {
			PAINT_CANS.put(colour, CoreItems.register(colour.getName() + "_paint_can",
					properties -> new PaintCanItem(properties, colour), new Item.Properties()));
			PAINT_BRUSHES.put(colour, CoreItems.register(colour.getName() + "_paint_brush",
					properties -> new PaintBrushItem(properties, colour), new Item.Properties()));
		}
	}

	private RedPowerPaint() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_CORE, DIAMOND_DRAWPLATE);
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WORLD, WOOL_CARD, PAINT_CAN);
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WORLD, PAINT_CANS.values().toArray(new Item[0]));
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WORLD, PAINT_BRUSH);
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WORLD, PAINT_BRUSHES.values().toArray(new Item[0]));
	}

	/** The 16 cans with paint, one per dye colour, in the order of {@link DyeColor}. */
	public static Map<DyeColor, Item> paintCans() {
		return Collections.unmodifiableMap(PAINT_CANS);
	}

	/** The 16 brushes with paint, one per dye colour, in the order of {@link DyeColor}. */
	public static Map<DyeColor, Item> paintBrushes() {
		return Collections.unmodifiableMap(PAINT_BRUSHES);
	}

	/**
	 * A brush with paint: it wears like the crafting tools and ends as the dry brush, but does not stay
	 * in the crafting grid. It paints a pneumatic tube, clicked in the middle and not on a cover, and wears only when
	 * the colour changed. Nothing takes the paint off but another colour, or breaking the tube.
	 */
	private static final class PaintBrushItem extends CraftToolItem {
		private final DyeColor colour;

		PaintBrushItem(Item.Properties properties, DyeColor colour) {
			super(properties, PaintRule.BRUSH_USES);
			this.colour = colour;
		}

		/** Sneaking or not: a tube does nothing of its own when it is clicked. */
		@Override
		public InteractionResult useOn(UseOnContext click) {
			Level level = click.getLevel();
			BlockPos pos = click.getClickedPos();
			Player player = click.getPlayer();
			if (player == null || !(level.getBlockEntity(pos) instanceof MicroHostBlockEntity host) || !(host.core() instanceof TubeCore tube)
					|| host.clicked(click.getClickedFace().get3DDataValue(), click.getClickLocation().subtract(Vec3.atLowerCornerOf(pos))) != HostCore.CENTRE) {
				return InteractionResult.PASS;
			}
			int paint = colour.getId() + 1;
			if (tube.tubeClass() == paint) {
				return InteractionResult.PASS;
			}
			if (!level.isClientSide()) {
				tube.paint(paint);
				if (!player.hasInfiniteMaterials()) {
					player.setItemInHand(click.getHand(), afterUse(click.getItemInHand()));
				}
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		protected ItemStack spent() {
			return new ItemStack(PAINT_BRUSH);
		}

		@Override
		public ItemStackTemplate getCraftingRemainder(ItemStack brush) {
			return null;
		}
	}
}
