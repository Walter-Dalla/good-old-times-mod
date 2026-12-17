package com.goodoldtimes.portalgun.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.goodoldtimes.portalgun.rule.TurretRule.Kind;

/**
 * A turret's tick, with no game class: opening, firing, searching, closing, burning, drowning, the
 * song and what it says. The spec is the sections "Ciclo", "Fim", "Canção" and "Vozes" of
 * {@code docs/modpack/portal-gun-torretas.md}.
 */
public final class TurretCycle {
	/** The retraction of an open turret; 0 = closed. It moves one step a tick. */
	public static final int OPEN = 10;
	/** Ticks between two pairs of bullets. */
	public static final int FIRE_PERIOD = 2;
	/** A turret that fires with no target does so past this retraction. */
	public static final int WILD_FIRE_PAST = 4;
	/** Ticks of the search for a lost target. */
	public static final int SEARCH = 120;
	/** Ticks of each look of the search. */
	public static final int LOOK = 20;
	/** A turret with company speaks 1 tick in this many. */
	public static final int COMPANY_CHANCE = 600;
	/** A faulty turret that would fire speaks 1 tick in this many. */
	public static final int DRY_FIRE_CHANCE = 61;
	/** A turret that bounces speaks 1 bounce in this many. */
	public static final int BOUNCE_VOICE_CHANCE = 4;
	/** Other turrets a singing turret must see, and how many of those must be ready: exactly this many. */
	public static final int CHOIR = 3;
	/** Ticks the choir stands ready before the song. */
	public static final int SONG_DELAY = 40;
	/** The count of ready ticks after which the song's count starts over. */
	public static final int SONG_PERIOD = 2400;
	/** The count of ready ticks from which the arms stay closed until the song starts over. */
	public static final int ARMS_REST = 1990;
	/** While singing, the arms pick a new opening 1 tick in this many. */
	public static final int ARMS_CHANCE = 15;
	/** Ticks after a turret's bullet hit it during which another hit says nothing. */
	public static final int FRIENDLY_FIRE_TICKS = 60;
	/** The burning tick a turret speaks at. */
	public static final int BURN_VOICE = 5;
	/** Burning ticks before the explosion. */
	public static final int BURN_FUSE = 30;
	/** A turret with less air than this starts to drown, and does not recover. */
	public static final int DROWN_AIR = 40;
	/** Ticks from the drowning voice to the end. */
	public static final int DROWN = 40;
	/** A turret on the ground that moves faster than this, x and z added, falls over. */
	public static final double KNOCK_SPEED = 0.15;
	/** How much a turret's box grows sideways, besides its speed, to touch another turret. */
	public static final double TOUCH_MARGIN = 0.05;
	/** A longer fall than this, in blocks, hurts a turret that is not bouncy. */
	public static final float SAFE_FALL = 1.05F;
	/** Fewest bounces of a turret given cyan dye. */
	public static final int MIN_BOUNCES = 4;
	/** How many different counts of bounces there are. */
	public static final int BOUNCE_ROLLS = 6;

	/** The looks of the search, from the body's yaw; the first {@link #LOOK} ticks hold still. */
	private static final Head[] LOOKS = {
			Head.STAY, new Head.FromBody(-15F, 10F), new Head.FromBody(20F, -15F), new Head.FromBody(15F, 10F),
			new Head.FromBody(-20F, -20F), Head.REST, Head.STAY};

	private TurretCycle() {
	}

	/** What a turret does in a tick, besides speaking. */
	public enum Event {
		/** The sound of opening. */
		OPEN_SOUND,
		/** The sound of closing. */
		CLOSE_SOUND,
		/** Two bullets leave, from the barrels {@link BulletRule#pair} names for {@link Step#shot}. */
		FIRE,
		/** The fuse is over: it explodes and is gone, with no item. */
		EXPLODE,
		/** It drowned: it is gone, with no item. */
		DROWNED,
		/** The song starts. */
		START_SONG,
		/** The song stops. */
		STOP_SONG
	}

	/** When a turret speaks; {@link #voice} says what, if anything. */
	public enum Moment {
		/** The target is back during the search. */
		FOUND,
		/** The target is gone and the search starts. */
		LOST,
		/** It starts to close. */
		RETIRE,
		/** It starts to open for a target. */
		DEPLOY,
		/** It starts to open in someone's hold. */
		PICKUP,
		/** It is idle with company. */
		AROUND,
		/** Another turret's bullet hit it. */
		SHOT_AT,
		/** A launch plate threw it. */
		LAUNCHED,
		/** It bounced off something. */
		BOUNCE,
		/** It has been burning for {@link #BURN_VOICE} ticks. */
		ON_FIRE,
		/** It starts to drown. */
		DROWNING,
		/** The first damage it takes, or its fall. */
		DISABLED,
		/** It was just placed, or loaded. */
		INTRO,
		/** A singing turret that does not sing has company. */
		CHATTER,
		/** A faulty turret would fire. */
		DRY_FIRE
	}

