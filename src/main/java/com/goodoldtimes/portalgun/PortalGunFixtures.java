package com.goodoldtimes.portalgun;

import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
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

	/** The emitter's item, id {@code good-old-times:dissolving_field_emitter}. */
	public static final BlockItem DISSOLVING_FIELD_EMITTER_ITEM = CoreItems.register("dissolving_field_emitter",
			properties -> new BlockItem(DISSOLVING_FIELD_EMITTER, properties), new Item.Properties().useBlockDescriptionPrefix());

	/** The indicator's item, id {@code good-old-times:signal_indicator}. */
	public static final BlockItem SIGNAL_INDICATOR_ITEM = CoreItems.register("signal_indicator",
			properties -> new BlockItem(SIGNAL_INDICATOR, properties), new Item.Properties().useBlockDescriptionPrefix());

	private PortalGunFixtures() {
	}

	public static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.PORTAL_GUN, DISSOLVING_FIELD_EMITTER_ITEM, SIGNAL_INDICATOR_ITEM);
	}
}
