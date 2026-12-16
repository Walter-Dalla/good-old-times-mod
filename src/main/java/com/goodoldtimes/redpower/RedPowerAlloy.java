package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.redpower.base.AlloyFurnaceRule;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/** RedPower 2's alloy furnace, its block entity and menu, and the recipe type it reads ({@link AlloyRecipe}). */
public final class RedPowerAlloy {
	/** Stone, hardness 2 (the blast resistance follows it), any pickaxe, light 13 while it burns. */
	public static final AlloyFurnaceBlock ALLOY_FURNACE = CoreBlocks.register("alloy_furnace", AlloyFurnaceBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.STONE)
					.instrument(NoteBlockInstrument.BASEDRUM)
					.requiresCorrectToolForDrops()
					.strength(2.0F)
					.lightLevel(state -> state.getValue(AlloyFurnaceBlock.LIT) ? AlloyFurnaceRule.LIGHT : 0),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem ALLOY_FURNACE_ITEM = CoreItems.register("alloy_furnace", properties -> new BlockItem(ALLOY_FURNACE, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	/** The block entity type, id {@code good-old-times:alloy_furnace}. */
	public static final BlockEntityType<AlloyFurnaceBlockEntity> ALLOY_FURNACE_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("alloy_furnace"),
			FabricBlockEntityTypeBuilder.create(AlloyFurnaceBlockEntity::new, ALLOY_FURNACE).build());

	/** The menu type, id {@code good-old-times:alloy_furnace}. */
	public static final MenuType<AlloyFurnaceMenu> ALLOY_FURNACE_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("alloy_furnace"), new MenuType<>(AlloyFurnaceMenu::client, FeatureFlags.VANILLA_SET));

	private RedPowerAlloy() {
	}

	static void register() {
		Registry.register(BuiltInRegistries.RECIPE_TYPE, AlloyRecipe.ID, AlloyRecipe.TYPE);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, AlloyRecipe.ID, AlloyRecipe.SERIALIZER);
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_CORE, ALLOY_FURNACE_ITEM);
	}
}
