package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.WirelessTestKit.emits;
import static com.goodoldtimes.gametest.WirelessTestKit.frequencyIs;
import static com.goodoldtimes.gametest.WirelessTestKit.isOn;
import static com.goodoldtimes.gametest.WirelessTestKit.node;
import static com.goodoldtimes.gametest.WirelessTestKit.power;
import static com.goodoldtimes.gametest.WirelessTestKit.receiver;
import static com.goodoldtimes.gametest.WirelessTestKit.state;
import static com.goodoldtimes.gametest.WirelessTestKit.transmitter;
import static com.goodoldtimes.gametest.WirelessTestKit.unload;

import java.util.List;

import com.goodoldtimes.gametest.WirelessTestKit.ReceiverEntity;
import com.goodoldtimes.gametest.WirelessTestKit.TransmitterEntity;
import com.goodoldtimes.gametest.WirelessTestKit.WrongTransmitterEntity;
import com.goodoldtimes.wirelessredstone.EtherState;
import com.goodoldtimes.wirelessredstone.WirelessWorld;
import com.goodoldtimes.wirelessredstone.ether.Ether.Node;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.TicketStorage;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;

/** In-world checks of the saved ether and of the calls a wireless block makes. Frequencies 4000 to 4099. */
public class WirelessEtherGameTests {
	private static final BlockPos FIRST = new BlockPos(1, 2, 1);
	private static final BlockPos SECOND = new BlockPos(4, 2, 1);
	private static final BlockPos RECEIVER = new BlockPos(1, 2, 5);
	/** How far, in blocks, the unloaded chunks are. */
	private static final int FAR = 8192;
	/** Blocks between the far places: a loaded chunk keeps those up to a dozen chunks around it from unloading. */
	private static final int FAR_SPACING = 40 * 16;
	/**
	 * Ticks a chunk nobody holds is given to unload, and one to load. The disk takes its own time and
	 * the gametest server does not wait for it: a thousand ticks may pass in a second.
	 */
	static final int CHUNK_TICKS = 6000;
	/** The level of a ticket of radius 1: the scheduled ticks of the chunk run, its entities do not. */
	private static final int BLOCK_TICKING = 32;
	/** Holds a chunk loaded; with radius 0 nothing in it ticks. */
	private static final TicketType HELD = Registry.register(BuiltInRegistries.TICKET_TYPE,
			Identifier.fromNamespaceAndPath("good-old-times-gametest", "wireless_held"), new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING));

	static {
		WirelessTestKit.register();
	}

	@GameTest
	public void aReceiverFollowsTheTransmitter(GameTestHelper helper) {
		int frequency = 4000;
		transmitter(helper, FIRST, frequency);
		receiver(helper, RECEIVER, frequency);
		emits(helper, RECEIVER, false);
		power(helper, FIRST, true);
		emits(helper, RECEIVER, true);
		power(helper, FIRST, false);
		emits(helper, RECEIVER, false);
		helper.succeed();
	}

	@GameTest
	public void aReceiverPlacedLaterReadsTheFrequency(GameTestHelper helper) {
		int frequency = 4001;
		transmitter(helper, FIRST, frequency);
		power(helper, FIRST, true);
		receiver(helper, RECEIVER, frequency);
		emits(helper, RECEIVER, true);
		helper.succeed();
	}

	@GameTest
	public void theFrequencyStaysOnWhileOneTransmits(GameTestHelper helper) {
		int frequency = 4002;
		transmitter(helper, FIRST, frequency);
		transmitter(helper, SECOND, frequency);
		receiver(helper, RECEIVER, frequency);
		power(helper, FIRST, true);
		power(helper, SECOND, true);
		power(helper, FIRST, false);
		emits(helper, RECEIVER, true);
		power(helper, SECOND, false);
		emits(helper, RECEIVER, false);
		helper.succeed();
	}

	@GameTest
	public void breakingTheTransmitterTurnsTheFrequencyOffAtOnce(GameTestHelper helper) {
		int frequency = 4003;
		transmitter(helper, FIRST, frequency);
		receiver(helper, RECEIVER, frequency);
		power(helper, FIRST, true);
		emits(helper, RECEIVER, true);
		helper.destroyBlock(FIRST);
		frequencyIs(helper, frequency, false);
		emits(helper, RECEIVER, false);
		check(helper, state(helper).ether().emitters(frequency).isEmpty(), "the broken transmitter is still in the ether");
		helper.destroyBlock(RECEIVER);
		check(helper, state(helper).ether().receivers(frequency).isEmpty(), "the broken receiver is still in the ether");
		helper.succeed();
	}

	/** The save holds an emitter on whose block is gone; the one beside it, whose block is there, stays. */
	@GameTest(maxTicks = CHUNK_TICKS * 2 + 20)
	public void anEntryWithNoBlockIsDroppedAfterItsChunkLoads(GameTestHelper helper) {
		int frequency = 4004;
		int kept = 4005;
		ServerLevel level = helper.getLevel();
		BlockPos far = far(helper, 0);
		Node orphan = node(level, far.above(3));
		level.setBlockAndUpdate(far, WirelessTestKit.TRANSMITTER.defaultBlockState());
		TransmitterEntity placed = (TransmitterEntity) level.getBlockEntity(far);
		placed.setFrequency(kept);
		level.setBlockAndUpdate(far.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		helper.startSequence()
				.thenWaitUntil(() -> isUnloaded(helper, placed))
				.thenExecute(() -> {
					state(helper).setTransmitter(frequency, orphan, true);
					frequencyIs(helper, frequency, true);
					frequencyIs(helper, kept, true);
					level.getChunk(far);
				})
				.thenWaitUntil(() -> frequencyIs(helper, frequency, false))
				.thenIdle(2)
				.thenExecute(() -> frequencyIs(helper, kept, true))
				.thenSucceed();
	}

	@GameTest
	public void unloadingATransmitterKeepsItsFrequencyOn(GameTestHelper helper) {
		int frequency = 4006;
		transmitter(helper, FIRST, frequency);
		receiver(helper, RECEIVER, frequency);
		power(helper, FIRST, true);
		unload(helper, FIRST);
		frequencyIs(helper, frequency, true);
		emits(helper, RECEIVER, true);
		helper.startSequence().thenIdle(3).thenExecute(() -> {
			frequencyIs(helper, frequency, true);
			emits(helper, RECEIVER, true);
			check(helper, state(helper).ether().emitters(frequency).size() == 1, "the reload did not confirm the one entry");
			power(helper, FIRST, false);
			emits(helper, RECEIVER, false);
		}).thenSucceed();
	}

	/** The same steps with a transmitter that takes {@code setRemoved} for a break: {@link WirelessTestKit#unload} tells the two hooks apart. */
	@GameTest
	public void aTransmitterThatLeavesOnSetRemovedIsCaught(GameTestHelper helper) {
		int frequency = 4007;
		WirelessTestKit.tuned(helper, FIRST, WirelessTestKit.WRONG_TRANSMITTER, frequency, WrongTransmitterEntity.class);
		receiver(helper, RECEIVER, frequency);
		power(helper, FIRST, true);
		emits(helper, RECEIVER, true);
		unload(helper, FIRST);
		frequencyIs(helper, frequency, false);
		emits(helper, RECEIVER, false);
		helper.succeed();
	}

	@GameTest
	public void aTransmitterSwitchedAfterTheLastSaveIsSaved(GameTestHelper helper) {
		int frequency = 4008;
		EtherState state = state(helper);
		transmitter(helper, FIRST, frequency);
		check(helper, state.setName(frequency, "saved ether"), "the name was refused");
		state.setColour(frequency, 13);
		// What the game does to the data when it writes it.
		state.setDirty(false);
		power(helper, FIRST, true);
		check(helper, state.isDirty(), "a transmitter turned on and the ether is not to be saved");

		JsonElement saved = EtherState.CODEC.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
		EtherState read = EtherState.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
		check(helper, read.ether().isOn(frequency), "the transmitter came back off");
		check(helper, read.ether().emitters(frequency).equals(state.ether().emitters(frequency)), "the emitters came back as others");
		check(helper, read.ether().name(frequency).equals("saved ether"), "the name came back as " + read.ether().name(frequency));
		check(helper, read.ether().colour(frequency) == 13, "the colour came back as " + read.ether().colour(frequency));
		state.removeName(frequency);
		state.setColour(frequency, -1);
		helper.succeed();
	}

	@GameTest
	public void aBadSavedEntryIsSkipped(GameTestHelper helper) {
		JsonElement saved = JsonParser.parseString("""
				{emitters: [{frequency: 5001, dimension: "minecraft:overworld", x: 0, y: 0, z: 0, on: true},
				  {frequency: 0, dimension: "minecraft:overworld", x: 0, y: 0, z: 0, on: true},
				  {frequency: 7, dimension: "minecraft:overworld", x: 0, on: true},
				  {frequency: 8, dimension: "minecraft:overworld", x: 1, y: 2, z: 3, on: true}],
				 names: [{frequency: 7, name: "a name of more than twenty letters"}, {frequency: 8, name: "good"}],
				 colours: [{frequency: 7, colour: 14}, {frequency: 8, colour: 0}]}""");
		EtherState read = EtherState.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
		check(helper, read.ether().snapshot().emitters().size() == 1 && read.ether().isOn(8), "read " + read.ether().snapshot().emitters());
		check(helper, read.ether().snapshot().names().size() == 1 && read.ether().name(8).equals("good"), "read " + read.ether().snapshot().names());
		check(helper, read.ether().snapshot().colours().size() == 1 && read.ether().colour(8) == 0, "read " + read.ether().snapshot().colours());
		helper.succeed();
	}

	@GameTest
	public void aNameBelongsToOneFrequency(GameTestHelper helper) {
		int frequency = 4010;
		EtherState state = state(helper);
		check(helper, state.setName(frequency, "only one"), "a free name was refused");
		check(helper, state.setName(frequency, "only one"), "a frequency was refused its own name");
		check(helper, !state.setName(frequency + 1, "only one"), "two frequencies have one name");
		check(helper, !state.setName(frequency + 1, "x".repeat(21)), "a name of 21 letters was taken");
		state.removeName(frequency);
		check(helper, state.setName(frequency + 1, "only one"), "a name taken away was refused");
		state.removeName(frequency + 1);
		helper.succeed();
	}

	@GameTest
	public void aReceiverReloadedIsToldOnce(GameTestHelper helper) {
		int frequency = 4012;
		transmitter(helper, FIRST, frequency);
		ReceiverEntity old = receiver(helper, RECEIVER, frequency);
		int oldTold = old.told;
		ReceiverEntity loaded = (ReceiverEntity) unload(helper, RECEIVER);
		helper.startSequence().thenIdle(3).thenExecute(() -> {
			int before = loaded.told;
			check(helper, before > 0, "the receiver was not told the state after its load");
			power(helper, FIRST, true);
			check(helper, loaded.told == before + 1, "told " + (loaded.told - before) + " times of one change");
			check(helper, old.told == oldTold, "the unloaded receiver was told");
			emits(helper, RECEIVER, true);
		}).thenSucceed();
	}

	/** The receiver of an unloaded chunk changes its own block and the one below as soon as the chunk is there. */
	@GameTest(maxTicks = CHUNK_TICKS * 2 + 20)
	public void aWokenReceiverMayChangeItsOwnBlock(GameTestHelper helper) {
		int frequency = 4013;
		ServerLevel level = helper.getLevel();
		BlockPos far = far(helper, 1);
		transmitter(helper, FIRST, frequency);
		ReceiverEntity placed = farReceiver(level, far, frequency);
		placed.gild();
		helper.startSequence()
				.thenWaitUntil(() -> isUnloaded(helper, placed))
				.thenExecute(() -> {
					power(helper, FIRST, true);
					// Never released: the gametest framework shares the forced chunks.
					level.setChunkForced(far.getX() >> 4, far.getZ() >> 4, true);
				})
				.thenWaitUntil(() -> {
					check(helper, isLit(level, far), "the receiver did not change its own block");
					check(helper, stateNow(level, far.below()).is(Blocks.GOLD_BLOCK), "the receiver did not change the block below");
				}).thenSucceed();
	}

	/** Nobody is near and nothing holds the chunk but the ticket the change of the frequency asks for. */
	@GameTest(maxTicks = CHUNK_TICKS * 2 + 20)
	public void aFarReceiverWakesAndItsRepeaterTicks(GameTestHelper helper) {
		int frequency = 4014;
		ServerLevel level = helper.getLevel();
		BlockPos far = far(helper, 2);
		BlockPos repeater = far.east();
		BlockPos lamp = repeater.east();
		transmitter(helper, FIRST, frequency);
		level.setBlockAndUpdate(repeater.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(lamp, Blocks.REDSTONE_LAMP.defaultBlockState());
		level.setBlockAndUpdate(repeater, Blocks.REPEATER.defaultBlockState().setValue(RepeaterBlock.FACING, Direction.WEST));
		ReceiverEntity placed = farReceiver(level, far, frequency);
		helper.startSequence()
				.thenWaitUntil(() -> isUnloaded(helper, placed))
				.thenExecute(() -> {
					power(helper, FIRST, true);
					List<Ticket> tickets = level.getDataStorage().computeIfAbsent(TicketStorage.TYPE).getTickets(ChunkPos.pack(far));
					check(helper, tickets.stream().anyMatch(ticket -> ticket.getType() == WirelessWorld.WAKE && ticket.getTicketLevel() == BLOCK_TICKING),
							"no ticket of radius 1 wakes the chunk: " + tickets);
				})
				.thenWaitUntil(() -> {
					check(helper, isLit(level, far), "the far receiver was not told");
					check(helper, stateNow(level, lamp).getValue(BlockStateProperties.LIT), "the block after the repeater has no signal");
				})
				.thenWaitUntil(() -> check(helper, chunkNow(level, far) == null, "the ticket still holds the far chunk"))
				.thenExecute(() -> check(helper, isOn(helper, frequency), "the frequency went off with the far chunk"))
				.thenSucceed();
	}

	/**
	 * A chunk that is loaded but does not tick fires no load when the wake comes: only the queue of
	 * woken receivers tells this one.
	 */
	@GameTest(maxTicks = CHUNK_TICKS)
	public void aReceiverInAChunkThatDoesNotTickIsWoken(GameTestHelper helper) {
		int frequency = 4015;
		ServerLevel level = helper.getLevel();
		BlockPos far = far(helper, 3);
		BlockPos repeater = far.east();
		BlockPos lamp = repeater.east();
		ChunkPos chunk = ChunkPos.containing(far);
		transmitter(helper, FIRST, frequency);
		level.getChunkSource().addTicketWithRadius(HELD, chunk, 0);
		helper.runBeforeTestEnd(() -> level.getChunkSource().removeTicketWithRadius(HELD, chunk, 0));
		level.setBlockAndUpdate(repeater.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(lamp, Blocks.REDSTONE_LAMP.defaultBlockState());
		level.setBlockAndUpdate(repeater, Blocks.REPEATER.defaultBlockState().setValue(RepeaterBlock.FACING, Direction.WEST));
		ReceiverEntity placed = farReceiver(level, far, frequency);
		helper.startSequence()
				// Placing the receiver woke the chunk too: that ticket ends first.
				.thenWaitUntil(() -> check(helper, chunkNow(level, far) != null && !level.shouldTickBlocksAt(chunk.pack()), "the held chunk ticks"))
				.thenExecute(() -> {
					int told = placed.told;
					power(helper, FIRST, true);
					check(helper, placed.told == told, "told where nothing ticks");
				})
				.thenWaitUntil(() -> {
					check(helper, isLit(level, far), "the receiver was not told when its chunk woke");
					check(helper, stateNow(level, lamp).getValue(BlockStateProperties.LIT), "the block after the repeater has no signal");
				})
				.thenExecute(() -> check(helper, !placed.isRemoved(), "the chunk loaded again, so its load told the receiver"))
				.thenSucceed();
	}

	/**
	 * A place in a chunk of its own, far from every test, in the air.
	 *
	 * @param place a number no other test uses; {@link WirelessJamGameTests} has 4
	 */
	static BlockPos far(GameTestHelper helper, int place) {
		BlockPos at = helper.absolutePos(BlockPos.ZERO).offset(0, 20, FAR + place * FAR_SPACING);
		return new BlockPos((at.getX() & ~15) + 4, at.getY(), (at.getZ() & ~15) + 8);
	}

	private static ReceiverEntity farReceiver(ServerLevel level, BlockPos pos, int frequency) {
		level.setBlockAndUpdate(pos, WirelessTestKit.RECEIVER.defaultBlockState());
		ReceiverEntity receiver = (ReceiverEntity) level.getBlockEntity(pos);
		receiver.setFrequency(frequency);
		return receiver;
	}

	/**
	 * The chunk of a block entity has really unloaded. While the game still keeps it to be saved,
	 * asking for it gives the same chunk back with no load.
	 */
	static void isUnloaded(GameTestHelper helper, BlockEntity placed) {
		check(helper, placed.isRemoved(), "the far chunk is still loaded");
	}

	private static boolean isLit(ServerLevel level, BlockPos receiver) {
		return stateNow(level, receiver).getOptionalValue(BlockStateProperties.POWERED).orElse(false);
	}

	/** The block at a place, air while its chunk is not loaded; never loads it. */
	private static BlockState stateNow(ServerLevel level, BlockPos pos) {
		LevelChunk chunk = chunkNow(level, pos);
		return chunk == null ? Blocks.AIR.defaultBlockState() : chunk.getBlockState(pos);
	}

	static LevelChunk chunkNow(ServerLevel level, BlockPos pos) {
		return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
	}
}
