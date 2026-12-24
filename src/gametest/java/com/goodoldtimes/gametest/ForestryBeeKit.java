package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import com.goodoldtimes.forestry.ApiaryBlockEntity;
import com.goodoldtimes.forestry.ApiaryBlockEntity.TestPlace;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.ForestryApiary;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.apiculture.ApiaryRule;
import com.goodoldtimes.forestry.apiculture.BeeRule;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.goodoldtimes.forestry.apiculture.Genome.Pair;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/** What the gametests of Forestry's bees share. Positions are relative to the test. */
final class ForestryBeeKit {
	static final BlockPos APIARY = new BlockPos(4, 2, 4);
	/** Ticks the light engine is given to follow the blocks placed. */
	static final int LIGHT_TICKS = 10;
	/** The climate of most species, with flowers and in no biome of 1.2.5. */
	static final TestPlace MILD = new TestPlace(Temperature.NORMAL, Humidity.NORMAL, Set.of(), true);

	private ForestryBeeKit() {
	}

	/** Places an empty apiary with these surroundings, null for the real ones. */
	static ApiaryBlockEntity apiary(GameTestHelper helper, TestPlace place) {
		return apiary(helper, APIARY, place);
	}

	static ApiaryBlockEntity apiary(GameTestHelper helper, BlockPos pos, TestPlace place) {
		helper.setBlock(pos, ForestryApiary.APIARY);
		ApiaryBlockEntity apiary = helper.getBlockEntity(pos, ApiaryBlockEntity.class);
		apiary.pretend(place);
		return apiary;
	}

	/** An empty apiary placed in this biome, which it keeps: the test is back in the desert of the test world when this returns or fails. */
	static ApiaryBlockEntity apiaryIn(GameTestHelper helper, ResourceKey<Biome> biome) {
		helper.setBiome(biome);
		try {
			check(helper, helper.getLevel().getBiome(helper.absolutePos(APIARY)).is(biome), "biome not set to " + biome.identifier());
			helper.setBlock(APIARY, Blocks.AIR);
			ApiaryBlockEntity apiary = apiary(helper, null);
			// the first tick reads the biome
			ticks(helper, apiary, 1);
			return apiary;
		} finally {
			helper.setBiome(Biomes.DESERT);
		}
	}

	/** Runs at noon in clear weather and puts the clock and the rain back: the tests beside this one share them. */
	static void atNoon(GameTestHelper helper, Runnable action) {
		ServerLevel level = helper.getLevel();
		Holder<WorldClock> clock = level.dimensionType().defaultClock().orElseThrow();
		long before = level.clockManager().getInstance(clock).totalTicks();
		float rain = level.getRainLevel(1.0F);
		level.clockManager().moveToTimeMarker(clock, ClockTimeMarkers.NOON);
		level.setRainLevel(0.0F);
		refreshSky(level);
		try {
			action.run();
		} finally {
			level.clockManager().setTotalTicks(clock, before);
			level.setRainLevel(rain);
			refreshSky(level);
		}
	}

	/** The level would otherwise work out the darkness of the sky only on its next tick. */
	private static void refreshSky(ServerLevel level) {
		level.environmentAttributes().invalidateTickCache();
		level.updateSkyBrightness();
	}

	/** The genes of a pure bee, but for one gene with this allele on both sides. */
	static Genome with(Genome genome, Gene gene, String allele) {
		List<Pair> pairs = new ArrayList<>(genome.pairs());
		pairs.set(gene.ordinal(), new Pair(allele, allele));
		return new Genome(pairs);
	}

	/** A bee that neither the weather, nor the night, nor a roof stops: only the climate does. */
	static Genome hardy(String species) {
		return with(with(with(Genome.template(species), Gene.NOCTURNAL, "bool_true"), Gene.TOLERANT_FLYER, "bool_true"),
				Gene.CAVE_DWELLING, "bool_true");
	}

	static ItemStack bee(Item kind, Genome genome) {
		return ForestryBees.stack(kind, genome);
	}

