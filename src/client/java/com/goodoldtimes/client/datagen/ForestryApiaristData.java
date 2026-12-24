package com.goodoldtimes.client.datagen;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.forestry.ApiaristChestGeometry;
import com.goodoldtimes.client.forestry.PlanterGeometry;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.BeeEffects;
import com.goodoldtimes.forestry.ForestryApiarist;
import com.goodoldtimes.forestry.ForestryBackpacks;
import com.goodoldtimes.forestry.ForestryBeeAdvancements;
import com.goodoldtimes.forestry.ForestryBeeProducts;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.apiculture.FlowerRule;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.redpower.RedPowerPlants;
import com.google.gson.JsonObject;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricAdvancementProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.advancements.triggers.ImpossibleTrigger;
import net.minecraft.advancements.triggers.RecipeCraftedTrigger;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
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
		CoreData.blockTag(ForestryBackpacks.APIARIST_BAG_TARGETS, ForestryApiarist.CHEST);
		CoreData.itemTag(BeeEffects.APIARIST_ARMOR, ForestryApiarist.armor().toArray(Item[]::new));
		// the game enchants only what is in these
		CoreData.itemTag(ItemTags.HEAD_ARMOR, ForestryApiarist.HELMET);
		CoreData.itemTag(ItemTags.CHEST_ARMOR, ForestryApiarist.CHESTPLATE);
		CoreData.itemTag(ItemTags.LEG_ARMOR, ForestryApiarist.LEGGINGS);
		CoreData.itemTag(ItemTags.FOOT_ARMOR, ForestryApiarist.BOOTS);
		pack.addProvider(Advancements::new);
		pack.addProvider(Equipment::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/** The blocks that the bees of the allele {@code flowers_<name>} take for a flower. */
	private static void flowers(String name, Block... blocks) {
		Identifier tag = Identifier.parse(FlowerRule.PROVIDERS.get("flowers_" + name).acceptTag());
		CoreData.blockTag(TagKey.create(Registries.BLOCK, tag), blocks);
	}

	/** The worn look, {@code assets/good-old-times/equipment/apiarist.json}: one texture for the leggings, one for the rest. */
	static final class Equipment implements DataProvider {
		private final PackOutput.PathProvider paths;

		Equipment(FabricPackOutput output) {
			this.paths = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "equipment");
		}

		@Override
		public CompletableFuture<?> run(CachedOutput cache) {
			Identifier id = ForestryApiarist.ARMOR_ASSET.identifier();
			EquipmentClientInfo look = EquipmentClientInfo.builder()
					.addLayers(EquipmentClientInfo.LayerType.HUMANOID, new EquipmentClientInfo.Layer(id))
					.addLayers(EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS, new EquipmentClientInfo.Layer(id)).build();
			return DataProvider.saveAll(cache, EquipmentClientInfo.CODEC, paths, Map.of(id, look));
		}

		@Override
		public String getName() {
			return "Forestry apiarist equipment assets";
		}
	}

	/** The chest drops itself; the bees spill with the block entity. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(ForestryApiarist.CHEST);
		}

		@Override
		public String getName() {
			return "Forestry apiarist loot";
		}
	}

	/**
	 * In the world the chest is a model with no elements and only the particle, as its renderer draws it; the
	 * item shows the box of {@link ApiaristChestGeometry}.
	 */
	static final class Models extends FabricModelProvider {
		private static final String SHEET = GoodOldTimes.id("block/" + ForestryApiarist.CHEST_ID + "_base").toString();

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier particle = GoodOldTimes.id("block/" + ForestryApiarist.CHEST_ID + "_particle");
			Identifier whole = GoodOldTimes.id("block/" + ForestryApiarist.CHEST_ID);
			generators.modelOutput.accept(particle, Models::particle);
			generators.modelOutput.accept(whole, Models::whole);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(ForestryApiarist.CHEST, BlockModelGenerators.plainVariant(particle)));
			generators.registerSimpleItemModel(ForestryApiarist.CHEST, whole);
		}

		private static JsonObject particle() {
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", SHEET);
			JsonObject model = new JsonObject();
			model.add("textures", textures);
			return model;
		}

		private static JsonObject whole() {
			Map<String, double[]> uvs = new HashMap<>();
			for (PlanterGeometry.Face face : PlanterGeometry.Face.values()) {
				PlanterGeometry.FaceUv uv = ApiaristChestGeometry.itemFace(face);
				uvs.put(name(face), new double[] {across(uv.u0()), down(uv.v0()), across(uv.u1()), down(uv.v1())});
			}
			JsonObject box = BoxModels.element(new int[] {0, 0, 0}, new int[] {16, 16, 16}, BoxModels.faces("#base", "#base", "#base"), uvs, List.of());
			for (PlanterGeometry.Face face : PlanterGeometry.Face.values()) {
				int rotation = ApiaristChestGeometry.itemFace(face).rotation();
				if (rotation != 0) {
					box.getAsJsonObject("faces").getAsJsonObject(name(face)).addProperty("rotation", rotation);
				}
			}
			return BoxModels.model(BoxModels.BLOCK, BoxModels.textures("particle", SHEET, "base", SHEET), List.of(box));
		}

		private static String name(PlanterGeometry.Face face) {
			return face.name().toLowerCase(Locale.ROOT);
		}

		/** A pixel of the sheet, in the 16 units of a model. */
		private static double across(int u) {
			return 16.0 * u / ApiaristChestGeometry.SHEET_WIDTH;
		}

		private static double down(int v) {
			return 16.0 * v / ApiaristChestGeometry.SHEET_HEIGHT;
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			ForestryApiarist.armor().forEach(piece -> generators.generateFlatItem(piece, ModelTemplates.FLAT_ITEM));
		}

		@Override
		public String getName() {
			return "Forestry apiarist models";
		}
	}

	/**
	 * The chest: a chest in the middle, glass over it and honey combs around. The apiarist's bag is made as the
	 * other backpacks, of the apiarist's chest and sticks. The armour is woven silk in the game's armour shapes.
	 */
	static final class Recipes extends FabricRecipeProvider {
		Recipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					shaped(RecipeCategory.MISC, ForestryApiarist.CHEST_ITEM).pattern(" # ").pattern("XYX").pattern("XXX")
							.define('#', Items.GLASS).define('X', ForestryBeeProducts.HONEY_COMB).define('Y', Items.CHEST)
							.unlockedBy("has_honey_comb", has(ForestryBeeProducts.HONEY_COMB))
							.save(output, key(ForestryApiarist.CHEST_ID));
					shaped(RecipeCategory.TOOLS, ForestryBackpacks.APIARIST_BAG).pattern("SWS").pattern("KCK").pattern("SWS")
							.define('S', Items.STRING).define('W', ItemTags.WOOL).define('K', Items.STICK).define('C', ForestryApiarist.CHEST_ITEM)
							.unlockedBy("has_apiarist_chest", has(ForestryApiarist.CHEST_ITEM))
							.save(output, key("apiarist_bag"));
					armor(ForestryApiarist.HELMET, "XXX", "X X");
					armor(ForestryApiarist.CHESTPLATE, "X X", "XXX", "XXX");
					armor(ForestryApiarist.LEGGINGS, "XXX", "X X", "X X");
					armor(ForestryApiarist.BOOTS, "X X", "X X");
				}

				private void armor(Item piece, String... rows) {
					ShapedRecipeBuilder builder = shaped(RecipeCategory.COMBAT, piece);
					for (String row : rows) {
						builder.pattern(row);
					}
					builder.define('X', ForestryBeeProducts.WOVEN_SILK).unlockedBy("has_woven_silk", has(ForestryBeeProducts.WOVEN_SILK))
							.save(output, key(BuiltInRegistries.ITEM.getKey(piece).getPath()));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Forestry apiarist recipes";
		}
	}

	/** The scoop, and under it one for each of six bees, whose icon is the queen. */
	static final class Advancements extends FabricAdvancementProvider {
		Advancements(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generateAdvancement(HolderLookup.Provider registries, Consumer<AdvancementHolder> writer) {
			Holder<Recipe<?>> recipe = Holder.Reference.createStandAlone(owner(registries.lookupOrThrow(Registries.RECIPE)), Recipes.key("scoop"));
			AdvancementHolder scoop = Advancement.Builder.advancement()
					.rootDisplay(ForestryBees.SCOOP, text(ForestryBeeAdvancements.CRAFT_SCOOP, "title"), text(ForestryBeeAdvancements.CRAFT_SCOOP, "description"),
							Identifier.withDefaultNamespace("block/honeycomb_block"), AdvancementType.TASK, true, true, false)
					.addCriterion("crafted", RecipeCraftedTrigger.TriggerInstance.craftedItem(HolderSet.direct(recipe)))
					.build(ForestryBeeAdvancements.id(ForestryBeeAdvancements.CRAFT_SCOOP));
			writer.accept(scoop);
			bee(writer, scoop, "first_bee", "forest", AdvancementType.TASK);
			bee(writer, scoop, "tropical_bee", "tropical", AdvancementType.TASK);
			bee(writer, scoop, "wintry_bee", "wintry", AdvancementType.TASK);
			bee(writer, scoop, "modest_bee", "modest", AdvancementType.TASK);
			bee(writer, scoop, "ended_bee", "ended", AdvancementType.CHALLENGE);
			bee(writer, scoop, "valiant_bee", "valiant", AdvancementType.TASK);
		}

		/**
		 * The registry inside the wrappers of datagen. Another provider writes the recipe, so it is not found here;
		 * a reference to it is only written when it belongs to this registry.
		 */
		private static <T> HolderOwner<T> owner(HolderLookup.RegistryLookup<T> lookup) {
			HolderLookup.RegistryLookup<T> inner = lookup;
			while (inner instanceof HolderLookup.RegistryLookup.Delegate<T> wrapper) {
				inner = wrapper.parent();
			}
			return inner;
		}

		private static void bee(Consumer<AdvancementHolder> writer, AdvancementHolder scoop, String name, String species, AdvancementType type) {
			ItemStackTemplate queen = new ItemStackTemplate(ForestryBees.QUEEN,
					DataComponentPatch.builder().set(ForestryBees.BEE, BeeData.fresh(Genome.template(species))).build());
			writer.accept(Advancement.Builder.advancement().parent(scoop)
					.display(queen, text(name, "title"), text(name, "description"), type, true, true, false)
					.addCriterion(ForestryBeeAdvancements.DONE, CriteriaTriggers.IMPOSSIBLE.createCriterion(new ImpossibleTrigger.TriggerInstance()))
					.build(ForestryBeeAdvancements.id(name)));
		}

		private static Component text(String name, String part) {
			return Component.translatable("advancements.good-old-times.forestry.bees." + name + "." + part);
		}

		@Override
		public String getName() {
			return "Forestry bee advancements";
		}
	}
}
