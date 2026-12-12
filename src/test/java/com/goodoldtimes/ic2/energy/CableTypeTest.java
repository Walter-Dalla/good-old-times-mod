package com.goodoldtimes.ic2.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Compares {@link CableType} with the cable table of {@code docs/modpack/industrialcraft-2.md}:
 * the document and the enum must not drift apart. No game class is loaded.
 */
class CableTypeTest {
	private static final Path DOC = Path.of("docs/modpack/industrialcraft-2.md");
	private static final String SECTION = "## Cabos";
	private static final String NAMESPACE = "good-old-times:";

	/** The table rows of § Cabos, each as its trimmed cells. */
	private static List<String[]> rows() throws IOException {
		List<String[]> rows = new ArrayList<>();
		boolean inSection = false;
		for (String line : Files.readAllLines(DOC)) {
			if (line.startsWith("## ")) {
				inSection = line.equals(SECTION);
				continue;
			}
			if (inSection && line.startsWith("| ") && line.contains("`" + NAMESPACE)) {
				String[] cells = line.split("\\|");
				String[] trimmed = new String[cells.length - 1];
				for (int i = 1; i < cells.length; i++) {
					trimmed[i - 1] = cells[i].trim();
				}
				rows.add(trimmed);
			}
		}
		return rows;
	}

	@Test
	void theThirteenRowsMatchTheDocument() throws IOException {
		List<String[]> rows = rows();
		CableType[] types = CableType.values();
		assertEquals(13, types.length);
		assertEquals(types.length, rows.size(), "rows of " + SECTION + " in " + DOC);
		for (CableType type : types) {
			String[] row = rows.get(type.ordinal());
			String where = DOC + " " + SECTION + " row " + type.ordinal();
			assertEquals(String.valueOf(type.ordinal()), row[0], where);
			assertEquals("`" + NAMESPACE + type.id() + "`", row[1], where);
			assertEquals(type.loss(), Double.parseDouble(row[2]), where);
			assertEquals(type.insulationAbsorption(), Integer.parseInt(row[3]), where);
			assertEquals(type.conductorBreakdown(), Integer.parseInt(row[4]), where);
			assertEquals(type.thickness(), Integer.parseInt(row[5]), where);
		}
	}

	@Test
	void everyInsulationBreaksAt9001() {
		assertEquals(9001, CableType.INSULATION_BREAKDOWN);
	}

	/**
	 * The cutter's steps by row number of the table (1.95b): more insulation 1 to 0, 2 to 3 to 4,
	 * 5 to 6 to 7 to 8; less insulation the reverse; the other cables have none.
	 */
	@Test
	void insulationStepsFollowTheRowsOfTheTable() {
		int[] more = {-1, 0, 3, 4, -1, 6, 7, 8, -1, -1, -1, -1, -1};
		int[] less = {1, -1, -1, 2, 3, -1, 5, 6, 7, -1, -1, -1, -1};
		CableType[] types = CableType.values();
		for (CableType type : types) {
			CableType up = type.moreInsulation();
			CableType down = type.lessInsulation();
			assertEquals(more[type.ordinal()], up == null ? -1 : up.ordinal(), "more insulation on " + type);
			assertEquals(less[type.ordinal()], down == null ? -1 : down.ordinal(), "less insulation on " + type);
			if (up != null) {
				assertEquals(type, up.lessInsulation(), "stripping " + up + " after insulating " + type);
			}
		}
	}
}
