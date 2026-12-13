package com.goodoldtimes.buildcraft;

import com.goodoldtimes.GoodOldTimes;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Registration of BuildCraft: the gears and the wrench ({@link BuildCraftItems}), the fluids of
 * BuildCraft Energy ({@link BuildCraftFluids}), its engines ({@link BuildCraftEnergy}), the
 * feature type of the oil in the world ({@link OilDepositFeature}), the pipes of BuildCraft
 * Transport ({@link BuildCraftTransport}) and the machines of BuildCraft Factory: the mining
 * machines ({@link BuildCraftFactory}) and the others ({@link BuildCraftFactoryMachines}).
 */
public final class BuildCraft {
	/** The feature type of {@link OilDepositFeature}, {@code good-old-times:oil_deposit}. */
	public static final MapCodec<OilDepositFeature> OIL_DEPOSIT_TYPE = Registry.register(BuiltInRegistries.FEATURE_TYPE,
			GoodOldTimes.id("oil_deposit"), OilDepositFeature.CODEC);

	private BuildCraft() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}. */
	public static void register() {
		BuildCraftItems.register();
		BuildCraftFluids.register();
		BuildCraftEnergy.register();
		BuildCraftTransport.register();
		BuildCraftFactory.register();
		BuildCraftFactoryMachines.register();
	}
}
