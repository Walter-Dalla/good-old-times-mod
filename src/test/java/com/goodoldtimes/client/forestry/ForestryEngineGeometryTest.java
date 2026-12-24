package com.goodoldtimes.client.forestry;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import com.goodoldtimes.client.core.SheetPixels;
import com.goodoldtimes.client.forestry.ForestryEngineGeometry.Box;
import com.goodoldtimes.client.forestry.ForestryEngineGeometry.Facing;
import com.goodoldtimes.client.forestry.ForestryEngineGeometry.Part;
import com.goodoldtimes.forestry.energy.HeatStage;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import org.junit.jupiter.api.Test;

/**
 * The Forestry engine's moving parts against the 1.2.5 renderer, the expected numbers stepped
 * from its stroke, bellows and piston statements in jshell.
 */
class ForestryEngineGeometryTest {
	private static final float EPSILON = 1e-5F;
	/** The item's boxes are on whole pixels: this far, at most, from where the renderer draws them. */
	private static final float WHOLE_PIXEL = 0.01F;

	@Test
	void strokeStepGoesOutAndBack() {
		assertEquals(0.0F, ForestryEngineGeometry.step(0.0F), EPSILON);
		assertEquals(2.995F, ForestryEngineGeometry.step(0.25F), EPSILON);
		assertEquals(5.99F, ForestryEngineGeometry.step(0.5F), EPSILON);
		assertEquals(2.995F, ForestryEngineGeometry.step(0.75F), EPSILON);
		assertEquals(0.0F, ForestryEngineGeometry.step(1.0F), EPSILON);
	}

	@Test
	void pastTheEndOfTheStrokeThePistonRests() {
		assertEquals(0.0F, ForestryEngineGeometry.step(1.03F), EPSILON);
	}

	@Test
	void oneBellowsSliceEveryTwoSixteenths() {
		assertEquals(2, ForestryEngineGeometry.slices(ForestryEngineGeometry.step(0.0F)));
		assertEquals(3, ForestryEngineGeometry.slices(ForestryEngineGeometry.step(0.25F)));
		assertEquals(4, ForestryEngineGeometry.slices(ForestryEngineGeometry.step(0.5F)));
		assertArrayEquals(new float[] {3, 9, 3, 13, 11, 13}, ForestryEngineGeometry.boxes(0.25F).get(4).corners(), EPSILON);
	}

	@Test
	void pistonBoxFollowsTheFacing() {
		float half = 0.5F;
		assertArrayEquals(new float[] {2, 11.99F, 2, 14, 15.99F, 14}, ForestryEngineGeometry.pistonBox(Facing.UP, half), EPSILON);
		assertArrayEquals(new float[] {2, 0.01F, 2, 14, 4.01F, 14}, ForestryEngineGeometry.pistonBox(Facing.DOWN, half), EPSILON);
		assertArrayEquals(new float[] {2, 2, 11.99F, 14, 14, 15.99F}, ForestryEngineGeometry.pistonBox(Facing.SOUTH, half), EPSILON);
		assertArrayEquals(new float[] {2, 2, 0.01F, 14, 14, 4.01F}, ForestryEngineGeometry.pistonBox(Facing.NORTH, half), EPSILON);
		assertArrayEquals(new float[] {11.99F, 2, 2, 15.99F, 14, 14}, ForestryEngineGeometry.pistonBox(Facing.EAST, half), EPSILON);
		assertArrayEquals(new float[] {0.01F, 2, 2, 4.01F, 14, 14}, ForestryEngineGeometry.pistonBox(Facing.WEST, half), EPSILON);
		assertArrayEquals(new float[] {3.005F, 2, 2, 7.005F, 14, 14}, ForestryEngineGeometry.pistonBox(Facing.WEST, 0.75F), EPSILON);
		assertArrayEquals(new float[] {2, 6, 2, 14, 10, 14}, ForestryEngineGeometry.pistonBox(Facing.UP, 0.0F), EPSILON);
	}

	@Test
	void theBoilerSitsOppositeTheFacing() {
		assertArrayEquals(new float[] {10, 0, 0, 16, 16, 16}, ForestryEngineGeometry.box(ForestryEngineGeometry.BOILER, Facing.WEST), EPSILON);
		assertArrayEquals(new float[] {0, 0, 0, 16, 16, 6}, ForestryEngineGeometry.box(ForestryEngineGeometry.BOILER, Facing.SOUTH), EPSILON);
		assertArrayEquals(new float[] {4, 0, 4, 12, 12, 12}, ForestryEngineGeometry.box(ForestryEngineGeometry.TRUNK, Facing.DOWN), EPSILON);
	}

	/** The faces' pixels are compared in {@link ForestryModelTest}. */
	@Test
	void theItemShowsTheStrokeAtAQuarter() throws IOException {
		assertEquals(0.25F, ForestryEngineGeometry.ITEM_PROGRESS);
		List<Box> boxes = ForestryEngineGeometry.boxes(ForestryEngineGeometry.ITEM_PROGRESS);
		assertEquals(List.of(Part.BOILER, Part.PISTON, Part.SLICE, Part.SLICE, Part.SLICE, Part.TRUNK), boxes.stream().map(Box::part).toList());
		assertArrayEquals(new float[] {2, 8.995F, 2, 14, 12.995F, 14}, boxes.get(1).corners(), EPSILON);
		for (String engine : List.of("peat_fired_engine", "biogas_engine", "electrical_engine")) {
			List<CuboidModelElement> elements = SheetPixels.elements(engine);
			assertEquals(boxes.size(), elements.size(), engine);
			for (int i = 0; i < boxes.size(); i++) {
				CuboidModelElement element = elements.get(i);
				String where = engine + " box " + i;
				assertArrayEquals(boxes.get(i).corners(), new float[] {element.from().x(), element.from().y(), element.from().z(),
						element.to().x(), element.to().y(), element.to().z()}, WHOLE_PIXEL, where);
				String texture = switch (boxes.get(i).part()) {
					case BOILER -> "#base";
					case PISTON -> "#piston";
					case SLICE -> "#extension";
					case TRUNK -> "#trunk";
				};
				assertEquals(Set.of(texture), Set.copyOf(element.faces().values().stream().map(CuboidFace::texture).toList()), where);
			}
		}
	}

	@Test
	void flameRowsFollowTheBurnTimeLeft() {
		assertEquals(12, ForestryEngineGeometry.flameRows(5000, 5000));
		assertEquals(6, ForestryEngineGeometry.flameRows(2500, 5000));
		assertEquals(0, ForestryEngineGeometry.flameRows(416, 5000));
		assertEquals(1, ForestryEngineGeometry.flameRows(417, 5000));
		assertEquals(0, ForestryEngineGeometry.flameRows(1, 6000));
		assertEquals(0, ForestryEngineGeometry.flameRows(0, 0));
	}

	@Test
	void trunkSheetByStage() {
		assertEquals("forestry_engine_trunk_low", ForestryEngineGeometry.trunkSheet(HeatStage.COOL));
		assertEquals("forestry_engine_trunk_medium", ForestryEngineGeometry.trunkSheet(HeatStage.WARMED_UP));
		assertEquals("forestry_engine_trunk_high", ForestryEngineGeometry.trunkSheet(HeatStage.OPERATING));
		assertEquals("forestry_engine_trunk_highest", ForestryEngineGeometry.trunkSheet(HeatStage.OVERHEATING));
		assertEquals("forestry_engine_trunk_low", ForestryEngineGeometry.trunkSheet(HeatStage.EXPLODING));
	}
}
