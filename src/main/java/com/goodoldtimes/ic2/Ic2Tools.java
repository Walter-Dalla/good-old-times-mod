package com.goodoldtimes.ic2;

import java.util.List;
import java.util.Set;

import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.item.ElectricSpec;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Registration of the IndustrialCraft 2 tools, electric and not ({@code docs/modpack/industrialcraft-2-ferramentas.md});
 * called from {@link Ic2#register()}.
 */
public final class Ic2Tools {
	/** The charge of the drills, the chainsaw, the electric hoe and the electric treetap. */
	public static final ElectricSpec TOOL_SPEC = new ElectricSpec(10000, 100, 1, false);
	/** Attack speed of the game's pickaxe, the drills' type. */
	public static final float PICKAXE_ATTACK_SPEED = -2.8F;
	/** Attack speed of the game's axe, the chainsaw's type. */
	public static final float AXE_ATTACK_SPEED = -3.1F;
	/** Attack speed of the game's iron hoe, the electric hoe's type. */
	public static final float HOE_ATTACK_SPEED = -1.0F;

	/**
	 * The blocks of the drills' list beyond the game's {@code mineable/pickaxe}, which holds every
	 * stone-like and metal block: the dirt-like ones and glowstone.
	 */
	private static final Set<Block> DRILL_EXTRA = Set.of(Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.MYCELIUM, Blocks.SAND, Blocks.GRAVEL,
			Blocks.SNOW, Blocks.SNOW_BLOCK, Blocks.CLAY, Blocks.FARMLAND, Blocks.GLOWSTONE);

	public static final ElectricToolItem MINING_DRILL = CoreItems.register("mining_drill",
			properties -> new ElectricToolItem(properties, TOOL_SPEC, 50, 8.0F,
					new ElectricToolItem.Mining(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.INCORRECT_FOR_IRON_TOOL, List.of(), DRILL_EXTRA)),
			electricTool(2, PICKAXE_ATTACK_SPEED));
	/** Obsidian is in {@code mineable/pickaxe}: the diamond level is what lets it drop. */
	public static final ElectricToolItem DIAMOND_DRILL = CoreItems.register("diamond_drill",
			properties -> new ElectricToolItem(properties, TOOL_SPEC, 80, 16.0F,
					new ElectricToolItem.Mining(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, List.of(), DRILL_EXTRA)),
			electricTool(3, PICKAXE_ATTACK_SPEED));

	/** Fast on {@code mineable/axe} (every wooden block), leaves and cobweb; harvests as an iron axe. */
	public static final ChainsawItem CHAINSAW = CoreItems.register("chainsaw",
			properties -> new ChainsawItem(properties, TOOL_SPEC, 50, 12.0F,
					new ElectricToolItem.Mining(BlockTags.MINEABLE_WITH_AXE, BlockTags.INCORRECT_FOR_IRON_TOOL, List.of(BlockTags.LEAVES),
							Set.of(Blocks.COBWEB))),
			electricTool(1, AXE_ATTACK_SPEED));

	/** Fast on dirt, grass block and mycelium only; no tool type, so it harvests nothing that needs one. */
	public static final ElectricHoeItem ELECTRIC_HOE = CoreItems.register("electric_hoe",
			properties -> new ElectricHoeItem(properties, TOOL_SPEC, 50, 16.0F,
					new ElectricToolItem.Mining(null, null, List.of(), Set.of(Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.MYCELIUM))),
			electricTool(2, HOE_ATTACK_SPEED));
	/** No tool type: the hand's attack speed. */
	public static final ElectricTreetapItem ELECTRIC_TREETAP = CoreItems.register("electric_treetap",
			properties -> new ElectricTreetapItem(properties, TOOL_SPEC, 50), electricTool(2, 0));

	private Ic2Tools() {
	}

	/**
	 * Properties of an electric tool: one to a stack, hitting for {@code damage} in all (the
	 * player's own 1 included) at the game's {@code attackSpeed} of its type.
	 */
	public static Item.Properties electricTool(double damage, double attackSpeed) {
		return new Item.Properties().stacksTo(1).attributes(ItemAttributeModifiers.builder()
				.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damage - 1.0, AttributeModifier.Operation.ADD_VALUE),
						EquipmentSlotGroup.MAINHAND)
				.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, attackSpeed, AttributeModifier.Operation.ADD_VALUE),
						EquipmentSlotGroup.MAINHAND)
				.build());
	}

	/** Every item this class registers, in creative-tab order. */
	public static List<Item> items() {
		return List.of(MINING_DRILL, DIAMOND_DRILL, CHAINSAW, ELECTRIC_HOE, ELECTRIC_TREETAP);
	}

	public static void register() {
		Ic2Electric.addToCreativeTab(MINING_DRILL, DIAMOND_DRILL, CHAINSAW, ELECTRIC_HOE, ELECTRIC_TREETAP);
	}
}
