package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ForestryContainers;
import com.goodoldtimes.forestry.LiquidContainerItem;
import com.goodoldtimes.forestry.factory.LiquidContainers;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** In-world checks of Forestry's containers and cans. */
public class ForestryContainersGameTests {
	/** The five liquids are in the fluid registry and no item is their bucket. */
	@GameTest
	public void newLiquidsAreRegistered(GameTestHelper helper) {
		for (String path : List.of("seed_oil", "apple_juice", "honey", "mead", "milk")) {
			Fluid fluid = BuiltInRegistries.FLUID.getOptional(GoodOldTimes.id(path)).orElse(null);
			check(helper, fluid != null, path + " is no fluid");
			ResourceKey<Item> bucket = fluid.getBucket();
			check(helper, bucket == null || BuiltInRegistries.ITEM.getValue(bucket) == Items.AIR, path + " has the bucket " + bucket);
		}
		helper.succeed();
	}

	/** Every filled item, empty item and liquid of the container table is in its registry (the water bottle is no item id). */
	@GameTest
	public void everyContainerRowIsARegisteredItem(GameTestHelper helper) {
		check(helper, LiquidContainers.ROWS.size() == 32, "rows: " + LiquidContainers.ROWS.size());
		for (LiquidContainers.Row row : LiquidContainers.ROWS) {
			check(helper, row.filled().equals(LiquidContainers.WATER_BOTTLE) || BuiltInRegistries.ITEM.containsKey(Identifier.parse(row.filled())),
					row.filled() + " is no item");
			check(helper, BuiltInRegistries.ITEM.containsKey(Identifier.parse(row.empty())), row.empty() + " is no item");
			check(helper, BuiltInRegistries.FLUID.containsKey(Identifier.parse(row.fluid())), row.fluid() + " is no fluid");
		}
		check(helper, ForestryContainers.all().size() == 29, "cans and capsules: " + ForestryContainers.all().size());
		for (LiquidContainerItem item : ForestryContainers.all()) {
			check(helper, new ItemStack(item).getMaxStackSize() == 64, item + " stacks to " + new ItemStack(item).getMaxStackSize());
		}
		helper.succeed();
	}

	/**
	 * Through the item fluid storage, every filled can and capsule gives exactly one bucket of its
	 * liquid and leaves the empty one, which takes the bucket back; wax takes no lava.
	 */
	@GameTest
	public void canStorageHoldsOneBucket(GameTestHelper helper) {
		for (LiquidContainerItem filled : ForestryContainers.all()) {
			LiquidContainers.Row row = filled.row();
			if (row == null) {
				continue;
			}
			Item empty = BuiltInRegistries.ITEM.getValue(Identifier.parse(row.empty()));
			FluidVariant liquid = FluidVariant.of(BuiltInRegistries.FLUID.getValue(Identifier.parse(row.fluid())));
			SimpleContainer slot = new SimpleContainer(new ItemStack(filled));
			long out = move(slot, liquid, false);
			check(helper, out == FluidConstants.BUCKET && slot.getItem(0).is(empty), row.filled() + " gave " + out + " and left " + slot.getItem(0));
			long in = move(slot, liquid, true);
			check(helper, in == FluidConstants.BUCKET && slot.getItem(0).is(filled), row.empty() + " took " + in + " and became " + slot.getItem(0));
		}
		SimpleContainer wax = new SimpleContainer(new ItemStack(ForestryContainers.WAX_CAPSULE));
		check(helper, move(wax, FluidVariant.of(Fluids.LAVA), true) == 0, "the wax capsule took lava");
		helper.succeed();
	}

	/** Moves up to two buckets into or out of the container in the slot; returns the droplets moved. */
	private static long move(SimpleContainer slot, FluidVariant liquid, boolean insert) {
		Storage<FluidVariant> storage = ContainerItemContext.ofSingleSlot(ContainerStorage.of(slot, null).getSlot(0)).find(FluidStorage.ITEM);
		try (Transaction transaction = Transaction.openOuter()) {
			long moved = insert ? storage.insert(liquid, 2 * FluidConstants.BUCKET, transaction)
					: storage.extract(liquid, 2 * FluidConstants.BUCKET, transaction);
			transaction.commit();
			return moved;
		}
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
