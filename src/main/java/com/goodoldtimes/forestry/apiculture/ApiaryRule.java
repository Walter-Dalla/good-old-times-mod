package com.goodoldtimes.forestry.apiculture;

import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.apiculture.BeeRule.Status;
import com.goodoldtimes.forestry.apiculture.BeeTables.Effect;
import com.goodoldtimes.forestry.apiculture.BeeTables.Product;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Conditions;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Rolls;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The apiary: a princess and a drone become a queen, the queen works in cycles that make products and grow flowers,
 * ages with each one and dies leaving a princess and drones. It uses no energy.
 */
public final class ApiaryRule {
	/** The slot of the queen or the princess. */
	public static final int QUEEN_SLOT = 0;
	public static final int DRONE_SLOT = 1;
	/** The first of the product slots, which go up to the last one. */
	public static final int PRODUCT_SLOT = 2;
	public static final int SLOTS = 11;
	/** Ticks a princess and a drone take to become a queen. */
	public static final int BREEDING_TICKS = 100;
	/** Ticks of work in one cycle. */
	public static final int CYCLE_TICKS = 550;

	/** The three bee items. */
	public enum Kind {
		QUEEN, PRINCESS, DRONE
	}

	/** A bee that was born, or came back, and still has no slot. */
	public record Young(Kind kind, BeeData bee) {
	}

	/** The slots and the world of one apiary. */
	public interface Host {
		/** The id of the item in the slot, or null when it is empty. */
		String itemAt(int slot);

		int countAt(int slot);

		/** The stack limit of the item in the slot. */
		int maxAt(int slot);

		/** The kind of bee in the slot, or null when it is empty or holds anything else. */
		Kind kindAt(int slot);

		/** The bee in a slot where {@link #kindAt} is not null. */
		BeeData beeAt(int slot);

		/** Puts one bee in the slot, in place of what is there. */
		void set(int slot, Kind kind, BeeData bee);

		/** Takes {@code count} items out of the slot. */
		void remove(int slot, int count);

		/** Puts items in a slot that is empty or holds the same item, with room for them. */
		void add(int slot, String item, int count);

		BeeRule.World world();

		/** Whether there is a flower of this bee around. */
		boolean hasFlower(Genome queen);

		/** The bee's try at growing flowers around, at the end of a cycle. */
		void growFlower(Genome queen);

		/** One tick of the effects of this bee. */
		void effect(Genome queen);

		Conditions conditions();

		Rolls rolls();

		void registerQueen(Genome bee);

		void registerPrincess(Genome bee);

		void registerDrone(Genome bee);

		void registerMutation(String id);
	}

	private final Host host;
	private int breedingTime;
	private int throttle;
	private Status status = Status.OK;
	/** The young without a slot. The last one is the next to get one. */
	private final List<Young> pending = new ArrayList<>();
	private boolean worked;

	public ApiaryRule(Host host) {
		this.host = host;
	}

	/** One tick. */
	public void tick() {
		worked = false;
		if (!pending.isEmpty()) {
			placePending();
			return;
		}
		switch (host.kindAt(QUEEN_SLOT)) {
			case PRINCESS -> breed();
			case QUEEN -> live(host.beeAt(QUEEN_SLOT));
			case null, default -> status = Status.NO_QUEEN;
		}
	}

	private void placePending() {
		if (place(pending.getLast())) {
			pending.removeLast();
			status = Status.OK;
		} else {
			status = Status.NO_SPACE;
		}
	}

	private void breed() {
		if (host.kindAt(DRONE_SLOT) != Kind.DRONE) {
			status = Status.NO_DRONE;
			breedingTime = 0;
			return;
		}
		status = Status.OK;
		breedingTime++;
		if (breedingTime >= BREEDING_TICKS) {
			BeeData princess = host.beeAt(QUEEN_SLOT);
			Genome mate = host.beeAt(DRONE_SLOT).genome();
			host.set(QUEEN_SLOT, Kind.QUEEN, new BeeData(princess.genome(), Optional.of(mate), princess.health(), princess.analyzed()));
			host.registerQueen(princess.genome());
			host.remove(DRONE_SLOT, 1);
			breedingTime = 0;
		}
	}

	private void live(BeeData queen) {
		if (!BeeRule.alive(queen.health())) {
			die(queen);
			status = Status.OK;
			return;
		}
		Genome genome = queen.genome();
		Status stopped = BeeRule.working(genome, host.world());
		if (stopped != Status.OK) {
			status = stopped;
			return;
		}
		worked = true;
		// the lack of flowers is only looked at again at the end of a cycle
		if (status != Status.NO_FLOWER) {
			status = Status.OK;
		}
		host.effect(genome);
		throttle++;
		if (throttle >= CYCLE_TICKS) {
			throttle = 0;
			endCycle(queen);
		}
	}

