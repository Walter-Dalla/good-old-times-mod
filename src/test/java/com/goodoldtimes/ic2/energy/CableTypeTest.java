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
}
