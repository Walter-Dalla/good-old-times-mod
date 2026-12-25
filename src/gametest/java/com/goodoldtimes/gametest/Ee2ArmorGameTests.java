package com.goodoldtimes.gametest;

import java.util.List;
import java.util.function.Consumer;

import com.goodoldtimes.ee2.Ee2Armor;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.armor.RedPlusPassives;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the armour of Equivalent Exchange 2. */
public class Ee2ArmorGameTests {
	private static final float EPS = 1.0E-4F;
	private static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
	private static final List<Item> DARK = List.of(Ee2Armor.DARK_MATTER_HELMET, Ee2Armor.DARK_MATTER_CHESTPLATE, Ee2Armor.DARK_MATTER_LEGGINGS,
			Ee2Armor.DARK_MATTER_BOOTS);
	private static final List<Item> RED_PLUS = List.of(Ee2Armor.ABYSS_HELMET, Ee2Armor.INFERNAL_ARMOR, Ee2Armor.GRAVITY_GREAVES, Ee2Armor.HURRICANE_BOOTS);

	/** A full dark set holds a hit of 20 whole and lets 1 of 21 through; it shows a full bar and does not wear. */
	@GameTest
	public void aDarkSetHoldsTwenty(GameTestHelper helper) {
		DamageSource cactus = helper.getLevel().damageSources().cactus();
		Player held = wearing(helper, DARK);
		check(helper, held.getArmorValue() == 20, "armour shown " + held.getArmorValue());
		takes(helper, held, cactus, 20.0F, 0.0F);
		takes(helper, wearing(helper, DARK), cactus, 21.0F, 1.0F);
		for (EquipmentSlot slot : SLOTS) {
			check(helper, !held.getItemBySlot(slot).isDamageableItem(), slot + " can wear");
			check(helper, !held.getItemBySlot(slot).isEnchantable(), slot + " can be enchanted");
		}
		helper.succeed();
	}

	/** The void, drowning and hunger pass the game's armour, and a full set holds them all the same. */
	@GameTest
	public void aRedPlusSetHoldsTheVoid(GameTestHelper helper) {
		var sources = helper.getLevel().damageSources();
		for (DamageSource source : List.of(sources.fellOutOfWorld(), sources.drown(), sources.starve())) {
			takes(helper, wearing(helper, RED_PLUS), source, 50.0F, 0.0F);
			takes(helper, wearing(helper, RED_PLUS), source, 51.0F, 1.0F);
		}
		helper.succeed();
	}

