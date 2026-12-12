package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of the IndustrialCraft 2 plain materials: the dusts and the ingots the furnace
 * makes from them, the crafting parts and upgrades, and the two machine casings. The ids are the
 * 1.2.5 names; other lanes read the public fields. The creative tab lists them in field order.
 */
public final class Ic2Materials {
	/** Every item of this class, in creative-tab order (block items included). */
	private static final List<Item> ITEMS = new ArrayList<>();

	// ------------------------------------------------ dusts and ingots

	public static final Item COAL_DUST = plain("coal_dust");
	public static final Item IRON_DUST = plain("iron_dust");
	public static final Item GOLD_DUST = plain("gold_dust");
	public static final Item COPPER_DUST = plain("copper_dust");
	public static final Item TIN_DUST = plain("tin_dust");
	public static final Item BRONZE_DUST = plain("bronze_dust");
	public static final Item SILVER_DUST = plain("silver_dust");
	public static final Item CLAY_DUST = plain("clay_dust");
	public static final Item SMALL_IRON_DUST = plain("small_iron_dust");
	public static final Item HYDRATED_COAL_DUST = plain("hydrated_coal_dust");
	/** Refined iron: an iron ingot smelted once more. */
	public static final Item REFINED_IRON_INGOT = plain("refined_iron_ingot");
	public static final Item MIXED_METAL_INGOT = plain("mixed_metal_ingot");
	/** Refined uranium. */
	public static final Item URANIUM_INGOT = plain("uranium_ingot");

	// ------------------------------------------------ parts and upgrades

	public static final Item ELECTRONIC_CIRCUIT = plain("electronic_circuit");
	public static final Item ADVANCED_CIRCUIT = plain("advanced_circuit");
	public static final Item ADVANCED_ALLOY = plain("advanced_alloy");
	/** Raw carbon fibre. */
	public static final Item CARBON_FIBRE = plain("carbon_fibre");
	/** Raw carbon mesh. */
	public static final Item CARBON_MESH = plain("carbon_mesh");
	public static final Item CARBON_PLATE = plain("carbon_plate");
	public static final Item COAL_BALL = plain("coal_ball");
	public static final Item COMPRESSED_COAL_BALL = plain("compressed_coal_ball");
	public static final Item COAL_CHUNK = plain("coal_chunk");
	public static final Item PLANTBALL = plain("plantball");
	public static final Item COMPRESSED_PLANTS = plain("compressed_plants");
	/** H. Coal, the compressed hydrated coal. */
	public static final Item HYDRATED_COAL = plain("hydrated_coal");
	public static final Item SCRAP = plain("scrap");
	public static final Item UU_MATTER = item("uu_matter", new Item.Properties().rarity(Rarity.UNCOMMON));
	/** Iridium ore, an item dropped by the miner and made from UU-matter; no block. */
	public static final Item IRIDIUM_ORE = item("iridium_ore", new Item.Properties().rarity(Rarity.UNCOMMON));
	/** The three machine upgrades stack to 64, as in 1.2.5; the machines read their effect. */
	public static final Item OVERCLOCKER_UPGRADE = plain("overclocker_upgrade");
	public static final Item TRANSFORMER_UPGRADE = plain("transformer_upgrade");
	public static final Item ENERGY_STORAGE_UPGRADE = plain("energy_storage_upgrade");

	// ------------------------------------------------ machine casings

	/** The machine casing of 1.2.5: hardness 2, metal, dropped only when mined with a pickaxe. */
	public static final Block MACHINE_BLOCK = casing("machine_block");
	public static final BlockItem MACHINE_BLOCK_ITEM = blockItem(MACHINE_BLOCK, "machine_block");
	/** The advanced machine casing, same values as the plain one. */
	public static final Block ADVANCED_MACHINE_BLOCK = casing("advanced_machine_block");
	public static final BlockItem ADVANCED_MACHINE_BLOCK_ITEM = blockItem(ADVANCED_MACHINE_BLOCK, "advanced_machine_block");

	private Ic2Materials() {
	}

	static void register() {
		CoreCreativeTab.add(ITEMS.toArray(ItemLike[]::new));
	}

	/** Every item of this class, in creative-tab order, block items included. */
	public static List<Item> items() {
		return List.copyOf(ITEMS);
	}

	private static Item plain(String id) {
		return item(id, new Item.Properties());
	}

	private static Item item(String id, Item.Properties properties) {
		Item item = CoreItems.register(id, Item::new, properties);
		ITEMS.add(item);
		return item;
	}

	private static BlockItem blockItem(Block block, String id) {
		BlockItem item = CoreItems.register(id, properties -> new BlockItem(block, properties), new Item.Properties().useBlockDescriptionPrefix());
		ITEMS.add(item);
		return item;
	}

	/**
	 * 1.2.5 set hardness 2 and left the blast resistance to follow it (stored as hardness x 5, read
	 * divided by 5): {@code strength(2)} alone gives the same numbers on today's scale.
	 */
	private static Block casing(String id) {
		return CoreBlocks.register(id, Block::new, BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(2.0F)
				.sound(BlockSoundSets.METAL)
				.requiresCorrectToolForDrops(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	}
}
