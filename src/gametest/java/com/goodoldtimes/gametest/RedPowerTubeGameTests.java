package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerMicroKit.aim;
import static com.goodoldtimes.gametest.RedPowerMicroKit.click;
import static com.goodoldtimes.gametest.RedPowerMicroKit.dropped;
import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.isHost;
import static com.goodoldtimes.gametest.RedPowerMicroKit.part;
import static com.goodoldtimes.gametest.RedPowerMicroKit.player;
import static com.goodoldtimes.gametest.RedPowerMicroKit.put;

import java.util.List;

import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.RedPowerTubes;
import com.goodoldtimes.redpower.TubeBlockItem;
import com.goodoldtimes.redpower.TubeCore;
import com.goodoldtimes.redpower.TubePort;
import com.goodoldtimes.redpower.machine.TubeItem;
import com.goodoldtimes.redpower.machine.TubeKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The pneumatic tubes of RedPower 2 in the world: placed, joined, moving items, painted and carrying a signal. */
public final class RedPowerTubeGameTests {
	private static final BlockPos MIDDLE = new BlockPos(3, 3, 3);
	private static final int ALL_FACES = 0b111111;
	private static final String STONE = "minecraft:stone";

	static {
		RedPowerMicroKit.register();
	}

	// ---- what the tests share ----

	private static TubeCore tube(GameTestHelper helper, BlockPos pos, TubeKind kind) {
		TubeCore core = new TubeCore(kind);
		helper.assertTrue(MicroHostSwap.place(helper.getLevel(), helper.absolutePos(pos), RedPowerTubes.TUBE_BLOCK, core), "the tube was refused at " + pos);
		return core;
	}

	/** The tube that is at a place now, which is another after a reload. */
	private static TubeCore tubeAt(GameTestHelper helper, BlockPos pos) {
		return (TubeCore) helper.getBlockEntity(pos, MicroHostBlockEntity.class).core();
	}

	private static TubePort port(GameTestHelper helper, BlockPos pos) {
		return TubePort.LOOKUP.find(helper.getLevel(), helper.absolutePos(pos), null);
	}

	private static TubeItem<ItemStack> item(ItemStack stack, Direction side) {
		TubeItem<ItemStack> item = new TubeItem<>(stack);
		item.side = side.get3DDataValue();
		return item;
	}

