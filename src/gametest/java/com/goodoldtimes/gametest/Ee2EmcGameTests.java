package com.goodoldtimes.gametest;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.EmcTable;
import com.goodoldtimes.ee2.KleinStarItem;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** In-world checks of what gives an item its EMC value of Equivalent Exchange 2. */
public class Ee2EmcGameTests {
	private static final String TABLE = "/data/good-old-times/ee2/emc.json";

	@GameTest
	public void aStackIsWorthOneOfItsItems(GameTestHelper helper) {
		helper.assertValueEqual(Ee2Emc.of(new ItemStack(Items.IRON_INGOT)), 256, "iron ingot");
		helper.assertValueEqual(Ee2Emc.of(new ItemStack(Items.IRON_INGOT, 64)), 256, "one ingot of 64");
		helper.assertValueEqual(Ee2Emc.of(ItemStack.EMPTY), 0, "empty stack");
		helper.assertValueEqual(Ee2Emc.of(new ItemStack(Items.EMERALD)), 0, "item without an entry");
		helper.succeed();
	}

	@GameTest
	public void aWornToolIsWorthWhatIsLeftOfIt(GameTestHelper helper) {
		ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
		int base = EmcTable.get().base("minecraft:diamond_pickaxe");
		helper.assertValueEqual(Ee2Emc.of(pickaxe), base, "new pickaxe");
		int max = pickaxe.getMaxDamage();
		pickaxe.setDamageValue(max / 2);
		int worn = Ee2Emc.of(pickaxe);
		helper.assertValueEqual(worn, EmcTable.worn(base, max / 2, max), "half worn pickaxe");
		helper.assertTrue(worn > 0 && worn < base, "a half worn pickaxe is worth " + worn + " of " + base);
		helper.succeed();
	}

	/** Only a Klein star has a capacity: points put on another item by a command do not change its value. */
	@GameTest
	public void pointsOnAnotherItemMeanNothing(GameTestHelper helper) {
		ItemStack ingot = new ItemStack(Items.IRON_INGOT);
		ingot.set(Ee2Components.KLEIN_POINTS, 1000L);
		helper.assertValueEqual(Ee2Emc.of(ingot), 256, "ingot with points");
		helper.succeed();
	}

	/** A star is told by its id: empty, it carries no component and is worth its whole base. */
	@GameTest
	public void anEmptyStarIsAStarWorthItsBase(GameTestHelper helper) {
		helper.assertValueEqual(Ee2Emc.kleinCapacity("good-old-times:klein_star_ein"), 50000L, "capacity of the Ein");
		helper.assertValueEqual(Ee2Emc.kleinCapacity("good-old-times:klein_star_omega"), 51200000L, "capacity of the Omega");
		helper.assertValueEqual(Ee2Emc.kleinCapacity("minecraft:iron_ingot"), 0L, "capacity of an ingot");
		helper.assertValueEqual(Ee2Emc.of("good-old-times:klein_star_ein", 0, 0, 0), 24576, "empty Ein");
		helper.assertValueEqual(Ee2Emc.of("good-old-times:klein_star_ein", 50, 0, 0), 24, "Ein with 50 points");
		helper.succeed();
	}

	/** The tooltip shows what a charged star holds, and the value of an empty one. */
	@GameTest
	public void aRealStarIsWorthItsCharge(GameTestHelper helper) {
		assertStar(helper, Ee2Klein.KLEIN_STAR_EIN, 0, 24576, 24576);
		assertStar(helper, Ee2Klein.KLEIN_STAR_EIN, 49, 0, 0);
		assertStar(helper, Ee2Klein.KLEIN_STAR_EIN, 50, 24, 50);
		assertStar(helper, Ee2Klein.KLEIN_STAR_EIN, 25_000, 12275, 25_000);
		assertStar(helper, Ee2Klein.KLEIN_STAR_EIN, 50_000, 24551, 50_000);
		assertStar(helper, Ee2Klein.KLEIN_STAR_OMEGA, 25_600_000, 12570342, 25_600_000);
		helper.succeed();
	}

	private static void assertStar(GameTestHelper helper, KleinStarItem star, long points, int value, long tooltip) {
		ItemStack stack = new ItemStack(star);
		KleinStarItem.setPoints(stack, points);
		String name = star + " with " + points + " points: ";
		helper.assertValueEqual(Ee2Emc.of(stack), value, name + "value");
		helper.assertValueEqual(Ee2Emc.kleinPoints(stack), points, name + "points");
		helper.assertValueEqual(Ee2Emc.tooltipValue(stack), tooltip, name + "tooltip");
	}

	/** Every star's id is in the table of capacities, with the capacity of its level. */
	@GameTest
	public void everyStarIsKnownByItsId(GameTestHelper helper) {
		for (KleinStarItem star : Ee2Klein.KLEIN_STARS) {
			helper.assertValueEqual(Ee2Emc.kleinCapacity(BuiltInRegistries.ITEM.getKey(star).toString()), star.capacity(), "capacity of " + star);
		}
		helper.succeed();
	}

	@GameTest
	public void theTagTellsFuelFromMatter(GameTestHelper helper) {
		helper.assertTrue(Ee2Emc.isFuel(new ItemStack(Items.CHARCOAL)), "charcoal is fuel");
		helper.assertFalse(Ee2Emc.isFuel(new ItemStack(Items.IRON_INGOT)), "an iron ingot is matter");
		helper.succeed();
	}

	/** The original prints the value of one item, never a total, and a charged Klein star's points instead of its value. */
	@GameTest
	public void theTooltipShowsTheValueOfOneItem(GameTestHelper helper) {
		helper.assertValueEqual(Ee2Emc.tooltipValue(new ItemStack(Items.IRON_INGOT)), 256L, "one ingot");
		helper.assertValueEqual(Ee2Emc.tooltipValue(new ItemStack(Items.IRON_INGOT, 64)), 256L, "64 ingots");
		helper.assertValueEqual(Ee2Emc.tooltipValue(new ItemStack(Items.EMERALD)), 0L, "item without a value");
		helper.assertValueEqual(Ee2Emc.tooltipValue(24576, 0), 24576L, "empty Ein");
		helper.assertValueEqual(Ee2Emc.tooltipValue(24551, 50000), 50000L, "full Ein");
		helper.assertValueEqual(Ee2Emc.tooltipValue(0, 49), 0L, "Ein with 49 points, worth 0");
		helper.succeed();
	}

	@GameTest
	public void everyGameItemOfTheTableExists(GameTestHelper helper) throws IOException {
		List<String> missing = new ArrayList<>();
		int read = 0;
		try (InputStream stream = EmcTable.class.getResourceAsStream(TABLE)) {
			JsonObject table = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
			for (String id : table.keySet()) {
				if (id.startsWith("minecraft:")) {
					read++;
					if (!BuiltInRegistries.ITEM.containsKey(Identifier.parse(id))) {
						missing.add(id);
					}
				}
			}
		}
		helper.assertTrue(read > 0, "the table names no game item");
		helper.assertTrue(missing.isEmpty(), "not registered: " + missing);
		helper.succeed();
	}
}
