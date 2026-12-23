package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.random.RandomGenerator;

import com.goodoldtimes.ic2.CropBlock;
import com.goodoldtimes.ic2.CropBlockEntity;
import com.goodoldtimes.ic2.CropSeedItem;
import com.goodoldtimes.ic2.CropmatronBlockEntity;
import com.goodoldtimes.ic2.CropmatronMenu;
import com.goodoldtimes.ic2.CropnalyzerItem;
import com.goodoldtimes.ic2.CropnalyzerMenu;
import com.goodoldtimes.ic2.Ic2Crops;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.TerraWartItem;
import com.goodoldtimes.ic2.crop.CropCard;
import com.goodoldtimes.ic2.crop.CropRule;
import com.goodoldtimes.ic2.crop.CropSpecies;
import com.goodoldtimes.ic2.crop.CropState;
import com.goodoldtimes.ic2.crop.CropmatronRule;
import com.goodoldtimes.ic2.crop.ModernCropSpecies;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.item.WrenchRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

/** In-world checks of the IndustrialCraft 2 crop area. */
public class Ic2CropGameTests {
	/** The crop stick under test, on farmland. */
	private static final BlockPos STICK = new BlockPos(3, 2, 3);
	/** The crop-matron, two blocks west and north of {@link #STICK}. */
	private static final BlockPos CROPMATRON = new BlockPos(1, 2, 1);

	/**
	 * In one round (243 ticks) the crop-matron gives the stick in its range fertilizer (+90), water
	 * (to 180) and weed-ex (+50), using one fertilizer, 180 of the cell and one use of the can, for
	 * 243 + 30 EU; a stick five blocks east of it is out of range. The wrench removes it.
	 */
	@GameTest
	public void cropmatronFertilizesTheCropInItsRange(GameTestHelper helper) {
		CropBlockEntity stick = plant(helper, STICK);
		CropBlockEntity far = plant(helper, CROPMATRON.east(CropmatronRule.REACH + 1));
		for (CropBlockEntity crop : List.of(stick, far)) {
			crop.crop().nutrientStorage = 0;
			crop.crop().waterStorage = 0;
			crop.crop().weedExStorage = 0;
		}
		helper.setBlock(CROPMATRON, Ic2Crops.CROPMATRON);
		CropmatronBlockEntity matron = helper.getBlockEntity(CROPMATRON, CropmatronBlockEntity.class);
		matron.setItem(0, new ItemStack(Ic2Crops.FERTILIZER, 2));
		matron.setItem(3, new ItemStack(Ic2Crops.HYDRATION_CELL));
		matron.setItem(6, new ItemStack(Ic2Crops.WEED_EX));
		matron.rule().setEnergy(CropmatronRule.CAPACITY);
		for (int tick = 0; tick < CropmatronRule.ROUND; tick++) {
			matron.serverTick(helper.getLevel());
		}
		CropState crop = stick.crop();
		check(helper, crop.nutrientStorage == 90 && crop.waterStorage == 180 && crop.weedExStorage == 50,
				"stick in range: nutrients " + crop.nutrientStorage + ", water " + crop.waterStorage + ", weed-ex " + crop.weedExStorage);
		check(helper, matron.getItem(0).getCount() == 1 && matron.getItem(3).getDamageValue() == 180
				&& matron.getItem(6).getDamageValue() == 1,
				"items: " + matron.getItem(0) + ", cell wear " + matron.getItem(3).getDamageValue() + ", can wear "
						+ matron.getItem(6).getDamageValue());
		check(helper, matron.rule().energy() == 727, "energy: " + matron.rule().energy());
		check(helper, far.crop().nutrientStorage == 0, "the stick out of range got nutrients: " + far.crop().nutrientStorage);
		check(helper, Ic2Crops.CROPMATRON.wrenchTarget() == WrenchRule.Target.CROPMATRON, "the wrench finds no target");
		helper.succeed();
	}

	/**
	 * Each column of the crop-matron's screen takes only its item, by hand, by a shift click (into
	 * its own column) and by a hopper; the energy reaches the screen.
	 */
	@GameTest
	public void cropmatronMenuKeepsEachItemInItsRow(GameTestHelper helper) {
		helper.setBlock(CROPMATRON, Ic2Crops.CROPMATRON);
		CropmatronBlockEntity matron = helper.getBlockEntity(CROPMATRON, CropmatronBlockEntity.class);
		matron.rule().setEnergy(500);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		CropmatronMenu menu = CropmatronMenu.server(1, player.getInventory(), matron);
		List<Item> rows = List.of(Ic2Crops.FERTILIZER, Ic2Crops.HYDRATION_CELL, Ic2Crops.WEED_EX);
		for (int slot = 0; slot < CropmatronRule.SLOTS; slot++) {
			for (int row = 0; row < rows.size(); row++) {
				ItemStack stack = new ItemStack(rows.get(row));
				boolean own = row == slot / CropmatronRule.ROW_SLOTS;
				check(helper, menu.getSlot(slot).mayPlace(stack) == own && matron.canPlaceItem(slot, stack) == own,
						"slot " + slot + " and " + stack + ": takes " + menu.getSlot(slot).mayPlace(stack));
			}
			check(helper, !menu.getSlot(slot).mayPlace(new ItemStack(Items.BONE_MEAL)), "slot " + slot + " takes bone meal");
		}
		int inventorySlot = CropmatronRule.SLOTS;
		menu.getSlot(inventorySlot).set(new ItemStack(Ic2Crops.WEED_EX));
		menu.quickMoveStack(player, inventorySlot);
		check(helper, matron.getItem(6).is(Ic2Crops.WEED_EX), "the shift click put the weed-ex in " + matron.getItem(0) + matron.getItem(3));
		menu.getSlot(inventorySlot).set(new ItemStack(Ic2Crops.FERTILIZER, 3));
		menu.quickMoveStack(player, inventorySlot);
		check(helper, matron.getItem(0).is(Ic2Crops.FERTILIZER) && matron.getItem(0).getCount() == 3, "fertilizer: " + matron.getItem(0));
		menu.getSlot(inventorySlot).set(new ItemStack(Items.STONE));
		menu.quickMoveStack(player, inventorySlot);
		check(helper, menu.getSlot(inventorySlot).getItem().is(Items.STONE), "stone went into the crop-matron");
		check(helper, menu.energy() == 500, "energy on the screen: " + menu.energy());
		helper.succeed();
	}

