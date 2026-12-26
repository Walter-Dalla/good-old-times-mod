package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerMicroKit.aim;
import static com.goodoldtimes.gametest.RedPowerMicroKit.click;
import static com.goodoldtimes.gametest.RedPowerMicroKit.dropped;
import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.isHost;
import static com.goodoldtimes.gametest.RedPowerMicroKit.part;
import static com.goodoldtimes.gametest.RedPowerMicroKit.player;
import static com.goodoldtimes.gametest.RedPowerMicroKit.put;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.GenericPipeBlockEntity;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.redpower.CraftToolItem;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.RedPowerMachines;
import com.goodoldtimes.redpower.RedPowerPaint;
import com.goodoldtimes.redpower.RedPowerTubes;
import com.goodoldtimes.redpower.TubeBlockEntity;
import com.goodoldtimes.redpower.TubeBlockItem;
import com.goodoldtimes.redpower.TubeCore;
import com.goodoldtimes.redpower.TubeLevel;
import com.goodoldtimes.redpower.TubePort;
import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.machine.TubeFlow;
import com.goodoldtimes.redpower.machine.TubeItem;
import com.goodoldtimes.redpower.machine.TubeKind;
import com.goodoldtimes.redpower.machine.TubeRouter;
import com.goodoldtimes.redpower.machine.TubeWorld;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.redpower.world.PaintRule;

import io.netty.channel.embedded.EmbeddedChannel;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/** The pneumatic tubes of RedPower 2 in the world: placed, joined, moving items, painted and carrying a signal. */
public final class RedPowerTubeGameTests {
	private static final BlockPos MIDDLE = new BlockPos(3, 3, 3);
	private static final int ALL_FACES = 0b111111;
	private static final String STONE = "minecraft:stone";
	/** Tells no neighbour, which the game would load a chunk for. */
	private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	/** Enough for an item to cross the longest line here and come back. */
	private static final int JOURNEY = 300;
	/** Out of the way of every other test that needs chunks of its own. */
	private static final int FAR = 180_000;

