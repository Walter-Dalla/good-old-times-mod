package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import com.goodoldtimes.forestry.CarpenterBlockEntity;
import com.goodoldtimes.forestry.CrateItem;
import com.goodoldtimes.forestry.ForestryBeeProducts;
import com.goodoldtimes.forestry.ForestryCrates;
import com.goodoldtimes.forestry.ForestryGear;
import com.goodoldtimes.forestry.ForestryRecipes;
import com.goodoldtimes.forestry.ForestryWorkshop;
import com.goodoldtimes.forestry.InfuserMenu;
import com.goodoldtimes.forestry.factory.CarpenterRule;
import com.goodoldtimes.forestry.storage.InfuserRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Forestry's tools and other gear. */
public class ForestryGearGameTests {
	/** The block a tool breaks. */
	private static final BlockPos BROKEN = new BlockPos(3, 2, 3);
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

	/** The last use of the pickaxe breaks a block; its remains fall from the player's eyes, free to pick up, and the hand stays empty. */
	@GameTest
	public void bronzePickaxeLeavesItsRemains(GameTestHelper helper) {
		withPlayer(helper, player -> {
			ItemStack pickaxe = lastUse(ForestryGear.FORESTRY_BRONZE_PICKAXE);
			check(helper, pickaxe.getMaxDamage() == 200, "uses " + pickaxe.getMaxDamage());
			player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
			breakBlock(helper, player, Blocks.COBBLESTONE);
			check(helper, player.getMainHandItem().isEmpty(), "the hand holds " + player.getMainHandItem());
			ItemEntity remains = onlyDrop(helper, ForestryGear.BROKEN_BRONZE_PICKAXE);
			check(helper, Math.abs(remains.getY() - (player.getEyeY() - 0.125)) < 0.001, "the remains are at " + remains.getY());
			check(helper, !remains.hasPickUpDelay(), "the remains may not be picked up at once");
			onlyDrop(helper, Items.COBBLESTONE);

			player.setItemInHand(InteractionHand.MAIN_HAND, lastUse(ForestryGear.FORESTRY_BRONZE_SHOVEL));
			breakBlock(helper, player, Blocks.DIRT);
			onlyDrop(helper, ForestryGear.BROKEN_BRONZE_SHOVEL);
		});
	}

