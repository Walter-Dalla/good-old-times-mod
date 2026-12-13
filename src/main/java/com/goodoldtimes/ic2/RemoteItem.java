package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The dynamite remote ({@code docs/modpack/industrialcraft-2-explosivos.md} § Controle remoto):
 * used on a stick of dynamite it links it to its frequency; used in the air it sets off every
 * stick linked to that frequency. The linked sticks are kept per server in memory only and are
 * forgotten when the server stops, as in 1.95b.
 */
public class RemoteItem extends Item {
	/** Highest frequency; a frequency is drawn from 0 to this, and 0 means "not set yet". */
	public static final int MAX_FREQUENCY = 9000;
	/** The remote's frequency, 1 to 9000; absent until it is first used on a block. Saved with the stack and sent to the client. */
	public static final DataComponentType<Integer> FREQUENCY = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("remote_frequency"),
			DataComponentType.<Integer>builder()
					.persistent(Codec.intRange(1, MAX_FREQUENCY))
					.networkSynchronized(ByteBufCodecs.VAR_INT)
					.build());

	/** A stick linked to a frequency, in its level. */
	private record Linked(ResourceKey<Level> level, BlockPos pos, int frequency) {
	}

	private static final Map<MinecraftServer, List<Linked>> LINKED = new IdentityHashMap<>();

	public RemoteItem(Properties properties) {
		super(properties);
	}

	/** The frequency of {@code stack}, 0 when not set yet. */
	public static int frequency(ItemStack stack) {
		return stack.getOrDefault(FREQUENCY, 0);
	}

	/**
	 * On a block, from the server: draws the frequency if it is not set (a draw of 0 leaves it unset,
	 * to be drawn again next time); a stick of dynamite is linked to it and becomes the linked block,
	 * a linked stick is moved to this remote. Never sets anything off.
	 */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getLevel() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		ItemStack stack = context.getItemInHand();
		int frequency = frequency(stack);
		if (frequency == 0) {
			frequency = level.getRandom().nextInt(MAX_FREQUENCY + 1);
			if (frequency != 0) {
				stack.set(FREQUENCY, frequency);
			}
		}
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		if (state.is(Ic2Explosives.DYNAMITE_BLOCK)) {
			link(level, pos, frequency);
			level.setBlock(pos, Ic2Explosives.DYNAMITE_REMOTE_BLOCK.withPropertiesOf(state), Block.UPDATE_ALL);
		} else if (state.is(Ic2Explosives.DYNAMITE_REMOTE_BLOCK)) {
			unlink(level, pos);
			link(level, pos, frequency);
		}
		return InteractionResult.SUCCESS;
	}

	/** In the air: the remote's sound, and every stick linked to its frequency goes off. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		Ic2Sounds.play(level, player, Ic2Sounds.DYNAMITE_REMOTE);
		if (level instanceof ServerLevel serverLevel) {
			detonate(serverLevel.getServer(), frequency(player.getItemInHand(hand)));
		}
		return InteractionResult.SUCCESS;
	}

	private static List<Linked> linked(MinecraftServer server) {
		return LINKED.computeIfAbsent(server, key -> new ArrayList<>());
	}

	/** Adds the stick at {@code pos} to the server's list under {@code frequency}. */
	public static void link(ServerLevel level, BlockPos pos, int frequency) {
		linked(level.getServer()).add(new Linked(level.dimension(), pos.immutable(), frequency));
	}

	/** Removes the first entry of the stick at {@code pos}. */
	public static void unlink(ServerLevel level, BlockPos pos) {
		Iterator<Linked> entries = linked(level.getServer()).iterator();
		while (entries.hasNext()) {
			Linked entry = entries.next();
			if (entry.level() == level.dimension() && entry.pos().equals(pos)) {
				entries.remove();
				return;
			}
		}
	}

	/** Whether the stick at {@code pos} is on the server's list. */
	public static boolean isLinked(ServerLevel level, BlockPos pos) {
		for (Linked entry : linked(level.getServer())) {
			if (entry.level() == level.dimension() && entry.pos().equals(pos)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Every entry of {@code frequency} leaves the list; at each one, in its level and if loaded,
	 * whatever is there is removed and a stick lit as by an explosion takes its place.
	 */
	public static void detonate(MinecraftServer server, int frequency) {
		Iterator<Linked> entries = linked(server).iterator();
		while (entries.hasNext()) {
			Linked entry = entries.next();
			if (entry.frequency() != frequency) {
				continue;
			}
			entries.remove();
			ServerLevel level = server.getLevel(entry.level());
			if (level != null && level.isLoaded(entry.pos())) {
				level.setBlock(entry.pos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				DynamiteEntity.standing(level, entry.pos(), DynamiteBlock.BLAST_FUSE);
			}
		}
	}

	/** Forgets the list of a stopped server. */
	public static void forget(MinecraftServer server) {
		LINKED.remove(server);
	}
}
