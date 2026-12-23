package com.goodoldtimes.client.buildcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

/** The automatic crafting table shows the game's crafting table panel, as the 1.2.5 screen did. */
class AutoWorkbenchScreenTest {
	@Test
	void thePanelIsTheGamesAndTheModHasNoCopy() {
		assertEquals("minecraft:textures/gui/container/crafting_table.png", AutoWorkbenchScreen.PANEL);
		assertFalse(Files.exists(Path.of("src/main/resources/assets/good-old-times/textures/gui/container/auto_workbench.png")));
	}
}
