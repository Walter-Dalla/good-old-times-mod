package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.goodoldtimes.buildcraft.FactoryMachine;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.BeeTracker;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.apiculture.Genome;

import io.netty.buffer.Unpooled;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the wild bee hives, the bee component and the record of what was bred. */
public class ForestryHiveGameTests {
	private static final BlockPos HIVE = new BlockPos(2, 2, 2);

	/** The End hive has one row, so it always gives one princess and one drone. */
	@GameTest
	public void scoopHarvestsAPrincessAndADrone(GameTestHelper helper) {
		ItemStack scoop = breakHive(helper, "end", new ItemStack(ForestryBees.SCOOP));
		List<ItemStack> drops = lying(helper);
		check(helper, count(drops, ForestryBees.PRINCESS) == 1 && count(drops, ForestryBees.DRONE) == 1 && drops.size() == 2, "drops " + drops);
		Genome ended = Genome.template("ended");
		for (ItemStack drop : drops) {
			check(helper, BeeData.fresh(ended).equals(drop.get(ForestryBees.BEE)), "bee " + drop.get(ForestryBees.BEE));
		}
		check(helper, scoop.getDamageValue() == 1, "scoop damage " + scoop.getDamageValue());
		helper.succeed();
	}

	/** The game spares a tool on a block that breaks at once, as a flower does; the scoop wears all the same. */
	@GameTest
	public void scoopWearsOnAFlowerToo(GameTestHelper helper) {
		helper.setBlock(HIVE.below(), Blocks.DIRT);
		ItemStack scoop = breakBlock(helper, Blocks.DANDELION, new ItemStack(ForestryBees.SCOOP));
		check(helper, scoop.getDamageValue() == 1, "scoop damage after a flower " + scoop.getDamageValue());
		scoop = breakBlock(helper, Blocks.DIRT, scoop);
		check(helper, scoop.getDamageValue() == 2, "scoop damage after a flower and dirt " + scoop.getDamageValue());
		scoop = breakHive(helper, "end", scoop);
		check(helper, scoop.getDamageValue() == 3, "scoop damage after a flower, dirt and a hive " + scoop.getDamageValue());
		helper.succeed();
	}

	@GameTest
	public void handBreaksTheHiveForNothing(GameTestHelper helper) {
		breakHive(helper, "end", ItemStack.EMPTY);
		check(helper, lying(helper).isEmpty(), "by hand " + lying(helper));
		breakHive(helper, "forest", new ItemStack(Items.DIAMOND_PICKAXE));
		check(helper, lying(helper).isEmpty(), "with a pickaxe " + lying(helper));
		helper.succeed();
	}

	/** The scoop mines a hive in 8 ticks, the hand in 100; the scoop is no faster on anything else. */
	@GameTest
	public void onlyTheScoopIsFastOnAHive(GameTestHelper helper) {
		ItemStack scoop = new ItemStack(ForestryBees.SCOOP);
		for (String kind : List.of("forest", "meadows", "desert", "jungle", "end", "snow")) {
			check(helper, scoop.getDestroySpeed(ForestryBees.hive(kind).defaultBlockState()) == 4.0F, "speed on " + kind);
			check(helper, scoop.isCorrectToolForDrops(ForestryBees.hive(kind).defaultBlockState()), "not the tool of " + kind);
		}
		check(helper, scoop.getDestroySpeed(Blocks.DIRT.defaultBlockState()) == 1.0F, "speed on dirt");
		check(helper, scoop.getMaxDamage() == 10, "uses " + scoop.getMaxDamage());
		helper.succeed();
	}

	/** BuildCraft's machines ask the block for its drops with no tool. */
	@GameTest
	public void aMachineGetsTheBeesWithoutAScoop(GameTestHelper helper) {
		helper.setBlock(HIVE, ForestryBees.hive("end"));
		List<ItemStack> drops = FactoryMachine.drops(helper.getLevel(), helper.absolutePos(HIVE));
		check(helper, count(drops, ForestryBees.PRINCESS) == 1 && count(drops, ForestryBees.DRONE) == 1 && drops.size() == 2, "drops " + drops);
		helper.succeed();
	}

	/** The bees are lost with the odds the game uses for its own drops: one in the radius is kept. */
	@GameTest
	public void anExplosionMaySpoilTheBees(GameTestHelper helper) {
		check(helper, exploded(helper, 1.0F).size() == 2, "a radius of 1 keeps both");
		check(helper, exploded(helper, 1.0E30F).isEmpty(), "a huge radius keeps none");
		helper.succeed();
	}

