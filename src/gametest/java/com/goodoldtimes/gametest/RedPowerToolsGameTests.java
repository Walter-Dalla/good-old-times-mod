package com.goodoldtimes.gametest;

import java.util.List;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;

import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.redpower.FlaxBlock;
import com.goodoldtimes.redpower.RedPowerPlants;
import com.goodoldtimes.redpower.RedPowerTools;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** In-world checks of the RedPower 2 gem tools, sickles, athame and Disjunction. */
public class RedPowerToolsGameTests {
	/** Where the target stands, and the block broken with a sickle. */
	private static final BlockPos CENTER = new BlockPos(3, 1, 3);
	/** The most the game allows: the cooldown of an attack is over before its first tick. */
	private static final double NO_COOLDOWN_ATTACK_SPEED = 1024.0;

	/** A gem pickaxe has iron's level at the diamond's speed: diamond ore drops, obsidian does not. */
	@GameTest
	public void gemPickaxeMinesDiamondOreButNotObsidian(GameTestHelper helper) {
		for (RedPowerTools.GemTools tools : RedPowerTools.gemTools()) {
			ItemStack pickaxe = new ItemStack(tools.pickaxe());
			check(helper, pickaxe.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), pickaxe + " does not harvest diamond ore");
			check(helper, !pickaxe.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), pickaxe + " harvests obsidian");
			float speed = pickaxe.getDestroySpeed(Blocks.STONE.defaultBlockState());
			check(helper, speed == 8.0F, pickaxe + " digs stone at " + speed);
		}
		helper.succeed();
	}

	/** At full attack strength the swords take 7 from an iron golem (no armour), and the other tools 2, 3, 1 and 1. */
	@GameTest
	public void gemSwordHitsSeven(GameTestHelper helper) {
		for (RedPowerTools.GemTools tools : RedPowerTools.gemTools()) {
			assertHit(helper, new ItemStack(tools.sword()), golem(helper), 7.0F);
			assertHit(helper, new ItemStack(tools.pickaxe()), golem(helper), 2.0F);
			assertHit(helper, new ItemStack(tools.axe()), golem(helper), 3.0F);
			assertHit(helper, new ItemStack(tools.shovel()), golem(helper), 1.0F);
			assertHit(helper, new ItemStack(tools.hoe()), golem(helper), 1.0F);
		}
		helper.succeed();
	}

	@GameTest
	public void gemToolsHaveFiveHundredAndOneUses(GameTestHelper helper) {
		for (RedPowerTools.GemTools tools : RedPowerTools.gemTools()) {
			for (Item item : tools.items()) {
				int uses = new ItemStack(item).getMaxDamage();
				check(helper, uses == 501, item + " has " + uses + " uses");
			}
		}
		helper.succeed();
	}

	/** A 7 by 7 of short grass: breaking the middle one cuts the 24 around it for one use, and the outer ring stays. */
	@GameTest
	public void sickleCutsTheFiveByFive(GameTestHelper helper) {
		surround(helper, 3, Blocks.SHORT_GRASS);
		helper.setBlock(CENTER, Blocks.SHORT_GRASS);
		ItemStack sickle = breakCenter(helper, RedPowerTools.GOLDEN_SICKLE);
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				boolean ring = Math.max(Math.abs(dx), Math.abs(dz)) == 3;
				BlockState state = helper.getBlockState(CENTER.offset(dx, 0, dz));
				check(helper, state.is(ring ? Blocks.SHORT_GRASS : Blocks.AIR), dx + ", " + dz + " is " + state);
			}
		}
		check(helper, sickle.getDamageValue() == 1, "the swing spent " + sickle.getDamageValue() + " uses");
		helper.succeed();
	}

	/** Any block broken sets the cut off; a plant one block high and one two blocks high each drop themselves once. */
	@GameTest
	public void sickleDropsWhatItCuts(GameTestHelper helper) {
		surround(helper, 2, Blocks.AIR);
		helper.setBlock(CENTER, Blocks.STONE);
		helper.setBlock(CENTER.east(), Blocks.DANDELION);
		BlockState bush = Blocks.ROSE_BUSH.defaultBlockState();
		helper.setBlock(CENTER.west().above(), bush.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
		helper.setBlock(CENTER.west(), bush);
		check(helper, helper.getBlockState(CENTER.west()).is(Blocks.ROSE_BUSH), "the rose bush did not stand");
		ItemStack sickle = breakCenter(helper, RedPowerTools.IRON_SICKLE);
		check(helper, helper.getBlockState(CENTER.east()).isAir(), "the dandelion stayed");
		check(helper, helper.getBlockState(CENTER.west()).isAir(), "the rose bush stayed");
		check(helper, helper.getBlockState(CENTER.west().above()).isAir(), "the top of the rose bush stayed");
		helper.assertItemEntityCountIs(Items.DANDELION, CENTER, 4.0, 1);
		helper.assertItemEntityCountIs(Items.ROSE_BUSH, CENTER, 4.0, 1);
		check(helper, sickle.getDamageValue() == 1, "the swing spent " + sickle.getDamageValue() + " uses");
		helper.succeed();
	}

	/** Crops, saplings and RedPower's own plants are plants too: ripe wheat, a sapling, the indigo flower and grown flax. */
	@GameTest
	public void sickleHarvestsTheField(GameTestHelper helper) {
		surround(helper, 2, Blocks.AIR);
		helper.setBlock(CENTER, Blocks.STONE);
		BlockState farmland = Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE);
		helper.setBlock(CENTER.east().below(), farmland);
		helper.setBlock(CENTER.west().below(), farmland);
		helper.setBlock(CENTER.north().below(), Blocks.DIRT);
		helper.setBlock(CENTER.south().below(), Blocks.DIRT);
		helper.setBlock(CENTER.east(), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE));
		BlockState flax = RedPowerPlants.FLAX.defaultBlockState();
		helper.setBlock(CENTER.west(), flax.setValue(FlaxBlock.AGE, 4));
		helper.setBlock(CENTER.west().above(), flax.setValue(FlaxBlock.AGE, 5));
		helper.setBlock(CENTER.north(), Blocks.OAK_SAPLING);
		helper.setBlock(CENTER.south(), RedPowerPlants.INDIGO_FLOWER);
		check(helper, helper.getBlockState(CENTER.west()).is(RedPowerPlants.FLAX), "the flax did not stand");
		ItemStack sickle = breakCenter(helper, RedPowerTools.DIAMOND_SICKLE);
		for (BlockPos plant : List.of(CENTER.east(), CENTER.west(), CENTER.west().above(), CENTER.north(), CENTER.south())) {
			check(helper, helper.getBlockState(plant).isAir(), helper.getBlockState(plant) + " stayed");
		}
		helper.assertItemEntityCountIs(Items.WHEAT, CENTER, 4.0, 1);
		helper.assertItemEntityCountIs(Items.OAK_SAPLING, CENTER, 4.0, 1);
		helper.assertItemEntityCountIs(RedPowerPlants.INDIGO_FLOWER_ITEM, CENTER, 4.0, 1);
		helper.assertItemEntityPresent(Items.STRING, CENTER, 4.0);
		check(helper, sickle.getDamageValue() == 1, "the swing spent " + sickle.getDamageValue() + " uses");
		helper.succeed();
	}

	@GameTest
	public void sickleSpendsNothingWithoutPlants(GameTestHelper helper) {
		surround(helper, 2, Blocks.AIR);
		helper.setBlock(CENTER, Blocks.DIRT);
		ItemStack sickle = breakCenter(helper, RedPowerTools.WOODEN_SICKLE);
		check(helper, helper.getBlockState(CENTER).isAir(), "the dirt stayed");
		check(helper, sickle.getDamageValue() == 0, "the swing spent " + sickle.getDamageValue() + " uses");
		helper.succeed();
	}

	/** Leaves are no plant to a sickle, not even when one of them is the block broken. */
	@GameTest
	public void sickleLeavesLeavesAlone(GameTestHelper helper) {
		BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		helper.setBlock(CENTER, leaves);
		helper.setBlock(CENTER.east(), leaves);
		helper.setBlock(CENTER.north(2), leaves);
		ItemStack sickle = breakCenter(helper, RedPowerTools.RUBY_SICKLE);
		check(helper, helper.getBlockState(CENTER).isAir(), "the broken leaves stayed");
		check(helper, helper.getBlockState(CENTER.east()).is(Blocks.OAK_LEAVES), "the leaves beside were cut");
		check(helper, helper.getBlockState(CENTER.north(2)).is(Blocks.OAK_LEAVES), "the leaves two blocks away were cut");
		check(helper, sickle.getDamageValue() == 0, "the swing spent " + sickle.getDamageValue() + " uses");
		helper.succeed();
	}

	/** Uses of each sickle, one to a stack, no enchanting. */
	@GameTest
	public void sickleUsesFollowTheMaterial(GameTestHelper helper) {
		int[] uses = {60, 132, 251, 33, 1562, 501, 501, 501};
		for (int i = 0; i < uses.length; i++) {
			ItemStack sickle = new ItemStack(RedPowerTools.sickles().get(i));
			check(helper, sickle.getMaxDamage() == uses[i], sickle + " has " + sickle.getMaxDamage() + " uses");
			check(helper, sickle.getMaxStackSize() == 1, sickle + " stacks to " + sickle.getMaxStackSize());
			check(helper, !sickle.isEnchantable(), sickle + " is enchantable");
		}
		helper.succeed();
	}

	/** 1.2.5 broke a tool only when its wear passed the number the mod declared: each lasts one use more than that number. */
	@GameTest
	public void toolsLastAsLongAsIn125(GameTestHelper helper) {
		assertUses(helper, RedPowerTools.WOODEN_SICKLE, 60);
		assertUses(helper, RedPowerTools.STONE_SICKLE, 132);
		assertUses(helper, RedPowerTools.IRON_SICKLE, 251);
		assertUses(helper, RedPowerTools.GOLDEN_SICKLE, 33);
		assertUses(helper, RedPowerTools.DIAMOND_SICKLE, 1562);
		assertUses(helper, RedPowerTools.RUBY_SICKLE, 501);
		assertUses(helper, RedPowerTools.EMERALD_SICKLE, 501);
		assertUses(helper, RedPowerTools.SAPPHIRE_SICKLE, 501);
		for (RedPowerTools.GemTools tools : RedPowerTools.gemTools()) {
			tools.items().forEach(tool -> assertUses(helper, tool, 501));
		}
		assertUses(helper, RedPowerTools.ATHAME, 101);
		assertUses(helper, Ic2Tools.WRENCH, 161);
		assertUses(helper, Ic2Resources.TREETAP, 17);
		for (Item bronze : List.of(Ic2Tools.BRONZE_PICKAXE, Ic2Tools.BRONZE_AXE, Ic2Tools.BRONZE_SHOVEL, Ic2Tools.BRONZE_SWORD,
				Ic2Tools.BRONZE_HOE)) {
			assertUses(helper, bronze, 351);
		}
		helper.succeed();
	}

	private static void assertUses(GameTestHelper helper, Item tool, int uses) {
		int actual = new ItemStack(tool).getMaxDamage();
		check(helper, actual == uses, tool + " has " + actual + " uses, not " + uses);
	}

	/** Grass blocks under, and {@code block} on, every cell up to {@code reach} from {@link #CENTER} but the middle one. */
	private static void surround(GameTestHelper helper, int reach, Block block) {
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				helper.setBlock(CENTER.offset(dx, -1, dz), Blocks.GRASS_BLOCK);
				if (dx != 0 || dz != 0) {
					helper.setBlock(CENTER.offset(dx, 0, dz), block);
				}
			}
		}
	}

	/** A survival player breaks the block at {@link #CENTER} with a new {@code sickle}, which is returned. */
	private static ItemStack breakCenter(GameTestHelper helper, Item sickle) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
			ItemStack stack = new ItemStack(sickle);
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			player.gameMode.destroyBlock(helper.absolutePos(CENTER));
			return stack;
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
	}

	@GameTest
	public void athameHitsOneOnAZombie(GameTestHelper helper) {
		assertHit(helper, new ItemStack(RedPowerTools.ATHAME), zombie(helper), 1.0F);
		helper.succeed();
	}

	/** Strength adds its 3 to the 25, and does not multiply the bonus. */
	@GameTest
	public void athameHitsTwentyFiveOnAnEnderman(GameTestHelper helper) {
		assertHit(helper, new ItemStack(RedPowerTools.ATHAME), enderman(helper), 25.0F);
		Player strong = helper.makeMockPlayer(GameType.SURVIVAL);
		strong.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200));
		LivingEntity target = enderman(helper);
		assertHit(helper, strong, new ItemStack(RedPowerTools.ATHAME), target, target, 28.0F);
		helper.succeed();
	}

	/** A player always hits a part of the dragon; the head takes the whole hit, which is the athame's own 1. */
	@GameTest
	public void athameDealsPlainDamageToTheDragon(GameTestHelper helper) {
		EnderDragon dragon = helper.spawnWithNoFreeWill(EntityTypes.ENDER_DRAGON, CENTER.above(4));
		assertHit(helper, helper.makeMockPlayer(GameType.SURVIVAL), new ItemStack(RedPowerTools.ATHAME), dragon.head, dragon, 1.0F);
		helper.succeed();
	}

	@GameTest
	public void athameHasOneHundredAndOneUses(GameTestHelper helper) {
		ItemStack athame = new ItemStack(RedPowerTools.ATHAME);
		check(helper, athame.getMaxDamage() == 101, athame.getMaxDamage() + " uses");
		check(helper, athame.isEnchantable(), "the athame is not enchantable");
		helper.succeed();
	}

	/** It digs cobweb, leaves and stone at the hand's speed; cobweb still gives its string. */
	@GameTest
	public void athameDigsLikeAHand(GameTestHelper helper) {
		ItemStack athame = new ItemStack(RedPowerTools.ATHAME);
		for (Block block : new Block[] {Blocks.COBWEB, Blocks.OAK_LEAVES, Blocks.BAMBOO, Blocks.STONE}) {
			float speed = athame.getDestroySpeed(block.defaultBlockState());
			check(helper, speed == 1.0F, block + " speed " + speed);
		}
		check(helper, athame.isCorrectToolForDrops(Blocks.COBWEB.defaultBlockState()), "the athame does not harvest cobweb");
		helper.succeed();
	}

	/** Level 5 on a ruby sword: its 7 and 30 more. */
	@GameTest
	public void disjunctionAddsSixPerLevelOnAnEnderman(GameTestHelper helper) {
		assertHit(helper, disjunctionSword(helper, 1), enderman(helper), 13.0F);
		assertHit(helper, disjunctionSword(helper, 5), enderman(helper), 37.0F);
		helper.succeed();
	}

	/** On the head, which takes the whole hit, level 5 leaves the ruby sword's 7. */
	@GameTest
	public void disjunctionAddsNothingOnTheDragon(GameTestHelper helper) {
		EnderDragon dragon = helper.spawnWithNoFreeWill(EntityTypes.ENDER_DRAGON, CENTER.above(4));
		assertHit(helper, helper.makeMockServerPlayer(GameType.SURVIVAL), disjunctionSword(helper, 5), dragon.head, dragon, 7.0F);
		helper.succeed();
	}

	@GameTest
	public void disjunctionAddsNothingOnAZombie(GameTestHelper helper) {
		assertHit(helper, disjunctionSword(helper, 5), zombie(helper), 7.0F);
		helper.succeed();
	}

	@GameTest
	public void disjunctionRefusesSharpness(GameTestHelper helper) {
		Holder<Enchantment> disjunction = enchantment(helper, RedPowerTools.DISJUNCTION);
		for (ResourceKey<Enchantment> damage : List.of(Enchantments.SHARPNESS, Enchantments.SMITE, Enchantments.BANE_OF_ARTHROPODS)) {
			check(helper, !Enchantment.areCompatible(disjunction, enchantment(helper, damage)), "Disjunction goes with " + damage);
		}
		check(helper, Enchantment.areCompatible(disjunction, enchantment(helper, Enchantments.LOOTING)), "Disjunction refuses Looting");
		helper.succeed();
	}

	/** Any sword takes it, from the table too; no other tool does. */
	@GameTest
	public void disjunctionGoesOnAnySword(GameTestHelper helper) {
		Holder<Enchantment> disjunction = enchantment(helper, RedPowerTools.DISJUNCTION);
		check(helper, disjunction.is(EnchantmentTags.IN_ENCHANTING_TABLE), "the table does not offer Disjunction");
		for (Item sword : List.of(Items.IRON_SWORD, RedPowerTools.EMERALD.sword(), RedPowerTools.ATHAME)) {
			check(helper, disjunction.value().isPrimaryItem(new ItemStack(sword)), sword + " refuses Disjunction");
		}
		for (Item other : List.of(Items.IRON_AXE, RedPowerTools.EMERALD.pickaxe(), RedPowerTools.IRON_SICKLE)) {
			check(helper, !disjunction.value().canEnchant(new ItemStack(other)), other + " takes Disjunction");
		}
		helper.succeed();
	}

	private static ItemStack disjunctionSword(GameTestHelper helper, int level) {
		ItemStack sword = new ItemStack(RedPowerTools.RUBY.sword());
		sword.enchant(enchantment(helper, RedPowerTools.DISJUNCTION), level);
		return sword;
	}

	private static Holder<Enchantment> enchantment(GameTestHelper helper, ResourceKey<Enchantment> key) {
		return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
	}

	/** Without the zombie's natural armour, which would take part of the hit. */
	private static LivingEntity zombie(GameTestHelper helper) {
		LivingEntity zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, CENTER);
		zombie.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
		return zombie;
	}

	private static LivingEntity enderman(GameTestHelper helper) {
		return helper.spawnWithNoFreeWill(EntityTypes.ENDERMAN, CENTER);
	}

	private static LivingEntity golem(GameTestHelper helper) {
		return helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, CENTER);
	}

	/** By a server player: the damage of an enchantment is added only for one. */
	private static void assertHit(GameTestHelper helper, ItemStack weapon, LivingEntity target, float expected) {
		assertHit(helper, helper.makeMockServerPlayer(GameType.SURVIVAL), weapon, target, target, expected);
	}

	/**
	 * {@code player}, holding {@code weapon}, hits {@code hit} once, at full attack strength, and
	 * {@code target}, the same entity or the one it is a part of, loses {@code expected}; then it is gone.
	 */
	private static void assertHit(GameTestHelper helper, Player player, ItemStack weapon, Entity hit, LivingEntity target, float expected) {
		// A mock player never ticks: the attributes of the held item are set by hand, and its cooldown would never end.
		Multimap<Holder<Attribute>, AttributeModifier> modifiers = HashMultimap.create();
		weapon.forEachModifier(EquipmentSlot.MAINHAND, modifiers::put);
		player.getAttributes().addTransientAttributeModifiers(modifiers);
		player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
		player.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(NO_COOLDOWN_ATTACK_SPEED);
		// The half tick is the one the game adds in an attack.
		float strength = player.getAttackStrengthScale(0.5F);
		check(helper, strength == 1.0F, weapon + " hits at attack strength " + strength);
		float before = target.getHealth();
		player.attack(hit);
		float lost = before - target.getHealth();
		target.discard();
		check(helper, Math.abs(lost - expected) < 0.001F, weapon + " took " + lost + " from " + target.getType() + ", not " + expected);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
