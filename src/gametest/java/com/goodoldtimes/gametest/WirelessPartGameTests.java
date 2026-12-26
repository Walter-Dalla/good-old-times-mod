package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.WirelessEtherGameTests.CHUNK_TICKS;
import static com.goodoldtimes.gametest.WirelessEtherGameTests.chunkNow;
import static com.goodoldtimes.gametest.WirelessEtherGameTests.far;
import static com.goodoldtimes.gametest.WirelessEtherGameTests.isUnloaded;
import static com.goodoldtimes.gametest.WirelessTestKit.boltsTo;
import static com.goodoldtimes.gametest.WirelessTestKit.frequencyIs;
import static com.goodoldtimes.gametest.WirelessTestKit.sees;
import static com.goodoldtimes.gametest.WirelessTestKit.unload;
import static com.goodoldtimes.gametest.WirelessTestKit.watcher;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import com.goodoldtimes.redpower.BusDevice;
import com.goodoldtimes.redpower.BusIdMenu;
import com.goodoldtimes.redpower.CpuBlockEntity;
import com.goodoldtimes.redpower.MicroHostBlock;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.RedPowerControl;
import com.goodoldtimes.redpower.RedPowerHandTools;
import com.goodoldtimes.redpower.WireWorld;
import com.goodoldtimes.redpower.control.CpuCore;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.SignalWorld;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.wirelessredstone.BoltServer.BoltPayload;
import com.goodoldtimes.wirelessredstone.FrequencyPayloads;
import com.goodoldtimes.wirelessredstone.JamServer;
import com.goodoldtimes.wirelessredstone.WirelessDevices;
import com.goodoldtimes.wirelessredstone.WirelessFrequency;
import com.goodoldtimes.wirelessredstone.WirelessNode;
import com.goodoldtimes.wirelessredstone.WirelessPartBlock;
import com.goodoldtimes.wirelessredstone.WirelessPartCore;
import com.goodoldtimes.wirelessredstone.WirelessPartCore.View;
import com.goodoldtimes.wirelessredstone.WirelessPartItem;
import com.goodoldtimes.wirelessredstone.WirelessPartItems;
import com.goodoldtimes.wirelessredstone.WirelessParts;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The parts of Wireless Redstone that lie on a face of a block: transmitter, receiver and jammer. Frequencies 3800 to
 * 3899.
 */
public class WirelessPartGameTests {
	private static final BlockPos PART = new BlockPos(3, 3, 3);
	private static final BlockPos TRANSMITTER = new BlockPos(2, 3, 2);
	private static final BlockPos RECEIVER = new BlockPos(5, 3, 5);
	/** High in the air, so that a jammer reaches nothing of the tests beside; and a part over it, with nothing between them. */
	private static final BlockPos JAMMER = new BlockPos(4, 100, 4);
	private static final BlockPos NEAR = JAMMER.above(3);
	private static final int LONG_TERM = 1000;
	/** Where a part answers on the bus of the computer when nobody changed it. */
	private static final int BUS_ADDRESS = 10;
	/** A term long enough to look inside it. */
	private static final int TERM = 8;
	/** Enough for a bolt already in the air to land: its jammer cannot call it back, and it jams where it lands. */
	private static final int LANDED = 40;
	/** The ticks of the world at which the waits near a jammer start over. */
	private static final int DRAWN_EVERY = 600;
	/** The longest blink: 8 bits, each for 3 ticks. */
	private static final int BLINK = 24;
	/** Enough for a watcher to be sent the chunk they are in, with the whole build beside, and to see a bolt. */
	private static final int WATCHED_TICKS = 1000;

	static {
		RedPowerWireKit.register();
		WirelessTestKit.register();
		// Its covers.
		RedPowerMicroKit.register();
	}

	private static WirelessPartBlock block(int type) {
		return switch (type) {
			case PartRule.TRANSMITTER -> WirelessParts.TRANSMITTER;
			case PartRule.RECEIVER -> WirelessParts.RECEIVER;
			default -> WirelessParts.JAMMER;
		};
	}

	/** Puts a part at a position of the level, on a block of stone. */
	private static WirelessPartCore put(GameTestHelper helper, BlockPos at, int type, int face, int rotation) {
		ServerLevel level = helper.getLevel();
		level.setBlockAndUpdate(at.relative(Direction.from3DDataValue(face)), Blocks.STONE.defaultBlockState());
		WirelessPartCore part = new WirelessPartCore(type, face, rotation);
		check(helper, MicroHostSwap.place(level, at, block(type), part), "the part of the scene was refused at " + at);
		return part;
	}

	/** The same on the floor of a place of the test, on a frequency. */
	private static WirelessPartCore tuned(GameTestHelper helper, BlockPos pos, int type, int frequency) {
		WirelessPartCore part = put(helper, helper.absolutePos(pos), type, 0, 0);
		tune(helper, pos, frequency);
		return part;
	}

	private static void tune(GameTestHelper helper, BlockPos pos, int frequency) {
		((FrequencyPayloads.Tunable) helper.getBlockEntity(pos, MicroHostBlockEntity.class)).tune(frequency);
	}

	/** Where the back of a part points. */
	private static Direction back(WirelessPartCore part) {
		return Direction.from3DDataValue(FaceFrame.worldFace(part.face(), part.rotation(), FaceFrame.BACK));
	}

	/** Puts a block of redstone behind a part, or takes it away. */
	private static void power(GameTestHelper helper, BlockPos pos, WirelessPartCore part, boolean on) {
		helper.setBlock(pos.relative(back(part)), on ? Blocks.REDSTONE_BLOCK : Blocks.AIR);
	}

	private static View view(WirelessPartCore part) {
		return (View) part.renderData();
	}

	/** The signal a part gives to a side is full, weak and strong, or none. */
	private static void gives(GameTestHelper helper, BlockPos pos, Direction side, boolean on) {
		BlockPos at = helper.absolutePos(pos);
		// The game asks with the way from who asks to the part.
		helper.assertValueEqual(helper.getLevel().getSignal(at, side.getOpposite()), on ? 15 : 0, "weak power to " + side);
		helper.assertValueEqual(helper.getLevel().getDirectSignal(at, side.getOpposite()), on ? 15 : 0, "strong power to " + side);
	}

	private static View view(BlockEntity host) {
		return (View) ((MicroHostBlockEntity) host).core().renderData();
	}

	/** What the block entity becomes after a save and a load, out of the level. */
	private static BlockEntity reread(GameTestHelper helper, BlockEntity host) {
		ServerLevel level = helper.getLevel();
		CompoundTag saved = host.saveWithFullMetadata(level.registryAccess());
		return BlockEntity.loadStatic(host.getBlockPos(), host.getBlockState(), saved, level.registryAccess());
	}

	@GameTest
	public void aPartSavesItsInputAndItsFrequency(GameTestHelper helper) {
		BlockPos at = helper.absolutePos(PART);
		for (int type : new int[] {PartRule.TRANSMITTER, PartRule.RECEIVER, PartRule.JAMMER}) {
			put(helper, at, type, 2, 3);
			MicroHostBlockEntity host = helper.getBlockEntity(PART, MicroHostBlockEntity.class);
			CompoundTag saved = host.saveWithFullMetadata(helper.getLevel().registryAccess());
			CompoundTag core = saved.getCompoundOrEmpty("core");
			core.putInt("frequency", 3800);
			core.putBoolean("powered", true);
			BlockEntity read = BlockEntity.loadStatic(at, host.getBlockState(), saved, helper.getLevel().registryAccess());
			View expected = new View(type, 2, 3, true, false, 3800, 0, 0);
			helper.assertValueEqual(view(read), expected, "read from the saved keys");
			helper.assertValueEqual(view(reread(helper, read)), expected, "saved and read again");
			helper.setBlock(PART, Blocks.AIR);
		}
		helper.succeed();
	}

