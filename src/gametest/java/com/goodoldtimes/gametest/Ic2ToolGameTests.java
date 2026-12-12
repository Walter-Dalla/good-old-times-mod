package com.goodoldtimes.gametest;

import java.lang.reflect.Field;

import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2Tools;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** In-world checks of the IndustrialCraft 2 tools. */
public class Ic2ToolGameTests {
	/** The block broken under test. */
	private static final BlockPos BLOCK = new BlockPos(3, 1, 3);

	/**
	 * A charged mining drill digs stone and dirt at 8 and planks at 1, and each block broken costs
	 * 50 EU; with 30 EU left it digs stone at 1 and a block broken costs nothing.
	 */
	@GameTest
	public void drillSpendsFiftyPerBlock(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack drill = held(player, Ic2Electric.charged(Ic2Tools.MINING_DRILL));
		check(helper, drill.getDestroySpeed(Blocks.STONE.defaultBlockState()) == 8.0F, "stone speed " + drill.getDestroySpeed(Blocks.STONE.defaultBlockState()));
		check(helper, drill.getDestroySpeed(Blocks.DIRT.defaultBlockState()) == 8.0F, "dirt speed " + drill.getDestroySpeed(Blocks.DIRT.defaultBlockState()));
		check(helper, drill.getDestroySpeed(Blocks.OAK_PLANKS.defaultBlockState()) == 1.0F, "planks speed " + drill.getDestroySpeed(Blocks.OAK_PLANKS.defaultBlockState()));
		breakWith(helper, player, drill, Blocks.STONE);
		check(helper, Ic2Electric.charge(drill) == 9950, "after one block: " + Ic2Electric.charge(drill));
		breakWith(helper, player, drill, Blocks.DIRT);
		check(helper, Ic2Electric.charge(drill) == 9900, "after two blocks: " + Ic2Electric.charge(drill));

		ItemStack low = held(player, new ItemStack(Ic2Tools.MINING_DRILL));
		Ic2Electric.charge(low, 30, 1, true, false);
		check(helper, low.getDestroySpeed(Blocks.STONE.defaultBlockState()) == 1.0F, "speed with 30 EU " + low.getDestroySpeed(Blocks.STONE.defaultBlockState()));
		breakWith(helper, player, low, Blocks.STONE);
		check(helper, Ic2Electric.charge(low) == 30, "a block broken with 30 EU took " + (30 - Ic2Electric.charge(low)));
		helper.succeed();
	}