	/** A packet above 32 EU blows the crop-matron up; 32 EU is taken. */
	@GameTest
	public void cropmatronBlowsUpAbove32Eu(GameTestHelper helper) {
		helper.setBlock(CROPMATRON, Ic2Crops.CROPMATRON);
		CropmatronBlockEntity matron = helper.getBlockEntity(CROPMATRON, CropmatronBlockEntity.class);
		int rest = matron.inject(EuSide.UP, CropmatronRule.MAX_INPUT);
		check(helper, rest == 0 && matron.rule().energy() == CropmatronRule.MAX_INPUT, "32 EU: rest " + rest);
		matron.inject(EuSide.UP, CropmatronRule.MAX_INPUT + 1);
		helper.runAfterDelay(1, () -> {
			check(helper, !helper.getBlockState(CROPMATRON).is(Ic2Crops.CROPMATRON), "the crop-matron stands");
			helper.succeed();
		});
	}

	/** The sticks stand on farmland only; with the farmland gone they break and drop one stick. */
	@GameTest
	public void cropStickStandsOnFarmland(GameTestHelper helper) {
		BlockPos stone = new BlockPos(5, 2, 5);
		helper.setBlock(stone.below(), Blocks.STONE);
		check(helper, !Ic2Crops.CROP.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(stone)),
				"the sticks stand on stone");
		plant(helper);
		check(helper, Ic2Crops.CROP.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(STICK)),
				"the sticks do not stand on farmland");
		check(helper, helper.getBlockEntity(STICK, CropBlockEntity.class).crop().species < 0, "a new stick holds a plant");
		helper.setBlock(STICK.below(), Blocks.DIRT);
		check(helper, helper.getBlockState(STICK).isAir(), "the sticks stayed on dirt: " + helper.getBlockState(STICK));
		check(helper, dropped(helper, Ic2Crops.CROP_ITEM) == 1, "sticks dropped: " + dropped(helper, Ic2Crops.CROP_ITEM));
		helper.succeed();
	}

	/**
	 * Wheat seeds on an empty stick plant wheat of size 1 with stats 1, 1, 1 and scan level 1, using
	 * one seed; three poppies are one short of a rose. More wheat seeds on the plant feed it (+25 nutrients).
	 */
	@GameTest
	public void wheatSeedPlantsWheatOnTheStick(GameTestHelper helper) {
		CropBlockEntity stick = litStick(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack poppies = new ItemStack(Items.POPPY, 3);
		check(helper, !stick.rightClick(player, poppies) && poppies.getCount() == 3, "three poppies planted a rose");
		ItemStack seeds = new ItemStack(Items.WHEAT_SEEDS, 3);
		check(helper, stick.rightClick(player, seeds), "the wheat seeds were refused");
		CropState crop = stick.crop();
		check(helper, crop.species == CropSpecies.WHEAT.id() && crop.size == 1, "planted " + crop.species + " size " + crop.size);
		check(helper, crop.growth == 1 && crop.gain == 1 && crop.resistance == 1 && crop.scanLevel == 1,
				"stats " + crop.growth + " " + crop.gain + " " + crop.resistance + " scan " + crop.scanLevel);
		check(helper, seeds.getCount() == 2, "seeds left: " + seeds.getCount());
		check(helper, stick.rightClick(player, seeds) && crop.species == CropSpecies.WHEAT.id() && crop.size == 1
				&& crop.nutrientStorage == 25 && seeds.getCount() == 1,
				"more seeds on the plant did not feed it: nutrients " + crop.nutrientStorage + ", seeds " + seeds.getCount());
		helper.succeedWhen(() -> check(helper,
				helper.getBlockState(STICK).getValue(CropBlock.SPECIES) == CropSpecies.WHEAT.id() + 1,
				"the block shows " + helper.getBlockState(STICK)));
	}

	/** Driven tick by tick, wheat in good light reaches size 2 after some crop ticks, never before the first. */
	@GameTest
	public void cropGrowsOneSizeAfterEnoughTicks(GameTestHelper helper) {
		CropBlockEntity stick = litStick(helper);
		check(helper, stick.tryPlantIn(CropSpecies.WHEAT.id(), 1, 1, 1, 1, 1), "the wheat could not be planted");
		BlockPos absolute = helper.absolutePos(STICK);
		int ticks = 0;
		while (stick.crop().size == 1 && ticks < CropRule.TICK_RATE * 200) {
			CropBlockEntity.serverTick(helper.getLevel(), absolute, helper.getBlockState(STICK), stick);
			ticks++;
		}
		check(helper, stick.crop().size == 2, "size after " + ticks + " ticks: " + stick.crop().size);
		check(helper, ticks > CropRule.TICK_RATE, "grew after " + ticks + " ticks");
		check(helper, stick.crop().growthPoints == 0, "growth points after growing: " + stick.crop().growthPoints);
		check(helper, helper.getBlockState(STICK).getValue(CropBlock.SIZE) == 2, "the block shows " + helper.getBlockState(STICK));
		helper.succeed();
	}

	/**
	 * Ripe wheat with gain 31 (harvest chance 0.95 x 1.03^31, above 2) gives at least two wheat on a
	 * right click and goes back to size 2.
	 */
	@GameTest
	public void harvestGivesTheGainAndReturnsToSizeAfterHarvest(GameTestHelper helper) {
		CropBlockEntity stick = litStick(helper);
		stick.setRandomForTest(new Random(7));
		check(helper, stick.tryPlantIn(CropSpecies.WHEAT.id(), 1, 1, 31, 1, 1), "the wheat could not be planted");
		stick.crop().size = 7;
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		check(helper, stick.rightClick(player, ItemStack.EMPTY), "the ripe wheat was not harvested");
		check(helper, stick.crop().size == 2, "size after harvest: " + stick.crop().size);
		check(helper, stick.crop().species == CropSpecies.WHEAT.id(), "the plant is gone: " + stick.crop().species);
		int wheat = dropped(helper, Items.WHEAT);
		check(helper, wheat >= 2, "wheat harvested: " + wheat);
		check(helper, !stick.rightClick(player, ItemStack.EMPTY), "unripe wheat was harvested");
		helper.succeed();
	}

	/**
	 * Picking ripe wheat of growth 10, gain 12, resistance 14 and scan level 4 gives a seed bag (the
	 * first seed chance is above 1 here) holding those stats, named after the species; the bag plants
	 * the same plant at size 1 on an empty stick and is used up.
	 */
	@GameTest
	public void seedBagKeepsTheStatsOfThePlant(GameTestHelper helper) {
		CropBlockEntity stick = litStick(helper);
		stick.setRandomForTest(new Random(11));
		check(helper, stick.tryPlantIn(CropSpecies.WHEAT.id(), 7, 10, 12, 14, 4), "the wheat could not be planted");
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		check(helper, stick.leftClick(player), "the wheat was not picked");
		check(helper, !stick.crop().hasPlant(), "the stick still holds " + stick.crop().species);
		ItemStack bag = helper.getEntities(EntityTypes.ITEM, STICK, 2.0).stream().map(ItemEntity::getItem)
				.filter(stack -> stack.is(Ic2Crops.CROP_SEED)).findFirst().orElse(ItemStack.EMPTY);
		check(helper, !bag.isEmpty(), "no seed bag was dropped");
		CropCard.Seed seed = bag.get(Ic2Crops.CROP_SEED_DATA);
		check(helper, new CropCard.Seed(CropSpecies.WHEAT.id(), 10, 12, 14, 4).equals(seed), "the bag holds " + seed);
		Component name = bag.getHoverName();
		check(helper, name.getContents() instanceof TranslatableContents named && named.getKey().equals("item.good-old-times.crop_seed.known")
				&& named.getArgs().length == 1 && "Wheat".equals(String.valueOf(named.getArgs()[0])), "the bag is named " + name);

		ItemStack held = bag.copy();
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		BlockPos absolute = helper.absolutePos(STICK);
		InteractionResult result = held.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, held,
				new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false)));
		CropState crop = stick.crop();
		check(helper, result.consumesAction(), "the bag did not plant: " + result);
		check(helper, crop.species == CropSpecies.WHEAT.id() && crop.size == 1, "planted " + crop.species + " size " + crop.size);
		check(helper, crop.growth == 10 && crop.gain == 12 && crop.resistance == 14 && crop.scanLevel == 4,
				"stats " + crop.growth + " " + crop.gain + " " + crop.resistance + " scan " + crop.scanLevel);
		check(helper, held.isEmpty(), "the bag was not used up");
		helper.succeed();
	}

	/**
	 * Two ripe pumpkins beside an empty double stick, every roll forced to its lowest: both join, a
	 * new plant of size 1 comes out and the stick becomes single.
	 */
	@GameTest
	public void twoParentsCrossIntoTheEmptyDoubleStick(GameTestHelper helper) {
		CropBlockEntity stick = litStick(helper);
		stick.crop().upgraded = true;
		for (BlockPos parent : List.of(STICK.west(), STICK.east())) {
			CropBlockEntity side = plant(helper, parent);
			check(helper, side.tryPlantIn(CropSpecies.PUMPKIN.id(), 4, 5, 5, 5, 0), "no pumpkin at " + parent);
		}
		stick.setRandomForTest(LOWEST);
		BlockPos absolute = helper.absolutePos(STICK);
		for (int i = 0; i < CropRule.TICK_RATE && !stick.crop().hasPlant(); i++) {
			CropBlockEntity.serverTick(helper.getLevel(), absolute, helper.getBlockState(STICK), stick);
		}
		CropState crop = stick.crop();
		check(helper, crop.species > 0 && crop.size == 1, "after a crop tick the stick holds " + crop.species + " size " + crop.size);
		check(helper, !crop.upgraded, "the stick is still double");
		check(helper, helper.getBlockState(STICK).getValue(CropBlock.SPECIES) == crop.species + 1,
				"the block shows " + helper.getBlockState(STICK));
		helper.succeed();
	}

	/**
	 * A weed of size 2 and growth 31 spreads on its crop tick; with the side roll forced to west, the
	 * empty stick there becomes a weed of size 1 with growth 31 and shows it.
	 */
	@GameTest
	public void weedOvergrowsAnEmptyNeighbour(GameTestHelper helper) {
		CropBlockEntity weed = litStick(helper);
		weed.crop().species = CropSpecies.WEED.id();
		weed.crop().size = 2;
		weed.crop().growth = 31;
		CropBlockEntity west = plant(helper, STICK.west());
		weed.setRandomForTest(new RandomGenerator() {
			@Override
			public long nextLong() {
				return 0L;
			}

			@Override
			public int nextInt(int bound) {
				return bound == 4 ? 1 : 0;
			}
		});
		BlockPos absolute = helper.absolutePos(STICK);
		for (int i = 0; i < CropRule.TICK_RATE && !west.crop().hasPlant(); i++) {
			CropBlockEntity.serverTick(helper.getLevel(), absolute, helper.getBlockState(STICK), weed);
		}
		CropState crop = west.crop();
		check(helper, crop.species == CropSpecies.WEED.id() && crop.size == 1 && crop.growth == 31,
				"the west stick holds " + crop.species + " size " + crop.size + " growth " + crop.growth);
		helper.succeedWhen(() -> check(helper, helper.getBlockState(STICK.west()).getValue(CropBlock.SPECIES) == CropSpecies.WEED.id() + 1,
				"the west stick shows " + helper.getBlockState(STICK.west())));
	}

	/**
	 * Bone meal by hand gives 100 nutrients and is used; with 100 stored neither bone meal nor
	 * fertilizer is taken. A machine adds 90.
	 */
	@GameTest
	public void fertilizerFillsTheNutrientStorage(GameTestHelper helper) {
		CropBlockEntity stick = litStick(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack boneMeal = new ItemStack(Items.BONE_MEAL, 2);
		check(helper, stick.rightClick(player, boneMeal), "the bone meal was refused");
		check(helper, stick.crop().nutrientStorage == 100, "nutrients after bone meal: " + stick.crop().nutrientStorage);
		check(helper, boneMeal.getCount() == 1, "bone meal left: " + boneMeal.getCount());
		ItemStack fertilizer = new ItemStack(Ic2Crops.FERTILIZER, 2);
		check(helper, !stick.rightClick(player, fertilizer) && fertilizer.getCount() == 2, "a full stick took fertilizer");
		check(helper, !stick.rightClick(player, boneMeal) && boneMeal.getCount() == 1, "a full stick took bone meal");
		stick.crop().nutrientStorage = 0;
		check(helper, stick.applyFertilizer(false) && stick.crop().nutrientStorage == 90,
				"nutrients by machine: " + stick.crop().nutrientStorage);
		helper.succeed();
	}

	/** A full hydration cell by hand fills an empty stick to 200 water and wears by 200; weed-ex wears by one use. */
	@GameTest
	public void hydrationCellAndWeedExWearByWhatTheyGive(GameTestHelper helper) {
		CropBlockEntity stick = litStick(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack cell = new ItemStack(Ic2Crops.HYDRATION_CELL);
		check(helper, stick.rightClick(player, cell), "the hydration cell was refused");
		check(helper, stick.crop().waterStorage == 200, "water: " + stick.crop().waterStorage);
		check(helper, cell.getDamageValue() == 200, "cell wear: " + cell.getDamageValue());
		ItemStack weedEx = new ItemStack(Ic2Crops.WEED_EX);
		check(helper, stick.rightClick(player, weedEx), "the weed-ex was refused");
		check(helper, stick.crop().weedExStorage == 50 && weedEx.getDamageValue() == 1,
				"weed-ex stored " + stick.crop().weedExStorage + ", can wear " + weedEx.getDamageValue());
		helper.succeed();
	}

	/**
	 * Every item a species gives when it can be harvested, at every size and over many rolls, and
	 * every seed it drops (base stats and bred stats), names a registered item in a count of one or
	 * more: an unknown id would drop nothing.
	 */
	@GameTest
	public void everySpeciesGainIsARegisteredItem(GameTestHelper helper) {
		CropBlockEntity site = litStick(helper);
		Set<String> unknown = new TreeSet<>();
		int checked = 0;
		for (CropCard card : CropSpecies.all()) {
			for (int size = 1; size <= card.maxSize(); size++) {
				for (long seed = 0; seed < 32; seed++) {
					CropState crop = new CropState();
					crop.species = card.id();
					crop.size = size;
					crop.growth = seed % 2 == 0 ? 0 : 10;
					Random random = new Random(seed);
					CropCard.Drop gain = card.canBeHarvested(crop) ? card.gain(crop, site, random) : null;
					for (CropCard.Drop drop : new CropCard.Drop[] {gain, card.seeds(crop, random)}) {
						if (drop != null) {
							checked++;
							if (CropBlockEntity.stackOf(new CropCard.Drop(drop.item(), 1, drop.seed())).isEmpty() || drop.count() < 1) {
								unknown.add(card.name() + ": " + drop.count() + " " + drop.item());
							}
						}
					}
				}
			}
		}
		check(helper, checked > 0, "no drop was checked");
		check(helper, unknown.isEmpty(), "drops naming no item: " + unknown);
		helper.succeed();
	}

	/** Eating a terra wart takes away nausea, mining fatigue, hunger, slowness and weakness, and leaves other effects. */
	@GameTest
	public void terraWartCuresTheBadEffects(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (Holder<MobEffect> effect : TerraWartItem.CURES) {
			player.addEffect(new MobEffectInstance(effect, 600));
		}
		player.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
		ItemStack wart = new ItemStack(Ic2Crops.TERRA_WART, 2);
		wart.finishUsingItem(helper.getLevel(), player);
		for (Holder<MobEffect> effect : TerraWartItem.CURES) {
			check(helper, !player.hasEffect(effect), "still has " + effect.getRegisteredName());
		}
		check(helper, player.hasEffect(MobEffects.POISON), "the poison went too");
		check(helper, wart.getCount() == 1, "warts left: " + wart.getCount());
		helper.succeed();
	}

	/**
	 * The client's guess from the block state: an empty stick passes a seed bag, a bare hand and a
	 * stone to the item, takes a crop stick or wheat seeds; a planted stick takes the bare hand.
	 */
	@GameTest
	public void clientGuessFollowsTheBlockState(GameTestHelper helper) {
		BlockState empty = Ic2Crops.CROP.defaultBlockState();
		check(helper, !CropBlockEntity.mayUse(empty, CropSeedItem.of(new CropCard.Seed(1, 1, 1, 1, 1))), "a seed bag");
		check(helper, !CropBlockEntity.mayUse(empty, ItemStack.EMPTY), "a bare hand on an empty stick");
		check(helper, !CropBlockEntity.mayUse(empty, new ItemStack(Items.STONE)), "stone on an empty stick");
		check(helper, CropBlockEntity.mayUse(empty, new ItemStack(Ic2Crops.CROP_ITEM)), "a crop stick on a single stick");
		check(helper, !CropBlockEntity.mayUse(empty.setValue(CropBlock.DOUBLE, true), new ItemStack(Ic2Crops.CROP_ITEM)),
				"a crop stick on a double stick");
		check(helper, CropBlockEntity.mayUse(empty, new ItemStack(Items.WHEAT_SEEDS)), "wheat seeds");
		check(helper, CropBlockEntity.mayUse(empty.setValue(CropBlock.SPECIES, CropSpecies.WHEAT.id() + 1), ItemStack.EMPTY),
				"a bare hand on a plant");
		helper.succeed();
	}

	/**
	 * A ripe Redwheat (size 7) shines at light 7 and gives a redstone signal of 15 to its sides; at
	 * size 6 it gives neither.
	 */
	@GameTest
	public void ripeRedwheatShinesAndPowers(GameTestHelper helper) {
		CropBlockEntity stick = plant(helper, STICK);
		BlockPos absolute = helper.absolutePos(STICK);
		stick.crop().species = CropSpecies.REDWHEAT.id();
		stick.crop().size = 6;
		stick.crop().dirty = true;
		CropBlockEntity.serverTick(helper.getLevel(), absolute, helper.getBlockState(STICK), stick);
		BlockState young = helper.getBlockState(STICK);
		check(helper, young.getLightEmission() == 0, "size 6 shines at " + young.getLightEmission());
		check(helper, helper.getLevel().getBestNeighborSignal(absolute.east()) == 0, "size 6 gives a signal");
		stick.crop().size = 7;
		stick.crop().dirty = true;
		CropBlockEntity.serverTick(helper.getLevel(), absolute, helper.getBlockState(STICK), stick);
		BlockState ripe = helper.getBlockState(STICK);
		check(helper, ripe.getLightEmission() == 7, "size 7 shines at " + ripe.getLightEmission());
		int signal = helper.getLevel().getBestNeighborSignal(absolute.east());
		check(helper, signal == 15, "size 7 gives a signal of " + signal);
		helper.succeedWhen(() -> {
			int light = helper.getLevel().getBrightness(LightLayer.BLOCK, helper.absolutePos(STICK.north()));
			check(helper, light == 6, "block light beside the ripe plant is " + light);
		});
	}

	/**
	 * A sprinting player tramples the plant when both rolls go against it (1 in 100, then over the
	 * resistance out of 40): the farmland turns to dirt and the stick breaks. Walking does nothing.
	 */
	@GameTest
	public void sprintingTramplesThePlant(GameTestHelper helper) {
		CropBlockEntity stick = litStick(helper);
		stick.tryPlantIn(CropSpecies.WHEAT.id(), 3, 1, 1, 5, 0);
		stick.setRandomForTest(new RandomGenerator() {
			@Override
			public long nextLong() {
				return 0L;
			}

			@Override
			public int nextInt(int bound) {
				return bound == 100 ? 0 : bound - 1;
			}
		});
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setSprinting(false);
		stick.walkedThrough(player);
		check(helper, stick.crop().hasPlant(), "walking trampled the plant");
		check(helper, helper.getBlockState(STICK.below()).is(Blocks.FARMLAND), "walking turned the farmland");
		player.setSprinting(true);
		stick.walkedThrough(player);
		check(helper, !stick.crop().hasPlant(), "sprinting left the plant");
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(STICK.below()).is(Blocks.DIRT), "below is " + helper.getBlockState(STICK.below()));
			check(helper, !helper.getBlockState(STICK).is(Ic2Crops.CROP), "the stick still stands");
		});
	}

	/**
	 * A carrot on an empty lit stick plants the carrot species of size 1 with stats 1, 1, 1 and scan
	 * level 1, using one carrot. Planted once the light at the stick is there (not on tick 0).
	 */
	@GameTest
	public void carrotPlantsCarrotOnTheStick(GameTestHelper helper) {
		CropBlockEntity stick = litStick(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack carrots = new ItemStack(Items.CARROT, 2);
		helper.succeedWhen(() -> {
			CropState crop = stick.crop();
			if (!crop.hasPlant()) {
				check(helper, stick.rightClick(player, carrots), "the carrot was refused");
			}
			check(helper, crop.species == ModernCropSpecies.CARROT.id() && crop.size == 1,
					"planted " + crop.species + " size " + crop.size);
			check(helper, crop.growth == 1 && crop.gain == 1 && crop.resistance == 1 && crop.scanLevel == 1,
					"stats " + crop.growth + " " + crop.gain + " " + crop.resistance + " scan " + crop.scanLevel);
			check(helper, carrots.getCount() == 1, "carrots left: " + carrots.getCount());
			check(helper, helper.getBlockState(STICK).getValue(CropBlock.SPECIES) == ModernCropSpecies.CARROT.id() + 1,
					"the block shows " + helper.getBlockState(STICK));
		});
	}

	/**
	 * A sweet berry crop pricks (1 damage) and slows a living thing inside it from size 2, and even a
	 * sprinting player does not trample it; at size 1 it does nothing.
	 */
	@GameTest
	public void sweetBerryCropHurtsWhatWalksThroughIt(GameTestHelper helper) {
		CropBlockEntity stick = plant(helper, STICK);
		BlockPos absolute = helper.absolutePos(STICK);
		stick.setRandomForTest(LOWEST);
		stick.crop().species = ModernCropSpecies.SWEET_BERRY.id();
		stick.crop().size = 1;
		stick.crop().dirty = true;
		CropBlockEntity.serverTick(helper.getLevel(), absolute, helper.getBlockState(STICK), stick);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setSprinting(true);
		float health = player.getHealth();
		stick.walkedThrough(player);
		player.fallDistance = 5.0;
		helper.getBlockState(STICK).entityInside(helper.getLevel(), absolute, player, InsideBlockEffectApplier.NOOP, true);
		check(helper, player.getHealth() == health, "size 1 hurt: " + player.getHealth());
		check(helper, player.fallDistance == 5.0, "size 1 slowed the player");

		stick.crop().size = 2;
		stick.crop().dirty = true;
		CropBlockEntity.serverTick(helper.getLevel(), absolute, helper.getBlockState(STICK), stick);
		stick.walkedThrough(player);
		check(helper, player.getHealth() == health - 1.0F, "size 2: health " + player.getHealth() + " from " + health);
		helper.getBlockState(STICK).entityInside(helper.getLevel(), absolute, player, InsideBlockEffectApplier.NOOP, true);
		check(helper, player.fallDistance == 0.0, "size 2 did not slow the player");
		check(helper, stick.crop().hasPlant() && stick.crop().size == 2, "the sprinting player trampled the berry");
		helper.succeedWhen(() -> check(helper, helper.getBlockState(STICK.below()).is(Blocks.FARMLAND),
				"below is " + helper.getBlockState(STICK.below())));
	}

	/** A fox and a bee moving through a full-size sweet berry crop are neither slowed nor hurt; a zombie is both. */
	@GameTest
	public void sweetBerryCropSparesFoxAndBee(GameTestHelper helper) {
		sweetBerry(helper, 4);
		for (Mob spared : List.of(helper.spawnWithNoFreeWill(EntityTypes.FOX, STICK), helper.spawnWithNoFreeWill(EntityTypes.BEE, STICK))) {
			float health = spared.getHealth();
			moveInside(helper, spared);
			check(helper, spared.fallDistance == 5.0, spared + " was slowed");
			check(helper, spared.getHealth() == health, spared + " was hurt: " + spared.getHealth() + " from " + health);
			spared.discard();
		}
		Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, STICK);
		float health = zombie.getHealth();
		moveInside(helper, zombie);
		check(helper, zombie.fallDistance == 0.0, "the zombie was not slowed");
		check(helper, zombie.getHealth() < health, "the zombie was not hurt");
		check(helper, zombie.getLastDamageSource() != null && zombie.getLastDamageSource().is(DamageTypes.SWEET_BERRY_BUSH),
				"hurt by " + zombie.getLastDamageSource());
		zombie.discard();
		helper.succeed();
	}

	/** The crop acts on {@code entity}, which has just moved a tenth of a block inside it; slowed, it loses its fall distance. */
	private static void moveInside(GameTestHelper helper, LivingEntity entity) {
		entity.setPos(entity.position().add(0.1, 0.0, 0.0));
		entity.fallDistance = 5.0;
		helper.getBlockState(STICK).entityInside(helper.getLevel(), helper.absolutePos(STICK), entity, InsideBlockEffectApplier.NOOP, true);
	}

	/** A zombie standing still in a full-size sweet berry crop keeps its health for 40 ticks; pushed through it, it is hurt. */
	@GameTest(maxTicks = 100)
	public void sweetBerryCropHurtsOnlyAMovingEntity(GameTestHelper helper) {
		sweetBerry(helper, 4);
		Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, STICK);
		// Something on its head keeps the sun from burning it.
		zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CARVED_PUMPKIN));
		float health = zombie.getHealth();
		helper.startSequence()
				.thenExecuteFor(40, () -> check(helper, zombie.getHealth() == health, "standing still: " + zombie.getHealth() + " from " + health))
				.thenExecute(() -> {
					check(helper, helper.getBlockState(STICK).is(Ic2Crops.CROP) && zombie.getBoundingBox().intersects(new AABB(helper.absolutePos(STICK))),
							"the zombie is not in the crop: " + zombie.position() + ", " + helper.getBlockState(STICK));
					zombie.setDeltaMovement(0.3, 0.0, 0.0);
				})
				.thenWaitUntil(() -> check(helper, zombie.getHealth() < health, "pushed through: " + zombie.getHealth()))
				.thenExecute(() -> check(helper, zombie.getLastDamageSource() != null && zombie.getLastDamageSource().is(DamageTypes.SWEET_BERRY_BUSH),
						"hurt by " + zombie.getLastDamageSource()))
				.thenSucceed();
	}

	/** A sweet berry crop of that size at {@link #STICK}, its block state up to date. */
	private static void sweetBerry(GameTestHelper helper, int size) {
		CropBlockEntity stick = plant(helper, STICK);
		stick.crop().species = ModernCropSpecies.SWEET_BERRY.id();
		stick.crop().size = size;
		stick.crop().dirty = true;
		CropBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(STICK), helper.getBlockState(STICK), stick);
		check(helper, helper.getBlockState(STICK).getValue(CropBlock.SIZE) == size, "the block shows " + helper.getBlockState(STICK));
	}

	/** The glow berry gives off no light at size 2 and light 14 at size 3 (13 beside it). */
	@GameTest
	public void glowBerryLightsUpAtFullSize(GameTestHelper helper) {
		CropBlockEntity stick = plant(helper, STICK);
		BlockPos absolute = helper.absolutePos(STICK);
		stick.crop().species = ModernCropSpecies.GLOW_BERRY.id();
		stick.crop().size = 2;
		stick.crop().dirty = true;
		CropBlockEntity.serverTick(helper.getLevel(), absolute, helper.getBlockState(STICK), stick);
		check(helper, helper.getBlockState(STICK).getLightEmission() == 0,
				"size 2 shines at " + helper.getBlockState(STICK).getLightEmission());
		stick.crop().size = 3;
		stick.crop().dirty = true;
		CropBlockEntity.serverTick(helper.getLevel(), absolute, helper.getBlockState(STICK), stick);
		check(helper, helper.getBlockState(STICK).getLightEmission() == 14,
				"size 3 shines at " + helper.getBlockState(STICK).getLightEmission());
		helper.succeedWhen(() -> {
			int light = helper.getLevel().getBrightness(LightLayer.BLOCK, helper.absolutePos(STICK.north()));
			check(helper, light == 13, "block light beside the ripe glow berry is " + light);
		});
	}

	/**
	 * In the cropnalyzer, a bag of scan level 0 goes out at level 1 for 10 EU of the RE battery, then
	 * level 1 to 2 for 90; a bag at level 4 goes out for free; a battery holding less than the cost
	 * is drained and the bag stays. Only seed bags go in, nothing goes in the output, and the slots
	 * are kept in the cropnalyzer when the screen closes.
	 */
	@GameTest
	public void cropnalyzerRaisesTheScanLevelOfASeedBag(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack cropnalyzer = new ItemStack(Ic2Crops.CROPNALYZER);
		player.setItemInHand(InteractionHand.MAIN_HAND, cropnalyzer);
		CropnalyzerMenu menu = CropnalyzerMenu.server(1, player.getInventory(), cropnalyzer);
		ItemStack battery = Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY);
		int full = Ic2Electric.charge(battery);
		check(helper, menu.getSlot(CropnalyzerMenu.ENERGY).mayPlace(battery), "the energy slot refuses a battery");
		check(helper, !menu.getSlot(CropnalyzerMenu.INPUT).mayPlace(new ItemStack(Items.WHEAT_SEEDS)), "the input takes wheat seeds");
		check(helper, !menu.getSlot(CropnalyzerMenu.OUTPUT).mayPlace(CropSeedItem.of(new CropCard.Seed(1, 1, 1, 1, 0))),
				"the output takes a bag");
		check(helper, !menu.getSlot(CropnalyzerMenu.SLOTS).mayPickup(player), "the held cropnalyzer can be picked up");
		menu.getSlot(CropnalyzerMenu.ENERGY).set(battery);
		int wheat = CropSpecies.WHEAT.id();
		menu.getSlot(CropnalyzerMenu.INPUT).set(CropSeedItem.of(new CropCard.Seed(wheat, 3, 4, 5, 0)));
		menu.scan();
		check(helper, menu.getSlot(CropnalyzerMenu.INPUT).getItem().isEmpty(), "the bag stayed in the input");
		CropCard.Seed out = menu.shown();
		check(helper, out != null && out.scanLevel() == 1 && out.growth() == 3 && out.gain() == 4 && out.resistance() == 5,
				"out: " + out);
		check(helper, Ic2Electric.charge(battery) == full - 10, "battery after level 1: " + Ic2Electric.charge(battery));

		ItemStack bag = menu.getSlot(CropnalyzerMenu.OUTPUT).getItem();
		menu.getSlot(CropnalyzerMenu.OUTPUT).set(ItemStack.EMPTY);
		menu.getSlot(CropnalyzerMenu.INPUT).set(bag);
		menu.scan();
		check(helper, menu.shown() != null && menu.shown().scanLevel() == 2, "out: " + menu.shown());
		check(helper, Ic2Electric.charge(battery) == full - 100, "battery after level 2: " + Ic2Electric.charge(battery));

		menu.getSlot(CropnalyzerMenu.OUTPUT).set(ItemStack.EMPTY);
		menu.getSlot(CropnalyzerMenu.INPUT).set(CropSeedItem.of(new CropCard.Seed(wheat, 1, 1, 1, 4)));
		menu.scan();
		check(helper, menu.shown() != null && menu.shown().scanLevel() == 4, "level 4 out: " + menu.shown());
		check(helper, Ic2Electric.charge(battery) == full - 100, "level 4 cost: " + (full - 100 - Ic2Electric.charge(battery)));

		menu.getSlot(CropnalyzerMenu.OUTPUT).set(ItemStack.EMPTY);
		ItemStack weak = new ItemStack(Ic2ElectricItems.RE_BATTERY);
		Ic2Electric.charge(weak, 5, Integer.MAX_VALUE, true, false);
		menu.getSlot(CropnalyzerMenu.ENERGY).set(weak);
		menu.getSlot(CropnalyzerMenu.INPUT).set(CropSeedItem.of(new CropCard.Seed(wheat, 1, 1, 1, 0)));
		menu.scan();
		check(helper, menu.getSlot(CropnalyzerMenu.INPUT).getItem().is(Ic2Crops.CROP_SEED) && menu.shown() == null,
				"a 5 EU battery scanned the bag");
		check(helper, Ic2Electric.charge(weak) == 0, "the short battery kept " + Ic2Electric.charge(weak));

		menu.removed(player);
		CropnalyzerMenu again = CropnalyzerMenu.server(2, player.getInventory(), cropnalyzer);
		check(helper, again.getSlot(CropnalyzerMenu.INPUT).getItem().is(Ic2Crops.CROP_SEED)
				&& again.getSlot(CropnalyzerMenu.ENERGY).getItem().is(Ic2ElectricItems.RE_BATTERY),
				"the cropnalyzer forgot its slots");
		helper.succeed();
	}

	/** The cropnalyzer's screen stays open only while the player still carries the stack it was opened with. */
	@GameTest
	public void cropnalyzerScreenClosesWhenTheStackLeavesThePlayer(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack cropnalyzer = new ItemStack(Ic2Crops.CROPNALYZER);
		player.setItemInHand(InteractionHand.MAIN_HAND, cropnalyzer);
		CropnalyzerMenu menu = CropnalyzerMenu.server(1, player.getInventory(), cropnalyzer);
		check(helper, menu.stillValid(player), "closed with the cropnalyzer in hand");
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setItemInHand(InteractionHand.OFF_HAND, cropnalyzer);
		check(helper, menu.stillValid(player), "closed with the cropnalyzer in the off hand");
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		check(helper, !menu.stillValid(player), "open with the cropnalyzer gone");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Crops.CROPNALYZER));
		check(helper, !menu.stillValid(player), "open with another cropnalyzer in hand");
		helper.succeed();
	}

	/**
	 * No click takes the open cropnalyzer out of its place: a number-key swap onto its hotbar slot
	 * and an off-hand swap do nothing. Shift clicks send a seed bag to the input, a battery to the
	 * energy slot, leave stone in the hotbar, and bring the output back to the hotbar.
	 */
	@GameTest
	public void cropnalyzerClicksKeepItInHandAndShiftClicksSortItems(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack cropnalyzer = new ItemStack(Ic2Crops.CROPNALYZER);
		player.getInventory().setItem(0, cropnalyzer);
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.STONE));
		CropnalyzerMenu menu = CropnalyzerMenu.server(1, player.getInventory(), cropnalyzer);
		int hotbar = CropnalyzerMenu.SLOTS;
		ItemStack bag = CropSeedItem.of(new CropCard.Seed(CropSpecies.WHEAT.id(), 1, 1, 1, 0));
		menu.getSlot(CropnalyzerMenu.INPUT).set(bag);

		menu.clicked(CropnalyzerMenu.INPUT, 0, ContainerInput.SWAP, player);
		check(helper, player.getInventory().getItem(0) == cropnalyzer && menu.getSlot(CropnalyzerMenu.INPUT).getItem() == bag,
				"the number-key swap moved the cropnalyzer: hotbar " + player.getInventory().getItem(0));
		menu.clicked(hotbar, Inventory.SLOT_OFFHAND, ContainerInput.SWAP, player);
		check(helper, player.getInventory().getItem(0) == cropnalyzer && player.getOffhandItem().is(Items.STONE),
				"the off-hand swap moved the cropnalyzer: hotbar " + player.getInventory().getItem(0));
		check(helper, menu.quickMoveStack(player, hotbar).isEmpty() && player.getInventory().getItem(0) == cropnalyzer,
				"the shift click moved the cropnalyzer");

		menu.getSlot(CropnalyzerMenu.INPUT).set(ItemStack.EMPTY);
		menu.getSlot(hotbar + 1).set(bag);
		menu.quickMoveStack(player, hotbar + 1);
		check(helper, menu.getSlot(CropnalyzerMenu.INPUT).getItem().is(Ic2Crops.CROP_SEED) && menu.getSlot(hotbar + 1).getItem().isEmpty(),
				"the bag did not go to the input");
		menu.getSlot(hotbar + 2).set(Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY));
		menu.quickMoveStack(player, hotbar + 2);
		check(helper, menu.getSlot(CropnalyzerMenu.ENERGY).getItem().is(Ic2ElectricItems.RE_BATTERY), "the battery did not go to the energy slot");
		menu.getSlot(hotbar + 3).set(new ItemStack(Items.STONE));
		check(helper, menu.quickMoveStack(player, hotbar + 3).isEmpty() && menu.getSlot(hotbar + 3).getItem().is(Items.STONE),
				"stone went into the cropnalyzer");
		menu.scan();
		menu.quickMoveStack(player, CropnalyzerMenu.OUTPUT);
		check(helper, menu.getSlot(CropnalyzerMenu.OUTPUT).getItem().isEmpty() && menu.getSlot(hotbar + 1).getItem().is(Ic2Crops.CROP_SEED),
				"the scanned bag did not come back to the hotbar: " + menu.getSlot(hotbar + 1).getItem());
		helper.succeed();
	}

	/**
	 * The cropnalyzer on a plant names it without harvesting: "Unknown Crop" at scan level 0, the
	 * name from level 1, the name with growth, gain and resistance from level 4.
	 */
	@GameTest
	public void cropnalyzerNamesTheCropOnAStick(GameTestHelper helper) {
		CropBlockEntity stick = plant(helper, STICK);
		CropState crop = stick.crop();
		crop.species = CropSpecies.WHEAT.id();
		crop.size = 7;
		crop.growth = 3;
		crop.gain = 4;
		crop.resistance = 5;
		crop.scanLevel = 0;
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack cropnalyzer = new ItemStack(Ic2Crops.CROPNALYZER);
		check(helper, stick.rightClick(player, cropnalyzer) && crop.species == CropSpecies.WHEAT.id() && crop.size == 7,
				"the cropnalyzer harvested or was refused: size " + crop.size);
		check(helper, CropnalyzerItem.report(crop).getContents() instanceof TranslatableContents unknown
				&& unknown.getKey().equals(CropnalyzerItem.UNKNOWN_CROP), "level 0: " + CropnalyzerItem.report(crop));
		crop.scanLevel = 3;
		check(helper, CropnalyzerItem.report(crop).getString().equals("Wheat"), "level 3: " + CropnalyzerItem.report(crop).getString());
		crop.scanLevel = 4;
		Component stats = CropnalyzerItem.report(crop);
		check(helper, stats.getContents() instanceof TranslatableContents known && known.getKey().equals(CropnalyzerItem.CROP_STATS)
				&& List.of(known.getArgs()).equals(List.of("Wheat", 3, 4, 5)), "level 4: " + stats);
		helper.succeed();
	}

	/** Every roll at its lowest: each bounded draw gives 0, each float 0. */
	private static final RandomGenerator LOWEST = () -> 0L;

	/** A stick on wet farmland with glowstone beside it (light 14 at the stick). */
	private static CropBlockEntity litStick(GameTestHelper helper) {
		plant(helper);
		helper.setBlock(STICK.south(), Blocks.GLOWSTONE);
		return helper.getBlockEntity(STICK, CropBlockEntity.class);
	}

	/** Wet farmland with a crop stick on it at {@link #STICK}. */
	private static void plant(GameTestHelper helper) {
		plant(helper, STICK);
	}

	/** Wet farmland with a crop stick on it at {@code pos}. */
	private static CropBlockEntity plant(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE));
		helper.setBlock(pos, Ic2Crops.CROP);
		return helper.getBlockEntity(pos, CropBlockEntity.class);
	}

	/** How many of {@code item} lie around {@link #STICK}. */
	private static int dropped(GameTestHelper helper, Item item) {
		List<ItemEntity> items = helper.getEntities(EntityTypes.ITEM, STICK, 2.0);
		return items.stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
