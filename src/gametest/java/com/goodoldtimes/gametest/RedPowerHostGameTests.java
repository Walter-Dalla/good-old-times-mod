package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerHostKit.core;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.goodoldtimes.gametest.RedPowerHostKit.FakeCore;
import com.goodoldtimes.redpower.HostCore;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostBlockEntity.Cover;
import com.goodoldtimes.redpower.MicroHostBlockEntity.FaceState;
import com.goodoldtimes.redpower.MicroPart;
import com.goodoldtimes.redpower.RedPowerHandTools;
import com.goodoldtimes.redpower.RedPowerMicro;
import com.goodoldtimes.redpower.Rotatable;
import com.goodoldtimes.redpower.micro.Micro;

import net.fabricmc.fabric.api.event.player.PlayerPickItemEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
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
	/** The edge of the north and the bottom. */
	private static final int EDGE = 14;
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

	/** Many blasts, since each item falls three times in ten. */
	@GameTest
	public void anExplosionGivesEachItemOnceAndRemovesTheCore(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(POS);
		List<ItemStack> whole = new ArrayList<>(COVERS.values().stream().map(part -> RedPowerMicro.stack(part.shape(), part.material(), 1)).toList());
		whole.add(new ItemStack(Items.STICK));
		int[] fell = new int[whole.size()];
		for (int blast = 0; blast < 60; blast++) {
			String name = "exploded_" + blast;
			coveredCore(helper, new FakeCore(name).wires(ON_THE_FLOOR));
			List<ItemStack> given = new ArrayList<>();
			Explosion explosion = new ServerExplosion(level, null, level.damageSources().explosion(null, null), new ExplosionDamageCalculator(),
					Vec3.atCenterOf(pos), 4.0F, false, Explosion.BlockInteraction.DESTROY);
			helper.getBlockState(POS).onExplosionHit(level, pos, explosion, (stack, at) -> given.add(stack));
			helper.assertBlockPresent(Blocks.AIR, POS);
			helper.assertValueEqual(notices(name), List.of("placed", "removed"), "notices");
			int known = 0;
			for (int at = 0; at < fell.length; at++) {
				ItemStack item = whole.get(at);
				int times = given.stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, item)).mapToInt(ItemStack::getCount).sum();
				helper.assertTrue(times <= 1, item + " fell " + times + " times");
				fell[at] += times;
				known += times;
			}
			helper.assertValueEqual(given.size(), known, "items, all of them of the block");
		}
		for (int at = 0; at < fell.length; at++) {
			helper.assertTrue(fell[at] > 0, whole.get(at) + " never fell");
		}
		assertDropped(helper);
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

	/** The block below holds it: the notice of its break reaches the core, and the host asks. */
	@GameTest
	public void aCoreThatLostTheBlockBelowLeavesTheCovers(GameTestHelper helper) {
		helper.setBlock(POS.below(), Blocks.STONE);
		FakeCore core = new FakeCore("grounded").wires(ON_THE_FLOOR).heldByTheBlockAt(BOTTOM);
		coveredCore(helper, core);
		int before = core.neighbourChanges();
		helper.setBlock(POS.north(), Blocks.STONE);
		helper.assertTrue(core.neighbourChanges() > before, "the core did not hear of a new neighbour");
		helper.assertTrue(isFake(helper, POS), "the core left with its support in place");
		before = core.neighbourChanges();
		helper.setBlock(POS.below(), Blocks.AIR);
		helper.assertTrue(core.neighbourChanges() > before, "the core did not hear that its support left");
		helper.assertTrue(isHost(helper, POS), "the core stayed without the block below");
		helper.assertValueEqual(host(helper, POS).parts(), COVERS, "covers left");
		assertDropped(helper, new ItemStack(Items.STICK));
		helper.assertValueEqual(notices("grounded"), List.of("placed", "removed"), "notices");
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

	/** A core outlives the unload of its chunk, and what it does then must not write over what is there now. */
	@GameTest
	public void aCoreWhoseBlockEntityIsOverChangesNothing(GameTestHelper helper) {
		placed(helper, new FakeCore("over").onFace(BOTTOM));
		FakeCore old = core(helper, POS);
		RedPowerHostKit.unloadAndLoad(helper, POS);
		old.darken();
		helper.assertValueEqual(helper.getBlockState(POS).getLightEmission(), 9, "light of the block that is there now");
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

	// ---- the lines of the contract ----

	@GameTest
	public void line05AFaceIsFreeHollowOrClosed(GameTestHelper helper) {
		MicroHostBlockEntity host = coveredCore(helper, new FakeCore("faces").wires(ON_THE_FLOOR));
		helper.assertValueEqual(host.faceState(Direction.DOWN), new FaceState(Cover.NONE, 0), "the face of the wire");
		helper.assertValueEqual(host.faceState(Direction.EAST), new FaceState(Cover.HOLLOW, 1), "the face with a hollow cover");
		helper.assertValueEqual(host.faceState(Direction.WEST), new FaceState(Cover.FULL, 2), "the face with a panel");
		helper.assertTrue(host.add(EDGE, part("strip_1", "stone")), "the strip of the scene was refused");
		helper.assertValueEqual(host.faceState(Direction.NORTH), new FaceState(Cover.NONE, 0), "a face that only a strip touches");
		helper.assertTrue(host.getRenderData() instanceof MicroHostBlockEntity.CoreRenderData drawn && drawn.closed() == (1 << TOP | 1 << WEST)
				&& drawn.hollow() == 1 << EAST && drawn.free() == (1 << BOTTOM | 1 << 2 | 1 << 3), "the masks are of " + host.getRenderData());
		helper.succeed();
	}

	@GameTest
	public void line06OnlyAFullOpaqueCoverSupports(GameTestHelper helper) {
		helper.setBlock(POS, RedPowerMicro.BLOCK);
		MicroHostBlockEntity host = host(helper, POS);
		helper.assertTrue(host.add(BOTTOM, part("cover_1", "stone")) && host.add(TOP, part("cover_1", "glass"))
				&& host.add(EAST, part("hollow_1", "stone")) && host.add(WEST, part("cover_5", "dirt")), "the scene was refused");
		helper.assertTrue(host.supports(Direction.DOWN) && host.supports(Direction.WEST), "a full cover does not support");
		helper.assertFalse(host.supports(Direction.UP), "glass supports");
		helper.assertFalse(host.supports(Direction.EAST), "a hollow cover supports");
		helper.assertFalse(host.supports(Direction.NORTH), "a face with no cover supports");
		helper.succeed();
	}

	@GameTest
	public void line07TheCoreReadsTheMaterialOfACover(GameTestHelper helper) {
		coveredCore(helper, new FakeCore("reader").wires(ON_THE_FLOOR));
		MicroHostBlockEntity host = core(helper, POS).host();
		helper.assertValueEqual(host.materialAt(WEST).id(), "dirt", "material to the west");
		helper.assertValueEqual(host.coverAt(WEST), COVERS.get(WEST), "cover to the west");
		helper.assertTrue(host.materialAt(BOTTOM) == null && host.coverAt(BOTTOM) == null, "a cover where the wire is");
		helper.succeed();
	}

	/** A wire on a face is aimed at and stops nobody; the jacketed one is a cube of 8/16. */
	@GameTest
	public void line08AimAndCollisionAreApart(GameTestHelper helper) {
		placed(helper, new FakeCore("flat").wires(ON_THE_FLOOR));
		MicroHostBlockEntity flat = host(helper, POS);
		helper.assertValueEqual(flat.aimShape().bounds(), new AABB(0, 0, 0, 1, 0.125, 1), "what is aimed at of a flat wire");
		helper.assertTrue(flat.collisionShape().isEmpty(), "a flat wire collides as " + flat.collisionShape());
		BlockPos other = POS.east(2);
		helper.assertTrue(place(helper, other, new FakeCore("cube").jacketed()), "the core of the scene was refused");
		AABB cube = new AABB(0.25, 0.25, 0.25, 0.75, 0.75, 0.75);
		helper.assertValueEqual(host(helper, other).aimShape().bounds(), cube, "what is aimed at of a jacketed wire");
		helper.assertValueEqual(helper.getBlockState(other).getCollisionShape(helper.getLevel(), helper.absolutePos(other)).bounds(), cube,
				"collision of a jacketed wire");
		helper.succeed();
	}

	@GameTest
	public void line09TheClickTheTimeAndTheItemAreOfThePart(GameTestHelper helper) {
		FakeCore core = new FakeCore("parts").wires(ON_THE_FLOOR).jacketed();
		placed(helper, core);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		RedPowerMicroKit.click(helper, player, POS, Direction.NORTH, new Vec3(0.5, 0.05, 0));
		helper.assertTrue(core.uses() == 1 && core.usedPart() == BOTTOM, "the click went to " + core.usedPart());
		RedPowerMicroKit.click(helper, player, POS, Direction.NORTH, new Vec3(0.5, 0.5, 0.25));
		helper.assertTrue(core.uses() == 2 && core.usedPart() == HostCore.CENTRE, "the click went to " + core.usedPart());

		look(helper, player, 0.5, 0.05);
		float wire = progress(helper, player);
		look(helper, player, 0.5, 0.5);
		helper.assertTrue(wire > 0 && wire == progress(helper, player) * 2, "the middle, twice as hard, takes " + progress(helper, player) + " beside " + wire);
		ItemStack picked = PlayerPickItemEvents.BLOCK.invoker().onPickItemFromBlock(player, helper.absolutePos(POS), helper.getBlockState(POS), false);
		helper.assertTrue(picked != null && picked.is(Items.BLAZE_ROD), "picked " + picked);
		player.gameMode.destroyBlock(helper.absolutePos(POS));
		assertDropped(helper, new ItemStack(Items.BLAZE_ROD));
		helper.assertTrue(core.wires() == ON_THE_FLOOR && !core.jacket(), "another part left");
		helper.succeed();
	}

	private static float progress(GameTestHelper helper, ServerPlayer player) {
		return helper.getBlockState(POS).getDestroyProgress(player, helper.getLevel(), helper.absolutePos(POS));
	}

	@GameTest
	public void line10TheScrewdriverTurnsThePartAimedAt(GameTestHelper helper) {
		FakeCore core = new FakeCore("turned").onFace(BOTTOM);
		placed(helper, core);
		helper.assertTrue(host(helper, POS).add(TOP, part("cover_1", "stone")), "the cover of the scene was refused");
		Object drawn = host(helper, POS).getRenderData();
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RedPowerHandTools.SCREWDRIVER));
		Vec3 onTheCore = new Vec3(0.5, 0.05, 0);
		RedPowerMicroKit.click(helper, player, POS, Direction.NORTH, onTheCore);
		helper.assertTrue(core.rotation(BOTTOM, false) == 1 && core.rotation(BOTTOM, true) == 0, "it turned to " + core.rotation(BOTTOM, false));
		helper.assertTrue(host(helper, POS).getRenderData() != drawn, "what is drawn is of before the turn");
		player.setShiftKeyDown(true);
		RedPowerMicroKit.click(helper, player, POS, Direction.NORTH, onTheCore);
		helper.assertTrue(core.rotation(BOTTOM, false) == 1 && core.rotation(BOTTOM, true) == 1, "sneaking turned to " + core.rotation(BOTTOM, true));
		player.setShiftKeyDown(false);
		RedPowerMicroKit.click(helper, player, POS, Direction.NORTH, new Vec3(0.5, 0.95, 0));
		BlockHitResult nowhere = new BlockHitResult(Vec3.atLowerCornerOf(helper.absolutePos(POS)).add(0.5, 0.5, 0), Direction.NORTH, helper.absolutePos(POS), false);
		helper.assertValueEqual(host(helper, POS).aimedPart(player, nowhere), Rotatable.NO_PART, "part between the core and the cover");
		player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, nowhere);
		helper.assertValueEqual(core.rotation(BOTTOM, false), 1, "rotation after clicks on the cover and on nothing");
		helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 2, "wear of the screwdriver");
		helper.succeed();
	}

	/** The game asks a side, with no edge; the direction it gives goes from who asks to the block. */
	@GameTest
	public void line11RedstoneIsAskedBySideAndByEdge(GameTestHelper helper) {
		FakeCore core = new FakeCore("powered").wires(ON_THE_FLOOR);
		placed(helper, core);
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(POS);
		for (Direction side : Direction.values()) {
			boolean on = side == Direction.EAST;
			helper.assertValueEqual(level.getSignal(pos, side.getOpposite()), on ? 12 : 0, "weak signal out of the side " + side);
			helper.assertValueEqual(level.getDirectSignal(pos, side.getOpposite()), on ? 5 : 0, "strong signal out of the side " + side);
			helper.assertValueEqual(helper.getBlockState(POS).shouldRedstoneWireConnectTo(level, pos, side.getOpposite()), on, "dust beside the side " + side);
		}
		helper.assertFalse(helper.getBlockState(POS).shouldRedstoneWireConnectTo(level, pos, null), "dust connects from above");
		helper.assertTrue(core.weakPower(Direction.EAST, BOTTOM) == 7 && core.weakPower(Direction.EAST, TOP) == 0, "the edges answer alike");
		helper.setBlock(POS.below(3), RedPowerMicro.BLOCK);
		helper.assertFalse(helper.getBlockState(POS.below(3)).isSignalSource(), "the block of covers alone is a source of redstone");
		helper.succeed();
	}

	@GameTest
	public void line12TheClassOfConnectionIsBySide(GameTestHelper helper) {
		placed(helper, new FakeCore("classes").wires(ON_THE_FLOOR));
		HostCore core = host(helper, POS).core();
		helper.assertValueEqual(List.of(core.connectClass(Direction.EAST), core.connectClass(Direction.UP), core.connectClass(Direction.WEST)),
				List.of(0, 18, 66), "classes of connection");
		helper.succeed();
	}

	@GameTest
	public void line14TheCoreHearsOfTheCoversAndMayTellAround(GameTestHelper helper) {
		FakeCore core = new FakeCore("told").wires(ON_THE_FLOOR);
		placed(helper, core);
		MicroHostBlockEntity host = host(helper, POS);
		helper.assertTrue(host.add(TOP, part("cover_1", "stone")) && core.coverChanges() == 1, "not told of a new cover");
		helper.assertTrue(host.remove(TOP) != null && core.coverChanges() == 2, "not told of a cover that left");

		List<BlockPos> near = List.of(POS.offset(1, 1, 1), POS.offset(0, 0, 3), POS.offset(-2, 0, 1));
		BlockPos far = POS.offset(2, 1, 1);
		near.forEach(pos -> helper.setBlock(pos, RedPowerMicroKit.LISTENER));
		helper.setBlock(far, RedPowerMicroKit.LISTENER);
		near.forEach(pos -> RedPowerMicroKit.heard(helper, pos));
		RedPowerMicroKit.heard(helper, far);
		host.notifyAround();
		near.forEach(pos -> helper.assertTrue(RedPowerMicroKit.heard(helper, pos), "a block 3 steps away heard nothing: " + pos));
		helper.assertFalse(RedPowerMicroKit.heard(helper, far), "a block 4 steps away heard");
		helper.succeed();
	}

	@GameTest
	public void line15UnloadIsNotRemoval(GameTestHelper helper) {
		coveredCore(helper, new FakeCore("unloaded").wires(ON_THE_FLOOR));
		RedPowerHostKit.unloadAndLoad(helper, POS);
		helper.assertValueEqual(notices("unloaded"), List.of("placed", "unloaded", "loaded"), "notices of an unload and a load");
		helper.assertValueEqual(host(helper, POS).parts(), COVERS, "covers after the load");
		breakTheFloorWire(helper, GameType.CREATIVE);
		helper.assertValueEqual(notices("unloaded"), List.of("placed", "unloaded", "loaded", "removed"), "notices after a break");
		helper.succeed();
	}

	@GameTest
	public void line15AFakeThatLeavesOnSetRemovedIsCaught(GameTestHelper helper) {
		helper.assertTrue(place(helper, POS, RedPowerHostKit.WRONG, new FakeCore("wrong").wires(ON_THE_FLOOR)), "the core of the scene was refused");
		RedPowerHostKit.unloadAndLoad(helper, POS);
		helper.assertTrue(notices("wrong").contains("removed"), "the unload of this test does not call setRemoved: " + notices("wrong"));
		helper.succeed();
	}

	/** As {@code /data merge} does: what it was leaves, and what it is now enters. */
	@GameTest
	public void line15DataWrittenInPlaceIsALoad(GameTestHelper helper) {
		placed(helper, new FakeCore("written").wires(ON_THE_FLOOR));
		MicroHostBlockEntity host = host(helper, POS);
		load(helper, host, host.saveCustomOnly(helper.getLevel().registryAccess()));
		helper.assertValueEqual(notices("written"), List.of("placed", "unloaded", "loaded"), "notices");
		helper.succeed();
	}

	@GameTest
	public void line15DataWrittenInPlaceLightsAgain(GameTestHelper helper) {
		placed(helper, new FakeCore("rewritten").onFace(BOTTOM));
		CompoundTag dark = host(helper, POS).saveCustomOnly(helper.getLevel().registryAccess());
		dark.getCompoundOrEmpty("core").putBoolean("dark", true);
		load(helper, host(helper, POS), dark);
		helper.assertValueEqual(helper.getBlockState(POS).getLightEmission(), 0, "light after the data of a dark core");
		helper.assertValueEqual(notices("rewritten"), List.of("placed", "unloaded", "loaded"), "notices");
		helper.succeed();
	}

	/** As {@code /data remove} of the core: it is gone for good, and the block around hears of it as of a break. */
	@GameTest
	public void line15DataWithoutTheCoreIsARemoval(GameTestHelper helper) {
		placed(helper, new FakeCore("erased").onFace(BOTTOM));
		MicroHostBlockEntity host = host(helper, POS);
		helper.assertTrue(host.add(TOP, part("cover_1", "stone")), "the cover of the scene was refused");
		helper.setBlock(POS.north(), RedPowerMicroKit.LISTENER);
		CompoundTag data = host.saveCustomOnly(helper.getLevel().registryAccess());
		data.remove("core");
		RedPowerMicroKit.heard(helper, POS.north());
		load(helper, host, data);
		helper.assertValueEqual(notices("erased"), List.of("placed", "removed"), "notices");
		helper.assertTrue(host.core() == null, "the core is still there");
		helper.assertValueEqual(host.parts(), Map.of(TOP, part("cover_1", "stone")), "covers left");
		helper.assertValueEqual(helper.getBlockState(POS).getLightEmission(), 0, "light after the core");
		helper.assertTrue(RedPowerMicroKit.heard(helper, POS.north()), "the neighbour heard nothing");
		helper.succeed();
	}

	/** The next tick's time is saved, so a core goes on where it was. */
	@GameTest(maxTicks = 40)
	public void line16TheCoreTicksIsSavedAndReachesTheClient(GameTestHelper helper) {
		placed(helper, new FakeCore("counter").wires(ON_THE_FLOOR).countingFrom(helper.getLevel().getGameTime() + 1));
		helper.startSequence().thenExecuteAfter(6, () -> {
			FakeCore before = core(helper, POS);
			int count = before.count();
			long next = before.nextCount();
			helper.assertTrue(count > 1, "it counted " + count);
			CompoundTag sent = host(helper, POS).getUpdateTag(helper.getLevel().registryAccess());
			helper.assertValueEqual(sent.getCompoundOrEmpty("core").getIntOr("count", -1), count, "count sent to the client");
			RedPowerHostKit.unloadAndLoad(helper, POS);
			FakeCore after = core(helper, POS);
			helper.assertTrue(after != before && after.count() == count && after.nextCount() == next, "it came back with " + after.count());
		}).thenExecuteAfter(6, () -> helper.assertTrue(core(helper, POS).count() > 3, "it stopped at " + core(helper, POS).count())).thenSucceed();
	}

	@GameTest
	public void line19TheLightIsTheCores(GameTestHelper helper) {
		placed(helper, new FakeCore("lit").onFace(BOTTOM));
		helper.assertValueEqual(helper.getBlockState(POS).getLightEmission(), 9, "light of a face part");
		core(helper, POS).darken();
		helper.assertValueEqual(helper.getBlockState(POS).getLightEmission(), 0, "light after it went out");
		helper.assertTrue(host(helper, POS).core() != null, "the core left with its light");
		helper.setBlock(POS, Blocks.AIR);
		coveredCore(helper, new FakeCore("unlit").wires(ON_THE_FLOOR));
		helper.assertValueEqual(helper.getBlockState(POS).getLightEmission(), 0, "light of a wire");
		helper.assertValueEqual(RedPowerMicro.BLOCK.defaultBlockState().getLightEmission(), 0, "light of the block of covers alone");
		helper.succeed();
	}
}
