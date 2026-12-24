package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerHostKit.isFake;
import static com.goodoldtimes.gametest.RedPowerHostKit.notices;
import static com.goodoldtimes.gametest.RedPowerHostKit.place;
import static com.goodoldtimes.gametest.RedPowerMicroKit.aim;
import static com.goodoldtimes.gametest.RedPowerMicroKit.dropped;
import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.isHost;
import static com.goodoldtimes.gametest.RedPowerMicroKit.part;
import static com.goodoldtimes.gametest.RedPowerMicroKit.player;
import static com.goodoldtimes.gametest.RedPowerMicroKit.put;
import static com.goodoldtimes.gametest.RedPowerMicroKit.stack;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.goodoldtimes.gametest.RedPowerHostKit.FakeCore;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroPart;
import com.goodoldtimes.redpower.RedPowerMicro;
import com.goodoldtimes.redpower.micro.Micro;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of the host of parts with a core, through a fake one ({@link RedPowerHostKit}). The tests named
 * {@code lineNN} are the lines of the contract in {@code docs/modpack/redpower-2-hospedeiro.md}.
 */
public class RedPowerHostGameTests {
	private static final BlockPos POS = new BlockPos(3, 3, 3);
	private static final int BOTTOM = 0;
	private static final int TOP = 1;
	private static final int WEST = 4;
	private static final int EAST = 5;
	private static final int COLUMN = 26;
	private static final int ON_THE_FLOOR = 1 << BOTTOM;

	/** Three covers that leave the floor free and the north side open to the eye. */
	private static final Map<Integer, MicroPart> COVERS = new TreeMap<>(Map.of(
			TOP, part("cover_1", "stone"), WEST, part("cover_2", "dirt"), EAST, part("hollow_1", "glass")));

	static {
		RedPowerMicroKit.register();
		RedPowerHostKit.register();
	}

	private static void threeCovers(GameTestHelper helper) {
		helper.setBlock(POS, RedPowerMicro.BLOCK);
		MicroHostBlockEntity host = host(helper, POS);
		COVERS.forEach((place, part) -> helper.assertTrue(host.add(place, part), "a cover of the scene was refused at " + place));
	}

	private static void placed(GameTestHelper helper, FakeCore core) {
		helper.assertTrue(place(helper, POS, core), "the core of the scene was refused");
	}

	private static MicroHostBlockEntity coveredCore(GameTestHelper helper, FakeCore core) {
		threeCovers(helper);
		placed(helper, core);
		return host(helper, POS);
	}

	/** Looks south at a point of the north side of the block. */
	private static void look(GameTestHelper helper, ServerPlayer player, double x, double y) {
		aim(helper, player, new Vec3(POS.getX() + x, POS.getY() + y, 0.5), new Vec3(POS.getX() + x, POS.getY() + y, POS.getZ()));
	}

	private static void breakAt(GameTestHelper helper, GameType mode, double x, double y) {
		ServerPlayer player = player(helper, mode);
		look(helper, player, x, y);
		player.gameMode.destroyBlock(helper.absolutePos(POS));
	}

	private static void breakTheFloorWire(GameTestHelper helper, GameType mode) {
		breakAt(helper, mode, 0.5, 0.05);
	}

	private static void assertDropped(GameTestHelper helper, ItemStack... expected) {
		List<ItemStack> dropped = dropped(helper);
		helper.assertTrue(dropped.size() == expected.length && ItemStack.listMatches(dropped, List.of(expected)), "dropped " + dropped);
	}

	private static void refused(GameTestHelper helper, FakeCore core, String why) {
		helper.assertFalse(place(helper, POS, core), why);
		helper.assertTrue(isHost(helper, POS), "a refused core changed the block");
	}

	// ---- one core, and what fits with it ----

	@GameTest
	public void theCoversGoAlongBothWays(GameTestHelper helper) {
		coveredCore(helper, new FakeCore("along").wires(ON_THE_FLOOR));
		helper.assertTrue(isFake(helper, POS), "the block is not the core's");
		helper.assertValueEqual(host(helper, POS).parts(), COVERS, "covers with the core");
		breakTheFloorWire(helper, GameType.CREATIVE);
		helper.assertTrue(isHost(helper, POS), "the block did not go back to the one of covers alone");
		helper.assertValueEqual(host(helper, POS).parts(), COVERS, "covers after the core");
		helper.assertTrue(host(helper, POS).core() == null, "a core stayed in the block of covers");
		assertDropped(helper);
		helper.succeed();
	}

