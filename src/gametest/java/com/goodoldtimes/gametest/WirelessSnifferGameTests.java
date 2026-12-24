package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.goodoldtimes.wirelessredstone.JamServer;
import com.goodoldtimes.wirelessredstone.SnifferPayloads;
import com.goodoldtimes.wirelessredstone.SnifferPayloads.Change;
import com.goodoldtimes.wirelessredstone.SnifferPayloads.Closed;
import com.goodoldtimes.wirelessredstone.SnifferPayloads.Jammed;
import com.goodoldtimes.wirelessredstone.SnifferPayloads.Open;
import com.goodoldtimes.wirelessredstone.SnifferPayloads.State;
import com.goodoldtimes.wirelessredstone.WirelessSniffers;
import com.goodoldtimes.wirelessredstone.ether.Ether;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * In-world checks of what the screen of a sniffer receives. Frequencies 4400 to 4499; the ether is one
 * for the whole server, so each test looks only at the changes of its own.
 */
public class WirelessSnifferGameTests {
	/** Ticks of a jam, long enough to look inside it. */
	private static final int TERM = 8;

	/** A test player and what the server sent to its sniffer. */
	private record Sniffing(ServerPlayer player, List<CustomPacketPayload> received) {
		@SuppressWarnings("removal") // the only test player with a connection (docs/fabric-delta/26.4.md § Rede e teclas)
		static Sniffing join(GameTestHelper helper) {
			return new Sniffing(helper.makeMockServerPlayerInLevel(), new ArrayList<>());
		}

		void open(boolean isPrivate) {
			SnifferPayloads.open(player, isPrivate, received::add);
		}

		/** As the request of its client when the screen closes. */
		void close() {
			SnifferPayloads.closed(Closed.INSTANCE, new ServerPlayNetworking.Context() {
				@Override
				public MinecraftServer server() {
					return player.level().getServer();
				}

				@Override
				public ServerPlayer player() {
					return player;
				}

				@Override
				public PacketSender responseSender() {
					// the receiver answers nothing
					return null;
				}
			});
		}

		void leave() {
			player.level().getServer().getPlayerList().remove(player);
		}

		List<Change> changes(int frequency) {
			return received.stream().filter(Change.class::isInstance).map(Change.class::cast)
					.filter(change -> change.frequency() == frequency).toList();
		}
	}

	/** Turns a frequency on or off as a hand device does; the frequency itself is the key. */
	private static void transmit(GameTestHelper helper, int frequency, boolean on) {
		if (on) {
			WirelessTestKit.state(helper).addMobile("wsniff" + frequency, frequency);
		} else {
			WirelessTestKit.state(helper).removeMobile("wsniff" + frequency);
		}
	}

	@GameTest
	public void openingSendsTheStateOfEveryFrequency(GameTestHelper helper) {
		transmit(helper, 4400, true);
		Sniffing sniffing = Sniffing.join(helper);
		sniffing.open(true);
		check(helper, sniffing.received().size() == 2, "received " + sniffing.received());
		check(helper, sniffing.received().get(0).equals(new Open(true)), "the first was " + sniffing.received().get(0));
		check(helper, sniffing.received().get(1) instanceof State, "the second was " + sniffing.received().get(1));
		ByteBuf buffer = Unpooled.buffer();
		State.CODEC.encode(buffer, (State) sniffing.received().get(1));
		check(helper, buffer.readableBytes() == 625, "the state takes " + buffer.readableBytes() + " bytes");
		State state = State.CODEC.decode(buffer);
		Ether ether = WirelessTestKit.state(helper).ether();
		for (int frequency = 1; frequency <= Ether.MAX_FREQUENCY; frequency++) {
			check(helper, state.isOn(frequency) == ether.isOn(frequency), "frequency " + frequency + " differs");
		}
		check(helper, state.isOn(4400) && !state.isOn(4401), "4400 is not the one that is on");
		transmit(helper, 4400, false);
		sniffing.leave();
		helper.succeed();
	}

	@GameTest
	public void aChangeReachesOnlyWhoHasTheScreenOpen(GameTestHelper helper) {
		Sniffing open = Sniffing.join(helper);
		Sniffing closed = Sniffing.join(helper);
		open.open(false);
		closed.open(false);
		closed.close();
		transmit(helper, 4410, true);
		transmit(helper, 4410, false);
		check(helper, open.changes(4410).equals(List.of(new Change(4410, true), new Change(4410, false))), "received " + open.changes(4410));
		check(helper, closed.changes(4410).isEmpty(), "a closed screen received " + closed.changes(4410));
		check(helper, SnifferPayloads.isWatching(open.player()) && !SnifferPayloads.isWatching(closed.player()), "the wrong one is watched");
		open.leave();
		closed.leave();
		helper.succeed();
	}