	/** What the head does in a tick, through {@link TurretRule#aim}. */
	public sealed interface Head {
		/** It stays as it is. */
		Head STAY = new Stay();
		/** It turns to the target, {@link TurretRule#towards}. */
		Head TARGET = new AtTarget();
		/** It turns back in line with the body. */
		Head REST = new FromBody(0F, 0F);

		record Stay() implements Head {
		}

		record AtTarget() implements Head {
		}

		/** It turns to the body's yaw plus {@code yaw}, and to {@code pitch} (negative = up). */
		record FromBody(float yaw, float pitch) implements Head {
		}
	}

	/**
	 * A turret's state. None of it is saved.
	 *
	 * @param retraction  0 closed … {@link #OPEN}; at 0 the head is in line with the body
	 * @param hasTarget   it has, or still searches for, a target
	 * @param idle        closed with nothing to do
	 * @param searching   a search is going on or was cut short
	 * @param searchTime  ticks of the search
	 * @param engaged     it has fired since it last lost a target, closed or was held: a target found now is no surprise
	 * @param reload      ticks until it may fire
	 * @param shots       pairs fired, counted modulo 2
	 * @param friendly    ticks left of the friendly-fire timer
	 * @param thrown      a launch plate threw it and it has not said so yet
	 * @param burnTime    ticks of burning
	 * @param drownTime   ticks of drowning
	 * @param singing     it is in a ready choir
	 * @param singTime    ticks in a ready choir
	 * @param armsTo      the retraction a singing turret's arms go to
	 */
	public record State(int retraction, boolean hasTarget, boolean idle, boolean searching, int searchTime, boolean engaged, int reload, int shots,
			int friendly, boolean thrown, int burnTime, int drownTime, boolean singing, int singTime, int armsTo) {
		/** A turret just placed or loaded. */
		public static final State NEW = new State(0, false, false, false, 0, false, 0, 0, 0, false, 0, 0, false, 0, 0);

		/** Another turret's bullet hit it: the friendly-fire timer starts, unless it is running. */
		public State shotAt() {
			return new State(retraction, hasTarget, idle, searching, searchTime, engaged, reload, shots,
					friendly > 0 ? friendly : FRIENDLY_FIRE_TICKS, thrown, burnTime, drownTime, singing, singTime, armsTo);
		}

		/** A launch plate threw it. */
		public State launched() {
			return new State(retraction, hasTarget, idle, searching, searchTime, engaged, reload, shots, friendly, true, burnTime, drownTime,
					singing, singTime, armsTo);
		}
	}

	/**
	 * Uniform rolls of a tick; a 0 wins.
	 *
	 * @param company 0 … {@link #COMPANY_CHANCE} - 1
	 * @param dryFire 0 … {@link #DRY_FIRE_CHANCE} - 1
	 * @param arms    0 … {@link #ARMS_CHANCE} - 1
	 * @param armsTo  0 … {@link #OPEN}: the opening the arms pick
	 */
	public record Rolls(int company, int dryFire, int arms, int armsTo) {
	}

	/**
	 * What a turret's tick depends on.
	 *
	 * @param target  it has a target, looked for every {@link TurretRule#SCAN_PERIOD} ticks; a held turret forgets its target
	 * @param company something it attacks is in sight, with no cone, within {@link TurretRule#NEAR};
	 *                for a singing turret, within {@link TurretRule#RANGE}
	 * @param choir   {@link #sings}, read every {@link TurretRule#SCAN_PERIOD} ticks; singing turrets only
	 * @param held    a player holds it with the gun
	 * @param bouncy  it was given cyan dye; the caller puts its fire out every tick
	 * @param burning it is on fire
	 * @param air     its air supply
	 * @param dead    it has no health left
	 */
	public record Inputs(Kind kind, boolean target, boolean company, boolean choir, boolean held, boolean bouncy, boolean burning,
			int air, boolean dead, Rolls rolls) {
	}

	/**
	 * What a turret's tick does.
	 *
	 * @param voices the moments to speak at; {@link #voice} may have nothing to say for this kind
	 * @param shot   the shot number of a {@link Event#FIRE}
	 */
	public record Step(State next, List<Event> events, List<Moment> voices, Head head, int shot) {
	}

	/** One tick of a turret. Only one of drowning, bouncing, burning and the usual cycle goes on at a time, in this order. */
	public static Step step(State state, Inputs inputs) {
		return new Tick(state, inputs).run();
	}

	/** Whether a singing turret is ready: it sees exactly three other live turrets, of any kind, within {@link TurretRule#NEAR}. */
	public static boolean ready(int turretsSeen) {
		return turretsSeen == CHOIR;
	}