	private static List<ItemStack> exploded(GameTestHelper helper, float radius) {
		return ForestryBees.hive("end").defaultBlockState().getDrops(new LootParams.Builder(helper.getLevel())
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(HIVE)))
				.withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
				.withParameter(LootContextParams.EXPLOSION_RADIUS, radius));
	}

	@GameTest
	public void beeComponentSurvivesSaveAndLoad(GameTestHelper helper) {
		RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, helper.getLevel().registryAccess());
		ItemStack queen = ForestryBees.stack(ForestryBees.QUEEN, Genome.template("forest"));
		BeeData bee = new BeeData(Genome.template("forest"), Optional.of(Genome.template("modest")), 7, true);
		queen.set(ForestryBees.BEE, bee);

		CompoundTag saved = (CompoundTag) ItemStack.CODEC.encodeStart(ops, queen).getOrThrow();
		ItemStack loaded = ItemStack.CODEC.parse(ops, saved).getOrThrow();
		check(helper, loaded.is(ForestryBees.QUEEN) && bee.equals(loaded.get(ForestryBees.BEE)), "loaded " + loaded.get(ForestryBees.BEE));

		RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
		ItemStack.STREAM_CODEC.encode(buffer, queen);
		ItemStack sent = ItemStack.STREAM_CODEC.decode(buffer);
		check(helper, ItemStack.matches(queen, sent), "sent " + sent.get(ForestryBees.BEE));

		saved.getCompoundOrEmpty("components").getCompoundOrEmpty("good-old-times:bee").getListOrEmpty("genome").set(0, StringTag.valueOf("bumble"));
		ItemStack damaged = ItemStack.CODEC.parse(ops, saved).resultOrPartial().orElse(ItemStack.EMPTY);
		check(helper, damaged.is(ForestryBees.QUEEN), "a stack with an unknown species is lost: " + damaged);
		check(helper, !damaged.has(ForestryBees.BEE), "unknown species kept " + damaged.get(ForestryBees.BEE));
		helper.succeed();
	}

	@GameTest
	public void trackerSurvivesSaveAndLoad(GameTestHelper helper) {
		RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, helper.getLevel().registryAccess());
		Genome forest = Genome.template("forest");
		List<String> halves = new ArrayList<>(Genome.template("meadows").asText());
		halves.set(1, "leporine");
		BeeTracker tracker = new BeeTracker();
		tracker.registerQueen(Genome.template("noble"));
		check(helper, tracker.speciesSeen() == 0 && tracker.queens() == 1 && tracker.isDirty(), "a queen shows no species: " + tracker.species());
		tracker.registerPrincess(forest);
		tracker.registerDrone(forest);
		tracker.registerDrone(Genome.fromText(halves));
		tracker.registerMutation("common_a");
		checkRecord(helper, tracker);

		CompoundTag saved = (CompoundTag) BeeTracker.CODEC.encodeStart(ops, tracker).getOrThrow();
		checkRecord(helper, BeeTracker.CODEC.parse(ops, saved).getOrThrow());

		saved.getListOrEmpty("species").add(StringTag.valueOf("bumble"));
		saved.getListOrEmpty("mutations").add(StringTag.valueOf("bumble_a"));
		checkRecord(helper, BeeTracker.CODEC.parse(ops, saved).getOrThrow());
		helper.succeed();
	}

	/** Forest and meadows also make the leporine, so she is known with the common one; she does not count for the total. */
	private static void checkRecord(GameTestHelper helper, BeeTracker tracker) {
		check(helper, tracker.queens() == 1 && tracker.princesses() == 1 && tracker.drones() == 2,
				"counts " + tracker.queens() + " " + tracker.princesses() + " " + tracker.drones());
		check(helper, tracker.species().equals(Set.of("forest", "meadows", "leporine")), "species " + tracker.species());
		check(helper, tracker.speciesSeen() == 3 && tracker.speciesCounted() == 2, "counted " + tracker.speciesCounted());
		check(helper, tracker.mutations().equals(Set.of("common_a", "leporine_a")), "mutations " + tracker.mutations());
	}

	/** The Nether has the record of the overworld. */
	@GameTest
	public void everyDimensionHasTheSameTracker(GameTestHelper helper) {
		BeeTracker tracker = BeeTracker.get(helper.getLevel());
		check(helper, tracker == BeeTracker.get(helper.getLevel().getServer().getLevel(Level.NETHER)), "another record in the Nether");
		helper.succeed();
	}

	/** Breaks a hive as a player in survival holding {@code tool}, and gives the tool back. */
	private static ItemStack breakHive(GameTestHelper helper, String kind, ItemStack tool) {
		return breakBlock(helper, ForestryBees.hive(kind), tool);
	}

	private static ItemStack breakBlock(GameTestHelper helper, Block block, ItemStack tool) {
		helper.setBlock(HIVE, block);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, tool);
			check(helper, player.gameMode.destroyBlock(helper.absolutePos(HIVE)), block + " was not broken");
			helper.assertBlockPresent(Blocks.AIR, HIVE);
			return player.getMainHandItem();
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
	}

	private static List<ItemStack> lying(GameTestHelper helper) {
		return helper.getEntities(EntityTypes.ITEM, HIVE, 3.0).stream().map(ItemEntity::getItem).toList();
	}

	private static long count(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(stack -> stack.is(item)).count();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
