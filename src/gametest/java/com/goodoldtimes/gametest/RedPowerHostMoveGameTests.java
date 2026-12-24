package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerHostKit.core;
import static com.goodoldtimes.gametest.RedPowerHostKit.isFake;
import static com.goodoldtimes.gametest.RedPowerHostKit.notices;
import static com.goodoldtimes.gametest.RedPowerMicroKit.dropped;
import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.isHost;
import static com.goodoldtimes.gametest.RedPowerMicroKit.part;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.goodoldtimes.gametest.RedPowerHostKit.FakeCore;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostBlockEntity.Cover;
import com.goodoldtimes.redpower.MicroHostBlockEntity.FaceState;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.MicroHostSwap.Lifted;
import com.goodoldtimes.redpower.MicroPart;
import com.goodoldtimes.redpower.RedPowerMicro;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

/** In-world checks of a host taken up and put down elsewhere, as a frame will do, with the fake core of {@link RedPowerHostKit}. */
public class RedPowerHostMoveGameTests {
	private static final BlockPos FROM = new BlockPos(2, 3, 3);
	private static final BlockPos TO = FROM.east(3);
	private static final int BOTTOM = 0;
	private static final int TOP = 1;
	private static final int WEST = 4;
	private static final Map<Integer, MicroPart> COVERS = new TreeMap<>(Map.of(TOP, part("cover_1", "stone"), WEST, part("cover_2", "glass")));

	static {
		RedPowerMicroKit.register();
		RedPowerHostKit.register();
	}

	/** Two covers, and then the core. */
	private static MicroHostBlockEntity scene(GameTestHelper helper, FakeCore core) {
		covers(helper);
		helper.assertTrue(RedPowerHostKit.place(helper, FROM, core), "the core of the scene was refused");
		return host(helper, FROM);
	}

	private static MicroHostBlockEntity covers(GameTestHelper helper) {
		helper.setBlock(FROM, RedPowerMicro.BLOCK);
		MicroHostBlockEntity host = host(helper, FROM);
		COVERS.forEach((place, part) -> helper.assertTrue(host.add(place, part), "a cover of the scene was refused at " + place));
		return host;
	}

	private static boolean land(GameTestHelper helper, Lifted lifted) {
		return MicroHostSwap.land(helper.getLevel(), helper.absolutePos(TO), lifted);
	}

	@GameTest
	public void aMovedCoreIsLiftedAndLandedAndNeverRemoved(GameTestHelper helper) {
		MicroHostBlockEntity host = scene(helper, new FakeCore("moved").wires(1 << BOTTOM).countingFrom(helper.getLevel().getGameTime() + 1000));
		host.rotate(BOTTOM, false, 2);
		Lifted lifted = host.lift();
		helper.assertBlockPresent(Blocks.AIR, FROM);
		helper.assertValueEqual(lifted.data().keySet(), Set.of("parts", "core"), "what is saved, which has no position");
		helper.assertTrue(land(helper, lifted), "it did not land");
		helper.assertTrue(isFake(helper, TO), "another block landed");
		helper.assertValueEqual(host(helper, TO).parts(), COVERS, "covers after the move");
		FakeCore core = core(helper, TO);
		helper.assertTrue(core.wires() == 1 << BOTTOM && core.rotation(BOTTOM, false) == 2, "the core changed on the way");
		helper.assertValueEqual(host(helper, TO).saveCustomOnly(helper.getLevel().registryAccess()), lifted.data(), "state after the move");
		helper.assertTrue(core.host() == host(helper, TO), "the core still knows the old block entity");
		helper.assertValueEqual(notices("moved"), List.of("placed", "lifted", "landed"), "notices");
		helper.assertTrue(dropped(helper).isEmpty(), "dropped " + dropped(helper));
		helper.succeed();
	}

	/** What was lifted once is owned by who lifted it: a second lift would make the covers twice. */
	@GameTest
	public void aBlockEntityIsLiftedOnlyOnce(GameTestHelper helper) {
		MicroHostBlockEntity host = scene(helper, new FakeCore("lifted_once").wires(1 << BOTTOM));
		host.lift();
		helper.setBlock(FROM, Blocks.STONE);
		boolean refused = false;
		try {
			host.lift();
		} catch (IllegalStateException expected) {
			refused = true;
		}
		helper.assertTrue(refused, "a block entity that is over was lifted again");
		helper.assertBlockPresent(Blocks.STONE, FROM);
		helper.assertValueEqual(notices("lifted_once"), List.of("placed", "lifted"), "notices");
		helper.succeed();
	}