	/** A shovel that breaks in the off hand, making a path, leaves its remains too; the main hand is not touched. */
	@GameTest
	public void offHandShovelLeavesItsRemains(GameTestHelper helper) {
		withPlayer(helper, player -> {
			helper.setBlock(BROKEN, Blocks.GRASS_BLOCK);
			helper.setBlock(BROKEN.above(), Blocks.AIR);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH, 3));
			player.setItemInHand(InteractionHand.OFF_HAND, lastUse(ForestryGear.FORESTRY_BRONZE_SHOVEL));
			BlockPos ground = helper.absolutePos(BROKEN);
			player.gameMode.useItemOn(player, helper.getLevel(), player.getOffhandItem(), InteractionHand.OFF_HAND,
					new BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), Direction.UP, ground, false));
			helper.assertBlockPresent(Blocks.DIRT_PATH, BROKEN);
			check(helper, player.getOffhandItem().isEmpty(), "the off hand holds " + player.getOffhandItem());
			check(helper, player.getMainHandItem().is(Items.TORCH) && player.getMainHandItem().getCount() == 3, "the hand holds " + player.getMainHandItem());
			onlyDrop(helper, ForestryGear.BROKEN_BRONZE_SHOVEL);
		});
	}

	/** Only a player's tool leaves remains, as in the original. */
	@GameTest
	public void toolOfAMobLeavesNothing(GameTestHelper helper) {
		Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(2, 1, 3));
		ItemStack pickaxe = lastUse(ForestryGear.FORESTRY_BRONZE_PICKAXE);
		zombie.setItemSlot(EquipmentSlot.MAINHAND, pickaxe);
		pickaxe.hurtAndBreak(1, zombie, EquipmentSlot.MAINHAND);
		check(helper, zombie.getMainHandItem().isEmpty(), "the pickaxe did not break");
		check(helper, helper.getEntities(EntityTypes.ITEM).isEmpty(), "on the ground: " + helper.getEntities(EntityTypes.ITEM));
		zombie.discard();
		helper.succeed();
	}

	/** A second pickaxe above the hand comes down into it, and the remains of the first still fall. */
	@GameTest
	public void storedPickaxeReplacesTheBrokenOne(GameTestHelper helper) {
		withPlayer(helper, player -> {
			int hand = player.getInventory().getSelectedSlot();
			int above = hand + 3 * Inventory.SELECTION_SIZE;
			ItemStack stored = new ItemStack(ForestryGear.FORESTRY_BRONZE_PICKAXE);
			stored.setDamageValue(7);
			player.getInventory().setItem(above, stored);
			player.setItemInHand(InteractionHand.MAIN_HAND, lastUse(ForestryGear.FORESTRY_BRONZE_PICKAXE));
			breakBlock(helper, player, Blocks.COBBLESTONE);
			ItemStack held = player.getMainHandItem();
			check(helper, held.is(ForestryGear.FORESTRY_BRONZE_PICKAXE) && held.getDamageValue() == 7, "the hand holds " + held);
			check(helper, player.getInventory().getItem(above).isEmpty(), "the stored pickaxe did not leave its slot");
			onlyDrop(helper, ForestryGear.BROKEN_BRONZE_PICKAXE);
		});
	}

	/** One use for each block, a plant that breaks at once included, and none for a hit, which hurts as the bare hand. */
	@GameTest
	public void bronzeShovelWearsOnSoftBlocks(GameTestHelper helper) {
		withPlayer(helper, player -> {
			ItemStack shovel = new ItemStack(ForestryGear.FORESTRY_BRONZE_SHOVEL);
			player.setItemInHand(InteractionHand.MAIN_HAND, shovel);
			breakBlock(helper, player, Blocks.DIRT);
			check(helper, shovel.getDamageValue() == 1, "wear after dirt " + shovel.getDamageValue());
			helper.setBlock(BROKEN.below(), Blocks.DIRT);
			breakBlock(helper, player, Blocks.SHORT_GRASS);
			check(helper, shovel.getDamageValue() == 2, "wear after a plant " + shovel.getDamageValue());

			Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(2, 1, 3));
			float health = cow.getHealth();
			player.attack(cow);
			check(helper, cow.getHealth() < health && cow.getHealth() >= health - 1.0F, "the hit left " + cow.getHealth() + " of " + health);
			check(helper, shovel.getDamageValue() == 2, "wear after a hit " + shovel.getDamageValue());
			cow.discard();
		});
	}

	/** The pickaxe harvests as a diamond one, six times as fast as the hand, but obsidian and redstone ore no faster. */
	@GameTest
	public void bronzeToolsHarvestAsDiamondOnes(GameTestHelper helper) {
		ItemStack pickaxe = new ItemStack(ForestryGear.FORESTRY_BRONZE_PICKAXE);
		for (Block block : List.of(Blocks.STONE, Blocks.DIAMOND_ORE, Blocks.FURNACE, Blocks.ICE)) {
			checkDigs(helper, pickaxe, block, 6.0F);
		}
		for (Block block : List.of(Blocks.OBSIDIAN, Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE)) {
			checkDigs(helper, pickaxe, block, 1.0F);
		}
		check(helper, pickaxe.getDestroySpeed(Blocks.DIRT.defaultBlockState()) == 1.0F, "the pickaxe is fast on dirt");
		ItemStack shovel = new ItemStack(ForestryGear.FORESTRY_BRONZE_SHOVEL);
		for (Block block : List.of(Blocks.DIRT, Blocks.SNOW, Blocks.SOUL_SAND)) {
			checkDigs(helper, shovel, block, 6.0F);
		}
		check(helper, !shovel.isCorrectToolForDrops(Blocks.STONE.defaultBlockState()), "the shovel harvests stone");
		check(helper, !pickaxe.isEnchantable() && !shovel.isEnchantable(), "a tool may be enchanted at the table");
		helper.succeed();
	}

	private static void checkDigs(GameTestHelper helper, ItemStack tool, Block block, float speed) {
		check(helper, tool.isCorrectToolForDrops(block.defaultBlockState()), tool + " does not harvest " + block);
		check(helper, tool.getDestroySpeed(block.defaultBlockState()) == speed, tool + " digs " + block + " at " + tool.getDestroySpeed(block.defaultBlockState()));
	}

	/** Used in the hand, one kit of the stack becomes its tool, which falls from the player's eyes, free to pick up. */
	@GameTest
	public void kitOpensIntoATool(GameTestHelper helper) {
		withPlayer(helper, player -> {
			openKit(helper, player, ForestryGear.PICKAXE_KIT, ForestryGear.FORESTRY_BRONZE_PICKAXE);
			openKit(helper, player, ForestryGear.SHOVEL_KIT, ForestryGear.FORESTRY_BRONZE_SHOVEL);
		});
	}

	private static void openKit(GameTestHelper helper, ServerPlayer player, Item kit, Item tool) {
		ItemStack kits = new ItemStack(kit, 24);
		check(helper, kits.getMaxStackSize() == 24, "a stack of kits is " + kits.getMaxStackSize());
		player.setItemInHand(InteractionHand.MAIN_HAND, kits);
		check(helper, kits.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).consumesAction(), "the kit did not open");
		check(helper, kits.getCount() == 23, kits.getCount() + " kits left");
		ItemEntity dropped = onlyDrop(helper, tool);
		check(helper, !dropped.getItem().isDamaged() && !dropped.hasPickUpDelay(), "the kit dropped " + dropped.getItem());
		check(helper, Math.abs(dropped.getY() - (player.getEyeY() - 0.125)) < 0.001, "the tool is at " + dropped.getY());
	}

	/** Hunger points and saturation of each food, from an empty saturation; the container is not given back. */
	@GameTest
	public void foodFeedsAsTheOriginal(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		checkFeeds(helper, player, ForestryGear.HONEYED_SLICE, 10, 12.0F, 64);
		checkFeeds(helper, player, ForestryGear.HONEY_POT, 2, 0.8F, 64);
		checkFeeds(helper, player, ForestryGear.AMBROSIA, 8, 9.6F, 64);
		checkFeeds(helper, player, ForestryGear.SHORT_MEAD, 1, 0.4F, 1);
		checkFeeds(helper, player, ForestryGear.CURATIVE_MEAD, 1, 0.4F, 1);
		helper.succeed();
	}

	private static void checkFeeds(GameTestHelper helper, Player player, Item food, int points, float saturation, int stackSize) {
		ItemStack stack = new ItemStack(food);
		check(helper, stack.getMaxStackSize() == stackSize, "a stack of " + food + " is " + stack.getMaxStackSize());
		check(helper, stack.getUseDuration(player) == 32, food + " takes " + stack.getUseDuration(player) + " ticks");
		check(helper, stack.getUseAnimation() == (food == ForestryGear.HONEYED_SLICE ? ItemUseAnimation.EAT : ItemUseAnimation.DRINK),
				food + " is used as " + stack.getUseAnimation());
		player.getFoodData().setFoodLevel(5);
		player.getFoodData().setSaturation(0.0F);
		check(helper, stack.finishUsingItem(helper.getLevel(), player).isEmpty() && player.getInventory().isEmpty(), food + " left something");
		check(helper, player.getFoodData().getFoodLevel() == 5 + points, food + " gave " + (player.getFoodData().getFoodLevel() - 5) + " points");
		check(helper, Math.abs(player.getFoodData().getSaturationLevel() - saturation) < 0.0001F,
				food + " gave saturation " + player.getFoodData().getSaturationLevel());
	}

	/** Both meads and the ambrosia go down on a full stomach, the slice and the pot do not; one mead in five gives nausea. */
	@GameTest
	public void meadCanAlwaysBeDrunk(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (Item food : List.of(ForestryGear.SHORT_MEAD, ForestryGear.CURATIVE_MEAD, ForestryGear.AMBROSIA, ForestryGear.HONEYED_SLICE, ForestryGear.HONEY_POT)) {
			ItemStack stack = new ItemStack(food);
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			boolean always = food != ForestryGear.HONEYED_SLICE && food != ForestryGear.HONEY_POT;
			check(helper, player.isUsingItem() == always, food + " on a full stomach: " + player.isUsingItem());
			player.stopUsingItem();
		}
		int drunk = 0;
		player.getRandom().setSeed(125);
		for (int mead = 0; mead < 1000; mead++) {
			player.removeAllEffects();
			new ItemStack(ForestryGear.SHORT_MEAD).finishUsingItem(helper.getLevel(), player);
			MobEffectInstance nausea = player.getEffect(MobEffects.NAUSEA);
			if (nausea != null) {
				drunk++;
				check(helper, nausea.getDuration() == 500 && nausea.getAmplifier() == 0, "the mead gave " + nausea);
			}
		}
		check(helper, drunk > 150 && drunk < 250, drunk + " of 1000 meads gave nausea");
		helper.succeed();
	}

	/** 40 seconds of regeneration that heal 32 points in all, one every 25 ticks, as in 1.2.5. */
	@GameTest
	public void ambrosiaRegenerates(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack ambrosia = new ItemStack(ForestryGear.AMBROSIA);
		check(helper, ambrosia.hasFoil(), "the ambrosia does not glint");
		ambrosia.finishUsingItem(helper.getLevel(), player);
		MobEffectInstance effect = player.getEffect(MobEffects.REGENERATION);
		check(helper, effect != null && effect.getDuration() == 800, "the ambrosia gave " + effect);
		MobEffect regeneration = MobEffects.REGENERATION.value();
		float healed = 0;
		for (int left = effect.getDuration(); left > 0; left--) {
			if (regeneration.shouldApplyEffectTickThisTick(left, effect.getAmplifier())) {
				player.setHealth(1.0F);
				regeneration.applyEffectTick(helper.getLevel(), player, effect.getAmplifier());
				healed += player.getHealth() - 1.0F;
			}
		}
		check(helper, healed == 32.0F, "healed " + healed);
		helper.succeed();
	}

	/** The mead is infused as soon as the pollen is in: one of each pollen is used, their strengths add up and the mead keeps its name. */
	@GameTest
	public void infuserMakesCurativeMead(GameTestHelper helper) {
		withPlayer(helper, player -> {
			InfuserMenu menu = openInfuser(helper, player);
			ItemStack mead = new ItemStack(ForestryGear.SHORT_MEAD);
			mead.set(DataComponents.CUSTOM_NAME, Component.literal("Reserve"));
			menu.getSlot(InfuserRule.DRINK_SLOT).setByPlayer(mead);
			check(helper, menu.getSlot(InfuserRule.RESULT_SLOT).getItem().isEmpty(), "infused with nothing");
			menu.getSlot(3).setByPlayer(new ItemStack(ForestryBeeProducts.POLLEN, 5));
			ItemStack strong = menu.getSlot(InfuserRule.RESULT_SLOT).getItem();
			check(helper, strong.is(ForestryGear.CURATIVE_MEAD) && strong.getOrDefault(ForestryGear.ANTIDOTE, 0) == 100, "infused " + strong);
			check(helper, strong.getHoverName().getString().equals("Reserve"), "the name is " + strong.getHoverName().getString());
			check(helper, menu.getSlot(InfuserRule.DRINK_SLOT).getItem().isEmpty(), "the short mead is still there");
			check(helper, menu.getSlot(3).getItem().getCount() == 4, "pollen left " + menu.getSlot(3).getItem());

			menu.getSlot(5).setByPlayer(new ItemStack(ForestryBeeProducts.CRYSTALLINE_POLLEN));
			menu.getSlot(InfuserRule.DRINK_SLOT).setByPlayer(new ItemStack(ForestryGear.SHORT_MEAD));
			check(helper, menu.getSlot(InfuserRule.DRINK_SLOT).hasItem(), "infused over a full result");
			menu.quickMoveStack(player, InfuserRule.RESULT_SLOT);
			ItemStack both = menu.getSlot(InfuserRule.RESULT_SLOT).getItem();
			check(helper, both.getOrDefault(ForestryGear.ANTIDOTE, 0) == 150, "infused " + both);
			check(helper, menu.getSlot(3).getItem().getCount() == 3 && !menu.getSlot(5).hasItem(), "one of each pollen was not used");
			check(helper, player.getInventory().countItem(ForestryGear.CURATIVE_MEAD) == 1, "the first mead is not in the inventory");
			player.closeContainer();
		});
	}

	/** Each slot takes only what it is for; the result takes a mead by hand, and the drink no curative one. */
	@GameTest
	public void infuserSlotsTakeWhatTheyAreFor(GameTestHelper helper) {
		withPlayer(helper, player -> {
			InfuserMenu menu = openInfuser(helper, player);
			ItemStack mead = new ItemStack(ForestryGear.SHORT_MEAD);
			ItemStack curative = new ItemStack(ForestryGear.CURATIVE_MEAD);
			ItemStack sugar = new ItemStack(Items.SUGAR);
			Slot drink = menu.getSlot(InfuserRule.DRINK_SLOT);
			Slot result = menu.getSlot(InfuserRule.RESULT_SLOT);
			check(helper, drink.mayPlace(mead) && !drink.mayPlace(curative) && !drink.mayPlace(sugar), "the drink slot");
			check(helper, result.mayPlace(mead) && result.mayPlace(curative) && !result.mayPlace(sugar), "the result slot");
			check(helper, menu.getSlot(InfuserRule.FIRST_INGREDIENT).mayPlace(sugar), "the ingredient slot");
			player.closeContainer();
		});
	}

	/** Everything in the infuser falls when its screen closes, and nothing goes back to the inventory. */
	@GameTest
	public void closingTheInfuserDropsItsItems(GameTestHelper helper) {
		withPlayer(helper, player -> {
			InfuserMenu menu = openInfuser(helper, player);
			fillInfuser(menu);
			player.closeContainer();
			checkInfuserFell(helper, player);
		});
	}

	/** The player was saved before the screen closes, without what is in the infuser: it all falls, once. */
	@GameTest
	public void leavingTheServerDropsTheInfuserItems(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)));
		fillInfuser(openInfuser(helper, player));
		// what the server does when a connection ends
		player.disconnect();
		helper.getLevel().getServer().getPlayerList().remove(player);
		check(helper, player.containerMenu == player.inventoryMenu, "the screen did not close");
		checkInfuserFell(helper, player);
		check(helper, helper.getEntities(EntityTypes.ITEM).isEmpty(), "also on the ground: " + helper.getEntities(EntityTypes.ITEM));
		helper.succeed();
	}

	/** Dead with the infuser open: what was in it falls once, and the player who comes back has none of it. */
	@GameTest
	public void dyingDropsTheInfuserItems(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)));
		fillInfuser(openInfuser(helper, player));
		PlayerList players = helper.getLevel().getServer().getPlayerList();
		player.setHealth(0.0F);
		player.die(helper.getLevel().damageSources().generic());
		ServerPlayer back = players.respawn(player, false, Entity.RemovalReason.KILLED);
		try {
			checkInfuserFell(helper, player);
			checkCarriesNoneOfIt(helper, back);
		} finally {
			helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);
			players.remove(back);
		}
		helper.succeed();
	}

	/** A result, a drink that waits for its place and pollen. */
	private static void fillInfuser(InfuserMenu menu) {
		menu.getSlot(InfuserRule.RESULT_SLOT).setByPlayer(new ItemStack(ForestryGear.CURATIVE_MEAD));
		menu.getSlot(InfuserRule.DRINK_SLOT).setByPlayer(new ItemStack(ForestryGear.SHORT_MEAD));
		menu.getSlot(4).setByPlayer(new ItemStack(ForestryBeeProducts.POLLEN));
	}

	/** One of each item of {@link #fillInfuser} is on the ground and none with the player; takes them away. */
	private static void checkInfuserFell(GameTestHelper helper, ServerPlayer player) {
		onlyDrop(helper, ForestryGear.CURATIVE_MEAD);
		onlyDrop(helper, ForestryGear.SHORT_MEAD);
		onlyDrop(helper, ForestryBeeProducts.POLLEN);
		checkCarriesNoneOfIt(helper, player);
	}

	private static void checkCarriesNoneOfIt(GameTestHelper helper, ServerPlayer player) {
		for (Item item : List.of(ForestryGear.CURATIVE_MEAD, ForestryGear.SHORT_MEAD, ForestryBeeProducts.POLLEN)) {
			check(helper, player.getInventory().countItem(item) == 0, item + " is also in the inventory");
		}
	}

	private static InfuserMenu openInfuser(GameTestHelper helper, ServerPlayer player) {
		ItemStack infuser = new ItemStack(ForestryGear.INFUSER);
		check(helper, infuser.getMaxStackSize() == 1, "infusers stack");
		player.setItemInHand(InteractionHand.MAIN_HAND, infuser);
		infuser.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		if (player.containerMenu instanceof InfuserMenu menu) {
			return menu;
		}
		throw helper.assertionException(Component.literal("the infuser opened " + player.containerMenu));
	}

	/** The antidote of the common pollen always works, on good effects too and on the nausea of its own mead. */
	@GameTest
	public void antidoteClearsGoodEffectsToo(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (int mead = 0; mead < 100; mead++) {
			check(helper, drinkCurative(helper, player, 100) && player.getActiveEffects().isEmpty(), "left " + player.getActiveEffects());
		}
		helper.succeed();
	}

	/** The antidote of the crystalline pollen works half of the times; when it does not, everything stays, the mead's nausea included. */
	@GameTest
	public void weakAntidoteFollowsItsRoll(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getRandom().setSeed(125);
		int cured = 0;
		int drunk = 0;
		for (int mead = 0; mead < 1000; mead++) {
			if (drinkCurative(helper, player, 50)) {
				cured++;
				check(helper, player.getActiveEffects().isEmpty(), "left " + player.getActiveEffects());
			} else {
				check(helper, player.hasEffect(MobEffects.POISON), "the poison is gone and the speed is not");
				drunk += player.hasEffect(MobEffects.NAUSEA) ? 1 : 0;
			}
		}
		check(helper, cured > 430 && cured < 570, cured + " of 1000 cured");
		check(helper, drunk > 60 && drunk < 140, drunk + " drunk and not cured");
		helper.succeed();
	}

	/** Drinks one with speed and poison on; whether the speed is gone. */
	private static boolean drinkCurative(GameTestHelper helper, Player player, int antidote) {
		player.removeAllEffects();
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, 1000));
		player.addEffect(new MobEffectInstance(MobEffects.POISON, 1000));
		ItemStack mead = new ItemStack(ForestryGear.CURATIVE_MEAD);
		mead.set(ForestryGear.ANTIDOTE, antidote);
		mead.finishUsingItem(helper.getLevel(), player);
		return !player.hasEffect(MobEffects.SPEED);
	}

	private static ItemStack lastUse(Item tool) {
		ItemStack stack = new ItemStack(tool);
		stack.setDamageValue(stack.getMaxDamage() - 1);
		return stack;
	}

	private static void breakBlock(GameTestHelper helper, ServerPlayer player, Block block) {
		helper.setBlock(BROKEN, block);
		check(helper, player.gameMode.destroyBlock(helper.absolutePos(BROKEN)), block + " did not break");
	}

	/** The one item of that kind on the ground, taken away. */
	private static ItemEntity onlyDrop(GameTestHelper helper, Item item) {
		List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM).stream().filter(drop -> drop.getItem().is(item)).toList();
		check(helper, drops.size() == 1 && drops.getFirst().getItem().getCount() == 1, "drops of " + item + ": " + drops);
		drops.getFirst().discard();
		return drops.getFirst();
	}

	/** Runs {@code test} with a survival player standing in the structure; then clears the drops and takes the player out of the game. */
	private static void withPlayer(GameTestHelper helper, Consumer<ServerPlayer> test) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.setGameMode(GameType.SURVIVAL);
			player.snapTo(helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)));
			test.accept(player);
		} finally {
			helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
