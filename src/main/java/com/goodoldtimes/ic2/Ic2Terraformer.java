package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.device.TerraformProgram;
import com.goodoldtimes.ic2.device.TerraformRule;
import com.goodoldtimes.ic2.item.WrenchRule;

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
 * Registration of the IndustrialCraft 2 terraformer; called from {@link Ic2#register()}. The
 * terraformer (block, item, block entity type) and its blueprints
 * ({@code docs/modpack/industrialcraft-2-terraformador.md}).
 */
public final class Ic2Terraformer {
	/** The terraformer: no screen; drops an advanced machine casing (the wrench saves the terraformer itself). */
	public static final MachineBlock TERRAFORMER = CoreBlocks.register("terraformer",
			properties -> new MachineBlock(TerraformerBlockEntity::new, properties) {
				@Override
				public WrenchRule.Target wrenchTarget() {
					return WrenchRule.Target.TERRAFORMER;
				}
			}, BlockBehaviour.Properties.of()
					.mapColor(MapColor.METAL)
					.strength(2.0F)
					.sound(BlockSoundSets.METAL)
					.requiresCorrectToolForDrops(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	/** The terraformer as an item, with its input limit in the tooltip. */
	public static final BlockItem TERRAFORMER_ITEM = CoreItems.register("terraformer",
			properties -> new MachineBlock.MachineItem(TERRAFORMER, TerraformRule.MAX_INPUT, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The terraformer's block entity type, id {@code good-old-times:terraformer}. */
	public static final BlockEntityType<TerraformerBlockEntity> TERRAFORMER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("terraformer"), FabricBlockEntityTypeBuilder.create(TerraformerBlockEntity::new, TERRAFORMER).build());

	/** The blank blueprint: the base of every program; stacks as any plain item. */
	public static final TerraformerBlueprintItem TERRAFORMER_BLUEPRINT = CoreItems.register("terraformer_blueprint",
			properties -> new TerraformerBlueprintItem(null, properties), new Item.Properties());
	public static final TerraformerBlueprintItem CULTIVATION_BLUEPRINT = blueprint("cultivation_blueprint", TerraformProgram.CULTIVATION);
	public static final TerraformerBlueprintItem IRRIGATION_BLUEPRINT = blueprint("irrigation_blueprint", TerraformProgram.IRRIGATION);
	public static final TerraformerBlueprintItem CHILLING_BLUEPRINT = blueprint("chilling_blueprint", TerraformProgram.CHILLING);
	public static final TerraformerBlueprintItem DESERTIFICATION_BLUEPRINT = blueprint("desertification_blueprint",
			TerraformProgram.DESERTIFICATION);
	public static final TerraformerBlueprintItem FLATIFICATION_BLUEPRINT = blueprint("flatification_blueprint",
			TerraformProgram.FLATIFICATION);
	public static final TerraformerBlueprintItem MUSHROOM_BLUEPRINT = blueprint("mushroom_blueprint", TerraformProgram.MUSHROOM);

	private Ic2Terraformer() {
	}

	/** A programmed blueprint: does not stack. */
	private static TerraformerBlueprintItem blueprint(String id, TerraformProgram program) {
		return CoreItems.register(id, properties -> new TerraformerBlueprintItem(program, properties), new Item.Properties().stacksTo(1));
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, TERRAFORMER_ITEM, TERRAFORMER_BLUEPRINT, CULTIVATION_BLUEPRINT, IRRIGATION_BLUEPRINT, CHILLING_BLUEPRINT,
				DESERTIFICATION_BLUEPRINT, FLATIFICATION_BLUEPRINT, MUSHROOM_BLUEPRINT);
		Ic2Energy.EU.registerSelf(TERRAFORMER_ENTITY);
		Ic2Sounds.blockLoop(TERRAFORMER, Ic2Sounds.TERRAFORMER_LOOP);
	}
}
