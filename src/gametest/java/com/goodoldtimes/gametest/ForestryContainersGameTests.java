package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftFluids;
import com.goodoldtimes.forestry.ForestryContainers;
import com.goodoldtimes.forestry.ForestryFluids;
import com.goodoldtimes.forestry.LiquidContainerItem;
import com.goodoldtimes.forestry.factory.LiquidContainers;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Forestry's containers and cans. */
public class ForestryContainersGameTests {
	/** The liquid an empty container is used on. */
	private static final BlockPos LIQUID = new BlockPos(3, 2, 3);

	/** The five liquids are in the fluid registry and no item is their bucket. */
	@GameTest
	public void newLiquidsAreRegistered(GameTestHelper helper) {
		for (String path : List.of("seed_oil", "apple_juice", "honey", "mead", "milk")) {
			Fluid fluid = BuiltInRegistries.FLUID.getOptional(GoodOldTimes.id(path)).orElse(null);
			check(helper, fluid != null, path + " is no fluid");
			ResourceKey<Item> bucket = fluid.getBucket();
			check(helper, bucket == null || BuiltInRegistries.ITEM.getValue(bucket) == Items.AIR, path + " has the bucket " + bucket);
		}
		helper.succeed();
	}

	/** Every filled item, empty item and liquid of the container table is in its registry (the water bottle is no item id). */
	@GameTest
	public void everyContainerRowIsARegisteredItem(GameTestHelper helper) {
		check(helper, LiquidContainers.ROWS.size() == 35, "rows: " + LiquidContainers.ROWS.size());
		for (LiquidContainers.Row row : LiquidContainers.ROWS) {
			check(helper, row.filled().equals(LiquidContainers.WATER_BOTTLE) || BuiltInRegistries.ITEM.containsKey(Identifier.parse(row.filled())),
					row.filled() + " is no item");
			check(helper, BuiltInRegistries.ITEM.containsKey(Identifier.parse(row.empty())), row.empty() + " is no item");
			check(helper, BuiltInRegistries.FLUID.containsKey(Identifier.parse(row.fluid())), row.fluid() + " is no fluid");
		}
		check(helper, ForestryContainers.all().size() == 29, "cans and capsules: " + ForestryContainers.all().size());
		for (LiquidContainerItem item : ForestryContainers.all()) {
			check(helper, new ItemStack(item).getMaxStackSize() == 64, item + " stacks to " + new ItemStack(item).getMaxStackSize());
		}
		helper.succeed();
	}

	/**
	 * Through the item fluid storage, every filled can and capsule gives exactly one bucket of its
	 * liquid and leaves the empty one, which takes the bucket back; wax takes no lava.
	 */
	@GameTest
	public void canStorageHoldsOneBucket(GameTestHelper helper) {
		for (LiquidContainerItem filled : ForestryContainers.all()) {
			LiquidContainers.Row row = filled.row();
			if (row == null) {
				continue;
			}
			Item empty = BuiltInRegistries.ITEM.getValue(Identifier.parse(row.empty()));
			FluidVariant liquid = FluidVariant.of(BuiltInRegistries.FLUID.getValue(Identifier.parse(row.fluid())));
			SimpleContainer slot = new SimpleContainer(new ItemStack(filled));
			long out = move(slot, liquid, false);
			check(helper, out == FluidConstants.BUCKET && slot.getItem(0).is(empty), row.filled() + " gave " + out + " and left " + slot.getItem(0));
			long in = move(slot, liquid, true);
			check(helper, in == FluidConstants.BUCKET && slot.getItem(0).is(filled), row.empty() + " took " + in + " and became " + slot.getItem(0));
		}
		SimpleContainer wax = new SimpleContainer(new ItemStack(ForestryContainers.WAX_CAPSULE));
		check(helper, move(wax, FluidVariant.of(Fluids.LAVA), true) == 0, "the wax capsule took lava");
		helper.succeed();
	}