	/** On a fall the boots hold 0.2 of a point, and the other three pieces 0.8 of the rest. */
	@GameTest
	public void theBootsHoldLittleOfAFall(GameTestHelper helper) {
		DamageSource fall = helper.getLevel().damageSources().fall();
		Player boots = helper.makeMockPlayer(GameType.SURVIVAL);
		boots.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ee2Armor.DARK_MATTER_BOOTS));
		takes(helper, boots, fall, 10.0F, 9.8F);
		takes(helper, wearing(helper, DARK), fall, 10.0F, 9.8F * 0.2F);
		helper.succeed();
	}

	/** The points a piece shows hold nothing: the chestplate holds 0.3 of a hit with its armour attribute and without it. */
	@GameTest
	public void theShownPointsHoldNothing(GameTestHelper helper) {
		DamageSource cactus = helper.getLevel().damageSources().cactus();
		for (boolean shown : new boolean[] {true, false}) {
			ItemStack chestplate = new ItemStack(Ee2Armor.DARK_MATTER_CHESTPLATE);
			if (!shown) {
				chestplate.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
			}
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemSlot(EquipmentSlot.CHEST, chestplate);
			applyAttributes(player);
			check(helper, player.getArmorValue() == (shown ? 6 : 0), "armour shown " + player.getArmorValue());
			takes(helper, player, cactus, 10.0F, 7.0F);
		}
		helper.succeed();
	}

	/** The upgrade asks for a full Klein Star Omega and for rings that are switched off. */
	@GameTest
	public void theUpgradeAsksForAFullStar(GameTestHelper helper) {
		long full = Ee2Klein.KLEIN_STAR_OMEGA.capacity();
		check(helper, boots(helper, full, false).is(Ee2Armor.HURRICANE_BOOTS), "a full star does not make the boots");
		check(helper, boots(helper, full - 1, false).isEmpty(), "a star one point short makes the boots");
		check(helper, boots(helper, full, true).isEmpty(), "a ring switched on makes the boots");
		helper.succeed();
	}

	private static ItemStack boots(GameTestHelper helper, long points, boolean active) {
		ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_OMEGA);
		KleinStarItem.setPoints(star, points);
		ItemStack ring = new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE);
		if (active) {
			ring.set(Ee2Components.ACTIVE, true);
		}
		CraftingInput grid = CraftingInput.of(2, 2, List.of(new ItemStack(Ee2Armor.RED_MATTER_BOOTS), star, ring,
				new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE)));
		return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel())
				.map(recipe -> recipe.value().assemble(grid)).orElse(ItemStack.EMPTY);
	}

	/** Twenty ticks of the jump key held, from the jump on: the height is the original's, stepped with its own numbers. */
	@GameTest
	public void theBootsClimbAsTheOriginal(GameTestHelper helper) {
		Player player = inTheAir(helper, Ee2Armor.HURRICANE_BOOTS);
		double from = player.getY();
		player.setDeltaMovement(0.0, 0.42F, 0.0);
		for (int tick = 0; tick < 20; tick++) {
			player.travel(Vec3.ZERO);
			RedPlusPassives.move(player, RedPlusPassives.BOOTS, true);
		}
		double height = player.getY() - from;
		check(helper, Math.abs(height - 10.631064) < 1.0E-4, "climbed " + height);
		helper.succeed();
	}

	/** The rise is held at 1 and the fall slowed, unless sneaking; off, or without the boots, nothing changes. */
	@GameTest
	public void theBootsHoldTheRiseAndTheFall(GameTestHelper helper) {
		Player player = inTheAir(helper, Ee2Armor.HURRICANE_BOOTS);
		check(helper, near(moved(player, RedPlusPassives.BOOTS, 3.0), 1.0), "the rise is not held");
		check(helper, player.isSprinting(), "no sprint");
		check(helper, near(moved(player, RedPlusPassives.BOOTS, -1.0), -0.88), "the fall is not slowed");
		check(helper, near(moved(player, 0, -1.0), -1.0), "slowed with the powers off");
		player.setShiftKeyDown(true);
		check(helper, near(moved(player, RedPlusPassives.BOOTS, -1.0), -1.0), "slowed while sneaking");
		player.setShiftKeyDown(false);
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ee2Armor.RED_MATTER_BOOTS));
		check(helper, near(moved(player, RedPlusPassives.BOOTS, -1.0), -1.0), "slowed by plain red boots");
		helper.succeed();
	}

	/** The push in the air is 0.04 more a tick, and none on the ground. */
	@GameTest
	public void theBootsPushInTheAir(GameTestHelper helper) {
		Player player = inTheAir(helper, Ee2Armor.HURRICANE_BOOTS);
		player.setYRot(0.0F);
		player.zza = 1.0F;
		moved(player, RedPlusPassives.BOOTS, 0.0);
		check(helper, near(player.getDeltaMovement().z, 0.04), "pushed " + player.getDeltaMovement());
		player.setOnGround(true);
		moved(player, RedPlusPassives.BOOTS, 0.0);
		check(helper, near(player.getDeltaMovement().z, 0.0), "pushed on the ground " + player.getDeltaMovement());
		helper.succeed();
	}

	/** The greaves slow a creature that goes east or south to a tenth, and leave the others. */
	@GameTest
	public void theGreavesSlowWhatGoesEastOrSouth(GameTestHelper helper) {
		Mob east = still(helper, new Vec3(2.5, 2.0, 3.5));
		Mob west = still(helper, new Vec3(4.5, 2.0, 3.5));
		east.setDeltaMovement(0.5, 0.25, -0.5);
		west.setDeltaMovement(-0.5, 0.25, -0.5);
		with(helper, player -> {
			player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Ee2Armor.GRAVITY_GREAVES));
			RedPlusPassives.tick(player);
		});
		check(helper, east.getDeltaMovement().distanceTo(new Vec3(0.05, 0.25, -0.05)) < EPS, "east " + east.getDeltaMovement());
		check(helper, west.getDeltaMovement().equals(new Vec3(-0.5, 0.25, -0.5)), "west " + west.getDeltaMovement());
		helper.succeed();
	}

	/** The helmet gives back the last second of air, the boots forget the fall, and the chestplate leaves poison as it is. */
	@GameTest
	public void theOtherPassives(GameTestHelper helper) {
		with(helper, player -> {
			player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Ee2Armor.ABYSS_HELMET));
			player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Ee2Armor.INFERNAL_ARMOR));
			player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ee2Armor.HURRICANE_BOOTS));
			player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
			player.fallDistance = 30.0;
			player.setAirSupply(5);
			RedPlusPassives.tick(player);
			check(helper, player.getAirSupply() == 20, "air " + player.getAirSupply());
			check(helper, player.fallDistance == 0.0, "fall " + player.fallDistance);
			check(helper, player.hasEffect(MobEffects.POISON), "the poison is gone");
			player.setAirSupply(120);
			RedPlusPassives.tick(player);
			check(helper, player.getAirSupply() == 120, "air " + player.getAirSupply());
		});
		helper.succeed();
	}

	/** Fire and falls do not reach who wears the chestplate and the boots; each protects from its own. */
	@GameTest
	public void fireAndFallsAreRefused(GameTestHelper helper) {
		var sources = helper.getLevel().damageSources();
		with(helper, player -> {
			check(helper, allows(player, sources.lava()) && allows(player, sources.fall()), "refused without armour");
			player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Ee2Armor.INFERNAL_ARMOR));
			check(helper, !allows(player, sources.lava()) && !allows(player, sources.onFire()) && allows(player, sources.fall()), "the chestplate");
			player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Ee2Armor.RED_MATTER_CHESTPLATE));
			player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ee2Armor.HURRICANE_BOOTS));
			check(helper, allows(player, sources.lava()) && !allows(player, sources.fall()) && allows(player, sources.enderPearl()), "the boots");
		});
		helper.succeed();
	}

	private static boolean allows(ServerPlayer player, DamageSource source) {
		return ServerLivingEntityEvents.ALLOW_DAMAGE.invoker().allowDamage(player, source, 1.0F);
	}

	/** The upward speed after one tick of the boots, from {@code rise}. */
	private static double moved(Player player, int moves, double rise) {
		player.setDeltaMovement(0.0, rise, 0.0);
		RedPlusPassives.move(player, moves, false);
		return player.getDeltaMovement().y;
	}

	private static boolean near(double value, double expected) {
		return Math.abs(value - expected) < 1.0E-6;
	}

	/** A player far above the structure, with {@code boots} on. */
	private static Player inTheAir(GameTestHelper helper, Item boots) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(boots));
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 40.0, 3.5)));
		return player;
	}

	private static Mob still(GameTestHelper helper, Vec3 pos) {
		Mob mob = helper.spawn(EntityTypes.COW, pos);
		mob.setNoAi(true);
		return mob;
	}

	/** Runs {@code test} with a player in the level, in survival and without items, who leaves in the same tick. */
	private static void with(GameTestHelper helper, Consumer<ServerPlayer> test) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.getInventory().clearContent();
			player.getInventory().setSelectedSlot(0);
			player.setGameMode(GameType.SURVIVAL);
			player.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 3.5)), 0.0F, 0.0F);
			test.accept(player);
		} finally {
			player.level().getServer().getPlayerList().remove(player);
			Ee2Power.forget(player);
		}
	}

	/** A survival player in the four pieces, helmet first. */
	private static Player wearing(GameTestHelper helper, List<Item> set) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (int i = 0; i < SLOTS.size(); i++) {
			player.setItemSlot(SLOTS.get(i), new ItemStack(set.get(i)));
		}
		applyAttributes(player);
		return player;
	}

	/** What the game's equipment check does for a player who ticks, which a mock one does not. */
	private static void applyAttributes(Player player) {
		for (EquipmentSlot slot : SLOTS) {
			player.getItemBySlot(slot).getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
					.forEach(slot, (attribute, modifier) -> player.getAttribute(attribute).addTransientModifier(modifier));
		}
	}

	private static void takes(GameTestHelper helper, Player player, DamageSource source, float hit, float expected) {
		float before = player.getHealth();
		player.hurtServer(helper.getLevel(), source, hit);
		float taken = before - player.getHealth();
		check(helper, Math.abs(taken - expected) < EPS, "took " + taken + " of " + hit + " from " + source.getMsgId() + ", not " + expected);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
