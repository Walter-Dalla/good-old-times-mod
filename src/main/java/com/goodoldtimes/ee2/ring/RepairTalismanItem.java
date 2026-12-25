package com.goodoldtimes.ee2.ring;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.CovalenceRepairRecipe;
import com.goodoldtimes.ee2.power.PowerPayer;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The Talisman of Repair: anywhere in the inventory it mends what the player carries and wears, one covalence dust for
 * each item and tick, and only what is worn by a whole dust's worth.
 */
public class RepairTalismanItem extends Item {
	private static final List<EquipmentSlot> ARMOUR = List.of(EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD);

	/** The dust an item takes and the wear one of it mends. */
	public record Mending(Item dust, int wear) {
	}

	public RepairTalismanItem(Item.Properties properties) {
		super(properties);
	}

	/** How the talisman mends {@code item}; null when it does not. */
	public static @Nullable Mending mending(Item item) {
		return Table.ROWS.get(item);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
		if (entity instanceof ServerPlayer player) {
			for (ItemStack held : player.getInventory().getNonEquipmentItems()) {
				mend(held, player);
			}
			for (EquipmentSlot worn : ARMOUR) {
				mend(player.getItemBySlot(worn), player);
			}
		}
	}

	private static void mend(ItemStack stack, ServerPlayer player) {
		if (!stack.isDamaged()) {
			return;
		}
		Mending mending = mending(stack.getItem());
		if (mending != null && stack.getDamageValue() >= mending.wear && PowerPayer.payItem(player, mending.dust, 1)) {
			stack.setDamageValue(stack.getDamageValue() - mending.wear);
		}
	}

	/** Read at the first use, in a running game: the wear of the mods' items comes from how much each lasts. */
	private static final class Table {
		/** Written by {@code tools/extract/ee2-repair-charm.py}: what the original's own table has. */
		private static final String FILE = "/data/good-old-times/ee2/repair_charm.json";
		private static final Map<Item, Mending> ROWS = read();

		private static Map<Item, Mending> read() {
			Map<Item, Mending> rows = new HashMap<>();
			try (InputStream stream = RepairTalismanItem.class.getResourceAsStream(FILE)) {
				if (stream == null) {
					throw new IllegalStateException("missing " + FILE);
				}
				JsonObject json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
				json.asMap().forEach((id, value) -> {
					JsonObject row = value.getAsJsonObject();
					rows.put(item(id), new Mending(item(GoodOldTimes.id(row.get("dust").getAsString() + "_covalence_dust").toString()), row.get("wear").getAsInt()));
				});
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			// The items of the recreated mods: as many dusts as in the crafting grid mend the whole item.
			CovalenceRepairRecipe.Table.rows().forEach((id, row) -> {
				Item item = item(id);
				int lasts = new ItemStack(item).getMaxDamage();
				if (lasts > 0) {
					rows.putIfAbsent(item, new Mending(item(row.dust()), Math.ceilDiv(lasts, row.count())));
				}
			});
			return Map.copyOf(rows);
		}

		private static Item item(String id) {
			return BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
		}
	}
}