	private static int count(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	/** Breaks what a player sees at a point of a block, from the south of it. */
	private static void mine(GameTestHelper helper, ServerPlayer player, BlockPos pos, Vec3 at) {
		Vec3 point = Vec3.atLowerCornerOf(pos).add(at);
		aim(helper, player, point.add(0, 0, 2), point);
		player.gameMode.destroyBlock(helper.absolutePos(pos));
	}

	// ---- placed, shared and broken ----

	@GameTest
	public void tubeIsPlacedAndBroken(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		helper.setBlock(MIDDLE.below(), Blocks.STONE);
		int broken = 0;
		for (TubeBlockItem item : List.of(RedPowerTubes.PNEUMATIC_TUBE, RedPowerTubes.REDSTONE_TUBE, RedPowerTubes.RESTRICTION_TUBE)) {
			ItemStack left = click(helper, player, new ItemStack(item, 3), MIDDLE.below(), Direction.UP, new Vec3(0.5, 1, 0.5));
			helper.assertValueEqual(left.getCount(), 2, "tubes left in the hand");
			helper.assertBlockPresent(RedPowerTubes.TUBE_BLOCK, MIDDLE);
			helper.assertTrue(tubeAt(helper, MIDDLE).kindOfTube() == item.kind(), "the kind placed by " + item);
			tubeAt(helper, MIDDLE).add(item(new ItemStack(Items.EMERALD, 5), Direction.EAST));
			mine(helper, player, MIDDLE, new Vec3(0.5, 0.5, 0.75));
			helper.assertBlockPresent(Blocks.AIR, MIDDLE);
			broken++;
			helper.assertValueEqual(count(dropped(helper), item), 1, "tubes on the ground");
			helper.assertValueEqual(count(dropped(helper), Items.EMERALD), 5 * broken, "travelling items on the ground");
		}
		helper.succeed();
	}

	/** By anything but a player: the tube is a drop of the block, and what it carried falls all the same. */
	@GameTest
	public void tubeTakenByAMachineLeavesItsItems(GameTestHelper helper) {
		tube(helper, MIDDLE, TubeKind.RESTRICTION).add(item(new ItemStack(Items.EMERALD, 7), Direction.EAST));
		helper.getLevel().destroyBlock(helper.absolutePos(MIDDLE), true);
		helper.assertValueEqual(count(dropped(helper), RedPowerTubes.RESTRICTION_TUBE), 1, "tubes on the ground");
		helper.assertValueEqual(count(dropped(helper), Items.EMERALD), 7, "travelling items on the ground");
		helper.succeed();
	}

	@GameTest
	public void tubeSharesItsBlockWithACover(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		int down = Direction.DOWN.get3DDataValue();
		put(helper, MIDDLE, down, part("cover_1", STONE));
		click(helper, player, new ItemStack(RedPowerTubes.PNEUMATIC_TUBE), MIDDLE, Direction.UP, new Vec3(0.5, 0.125, 0.5));
		helper.assertBlockPresent(Blocks.AIR, MIDDLE.above(2));
		// The cover takes the click, so the tube went above; the one of a block with a cover is reached from below.
		helper.assertBlockPresent(RedPowerTubes.TUBE_BLOCK, MIDDLE.above());
		helper.setBlock(MIDDLE.below(), Blocks.STONE);
		click(helper, player, new ItemStack(RedPowerTubes.PNEUMATIC_TUBE), MIDDLE.below(), Direction.UP, new Vec3(0.5, 1, 0.5));
		helper.assertBlockPresent(RedPowerTubes.TUBE_BLOCK, MIDDLE);
		helper.assertTrue(host(helper, MIDDLE).coverAt(down) != null, "the cover went along");
		helper.assertTrue(host(helper, MIDDLE).add(Direction.UP.get3DDataValue(), part("cover_4", STONE)), "a slab goes in with a tube");
		helper.assertFalse(MicroHostSwap.canPlace(helper.getLevel(), helper.absolutePos(MIDDLE), new TubeCore(TubeKind.REDSTONE)), "a second core was accepted");
		mine(helper, player, MIDDLE, new Vec3(0.5, 0.4, 0.75));
		helper.assertTrue(isHost(helper, MIDDLE), "the covers stay");
		helper.assertValueEqual(host(helper, MIDDLE).parts().size(), 2, "covers left");
		helper.assertValueEqual(count(dropped(helper), RedPowerTubes.PNEUMATIC_TUBE), 1, "tubes on the ground");
		helper.succeed();
	}

	/** The original closes a face by the number of the kind of cover, below 3: the full ones of 1, 2 and 4 eighths. */
	@GameTest
	public void coverClosesAFace(GameTestHelper helper) {
		tube(helper, MIDDLE, TubeKind.PNEUMATIC);
		TubePort port = port(helper, MIDDLE);
		helper.assertValueEqual(port.sides(), ALL_FACES, "open faces of a bare tube");
		MicroHostBlockEntity host = host(helper, MIDDLE);
		for (Direction side : Direction.values()) {
			int face = side.get3DDataValue();
			for (String family : List.of("cover_", "hollow_")) {
				for (int eighths = 1; eighths < 8; eighths++) {
					String shape = family + eighths;
					helper.assertTrue(host.add(face, part(shape, STONE)), shape + " was refused at " + side);
					boolean closes = List.of("cover_1", "cover_2", "cover_4").contains(shape);
					helper.assertValueEqual(port.sides(), closes ? ALL_FACES & ~(1 << face) : ALL_FACES, "open faces with " + shape + " at " + side);
					host.remove(face);
				}
			}
		}
		helper.succeed();
	}

	/** A machine pushes in mode 0 alone; every other mode is of a machine that receives. */
	@GameTest
	public void tubeTakesOnlyWhatIsPushed(GameTestHelper helper) {
		tube(helper, MIDDLE, TubeKind.RESTRICTION);
		TubePort port = port(helper, MIDDLE);
		TubePort.Travel travel = new TubePort.Travel();
		travel.stack = new ItemStack(Items.EMERALD, 3);
		travel.mode = TubeItem.SEEKING;
		travel.colour = 4;
		travel.power = 9;
		for (int mode = TubeItem.SEEKING; mode <= TubeItem.CALLED; mode++) {
			helper.assertFalse(port.enter(0, mode, travel), "entered in mode " + mode);
		}
		helper.assertTrue(port.routes(), "a tube is no end of a search");
		helper.assertValueEqual(port.weight(0, TubeItem.SEEKING), TubeKind.RESTRICTION.weight(), "weight");
		helper.assertTrue(port.enter(Direction.EAST.get3DDataValue(), TubeItem.PUSHED, travel), "refused what a machine pushed");
		TubeItem<ItemStack> entered = tubeAt(helper, MIDDLE).items().getFirst();
		helper.assertValueEqual(List.of(entered.side, entered.mode, entered.colour, entered.power, entered.stack.getCount()),
				List.of(Direction.EAST.get3DDataValue(), TubeItem.SEEKING, 4, 9, 3), "what went in");
		helper.succeed();
	}
}
