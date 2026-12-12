package com.goodoldtimes.client.datagen;

import java.util.Optional;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.PipeMaterial;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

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
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

/** Data of BuildCraft Transport: the models of the pipes and of the pipe waterproof. Called from {@link BuildCraftData#addProviders}. */
final class BuildCraftTransportData {
	private BuildCraftTransportData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
	}

	/**
	 * Each pipe: a multipart block state, the centre always and one arm per connected face, over
	 * the hand-written parents {@code block/pipe_centre} and {@code block/pipe_arm} (the arm points
	 * north and is turned to its face), textured by {@code block/<id>}. A wooden pipe shows
	 * {@code block/<id>_source} on the arm of its target; an iron pipe shows {@code block/<id>} on the
	 * arm of its target and {@code block/<id>_closed} on the others; the diamond pipe shows
	 * {@code block/diamond_transport_pipe_<face>} on each arm. The item is flat, the tile
	 * {@code block/<id>}.
	 */
	static final class Models extends FabricModelProvider {
		private static final TextureSlot PIPE = TextureSlot.create("pipe");
		private static final ModelTemplate CENTRE = new ModelTemplate(Optional.of(GoodOldTimes.id("block/pipe_centre")), Optional.empty(), PIPE);
		private static final ModelTemplate ARM = new ModelTemplate(Optional.of(GoodOldTimes.id("block/pipe_arm")), Optional.empty(), PIPE);

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (PipeKind kind : PipeKind.values()) {
				pipe(generators, kind);
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (PipeKind kind : PipeKind.values()) {
				GenericPipeBlock block = BuildCraftTransport.block(kind);
				Identifier model = ModelTemplates.FLAT_ITEM.create(BuildCraftTransport.item(kind),
						TextureMapping.layer0(TextureMapping.getBlockTexture(block)), generators.modelOutput);
				generators.itemModelOutput.accept(BuildCraftTransport.item(kind), ItemModelUtils.plainModel(model));
			}
			generators.generateFlatItem(BuildCraftTransport.PIPE_WATERPROOF, ModelTemplates.FLAT_ITEM);
		}

		private static void pipe(BlockModelGenerators generators, PipeKind kind) {
			GenericPipeBlock block = BuildCraftTransport.block(kind);
			MultiPartGenerator parts = MultiPartGenerator.multiPart(block);
			parts.with(BlockModelGenerators.plainVariant(CENTRE.createWithSuffix(block, "_centre", texture(block, ""), generators.modelOutput)));
			if (kind.material() == PipeMaterial.DIAMOND) {
				for (Direction direction : Direction.values()) {
					String face = "_" + direction.getSerializedName();
					Identifier coloured = ARM.createWithSuffix(block, "_arm" + face, texture(block, face), generators.modelOutput);
					parts.with(connected(direction), armVariant(coloured, direction));
				}
				generators.blockStateOutput.accept(parts);
				return;
			}
			Identifier arm = ARM.createWithSuffix(block, "_arm", texture(block, ""), generators.modelOutput);
			if (kind.material() == PipeMaterial.WOOD) {
				Identifier source = ARM.createWithSuffix(block, "_arm_source", texture(block, "_source"), generators.modelOutput);
				for (Direction direction : Direction.values()) {
					GenericPipeBlock.Target target = GenericPipeBlock.Target.of(direction);
					parts.with(connected(direction).negatedTerm(GenericPipeBlock.TARGET, target), armVariant(arm, direction));
					parts.with(connected(direction).term(GenericPipeBlock.TARGET, target), armVariant(source, direction));
				}
			} else if (kind.material() == PipeMaterial.IRON) {
				Identifier closed = ARM.createWithSuffix(block, "_arm_closed", texture(block, "_closed"), generators.modelOutput);
				for (Direction direction : Direction.values()) {
					GenericPipeBlock.Target target = GenericPipeBlock.Target.of(direction);
					parts.with(connected(direction).term(GenericPipeBlock.TARGET, target), armVariant(arm, direction));
					parts.with(connected(direction).negatedTerm(GenericPipeBlock.TARGET, target), armVariant(closed, direction));
				}
			} else {
				for (Direction direction : Direction.values()) {
					parts.with(connected(direction), armVariant(arm, direction));
				}
			}
			generators.blockStateOutput.accept(parts);
		}

		private static TextureMapping texture(GenericPipeBlock block, String suffix) {
			return TextureMapping.singleSlot(PIPE, TextureMapping.getBlockTexture(block, suffix));
		}

		private static ConditionBuilder connected(Direction direction) {
			return new ConditionBuilder().term(GenericPipeBlock.CONNECTED.get(direction), true);
		}

		/** The north arm turned to {@code direction}. */
		private static MultiVariant armVariant(Identifier armModel, Direction direction) {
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
			return "BuildCraft transport models";
		}
	}
}
