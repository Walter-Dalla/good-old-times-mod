package com.goodoldtimes.forestry;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * What was bred in this world: one record for all players and dimensions, kept with the overworld's saved data
 * ({@code <world>/data/good-old-times/bee_tracker.dat}). Bees taken from hives do not count, only what an
 * apiary makes.
 *
 * <p>Saved form: {@code {queens: int, princesses: int, drones: int, species: [ids], mutations: [ids]}}. An id
 * that {@link BeeTables} does not have is dropped on load.
 */
public final class BeeTracker extends SavedData {
	private static final Codec<List<String>> IDS = Codec.STRING.listOf();
	/** The saved form of the whole record. */
	public static final Codec<BeeTracker> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.INT.fieldOf("queens").forGetter(BeeTracker::queens),
			Codec.INT.fieldOf("princesses").forGetter(BeeTracker::princesses),
			Codec.INT.fieldOf("drones").forGetter(BeeTracker::drones),
			IDS.fieldOf("species").forGetter(tracker -> List.copyOf(tracker.species)),
			IDS.fieldOf("mutations").forGetter(tracker -> List.copyOf(tracker.happened))).apply(instance, BeeTracker::new));
	/** The saved type, {@code good-old-times:bee_tracker}; no data fixer. */
	public static final SavedDataType<BeeTracker> TYPE = new SavedDataType<>(GoodOldTimes.id("bee_tracker"), BeeTracker::new, CODEC, null);

	private int queens;
	private int princesses;
	private int drones;
	/** In order, so the saved file is stable. */
	private final Set<String> species = new TreeSet<>();
	private final Set<String> happened = new TreeSet<>();

	public BeeTracker() {
	}

	private BeeTracker(int queens, int princesses, int drones, List<String> species, List<String> mutations) {
		this.queens = queens;
		this.princesses = princesses;
		this.drones = drones;
		load(species, BeeTables.SPECIES.keySet(), this.species, "species");
		load(mutations, BeeTables.MUTATIONS.stream().map(BeeTables.Mutation::id).toList(), this.happened, "mutations");
	}

	private static void load(List<String> saved, Collection<String> known, Set<String> into, String what) {
		into.addAll(saved);
		into.retainAll(known);
		if (!known.containsAll(saved)) {
			GoodOldTimes.LOGGER.warn("Bee record: unknown {} dropped from {}", what, saved);
		}
	}

	/** The record of the world {@code level} belongs to, the same in every dimension. */
	public static BeeTracker get(ServerLevel level) {
		return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	/** A princess became a queen. Only counted: it does not mark her species as seen. */
	public void registerQueen(Genome genome) {
		queens++;
		setDirty();
	}

	public void registerPrincess(Genome genome) {
		princesses++;
		registerSpecies(genome);
	}

	public void registerDrone(Genome genome) {
		drones++;
		registerSpecies(genome);
	}

	/** Both species of the bee are seen, the inactive one too. */
	private void registerSpecies(Genome genome) {
		species.add(genome.active(Genome.Gene.SPECIES));
		species.add(genome.inactive(Genome.Gene.SPECIES));
		setDirty();
	}

	/** The mutation {@code id} of {@link BeeTables#MUTATIONS} happened. */
	public void registerMutation(String id) {
		if (BeeTables.MUTATIONS.stream().noneMatch(mutation -> mutation.id().equals(id))) {
			throw new IllegalArgumentException("Unknown mutation: " + id);
		}
		happened.add(id);
		setDirty();
	}

	public int queens() {
		return queens;
	}

	public int princesses() {
		return princesses;
	}

	public int drones() {
		return drones;
	}

	/** The species seen, those that do not count for the apiarist's total included. */
	public Set<String> species() {
		return Collections.unmodifiableSet(species);
	}

	/** How many species were seen; more than the apiarist's total when some of them do not count for it. */
	public int speciesSeen() {
		return species.size();
	}

	/** How many of the species seen count for the apiarist's total. */
	public int speciesCounted() {
		return (int) species.stream().filter(id -> BeeTables.SPECIES.get(id).counted()).count();
	}

	/**
	 * The mutations the player knows. The original remembers the pair of parents and not the result, so a
	 * mutation that happened reveals every one of the same two parents, in either order.
	 */
	public Set<String> mutations() {
		Set<String> known = new TreeSet<>();
		for (BeeTables.Mutation mutation : BeeTables.MUTATIONS) {
			if (happened.contains(mutation.id())) {
				BeeTables.MUTATIONS.stream().filter(other -> other.registered() && sameParents(mutation, other)).forEach(other -> known.add(other.id()));
			}
		}
		return Collections.unmodifiableSet(known);
	}

	private static boolean sameParents(BeeTables.Mutation one, BeeTables.Mutation other) {
		return Set.of(one.a(), one.b()).equals(Set.of(other.a(), other.b()));
	}
}
