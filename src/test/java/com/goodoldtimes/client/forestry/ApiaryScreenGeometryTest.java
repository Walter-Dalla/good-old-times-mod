package com.goodoldtimes.client.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.client.forestry.FactoryScreenGeometry.Part;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The bar of the apiary against the 1.2.5 one: the numbers stepped in jshell from its draw statements. */
class ApiaryScreenGeometryTest {
	@ParameterizedTest
	@CsvSource({
		"100, 100, 19, 196, 92, 16",
		"90, 100, 21, 196, 94, 14",
		"89, 100, 21, 191, 94, 14",
		"60, 100, 26, 191, 99, 9",
		"59, 100, 26, 186, 99, 9",
		"30, 100, 31, 186, 104, 4",
		"29, 100, 31, 181, 104, 4",
		"7, 100, 34, 181, 107, 1",
		"20, 20, 19, 196, 92, 16",
		"17, 20, 22, 191, 95, 13",
		"3, 20, 33, 181, 106, 2"})
	void theBarHasTheHeightAndTheColourOfTheLifeLeft(int value, int full, int y, int u, int v, int height) {
		assertEquals(new Part(54, y, u, v, 5, height), ApiaryScreenGeometry.bar(value, full));
	}

	@Test
	void thereIsNoBarBelowOnePixelOrWithoutABee() {
		assertEquals(Part.NOTHING, ApiaryScreenGeometry.bar(0, 0));
		assertEquals(Part.NOTHING, ApiaryScreenGeometry.bar(0, 20));
		assertEquals(Part.NOTHING, ApiaryScreenGeometry.bar(6, 100));
		assertEquals(Part.NOTHING, ApiaryScreenGeometry.bar(1, 20));
	}

	@Test
	void aLifeAheadOfItsFullMarkFillsTheBar() {
		assertEquals(new Part(54, 19, 196, 92, 5, 16), ApiaryScreenGeometry.bar(99, 20));
	}
}
