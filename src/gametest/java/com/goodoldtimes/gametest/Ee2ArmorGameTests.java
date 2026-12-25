package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.goodoldtimes.ee2.Ee2Armor;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Nova;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.LootBallEntity;
import com.goodoldtimes.ee2.NovaPrimedEntity;
import com.goodoldtimes.ee2.armor.RedPlusKeys;
import com.goodoldtimes.ee2.armor.RedPlusPassives;
import com.goodoldtimes.ee2.power.PowerState;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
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

	/** The helmet gives back the last second of air, the boots forget the fall, and the chestplate puts out flames four times as fast and leaves poison as it is. */
	@GameTest
	public void theOtherPassives(GameTestHelper helper) {
		with(helper, player -> {
			player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Ee2Armor.ABYSS_HELMET));
			player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Ee2Armor.INFERNAL_ARMOR));
			player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ee2Armor.HURRICANE_BOOTS));
			player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
			player.fallDistance = 30.0;
			player.setAirSupply(5);
			player.setRemainingFireTicks(100);
			RedPlusPassives.tick(player);
			check(helper, player.getAirSupply() == 20, "air " + player.getAirSupply());
			check(helper, player.fallDistance == 0.0, "fall " + player.fallDistance);
			check(helper, player.hasEffect(MobEffects.POISON), "the poison is gone");
			// The game itself takes the fourth.
			check(helper, player.getRemainingFireTicks() == 97, "fire " + player.getRemainingFireTicks());
			player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Ee2Armor.RED_MATTER_CHESTPLATE));
			RedPlusPassives.tick(player);
			check(helper, player.getRemainingFireTicks() == 97, "plain red matter puts out the fire");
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

	/**
	 * The charge key switches the attacks, the toggle key the movement, and 20 ticks pass between two presses of either. The
	 * boots look at their mode every tick, so their first press switches it on; the first of the other only says it is off.
	 */
	@GameTest
	public void theKeysSwitchTheModes(GameTestHelper helper) {
		with(helper, player -> {
			PowerState state = PowerState.of(player.getUUID());
			Ee2Power.handle(player, Ee2Power.KEY_CHARGE);
			Ee2Power.handle(player, Ee2Power.KEY_TOGGLE);
			check(helper, state.toggleCooldown() == 0, "a key answered without armour");

			player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ee2Armor.HURRICANE_BOOTS));
			Ee2Power.handle(player, Ee2Power.KEY_CHARGE);
			check(helper, state.toggleCooldown() == 0, "the boots answered the charge key");
			RedPlusPassives.tick(player);
			Ee2Power.handle(player, Ee2Power.KEY_TOGGLE);
			check(helper, state.isOn(PowerState.Mode.ARMOR_MOVEMENT) && state.toggleCooldown() == 20, "the movement is not on");
			Ee2Power.handle(player, Ee2Power.KEY_TOGGLE);
			check(helper, state.isOn(PowerState.Mode.ARMOR_MOVEMENT), "no wait between two presses");

			player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Ee2Armor.GRAVITY_GREAVES));
			for (boolean on : new boolean[] {false, true, false}) {
				state.setToggleCooldown(0);
				Ee2Power.handle(player, Ee2Power.KEY_CHARGE);
				check(helper, state.isOn(PowerState.Mode.ARMOR_OFFENSIVE) == on, "the attacks are not " + on);
			}
		});
		helper.succeed();
	}

	/** The combustion clears stone and lights a nova with no fuse left, which neither drops nor vanishes; with the attacks off, nothing. */
	@GameTest
	public void theChestplateLightsANova(GameTestHelper helper) {
		BlockPos nova = new BlockPos(5, 3, 3);
		BlockPos stone = new BlockPos(1, 3, 3);
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(7, 7, 7))) {
			boolean edge = Math.min(Math.min(pos.getX(), pos.getY()), pos.getZ()) == 0 || Math.max(Math.max(pos.getX(), pos.getY()), pos.getZ()) == 7;
			helper.setBlock(pos, edge ? Blocks.OBSIDIAN : Blocks.AIR);
		}
		helper.setBlock(nova, Ee2Nova.NOVA_CATALYST);
		helper.setBlock(stone, Blocks.STONE);
		AABB bounds = helper.getBounds().inflate(1);
		with(helper, player -> {
			player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Ee2Armor.INFERNAL_ARMOR));
			Ee2Power.handle(player, Ee2Power.KEY_EXTRA);
			check(helper, helper.getBlockState(nova).is(Ee2Nova.NOVA_CATALYST), "it explodes while off");
			attacksOn(player);
			Ee2Power.handle(player, Ee2Power.KEY_EXTRA);
		});
		List<NovaPrimedEntity> lit = helper.getLevel().getEntitiesOfClass(NovaPrimedEntity.class, bounds);
		List<LootBallEntity> balls = helper.getLevel().getEntitiesOfClass(LootBallEntity.class, bounds);
		int items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).size();
		lit.forEach(Entity::discard);
		balls.forEach(Entity::discard);
		check(helper, lit.size() == 1 && lit.getFirst().getFuse() == 0, "lit: " + lit);
		check(helper, helper.getBlockState(nova).isAir() && helper.getBlockState(stone).isAir(), "a block is left");
		check(helper, items == 0 && balls.size() == 1 && balls.getFirst().items().stream().allMatch(stack -> stack.is(Items.COBBLESTONE)),
				items + " items and the loot balls " + balls);
		helper.succeed();
	}

	/** The lightning falls on the block looked at, a source of water too, at its corner; taken out before it strikes. */
	@GameTest
	public void theHelmetCallsLightning(GameTestHelper helper) {
		BlockPos wall = new BlockPos(3, 3, 6);
		helper.setBlock(wall, Blocks.STONE);
		with(helper, player -> {
			player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Ee2Armor.ABYSS_HELMET));
			Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
			check(helper, bolts(helper).isEmpty(), "lightning while off");
			attacksOn(player);
			Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
			List<Vec3> onWall = bolts(helper);
			check(helper, onWall.equals(List.of(Vec3.atLowerCornerOf(helper.absolutePos(wall)))), "on the wall " + onWall);

			BlockPos water = new BlockPos(3, 3, 5);
			helper.setBlock(water, Blocks.WATER);
			Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
			helper.setBlock(water, Blocks.AIR);
			List<Vec3> onWater = bolts(helper);
			check(helper, onWater.equals(List.of(Vec3.atLowerCornerOf(helper.absolutePos(water)))), "on the water " + onWater);
		});
		helper.succeed();
	}

	/** With sneak held, creatures and arrows are pushed away, more the nearer they are, and the player dives. */
	@GameTest
	public void theGreavesPushAndDive(GameTestHelper helper) {
		Mob near = still(helper, new Vec3(4.0, 2.0, 3.5));
		Mob far = still(helper, new Vec3(1.5, 2.0, 1.5));
		Arrow arrow = helper.spawn(EntityTypes.ARROW, new Vec3(3.5, 4.0, 5.5));
		near.setDeltaMovement(Vec3.ZERO);
		far.setDeltaMovement(Vec3.ZERO);
		arrow.setDeltaMovement(Vec3.ZERO);
		with(helper, player -> {
			player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Ee2Armor.GRAVITY_GREAVES));
			Ee2Power.hold(player, (byte) Ee2Power.heldBit(Ee2Power.KEY_SNEAK));
			RedPlusPassives.tick(player);
			check(helper, near.getDeltaMovement().equals(Vec3.ZERO), "pushed while off");
			attacksOn(player);
			RedPlusPassives.tick(player);
			check(helper, near.getDeltaMovement().distanceTo(new Vec3(0.4, 0.06, 0.0)) < EPS, "near " + near.getDeltaMovement());
			check(helper, far.getDeltaMovement().distanceTo(new Vec3(-0.1, 0.06, -0.1)) < EPS, "far " + far.getDeltaMovement());
			check(helper, arrow.getDeltaMovement().distanceTo(new Vec3(0.0, 0.06, 0.1)) < EPS, "arrow " + arrow.getDeltaMovement());

			player.setDeltaMovement(Vec3.ZERO);
			RedPlusKeys.dive(player, RedPlusPassives.GREAVES, false);
			check(helper, player.getDeltaMovement().y == 0.0, "dives without the key");
			RedPlusKeys.dive(player, RedPlusPassives.GREAVES, true);
			check(helper, near(player.getDeltaMovement().y, -0.97), "dives at " + player.getDeltaMovement().y);
		});
		arrow.discard();
		helper.succeed();
	}

	/** What the server tells the client of the boots: on, then off for each reason, and nothing while it stays the same. */
	@GameTest
	public void theClientIsToldOfTheBoots(GameTestHelper helper) {
		told(helper, UUID.randomUUID(), (player, sent) -> {
			expect(helper, player, sent, "nothing worn");
			player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ee2Armor.HURRICANE_BOOTS));
			expect(helper, player, sent, "movement off");
			Ee2Power.handle(player, Ee2Power.KEY_TOGGLE);
			expect(helper, player, sent, "movement on", RedPlusPassives.BOOTS);
			expect(helper, player, sent, "the same");

			player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
			expect(helper, player, sent, "boots off", 0);
			player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ee2Armor.HURRICANE_BOOTS));
			expect(helper, player, sent, "boots on again", RedPlusPassives.BOOTS);
			player.setGameMode(GameType.SPECTATOR);
			expect(helper, player, sent, "spectator", 0);
			// The original does not look at the flight: the rise and the fall of the boots count there too.
			player.setGameMode(GameType.CREATIVE);
			player.getAbilities().flying = true;
			expect(helper, player, sent, "creative flight", RedPlusPassives.BOOTS);
			player.getAbilities().flying = false;
			player.setGameMode(GameType.SURVIVAL);
			PowerState.of(player.getUUID()).setToggleCooldown(0);
			Ee2Power.handle(player, Ee2Power.KEY_TOGGLE);
			expect(helper, player, sent, "movement off again", 0);
		});
		helper.succeed();
	}

	/** The dive is told only with the greaves, the attacks on and sneak held, all three. */
	@GameTest
	public void theClientIsToldOfTheDive(GameTestHelper helper) {
		told(helper, UUID.randomUUID(), (player, sent) -> {
			byte sneak = (byte) Ee2Power.heldBit(Ee2Power.KEY_SNEAK);
			player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Ee2Armor.GRAVITY_GREAVES));
			Ee2Power.hold(player, sneak);
			expect(helper, player, sent, "attacks off");
			attacksOn(player);
			expect(helper, player, sent, "attacks on", RedPlusPassives.GREAVES);
			Ee2Power.hold(player, (byte) 0);
			expect(helper, player, sent, "sneak up", 0);
			Ee2Power.hold(player, sneak);
			expect(helper, player, sent, "sneak down", RedPlusPassives.GREAVES);
			player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Ee2Armor.RED_MATTER_LEGGINGS));
			expect(helper, player, sent, "plain red leggings", 0);
		});
		helper.succeed();
	}

	/** Another dimension keeps the powers on, as the client does; death puts them off until the boots are worn again, for the mode outlives it. */
	@GameTest
	public void theClientIsToldAfterDeathAndTravel(GameTestHelper helper) {
		told(helper, UUID.randomUUID(), (player, sent) -> {
			bootsOn(player);
			expect(helper, player, sent, "movement on", RedPlusPassives.BOOTS);
			player.teleportTo(helper.getLevel().getServer().getLevel(Level.NETHER), 0.5, 100.0, 0.5, Set.of(), 0.0F, 0.0F, false);
			expect(helper, player, sent, "in the nether");
			player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
			expect(helper, player, sent, "boots off in the nether", 0);
			bootsOn(player);
			expect(helper, player, sent, "boots on in the nether", RedPlusPassives.BOOTS);
			player.setHealth(0.0F);
			expect(helper, player, sent, "dead", 0);

			ServerPlayer again = player.level().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
			expect(helper, again, sent, "alive without boots");
			again.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ee2Armor.HURRICANE_BOOTS));
			expect(helper, again, sent, "boots on after death", RedPlusPassives.BOOTS);
		});
		helper.succeed();
	}

	/** Who leaves with the powers on and joins again is told again. */
	@GameTest
	public void theClientIsToldAgainAfterJoining(GameTestHelper helper) {
		UUID id = UUID.randomUUID();
		for (int visit = 0; visit < 2; visit++) {
			told(helper, id, (player, sent) -> {
				bootsOn(player);
				expect(helper, player, sent, "just joined", RedPlusPassives.BOOTS);
			});
		}
		helper.succeed();
	}

	@GameTest
	public void theMovesSurviveTheTrip(GameTestHelper helper) {
		ByteBuf buffer = Unpooled.buffer();
		for (int moves = 0; moves <= (RedPlusPassives.BOOTS | RedPlusPassives.GREAVES); moves++) {
			var sent = new RedPlusPassives.MovesPayload((byte) moves);
			RedPlusPassives.MovesPayload.CODEC.encode(buffer, sent);
			check(helper, buffer.readableBytes() == 1, buffer.readableBytes() + " bytes");
			check(helper, RedPlusPassives.MovesPayload.CODEC.decode(buffer).equals(sent), moves + " changed on the way");
		}
		buffer.release();
		helper.succeed();
	}

	private static void bootsOn(ServerPlayer player) {
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ee2Armor.HURRICANE_BOOTS));
		PowerState state = PowerState.of(player.getUUID());
		while (!state.isOn(PowerState.Mode.ARMOR_MOVEMENT)) {
			state.next(PowerState.Mode.ARMOR_MOVEMENT);
		}
	}

	/** One tick of the server for {@code player}, and the flags that reached the client in it. */
	private static void expect(GameTestHelper helper, ServerPlayer player, EmbeddedChannel sent, String when, Integer... flags) {
		sent.outboundMessages().clear();
		RedPlusPassives.tick(player);
		sent.flushOutbound();
		List<Integer> told = sent.outboundMessages().stream().filter(ClientboundCustomPayloadPacket.class::isInstance)
				.map(packet -> ((ClientboundCustomPayloadPacket) packet).payload())
				.filter(RedPlusPassives.MovesPayload.class::isInstance).map(payload -> (int) ((RedPlusPassives.MovesPayload) payload).flags()).toList();
		check(helper, told.equals(List.of(flags)), when + ": told " + told + ", not " + List.of(flags));
	}

	/** Runs {@code test} with a player whose client knows the payload and what the server sends it; the player leaves in the same tick. */
	private static void told(GameTestHelper helper, UUID id, BiConsumer<ServerPlayer, EmbeddedChannel> test) {
		MinecraftServer server = helper.getLevel().getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(id, "armor-player"), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		EmbeddedChannel channel = new EmbeddedChannel();
		channel.pipeline().addLast(connection);
		channel.pipeline().fireChannelActive();
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		try {
			player.getInventory().clearContent();
			player.setGameMode(GameType.SURVIVAL);
			player.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 3.5)));
			// What Fabric's client says when it joins; without it the server sends it nothing.
			player.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(
					new RegistrationPayload(RegistrationPayload.REGISTER, List.of(RedPlusPassives.MovesPayload.TYPE.id()))));
			test.accept(player, channel);
		} finally {
			// A death leaves another player in the place of this one.
			ServerPlayer last = server.getPlayerList().getPlayer(id);
			ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(last.connection, server);
			server.getPlayerList().remove(last);
		}
	}

	private static void attacksOn(ServerPlayer player) {
		PowerState state = PowerState.of(player.getUUID());
		while (!state.isOn(PowerState.Mode.ARMOR_OFFENSIVE)) {
			state.next(PowerState.Mode.ARMOR_OFFENSIVE);
		}
	}

	/** Where the lightning just called stands; it is taken out before it strikes. */
	private static List<Vec3> bolts(GameTestHelper helper) {
		List<LightningBolt> bolts = helper.getLevel().getEntitiesOfClass(LightningBolt.class, helper.getBounds().inflate(1));
		bolts.forEach(Entity::discard);
		return bolts.stream().map(Entity::position).toList();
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
