package com.goodoldtimes.forestry;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.RelayBlockEntity;
import com.goodoldtimes.ee2.energy.RelayLevel;
import com.goodoldtimes.forestry.apiculture.ApiaryRule;
import com.goodoldtimes.forestry.apiculture.ApiaryRule.Kind;
import com.goodoldtimes.forestry.apiculture.ApiaryRule.Young;
import com.goodoldtimes.forestry.apiculture.BeeRule;
import com.goodoldtimes.forestry.apiculture.BeeTables.Ee2Block;
import com.goodoldtimes.forestry.apiculture.BreedingRule;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.EffectRule;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The apiary in the world: the slots, the surroundings and the record of its {@link ApiaryRule}. It has
 * no use for MJ. Automation, on every face, puts a queen or a princess in the first slot and a drone in
 * the second, each only while it is empty, and takes from the product slots.
 * <p>
 * Besides what every machine saves: {@code BreedingTime}, {@code Throttle} and {@code Offspring} (the
 * young without a slot, as items), named as in the original; {@code Status}; {@code Biome}, the one the
 * apiary was placed in; and {@code EffectTime}, the state of the two effects ({@link EffectRule#STATE} numbers), which the original lost.
 * The clients get in the update tag the bees they draw ({@link Swarm}).
 */
public class ApiaryBlockEntity extends FactoryMachineBlockEntity {
	private static final String BREEDING_TIME_TAG = "BreedingTime";
	private static final String THROTTLE_TAG = "Throttle";
	private static final String STATUS_TAG = "Status";
	private static final String OFFSPRING_TAG = "Offspring";
	private static final String BIOME_TAG = "Biome";
	private static final String EFFECT_TIME_TAG = "EffectTime";
	private static final String SWARM_COLOUR_TAG = "swarmColour";
	private static final String SWARM_EFFECTS_TAG = "swarmEffects";
	private static final Codec<ResourceKey<Biome>> BIOME_CODEC = ResourceKey.codec(Registries.BIOME);
	private static final Codec<List<ItemStack>> OFFSPRING_CODEC = ItemStack.CODEC.listOf();

	/** Ticks of work between two puffs of dust; the end of the cycle has none. */
	private static final int DUST_TICKS = 100;
	private static final DustParticleOptions HONEY_DUST = new DustParticleOptions(0xE6BF00, 1.0F);
	private static final double DUST_DISTANCE = 0.52;
	/** The sides of {@link BreedingRule.Ee2Site}, in its order. */
	private static final Direction[] RELAY_SIDES = {Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};

	/**
	 * The bees that fly around a working apiary.
	 *
	 * @param colour the primary colour of the queen's species
	 * @param effects the kinds of the effects that run, one or two
	 */
	public record Swarm(int colour, List<String> effects) {
	}

	/** The surroundings a gametest gives the apiary in place of the real ones. */
	public record TestPlace(@Nullable Temperature temperature, @Nullable Humidity humidity, Set<String> biomes125, boolean flower) {
	}

	/** Client side: draws the bees of an apiary, every second tick. */
	private static Consumer<ApiaryBlockEntity> swarmDrawer = apiary -> {
	};

	private final ApiaryRule rule = new ApiaryRule(new Host());
	private final BreedingRule.Ee2Site ee2 = new Ee2Around();
	private int[] effectTime = new int[EffectRule.STATE];
	/** The biome at the placement; null before the first tick. */
	private @Nullable ResourceKey<Biome> biome;
	/** The bees to draw: as they are on the server, as last synced on the client. */
	private @Nullable Swarm swarm;
	private @Nullable TestPlace testPlace;

	public ApiaryBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryApiary.APIARY_ENTITY, pos, state, ApiaryRule.SLOTS, new MjBuffer(0, 0, 0, 0));
	}

	/** The kind of bee of the stack, or null when it is anything else or holds no bee. */
	private static @Nullable Kind kindOf(ItemStack stack) {
		if (!stack.has(ForestryBees.BEE)) {
			return null;
		}
		if (stack.is(ForestryBees.QUEEN)) {
			return Kind.QUEEN;
		}
		if (stack.is(ForestryBees.PRINCESS)) {
			return Kind.PRINCESS;
		}
		return stack.is(ForestryBees.DRONE) ? Kind.DRONE : null;
	}

	private static ItemStack stackOf(Kind kind, BeeData bee) {
		ItemStack stack = new ItemStack(switch (kind) {
			case QUEEN -> ForestryBees.QUEEN;
			case PRINCESS -> ForestryBees.PRINCESS;
			case DRONE -> ForestryBees.DRONE;
		});
		stack.set(ForestryBees.BEE, bee);
		return stack;
	}

	/**
	 * What a bee sees around an apiary. The game of today answers some of these questions differently in the
	 * Nether and in the End, so those two have answers of their own, those of 1.2.5: no rain in either; always
	 * night in the Nether and always day in the End; open sky everywhere in the Nether; and in the End only the
	 * light of blocks. Light and sky are those of the block above, as the apiary dims its own.
	 *
	 * @param dimension the dimension whose answers are wanted, that of the level but in a test
	 */
	public static BeeRule.World worldAround(Level level, BlockPos apiary, ResourceKey<Level> dimension, boolean rainExempt,
			@Nullable Temperature temperature, @Nullable Humidity humidity) {
		BlockPos above = apiary.above();
		boolean nether = dimension == Level.NETHER;
		boolean end = dimension == Level.END;
		return new BeeRule.World() {
			@Override
			public boolean raining() {
				return !nether && !end && level.isRaining();
			}

			@Override
			public boolean rainExempt() {
				return rainExempt;
			}

			@Override
			public boolean day() {
				return end || !nether && level.isBrightOutside();
			}

			@Override
			public int light() {
				return end ? level.getBrightness(LightLayer.BLOCK, above) : level.getRawBrightness(above, level.getSkyDarken());
			}

			@Override
			public boolean openSky() {
				return nether || level.canSeeSky(above);
			}

			@Override
			public @Nullable Temperature temperature() {
				return temperature;
			}

			@Override
			public @Nullable Humidity humidity() {
				return humidity;
			}
		};
	}

	/** The rule's slots and surroundings. */
	private final class Host extends Slots implements ApiaryRule.Host {
		@Override
		public @Nullable Kind kindAt(int slot) {
			return kindOf(getItem(slot));
		}

		@Override
		public BeeData beeAt(int slot) {
			return Objects.requireNonNull(getItem(slot).get(ForestryBees.BEE));
		}

		@Override
		public void set(int slot, Kind kind, BeeData bee) {
			setItem(slot, stackOf(kind, bee));
		}

		@Override
		public void add(int slot, String item, int count) {
			put(slot, item, count);
		}

		@Override
		public BeeRule.World world() {
			ServerLevel level = server();
			Holder<Biome> biome = placementBiome();
			return worldAround(level, worldPosition, level.dimension(), !biome.value().hasPrecipitation(), temperature(),
					testPlace == null ? ForestryBees.levelOf(ForestryBees.HUMIDITY, biome) : testPlace.humidity());
		}

		private @Nullable Temperature temperature() {
			return testPlace == null ? ForestryBees.levelOf(ForestryBees.TEMPERATURE, placementBiome()) : testPlace.temperature();
		}

		@Override
		public boolean hasFlower(Genome queen) {
			return testPlace == null ? BeeFlowers.hasFlower(server(), worldPosition, queen.flowerProvider(), queen.territory())
					: testPlace.flower();
		}

		@Override
		public void growFlower(Genome queen) {
			if (testPlace == null) {
				BeeFlowers.grow(server(), worldPosition, queen.flowerProvider(), queen.flowering(), queen.territory());
			}
		}

		@Override
		public void effect(Genome queen) {
			effectTime = BeeEffects.apply(server(), worldPosition, temperature(), queen.effect(), queen.inactive(Gene.EFFECT), queen.territory(),
					effectTime);
		}

		/** The day and the month are those of the computer. */
		@Override
		public BreedingRule.Conditions conditions() {
			LocalDate today = LocalDate.now();
			return new BreedingRule.Conditions(testPlace == null ? biomes125() : testPlace.biomes125(), today.getDayOfMonth(),
					today.getMonthValue(), ee2);
		}

		private Set<String> biomes125() {
			Holder<Biome> biome = placementBiome();
			return ForestryApiary.BIOMES_125.entrySet().stream().filter(name -> biome.is(name.getValue())).map(Map.Entry::getKey)
					.collect(Collectors.toSet());
		}

		@Override
		public BreedingRule.Rolls rolls() {
			return BeeFlowers.rolls(server().getRandom());
		}

		@Override
		public void registerQueen(Genome bee) {
			BeeTracker.get(server()).registerQueen(bee);
		}

		@Override
		public void registerPrincess(Genome bee) {
			BeeTracker.get(server()).registerPrincess(bee);
		}

		@Override
		public void registerDrone(Genome bee) {
			BeeTracker.get(server()).registerDrone(bee);
		}

		@Override
		public void registerMutation(String id) {
			BeeTracker.get(server()).registerMutation(id);
		}
	}

	/** The block below and the relays beside, those of the world also in a test. */
	private final class Ee2Around implements BreedingRule.Ee2Site {
		@Override
		public boolean below(Ee2Block block) {
			return server().getBlockState(worldPosition.below()).is(matterBlock(block));
		}

		@Override
		public boolean take(int side, int relay, int scaled) {
			BlockPos pos = worldPosition.relative(RELAY_SIDES[side]);
			return server().hasChunkAt(pos) && server().getBlockEntity(pos) instanceof RelayBlockEntity there
					&& there.relayLevel() == RelayLevel.values()[relay - 1] && there.takeScaled(scaled);
		}
	}

	/** Today's block for the one the tables name as in 1.2.5. */
	private static Block matterBlock(Ee2Block block) {
		return switch (block.meta()) {
			case 8 -> Ee2Materials.DARK_MATTER_BLOCK;
			case 9 -> Ee2Materials.RED_MATTER_BLOCK;
			default -> throw new IllegalArgumentException("no block for " + block);
		};
	}

	private ServerLevel server() {
		return (ServerLevel) Objects.requireNonNull(level);
	}

	/** The biome read at the placement; one that the game no longer has is read again. */
	private Holder<Biome> placementBiome() {
		ServerLevel server = server();
		if (biome != null) {
			Holder<Biome> saved = server.registryAccess().lookupOrThrow(Registries.BIOME).get(biome).orElse(null);
			if (saved != null) {
				return saved;
			}
		}
		Holder<Biome> here = server.getBiome(worldPosition);
		biome = here.unwrapKey().orElse(null);
		return here;
	}

	/** The rule (gametests and the menu read it). */
	public ApiaryRule rule() {
		return rule;
	}

	/** The bees to draw around the apiary, or null while none fly. */
	public @Nullable Swarm swarm() {
		return swarm;
	}

	/** For gametests: these surroundings in place of the climate, the biome and the flowers of the world; null for the real ones. Not saved. */
	public void pretend(@Nullable TestPlace place) {
		testPlace = place;
	}

	/** Client side: who draws the bees of the apiaries. */
	public static void drawSwarmsWith(Consumer<ApiaryBlockEntity> drawer) {
		swarmDrawer = drawer;
	}

	/** Client ticker: the original drew a bee on every second tick of work. */
	void clientTick() {
		if (swarm != null && Objects.requireNonNull(level).getGameTime() % 2 == 0) {
			swarmDrawer.accept(this);
		}
	}

	@Override
	protected boolean work() {
		return false;
	}

	@Override
	protected void update() {
		placementBiome();
		rule.tick();
		if (rule.worked() && rule.throttle() > 0 && rule.throttle() % DUST_TICKS == 0) {
			dust();
		}
		Swarm flying = flying();
		if (!Objects.equals(flying, swarm)) {
			swarm = flying;
			server().sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** The bees fly only while nothing is wrong, the lack of flowers included. */
	private @Nullable Swarm flying() {
		BeeData queen = getItem(ApiaryRule.QUEEN_SLOT).get(ForestryBees.BEE);
		if (!rule.worked() || rule.status() != BeeRule.Status.OK || queen == null) {
			return null;
		}
		return new Swarm(queen.species().primaryColour(), ApiaryRule.effectKinds(queen.genome()));
	}

	/** One grain out of each side of the block, at one random height and one random shift along the side. */
	private void dust() {
		RandomSource random = server().getRandom();
		double x = worldPosition.getX() + 0.5;
		double y = worldPosition.getY() + random.nextDouble() * 6.0 / 16.0;
		double z = worldPosition.getZ() + 0.5;
		double shift = random.nextDouble() * 0.6 - 0.3;
		dust(x - DUST_DISTANCE, y, z + shift);
		dust(x + DUST_DISTANCE, y, z + shift);
		dust(x + shift, y, z - DUST_DISTANCE);
		dust(x + shift, y, z + DUST_DISTANCE);
	}

	private void dust(double x, double y, double z) {
		server().sendParticles(HONEY_DUST, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
	}

	@Override
	protected int workState() {
		return Objects.hash(rule.breedingTime(), rule.throttle(), rule.status(), rule.pending(), Arrays.hashCode(effectTime), biome);
	}

	@Override
	public ForestryError error() {
		return ForestryError.of(rule.status());
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		if (slot >= ApiaryRule.PRODUCT_SLOT || !getItem(slot).isEmpty()) {
			return false;
		}
		Kind kind = kindOf(stack);
		return slot == ApiaryRule.QUEEN_SLOT ? kind == Kind.QUEEN || kind == Kind.PRINCESS : kind == Kind.DRONE;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot >= ApiaryRule.PRODUCT_SLOT;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		List<Young> pending = new ArrayList<>();
		for (ItemStack stack : input.read(OFFSPRING_TAG, OFFSPRING_CODEC).orElse(List.of())) {
			Kind kind = kindOf(stack);
			if (kind != null) {
				pending.add(new Young(kind, Objects.requireNonNull(stack.get(ForestryBees.BEE))));
			}
		}
		rule.restore(input.getIntOr(BREEDING_TIME_TAG, 0), input.getIntOr(THROTTLE_TAG, 0), status(input.getStringOr(STATUS_TAG, "")), pending);
		biome = input.read(BIOME_TAG, BIOME_CODEC).orElse(null);
		effectTime = Arrays.copyOf(input.getIntArray(EFFECT_TIME_TAG).orElseGet(() -> new int[0]), EffectRule.STATE);
		// only in the update tag
		swarm = input.getInt(SWARM_COLOUR_TAG)
				.map(colour -> new Swarm(colour, input.read(SWARM_EFFECTS_TAG, Codec.STRING.listOf()).orElse(List.of()))).orElse(null);
	}

	/** The status of that name; a name the rule does not have is a fresh apiary's. */
	private static BeeRule.Status status(String name) {
		return Arrays.stream(BeeRule.Status.values()).filter(status -> status.name().equals(name)).findFirst().orElse(BeeRule.Status.OK);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(BREEDING_TIME_TAG, rule.breedingTime());
		output.putInt(THROTTLE_TAG, rule.throttle());
		output.putString(STATUS_TAG, rule.status().name());
		output.store(OFFSPRING_TAG, OFFSPRING_CODEC, rule.pending().stream().map(young -> stackOf(young.kind(), young.bee())).toList());
		output.storeNullable(BIOME_TAG, BIOME_CODEC, biome);
		output.putIntArray(EFFECT_TIME_TAG, effectTime);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = super.getUpdateTag(registries);
		if (swarm != null) {
			tag.putInt(SWARM_COLOUR_TAG, swarm.colour());
			ListTag effects = new ListTag();
			swarm.effects().forEach(effect -> effects.add(StringTag.valueOf(effect)));
			tag.put(SWARM_EFFECTS_TAG, effects);
		}
		return tag;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return ApiaryMenu.server(containerId, inventory, this);
	}
}
