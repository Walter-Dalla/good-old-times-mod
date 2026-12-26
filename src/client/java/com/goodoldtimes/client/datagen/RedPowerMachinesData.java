package com.goodoldtimes.client.datagen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.MachineBlock;
import com.goodoldtimes.redpower.MachineKind;
import com.goodoldtimes.redpower.RedPowerMachines;
import com.google.gson.JsonArray;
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
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of RedPower 2's item machines ({@link RedPowerMachines}). */
final class RedPowerMachinesData {
	private RedPowerMachinesData() {
	}

	private static TagKey<Item> itemTag(String id) {
		return TagKey.create(Registries.ITEM, Identifier.parse(id));
	}

	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Advancements::new);
		CoreData.itemTag(itemTag("good-old-times:deployer_blocked"));
	}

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
					shaped(RecipeCategory.REDSTONE, RedPowerMachines.DEPLOYER_ITEM, 1).pattern("SCS").pattern("SPS").pattern("SRS")
							.define('S', Items.COBBLESTONE)
							.define('C', Items.CHEST)
							.define('P', Items.PISTON)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_cobblestone", has(Items.COBBLESTONE))
							.save(output, key("deployer"));
					shaped(RecipeCategory.REDSTONE, RedPowerMachines.BLOCK_BREAKER_ITEM, 1).pattern("SAS").pattern("SPS").pattern("SRS")
							.define('S', Items.COBBLESTONE)
							.define('A', Items.IRON_PICKAXE)
							.define('P', Items.PISTON)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_cobblestone", has(Items.COBBLESTONE))
							.save(output, key("block_breaker"));
					shaped(RecipeCategory.REDSTONE, RedPowerMachines.TRANSPOSER_ITEM, 1).pattern("SSS").pattern("WPW").pattern("SRS")
							.define('S', Items.COBBLESTONE)
							.define('W', itemTag("minecraft:planks"))
							.define('P', Items.PISTON)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_cobblestone", has(Items.COBBLESTONE))
							.save(output, key("transposer"));
					shaped(RecipeCategory.REDSTONE, RedPowerMachines.REDPOWER_FILTER_ITEM, 1).pattern("SSS").pattern("GPG").pattern("SRS")
							.define('S', Items.COBBLESTONE)
							.define('G', Items.GOLD_INGOT)
							.define('P', Items.PISTON)
							.define('R', modItem("red_doped_wafer"))
							.unlockedBy("has_cobblestone", has(Items.COBBLESTONE))
							.save(output, key("redpower_filter"));
					shaped(RecipeCategory.REDSTONE, RedPowerMachines.ITEM_DETECTOR_ITEM, 1).pattern("BTB").pattern("RPR").pattern("WTW")
							.define('B', modItem("brass_ingot"))
							.define('T', modItem("pneumatic_tube"))
							.define('R', modItem("red_doped_wafer"))
							.define('W', itemTag("minecraft:planks"))
							.define('P', itemTag("minecraft:wooden_pressure_plates"))
							.unlockedBy("has_brass_ingot", has(modItem("brass_ingot")))
							.save(output, key("item_detector"));
					shaped(RecipeCategory.REDSTONE, RedPowerMachines.REGULATOR_ITEM, 1).pattern("BCB").pattern("RDR").pattern("WCW")
							.define('B', modItem("brass_ingot"))
							.define('C', RedPowerMachines.BUFFER_CHEST_ITEM)
							.define('R', modItem("red_doped_wafer"))
							.define('D', RedPowerMachines.ITEM_DETECTOR_ITEM)
							.define('W', itemTag("minecraft:planks"))
							.unlockedBy("has_brass_ingot", has(modItem("brass_ingot")))
							.save(output, key("regulator"));
					shaped(RecipeCategory.REDSTONE, RedPowerMachines.EJECTOR_ITEM, 1).pattern("WBW").pattern("WTW").pattern("SRS")
							.define('W', itemTag("minecraft:planks"))
							.define('B', RedPowerMachines.BUFFER_CHEST_ITEM)
							.define('T', RedPowerMachines.TRANSPOSER_ITEM)
							.define('S', Items.COBBLESTONE)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_planks", has(itemTag("minecraft:planks")))
							.save(output, key("ejector"));
					shaped(RecipeCategory.REDSTONE, RedPowerMachines.REDPOWER_RELAY_ITEM, 1).pattern("WBW").pattern("WTW").pattern("SRS")
							.define('W', itemTag("minecraft:planks"))
							.define('B', RedPowerMachines.BUFFER_CHEST_ITEM)
							.define('T', RedPowerMachines.TRANSPOSER_ITEM)
							.define('S', Items.COBBLESTONE)
							.define('R', modItem("red_doped_wafer"))
							.unlockedBy("has_planks", has(itemTag("minecraft:planks")))
							.save(output, key("redpower_relay"));
					shaped(RecipeCategory.REDSTONE, RedPowerMachines.BUFFER_CHEST_ITEM, 1).pattern("BWB").pattern("W W").pattern("BWB")
							.define('B', Items.IRON_BARS)
							.define('W', itemTag("minecraft:planks"))
							.unlockedBy("has_iron_bars", has(Items.IRON_BARS))
							.save(output, key("buffer_chest"));
					shaped(RecipeCategory.REDSTONE, RedPowerMachines.IGNITER_ITEM, 1).pattern("NFN").pattern("SDS").pattern("SRS")
							.define('N', Items.NETHERRACK)
							.define('F', Items.FLINT_AND_STEEL)
							.define('S', Items.COBBLESTONE)
							.define('D', RedPowerMachines.DEPLOYER_ITEM)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_netherrack", has(Items.NETHERRACK))
							.save(output, key("igniter"));
					shaped(RecipeCategory.REDSTONE, RedPowerMachines.ASSEMBLER_ITEM, 1).pattern("BIB").pattern("CDC").pattern("IRI")
							.define('B', modItem("brass_ingot"))
							.define('I', Items.IRON_INGOT)
							.define('C', modItem("bundled_cable"))
							.define('D', RedPowerMachines.DEPLOYER_ITEM)
							.define('R', modItem("red_doped_wafer"))
							.unlockedBy("has_brass_ingot", has(modItem("brass_ingot")))
							.save(output, key("assembler"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower item machines recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(RedPowerMachines.DEPLOYER);
			dropSelf(RedPowerMachines.BLOCK_BREAKER);
			dropSelf(RedPowerMachines.TRANSPOSER);
			dropSelf(RedPowerMachines.REDPOWER_FILTER);
			dropSelf(RedPowerMachines.ITEM_DETECTOR);
			dropSelf(RedPowerMachines.REGULATOR);
			dropSelf(RedPowerMachines.EJECTOR);
			dropSelf(RedPowerMachines.REDPOWER_RELAY);
			dropSelf(RedPowerMachines.BUFFER_CHEST);
			dropSelf(RedPowerMachines.IGNITER);
			dropSelf(RedPowerMachines.ASSEMBLER);
		}

		@Override
		public String getName() {
			return "RedPower item machines loot";
		}
	}

	/**
	 * One cube for all, with four roles of faces, and one model per look of each machine. The textures are
	 * {@code block/redpower/<id>_<role>}, cut as {@code tools/extract/redpower-machine-sprites.py} says; a look with no
	 * sprite of its own for a role shows the one of the machine at rest.
	 */
	static final class Models extends FabricModelProvider {
		private static final Identifier CUBE = GoodOldTimes.id("block/redpower_machine");
		private static final Identifier HELD = GoodOldTimes.id("block/redpower_machine_held");
		private static final String TEXTURES = "/assets/good-old-times/textures/";

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			// The output looks north; on the other four faces the top of the sprite points to the work face.
			generators.modelOutput.accept(CUBE, () -> cube(Map.of(
					"north", face("output", 0), "south", face("work", 0),
					"west", face("sides", 90), "east", face("sides", 270),
					"up", face("caps", 180), "down", face("caps", 0))));
			// In the hand the output looks down.
			generators.modelOutput.accept(HELD, () -> cube(Map.of(
					"down", face("output", 90), "up", face("work", 90),
					"north", face("sides", 0), "south", face("sides", 0),
					"west", face("caps", 0), "east", face("caps", 0))));
			for (MachineKind kind : MachineKind.values()) {
				machine(generators, kind);
			}
		}

		private static void machine(BlockModelGenerators generators, MachineKind kind) {
			Map<Identifier, Map<String, String>> looks = new HashMap<>();
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(kind.block())
					.with(PropertyDispatch.initial(MachineBlock.ACTIVE, MachineBlock.EMITTING).generate((active, emitting) -> {
						boolean gives = emitting && kind.has(MachineKind.Trait.EMITS);
						Map<String, String> textures = textures(kind, active, gives);
						boolean isWorkSeen = active && !textures.equals(textures(kind, false, gives));
						Identifier model = GoodOldTimes.id("block/redpower/" + kind.id() + (gives ? "_emitting" : "") + (isWorkSeen ? "_active" : ""));
						if (looks.put(model, textures) == null) {
							generators.modelOutput.accept(model, () -> textured(CUBE, textures));
						}
						return BlockModelGenerators.plainVariant(model);
					}))
					.with(PropertyDispatch.modify(MachineBlock.FACING)
							.select(Direction.NORTH, BlockModelGenerators.NOP)
							.select(Direction.EAST, BlockModelGenerators.Y_ROT_90)
							.select(Direction.SOUTH, BlockModelGenerators.Y_ROT_180)
							.select(Direction.WEST, BlockModelGenerators.Y_ROT_270)
							.select(Direction.DOWN, BlockModelGenerators.X_ROT_90.then(BlockModelGenerators.Y_ROT_90))
							.select(Direction.UP, BlockModelGenerators.X_ROT_270.then(BlockModelGenerators.Y_ROT_90))));
			Map<String, String> held = textures(kind, false, false);
			if (kind.has(MachineKind.Trait.EMITS)) {
				// The original draws the two pairs the other way round in the hand.
				String sides = held.put("sides", held.get("caps"));
				held.put("caps", sides);
			}
			Identifier item = GoodOldTimes.id("block/redpower/" + kind.id() + "_held");
			generators.modelOutput.accept(item, () -> textured(HELD, held));
			generators.registerSimpleItemModel(kind.block(), item);
		}

		/** The texture of each role in one look. */
		private static Map<String, String> textures(MachineKind kind, boolean active, boolean emitting) {
			Map<String, String> textures = new TreeMap<>();
			for (String role : List.of("output", "work", "sides", "caps")) {
				String texture = "block/redpower/" + kind.id() + "_" + role;
				texture = emitting && exists(texture + "_emitting") ? texture + "_emitting" : texture;
				texture = active && exists(texture + "_active") ? texture + "_active" : texture;
				textures.put(role, GoodOldTimes.id(texture).toString());
			}
			return textures;
		}

		private static boolean exists(String texture) {
			return RedPowerMachinesData.class.getResource(TEXTURES + texture + ".png") != null;
		}

		private static JsonObject textured(Identifier parent, Map<String, String> textures) {
			JsonObject model = new JsonObject();
			model.addProperty("parent", parent.toString());
			JsonObject all = new JsonObject();
			textures.forEach(all::addProperty);
			model.add("textures", all);
			return model;
		}

		private static JsonObject cube(Map<String, JsonObject> faces) {
			JsonObject element = new JsonObject();
			element.add("from", corner(0));
			element.add("to", corner(16));
			JsonObject all = new JsonObject();
			new TreeMap<>(faces).forEach((name, face) -> {
				face.addProperty("cullface", name);
				all.add(name, face);
			});
			element.add("faces", all);
			JsonArray elements = new JsonArray();
			elements.add(element);
			JsonObject model = textured(Identifier.withDefaultNamespace("block/block"), Map.of("particle", "#sides"));
			model.add("elements", elements);
			return model;
		}

		private static JsonArray corner(int at) {
			JsonArray corner = new JsonArray();
			for (int axis = 0; axis < 3; axis++) {
				corner.add(at);
			}
			return corner;
		}

		/** @param turn degrees clockwise, seen from outside */
		private static JsonObject face(String role, int turn) {
			JsonObject face = new JsonObject();
			face.addProperty("texture", "#" + role);
			if (turn != 0) {
				face.addProperty("rotation", turn);
			}
			return face;
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "RedPower item machines models";
		}
	}

	/** Three more of the "RedPower 2" tab, each earned by having the machine. */
	static final class Advancements extends FabricAdvancementProvider {
		Advancements(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generateAdvancement(HolderLookup.Provider registries, Consumer<AdvancementHolder> writer) {
			// Only the id of a parent is written, so an empty holder stands for the root, which RedPowerAlloyData writes.
			AdvancementHolder root = Advancement.Builder.advancement().build(GoodOldTimes.id("redpower/root"));
			for (MachineKind kind : List.of(MachineKind.TRANSPOSER, MachineKind.BLOCK_BREAKER, MachineKind.DEPLOYER)) {
				Item machine = kind.block().asItem();
				String key = "advancements.good-old-times.redpower." + kind.id();
				writer.accept(Advancement.Builder.advancement().parent(root)
						.display(machine, Component.translatable(key + ".title"), Component.translatable(key + ".description"), AdvancementType.TASK, true, true, false)
						.addCriterion("has", InventoryChangeTrigger.TriggerInstance.hasItems(
								ItemPredicate.Builder.item().of(registries.lookupOrThrow(Registries.ITEM), machine)))
						.build(GoodOldTimes.id("redpower/" + kind.id())));
			}
		}

		@Override
		public String getName() {
			return "RedPower machine advancements";
		}
	}
}
