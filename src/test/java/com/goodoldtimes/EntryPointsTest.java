package com.goodoldtimes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the entry points and the four aggregators as text: every recreated mod has its four
 * classes, and each aggregator calls them in the registration order (also the creative-tab order).
 * No game class is loaded.
 */
class EntryPointsTest {
	/** Package and class of the twelve mods after Iron Chests, in registration order (Ee2 last). */
	private static final List<String[]> MODS = List.of(
			new String[] {"ic2", "Ic2"},
			new String[] {"advancedmachines", "AdvancedMachines"},
			new String[] {"compactsolars", "CompactSolars"},
			new String[] {"buildcraft", "BuildCraft"},
			new String[] {"logisticspipes", "LogisticsPipes"},
			new String[] {"forestry", "Forestry"},
			new String[] {"redpower", "RedPower"},
			new String[] {"wirelessredstone", "WirelessRedstone"},
			new String[] {"enderstorage", "EnderStorage"},
			new String[] {"portalgun", "PortalGun"},
			new String[] {"musicbox", "MusicBox"},
			new String[] {"ee2", "Ee2"});

	private static final Path MAIN = Path.of("src/main/java/com/goodoldtimes");
	private static final Path CLIENT = Path.of("src/client/java/com/goodoldtimes/client");
	private static final Path GAMETEST = Path.of("src/gametest/java/com/goodoldtimes/gametest");

	@Test
	void everyModHasItsFourEntryPoints() {
		List<Path> missing = new ArrayList<>();
		for (String[] mod : MODS) {
			String pkg = mod[0];
			String cls = mod[1];
			for (Path file : List.of(
					MAIN.resolve(pkg).resolve(cls + ".java"),
					CLIENT.resolve(pkg).resolve(cls + "Client.java"),
					CLIENT.resolve("datagen").resolve(cls + "Data.java"),
					GAMETEST.resolve(cls + "GameTests.java"))) {
				if (!Files.isRegularFile(file)) {
					missing.add(file);
				}
			}
		}
		if (!Files.isRegularFile(GAMETEST.resolve("CoreGameTests.java"))) {
			missing.add(GAMETEST.resolve("CoreGameTests.java"));
		}
		assertEquals(List.of(), missing);
	}

	@Test
	void serverInitializerCallsTheModsInOrder() throws IOException {
		List<String> calls = new ArrayList<>(List.of("Core.register()", "IronChests.register()"));
		MODS.forEach(mod -> calls.add(mod[1] + ".register()"));
		assertInOrder(MAIN.resolve("GoodOldTimes.java"), calls);
	}

	@Test
	void clientInitializerCallsTheModsInOrder() throws IOException {
		List<String> calls = new ArrayList<>(List.of("IronChestsClient.register()"));
		MODS.forEach(mod -> calls.add(mod[1] + "Client.register()"));
		assertInOrder(CLIENT.resolve("GoodOldTimesClient.java"), calls);
	}

	@Test
	void dataGeneratorCallsTheModsInOrder() throws IOException {
		List<String> calls = new ArrayList<>(List.of("CoreData.addProviders(pack)", "IronChestsData.addProviders(pack)"));
		MODS.forEach(mod -> calls.add(mod[1] + "Data.addProviders(pack)"));
		assertInOrder(CLIENT.resolve("datagen/GoodOldTimesDataGenerator.java"), calls);
	}

	/** IndustrialCraft 2's gametests split by area, listed right after {@code Ic2GameTests}. */
	private static final List<String> IC2_AREA_GAMETESTS = List.of(
			"Ic2ResourceGameTests", "Ic2MaterialGameTests", "Ic2MachineGameTests", "Ic2GeneratorGameTests",
			"Ic2ItemGameTests", "Ic2ToolGameTests", "Ic2ArmorGameTests", "Ic2LaserGameTests",
			"Ic2ExplosiveGameTests", "Ic2MiningGameTests", "Ic2DeviceGameTests", "Ic2TerraformerGameTests",
			"Ic2PersonalGameTests", "Ic2ConstructionGameTests", "Ic2FoamGameTests", "Ic2ReactorGameTests",
			"Ic2CropGameTests", "Ic2BrewingGameTests", "Ic2AdvancementGameTests");

	/** BuildCraft's gametests split by area, listed right after {@code BuildCraftGameTests}. */
	private static final List<String> BUILDCRAFT_AREA_GAMETESTS = List.of(
			"BuildCraftTransportGameTests", "BuildCraftItemPipeGameTests", "BuildCraftFluidPipeGameTests", "BuildCraftPowerPipeGameTests",
			"BuildCraftFactoryGameTests", "BuildCraftFactoryMachineGameTests",
			"BuildCraftMarkGameTests", "BuildCraftFillerGameTests", "BuildCraftBlueprintGameTests", "BuildCraftBuilderGameTests",
			"BuildCraftSiliconGameTests", "BuildCraftGateGameTests");