	private void endCycle(BeeData queen) {
		Genome genome = queen.genome();
		if (!host.hasFlower(genome)) {
			status = Status.NO_FLOWER;
			return;
		}
		status = Status.OK;
		Temperature temperature = host.world().temperature();
		Humidity humidity = host.world().humidity();
		for (Product product : BeeRule.produce(genome, BeeRule.jubilant(genome.species(), temperature, humidity),
				BeeRule.jubilant(genome.inactive(Gene.SPECIES), temperature, humidity), host.rolls())) {
			addProduct(product.item(), product.count());
		}
		host.growFlower(genome);
		host.set(QUEEN_SLOT, Kind.QUEEN, new BeeData(genome, queen.mate(), BeeRule.age(queen.health()), queen.analyzed()));
	}

	/** A mated queen leaves her young; one that never mated goes back to being a princess, still without life. */
	private void die(BeeData queen) {
		host.remove(QUEEN_SLOT, 1);
		if (queen.mate().isEmpty()) {
			pending.add(new Young(Kind.PRINCESS, queen));
			return;
		}
		Genome mate = queen.mate().get();
		Conditions at = host.conditions();
		List<Young> born = new ArrayList<>();
		Genome princess = BreedingRule.princess(queen.genome(), mate, at, host.rolls(), host::registerMutation);
		host.registerPrincess(princess);
		born.add(new Young(Kind.PRINCESS, BeeData.fresh(princess)));
		for (Genome drone : BreedingRule.drones(queen.genome(), mate, at, host.rolls(), host::registerMutation)) {
			host.registerDrone(drone);
			born.add(new Young(Kind.DRONE, BeeData.fresh(drone)));
		}
		// the last one born gets the first slot, so the princess is the first to be left without one
		for (Young young : born.reversed()) {
			if (!place(young)) {
				pending.add(young);
			}
		}
	}

	/** Bees do not stack: each needs an empty product slot. */
	private boolean place(Young young) {
		for (int slot = PRODUCT_SLOT; slot < SLOTS; slot++) {
			if (host.itemAt(slot) == null) {
				host.set(slot, young.kind(), young.bee());
				return true;
			}
		}
		return false;
	}

	/** Goes whole into the first slot that takes any of it; what does not fit there is lost. */
	private void addProduct(String item, int count) {
		for (int slot = PRODUCT_SLOT; slot < SLOTS; slot++) {
			if (host.itemAt(slot) == null) {
				host.add(slot, item, count);
				return;
			}
			int space = host.maxAt(slot) - host.countAt(slot);
			if (item.equals(host.itemAt(slot)) && space > 0) {
				host.add(slot, item, Math.min(space, count));
				return;
			}
		}
	}

	/** Ticks the princess and the drone have been together. */
	public int breedingTime() {
		return breedingTime;
	}

	/** Ticks of work in the present cycle. */
	public int throttle() {
		return throttle;
	}

	/** Why the apiary does nothing, or {@link Status#OK}. */
	public Status status() {
		return status;
	}

	/** The young without a slot; the last one is the next to get one. */
	public List<Young> pending() {
		return List.copyOf(pending);
	}

	/** Whether the last tick was one of a queen's work, with or without flowers. Not saved. */
	public boolean worked() {
		return worked;
	}

	/** What the life bar shows: the health of the queen, or how long the princess has been with the drone. */
	public int life() {
		return switch (host.kindAt(QUEEN_SLOT)) {
			case QUEEN -> host.beeAt(QUEEN_SLOT).health();
			case PRINCESS -> breedingTime;
			case null, default -> 0;
		};
	}

	/** The value of {@link #life} that fills the bar; 0 when there is none to show. */
	public int maxLife() {
		return switch (host.kindAt(QUEEN_SLOT)) {
			case QUEEN -> BeeRule.maxHealth(host.beeAt(QUEEN_SLOT).genome());
			case PRINCESS -> BREEDING_TICKS;
			case null, default -> 0;
		};
	}

	/** Goes on from saved values. */
	public void restore(int breedingTime, int throttle, Status status, List<Young> pending) {
		this.breedingTime = breedingTime;
		this.throttle = throttle;
		this.status = status;
		this.pending.clear();
		this.pending.addAll(pending);
	}

	/** The kinds of the effects that run for this bee: the active one and, when both may combine, the inactive one. */
	public static List<String> effectKinds(Genome genome) {
		Effect active = effect(genome.active(Gene.EFFECT));
		Effect inactive = effect(genome.inactive(Gene.EFFECT));
		return active.combinable() && inactive.combinable() ? List.of(active.kind(), inactive.kind()) : List.of(active.kind());
	}

	private static Effect effect(String allele) {
		return (Effect) BeeTables.ALLELES.get(allele).value();
	}
}
