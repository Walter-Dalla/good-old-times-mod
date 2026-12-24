package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.goodoldtimes.forestry.CarpenterBlockEntity;
import com.goodoldtimes.forestry.CrateItem;
import com.goodoldtimes.forestry.ForestryCrates;
import com.goodoldtimes.forestry.ForestryRecipes;
import com.goodoldtimes.forestry.ForestryWorkshop;
import com.goodoldtimes.forestry.factory.CarpenterRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Forestry's tools and other gear. */
public class ForestryGearGameTests {
	private static final BlockPos MACHINE = new BlockPos(4, 2, 4);
	/** Work steps of a crate's recipes: one starts the craft, the other five count it. */
	private static final int CRATE_STEPS = 6;
	/** Water a crate takes. */
	private static final int CRATE_WATER = 100;
	/** Ticks before the thrown content may be picked up. */
	private static final int PICKUP_DELAY = 40;

	/**
	 * Used in the hand, one crate of the stack opens: nine of the content, in one stack, leave the
	 * player's eyes the way they look, and nobody picks them up for 40 ticks.
	 */
	@GameTest
	public void crateOpensIntoNineItems(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 feet = helper.absoluteVec(new Vec3(4.5, 2.0, 4.5));
		ItemStack crates = new ItemStack(ForestryCrates.CRATED_COBBLESTONE, 3);
		player.setItemInHand(InteractionHand.MAIN_HAND, crates);

		player.snapTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		ItemEntity south = opened(helper, player, 2);
		Vec3 speed = south.getDeltaMovement();
		check(helper, Math.abs(speed.z - 0.3) < 0.021 && Math.abs(speed.x) < 0.021 && Math.abs(speed.y - 0.1) < 0.101, "looking south, thrown at " + speed);
		check(helper, Math.abs(south.getY() - (player.getEyeY() - 0.125)) < 0.001, "thrown from " + (south.getY() - feet.y) + " above the feet");
		for (int tick = 1; tick < PICKUP_DELAY; tick++) {
			south.tick();
		}
		check(helper, south.hasPickUpDelay(), "may be picked up before 40 ticks");
		south.tick();
		check(helper, !south.hasPickUpDelay(), "may not be picked up after 40 ticks");
		south.discard();

		player.snapTo(feet.x, feet.y, feet.z, 90.0F, -90.0F);
		ItemEntity up = opened(helper, player, 1);
		speed = up.getDeltaMovement();
		check(helper, Math.abs(speed.y - 0.4) < 0.101 && Math.abs(speed.x) < 0.021 && Math.abs(speed.z) < 0.021, "looking up, thrown at " + speed);
		up.discard();
		helper.succeed();
	}