	/** Forestry's gametests split by area, listed right after {@code ForestryGameTests}. */
	private static final List<String> FORESTRY_AREA_GAMETESTS = List.of("ForestryEnergyGameTests", "ForestryGeneratorGameTests", "ForestryContainersGameTests", "ForestryRecipesGameTests", "ForestryBottlingGameTests", "ForestryBrewingGameTests", "ForestryWorkshopGameTests", "ForestryFarmGameTests", "ForestryPlanterGameTests", "ForestryHarvesterGameTests", "ForestryMillGameTests", "ForestryHiveGameTests", "ForestryApiaryGameTests", "ForestryApiaristGameTests", "ForestryBeeFlowGameTests", "ForestryBackpackGameTests", "ForestryGearGameTests", "ForestryTriggerGameTests");

	/** RedPower's gametests split by area, listed right after {@code RedPowerGameTests}. */
	private static final List<String> REDPOWER_AREA_GAMETESTS = List.of(
			"RedPowerMaterialsGameTests", "RedPowerOresGameTests", "RedPowerStoneGameTests", "RedPowerPlantsGameTests",
			"RedPowerAlloyGameTests", "RedPowerTweaksGameTests", "RedPowerToolsGameTests", "RedPowerPaintGameTests",
			"RedPowerLightingGameTests",
			"RedPowerMicroGameTests", "RedPowerMicroPlaceGameTests", "RedPowerMicroBreakGameTests", "RedPowerMicroBlastGameTests",
			"RedPowerSawGameTests", "RedPowerScrewdriverGameTests", "RedPowerBenchGameTests", "RedPowerHostGameTests",
			"RedPowerHostMoveGameTests", "RedPowerMicroFlowGameTests",
			"RedPowerWireGameTests", "RedPowerWireRedstoneGameTests", "RedPowerVisitGameTests", "RedPowerBorderGameTests", "RedPowerFloorGameTests",
			"RedPowerFaceGameTests",
			"RedPowerGateGameTests", "RedPowerGateClockGameTests", "RedPowerGateNetGameTests", "RedPowerSignalFlowGameTests",
			"RedPowerTubeGameTests", "RedPowerMachineGameTests", "RedPowerSorterGameTests", "RedPowerDeployerGameTests",
			"RedPowerComputerGameTests", "RedPowerDiskGameTests", "RedPowerMachineFlowGameTests", "RedPowerComputerFlowGameTests");

	/** Wireless Redstone's gametests split by area, listed right after {@code WirelessRedstoneGameTests}. */
	private static final List<String> WIRELESS_AREA_GAMETESTS = List.of(
			"WirelessEtherGameTests", "WirelessJamGameTests", "WirelessBoltGameTests", "WirelessItemsGameTests",
			"WirelessFrequencyGameTests", "WirelessRemoteGameTests", "WirelessTriangulatorGameTests", "WirelessSnifferGameTests",
			"WirelessMapGameTests", "WirelessTrackerGameTests", "WirelessRepGameTests", "WirelessFlowGameTests",
			"WirelessPartGameTests");

	/** Logistics Pipes' gametests split by area, listed right after {@code LogisticsPipesGameTests}. */
	private static final List<String> LOGISTICS_AREA_GAMETESTS = List.of(
			"LogisticsNetworkGameTests", "LogisticsKitGameTests", "LogisticsTransportGameTests", "LogisticsRequestGameTests",
			"LogisticsCraftGameTests", "LogisticsSupplyGameTests", "LogisticsChassisGameTests", "LogisticsModuleGameTests",
			"LogisticsFlowGameTests");

	/** Portal Gun's gametests split by area, listed right after {@code PortalGunGameTests}. */
	private static final List<String> PORTALGUN_AREA_GAMETESTS = List.of(
			"PortalGunGrabGameTests", "PortalGunGearGameTests", "PortalGunFixturesGameTests", "PortalGunCheckpointGameTests",
			"PortalGunCubesGameTests", "PortalGunEnergyGameTests", "PortalGunTurretsGameTests", "PortalGunLinksGameTests",
			"PortalGunFlowGameTests");

