package com.goodoldtimes.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Stops new uses of {@code isLoaded}, which is false outside the height of the world and not only
 * for a chunk that is not there: a block at the top or the bottom would wait for ever. Reads the
 * source files; no game class is loaded.
 */
class LoadedCheckTest {
	private static final Path SOURCES = Path.of("src/main/java");
	private static final String CALL = "isLoaded(";

	/** The lines that still have the call, by file. A count may only go down. */
	private static final Map<String, Long> KNOWN = Map.ofEntries(
			Map.entry("com/goodoldtimes/buildcraft/AreaProvider.java", 1L),
			Map.entry("com/goodoldtimes/buildcraft/BuilderBlockEntity.java", 1L),
			Map.entry("com/goodoldtimes/buildcraft/BuilderInventory.java", 1L),
			Map.entry("com/goodoldtimes/buildcraft/FactoryMachine.java", 1L),
			Map.entry("com/goodoldtimes/buildcraft/FactoryPumpBlockEntity.java", 3L),
			Map.entry("com/goodoldtimes/buildcraft/FillerBlockEntity.java", 2L),
			Map.entry("com/goodoldtimes/buildcraft/FrameBlock.java", 1L),
			Map.entry("com/goodoldtimes/buildcraft/GateStatements.java", 1L),
			Map.entry("com/goodoldtimes/buildcraft/GenericPipeBlock.java", 1L),
			Map.entry("com/goodoldtimes/buildcraft/LaserBlockEntity.java", 1L),
			Map.entry("com/goodoldtimes/buildcraft/PipeGate.java", 2L),
			Map.entry("com/goodoldtimes/buildcraft/QuarryBlockEntity.java", 2L),
			Map.entry("com/goodoldtimes/buildcraft/TankBlockEntity.java", 2L),
			Map.entry("com/goodoldtimes/ic2/CableBlock.java", 1L),
			Map.entry("com/goodoldtimes/ic2/CropBlockEntity.java", 1L),
			Map.entry("com/goodoldtimes/ic2/CropmatronBlockEntity.java", 1L),
			Map.entry("com/goodoldtimes/ic2/ElectrolyzerBlockEntity.java", 1L),
			Map.entry("com/goodoldtimes/ic2/Ic2Energy.java", 1L),
			Map.entry("com/goodoldtimes/ic2/Ic2Explosives.java", 1L),
			Map.entry("com/goodoldtimes/ic2/RemoteItem.java", 1L),
			Map.entry("com/goodoldtimes/ic2/TerraformerBlockEntity.java", 1L),
			Map.entry("com/goodoldtimes/musicbox/MusicBoxPayloads.java", 1L),
			Map.entry("com/goodoldtimes/portalgun/PortalNetwork.java", 2L),
			Map.entry("com/goodoldtimes/portalgun/PortalProjectileEntity.java", 1L));

	@Test
	void noNewUseOfIsLoaded() throws IOException {
		assertEquals(new TreeMap<>(KNOWN), uses(),
				"use hasChunkAt(pos) to ask whether a neighbour is loaded: isLoaded(pos) is false outside the height of the world. "
						+ "A count of this table may only go down, when a use is converted");
	}

	private static Map<String, Long> uses() throws IOException {
		List<Path> files;
		try (Stream<Path> walk = Files.walk(SOURCES)) {
			files = walk.filter(file -> file.toString().endsWith(".java")).toList();
		}
		Map<String, Long> uses = new TreeMap<>();
		for (Path file : files) {
			long lines = Files.readAllLines(file).stream().filter(line -> line.contains(CALL)).count();
			if (lines > 0) {
				uses.put(SOURCES.relativize(file).toString().replace('\\', '/'), lines);
			}
		}
		return uses;
	}
}
