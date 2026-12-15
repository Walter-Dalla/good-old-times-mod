package com.goodoldtimes.logisticspipes.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ModuleKindTest {
	@Test
	void hasScreenSet() {
		Set<ModuleKind> expected = EnumSet.of(ModuleKind.ITEM_SINK, ModuleKind.PASSIVE_SUPPLIER,
				ModuleKind.EXTRACTOR, ModuleKind.EXTRACTOR_MK2, ModuleKind.TERMINUS, ModuleKind.PROVIDER);
		Set<ModuleKind> actual = EnumSet.noneOf(ModuleKind.class);
		for (ModuleKind kind : ModuleKind.values()) {
			if (kind.hasScreen()) {
				actual.add(kind);
			}
		}
		assertEquals(expected, actual);
	}

	@Test
	void byIdFindsEveryKind() {
		assertEquals(9, ModuleKind.values().length);
		for (ModuleKind kind : ModuleKind.values()) {
			assertSame(kind, ModuleKind.byId(kind.id()));
		}
	}

	@Test
	void byIdIsNullForAnUnknownId() {
		assertNull(ModuleKind.byId("logistics_module_missing"));
		assertNull(ModuleKind.byId(""));
	}
}
