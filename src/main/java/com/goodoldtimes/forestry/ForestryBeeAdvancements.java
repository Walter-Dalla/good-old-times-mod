package com.goodoldtimes.forestry;

import java.util.Map;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The seven advancements of the bees ({@code docs/modpack/forestry-apicultor.md}). The data gives the first,
 * for crafting a scoop; the code gives the others, for picking a bee up from the ground.
 */
public final class ForestryBeeAdvancements {
	/** The first one, parent of the others. */
	public static final String CRAFT_SCOOP = "craft_scoop";
	/** The one criterion of the others, which only {@link #onPickup} meets. */
	public static final String DONE = "done";
	/** The advancement of a bee by her active species; the other species have none. */
	private static final Map<String, String> BY_SPECIES = Map.of("forest", "first_bee", "meadows", "first_bee", "tropical", "tropical_bee",
			"wintry", "wintry_bee", "modest", "modest_bee", "ended", "ended_bee", "valiant", "valiant_bee");

	private ForestryBeeAdvancements() {
	}

	public static Identifier id(String name) {
		return GoodOldTimes.id("forestry/bees/" + name);
	}

	/**
	 * A player touches {@code stack} on the ground and may take it, even if there turns out to be no room for
	 * it. Nothing is given before {@link #CRAFT_SCOOP}, as the original gave no achievement before its parent.
	 */
	static void onPickup(ServerPlayer player, ItemStack stack) {
		BeeData bee = stack.is(ForestryBees.BEES) ? stack.get(ForestryBees.BEE) : null;
		String name = bee == null ? null : BY_SPECIES.get(bee.genome().species());
		if (name == null) {
			return;
		}
		var advancements = player.level().getServer().getAdvancements();
		AdvancementHolder scoop = advancements.get(id(CRAFT_SCOOP));
		AdvancementHolder advancement = advancements.get(id(name));
		if (scoop != null && advancement != null && player.getAdvancements().getOrStartProgress(scoop).isDone()) {
			player.getAdvancements().award(advancement, DONE);
		}
	}
}
