package com.goodoldtimes.redpower.micro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.redpower.micro.MicroMaterials.Material;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The table of materials: {@code tools/extract/redpower-covers.py --check} compares it with the original. */
class MicroMaterialsTest {
	private static String block(String material) {
		return MicroMaterials.byId(material).block();
	}

	@Test
	void thereAre59MaterialsWithAnIdAndABlockEach() {
		List<Material> all = MicroMaterials.all();
		assertEquals(59, all.size());
		assertEquals(59, new HashSet<>(all.stream().map(Material::id).toList()).size());
		assertEquals(59, new HashSet<>(all.stream().map(Material::block).toList()).size());
	}

	@Test
	void theHardnessIsTheLevelOfASaw() {
		for (Material material : MicroMaterials.all()) {
			assertTrue(material.hardness() >= 0 && material.hardness() <= 2, material.id());
		}
		assertEquals(0, MicroMaterials.byId("planks").hardness());
		assertEquals(1, MicroMaterials.byId("stone").hardness());
		assertEquals(2, MicroMaterials.byId("obsidian").hardness());
	}

	@Test
	void onlyGlassIsTransparent() {
		assertEquals(List.of("glass"), MicroMaterials.all().stream().filter(Material::transparent).map(Material::id).toList());
	}

	@Test
	void aMaterialIsFoundByItsId() {
		for (Material material : MicroMaterials.all()) {
			assertEquals(material, MicroMaterials.byId(material.id()));
		}
		assertNull(MicroMaterials.byId("cherry_planks"));
	}

	/** An id of 1.2.5 whose name today means another block, or that is several blocks today. */
	@Test
	void theOldBlocksAreTheRightOnesOfToday() {
		assertEquals("minecraft:carved_pumpkin", block("pumpkin"));
		assertEquals("minecraft:snow_block", block("snow"));
		assertEquals("minecraft:smooth_stone", block("slab"));
		assertEquals("minecraft:chiseled_sandstone", block("sandstone1"));
		assertEquals("minecraft:cut_sandstone", block("sandstone2"));
		assertEquals("minecraft:mossy_stone_bricks", block("stonebrick1"));
		assertEquals("minecraft:cracked_stone_bricks", block("stonebrick2"));
		assertEquals("minecraft:chiseled_stone_bricks", block("stonebrick3"));
		assertEquals("minecraft:light_gray_wool", block("light_gray_wool"));
		assertEquals("good-old-times:rubber_wood", block("rplog"));
	}

	/** Every block has a blockstate file, the game's and ours. */
	@Test
	void everyBlockExists() {
		for (Material material : MicroMaterials.all()) {
			String[] id = material.block().split(":");
			String file = "assets/" + id[0] + "/blockstates/" + id[1] + ".json";
			assertNotNull(MicroMaterials.class.getClassLoader().getResource(file), file);
		}
	}
}
