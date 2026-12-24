package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.goodoldtimes.forestry.ApiaryBlockEntity;
import com.goodoldtimes.forestry.ApiaryBlockEntity.TestPlace;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.ForestryApiary;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.apiculture.BeeRule;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.goodoldtimes.forestry.apiculture.Genome.Pair;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;

/** What the gametests of Forestry's bees share. Positions are relative to the test. */
final class ForestryBeeKit {
	static final BlockPos APIARY = new BlockPos(4, 2, 4);
	/** Ticks the light engine is given to follow the blocks placed. */
	static final int LIGHT_TICKS = 10;
	/** The climate of most species, with flowers and in no biome of 1.2.5. */
	static final TestPlace MILD = new TestPlace(Temperature.NORMAL, Humidity.NORMAL, Set.of(), true);

	private ForestryBeeKit() {
	}

	/** Places an empty apiary with these surroundings. */
	static ApiaryBlockEntity apiary(GameTestHelper helper, TestPlace place) {
		helper.setBlock(APIARY, ForestryApiary.APIARY);
		ApiaryBlockEntity apiary = helper.getBlockEntity(APIARY, ApiaryBlockEntity.class);
		apiary.pretend(place);
		return apiary;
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
