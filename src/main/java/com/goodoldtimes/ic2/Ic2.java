package com.goodoldtimes.ic2;

import java.util.EnumMap;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.energy.TransformerTier;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of IndustrialCraft 2: the three storage blocks (BatBox, MFE, MFSU) and their
 * items, the block entity type and the menu type they share; the three transformers (LV, MV,
 * HV), their items and their block entity type; the thirteen cables, their items and their
 * three block entity types; and the EU network binding of {@link Ic2Energy}. Ids come from
 * {@link StorageTier#id()}, {@link TransformerTier#id()} and {@link CableType#id()}.
 */
public final class Ic2 {
	private static final Map<StorageTier, EuStorageBlock> STORAGE_BLOCKS = new EnumMap<>(StorageTier.class);
	private static final Map<StorageTier, BlockItem> STORAGE_ITEMS = new EnumMap<>(StorageTier.class);

	static {
		for (StorageTier tier : StorageTier.values()) {
			EuStorageBlock block = CoreBlocks.register(tier.id(), properties -> new EuStorageBlock(tier, properties),
					machineProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
			STORAGE_BLOCKS.put(tier, block);
			STORAGE_ITEMS.put(tier, CoreItems.register(tier.id(), properties -> new BlockItem(block, properties),
					new Item.Properties().useBlockDescriptionPrefix()));
		}
	}

	/** One type for the three storage blocks, id {@code good-old-times:eu_storage}. */
	public static final BlockEntityType<EuStorageBlockEntity> EU_STORAGE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("eu_storage"),
			FabricBlockEntityTypeBuilder.create(EuStorageBlockEntity::new, STORAGE_BLOCKS.values().toArray(Block[]::new)).build());

	/** The screen of the three storage blocks, id {@code good-old-times:eu_storage}. */
	public static final MenuType<EuStorageMenu> EU_STORAGE_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id("eu_storage"),
			new MenuType<>(EuStorageMenu::client, FeatureFlags.VANILLA_SET));

	private static final Map<TransformerTier, TransformerBlock> TRANSFORMER_BLOCKS = new EnumMap<>(TransformerTier.class);
	private static final Map<TransformerTier, BlockItem> TRANSFORMER_ITEMS = new EnumMap<>(TransformerTier.class);

	static {
		for (TransformerTier tier : TransformerTier.values()) {
			TransformerBlock block = CoreBlocks.register(tier.id(), properties -> new TransformerBlock(tier, properties),
					machineProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
			TRANSFORMER_BLOCKS.put(tier, block);
			TRANSFORMER_ITEMS.put(tier, CoreItems.register(tier.id(), properties -> new BlockItem(block, properties),
					new Item.Properties().useBlockDescriptionPrefix()));
		}
	}

	/** One type for the three transformers, id {@code good-old-times:eu_transformer}. */
	public static final BlockEntityType<TransformerBlockEntity> EU_TRANSFORMER = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("eu_transformer"),
			FabricBlockEntityTypeBuilder.create(TransformerBlockEntity::new, TRANSFORMER_BLOCKS.values().toArray(Block[]::new)).build());

	private static final Map<CableType, CableBlock> CABLE_BLOCKS = new EnumMap<>(CableType.class);
	private static final Map<CableType, BlockItem> CABLE_ITEMS = new EnumMap<>(CableType.class);

	static {
		for (CableType type : CableType.values()) {
			CableBlock block = CoreBlocks.register(type.id(), properties -> new CableBlock(type, properties),
					cableProperties(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
			CABLE_BLOCKS.put(type, block);
			CABLE_ITEMS.put(type, CoreItems.register(type.id(), properties -> new BlockItem(block, properties),
					new Item.Properties().useBlockDescriptionPrefix()));
		}
	}

	/** One type for the eleven plain cables, id {@code good-old-times:eu_cable}. */
	public static final BlockEntityType<CableBlockEntity> EU_CABLE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("eu_cable"),
			FabricBlockEntityTypeBuilder.create(CableBlockEntity::new, CABLE_BLOCKS.entrySet().stream()
					.filter(entry -> entry.getKey() != CableType.EU_DETECTOR_CABLE && entry.getKey() != CableType.EU_SPLITTER_CABLE)
					.map(Map.Entry::getValue).toArray(Block[]::new)).build());

	/** The EU-detector cable, id {@code good-old-times:eu_detector_cable}. */
	public static final BlockEntityType<DetectorCableBlockEntity> EU_DETECTOR_CABLE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("eu_detector_cable"),
			FabricBlockEntityTypeBuilder.create(DetectorCableBlockEntity::new, CABLE_BLOCKS.get(CableType.EU_DETECTOR_CABLE)).build());

	/** The EU-splitter cable, id {@code good-old-times:eu_splitter_cable}. */
	public static final BlockEntityType<SplitterCableBlockEntity> EU_SPLITTER_CABLE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("eu_splitter_cable"),
			FabricBlockEntityTypeBuilder.create(SplitterCableBlockEntity::new, CABLE_BLOCKS.get(CableType.EU_SPLITTER_CABLE)).build());

	private Ic2() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}, after {@code Core.register()}. */
	public static void register() {
		for (StorageTier tier : StorageTier.values()) {
			CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, STORAGE_ITEMS.get(tier));
		}
		for (TransformerTier tier : TransformerTier.values()) {
			CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, TRANSFORMER_ITEMS.get(tier));
		}
		for (CableType type : CableType.values()) {
			CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, CABLE_ITEMS.get(type));
		}
		Ic2Resources.register();
		Ic2Materials.register();
		Ic2Machines.register();
		Ic2Generators.register();
		Ic2ElectricItems.register();
		Ic2Tools.register();
		Ic2Armor.register();
		Ic2Keys.register();
		Ic2Laser.register();
		Ic2Explosives.register();
		Ic2Mining.register();
		Ic2Devices.register();
		Ic2Terraformer.register();
		Ic2Personal.register();
		Ic2Construction.register();
		Ic2Foam.register();
		Ic2Reactor.register();
		Ic2Crops.register();
		Ic2Brewing.register();
		Ic2Advancements.register();
		Ic2Sounds.register();
		Ic2Energy.EU.registerSelf(EU_STORAGE, EU_TRANSFORMER, EU_CABLE, EU_DETECTOR_CABLE);
		// A splitter cut by redstone is no node at all, so no path is found through it.
		Ic2Energy.EU.registerForBlockEntity((splitter, context) -> splitter.inNetwork() ? splitter : null, EU_SPLITTER_CABLE);
		Ic2Energy.register();
	}

	public static TransformerBlock transformerBlock(TransformerTier tier) {
		return TRANSFORMER_BLOCKS.get(tier);
	}

	public static BlockItem transformerItem(TransformerTier tier) {
		return TRANSFORMER_ITEMS.get(tier);
	}

	public static CableBlock cableBlock(CableType type) {
		return CABLE_BLOCKS.get(type);
	}

	public static BlockItem cableItem(CableType type) {
		return CABLE_ITEMS.get(type);
	}

	public static EuStorageBlock storageBlock(StorageTier tier) {
		return STORAGE_BLOCKS.get(tier);
	}

	public static BlockItem storageItem(StorageTier tier) {
		return STORAGE_ITEMS.get(tier);
	}

	/**
	 * The electric blocks of 1.2.5: hardness 1.5, metal, dropped only when mined with a pickaxe;
	 * solid on every side, but no redstone passes through them.
	 */
	private static BlockBehaviour.Properties machineProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(1.5F)
				.sound(BlockSoundSets.METAL)
				.requiresCorrectToolForDrops()
				.isRedstoneConductor((state, level, pos) -> false);
	}

	/**
	 * The cables of 1.2.5: hardness 0.2, blast resistance 6 (1.95b's answer for every cable without
	 * hard foam), cloth sound, dropped by hand or any tool. Not a full cube for drawing, so the
	 * blocks around them keep their faces; with foam, soft or hard, a normal cube for redstone.
	 */
	private static BlockBehaviour.Properties cableProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(0.2F, 6.0F)
				.sound(BlockSoundSets.WOOL)
				.noOcclusion()
				.isRedstoneConductor((state, level, pos) -> state.getValue(CableBlock.FOAM) != CableBlock.Foam.NONE);
	}
}
