package com.goodoldtimes.ic2;

import java.util.List;
import java.util.Set;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.item.ElectricSpec;
import com.goodoldtimes.ic2.item.SaberRule;
import com.goodoldtimes.ic2.item.ScannerRule;
import com.goodoldtimes.ic2.item.WrenchRule;
import com.mojang.serialization.Codec;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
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
	/** Attack speed of the game's sword, the nano saber's type. */
	public static final float SWORD_ATTACK_SPEED = -2.4F;

	/** The nano saber is on; written only as {@code true}, absent = off. Saved with the stack and sent to the client. */
	public static final DataComponentType<Boolean> SABER_ACTIVE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("saber_active"),
			DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());
	/** The electric wrench is in lossless mode; written only as {@code true}, absent = off. Saved with the stack and sent to the client. */
	public static final DataComponentType<Boolean> LOSSLESS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("lossless"),
			DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());
	/** The EU meter's last reading. Saved with the stack and sent to the client. */
	public static final DataComponentType<EuMeterItem.Reading> METER_READING = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("meter_reading"),
			DataComponentType.<EuMeterItem.Reading>builder().persistent(EuMeterItem.Reading.CODEC)
					.networkSynchronized(EuMeterItem.Reading.STREAM_CODEC).build());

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

	/** Hits for its off damage through the attributes; {@link NanoSaberItem#getAttackDamageBonus} raises an on hit. */
	public static final NanoSaberItem NANO_SABER = CoreItems.register("nano_saber", NanoSaberItem::new,
			electricTool(SaberRule.DAMAGE_OFF, SWORD_ATTACK_SPEED));

	public static final ScannerItem OD_SCANNER = CoreItems.register("od_scanner",
			properties -> new ScannerItem(properties, ScannerRule.Scanner.DENSITY), new Item.Properties().stacksTo(1));
	public static final ScannerItem OV_SCANNER = CoreItems.register("ov_scanner",
			properties -> new ScannerItem(properties, ScannerRule.Scanner.VALUE), new Item.Properties().stacksTo(1));
	public static final EuMeterItem EU_METER = CoreItems.register("eu_meter", EuMeterItem::new, new Item.Properties().stacksTo(1));

	/** The plain wrench; durability gives it one to a stack. */
	public static final WrenchItem WRENCH = CoreItems.register("ic2_wrench", WrenchItem::new,
			new Item.Properties().durability(WrenchRule.PLAIN_USES));
	public static final CutterItem CUTTER = CoreItems.register("cutter", CutterItem::new, new Item.Properties().durability(CutterItem.USES));
	public static final WrenchItem.Electric ELECTRIC_WRENCH = CoreItems.register("electric_wrench", WrenchItem.Electric::new,
			new Item.Properties().stacksTo(1));

	/**
	 * The bronze tools' material: iron's level, speed and damage, 351 uses (1.2.5 declared 350 and
	 * broke a tool only past them), enchant value 13, repaired with {@code c:ingots/bronze}.
	 */
	public static final ToolMaterial BRONZE = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 351, ToolMaterial.IRON.speed(),
			ToolMaterial.IRON.attackDamageBonus(), 13, CoreTags.BRONZE_INGOTS);
	/** The bronze hoe's: as {@link #BRONZE}, but its class kept iron's enchant value. */
	public static final ToolMaterial BRONZE_HOE_MATERIAL = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 351, ToolMaterial.IRON.speed(),
			ToolMaterial.IRON.attackDamageBonus(), ToolMaterial.IRON.enchantmentValue(), CoreTags.BRONZE_INGOTS);

	// Damage and attack speed of the game's iron tool of each type.
	public static final Item BRONZE_PICKAXE = CoreItems.register("bronze_pickaxe", Item::new, new Item.Properties().pickaxe(BRONZE, 1.0F, -2.8F));
	public static final Item BRONZE_AXE = CoreItems.register("bronze_axe", Item::new, new Item.Properties().axe(BRONZE, 6.0F, -3.1F));
	public static final Item BRONZE_SHOVEL = CoreItems.register("bronze_shovel", Item::new, new Item.Properties().shovel(BRONZE, 1.5F, -3.0F));
	public static final Item BRONZE_SWORD = CoreItems.register("bronze_sword", Item::new, new Item.Properties().sword(BRONZE, 3.0F, -2.4F));
	public static final Item BRONZE_HOE = CoreItems.register("bronze_hoe", Item::new, new Item.Properties().hoe(BRONZE_HOE_MATERIAL, -2.0F, -1.0F));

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

	/** The five bronze tools, in creative-tab order. */
	public static List<Item> bronzeTools() {
		return List.of(BRONZE_PICKAXE, BRONZE_AXE, BRONZE_SHOVEL, BRONZE_SWORD, BRONZE_HOE);
	}

	/**
	 * The tools with one held model whatever their state: the electric tools, the scanners, the
	 * meter, the wrenches and the cutter. The nano saber, with a model for each state, is apart.
	 */
	public static List<Item> items() {
		return List.of(MINING_DRILL, DIAMOND_DRILL, CHAINSAW, ELECTRIC_HOE, ELECTRIC_TREETAP, OD_SCANNER, OV_SCANNER, EU_METER, WRENCH,
				ELECTRIC_WRENCH, CUTTER);
	}

	public static void register() {
		Ic2Electric.addToCreativeTab(CoreCreativeTab.Tab.IC2, MINING_DRILL, DIAMOND_DRILL, CHAINSAW, ELECTRIC_HOE, ELECTRIC_TREETAP, NANO_SABER, OD_SCANNER, OV_SCANNER, ELECTRIC_WRENCH);
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, EU_METER, WRENCH, CUTTER);
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, bronzeTools().toArray(Item[]::new));
	}
}
