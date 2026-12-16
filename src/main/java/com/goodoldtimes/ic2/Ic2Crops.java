package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.crop.CropCard;
import com.goodoldtimes.ic2.crop.CropmatronRule;
import com.goodoldtimes.ic2.item.WrenchRule;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Registration of the IndustrialCraft 2 crops: the crop sticks, their block entity, the seed bag, the care items, the crop products, the
 * crop-matron and the cropnalyzer. The ids are
 * the 1.2.5 names; the creative tab lists the items in field order. Called from
 * {@link Ic2#register()}.
 */
public final class Ic2Crops {
	/**
	 * The crop sticks: hardness 0.8, blast resistance 0.12 (1.2.5 set 0.2, stored x 3 and read / 5),
	 * grass sound, no tool; nothing collides with them and a piston breaks them. The plant's light
	 * comes from the state.
	 */
	public static final CropBlock CROP = CoreBlocks.register("crop", CropBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.PLANT)
					.noCollision()
					.noOcclusion()
					.strength(0.8F, 0.12F)
					.sound(BlockSoundSets.GRASS)
					.lightLevel(CropBlock::lightOf)
					.pushReaction(PushReaction.POPPED),
			CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	/** The crop sticks as an item, "Crop". */
	public static final BlockItem CROP_ITEM = CoreItems.register("crop", properties -> new BlockItem(CROP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The block entity of the crop sticks, {@code good-old-times:crop}. */
	public static final BlockEntityType<CropBlockEntity> CROP_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("crop"), FabricBlockEntityTypeBuilder.create(CropBlockEntity::new, CROP).build());

	/** The plant a seed bag holds (species, growth, gain, resistance, scan level). Saved with the stack and sent to the client. */
	public static final DataComponentType<CropCard.Seed> CROP_SEED_DATA = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("crop_seed"),
			DataComponentType.<CropCard.Seed>builder().persistent(CropSeedItem.CODEC).networkSynchronized(CropSeedItem.STREAM_CODEC).build());
	/** The seed bag, a stack of one; not in the creative tab, as in 1.2.5. */
	public static final CropSeedItem CROP_SEED = CoreItems.register("crop_seed", CropSeedItem::new, new Item.Properties().stacksTo(1));

	/** Water a hydration cell holds when full: its durability. */
	public static final int HYDRATION_CELL_WATER = 10000;
	/** Uses of a weed-ex can: its durability. */
	public static final int WEED_EX_USES = 64;

	/** Fertilizer: nutrients for a crop stick, as bone meal. */
	public static final Item FERTILIZER = CoreItems.register("fertilizer", Item::new, new Item.Properties());
	/** The hydration cell: water for crop sticks, worn by the water it gives. */
	public static final Item HYDRATION_CELL = CoreItems.register("hydration_cell", Item::new,
			new Item.Properties().durability(HYDRATION_CELL_WATER));
	/** Weed-ex: keeps weeds off a crop stick, one use per application. */
	public static final Item WEED_EX = CoreItems.register("weed_ex", Item::new, new Item.Properties().durability(WEED_EX_USES));
	/** Grin powder, from spider eyes and the venomilia; rare (aqua name). */
	public static final Item GRIN_POWDER = CoreItems.register("grin_powder", Item::new, new Item.Properties().rarity(Rarity.RARE));

	/** Terra wart: the terra wart plant's harvest and its base seed; eaten, it cures. */
	public static final TerraWartItem TERRA_WART = CoreItems.register("terra_wart", TerraWartItem::new, TerraWartItem.properties());
	/** Coffee beans: the coffee plant's harvest and its base seed. */
	public static final Item COFFEE_BEANS = CoreItems.register("coffee_beans", Item::new, new Item.Properties());
	/** Hops: the hops plant's harvest, for the brewing barrel. */
	public static final Item HOPS = CoreItems.register("hops", Item::new, new Item.Properties());

	/** The crop-matron: cares for the crop sticks around it; drops a machine casing. */
	public static final MachineBlock CROPMATRON = CoreBlocks.register("cropmatron",
			properties -> new MachineBlock(CropmatronBlockEntity::new, properties) {
				@Override
				public WrenchRule.Target wrenchTarget() {
					return WrenchRule.Target.CROPMATRON;
				}
			}, BlockBehaviour.Properties.of()
					.mapColor(MapColor.METAL)
					.strength(2.0F)
					.sound(BlockSoundSets.METAL)
					.requiresCorrectToolForDrops(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	/** The crop-matron as an item, with its input limit in the tooltip. */
	public static final BlockItem CROPMATRON_ITEM = CoreItems.register("cropmatron",
			properties -> new MachineBlock.MachineItem(CROPMATRON, CropmatronRule.MAX_INPUT, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The crop-matron's block entity type, {@code good-old-times:cropmatron}. */
	public static final BlockEntityType<CropmatronBlockEntity> CROPMATRON_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("cropmatron"), FabricBlockEntityTypeBuilder.create(CropmatronBlockEntity::new, CROPMATRON).build());
	/** The crop-matron's screen, {@code good-old-times:cropmatron}. */
	public static final MenuType<CropmatronMenu> CROPMATRON_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("cropmatron"), new MenuType<>(CropmatronMenu::client, FeatureFlags.VANILLA_SET));

	/** The hand-held seed analyser, a stack of one with no charge of its own. */
	public static final CropnalyzerItem CROPNALYZER = CoreItems.register("cropnalyzer", CropnalyzerItem::new, new Item.Properties().stacksTo(1));
	/** The cropnalyzer's screen, {@code good-old-times:cropnalyzer}. */
	public static final MenuType<CropnalyzerMenu> CROPNALYZER_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("cropnalyzer"), new MenuType<>(CropnalyzerMenu::client, FeatureFlags.VANILLA_SET));

	private Ic2Crops() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, CROP_ITEM, FERTILIZER, HYDRATION_CELL, WEED_EX, GRIN_POWDER, TERRA_WART, COFFEE_BEANS, HOPS, CROPMATRON_ITEM,
				CROPNALYZER);
		Ic2Energy.EU.registerSelf(CROPMATRON_ENTITY);
	}
}