	/** Moves up to two buckets into or out of the container in the slot; returns the droplets moved. */
	private static long move(SimpleContainer slot, FluidVariant liquid, boolean insert) {
		Storage<FluidVariant> storage = ContainerItemContext.ofSingleSlot(ContainerStorage.of(slot, null).getSlot(0)).find(FluidStorage.ITEM);
		try (Transaction transaction = Transaction.openOuter()) {
			long moved = insert ? storage.insert(liquid, 2 * FluidConstants.BUCKET, transaction)
					: storage.extract(liquid, 2 * FluidConstants.BUCKET, transaction);
			transaction.commit();
			return moved;
		}
	}

	/** A can used on a water source takes it: the source is gone and one can of the stack is a water can. */
	@GameTest
	public void emptyCanTakesAWaterSource(GameTestHelper helper) {
		checkUse(helper, ForestryContainers.CAN, Blocks.WATER.defaultBlockState(), "forestry_can_water");
	}

	/** Oil of BuildCraft is taken like the liquids of the game. */
	@GameTest
	public void waxCapsuleTakesAnOilSource(GameTestHelper helper) {
		checkUse(helper, ForestryContainers.WAX_CAPSULE, BuildCraftFluids.OIL_BLOCK.defaultBlockState(), "wax_capsule_oil");
	}

	/** The refractory capsule takes a lava source. */
	@GameTest
	public void refractoryCapsuleTakesLava(GameTestHelper helper) {
		checkUse(helper, ForestryContainers.REFRACTORY_CAPSULE, Blocks.LAVA.defaultBlockState(), "refractory_capsule_lava");
	}

	/** Wax holds no lava: the source stays and no capsule is used. */
	@GameTest
	public void waxCapsuleRefusesLava(GameTestHelper helper) {
		checkUse(helper, ForestryContainers.WAX_CAPSULE, Blocks.LAVA.defaultBlockState(), null);
	}