	/** Equivalent Exchange 2's gametests split by area, listed right after {@code Ee2GameTests}. */
	private static final List<String> EE2_AREA_GAMETESTS = List.of(
			"Ee2EmcGameTests", "Ee2KleinGameTests", "Ee2PowerGameTests", "Ee2TabletGameTests",
			"Ee2StoneGameTests", "Ee2ChestGameTests", "Ee2BagGameTests", "Ee2FlowGameTests",
			"Ee2EnergyGameTests", "Ee2MachineGameTests", "Ee2PedestalGameTests", "Ee2TorchGameTests",
			"Ee2NovaGameTests", "Ee2ToolGameTests", "Ee2ArmorGameTests", "Ee2ElementGameTests",
			"Ee2RingGameTests", "Ee2DeviceGameTests", "Ee2AreaGameTests", "Ee2PedestalEffectGameTests",
			"Ee2FinishFlowGameTests");

	@Test
	void gametestModListsItsClassesInOrder() throws IOException {
		List<String> expected = new ArrayList<>(List.of("CoreGameTests", "CoreCreativeTabGameTests", "IronChestGameTests"));
		MODS.forEach(mod -> expected.add(mod[1] + "GameTests"));
		expected.addAll(expected.indexOf("Ic2GameTests") + 1, IC2_AREA_GAMETESTS);
		expected.addAll(expected.indexOf("BuildCraftGameTests") + 1, BUILDCRAFT_AREA_GAMETESTS);
		expected.addAll(expected.indexOf("ForestryGameTests") + 1, FORESTRY_AREA_GAMETESTS);
		expected.addAll(expected.indexOf("RedPowerGameTests") + 1, REDPOWER_AREA_GAMETESTS);
		expected.addAll(expected.indexOf("WirelessRedstoneGameTests") + 1, WIRELESS_AREA_GAMETESTS);
		expected.addAll(expected.indexOf("LogisticsPipesGameTests") + 1, LOGISTICS_AREA_GAMETESTS);
		expected.addAll(expected.indexOf("PortalGunGameTests") + 1, PORTALGUN_AREA_GAMETESTS);
		expected.addAll(expected.indexOf("Ee2GameTests") + 1, EE2_AREA_GAMETESTS);
		JsonObject json;
		try (Reader reader = Files.newBufferedReader(Path.of("src/gametest/resources/fabric.mod.json"))) {
			json = JsonParser.parseReader(reader).getAsJsonObject();
		}
		List<String> listed = new ArrayList<>();
		for (JsonElement entry : json.getAsJsonObject("entrypoints").getAsJsonArray("fabric-gametest")) {
			listed.add(entry.getAsString());
		}
		assertEquals(expected.stream().map(name -> "com.goodoldtimes.gametest." + name).toList(), listed);
	}

	/**
	 * The loader creates both kinds of gametest class by reflection: one whose only constructor is private
	 * or takes parameters breaks every gametest.
	 */
	@Test
	void everyGametestClassHasAPublicNoArgumentConstructor() throws IOException {
		JsonObject json;
		try (Reader reader = Files.newBufferedReader(Path.of("src/gametest/resources/fabric.mod.json"))) {
			json = JsonParser.parseReader(reader).getAsJsonObject();
		}
		List<String> wrong = new ArrayList<>();
		for (String key : List.of("fabric-gametest", "fabric-client-gametest")) {
			for (JsonElement entry : json.getAsJsonObject("entrypoints").getAsJsonArray(key)) {
				String name = entry.getAsString();
				String source = Files.readString(Path.of("src/gametest/java", name.replace('.', '/') + ".java"));
				String simple = name.substring(name.lastIndexOf('.') + 1);
				// A declaration starts its line, after at most annotations and an access modifier.
				Matcher constructor = Pattern.compile("(?m)^[ \\t]*(?:@\\w+(?:\\([^)\\n]*\\))?\\s+)*"
						+ "(?:(public|protected|private)\\s+)?" + simple + "\\s*\\(([^)]*)\\)").matcher(source);
				boolean declared = false;
				boolean usable = false;
				while (constructor.find()) {
					declared = true;
					usable |= "public".equals(constructor.group(1)) && constructor.group(2).isBlank();
				}
				if (declared && !usable) {
					wrong.add(name);
				}
			}
		}
		assertEquals(List.of(), wrong, "gametest classes without a public no-argument constructor");
	}

	/** Each call appears once in {@code file}, at a position after the previous one. */
	private static void assertInOrder(Path file, List<String> calls) throws IOException {
		String text = Files.readString(file);
		int previous = -1;
		String previousCall = "the start";
		for (String call : calls) {
			Matcher matcher = Pattern.compile("\\b" + Pattern.quote(call)).matcher(text);
			assertTrue(matcher.find(), file + " does not call " + call);
			int position = matcher.start();
			assertTrue(position > previous, file + " calls " + call + " before " + previousCall);
			previous = position;
			previousCall = call;
		}
	}
}
