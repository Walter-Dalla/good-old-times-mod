package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerMicroKit.dropped;
import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.isHost;
import static com.goodoldtimes.gametest.RedPowerMicroKit.part;
import static com.goodoldtimes.gametest.RedPowerMicroKit.player;
import static com.goodoldtimes.gametest.RedPowerWireKit.onStone;
import static com.goodoldtimes.gametest.RedPowerWireKit.strengthIs;
import static com.goodoldtimes.gametest.RedPowerWireKit.wireAt;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.GateBlockEntity;
import com.goodoldtimes.redpower.GateCore;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.RedPowerClock;
import com.goodoldtimes.redpower.RedPowerGates;
import com.goodoldtimes.redpower.RedPowerHandTools;
import com.goodoldtimes.redpower.RedPowerLogic;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.logic.GateState;
import com.goodoldtimes.redpower.logic.GateTable;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.WireKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/** The logic gates of RedPower in the world, one by one. */
public class RedPowerGateGameTests {
	private static final int RIGHT = FaceFrame.RIGHT;
	private static final int BACK = FaceFrame.BACK;
	private static final int LEFT = FaceFrame.LEFT;
	private static final int FRONT = FaceFrame.FRONT;

	/** Every gate here looks east: FRONT is east, RIGHT south, BACK west and LEFT north. */
	private static final BlockPos POS = new BlockPos(3, 3, 3);
	private static final float EASTWARD = -90;
	private static final double PLATE = 2 / 16.0;
	/** The AND gate that reads RIGHT and LEFT alone. */
	private static final int WITHOUT_BACK = 2;
	/** The last delay of the repeater, in ticks, and the choice that gives it. */
	private static final int LONGEST_DELAY = 256;
	private static final int LONGEST_CHOICE = 8;
	private static final int WHITE = 0;
	/** The channel of the white wire in a cable. */
	private static final int WHITE_CHANNEL = 1;
	/** Ticks for whatever a gate still has pending to run. */
	private static final int SETTLE = 6;

	static {
		RedPowerMicroKit.register();
		RedPowerFaceKit.register();
		RedPowerWireKit.register();
		// Its way to unload and load a block; its blocks are registered with it.
		RedPowerHostKit.register();
	}

	/** Puts a gate on a block of stone, with its item, by a player who looks east. */
	private static GateCore place(GameTestHelper helper, BlockPos pos, Item item) {
		helper.setBlock(pos.below(), Blocks.STONE);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		player.setYRot(EASTWARD);
		player.setXRot(0);
		ItemStack left = RedPowerMicroKit.click(helper, player, new ItemStack(item), pos.below(), Direction.UP, new Vec3(0.5, 1, 0.5));
		helper.assertTrue(left.isEmpty(), "the item of " + item + " was not used");
		GateCore gate = gate(helper, pos);
		helper.assertValueEqual(gate.face() * 4 + gate.rotation(), 0, "face and rotation of a gate placed on the floor to the east");
		return gate;
	}

	/** The gate that is at a place now, which is another after a reload. */
	private static GateCore gate(GameTestHelper helper, BlockPos pos) {
		return (GateCore) host(helper, pos).core();
	}

	private static void configure(GameTestHelper helper, BlockPos pos, int config) {
		host(helper, pos).rotate(0, true, config);
		helper.assertValueEqual(gate(helper, pos).state().config(), config, "the configuration chosen");
	}

	/** The local sides on which the game reads power from the gate. */
	private static int lit(GameTestHelper helper, BlockPos pos) {
		int lit = 0;
		for (int local = RIGHT; local <= FRONT; local <<= 1) {
			Direction side = Direction.from3DDataValue(FaceFrame.worldFace(0, gate(helper, pos).rotation(), local));
			if (helper.getLevel().getSignal(helper.absolutePos(pos), side.getOpposite()) > 0) {
				lit |= local;
			}
		}
		return lit;
	}

	private static void litIs(GameTestHelper helper, BlockPos pos, int expected, String when) {
		helper.assertValueEqual(lit(helper, pos), expected, "the lit sides " + when);
	}

	private static void redAlloy(GameTestHelper helper, BlockPos pos) {
		onStone(helper, pos, WireKind.RED_ALLOY, RedPowerWireKit.NO_COLOUR);
	}

	private static void source(GameTestHelper helper, BlockPos pos, boolean on) {
		helper.setBlock(pos, on ? Blocks.REDSTONE_BLOCK : Blocks.AIR);
	}

	/** A lever on a floor of stone, off. */
	private static void lever(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos.below(), Blocks.STONE);
		helper.setBlock(pos, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
	}

