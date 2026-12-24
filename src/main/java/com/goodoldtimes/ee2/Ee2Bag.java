package com.goodoldtimes.ee2;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;

/** Registration of the alchemy bags of Equivalent Exchange 2, one per dye colour, and of the loot ball they and the chest collect. */
public final class Ee2Bag {
	public static final AlchemyBagItem WHITE_ALCHEMY_BAG = CoreItems.register("white_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.WHITE), new Item.Properties()
			.stacksTo(1));
	public static final AlchemyBagItem ORANGE_ALCHEMY_BAG = CoreItems.register("orange_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.ORANGE), new Item.Properties()
			.stacksTo(1));
	public static final AlchemyBagItem MAGENTA_ALCHEMY_BAG = CoreItems.register("magenta_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.MAGENTA), new Item.Properties()
			.stacksTo(1));
	public static final AlchemyBagItem LIGHT_BLUE_ALCHEMY_BAG = CoreItems.register("light_blue_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.LIGHT_BLUE), new Item.Properties()
			.stacksTo(1));
	public static final AlchemyBagItem YELLOW_ALCHEMY_BAG = CoreItems.register("yellow_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.YELLOW), new Item.Properties()
			.stacksTo(1));
	public static final AlchemyBagItem LIME_ALCHEMY_BAG = CoreItems.register("lime_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.LIME), new Item.Properties()
			.stacksTo(1));
	public static final AlchemyBagItem PINK_ALCHEMY_BAG = CoreItems.register("pink_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.PINK), new Item.Properties()
			.stacksTo(1));
	public static final AlchemyBagItem GRAY_ALCHEMY_BAG = CoreItems.register("gray_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.GRAY), new Item.Properties()
			.stacksTo(1));
	public static final AlchemyBagItem LIGHT_GRAY_ALCHEMY_BAG = CoreItems.register("light_gray_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.LIGHT_GRAY), new Item.Properties()
			.stacksTo(1));
	public static final AlchemyBagItem CYAN_ALCHEMY_BAG = CoreItems.register("cyan_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.CYAN), new Item.Properties()
			.stacksTo(1));
	public static final AlchemyBagItem PURPLE_ALCHEMY_BAG = CoreItems.register("purple_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.PURPLE), new Item.Properties()
			.stacksTo(1));
	public static final AlchemyBagItem BLUE_ALCHEMY_BAG = CoreItems.register("blue_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.BLUE), new Item.Properties()
			.stacksTo(1));
	public static final AlchemyBagItem BROWN_ALCHEMY_BAG = CoreItems.register("brown_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.BROWN), new Item.Properties()
			.stacksTo(1));
	public static final AlchemyBagItem GREEN_ALCHEMY_BAG = CoreItems.register("green_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.GREEN), new Item.Properties()
			.stacksTo(1));
	public static final AlchemyBagItem RED_ALCHEMY_BAG = CoreItems.register("red_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.RED), new Item.Properties()
			.stacksTo(1));
	public static final AlchemyBagItem BLACK_ALCHEMY_BAG = CoreItems.register("black_alchemy_bag", properties -> new AlchemyBagItem(properties, DyeColor.BLACK), new Item.Properties()
			.stacksTo(1));

	/** All sixteen, in the order of {@link DyeColor}. */
	public static final List<AlchemyBagItem> DYE_ALCHEMY_BAG = List.of(WHITE_ALCHEMY_BAG, ORANGE_ALCHEMY_BAG, MAGENTA_ALCHEMY_BAG, LIGHT_BLUE_ALCHEMY_BAG,
			YELLOW_ALCHEMY_BAG, LIME_ALCHEMY_BAG, PINK_ALCHEMY_BAG, GRAY_ALCHEMY_BAG, LIGHT_GRAY_ALCHEMY_BAG,
			CYAN_ALCHEMY_BAG, PURPLE_ALCHEMY_BAG, BLUE_ALCHEMY_BAG, BROWN_ALCHEMY_BAG, GREEN_ALCHEMY_BAG,
			RED_ALCHEMY_BAG, BLACK_ALCHEMY_BAG);

	/** The stacks in a {@link LootBallItem}, saved with it and sent to the client. */
	public static final DataComponentType<List<ItemStackTemplate>> LOOT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("ee2_loot"), DataComponentType.<List<ItemStackTemplate>>builder()
					.persistent(ItemStackTemplate.CODEC.listOf())
					.networkSynchronized(ItemStackTemplate.STREAM_CODEC.apply(ByteBufCodecs.list()))
					.build());
	/** In no creative tab, as in the original. */
	public static final LootBallItem LOOT_BALL = CoreItems.register("loot_ball", LootBallItem::new, new Item.Properties().stacksTo(1));
	private static final ResourceKey<EntityType<?>> LOOT_BALL_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("loot_ball"));
	public static final EntityType<LootBallEntity> LOOT_BALL_ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, LOOT_BALL_KEY,
			EntityType.Builder.<LootBallEntity>of(LootBallEntity::new, MobCategory.MISC)
					.sized(LootBallEntity.SIZE, LootBallEntity.SIZE)
					.eyeHeight(LootBallEntity.SIZE / 2)
					.noLootTable()
					.clientTrackingRange(6)
					.updateInterval(2)
					.build(LOOT_BALL_KEY));

	private Ee2Bag() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, WHITE_ALCHEMY_BAG, ORANGE_ALCHEMY_BAG, MAGENTA_ALCHEMY_BAG,
				LIGHT_BLUE_ALCHEMY_BAG, YELLOW_ALCHEMY_BAG, LIME_ALCHEMY_BAG, PINK_ALCHEMY_BAG, GRAY_ALCHEMY_BAG,
				LIGHT_GRAY_ALCHEMY_BAG, CYAN_ALCHEMY_BAG, PURPLE_ALCHEMY_BAG, BLUE_ALCHEMY_BAG, BROWN_ALCHEMY_BAG,
				GREEN_ALCHEMY_BAG, RED_ALCHEMY_BAG, BLACK_ALCHEMY_BAG);
	}
}
