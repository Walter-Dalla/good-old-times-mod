package com.goodoldtimes.wirelessredstone;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.wirelessredstone.DevicePayloads.NeedlePayload;
import com.goodoldtimes.wirelessredstone.DevicePayloads.Reading;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.NeedleRule;
import com.goodoldtimes.wirelessredstone.ether.NeedleRule.Emitter;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The wireless triangulator: its needle points to what transmits on its frequency. The spec is the
 * section "Triangulador" of {@code docs/modpack/wireless-redstone.md}, the arithmetic is in
 * {@link NeedleRule}.
 *
 * <p>The server tells each player the direction of the world for every frequency it carries in a
 * triangulator; the client takes the look of the player into account and moves the needle.
 */
public final class TriangulatorItem extends Item {
	/** An entity that transmits and may be stuck to another: carried by the player, it makes the needle spin. */
	public interface Attached {
		/** The entity it is stuck to, or null when it is loose. */
		@Nullable UUID attachedTo();
	}

	/** By player, the last reading told of each frequency it carries; one never told is off. */
	private static final Map<UUID, Map<Integer, Reading>> TOLD = new HashMap<>();

	TriangulatorItem(Properties properties) {
		super(properties);
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(TriangulatorItem::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TOLD.clear());
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		return player.isSecondaryUseActive() ? WirelessDevices.openScreen(player, hand) : InteractionResult.PASS;
	}

	@Override
	public Component getName(ItemStack stack) {
		return WirelessDevices.name(super.getName(stack), stack);
	}

	private static void tick(MinecraftServer server) {
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		TOLD.keySet().retainAll(players.stream().map(Entity::getUUID).collect(Collectors.toSet()));
		for (ServerPlayer player : players) {
			if (ServerPlayNetworking.canSend(player, NeedlePayload.TYPE)) {
				changes(player).forEach(payload -> ServerPlayNetworking.send(player, payload));
			}
		}
	}

	/** What the player is to be told now: the readings that are not the last ones told, which they become. */
	public static List<NeedlePayload> changes(ServerPlayer player) {
		Set<Integer> carried = carried(player);
		Map<Integer, Reading> told = TOLD.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
		Set<Integer> frequencies = new TreeSet<>(told.keySet());
		frequencies.addAll(carried);
		List<NeedlePayload> changes = new ArrayList<>();
		for (int frequency : frequencies) {
			Reading reading = carried.contains(frequency) ? read(player, frequency) : Reading.OFF;
			Reading last = reading.equals(Reading.OFF) ? told.remove(frequency) : told.put(frequency, reading);
			if (!reading.equals(last == null ? Reading.OFF : last)) {
				changes.add(new NeedlePayload(frequency, reading));
			}
		}
		return changes;
	}

	/** The frequencies of the triangulators in the inventory of the player, and of the one the cursor holds. */
	private static Set<Integer> carried(ServerPlayer player) {
		Set<Integer> frequencies = new TreeSet<>();
		player.getInventory().forEach(stack -> addFrequency(frequencies, stack));
		addFrequency(frequencies, player.containerMenu.getCarried());
		return frequencies;
	}

	private static void addFrequency(Set<Integer> frequencies, ItemStack stack) {
		if (stack.getItem() instanceof TriangulatorItem && WirelessFrequency.of(stack) != Ether.NO_FREQUENCY) {
			frequencies.add(WirelessFrequency.of(stack));
		}
	}

	/** What a needle on the frequency follows, in the hands of the player. */
	public static Reading read(ServerPlayer player, int frequency) {
		ServerLevel level = player.level();
		Ether ether = EtherState.get(level.getServer()).ether();
		if (!ether.isOn(frequency) || JamServer.isJammed(player)) {
			return Reading.OFF;
		}
		String dimension = level.dimension().identifier().toString();
		List<Emitter> emitters = new ArrayList<>();
		ether.emitters(frequency).forEach((node, on) -> {
			if (on && node.dimension().equals(dimension)) {
				emitters.add(new Emitter(node.x() + 0.5, node.z() + 0.5));
			}
		});
		for (Object key : ether.mobiles(frequency)) {
			// Null in another dimension: what is there does not count.
			Entity carrier = key instanceof UUID id ? level.getEntity(id) : null;
			if (carrier == player || carrier instanceof Attached attached && player.getUUID().equals(attached.attachedTo())) {
				return Reading.SPINNING;
			}
			if (carrier != null) {
				emitters.add(new Emitter(carrier.getX(), carrier.getZ()));
			}
		}
		OptionalDouble direction = NeedleRule.direction(player.getX(), player.getZ(), emitters);
		return direction.isPresent() ? Reading.towards(direction.getAsDouble()) : Reading.SPINNING;
	}
}
