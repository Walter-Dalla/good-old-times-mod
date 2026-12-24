package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.reactor.ReactorPart;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.FullItemFluidStorage;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/**
 * Registration of the IndustrialCraft 2 plain materials: the dusts and the ingots the furnace
 * makes from them, the crafting parts and upgrades, the two machine casings, the cells and the tin
 * cans. The ids are the
 * 1.2.5 names; other lanes read the public fields. The creative tab lists them in field order.
 */
public final class Ic2Materials {
	/** Furnace burn time of the scrap, in ticks (1.2.5's fuel handler). */
	public static final int SCRAP_BURN_TICKS = 350;
	/**
	 * Furnace burn time the mod gives the game's sugar cane and cactus, in ticks (1.2.5's fuel
	 * handler); the rubber sapling's 80 is {@link Ic2Resources#SAPLING_BURN_TICKS}, set where the item is made.
	 */
	public static final int PLANT_BURN_TICKS = 50;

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
	/** Burns {@link #SCRAP_BURN_TICKS} in every furnace and, at a quarter, in the fuel generator. */
	public static final Item SCRAP = item("scrap", new Item.Properties().component(DataComponents.COOKING_FUEL, fuel(SCRAP_BURN_TICKS)));
	/** Nine scrap; used in the hand, gives one stack of a weighted list. */
	public static final Item SCRAP_BOX = item("scrap_box", ScrapboxItem::new);
	public static final Item UU_MATTER = item("uu_matter", new Item.Properties().rarity(Rarity.UNCOMMON));
	/** Iridium ore, an item dropped by the miner and made from UU-matter; no block. */
	public static final Item IRIDIUM_ORE = item("iridium_ore", new Item.Properties().rarity(Rarity.UNCOMMON));
	/** The three machine upgrades stack to 64, as in 1.2.5; the machines read their effect, the tooltip says it. */
	public static final Item OVERCLOCKER_UPGRADE = item("overclocker_upgrade", properties -> new UpgradeItem(UpgradeItem.Type.OVERCLOCKER, properties));
	public static final Item TRANSFORMER_UPGRADE = item("transformer_upgrade", properties -> new UpgradeItem(UpgradeItem.Type.TRANSFORMER, properties));
	public static final Item ENERGY_STORAGE_UPGRADE = item("energy_storage_upgrade",
			properties -> new UpgradeItem(UpgradeItem.Type.ENERGY_STORAGE, properties));

	// ------------------------------------------------ machine casings

	/** The machine casing of 1.2.5: hardness 2, metal, dropped only when mined with a pickaxe. */
	public static final Block MACHINE_BLOCK = casing("machine_block");
	public static final BlockItem MACHINE_BLOCK_ITEM = blockItem(MACHINE_BLOCK, "machine_block");
	/** The advanced machine casing, same values as the plain one. */
	public static final Block ADVANCED_MACHINE_BLOCK = casing("advanced_machine_block");
	public static final BlockItem ADVANCED_MACHINE_BLOCK_ITEM = blockItem(ADVANCED_MACHINE_BLOCK, "advanced_machine_block");

	// ------------------------------------------------ cells and tin cans

	/** Takes a water or lava source and becomes the matching cell. */
	public static final Item EMPTY_CELL = item("empty_cell", CellItem::new);
	public static final Item WATER_CELL = plain("water_cell");
	public static final Item LAVA_CELL = plain("lava_cell");
	/** H. Coal Cell. */
	public static final Item HYDRATED_COAL_CELL = plain("hydrated_coal_cell");
	public static final Item BIO_CELL = plain("bio_cell");
	public static final Item COALFUEL_CELL = plain("coalfuel_cell");
	public static final Item BIOFUEL_CELL = plain("biofuel_cell");
	public static final Item ELECTROLYZED_WATER_CELL = plain("electrolyzed_water_cell");
	/**
	 * A part of the reactor grid that wears (its heat is the item's damage), one per stack; its
	 * reactor behaviour belongs to the reactor ({@link ReactorPart#COOLANT_CELL}).
	 */
	public static final Item COOLANT_CELL = item("coolant_cell", new Item.Properties().durability(ReactorPart.COOLANT_CELL.maxDamage()));
	public static final Item TIN_CAN = plain("tin_can");
	/** Food that heals and gives the tin can back. */
	public static final Item FILLED_TIN_CAN = item("filled_tin_can", FilledTinCanItem::new);

	private Ic2Materials() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, ITEMS.toArray(ItemLike[]::new));
		DefaultItemComponentEvents.MODIFY.register(context -> context.modify(List.of(Items.SUGAR_CANE, Items.CACTUS),
				(components, item) -> components.set(DataComponents.COOKING_FUEL, fuel(PLANT_BURN_TICKS))));
		holdsABucket(WATER_CELL, Fluids.WATER);
		holdsABucket(LAVA_CELL, Fluids.LAVA);
	}

	/**
	 * For whoever asks an item for its liquid: the cell holds one bucket and leaves the empty cell. The
	 * machines that read {@code LiquidContainers} first use the cell up instead.
	 */
	private static void holdsABucket(Item cell, Fluid fluid) {
		FluidStorage.combinedItemApiProvider(cell).register(context ->
				new FullItemFluidStorage(context, EMPTY_CELL, FluidVariant.of(fluid), FluidConstants.BUCKET));
	}

	/** A furnace fuel of {@code ticks}, burning at the game's default speed. */
	private static CookingFuel fuel(int ticks) {
		return new CookingFuel(new ResolvableInt.Constant(ticks), ResolvableFloat.fromKey(ContextFloatProviders.COOKING_DEFAULT_SPEED_MULTIPLIER));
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

	private static Item item(String id, Function<Item.Properties, Item> factory) {
		Item item = CoreItems.register(id, factory, new Item.Properties());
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
