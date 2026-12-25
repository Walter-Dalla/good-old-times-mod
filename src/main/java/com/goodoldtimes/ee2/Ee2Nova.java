package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Registration of the novas of Equivalent Exchange 2. */
public final class Ee2Nova {
	private static final int LIGHT = 4;

	public static final NovaBlock NOVA_CATALYST = block("nova_catalyst", NovaLevel.CATALYST);
	public static final NovaBlock NOVA_CATACLYSM = block("nova_cataclysm", NovaLevel.CATACLYSM);
	public static final BlockItem NOVA_CATALYST_ITEM = item("nova_catalyst", NOVA_CATALYST);
	public static final BlockItem NOVA_CATACLYSM_ITEM = item("nova_cataclysm", NOVA_CATACLYSM);

	/** One type for the two novas. */
	public static final BlockEntityType<NovaBlockEntity> NOVA_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("nova"), FabricBlockEntityTypeBuilder.create(NovaBlockEntity::new, NOVA_CATALYST, NOVA_CATACLYSM).build());

	private static final ResourceKey<EntityType<?>> PRIMED_KEY = ResourceKey.create(Registries.ENTITY_TYPE, GoodOldTimes.id("nova_primed"));
	/** The two novas lit; seen from 300 blocks, as in the original. */
	public static final EntityType<NovaPrimedEntity> NOVA_PRIMED = Registry.register(BuiltInRegistries.ENTITY_TYPE, PRIMED_KEY,
			EntityType.Builder.<NovaPrimedEntity>of(NovaPrimedEntity::new, MobCategory.MISC)
					.fireImmune()
					.sized(NovaPrimedEntity.SIZE, NovaPrimedEntity.SIZE)
					.eyeHeight(NovaPrimedEntity.SIZE / 2)
					.noLootTable()
					.clientTrackingRange(19)
					.updateInterval(2)
					.build(PRIMED_KEY));

	private Ee2Nova() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, NOVA_CATALYST_ITEM, NOVA_CATACLYSM_ITEM);
	}

	/** The block of a nova of this level. */
	public static NovaBlock block(NovaLevel nova) {
		return nova == NovaLevel.CATACLYSM ? NOVA_CATACLYSM : NOVA_CATALYST;
	}

	private static NovaBlock block(String path, NovaLevel nova) {
		return CoreBlocks.register(path, properties -> new NovaBlock(nova, properties), BlockBehaviour.Properties.of()
				.mapColor(MapColor.STONE)
				.instabreak()
				.lightLevel(state -> LIGHT), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	}

	private static BlockItem item(String path, NovaBlock block) {
		return CoreItems.register(path, properties -> new BlockItem(block, properties), new Item.Properties().useBlockDescriptionPrefix());
	}
}
