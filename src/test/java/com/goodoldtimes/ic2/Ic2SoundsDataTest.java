package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the sound data of IndustrialCraft 2 as plain files: {@code sounds.json},
 * the {@code .ogg} files under {@code sounds/ic2/}, the subtitles in both lang files and the
 * exception recorded in {@code docs/modpack/README.md}. No game class is loaded.
 */
class Ic2SoundsDataTest {
	private static final Path ASSETS = Path.of("src/main/resources/assets/good-old-times");
	private static final Path SOUNDS = ASSETS.resolve("sounds/ic2");
	private static final Path LANG = ASSETS.resolve("lang");
	private static final Path README = Path.of("docs/modpack/README.md");
	private static final String FOLDER = "src/main/resources/assets/good-old-times/sounds/ic2/";
	private static final String PREFIX = "good-old-times:ic2/";
	/** The 25 files of the electric items and the 24 of the machines, generators and devices. */
	private static final int FILES = 49;
	/** The events of the machines, generators and devices, each with one file of the same name. */
	private static final List<String> MACHINE_AND_DEVICE_EVENTS = List.of("macerator_op", "extractor_op", "compressor_op", "recycler_op",
			"interrupt_one", "miner_op", "pump_op", "o_mat",
			"electro_furnace_loop", "tele_charged_loop", "tele_use", "generator_loop", "geothermal_loop", "watermill_loop", "wind_gen_loop", "mass_fab_loop",
			"mass_fab_scrap_solo", "nuclear_reactor_loop", "geiger_low_eu", "geiger_med_eu", "geiger_high_eu", "terraformer_loop", "painter",
			"dynamite_remote");
	/** Events registered for blocks of later work that does not play them yet; the played check skips them. */
	private static final Set<String> NOT_YET_PLAYED = Set.of(
			"MINER_OP",
			"PUMP_OP",
			"O_MAT",
			"TELE_CHARGED_LOOP",
			"TELE_USE",
			"MASS_FAB_LOOP",
			"MASS_FAB_SCRAP_SOLO",
			"NUCLEAR_REACTOR_LOOP",
			"GEIGER_LOW_EU",
			"GEIGER_MED_EU",
			"GEIGER_HIGH_EU",
			"TERRAFORMER_LOOP",
			"PAINTER",
			"DYNAMITE_REMOTE");

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	/** The file names, without extension, that {@code sounds.json} names. */
	private static Set<String> named() throws IOException {
		Set<String> names = new TreeSet<>();
		for (Map.Entry<String, JsonElement> event : read(ASSETS.resolve("sounds.json")).entrySet()) {
			for (JsonElement sound : event.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
				String name = sound.isJsonObject() ? sound.getAsJsonObject().get("name").getAsString() : sound.getAsString();
				assertTrue(name.startsWith(PREFIX), event.getKey() + " names " + name + " outside " + PREFIX);
				names.add(name.substring(PREFIX.length()));
			}
		}
		return names;
	}

	/** The {@code .ogg} files under {@code sounds/ic2/}, without extension. */
	private static Set<String> files() throws IOException {
		try (Stream<Path> list = Files.list(SOUNDS)) {
			return list.map(path -> path.getFileName().toString()).filter(name -> name.endsWith(".ogg"))
					.map(name -> name.substring(0, name.length() - ".ogg".length())).collect(Collectors.toCollection(TreeSet::new));
		}
	}

	@Test
	void everyNamedFileExists() throws IOException {
		Set<String> files = files();
		for (String name : named()) {
			assertTrue(files.contains(name), "sounds.json names " + name + ", missing under " + SOUNDS);
		}
	}

	@Test
	void everyFileIsNamed() throws IOException {
		Set<String> named = named();
		for (String file : files()) {
			assertTrue(named.contains(file), file + ".ogg is named by no event of sounds.json");
		}
	}

	@Test
	void theFolderHoldsExactlyTheChosenFiles() throws IOException {
		try (Stream<Path> list = Files.list(SOUNDS)) {
			assertEquals(FILES, list.count());
		}
		assertEquals(FILES, files().size());
	}

	@Test
	void everyEventHasItsSubtitleInBothLanguages() throws IOException {
		JsonObject english = read(LANG.resolve("en_us.json"));
		JsonObject portuguese = read(LANG.resolve("pt_br.json"));
		for (Map.Entry<String, JsonElement> event : read(ASSETS.resolve("sounds.json")).entrySet()) {
			JsonElement subtitle = event.getValue().getAsJsonObject().get("subtitle");
			assertNotNull(subtitle, event.getKey() + " has no subtitle");
			String key = subtitle.getAsString();
			assertEquals("subtitles.good-old-times." + event.getKey(), key);
			assertTrue(english.has(key), "en_us lacks " + key);
			assertTrue(portuguese.has(key), "pt_br lacks " + key);
		}
	}

