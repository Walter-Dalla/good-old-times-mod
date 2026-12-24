package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Map;

import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.FilledFuelCanItem;
import com.goodoldtimes.ic2.Ic2Armor;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Keys;
import com.goodoldtimes.ic2.Ic2Machines;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Quantum;
import com.goodoldtimes.ic2.IronFurnaceBlockEntity;
import com.goodoldtimes.ic2.JetpackItem;
import com.goodoldtimes.ic2.StaticBootsItem;
import com.goodoldtimes.ic2.item.ArmorRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;

/** In-world checks of the IndustrialCraft 2 armour. */
public class Ic2ArmorGameTests {
	/**
	 * A fall of 5 is held whole by the rubber boots, which lose (5 + 1) / 2 = 3 durability; a fall of
	 * 10 is held for 8.75, so 1.25 gets through and the boots lose (8 + 1) / 2 = 4. A hit that is
	 * not a fall goes through untouched and leaves the boots as they were.
	 */
	@GameTest
	public void rubberBootsAbsorbAShortFall(GameTestHelper helper) {
		Player shortFall = wearing(helper, EquipmentSlot.FEET, new ItemStack(Ic2Armor.RUBBER_BOOTS));
		hurt(helper, shortFall, helper.getLevel().damageSources().fall(), 5.0F);
		check(helper, shortFall.getHealth() == 20.0F, "health after a short fall: " + shortFall.getHealth());
		int wear = shortFall.getItemBySlot(EquipmentSlot.FEET).getDamageValue();
		check(helper, wear == 3, "boots worn by " + wear);

		Player longFall = wearing(helper, EquipmentSlot.FEET, new ItemStack(Ic2Armor.RUBBER_BOOTS));
		hurt(helper, longFall, helper.getLevel().damageSources().fall(), 10.0F);
		check(helper, Math.abs(longFall.getHealth() - 18.75F) < 1.0E-4F, "health after a long fall: " + longFall.getHealth());
		wear = longFall.getItemBySlot(EquipmentSlot.FEET).getDamageValue();
		check(helper, wear == 4, "boots worn by " + wear);

		Player hit = wearing(helper, EquipmentSlot.FEET, new ItemStack(Ic2Armor.RUBBER_BOOTS));
		hurt(helper, hit, helper.getLevel().damageSources().generic(), 4.0F);
		check(helper, hit.getHealth() == 16.0F, "health after a plain hit: " + hit.getHealth());
		wear = hit.getItemBySlot(EquipmentSlot.FEET).getDamageValue();
		check(helper, wear == 0, "a plain hit wore the boots by " + wear);
		helper.succeed();
	}

	/** With nothing worn, a hit and a fall take what the game takes: all of it. */
	@GameTest
	public void damageHookLeavesAnUnarmouredPlayerAlone(GameTestHelper helper) {
		Player hit = helper.makeMockPlayer(GameType.SURVIVAL);
		hurt(helper, hit, helper.getLevel().damageSources().generic(), 4.0F);
		check(helper, hit.getHealth() == 16.0F, "health after a hit: " + hit.getHealth());
		Player fall = helper.makeMockPlayer(GameType.SURVIVAL);
		hurt(helper, fall, helper.getLevel().damageSources().fall(), 7.0F);
		check(helper, fall.getHealth() == 13.0F, "health after a fall: " + fall.getHealth());
		helper.succeed();
	}

	/**
	 * A charged nano suit holds a cactus hit of 10 (a source the game's armour counts) whole: the helmet holds 1.5 and pays 1 x 40 EU, the
	 * chestplate 4 x 40, the leggings 3 x 40, the boots 1 x 40. A charged chestplate alone holds 4
	 * of it and the player takes the other 6: the 8 points it shows do not reduce them again.
	 */
	@GameTest
	public void chargedNanoSuitAbsorbsTheWholeHit(GameTestHelper helper) {
		Player suited = helper.makeMockPlayer(GameType.SURVIVAL);
		Map<EquipmentSlot, Item> suit = nanoSuit();
		suit.forEach((slot, item) -> suited.setItemSlot(slot, Ic2Electric.charged(item)));
		applyArmour(suited);
		check(helper, suited.getArmorValue() == 20, "armour shown " + suited.getArmorValue());
		hurt(helper, suited, helper.getLevel().damageSources().cactus(), 10.0F);
		check(helper, suited.getHealth() == 20.0F, "health in a charged suit: " + suited.getHealth());
		Map<EquipmentSlot, Integer> spent = Map.of(EquipmentSlot.HEAD, 40, EquipmentSlot.CHEST, 160, EquipmentSlot.LEGS, 120, EquipmentSlot.FEET, 40);
		spent.forEach((slot, eu) -> {
			int charge = Ic2Electric.charge(suited.getItemBySlot(slot));
			check(helper, charge == 100000 - eu, slot + " charge " + charge);
		});

		Player chest = wearing(helper, EquipmentSlot.CHEST, Ic2Electric.charged(Ic2Armor.NANO_CHESTPLATE));
		applyArmour(chest);
		hurt(helper, chest, helper.getLevel().damageSources().cactus(), 10.0F);
		check(helper, chest.getHealth() == 14.0F, "health with a charged chestplate: " + chest.getHealth());
		helper.succeed();
	}

