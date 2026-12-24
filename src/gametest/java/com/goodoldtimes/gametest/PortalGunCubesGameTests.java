package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.CubeEntity;
import com.goodoldtimes.portalgun.CubeVentBlock;
import com.goodoldtimes.portalgun.CubeVentBlockEntity;
import com.goodoldtimes.portalgun.PortalGunCubes;
import com.goodoldtimes.portalgun.RadioEntity;
import com.goodoldtimes.portalgun.rule.CubeRule;
import com.goodoldtimes.portalgun.rule.CubeRule.Kind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Portal Gun: the test cubes, their vents, the radio and the music discs. Every test stands in a closed glass {@link #room}. */
public class PortalGunCubesGameTests {
	/** Cells of the room on each side, walls included. */
	private static final int ROOM = 8;
	private static final double CLOSE = 1.0E-3;
	/** The cell of the vents, in the middle of the room. */
	private static final BlockPos VENT = new BlockPos(3, 5, 3);
	/** Health of the hurt players. */
	private static final float HURT = 10.0F;

	/** Each item, used on the floor, leaves its cube in the middle of the cell above at the nearest quarter turn. */
	@GameTest
	public void cubeItemPlacesACubeAtAQuarterTurn(GameTestHelper helper) {
		room(helper);
		CubeEntity weight = useOnFloor(helper, PortalGunCubes.WEIGHT_CUBE, new BlockPos(2, 0, 2), 50.0F);
		check(helper, weight.kind() == Kind.WEIGHT, "the weight item placed " + weight.kind());
		check(helper, weight.getYRot() == 90.1F, "player at 50: " + weight.getYRot());
		Vec3 centre = helper.absoluteVec(new Vec3(2.5, 1.5, 2.5));
		check(helper, weight.getBoundingBox().getCenter().distanceTo(centre) < CLOSE, "its centre is " + weight.getBoundingBox().getCenter());
		check(helper, Math.abs(weight.getBoundingBox().getXsize() - CubeRule.SIZE) < CLOSE, "its side is " + weight.getBoundingBox().getXsize());
		CubeEntity friendly = useOnFloor(helper, PortalGunCubes.FRIENDLY_CUBE, new BlockPos(5, 0, 2), 40.0F);
		check(helper, friendly.kind() == Kind.FRIENDLY && friendly.getYRot() == 0.1F, friendly.kind() + " at " + friendly.getYRot());
		CubeEntity prism = useOnFloor(helper, PortalGunCubes.PRISM_CUBE, new BlockPos(2, 0, 5), -100.0F);
		check(helper, prism.kind() == Kind.PRISM && prism.getYRot() == -89.9F, prism.kind() + " at " + prism.getYRot());
		helper.succeed();
	}

	/**
	 * A click on the top of short grass, a fern or a snow layer puts the cube in that very cell, a click
	 * on its side in the next one; only a survival player loses the item.
	 */
	@GameTest
	public void cubeItemTakesThePlantsCellOnlyFromItsTop(GameTestHelper helper) {
		room(helper);
		BlockPos cell = new BlockPos(3, 1, 3);
		for (Block cover : List.of(Blocks.SHORT_GRASS, Blocks.FERN, Blocks.SNOW)) {
			helper.setBlock(cell.below(), Blocks.GRASS_BLOCK);
			helper.setBlock(cell, cover);
			Player survival = helper.makeMockPlayer(GameType.SURVIVAL);
			check(helper, use(helper, survival, PortalGunCubes.WEIGHT_CUBE, cell, Direction.UP) == 0, cover + ": the item is still there");
			takeCube(helper, cell);
			check(helper, use(helper, survival, PortalGunCubes.WEIGHT_CUBE, cell, Direction.EAST) == 0, cover + ": the item is still there");
			takeCube(helper, cell.east());
		}
		helper.setBlock(cell, Blocks.STONE);
		Player creative = helper.makeMockPlayer(GameType.CREATIVE);
		creative.getAbilities().instabuild = true;
		check(helper, use(helper, creative, PortalGunCubes.WEIGHT_CUBE, cell, Direction.UP) == 1, "a creative player lost the item");
		takeCube(helper, cell.above());
		helper.succeed();
	}

	/** A cube let go four blocks up follows the rule's fall, then rests on the floor without moving. */
	@GameTest(maxTicks = 60)
	public void cubeFallsAndRests(GameTestHelper helper) {
		room(helper);
		CubeEntity cube = cube(helper, Kind.WEIGHT, new BlockPos(3, 5, 3));
		double start = cube.getY();
		int[] ticks = {0};
		double[] fallen = {0.0, 0.0};
		helper.startSequence()
				.thenExecuteFor(8, () -> {
					int now = cube.tickCount;
					for (; ticks[0] < now; ticks[0]++) {
						fallen[0] += fallen[1];
						fallen[1] = CubeRule.fall(fallen[1]);
					}
					check(helper, Math.abs(cube.getY() - start - fallen[0]) < CLOSE, "after " + now + " ticks it fell " + (start - cube.getY()));
				})
				.thenExecuteAfter(30, () -> {
					check(helper, cube.onGround(), "it is not on the ground");
					check(helper, Math.abs(cube.getY() - helper.absoluteVec(new Vec3(0, 1, 0)).y) < CLOSE, "it rests at " + cube.getY());
					check(helper, Math.abs(cube.getX() - helper.absoluteVec(new Vec3(3.5, 0, 0)).x) < CLOSE, "it moved aside to " + cube.getX());
				})
				.thenSucceed();
	}

	/** Four quick hits only hop the cube; the fifth leaves one item of its kind. A pause of the window forgets the hits before it. */
	@GameTest(maxTicks = 60)
	public void fiveQuickHitsDropTheCubesItem(GameTestHelper helper) {
		room(helper);
		CubeEntity quick = cube(helper, Kind.PRISM, new BlockPos(2, 1, 2));
		CubeEntity slow = cube(helper, Kind.WEIGHT, new BlockPos(5, 1, 5));
		double before = quick.getDeltaMovement().y;
		hit(helper, quick, 1);
		check(helper, Math.abs(quick.getDeltaMovement().y - before - CubeRule.HIT_HOP) < CLOSE, "the hop is " + quick.getDeltaMovement().y);
		hit(helper, quick, CubeRule.HITS - 2);
		check(helper, quick.isAlive() && dropped(helper, PortalGunCubes.PRISM_CUBE) == 0, "it went before the fifth hit");
		hit(helper, quick, 1);
		check(helper, quick.isRemoved() && dropped(helper, PortalGunCubes.PRISM_CUBE) == 1,
				dropped(helper, PortalGunCubes.PRISM_CUBE) + " items after the fifth hit");
		checkDropNear(helper, quick.getBoundingBox().getCenter());
		hit(helper, slow, CubeRule.HITS - 1);
		helper.startSequence()
				.thenExecuteAfter(CubeRule.HIT_WINDOW + 1, () -> {
					hit(helper, slow, 1);
					check(helper, slow.isAlive() && dropped(helper, PortalGunCubes.WEIGHT_CUBE) == 0, "the hits before the pause counted");
				})
				.thenSucceed();
	}

	/** A cube solid for a falling one: the second rests on the first. */
	@GameTest(maxTicks = 60)
	public void cubeRestsOnAnotherCube(GameTestHelper helper) {
		room(helper);
		CubeEntity low = cube(helper, Kind.WEIGHT, new BlockPos(3, 1, 3));
		CubeEntity high = cube(helper, Kind.WEIGHT, new BlockPos(3, 3, 3));
		helper.startSequence()
				.thenExecuteAfter(40, () -> check(helper, Math.abs(high.getY() - low.getBoundingBox().maxY) < CLOSE,
						"the upper cube is at " + high.getY() + ", the top of the lower at " + low.getBoundingBox().maxY))
				.thenSucceed();
	}

	/** A pig 0.15 away, out of the cube's own reach, pushes the cube off as a creature that walks into it. */
	@GameTest
	public void creatureBesideACubePushesIt(GameTestHelper helper) {
		room(helper);
		CubeEntity cube = cube(helper, Kind.WEIGHT, new BlockPos(3, 1, 3));
		Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(2, 1, 3));
		double start = cube.getX();
		pig.snapTo(cube.getBoundingBox().minX - 0.15 - pig.getBbWidth() / 2, pig.getY(), cube.getZ());
		helper.startSequence()
				.thenExecuteAfter(5, () -> check(helper, cube.getX() > start + CLOSE, "it moved " + (cube.getX() - start)))
				.thenSucceed();
	}

	/** A prism cube stays lit for the rule's ticks after the beam; a weight cube does not light. */
	@GameTest
	public void prismCubeStaysLitAfterTheBeam(GameTestHelper helper) {
		room(helper);
		CubeEntity prism = cube(helper, Kind.PRISM, new BlockPos(2, 1, 2));
		CubeEntity weight = cube(helper, Kind.WEIGHT, new BlockPos(5, 1, 5));
		prism.lightUp();
		weight.lightUp();
		check(helper, prism.isLit() && !weight.isLit(), "prism " + prism.isLit() + ", weight " + weight.isLit());
		for (int tick = 0; tick < CubeRule.LIT_TICKS; tick++) {
			prism.tick();
			check(helper, prism.isLit(), "dark after " + (tick + 1) + " ticks");
		}
		prism.tick();
		check(helper, !prism.isLit(), "still lit after " + (CubeRule.LIT_TICKS + 1) + " ticks");
		helper.succeed();
	}

	/** Kind, bounce, the mark of a vent and the vent's position are saved under their keys and come back. */
	@GameTest
	public void cubeDataSurvivesSaving(GameTestHelper helper) {
		CompoundTag plain = save(helper, new CubeEntity(PortalGunCubes.TEST_CUBE, helper.getLevel()));
		check(helper, plain.getStringOr("kind", "").equals("weight"), "saved kind " + plain.get("kind"));
		check(helper, !plain.getBooleanOr("bouncy", true) && !plain.getBooleanOr("from_vent", true) && !plain.contains("vent"),
				"a plain cube saved " + plain);
		plain.putString("kind", "prism");
		plain.putBoolean("bouncy", true);
		plain.putBoolean("from_vent", true);
		plain.store("vent", BlockPos.CODEC, new BlockPos(1, 2, 3));
		CubeEntity loaded = load(helper, plain);
		check(helper, loaded.kind() == Kind.PRISM && loaded.isBouncy() && loaded.fromVent(),
				loaded.kind() + ", bouncy " + loaded.isBouncy() + ", from a vent " + loaded.fromVent());
		CompoundTag again = save(helper, loaded);
		for (String key : List.of("kind", "bouncy", "from_vent", "vent")) {
			check(helper, plain.get(key).equals(again.get(key)), key + " came back as " + again.get(key));
		}
		helper.succeed();
	}

	/** A poppy turns a weight cube into a friendly one and is used up, but not a creative player's; a prism cube does not take it. */
	@GameTest
	public void poppyMakesAWeightCubeFriendly(GameTestHelper helper) {
		room(helper);
		CubeEntity weight = cube(helper, Kind.WEIGHT, new BlockPos(2, 1, 2));
		check(helper, click(helper, weight, GameType.SURVIVAL, Items.POPPY) == 1, "the poppy was not used");
		check(helper, weight.kind() == Kind.FRIENDLY, "it is " + weight.kind());
		check(helper, click(helper, weight, GameType.SURVIVAL, Items.POPPY) == 2, "a friendly cube took a poppy");
		CubeEntity creative = cube(helper, Kind.WEIGHT, new BlockPos(5, 1, 2));
		check(helper, click(helper, creative, GameType.CREATIVE, Items.POPPY) == 2, "a creative player lost the poppy");
		check(helper, creative.kind() == Kind.FRIENDLY, "in creative it is " + creative.kind());
		CubeEntity prism = cube(helper, Kind.PRISM, new BlockPos(2, 1, 5));
		check(helper, click(helper, prism, GameType.SURVIVAL, Items.POPPY) == 2 && prism.kind() == Kind.PRISM, "a prism cube took the poppy");
		helper.succeed();
	}

	/** A dyed cube on the floor jumps up again and again; in water it is an ordinary cube. */
	@GameTest(maxTicks = 100)
	public void cyanDyeMakesACubeBounceUntilWater(GameTestHelper helper) {
		room(helper);
		CubeEntity cube = cube(helper, Kind.WEIGHT, new BlockPos(3, 1, 3));
		check(helper, click(helper, cube, GameType.SURVIVAL, Items.DYE.pick(DyeColor.CYAN)) == 1, "the dye was not used");
		check(helper, cube.isBouncy(), "the dye did nothing");
		double floor = helper.absoluteVec(new Vec3(0, 1, 0)).y;
		double[] highest = {0.0};
		helper.runBeforeTestEnd(() -> fill(helper, Blocks.AIR));
		helper.startSequence()
				.thenExecuteFor(60, () -> highest[0] = Math.max(highest[0], cube.getY() - floor))
				.thenExecute(() -> {
					check(helper, highest[0] > 0.5, "its highest jump is " + highest[0]);
					check(helper, cube.isBouncy(), "it stopped bouncing by itself");
					fill(helper, Blocks.WATER);
				})
				.thenExecuteAfter(3, () -> check(helper, !cube.isBouncy(), "it bounces in water"))
				.thenSucceed();
	}

	/** Cyan dye on a friendly cube is kept and does nothing. */
	@GameTest
	public void friendlyCubeRefusesDye(GameTestHelper helper) {
		room(helper);
		CubeEntity cube = cube(helper, Kind.FRIENDLY, new BlockPos(3, 1, 3));
		check(helper, click(helper, cube, GameType.SURVIVAL, Items.DYE.pick(DyeColor.CYAN)) == 2, "the dye was used");
		check(helper, !cube.isBouncy(), "it bounces");
		helper.succeed();
	}

	/** A cube with the mark of a vent: no poppy, the dye works even on a friendly one, and no hit hops it, counts or drops its item. */
	@GameTest
	public void ventCubeTakesDyeButNoPoppyAndNoHit(GameTestHelper helper) {
		room(helper);
		CubeEntity weight = marked(helper, Kind.WEIGHT, new BlockPos(2, 1, 2));
		check(helper, click(helper, weight, GameType.SURVIVAL, Items.POPPY) == 2 && weight.kind() == Kind.WEIGHT, "it took the poppy");
		CubeEntity friendly = marked(helper, Kind.FRIENDLY, new BlockPos(5, 1, 5));
		check(helper, click(helper, friendly, GameType.SURVIVAL, Items.DYE.pick(DyeColor.CYAN)) == 1 && friendly.isBouncy(), "it took no dye");
		Vec3 speed = weight.getDeltaMovement();
		hit(helper, weight, CubeRule.HITS);
		check(helper, weight.isAlive() && dropped(helper, PortalGunCubes.WEIGHT_CUBE) == 0, "five hits dropped its item");
		check(helper, weight.getDeltaMovement().equals(speed), "a hit hopped it");
		helper.succeed();
	}

	/**
	 * A marked cube whose data names no vent, or a place where there is none, is gone at its first tick
	 * and leaves nothing; one whose vent is in a chunk that is not loaded stays.
	 */
	@GameTest(maxTicks = 40)
	public void markedCubeWithNoVentRemovesItself(GameTestHelper helper) {
		room(helper);
		CubeEntity unnamed = marked(helper, Kind.WEIGHT, new BlockPos(2, 1, 2), null);
		CubeEntity orphan = marked(helper, Kind.WEIGHT, new BlockPos(5, 1, 2), helper.absolutePos(VENT));
		CubeEntity waiting = marked(helper, Kind.WEIGHT, new BlockPos(2, 1, 5));
		unnamed.tick();
		orphan.tick();
		check(helper, unnamed.isRemoved(), "the cube that names no vent stays");
		check(helper, orphan.isRemoved(), "the cube whose vent is not there stays");
		helper.startSequence()
				.thenExecuteAfter(20, () -> {
					check(helper, waiting.isAlive() && entities(helper, CubeEntity.class).equals(List.of(waiting)),
							"left: " + entities(helper, CubeEntity.class));
					check(helper, entities(helper, ItemEntity.class).isEmpty(), "a cube left an item");
				})
				.thenSucceed();
	}

	/** In each period a hurt player with two friendly cubes deep in the inventory heals once; one without does not. */
	@GameTest(maxTicks = 250)
	public void friendlyCubeInTheInventoryHeals(GameTestHelper helper) {
		room(helper);
		ServerPlayer carrier = hurtPlayer(helper, new Vec3(2.5, 1.0, 2.5));
		ServerPlayer other = hurtPlayer(helper, new Vec3(5.5, 1.0, 5.5));
		carrier.getInventory().setItem(20, new ItemStack(PortalGunCubes.FRIENDLY_CUBE));
		carrier.getInventory().setItem(30, new ItemStack(PortalGunCubes.FRIENDLY_CUBE));
		float[] health = {0.0F};
		helper.startSequence()
				// Half-way between two heals, so that the next period holds exactly one.
				.thenWaitUntil(() -> check(helper, helper.getLevel().getServer().getTickCount() % CubeRule.HEAL_PERIOD == CubeRule.HEAL_PERIOD / 2,
						"waiting for the middle of a period"))
				.thenExecute(() -> health[0] = carrier.getHealth())
				.thenExecuteAfter(CubeRule.HEAL_PERIOD, () -> {
					check(helper, carrier.getHealth() - health[0] == CubeRule.HEAL, "it healed " + (carrier.getHealth() - health[0]));
					check(helper, other.getHealth() == HURT, "the player without a cube is at " + other.getHealth());
				})
				.thenSucceed();
	}

	/** Refused on a top face and under air or glass; under stone it hangs, holds one small cube of its kind and uses up the item. */
	@GameTest
	public void ventHangsOnlyUnderASolidBlock(GameTestHelper helper) {
		room(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		check(helper, use(helper, player, PortalGunCubes.PRISM_CUBE_VENT, new BlockPos(3, 0, 3), Direction.UP) == 1, "placed on a top face");
		check(helper, use(helper, player, PortalGunCubes.PRISM_CUBE_VENT, new BlockPos(3, 7, 3), Direction.DOWN) == 1, "placed under glass");
		helper.setBlock(VENT.above(), Blocks.STONE);
		helper.setBlock(VENT.west(), Blocks.STONE);
		check(helper, use(helper, player, PortalGunCubes.PRISM_CUBE_VENT, VENT.west(), Direction.UP) == 1, "placed on the top of a side block");
		check(helper, use(helper, player, PortalGunCubes.PRISM_CUBE_VENT, VENT.west(), Direction.EAST) == 0, "not placed from the side");
		check(helper, vent(helper).kind() == Kind.PRISM, "its kind is " + vent(helper).kind());
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					List<CubeEntity> cubes = entities(helper, CubeEntity.class);
					check(helper, cubes.size() == 1 && cubes.getFirst().isStored() && cubes.getFirst().kind() == Kind.PRISM, "it holds " + cubes);
					check(helper, cubes.getFirst().getBoundingBox().getXsize() < 0.06, "the stored cube is not small: " + cubes.getFirst().getBoundingBox().getXsize());
					check(helper, cubes.getFirst().blockPosition().equals(helper.absolutePos(VENT)), "stored at " + cubes.getFirst().position());
				})
				.thenSucceed();
	}

	/** On a signal the vent opens, lets its cube fall at the release tick and holds a new one after the refill tick. */
	@GameTest(maxTicks = 100)
	public void risingEdgeReleasesACubeAndRefills(GameTestHelper helper) {
		room(helper);
		hangVent(helper, PortalGunCubes.FRIENDLY_CUBE_VENT);
		helper.startSequence()
				.thenExecuteAfter(5, () -> signal(helper, true))
				.thenExecuteAfter(5, () -> {
					check(helper, helper.getBlockState(VENT).getValue(CubeVentBlock.OPEN), "it looks closed");
					check(helper, released(helper).isEmpty(), "a cube fell too early");
				})
				.thenExecuteAfter(CubeRule.Vent.CLOSE_AT, () -> {
					check(helper, released(helper).size() == 1 && entities(helper, CubeEntity.class).size() == 1, "released " + released(helper));
					CubeEntity cube = released(helper).getFirst();
					check(helper, cube.kind() == Kind.FRIENDLY && cube.fromVent(), cube.kind() + ", from a vent " + cube.fromVent());
					check(helper, Math.abs(cube.getBoundingBox().getXsize() - CubeRule.SIZE) < CLOSE, "its side is " + cube.getBoundingBox().getXsize());
					check(helper, cube.getY() < helper.absolutePos(VENT).getY() - 1, "it did not fall: " + cube.getY());
				})
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT - CubeRule.Vent.CLOSE_AT, () -> {
					check(helper, !helper.getBlockState(VENT).getValue(CubeVentBlock.OPEN), "it still looks open");
					check(helper, released(helper).size() == 1 && entities(helper, CubeEntity.class).size() == 2,
							"after the refill " + entities(helper, CubeEntity.class));
				})
				.thenSucceed();
	}

	/** A second signal destroys the cube of the first and releases another: there is never more than one. */
	@GameTest(maxTicks = 180)
	public void secondEdgeDestroysTheFirstReleasedCube(GameTestHelper helper) {
		room(helper);
		hangVent(helper, PortalGunCubes.WEIGHT_CUBE_VENT);
		CubeEntity[] first = {null};
		helper.startSequence()
				.thenExecuteAfter(5, () -> signal(helper, true))
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT + 5, () -> {
					check(helper, released(helper).size() == 1, "the first signal released " + released(helper));
					first[0] = released(helper).getFirst();
					signal(helper, false);
				})
				.thenExecuteAfter(5, () -> {
					check(helper, first[0].isAlive(), "the end of the signal destroyed the cube");
					signal(helper, true);
				})
				.thenExecuteAfter(5, () -> check(helper, first[0].isRemoved() && released(helper).isEmpty(), "the second signal left the first cube"))
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT, () -> check(helper, released(helper).size() == 1, "released " + released(helper)))
				.thenSucceed();
	}

	/** While the signal stays, a vent replaces a released cube that is gone. */
	@GameTest(maxTicks = 180)
	public void poweredVentReplacesALostCube(GameTestHelper helper) {
		room(helper);
		hangVent(helper, PortalGunCubes.WEIGHT_CUBE_VENT);
		helper.startSequence()
				.thenExecuteAfter(5, () -> signal(helper, true))
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT + 5, () -> {
					check(helper, released(helper).size() == 1, "released " + released(helper));
					released(helper).getFirst().discard();
				})
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT, () -> check(helper, released(helper).size() == 1, "it was not replaced"))
				.thenSucceed();
	}

	/**
	 * A vent that goes leaves one item of its kind and no cube, stored or released: broken by a survival
	 * player, by a creative one, or with the block above taken away.
	 */
	@GameTest(maxTicks = 250)
	public void breakingTheVentRemovesItsCubes(GameTestHelper helper) {
		room(helper);
		GameTestSequence sequence = helper.startSequence();
		breakAndCheck(helper, sequence, "a survival break", () -> breakAs(helper, GameType.SURVIVAL));
		breakAndCheck(helper, sequence, "a creative break", () -> breakAs(helper, GameType.CREATIVE));
		breakAndCheck(helper, sequence, "no block above", () -> helper.setBlock(VENT.above(), Blocks.AIR));
		sequence.thenSucceed();
	}

	private static void breakAndCheck(GameTestHelper helper, GameTestSequence sequence, String how, Runnable removal) {
		sequence.thenExecute(() -> {
			hangVent(helper, PortalGunCubes.PRISM_CUBE_VENT);
			signal(helper, true);
		}).thenExecuteAfter(CubeRule.Vent.REFILL_AT + 5, () -> {
			check(helper, entities(helper, CubeEntity.class).size() == 2, how + ": before it " + entities(helper, CubeEntity.class));
			signal(helper, false);
			removal.run();
		}).thenExecuteAfter(2, () -> {
			helper.assertBlockPresent(Blocks.AIR, VENT);
			check(helper, entities(helper, CubeEntity.class).isEmpty(), how + " left " + entities(helper, CubeEntity.class));
			check(helper, dropped(helper, PortalGunCubes.PRISM_CUBE_VENT) == 1,
					how + " dropped " + dropped(helper, PortalGunCubes.PRISM_CUBE_VENT) + " vents");
			entities(helper, ItemEntity.class).forEach(Entity::discard);
		});
	}

	/** A player of {@code mode} mines the vent out, through the game's own path. */
	private static void breakAs(GameTestHelper helper, GameType mode) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)));
		player.setGameMode(mode);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		boolean broken = player.gameMode.destroyBlock(helper.absolutePos(VENT));
		helper.getLevel().getServer().getPlayerList().remove(player);
		check(helper, broken, "the " + mode + " player did not break the vent");
	}

	/** Sand above a vent falls as soon as a neighbour changes; the vent goes with it and leaves its item. */
	@GameTest
	public void sandAboveAVentFallsWithIt(GameTestHelper helper) {
		room(helper);
		hangVent(helper, PortalGunCubes.FRIENDLY_CUBE_VENT);
		helper.setBlock(VENT.above().above(), Blocks.STONE);
		helper.setBlock(VENT.above(), Blocks.SAND);
		helper.setBlock(VENT.east(), Blocks.STONE);
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					check(helper, !helper.getBlockState(VENT.above()).is(Blocks.SAND), "the sand stays");
					check(helper, !helper.getBlockState(VENT).is(PortalGunCubes.CUBE_VENT), "the vent stays");
					check(helper, dropped(helper, PortalGunCubes.FRIENDLY_CUBE_VENT) == 1, "no vent item");
				})
				.thenSucceed();
	}

	/**
	 * Kind and signal are saved under their keys. The vent and its two cubes, taken away and loaded
	 * again, know each other: no third cube comes, and the next signal destroys the released one.
	 */
	@GameTest(maxTicks = 200)
	public void ventAndItsCubesSurviveSaving(GameTestHelper helper) {
		room(helper);
		hangVent(helper, PortalGunCubes.PRISM_CUBE_VENT);
		CubeEntity[] again = {null};
		helper.startSequence()
				.thenExecuteAfter(5, () -> signal(helper, true))
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT + 5, () -> {
					CompoundTag block = saveVent(helper);
					check(helper, block.getStringOr("kind", "").equals("prism") && block.getBooleanOr("powered", false), "the vent saved " + block);
					List<CompoundTag> cubes = entities(helper, CubeEntity.class).stream().map(cube -> save(helper, cube)).toList();
					check(helper, cubes.size() == 2, cubes.size() + " cubes before");
					entities(helper, CubeEntity.class).forEach(Entity::discard);
					loadVent(helper, block);
					cubes.forEach(tag -> comeBack(helper, tag));
				})
				.thenExecuteAfter(5, () -> {
					check(helper, vent(helper).kind() == Kind.PRISM, "it came back " + vent(helper).kind());
					check(helper, entities(helper, CubeEntity.class).size() == 2 && released(helper).size() == 1,
							"after loading " + entities(helper, CubeEntity.class));
					again[0] = released(helper).getFirst();
					signal(helper, false);
				})
				.thenExecuteAfter(5, () -> signal(helper, true))
				.thenExecuteAfter(5, () -> check(helper, again[0].isRemoved(), "the vent does not know the cube it released before"))
				.thenSucceed();
	}

	/** Used on the floor, the item leaves a radio that is on, at the player's yaw to 45 degrees less half a turn; in the air it falls. */
	@GameTest(maxTicks = 60)
	public void radioItemPlacesARadioTurnedToThePlayer(GameTestHelper helper) {
		room(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setYRot(50.0F);
		check(helper, use(helper, player, PortalGunCubes.RADIO_ITEM, new BlockPos(3, 0, 3), Direction.UP) == 0, "the item is still there");
		RadioEntity radio = onlyRadio(helper);
		check(helper, radio.isOn() && radio.piece() == 1, "on " + radio.isOn() + ", piece " + radio.piece());
		check(helper, Mth.wrapDegrees(radio.getYRot()) == 45.0F - 180.0F, "player at 50: " + radio.getYRot());
		check(helper, radio.position().distanceTo(helper.absoluteVec(new Vec3(3.5, 1.0, 3.5))) < CLOSE, "it stands at " + radio.position());
		radio.snapTo(helper.absoluteVec(new Vec3(3.5, 5.0, 3.5)));
		helper.startSequence()
				.thenExecuteAfter(30, () -> check(helper, radio.position().distanceTo(helper.absoluteVec(new Vec3(3.5, 1.0, 3.5))) < CLOSE,
						"it fell to " + radio.position()))
				.thenSucceed();
	}

	/** From piece 21, each second one piece more: 22 next, then 1 again. */
	@GameTest(maxTicks = 60)
	public void radioStepsThroughItsPiecesAndWraps(GameTestHelper helper) {
		room(helper);
		RadioEntity radio = radio(helper, 21, true);
		helper.startSequence()
				.thenExecuteAfter(5, () -> check(helper, radio.piece() == 22, "after piece 21 comes " + radio.piece()))
				.thenExecuteAfter(RadioEntity.PIECE_TICKS, () -> check(helper, radio.piece() == 1, "after piece 22 comes " + radio.piece()))
				.thenExecuteAfter(RadioEntity.PIECE_TICKS, () -> check(helper, radio.piece() == 2, "after piece 1 comes " + radio.piece()))
				.thenSucceed();
	}

	/** A click turns it off, back at piece 1, where it stays; the next click starts it at once. */
	@GameTest(maxTicks = 60)
	public void clickTurnsTheRadioOffAndBackToPieceOne(GameTestHelper helper) {
		room(helper);
		RadioEntity radio = radio(helper, 7, true);
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					check(helper, radio.piece() == 8, "before the click its piece is " + radio.piece());
					click(helper, radio, GameType.SURVIVAL, Items.STICK);
					check(helper, !radio.isOn() && radio.piece() == 1, "on " + radio.isOn() + ", piece " + radio.piece());
				})
				.thenExecuteAfter(RadioEntity.PIECE_TICKS + 5, () -> {
					check(helper, radio.piece() == 1, "off, it went to piece " + radio.piece());
					click(helper, radio, GameType.SURVIVAL, Items.STICK);
					check(helper, radio.isOn(), "the second click did not turn it on");
				})
				.thenExecuteAfter(2, () -> check(helper, radio.piece() == 2, "on again, its next piece is " + radio.piece()))
				.thenSucceed();
	}

	/** Fire does nothing to a radio; one blow removes it and leaves one item. */
	@GameTest
	public void hittingTheRadioDropsItsItem(GameTestHelper helper) {
		room(helper);
		RadioEntity radio = radio(helper, 1, true);
		radio.hurtServer(helper.getLevel(), helper.getLevel().damageSources().inFire(), 1.0F);
		check(helper, radio.isAlive(), "fire removed it");
		hit(helper, radio, 2);
		check(helper, radio.isRemoved(), "a blow left it");
		check(helper, dropped(helper, PortalGunCubes.RADIO_ITEM) == 1, dropped(helper, PortalGunCubes.RADIO_ITEM) + " radios dropped");
		checkDropNear(helper, radio.position());
		helper.succeed();
	}

	/** Whether it is on and its piece are saved under their keys and come back. */
	@GameTest
	public void radioDataSurvivesSaving(GameTestHelper helper) {
		room(helper);
		CompoundTag playing = save(helper, radio(helper, 13, true));
		check(helper, playing.getBooleanOr("on", false) && playing.getIntOr("piece", 0) == 13, "saved " + playing);
		CompoundTag silent = save(helper, radio(helper, 1, false));
		check(helper, !silent.getBooleanOr("on", true) && silent.getIntOr("piece", 0) == 1, "saved " + silent);
		helper.succeed();
	}

	/** Each disc, used on a jukebox, goes in and plays its own song, with that song's comparator signal. */
	@GameTest
	public void discPlaysInAJukebox(GameTestHelper helper) {
		room(helper);
		List<Item> discs = List.of(PortalGunCubes.STILL_ALIVE_DISC, PortalGunCubes.RADIO_LOOP_DISC, PortalGunCubes.WANT_YOU_GONE_DISC);
		List<String> songs = List.of("still_alive", "radio_loop", "want_you_gone");
		List<Integer> comparators = List.of(1, 2, 1);
		for (int i = 0; i < discs.size(); i++) {
			BlockPos cell = new BlockPos(1 + 2 * i, 1, 3);
			helper.setBlock(cell, Blocks.JUKEBOX);
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(discs.get(i)));
			helper.useBlock(cell, player);
			JukeboxBlockEntity jukebox = helper.getBlockEntity(cell, JukeboxBlockEntity.class);
			check(helper, jukebox.getTheItem().is(discs.get(i)) && player.getMainHandItem().isEmpty(), songs.get(i) + ": the disc did not go in");
			JukeboxSong song = jukebox.getSongPlayer().getSong();
			Identifier id = song == null ? null : helper.getLevel().registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG).getKey(song);
			check(helper, GoodOldTimes.id(songs.get(i)).equals(id), "it plays " + id + ", not " + songs.get(i));
			check(helper, song.comparatorOutput() == comparators.get(i), songs.get(i) + ": comparator " + song.comparatorOutput());
			jukebox.clearContent();
		}
		helper.succeed();
	}

	/** A radio in the middle of the room with the data given, as loaded from a saved world. */
	private static RadioEntity radio(GameTestHelper helper, int piece, boolean on) {
		CompoundTag tag = new CompoundTag();
		tag.putInt("piece", piece);
		tag.putBoolean("on", on);
		RadioEntity radio = new RadioEntity(PortalGunCubes.TEST_RADIO, helper.getLevel());
		radio.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		radio.snapTo(helper.absoluteVec(new Vec3(3.5, 1.0, 3.5)));
		helper.getLevel().addFreshEntity(radio);
		return radio;
	}

	private static RadioEntity onlyRadio(GameTestHelper helper) {
		List<RadioEntity> radios = entities(helper, RadioEntity.class);
		check(helper, radios.size() == 1, radios.size() + " radios");
		return radios.getFirst();
	}

	/** With both places taken, one more cube of the vent is discarded, in the vent's cell or out of it. */
	@GameTest(maxTicks = 100)
	public void extraCubeOfAVentIsDiscarded(GameTestHelper helper) {
		room(helper);
		hangVent(helper, PortalGunCubes.WEIGHT_CUBE_VENT);
		helper.startSequence()
				.thenExecuteAfter(5, () -> signal(helper, true))
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT + 5, () -> {
					List<CubeEntity> own = entities(helper, CubeEntity.class);
					check(helper, own.size() == 2, "before it has " + own);
					CubeEntity inside = marked(helper, Kind.WEIGHT, VENT, helper.absolutePos(VENT));
					CubeEntity outside = marked(helper, Kind.WEIGHT, new BlockPos(1, 1, 1), helper.absolutePos(VENT));
					inside.tick();
					outside.tick();
					check(helper, inside.isRemoved() && outside.isRemoved(), "inside gone " + inside.isRemoved() + ", outside " + outside.isRemoved());
					check(helper, own.stream().allMatch(Entity::isAlive) && entities(helper, CubeEntity.class).size() == 2,
							"after it has " + entities(helper, CubeEntity.class));
				})
				.thenSucceed();
	}

	/**
	 * While the released cube is in an unloaded chunk a vent with a steady signal makes no other, and the
	 * cube that comes back is still the vent's. The test world keeps its chunks, so the unloading is done
	 * by hand: the cube is saved and taken out for the reason the game gives then, and its data is loaded
	 * into a new entity.
	 */
	@GameTest(maxTicks = 250)
	public void unloadedReleasedCubeIsNotReplaced(GameTestHelper helper) {
		room(helper);
		hangVent(helper, PortalGunCubes.WEIGHT_CUBE_VENT);
		CompoundTag[] away = {null};
		CubeEntity[] back = {null};
		helper.startSequence()
				.thenExecuteAfter(5, () -> signal(helper, true))
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT + 5, () -> away[0] = unload(helper, released(helper).getFirst()))
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT + 5, () -> {
					check(helper, entities(helper, CubeEntity.class).size() == 1 && released(helper).isEmpty(),
							"while it is away there are " + entities(helper, CubeEntity.class));
					back[0] = comeBack(helper, away[0]);
				})
				.thenExecuteAfter(5, () -> {
					check(helper, back[0].isAlive() && entities(helper, CubeEntity.class).size() == 2,
							"with it back there are " + entities(helper, CubeEntity.class));
					signal(helper, false);
				})
				.thenExecuteAfter(5, () -> signal(helper, true))
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT + 5, () -> check(helper, back[0].isRemoved() && released(helper).size() == 1
						&& entities(helper, CubeEntity.class).size() == 2, "after the next signal there are " + entities(helper, CubeEntity.class)))
				.thenSucceed();
	}

	/**
	 * A new signal while the released cube is in an unloaded chunk: whether that cube comes back during
	 * the cycle, before the stored one falls, or after it, one released cube is left, the new one. The
	 * unloading is done by hand, as in {@link #unloadedReleasedCubeIsNotReplaced}.
	 */
	@GameTest(maxTicks = 300)
	public void unloadedReleasedCubeGivesWayToTheNextOne(GameTestHelper helper) {
		room(helper);
		hangVent(helper, PortalGunCubes.WEIGHT_CUBE_VENT);
		GameTestSequence sequence = helper.startSequence()
				.thenExecuteAfter(5, () -> signal(helper, true))
				.thenIdle(CubeRule.Vent.REFILL_AT + 5);
		for (int returnsAfter : new int[] {CubeRule.Vent.RELEASE_AT / 2, CubeRule.Vent.CLOSE_AT}) {
			CompoundTag[] away = {null};
			CubeEntity[] back = {null};
			sequence.thenExecute(() -> {
				away[0] = unload(helper, released(helper).getFirst());
				signal(helper, false);
			}).thenExecuteAfter(5, () -> signal(helper, true))
					.thenExecuteAfter(returnsAfter, () -> back[0] = comeBack(helper, away[0]))
					.thenExecuteAfter(CubeRule.Vent.REFILL_AT + 5, () -> check(helper, back[0].isRemoved() && released(helper).size() == 1
							&& entities(helper, CubeEntity.class).size() == 2,
							"back " + returnsAfter + " ticks after the signal, there are " + entities(helper, CubeEntity.class)));
		}
		sequence.thenSucceed();
	}

	/**
	 * Vent and cubes loaded together with the signal held: the vent knows both and starts nothing. With
	 * the cubes some ticks late it starts a cycle, as it finds no released cube, and still ends with two.
	 * The test world keeps its chunks, so block entity and cubes are replaced by hand by new ones with
	 * their saved data.
	 */
	@GameTest(maxTicks = 250)
	public void reloadWithTheSignalHeldLeavesTwoCubes(GameTestHelper helper) {
		room(helper);
		hangVent(helper, PortalGunCubes.WEIGHT_CUBE_VENT);
		List<CompoundTag> late = new ArrayList<>();
		List<CubeEntity> together = new ArrayList<>();
		helper.startSequence()
				.thenExecuteAfter(5, () -> signal(helper, true))
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT + 5, () -> {
					List<CompoundTag> cubes = unloadAll(helper);
					loadVent(helper, saveVent(helper));
					cubes.forEach(tag -> together.add(comeBack(helper, tag)));
				})
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT + 5, () -> {
					check(helper, together.size() == 2 && together.stream().allMatch(Entity::isAlive) && entities(helper, CubeEntity.class).size() == 2,
							"loaded together, there are " + entities(helper, CubeEntity.class));
					late.addAll(unloadAll(helper));
					loadVent(helper, saveVent(helper));
				})
				.thenExecuteAfter(CubeRule.Vent.RELEASE_AT / 2, () -> late.forEach(tag -> comeBack(helper, tag)))
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT + 5, () -> check(helper, late.size() == 2 && released(helper).size() == 1
						&& entities(helper, CubeEntity.class).size() == 2, "with the cubes late, there are " + entities(helper, CubeEntity.class)))
				.thenSucceed();
	}

	/**
	 * A released cube that loads before its vent waits for it and is then its released cube: one more is
	 * discarded. The vent stands in a far chunk loaded within one tick, so that tick of the cubes is run
	 * by hand.
	 */
	@GameTest(maxTicks = 40)
	public void cubeThatLoadsBeforeItsVentWaitsForIt(GameTestHelper helper) {
		room(helper);
		BlockPos far = farVent(helper);
		CubeEntity first = marked(helper, Kind.WEIGHT, new BlockPos(2, 1, 2), far);
		helper.startSequence()
				.thenExecuteAfter(10, () -> {
					check(helper, first.isAlive() && entities(helper, CubeEntity.class).size() == 1, "before its vent loads it is gone");
					helper.getLevel().getChunk(far);
					helper.getLevel().setBlockAndUpdate(far.above(), Blocks.STONE.defaultBlockState());
					helper.getLevel().setBlockAndUpdate(far, PortalGunCubes.CUBE_VENT.defaultBlockState());
					first.tick();
					CubeEntity second = marked(helper, Kind.WEIGHT, new BlockPos(5, 1, 5), far);
					second.tick();
					check(helper, first.isAlive() && !first.isStored() && second.isRemoved() && entities(helper, CubeEntity.class).size() == 1,
							"with its vent there are " + entities(helper, CubeEntity.class));
					helper.getLevel().setBlockAndUpdate(far, Blocks.AIR.defaultBlockState());
					check(helper, first.isRemoved(), "the vent that went did not know the cube");
					helper.getLevel().setBlockAndUpdate(far.above(), Blocks.AIR.defaultBlockState());
				})
				.thenSucceed();
	}

	private static CompoundTag saveVent(GameTestHelper helper) {
		return vent(helper).saveWithoutMetadata(helper.getLevel().registryAccess());
	}

	/** Puts a new block entity with the data of {@code tag} in the place of the vent's. */
	private static void loadVent(GameTestHelper helper, CompoundTag tag) {
		CubeVentBlockEntity loaded = new CubeVentBlockEntity(helper.absolutePos(VENT), helper.getBlockState(VENT));
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		helper.getLevel().setBlockEntity(loaded);
	}

	/** Takes {@code cube} out of the world as the unloading of its chunk does; its data. */
	private static CompoundTag unload(GameTestHelper helper, CubeEntity cube) {
		CompoundTag tag = save(helper, cube);
		cube.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
		return tag;
	}

	private static List<CompoundTag> unloadAll(GameTestHelper helper) {
		return entities(helper, CubeEntity.class).stream().map(cube -> unload(helper, cube)).toList();
	}

	/** The cube of {@code tag}, the same by its id, in the world again. */
	private static CubeEntity comeBack(GameTestHelper helper, CompoundTag tag) {
		CubeEntity cube = load(helper, tag);
		check(helper, helper.getLevel().addFreshEntity(cube), "the cube could not come back");
		return cube;
	}

	/** Puts stone above {@link #VENT} and hangs the vent of {@code item} under it. */
	private static void hangVent(GameTestHelper helper, Item item) {
		helper.setBlock(VENT.above(), Blocks.STONE);
		check(helper, use(helper, helper.makeMockPlayer(GameType.SURVIVAL), item, VENT.above(), Direction.DOWN) == 0, "the vent was not placed");
	}

	private static CubeVentBlockEntity vent(GameTestHelper helper) {
		return helper.getBlockEntity(VENT, CubeVentBlockEntity.class);
	}

	/** Turns the vent's redstone signal on or off. */
	private static void signal(GameTestHelper helper, boolean on) {
		helper.setBlock(VENT.east(), on ? Blocks.REDSTONE_BLOCK : Blocks.AIR);
	}

	/** The cubes out of their vents. */
	private static List<CubeEntity> released(GameTestHelper helper) {
		return entities(helper, CubeEntity.class).stream().filter(cube -> !cube.isStored()).toList();
	}

	/** A player at {@link #HURT} health, too hungry to heal alone, at a place of the test until its end. */
	private static ServerPlayer hurtPlayer(GameTestHelper helper, Vec3 at) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(at));
		player.setHealth(HURT);
		player.getFoodData().setFoodLevel(10);
		helper.runBeforeTestEnd(() -> helper.getLevel().getServer().getPlayerList().remove(player));
		return player;
	}

	/** A player of {@code mode} clicks {@code entity} with two {@code item}; how many are left. */
	private static int click(GameTestHelper helper, Entity entity, GameType mode, Item item) {
		Player player = helper.makeMockPlayer(mode);
		player.getAbilities().instabuild = mode == GameType.CREATIVE;
		ItemStack stack = new ItemStack(item, 2);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		entity.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		return stack.getCount();
	}

	/** Fills the inside of the room. */
	private static void fill(GameTestHelper helper, Block block) {
		BlockPos.betweenClosed(1, 1, 1, 6, 6, 6).forEach(pos -> helper.setBlock(pos, block));
	}

	/** A cube with the mark of a vent that is in a chunk nobody loads. */
	private static CubeEntity marked(GameTestHelper helper, Kind kind, BlockPos cell) {
		return marked(helper, kind, cell, farVent(helper));
	}

	/** A position some thousand chunks away from every test. */
	private static BlockPos farVent(GameTestHelper helper) {
		BlockPos far = helper.absolutePos(VENT).offset(0, 0, 40_000);
		check(helper, !helper.getLevel().hasChunkAt(far), "the far chunk is loaded");
		return far;
	}

	/** A cube with the mark of a vent and that vent's position, or none. */
	private static CubeEntity marked(GameTestHelper helper, Kind kind, BlockPos cell, @Nullable BlockPos vent) {
		CompoundTag tag = save(helper, new CubeEntity(PortalGunCubes.TEST_CUBE, helper.getLevel()));
		tag.putString("kind", kind.serialName());
		tag.putBoolean("from_vent", true);
		tag.storeNullable("vent", BlockPos.CODEC, vent);
		CubeEntity cube = load(helper, tag);
		cube.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(cell)));
		helper.getLevel().addFreshEntity(cube);
		return cube;
	}

	private static CubeEntity cube(GameTestHelper helper, Kind kind, BlockPos cell) {
		return CubeEntity.place(helper.getLevel(), helper.absolutePos(cell), kind, 0.0F);
	}

	/** A player's blows, one after the other. */
	private static void hit(GameTestHelper helper, Entity entity, int times) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (int i = 0; i < times; i++) {
			entity.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1.0F);
		}
	}

	/** The one item in the room, dropped in this tick, is 0.15 to 0.85 of a block from {@code from} on each axis and cannot be picked up yet. */
	private static void checkDropNear(GameTestHelper helper, Vec3 from) {
		ItemEntity item = entities(helper, ItemEntity.class).getFirst();
		Vec3 offset = item.position().subtract(from);
		for (double axis : new double[] {offset.x, offset.y, offset.z}) {
			check(helper, axis > 0.15 - CLOSE && axis < 0.85 + CLOSE, "the item is " + offset + " away");
		}
		check(helper, item.hasPickUpDelay(), "the item can be picked up at once");
	}

	/** How many {@code item} lie in the room. */
	private static int dropped(GameTestHelper helper, Item item) {
		return entities(helper, ItemEntity.class).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item))
				.mapToInt(ItemStack::getCount).sum();
	}

	private static <T extends Entity> List<T> entities(GameTestHelper helper, Class<T> type) {
		return helper.getLevel().getEntitiesOfClass(type, helper.absoluteAABB(new AABB(0, 0, 0, ROOM, ROOM, ROOM)));
	}

	/** The one cube there is stands in the middle of {@code cell}; it is taken away. */
	private static CubeEntity takeCube(GameTestHelper helper, BlockPos cell) {
		List<CubeEntity> cubes = entities(helper, CubeEntity.class);
		check(helper, cubes.size() == 1, cubes.size() + " cubes");
		CubeEntity cube = cubes.getFirst();
		Vec3 centre = Vec3.atCenterOf(helper.absolutePos(cell));
		check(helper, cube.getBoundingBox().getCenter().distanceTo(centre) < CLOSE, "the cube is not in " + cell + " but at " + cube.position());
		cube.discard();
		return cube;
	}

	/** A survival player with {@code yaw} uses {@code item} on the top of {@code floor}; the cube that stands there. */
	private static CubeEntity useOnFloor(GameTestHelper helper, Item item, BlockPos floor, float yaw) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setYRot(yaw);
		check(helper, use(helper, player, item, floor, Direction.UP) == 0, "the item is still there");
		List<CubeEntity> placed = helper.getLevel().getEntitiesOfClass(CubeEntity.class, new AABB(helper.absolutePos(floor.above())));
		check(helper, placed.size() == 1, placed.size() + " cubes on the clicked block");
		return placed.getFirst();
	}

	/** {@code player} uses one {@code item} on a face of {@code clicked}; how many are left. */
	private static int use(GameTestHelper helper, Player player, Item item, BlockPos clicked, Direction face) {
		ItemStack stack = new ItemStack(item);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos pos = helper.absolutePos(clicked);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false)));
		return stack.getCount();
	}

	/** A closed glass box, empty inside from 1 to 6 on every axis. */
	private static void room(GameTestHelper helper) {
		int last = ROOM - 1;
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, last, last, last)) {
			boolean wall = pos.getX() % last == 0 || pos.getY() % last == 0 || pos.getZ() % last == 0;
			helper.setBlock(pos, wall ? Blocks.GLASS : Blocks.AIR);
		}
	}

	private static CompoundTag save(GameTestHelper helper, Entity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		entity.saveWithoutId(output);
		return output.buildResult();
	}

	/** A cube with the data of {@code tag}, not added to the level. */
	private static CubeEntity load(GameTestHelper helper, CompoundTag tag) {
		CubeEntity loaded = new CubeEntity(PortalGunCubes.TEST_CUBE, helper.getLevel());
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		return loaded;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