	@Test
	void everyEventIsRegisteredByIc2Sounds() throws IOException {
		String source = Files.readString(Path.of("src/main/java/com/goodoldtimes/ic2/Ic2Sounds.java"));
		Set<String> registered = new TreeSet<>();
		Matcher matcher = Pattern.compile("register\\(\"([a-z0-9_]+)\"\\)").matcher(source);
		while (matcher.find()) {
			registered.add("ic2." + matcher.group(1));
		}
		assertEquals(new TreeSet<>(read(ASSETS.resolve("sounds.json")).keySet()), registered);
	}

	@Test
	void everyEventIsPlayedSomewhere() throws IOException {
		Path own = Path.of("src/main/java/com/goodoldtimes/ic2/Ic2Sounds.java");
		Set<String> constants = new TreeSet<>();
		String ownSource = Files.readString(own);
		Matcher matcher = Pattern.compile("public static final SoundEvent ([A-Z0-9_]+) = register").matcher(ownSource);
		while (matcher.find()) {
			constants.add(matcher.group(1));
		}
		StringBuilder code = new StringBuilder();
		// Inside Ic2Sounds a use outside the declaration lines counts: the block loops are registered there.
		for (String line : ownSource.split("\n")) {
			if (!line.contains("public static final SoundEvent")) {
				code.append(line).append('\n');
			}
		}
		for (Path root : new Path[] {Path.of("src/main/java"), Path.of("src/client/java")}) {
			try (Stream<Path> walk = Files.walk(root)) {
				for (Path file : walk.filter(path -> path.toString().endsWith(".java") && !path.equals(own)).toList()) {
					code.append(Files.readString(file)).append('\n');
				}
			}
		}
		for (String constant : constants) {
			if (NOT_YET_PLAYED.contains(constant)) {
				continue;
			}
			assertTrue(Pattern.compile("Ic2Sounds\\." + constant + "\\b").matcher(code).find(), "no class plays Ic2Sounds." + constant);
		}
	}

	@Test
	void machineAndDeviceSoundsAreRegistered() throws IOException {
		JsonObject sounds = read(ASSETS.resolve("sounds.json"));
		JsonObject english = read(LANG.resolve("en_us.json"));
		JsonObject portuguese = read(LANG.resolve("pt_br.json"));
		String source = Files.readString(Path.of("src/main/java/com/goodoldtimes/ic2/Ic2Sounds.java"));
		assertEquals(24, MACHINE_AND_DEVICE_EVENTS.size());
		for (String name : MACHINE_AND_DEVICE_EVENTS) {
			String event = "ic2." + name;
			assertTrue(source.contains("public static final SoundEvent " + name.toUpperCase(java.util.Locale.ROOT) + " = register(\"" + name + "\")"),
					"Ic2Sounds does not register " + event);
			assertTrue(sounds.has(event), "sounds.json lacks " + event);
			assertEquals(PREFIX + name, sounds.getAsJsonObject(event).getAsJsonArray("sounds").get(0).getAsString());
			assertTrue(Files.isRegularFile(SOUNDS.resolve(name + ".ogg")), "missing " + name + ".ogg");
			String subtitle = "subtitles.good-old-times." + event;
			assertTrue(english.has(subtitle), "en_us lacks " + subtitle);
			assertTrue(portuguese.has(subtitle), "pt_br lacks " + subtitle);
		}
	}

	/** The block of each {@code blockLoop(...)} call in Ic2Sounds, in source order. */
	private static List<String> loopedBlocks() throws IOException {
		String source = Files.readString(Path.of("src/main/java/com/goodoldtimes/ic2/Ic2Sounds.java"));
		List<String> blocks = new java.util.ArrayList<>();
		Matcher matcher = Pattern.compile("(?m)^\\s*blockLoop\\(((?:[^,()]|\\([^()]*\\))+),").matcher(source);
		while (matcher.find()) {
			blocks.add(matcher.group(1));
		}
		return blocks;
	}

	@Test
	void blockLoopRegistryKeepsOneEntryPerBlock() throws IOException {
		Ic2Sounds.Loops<String, String> loops = new Ic2Sounds.Loops<>();
		loops.put("macerator", "macerator_op");
		loops.put("compressor", "compressor_op");
		assertThrows(IllegalArgumentException.class, () -> loops.put("macerator", "extractor_op"));
		assertEquals(2, loops.size());
		assertEquals("macerator_op", loops.get("macerator"));
		assertNull(loops.get("extractor"));

		List<String> blocks = loopedBlocks();
		assertEquals(new TreeSet<>(blocks).size(), blocks.size(), "a block has two blockLoop lines: " + blocks);
	}

