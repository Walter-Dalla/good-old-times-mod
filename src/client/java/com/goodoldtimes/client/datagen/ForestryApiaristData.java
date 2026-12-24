package com.goodoldtimes.client.datagen;

import com.goodoldtimes.forestry.apiculture.FlowerRule;
import com.goodoldtimes.redpower.RedPowerPlants;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Data of Forestry's apiarist equipment. Called from {@link ForestryData#addProviders}. */
final class ForestryApiaristData {
	/** {@code #minecraft:small_flowers} of 26.4 and what this mod adds to it: a tag queued in {@link CoreData} takes blocks only. */
	private static final Block[] SMALL_FLOWERS = {
		Blocks.DANDELION, Blocks.OPEN_EYEBLOSSOM, Blocks.POPPY, Blocks.BLUE_ORCHID, Blocks.ALLIUM, Blocks.AZURE_BLUET, Blocks.RED_TULIP,
		Blocks.ORANGE_TULIP, Blocks.WHITE_TULIP, Blocks.PINK_TULIP, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.LILY_OF_THE_VALLEY,
		Blocks.WITHER_ROSE, Blocks.TORCHFLOWER, Blocks.CLOSED_EYEBLOSSOM, Blocks.GOLDEN_DANDELION, RedPowerPlants.INDIGO_FLOWER};

	private ForestryApiaristData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		flowers("vanilla", SMALL_FLOWERS);
		flowers("snow", SMALL_FLOWERS);
		flowers("nether", Blocks.NETHER_WART);
		flowers("wheat", Blocks.WHEAT);
		flowers("cacti", Blocks.CACTUS);
		flowers("end", Blocks.DRAGON_EGG);
		flowers("jungle", Blocks.VINE, Blocks.FERN);
		flowers("mushrooms", Blocks.BROWN_MUSHROOM, Blocks.RED_MUSHROOM);
	}

	/** The blocks that the bees of the allele {@code flowers_<name>} take for a flower. */
	private static void flowers(String name, Block... blocks) {
		Identifier tag = Identifier.parse(FlowerRule.PROVIDERS.get("flowers_" + name).acceptTag());
		CoreData.blockTag(TagKey.create(Registries.BLOCK, tag), blocks);
	}
}