	/** An empty nano suit holds nothing, spends nothing, and its shown armour does not reduce the hit either. */
	@GameTest
	public void emptyNanoSuitAbsorbsNothing(GameTestHelper helper) {
		Player suited = helper.makeMockPlayer(GameType.SURVIVAL);
		nanoSuit().forEach((slot, item) -> suited.setItemSlot(slot, new ItemStack(item)));
		applyArmour(suited);
		hurt(helper, suited, helper.getLevel().damageSources().cactus(), 10.0F);
		check(helper, suited.getHealth() == 10.0F, "health in an empty suit: " + suited.getHealth());
		for (EquipmentSlot slot : nanoSuit().keySet()) {
			check(helper, Ic2Electric.charge(suited.getItemBySlot(slot)) == 0, slot + " charge " + Ic2Electric.charge(suited.getItemBySlot(slot)));
		}
		helper.succeed();
	}

	/** A nano chestplate with 1000 EU stops at 1000 / 40 / 25 = 1 point of a hit of 10 and pays 40 EU. */
	@GameTest
	public void lowChargeHoldsOnePointOfTen(GameTestHelper helper) {
		ItemStack chestplate = new ItemStack(Ic2Armor.NANO_CHESTPLATE);
		Ic2Electric.charge(chestplate, 1000, Integer.MAX_VALUE, true, false);
		Player player = wearing(helper, EquipmentSlot.CHEST, chestplate);
		hurt(helper, player, helper.getLevel().damageSources().cactus(), 10.0F);
		check(helper, player.getHealth() == 11.0F, "health with a nearly empty chestplate: " + player.getHealth());
		check(helper, Ic2Electric.charge(chest(player)) == 960, "charge left " + Ic2Electric.charge(chest(player)));
		helper.succeed();
	}

	/**
	 * A charged nano suit holds every source, those that pass the game's armour included: a hit of 10
	 * from each of them takes no health and the same 360 EU from the four pieces.
	 */
	@GameTest
	public void electricSuitHoldsFallFireAndStarvation(GameTestHelper helper) {
		DamageSources sources = helper.getLevel().damageSources();
		for (DamageSource source : List.of(sources.fall(), sources.onFire(), sources.starve(), sources.drown(), sources.magic(), sources.fellOutOfWorld())) {
			String name = source.getMsgId();
			check(helper, source.is(DamageTypeTags.BYPASSES_ARMOR), name + " does not pass the game's armour");
			Player suited = helper.makeMockPlayer(GameType.SURVIVAL);
			nanoSuit().forEach((slot, item) -> suited.setItemSlot(slot, Ic2Electric.charged(item)));
			hurt(helper, suited, source, 10.0F);
			check(helper, suited.getHealth() == 20.0F, "health after " + name + ": " + suited.getHealth());
			int left = nanoSuit().keySet().stream().mapToInt(slot -> Ic2Electric.charge(suited.getItemBySlot(slot))).sum();
			check(helper, left == 400000 - 360, "charge left after " + name + ": " + left);
		}
		helper.succeed();
	}

