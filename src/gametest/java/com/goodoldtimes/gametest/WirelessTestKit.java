package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.wirelessredstone.BoltServer.BoltPayload;
import com.goodoldtimes.wirelessredstone.EtherState;
import com.goodoldtimes.wirelessredstone.JamServer;
import com.goodoldtimes.wirelessredstone.WirelessNode;
import com.goodoldtimes.wirelessredstone.ether.Ether.Node;
import com.mojang.authlib.GameProfile;

import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundChunkBatchFinishedPacket;
import net.minecraft.network.protocol.game.ServerboundChunkBatchReceivedPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * What the gametest classes of Wireless Redstone share: stand-ins for the transmitter and the
 * receiver, built only on {@link WirelessNode}, so that the ether is tested without the real parts
 * ({@code WirelessPartCore}). It holds no test.
 *
 * <p>A class that uses it calls {@link #register} from a static block: a block registers only while
 * the game starts.
 */
final class WirelessTestKit {
	/** On while it has a redstone signal. */
	static final Block TRANSMITTER = block("transmitter", properties -> new NodeBlock(properties, TransmitterEntity::new));
	/** Gives a redstone signal while its frequency is on. */
	static final Block RECEIVER = block("receiver", properties -> new NodeBlock(properties, ReceiverEntity::new));
	/** The planted fault: a transmitter that leaves the ether in {@code setRemoved}, so also when its chunk unloads. */
	static final Block WRONG_TRANSMITTER = block("wrong_transmitter", properties -> new NodeBlock(properties, WrongTransmitterEntity::new));

	private static final BlockEntityType<TransmitterEntity> TRANSMITTER_ENTITY = type("transmitter", TransmitterEntity::new, TRANSMITTER);
	private static final BlockEntityType<ReceiverEntity> RECEIVER_ENTITY = type("receiver", ReceiverEntity::new, RECEIVER);
	private static final BlockEntityType<WrongTransmitterEntity> WRONG_TRANSMITTER_ENTITY = type("wrong_transmitter", WrongTransmitterEntity::new,
			WRONG_TRANSMITTER);

	private WirelessTestKit() {
	}

	/** Loads this class, which registers the stand-ins. */
	static void register() {
	}

	/** Places a transmitter tuned to a frequency. */
	static TransmitterEntity transmitter(GameTestHelper helper, BlockPos pos, int frequency) {
		return tuned(helper, pos, TRANSMITTER, frequency, TransmitterEntity.class);
	}

	/** Places a receiver tuned to a frequency. */
	static ReceiverEntity receiver(GameTestHelper helper, BlockPos pos, int frequency) {
		return tuned(helper, pos, RECEIVER, frequency, ReceiverEntity.class);
	}

	static <T extends NodeEntity> T tuned(GameTestHelper helper, BlockPos pos, Block block, int frequency, Class<T> type) {
		helper.setBlock(pos, block);
		T node = helper.getBlockEntity(pos, type);
		node.setFrequency(frequency);
		return node;
	}

	/** Gives the block above {@code pos} to a redstone block, or takes it away. */
	static void power(GameTestHelper helper, BlockPos pos, boolean on) {
		helper.setBlock(pos.above(), on ? Blocks.REDSTONE_BLOCK : Blocks.AIR);
	}

	/**
	 * Stands in for a working jammer, whose bolts leave from the middle of its block; no block is placed.
	 * It is gone when the test is over: the structures stand about 15 blocks apart and it reaches 10.
	 */
	static void jammer(GameTestHelper helper, BlockPos pos) {
		BlockPos at = helper.absolutePos(pos);
		jammerAt(helper, at, Vec3.atCenterOf(at));
	}

	/** The same at a position of the world, with the point its bolts leave from. */
	static void jammerAt(GameTestHelper helper, BlockPos at, Vec3 focus) {
		afterTest(helper, () -> JamServer.removeJammer(helper.getLevel(), at));
		JamServer.setJammer(helper.getLevel(), at, focus, true);
	}

	/** The same jammer with a redstone signal on it. */
	static void stopJammer(GameTestHelper helper, BlockPos pos) {
		BlockPos at = helper.absolutePos(pos);
		JamServer.setJammer(helper.getLevel(), at, Vec3.atCenterOf(at), false);
	}

	static boolean isOn(GameTestHelper helper, int frequency) {
		return WirelessNode.isOn(helper.getLevel().getServer(), frequency);
	}

	static void frequencyIs(GameTestHelper helper, int frequency, boolean on) {
		check(helper, isOn(helper, frequency) == on, "frequency " + frequency + " is " + (on ? "off" : "on"));
	}

	static void emits(GameTestHelper helper, BlockPos receiver, boolean on) {
		check(helper, helper.getBlockState(receiver).getValue(BlockStateProperties.POWERED) == on, "the receiver at " + receiver + " is " + (on ? "off" : "on"));
	}

	static EtherState state(GameTestHelper helper) {
		return EtherState.get(helper.getLevel().getServer());
	}

	/** The node of a position of the world. */
	static Node node(ServerLevel level, BlockPos pos) {
		return new Node(level.dimension().identifier().toString(), pos.getX(), pos.getY(), pos.getZ());
	}

	/**
	 * Unloads a block entity as the game does with its chunk, and loads it again from what was saved.
	 * What the unload did to the ether is seen right after, in the same tick: the load is dealt with at
	 * the end of it.
	 *
	 * @return the new block entity
	 */
	static BlockEntity unload(GameTestHelper helper, BlockPos pos) {
		ServerLevel level = helper.getLevel();
		BlockEntity old = helper.getBlockEntity(pos, BlockEntity.class);
		BlockPos at = old.getBlockPos();
		CompoundTag saved = old.saveWithFullMetadata(level.registryAccess());
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.invoker().onUnload(old, level);
		old.setRemoved();
		level.setBlockEntity(BlockEntity.loadStatic(at, level.getBlockState(at), saved, level.registryAccess()));
		BlockEntity loaded = level.getBlockEntity(at);
		check(helper, loaded != null && loaded != old, "the block entity at " + pos + " did not come back as another");
		return loaded;
	}

	/**
	 * A player with a connection, who floats in place, looking east. They leave the server when the
	 * test is over, whoever they are by then: a respawn makes another player of the same id.
	 */
	@SuppressWarnings("removal") // the only test player with a connection (docs/fabric-delta/26.4.md § Rede e teclas)
	static ServerPlayer player(GameTestHelper helper, GameType mode, Vec3 at) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		PlayerList players = helper.getLevel().getServer().getPlayerList();
		UUID id = player.getUUID();
		afterTest(helper, () -> {
			ServerPlayer last = players.getPlayer(id);
			if (last != null) {
				players.remove(last);
			}
		});
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.setGameMode(mode);
		player.setNoGravity(true);
		Vec3 place = helper.absoluteVec(at);
		player.snapTo(place.x, place.y, place.z, -90.0F, 0.0F);
		return player;
	}

	/**
	 * A player who only watches, whose client draws bolts: a jammer and a bolt take no notice of a
	 * spectator. What the server sends them stays in the channel.
	 */
	static ServerPlayer watcher(GameTestHelper helper, Vec3 at, EmbeddedChannel sent) {
		ServerLevel level = helper.getLevel();
		PlayerList players = level.getServer().getPlayerList();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "bolt-watcher"), false);
		ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		sent.pipeline().addLast(connection);
		sent.pipeline().fireChannelActive();
		players.placeNewPlayer(connection, player, cookie);
		afterTest(helper, () -> players.remove(player));
		player.setGameMode(GameType.SPECTATOR);
		player.snapTo(helper.absoluteVec(at));
		// What Fabric's client says when it joins; without it the server sends it nothing.
		player.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(
				new RegistrationPayload(RegistrationPayload.REGISTER, List.of(BoltPayload.TYPE.id()))));
		return player;
	}

	/**
	 * Fails until the chunk of a place was sent to a {@link #watcher}: only then are they told of its bolts.
	 * The server stops sending chunks to a client that does not answer, so this answers for it; how long
	 * it takes is up to how many tests run beside.
	 */
	static void sees(GameTestHelper helper, ServerPlayer watcher, EmbeddedChannel sent, BlockPos pos) {
		sent.outboundMessages().removeIf(packet -> {
			boolean batch = packet instanceof ClientboundChunkBatchFinishedPacket;
			if (batch) {
				watcher.connection.handleChunkBatchReceived(new ServerboundChunkBatchReceivedPacket(PlayerChunkSender.MAX_CHUNKS_PER_TICK));
			}
			return batch;
		});
		check(helper, PlayerLookup.tracking(helper.getLevel(), helper.absolutePos(pos)).contains(watcher), "the watcher does not see " + pos);
	}

	/** The bolts a {@link #watcher} was told of that end at a point. */
	static List<BoltPayload> boltsTo(EmbeddedChannel sent, Vec3 end) {
		return sent.outboundMessages().stream().filter(ClientboundCustomPayloadPacket.class::isInstance)
				.map(packet -> ((ClientboundCustomPayloadPacket) packet).payload())
				.filter(BoltPayload.class::isInstance).map(BoltPayload.class::cast)
				.filter(bolt -> bolt.to().equals(end)).toList();
	}

	/**
	 * Runs once the test passed or failed. {@code runBeforeTestEnd} does not do this: it runs only in a
	 * test that times out. The helper keeps its test to itself, so it is taken by reflection.
	 */
	static void afterTest(GameTestHelper helper, Runnable cleanUp) {
		try {
			Field test = GameTestHelper.class.getDeclaredField("testInfo");
			test.setAccessible(true);
			((GameTestInfo) test.get(helper)).addListener(new GameTestListener() {
				@Override
				public void testStructureLoaded(GameTestInfo info) {
				}

				@Override
				public void testPassed(GameTestInfo info, GameTestRunner runner) {
					cleanUp.run();
				}

				@Override
				public void testFailed(GameTestInfo info, GameTestRunner runner) {
					cleanUp.run();
				}

				@Override
				public void testAddedForRerun(GameTestInfo from, GameTestInfo to, GameTestRunner runner) {
				}
			});
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(BlockBehaviour.Properties.of().noLootTable().setId(key)));
	}

	private static <T extends BlockEntity> BlockEntityType<T> type(String name, FabricBlockEntityTypeBuilder.Factory<T> factory, Block block) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(name), FabricBlockEntityTypeBuilder.create(factory, block).build());
	}

	private static Identifier id(String name) {
		return Identifier.fromNamespaceAndPath("good-old-times-gametest", "wireless_" + name);
	}

	/** The block of a stand-in; {@code POWERED} is used by the receiver only. */
	private static final class NodeBlock extends Block implements EntityBlock {
		private final FabricBlockEntityTypeBuilder.Factory<? extends NodeEntity> entity;

		NodeBlock(BlockBehaviour.Properties properties, FabricBlockEntityTypeBuilder.Factory<? extends NodeEntity> entity) {
			super(properties);
			this.entity = entity;
			registerDefaultState(defaultBlockState().setValue(BlockStateProperties.POWERED, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(BlockStateProperties.POWERED);
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return entity.create(pos, state);
		}

		@Override
		protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moved) {
			if (level instanceof ServerLevel server && server.getBlockEntity(pos) instanceof TransmitterEntity transmitter) {
				transmitter.readSignal(server);
			}
		}

		@Override
		protected boolean isSignalSource(BlockState state) {
			return state.getValue(BlockStateProperties.POWERED);
		}

		@Override
		protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
			return state.getValue(BlockStateProperties.POWERED) ? 15 : 0;
		}
	}

	/** The four notices of {@link WirelessNode}, for both kinds. */
	abstract static class NodeEntity extends BlockEntity implements WirelessNode.Tuned {
		private int frequency;
		/** How many times this object was told that a jam ended. */
		int freed;

		NodeEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
			super(type, pos, state);
		}

		/** Puts it in the ether on its frequency. */
		abstract void enter(ServerLevel level);

		/** Takes it out of the ether. */
		abstract void leave(ServerLevel level);

		@Override
		public int frequency() {
			return frequency;
		}

		@Override
		public void jammed(boolean jammed) {
			if (!jammed) {
				freed++;
			}
		}

		void setFrequency(int frequency) {
			ServerLevel level = (ServerLevel) getLevel();
			leave(level);
			this.frequency = frequency;
			enter(level);
			setChanged();
		}

		@Override
		public void setLevel(Level level) {
			super.setLevel(level);
			if (level instanceof ServerLevel server) {
				WirelessNode.loaded(server, getBlockPos(), frequency, this instanceof WirelessNode.Receiver);
			}
		}

		@Override
		public void preRemoveSideEffects(BlockPos pos, BlockState state) {
			super.preRemoveSideEffects(pos, state);
			if (getLevel() instanceof ServerLevel server) {
				leave(server);
			}
		}

		@Override
		protected void saveAdditional(ValueOutput output) {
			super.saveAdditional(output);
			output.putInt("frequency", frequency);
		}

		@Override
		protected void loadAdditional(ValueInput input) {
			super.loadAdditional(input);
			frequency = input.getIntOr("frequency", 0);
		}
	}

	static class TransmitterEntity extends NodeEntity implements WirelessNode.Transmitter {
		private boolean powered;

		TransmitterEntity(BlockPos pos, BlockState state) {
			this(TRANSMITTER_ENTITY, pos, state);
		}

		TransmitterEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
			super(type, pos, state);
		}

		void readSignal(ServerLevel level) {
			boolean signal = level.hasNeighborSignal(getBlockPos());
			if (signal != powered) {
				powered = signal;
				setChanged();
				WirelessNode.setTransmitter(level, getBlockPos(), frequency(), powered);
			}
		}

		@Override
		public boolean transmits() {
			return powered;
		}

		@Override
		void enter(ServerLevel level) {
			WirelessNode.addTransmitter(level, getBlockPos(), frequency());
			WirelessNode.setTransmitter(level, getBlockPos(), frequency(), powered);
		}

		@Override
		void leave(ServerLevel level) {
			WirelessNode.removeTransmitter(level, getBlockPos(), frequency());
		}

		@Override
		protected void saveAdditional(ValueOutput output) {
			super.saveAdditional(output);
			output.putBoolean("powered", powered);
		}

		@Override
		protected void loadAdditional(ValueInput input) {
			super.loadAdditional(input);
			powered = input.getBooleanOr("powered", false);
		}
	}

	static final class WrongTransmitterEntity extends TransmitterEntity {
		WrongTransmitterEntity(BlockPos pos, BlockState state) {
			super(WRONG_TRANSMITTER_ENTITY, pos, state);
		}

		@Override
		public void setRemoved() {
			super.setRemoved();
			if (getLevel() instanceof ServerLevel server) {
				leave(server);
			}
		}
	}

	static final class ReceiverEntity extends NodeEntity implements WirelessNode.Receiver {
		/** How many times this object, and not one before or after it, was told a state. */
		int told;
		/** Whether, when told the frequency is on, it also changes the block below it to gold; saved. */
		private boolean gilds;

		ReceiverEntity(BlockPos pos, BlockState state) {
			super(RECEIVER_ENTITY, pos, state);
		}

		void gild() {
			gilds = true;
			setChanged();
		}

		@Override
		public void frequencyChanged(boolean on) {
			told++;
			show(on);
			if (on && gilds) {
				getLevel().setBlockAndUpdate(getBlockPos().below(), Blocks.GOLD_BLOCK.defaultBlockState());
			}
		}

		private void show(boolean on) {
			getLevel().setBlockAndUpdate(getBlockPos(), getBlockState().setValue(BlockStateProperties.POWERED, on));
		}

		@Override
		public void jammed(boolean jammed) {
			super.jammed(jammed);
			if (jammed) {
				show(false);
			}
		}

		@Override
		void enter(ServerLevel level) {
			WirelessNode.addReceiver(level, getBlockPos(), frequency());
		}

		@Override
		void leave(ServerLevel level) {
			WirelessNode.removeReceiver(level, getBlockPos(), frequency());
		}

		@Override
		protected void saveAdditional(ValueOutput output) {
			super.saveAdditional(output);
			output.putBoolean("gilds", gilds);
		}

		@Override
		protected void loadAdditional(ValueInput input) {
			super.loadAdditional(input);
			gilds = input.getBooleanOr("gilds", false);
		}
	}
}