	/**
	 * An empty drill digs everything at 1, like a hand, but its type and level still decide the
	 * drops, as in 1.2.5: stone and iron ore drop, obsidian does not.
	 */
	@GameTest
	public void emptyDrillDigsLikeAHand(GameTestHelper helper) {
		ItemStack drill = new ItemStack(Ic2Tools.MINING_DRILL);
		for (Block block : new Block[] {Blocks.STONE, Blocks.DIRT, Blocks.IRON_ORE, Blocks.OAK_PLANKS}) {
			float speed = drill.getDestroySpeed(block.defaultBlockState());
			check(helper, speed == 1.0F, block + " speed " + speed);
		}
		check(helper, drill.isCorrectToolForDrops(Blocks.STONE.defaultBlockState()), "an empty drill does not harvest stone");
		check(helper, drill.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState()), "an empty drill does not harvest iron ore");
		check(helper, drill.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), "an empty drill does not harvest diamond ore");
		check(helper, !drill.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "an iron-level drill harvests obsidian");
		helper.succeed();
	}

	/**
	 * The diamond drill digs obsidian at 16 and harvests it, and pays 80 EU for it; the mining
	 * drill digs it at 8 but cannot harvest it.
	 */
	@GameTest
	public void diamondDrillMinesObsidian(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
		ItemStack diamond = held(player, Ic2Electric.charged(Ic2Tools.DIAMOND_DRILL));
		check(helper, diamond.getDestroySpeed(obsidian) == 16.0F, "diamond drill speed " + diamond.getDestroySpeed(obsidian));
		check(helper, diamond.isCorrectToolForDrops(obsidian), "the diamond drill does not harvest obsidian");
		breakWith(helper, player, diamond, Blocks.OBSIDIAN);
		check(helper, Ic2Electric.charge(diamond) == 10000 - 80, "after obsidian: " + Ic2Electric.charge(diamond));

		ItemStack iron = Ic2Electric.charged(Ic2Tools.MINING_DRILL);
		check(helper, iron.getDestroySpeed(obsidian) == 8.0F, "mining drill speed " + iron.getDestroySpeed(obsidian));
		check(helper, !iron.isCorrectToolForDrops(obsidian), "the mining drill harvests obsidian");
		helper.succeed();
	}

	/** A charged chainsaw at full attack strength hits a villager (20 health, no armour) for 10 and pays 100 EU. */
	@GameTest
	public void chainsawHitsForTenWhileCharged(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack chainsaw = held(player, Ic2Electric.charged(Ic2Tools.CHAINSAW));
		Villager target = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, BLOCK);
		attack(helper, player, target);
		check(helper, target.getHealth() == target.getMaxHealth() - 10.0F, "health after the hit " + target.getHealth());
		check(helper, Ic2Electric.charge(chainsaw) == 10000 - 100, "charge after the hit " + Ic2Electric.charge(chainsaw));
		helper.succeed();
	}

	/** With 99 EU, less than two operations, the chainsaw hits for 1; the first operation is still paid. */
	@GameTest
	public void chainsawHitsForOneWhenEmpty(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack chainsaw = held(player, new ItemStack(Ic2Tools.CHAINSAW));
		Ic2Electric.charge(chainsaw, 99, 1, true, false);
		Villager target = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, BLOCK);
		attack(helper, player, target);
		check(helper, target.getHealth() == target.getMaxHealth() - 1.0F, "health after the hit " + target.getHealth());
		check(helper, Ic2Electric.charge(chainsaw) == 49, "charge after the hit " + Ic2Electric.charge(chainsaw));
		helper.succeed();
	}

	/**
	 * Right-clicked with a charged chainsaw, a sheep is sheared, drops wool and costs 100 EU; once
	 * sheared it costs 100 EU again for nothing. An empty chainsaw shears nothing.
	 */
	@GameTest
	public void chainsawShearsASheep(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack chainsaw = held(player, Ic2Electric.charged(Ic2Tools.CHAINSAW));
		Sheep sheep = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, BLOCK);
		Ic2Tools.CHAINSAW.interactLivingEntity(chainsaw, player, sheep, InteractionHand.MAIN_HAND);
		check(helper, sheep.isSheared(), "the sheep was not sheared");
		check(helper, Ic2Electric.charge(chainsaw) == 9900, "charge after shearing " + Ic2Electric.charge(chainsaw));
		check(helper, !helper.getEntities(EntityTypes.ITEM, BLOCK, 3.0).isEmpty(), "no wool dropped");
		Ic2Tools.CHAINSAW.interactLivingEntity(chainsaw, player, sheep, InteractionHand.MAIN_HAND);
		check(helper, Ic2Electric.charge(chainsaw) == 9800, "a sheared sheep cost " + (9900 - Ic2Electric.charge(chainsaw)));

		ItemStack empty = held(player, new ItemStack(Ic2Tools.CHAINSAW));
		Sheep other = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, BLOCK.east(2));
		Ic2Tools.CHAINSAW.interactLivingEntity(empty, player, other, InteractionHand.MAIN_HAND);
		check(helper, !other.isSheared(), "an empty chainsaw sheared a sheep");
		helper.succeed();
	}

	/** Oak leaves cut by a charged chainsaw drop themselves, for two operations plus the block's one. */
	@GameTest
	public void chainsawCutsLeavesLikeShears(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack chainsaw = held(player, Ic2Electric.charged(Ic2Tools.CHAINSAW));
		check(helper, chainsaw.getDestroySpeed(Blocks.OAK_LEAVES.defaultBlockState()) == 12.0F, "leaves speed");
		check(helper, chainsaw.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState()) == 12.0F, "log speed");
		breakWith(helper, player, chainsaw, Blocks.OAK_LEAVES);
		helper.assertItemEntityPresent(Items.OAK_LEAVES, BLOCK, 2.0);
		check(helper, Ic2Electric.charge(chainsaw) == 10000 - 150, "charge after the leaves " + Ic2Electric.charge(chainsaw));
		helper.succeed();
	}

	/** Swings at full attack strength, as after the cooldown. */
	private static void attack(GameTestHelper helper, Player player, LivingEntity target) {
		try {
			Field ticker = LivingEntity.class.getDeclaredField("attackStrengthTicker");
			ticker.setAccessible(true);
			ticker.setInt(player, 100);
		} catch (ReflectiveOperationException e) {
			throw helper.assertionException(Component.literal("attack strength: " + e));
		}
		player.attack(target);
	}

	private static ItemStack held(Player player, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return stack;
	}

	/** Places {@code block} at {@link #BLOCK} and tells the tool it was broken there, as the game does after a player breaks it. */
	private static void breakWith(GameTestHelper helper, Player player, ItemStack tool, Block block) {
		helper.setBlock(BLOCK, block);
		BlockPos pos = helper.absolutePos(BLOCK);
		BlockState state = helper.getBlockState(BLOCK);
		helper.setBlock(BLOCK, Blocks.AIR);
		tool.mineBlock(helper.getLevel(), state, pos, player);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