	/**
	 * Whether a singing turret sings: a player is near and exactly three of the turrets it sees within
	 * {@link TurretRule#NEAR} are ready. Only singing turrets are ever ready; its own readiness is not asked.
	 *
	 * @param playerDistance to the nearest player, infinite when there is none
	 */
	public static boolean sings(int readySeen, double playerDistance) {
		return readySeen == CHOIR && playerDistance < TurretRule.SERENADE_RANGE;
	}

	/** Whether a turret falls over by its own movement. */
	public static boolean fallsOver(double vx, double vz, boolean onGround, boolean held, boolean bouncy) {
		return Math.abs(vx) + Math.abs(vz) > KNOCK_SPEED && onGround && !held && !bouncy;
	}

	/** Bounces of a turret given cyan dye before it dies; {@code roll} uniform in 0 … {@link #BOUNCE_ROLLS} - 1. */
	public static int bounces(int roll) {
		return MIN_BOUNCES + roll;
	}

	/** The sound event a turret speaks with, its name after {@code portalgun.}, or empty when it says nothing. */
	public static Optional<String> voice(Kind kind, Moment moment) {
		return Optional.ofNullable(switch (kind) {
			case GUARD -> switch (moment) {
				case FOUND -> "turret_voice_active";
				case LOST -> "turret_voice_search";
				case RETIRE -> "turret_voice_retire";
				case DEPLOY -> "turret_voice_deploy";
				case PICKUP -> "turret_voice_pickup";
				case AROUND -> "turret_voice_autosearch";
				case SHOT_AT -> "turret_voice_shotat";
				case LAUNCHED, BOUNCE -> "turret_voice_launched";
				case ON_FIRE -> "turret_voice_onfire";
				case DROWNING -> "turret_voice_drowning";
				case DISABLED -> "turret_voice_disabled";
				case INTRO, CHATTER, DRY_FIRE -> null;
			};
			case FAULTY -> switch (moment) {
				case FOUND -> "faulty_voice_found";
				case LOST -> "faulty_voice_lost";
				case RETIRE -> "faulty_voice_retire";
				case DEPLOY -> "faulty_voice_deploy";
				case PICKUP -> "faulty_voice_pickup";
				case AROUND -> "faulty_voice_around";
				case INTRO -> "faulty_voice_intro";
				case DRY_FIRE -> "faulty_voice_dryfire";
				case BOUNCE -> "turret_voice_launched";
				case SHOT_AT, LAUNCHED, ON_FIRE, DROWNING, DISABLED, CHATTER -> null;
			};
			case SINGING -> switch (moment) {
				case INTRO -> "singing_voice_intro";
				case CHATTER -> "singing_voice_chatter";
				case DISABLED -> "singing_voice_death";
				case BOUNCE -> "turret_voice_launched";
				case ON_FIRE -> "turret_voice_onfire";
				case DROWNING -> "turret_voice_drowning";
				case FOUND, LOST, RETIRE, DEPLOY, PICKUP, AROUND, SHOT_AT, LAUNCHED, DRY_FIRE -> null;
			};
		});
	}

	/** One tick at work: the fields of {@link State}, changed in place. */
	private static final class Tick {
		private final Inputs in;
		private final List<Event> events = new ArrayList<>();
		private final List<Moment> voices = new ArrayList<>();
		private Head head = Head.STAY;
		private int shot;

		private int retraction;
		private boolean hasTarget;
		private boolean idle;
		private boolean searching;
		private int searchTime;
		private boolean engaged;
		private int reload;
		private int shots;
		private int friendly;
		private boolean thrown;
		private int burnTime;
		private int drownTime;
		private boolean singing;
		private int singTime;
		private int armsTo;

		Tick(State state, Inputs in) {
			this.in = in;
			retraction = state.retraction();
			hasTarget = state.hasTarget();
			idle = state.idle();
			searching = state.searching();
			searchTime = state.searchTime();
			engaged = state.engaged();
			reload = state.reload();
			shots = state.shots();
			friendly = state.friendly();
			thrown = state.thrown();
			burnTime = state.burnTime();
			drownTime = state.drownTime();
			singing = state.singing();
			singTime = state.singTime();
			armsTo = state.armsTo();
		}

		Step run() {
			if (reload > 0) {
				reload--;
			}
			boolean drowning = drownTime > 0 || in.air() < DROWN_AIR;
			if (!in.dead()) {
				if (drowning) {
					drown();
				} else if (in.bouncy()) {
					burnTime = 0;
				} else if (in.burning()) {
					burn();
				} else {
					burnTime = 0;
					if (in.kind() == Kind.SINGING) {
						sing();
					} else {
						watch();
					}
				}
			}
			if ((in.dead() || in.bouncy() && !in.held()) && in.kind() == Kind.GUARD && !drowning) {
				fireWildly();
			}
			State next = new State(retraction, hasTarget, idle, searching, searchTime, engaged, reload, shots, friendly, thrown, burnTime,
					drownTime, singing, singTime, armsTo);
			return new Step(next, List.copyOf(events), List.copyOf(voices), head, shot);
		}