	@GameTest(maxTicks = 60)
	public void anAndGateWithTwoWiresLightsALamp(GameTestHelper helper) {
		BlockPos toTheLeft = POS.north();
		BlockPos toTheRight = POS.south();
		BlockPos lamp = POS.east();
		place(helper, POS, RedPowerGates.REDPOWER_AND_GATE);
		configure(helper, POS, WITHOUT_BACK);
		redAlloy(helper, toTheLeft);
		redAlloy(helper, toTheRight);
		lever(helper, toTheLeft.north());
		lever(helper, toTheRight.south());
		helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
		helper.startSequence()
				.thenExecuteAfter(SETTLE, () -> {
					helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, false);
					helper.pullLever(toTheLeft.north());
					strengthIs(helper, toTheLeft, 0, 255);
				})
				.thenExecuteAfter(SETTLE, () -> {
					helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, false);
					helper.assertValueEqual(gate(helper, POS).state().inputs(), LEFT, "the input of one lever");
					helper.pullLever(toTheRight.south());
				})
				.thenExecuteAfter(1, () -> helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, false))
				.thenExecuteAfter(1, () -> {
					helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, true);
					litIs(helper, POS, FRONT, "with both levers on");
					helper.pullLever(toTheLeft.north());
				})
				// The lamp of the game waits 4 ticks more to go dark.
				.thenExecuteAfter(2 + 4, () -> helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, false))
				.thenSucceed();
	}

	@GameTest(maxTicks = 80)
	public void aNotGateFeedsItselfThroughAWireAndBlinksEveryTwoTicks(GameTestHelper helper) {
		int watched = 40;
		place(helper, POS, RedPowerGates.NOT_GATE);
		BlockPos last = POS.west();
		for (BlockPos wire : List.of(POS.east(), POS.east().south(), POS.south(), last.south(), last)) {
			redAlloy(helper, wire);
		}
		List<Boolean> seen = new ArrayList<>();
		GameTestSequence sequence = helper.startSequence().thenIdle(SETTLE);
		for (int tick = 0; tick < watched; tick++) {
			sequence.thenExecuteAfter(1, () -> {
				boolean on = lit(helper, POS) != 0;
				helper.assertValueEqual(wireAt(helper, last).strength(0, 0) > 0, on, "the end of the wire is as lit as the gate");
				seen.add(on);
			});
		}
		sequence.thenExecute(() -> {
			for (int tick = 2; tick < watched; tick++) {
				helper.assertValueEqual(seen.get(tick), !seen.get(tick - 2), "lit at tick " + tick + " of " + seen);
			}
			helper.assertValueEqual((int) seen.stream().filter(on -> on).count(), watched / 2, "ticks lit of " + seen);
		}).thenSucceed();
	}

	/**
	 * Modes 0 and 1 light the side that won and read it back. The pulse on the losing side puts it out in the same tick,
	 * and until the swap ends, 2 ticks later, nothing else is lit.
	 */
	@GameTest(maxTicks = 600)
	public void theLatchSwapShowsOnlyTheWinningSideForTwoTicks(GameTestHelper helper) {
		GameTestSequence sequence = helper.startSequence();
		for (boolean wired : new boolean[] {true, false}) {
			for (int mode : new int[] {0, 1}) {
				for (int pulse : new int[] {1, 3}) {
					sequence.thenExecute(() -> latch(helper, mode, wired)).thenIdle(SETTLE);
					swap(helper, sequence, mode, wired, pulse, LEFT);
					swap(helper, sequence, mode, wired, pulse, RIGHT);
				}
			}
		}
		sequence.thenSucceed();
	}

	private static void latch(GameTestHelper helper, int mode, boolean wired) {
		for (BlockPos pos : List.of(POS, POS.north(), POS.south())) {
			helper.setBlock(pos, Blocks.AIR);
		}
		place(helper, POS, RedPowerGates.RS_LATCH);
		configure(helper, POS, mode);
		if (wired) {
			redAlloy(helper, POS.north());
			redAlloy(helper, POS.south());
		}
	}

	/** Which end of the plate each side of the latch lights with it. */
	private static int pair(int mode, int side) {
		return side | (side == LEFT == (mode == 0) ? FRONT : BACK);
	}

	/** A pulse on the side that is dark, and the 8 ticks after it began. */
	private static void swap(GameTestHelper helper, GameTestSequence sequence, int mode, boolean wired, int pulse, int side) {
		int other = side == LEFT ? RIGHT : LEFT;
		BlockPos beside = side == LEFT ? POS.north() : POS.south();
		BlockPos source = wired ? beside.relative(side == LEFT ? Direction.NORTH : Direction.SOUTH) : beside;
		String scene = " (mode " + mode + (wired ? ", wired" : ", no wire") + ", a pulse of " + pulse + " to " + (side == LEFT ? "LEFT" : "RIGHT") + ")";
		for (int tick = 0; tick <= 8; tick++) {
			int now = tick;
			sequence.thenExecuteAfter(1, () -> {
				if (now == 0) {
					litIs(helper, POS, pair(mode, other), "before the pulse" + scene);
					source(helper, source, true);
				} else if (now == pulse) {
					// The tick of the gate has run already in this one.
					litIs(helper, POS, now < 2 ? side : pair(mode, side), "at the end of the pulse" + scene);
					source(helper, source, false);
				}
				litIs(helper, POS, now < 2 ? side : pair(mode, side), now + " ticks after the pulse began" + scene);
				if (wired) {
					strengthIs(helper, beside, 0, 255);
					strengthIs(helper, side == LEFT ? POS.south() : POS.north(), 0, 0);
				}
			});
		}
	}

	@GameTest
	public void aLeverBesideANullCellLightsItsLine(GameTestHelper helper) {
		BlockPos lever = POS.west();
		BlockPos ahead = POS.east();
		BlockPos aside = POS.south();
		place(helper, POS, RedPowerGates.NULL_CELL);
		lever(helper, lever);
		redAlloy(helper, ahead);
		redAlloy(helper, aside);
		litIs(helper, POS, 0, "of a cell with nothing lit");
		// 3 steps from the cell and 4 from the wire, and beside neither the lever nor the block under it.
		BlockPos listener = POS.north().west().above();
		helper.setBlock(listener, RedPowerMicroKit.LISTENER);
		RedPowerMicroKit.heard(helper, listener);
		helper.pullLever(lever);
		helper.assertTrue(RedPowerMicroKit.heard(helper, listener), "a cell that was lit did not tell the 63 positions around");
		litIs(helper, POS, FRONT | BACK, "with the lever on");
		strengthIs(helper, ahead, 0, 254);
		strengthIs(helper, aside, 0, 0);
		helper.assertValueEqual(((GateCore.View) gate(helper, POS).renderData()).strengths(), List.of(255, 0), "the strengths drawn");
		helper.pullLever(lever);
		litIs(helper, POS, 0, "with the lever off");
		strengthIs(helper, ahead, 0, 0);

		source(helper, aside.south(), true);
		litIs(helper, POS, RIGHT | LEFT, "with the line across lit");
		strengthIs(helper, ahead, 0, 0);
		helper.succeed();
	}

	/** An array cell stands high, and the walls it is on make no difference to that but for the original's own. */
	@GameTest
	public void anArrayCellIsHigherThanAPlate(GameTestHelper helper) {
		for (Direction face : Direction.values()) {
			helper.setBlock(POS.relative(face), Blocks.STONE);
			GateCore cell = GateCore.of(GateKind.INVERT_CELL, face.get3DDataValue(), 0);
			helper.assertTrue(MicroHostSwap.place(helper.getLevel(), helper.absolutePos(POS), RedPowerLogic.GATE_BLOCK, cell), "the cell was refused");
			double height = face.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 0.75 : 0.85;
			double stands = host(helper, POS).collisionShape().max(face.getAxis())
					- host(helper, POS).collisionShape().min(face.getAxis());
			helper.assertTrue(Math.abs(stands - height) < 1.0E-6, "a cell on " + face + " stands " + stands);
			helper.setBlock(POS, Blocks.AIR);
			helper.setBlock(POS.relative(face), Blocks.AIR);
		}
		place(helper, POS, RedPowerGates.BUS_TRANSCEIVER);
		helper.assertValueEqual(host(helper, POS).collisionShape().bounds().getYsize(), PLATE, "the height of the transceiver");
		helper.succeed();
	}

	/**
	 * A gate powers strongly the block ahead, which lights what lies on it. While the network is being measured what is a
	 * part of it keeps silent, or its own signal would come back to it through that block.
	 */
	@GameTest(maxTicks = 40)
	public void onlyAPlainGateAnswersTheGameDuringASearch(GameTestHelper helper) {
		BlockPos stone = POS.east();
		helper.setBlock(stone, Blocks.STONE);
		RedPowerFaceKit.WireOnABlock wire = new RedPowerFaceKit.WireOnABlock(helper, stone, Direction.WEST);
		place(helper, POS, RedPowerGates.NOT_GATE);
		helper.startSequence().thenExecuteAfter(SETTLE, () -> {
			litIs(helper, POS, RIGHT | LEFT | FRONT, "of a NOT gate with no input");
			helper.assertValueEqual(wire.measure(), 255, "the wire on the stone that the gate powers");
			helper.setBlock(POS, Blocks.AIR);
			helper.assertValueEqual(wire.measure(), 0, "the wire once the gate is gone");

			place(helper, POS, RedPowerGates.NULL_CELL);
			source(helper, POS.west(), true);
			helper.assertValueEqual(helper.getLevel().getDirectSignal(helper.absolutePos(POS), Direction.WEST), 15, "strong power of the lit cell");
			helper.assertValueEqual(wire.measure(), 0, "the wire on the stone beside the lit cell, during the search");
			helper.setBlock(POS, Blocks.AIR);

			place(helper, POS, RedPowerGates.BUS_TRANSCEIVER);
			litIs(helper, POS, 0, "of the transceiver, which gives no plain signal");
			helper.assertValueEqual(wire.measure(), 0, "the wire on the stone beside the transceiver, during the search");
			helper.assertTrue(wire.askedInTheFlood(), "the game was not asked during the search");
		}).thenSucceed();
	}

	/** Only what carries signal is a wire to the engine: it would take any other gate for a source that never gives. */
	@GameTest
	public void onlyTheCellsAndTheTransceiverAreWires(GameTestHelper helper) {
		for (GateKind kind : GateKind.values()) {
			boolean carries = kind.family() == GateKind.Family.ARRAY || kind.family() == GateKind.Family.BUS;
			helper.assertValueEqual(GateCore.of(kind, 0, 0) instanceof SignalNode.Wire, carries, kind + " is a wire");
		}
		helper.succeed();
	}

	@GameTest
	public void everyItemPlacesItsKindAndIsWhatThatDrops(GameTestHelper helper) {
		for (GateKind kind : GateKind.values()) {
			Item item = BuiltInRegistries.ITEM.getValue(GoodOldTimes.id(kind.id()));
			GateCore gate = place(helper, POS, item);
			helper.assertValueEqual(gate.gateKind(), kind, "the kind that " + item + " places");
			List<ItemStack> drops = gate.drops();
			helper.assertTrue(drops.size() == 1 && drops.getFirst().is(item) && drops.getFirst().getCount() == 1, kind + " drops " + drops);
			helper.setBlock(POS, Blocks.AIR);
		}
		helper.succeed();
	}

	@GameTest
	public void sneakingOnTheCoverChangesTheConfiguration(GameTestHelper helper) {
		place(helper, POS, RedPowerGates.REDPOWER_AND_GATE);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RedPowerHandTools.SCREWDRIVER));
		player.setShiftKeyDown(true);
		turnAt(helper, player, PLATE);
		helper.assertValueEqual(gate(helper, POS).state().config(), 1, "the configuration after a click on the plate");
		helper.assertTrue(host(helper, POS).add(1, part("cover_1", "stone")), "the cover of the scene was refused");
		for (int config = 2; config <= GateKind.AND.configs(); config++) {
			turnAt(helper, player, 1);
			helper.assertValueEqual(gate(helper, POS).state().config(), config % GateKind.AND.configs(), "the configuration after a click on the cover");
		}
		helper.assertValueEqual(player.getMainHandItem().getDamageValue(), GateKind.AND.configs(), "wear after " + GateKind.AND.configs() + " choices");
		helper.assertValueEqual(gate(helper, POS).rotation(), 0, "the rotation after the choices");

		player.setShiftKeyDown(false);
		turnAt(helper, player, 1);
		helper.assertValueEqual(gate(helper, POS).rotation(), 0, "the rotation after a click on the cover of a player who stands");
		helper.setBlock(POS, Blocks.AIR);

		place(helper, POS, RedPowerGates.REDPOWER_REPEATER);
		player.setShiftKeyDown(true);
		turnAt(helper, player, PLATE);
		helper.assertValueEqual(gate(helper, POS).state().config(), 0, "the delay of a repeater after the screwdriver");
		helper.succeed();
	}

	/** Clicks what is in the block at that height, from above. */
	private static void turnAt(GameTestHelper helper, ServerPlayer player, double height) {
		RedPowerMicroKit.click(helper, player, POS, Direction.UP, new Vec3(0.5, height, 0.5));
	}

	/** A side that a configuration turns off lets go of the wire and of the dust beside it, and takes them again. */
	@GameTest
	public void aConfigurationOpensAndClosesTheSides(GameTestHelper helper) {
		place(helper, POS, RedPowerGates.REDPOWER_AND_GATE);
		redAlloy(helper, POS.south());
		// Lit from the north, so that it points at the gate only if the gate takes it.
		for (int x = 2; x <= 4; x++) {
			helper.setBlock(new BlockPos(x, 2, 2), Blocks.STONE);
			helper.setBlock(new BlockPos(x, 3, 2), Blocks.REDSTONE_WIRE);
		}
		int toTheGate = RedPowerWireKit.edge(Direction.DOWN, Direction.NORTH);
		for (int config = GateKind.AND.configs() - 1; config >= 0; config--) {
			configure(helper, POS, config);
			int joins = GateTable.joins(GateKind.AND, config);
			helper.assertValueEqual((wireAt(helper, POS.south()).renderData().connected() & toTheGate) != 0, (joins & RIGHT) != 0,
					"the wire on the right is joined, configuration " + config);
			helper.assertValueEqual(helper.getBlockState(POS.north()).getValue(RedstoneWireBlock.SOUTH).isConnected(), (joins & LEFT) != 0,
					"the dust on the left points at the gate, configuration " + config);
		}
		helper.succeed();
	}

	@GameTest
	public void aClickAdvancesTheRepeater(GameTestHelper helper) {
		place(helper, POS, RedPowerGates.REDPOWER_REPEATER);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		for (int click = 1; click <= LONGEST_CHOICE + 1; click++) {
			turnAt(helper, player, PLATE);
			helper.assertValueEqual(gate(helper, POS).state().config(), click % (LONGEST_CHOICE + 1), "the delay after " + click + " clicks");
		}
		helper.assertTrue(host(helper, POS).add(1, part("cover_1", "stone")), "the cover of the scene was refused");
		turnAt(helper, player, 1);
		helper.assertValueEqual(gate(helper, POS).state().config(), 0, "the delay after a click on the cover");
		helper.setBlock(POS, Blocks.AIR);

		place(helper, POS, RedPowerGates.TOGGLE_LATCH);
		int before = lit(helper, POS);
		turnAt(helper, player, PLATE);
		int after = lit(helper, POS);
		helper.assertValueEqual(before | after, FRONT | BACK, "the sides of the toggle latch before and after a click");
		helper.assertValueEqual(before & after, 0, "a side lit before and after the click");
		helper.succeed();
	}

	/** It drops the item of its kind, and the wire it fed goes dark with it. */
	@GameTest(maxTicks = 40)
	public void aGateThatFallsDropsItsItemAndPutsItsWireOut(GameTestHelper helper) {
		place(helper, POS, RedPowerGates.NOT_GATE);
		redAlloy(helper, POS.south());
		helper.assertTrue(host(helper, POS).add(1, part("cover_1", "stone")), "the cover of the scene was refused");
		helper.startSequence().thenExecuteAfter(SETTLE, () -> {
			strengthIs(helper, POS.south(), 0, 255);
			helper.setBlock(POS.below(), Blocks.AIR);
			helper.assertTrue(isHost(helper, POS), "the cover did not stay");
			strengthIs(helper, POS.south(), 0, 0);
			List<ItemStack> items = dropped(helper);
			helper.assertTrue(items.size() == 1 && items.getFirst().is(RedPowerGates.NOT_GATE), "dropped " + items);
		}).thenSucceed();
	}

	/** An idle latch of mode 2 looks at its inputs every 2 ticks: that is saved, and the players are not told. */
	@GameTest(maxTicks = 60)
	public void aPendingTickIsSavedAndNotSent(GameTestHelper helper) {
		place(helper, POS, RedPowerGates.RS_LATCH);
		configure(helper, POS, 2);
		Object[] drawn = new Object[1];
		long[] pending = new long[1];
		helper.startSequence()
				.thenExecuteAfter(SETTLE, () -> {
					drawn[0] = host(helper, POS).getRenderData();
					pending[0] = gate(helper, POS).state().tickAt();
				})
				.thenExecuteAfter(4, () -> {
					helper.assertTrue(gate(helper, POS).state().tickAt() > pending[0], "the latch asked for no other tick");
					helper.assertTrue(host(helper, POS).getRenderData() == drawn[0], "the gate was drawn again");
					// All in this tick: other tests change the same chunk in the next.
					LevelChunk chunk = helper.getLevel().getChunkAt(helper.absolutePos(POS));
					chunk.tryMarkSaved();
					long before = gate(helper, POS).state().tickAt();
					jump(helper, 1000, () -> {
						helper.assertTrue(gate(helper, POS).state().tickAt() != before, "the pending tick did not run");
						helper.assertTrue(host(helper, POS).getRenderData() == drawn[0], "the gate was drawn again after the jump");
						helper.assertTrue(chunk.isUnsaved(), "the chunk is not to be saved");
					});
				})
				.thenSucceed();
	}

	@GameTest(maxTicks = LONGEST_DELAY + 60)
	public void aRepeaterOf256FinishesItsWaitAfterSaveAndLoad(GameTestHelper helper) {
		int reload = 100;
		place(helper, POS, RedPowerGates.REDPOWER_REPEATER);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		for (int click = 0; click < LONGEST_CHOICE; click++) {
			turnAt(helper, player, PLATE);
		}
		helper.startSequence()
				.thenExecuteAfter(SETTLE, () -> source(helper, POS.west(), true))
				.thenExecuteAfter(reload, () -> {
					litIs(helper, POS, 0, "before the reload");
					GateState before = gate(helper, POS).state();
					RedPowerHostKit.unloadAndLoad(helper, POS);
					helper.assertValueEqual(gate(helper, POS).state(), before, "the state after the reload");
				})
				.thenExecuteAfter(LONGEST_DELAY - reload - 1, () -> litIs(helper, POS, 0, "one tick before the end of the wait"))
				.thenExecuteAfter(1, () -> litIs(helper, POS, FRONT, "at the end of the wait"))
				.thenSucceed();
	}

	@GameTest(maxTicks = 80)
	public void aLatchKeepsItsSideThroughSaveAndLoad(GameTestHelper helper) {
		latch(helper, 0, true);
		helper.startSequence()
				.thenExecuteAfter(SETTLE, () -> source(helper, POS.north().north(), true))
				.thenExecuteAfter(1, () -> source(helper, POS.north().north(), false))
				.thenExecuteAfter(SETTLE, () -> {
					litIs(helper, POS, pair(0, LEFT), "before the reload");
					RedPowerHostKit.unloadAndLoad(helper, POS);
					litIs(helper, POS, pair(0, LEFT), "right after the reload");
				})
				.thenExecuteAfter(SETTLE, () -> litIs(helper, POS, pair(0, LEFT), "some ticks after the reload"))
				.thenSucceed();
	}

	@GameTest(maxTicks = 60)
	public void anArrayCellKeepsBothStrengthsThroughSaveAndLoad(GameTestHelper helper) {
		place(helper, POS, RedPowerGates.NULL_CELL);
		redAlloy(helper, POS.south());
		source(helper, POS.west(), true);
		source(helper, POS.south().south(), true);
		List<Integer> strengths = List.of(255, 254);
		helper.assertValueEqual(((GateCore.View) gate(helper, POS).renderData()).strengths(), strengths, "the strengths before the reload");
		RedPowerHostKit.unloadAndLoad(helper, POS);
		helper.assertValueEqual(((GateCore.View) gate(helper, POS).renderData()).strengths(), strengths, "the strengths after the reload");
		litIs(helper, POS, FaceFrame.ALL, "after the reload");
		helper.startSequence()
				.thenExecuteAfter(SETTLE, () -> {
					helper.assertValueEqual(((GateCore.View) gate(helper, POS).renderData()).strengths(), strengths, "the strengths some ticks later");
					source(helper, POS.west(), false);
					litIs(helper, POS, RIGHT | LEFT, "once the source of one line is gone");
				})
				.thenSucceed();
	}

	/** With both ways open each cable feeds the other, so what was once lit stays, with no source left, until a way closes. */
	@GameTest(maxTicks = 100)
	public void aSelfKeptTransceiverSignalSurvivesSaveAndLoad(GameTestHelper helper) {
		BlockPos ahead = POS.east();
		BlockPos behind = POS.west();
		BlockPos white = ahead.east();
		place(helper, POS, RedPowerGates.BUS_TRANSCEIVER);
		onStone(helper, ahead, WireKind.CABLE, RedPowerWireKit.NO_COLOUR);
		onStone(helper, behind, WireKind.CABLE, RedPowerWireKit.NO_COLOUR);
		onStone(helper, white, WireKind.INSULATED, WHITE);
		source(helper, POS.south(), true);
		source(helper, POS.north(), true);
		helper.startSequence()
				.thenExecuteAfter(SETTLE, () -> {
					cablesAreLit(helper, false, "before the signal");
					source(helper, white.east(), true);
				})
				.thenExecuteAfter(SETTLE, () -> source(helper, white.east(), false))
				.thenExecuteAfter(SETTLE, () -> {
					cablesAreLit(helper, true, "after the source left");
					GateState before = gate(helper, POS).state();
					RedPowerHostKit.unloadAndLoad(helper, POS);
					helper.assertValueEqual(gate(helper, POS).state(), before, "the state after the reload");
				})
				.thenExecuteAfter(2 * SETTLE, () -> {
					cablesAreLit(helper, true, "after the reload");
					source(helper, POS.south(), false);
					source(helper, POS.north(), false);
				})
				.thenExecuteAfter(SETTLE, () -> cablesAreLit(helper, false, "with both ways closed"))
				.thenSucceed();
	}

	/** It takes the cable that was lit before it came at its first tick, and lets it through at the next: 4 ticks, not 2. */
	@GameTest(maxTicks = 60)
	public void aTransceiverPutBesideALitCableWaitsFourTicks(GameTestHelper helper) {
		BlockPos ahead = POS.east();
		BlockPos behind = POS.west();
		onStone(helper, ahead, WireKind.CABLE, RedPowerWireKit.NO_COLOUR);
		onStone(helper, behind, WireKind.CABLE, RedPowerWireKit.NO_COLOUR);
		onStone(helper, behind.north(), WireKind.INSULATED, WHITE);
		source(helper, behind.north().north(), true);
		source(helper, POS.south(), true);
		helper.startSequence()
				.thenExecuteAfter(SETTLE, () -> {
					helper.assertTrue(wireAt(helper, behind).strength(0, WHITE_CHANNEL) > 0, "the cable of the scene is dark");
					place(helper, POS, RedPowerGates.BUS_TRANSCEIVER);
				})
				.thenExecuteAfter(3, () -> strengthIs(helper, ahead, WHITE_CHANNEL, 0))
				.thenExecuteAfter(1, () -> strengthIs(helper, ahead, WHITE_CHANNEL, 254))
				.thenSucceed();
	}

	private static void cablesAreLit(GameTestHelper helper, boolean lit, String when) {
		for (BlockPos cable : List.of(POS.east(), POS.west())) {
			for (int channel = 1; channel <= 16; channel++) {
				helper.assertValueEqual(wireAt(helper, cable).strength(0, channel) > 0, lit && channel == WHITE_CHANNEL,
						"the cable at " + cable + ", channel " + channel + ", " + when);
			}
		}
	}

	/** What the screen sets is kept, whatever else the gate goes through. */
	@GameTest
	public void theSettingsOfAGateAreSaved(GameTestHelper helper) {
		for (GateKind kind : List.of(GateKind.TIMER, GateKind.SEQUENCER, GateKind.STATE_CELL, GateKind.COUNTER)) {
			helper.setBlock(POS.below(), Blocks.STONE);
			helper.assertTrue(MicroHostSwap.place(helper.getLevel(), helper.absolutePos(POS), RedPowerLogic.GATE_BLOCK, GateCore.of(kind, 0, 0)),
					"the gate was refused");
			int[] chosen = kind == GateKind.COUNTER ? new int[] {30, 3, 2} : new int[] {120};
			Object drawn = host(helper, POS).getRenderData();
			((GateBlockEntity) host(helper, POS)).settings(chosen);
			helper.assertTrue(host(helper, POS).getRenderData() != drawn, "the players were not sent the settings of " + kind);
			RedPowerHostKit.unloadAndLoad(helper, POS);
			int[] kept = ((GateBlockEntity) host(helper, POS)).settings();
			helper.assertTrue(Arrays.equals(kept, chosen), "the settings of " + kind + " after the reload: " + Arrays.toString(kept));
			helper.setBlock(POS, Blocks.AIR);
		}
		helper.succeed();
	}

	/** The day jumps ahead as in a slept night, in this one tick, and the timer ticks after it. */
	private static void jump(GameTestHelper helper, int ticks, Runnable then) {
		ServerLevel level = helper.getLevel();
		RedPowerGateClockGameTests.withClock(level, clock -> {
			level.clockManager().addTicks(clock, ticks);
			RedPowerClock.observe(level.getServer());
			gate(helper, POS).tick();
			then.run();
		});
	}

	/** What the players were last sent: it is made again only when the gate is sent. */
	private static GateCore.View sent(GameTestHelper helper) {
		return (GateCore.View) ((MicroHostBlockEntity.CoreRenderData) host(helper, POS).getRenderData()).core();
	}

	/**
	 * A slept night moves no state of a timer that goes on waiting, but the players see its pointer by the time of the
	 * game: they are sent its start again, also when it came from disk meanwhile.
	 */
	@GameTest(maxTicks = 60)
	public void aTimerSendsItsStartAgainAfterASleptNight(GameTestHelper helper) {
		place(helper, POS, RedPowerGates.REDPOWER_TIMER);
		((GateBlockEntity) host(helper, POS)).settings(new int[] {12_000});
		// It counts from the first tick of the world until something holds it once.
		helper.startSequence().thenExecuteAfter(SETTLE, () -> {
			source(helper, POS.west(), true);
			source(helper, POS.west(), false);
		}).thenExecuteAfter(1, () -> {
			long start = gate(helper, POS).state().start() - RedPowerClock.jumps(helper.getLevel());
			long age = helper.getLevel().getGameTime() - start;
			helper.assertTrue(age >= 0 && age <= SETTLE, "the count began " + age + " ticks ago, in the time of the game");
			helper.assertValueEqual(sent(helper).start(), start, "the start sent before the night");
			helper.assertTrue(sent(helper).running(), "the pointer stands still");
			GateState waiting = gate(helper, POS).state();
			jump(helper, 5000, () -> {
				helper.assertValueEqual(gate(helper, POS).state(), waiting, "the state after the night");
				helper.assertValueEqual(sent(helper).start(), start - 5000, "the start sent after the night");
				MicroHostBlockEntity client = (MicroHostBlockEntity) RedPowerLogic.GATE_BLOCK.newBlockEntity(BlockPos.ZERO, helper.getBlockState(POS));
				read(helper, client, host(helper, POS).getUpdateTag(helper.getLevel().registryAccess()));
				helper.assertValueEqual(((GateCore.View) client.core().renderData()).start(), start - 5000, "the start read by a client");
			});

			RedPowerHostKit.unloadAndLoad(helper, POS);
			helper.assertValueEqual(sent(helper).start(), start, "the start after the reload");
			jump(helper, 700, () -> helper.assertValueEqual(sent(helper).start(), start - 700, "the start sent after the reload and a night"));
			source(helper, POS.west(), true);
			helper.assertFalse(sent(helper).running(), "the pointer of a held timer goes on");
		}).thenSucceed();
	}

	/** The client keeps the block entity when a gate takes the place of another in one tick; one of the server may meet a kind unknown to it. */
	@GameTest
	public void theKindReadIsTheKindOfTheCore(GameTestHelper helper) {
		place(helper, POS, RedPowerGates.NULL_CELL);
		ServerLevel level = helper.getLevel();
		CompoundTag saved = host(helper, POS).saveCustomOnly(level.registryAccess());
		MicroHostBlockEntity other = (MicroHostBlockEntity) RedPowerLogic.GATE_BLOCK.newBlockEntity(BlockPos.ZERO, helper.getBlockState(POS));
		read(helper, other, saved);
		helper.assertValueEqual(((GateCore) other.core()).gateKind(), GateKind.NULL_CELL, "the kind read");
		saved.getCompoundOrEmpty("core").putString("kind", GateKind.TIMER.id());
		read(helper, other, saved);
		helper.assertValueEqual(((GateCore) other.core()).gateKind(), GateKind.TIMER, "the kind read over another");
		helper.assertFalse(other.core() instanceof SignalNode.Wire, "the core of a cell stayed in a timer");

		saved.getCompoundOrEmpty("core").putString("kind", "no_such_gate");
		MicroHostBlockEntity unknown = (MicroHostBlockEntity) RedPowerLogic.GATE_BLOCK.newBlockEntity(BlockPos.ZERO, helper.getBlockState(POS));
		read(helper, unknown, saved);
		helper.assertTrue(unknown.core() == null, "a gate was made of an unknown kind");
		helper.succeed();
	}

	/** A command writes another kind over a lit cell: the wire that the cell fed goes dark. */
	@GameTest
	public void aKindWrittenOverACellPutsItsWireOut(GameTestHelper helper) {
		place(helper, POS, RedPowerGates.NULL_CELL);
		redAlloy(helper, POS.east());
		source(helper, POS.west(), true);
		strengthIs(helper, POS.east(), 0, 254);
		CompoundTag saved = host(helper, POS).saveCustomOnly(helper.getLevel().registryAccess());
		CompoundTag core = saved.getCompoundOrEmpty("core");
		core.putString("kind", GateKind.BUFFER.id());
		core.putInt("outputs", 0);
		read(helper, host(helper, POS), saved);
		helper.assertValueEqual(gate(helper, POS).gateKind(), GateKind.BUFFER, "the kind written");
		strengthIs(helper, POS.east(), 0, 0);
		helper.succeed();
	}

	private static void read(GameTestHelper helper, MicroHostBlockEntity into, CompoundTag saved) {
		into.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
	}

	@GameTest
	public void aGateGlowsNine(GameTestHelper helper) {
		place(helper, POS, RedPowerGates.NOT_GATE);
		helper.assertValueEqual(helper.getBlockState(POS).getLightEmission(), 9, "the light of a gate");
		helper.assertTrue(host(helper, POS).add(1, part("cover_1", "glowstone")), "the cover of the scene was refused");
		helper.assertValueEqual(helper.getBlockState(POS).getLightEmission(), 9, "the light of a gate under a cover, which gives none");
		RedPowerHostKit.unloadAndLoad(helper, POS);
		helper.assertValueEqual(helper.getBlockState(POS).getLightEmission(), 9, "the light of a gate after the reload");
		helper.setBlock(POS, Blocks.AIR);
		place(helper, POS, RedPowerGates.LIGHT_SENSOR);
		helper.assertValueEqual(helper.getBlockState(POS).getLightEmission(), 0, "the light of a light sensor");
		helper.succeed();
	}

	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS)
	public void aGateInAnUnloadedNeighbourIsNotAsked(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos far = helper.absolutePos(POS).offset(0, 0, 90_000);
		BlockPos border = new BlockPos(far.getX() | 15, far.getY(), (far.getZ() & ~15) + 8);
		BlockPos beyond = border.east();
		level.setBlockAndUpdate(border.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(beyond.below(), Blocks.STONE.defaultBlockState());
		// The two face each other: the one beyond the border is lit, and lights the back of this one.
		GateCore reads = GateCore.of(GateKind.BUFFER, 0, 2);
		helper.assertTrue(MicroHostSwap.place(level, border, RedPowerLogic.GATE_BLOCK, reads), "the gate of the scene was refused");
		helper.assertTrue(MicroHostSwap.place(level, beyond, RedPowerLogic.GATE_BLOCK, GateCore.of(GateKind.COUNTER, 0, 0)), "the gate beyond was refused");
		helper.assertValueEqual(reads.state().inputs(), BACK, "read from the counter, which lights its back at zero");
		ServerChunkCache chunks = level.getChunkSource();
		chunks.addTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(border), 0);
		helper.runBeforeTestEnd(() -> chunks.removeTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(border), 0));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(chunks.getChunkNow(beyond.getX() >> 4, beyond.getZ() >> 4) == null, "the chunk beyond is still loaded"))
				.thenExecute(() -> {
					level.neighborChanged(border, Blocks.STONE, null);
					reads.tick();
					helper.assertValueEqual(reads.state().inputs(), 0, "read from a chunk that is not loaded");
					helper.assertTrue(chunks.getChunkNow(beyond.getX() >> 4, beyond.getZ() >> 4) == null, "the gate loaded the chunk beyond");
					level.getChunk(beyond);
				})
				.thenExecuteAfter(1, () -> helper.assertValueEqual(reads.state().inputs(), BACK, "read once the chunk came back"))
				.thenSucceed();
	}
}
