package com.goodoldtimes.client.datagen;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.SelectItemModel;
import net.minecraft.client.renderer.item.properties.select.ComponentContents;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;

/** Data of Portal Gun: the gun's recipes and model, and the portal block's blockstate. */
final class PortalGunData {
	private PortalGunData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
	}

	private static ResourceKey<Recipe<?>> key(String id) {
		return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
	}

	/** The components of a gun of {@code channel} and {@code single} that last fired {@code last}. */
	static DataComponentPatch gun(PortalChannel channel, GunRule.Single single, PortalColour last) {
		return DataComponentPatch.builder().set(PortalGun.CHANNEL, channel).set(PortalGun.SINGLE, single).set(PortalGun.LAST, last).build();
	}

	/** A gun whose components match {@code components}; the components it does not name may hold anything. */
	static Ingredient gunWith(DataComponentPatch components) {
		return DefaultCustomIngredients.components(Ingredient.of(PortalGun.PORTAL_GUN), components);
	}

	/**
	 * The recipes of the original: the plain gun from iron, obsidian, a diamond and an ender pearl;
	 * a plain gun and light blue dye, yellow dye or a raw porkchop give the gun of {@code coop_a},
	 * {@code coop_b} or {@code self} with the same last colour; a single blue and a single orange
	 * gun give a plain gun; the furnace turns a plain gun into the single gun of its last colour.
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
					shaped(RecipeCategory.TOOLS, PortalGun.PORTAL_GUN)
							.pattern("X##").pattern("DC#").pattern("#X#")
							.define('#', Items.IRON_INGOT)
							.define('X', Items.OBSIDIAN)
							.define('D', Items.DIAMOND)
							.define('C', Items.ENDER_PEARL)
							.unlockedBy("has_ender_pearl", has(Items.ENDER_PEARL))
							.save(output, key("portal_gun"));
					Map<PortalChannel, Item> dyes = new EnumMap<>(PortalChannel.class);
					dyes.put(PortalChannel.COOP_A, Items.DYE.pick(DyeColor.LIGHT_BLUE));
					dyes.put(PortalChannel.COOP_B, Items.DYE.pick(DyeColor.YELLOW));
					dyes.put(PortalChannel.SELF, Items.PORKCHOP);
					dyes.forEach((channel, extra) -> {
						for (PortalColour last : PortalColour.values()) {
							shapeless(output, "portal_gun_" + channel.serialName() + "_" + last.serialName(),
									List.of(gunWith(gun(PortalChannel.DEF, GunRule.Single.NONE, last)), Ingredient.of(extra)),
									gun(channel, GunRule.Single.NONE, last));
						}
					});
					shapeless(output, "portal_gun_merged",
							List.of(gunWith(single(GunRule.Single.BLUE)), gunWith(single(GunRule.Single.ORANGE))),
							gun(GunRule.MERGED_CHANNEL, GunRule.Single.NONE, GunRule.MERGED_LAST));
					for (PortalColour last : PortalColour.values()) {
						Ingredient plain = gunWith(gun(PortalChannel.DEF, GunRule.Single.NONE, last));
						ItemStackTemplate result = new ItemStackTemplate(PortalGun.PORTAL_GUN,
								gun(PortalChannel.DEF, GunRule.smelted(last), last));
						// The original gives no experience for this smelting.
						SimpleCookingRecipeBuilder.smelting(plain, RecipeCategory.TOOLS, CookingBookCategory.MISC, PortalGun.PORTAL_GUN, 0.0F, 200)
								.unlockedBy("has_portal_gun", has(PortalGun.PORTAL_GUN))
								.save(new Replacing(output, new SmeltingRecipe(new Recipe.CommonInfo(true),
										new AbstractCookingRecipe.CookingBookInfo(CookingBookCategory.MISC, ""), plain, result, 0.0F, 200)),
										key("portal_gun_single_" + last.serialName()));
					}
				}

				private static DataComponentPatch single(GunRule.Single single) {
					return DataComponentPatch.builder().set(PortalGun.SINGLE, single).build();
				}

				/** A shapeless recipe of {@code ingredients} whose gun result carries {@code components}. */
				private void shapeless(RecipeOutput output, String id, List<Ingredient> ingredients, DataComponentPatch components) {
					ShapelessRecipeBuilder builder = shapeless(RecipeCategory.TOOLS, PortalGun.PORTAL_GUN);
					ingredients.forEach(builder::requires);
					builder.unlockedBy("has_portal_gun", has(PortalGun.PORTAL_GUN))
							.save(new Replacing(output, new ShapelessRecipe(new Recipe.CommonInfo(true),
									new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.EQUIPMENT, ""),
									new ItemStackTemplate(PortalGun.PORTAL_GUN, components), ingredients)), key(id));
				}
			};
		}

		@Override
		public String getName() {
			return "Portal Gun recipes";
		}
	}

	/**
	 * Passes everything through, with the recipe a builder made replaced by {@code recipe} (the
	 * vanilla builders write only a plain result); the builder's unlock advancement is kept.
	 */
	private record Replacing(RecipeOutput output, Recipe<?> recipe) implements RecipeOutput {
		@Override
		public void accept(ResourceKey<Recipe<?>> id, Recipe<?> built, AdvancementHolder advancement) {
			if (built.getClass() != recipe.getClass()) {
				throw new IllegalStateException("the builder made " + built.getClass().getSimpleName() + " for " + id);
			}
			output.accept(id, recipe, advancement);
		}

		@Override
		public Advancement.Builder advancement() {
			return output.advancement();
		}

		@Override
		public <S> HolderGetter<S> lookup(ResourceKey<? extends Registry<? extends S>> registry) {
			return output.lookup(registry);
		}

		/** Deprecated in the game, but abstract: passed through as the rest. */
		@Override
		@SuppressWarnings("deprecation")
		public <S> Stream<Holder.Reference<S>> listContextElements(ResourceKey<? extends Registry<? extends S>> registry) {
			return output.listContextElements(registry);
		}

		@Override
		public Identifier getRecipeIdentifier(Identifier identifier) {
			return output.getRecipeIdentifier(identifier);
		}
	}

	/**
	 * The gun is flat, {@code item/portal_gun_<channel>_<colour>}: picked by its channel, then by the
	 * colour it fired last. The portal block has a blockstate over a model with only a particle
	 * (white stained glass): its renderer draws it.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			TextureMapping particle = TextureMapping.particle(new Material(Identifier.withDefaultNamespace("block/white_stained_glass")));
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(PortalGun.PORTAL,
					BlockModelGenerators.plainVariant(ModelTemplates.PARTICLE_ONLY.create(PortalGun.PORTAL, particle, generators.modelOutput))));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			List<SelectItemModel.SwitchCase<PortalChannel>> channels = new ArrayList<>();
			ItemModel.Unbaked fallback = null;
			for (PortalChannel channel : PortalChannel.values()) {
				List<SelectItemModel.SwitchCase<PortalColour>> colours = new ArrayList<>();
				ItemModel.Unbaked blue = null;
				for (PortalColour colour : PortalColour.values()) {
					Identifier model = generators.createFlatItemModel(PortalGun.PORTAL_GUN,
							"_" + channel.serialName() + "_" + colour.serialName(), ModelTemplates.FLAT_ITEM);
					ItemModel.Unbaked plain = ItemModelUtils.plainModel(model);
					colours.add(ItemModelUtils.when(colour, plain));
					if (colour == PortalColour.BLUE) {
						blue = plain;
					}
				}
				ItemModel.Unbaked byColour = ItemModelUtils.select(new ComponentContents<>(PortalGun.LAST), blue, colours);
				channels.add(ItemModelUtils.when(channel, byColour));
				if (channel == PortalChannel.DEF) {
					fallback = byColour;
				}
			}
			generators.itemModelOutput.accept(PortalGun.PORTAL_GUN,
					ItemModelUtils.select(new ComponentContents<>(PortalGun.CHANNEL), fallback, channels));
		}

		@Override
		public String getName() {
			return "Portal Gun models";
		}
	}
}
