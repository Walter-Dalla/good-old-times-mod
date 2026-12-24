package com.goodoldtimes.gametest;

import java.util.Set;
import java.util.UUID;

import com.goodoldtimes.ee2.TransmutationState;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Lock;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/** In-world checks of the transmutation tablet of Equivalent Exchange 2. */
public class Ee2TabletGameTests {
	private static final UUID ALICE = new UUID(1, 2);
	private static final UUID BOB = new UUID(3, 4);
	private static final Set<String> KNOWN = Set.of("minecraft:cobblestone", "minecraft:iron_ingot", "good-old-times:red_matter");

	@GameTest
	public void theStateOfAPlayerSurvivesASave(GameTestHelper helper) {
		TransmutationState state = new TransmutationState();
		state.entry(ALICE).keep(grid(5_000_000_000L, Lock.FUEL, KNOWN, true));
		check(helper, state.isDirty(), "the change is not marked to be saved");
		TransmutationState.Entry read = decode(encode(state)).entry(ALICE);
		check(helper, read.latent() == 5_000_000_000L, "latent " + read.latent());
		check(helper, read.lock() == Lock.FUEL, "lock " + read.lock());
		check(helper, read.known().equals(KNOWN), "known " + read.known());
		check(helper, read.tomeRead(), "the tome was forgotten");
		helper.succeed();
	}

	/** The keys of the file, which a saved world depends on. */
	@GameTest
	public void theSavedFormHasItsKeys(GameTestHelper helper) {
		TransmutationState state = new TransmutationState();
		state.entry(ALICE).keep(grid(7, Lock.MATTER, KNOWN, false));
		CompoundTag document = (CompoundTag) encode(state);
		check(helper, document.keySet().equals(Set.of("players")), "keys " + document.keySet());
		CompoundTag player = document.getListOrEmpty("players").getCompoundOrEmpty(0);
		check(helper, player.keySet().equals(Set.of("uuid", "latent", "lock", "known", "tome")), "keys of a player " + player.keySet());
		check(helper, player.getStringOr("lock", "").equals("matter"), "lock " + player.get("lock"));
		helper.succeed();
	}

	@GameTest
	public void anItemThatNoLongerExistsIsForgotten(GameTestHelper helper) {
		TransmutationState state = new TransmutationState();
		state.entry(ALICE).keep(grid(7, Lock.NONE, KNOWN, false));
		CompoundTag document = (CompoundTag) encode(state);
		var known = document.getListOrEmpty("players").getCompoundOrEmpty(0).getListOrEmpty("known");
		known.add(StringTag.valueOf("good-old-times:removed_long_ago"));
		known.add(StringTag.valueOf("Not an id"));
		TransmutationState.Entry read = decode(document).entry(ALICE);
		check(helper, read.known().equals(KNOWN) && read.latent() == 7, "known " + read.known() + ", latent " + read.latent());
		helper.succeed();
	}

	@GameTest
	public void twoPlayersShareNothing(GameTestHelper helper) {
		TransmutationState state = new TransmutationState();
		state.entry(ALICE).keep(grid(100, Lock.MATTER, KNOWN, true));
		TransmutationState.Entry bob = state.entry(BOB);
		check(helper, bob.latent() == 0 && bob.lock() == Lock.NONE && bob.known().isEmpty() && !bob.tomeRead(), "Bob starts with what is Alice's");
		bob.keep(grid(5, Lock.FUEL, Set.of("minecraft:coal"), false));
		TransmutationState read = decode(encode(state));
		check(helper, read.entry(ALICE).latent() == 100 && read.entry(ALICE).known().equals(KNOWN), "Alice changed with Bob");
		check(helper, read.entry(BOB).latent() == 5 && read.entry(BOB).known().equals(Set.of("minecraft:coal")), "Bob's state is lost");
		helper.succeed();
	}

	private static TransmutationGrid grid(long latent, Lock lock, Set<String> known, boolean tomeRead) {
		TransmutationGrid grid = new TransmutationGrid();
		grid.setLatent(latent);
		grid.setLock(lock);
		known.forEach(grid::learn);
		grid.setTomeRead(tomeRead);
		return grid;
	}

	private static Tag encode(TransmutationState state) {
		return TransmutationState.TYPE.codec().encodeStart(NbtOps.INSTANCE, state).getOrThrow();
	}

	private static TransmutationState decode(Tag document) {
		return TransmutationState.TYPE.codec().parse(NbtOps.INSTANCE, document).getOrThrow();
	}

	private static void check(GameTestHelper helper, boolean holds, String otherwise) {
		helper.assertTrue(holds, Component.literal(otherwise));
	}
}