	/**
	 * An iron chestplate beside a charged nano helmet shares its step: the player takes what
	 * {@link ArmorRule#apply} leaves of 10, the chestplate loses the durability of its part and the
	 * helmet pays its own. A diamond chestplate's toughness counts for nothing there, and a source
	 * that passes the game's armour passes the iron too.
	 */
	@GameTest
	public void ironAndNanoShareOneStep(GameTestHelper helper) {
		Map.of(Items.IRON_CHESTPLATE, 6, Items.DIAMOND_CHESTPLATE, 8).forEach((item, points) -> {
			Player player = wearing(helper, EquipmentSlot.CHEST, new ItemStack(item));
			player.setItemSlot(EquipmentSlot.HEAD, Ic2Electric.charged(Ic2Armor.NANO_HELMET));
			applyArmour(player);
			ArmorRule.Result result = ArmorRule.apply(10, List.of(ArmorRule.common(points, new ItemStack(item).getMaxDamage()),
					new ArmorRule.Piece(0, 0.15, 2500)));
			hurt(helper, player, helper.getLevel().damageSources().cactus(), 10.0F);
			check(helper, Math.abs(player.getHealth() - (20.0 - result.left())) < 1.0E-4, item + " health " + player.getHealth());
			check(helper, chest(player).getDamageValue() == result.wear()[0] && result.wear()[0] > 0, item + " worn by " + chest(player).getDamageValue());
			int charge = Ic2Electric.charge(player.getItemBySlot(EquipmentSlot.HEAD));
			check(helper, charge == 100000 - 40, "helmet charge " + charge);
		});

		Player falling = wearing(helper, EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
		falling.setItemSlot(EquipmentSlot.HEAD, Ic2Electric.charged(Ic2Armor.NANO_HELMET));
		hurt(helper, falling, helper.getLevel().damageSources().fall(), 10.0F);
		check(helper, falling.getHealth() == 11.5F, "health after a fall " + falling.getHealth());
		check(helper, chest(falling).getDamageValue() == 0, "a fall wore the iron by " + chest(falling).getDamageValue());
		helper.succeed();
	}

	/**
	 * Beside a charged nano chestplate, a netherite helmet holds its part of a hit of lava as of any other,
	 * but is not worn by it: netherite resists fire. A cactus wears it.
	 */
	@GameTest
	public void netheriteBesideIc2ArmourIsNotWornByFire(GameTestHelper helper) {
		DamageSources sources = helper.getLevel().damageSources();
		float[] health = new float[2];
		int[] wear = new int[2];
		DamageSource[] hits = {sources.lava(), sources.cactus()};
		for (int i = 0; i < hits.length; i++) {
			Player player = wearing(helper, EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
			player.setItemSlot(EquipmentSlot.CHEST, Ic2Electric.charged(Ic2Armor.NANO_CHESTPLATE));
			hurt(helper, player, hits[i], 10.0F);
			health[i] = player.getHealth();
			wear[i] = player.getItemBySlot(EquipmentSlot.HEAD).getDamageValue();
		}
		check(helper, wear[0] == 0, "lava wore the helmet by " + wear[0]);
		check(helper, wear[1] > 0, "a cactus did not wear the helmet");
		// 10 less the chestplate's 0.4 and the helmet's 3 / 25
		check(helper, Math.abs(health[0] - 15.2F) < 1.0E-4F && health[0] == health[1], "health " + health[0] + " after lava, " + health[1] + " after a cactus");
		helper.succeed();
	}

	/**
	 * The pieces that protect nothing (jetpacks, solar helmet, static boots) still bring the step in: with
	 * diamond in the other slots the player takes what {@link ArmorRule#apply} leaves of 10 from the
	 * diamond alone, toughness aside. Bronze is common armour: with it the game's own formula runs.
	 */
	@GameTest
	public void utilityPiecesBringTheStepIn(GameTestHelper helper) {
		Map.of(Ic2Armor.JETPACK, EquipmentSlot.CHEST, Ic2Armor.ELECTRIC_JETPACK, EquipmentSlot.CHEST,
				Ic2Armor.SOLAR_HELMET, EquipmentSlot.HEAD, Ic2Armor.STATIC_BOOTS, EquipmentSlot.FEET).forEach((item, worn) -> {
			Player player = inDiamond(helper);
			player.setItemSlot(worn, new ItemStack(item));
			applyArmour(player);
			List<EquipmentSlot> diamond = DIAMOND_POINTS.keySet().stream().filter(slot -> slot != worn).toList();
			ArmorRule.Result result = ArmorRule.apply(10, diamond.stream()
					.map(slot -> ArmorRule.common(DIAMOND_POINTS.get(slot), player.getItemBySlot(slot).getMaxDamage())).toList());
			hurt(helper, player, helper.getLevel().damageSources().cactus(), 10.0F);
			check(helper, Math.abs(player.getHealth() - (20.0 - result.left())) < 1.0E-4, item + " health " + player.getHealth());
			for (int i = 0; i < diamond.size(); i++) {
				int wear = player.getItemBySlot(diamond.get(i)).getDamageValue();
				check(helper, wear == result.wear()[i], item + ": " + diamond.get(i) + " worn by " + wear);
			}
			check(helper, ItemStack.matches(player.getItemBySlot(worn), new ItemStack(item)), item + " paid for the hit");
		});

		Player bronze = inDiamond(helper);
		bronze.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Ic2Armor.BRONZE_CHESTPLATE));
		applyArmour(bronze);
		hurt(helper, bronze, helper.getLevel().damageSources().cactus(), 10.0F);
		// 18 points, toughness 6: 10 x (1 - (18 - 10 / 3.5) / 25)
		check(helper, Math.abs(bronze.getHealth() - 16.05714F) < 1.0E-4, "bronze among diamond, health " + bronze.getHealth());
		helper.succeed();
	}

	/**
	 * With no IC2 piece worn the game's own formula runs: full diamond has 20 points and toughness 8,
	 * so a cactus hit of 10 passes 10 x (1 - (20 - 10 / 4) / 25) = 3 (the IC2 step would pass 2) and
	 * each piece loses 10 / 4 = 2 durability.
	 */
	@GameTest
	public void diamondAloneKeepsTheGameFormula(GameTestHelper helper) {
		Player player = inDiamond(helper);
		applyArmour(player);
		hurt(helper, player, helper.getLevel().damageSources().cactus(), 10.0F);
		check(helper, Math.abs(player.getHealth() - 17.0F) < 1.0E-4, "health in diamond: " + player.getHealth());
		for (EquipmentSlot slot : DIAMOND_POINTS.keySet()) {
			int wear = player.getItemBySlot(slot).getDamageValue();
			check(helper, wear == 2, slot + " worn by " + wear);
		}
		helper.succeed();
	}