	@GameTest
	public void theLightLandsWithTheCore(GameTestHelper helper) {
		helper.assertTrue(RedPowerHostKit.place(helper, FROM, new FakeCore("carried_light").onFace(BOTTOM)), "the core of the scene was refused");
		helper.assertTrue(land(helper, host(helper, FROM).lift()), "it did not land");
		helper.assertValueEqual(helper.getBlockState(TO).getLightEmission(), 9, "light after the move");
		helper.succeed();
	}

	@GameTest
	public void theBlockOfCoversAloneMovesToo(GameTestHelper helper) {
		helper.assertTrue(land(helper, covers(helper).lift()), "it did not land");
		helper.assertBlockPresent(Blocks.AIR, FROM);
		helper.assertTrue(isHost(helper, TO), "another block landed");
		helper.assertValueEqual(host(helper, TO).parts(), COVERS, "covers after the move");
		helper.assertTrue(dropped(helper).isEmpty(), "dropped " + dropped(helper));
		helper.succeed();
	}

	/** The neighbour of the new place hears once the covers are there. */
	@GameTest
	public void aLandingShowsItsCoversToTheFirstNotice(GameTestHelper helper) {
		BlockPos witness = TO.north();
		Lifted lifted = scene(helper, new FakeCore("landing_watched").wires(1 << BOTTOM)).lift();
		helper.setBlock(witness, RedPowerHostKit.WITNESS);
		RedPowerHostKit.watch(helper, witness, TO);
		helper.assertTrue(land(helper, lifted), "it did not land");
		helper.assertValueEqual(RedPowerHostKit.seen(helper, witness), COVERS, "covers at the first notice");
		helper.succeed();
	}

	@GameTest
	public void nothingLandsOnAnotherBlock(GameTestHelper helper) {
		Lifted lifted = scene(helper, new FakeCore("no_room").wires(1 << BOTTOM)).lift();
		helper.setBlock(TO, Blocks.STONE);
		helper.assertFalse(land(helper, lifted), "it landed on stone");
		helper.assertBlockPresent(Blocks.STONE, TO);
		helper.assertValueEqual(notices("no_room"), List.of("placed", "lifted"), "notices");
		helper.succeed();
	}

	/** Line 18: what is drawn comes from the saved data alone, the same in the old place, on the way and in the new one. */
	@GameTest
	public void line18TheDrawingIsTheSameOutOfPlace(GameTestHelper helper) {
		MicroHostBlockEntity host = scene(helper, new FakeCore("drawn").wires(1 << BOTTOM));
		Object before = host.getRenderData();
		Lifted lifted = host.lift();
		helper.assertValueEqual(lifted.renderData(helper.getLevel().registryAccess()), before, "drawn on the way");
		helper.assertTrue(before instanceof MicroHostBlockEntity.CoreRenderData drawn && drawn.parts().equals(COVERS), "drawn as " + before);
		helper.assertTrue(land(helper, lifted), "it did not land");
		helper.assertValueEqual(host(helper, TO).getRenderData(), before, "drawn in the new place");
		helper.assertValueEqual(notices("drawn"), List.of("placed", "lifted", "landed"), "notices, with none from the drawing");
		helper.succeed();
	}

	/** Line 20: to a frame a cover of 1/8 closes the face and a thicker one, a panel, does not. */
	@GameTest
	public void line20ACoverAndAPanelAreDifferent(GameTestHelper helper) {
		MicroHostBlockEntity host = scene(helper, new FakeCore("frame").wires(1 << BOTTOM));
		helper.assertValueEqual(host.faceState(Direction.UP), new FaceState(Cover.FULL, 1), "the face with a cover");
		helper.assertValueEqual(host.faceState(Direction.WEST), new FaceState(Cover.FULL, 2), "the face with a panel");
		helper.succeed();
	}
}
