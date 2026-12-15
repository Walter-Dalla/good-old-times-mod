package com.goodoldtimes.forestry;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.forestry.factory.LiquidContainers;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.EmptyItemFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.FullItemFluidStorage;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;

/**
 * Forestry's can, wax capsule and refractory capsule, empty and filled: one filled item for each row
 * of {@link LiquidContainers} that is no bucket, under the id the row gives. All stack to 64. Called
 * from {@link Forestry#register()}.
 */
public final class ForestryContainers {
	private static final List<LiquidContainerItem> REGISTERED = new ArrayList<>();

	/** The can: takes every liquid of the table. */
	public static final LiquidContainerItem CAN = withFilledForms("forestry_can");
	/** The wax capsule: every liquid but lava. */
	public static final LiquidContainerItem WAX_CAPSULE = withFilledForms("wax_capsule");
	/** The refractory capsule: the same liquids as the can. */
	public static final LiquidContainerItem REFRACTORY_CAPSULE = withFilledForms("refractory_capsule");

	private ForestryContainers() {
	}

	/** Registers the empty container, then its filled forms in the order of the table. */
	private static LiquidContainerItem withFilledForms(String path) {
		LiquidContainerItem empty = item(path, null);
		String id = GoodOldTimes.id(path).toString();
		for (LiquidContainers.Row row : LiquidContainers.ROWS) {
			if (row.empty().equals(id)) {
				item(Identifier.parse(row.filled()).getPath(), row);
			}
		}
		return empty;
	}

	private static LiquidContainerItem item(String path, LiquidContainers.@Nullable Row row) {
		LiquidContainerItem item = CoreItems.register(path, properties -> new LiquidContainerItem(row, properties), new Item.Properties());
		REGISTERED.add(item);
		return item;
	}

	static void register() {
		for (LiquidContainerItem item : REGISTERED) {
			if (item.row() != null) {
				storages(item, item.row());
			}
		}
		CoreCreativeTab.add(REGISTERED.toArray(ItemLike[]::new));
	}

	/**
	 * For the pipes and tanks of other mods: one bucket of the liquid inside the filled item, and the
	 * empty one takes one bucket of it.
	 */
	private static void storages(Item filled, LiquidContainers.Row row) {
		Item empty = BuiltInRegistries.ITEM.getValue(Identifier.parse(row.empty()));
		Fluid fluid = BuiltInRegistries.FLUID.getOptional(Identifier.parse(row.fluid())).orElseThrow();
		FluidStorage.combinedItemApiProvider(filled).register(context ->
				new FullItemFluidStorage(context, empty, FluidVariant.of(fluid), FluidConstants.BUCKET));
		FluidStorage.combinedItemApiProvider(empty).register(context ->
				new EmptyItemFluidStorage(context, filled, fluid, FluidConstants.BUCKET));
	}

	/** Every can and capsule: each empty one followed by its filled forms. */
	public static List<LiquidContainerItem> all() {
		return List.copyOf(REGISTERED);
	}

	/** The filled form of an empty can or capsule for this liquid, or null when it does not take it. */
	public static @Nullable Item filled(Item empty, Fluid fluid) {
		LiquidContainers.Row row = LiquidContainers.byEmpty(BuiltInRegistries.ITEM.getKey(empty).toString(),
				BuiltInRegistries.FLUID.getKey(fluid).toString());
		return row == null ? null : BuiltInRegistries.ITEM.getValue(Identifier.parse(row.filled()));
	}
}