	/** A queen with this mate (null for none) and this much life left. */
	static ItemStack queen(Genome genome, Genome mate, int health) {
		ItemStack queen = new ItemStack(ForestryBees.QUEEN);
		queen.set(ForestryBees.BEE, new BeeData(genome, Optional.ofNullable(mate), health, false));
		return queen;
	}

	/** Runs the apiary's own ticker that many times at once. */
	static void ticks(GameTestHelper helper, ApiaryBlockEntity apiary, int ticks) {
		ServerLevel level = helper.getLevel();
		BlockState state = apiary.getBlockState();
		@SuppressWarnings("unchecked")
		BlockEntityTicker<BlockEntity> ticker = (BlockEntityTicker<BlockEntity>) state.getTicker(level, apiary.getType());
		for (int tick = 0; tick < ticks; tick++) {
			Objects.requireNonNull(ticker).tick(level, apiary.getBlockPos(), state, apiary);
		}
	}

	/** A new block entity with what the apiary saves, in the same surroundings. */
	static ApiaryBlockEntity reloaded(GameTestHelper helper, ApiaryBlockEntity apiary, TestPlace place) {
		return loaded(helper, apiary, saved(helper, apiary), place);
	}

	/** Loads what the apiary saves, after this change, into the same apiary. */
	static void edit(GameTestHelper helper, ApiaryBlockEntity apiary, Consumer<CompoundTag> change) {
		CompoundTag tag = saved(helper, apiary);
		change.accept(tag);
		apiary.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
	}

	/** The saved state of the two effects. */
	static int[] effects(GameTestHelper helper, ApiaryBlockEntity apiary) {
		return saved(helper, apiary).getIntArray("EffectTime").orElseThrow();
	}

	/** How many items lie in the product slots. */
	static int products(ApiaryBlockEntity apiary) {
		return IntStream.range(ApiaryRule.PRODUCT_SLOT, ApiaryRule.SLOTS).map(slot -> apiary.getItem(slot).getCount()).sum();
	}

	/** How many of this item lie in the product slots. */
	static int products(ApiaryBlockEntity apiary, Item item) {
		return IntStream.range(ApiaryRule.PRODUCT_SLOT, ApiaryRule.SLOTS).mapToObj(apiary::getItem).filter(stack -> stack.is(item))
				.mapToInt(ItemStack::getCount).sum();
	}

	/** Puts this in every product slot. */
	static void fillProducts(ApiaryBlockEntity apiary, ItemStack stack) {
		for (int slot = ApiaryRule.PRODUCT_SLOT; slot < ApiaryRule.SLOTS; slot++) {
			apiary.setItem(slot, stack.copy());
		}
	}

	/** The bee in the slot, null when there is none. */
	static BeeData beeIn(ApiaryBlockEntity apiary, int slot) {
		return apiary.getItem(slot).get(ForestryBees.BEE);
	}

	/** What the apiary saves. */
	static CompoundTag saved(GameTestHelper helper, ApiaryBlockEntity apiary) {
		return apiary.saveWithFullMetadata(helper.getLevel().registryAccess());
	}

	/** A new block entity at the place of the apiary, loaded from {@code tag}. */
	static ApiaryBlockEntity loaded(GameTestHelper helper, ApiaryBlockEntity apiary, CompoundTag tag, TestPlace place) {
		BlockEntity loaded = BlockEntity.loadStatic(apiary.getBlockPos(), apiary.getBlockState(), tag, helper.getLevel().registryAccess());
		if (!(loaded instanceof ApiaryBlockEntity same)) {
			throw helper.assertionException(Component.literal("loaded " + loaded));
		}
		same.setLevel(helper.getLevel());
		same.pretend(place);
		return same;
	}

	static void checkStatus(GameTestHelper helper, ApiaryBlockEntity apiary, BeeRule.Status status) {
		check(helper, apiary.rule().status() == status, "status " + apiary.rule().status() + ", not " + status);
	}

	static void checkSlot(GameTestHelper helper, ApiaryBlockEntity apiary, int slot, Item item, int count) {
		ItemStack there = apiary.getItem(slot);
		check(helper, there.is(item) && there.getCount() == count, "slot " + slot + " holds " + there);
	}

	static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
