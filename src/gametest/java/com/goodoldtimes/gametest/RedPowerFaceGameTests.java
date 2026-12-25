package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerFaceKit.put;
import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.part;

import java.util.Set;

import com.goodoldtimes.gametest.RedPowerFaceKit.Part;
import com.goodoldtimes.redpower.MicroHostBlock;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** The parts of RedPower that lie on one face of a block: how they are placed, held, broken and moved. */
public class RedPowerFaceGameTests {
	private static final BlockPos POS = new BlockPos(3, 3, 3);
	private static final double PLATE = 2 / 16.0;

	static {
		RedPowerMicroKit.register();
		RedPowerFaceKit.register();
	}

	/** What holds a part on that face of {@link #POS}. */
	private static BlockPos support(int face) {
		return POS.relative(Direction.from3DDataValue(face));
	}

	private static Part held(GameTestHelper helper, int face, int rotation) {
		helper.setBlock(support(face), Blocks.STONE);
		return put(helper, POS, new Part(face, rotation));
	}

	private static AABB plate(int face) {
		return switch (face) {
			case 0 -> new AABB(0, 0, 0, 1, PLATE, 1);
			case 1 -> new AABB(0, 1 - PLATE, 0, 1, 1, 1);
			case 2 -> new AABB(0, 0, 0, 1, 1, PLATE);
			case 3 -> new AABB(0, 0, 1 - PLATE, 1, 1, 1);
			case 4 -> new AABB(0, 0, 0, PLATE, 1, 1);
			default -> new AABB(1 - PLATE, 0, 0, 1, 1, 1);
		};
	}

	@GameTest
	public void aFacePartTakesOnlyTheThinOppositeCover(GameTestHelper helper) {
		for (int face = 0; face < 6; face++) {
			held(helper, face, 0);
			MicroHostBlockEntity host = host(helper, POS);
			helper.assertValueEqual(host.aimShape().bounds(), plate(face), "what is aimed at, face " + face);
			helper.assertValueEqual(host.collisionShape().bounds(), plate(face), "what stops, face " + face);
			helper.assertValueEqual(helper.getBlockState(POS).getValue(MicroHostBlock.LIGHT), 9, "light, face " + face);
			helper.assertFalse(MicroHostSwap.place(helper.getLevel(), helper.absolutePos(POS), RedPowerFaceKit.BLOCK, new Part(face ^ 1, 0)),
					"a second part entered the block");

			for (int place = 0; place < 6; place++) {
				for (String shape : Set.of("cover_1", "cover_2", "hollow_1")) {
					if (place != (face ^ 1) || !shape.equals("cover_1")) {
						helper.assertFalse(host.add(place, part(shape, "stone")), shape + " went on " + place + ", part on " + face);
					}
				}
			}
			helper.assertFalse(host.add(14, part("strip_1", "stone")), "a strip went beside the part on " + face);
			helper.assertFalse(host.add(6, part("corner_1", "stone")), "a corner went beside the part on " + face);
			helper.assertFalse(host.add(26, part("column_1", "stone")), "a column went beside the part on " + face);
			helper.assertTrue(host.add(face ^ 1, part("cover_1", "stone")), "the thin cover was refused in front of the part on " + face);
			helper.setBlock(POS, Blocks.AIR);
			helper.setBlock(support(face), Blocks.AIR);
		}
		helper.succeed();
	}
}
