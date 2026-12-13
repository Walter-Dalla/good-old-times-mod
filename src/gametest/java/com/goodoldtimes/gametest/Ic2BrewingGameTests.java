package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Random;

import com.goodoldtimes.ic2.BarrelBlock;
import com.goodoldtimes.ic2.BarrelBlockEntity;
import com.goodoldtimes.ic2.BoozeMugItem;
import com.goodoldtimes.ic2.Ic2Brewing;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Crops;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.brew.BarrelRule;
import com.goodoldtimes.ic2.brew.Booze;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.UseRemainder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the IndustrialCraft 2 brewing area. */
public class Ic2BrewingGameTests {
	private static final BlockPos BARREL = new BlockPos(2, 2, 2);

	/**
	 * A barrel item put on a wooden scaffold makes a barrel. A water bucket gives 1 litre and comes
	 * back empty; a sneaking player gives one water cell of three; ten wheat and five hops go in whole.
	 */
	@GameTest
	public void barrelTakesWaterWheatAndHops(GameTestHelper helper) {
		helper.setBlock(BARREL.below(), Blocks.STONE);
		helper.setBlock(BARREL, Ic2Construction.SCAFFOLD);
		ServerPlayer player = survivalPlayer(helper);
		try {
			ItemStack barrelItem = new ItemStack(Ic2Brewing.BARREL_ITEM);
			rightClick(helper, player, barrelItem, BARREL, Direction.UP);
			check(helper, helper.getBlockState(BARREL).is(Ic2Brewing.BARREL), "the scaffold did not become a barrel");
			check(helper, barrelItem.isEmpty(), "the barrel item was not used up");
			BarrelRule rule = rule(helper);
			check(helper, rule.isEmpty() && rule.detailed(), "a new barrel is not empty and detailed");

			ItemStack bucket = new ItemStack(Items.WATER_BUCKET);
			rightClick(helper, player, bucket, BARREL, Direction.NORTH);
			check(helper, player.getMainHandItem().is(Items.BUCKET), "the bucket came back as " + player.getMainHandItem());
			check(helper, rule.type() == BarrelRule.BEER && rule.amount() == 1, "after the bucket: " + rule.type() + "/" + rule.amount());

			ItemStack cells = new ItemStack(Ic2Materials.WATER_CELL, 3);
			player.setShiftKeyDown(true);
			rightClick(helper, player, cells, BARREL, Direction.NORTH);
			player.setShiftKeyDown(false);
			check(helper, cells.getCount() == 2 && rule.amount() == 2, "sneaking with cells: " + cells.getCount() + " left, " + rule.amount() + " L");

			ItemStack wheat = new ItemStack(Items.WHEAT, 10);
			rightClick(helper, player, wheat, BARREL, Direction.NORTH);
			ItemStack hops = new ItemStack(Ic2Crops.HOPS, 5);
			rightClick(helper, player, hops, BARREL, Direction.NORTH);
			check(helper, wheat.isEmpty() && rule.wheat() == 10, "wheat: " + wheat.getCount() + " left, " + rule.wheat() + " in");
			check(helper, hops.isEmpty() && rule.hops() == 5, "hops: " + hops.getCount() + " left, " + rule.hops() + " in");
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/**
	 * Sugar cane makes a rum barrel and is refused by a beer barrel. Hitting the barrel drops it as
	 * an item holding 20 litres of rum and leaves the wooden scaffold.
	 */
	@GameTest
	public void barrelBecomesRumBarrelWithSugarCane(GameTestHelper helper) {
		helper.setBlock(BARREL.below(), Blocks.STONE);
		helper.setBlock(BARREL, Ic2Brewing.BARREL);
		BlockPos beer = new BlockPos(5, 2, 5);
		helper.setBlock(beer, Ic2Brewing.BARREL);
		ServerPlayer player = survivalPlayer(helper);
		try {
			ItemStack cane = new ItemStack(Items.SUGAR_CANE, 20);
			rightClick(helper, player, cane, BARREL, Direction.EAST);
			BarrelRule rule = rule(helper);
			check(helper, cane.isEmpty(), cane.getCount() + " sugar cane left");
			check(helper, rule.type() == BarrelRule.RUM && rule.amount() == 20, "rum barrel: " + rule.type() + "/" + rule.amount());

			rightClick(helper, player, new ItemStack(Items.WATER_BUCKET), beer, Direction.EAST);
			ItemStack refused = new ItemStack(Items.SUGAR_CANE, 4);
			rightClick(helper, player, refused, beer, Direction.EAST);
			check(helper, refused.getCount() == 4, "a beer barrel took sugar cane");

			helper.getBlockState(BARREL).attack(helper.getLevel(), helper.absolutePos(BARREL), player);
			check(helper, helper.getBlockState(BARREL).is(Ic2Construction.SCAFFOLD), "the hit barrel is " + helper.getBlockState(BARREL));
			ItemStack dropped = droppedBarrel(helper, BARREL);
			Booze booze = dropped.get(Ic2Brewing.BOOZE);
			check(helper, booze != null && booze.type() == BarrelRule.RUM && booze.amount() == 20, "the dropped barrel holds " + booze);
			Component name = dropped.getHoverName();
			check(helper, name.getContents() instanceof TranslatableContents named && named.getKey().equals(BarrelBlock.BarrelItem.FILLED_NAME),
					"barrel item name " + name);
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/**
	 * A treetap on the north face of a beer barrel (4 litres, 4 wheat, 2 hops) is used up and shown
	 * on that face. An empty mug on the east face draws nothing; on the north face it becomes a mug
	 * of the barrel's beer, named after it, and the barrel keeps 3 litres with its recipe fixed.
	 */
	@GameTest
	public void mugDrawsBeerFromTheTappedBarrel(GameTestHelper helper) {
		helper.setBlock(BARREL, Ic2Brewing.BARREL);
		helper.getBlockEntity(BARREL, BarrelBlockEntity.class).setRule(BarrelRule.restore(BarrelRule.BEER, 4, 0, true, 0, 4, 2, 0, 0, 0));
		ServerPlayer player = survivalPlayer(helper);
		try {
			ItemStack treetap = new ItemStack(Ic2Resources.TREETAP);
			rightClick(helper, player, treetap, BARREL, Direction.NORTH);
			check(helper, treetap.isEmpty(), "the treetap was not used up");
			check(helper, helper.getBlockState(BARREL).getValue(BarrelBlock.TREETAP) == BarrelBlock.Tap.NORTH,
					"treetap state " + helper.getBlockState(BARREL).getValue(BarrelBlock.TREETAP));
			BarrelRule rule = rule(helper);
			check(helper, rule.hasTreetap() && rule.treetapSide() == Direction.NORTH.get3DDataValue(), "treetap side " + rule.treetapSide());

			ItemStack mug = new ItemStack(Ic2Brewing.EMPTY_MUG);
			rightClick(helper, player, mug, BARREL, Direction.EAST);
			check(helper, player.getMainHandItem().is(Ic2Brewing.EMPTY_MUG) && rule.amount() == 4, "a mug drew from a face with no treetap");

			BarrelRule same = BarrelRule.restore(BarrelRule.BEER, 4, 0, true, 0, 4, 2, 0, 0, 0);
			Booze expected = Booze.of(same);
			rightClick(helper, player, mug, BARREL, Direction.NORTH);
			ItemStack full = player.getMainHandItem();
			check(helper, full.is(Ic2Brewing.BOOZE_MUG), "the mug became " + full);
			check(helper, expected.equals(full.get(Ic2Brewing.BOOZE)), "the mug holds " + full.get(Ic2Brewing.BOOZE) + ", expected " + expected);
			check(helper, full.getHoverName().getString().equals(expected.name()), "mug name " + full.getHoverName().getString());
			CustomModelData look = full.get(DataComponents.CUSTOM_MODEL_DATA);
			check(helper, look != null && BoozeMugItem.look(expected).equals(look.getString(0)), "mug look " + look);
			check(helper, rule.amount() == 3 && !rule.detailed(), "barrel after the draw: " + rule.amount() + " L, detailed " + rule.detailed());
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/**
	 * Of two one-litre beer barrels, the one with a treetap does not age. Hitting it gives the
	 * treetap back, clears the face and spills its litre (the barrel is new again).
	 */
	@GameTest
	public void tappedBarrelStopsAgeing(GameTestHelper helper) {
		BlockPos open = new BlockPos(5, 2, 5);
		helper.setBlock(BARREL, Ic2Brewing.BARREL);
		helper.setBlock(open, Ic2Brewing.BARREL);
		ServerPlayer player = survivalPlayer(helper);
		rightClick(helper, player, new ItemStack(Items.WATER_BUCKET), BARREL, Direction.SOUTH);
		rightClick(helper, player, new ItemStack(Items.WATER_BUCKET), open, Direction.SOUTH);
		rightClick(helper, player, new ItemStack(Ic2Resources.TREETAP), BARREL, Direction.SOUTH);
		helper.runAfterDelay(10, () -> {
			try {
				BarrelRule tapped = rule(helper);
				BarrelRule ageing = helper.getBlockEntity(open, BarrelBlockEntity.class).rule();
				check(helper, tapped.age() == 0, "the tapped barrel aged to " + tapped.age());
				check(helper, ageing.age() >= 10, "the open barrel only aged to " + ageing.age());

				helper.getBlockState(BARREL).attack(helper.getLevel(), helper.absolutePos(BARREL), player);
				check(helper, helper.getBlockState(BARREL).getValue(BarrelBlock.TREETAP) == BarrelBlock.Tap.NONE, "the treetap is still shown");
				check(helper, !tapped.hasTreetap() && tapped.isEmpty() && tapped.detailed(), "the hit barrel holds " + tapped.amount() + " L");
				helper.assertItemEntityPresent(Ic2Resources.TREETAP, BARREL, 1.5);
			} finally {
				helper.getLevel().getServer().getPlayerList().remove(player);
			}
			helper.succeed();
		});
	}

	/**
	 * A "Strong Beer" (solids 4, hops 3, time 2) drunk with no effect gives mining fatigue for
	 * 1600 ticks and 3 food, and leaves the stone mug. A second one raises the fatigue to amplifier 1
	 * for 3200 ticks and, the fatigue being there, adds strength for 1600 ticks.
	 */
	@GameTest
	public void strongBeerGivesMiningFatigue(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		try {
			Booze strongBeer = new Booze(BarrelRule.BEER, 1, 4, 3, 2, 0);
			ItemStack mug = BoozeMugItem.of(strongBeer);
			check(helper, mug.getHoverName().getString().equals("Strong Beer"), "mug name " + mug.getHoverName().getString());
			player.getFoodData().setFoodLevel(10);
			ItemStack left = mug.finishUsingItem(helper.getLevel(), player);
			check(helper, left.is(Ic2Brewing.EMPTY_MUG), "drinking left " + left);
			check(helper, player.getFoodData().getFoodLevel() == 13, "food " + player.getFoodData().getFoodLevel());
			MobEffectInstance fatigue = player.getEffect(MobEffects.MINING_FATIGUE);
			check(helper, fatigue != null && fatigue.getAmplifier() == 0 && fatigue.getDuration() == 1600, "first fatigue " + fatigue);
			check(helper, !player.hasEffect(MobEffects.STRENGTH), "strength after the first mug");

			BoozeMugItem.of(strongBeer).finishUsingItem(helper.getLevel(), player);
			fatigue = player.getEffect(MobEffects.MINING_FATIGUE);
			check(helper, fatigue != null && fatigue.getAmplifier() == 1 && fatigue.getDuration() == 3200, "second fatigue " + fatigue);
			MobEffectInstance strength = player.getEffect(MobEffects.STRENGTH);
			check(helper, strength != null && strength.getAmplifier() == 0 && strength.getDuration() == 1600, "strength " + strength);
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/**
	 * A rum at 50 % is drunk as the black stuff: with the draw that picks the third outcome (seed 1),
	 * poison for 2400 ticks, and none of a finished rum's fire resistance or resistance.
	 */
	@GameTest
	public void unfinishedRumIsBlackStuff(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		try {
			BoozeMugItem.drink(player, new Booze(BarrelRule.RUM, 10, 0, 0, 0, 50), new Random(1L));
			MobEffectInstance poison = player.getEffect(MobEffects.POISON);
			check(helper, poison != null && poison.getAmplifier() == 0 && poison.getDuration() == 2400, "poison " + poison);
			check(helper, !player.hasEffect(MobEffects.FIRE_RESISTANCE) && !player.hasEffect(MobEffects.RESISTANCE),
					"the unfinished rum acted as a finished one");
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/**
	 * A first dark coffee gives speed and haste for 300 ticks; a second raises both to amplifier 1
	 * and adds 1200 ticks, still with no nausea. The fourth in a row (amplifier 3) brings nausea for
	 * 200 ticks. Each leaves the stone mug.
	 */
	@GameTest
	public void secondDarkCoffeeRaisesTheSpeedLevel(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		try {
			ItemStack left = new ItemStack(Ic2Brewing.DARK_COFFEE_MUG).finishUsingItem(helper.getLevel(), player);
			check(helper, left.is(Ic2Brewing.EMPTY_MUG), "drinking left " + left);
			MobEffectInstance speed = player.getEffect(MobEffects.SPEED);
			check(helper, speed != null && speed.getAmplifier() == 0 && speed.getDuration() == 300, "first speed " + speed);

			new ItemStack(Ic2Brewing.DARK_COFFEE_MUG).finishUsingItem(helper.getLevel(), player);
			speed = player.getEffect(MobEffects.SPEED);
			MobEffectInstance haste = player.getEffect(MobEffects.HASTE);
			check(helper, speed != null && speed.getAmplifier() == 1 && speed.getDuration() == 1500, "second speed " + speed);
			check(helper, haste != null && haste.getAmplifier() == 1 && haste.getDuration() == 1500, "second haste " + haste);
			check(helper, !player.hasEffect(MobEffects.NAUSEA), "nausea after two dark coffees");

			new ItemStack(Ic2Brewing.DARK_COFFEE_MUG).finishUsingItem(helper.getLevel(), player);
			check(helper, !player.hasEffect(MobEffects.NAUSEA), "nausea after three dark coffees");
			new ItemStack(Ic2Brewing.DARK_COFFEE_MUG).finishUsingItem(helper.getLevel(), player);
			MobEffectInstance nausea = player.getEffect(MobEffects.NAUSEA);
			check(helper, nausea != null && nausea.getDuration() == 200, "nausea after four " + nausea);
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/**
	 * A filled barrel item rebuilds its barrel: 5 litres of beer (solids 4, hops 3, time 2) come back
	 * undetailed with the three ratios; 10 litres of rum at 50 % come back detailed with age
	 * 7562 x 50 / 100 = 3781.
	 */
	@GameTest
	public void filledBarrelItemRebuildsItsBarrel(GameTestHelper helper) {
		BlockPos rum = new BlockPos(5, 2, 5);
		for (BlockPos pos : List.of(BARREL, rum)) {
			helper.setBlock(pos.below(), Blocks.STONE);
			helper.setBlock(pos, Ic2Construction.SCAFFOLD);
		}
		ServerPlayer player = survivalPlayer(helper);
		try {
			rightClick(helper, player, BarrelBlock.BarrelItem.of(new Booze(BarrelRule.BEER, 5, 4, 3, 2, 0)), BARREL, Direction.UP);
			BarrelRule beer = rule(helper);
			check(helper, beer.type() == BarrelRule.BEER && beer.amount() == 5 && !beer.detailed(),
					"beer barrel: " + beer.type() + "/" + beer.amount() + " detailed " + beer.detailed());
			check(helper, beer.solidRatio() == 4 && beer.hopsRatio() == 3 && beer.timeRatio() == 2,
					"beer ratios " + beer.solidRatio() + "/" + beer.hopsRatio() + "/" + beer.timeRatio());

			rightClick(helper, player, BarrelBlock.BarrelItem.of(new Booze(BarrelRule.RUM, 10, 0, 0, 0, 50)), rum, Direction.UP);
			BarrelRule rumRule = helper.getBlockEntity(rum, BarrelBlockEntity.class).rule();
			check(helper, rumRule.type() == BarrelRule.RUM && rumRule.amount() == 10 && rumRule.detailed() && rumRule.age() == 3781,
					"rum barrel: " + rumRule.amount() + " L, age " + rumRule.age() + ", detailed " + rumRule.detailed());
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/**
	 * A barrel saved and loaded keeps every field, the client is sent the same fields, and the drink
	 * component survives its codec.
	 */
	@GameTest
	public void barrelSurvivesSaveAndLoad(GameTestHelper helper) {
		helper.setBlock(BARREL, Ic2Brewing.BARREL);
		BarrelBlockEntity barrel = helper.getBlockEntity(BARREL, BarrelBlockEntity.class);
		barrel.setRule(BarrelRule.restore(BarrelRule.BEER, 7, 1234, true, 3, 11, 5, 2, 4, 1));
		CompoundTag tag = barrel.saveWithFullMetadata(helper.getLevel().registryAccess());
		BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(BARREL), helper.getBlockState(BARREL), tag,
				helper.getLevel().registryAccess());
		check(helper, loaded instanceof BarrelBlockEntity, "loaded " + loaded);
		BarrelRule rule = ((BarrelBlockEntity) loaded).rule();
		List<Integer> expected = List.of(BarrelRule.BEER, 7, 1234, 1, 3, 11, 5, 2, 4, 1);
		List<Integer> actual = List.of(rule.type(), rule.amount(), rule.age(), rule.detailed() ? 1 : 0, rule.treetapSide(), rule.wheat(),
				rule.hops(), rule.solidRatio(), rule.hopsRatio(), rule.timeRatio());
		check(helper, expected.equals(actual), "loaded fields " + actual + " from " + tag);
		CompoundTag update = barrel.getUpdateTag(helper.getLevel().registryAccess());
		check(helper, update.getIntOr("type", -1) == BarrelRule.BEER && update.getIntOr("amount", -1) == 7
				&& update.getBooleanOr("detailed", false) && update.getIntOr("wheat", -1) == 11, "the client is sent " + update);

		Booze booze = new Booze(BarrelRule.RUM, 12, 0, 0, 0, 77);
		Booze back = Ic2Brewing.BOOZE_CODEC.parse(NbtOps.INSTANCE, Ic2Brewing.BOOZE_CODEC.encodeStart(NbtOps.INSTANCE, booze).getOrThrow())
				.getOrThrow();
		check(helper, booze.equals(back), "codec gave " + back);
		helper.succeed();
	}

	/** The booze mug and the three coffees are drinks of 32 ticks with the drink animation that turn into the stone mug. */
	@GameTest
	public void mugsAreThirtyTwoTickDrinksThatLeaveTheStoneMug(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		try {
			for (Item drink : List.of(Ic2Brewing.BOOZE_MUG, Ic2Brewing.COLD_COFFEE_MUG, Ic2Brewing.DARK_COFFEE_MUG, Ic2Brewing.COFFEE_MUG)) {
				ItemStack stack = new ItemStack(drink);
				check(helper, drink.getUseDuration(stack, player) == 32, drink + " takes " + drink.getUseDuration(stack, player) + " ticks");
				check(helper, drink.getUseAnimation(stack) == ItemUseAnimation.DRINK, drink + " animation " + drink.getUseAnimation(stack));
				UseRemainder remainder = stack.get(DataComponents.USE_REMAINDER);
				check(helper, remainder != null && remainder.convertInto().item().value() == Ic2Brewing.EMPTY_MUG, drink + " turns into " + remainder);
			}
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	static ServerPlayer survivalPlayer(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
		return player;
	}

	/** The server's handling of a right-click of {@code player} holding {@code stack} on face {@code face} of {@code pos}. */
	static void rightClick(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos, Direction face) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos absolute = helper.absolutePos(pos);
		Vec3 hit = Vec3.atCenterOf(absolute).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, absolute, false));
	}

	static BarrelRule rule(GameTestHelper helper) {
		return helper.getBlockEntity(BARREL, BarrelBlockEntity.class).rule();
	}

	private static ItemStack droppedBarrel(GameTestHelper helper, BlockPos pos) {
		AABB box = new AABB(helper.absolutePos(pos)).inflate(1.5);
		for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, box)) {
			if (item.getItem().is(Ic2Brewing.BARREL_ITEM)) {
				return item.getItem();
			}
		}
		check(helper, false, "no barrel item dropped");
		return ItemStack.EMPTY;
	}

	static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}
}
