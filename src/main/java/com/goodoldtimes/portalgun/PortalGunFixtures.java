package com.goodoldtimes.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** Registration of the dissolving field, the launch plate, the signal indicator and the checkpoint. Called from {@link PortalGun#register()}. */
public final class PortalGunFixtures {
	/** One end of a dissolving field, id {@code good-old-times:dissolving_field_emitter}: no collision, light 10, hardness 0.5, popped by a piston. */
	public static final DissolvingFieldEmitterBlock DISSOLVING_FIELD_EMITTER = CoreBlocks.register("dissolving_field_emitter",
			DissolvingFieldEmitterBlock::new, BlockBehaviour.Properties.of()
					.noCollision()
					.noOcclusion()
					.lightLevel(state -> 10)
					.strength(0.5F)
					.pushReaction(PushReaction.POPPED), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	/** The veil between two emitters, id {@code good-old-times:dissolving_field}, with no item: no collision, light 10, unbreakable by hand, no drop. */
	public static final DissolvingFieldBlock DISSOLVING_FIELD = CoreBlocks.register("dissolving_field", DissolvingFieldBlock::new,
			BlockBehaviour.Properties.of()
					.noCollision()
					.noOcclusion()
					.lightLevel(state -> 10)
					.strength(-1.0F), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);

	/**
	 * The signal indicator, id {@code good-old-times:signal_indicator}: light 7 and hardness 0.3; neither a
	 * piston nor flowing water moves it, as the original's iron device with a block entity.
	 */
	public static final SignalIndicatorBlock SIGNAL_INDICATOR = CoreBlocks.register("signal_indicator", SignalIndicatorBlock::new,
			BlockBehaviour.Properties.of()
					.noOcclusion()
					.forceSolidOn()
					.lightLevel(state -> 7)
					.strength(0.3F)
					.sound(BlockSoundSets.METAL)
					.pushReaction(PushReaction.IMMOVEABLE), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);

	/**
	 * One cell of a launch plate, id {@code good-old-times:launch_plate}, placed by {@link #LAUNCH_PLATE_ITEM}:
	 * no collision, light 7, hardness 0.5; flowing water does not take it. The plate's item drops from
	 * {@link LaunchPlateBlockEntity#preRemoveSideEffects}, not from a loot table.
	 */
	public static final LaunchPlateBlock LAUNCH_PLATE = CoreBlocks.register("launch_plate", LaunchPlateBlock::new,
			BlockBehaviour.Properties.of()
					.noCollision()
					.noOcclusion()
					.forceSolidOn()
					.lightLevel(state -> 7)
					.strength(0.5F)
					.sound(BlockSoundSets.METAL), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	/** The data of a plate cell, id {@code good-old-times:launch_plate}; saved and sent to the client. */
	public static final BlockEntityType<LaunchPlateBlockEntity> LAUNCH_PLATE_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("launch_plate"),
			FabricBlockEntityTypeBuilder.create(LaunchPlateBlockEntity::new, LAUNCH_PLATE).build());

	/** The checkpoint, id {@code good-old-times:test_checkpoint}; a portal over it asks the block under it for support. */
	public static final CheckpointBlock TEST_CHECKPOINT = CoreBlocks.register("test_checkpoint", CheckpointBlock::new,
			CheckpointBlock.checkpointProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	/** The options and the pulse of a checkpoint, id {@code good-old-times:test_checkpoint}. */
	public static final BlockEntityType<CheckpointBlockEntity> TEST_CHECKPOINT_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("test_checkpoint"),
			FabricBlockEntityTypeBuilder.create(CheckpointBlockEntity::new, TEST_CHECKPOINT).build());

	/** The emitter's item, id {@code good-old-times:dissolving_field_emitter}. */
	public static final BlockItem DISSOLVING_FIELD_EMITTER_ITEM = CoreItems.register("dissolving_field_emitter",
			properties -> new BlockItem(DISSOLVING_FIELD_EMITTER, properties), new Item.Properties().useBlockDescriptionPrefix());

	/** The indicator's item, id {@code good-old-times:signal_indicator}. */
	public static final BlockItem SIGNAL_INDICATOR_ITEM = CoreItems.register("signal_indicator",
			properties -> new BlockItem(SIGNAL_INDICATOR, properties), new Item.Properties().useBlockDescriptionPrefix());

	/** The launch plate, id {@code good-old-times:launch_plate}. */
	public static final LaunchPlateItem LAUNCH_PLATE_ITEM = CoreItems.register("launch_plate", LaunchPlateItem::new, new Item.Properties());

	/** The checkpoint's item, id {@code good-old-times:test_checkpoint}. */
	public static final BlockItem TEST_CHECKPOINT_ITEM = CoreItems.register("test_checkpoint",
			properties -> new BlockItem(TEST_CHECKPOINT, properties), new Item.Properties().useBlockDescriptionPrefix().stacksTo(1));

	private PortalGunFixtures() {
	}

	public static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.PORTAL_GUN, DISSOLVING_FIELD_EMITTER_ITEM, SIGNAL_INDICATOR_ITEM, LAUNCH_PLATE_ITEM,
				TEST_CHECKPOINT_ITEM);
		FixturePayloads.register();
		ServerPlayNetworking.registerGlobalReceiver(FixturePayloads.CheckpointSet.TYPE, CheckpointBlockEntity::answer);
		Checkpoints.register();
	}
}