	/** Loads a chunk and makes it tick. */
	private static final TicketType TICKING = Registry.register(BuiltInRegistries.TICKET_TYPE,
			Identifier.fromNamespaceAndPath("good-old-times-gametest", "tube_ticking"),
			new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));

	static {
		RedPowerMicroKit.register();
		RedPowerWireKit.register();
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

	// ---- items on their way ----

	/**
	 * The scene of a test twice: in the level, and as facts that the rule reads with no game, so that what the rule makes of
	 * them is what the level has to show. A chest here takes one kind of item.
	 */
	private static final class Scene implements TubeWorld<BlockPos, ItemStack> {
		private static final int CHEST_ROOM = 27 * 64;

		private final GameTestHelper helper;
		private final Map<BlockPos, TubeKind> tubes = new LinkedHashMap<>();
		private final Map<BlockPos, Integer> paints = new HashMap<>();
		private final Map<BlockPos, Integer> closed = new HashMap<>();
		private final Map<BlockPos, Integer> room = new HashMap<>();
		private final Map<BlockPos, TubeFlow<BlockPos, ItemStack>> flows = new HashMap<>();

		private Scene(GameTestHelper helper) {
			this.helper = helper;
		}

		private Scene tube(BlockPos pos, TubeKind kind, int paint) {
			TubeCore core = RedPowerTubeGameTests.tube(helper, pos, kind);
			if (paint != 0) {
				helper.assertTrue(core.paint(paint), "the paint of the scene was refused at " + pos);
				paints.put(pos, paint);
			}
			tubes.put(pos, kind);
			flows.put(pos, new TubeFlow<>());
			return this;
		}

		private Scene tubes(BlockPos... all) {
			for (BlockPos pos : all) {
				tube(pos, TubeKind.PNEUMATIC, 0);
			}
			return this;
		}

		private Scene cover(BlockPos pos, Direction side) {
			helper.assertTrue(host(helper, pos).add(side.get3DDataValue(), part("cover_1", STONE)), "the cover of the scene was refused at " + pos);
			closed.merge(pos, 1 << side.get3DDataValue(), (a, b) -> a | b);
			return this;
		}

		private Scene inventory(BlockPos pos, Block block, int roomAtFirst) {
			helper.setBlock(pos, block);
			room.put(pos, roomAtFirst);
			return this;
		}

		private Scene chests(BlockPos... all) {
			for (BlockPos pos : all) {
				inventory(pos, Blocks.CHEST, CHEST_ROOM);
			}
			return this;
		}

		/** Puts an item in the tube of both. */
		private void enter(BlockPos pos, Direction side, ItemStack stack) {
			flows.get(pos).add(item(stack.copy(), side));
			tubeAt(helper, pos).add(item(stack.copy(), side));
		}

		/** Runs the rule until no item is left in a tube of it. */
		private void run() {
			for (int tick = 0; tick < 2000; tick++) {
				if (flows.values().stream().allMatch(flow -> flow.items().isEmpty())) {
					return;
				}
				tubes.keySet().forEach(pos -> flows.get(pos).tick(this, pos));
			}
			throw new IllegalStateException("the items of the rule never arrive");
		}

		/** How many items the rule put into an inventory with that much room at first. */
		private int got(BlockPos pos) {
			return CHEST_ROOM - room.get(pos);
		}

		@Override
		public BlockPos beyond(BlockPos cell, int side) {
			return cell.relative(Direction.from3DDataValue(side));
		}

		@Override
		public int sides(BlockPos cell) {
			return tubes.containsKey(cell) ? ALL_FACES & ~closed.getOrDefault(cell, 0) : 0;
		}

		@Override
		public int tubeClass(BlockPos cell) {
			return paints.getOrDefault(cell, 0);
		}

		@Override
		public boolean routes(BlockPos cell) {
			return tubes.containsKey(cell);
		}

		@Override
		public boolean canEnter(BlockPos cell, int side, int mode, TubeItem<ItemStack> item) {
			return tubes.containsKey(cell) && TubeRouter.accepts(tubeClass(cell), item.colour, mode);
		}

		@Override
		public boolean enter(BlockPos cell, int side, int mode, TubeItem<ItemStack> item) {
			return false;
		}

		@Override
		public int weight(BlockPos cell, int side, int mode) {
			return tubes.get(cell).weight();
		}

		@Override
		public boolean showsSlot(BlockPos cell, int side) {
			return room.containsKey(cell);
		}

		@Override
		public boolean hasRoom(BlockPos cell, int side, ItemStack stack) {
			return room.getOrDefault(cell, 0) > 0;
		}

		@Override
		public boolean fill(BlockPos cell, int side, ItemStack stack) {
			int taken = Math.min(room.getOrDefault(cell, 0), stack.getCount());
			if (taken > 0) {
				room.merge(cell, -taken, Integer::sum);
				stack.shrink(taken);
			}
			return stack.isEmpty();
		}

		@Override
		public void hand(BlockPos cell, TubeItem<ItemStack> item) {
			flows.get(cell).add(item);
		}

		@Override
		public void throwUp(BlockPos cell, ItemStack stack) {
			throw new IllegalStateException("no scene of the rule drops an item");
		}
	}

	private static int inChest(GameTestHelper helper, BlockPos pos, Item item) {
		return helper.getBlockEntity(pos, ChestBlockEntity.class).countItem(item);
	}

	private static void fillChest(GameTestHelper helper, BlockPos pos, Item item) {
		helper.setBlock(pos, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(pos, ChestBlockEntity.class);
		for (int slot = 0; slot < chest.getContainerSize(); slot++) {
			chest.setItem(slot, new ItemStack(item, 64));
		}
	}

	private static TubePort.Travel travel(ItemStack stack) {
		TubePort.Travel travel = new TubePort.Travel();
		travel.stack = stack;
		travel.mode = TubeItem.SEEKING;
		return travel;
	}

	@GameTest(maxTicks = JOURNEY)
	public void itemGoesFromChestToChest(GameTestHelper helper) {
		BlockPos from = MIDDLE.west(2);
		BlockPos to = MIDDLE.east(2);
		helper.setBlock(from, Blocks.CHEST);
		helper.setBlock(to, Blocks.CHEST);
		for (BlockPos pos : List.of(MIDDLE.west(), MIDDLE, MIDDLE.east())) {
			tube(helper, pos, TubeKind.PNEUMATIC);
		}
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		sword.set(DataComponents.CUSTOM_NAME, Component.literal("travelled"));
		tubeAt(helper, MIDDLE.west()).add(item(new ItemStack(Items.EMERALD, 64), Direction.WEST));
		tubeAt(helper, MIDDLE.west()).add(item(sword.copy(), Direction.WEST));
		helper.succeedWhen(() -> {
			helper.assertValueEqual(inChest(helper, to, Items.EMERALD), 64, "emeralds in the chest at the end");
			ChestBlockEntity chest = helper.getBlockEntity(to, ChestBlockEntity.class);
			helper.assertTrue(ItemStack.matches(chest.getItem(1), sword), "the sword arrived with what it had: " + chest.getItem(1));
			helper.assertTrue(helper.getBlockEntity(from, ChestBlockEntity.class).isEmpty(), "something went back");
		});
	}

	/** The masks are the rule's, over the same scene with no game in it. */
	@GameTest
	public void tubeJoinsWhatTheRuleSays(GameTestHelper helper) {
		Scene scene = new Scene(helper)
				.tube(MIDDLE, TubeKind.PNEUMATIC, 4)
				.tube(MIDDLE.west(), TubeKind.PNEUMATIC, 0).cover(MIDDLE.west(), Direction.EAST)
				.tube(MIDDLE.east(), TubeKind.REDSTONE, 7)
				.tube(MIDDLE.north(), TubeKind.RESTRICTION, 4)
				.tube(MIDDLE.below(), TubeKind.PNEUMATIC, 0)
				.chests(MIDDLE.above(), MIDDLE.east(2))
				.inventory(MIDDLE.south(), Blocks.FURNACE, 64);
		helper.setBlock(MIDDLE.west(2), Blocks.STONE);
		int joined = 0;
		for (BlockPos pos : scene.tubes.keySet()) {
			int expected = TubeRouter.connections(scene, pos);
			helper.assertValueEqual(tubeAt(helper, pos).joined(), expected, "joined sides at " + pos);
			joined |= expected;
		}
		helper.assertTrue(joined != 0, "the scene joins something");
		helper.succeed();
	}

	/** What it shows follows what is beside it, with no item to move. */
	@GameTest
	public void tubeSeesItsNeighboursComeAndGo(GameTestHelper helper) {
		TubeCore tube = tube(helper, MIDDLE, TubeKind.PNEUMATIC);
		int west = 1 << Direction.WEST.get3DDataValue();
		int east = 1 << Direction.EAST.get3DDataValue();
		helper.assertValueEqual(tube.joined(), 0, "joined sides of a tube alone");
		helper.setBlock(MIDDLE.west(), Blocks.CHEST);
		TubeCore beside = tube(helper, MIDDLE.east(), TubeKind.PNEUMATIC);
		helper.assertValueEqual(tube.joined(), west | east, "with a chest and a tube");
		helper.assertValueEqual(beside.joined(), west, "of the tube beside");
		tube.paint(3);
		beside.paint(9);
		helper.assertValueEqual(tube.joined(), west, "painted, beside another colour");
		helper.assertValueEqual(beside.joined(), 0, "of the tube beside, painted");
		helper.setBlock(MIDDLE.west(), Blocks.AIR);
		helper.assertValueEqual(tube.joined(), 0, "with the chest gone");
		helper.succeed();
	}

	/** A machine in the place of the first chest would be told so before it pushes. */
	@GameTest
	public void tubeSaysWhetherAMachineHasARoute(GameTestHelper helper) {
		int west = Direction.WEST.get3DDataValue();
		BlockPos end = MIDDLE.east(2);
		tube(helper, MIDDLE, TubeKind.PNEUMATIC);
		tube(helper, MIDDLE.east(), TubeKind.PNEUMATIC);
		TubePort port = port(helper, MIDDLE);
		helper.assertFalse(port.hasRoute(west, travel(new ItemStack(Items.EMERALD))), "a line that ends in nothing has a route");
		fillChest(helper, end, Items.STONE);
		helper.assertFalse(port.hasRoute(west, travel(new ItemStack(Items.EMERALD))), "a line to a full chest has a route");
		helper.getBlockEntity(end, ChestBlockEntity.class).setItem(5, new ItemStack(Items.EMERALD, 63));
		ItemStack asked = new ItemStack(Items.EMERALD, 10);
		helper.assertTrue(port.hasRoute(west, travel(asked)), "a chest with room for one of ten is no destination");
		helper.assertFalse(port.hasRoute(west, travel(new ItemStack(Items.DIAMOND))), "a chest with no room for this item has a route");
		helper.assertValueEqual(asked.getCount(), 10, "the stack asked about");
		helper.assertValueEqual(inChest(helper, end, Items.EMERALD), 63, "what is in the chest after the question");
		TubePort.Travel red = travel(asked);
		red.colour = 15;
		tubeAt(helper, MIDDLE.east()).paint(4);
		helper.assertFalse(port.hasRoute(west, red), "an item goes through a tube of another colour");
		helper.succeed();
	}

	@GameTest(maxTicks = JOURNEY)
	public void fullChestSendsTheItemBack(GameTestHelper helper) {
		BlockPos from = MIDDLE.west();
		BlockPos full = MIDDLE.east();
		helper.setBlock(from, Blocks.CHEST);
		fillChest(helper, full, Items.STONE);
		helper.getBlockEntity(full, ChestBlockEntity.class).setItem(0, new ItemStack(Items.EMERALD, 54));
		tube(helper, MIDDLE, TubeKind.PNEUMATIC).add(item(new ItemStack(Items.EMERALD, 40), Direction.WEST));
		helper.succeedWhen(() -> {
			helper.assertValueEqual(inChest(helper, from, Items.EMERALD), 30, "what came back");
			helper.assertValueEqual(inChest(helper, full, Items.EMERALD), 64, "what fitted");
			helper.assertTrue(tubeAt(helper, MIDDLE).items().isEmpty(), "something is still on its way");
		});
	}

	@GameTest(maxTicks = JOURNEY)
	public void tubeWithNoExitDropsUpward(GameTestHelper helper) {
		tube(helper, MIDDLE, TubeKind.PNEUMATIC).add(item(new ItemStack(Items.EMERALD, 12), Direction.WEST));
		Vec3 above = Vec3.atCenterOf(helper.absolutePos(MIDDLE.above()));
		helper.succeedWhen(() -> {
			List<ItemEntity> thrown = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds());
			helper.assertValueEqual(thrown.size(), 1, "items thrown");
			ItemEntity item = thrown.getFirst();
			helper.assertValueEqual(item.getItem().getCount(), 12, "how many");
			helper.assertTrue(item.getX() == above.x && item.getZ() == above.z && item.getY() >= above.y, "straight up from " + above + ", not " + item.position());
			helper.assertTrue(item.getDeltaMovement().y > 0 && item.hasPickUpDelay(), "rising, and nobody may take it yet");
			helper.assertTrue(tubeAt(helper, MIDDLE).items().isEmpty(), "the tube kept it");
		});
	}

	/** In the original a pipe is an inventory of size 0; both mods' pipes, and those that carry no items. */
	@GameTest(maxTicks = JOURNEY)
	public void tubeJoinsABuildCraftPipeAndDeliversNothing(GameTestHelper helper) {
		List<Block> pipes = List.of(BuildCraftTransport.block(PipeKind.STONE_TRANSPORT_PIPE), BuildCraftTransport.block(PipeKind.STONE_CONDUCTIVE_PIPE),
				LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		for (int row = 0; row < pipes.size(); row++) {
			BlockPos pos = MIDDLE.north(2).south(2 * row);
			helper.setBlock(pos.west(), Blocks.CHEST);
			helper.setBlock(pos.east(), pipes.get(row));
			TubeCore tube = tube(helper, pos, TubeKind.PNEUMATIC);
			helper.assertValueEqual(tube.joined(), 1 << Direction.WEST.get3DDataValue() | 1 << Direction.EAST.get3DDataValue(), "joined sides beside " + pipes.get(row));
			helper.assertFalse(tube.hasRoute(Direction.WEST.get3DDataValue(), travel(new ItemStack(Items.EMERALD))), "a route into " + pipes.get(row));
			tube.add(item(new ItemStack(Items.EMERALD, 9), Direction.WEST));
		}
		helper.succeedWhen(() -> {
			for (int row = 0; row < pipes.size(); row++) {
				helper.assertValueEqual(inChest(helper, MIDDLE.north(2).south(2 * row).west(), Items.EMERALD), 9, "what came back from " + pipes.get(row));
			}
		});
	}

	/** A third way that leads nowhere has its turn too, so the halves are not equal. */
	@GameTest(maxTicks = JOURNEY)
	public void twoChestsShareAStackAsTheRuleSays(GameTestHelper helper) {
		BlockPos first = MIDDLE.north(2);
		BlockPos second = MIDDLE.south(2);
		Scene scene = new Scene(helper).tubes(MIDDLE.west(), MIDDLE, MIDDLE.north(), MIDDLE.south(), MIDDLE.east()).chests(first, second);
		int sent = 40;
		for (int one = 0; one < sent; one++) {
			scene.enter(MIDDLE.west(), Direction.WEST, new ItemStack(Items.EMERALD));
		}
		scene.run();
		helper.assertValueEqual(scene.got(first) + scene.got(second), sent, "what the rule delivered");
		helper.assertTrue(scene.got(first) != scene.got(second), "the scene does not tell the rule from two halves");
		helper.succeedWhen(() -> {
			helper.assertValueEqual(inChest(helper, first, Items.EMERALD) + inChest(helper, second, Items.EMERALD), sent, "what arrived");
			helper.assertValueEqual(inChest(helper, first, Items.EMERALD), scene.got(first), "the share of the first chest");
		});
	}

	/** Beside a chunk that is not there the item stays as it is, and neither loads that chunk nor takes its side for a dead end. */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS * 4)
	public void itemWaitsForTheChunkBeyond(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos base = helper.absolutePos(BlockPos.ZERO).offset(0, 3, FAR);
		BlockPos beyond = new BlockPos(base.getX() | 15, base.getY(), (base.getZ() & ~15) + 6);
		BlockPos at = beyond.east();
		RedPowerBorderGameTests.hold(level, at, 0, true);
		RedPowerBorderGameTests.hold(level, beyond, 0, true);
		helper.runBeforeTestEnd(() -> RedPowerBorderGameTests.hold(level, at, 0, false));
		level.setBlockAndUpdate(beyond, Blocks.CHEST.defaultBlockState());
		TubeCore tube = new TubeCore(TubeKind.PNEUMATIC);
		helper.assertTrue(MicroHostSwap.place(level, at, RedPowerTubes.TUBE_BLOCK, tube), "the tube was refused");
		helper.assertValueEqual(tube.joined(), 1 << Direction.WEST.get3DDataValue(), "joined sides");
		tube.add(item(new ItemStack(Items.EMERALD, 6), Direction.EAST));
		tube.tick();
		int before = tube.items().getFirst().progress;
		helper.assertTrue(before > 0, "the item moves while the chest is there");
		RedPowerBorderGameTests.hold(level, beyond, 0, false);
		helper.startSequence().thenWaitUntil(() -> helper.assertTrue(RedPowerBorderGameTests.gone(level, beyond), "the chunk beyond is still loaded")).thenExecute(() -> {
			for (int tick = 0; tick < 40; tick++) {
				tube.tick();
			}
			level.neighborChanged(at, Blocks.STONE, null);
			helper.assertValueEqual(tube.items().size(), 1, "items in the tube");
			helper.assertValueEqual(tube.items().getFirst().progress, before, "progress of the item that waits");
			helper.assertValueEqual(tube.joined(), 1 << Direction.WEST.get3DDataValue(), "joined sides beside no chunk");
			helper.assertTrue(RedPowerBorderGameTests.gone(level, beyond), "the chunk beyond was loaded");
			helper.assertTrue(((MicroHostBlockEntity) level.getBlockEntity(at)).add(Direction.WEST.get3DDataValue(), part("cover_1", STONE)), "the cover was refused");
			tube.tick();
			helper.assertTrue(tube.items().getFirst().progress > before, "a closed face is waited for");
			((MicroHostBlockEntity) level.getBlockEntity(at)).remove(Direction.WEST.get3DDataValue());
			RedPowerBorderGameTests.hold(level, beyond, 0, true);
			for (int tick = 0; tick < 20; tick++) {
				tube.tick();
			}
			RedPowerBorderGameTests.hold(level, beyond, 0, false);
			helper.assertValueEqual(((ChestBlockEntity) level.getBlockEntity(beyond)).countItem(Items.EMERALD), 6, "what arrived once the chunk was back");
		}).thenSucceed();
	}

	/** Along the edge of what is loaded, with only air across: nothing is joined there, so nothing is waited for. */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS * 4)
	public void lineAlongAMissingChunkGoesOn(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos base = helper.absolutePos(BlockPos.ZERO).offset(0, 3, FAR + 1_000);
		BlockPos across = new BlockPos(base.getX() | 15, base.getY(), (base.getZ() & ~15) + 6);
		BlockPos first = across.east();
		RedPowerBorderGameTests.hold(level, first, 0, true);
		RedPowerBorderGameTests.hold(level, across, 0, true);
		helper.runBeforeTestEnd(() -> RedPowerBorderGameTests.hold(level, first, 0, false));
		List<TubeCore> line = new ArrayList<>();
		for (int step = 0; step < 3; step++) {
			TubeCore tube = new TubeCore(TubeKind.PNEUMATIC);
			helper.assertTrue(MicroHostSwap.place(level, first.south(step), RedPowerTubes.TUBE_BLOCK, tube), "the tube was refused");
			line.add(tube);
		}
		BlockPos end = first.south(3);
		level.setBlockAndUpdate(end, Blocks.CHEST.defaultBlockState());
		RedPowerBorderGameTests.hold(level, across, 0, false);
		helper.startSequence().thenWaitUntil(() -> helper.assertTrue(RedPowerBorderGameTests.gone(level, across), "the chunk across is still loaded")).thenExecute(() -> {
			line.getFirst().add(item(new ItemStack(Items.EMERALD, 6), Direction.NORTH));
			for (int tick = 0; tick < 60; tick++) {
				line.forEach(TubeCore::tick);
			}
			helper.assertValueEqual(((ChestBlockEntity) level.getBlockEntity(end)).countItem(Items.EMERALD), 6, "what the line delivered");
			helper.assertTrue(RedPowerBorderGameTests.gone(level, across), "the chunk across was loaded");
		}).thenSucceed();
	}

	/** A chunk that is loaded and does not tick holds no way for an item, but a chest at its edge takes one. */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS * 4)
	public void tubeThatDoesNotTickIsNoWay(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerChunkCache chunks = level.getChunkSource();
		BlockPos base = helper.absolutePos(BlockPos.ZERO).offset(0, 3, FAR + 2_000);
		BlockPos turn = new BlockPos(base.getX() | 15, base.getY(), (base.getZ() & ~15) + 4);
		ChunkPos ticking = ChunkPos.containing(turn);
		// With this radius the chunk itself ticks, and those around it are only loaded.
		chunks.addTicketWithRadius(TICKING, ticking, 1);
		helper.runBeforeTestEnd(() -> chunks.removeTicketWithRadius(TICKING, ticking, 1));
		BlockPos still = turn.east();
		BlockPos near = still.east();
		BlockPos far = turn.south(4);
		BlockPos edge = turn.south(6);
		int north = Direction.NORTH.get3DDataValue();
		helper.startSequence().thenWaitUntil(() -> {
			helper.assertTrue(!RedPowerBorderGameTests.gone(level, turn) && !RedPowerBorderGameTests.gone(level, still), "the chunks are not there");
			helper.assertTrue(level.shouldTickBlocksAt(turn), "the chunk does not tick");
		}).thenExecute(() -> {
			helper.assertFalse(level.shouldTickBlocksAt(still), "the chunk beside ticks");
			for (BlockPos pos : List.of(turn, still, edge)) {
				helper.assertTrue(MicroHostSwap.place(level, pos, RedPowerTubes.TUBE_BLOCK, new TubeCore(TubeKind.PNEUMATIC)), "the tube was refused");
			}
			level.setBlockAndUpdate(near, Blocks.CHEST.defaultBlockState());
			TubePort port = TubePort.LOOKUP.find(level, turn, null);
			helper.assertFalse(port.hasRoute(north, travel(new ItemStack(Items.EMERALD))), "a route through a tube that does not tick");
			helper.assertFalse(TubePort.LOOKUP.find(level, still, null).hasRoute(north, travel(new ItemStack(Items.EMERALD))), "a route from a tube that does not tick");
			level.setBlockAndUpdate(edge.east(), Blocks.CHEST.defaultBlockState());
			helper.assertTrue(TubePort.LOOKUP.find(level, edge, null).hasRoute(north, travel(new ItemStack(Items.EMERALD))), "a chest in a chunk that does not tick is no destination");
			for (int step = 1; step < 4; step++) {
				helper.assertTrue(MicroHostSwap.place(level, turn.south(step), RedPowerTubes.TUBE_BLOCK, new TubeCore(TubeKind.PNEUMATIC)), "the tube was refused");
			}
			level.setBlockAndUpdate(far, Blocks.CHEST.defaultBlockState());
			helper.assertTrue(port.hasRoute(north, travel(new ItemStack(Items.EMERALD))), "no route by the way that ticks");
			// The way that does not tick is the shorter one.
			port.enter(north, TubeItem.PUSHED, travel(new ItemStack(Items.EMERALD, 6)));
		}).thenWaitUntil(() -> {
			helper.assertTrue(level.getBlockEntity(far) instanceof ChestBlockEntity chest && chest.countItem(Items.EMERALD) == 6, "nothing arrived by the way that ticks");
		}).thenSucceed();
	}

	// ---- saved and sent ----

	/** The block entity of a place gives way to one made from what it saved, as when its chunk unloads and loads. */
	private static void reload(GameTestHelper helper, BlockPos pos) {
		ServerLevel level = helper.getLevel();
		MicroHostBlockEntity old = host(helper, pos);
		CompoundTag saved = old.saveWithFullMetadata(level.registryAccess());
		old.setRemoved();
		level.setBlockEntity(BlockEntity.loadStatic(old.getBlockPos(), old.getBlockState(), saved, level.registryAccess()));
		helper.assertTrue(host(helper, pos) != old, "the block entity at " + pos + " did not come back as another");
		helper.assertValueEqual(host(helper, pos).saveWithFullMetadata(level.registryAccess()), saved, "what it saves after the load");
	}

	private static String fields(TubeItem<ItemStack> item) {
		return item.stack + " side " + item.side + " progress " + item.progress + " mode " + item.mode + " colour " + item.colour + " power " + item.power
				+ " scheduled " + item.scheduled;
	}

	/** Two equal lines side by side, one of them loaded again half way: at every tick the chests at the ends have the same. */
	@GameTest(maxTicks = JOURNEY)
	public void itemsGoOnAfterAReload(GameTestHelper helper) {
		BlockPos reloaded = MIDDLE.north(2);
		BlockPos twin = MIDDLE.south(2);
		int sent = 0;
		for (BlockPos middle : List.of(reloaded, twin)) {
			for (BlockPos pos : List.of(middle.west(), middle, middle.east())) {
				tube(helper, pos, TubeKind.PNEUMATIC);
			}
			helper.setBlock(middle.east(2), Blocks.CHEST);
			helper.setBlock(middle.above(), Blocks.CHEST);
			sent = 0;
			for (int one = 0; one < 6; one++) {
				TubeItem<ItemStack> item = item(new ItemStack(Items.EMERALD, one + 1), Direction.WEST);
				item.power = 3 * one;
				tubeAt(helper, middle.west()).add(item);
				sent += one + 1;
			}
		}
		int all = sent;
		helper.startSequence().thenExecuteAfter(12, () -> {
			helper.assertFalse(tubeAt(helper, reloaded).items().isEmpty(), "no item is in the middle of the line at the reload");
			List<BlockPos> line = List.of(reloaded.west(), reloaded, reloaded.east());
			line.forEach(pos -> reload(helper, pos));
		}).thenExecuteFor(100, () -> {
			for (BlockPos chest : List.of(MIDDLE.east(2), MIDDLE.above())) {
				helper.assertValueEqual(inChest(helper, chest.north(2), Items.EMERALD), inChest(helper, chest.south(2), Items.EMERALD), "beside its twin, the chest at " + chest);
			}
		}).thenExecute(() -> helper.assertValueEqual(inChest(helper, reloaded.east(2), Items.EMERALD) + inChest(helper, reloaded.above(), Items.EMERALD), all, "what arrived"))
				.thenSucceed();
	}

	/** What a player who sees the tube gets, read as the client reads it. */
	@GameTest
	public void fortyItemsAreAllSent(GameTestHelper helper) {
		TubeCore tube = tube(helper, MIDDLE, TubeKind.RESTRICTION);
		tube.paint(12);
		List<Item> kinds = BuiltInRegistries.ITEM.stream().filter(item -> item != Items.AIR).limit(40).toList();
		for (int one = 0; one < kinds.size(); one++) {
			TubeItem<ItemStack> item = item(new ItemStack(kinds.get(one)), Direction.from3DDataValue(one % 6));
			item.mode = 1 + one % 3;
			item.colour = one % 17;
			item.power = one;
			tube.add(item);
			item.progress = one;
			item.scheduled = one % 2 == 0;
		}
		HolderLookup.Provider registries = helper.getLevel().registryAccess();
		CompoundTag tag = host(helper, MIDDLE).getUpdateTag(registries);
		MicroHostBlockEntity client = new TubeBlockEntity(helper.absolutePos(MIDDLE), RedPowerTubes.TUBE_BLOCK.defaultBlockState());
		client.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
		TubeCore shown = (TubeCore) client.core();
		helper.assertValueEqual(shown.items().stream().map(RedPowerTubeGameTests::fields).toList(), tube.items().stream().map(RedPowerTubeGameTests::fields).toList(), "the items sent");
		helper.assertValueEqual(shown.items().size(), 40, "how many");
		helper.assertValueEqual(shown.renderData(), tube.renderData(), "what is drawn of the tube");
		for (int tick = 0; tick < 20; tick++) {
			shown.clientTick();
		}
		for (int one = 0; one < 40; one++) {
			TubeItem<ItemStack> moved = shown.items().get(one);
			helper.assertValueEqual(List.of(moved.progress, moved.power, moved.side), List.of(TubeItem.HALF, Math.max(0, one - 1), one % 6),
					"where the client leaves item " + one + " until the server speaks");
		}
		tube(helper, MIDDLE.above(2), TubeKind.PNEUMATIC);
		CompoundTag empty = host(helper, MIDDLE.above(2)).getUpdateTag(registries);
		int bytes = bytes(tag);
		GoodOldTimes.LOGGER.info("A tube with 40 items sends {} bytes, and an empty one {}", bytes, bytes(empty));
		helper.assertTrue(bytes < 32 * 1024, "too much to send: " + bytes);
		helper.succeed();
	}

	private static int bytes(CompoundTag tag) {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try {
			NbtIo.write(tag, new DataOutputStream(bytes));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return bytes.size();
	}

	/** One packet about the block when an item enters, one when it is at the centre, one when it left; none in between. */
	@GameTest(maxTicks = JOURNEY)
	public void itemsAreSentWhenTheyTurn(GameTestHelper helper) {
		BlockPos pos = helper.absolutePos(MIDDLE);
		EmbeddedChannel channel = new EmbeddedChannel();
		ServerPlayer player = RedPowerMicroKit.recordedPlayer(helper, GameType.CREATIVE, channel);
		player.snapTo(helper.absoluteVec(new Vec3(0.5, 1.0, 0.5)));
		helper.getLevel().getChunkSource().move(player);
		helper.setBlock(MIDDLE.east(), Blocks.CHEST);
		TubeCore tube = tube(helper, MIDDLE, TubeKind.PNEUMATIC);
		List<Integer> sent = new ArrayList<>();
		AtomicInteger ticks = new AtomicInteger();
		helper.startSequence()
				.thenWaitUntil(() -> {
					// The game's client answers each batch of chunks, and gets no other until then.
					player.connection.chunkSender.onChunkBatchReceivedByClient(64);
					helper.assertTrue(helper.getLevel().getChunkSource().chunkMap.getPlayers(ChunkPos.containing(pos), false).contains(player), "the player has no chunk");
				})
				.thenExecuteAfter(3, () -> {
					channel.outboundMessages().clear();
					tube.add(item(new ItemStack(Items.EMERALD), Direction.WEST));
				}).thenExecuteFor(20, () -> {
					ticks.incrementAndGet();
					for (Object packet : channel.outboundMessages()) {
						if (packet instanceof ClientboundBlockEntityDataPacket data && data.getPos().equals(pos)) {
							sent.add(ticks.get());
						}
					}
					channel.outboundMessages().clear();
				}).thenExecute(() -> {
					helper.assertValueEqual(sent.size(), 3, "times the items were sent, at " + sent);
					helper.assertValueEqual(sent.get(1) - sent.get(0), 8, "ticks to the centre as sent, at " + sent);
					helper.assertValueEqual(sent.get(2) - sent.get(1), 8, "ticks to the end as sent, at " + sent);
				}).thenSucceed();
	}

	// ---- painted ----

	private static ItemStack brush(DyeColor colour) {
		return new ItemStack(RedPowerPaint.paintBrushes().get(colour));
	}

	/** Clicks the south face of the middle of a tube with what is in the hand; returns what is left. */
	private static ItemStack dab(GameTestHelper helper, ServerPlayer player, ItemStack brush, BlockPos pos) {
		return click(helper, player, brush, pos, Direction.SOUTH, new Vec3(0.5, 0.5, 0.75));
	}

	@GameTest
	public void paintedTubesOfTwoColoursDoNotJoin(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		int west = 1 << Direction.WEST.get3DDataValue();
		int east = 1 << Direction.EAST.get3DDataValue();
		TubeCore left = tube(helper, MIDDLE, TubeKind.PNEUMATIC);
		TubeCore right = tube(helper, MIDDLE.east(), TubeKind.RESTRICTION);
		ItemStack red = dab(helper, player, brush(DyeColor.RED), MIDDLE);
		helper.assertValueEqual(left.tubeClass(), DyeColor.RED.getId() + 1, "class of the red tube");
		helper.assertValueEqual(CraftToolItem.damage(red), 1, "uses the brush spent");
		helper.assertValueEqual(left.joined(), east, "red beside a plain one");
		ItemStack blue = dab(helper, player, brush(DyeColor.BLUE), MIDDLE.east());
		helper.assertValueEqual(left.joined(), 0, "red beside blue");
		helper.assertValueEqual(right.joined(), 0, "blue beside red");
		player.setShiftKeyDown(true);
		helper.assertValueEqual(CraftToolItem.damage(dab(helper, player, blue, MIDDLE)), 2, "uses the brush spent, sneaking, over another colour");
		helper.assertValueEqual(List.of(left.joined(), right.joined()), List.of(east, west), "blue beside blue");
		TubePort.Travel painted = travel(new ItemStack(Items.EMERALD));
		painted.colour = DyeColor.RED.getId() + 1;
		helper.assertFalse(left.enter(0, TubeItem.PUSHED, painted), "a red item went into a blue tube");
		painted.colour = DyeColor.BLUE.getId() + 1;
		helper.assertTrue(left.enter(0, TubeItem.PUSHED, painted), "a blue item was refused by a blue tube");
		mine(helper, player, MIDDLE.east(), new Vec3(0.5, 0.5, 0.75));
		List<ItemStack> tubes = dropped(helper).stream().filter(stack -> stack.is(RedPowerTubes.RESTRICTION_TUBE)).toList();
		helper.assertTrue(tubes.size() == 1 && ItemStack.matches(tubes.getFirst(), new ItemStack(RedPowerTubes.RESTRICTION_TUBE)), "a broken tube falls with no paint: " + tubes);
		helper.succeed();
	}

	@GameTest
	public void brushWearsOnlyWhenItPaints(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		TubeCore tube = tube(helper, MIDDLE, TubeKind.PNEUMATIC);
		host(helper, MIDDLE).add(Direction.DOWN.get3DDataValue(), part("cover_1", STONE));
		ItemStack brush = click(helper, player, brush(DyeColor.LIME), MIDDLE, Direction.SOUTH, new Vec3(0.5, 0.06, 1));
		helper.assertValueEqual(List.of(tube.tubeClass(), CraftToolItem.damage(brush)), List.of(0, 0), "after a click on the cover");
		brush = dab(helper, player, dab(helper, player, brush, MIDDLE), MIDDLE);
		helper.assertValueEqual(List.of(tube.tubeClass(), CraftToolItem.damage(brush)), List.of(DyeColor.LIME.getId() + 1, 1), "after two clicks with one colour");
		brush.set(DataComponents.DAMAGE, PaintRule.BRUSH_USES - 1);
		tube.paint(1);
		helper.assertTrue(dab(helper, player, brush, MIDDLE).is(RedPowerPaint.PAINT_BRUSH), "the last use does not leave the dry brush");
		player.gameMode.changeGameModeForPlayer(GameType.CREATIVE);
		helper.assertValueEqual(CraftToolItem.damage(dab(helper, player, brush(DyeColor.CYAN), MIDDLE)), 0, "uses spent in creative");
		helper.assertValueEqual(tube.tubeClass(), DyeColor.CYAN.getId() + 1, "class after creative");
		helper.succeed();
	}

	// ---- the signal ----

	private static int strength(GameTestHelper helper, BlockPos pos) {
		return tubeAt(helper, pos).strength(0, 0);
	}

	/** Red alloy in a jacket, in the middle of its block and held by nothing. */
	private static void jacketed(GameTestHelper helper, BlockPos pos) {
		RedPowerWireKit.place(helper, pos, new WireCore(WireKind.RED_ALLOY, RedPowerWireKit.NO_COLOUR, 0, STONE));
	}

	private static void lever(GameTestHelper helper, BlockPos pos, boolean on) {
		helper.setBlock(pos, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.POWERED, on));
	}

	/** Three tubes, a lamp and a dispenser beside the middle one, and a jacketed wire at the end with a lamp after it. */
	private static void line(GameTestHelper helper, TubeKind kind) {
		helper.setBlock(MIDDLE.west(2).below(), Blocks.STONE);
		for (BlockPos pos : List.of(MIDDLE.west(), MIDDLE, MIDDLE.east())) {
			tube(helper, pos, kind);
		}
		helper.setBlock(MIDDLE.above(), Blocks.REDSTONE_LAMP);
		helper.setBlock(MIDDLE.below(), Blocks.DISPENSER);
		jacketed(helper, MIDDLE.east(2));
		helper.setBlock(MIDDLE.east(3), Blocks.REDSTONE_LAMP);
	}

	private static void lit(GameTestHelper helper, BlockPos pos, boolean expected) {
		helper.assertValueEqual(helper.getBlockState(pos).getValue(BlockStateProperties.LIT), expected, "the lamp at " + pos + " is lit");
	}

	/** The lamp beside the tube itself stays dark: the original gives only to what joins a wire, and a lamp does not. */
	@GameTest(maxTicks = JOURNEY)
	public void redstoneTubeCarriesALever(GameTestHelper helper) {
		line(helper, TubeKind.REDSTONE);
		lever(helper, MIDDLE.west(2), true);
		helper.startSequence().thenExecuteAfter(8, () -> {
			helper.assertValueEqual(List.of(strength(helper, MIDDLE.west()), strength(helper, MIDDLE), strength(helper, MIDDLE.east())), List.of(255, 254, 253), "strengths along the line");
			lit(helper, MIDDLE.east(3), true);
			lit(helper, MIDDLE.above(), false);
			helper.assertTrue(helper.getBlockState(MIDDLE.below()).getValue(BlockStateProperties.TRIGGERED), "the dispenser beside the tube got nothing");
			helper.assertValueEqual(((TubeCore.View) tubeAt(helper, MIDDLE).renderData()).glow(), 3, "how lit it is drawn");
			reload(helper, MIDDLE);
			helper.assertValueEqual(strength(helper, MIDDLE), 254, "strength after a reload");
			lever(helper, MIDDLE.west(2), false);
		}).thenExecuteAfter(8, () -> {
			helper.assertValueEqual(List.of(strength(helper, MIDDLE.west()), strength(helper, MIDDLE), strength(helper, MIDDLE.east())), List.of(0, 0, 0), "strengths with the lever off");
			lit(helper, MIDDLE.east(3), false);
			lever(helper, MIDDLE.west(2), true);
		}).thenExecuteAfter(8, () -> {
			lit(helper, MIDDLE.east(3), true);
			int east = Direction.EAST.get3DDataValue();
			helper.assertTrue(host(helper, MIDDLE).add(east, part("cover_3", STONE)), "the thicker cover was refused");
			helper.assertValueEqual(strength(helper, MIDDLE.east()), 253, "through a cover that closes no tube");
			host(helper, MIDDLE).remove(east);
			helper.assertTrue(host(helper, MIDDLE).add(east, part("cover_1", STONE)), "the cover was refused");
			helper.assertValueEqual(strength(helper, MIDDLE.east()), 0, "behind a closed face");
			host(helper, MIDDLE).remove(east);
			helper.assertValueEqual(strength(helper, MIDDLE.east()), 253, "with the face open again");
			helper.setBlock(MIDDLE, Blocks.AIR);
			helper.assertValueEqual(strength(helper, MIDDLE.east()), 0, "past a tube that was taken");
		}).thenExecuteAfter(8, () -> lit(helper, MIDDLE.east(3), false)).thenSucceed();
	}

	/** Drawn with an arm to what only its signal joins, though no item goes that way. */
	@GameTest
	public void redstoneTubeShowsAnArmToALever(GameTestHelper helper) {
		helper.setBlock(MIDDLE.west().below(), Blocks.STONE);
		lever(helper, MIDDLE.west(), false);
		tube(helper, MIDDLE, TubeKind.REDSTONE);
		tube(helper, MIDDLE.east(), TubeKind.REDSTONE);
		int west = 1 << Direction.WEST.get3DDataValue();
		int east = 1 << Direction.EAST.get3DDataValue();
		TubeCore tube = tubeAt(helper, MIDDLE);
		helper.assertValueEqual(tube.joined(), east, "the sides an item goes by");
		helper.assertValueEqual(((TubeCore.View) tube.renderData()).joined(), west | east, "the sides drawn with an arm");
		helper.succeed();
	}

	/** One in a jacket meets it in the middle of the face; one that lies on the floor leaves by the edge, and does not. */
	@GameTest
	public void redstoneTubeJoinsRedAlloyWire(GameTestHelper helper) {
		tube(helper, MIDDLE, TubeKind.REDSTONE);
		jacketed(helper, MIDDLE.west());
		RedPowerWireKit.onStone(helper, MIDDLE.east(), WireKind.RED_ALLOY, RedPowerWireKit.NO_COLOUR);
		helper.setBlock(MIDDLE.west(2), Blocks.REDSTONE_BLOCK);
		RedPowerWireKit.strengthIs(helper, MIDDLE.west(), 0, 255);
		helper.assertValueEqual(strength(helper, MIDDLE), 254, "strength from the jacketed wire");
		RedPowerWireKit.strengthIs(helper, MIDDLE.east(), 0, 0);
		helper.setBlock(MIDDLE.west(2), Blocks.AIR);
		helper.assertValueEqual(strength(helper, MIDDLE), 0, "strength with the source gone");
		helper.setBlock(MIDDLE.above(), Blocks.REDSTONE_BLOCK);
		helper.assertValueEqual(strength(helper, MIDDLE), 255, "strength from a block beside it");
		RedPowerWireKit.strengthIs(helper, MIDDLE.west(), 0, 254);
		helper.succeed();
	}

	/** Dust gives its level to a tube and lights from it, and the two do not hold each other up. */
	@GameTest(maxTicks = JOURNEY)
	public void redstoneTubeAndDust(GameTestHelper helper) {
		BlockPos dust = MIDDLE.east();
		for (BlockPos pos : List.of(dust, dust.east())) {
			helper.setBlock(pos.below(), Blocks.STONE);
		}
		tube(helper, MIDDLE, TubeKind.REDSTONE);
		helper.setBlock(dust, Blocks.REDSTONE_WIRE);
		helper.setBlock(dust.east(), Blocks.REDSTONE_WIRE);
		helper.setBlock(MIDDLE.above(), Blocks.REDSTONE_BLOCK);
		helper.startSequence().thenExecuteAfter(4, () -> {
			helper.assertValueEqual(helper.getBlockState(dust).getValue(RedstoneWireBlock.POWER), 15, "dust beside a full tube");
			helper.setBlock(MIDDLE.above(), Blocks.AIR);
		}).thenExecuteAfter(4, () -> {
			helper.assertValueEqual(helper.getBlockState(dust).getValue(RedstoneWireBlock.POWER), 0, "dust with the source gone");
			helper.assertValueEqual(strength(helper, MIDDLE), 0, "the tube with the source gone");
			helper.setBlock(dust.east(2), Blocks.REDSTONE_BLOCK);
		}).thenExecuteAfter(4, () -> {
			helper.assertValueEqual(strength(helper, MIDDLE), helper.getBlockState(dust).getValue(RedstoneWireBlock.POWER) - 1, "what dust gives, one less as to any wire");
			helper.assertTrue(strength(helper, MIDDLE) > 0, "the dust gives nothing");
			helper.setBlock(dust.east(2), Blocks.AIR);
		}).thenExecuteAfter(4, () -> {
			helper.assertValueEqual(strength(helper, MIDDLE), 0, "the tube after the dust went out");
			helper.assertValueEqual(helper.getBlockState(dust).getValue(RedstoneWireBlock.POWER), 0, "the dust after its source went");
		}).thenSucceed();
	}

	@GameTest(maxTicks = JOURNEY)
	public void plainTubeCarriesNoSignal(GameTestHelper helper) {
		line(helper, TubeKind.PNEUMATIC);
		tube(helper, MIDDLE.south(), TubeKind.REDSTONE);
		lever(helper, MIDDLE.west(2), true);
		helper.startSequence().thenExecuteAfter(8, () -> {
			lit(helper, MIDDLE.east(3), false);
			helper.assertFalse(helper.getBlockState(MIDDLE.below()).getValue(BlockStateProperties.TRIGGERED), "the dispenser beside a plain tube got a signal");
			helper.assertValueEqual(strength(helper, MIDDLE), -1, "strength of a plain tube");
			helper.assertValueEqual(strength(helper, MIDDLE.south()), 0, "of a redstone tube joined to it");
			helper.assertTrue((tubeAt(helper, MIDDLE.south()).joined() & 1 << Direction.NORTH.get3DDataValue()) != 0, "the two tubes join for items");
		}).thenSucceed();
	}

	// ---- the cost of a search ----

	/**
	 * The network of {@code TubeRouterTest.searchCostIsBounded} built in the level: 1000 tubes, 60 junctions, 20 chests. The
	 * times are printed, for the table of docs/modpack/redpower-2-tubos.md; the limit is only for a search gone wild.
	 */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS * 8)
	public void searchCostInTheLevel(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerChunkCache chunks = level.getChunkSource();
		BlockPos base = helper.absolutePos(BlockPos.ZERO).offset(0, 3, FAR + 4_000);
		BlockPos corner = new BlockPos(base.getX() & ~15, base.getY(), base.getZ() & ~15);
		ChunkPos middle = ChunkPos.containing(corner.offset(32, 0, 32));
		// Two chunks around the middle one tick, which is all of the network.
		chunks.addTicketWithRadius(TICKING, middle, 3);
		helper.runBeforeTestEnd(() -> chunks.removeTicketWithRadius(TICKING, middle, 3));
		helper.startSequence().thenWaitUntil(() -> {
			for (BlockPos pos : List.of(corner, corner.offset(63, 0, 0), corner.offset(0, 0, 63), corner.offset(63, 0, 63))) {
				helper.assertTrue(!RedPowerBorderGameTests.gone(level, pos) && level.shouldTickBlocksAt(pos), "the chunks do not tick yet");
			}
		}).thenExecute(() -> {
			List<BlockPos> tubes = new ArrayList<>();
			List<BlockPos> ends = new ArrayList<>();
			for (int row = 0; row < 16; row++) {
				BlockPos start = corner.offset(1, 0, 1 + row * 3);
				int length = row < 12 ? 59 : 58;
				for (int x = 1; x <= length; x++) {
					tubes.add(start.east(x));
				}
				ends.add(start);
				if (row < 4) {
					ends.add(start.east(1 + length));
				}
				for (int x : row == 15 ? new int[0] : row % 2 == 0 ? new int[] {10, 40} : new int[] {20, 50}) {
					tubes.add(start.east(x).south());
					tubes.add(start.east(x).south(2));
				}
			}
			helper.assertValueEqual(List.of(tubes.size(), ends.size()), List.of(1000, 20), "tubes and chests of the network");
			for (BlockPos pos : tubes) {
				helper.assertTrue(MicroHostSwap.place(level, pos, RedPowerTubes.TUBE_BLOCK, new TubeCore(TubeKind.PNEUMATIC)), "the tube was refused");
			}
			for (BlockPos pos : ends) {
				level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
			}
			double withRoom = searchTime(helper, tubes, true);
			for (BlockPos pos : ends) {
				ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(pos);
				for (int slot = 0; slot < chest.getContainerSize(); slot++) {
					chest.setItem(slot, new ItemStack(Items.STONE, 64));
				}
			}
			double full = searchTime(helper, tubes, false);
			GoodOldTimes.LOGGER.info("A search in the level over 1000 tubes: {} ms with room in the chests, {} ms with every chest full", withRoom, full);
			helper.assertTrue(full < 50, "a search takes a whole tick: " + full + " ms");
		}).thenSucceed();
	}

	/** The mean time of a search, in milliseconds: the last of some rounds, each started above 200 tubes drawn at random. */
	private static double searchTime(GameTestHelper helper, List<BlockPos> tubes, boolean expected) {
		int searches = 200;
		int above = Direction.UP.get3DDataValue();
		double time = 0;
		for (int round = 0; round < 8; round++) {
			Random random = new Random(1);
			List<TubePort> asked = random.ints(searches, 0, tubes.size()).mapToObj(n -> TubePort.LOOKUP.find(helper.getLevel(), tubes.get(n), null)).toList();
			TubePort.Travel item = travel(new ItemStack(Items.EMERALD));
			long start = System.nanoTime();
			for (TubePort port : asked) {
				helper.assertValueEqual(port.hasRoute(above, item), expected, "whether there is a route");
			}
			time = (System.nanoTime() - start) / 1e6 / searches;
		}
		return time;
	}

	/** The level with each question looked up from the start, as slow as it gets: what {@link TubeLevel} has to answer. */
	private record Plain(ServerLevel level) implements TubeWorld<BlockPos, ItemStack> {
		private TubePort port(BlockPos cell) {
			return RedPowerBorderGameTests.gone(level, cell) ? null : TubePort.LOOKUP.find(level, cell, null);
		}

		private boolean isPipe(BlockPos cell) {
			return !RedPowerBorderGameTests.gone(level, cell) && level.getBlockEntity(cell) instanceof GenericPipeBlockEntity;
		}

		private Storage<ItemVariant> storage(BlockPos cell, int side) {
			return RedPowerBorderGameTests.gone(level, cell) || isPipe(cell) ? null : ItemStorage.SIDED.find(level, cell, Direction.from3DDataValue(side));
		}

		@Override
		public BlockPos beyond(BlockPos cell, int side) {
			return cell.relative(Direction.from3DDataValue(side));
		}

		@Override
		public int sides(BlockPos cell) {
			return port(cell) == null ? 0 : port(cell).sides();
		}

		@Override
		public int tubeClass(BlockPos cell) {
			return port(cell) == null ? 0 : port(cell).tubeClass();
		}

		@Override
		public boolean routes(BlockPos cell) {
			return port(cell) != null && port(cell).routes();
		}

		@Override
		public boolean canEnter(BlockPos cell, int side, int mode, TubeItem<ItemStack> item) {
			TubePort.Travel travel = travel(item.stack);
			travel.mode = item.mode;
			travel.colour = item.colour;
			return port(cell) != null && port(cell).canEnter(side, mode, travel) && (!routes(cell) || level.shouldTickBlocksAt(cell));
		}

		@Override
		public int weight(BlockPos cell, int side, int mode) {
			return port(cell) == null ? 0 : port(cell).weight(side, mode);
		}

		@Override
		public boolean showsSlot(BlockPos cell, int side) {
			Storage<ItemVariant> storage = storage(cell, side);
			return isPipe(cell) || storage != null && (storage.supportsInsertion() || storage.iterator().hasNext());
		}

		@Override
		public boolean hasRoom(BlockPos cell, int side, ItemStack stack) {
			Storage<ItemVariant> storage = storage(cell, side);
			return storage != null && StorageUtil.simulateInsert(storage, ItemVariant.of(stack), stack.getCount(), null) > 0;
		}

		@Override
		public boolean enter(BlockPos cell, int side, int mode, TubeItem<ItemStack> item) {
			throw new IllegalStateException("a search gives nothing");
		}

		@Override
		public boolean fill(BlockPos cell, int side, ItemStack stack) {
			throw new IllegalStateException("a search gives nothing");
		}

		@Override
		public void hand(BlockPos cell, TubeItem<ItemStack> item) {
			throw new IllegalStateException("a search gives nothing");
		}

		@Override
		public void throwUp(BlockPos cell, ItemStack stack) {
			throw new IllegalStateException("a search gives nothing");
		}
	}

	private static void mixedCell(ServerLevel level, BlockPos pos, Random random) {
		int drawn = random.nextInt(100);
		if (drawn < 62) {
			TubeKind kind = drawn < 45 ? TubeKind.PNEUMATIC : drawn < 53 ? TubeKind.REDSTONE : TubeKind.RESTRICTION;
			TubeCore core = new TubeCore(kind);
			MicroHostSwap.place(level, pos, RedPowerTubes.TUBE_BLOCK, core);
			if (random.nextInt(4) == 0) {
				core.paint(1 + random.nextInt(2));
			}
			if (random.nextInt(4) == 0) {
				String shape = List.of("cover_1", "cover_3", "hollow_1").get(random.nextInt(3));
				((MicroHostBlockEntity) level.getBlockEntity(pos)).add(random.nextInt(6), part(shape, STONE));
			}
		} else if (drawn < 74) {
			level.setBlock(pos, Blocks.CHEST.defaultBlockState(), QUIETLY);
			ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(pos);
			int left = List.of(0, 1, 27).get(random.nextInt(3));
			for (int slot = left; slot < 27; slot++) {
				chest.setItem(slot, new ItemStack(Items.STONE, slot == 26 && random.nextBoolean() ? 63 : 64));
			}
		} else if (drawn < 90) {
			level.setBlock(pos, List.of(RedPowerMachines.REDPOWER_FILTER, RedPowerMachines.TRANSPOSER, RedPowerMachines.REGULATOR, RedPowerMachines.BUFFER_CHEST,
					Blocks.FURNACE, Blocks.HOPPER, Blocks.STONE, BuildCraftTransport.block(PipeKind.STONE_TRANSPORT_PIPE)).get(random.nextInt(8)).defaultBlockState(), QUIETLY);
		}
	}

	/**
	 * A drawn network of every kind of neighbour, over a chunk that ticks, one that is only loaded, and the edge of what is
	 * loaded: the joined sides of every cell, and the way out of it in every mode, are those of the plain reading.
	 */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS * 4)
	public void searchAnswersAsThePlainReading(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerChunkCache chunks = level.getChunkSource();
		BlockPos base = helper.absolutePos(BlockPos.ZERO).offset(0, 3, FAR + 6_000);
		BlockPos corner = new BlockPos(base.getX() & ~15, base.getY(), base.getZ() & ~15);
		chunks.addTicketWithRadius(TICKING, ChunkPos.containing(corner), 1);
		helper.runBeforeTestEnd(() -> chunks.removeTicketWithRadius(TICKING, ChunkPos.containing(corner), 1));
		BlockPos last = corner.offset(31, 0, 0);
		helper.startSequence().thenWaitUntil(() -> helper.assertTrue(!RedPowerBorderGameTests.gone(level, corner) && !RedPowerBorderGameTests.gone(level, last)
				&& level.shouldTickBlocksAt(corner), "the chunks do not tick yet")).thenExecute(() -> {
			helper.assertTrue(RedPowerBorderGameTests.gone(level, last.east()) && !level.shouldTickBlocksAt(last), "the scene has no edge");
			Random random = new Random(7);
			List<BlockPos> cells = new ArrayList<>();
			for (BlockPos pos : BlockPos.betweenClosed(corner.offset(0, 0, 3), last.offset(0, 2, 12))) {
				cells.add(pos.immutable());
			}
			cells.forEach(pos -> mixedCell(level, pos, random));
			for (int row = 3; row < 12; row += 4) {
				// Double chests, some of them with a half on each side of the border between the two chunks.
				BlockPos half = corner.offset(row == 3 ? 15 : 5 + row, 2, row);
				level.setBlock(half, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.LEFT), QUIETLY);
				level.setBlock(ChestBlock.getConnectedBlockPos(half, level.getBlockState(half)), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.RIGHT), QUIETLY);
			}
			helper.assertTrue(RedPowerBorderGameTests.gone(level, last.east()), "building the scene loaded the chunk past the edge");
			TubeWorld<BlockPos, ItemStack> plain = new Plain(level);
			TubeWorld<BlockPos, ItemStack> ours = new TubeLevel(level);
			int found = 0;
			int none = 0;
			for (BlockPos pos : cells) {
				int joined = TubeRouter.connections(plain, pos);
				helper.assertValueEqual(TubeRouter.connections(ours, pos), joined, "joined sides at " + pos);
				for (int mode = TubeItem.SEEKING; mode <= TubeItem.CALLED; mode++) {
					TubeItem<ItemStack> item = item(new ItemStack(random.nextBoolean() ? Items.STONE : Items.EMERALD, 1 + random.nextInt(64)), Direction.DOWN);
					item.colour = random.nextInt(3);
					item.mode = mode;
					int sides = random.nextBoolean() ? ALL_FACES : joined;
					int startDir = random.nextInt(6);
					int way = TubeRouter.find(plain, pos, sides, item, mode, startDir);
					helper.assertValueEqual(TubeRouter.find(ours, pos, sides, item, mode, startDir), way, "the way from " + pos + " in mode " + mode);
					found += way >= 0 ? 1 : 0;
					none += way < 0 ? 1 : 0;
				}
			}
			GoodOldTimes.LOGGER.info("Searches compared with the plain reading: {} with a way, {} without", found, none);
			helper.assertTrue(found > 500 && none > 500, "the scene tells little: " + found + " with a way, " + none + " without");
			helper.assertTrue(RedPowerBorderGameTests.gone(level, last.east()), "a search loaded the chunk past the edge");
		}).thenSucceed();
	}
}