	/** The back joins redstone; the other sides a ribbon cable on a transmitter and a receiver, and nothing on a jammer. */
	@GameTest
	public void onlyTheBackOfAPartJoinsRedstone(GameTestHelper helper) {
		BlockPos at = helper.absolutePos(PART);
		for (int type : new int[] {PartRule.TRANSMITTER, PartRule.RECEIVER, PartRule.JAMMER}) {
			WirelessPartCore part = put(helper, at, type, 0, 1);
			helper.assertValueEqual(helper.getBlockState(PART).getValue(MicroHostBlock.LIGHT), 9, "light of type " + type);
			int back = FaceFrame.worldFace(0, 1, FaceFrame.BACK);
			for (Direction side : Direction.Plane.HORIZONTAL) {
				int expected = side.get3DDataValue() == back ? WireClass.REDSTONE : type == PartRule.JAMMER ? -1 : WireClass.RIBBON;
				helper.assertValueEqual(part.connectClass(side), expected, "class to " + side + " of type " + type);
			}
			helper.setBlock(PART, Blocks.AIR);
		}
		helper.succeed();
	}

	@GameTest
	public void aTransmitterLightsAReceiverOnEachOfTheSixFaces(GameTestHelper helper) {
		int frequency = 3801;
		for (int face = 0; face < 6; face++) {
			WirelessPartCore transmitter = put(helper, helper.absolutePos(TRANSMITTER), PartRule.TRANSMITTER, face, 0);
			WirelessPartCore receiver = put(helper, helper.absolutePos(RECEIVER), PartRule.RECEIVER, face, 0);
			for (BlockPos pos : List.of(TRANSMITTER, RECEIVER)) {
				tune(helper, pos, frequency);
				helper.assertTrue(helper.getBlockEntity(pos, MicroHostBlockEntity.class).add(face ^ 1, RedPowerMicroKit.part("cover_1", "stone")),
						"the cover over the part was refused, face " + face);
			}
			BlockPos lamp = RECEIVER.relative(back(receiver));
			helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
			gives(helper, RECEIVER, back(receiver), false);
			power(helper, TRANSMITTER, transmitter, true);
			check(helper, view(transmitter).on() && view(receiver).on(), "face " + face + ": " + view(transmitter) + ", " + view(receiver));
			gives(helper, RECEIVER, back(receiver), true);
			helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, true);
			power(helper, TRANSMITTER, transmitter, false);
			gives(helper, RECEIVER, back(receiver), false);
			for (BlockPos pos : List.of(TRANSMITTER, RECEIVER)) {
				helper.setBlock(pos, Blocks.AIR);
				helper.setBlock(pos.relative(Direction.from3DDataValue(face)), Blocks.AIR);
			}
			helper.setBlock(lamp, Blocks.AIR);
		}
		helper.succeed();
	}

	@GameTest
	public void aReceiverPowersTheBlockBehindItStrongly(GameTestHelper helper) {
		int frequency = 3802;
		WirelessPartCore transmitter = tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, frequency);
		WirelessPartCore receiver = tuned(helper, RECEIVER, PartRule.RECEIVER, frequency);
		BlockPos behind = RECEIVER.relative(back(receiver));
		BlockPos lamp = behind.above();
		helper.setBlock(behind, Blocks.STONE);
		helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
		power(helper, TRANSMITTER, transmitter, true);
		for (Direction side : Direction.values()) {
			gives(helper, RECEIVER, side, side == back(receiver));
		}
		helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, true);
		helper.succeed();
	}

	/** Only the back of a transmitter reads; a turn moves it. */
	@GameTest
	public void aTransmitterReadsItsBackAlone(GameTestHelper helper) {
		int frequency = 3803;
		WirelessPartCore transmitter = tuned(helper, PART, PartRule.TRANSMITTER, frequency);
		Direction back = back(transmitter);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			helper.setBlock(PART.relative(side), Blocks.REDSTONE_BLOCK);
			frequencyIs(helper, frequency, side == back);
			helper.setBlock(PART.relative(side), Blocks.AIR);
		}
		helper.setBlock(PART.relative(back), Blocks.REDSTONE_BLOCK);
		helper.getBlockEntity(PART, MicroHostBlockEntity.class).rotate(0, false, 1);
		frequencyIs(helper, frequency, false);
		power(helper, PART, transmitter, true);
		frequencyIs(helper, frequency, true);
		helper.succeed();
	}

	@GameTest
	public void aPartPlacedWithSignalTransmitsWhenTuned(GameTestHelper helper) {
		int frequency = 3804;
		helper.setBlock(PART.relative(back(new WirelessPartCore(PartRule.TRANSMITTER, 0, 0))), Blocks.REDSTONE_BLOCK);
		WirelessPartCore transmitter = put(helper, helper.absolutePos(PART), PartRule.TRANSMITTER, 0, 0);
		helper.assertValueEqual(view(transmitter), new View(PartRule.TRANSMITTER, 0, 0, true, false, 0, 0, 0), "placed beside a block of redstone");
		tune(helper, PART, frequency);
		frequencyIs(helper, frequency, true);
		helper.succeed();
	}

	/** By a break and by the loss of what holds it. */
	@GameTest
	public void aTransmitterThatIsGoneLeavesTheEther(GameTestHelper helper) {
		int frequency = 3805;
		WirelessPartCore receiver = tuned(helper, RECEIVER, PartRule.RECEIVER, frequency);
		for (BlockPos broken : List.of(TRANSMITTER, TRANSMITTER.below())) {
			power(helper, TRANSMITTER, tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, frequency), true);
			check(helper, view(receiver).on(), "the receiver is dark");
			helper.destroyBlock(broken);
			helper.assertTrue(helper.getBlockState(TRANSMITTER).isAir(), "the transmitter stayed");
			frequencyIs(helper, frequency, false);
			check(helper, !view(receiver).on(), "the receiver is lit by a transmitter that is gone");
		}
		helper.succeed();
	}

	@GameTest
	public void aMovedTransmitterLeavesTheEtherAndEntersAgain(GameTestHelper helper) {
		int frequency = 3806;
		power(helper, TRANSMITTER, tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, frequency), true);
		MicroHostSwap.Lifted lifted = helper.getBlockEntity(TRANSMITTER, MicroHostBlockEntity.class).lift();
		frequencyIs(helper, frequency, false);
		check(helper, WirelessTestKit.state(helper).ether().emitters(frequency).isEmpty(), "a lifted transmitter is still in the ether");
		check(helper, MicroHostSwap.land(helper.getLevel(), helper.absolutePos(TRANSMITTER), lifted), "the transmitter did not land");
		frequencyIs(helper, frequency, true);
		helper.succeed();
	}

	@GameTest
	public void tuningAPoweredTransmitterKeepsItOn(GameTestHelper helper) {
		int before = 3807;
		int after = 3808;
		WirelessPartCore transmitter = tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, before);
		WirelessPartCore receiver = tuned(helper, RECEIVER, PartRule.RECEIVER, before);
		power(helper, TRANSMITTER, transmitter, true);
		tune(helper, TRANSMITTER, after);
		frequencyIs(helper, before, false);
		frequencyIs(helper, after, true);
		check(helper, view(transmitter).on() && !view(receiver).on(), view(transmitter) + ", " + view(receiver));
		tune(helper, RECEIVER, after);
		check(helper, view(receiver).on(), "a receiver tuned to a frequency that is on is dark");
		helper.succeed();
	}

	/** A jammed receiver is jammed, on a term or not, and lit or not. */
	private static void jammedIs(GameTestHelper helper, WirelessPartCore receiver, boolean onTerm, boolean lit, String when) {
		View view = view(receiver);
		check(helper, view.jammed() && view.on() == lit && JamServer.isJammed(helper.getLevel(), helper.absolutePos(RECEIVER)) == onTerm, when + ": " + view);
		gives(helper, RECEIVER, back(receiver), lit);
	}

	/** As in 1.2.5, the state of the new frequency lights a jammed receiver; the jam, its blink and the pearl stay as they were. */
	@GameTest
	public void tuningAJammedPartKeepsItJammed(GameTestHelper helper) {
		int active = 3809;
		int inactive = 3810;
		ServerLevel level = helper.getLevel();
		BlockPos receiverAt = helper.absolutePos(RECEIVER);
		WirelessPartCore transmitter = tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, active);
		WirelessPartCore receiver = tuned(helper, RECEIVER, PartRule.RECEIVER, inactive);
		power(helper, TRANSMITTER, transmitter, true);
		JamServer.jamNode(level, receiverAt, LONG_TERM);
		jammedIs(helper, receiver, true, false, "jammed");
		View before = view(receiver);
		tune(helper, RECEIVER, active);
		jammedIs(helper, receiver, true, true, "tuned to a frequency that is on");
		helper.assertValueEqual(view(receiver), new View(PartRule.RECEIVER, 0, 0, true, true, active, before.blink(), before.spinOffset()), "tuned");
		tune(helper, RECEIVER, inactive);
		jammedIs(helper, receiver, true, false, "tuned to a frequency that is off");
		tune(helper, RECEIVER, active);
		tune(helper, RECEIVER, 0);
		jammedIs(helper, receiver, false, false, "tuned to nothing");
		tune(helper, RECEIVER, active);
		jammedIs(helper, receiver, true, true, "tuned again after nothing");
		power(helper, TRANSMITTER, transmitter, false);
		jammedIs(helper, receiver, true, true, "the frequency went off");
		JamServer.freeNode(level, receiverAt);
		check(helper, !view(receiver).jammed() && !view(receiver).on(), "freed with the frequency off: " + view(receiver));

		power(helper, TRANSMITTER, transmitter, true);
		JamServer.jamNode(level, receiverAt, LONG_TERM);
		tune(helper, RECEIVER, active);
		JamServer.jamNode(level, receiverAt, LONG_TERM);
		jammedIs(helper, receiver, true, false, "another bolt came");
		tune(helper, RECEIVER, active);
		JamServer.freeNode(level, receiverAt);
		check(helper, !view(receiver).jammed() && view(receiver).on(), "freed with the frequency on: " + view(receiver));

		JamServer.jamNode(level, helper.absolutePos(TRANSMITTER), LONG_TERM);
		tune(helper, TRANSMITTER, inactive);
		frequencyIs(helper, active, false);
		frequencyIs(helper, inactive, false);
		check(helper, JamServer.isJammed(level, helper.absolutePos(TRANSMITTER)) && view(transmitter).jammed(), "tuning freed the transmitter");
		JamServer.freeNode(level, helper.absolutePos(TRANSMITTER));
		frequencyIs(helper, inactive, true);
		helper.succeed();
	}

	/** The load forgets the jam and reads the light, and then the frequency counts. */
	@GameTest
	public void aReceiverLitWhileJammedFollowsItsFrequencyAfterALoad(GameTestHelper helper) {
		int frequency = 3818;
		WirelessPartCore transmitter = tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, frequency);
		WirelessPartCore receiver = tuned(helper, RECEIVER, PartRule.RECEIVER, 3819);
		power(helper, TRANSMITTER, transmitter, true);
		JamServer.jamNode(helper.getLevel(), helper.absolutePos(RECEIVER), LONG_TERM);
		tune(helper, RECEIVER, frequency);
		power(helper, TRANSMITTER, transmitter, false);
		View loaded = view(unload(helper, RECEIVER));
		check(helper, loaded.on() && !loaded.jammed(), "read again: " + loaded);
		helper.startSequence()
				.thenIdle(3)
				.thenExecute(() -> gives(helper, RECEIVER, back(receiver), false))
				.thenSucceed();
	}

	@GameTest
	public void aReceiverTunedToZeroGoesDark(GameTestHelper helper) {
		int frequency = 3811;
		power(helper, TRANSMITTER, tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, frequency), true);
		WirelessPartCore receiver = tuned(helper, RECEIVER, PartRule.RECEIVER, frequency);
		gives(helper, RECEIVER, back(receiver), true);
		tune(helper, RECEIVER, 0);
		gives(helper, RECEIVER, back(receiver), false);
		check(helper, WirelessTestKit.state(helper).ether().receivers(frequency).isEmpty(), "still registered on the old frequency");
		helper.succeed();
	}

	/** Off is taken, on is not; the signal it has when the jam ends counts. */
	@GameTest
	public void aJammedTransmitterRefusesToTurnOn(GameTestHelper helper) {
		int frequency = 3812;
		WirelessPartCore transmitter = tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, frequency);
		JamServer.jamNode(helper.getLevel(), helper.absolutePos(TRANSMITTER), LONG_TERM);
		for (int flick = 0; flick < 2; flick++) {
			power(helper, TRANSMITTER, transmitter, true);
			frequencyIs(helper, frequency, false);
			check(helper, !view(transmitter).on() && view(transmitter).jammed(), "with signal while jammed: " + view(transmitter));
			power(helper, TRANSMITTER, transmitter, false);
		}
		power(helper, TRANSMITTER, transmitter, true);
		JamServer.freeNode(helper.getLevel(), helper.absolutePos(TRANSMITTER));
		frequencyIs(helper, frequency, true);
		check(helper, view(transmitter).on() && !view(transmitter).jammed(), "freed: " + view(transmitter));
		helper.succeed();
	}

	/** The pearl of a jammed receiver stands, and goes on from where it stood; that of a transmitter turns while it is on. */
	@GameTest
	public void thePearlTurnsAndStands(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		WirelessPartCore transmitter = tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, 3813);
		WirelessPartCore receiver = tuned(helper, RECEIVER, PartRule.RECEIVER, 3814);
		helper.assertValueEqual(view(transmitter).spinOffset(), -1, "a transmitter with no signal");
		helper.assertValueEqual(view(receiver).spinOffset(), 0, "a new receiver");
		power(helper, TRANSMITTER, transmitter, true);
		int turning = PartRule.spinOffset(-1, level.getGameTime(), true);
		helper.assertValueEqual(view(transmitter).spinOffset(), turning, "a transmitter with signal");
		JamServer.jamNode(level, helper.absolutePos(TRANSMITTER), LONG_TERM);
		helper.assertValueEqual(view(transmitter).spinOffset(), turning, "a jammed transmitter");
		JamServer.jamNode(level, helper.absolutePos(RECEIVER), LONG_TERM);
		int standing = PartRule.receiverSpinOffset(0, level.getGameTime(), false);
		helper.assertValueEqual(view(receiver).spinOffset(), standing, "a jammed receiver");
		JamServer.freeNode(level, helper.absolutePos(RECEIVER));
		helper.assertValueEqual(view(receiver).spinOffset(), PartRule.receiverSpinOffset(standing, level.getGameTime(), true), "a freed receiver");
		helper.succeed();
	}

	/** Clicks the top of a part's plate, or of the cover over it, with what is in the hand. */
	private static InteractionResult click(GameTestHelper helper, ServerPlayer player, boolean cover) {
		BlockPos at = helper.absolutePos(PART);
		Vec3 point = Vec3.atLowerCornerOf(at).add(0.5, cover ? 1.0 : 2 / 16.0, 0.5);
		return player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(point, Direction.UP, at, false));
	}

	/** The screens the player was sent since the last question. */
	private static List<FrequencyPayloads.OpenAt> screens(EmbeddedChannel sent) {
		List<FrequencyPayloads.OpenAt> screens = sent.outboundMessages().stream().filter(ClientboundCustomPayloadPacket.class::isInstance)
				.map(packet -> ((ClientboundCustomPayloadPacket) packet).payload())
				.filter(FrequencyPayloads.OpenAt.class::isInstance).map(FrequencyPayloads.OpenAt.class::cast).toList();
		sent.outboundMessages().clear();
		return screens;
	}

	@GameTest
	public void sneakingOpensNoScreen(GameTestHelper helper) {
		int frequency = 3815;
		BlockPos at = helper.absolutePos(PART);
		EmbeddedChannel sent = new EmbeddedChannel();
		ServerPlayer player = watcher(helper, Vec3.atCenterOf(PART.above(2)), sent);
		player.setGameMode(GameType.SURVIVAL);
		player.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(
				new RegistrationPayload(RegistrationPayload.REGISTER, List.of(FrequencyPayloads.OpenAt.TYPE.id()))));
		for (int type : new int[] {PartRule.TRANSMITTER, PartRule.RECEIVER}) {
			tuned(helper, PART, type, frequency);
			screens(sent);
			player.setShiftKeyDown(true);
			click(helper, player, false);
			helper.assertValueEqual(screens(sent), List.of(), "screens of a sneaking click");
			player.setShiftKeyDown(false);
			check(helper, click(helper, player, false).consumesAction(), "the click was not taken");
			helper.assertValueEqual(screens(sent), List.of(new FrequencyPayloads.OpenAt(at, frequency)), "screens of a click");
			helper.getBlockEntity(PART, MicroHostBlockEntity.class).add(1, RedPowerMicroKit.part("cover_1", "stone"));
			screens(sent);
			click(helper, player, true);
			helper.assertValueEqual(screens(sent), List.of(), "screens of a click on the cover");
			helper.setBlock(PART, Blocks.AIR);
		}
		put(helper, at, PartRule.JAMMER, 0, 0);
		screens(sent);
		click(helper, player, false);
		helper.assertValueEqual(screens(sent), List.of(), "screens of a jammer");
		helper.succeed();
	}

	@GameTest
	public void aRemoteGivesItsFrequencyToAPart(GameTestHelper helper) {
		int frequency = 3816;
		WirelessPartCore receiver = put(helper, helper.absolutePos(PART), PartRule.RECEIVER, 0, 0);
		ServerPlayer player = WirelessTestKit.player(helper, GameType.SURVIVAL, Vec3.atCenterOf(PART.above(2)));
		ItemStack remote = new ItemStack(WirelessDevices.REMOTE);
		WirelessFrequency.set(remote, frequency);
		player.setItemInHand(InteractionHand.MAIN_HAND, remote);
		BlockPos at = helper.absolutePos(PART);
		InteractionResult result = UseBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
		check(helper, result.consumesAction(), "the click with the remote was not taken");
		helper.assertValueEqual(view(receiver).frequency(), frequency, "frequency after the click");
		helper.succeed();
	}

	/** Broken by the player, or with the block it lies on, a part gives back the item that placed it. */
	@GameTest
	public void anItemPlacesItsPartAndThePartDropsIt(GameTestHelper helper) {
		ServerPlayer player = WirelessTestKit.player(helper, GameType.SURVIVAL, Vec3.atCenterOf(PART.above(2)));
		BlockPos at = helper.absolutePos(PART);
		BlockPos floor = PART.below();
		for (Item item : List.of(WirelessPartItems.WIRELESS_TRANSMITTER, WirelessPartItems.WIRELESS_RECEIVER, WirelessPartItems.WIRELESS_JAMMER)) {
			int type = ((WirelessPartItem) item).type();
			for (boolean byPlayer : new boolean[] {true, false}) {
				helper.setBlock(floor, Blocks.STONE);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
				BlockHitResult hit = new BlockHitResult(Vec3.atBottomCenterOf(at), Direction.UP, at.below(), false);
				player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
				helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "items left in the hand of " + item);
				helper.assertBlockPresent(block(type), PART);
				View placed = view(helper.getBlockEntity(PART, MicroHostBlockEntity.class));
				helper.assertValueEqual(List.of(placed.type(), placed.face()), List.of(type, 0), "type and face of the part of " + item);
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				if (byPlayer) {
					RedPowerMicroKit.aim(helper, player, Vec3.atCenterOf(PART.above(3)), Vec3.atBottomCenterOf(PART));
					player.gameMode.destroyBlock(at);
				} else {
					helper.setBlock(floor, Blocks.AIR);
				}
				helper.assertBlockPresent(Blocks.AIR, PART);
				List<ItemEntity> fallen = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2));
				check(helper, fallen.size() == 1 && fallen.getFirst().getItem().is(item) && fallen.getFirst().getItem().getCount() == 1,
						"dropped " + fallen.stream().map(ItemEntity::getItem).toList() + " instead of one " + item);
				fallen.forEach(ItemEntity::discard);
			}
		}
		helper.succeed();
	}

	/** A client gets the jam and the angle of the pearl, which the disk does not. */
	@GameTest
	public void aClientIsToldOfTheJam(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		WirelessPartCore receiver = tuned(helper, PART, PartRule.RECEIVER, 3817);
		JamServer.jamNode(level, helper.absolutePos(PART), LONG_TERM);
		BlockEntity host = helper.getBlockEntity(PART, BlockEntity.class);
		MicroHostBlockEntity client = (MicroHostBlockEntity) WirelessParts.RECEIVER.newBlockEntity(host.getBlockPos(), host.getBlockState());
		client.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), host.getUpdateTag(level.registryAccess())));
		helper.assertValueEqual(view(client), view(receiver), "what a client draws");
		check(helper, view(client).jammed() && view(client).spinOffset() < 0, "sent: " + view(client));
		helper.assertValueEqual(view(reread(helper, host)), new View(PartRule.RECEIVER, 0, 0, false, false, 3817, 0, 0), "read from the disk");
		helper.succeed();
	}

	/** A jammer on the floor of a place, gone when the test is over: it would jam what the next one puts there. */
	private static WirelessPartCore jammer(GameTestHelper helper, BlockPos pos) {
		WirelessPartCore jammer = put(helper, helper.absolutePos(pos), PartRule.JAMMER, 0, 0);
		WirelessTestKit.afterTest(helper, () -> helper.setBlock(pos, Blocks.AIR));
		return jammer;
	}

	/** A receiver that hangs over {@link #JAMMER}, on a frequency that a transmitter far below keeps on. */
	private static WirelessPartCore litOverTheJammer(GameTestHelper helper, int frequency) {
		power(helper, TRANSMITTER, tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, frequency), true);
		WirelessPartCore receiver = put(helper, helper.absolutePos(NEAR), PartRule.RECEIVER, 1, 0);
		tune(helper, NEAR, frequency);
		check(helper, view(receiver).on(), "the receiver of the scene is dark");
		return receiver;
	}

	@GameTest(maxTicks = DRAWN_EVERY * 4)
	public void aJammerSilencesAReceiverNearIt(GameTestHelper helper) {
		WirelessPartCore receiver = litOverTheJammer(helper, 3820);
		Direction back = back(receiver);
		gives(helper, NEAR, back, true);
		jammer(helper, JAMMER);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, view(receiver).jammed(), "the receiver is not jammed"))
				.thenExecute(() -> {
					check(helper, JamServer.isJammed(helper.getLevel(), helper.absolutePos(NEAR)), "it shows a jam it does not have");
					frequencyIs(helper, 3820, true);
					gives(helper, NEAR, back, false);
				}).thenSucceed();
	}

	/**
	 * Fails when a jammer works near {@link #NEAR}, by the jam of the part there: with one tick left, it is renewed only by a
	 * jammer. Called at every tick, it speaks of the end of the tick before.
	 */
	private static void noJammerWorks(GameTestHelper helper, String when) {
		check(helper, !JamServer.isJammed(helper.getLevel(), helper.absolutePos(NEAR)), "the jammer worked " + when);
		JamServer.jamNode(helper.getLevel(), helper.absolutePos(NEAR), 1);
	}

	@GameTest(maxTicks = LANDED * 4)
	public void aJammerWithSignalJamsNothing(GameTestHelper helper) {
		WirelessPartCore receiver = litOverTheJammer(helper, 3821);
		helper.setBlock(JAMMER.relative(back(new WirelessPartCore(PartRule.JAMMER, 0, 0))), Blocks.REDSTONE_BLOCK);
		WirelessPartCore jammer = jammer(helper, JAMMER);
		helper.startSequence()
				.thenExecuteFor(TERM, () -> noJammerWorks(helper, "when placed beside a block of redstone"))
				.thenExecute(() -> {
					check(helper, view(jammer).on(), "the jammer does not know of its signal");
					power(helper, JAMMER, jammer, false);
					JamServer.jamNode(helper.getLevel(), helper.absolutePos(NEAR), TERM);
				})
				.thenIdle(TERM + LANDED)
				.thenExecute(() -> {
					check(helper, view(receiver).jammed() && !view(jammer).on(), "with no signal the jammer stands still");
					power(helper, JAMMER, jammer, true);
					JamServer.freeNode(helper.getLevel(), helper.absolutePos(NEAR));
				})
				.thenExecuteFor(TERM, () -> noJammerWorks(helper, "after it got a signal"))
				.thenSucceed();
	}

	@GameTest(maxTicks = LANDED * 4)
	public void breakingTheJammerLetsTheLineComeBack(GameTestHelper helper) {
		WirelessPartCore receiver = litOverTheJammer(helper, 3822);
		jammer(helper, JAMMER);
		JamServer.jamNode(helper.getLevel(), helper.absolutePos(NEAR), TERM);
		helper.startSequence()
				.thenIdle(TERM + LANDED)
				.thenExecute(() -> {
					check(helper, view(receiver).jammed(), "the jammer did not renew the jam");
					JamServer.jamNode(helper.getLevel(), helper.absolutePos(NEAR), TERM);
					helper.destroyBlock(JAMMER);
				})
				.thenExecuteAfter(TERM / 2, () -> check(helper, view(receiver).jammed() && !view(receiver).on(), "the jam ended before its term"))
				.thenExecuteAfter(TERM / 2 + 2, () -> check(helper, !view(receiver).jammed() && view(receiver).on(), "after the term: " + view(receiver)))
				.thenSucceed();
	}

	@GameTest(maxTicks = LANDED * 4)
	public void aSwitchedOffJammerStaysOffThroughReload(GameTestHelper helper) {
		WirelessPartCore receiver = litOverTheJammer(helper, 3823);
		WirelessPartCore jammer = jammer(helper, JAMMER);
		BlockPos lever = JAMMER.relative(back(jammer));
		helper.setBlock(lever.below(), Blocks.STONE);
		helper.setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
		helper.pullLever(lever);
		check(helper, view(jammer).on(), "the lever gives no signal");
		View loaded = view(unload(helper, JAMMER));
		helper.assertValueEqual(loaded, view(jammer), "read again");
		helper.startSequence()
				.thenExecuteFor(TERM * 2, () -> noJammerWorks(helper, "after the load"))
				.thenExecute(() -> {
					helper.pullLever(lever);
					JamServer.jamNode(helper.getLevel(), helper.absolutePos(NEAR), TERM);
				})
				.thenIdle(TERM + LANDED)
				.thenExecute(() -> check(helper, view(receiver).jammed(), "the lever is off and the jammer stands still"))
				.thenSucceed();
	}

	/** Puts a block of redstone behind a jammer, or takes it away, and tells nobody, as when it changed while the jammer was away. */
	private static void powerUnheard(ServerLevel level, BlockPos at, boolean on) {
		level.setBlock(at.relative(floorBack()), (on ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	/** A jammer reads nothing when it loads, as in 1.2.5: it goes on as it was saved until something beside it changes. */
	@GameTest
	public void aJammerKeepsItsSavedStateUntilANotice(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(JAMMER);
		jammer(helper, JAMMER);
		powerUnheard(level, at, true);
		unload(helper, JAMMER);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					check(helper, !view(level.getBlockEntity(at)).on(), "a working jammer read its signal after the load");
					level.updateNeighborsAt(at.relative(floorBack()), Blocks.REDSTONE_BLOCK);
					check(helper, view(level.getBlockEntity(at)).on(), "the jammer did not hear the notice");
					powerUnheard(level, at, false);
					unload(helper, JAMMER);
				})
				.thenIdle(5)
				.thenExecute(() -> {
					check(helper, view(level.getBlockEntity(at)).on(), "a jammer that stood still read its signal after the load");
					level.updateNeighborsAt(at.relative(floorBack()), Blocks.REDSTONE_BLOCK);
					check(helper, !view(level.getBlockEntity(at)).on(), "the jammer did not hear the second notice");
				}).thenSucceed();
	}

	/** Nor when it is at the border of its chunk, and the chunk of its signal comes later. */
	@GameTest(maxTicks = CHUNK_TICKS * 2 + 200)
	public void aJammerAtAChunkBorderKeepsItsSavedState(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = chunkEdge(far(helper, 12), floorBack());
		BlockPos signal = at.relative(floorBack());
		put(helper, at, PartRule.JAMMER, 0, 0);
		BlockEntity placed = level.getBlockEntity(at);
		powerUnheard(level, at, true);
		helper.startSequence()
				.thenWaitUntil(() -> {
					isUnloaded(helper, placed);
					check(helper, chunkNow(level, signal) == null, "the chunk of the signal is still loaded");
				})
				.thenExecuteFor(5, () -> level.getChunk(at))
				.thenExecuteFor(5, () -> {
					level.getChunk(at);
					level.getChunk(signal);
				})
				.thenExecute(() -> {
					level.getChunk(at);
					level.getChunk(signal);
					check(helper, level.getBlockEntity(at) != placed, "the jammer was not read again");
					check(helper, !view(level.getBlockEntity(at)).on(), "the jammer read its signal when the chunk beside came");
					level.updateNeighborsAt(signal, Blocks.REDSTONE_BLOCK);
					check(helper, view(level.getBlockEntity(at)).on(), "the jammer did not hear the notice");
					level.destroyBlock(at, false);
				}).thenSucceed();
	}

	/** Whether a part waits for a bolt, or is jammed. The server keeps it to itself, so it is taken by reflection. */
	private static boolean hasClock(GameTestHelper helper, BlockPos pos) {
		try {
			Field nodes = JamServer.class.getDeclaredField("NODES");
			nodes.setAccessible(true);
			return ((Map<?, ?>) nodes.get(null)).containsKey(WirelessTestKit.node(helper.getLevel(), helper.absolutePos(pos)));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** A jammer that is told of a change that is none, or that turns, leaves the waits around as they are; one that loads starts them. */
	@GameTest(maxTicks = DRAWN_EVERY)
	public void onlyAJammerThatStartsOrLoadsStartsAWait(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		litOverTheJammer(helper, 3825);
		jammer(helper, JAMMER);
		helper.startSequence()
				.thenIdle(3)
				.thenWaitUntil(() -> check(helper, level.getGameTime() % DRAWN_EVERY > 0 && level.getGameTime() % DRAWN_EVERY < DRAWN_EVERY - LANDED * 2, "a draw is near"))
				.thenExecute(() -> {
					check(helper, hasClock(helper, NEAR), "the jammer that was placed started no wait");
					JamServer.freeNode(level, helper.absolutePos(NEAR));
				})
				.thenExecuteAfter(LANDED, () -> {
					JamServer.freeNode(level, helper.absolutePos(NEAR));
					helper.setBlock(JAMMER.above(), Blocks.STONE);
					helper.setBlock(JAMMER.above(), Blocks.AIR);
				})
				.thenExecuteAfter(2, () -> {
					check(helper, !hasClock(helper, NEAR), "a notice that changed nothing started a wait");
					helper.getBlockEntity(JAMMER, MicroHostBlockEntity.class).rotate(0, false, 1);
				})
				.thenExecuteAfter(2, () -> {
					check(helper, !hasClock(helper, NEAR), "the turn started a wait");
					helper.getBlockEntity(JAMMER, MicroHostBlockEntity.class).rotate(0, false, 1);
				})
				.thenExecuteAfter(2, () -> {
					check(helper, !hasClock(helper, NEAR), "a turn to where it was started a wait");
					unload(helper, JAMMER);
				})
				.thenExecuteAfter(2, () -> check(helper, hasClock(helper, NEAR), "the jammer that loaded started no wait"))
				.thenSucceed();
	}

	/** From the point of the nearer jammer, which turned, to that of the receiver; the other comes first in the order of the ether. */
	@GameTest(maxTicks = WATCHED_TICKS)
	public void aBoltFliesFromTheNearestJammerToTheFocusOfThePart(GameTestHelper helper) {
		litOverTheJammer(helper, 3826);
		EmbeddedChannel sent = new EmbeddedChannel();
		ServerPlayer watcher = watcher(helper, Vec3.atCenterOf(JAMMER.offset(-2, 1, 0)), sent);
		Vec3 end = Vec3.atCenterOf(helper.absolutePos(NEAR)).add(0.0755, -0.255, 0.0);
		helper.assertValueEqual(((WirelessNode.Tuned) helper.getBlockEntity(NEAR, BlockEntity.class)).focus(helper.absolutePos(NEAR)), end, "focus of the receiver");
		helper.startSequence().thenWaitUntil(() -> sees(helper, watcher, sent, JAMMER)).thenExecute(() -> {
			jammer(helper, JAMMER.offset(2, -1, 0));
			jammer(helper, JAMMER);
			helper.getBlockEntity(JAMMER, MicroHostBlockEntity.class).rotate(0, false, 1);
			JamServer.jamNode(helper.getLevel(), helper.absolutePos(NEAR), TERM);
		}).thenIdle(TERM + 2).thenExecute(() -> {
			List<BoltPayload> bolts = boltsTo(sent, end);
			helper.assertValueEqual(bolts.size(), 1, "bolts that end at the focus of the receiver");
			helper.assertValueEqual(bolts.getFirst().from(), Vec3.atCenterOf(helper.absolutePos(JAMMER)).add(0.0, 0.24, 0.3125), "where the bolt left from");
		}).thenSucceed();
	}

	/** Both when the jam starts and when it ends. */
	@GameTest(maxTicks = BLINK * 2 + 40)
	public void theBlinkLastsAtMostTwentyFourTicks(GameTestHelper helper) {
		WirelessPartCore receiver = tuned(helper, PART, PartRule.RECEIVER, 3827);
		int[] bits = new int[1];
		int[] ticks = new int[1];
		Runnable follow = () -> {
			helper.assertValueEqual(view(receiver).blink(), bits[0] >> ticks[0] / 3, "blink " + ticks[0] + " ticks after it started as " + bits[0]);
			ticks[0]++;
		};
		JamServer.jamNode(helper.getLevel(), helper.absolutePos(PART), LONG_TERM);
		bits[0] = view(receiver).blink();
		helper.startSequence()
				.thenExecuteFor(BLINK, follow)
				.thenExecute(() -> {
					helper.assertValueEqual(view(receiver).blink(), 0, "blink after " + BLINK + " ticks");
					JamServer.freeNode(helper.getLevel(), helper.absolutePos(PART));
					bits[0] = view(receiver).blink();
					ticks[0] = 0;
				})
				.thenExecuteFor(BLINK, follow)
				.thenExecute(() -> helper.assertValueEqual(view(receiver).blink(), 0, "blink after the jam ended"))
				.thenSucceed();
	}

	/** A part on a frequency at a far position of the level. */
	private static MicroHostBlockEntity farPart(GameTestHelper helper, BlockPos at, int type, int frequency) {
		put(helper, at, type, 0, 0);
		MicroHostBlockEntity host = (MicroHostBlockEntity) helper.getLevel().getBlockEntity(at);
		((FrequencyPayloads.Tunable) host).tune(frequency);
		return host;
	}

	/** Where the back of a part with no turn on the floor points. */
	private static Direction floorBack() {
		return back(new WirelessPartCore(PartRule.TRANSMITTER, 0, 0));
	}

	/** The last block of the chunk of a place in a direction. */
	private static BlockPos chunkEdge(BlockPos place, Direction towards) {
		BlockPos edge = place;
		while (ChunkPos.containing(edge.relative(towards)).equals(ChunkPos.containing(place))) {
			edge = edge.relative(towards);
		}
		return edge;
	}

	/** The chunk is there, and so is the part as it was read again, lit or not, with the lamp behind it. Never loads the chunk. */
	private static void farReceiverIs(GameTestHelper helper, BlockPos far, MicroHostBlockEntity unloaded, boolean lit) {
		LevelChunk chunk = chunkNow(helper.getLevel(), far);
		check(helper, chunk != null, "the far chunk did not wake");
		BlockEntity host = chunk.getBlockEntity(far);
		check(helper, host != null && host != unloaded, "the far receiver was not read again");
		check(helper, view(host).on() == lit, "the far receiver: " + view(host));
		helper.assertValueEqual(chunk.getBlockState(far.relative(floorBack())).getValue(RedstoneLampBlock.LIT), lit, "the lamp behind the far receiver");
	}

	@GameTest(maxTicks = CHUNK_TICKS * 2 + 200)
	public void aTransmitterInAnUnloadedChunkKeepsTheReceiverLit(GameTestHelper helper) {
		int frequency = 3830;
		ServerLevel level = helper.getLevel();
		BlockPos far = far(helper, 7);
		WirelessPartCore receiver = tuned(helper, RECEIVER, PartRule.RECEIVER, frequency);
		MicroHostBlockEntity placed = farPart(helper, far, PartRule.TRANSMITTER, frequency);
		level.setBlockAndUpdate(far.relative(floorBack()), Blocks.REDSTONE_BLOCK.defaultBlockState());
		check(helper, view(receiver).on(), "the scene is dark");
		helper.startSequence()
				.thenWaitUntil(() -> isUnloaded(helper, placed))
				.thenExecuteFor(100, () -> {
					check(helper, placed.isRemoved() && chunkNow(level, far) == null, "the chunk of the transmitter is back");
					frequencyIs(helper, frequency, true);
					gives(helper, RECEIVER, back(receiver), true);
				})
				.thenExecute(() -> level.getChunk(far))
				.thenExecuteFor(5, () -> {
					level.getChunk(far);
					check(helper, view(receiver).on(), "the receiver went dark with the load of the transmitter");
				})
				.thenExecute(() -> {
					check(helper, level.getBlockEntity(far) != placed, "the transmitter was not read again");
					level.destroyBlock(far, false);
					frequencyIs(helper, frequency, false);
					gives(helper, RECEIVER, back(receiver), false);
				}).thenSucceed();
	}

	@GameTest(maxTicks = CHUNK_TICKS * 2 + 20)
	public void aFarReceiverIsWoken(GameTestHelper helper) {
		int frequency = 3831;
		BlockPos far = far(helper, 8);
		WirelessPartCore transmitter = tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, frequency);
		MicroHostBlockEntity placed = farPart(helper, far, PartRule.RECEIVER, frequency);
		helper.getLevel().setBlockAndUpdate(far.relative(floorBack()), Blocks.REDSTONE_LAMP.defaultBlockState());
		helper.startSequence()
				.thenWaitUntil(() -> isUnloaded(helper, placed))
				.thenExecute(() -> power(helper, TRANSMITTER, transmitter, true))
				.thenWaitUntil(() -> farReceiverIs(helper, far, placed, true))
				.thenSucceed();
	}

	@GameTest(maxTicks = CHUNK_TICKS * 2 + 20)
	public void aFarReceiverIsWokenToGoDark(GameTestHelper helper) {
		int frequency = 3832;
		ServerLevel level = helper.getLevel();
		BlockPos far = far(helper, 9);
		BlockPos lamp = far.relative(floorBack());
		WirelessPartCore transmitter = tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, frequency);
		power(helper, TRANSMITTER, transmitter, true);
		level.setBlockAndUpdate(lamp, Blocks.REDSTONE_LAMP.defaultBlockState());
		MicroHostBlockEntity placed = farPart(helper, far, PartRule.RECEIVER, frequency);
		helper.startSequence()
				// Its chunk does not tick yet: it is told when the chunk wakes.
				.thenWaitUntil(() -> {
					LevelChunk chunk = chunkNow(level, far);
					check(helper, chunk != null && chunk.getBlockState(lamp).getValue(RedstoneLampBlock.LIT) && view(placed).on(), "the scene is dark");
				})
				.thenWaitUntil(() -> isUnloaded(helper, placed))
				.thenExecute(() -> power(helper, TRANSMITTER, transmitter, false))
				.thenWaitUntil(() -> farReceiverIs(helper, far, placed, false))
				.thenSucceed();
	}

	@GameTest(maxTicks = CHUNK_TICKS * 3)
	public void aTransmitterAtAChunkBorderKeepsItsSignal(GameTestHelper helper) {
		borderKeepsItsSignal(helper, 3833, far(helper, 10), 0);
	}

	/** The lever is one block farther, on a stone that hands its power on. */
	@GameTest(maxTicks = CHUNK_TICKS * 3)
	public void aTransmitterBehindAStoneAtAChunkBorderKeepsItsSignal(GameTestHelper helper) {
		borderKeepsItsSignal(helper, 3834, far(helper, 11), 1);
	}

	/**
	 * The transmitter and its lever are in chunks side by side, and that of the transmitter loads first.
	 *
	 * @param stones how many blocks of stone, 0 or 1, are between the two
	 */
	private static void borderKeepsItsSignal(GameTestHelper helper, int frequency, BlockPos place, int stones) {
		ServerLevel level = helper.getLevel();
		Direction back = floorBack();
		BlockPos edge = chunkEdge(place, back);
		BlockPos lever = edge.relative(back);
		BlockPos at = edge.relative(back, -stones);
		MicroHostBlockEntity placed = farPart(helper, at, PartRule.TRANSMITTER, frequency);
		if (stones == 0) {
			level.setBlockAndUpdate(lever.below(), Blocks.STONE.defaultBlockState());
			level.setBlockAndUpdate(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.POWERED, true));
		} else {
			level.setBlockAndUpdate(edge, Blocks.STONE.defaultBlockState());
			level.setBlockAndUpdate(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL)
					.setValue(LeverBlock.FACING, back).setValue(LeverBlock.POWERED, true));
			level.updateNeighborsAt(edge, Blocks.LEVER);
		}
		frequencyIs(helper, frequency, true);
		helper.startSequence()
				.thenWaitUntil(() -> {
					isUnloaded(helper, placed);
					check(helper, chunkNow(level, lever) == null, "the chunk of the lever is still loaded");
				})
				.thenExecuteFor(10, () -> {
					level.getChunk(at);
					check(helper, chunkNow(level, lever) == null, "the chunk of the lever came with the other");
					frequencyIs(helper, frequency, true);
				})
				.thenExecute(() -> {
					check(helper, level.getBlockEntity(at) != placed && view(level.getBlockEntity(at)).on(), "the transmitter was not read again, or is off");
				})
				.thenExecuteFor(5, () -> {
					level.getChunk(at);
					level.getChunk(lever);
					frequencyIs(helper, frequency, true);
				})
				.thenExecute(() -> {
					level.getChunk(at);
					level.setBlockAndUpdate(lever, Blocks.AIR.defaultBlockState());
					level.updateNeighborsAt(lever.relative(back, -1), Blocks.LEVER);
					frequencyIs(helper, frequency, false);
				}).thenSucceed();
	}

	/** Saved off by the jam, which is not saved: it reads its lever, beyond a stone, in a chunk that comes later. */
	@GameTest(maxTicks = CHUNK_TICKS * 3)
	public void aTransmitterSavedJammedComesOnWithTheChunkOfItsLever(GameTestHelper helper) {
		int frequency = 3897;
		ServerLevel level = helper.getLevel();
		Direction back = floorBack();
		BlockPos stone = chunkEdge(far(helper, 17), back);
		BlockPos lever = stone.relative(back);
		BlockPos at = stone.relative(back, -1);
		MicroHostBlockEntity placed = farPart(helper, at, PartRule.TRANSMITTER, frequency);
		level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL)
				.setValue(LeverBlock.FACING, back).setValue(LeverBlock.POWERED, true));
		level.updateNeighborsAt(stone, Blocks.LEVER);
		frequencyIs(helper, frequency, true);
		JamServer.jamNode(level, at, LONG_TERM);
		frequencyIs(helper, frequency, false);
		helper.startSequence()
				.thenWaitUntil(() -> {
					isUnloaded(helper, placed);
					check(helper, chunkNow(level, lever) == null, "the chunk of the lever is still loaded");
				})
				.thenExecuteFor(10, () -> {
					level.getChunk(at);
					check(helper, chunkNow(level, lever) == null, "the chunk of the lever came with the other");
					frequencyIs(helper, frequency, false);
				})
				.thenExecute(() -> {
					check(helper, level.getBlockEntity(at) != placed, "the transmitter was not read again");
					level.getChunk(lever);
				})
				.thenExecuteAfter(2, () -> {
					level.getChunk(at);
					frequencyIs(helper, frequency, true);
					check(helper, view(level.getBlockEntity(at)).on(), "the transmitter is off");
				}).thenSucceed();
	}

	/**
	 * The source is the last block of the loaded area, and there itself: what is missing beyond it holds nothing on. The
	 * game loads the chunk beyond while it tells of the change, on some sides only after it told the part: so all four.
	 */
	@GameTest
	public void aTransmitterGoesOffWithItsSourceAtTheEdgeOfTheLoadedArea(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int rotation = 0; rotation < 4; rotation++) {
			int frequency = 3840 + rotation;
			Direction back = back(new WirelessPartCore(PartRule.TRANSMITTER, 0, rotation));
			BlockPos source = chunkEdge(far(helper, 13 + rotation), back);
			BlockPos at = source.relative(back, -1);
			level.setBlock(source, Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			put(helper, at, PartRule.TRANSMITTER, 0, rotation);
			((FrequencyPayloads.Tunable) level.getBlockEntity(at)).tune(frequency);
			frequencyIs(helper, frequency, true);
			check(helper, !level.hasChunkAt(source.relative(back)), "the chunk beyond the source is loaded, " + back);
			level.setBlockAndUpdate(source, Blocks.AIR.defaultBlockState());
			check(helper, !WirelessTestKit.isOn(helper, frequency), "the transmitter is held on with its source gone, " + back);
		}
		helper.succeed();
	}

	/** The torch under the stone behind it is loaded; a chunk that the stone could have power from is not. */
	@GameTest(maxTicks = CHUNK_TICKS)
	public void aTransmitterGoesOffWithItsLoadedSourceBehindABlockAtTheEdge(GameTestHelper helper) {
		int frequency = 3898;
		ServerLevel level = helper.getLevel();
		int quietly = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
		BlockPos stone = chunkEdge(far(helper, 18), floorBack());
		BlockPos at = stone.relative(floorBack(), -1);
		level.setBlock(stone, Blocks.STONE.defaultBlockState(), quietly);
		level.setBlock(stone.below(), Blocks.REDSTONE_TORCH.defaultBlockState(), quietly);
		farPart(helper, at, PartRule.TRANSMITTER, frequency);
		frequencyIs(helper, frequency, true);
		ServerChunkCache chunks = level.getChunkSource();
		chunks.addTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(at), 0);
		helper.runBeforeTestEnd(() -> chunks.removeTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(at), 0));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, chunkNow(level, stone.relative(floorBack())) == null, "the chunk beyond the stone is loaded"))
				.thenExecute(() -> {
					frequencyIs(helper, frequency, true);
					level.setBlock(stone.below(), Blocks.AIR.defaultBlockState(), quietly);
					level.neighborChanged(at, Blocks.STONE, null);
					frequencyIs(helper, frequency, false);
				})
				.thenSucceed();
	}

	/** A load ends a jam: the transmitter sends the signal it has, and the receiver hears its frequency. */
	@GameTest
	public void aPartKeepsItsFrequencyThroughSaveAndLoadAndForgetsItsJam(GameTestHelper helper) {
		int frequency = 3835;
		ServerLevel level = helper.getLevel();
		power(helper, TRANSMITTER, tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, frequency), true);
		tuned(helper, RECEIVER, PartRule.RECEIVER, frequency);
		for (BlockPos pos : List.of(TRANSMITTER, RECEIVER)) {
			JamServer.jamNode(level, helper.absolutePos(pos), LONG_TERM);
		}
		frequencyIs(helper, frequency, false);
		View transmitter = view(unload(helper, TRANSMITTER));
		View receiver = view(unload(helper, RECEIVER));
		check(helper, transmitter.frequency() == frequency && !transmitter.jammed() && transmitter.blink() == 0, "read again: " + transmitter);
		check(helper, receiver.frequency() == frequency && !receiver.jammed() && receiver.blink() == 0, "read again: " + receiver);
		helper.startSequence().thenIdle(3).thenExecute(() -> {
			frequencyIs(helper, frequency, true);
			for (BlockPos pos : List.of(TRANSMITTER, RECEIVER)) {
				View now = view(helper.getBlockEntity(pos, BlockEntity.class));
				check(helper, now.on() && !now.jammed(), "after the load: " + now);
				check(helper, !JamServer.isJammed(level, helper.absolutePos(pos)), "the jam outlived the load");
			}
		}).thenSucceed();
	}

	/** The load comes in the tick of the unload. What a receiver lights is told again, even with nothing new on its frequency. */
	@GameTest
	public void aPartReplacedInOneTickStaysInTheEther(GameTestHelper helper) {
		int frequency = 3836;
		WirelessPartCore transmitter = tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, frequency);
		WirelessPartCore receiver = tuned(helper, RECEIVER, PartRule.RECEIVER, frequency);
		BlockPos lamp = RECEIVER.relative(back(receiver));
		helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
		power(helper, TRANSMITTER, transmitter, true);
		helper.getLevel().setBlock(helper.absolutePos(lamp), Blocks.REDSTONE_LAMP.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		unload(helper, TRANSMITTER);
		unload(helper, RECEIVER);
		frequencyIs(helper, frequency, true);
		helper.startSequence().thenIdle(3).thenExecute(() -> {
			frequencyIs(helper, frequency, true);
			check(helper, WirelessTestKit.state(helper).ether().emitters(frequency).size() == 1, "the load did not confirm the one entry");
			helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, true);
			power(helper, TRANSMITTER, transmitter, false);
			gives(helper, RECEIVER, back(receiver), false);
		}).thenSucceed();
	}

	/** A program reads the frequency of a part at the end of a ribbon cable, then puts the part on another. */
	@GameTest
	public void processorReadsAndSetsAFrequency(GameTestHelper helper) {
		int frequency = 3837;
		int other = 3838;
		WirelessPartCore part = tuned(helper, PART, PartRule.TRANSMITTER, frequency);
		power(helper, PART, part, true);
		frequencyIs(helper, frequency, true);
		Direction free = back(part).getOpposite();
		RedPowerWireKit.onStone(helper, PART.relative(free), WireKind.RIBBON, RedPowerWireKit.NO_COLOUR);
		BlockPos computer = PART.relative(free, 2);
		helper.setBlock(computer, RedPowerControl.REDPOWER_CPU);
		CpuCore core = helper.getBlockEntity(computer, CpuBlockEntity.class).core();
		// The window of the bus is page 3: both bytes to 16 and 17, then the other frequency, and stop.
		int[] program = {0xAD, 0, 3, 0x85, 16, 0xAD, 1, 3, 0x85, 17, 0xA9, other & 0xFF, 0x8D, 2, 3, 0xA9, other >> 8, 0x8D, 3, 3, 0xDB};
		for (int i = 0; i < program.length; i++) {
			core.memory[CpuCore.BOOT_PROGRAM + i] = (byte) program[i];
		}
		core.warmBoot();
		core.busEnabled = true;
		core.busBase = 0x300;
		core.deviceAddress = BUS_ADDRESS;
		helper.startSequence().thenIdle(3).thenExecute(() -> {
			helper.assertValueEqual(core.memory[16] & 0xFF | (core.memory[17] & 0xFF) << 8, frequency, "the frequency read");
			helper.assertValueEqual(view(part).frequency(), other, "the frequency set");
			frequencyIs(helper, frequency, false);
			frequencyIs(helper, other, true);
		}).thenSucceed();
	}

	/** No frequency is private here, so what is refused is one that does not exist; the part then keeps the one it has. */
	@GameTest
	public void frequencyTheOwnerMayNotUseIsRefused(GameTestHelper helper) {
		int frequency = 3839;
		for (int type : new int[] {PartRule.TRANSMITTER, PartRule.RECEIVER}) {
			WirelessPartCore part = tuned(helper, PART, type, frequency);
			BusDevice device = device(helper);
			ask(device, 5001);
			helper.assertValueEqual(view(part).frequency(), frequency, "after 5001 was asked for");
			ask(device, 0xFFFF);
			helper.assertValueEqual(view(part).frequency(), frequency, "after 65535 was asked for");
			device.write(3, 0);
			helper.assertValueEqual(view(part).frequency(), frequency, "a high byte alone, over what was refused");
			device.write(2, 0);
			helper.assertValueEqual(view(part).frequency(), frequency, "after a low byte alone");
			ask(device, 5000);
			helper.assertValueEqual(view(part).frequency(), 5000, "the highest frequency");
			ask(device, 0);
			helper.assertValueEqual(view(part).frequency(), 0, "no frequency");
			helper.setBlock(PART, Blocks.AIR);
		}
		helper.succeed();
	}

	@GameTest
	public void ribbonJoinsTheThreeFreeSidesOfAPart(GameTestHelper helper) {
		SignalWorld wires = WireWorld.of(helper.getLevel());
		for (int type : new int[] {PartRule.TRANSMITTER, PartRule.RECEIVER, PartRule.JAMMER}) {
			for (int rotation = 0; rotation < 4; rotation++) {
				WirelessPartCore part = put(helper, helper.absolutePos(PART), type, 0, rotation);
				for (Direction side : Direction.Plane.HORIZONTAL) {
					BlockPos beside = PART.relative(side);
					RedPowerWireKit.onStone(helper, beside, WireKind.RIBBON, RedPowerWireKit.NO_COLOUR);
					int joined = SignalEngine.joined(wires, WireWorld.cell(helper.absolutePos(beside)));
					boolean joins = type != PartRule.JAMMER && side != back(part);
					helper.assertValueEqual(joined, joins ? RedPowerWireKit.edge(Direction.DOWN, side.getOpposite()) : 0,
							"what a ribbon at " + side + " of type " + type + " joins, turned " + rotation);
					helper.setBlock(beside, Blocks.AIR);
				}
				helper.assertValueEqual(device(helper) != null, type != PartRule.JAMMER, "whether type " + type + " is on the bus");
				helper.setBlock(PART, Blocks.AIR);
			}
		}
		helper.succeed();
	}

	/** The sneaking screwdriver gives a part another address on the bus, without turning it; a load brings the first one back. */
	@GameTest
	public void screwdriverChangesTheBusAddressUntilALoad(GameTestHelper helper) {
		ServerPlayer player = RedPowerMicroKit.player(helper, GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RedPowerHandTools.SCREWDRIVER));
		Vec3 above = Vec3.atBottomCenterOf(helper.absolutePos(PART)).add(0, 1, 0);
		player.snapTo(above.x, above.y, above.z);
		for (int type : new int[] {PartRule.TRANSMITTER, PartRule.RECEIVER, PartRule.JAMMER}) {
			WirelessPartCore part = put(helper, helper.absolutePos(PART), type, 0, 0);
			player.setShiftKeyDown(true);
			click(helper, player, false);
			player.setShiftKeyDown(false);
			helper.assertValueEqual(player.containerMenu instanceof BusIdMenu, type != PartRule.JAMMER, "the screen of type " + type);
			helper.assertValueEqual(part.rotation(), 0, "the turn of type " + type);
			if (player.containerMenu instanceof BusIdMenu menu) {
				helper.assertValueEqual(menu.address(), BUS_ADDRESS, "the first address");
				helper.assertTrue(menu.stillValid(player), "the screen closes at once");
				device(helper).address(7);
				helper.assertValueEqual(menu.address(), 7, "the address set");
				unload(helper, PART);
				helper.assertValueEqual(device(helper).address(), BUS_ADDRESS, "the address after a load");
			}
			player.closeContainer();
			helper.setBlock(PART, Blocks.AIR);
		}
		helper.succeed();
	}

	/** The part of the scene as the computer finds it; null when it does not. */
	private static BusDevice device(GameTestHelper helper) {
		return BusDevice.LOOKUP.find(helper.getLevel(), helper.absolutePos(PART), null);
	}

	private static void ask(BusDevice device, int frequency) {
		device.write(2, frequency & 0xFF);
		device.write(3, frequency >> 8);
	}
}