	@GameTest
	public void aSecondCoreIsRefused(GameTestHelper helper) {
		FakeCore first = new FakeCore("first").wires(ON_THE_FLOOR);
		placed(helper, first);
		helper.assertFalse(place(helper, POS, new FakeCore("second").wires(1 << TOP)), "a second core entered");
		helper.assertTrue(host(helper, POS).core() == first, "the first core is gone");
		helper.assertValueEqual(notices("second"), List.of(), "notices of the refused core");
		helper.succeed();
	}

	/** {@link Micro#fits} takes these two, so it is the host that refuses them. */
	@GameTest
	public void aCoverOnTheFaceOfAWireIsRefusedByTheHost(GameTestHelper helper) {
		placed(helper, new FakeCore("under_a_cover").wires(ON_THE_FLOOR));
		MicroHostBlockEntity host = host(helper, POS);
		for (String thin : List.of("cover_1", "cover_2")) {
			assertFitsByTheRuleAlone(helper, thin);
			helper.assertFalse(host.add(BOTTOM, part(thin, "stone")), thin + " went on the face of the wire");
		}
		helper.assertTrue(host.add(TOP, part("cover_2", "stone")), "a cover on another face was refused");
		helper.succeed();
	}

	@GameTest
	public void aWireOnTheFaceOfACoverIsRefusedByTheHost(GameTestHelper helper) {
		for (String thin : List.of("cover_1", "cover_2")) {
			assertFitsByTheRuleAlone(helper, thin);
			put(helper, POS, BOTTOM, part(thin, "stone"));
			refused(helper, new FakeCore("on_a_cover").wires(ON_THE_FLOOR), "a wire went on the face of a " + thin);
			helper.setBlock(POS, Blocks.AIR);
		}
		put(helper, POS, BOTTOM, part("cover_1", "stone"));
		helper.assertTrue(place(helper, POS, new FakeCore("beside_a_cover").wires(1 << TOP)), "a wire on another face was refused");
		helper.succeed();
	}

	private static void assertFitsByTheRuleAlone(GameTestHelper helper, String shape) {
		Micro.Shape[] shapes = new Micro.Shape[Micro.PLACES];
		shapes[BOTTOM] = Micro.Shape.parse(shape);
		helper.assertTrue(Micro.fits(shapes, ON_THE_FLOOR, false), "Micro.fits refuses " + shape + " on a wire by itself now: this test proves nothing");
	}

	@GameTest
	public void aColumnNeverSharesWithAWire(GameTestHelper helper) {
		for (FakeCore core : List.of(new FakeCore("column_wire").wires(ON_THE_FLOOR), new FakeCore("column_jacket").jacketed())) {
			put(helper, POS, COLUMN, part("column_1", "stone"));
			refused(helper, core, "a core went in with a column");
			helper.setBlock(POS, Blocks.AIR);
			placed(helper, core);
			helper.assertFalse(host(helper, POS).add(COLUMN, part("column_1", "stone")), "a column went in with a core");
			helper.setBlock(POS, Blocks.AIR);
		}
		helper.succeed();
	}

	/** The refusal comes from what the core answers, asked by the host; the cover may come later. */
	@GameTest
	public void aFacePartIsRefusedWhereACoverIs(GameTestHelper helper) {
		put(helper, POS, TOP, part("cover_1", "stone"));
		refused(helper, new FakeCore("late_gate").onFace(BOTTOM), "a face part entered a block with a cover");
		helper.setBlock(POS, Blocks.AIR);
		placed(helper, new FakeCore("gate").onFace(BOTTOM));
		MicroHostBlockEntity host = host(helper, POS);
		helper.assertFalse(host.add(TOP, part("cover_2", "stone")), "a thicker cover went on a face part");
		helper.assertFalse(host.add(WEST, part("cover_1", "stone")), "a cover went on a side of a face part");
		helper.assertTrue(host.add(TOP, part("cover_1", "stone")), "the thin cover opposite was refused");
		helper.succeed();
	}

	@GameTest
	public void aCoreNeedsRoomInTheWorld(GameTestHelper helper) {
		helper.setBlock(POS, Blocks.STONE);
		helper.assertFalse(place(helper, POS, new FakeCore("in_stone").jacketed()), "a core took the place of stone");
		helper.setBlock(POS, Blocks.WATER);
		helper.spawnWithNoFreeWill(EntityTypes.PIG, POS);
		helper.assertFalse(place(helper, POS, new FakeCore("in_a_pig").jacketed()), "a solid core went where a creature is");
		helper.assertTrue(place(helper, POS, new FakeCore("under_a_pig").wires(ON_THE_FLOOR)), "a wire, which stops nobody, was refused");
		helper.succeed();
	}

