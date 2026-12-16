package com.goodoldtimes.forestry;

import java.util.function.BiFunction;
import java.util.function.Function;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Forestry's carpenter, moistener and centrifuge: blocks, block entities and menus. Called from {@link Forestry#register()}. */
public final class ForestryWorkshop {
	/** The id of the carpenter's block, item, block entity type and menu. */
	public static final String CARPENTER_ID = "carpenter";

	public static final FactoryMachineBlock CARPENTER = CoreBlocks.register(CARPENTER_ID,
			properties -> new FactoryMachineBlock(properties, CarpenterBlockEntity::new), FactoryMachineBlock.machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem CARPENTER_ITEM = CoreItems.register(CARPENTER_ID, properties -> new BlockItem(CARPENTER, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final BlockEntityType<CarpenterBlockEntity> CARPENTER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(CARPENTER_ID), FabricBlockEntityTypeBuilder.create(CarpenterBlockEntity::new, CARPENTER).build());

	/** The carpenter's screen. */
	public static final MenuType<CarpenterMenu> CARPENTER_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(CARPENTER_ID),
			new MenuType<>(CarpenterMenu::client, FeatureFlags.VANILLA_SET));

	/** The id of the moistener's block, item, block entity type and menu. */
	public static final String MOISTENER_ID = "moistener";

	public static final FactoryMachineBlock MOISTENER = CoreBlocks.register(MOISTENER_ID,
			properties -> new FactoryMachineBlock(properties, MoistenerBlockEntity::new), FactoryMachineBlock.machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem MOISTENER_ITEM = CoreItems.register(MOISTENER_ID, properties -> new BlockItem(MOISTENER, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final BlockEntityType<MoistenerBlockEntity> MOISTENER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(MOISTENER_ID), FabricBlockEntityTypeBuilder.create(MoistenerBlockEntity::new, MOISTENER).build());

	/** The moistener's screen. */
	public static final MenuType<MoistenerMenu> MOISTENER_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(MOISTENER_ID),
			new MenuType<>(MoistenerMenu::client, FeatureFlags.VANILLA_SET));

	/** The id of the centrifuge's block, item, block entity type and menu: with the mod's word, as IndustrialCraft 2 has a centrifuge too. */
	public static final String CENTRIFUGE_ID = "forestry_centrifuge";

	public static final FactoryMachineBlock CENTRIFUGE = CoreBlocks.register(CENTRIFUGE_ID,
			properties -> new FactoryMachineBlock(properties, CentrifugeBlockEntity::new), FactoryMachineBlock.machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem CENTRIFUGE_ITEM = CoreItems.register(CENTRIFUGE_ID, properties -> new BlockItem(CENTRIFUGE, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final BlockEntityType<CentrifugeBlockEntity> CENTRIFUGE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(CENTRIFUGE_ID), FabricBlockEntityTypeBuilder.create(CentrifugeBlockEntity::new, CENTRIFUGE).build());

	/** The centrifuge's screen. */
	public static final MenuType<CentrifugeMenu> CENTRIFUGE_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(CENTRIFUGE_ID),
			new MenuType<>(CentrifugeMenu::client, FeatureFlags.VANILLA_SET));

	private ForestryWorkshop() {
	}

	/** How the machines here save a product of their rule: {@code {"id":"<item>","count":<n>}}. */
	static <P> Codec<P> productCodec(Function<P, String> item, Function<P, Integer> count, BiFunction<String, Integer, P> product) {
		return RecordCodecBuilder.create(instance -> instance.group(
				Codec.STRING.fieldOf("id").forGetter(item),
				Codec.INT.fieldOf("count").forGetter(count))
				.apply(instance, product));
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, CARPENTER_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, MOISTENER_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, CENTRIFUGE_ITEM);
		FactoryMachineBlockEntity.registerLookups(CARPENTER_ENTITY);
		FactoryMachineBlockEntity.registerLookups(MOISTENER_ENTITY);
		FactoryMachineBlockEntity.registerLookups(CENTRIFUGE_ENTITY);
	}
}