		private void drown() {
			if (drownTime == 0) {
				voices.add(Moment.DROWNING);
			}
			if (++drownTime > DROWN) {
				events.add(Event.DROWNED);
			}
		}

		private void burn() {
			if (burnTime == BURN_VOICE) {
				voices.add(Moment.ON_FIRE);
			}
			if (burnTime >= BURN_FUSE) {
				events.add(Event.EXPLODE);
			}
			burnTime++;
		}

		private void sing() {
			if (in.choir()) {
				singing = true;
				singTime++;
				if (singTime == SONG_DELAY + 1) {
					events.add(Event.START_SONG);
				}
				if (singTime > SONG_DELAY && singTime < ARMS_REST && in.rolls().arms() == 0) {
					armsTo = in.rolls().armsTo();
				}
				if (singTime == ARMS_REST + 1) {
					armsTo = 0;
				}
				if (singTime > SONG_PERIOD) {
					singTime = 0;
				}
			} else {
				if (singing) {
					events.add(Event.STOP_SONG);
					singing = false;
					singTime = 0;
					armsTo = 0;
				}
				if (in.company() && in.rolls().company() == 0) {
					voices.add(Moment.CHATTER);
				}
			}
			retraction += Integer.signum(armsTo - retraction);
		}

		/** The cycle of a guard and a faulty turret. */
		private void watch() {
			if (in.kind() == Kind.GUARD) {
				if (friendly > 0) {
					if (friendly == FRIENDLY_FIRE_TICKS) {
						voices.add(Moment.SHOT_AT);
					}
					friendly--;
				}
				if (thrown) {
					thrown = false;
					voices.add(Moment.LAUNCHED);
				}
			}
			if (in.held()) {
				hasTarget = false;
				idle = false;
				engaged = false;
				if (retraction < OPEN) {
					open(Moment.PICKUP);
				} else {
					search();
				}
				return;
			}
			if (in.company() && idle && in.rolls().company() == 0) {
				voices.add(Moment.AROUND);
			}
			if (in.target()) {
				engage();
			} else if (hasTarget) {
				engaged = false;
				if (retraction < OPEN) {
					open(null);
				}
				search();
			} else {
				close();
			}
		}

		private void engage() {
			if (hasTarget && searching && !engaged && retraction == OPEN) {
				voices.add(Moment.FOUND);
			}
			if (retraction < OPEN) {
				open(Moment.DEPLOY);
			} else {
				searching = false;
				searchTime = 0;
				head = Head.TARGET;
				if (in.kind() == Kind.GUARD) {
					fire();
				} else if (in.rolls().dryFire() == 0) {
					voices.add(Moment.DRY_FIRE);
				}
			}
			hasTarget = true;
		}

		/** One step open; the first one is heard. */
		private void open(Moment moment) {
			if (retraction == 0) {
				events.add(Event.OPEN_SOUND);
				if (moment != null) {
					voices.add(moment);
				}
			}
			idle = false;
			retraction++;
		}

		private void close() {
			if (retraction == OPEN) {
				events.add(Event.CLOSE_SOUND);
				voices.add(Moment.RETIRE);
			}
			if (retraction > 0) {
				retraction--;
			}
			if (retraction == 0) {
				idle = true;
				engaged = false;
			}
			head = Head.REST;
		}

		private void search() {
			if (searchTime == 0 && !in.held()) {
				voices.add(Moment.LOST);
			}
			searching = true;
			searchTime++;
			if (in.held() && searchTime / LOOK == 5) {
				// In someone's hold the search never ends: instead of the last look, the first again.
				searchTime = LOOK;
			}
			head = LOOKS[searchTime / LOOK];
			if (searchTime >= SEARCH) {
				searching = false;
				searchTime = 0;
				hasTarget = false;
			}
		}

		private void fire() {
			engaged = true;
			if (reload == 0) {
				events.add(Event.FIRE);
				shot = shots;
				shots = (shots + 1) % 2;
				reload = FIRE_PERIOD;
			}
		}

		/** A guard that is bouncing or dying opens and fires at nothing. */
		private void fireWildly() {
			if (retraction == 0) {
				events.add(Event.OPEN_SOUND);
			}
			retraction++;
			if (retraction > WILD_FIRE_PAST) {
				fire();
			}
			retraction = Math.min(retraction, OPEN);
		}
	}
}