	// ---- breaking ----

	@GameTest
	public void miningTheCoreLeavesTheCovers(GameTestHelper helper) {
		coveredCore(helper, new FakeCore("mined").wires(ON_THE_FLOOR));
		breakTheFloorWire(helper, GameType.SURVIVAL);
		helper.assertTrue(isHost(helper, POS), "the block of covers is not there");
		helper.assertValueEqual(host(helper, POS).parts(), COVERS, "covers left");
		assertDropped(helper, new ItemStack(Items.STICK));
		helper.succeed();
	}

	@GameTest
	public void miningACoverLeavesTheCore(GameTestHelper helper) {
		FakeCore core = new FakeCore("uncovered").wires(ON_THE_FLOOR);
		placed(helper, core);
		helper.assertTrue(host(helper, POS).add(TOP, part("cover_1", "stone")), "the cover of the scene was refused");
		breakAt(helper, GameType.SURVIVAL, 0.5, 0.95);
		helper.assertTrue(isFake(helper, POS), "the block left with its last cover, though it has a core");
		helper.assertValueEqual(host(helper, POS).parts(), Map.of(), "covers left");
		helper.assertTrue(host(helper, POS).core() == core, "the core is not the same");
		assertDropped(helper, stack("cover_1", "stone", 1));
		breakTheFloorWire(helper, GameType.CREATIVE);
		helper.assertBlockPresent(Blocks.AIR, POS);
		helper.succeed();
	}

	/** A core of several parts loses the one aimed at. */
	@GameTest
	public void miningOneWireLeavesTheOther(GameTestHelper helper) {
		placed(helper, new FakeCore("two_wires").wires(ON_THE_FLOOR | 1 << TOP));
		breakTheFloorWire(helper, GameType.SURVIVAL);
		MicroHostBlockEntity host = host(helper, POS);
		helper.assertTrue(isFake(helper, POS) && host.core().wires() == 1 << TOP, "the wires left are " + host.core());
		helper.assertTrue(host.box(BOTTOM) == null && host.box(TOP) != null, "the boxes to aim at are of before");
		assertDropped(helper, new ItemStack(Items.STICK));
		helper.assertValueEqual(notices("two_wires"), List.of("placed"), "notices of a core that lost one part");
		helper.succeed();
	}

	@GameTest
	public void aMachineBreakGivesTheCoreToo(GameTestHelper helper) {
		coveredCore(helper, new FakeCore("quarried").wires(ON_THE_FLOOR));
		helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
		helper.assertBlockPresent(Blocks.AIR, POS);
		helper.assertValueEqual(dropped(helper).size(), COVERS.size() + 1, "items on the ground");
		helper.assertValueEqual(notices("quarried"), List.of("placed", "removed"), "notices");
		helper.succeed();
	}

	/** The cover that holds it is mined, and the host asks the core: nothing here takes it out. */
	@GameTest
	public void aCoreThatLostItsSupportLeavesTheCovers(GameTestHelper helper) {
		coveredCore(helper, new FakeCore("held").wires(ON_THE_FLOOR).heldBy(TOP));
		breakAt(helper, GameType.CREATIVE, 0.5, 0.95);
		Map<Integer, MicroPart> left = new TreeMap<>(COVERS);
		left.remove(TOP);
		helper.assertTrue(isHost(helper, POS), "the core stayed without its support");
		helper.assertValueEqual(host(helper, POS).parts(), left, "covers left");
		assertDropped(helper, new ItemStack(Items.STICK));
		helper.assertValueEqual(notices("held"), List.of("placed", "removed"), "notices");
		helper.succeed();
	}

	// ---- the order of a swap ----

	@GameTest
	public void aSwapShowsItsCoversToTheFirstNotice(GameTestHelper helper) {
		BlockPos witness = POS.north();
		threeCovers(helper);
		helper.setBlock(witness, RedPowerHostKit.WITNESS);
		RedPowerHostKit.watch(helper, witness, POS);
		placed(helper, new FakeCore("watched").wires(ON_THE_FLOOR).heldBy(TOP));
		helper.assertValueEqual(RedPowerHostKit.seen(helper, witness), COVERS, "covers at the first notice when the core enters");
		RedPowerHostKit.watch(helper, witness, POS);
		// From below: the witness is in the way of the north side.
		ServerPlayer player = player(helper, GameType.CREATIVE);
		aim(helper, player, new Vec3(3.5, 1.5, 3.5), new Vec3(3.5, 3, 3.5));
		player.gameMode.destroyBlock(helper.absolutePos(POS));
		helper.assertTrue(isHost(helper, POS), "the core did not leave");
		helper.assertValueEqual(RedPowerHostKit.seen(helper, witness), COVERS, "covers at the first notice when the core leaves");
		helper.succeed();
	}

