package com.goodoldtimes.enderstorage;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ColorCollection;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of EnderStorage ({@code docs/modpack/enderstorage.md}): the frequency component and
 * the ender chest's block, item and block entity, all {@code good-old-times:ender_chest}, and the
 * pouch {@code good-old-times:ender_pouch}.
 */
public final class EnderStorage {
	private static final String ENDER_CHEST_ID = "ender_chest";

	/** The frequency of an ender chest item, 0…4095; saved with the stack and sent to the client. */
	public static final DataComponentType<Integer> FREQUENCY = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("ender_frequency"),
			DataComponentType.<Integer>builder()
					.persistent(Codec.intRange(0, EnderFrequency.MAX))
					.networkSynchronized(ByteBufCodecs.VAR_INT)
					.build());

	/** Hardness 20, blast resistance 60 (the original's 100), stone sound; drops only to a pickaxe. */
	public static final EnderChestBlock ENDER_CHEST = CoreBlocks.register(ENDER_CHEST_ID, EnderChestBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.STONE)
					.strength(20.0F, 60.0F)
					.sound(BlockSoundSets.STONE)
					.requiresCorrectToolForDrops()
					.noOcclusion(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	/** The chest item; a new one is on frequency 0 (white, white, white). */
	public static final BlockItem ENDER_CHEST_ITEM = CoreItems.register(ENDER_CHEST_ID, properties -> new BlockItem(ENDER_CHEST, properties),
			new Item.Properties().useBlockDescriptionPrefix().component(FREQUENCY, 0));

	public static final BlockEntityType<EnderChestBlockEntity> ENDER_CHEST_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id(ENDER_CHEST_ID),
			FabricBlockEntityTypeBuilder.create(EnderChestBlockEntity::new, ENDER_CHEST).build());

	/** The pouch, one to a stack; a new one is on frequency 0 like the chest. */
	public static final EnderPouchItem ENDER_POUCH = CoreItems.register("ender_pouch", EnderPouchItem::new,
			new Item.Properties().stacksTo(1).component(FREQUENCY, 0));

	private EnderStorage() {
	}

	/**
	 * The colour index ({@link DyeColor#getId()}, the order of {@link EnderFrequency#colourName}) of
	 * a stack in one of the {@code c:dyes/<colour>} tags, or −1: the dye test of the lid's buttons and
	 * of the recolouring recipe.
	 */
	public static int dyeColour(ItemStack stack) {
		for (DyeColor dye : ColorCollection.VALUES.asList()) {
			if (stack.is(ConventionalItemTags.COLOR_DYES.pick(dye))) {
				return dye.getId();
			}
		}
		return -1;
	}

	/** Called once from {@code GoodOldTimes.onInitialize}. */
	public static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.ENDER_STORAGE, ENDER_CHEST_ITEM, ENDER_POUCH);
		// Pipes find inventories through the transfer API; the chest exposes its frequency's slots.
		ItemStorage.SIDED.registerForBlockEntity(ContainerStorage::of, ENDER_CHEST_BLOCK_ENTITY);
		// The clients hear when a frequency opens and closes: the pouch is drawn open meanwhile.
		EnderOpenPayload.register();
		EnderStorageState.setOpenListener(EnderOpenPayload::broadcast);
		// Three dyes under a chest in the crafting grid recolour it, recipe type good-old-times:ender_chest_dye.
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, GoodOldTimes.id("ender_chest_dye"), EnderChestDyeRecipe.SERIALIZER);
	}
}