	/** The item used again before the first screen shows sends no second one; after the screen closes it opens again. */
	@GameTest
	public void anOpenScreenIsNotOpenedAgain(GameTestHelper helper) {
		Sniffing sniffing = Sniffing.join(helper);
		sniffing.open(false);
		sniffing.open(false);
		check(helper, sniffing.received().stream().filter(Open.class::isInstance).count() == 1, "received " + sniffing.received());
		sniffing.close();
		sniffing.open(false);
		check(helper, sniffing.received().stream().filter(Open.class::isInstance).count() == 2, "it did not open again");
		sniffing.leave();
		helper.succeed();
	}

	/** A jammed player hears nothing; when the jam ends the state goes whole, with what changed meanwhile. */
	@GameTest(maxTicks = 40)
	public void aJammedPlayerIsToldSoAndHearsTheStateWhenFreed(GameTestHelper helper) {
		Sniffing sniffing = Sniffing.join(helper);
		JamServer.jamEntity(sniffing.player(), TERM);
		sniffing.open(false);
		check(helper, sniffing.received().equals(List.of(new Open(false), Jammed.INSTANCE)), "received " + sniffing.received());
		transmit(helper, 4420, true);
		check(helper, sniffing.changes(4420).isEmpty(), "a jammed player heard a change");
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, sniffing.received().size() > 2, "nothing came after the jam"))
				.thenExecute(() -> {
					check(helper, !JamServer.isJammed(sniffing.player()), "the state came during the jam");
					check(helper, sniffing.received().get(2) instanceof State state && state.isOn(4420), "received " + sniffing.received().get(2));
					transmit(helper, 4420, false);
					check(helper, sniffing.changes(4420).equals(List.of(new Change(4420, false))), "changes " + sniffing.changes(4420));
					sniffing.leave();
				}).thenSucceed();
	}

	@GameTest
	public void aJamWithTheScreenOpenIsTold(GameTestHelper helper) {
		Sniffing sniffing = Sniffing.join(helper);
		sniffing.open(false);
		JamServer.jamEntity(sniffing.player(), TERM * 100);
		helper.startSequence().thenIdle(2).thenExecute(() -> {
			check(helper, sniffing.received().stream().filter(Jammed.class::isInstance).count() == 1, "the jam was not told once");
			transmit(helper, 4430, true);
			transmit(helper, 4430, false);
			check(helper, sniffing.changes(4430).isEmpty(), "a jammed player heard a change");
			sniffing.leave();
		}).thenSucceed();
	}

	@GameTest
	public void deathAndLeavingEndIt(GameTestHelper helper) {
		Sniffing dead = Sniffing.join(helper);
		Sniffing gone = Sniffing.join(helper);
		Sniffing stays = Sniffing.join(helper);
		List.of(dead, gone, stays).forEach(sniffing -> sniffing.open(false));
		dead.player().setHealth(0.0F);
		gone.leave();
		helper.startSequence().thenIdle(2).thenExecute(() -> {
			check(helper, !SnifferPayloads.isWatching(dead.player()), "the dead still watches");
			check(helper, !SnifferPayloads.isWatching(gone.player()), "who left still watches");
			check(helper, SnifferPayloads.isWatching(stays.player()), "who stayed does not watch");
			dead.leave();
			stays.leave();
		}).thenSucceed();
	}

	/** The tests beside may have a screen open too, so this waits for the last one of all to close. */
	@GameTest(maxTicks = 200)
	public void theEtherIsHeardOnlyWhileAScreenIsOpen(GameTestHelper helper) {
		Sniffing sniffing = Sniffing.join(helper);
		sniffing.open(false);
		check(helper, isHeard(helper), "a screen is open and the ether is not heard");
		sniffing.close();
		sniffing.leave();
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !isHeard(helper), "every screen closed and the ether is still heard"))
				.thenSucceed();
	}

	/** Whether the listener of the sniffers is in the ether: by reflection, since one that stayed would change nothing else to see. */
	private static boolean isHeard(GameTestHelper helper) {
		try {
			Field listeners = Ether.class.getDeclaredField("frequencyListeners");
			Field listener = SnifferPayloads.class.getDeclaredField("LISTENER");
			listeners.setAccessible(true);
			listener.setAccessible(true);
			return ((Collection<?>) listeners.get(WirelessTestKit.state(helper).ether())).contains(listener.get(null));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	@GameTest
	public void usingEitherSnifferOpensIt(GameTestHelper helper) {
		for (Item item : List.of(WirelessSniffers.WIRELESS_SNIFFER, WirelessSniffers.PRIVATE_SNIFFER)) {
			Sniffing sniffing = Sniffing.join(helper);
			ItemStack sniffer = new ItemStack(item);
			check(helper, sniffer.getMaxStackSize() == 1, item + " stacks to " + sniffer.getMaxStackSize());
			sniffing.player().setItemInHand(InteractionHand.MAIN_HAND, sniffer);
			InteractionResult result = sniffer.use(helper.getLevel(), sniffing.player(), InteractionHand.MAIN_HAND);
			check(helper, result instanceof InteractionResult.Success success && success.swingSource() == InteractionResult.SwingSource.NONE, item + " answered " + result);
			check(helper, SnifferPayloads.isWatching(sniffing.player()), item + " opened nothing");
			sniffing.leave();
		}
		helper.succeed();
	}
}