	@GameTest
	public void aSwapSendsTheExactNotices(GameTestHelper helper) {
		coveredCore(helper, new FakeCore("exact").wires(ON_THE_FLOOR));
		helper.assertValueEqual(notices("exact"), List.of("placed"), "notices of a core that entered");
		breakTheFloorWire(helper, GameType.CREATIVE);
		helper.assertValueEqual(notices("exact"), List.of("placed", "removed"), "notices of a core that left");
		helper.succeed();
	}

	// ---- what the host keeps ----

	@GameTest
	public void aCoreChangeIsMeasuredAgain(GameTestHelper helper) {
		put(helper, POS, TOP, part("cover_1", "stone"));
		AABB inTheMiddle = new AABB(0.25, 0.25, 0.25, 0.75, 0.75, 0.75);
		Object before = host(helper, POS).getRenderData();
		helper.assertFalse(host(helper, POS).collisionShape().toAabbs().contains(inTheMiddle), "the cube is there without a core");

		placed(helper, new FakeCore("measured").jacketed());
		MicroHostBlockEntity host = host(helper, POS);
		Object with = host.getRenderData();
		helper.assertTrue(host.collisionShape().toAabbs().contains(inTheMiddle), "collides as " + host.collisionShape().toAabbs());
		helper.assertTrue(with != before && with instanceof MicroHostBlockEntity.CoreRenderData, "drawn as " + with);
		helper.assertTrue(host.getRenderData() == with, "what is drawn was made again with no change");
		host.coreChanged();
		helper.assertTrue(host.getRenderData() != with, "what is drawn is of before the core changed");

		breakAt(helper, GameType.CREATIVE, 0.5, 0.5);
		MicroHostBlockEntity after = host(helper, POS);
		helper.assertValueEqual(after.collisionShape().toAabbs(), List.of(new AABB(0, 0.875, 0, 1, 1, 1)), "collision after the core");
		helper.assertTrue(after.getRenderData() != with && after.getRenderData().equals(before), "drawn after the core as " + after.getRenderData());
		helper.succeed();
	}

	@GameTest
	public void anEmptyBlockLeavesOnlyIfStillEmpty(GameTestHelper helper) {
		BlockPos other = POS.east(3);
		placed(helper, new FakeCore("built").wires(ON_THE_FLOOR));
		CompoundTag built = host(helper, POS).saveCustomOnly(helper.getLevel().registryAccess());
		helper.setBlock(POS, Blocks.AIR);
		for (BlockPos pos : List.of(POS, other)) {
			helper.setBlock(pos, RedPowerHostKit.FAKE);
			helper.getLevel().neighborChanged(helper.absolutePos(pos), Blocks.STONE, null);
			helper.assertTrue(isFake(helper, pos) && host(helper, pos).isEmpty(), "the empty block left at once");
		}
		load(helper, host(helper, other), built);
		helper.runAfterDelay(3, () -> {
			helper.assertBlockPresent(Blocks.AIR, POS);
			helper.assertTrue(isFake(helper, other) && host(helper, other).core() != null, "a block that got its core in time left");
			helper.succeed();
		});
	}

	private static void load(GameTestHelper helper, MicroHostBlockEntity host, CompoundTag data) {
		ServerLevel level = helper.getLevel();
		host.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data));
	}

	/** A core of a face whose own block meets the blast: the block's resistance, not a cover's. */
	@GameTest
	public void aBlastThatMeetsTheCoreAsksTheBlock(GameTestHelper helper) {
		placed(helper, new FakeCore("blasted").wires(ON_THE_FLOOR));
		helper.assertTrue(host(helper, POS).add(TOP, part("cover_1", "obsidian")), "the cover of the scene was refused");
		BlockPos pos = helper.absolutePos(POS);
		Vec3 below = Vec3.atCenterOf(pos).subtract(0, 2, 0);
		helper.assertValueEqual(RedPowerHostKit.FAKE.blastResistance(helper.getLevel(), pos, below), RedPowerHostKit.FAKE.getExplosionResistance(), "resistance from below");
		helper.assertValueEqual(RedPowerHostKit.FAKE.blastResistance(helper.getLevel(), pos, below.add(0, 4, 0)),
				Blocks.OBSIDIAN.getExplosionResistance(), "resistance from above");
		helper.succeed();
	}
}
