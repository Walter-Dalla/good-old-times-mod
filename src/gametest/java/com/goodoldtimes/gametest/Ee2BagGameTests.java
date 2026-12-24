package com.goodoldtimes.gametest;

import java.util.UUID;

import com.goodoldtimes.ee2.AlchemicalStorageGeometry;
import com.goodoldtimes.ee2.AlchemyBagState;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.KleinStarItem;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.Container;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** In-world checks of the alchemy bags of Equivalent Exchange 2. */
public class Ee2BagGameTests {
	private static final int LAST = AlchemicalStorageGeometry.SLOTS - 1;

	@GameTest
	public void eachPlayerAndColourHasItsOwnContent(GameTestHelper helper) {
		AlchemyBagState state = new AlchemyBagState();
		UUID one = new UUID(1, 1);
		UUID other = new UUID(1, 2);
		state.container(one, DyeColor.WHITE).setItem(0, new ItemStack(Items.APPLE, 1));
		state.container(one, DyeColor.BLACK).setItem(0, new ItemStack(Items.APPLE, 2));
		state.container(other, DyeColor.WHITE).setItem(0, new ItemStack(Items.APPLE, 3));
		check(helper, state.isDirty(), "a change does not ask to be saved");
		check(helper, state.container(one, DyeColor.WHITE).getItem(0).getCount() == 1, "the white bag of the first player");
		check(helper, state.container(one, DyeColor.BLACK).getItem(0).getCount() == 2, "the black bag of the first player");
		check(helper, state.container(other, DyeColor.WHITE).getItem(0).getCount() == 3, "the white bag of the second player");
		check(helper, state.container(other, DyeColor.BLACK).isEmpty(), "the black bag of the second player");
		state.container(one, DyeColor.WHITE).clearContent();
		check(helper, state.container(one, DyeColor.WHITE).getItem(0).getCount() == 1, "clearContent emptied the shared content");
		helper.succeed();
	}

	@GameTest
	public void theContentSurvivesSaveAndLoad(GameTestHelper helper) {
		AlchemyBagState state = new AlchemyBagState();
		UUID player = new UUID(7, 9);
		ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_EIN);
		KleinStarItem.setPoints(star, 1234);
		state.container(player, DyeColor.LIGHT_BLUE).setItem(LAST, star.copy());
		state.container(player, DyeColor.LIGHT_BLUE).setItem(0, new ItemStack(Items.APPLE, 64));

		RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		Tag saved = AlchemyBagState.TYPE.codec().encodeStart(ops, state).getOrThrow();
		Container loaded = AlchemyBagState.TYPE.codec().parse(ops, saved).getOrThrow().container(player, DyeColor.LIGHT_BLUE);

		check(helper, saved.toString().contains("light_blue"), "the colour is not saved by its name: " + saved);
		check(helper, ItemStack.matches(loaded.getItem(LAST), star), "slot " + LAST + " holds " + loaded.getItem(LAST));
		check(helper, ItemStack.matches(loaded.getItem(0), new ItemStack(Items.APPLE, 64)), "slot 0 holds " + loaded.getItem(0));
		check(helper, loaded.countItem(Items.APPLE) == 64, "the apples were copied");
		helper.succeed();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}
}
