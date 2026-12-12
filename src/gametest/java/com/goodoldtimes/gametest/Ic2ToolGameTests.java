package com.goodoldtimes.gametest;

import java.lang.reflect.Field;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;

import com.goodoldtimes.ic2.Ic2Armor;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.NanoSaberItem;
import com.goodoldtimes.ic2.RubberWoodBlock;
import com.goodoldtimes.ic2.RubberWoodBlock.Resin;
import com.goodoldtimes.ic2.item.SaberRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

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

	/**
	 * The electric hoe tills dirt for 50 EU and digs it at 16. On a grass block under stone it
	 * still pays the 50 and the grass stays; empty, it leaves dirt as it is.
	 */
	@GameTest
	public void electricHoeTillsForFifty(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack hoe = held(player, Ic2Electric.charged(Ic2Tools.ELECTRIC_HOE));
		check(helper, hoe.getDestroySpeed(Blocks.DIRT.defaultBlockState()) == 16.0F, "dirt speed " + hoe.getDestroySpeed(Blocks.DIRT.defaultBlockState()));
		helper.setBlock(BLOCK, Blocks.DIRT);
		useOn(helper, player, hoe, BLOCK, Direction.UP);
		check(helper, helper.getBlockState(BLOCK).is(Blocks.FARMLAND), "dirt became " + helper.getBlockState(BLOCK));
		check(helper, Ic2Electric.charge(hoe) == 9950, "charge after tilling " + Ic2Electric.charge(hoe));

		helper.setBlock(BLOCK, Blocks.GRASS_BLOCK);
		helper.setBlock(BLOCK.above(), Blocks.STONE);
		useOn(helper, player, hoe, BLOCK, Direction.NORTH);
		check(helper, helper.getBlockState(BLOCK).is(Blocks.GRASS_BLOCK), "covered grass became " + helper.getBlockState(BLOCK));
		check(helper, Ic2Electric.charge(hoe) == 9900, "covered grass cost " + (9950 - Ic2Electric.charge(hoe)));

		ItemStack empty = held(player, new ItemStack(Ic2Tools.ELECTRIC_HOE));
		helper.setBlock(BLOCK, Blocks.DIRT);
		useOn(helper, player, empty, BLOCK, Direction.UP);
		check(helper, helper.getBlockState(BLOCK).is(Blocks.DIRT), "an empty hoe tilled: " + helper.getBlockState(BLOCK));
		helper.succeed();
	}

	/** On the wet hole of a rubber wood the electric treetap pays 50 EU and drains it as the plain treetap does. */
	@GameTest
	public void electricTreetapExtractsForFifty(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack treetap = held(player, Ic2Electric.charged(Ic2Tools.ELECTRIC_TREETAP));
		helper.setBlock(BLOCK, wetHole());
		useOn(helper, player, treetap, BLOCK, Direction.NORTH);
		check(helper, helper.getBlockState(BLOCK).getValue(RubberWoodBlock.RESIN) == Resin.DRY, "the hole is " + helper.getBlockState(BLOCK));
		int resin = resin(helper);
		check(helper, resin >= 1 && resin <= 3, "resin popped out: " + resin);
		check(helper, Ic2Electric.charge(treetap) == 9950, "charge after tapping " + Ic2Electric.charge(treetap));

		helper.setBlock(BLOCK.east(2), Blocks.OAK_LOG);
		useOn(helper, player, treetap, BLOCK.east(2), Direction.NORTH);
		check(helper, Ic2Electric.charge(treetap) == 9950, "an oak log cost " + (9950 - Ic2Electric.charge(treetap)));
		helper.succeed();
	}

	/** With 49 EU the electric treetap leaves the wet hole wet and gets nothing. */
	@GameTest
	public void electricTreetapDoesNothingWithoutCharge(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack treetap = held(player, new ItemStack(Ic2Tools.ELECTRIC_TREETAP));
		Ic2Electric.charge(treetap, 49, 1, true, false);
		helper.setBlock(BLOCK, wetHole());
		useOn(helper, player, treetap, BLOCK, Direction.NORTH);
		check(helper, helper.getBlockState(BLOCK).getValue(RubberWoodBlock.RESIN) == Resin.WET, "the hole is " + helper.getBlockState(BLOCK));
		check(helper, resin(helper) == 0, "resin popped out: " + resin(helper));
		check(helper, Ic2Electric.charge(treetap) == 49, "charge " + Ic2Electric.charge(treetap));
		helper.succeed();
	}

	/**
	 * Off, the saber hits an iron golem (100 health, no armour) for 4 and spends nothing; turned on
	 * by a right-click it hits for 20 and pays 40 EU; a block broken while on costs 80.
	 */
	@GameTest
	public void saberHitsForTwentyWhileOn(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack saber = wielded(player, Ic2Electric.charged(Ic2Tools.NANO_SABER));
		IronGolem target = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, BLOCK);
		attack(helper, player, target);
		check(helper, target.getHealth() == target.getMaxHealth() - 4.0F, "off hit took " + (target.getMaxHealth() - target.getHealth()));
		check(helper, Ic2Electric.charge(saber) == SaberRule.CAPACITY, "an off hit cost " + (SaberRule.CAPACITY - Ic2Electric.charge(saber)));

		Ic2Tools.NANO_SABER.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, NanoSaberItem.isActive(saber), "a right-click did not turn the saber on");
		check(helper, saber.getDestroySpeed(Blocks.COBWEB.defaultBlockState()) == SaberRule.SPEED_ON, "cobweb speed on");
		check(helper, saber.getDestroySpeed(Blocks.OAK_PLANKS.defaultBlockState()) == SaberRule.SPEED_ON, "planks speed on");
		check(helper, saber.getDestroySpeed(Blocks.STONE.defaultBlockState()) == 1.0F, "stone speed on");
		// A fresh golem: the first one would only take the part of the hit above the last one for a while.
		IronGolem second = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, BLOCK.east(2));
		attack(helper, player, second);
		check(helper, second.getHealth() == second.getMaxHealth() - 20.0F, "on hit took " + (second.getMaxHealth() - second.getHealth()));
		check(helper, Ic2Electric.charge(saber) == SaberRule.CAPACITY - 40, "an on hit cost " + (SaberRule.CAPACITY - Ic2Electric.charge(saber)));
		breakWith(helper, player, saber, Blocks.COBWEB);
		check(helper, Ic2Electric.charge(saber) == SaberRule.CAPACITY - 120, "a block cost " + (SaberRule.CAPACITY - 40 - Ic2Electric.charge(saber)));

		Ic2Tools.NANO_SABER.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, !NanoSaberItem.isActive(saber), "a right-click did not turn the saber off");
		ItemStack empty = held(player, new ItemStack(Ic2Tools.NANO_SABER));
		Ic2Tools.NANO_SABER.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, !NanoSaberItem.isActive(empty), "an empty saber turned on");
		helper.succeed();
	}

	/** On with 30 EU, a hit cannot pay its 40: nothing is taken and the saber is off. */
	@GameTest
	public void saberTurnsOffWhenItCannotPay(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack saber = held(player, new ItemStack(Ic2Tools.NANO_SABER));
		Ic2Electric.charge(saber, 30, SaberRule.TIER, true, false);
		Ic2Tools.NANO_SABER.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, NanoSaberItem.isActive(saber), "a saber with 30 EU did not turn on");
		attack(helper, player, helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, BLOCK));
		check(helper, !NanoSaberItem.isActive(saber), "the saber stayed on");
		check(helper, Ic2Electric.charge(saber) == 30, "charge " + Ic2Electric.charge(saber));
		helper.succeed();
	}

	/**
	 * On in the hotbar, the saber pays 128 every 16 ticks; on elsewhere in the inventory, 512 every
	 * 64 ticks; off, nothing.
	 */
	@GameTest
	public void saberDrainsInTheHotbar(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack hotbar = activeSaber();
		ItemStack pocket = activeSaber();
		ItemStack off = Ic2Electric.charged(Ic2Tools.NANO_SABER);
		player.getInventory().setItem(0, hotbar);
		player.getInventory().setItem(9, pocket);
		player.getInventory().setItem(1, off);
		int[] expectedHotbar = {SaberRule.CAPACITY, SaberRule.CAPACITY - 128, SaberRule.CAPACITY - 256};
		int[] expectedPocket = {SaberRule.CAPACITY, SaberRule.CAPACITY, SaberRule.CAPACITY - 512};
		int[] ticks = {17, 32, 64};
		for (int i = 0; i < ticks.length; i++) {
			player.tickCount = ticks[i];
			for (ItemStack stack : new ItemStack[] {hotbar, pocket, off}) {
				stack.getItem().inventoryTick(stack, helper.getLevel(), player, null);
			}
			check(helper, Ic2Electric.charge(hotbar) == expectedHotbar[i], "tick " + ticks[i] + ": hotbar saber " + Ic2Electric.charge(hotbar));
			check(helper, Ic2Electric.charge(pocket) == expectedPocket[i], "tick " + ticks[i] + ": inventory saber " + Ic2Electric.charge(pocket));
		}
		check(helper, Ic2Electric.charge(off) == SaberRule.CAPACITY, "the off saber spent " + (SaberRule.CAPACITY - Ic2Electric.charge(off)));
		helper.succeed();
	}

	/** An on hit on a player wearing a charged nano chestplate destroys the piece and costs 16 + 40 EU. */
	@GameTest
	public void saberBreaksAWornNanoPiece(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack saber = held(player, activeSaber());
		Player enemy = helper.makeMockPlayer(GameType.SURVIVAL);
		enemy.setItemSlot(EquipmentSlot.CHEST, Ic2Electric.charged(Ic2Armor.NANO_CHESTPLATE));
		enemy.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		Ic2Tools.NANO_SABER.hurtEnemy(saber, enemy, player);
		check(helper, enemy.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "the nano chestplate is still worn");
		check(helper, enemy.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET), "the iron helmet is gone");
		check(helper, Ic2Electric.charge(saber) == SaberRule.CAPACITY - 56, "the hit cost " + (SaberRule.CAPACITY - Ic2Electric.charge(saber)));
		helper.succeed();
	}

	private static ItemStack activeSaber() {
		ItemStack saber = Ic2Electric.charged(Ic2Tools.NANO_SABER);
		NanoSaberItem.setActive(saber, true);
		return saber;
	}

	private static BlockState wetHole() {
		return Ic2Resources.RUBBER_WOOD.defaultBlockState().setValue(RubberWoodBlock.RESIN, Resin.WET).setValue(RubberWoodBlock.FACING, Direction.NORTH);
	}

	/** Sticky resin lying around {@link #BLOCK}. */
	private static int resin(GameTestHelper helper) {
		return helper.getEntities(EntityTypes.ITEM, BLOCK, 2.0).stream().map(ItemEntity::getItem)
				.filter(stack -> stack.is(Ic2Resources.STICKY_RESIN)).mapToInt(ItemStack::getCount).sum();
	}

	/** {@code player} uses {@code stack} on face {@code face} of {@code pos}. */
	private static void useOn(GameTestHelper helper, Player player, ItemStack stack, BlockPos pos, Direction face) {
		BlockPos absolute = helper.absolutePos(pos);
		Vec3 hit = Vec3.atCenterOf(absolute).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
		stack.getItem().useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack,
				new BlockHitResult(hit, face, absolute, false)));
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

	/**
	 * Holds {@code stack} with its main-hand attributes on the player: a mock player never ticks,
	 * so the game would not apply them by itself.
	 */
	private static ItemStack wielded(Player player, ItemStack stack) {
		Multimap<Holder<Attribute>, AttributeModifier> modifiers = HashMultimap.create();
		stack.forEachModifier(EquipmentSlot.MAINHAND, modifiers::put);
		player.getAttributes().addTransientAttributeModifiers(modifiers);
		return held(player, stack);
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