	/** The {@code blockLoop(...)} lines of Ic2Sounds, whitespace collapsed. */
	private static List<String> blockLoopLines() throws IOException {
		List<String> lines = new java.util.ArrayList<>();
		for (String line : Files.readString(Path.of("src/main/java/com/goodoldtimes/ic2/Ic2Sounds.java")).split("\n")) {
			if (line.strip().startsWith("blockLoop(")) {
				lines.add(line.strip().replaceAll("\\s+", " "));
			}
		}
		return lines;
	}

	/** The {@code blockOperation(...)} lines of Ic2Sounds, whitespace collapsed. */
	private static List<String> blockOperationLines() throws IOException {
		List<String> lines = new java.util.ArrayList<>();
		for (String line : Files.readString(Path.of("src/main/java/com/goodoldtimes/ic2/Ic2Sounds.java")).split("\n")) {
			if (line.strip().startsWith("blockOperation(")) {
				lines.add(line.strip().replaceAll("\\s+", " "));
			}
		}
		return lines;
	}

	/**
	 * The merged machines sound as in 1.95b: the four processing machines play their operation file
	 * once per operation with the interrupt sound on a cut, the electric furnace only its file, and
	 * the iron furnace, the induction furnace and the electrolyzer nothing. The electric machine's
	 * block entity sends the three operation events.
	 */
	@Test
	void everyMergedMachineHasItsLoop() throws IOException {
		List<String> lines = blockOperationLines();
		Map<String, String> interrupted = Map.of("MACERATOR", "MACERATOR_OP", "EXTRACTOR", "EXTRACTOR_OP", "COMPRESSOR", "COMPRESSOR_OP",
				"RECYCLER", "RECYCLER_OP");
		for (Map.Entry<String, String> machine : interrupted.entrySet()) {
			String line = "blockOperation(Ic2Machines.electricBlock(MachineKind." + machine.getKey() + "), Ic2Sounds." + machine.getValue()
					+ ", Ic2Sounds.INTERRUPT_ONE);";
			assertTrue(lines.contains(line), "Ic2Sounds lacks " + line);
		}
		String furnace = "blockOperation(Ic2Machines.electricBlock(MachineKind.ELECTRIC_FURNACE), Ic2Sounds.ELECTRO_FURNACE_LOOP, null);";
		assertTrue(lines.contains(furnace), "Ic2Sounds lacks " + furnace);
		assertEquals(5, lines.size(), "one operation sound per electric machine: " + lines);
		List<String> all = new java.util.ArrayList<>(lines);
		all.addAll(blockLoopLines());
		for (String silent : List.of("IRON_FURNACE", "INDUCTION_FURNACE", "ELECTROLYZER")) {
			assertTrue(all.stream().noneMatch(line -> line.contains("Ic2Machines." + silent + ")") || line.contains("Ic2Machines." + silent + ",")),
					silent + " is silent in 1.95b");
		}
		String machine = Files.readString(Path.of("src/main/java/com/goodoldtimes/ic2/ElectricMachineBlockEntity.java"));
		for (String event : List.of("OPERATION_START", "OPERATION_INTERRUPT", "OPERATION_END")) {
			assertTrue(machine.contains("Ic2Sounds.operation(level, worldPosition, Ic2Sounds." + event + ")"), "no " + event + " sent");
		}
		assertTrue(machine.contains("Ic2Sounds.operationEvent("), "the block entity does not pass the events on");
	}

	@Test
	void everyGeneratorWithASoundHasItsLoop() throws IOException {
		List<String> lines = blockLoopLines();
		Map<String, String> expected = Map.of("GENERATOR", "GENERATOR_LOOP", "GEOTHERMAL", "GEOTHERMAL_LOOP", "WATER_MILL", "WATERMILL_LOOP",
				"WIND_MILL", "WIND_GEN_LOOP");
		for (Map.Entry<String, String> generator : expected.entrySet()) {
			String line = "blockLoop(Ic2Generators.block(GeneratorKind." + generator.getKey() + "), Ic2Sounds." + generator.getValue() + ");";
			assertTrue(lines.contains(line), "Ic2Sounds lacks " + line);
		}
		assertTrue(lines.stream().noneMatch(line -> line.contains("GeneratorKind.SOLAR_PANEL")), "the solar panel is silent");
	}

	@Test
	void readmeRecordsTheException() throws IOException {
		assertTrue(Files.readString(README).contains(FOLDER), "README does not cite " + FOLDER);
	}
}
