package com.goodoldtimes.client.datagen;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlock;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.ConditionBuilder;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;

/** Blocks data of Logistics Pipes: the models and the loot of the pipes. */
final class LogisticsBlocksData {
	private LogisticsBlocksData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Loot::new);
	}

	/** Each pipe drops itself, broken with or without a tool. */
	private static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
				dropSelf(LogisticsBlocks.block(kind));
			}
		}

		@Override
		public String getName() {
			return "Logistics Pipes loot";
		}
	}

	/**
	 * Each pipe: a multipart block state over BuildCraft's parents {@code block/pipe_centre} and
	 * {@code block/pipe_arm}, the centre textured by {@code block/<id>} and one arm per connected
	 * face, all pipes sharing the arm models. The arms show the texture of a face that leads to no
	 * other logistics pipe: the block state does not know the routes, the renderer draws over them.
	 * A chassis has arms of its own, and another on the face it points to. The item is flat, the
	 * tile {@code block/<id>}.
	 */
	private static final class Models extends FabricModelProvider {
		private static final TextureSlot PIPE = TextureSlot.create("pipe");
		private static final ModelTemplate CENTRE = new ModelTemplate(Optional.of(GoodOldTimes.id("block/pipe_centre")), Optional.empty(), PIPE);
		private static final ModelTemplate ARM = new ModelTemplate(Optional.of(GoodOldTimes.id("block/pipe_arm")), Optional.empty(), PIPE);

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier pipeArm = arm(generators, "logistics_pipe_arm", "logistics_pipe_not_routed");
			Identifier chassisArm = arm(generators, "logistics_chassis_arm", "logistics_chassis_not_routed");
			Identifier chassisTarget = arm(generators, "logistics_chassis_arm_direction", "logistics_chassis_direction");
			for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
				LogisticsPipeBlock block = LogisticsBlocks.block(kind);
				MultiPartGenerator parts = MultiPartGenerator.multiPart(block);
				parts.with(BlockModelGenerators.plainVariant(CENTRE.createWithSuffix(block, "_centre",
						TextureMapping.singleSlot(PIPE, TextureMapping.getBlockTexture(block)), generators.modelOutput)));
				for (Direction direction : Direction.values()) {
					if (kind.chassis()) {
						GenericPipeBlock.Target target = GenericPipeBlock.Target.of(direction);
						parts.with(connected(direction).term(GenericPipeBlock.TARGET, target), turned(chassisTarget, direction));
						parts.with(connected(direction).negatedTerm(GenericPipeBlock.TARGET, target), turned(chassisArm, direction));
					} else {
						parts.with(connected(direction), turned(pipeArm, direction));
					}
				}
				generators.blockStateOutput.accept(parts);
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
				Identifier model = ModelTemplates.FLAT_ITEM.create(LogisticsBlocks.item(kind),
						TextureMapping.layer0(TextureMapping.getBlockTexture(LogisticsBlocks.block(kind))), generators.modelOutput);
				generators.itemModelOutput.accept(LogisticsBlocks.item(kind), ItemModelUtils.plainModel(model));
			}
		}

		/** The arm model {@code block/<name>}, pointing north, textured by {@code block/<texture>}. */
		private static Identifier arm(BlockModelGenerators generators, String name, String texture) {
			return ARM.create(GoodOldTimes.id("block/" + name),
					TextureMapping.singleSlot(PIPE, new Material(GoodOldTimes.id("block/" + texture))), generators.modelOutput);
		}

		private static ConditionBuilder connected(Direction direction) {
			return new ConditionBuilder().term(GenericPipeBlock.CONNECTED.get(direction), true);
		}

		/** The north arm turned to {@code direction}. */
		private static MultiVariant turned(Identifier armModel, Direction direction) {
			MultiVariant north = BlockModelGenerators.plainVariant(armModel);
			return switch (direction) {
				case NORTH -> north;
				case EAST -> north.with(BlockModelGenerators.Y_ROT_90);
				case SOUTH -> north.with(BlockModelGenerators.Y_ROT_180);
				case WEST -> north.with(BlockModelGenerators.Y_ROT_270);
				case UP -> north.with(BlockModelGenerators.X_ROT_270);
				case DOWN -> north.with(BlockModelGenerators.X_ROT_90);
			};
		}

		@Override
		public String getName() {
			return "Logistics Pipes models";
		}
	}
}
