package com.goodoldtimes.client.datagen;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.wirelessredstone.NeedleProperty;
import com.goodoldtimes.client.wirelessredstone.WirelessDevicesClient;
import com.goodoldtimes.wirelessredstone.RemoteItem;
import com.goodoldtimes.wirelessredstone.WirelessDevices;
import com.goodoldtimes.wirelessredstone.WirelessItems;
import com.goodoldtimes.wirelessredstone.ether.NeedleRule;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.renderer.item.EmptyModel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.RangeSelectItemModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the remote and the triangulator: recipes and models. */
final class WirelessDevicesData {
	private WirelessDevicesData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
	}

	/** The recipes of the original. */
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
					shaped(RecipeCategory.REDSTONE, WirelessDevices.REMOTE).pattern("t").pattern("b")
							.define('t', WirelessItems.WIRELESS_TRANSCEIVER).define('b', Items.STONE_BUTTON)
							.unlockedBy("has_wireless_transceiver", has(WirelessItems.WIRELESS_TRANSCEIVER)).save(output, key("wireless_remote"));
					shaped(RecipeCategory.REDSTONE, WirelessDevices.TRIANGULATOR).pattern(" i ").pattern("iti").pattern(" i ")
							.define('i', Items.IRON_INGOT).define('t', WirelessItems.WIRELESS_TRANSCEIVER)
							.unlockedBy("has_wireless_transceiver", has(WirelessItems.WIRELESS_TRANSCEIVER)).save(output, key("wireless_triangulator"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Wireless Redstone devices recipes";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.itemModelOutput.accept(WirelessDevices.REMOTE, ItemModelUtils.conditional(ItemModelUtils.hasComponent(RemoteItem.LIT),
					tinted(generators, "wireless_remote_on", "wireless_remote_tint"), tinted(generators, "wireless_remote", "wireless_remote_tint")));
			generators.itemModelOutput.accept(WirelessDevices.TRIANGULATOR, ItemModelUtils.composite(
					tinted(generators, "wireless_triangulator", "wireless_triangulator_tint"), needle(generators)));
		}

		/** The model {@code item/<texture>}: that texture as it is and {@code tint} over it, in the colour of the frequency. */
		private static ItemModel.Unbaked tinted(ItemModelGenerators generators, String texture, String tint) {
			Identifier model = ModelTemplates.TWO_LAYERED_ITEM.create(item(texture),
					TextureMapping.layered(new Material(item(texture)), new Material(item(tint))), generators.modelOutput);
			return ItemModelUtils.tintedModel(model, ItemModelUtils.constantTint(-1), new WirelessDevicesClient.FrequencyTint());
		}

		/** The drawing of the needle the property says, over the triangulator; nothing when there is no needle. */
		private static ItemModel.Unbaked needle(ItemModelGenerators generators) {
			String name = "wireless_triangulator_needle_";
			List<RangeSelectItemModel.Entry> frames = new ArrayList<>();
			for (int frame = 0; frame < NeedleRule.FRAMES; frame++) {
				Identifier model = ModelTemplates.TWO_LAYERED_ITEM.create(item(name + frame), TextureMapping.layered(
						new Material(item(name + "tip_" + frame)), new Material(item(name + "side_" + frame))), generators.modelOutput);
				frames.add(ItemModelUtils.override(ItemModelUtils.tintedModel(model,
						new WirelessDevicesClient.NeedleTint(true), new WirelessDevicesClient.NeedleTint(false)), frame));
			}
			return ItemModelUtils.rangeSelect(new NeedleProperty(), new EmptyModel.Unbaked(), frames);
		}

		private static Identifier item(String name) {
			return GoodOldTimes.id("item/" + name);
		}

		@Override
		public String getName() {
			return "Wireless Redstone devices models";
		}
	}
}
