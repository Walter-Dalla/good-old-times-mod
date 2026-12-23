package com.goodoldtimes.client.datagen;

import com.goodoldtimes.GoodOldTimes;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;

/** Writes the machine recipes of the tables of {@code tools/gen-simple.py}, each given as the JSON of its type. */
final class TableRecipes {
	private TableRecipes() {
	}

	/**
	 * Writes {@code good-old-times:<type>/<id>}, with no advancement.
	 *
	 * @param type path of a recipe type of the mod, as {@code macerating}
	 * @param json the fields of the recipe file, without {@code type}
	 * @throws IllegalStateException naming the recipe, when the type does not read the JSON
	 */
	static void accept(RecipeOutput output, HolderLookup.Provider registries, String type, String id, String json) {
		String path = type + "/" + id;
		JsonObject fields = JsonParser.parseString(json).getAsJsonObject();
		fields.addProperty("type", GoodOldTimes.id(type).toString());
		Recipe<?> recipe = Recipe.DIRECT_CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), fields)
				.getOrThrow(error -> new IllegalStateException("recipe " + path + ": " + error));
		output.accept(ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(path)), recipe, null);
	}
}
