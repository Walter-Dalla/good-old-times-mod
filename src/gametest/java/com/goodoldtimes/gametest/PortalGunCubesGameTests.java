package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.portalgun.CubeEntity;
import com.goodoldtimes.portalgun.PortalGunCubes;
import com.goodoldtimes.portalgun.rule.CubeRule;
import com.goodoldtimes.portalgun.rule.CubeRule.Kind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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

	/** A cube with the mark of a vent, whose vent is not known. */
	private static CubeEntity marked(GameTestHelper helper, Kind kind, BlockPos cell) {
		CompoundTag tag = save(helper, new CubeEntity(PortalGunCubes.TEST_CUBE, helper.getLevel()));
		tag.putString("kind", kind.serialName());
		tag.putBoolean("from_vent", true);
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
