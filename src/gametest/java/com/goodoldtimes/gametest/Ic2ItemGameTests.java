package com.goodoldtimes.gametest;

import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** In-world checks of the IndustrialCraft 2 charge and batteries. */
public class Ic2ItemGameTests {
	/** A charge of 1234 goes through the game's stack codec, as a saved world does, and comes back 1234. */
	@GameTest
	public void chargeSurvivesTheStackCodec(GameTestHelper helper) {
		ItemStack battery = new ItemStack(Ic2ElectricItems.RE_BATTERY);
		Ic2Electric.charge(battery, 1234, 1, true, false);
		check(helper, Ic2Electric.charge(battery) == 1234, "charged to " + Ic2Electric.charge(battery));
		RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		Tag saved = ItemStack.CODEC.encodeStart(ops, battery).getOrThrow();
		ItemStack loaded = ItemStack.CODEC.parse(ops, saved).getOrThrow();
		check(helper, loaded.is(Ic2ElectricItems.RE_BATTERY), "loaded " + loaded);
		check(helper, Ic2Electric.charge(loaded) == 1234, "charge after the codec: " + Ic2Electric.charge(loaded));
		check(helper, loaded.getMaxStackSize() == 1, "a charged battery stacks to " + loaded.getMaxStackSize());
		helper.succeed();
	}

	/**
	 * Two charged RE batteries stay in two slots, even with the same charge; two empty ones share a
	 * slot, and a battery emptied after being charged stacks again with a new one.
	 */
	@GameTest
	public void chargedReBatteryDoesNotStack(GameTestHelper helper) {
		SimpleContainer charged = new SimpleContainer(2);
		charged.addItem(Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY));
		ItemStack second = charged.addItem(Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY));
		check(helper, second.isEmpty(), "the second charged battery did not fit: " + second);
		check(helper, charged.getItem(0).getCount() == 1 && charged.getItem(1).getCount() == 1,
				"charged batteries merged: " + charged.getItem(0) + ", " + charged.getItem(1));

		SimpleContainer empty = new SimpleContainer(2);
		empty.addItem(new ItemStack(Ic2ElectricItems.RE_BATTERY));
		empty.addItem(new ItemStack(Ic2ElectricItems.RE_BATTERY));
		check(helper, empty.getItem(0).getCount() == 2 && empty.getItem(1).isEmpty(),
				"empty batteries did not merge: " + empty.getItem(0) + ", " + empty.getItem(1));
		check(helper, empty.getItem(0).getMaxStackSize() == 16, "an empty battery stacks to " + empty.getItem(0).getMaxStackSize());

		ItemStack emptied = Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY);
		Ic2Electric.discharge(emptied, Integer.MAX_VALUE, Integer.MAX_VALUE, true, false);
		check(helper, Ic2Electric.charge(emptied) == 0, "left in the emptied battery: " + Ic2Electric.charge(emptied));
		check(helper, ItemStack.isSameItemSameComponents(emptied, new ItemStack(Ic2ElectricItems.RE_BATTERY)),
				"an emptied battery differs from a new one: " + emptied.getComponentsPatch());
		check(helper, emptied.getMaxStackSize() == 16, "an emptied battery stacks to " + emptied.getMaxStackSize());
		helper.succeed();
	}

	/** A lapotron crystal (tier 3) takes nothing from a tier-2 source and gives nothing to a tier-2 sink. */
	@GameTest
	public void tierAboveTheSourceTakesNothing(GameTestHelper helper) {
		ItemStack crystal = new ItemStack(Ic2ElectricItems.LAPOTRON_CRYSTAL);
		check(helper, Ic2Electric.charge(crystal, 500, 2, false, false) == 0, "a tier-2 source charged the crystal");
		check(helper, Ic2Electric.charge(crystal) == 0, "charge " + Ic2Electric.charge(crystal));
		check(helper, Ic2Electric.charge(crystal, 5000, 3, false, false) == 600, "a tier-3 source moves the transfer limit");
		check(helper, Ic2Electric.discharge(crystal, 500, 2, false, false) == 0, "a tier-2 sink emptied the crystal");
		check(helper, Ic2Electric.charge(crystal) == 600, "charge " + Ic2Electric.charge(crystal));
		helper.succeed();
	}

	/** A stack of two batteries is never charged. */
	@GameTest
	public void aStackOfTwoTakesNothing(GameTestHelper helper) {
		ItemStack two = new ItemStack(Ic2ElectricItems.RE_BATTERY, 2);
		check(helper, Ic2Electric.charge(two, 100, 1, false, false) == 0, "a stack of two was charged");
		check(helper, Ic2Electric.charge(two) == 0, "charge " + Ic2Electric.charge(two));
		helper.succeed();
	}

	/**
	 * A worn piece that provides energy fills the used item before and after the use: an empty RE
	 * battery spends 50 EU and ends full, the worn lapotron crystal pays 10000 + 50. Without a
	 * worn provider, an empty battery cannot spend anything.
	 */
	@GameTest
	public void useFeedsFromAWornProvider(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack worn = Ic2Electric.charged(Ic2ElectricItems.LAPOTRON_CRYSTAL);
		player.setItemSlot(EquipmentSlot.FEET, worn);
		ItemStack battery = new ItemStack(Ic2ElectricItems.RE_BATTERY);
		check(helper, Ic2Electric.use(battery, 50, player), "the use failed");
		check(helper, Ic2Electric.charge(battery) == 10000, "battery " + Ic2Electric.charge(battery));
		check(helper, Ic2Electric.charge(player.getItemBySlot(EquipmentSlot.FEET)) == 1000000 - 10050,
				"worn crystal " + Ic2Electric.charge(player.getItemBySlot(EquipmentSlot.FEET)));

		Player bare = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack empty = new ItemStack(Ic2ElectricItems.RE_BATTERY);
		check(helper, !Ic2Electric.use(empty, 50, bare), "an empty battery spent 50 EU");
		ItemStack some = new ItemStack(Ic2ElectricItems.RE_BATTERY);
		Ic2Electric.charge(some, 40, 1, false, false);
		check(helper, !Ic2Electric.use(some, 50, bare) && Ic2Electric.charge(some) == 40, "a partial use took " + (40 - Ic2Electric.charge(some)));
		helper.succeed();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
