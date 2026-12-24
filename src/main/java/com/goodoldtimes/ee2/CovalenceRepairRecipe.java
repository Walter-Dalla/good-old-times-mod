package com.goodoldtimes.ee2;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Repairing with covalence dust in the crafting grid: one item of the table, at any damage, and its
 * number of dusts of its grade, anywhere in the grid, give a new item of that kind. As in the
 * original nothing of the old one is kept, enchantments and name included, and an undamaged item
 * is taken too. The table is {@code data/good-old-times/ee2/repair.json}, written by {@code
 * tools/ee2-repair-table.py}; the recipe's JSON has no field but the type.
 */
public class CovalenceRepairRecipe extends CustomRecipe {
	/** The dust that repairs an item, by its id, and how many it takes. */
	public record Row(String dust, int count) {
	}

	/** The table and the match on it, by ids alone: a class of its own because the game's recipe classes only load in a running game. */
	public static final class Table {
		private static final String FILE = "/data/good-old-times/ee2/repair.json";
		private static final Map<String, Row> ROWS = read();

		private Table() {
		}

		/** The rows by item id, in the order of the file. */
		public static Map<String, Row> rows() {
			return ROWS;
		}

		/**
		 * The id of the item repaired by a grid that holds {@code cells}, the number of cells of each
		 * item id; null when it is no repair.
		 */
		public static @Nullable String repaired(Map<String, Integer> cells) {
			if (cells.size() != 2) {
				return null;
			}
			for (Map.Entry<String, Integer> cell : cells.entrySet()) {
				Row row = ROWS.get(cell.getKey());
				if (row != null) {
					return cell.getValue() == 1 && cells.getOrDefault(row.dust, 0) == row.count ? cell.getKey() : null;
				}
			}
			return null;
		}

		private static Map<String, Row> read() {
			try (InputStream stream = Table.class.getResourceAsStream(FILE)) {
				if (stream == null) {
					throw new IllegalStateException("missing " + FILE);
				}
				Map<String, Row> rows = new LinkedHashMap<>();
				JsonObject json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
				for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
					JsonObject row = entry.getValue().getAsJsonObject();
					rows.put(entry.getKey(), new Row("good-old-times:" + row.get("dust").getAsString() + "_covalence_dust", row.get("count").getAsInt()));
				}
				return Collections.unmodifiableMap(rows);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
	}

	public static final CovalenceRepairRecipe INSTANCE = new CovalenceRepairRecipe();
	public static final MapCodec<CovalenceRepairRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
	public static final StreamCodec<RegistryFriendlyByteBuf, CovalenceRepairRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
	public static final RecipeSerializer<CovalenceRepairRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	private static @Nullable String repaired(CraftingInput input) {
		Map<String, Integer> cells = new HashMap<>();
		for (ItemStack stack : input.items()) {
			if (!stack.isEmpty()) {
				cells.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), 1, Integer::sum);
			}
		}
		return Table.repaired(cells);
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return repaired(input) != null;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		String id = repaired(input);
		return id == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)));
	}

	@Override
	public RecipeSerializer<CovalenceRepairRecipe> getSerializer() {
		return SERIALIZER;
	}
}
