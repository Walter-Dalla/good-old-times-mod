package com.goodoldtimes.client.ic2;

import java.util.List;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Resources;

import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;

import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.level.FoliageColor;

/** Client registration of IndustrialCraft 2: the storage screen, the colour of the rubber leaves,
 * the areas and the block loop sounds. */
public final class Ic2Client {
	private Ic2Client() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	public static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), Ic2.EU_STORAGE_MENU, EuStorageScreen::new);
		BlockColorRegistry.register(List.of(BlockTintSources.constant(FoliageColor.FOLIAGE_BIRCH)), Ic2Resources.RUBBER_LEAVES);
		Ic2MachinesClient.register();
		Ic2GeneratorsClient.register();
		Ic2ItemsClient.register();
		Ic2ExplosivesClient.register();
		Ic2MiningClient.register();
		Ic2PersonalClient.register();
		Ic2ReactorClient.register();
		Ic2CropsClient.register();
		Ic2BlockLoopSounds.register();
	}
}