	/** The pieces protect any living wearer: a zombie in a charged nano suit takes nothing of a hit of 10. */
	@GameTest
	public void zombieInNanoIsProtected(GameTestHelper helper) {
		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(1, 2, 1));
		nanoSuit().forEach((slot, item) -> zombie.setItemSlot(slot, Ic2Electric.charged(item)));
		hurt(helper, zombie, helper.getLevel().damageSources().cactus(), 10.0F);
		check(helper, zombie.getHealth() == zombie.getMaxHealth(), "health " + zombie.getHealth() + " of " + zombie.getMaxHealth());
		int charge = Ic2Electric.charge(zombie.getItemBySlot(EquipmentSlot.CHEST));
		check(helper, charge == 100000 - 160, "chestplate charge " + charge);
		helper.succeed();
	}

	/**
	 * The batpack feeds the electric item in hand (an empty RE battery standing in for a tool): a use
	 * of 50 EU succeeds, the battery ends full and the batpack pays 10000 + 50.
	 */
	@GameTest
	public void batpackFeedsTheToolInTheHand(GameTestHelper helper) {
		Player player = wearing(helper, EquipmentSlot.CHEST, Ic2Electric.charged(Ic2Armor.BATPACK));
		ItemStack tool = new ItemStack(Ic2ElectricItems.RE_BATTERY);
		check(helper, Ic2Electric.use(tool, 50, player), "the use failed");
		check(helper, Ic2Electric.charge(tool) == 10000, "tool " + Ic2Electric.charge(tool));
		int pack = Ic2Electric.charge(player.getItemBySlot(EquipmentSlot.CHEST));
		check(helper, pack == 60000 - 10050, "batpack " + pack);
		check(helper, player.getArmorValue() == 0 && armourPoints(player.getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.CHEST) == 0,
				"the batpack shows armour");
		helper.succeed();
	}

	/**
	 * At noon with no rain, under the open sky of the test level, a worn solar helmet adds 1 EU per
	 * tick to an empty nano chestplate, past its transfer limit; with no electric chest piece it does
	 * nothing, and in the hand it does nothing. Each tick is the game's own living-entity step
	 * ({@code aiStep}, which ticks the worn pieces with their slot), as a server tick runs it.
	 */
	@GameTest(maxTicks = 30)
	public void solarHelmetChargesTheChestPieceUnderTheSun(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		level.dimensionType().defaultClock().ifPresent(clock -> level.clockManager().moveToTimeMarker(clock, ClockTimeMarkers.NOON));
		level.getWeatherData().setRaining(false);
		level.getWeatherData().setThundering(false);
		level.setRainLevel(0.0F);
		level.setThunderLevel(0.0F);
		helper.startSequence().thenExecuteAfter(1, () -> {
			check(helper, level.isBrightOutside(), "the test level is not in daylight at noon");
			Player player = standing(helper, new BlockPos(1, 2, 1));
			player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Ic2Armor.SOLAR_HELMET));
			player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Ic2Armor.NANO_CHESTPLATE));
			ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
			for (int tick = 0; tick < 3; tick++) {
				player.aiStep();
			}
			int charge = Ic2Electric.charge(player.getItemBySlot(EquipmentSlot.CHEST));
			check(helper, charge == 3, "chestplate after 3 ticks: " + charge);
			helmet.inventoryTick(level, player, EquipmentSlot.MAINHAND);
			check(helper, Ic2Electric.charge(player.getItemBySlot(EquipmentSlot.CHEST)) == 3, "the helmet charged from the hand");

			Player plain = standing(helper, new BlockPos(3, 2, 3));
			plain.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Ic2Armor.SOLAR_HELMET));
			plain.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Ic2Armor.BRONZE_CHESTPLATE));
			plain.aiStep();
			check(helper, Ic2Electric.charge(plain.getItemBySlot(EquipmentSlot.CHEST)) == 0, "a bronze chestplate took charge");
		}).thenSucceed();
	}

	/**
	 * The static boots remember where the wearer stood: 4 blocks away nothing comes and the place
	 * stays; 7 more (11 from it) give 2 EU, then 12 from the new place 2 EU, then 30 give 3 EU (the
	 * most one step gives). The boots act through the game's own living-entity step ({@code aiStep}).
	 */
	@GameTest
	public void staticBootsChargeAfterFiveBlocks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player player = standing(helper, new BlockPos(1, 2, 1));
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ic2Armor.STATIC_BOOTS));
		player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Ic2Armor.NANO_CHESTPLATE));
		ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
		player.aiStep();
		check(helper, boots.get(StaticBootsItem.ORIGIN) != null, "the boots remember no place");
		int[] steps = {4, 7, 12, 30};
		int[] expected = {0, 2, 4, 7};
		double x = player.getX();
		for (int i = 0; i < steps.length; i++) {
			x += steps[i];
			player.setPos(x, player.getY(), player.getZ());
			player.aiStep();
			int charge = Ic2Electric.charge(player.getItemBySlot(EquipmentSlot.CHEST));
			check(helper, charge == expected[i], "after a step of " + steps[i] + ": " + charge);
		}
		helper.succeed();
	}

	/**
	 * Bronze is iron in numbers (defence 2/6/5/2, durability 165/240/225/195, enchant value 9,
	 * repaired with a bronze ingot); the composite vest has defence 6, durability 800, enchant value
	 * 12 and is repaired with advanced alloy. No piece makes an equip sound.
	 */
	@GameTest
	public void bronzeAndCompositeHaveTheirNumbers(GameTestHelper helper) {
		ItemStack bronzeIngot = new ItemStack(CoreItems.BRONZE_INGOT);
		ItemStack alloy = new ItemStack(Ic2Materials.ADVANCED_ALLOY);
		numbers(helper, Ic2Armor.BRONZE_HELMET, EquipmentSlot.HEAD, 2, 165, 9, bronzeIngot, alloy);
		numbers(helper, Ic2Armor.BRONZE_CHESTPLATE, EquipmentSlot.CHEST, 6, 240, 9, bronzeIngot, alloy);
		numbers(helper, Ic2Armor.BRONZE_LEGGINGS, EquipmentSlot.LEGS, 5, 225, 9, bronzeIngot, alloy);
		numbers(helper, Ic2Armor.BRONZE_BOOTS, EquipmentSlot.FEET, 2, 195, 9, bronzeIngot, alloy);
		numbers(helper, Ic2Armor.COMPOSITE_VEST, EquipmentSlot.CHEST, 6, 800, 12, alloy, new ItemStack(Items.IRON_INGOT));
		helper.succeed();
	}

	private static void numbers(GameTestHelper helper, Item item, EquipmentSlot slot, int defence, int durability, int enchantValue,
			ItemStack repair, ItemStack notRepair) {
		ItemStack stack = new ItemStack(item);
		String name = BuiltInRegistries.ITEM.getKey(item).getPath();
		double armour = armourPoints(stack, slot);
		check(helper, armour == defence, name + " defence " + armour);
		check(helper, stack.getMaxDamage() == durability, name + " durability " + stack.getMaxDamage());
		Enchantable enchantable = stack.get(DataComponents.ENCHANTABLE);
		check(helper, enchantable != null && enchantable.value() == enchantValue, name + " enchant value " + enchantable);
		check(helper, stack.isValidRepairItem(repair), name + " is not repaired with " + repair);
		check(helper, !stack.isValidRepairItem(notRepair), name + " is repaired with " + notRepair);
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		check(helper, equippable != null && equippable.slot() == slot && equippable.equipSound().isEmpty(), name + " equippable " + equippable);
	}

	/**
	 * Worn with jump held (as the player's client sent it), the fuel jetpack burns 13 fuel per tick
	 * and clears the fall distance; with no key down it burns nothing.
	 */
	@GameTest
	public void jetpackBurnsThirteenFuelPerTickWhileJumpIsHeld(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.setItemSlot(EquipmentSlot.CHEST, JetpackItem.withFuel(Ic2Armor.JETPACK, 1000));
			keys(helper, player, Ic2Keys.Key.JUMP);
			player.fallDistance = 5.0;
			player.aiStep();
			check(helper, fuel(player) == 987, "fuel after one tick: " + fuel(player));
			check(helper, player.fallDistance == 0.0, "fall distance after one tick: " + player.fallDistance);
			player.aiStep();
			check(helper, fuel(player) == 974, "fuel after two ticks: " + fuel(player));
			keys(helper, player);
			player.aiStep();
			check(helper, fuel(player) == 974, "fuel with no key down: " + fuel(player));
		} finally {
			leave(helper, player);
		}
		helper.succeed();
	}

	/** An empty fuel jetpack with jump held spends nothing and leaves the fall distance alone. */
	@GameTest
	public void jetpackDoesNothingWithoutFuel(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Ic2Armor.JETPACK));
			keys(helper, player, Ic2Keys.Key.JUMP);
			player.fallDistance = 5.0;
			player.aiStep();
			check(helper, fuel(player) == 0, "fuel of an empty pack: " + fuel(player));
			check(helper, player.fallDistance == 5.0, "fall distance with an empty pack: " + player.fallDistance);
		} finally {
			leave(helper, player);
		}
		helper.succeed();
	}

	/**
	 * Jump + Mode Switch turns the hover mode on, and that tick already hovers (10 fuel); for the
	 * next 10 ticks the keys switch nothing; Mode Switch alone never switches; jump + Mode Switch
	 * after the timer turns it off.
	 */
	@GameTest
	public void hoverToggleNeedsJumpAndModeSwitch(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.setItemSlot(EquipmentSlot.CHEST, JetpackItem.withFuel(Ic2Armor.JETPACK, 1000));
			keys(helper, player, Ic2Keys.Key.MODE_SWITCH);
			player.aiStep();
			check(helper, !JetpackItem.hovering(chest(player)), "mode switch alone turned hover on");
			keys(helper, player, Ic2Keys.Key.JUMP, Ic2Keys.Key.MODE_SWITCH);
			player.aiStep();
			check(helper, JetpackItem.hovering(chest(player)), "jump + mode switch did not turn hover on");
			check(helper, fuel(player) == 990, "fuel after a hovering tick: " + fuel(player));
			for (int tick = 0; tick < 9; tick++) {
				player.aiStep();
				check(helper, JetpackItem.hovering(chest(player)), "hover switched off before the timer, tick " + tick);
			}
			keys(helper, player, Ic2Keys.Key.MODE_SWITCH);
			player.aiStep();
			check(helper, JetpackItem.hovering(chest(player)), "mode switch alone turned hover off");
			keys(helper, player, Ic2Keys.Key.JUMP, Ic2Keys.Key.MODE_SWITCH);
			player.aiStep();
			check(helper, !JetpackItem.hovering(chest(player)), "jump + mode switch did not turn hover off");
		} finally {
			leave(helper, player);
		}
		helper.succeed();
	}

	/**
	 * A charged electric jetpack with jump held spends 7 EU per tick, 4 hovering; it charges at
	 * tier 1 at most 60 EU per call, within its transfer limit.
	 */
	@GameTest
	public void electricJetpackSpendsSevenPerTick(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.setItemSlot(EquipmentSlot.CHEST, Ic2Electric.charged(Ic2Armor.ELECTRIC_JETPACK));
			keys(helper, player, Ic2Keys.Key.JUMP);
			player.aiStep();
			int charge = Ic2Electric.charge(chest(player));
			check(helper, charge == 30000 - 7, "charge after one tick: " + charge);
			keys(helper, player, Ic2Keys.Key.JUMP, Ic2Keys.Key.MODE_SWITCH);
			player.aiStep();
			charge = Ic2Electric.charge(chest(player));
			check(helper, charge == 30000 - 7 - 4, "charge after a hovering tick: " + charge);
		} finally {
			leave(helper, player);
		}
		ItemStack empty = new ItemStack(Ic2Armor.ELECTRIC_JETPACK);
		int moved = Ic2Electric.charge(empty, 1000, 1, false, false);
		check(helper, moved == 60 && Ic2Electric.charge(empty) == 60, "a tier-1 charge moved " + moved);
		check(helper, Ic2Electric.charge(new ItemStack(Ic2Armor.ELECTRIC_JETPACK), 1000, 0, false, false) == 0, "a tier-0 source charged the pack");
		check(helper, !Ic2Electric.provides(Ic2Electric.charged(Ic2Armor.ELECTRIC_JETPACK)), "the electric jetpack gives energy");
		helper.succeed();
	}

	/**
	 * A charged quantum helmet, with air at 50 and food at 10: air goes to 250 for 1000 EU, one
	 * food point comes for 10000 EU and poison goes away. An empty one still removes poison and
	 * gives nothing else.
	 */
	@GameTest
	public void quantumHelmetFeedsForTenThousand(GameTestHelper helper) {
		Player player = wearing(helper, EquipmentSlot.HEAD, Ic2Electric.charged(Ic2Armor.QUANTUM_HELMET));
		player.setAirSupply(50);
		player.getFoodData().setFoodLevel(10);
		player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
		player.aiStep();
		check(helper, player.getAirSupply() == 250, "air " + player.getAirSupply());
		check(helper, player.getFoodData().getFoodLevel() == 11, "food " + player.getFoodData().getFoodLevel());
		check(helper, !player.hasEffect(MobEffects.POISON), "still poisoned");
		int charge = Ic2Electric.charge(player.getItemBySlot(EquipmentSlot.HEAD));
		check(helper, charge == 1000000 - 11000, "helmet charge " + charge);

		Player empty = wearing(helper, EquipmentSlot.HEAD, new ItemStack(Ic2Armor.QUANTUM_HELMET));
		empty.getFoodData().setFoodLevel(10);
		empty.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
		empty.aiStep();
		check(helper, empty.getFoodData().getFoodLevel() == 10, "an empty helmet fed: " + empty.getFoodData().getFoodLevel());
		check(helper, !empty.hasEffect(MobEffects.POISON), "an empty helmet left the poison");
		helper.succeed();
	}

	/** The quantum chestplate puts out the wearer's fire, charged or not, for no EU. */
	@GameTest
	public void quantumChestplatePutsOutFire(GameTestHelper helper) {
		for (ItemStack chestplate : List.of(Ic2Electric.charged(Ic2Armor.QUANTUM_CHESTPLATE), new ItemStack(Ic2Armor.QUANTUM_CHESTPLATE))) {
			int before = Ic2Electric.charge(chestplate);
			Player player = wearing(helper, EquipmentSlot.CHEST, chestplate);
			player.setRemainingFireTicks(100);
			player.aiStep();
			check(helper, !player.isOnFire(), "still on fire with charge " + before);
			check(helper, Ic2Electric.charge(chest(player)) == before, "the chestplate paid " + (before - Ic2Electric.charge(chest(player))));
		}
		helper.succeed();
	}

	/**
	 * Charged quantum boots take 1 from the fall distance each tick of a fall and keep it: 12
	 * ticks of 1.5 blocks leave 6, the landing tick 5, and the reserve of 13 is worth more than 8
	 * damage, so they pay 1000 EU. The game's fall damage comes from what is left, 2 instead of 15,
	 * and the boots hold 0.15 of that as armour, for 30 EU more.
	 * Empty boots leave the fall alone.
	 */
	@GameTest
	public void quantumBootsSwallowAFall(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Player plain = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemSlot(EquipmentSlot.FEET, Ic2Electric.charged(Ic2Armor.QUANTUM_BOOTS));
		plain.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ic2Armor.QUANTUM_BOOTS));
		for (Player faller : List.of(player, plain)) {
			// Held still in the air, so the game's own movement neither lands nor moves the player:
			// the fall distance and the ground are the test's.
			BlockPos air = helper.absolutePos(new BlockPos(1, 5, 1));
			faller.setPos(air.getX() + 0.5, air.getY(), air.getZ() + 0.5);
			faller.setNoGravity(true);
			for (int tick = 0; tick < 12; tick++) {
				faller.setOnGround(false);
				faller.fallDistance += 1.5;
				faller.aiStep();
			}
			faller.setOnGround(true);
			faller.aiStep();
		}
		check(helper, Math.abs(player.fallDistance - 5.0) < 1.0E-4, "fall left " + player.fallDistance);
		check(helper, Math.abs(plain.fallDistance - 18.0) < 1.0E-4, "empty boots changed the fall to " + plain.fallDistance);
		int charge = Ic2Electric.charge(player.getItemBySlot(EquipmentSlot.FEET));
		check(helper, charge == 1000000 - 1000, "boots charge " + charge);
		player.causeFallDamage(player.fallDistance, 1.0F, helper.getLevel().damageSources().fall());
		check(helper, Math.abs(player.getHealth() - 18.3F) < 1.0E-4F, "health after the fall " + player.getHealth());
		charge = Ic2Electric.charge(player.getItemBySlot(EquipmentSlot.FEET));
		check(helper, charge == 1000000 - 1000 - 30, "boots charge after the fall " + charge);
		helper.succeed();
	}

	/**
	 * Charged quantum leggings on a sprinting player who moves on the ground spend 1000 EU once
	 * every 10 ticks: nothing in the first 9, 1000 at the 10th, 2000 after 20. Walking without
	 * sprinting spends nothing.
	 */
	@GameTest
	public void quantumLeggingsSpendAThousandEveryTenSprintingTicks(GameTestHelper helper) {
		Player runner = standing(helper, new BlockPos(1, 2, 1));
		Player walker = standing(helper, new BlockPos(3, 2, 3));
		runner.setItemSlot(EquipmentSlot.LEGS, Ic2Electric.charged(Ic2Armor.QUANTUM_LEGGINGS));
		walker.setItemSlot(EquipmentSlot.LEGS, Ic2Electric.charged(Ic2Armor.QUANTUM_LEGGINGS));
		int[] spentAfter = new int[21];
		for (int tick = 1; tick <= 20; tick++) {
			for (Player player : List.of(runner, walker)) {
				// What the player's movement would be this tick: on the ground, moving along x.
				player.setOnGround(true);
				player.setDeltaMovement(0.3, 0.0, 0.0);
				player.setSprinting(player == runner);
				player.aiStep();
			}
			spentAfter[tick] = 1000000 - Ic2Electric.charge(runner.getItemBySlot(EquipmentSlot.LEGS));
		}
		check(helper, spentAfter[9] == 0, "spent after 9 ticks: " + spentAfter[9]);
		check(helper, spentAfter[10] == 1000, "spent after 10 ticks: " + spentAfter[10]);
		check(helper, spentAfter[20] == 2000, "spent after 20 ticks: " + spentAfter[20]);
		int walked = 1000000 - Ic2Electric.charge(walker.getItemBySlot(EquipmentSlot.LEGS));
		check(helper, walked == 0, "walking spent " + walked);
		helper.succeed();
	}

	/**
	 * A charged quantum suit holds a cactus hit of 10 whole: its parts add up to 1.04, so each is
	 * divided by that sum. Every piece pays for its part.
	 */
	@GameTest
	public void chargedQuantumSuitAbsorbsTheWholeHit(GameTestHelper helper) {
		Player suited = helper.makeMockPlayer(GameType.SURVIVAL);
		Map<EquipmentSlot, Item> suit = Map.of(EquipmentSlot.HEAD, Ic2Armor.QUANTUM_HELMET, EquipmentSlot.CHEST, Ic2Armor.QUANTUM_CHESTPLATE,
				EquipmentSlot.LEGS, Ic2Armor.QUANTUM_LEGGINGS, EquipmentSlot.FEET, Ic2Armor.QUANTUM_BOOTS);
		suit.forEach((slot, item) -> suited.setItemSlot(slot, Ic2Electric.charged(item)));
		applyArmour(suited);
		check(helper, suited.getArmorValue() == 21, "armour shown " + suited.getArmorValue());
		hurt(helper, suited, helper.getLevel().damageSources().cactus(), 10.0F);
		check(helper, suited.getHealth() == 20.0F, "health in a charged suit: " + suited.getHealth());
		for (EquipmentSlot slot : suit.keySet()) {
			int charge = Ic2Electric.charge(suited.getItemBySlot(slot));
			check(helper, charge < 1000000 && charge % 30 == 1000000 % 30, slot + " charge " + charge);
		}
		helper.succeed();
	}

	/** The server keeps a quantum state for a player wearing the leggings, and drops it when the player leaves or dies. */
	@GameTest
	public void quantumStateIsDroppedWhenThePlayerLeaves(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.setItemSlot(EquipmentSlot.LEGS, Ic2Electric.charged(Ic2Armor.QUANTUM_LEGGINGS));
			player.aiStep();
			check(helper, Ic2Quantum.has(player), "no state for a player in quantum leggings");
			Ic2Quantum.onDeath(player, helper.getLevel().damageSources().generic());
			check(helper, !Ic2Quantum.has(player), "the state outlived the player's death");
			player.aiStep();
			check(helper, Ic2Quantum.has(player), "no state after the respawn");
			Ic2Quantum.onDisconnect(player.connection, helper.getLevel().getServer());
			check(helper, !Ic2Quantum.has(player), "the state outlived the player's leaving");
		} finally {
			leave(helper, player);
		}
		helper.succeed();
	}

	/**
	 * A filled fuel can burns for its value x 2 ticks, at most 32767, and leaves the empty can in
	 * the fuel slot, in the iron furnace and in the game's furnace; a can with no value is no fuel.
	 */
	@GameTest
	public void filledFuelCanBurnsTwiceItsValueAndGivesTheCanBack(GameTestHelper helper) {
		check(helper, FilledFuelCanItem.burnTicks(15288) == 30576, "burn of 15288: " + FilledFuelCanItem.burnTicks(15288));
		check(helper, FilledFuelCanItem.burnTicks(20000) == FilledFuelCanItem.MAX_BURN_TICKS, "burn of 20000: " + FilledFuelCanItem.burnTicks(20000));
		check(helper, !new ItemStack(Ic2Armor.FILLED_FUEL_CAN).has(DataComponents.COOKING_FUEL), "a can with no value is fuel");

		BlockPos small = new BlockPos(1, 2, 1);
		BlockPos big = new BlockPos(3, 2, 1);
		BlockPos game = new BlockPos(5, 2, 1);
		IronFurnaceBlockEntity smallFurnace = ironFurnace(helper, small, FilledFuelCanItem.filled(Ic2Armor.FILLED_FUEL_CAN, 1000));
		IronFurnaceBlockEntity bigFurnace = ironFurnace(helper, big, FilledFuelCanItem.filled(Ic2Armor.FILLED_FUEL_CAN, 20000));
		helper.setBlock(game, Blocks.FURNACE);
		FurnaceBlockEntity gameFurnace = helper.getBlockEntity(game, FurnaceBlockEntity.class);
		gameFurnace.setItem(0, new ItemStack(Items.IRON_ORE));
		gameFurnace.setItem(1, FilledFuelCanItem.filled(Ic2Armor.FILLED_FUEL_CAN, 1000));
		helper.runAfterDelay(5, () -> {
			check(helper, smallFurnace.rule().maxFuel() == 2000, "a can of 1000 burns " + smallFurnace.rule().maxFuel());
			check(helper, bigFurnace.rule().maxFuel() == FilledFuelCanItem.MAX_BURN_TICKS, "a can of 20000 burns " + bigFurnace.rule().maxFuel());
			for (ItemStack fuel : List.of(smallFurnace.getItem(IronFurnaceBlockEntity.FUEL_SLOT), bigFurnace.getItem(IronFurnaceBlockEntity.FUEL_SLOT),
					gameFurnace.getItem(1))) {
				check(helper, fuel.is(Ic2Armor.FUEL_CAN) && fuel.getCount() == 1, "fuel slot after burning " + fuel);
			}
			helper.succeed();
		});
	}

	private static IronFurnaceBlockEntity ironFurnace(GameTestHelper helper, BlockPos pos, ItemStack fuel) {
		helper.setBlock(pos, Ic2Machines.IRON_FURNACE.defaultBlockState());
		IronFurnaceBlockEntity furnace = helper.getBlockEntity(pos, IronFurnaceBlockEntity.class);
		furnace.setItem(IronFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
		furnace.setItem(IronFurnaceBlockEntity.FUEL_SLOT, fuel);
		return furnace;
	}

	/** The armour points the item itself gives when worn in {@code slot}. */
	private static double armourPoints(ItemStack stack, EquipmentSlot slot) {
		double[] armour = new double[1];
		stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).forEach(slot, (attribute, modifier) -> {
			if (attribute.equals(Attributes.ARMOR)) {
				armour[0] += modifier.amount();
			}
		});
		return armour[0];
	}

	private static ItemStack chest(Player player) {
		return player.getItemBySlot(EquipmentSlot.CHEST);
	}

	private static int fuel(Player player) {
		return JetpackItem.fuel(chest(player));
	}

	/** The keys the player's client says are down, through the server's receiver. */
	private static void keys(GameTestHelper helper, ServerPlayer player, Ic2Keys.Key... down) {
		Ic2Keys.receive(Ic2Keys.KeysPayload.of(down), new ServerPlayNetworking.Context() {
			@Override
			public MinecraftServer server() {
				return helper.getLevel().getServer();
			}

			@Override
			public ServerPlayer player() {
				return player;
			}

			@Override
			public PacketSender responseSender() {
				// the receiver answers nothing
				return null;
			}
		});
	}

	/** The test player leaves: its keys are dropped and it is taken off the player list. */
	private static void leave(GameTestHelper helper, ServerPlayer player) {
		Ic2Keys.onDisconnect(player.connection, helper.getLevel().getServer());
		helper.getLevel().getServer().getPlayerList().remove(player);
	}

	private static final Map<EquipmentSlot, Integer> DIAMOND_POINTS =
			Map.of(EquipmentSlot.HEAD, 3, EquipmentSlot.CHEST, 8, EquipmentSlot.LEGS, 6, EquipmentSlot.FEET, 3);

	/** A player in the game's own diamond armour, attributes not applied yet ({@link #applyArmour}). */
	private static Player inDiamond(GameTestHelper helper) {
		Player player = wearing(helper, EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
		player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
		player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
		return player;
	}

	private static Map<EquipmentSlot, Item> nanoSuit() {
		return Map.of(EquipmentSlot.HEAD, Ic2Armor.NANO_HELMET, EquipmentSlot.CHEST, Ic2Armor.NANO_CHESTPLATE,
				EquipmentSlot.LEGS, Ic2Armor.NANO_LEGGINGS, EquipmentSlot.FEET, Ic2Armor.NANO_BOOTS);
	}

	/**
	 * A mock player never ticks, so the game never moves its worn pieces' attributes onto it: this
	 * does, for the armour slots, as the game's equipment check would.
	 */
	private static void applyArmour(Player player) {
		for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
			ItemAttributeModifiers modifiers = player.getItemBySlot(slot).getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
			modifiers.forEach(slot, (attribute, modifier) -> player.getAttribute(attribute).addTransientModifier(modifier));
		}
	}

	private static Player wearing(GameTestHelper helper, EquipmentSlot slot, ItemStack stack) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemSlot(slot, stack);
		return player;
	}

	/** A mock player standing on the block at {@code pos} of the test structure. */
	private static Player standing(GameTestHelper helper, BlockPos pos) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos at = helper.absolutePos(pos);
		player.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		return player;
	}

	private static void hurt(GameTestHelper helper, LivingEntity wearer, DamageSource source, float amount) {
		wearer.hurtServer(helper.getLevel(), source, amount);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
