package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.WirelessTestKit.frequencyIs;
import static com.goodoldtimes.gametest.WirelessTestKit.watcher;

import java.util.List;

import com.goodoldtimes.redpower.MicroHostBlock;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.wirelessredstone.FrequencyPayloads;
import com.goodoldtimes.wirelessredstone.JamServer;
import com.goodoldtimes.wirelessredstone.WirelessDevices;
import com.goodoldtimes.wirelessredstone.WirelessFrequency;
import com.goodoldtimes.wirelessredstone.WirelessPartBlock;
import com.goodoldtimes.wirelessredstone.WirelessPartCore;
import com.goodoldtimes.wirelessredstone.WirelessPartCore.View;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The parts of Wireless Redstone that lie on a face of a block: transmitter, receiver and jammer. Frequencies 4200 to
 * 4299.
 */
public class WirelessPartGameTests {
	private static final BlockPos PART = new BlockPos(3, 3, 3);
	private static final BlockPos TRANSMITTER = new BlockPos(2, 3, 2);
	private static final BlockPos RECEIVER = new BlockPos(5, 3, 5);
	private static final int LONG_TERM = 1000;

	static {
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
			core.putInt("frequency", 4200);
			core.putBoolean("powered", true);
			BlockEntity read = BlockEntity.loadStatic(at, host.getBlockState(), saved, helper.getLevel().registryAccess());
			View expected = new View(type, 2, 3, true, false, 4200, 0, 0);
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
		int frequency = 4201;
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
		int frequency = 4202;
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
		int frequency = 4203;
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
		int frequency = 4204;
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
		int frequency = 4205;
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
		int frequency = 4206;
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
		int before = 4207;
		int after = 4208;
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

	@GameTest
	public void tuningAJammedPartKeepsItJammed(GameTestHelper helper) {
		int before = 4209;
		int after = 4210;
		ServerLevel level = helper.getLevel();
		WirelessPartCore transmitter = tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, before);
		WirelessPartCore receiver = tuned(helper, RECEIVER, PartRule.RECEIVER, before);
		power(helper, TRANSMITTER, transmitter, true);
		JamServer.jamNode(level, helper.absolutePos(RECEIVER), LONG_TERM);
		check(helper, view(receiver).jammed() && !view(receiver).on(), "jammed: " + view(receiver));
		tune(helper, TRANSMITTER, after);
		tune(helper, RECEIVER, after);
		frequencyIs(helper, after, true);
		check(helper, JamServer.isJammed(level, helper.absolutePos(RECEIVER)), "tuning freed the receiver");
		check(helper, view(receiver).jammed() && !view(receiver).on(), "tuned while jammed: " + view(receiver));

		JamServer.jamNode(level, helper.absolutePos(TRANSMITTER), LONG_TERM);
		tune(helper, TRANSMITTER, before);
		frequencyIs(helper, after, false);
		frequencyIs(helper, before, false);
		check(helper, JamServer.isJammed(level, helper.absolutePos(TRANSMITTER)), "tuning freed the transmitter");
		check(helper, view(transmitter).jammed(), "tuned while jammed: " + view(transmitter));
		JamServer.freeNode(level, helper.absolutePos(TRANSMITTER));
		frequencyIs(helper, before, true);
		tune(helper, TRANSMITTER, after);
		JamServer.freeNode(level, helper.absolutePos(RECEIVER));
		check(helper, view(receiver).on() && !view(receiver).jammed(), "freed: " + view(receiver));
		helper.succeed();
	}

	@GameTest
	public void aReceiverTunedToZeroGoesDark(GameTestHelper helper) {
		int frequency = 4211;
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
		int frequency = 4212;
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
		WirelessPartCore transmitter = tuned(helper, TRANSMITTER, PartRule.TRANSMITTER, 4213);
		WirelessPartCore receiver = tuned(helper, RECEIVER, PartRule.RECEIVER, 4214);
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
		int frequency = 4215;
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
		int frequency = 4216;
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

	/** A client gets the jam and the angle of the pearl, which the disk does not. */
	@GameTest
	public void aClientIsToldOfTheJam(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		WirelessPartCore receiver = tuned(helper, PART, PartRule.RECEIVER, 4217);
		JamServer.jamNode(level, helper.absolutePos(PART), LONG_TERM);
		BlockEntity host = helper.getBlockEntity(PART, BlockEntity.class);
		MicroHostBlockEntity client = (MicroHostBlockEntity) WirelessParts.RECEIVER.newBlockEntity(host.getBlockPos(), host.getBlockState());
		client.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), host.getUpdateTag(level.registryAccess())));
		helper.assertValueEqual(view(client), view(receiver), "what a client draws");
		check(helper, view(client).jammed() && view(client).spinOffset() < 0, "sent: " + view(client));
		helper.assertValueEqual(view(reread(helper, host)), new View(PartRule.RECEIVER, 0, 0, false, false, 4217, 0, 0), "read from the disk");
		helper.succeed();
	}
}