	/** Opens one crate of the player's stack, which then has {@code left}; what it threw. */
	private static ItemEntity opened(GameTestHelper helper, Player player, int left) {
		ItemStack crates = player.getMainHandItem();
		check(helper, crates.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).consumesAction(), "the crate did not open");
		check(helper, crates.getCount() == left, crates.getCount() + " crates left");
		List<ItemEntity> thrown = helper.getEntities(EntityTypes.ITEM);
		check(helper, thrown.size() == 1, "thrown " + thrown);
		ItemStack content = thrown.getFirst().getItem();
		check(helper, content.is(Items.COBBLESTONE) && content.getCount() == CrateItem.UNITS, "the crate held " + content);
		return thrown.getFirst();
	}

	/** In the carpenter each of the 57 crates is made of nine of what it holds, only with an empty crate, and gives the nine back. */
	@GameTest
	public void everyCrateHoldsWhatTheCarpenterPacks(GameTestHelper helper) {
		check(helper, ForestryCrates.ALL_CRATED.size() == 57, ForestryCrates.ALL_CRATED.size() + " crates");
		ItemStack empty = new ItemStack(ForestryCrates.CRATE);
		for (CrateItem crate : ForestryCrates.ALL_CRATED) {
			check(helper, crate.content() != Items.AIR, crate + " holds nothing");
			List<ItemStack> contents = Collections.nCopies(CarpenterRule.GRID_SLOTS, new ItemStack(crate.content()));
			checkMakes(helper, ForestryRecipes.carpenter(helper.getLevel(), contents, empty), crate, 1);
			check(helper, ForestryRecipes.carpenter(helper.getLevel(), contents, ItemStack.EMPTY) == null, crate + " is made without an empty crate");
			checkMakes(helper, ForestryRecipes.carpenter(helper.getLevel(), grid(new ItemStack(crate)), ItemStack.EMPTY), crate.content(), CrateItem.UNITS);
		}
		helper.succeed();
	}

	private static void checkMakes(GameTestHelper helper, CarpenterRule.Recipe recipe, Item item, int count) {
		CarpenterRule.Product expected = new CarpenterRule.Product(BuiltInRegistries.ITEM.getKey(item).toString(), count);
		check(helper, recipe != null && expected.equals(recipe.product()), "the carpenter makes " + recipe + " and not " + expected);
	}

	/**
	 * Nine cobblestone, an empty crate and 100 of water become a crate; the crate alone becomes nine
	 * cobblestone. Each craft is armed, for the carpenter keeps the last items of its grid otherwise.
	 */
	@GameTest
	public void carpenterCratesAndUncrates(GameTestHelper helper) {
		helper.setBlock(MACHINE, ForestryWorkshop.CARPENTER);
		CarpenterBlockEntity carpenter = helper.getBlockEntity(MACHINE, CarpenterBlockEntity.class);
		carpenter.rule().tank().fill("minecraft:water", 1000, true);
		for (int slot = 0; slot < CarpenterRule.GRID_SLOTS; slot++) {
			carpenter.setItem(slot, new ItemStack(Items.COBBLESTONE));
		}
		carpenter.setItem(CarpenterRule.BOX_SLOT, new ItemStack(ForestryCrates.CRATE));
		craft(helper, carpenter);
		checkOnlyProduct(helper, carpenter, ForestryCrates.CRATED_COBBLESTONE, 1);
		check(helper, carpenter.rule().tank().amount() == 1000 - CRATE_WATER, "water left " + carpenter.rule().tank().amount());

		carpenter.setItem(4, carpenter.removeItemNoUpdate(CarpenterRule.PRODUCT_SLOT));
		craft(helper, carpenter);
		checkOnlyProduct(helper, carpenter, Items.COBBLESTONE, CrateItem.UNITS);
		check(helper, carpenter.rule().tank().amount() == 1000 - CRATE_WATER, "opening a crate used water");
		carpenter.clearContent();
		helper.succeed();
	}

	/** Arms one craft and works its steps with a full MJ store; it ends at the last of them, not before. */
	private static void craft(GameTestHelper helper, CarpenterBlockEntity carpenter) {
		carpenter.rule().armOneCraft();
		for (int step = 1; step <= CRATE_STEPS; step++) {
			check(helper, carpenter.getItem(CarpenterRule.PRODUCT_SLOT).isEmpty(), "the craft ended before step " + step);
			carpenter.mj().setStored(carpenter.mj().capacity());
			tick(helper, carpenter);
		}
	}

	private static void checkOnlyProduct(GameTestHelper helper, CarpenterBlockEntity carpenter, Item item, int count) {
		ItemStack product = carpenter.getItem(CarpenterRule.PRODUCT_SLOT);
		check(helper, product.is(item) && product.getCount() == count, "the carpenter made " + product);
		for (int slot = 0; slot <= CarpenterRule.BOX_SLOT; slot++) {
			check(helper, carpenter.getItem(slot).isEmpty(), "slot " + slot + " keeps " + carpenter.getItem(slot));
		}
	}

	private static void tick(GameTestHelper helper, CarpenterBlockEntity carpenter) {
		ServerLevel level = helper.getLevel();
		BlockState state = carpenter.getBlockState();
		@SuppressWarnings("unchecked")
		BlockEntityTicker<BlockEntity> ticker = (BlockEntityTicker<BlockEntity>) state.getTicker(level, carpenter.getType());
		Objects.requireNonNull(ticker).tick(level, carpenter.getBlockPos(), state, carpenter);
	}

	/** A carpenter's grid with {@code stack} in the middle and nothing else. */
	private static List<ItemStack> grid(ItemStack stack) {
		List<ItemStack> grid = new ArrayList<>(Collections.nCopies(CarpenterRule.GRID_SLOTS, ItemStack.EMPTY));
		grid.set(CarpenterRule.GRID_SLOTS / 2, stack);
		return grid;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