	/** Flowing water is no source: it stays and no can is used. */
	@GameTest
	public void canIgnoresFlowingWater(GameTestHelper helper) {
		checkUse(helper, ForestryContainers.CAN, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 2), null);
	}

	/** With every other slot full nothing happens, even when the can in the hand is the last one: nothing drops. */
	@GameTest
	public void canDoesNothingWithAFullInventory(GameTestHelper helper) {
		pool(helper, Blocks.WATER.defaultBlockState());
		Player player = playerAbove(helper, new ItemStack(ForestryContainers.CAN));
		for (int slot = 0; slot < player.getInventory().getNonEquipmentItems().size(); slot++) {
			if (player.getInventory().getItem(slot).isEmpty()) {
				player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
			}
		}
		ForestryContainers.CAN.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, helper.getBlockState(LIQUID).getBlock() == Blocks.WATER, "the source was taken: " + helper.getBlockState(LIQUID));
		check(helper, player.getItemInHand(InteractionHand.MAIN_HAND).is(ForestryContainers.CAN),
				"the hand holds " + player.getItemInHand(InteractionHand.MAIN_HAND));
		check(helper, helper.getEntities(EntityTypes.ITEM, LIQUID, 3.0).isEmpty(), "something dropped");
		helper.succeed();
	}

	/** A creative player gets the filled can and keeps the empty one; the source is gone all the same. */
	@GameTest
	public void creativePlayerKeepsTheEmptyCan(GameTestHelper helper) {
		pool(helper, Blocks.WATER.defaultBlockState());
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		GameType.CREATIVE.updatePlayerAbilities(player.getAbilities());
		helper.moveTo(player, Vec3.atBottomCenterOf(LIQUID.above()));
		player.setXRot(90.0F);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ForestryContainers.CAN));
		ForestryContainers.CAN.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		int empty = player.getInventory().countItem(ForestryContainers.CAN);
		int filled = player.getInventory().countItem(ForestryContainers.filled(ForestryContainers.CAN, Fluids.WATER));
		check(helper, helper.getBlockState(LIQUID).isAir(), "the source is still there: " + helper.getBlockState(LIQUID));
		check(helper, empty == 1, "empty cans left: " + empty);
		check(helper, filled == 1, "water cans: " + filled);
		helper.succeed();
	}

	/** Uses the first of three empty containers on the liquid below; {@code filled} is the id it must give, or null when it must do nothing. */
	private static void checkUse(GameTestHelper helper, LiquidContainerItem empty, BlockState liquid, String filled) {
		pool(helper, liquid);
		Player player = playerAbove(helper, new ItemStack(empty, 3));
		empty.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		int left = player.getInventory().countItem(empty);
		if (filled == null) {
			check(helper, helper.getBlockState(LIQUID).equals(liquid), "the liquid changed: " + helper.getBlockState(LIQUID));
			check(helper, left == 3, "empty containers left: " + left);
		} else {
			int got = player.getInventory().countItem(BuiltInRegistries.ITEM.getValue(GoodOldTimes.id(filled)));
			check(helper, helper.getBlockState(LIQUID).isAir(), "the source is still there: " + helper.getBlockState(LIQUID));
			check(helper, left == 2, "empty containers left: " + left);
			check(helper, got == 1, filled + " in the inventory: " + got);
		}
		helper.succeed();
	}

	/**
	 * The six honey and juice containers, drunk by a hungry player: 32 ticks of the drinking
	 * animation, 2 hunger and 0.8 saturation (2 x 0.2 x 2), one used up and nothing left behind.
	 * No other container is food.
	 */
	@GameTest
	public void honeyCanFeedsTwoHunger(GameTestHelper helper) {
		int drinks = 0;
		for (LiquidContainerItem item : ForestryContainers.all()) {
			ItemStack stack = new ItemStack(item, 2);
			String id = BuiltInRegistries.ITEM.getKey(item).getPath();
			if (!id.endsWith("_honey") && !id.endsWith("_juice")) {
				check(helper, !stack.has(DataComponents.FOOD) && !stack.has(DataComponents.CONSUMABLE), id + " is food");
				continue;
			}
			drinks++;
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			player.getFoodData().setFoodLevel(10);
			player.getFoodData().setSaturation(0.0F);
			item.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			check(helper, player.isUsingItem(), id + " is not drunk by a hungry player");
			check(helper, stack.getUseDuration(player) == 32 && stack.getUseAnimation() == ItemUseAnimation.DRINK,
					id + " takes " + stack.getUseDuration(player) + " ticks of " + stack.getUseAnimation());
			ItemStack left = stack.finishUsingItem(helper.getLevel(), player);
			check(helper, player.getFoodData().getFoodLevel() == 12, id + ": food level " + player.getFoodData().getFoodLevel());
			check(helper, Math.abs(player.getFoodData().getSaturationLevel() - 0.8F) < 1.0E-4F,
					id + ": saturation " + player.getFoodData().getSaturationLevel());
			check(helper, left.is(item) && left.getCount() == 1, id + " left " + left);
			Item empty = BuiltInRegistries.ITEM.getValue(Identifier.parse(item.row().empty()));
			check(helper, player.getInventory().countItem(empty) == 0, id + " gave the empty one back");
		}
		check(helper, drinks == 6, "drinks: " + drinks);
		helper.succeed();
	}

	/** A player who is not hungry does not start to drink. */
	@GameTest
	public void juiceCapsuleIsRefusedWhenFull(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getFoodData().setFoodLevel(20);
		Item capsule = ForestryContainers.filled(ForestryContainers.WAX_CAPSULE, ForestryFluids.APPLE_JUICE);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(capsule, 2));
		capsule.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, !player.isUsingItem(), "a full player drinks");
		check(helper, player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 2, "a capsule was used");
		helper.succeed();
	}

	/** The liquid in a pit of stone, so that it does not spread. */
	private static void pool(GameTestHelper helper, BlockState liquid) {
		helper.setBlock(LIQUID.below(), Blocks.STONE);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			helper.setBlock(LIQUID.relative(side), Blocks.STONE);
		}
		helper.setBlock(LIQUID, liquid);
	}

	/** A survival player just above the liquid, looking straight down at it. */
	private static Player playerAbove(GameTestHelper helper, ItemStack held) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.moveTo(player, Vec3.atBottomCenterOf(LIQUID.above()));
		player.setXRot(90.0F);
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		return player;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
