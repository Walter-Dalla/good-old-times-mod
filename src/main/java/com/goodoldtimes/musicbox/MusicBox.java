package com.goodoldtimes.musicbox;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of MusicBox ({@code docs/modpack/musicbox.md}): the block, its item and its block
 * entity, all {@code good-old-times:music_box}. No recipe: the creative list only.
 */
public final class MusicBox {
	private static final String MUSIC_BOX = "music_box";

	/** Stone, breaks at once, dropped only when mined with a pickaxe. */
	public static final MusicBoxBlock BLOCK = CoreBlocks.register(MUSIC_BOX, MusicBoxBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.STONE)
					.instabreak()
					.requiresCorrectToolForDrops()
					.sound(BlockSoundSets.STONE),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem ITEM = CoreItems.register(MUSIC_BOX, properties -> new BlockItem(BLOCK, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final BlockEntityType<MusicBoxBlockEntity> BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id(MUSIC_BOX),
			FabricBlockEntityTypeBuilder.create(MusicBoxBlockEntity::new, BLOCK).build());

	private MusicBox() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}. */
	public static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.MUSIC_BOX, ITEM);
		MusicBoxSounds.register();
		PayloadTypeRegistry.clientboundPlay().register(MusicBoxPayloads.OpenScreen.TYPE, MusicBoxPayloads.OpenScreen.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(MusicBoxPayloads.Play.TYPE, MusicBoxPayloads.Play.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(MusicBoxPayloads.SelectSong.TYPE, MusicBoxPayloads.SelectSong.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(MusicBoxPayloads.SelectSong.TYPE, MusicBoxPayloads::receiveSelect);
	}
}
