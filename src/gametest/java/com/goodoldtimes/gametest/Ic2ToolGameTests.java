package com.goodoldtimes.gametest;

import java.lang.reflect.Field;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.CutterItem;
import com.goodoldtimes.ic2.EuMeterItem;
import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.GeneratorBlock;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Armor;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Keys;
import com.goodoldtimes.ic2.WrenchItem;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.TransformerBlock;
import com.goodoldtimes.ic2.Wrenchable;
import com.goodoldtimes.ic2.energy.TransformerTier;
import com.goodoldtimes.ic2.item.WrenchRule;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.NanoSaberItem;
import com.goodoldtimes.ic2.RubberWoodBlock;
import com.goodoldtimes.ic2.RubberWoodBlock.Resin;
import com.goodoldtimes.ic2.ScannerItem;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.item.SaberRule;
import com.goodoldtimes.ic2.item.ScannerRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

	/**
	 * A paid hit counts the larger of 10 and the game's own hit of 1 plus Strength: 10 without
	 * Strength and with Strength I (4), 13 with Strength IV. An unpaid hit is the game's own. A
	 * hit before the cooldown is about a fifth, the same with Strength.
	 */
	@GameTest
	public void chainsawIgnoresStrength(GameTestHelper helper) {
		ItemStack charged = Ic2Electric.charged(Ic2Tools.CHAINSAW);
		assertGolemLoses(helper, helper.makeMockPlayer(GameType.SURVIVAL), charged.copy(), 10.0F);
		assertGolemLoses(helper, strong(helper, 0), charged.copy(), 10.0F);
		assertGolemLoses(helper, strong(helper, 3), charged.copy(), 13.0F);
		assertGolemLoses(helper, strong(helper, 0), new ItemStack(Ic2Tools.CHAINSAW), 4.0F);
		float tired = tiredHit(helper, helper.makeMockPlayer(GameType.SURVIVAL), charged.copy());
		float strongTired = tiredHit(helper, strong(helper, 0), charged.copy());
		check(helper, tired > 1.9F && tired < 3.0F, "a hit without the cooldown took " + tired);
		check(helper, Math.abs(tired - strongTired) < 0.001F, "without the cooldown " + tired + ", with Strength " + strongTired);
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

	/** Strength I adds its 3 to the saber's 4 and 20, and is not multiplied. */
	@GameTest
	public void strengthAddsToTheSaber(GameTestHelper helper) {
		assertGolemLoses(helper, strong(helper, 0), Ic2Electric.charged(Ic2Tools.NANO_SABER), 7.0F);
		assertGolemLoses(helper, strong(helper, 0), activeSaber(), 23.0F);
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

	/**
	 * The density scanner pays 50 EU and counts the ores of the 5 × 5 column under the player down
	 * to the bottom of the level: an iron ore and a deepslate coal ore are 2 valuable blocks.
	 */
	@GameTest
	public void scannerSpendsFiftyAndCountsOres(GameTestHelper helper) {
		BlockPos feet = new BlockPos(3, 3, 3);
		Player player = standing(helper, feet);
		BlockPos at = helper.absolutePos(feet);
		int scanned = (at.getY() - helper.getLevel().getMinY() + 1) * 25;
		check(helper, ScannerItem.scan(helper.getLevel(), at, ScannerRule.Scanner.DENSITY) == 0, "ores under an empty structure");
		helper.setBlock(feet.below(), Blocks.IRON_ORE);
		helper.setBlock(feet.below(2).east(2).north(2), Blocks.DEEPSLATE_COAL_ORE);
		helper.setBlock(feet.below().east(3), Blocks.DIAMOND_ORE);
		ItemStack scanner = held(player, Ic2Electric.charged(Ic2Tools.OD_SCANNER));
		Ic2Tools.OD_SCANNER.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, Ic2Electric.charge(scanner) == 10000 - 50, "a scan cost " + (10000 - Ic2Electric.charge(scanner)));
		int result = ScannerItem.scan(helper.getLevel(), at, ScannerRule.Scanner.DENSITY);
		check(helper, result == 1000 * 2 / scanned, "density " + result + " over " + scanned + " blocks");

		ItemStack low = held(player, new ItemStack(Ic2Tools.OD_SCANNER));
		Ic2Electric.charge(low, 49, 1, true, false);
		Ic2Tools.OD_SCANNER.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, Ic2Electric.charge(low) == 49, "a scan with 49 EU took " + (49 - Ic2Electric.charge(low)));
		helper.succeed();
	}

	/**
	 * The value scanner pays 250 EU and sums gold 3, iron 4, diamond 5 and copper 2 over its 9 × 9
	 * column.
	 */
	@GameTest
	public void advancedScannerSumsOreValues(GameTestHelper helper) {
		BlockPos feet = new BlockPos(4, 3, 4);
		Player player = standing(helper, feet);
		BlockPos at = helper.absolutePos(feet);
		int scanned = (at.getY() - helper.getLevel().getMinY() + 1) * 81;
		helper.setBlock(feet.below(), Blocks.GOLD_ORE);
		helper.setBlock(feet.below().west(4), Blocks.IRON_ORE);
		helper.setBlock(feet.below(2).south(3), Blocks.DEEPSLATE_DIAMOND_ORE);
		helper.setBlock(feet.below(2).south(), Blocks.STONE);
		helper.setBlock(feet.below(3).east(2), Blocks.COPPER_ORE);
		ItemStack scanner = held(player, Ic2Electric.charged(Ic2Tools.OV_SCANNER));
		Ic2Tools.OV_SCANNER.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, Ic2Electric.charge(scanner) == 10000 - 250, "a scan cost " + (10000 - Ic2Electric.charge(scanner)));
		int result = ScannerItem.scan(helper.getLevel(), at, ScannerRule.Scanner.VALUE);
		check(helper, result == 1000 * 14 / scanned, "value " + result + " over " + scanned + " blocks");
		helper.succeed();
	}

	/**
	 * A BatBox feeds another through a copper cable. The meter's first click on the cable starts a
	 * measurement; the second, 20 ticks later, reads the EU conducted since over those 20 ticks.
	 * The line is the difference over the ticks, with up to two decimals.
	 */
	@GameTest(maxTicks = 40)
	public void meterAveragesOverTheTicksBetweenTwoClicks(GameTestHelper helper) {
		BlockPos wire = new BlockPos(3, 1, 5);
		helper.setBlock(wire.west(), Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.EAST));
		helper.getBlockEntity(wire.west(), EuStorageBlockEntity.class).buffer().setEnergy(3200);
		helper.setBlock(wire, Ic2.cableBlock(CableType.COPPER_CABLE));
		helper.setBlock(wire.east(), Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.UP));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack meter = held(player, new ItemStack(Ic2Tools.EU_METER));
		EuMeterItem.Reading[] first = new EuMeterItem.Reading[1];
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					useOn(helper, player, meter, wire, Direction.UP);
					first[0] = meter.get(Ic2Tools.METER_READING);
					check(helper, first[0] != null && first[0].pos().equals(helper.absolutePos(wire)), "first reading " + first[0]);
				})
				.thenExecuteAfter(20, () -> {
					useOn(helper, player, meter, wire, Direction.UP);
					EuMeterItem.Reading second = meter.get(Ic2Tools.METER_READING);
					check(helper, second.time() - first[0].time() == 20, "ticks between the clicks " + (second.time() - first[0].time()));
					check(helper, second.total() > first[0].total(), "no EU conducted: " + first[0].total() + " then " + second.total());
				})
				.thenSucceed();

		ItemStack fresh = new ItemStack(Ic2Tools.EU_METER);
		BlockPos somewhere = new BlockPos(1, 2, 3);
		Component start = EuMeterItem.click(fresh, somewhere, 100, 10);
		check(helper, start.getContents() instanceof TranslatableContents contents && contents.getKey().equals("message.good-old-times.meter_start"),
				"first click wrote " + start);
		Component power = EuMeterItem.click(fresh, somewhere, 250, 70);
		check(helper, power.getContents() instanceof TranslatableContents contents && contents.getKey().equals("message.good-old-times.meter_power")
				&& contents.getArgs()[0].equals("2.5") && contents.getArgs()[1].equals(60L), "second click wrote " + power);
		Component other = EuMeterItem.click(fresh, somewhere.east(), 300, 80);
		check(helper, other.getContents() instanceof TranslatableContents contents && contents.getKey().equals("message.good-old-times.meter_start"),
				"a click on another block wrote " + other);
		check(helper, EuMeterItem.power(200, 3).equals("66.67"), "200 over 3 ticks is " + EuMeterItem.power(200, 3));
	}

	/** A mock player standing in the block {@code feet}. */
	private static Player standing(GameTestHelper helper, BlockPos feet) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(feet));
		player.setPos(at.x, at.y, at.z);
		return player;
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

	/**
	 * The wrench on the east face of a BatBox facing north turns its output east for 1 point;
	 * sneaking, the same click turns it to the opposite face, west.
	 */
	@GameTest
	public void wrenchTurnsTheBatBoxOutput(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack wrench = held(player, new ItemStack(Ic2Tools.WRENCH));
		helper.setBlock(BLOCK, Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.NORTH));
		useOn(helper, player, wrench, BLOCK, Direction.EAST);
		helper.assertBlockProperty(BLOCK, EuStorageBlock.FACING, Direction.EAST);
		check(helper, wrench.getDamageValue() == 1, "a turn wore " + wrench.getDamageValue());
		player.setShiftKeyDown(true);
		useOn(helper, player, wrench, BLOCK, Direction.EAST);
		helper.assertBlockProperty(BLOCK, EuStorageBlock.FACING, Direction.WEST);
		check(helper, wrench.getDamageValue() == 2, "two turns wore " + wrench.getDamageValue());
		helper.succeed();
	}

	/**
	 * On the output face of an MFE the wrench cannot turn it, so it takes it out: whole (chance
	 * 1.0), not as the machine casing it drops when broken; the battery inside spills; 10 points.
	 */
	@GameTest
	public void wrenchOnTheOutputFaceRemovesTheMfeWhole(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack wrench = held(player, new ItemStack(Ic2Tools.WRENCH));
		helper.setBlock(BLOCK, Ic2.storageBlock(StorageTier.MFE).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.UP));
		EuStorageBlockEntity storage = helper.getBlockEntity(BLOCK, EuStorageBlockEntity.class);
		storage.buffer().setEnergy(5000);
		storage.setItem(0, new ItemStack(Ic2ElectricItems.RE_BATTERY));
		useOn(helper, player, wrench, BLOCK, Direction.UP);
		helper.assertBlockPresent(Blocks.AIR, BLOCK);
		helper.assertItemEntityPresent(Ic2.storageItem(StorageTier.MFE), BLOCK, 2.0);
		helper.assertItemEntityNotPresent(BuiltInRegistries.ITEM.getValue(GoodOldTimes.id("machine_block")), BLOCK, 2.0);
		helper.assertItemEntityPresent(Ic2ElectricItems.RE_BATTERY, BLOCK, 2.0);
		check(helper, wrench.getDamageValue() == 10, "a removal wore " + wrench.getDamageValue());
		helper.succeed();
	}

	/** A cable neither turns nor comes out: the wrench does nothing and wears nothing. */
	@GameTest
	public void wrenchLeavesACableAlone(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack wrench = held(player, new ItemStack(Ic2Tools.WRENCH));
		helper.setBlock(BLOCK, Ic2.cableBlock(CableType.COPPER_CABLE));
		InteractionResult result = Ic2Tools.WRENCH.wrench(wrench, helper.getLevel(), helper.absolutePos(BLOCK), player, InteractionHand.MAIN_HAND,
				Direction.UP);
		helper.assertBlockPresent(Ic2.cableBlock(CableType.COPPER_CABLE), BLOCK);
		check(helper, !result.consumesAction(), "the wrench acted on a cable: " + result);
		check(helper, wrench.getDamageValue() == 0, "a cable wore " + wrench.getDamageValue());
		helper.succeed();
	}

	/**
	 * A turn wears 1 point and a removal 10; with 5 points left the plain wrench still takes an
	 * electric furnace out (chance 1.0) and breaks.
	 */
	@GameTest
	public void wrenchWearsOneAndTen(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack wrench = held(player, new ItemStack(Ic2Tools.WRENCH));
		helper.setBlock(BLOCK, Ic2.transformerBlock(TransformerTier.LV).defaultBlockState().setValue(TransformerBlock.FACING, Direction.UP));
		useOn(helper, player, wrench, BLOCK, Direction.DOWN);
		check(helper, wrench.getDamageValue() == 1, "a turn wore " + wrench.getDamageValue());
		useOn(helper, player, wrench, BLOCK, Direction.DOWN);
		helper.assertBlockPresent(Blocks.AIR, BLOCK);
		check(helper, wrench.getDamageValue() == 11, "a turn and a removal wore " + wrench.getDamageValue());

		BlockPos furnace = BLOCK.east(2);
		helper.setBlock(furnace, BuiltInRegistries.BLOCK.getValue(GoodOldTimes.id("electric_furnace")));
		wrench.setDamageValue(WrenchRule.PLAIN_USES - 5);
		useOn(helper, player, wrench, furnace, Direction.UP);
		helper.assertBlockPresent(Blocks.AIR, furnace);
		helper.assertItemEntityPresent(BuiltInRegistries.ITEM.getValue(GoodOldTimes.id("electric_furnace")), furnace, 2.0);
		check(helper, wrench.isEmpty(), "the worn-out wrench did not break: damage " + wrench.getDamageValue());
		helper.succeed();
	}

	/**
	 * Every storage block, transformer, machine and generator of the mod answers to the wrench:
	 * {@link WrenchRule.Target} is a hand-written list, and a block added later must not fall out
	 * of it in silence.
	 */
	@GameTest
	public void everyWrenchableBlockHasAWrenchTarget(GameTestHelper helper) {
		int checked = 0;
		for (Block block : BuiltInRegistries.BLOCK) {
			if (!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(GoodOldTimes.MOD_ID)) {
				continue;
			}
			if (block instanceof EuStorageBlock || block instanceof TransformerBlock || block instanceof MachineBlock || block instanceof GeneratorBlock) {
				check(helper, Wrenchable.targetOf(block.defaultBlockState()) != null, BuiltInRegistries.BLOCK.getKey(block) + " has no wrench target");
				checked++;
			}
		}
		check(helper, checked >= 21, "only " + checked + " wrenchable blocks found");
		helper.succeed();
	}

	/** The electric wrench pays 50 EU to turn a BatBox and 500 to take it out. */
	@GameTest
	public void electricWrenchPaysFiftyToTurn(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack wrench = held(player, Ic2Electric.charged(Ic2Tools.ELECTRIC_WRENCH));
		helper.setBlock(BLOCK, Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.NORTH));
		useOn(helper, player, wrench, BLOCK, Direction.SOUTH);
		helper.assertBlockProperty(BLOCK, EuStorageBlock.FACING, Direction.SOUTH);
		check(helper, Ic2Electric.charge(wrench) == WrenchRule.ELECTRIC_CAPACITY - 50, "a turn cost " + (WrenchRule.ELECTRIC_CAPACITY - Ic2Electric.charge(wrench)));
		useOn(helper, player, wrench, BLOCK, Direction.SOUTH);
		helper.assertBlockPresent(Blocks.AIR, BLOCK);
		check(helper, Ic2Electric.charge(wrench) == WrenchRule.ELECTRIC_CAPACITY - 550, "a turn and a removal cost " + (WrenchRule.ELECTRIC_CAPACITY - Ic2Electric.charge(wrench)));

		ItemStack low = held(player, new ItemStack(Ic2Tools.ELECTRIC_WRENCH));
		Ic2Electric.charge(low, 49, 1, true, false);
		helper.setBlock(BLOCK, Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.NORTH));
		useOn(helper, player, low, BLOCK, Direction.SOUTH);
		helper.assertBlockProperty(BLOCK, EuStorageBlock.FACING, Direction.NORTH);
		check(helper, Ic2Electric.charge(low) == 49, "a wrench with 49 EU spent " + (49 - Ic2Electric.charge(low)));
		helper.succeed();
	}

	/**
	 * Right-clicked with the mode switch key held, the electric wrench turns lossless mode on, and
	 * with the key held it leaves a macerator alone. In lossless mode the macerator (chance 0.85)
	 * comes out whole for 10000 EU.
	 */
	@GameTest
	public void losslessRemovalCostsTenThousand(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			ItemStack wrench = held(player, Ic2Electric.charged(Ic2Tools.ELECTRIC_WRENCH));
			helper.setBlock(BLOCK, BuiltInRegistries.BLOCK.getValue(GoodOldTimes.id("macerator")));
			Ic2Keys.receive(Ic2Keys.KeysPayload.of(Ic2Keys.Key.MODE_SWITCH), context(helper, player));
			Ic2Tools.ELECTRIC_WRENCH.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			check(helper, WrenchItem.Electric.isLossless(wrench), "mode switch did not turn lossless mode on");
			useOn(helper, player, wrench, BLOCK, Direction.UP);
			helper.assertBlockPresent(BuiltInRegistries.BLOCK.getValue(GoodOldTimes.id("macerator")), BLOCK);
			Ic2Keys.receive(Ic2Keys.KeysPayload.of(), context(helper, player));
			useOn(helper, player, wrench, BLOCK, Direction.UP);
			helper.assertBlockPresent(Blocks.AIR, BLOCK);
			helper.assertItemEntityPresent(BuiltInRegistries.ITEM.getValue(GoodOldTimes.id("macerator")), BLOCK, 2.0);
			check(helper, Ic2Electric.charge(wrench) == WrenchRule.ELECTRIC_CAPACITY - 10000,
					"a lossless removal cost " + (WrenchRule.ELECTRIC_CAPACITY - Ic2Electric.charge(wrench)));
		} finally {
			Ic2Keys.onDisconnect(player.connection, helper.getLevel().getServer());
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** In lossless mode with 9999 EU the macerator stays and nothing is spent. */
	@GameTest
	public void losslessRemovalWithoutEnergyLeavesTheBlock(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack wrench = held(player, new ItemStack(Ic2Tools.ELECTRIC_WRENCH));
		Ic2Electric.charge(wrench, 9999, 1, true, false);
		wrench.set(Ic2Tools.LOSSLESS, true);
		helper.setBlock(BLOCK, BuiltInRegistries.BLOCK.getValue(GoodOldTimes.id("macerator")));
		useOn(helper, player, wrench, BLOCK, Direction.UP);
		helper.assertBlockPresent(BuiltInRegistries.BLOCK.getValue(GoodOldTimes.id("macerator")), BLOCK);
		check(helper, Ic2Electric.charge(wrench) == 9999, "a refused lossless removal spent " + (9999 - Ic2Electric.charge(wrench)));
		helper.succeed();
	}

	/**
	 * Right-clicked with rubber in the inventory, a bare gold cable becomes an insulated one: one
	 * rubber is taken and the cutter wears 1 point.
	 */
	@GameTest
	public void cutterInsulatesACableForOneRubber(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack cutter = held(player, new ItemStack(Ic2Tools.CUTTER));
		player.getInventory().setItem(5, new ItemStack(Ic2Resources.RUBBER, 3));
		helper.setBlock(BLOCK, Ic2.cableBlock(CableType.GOLD_CABLE));
		useOn(helper, player, cutter, BLOCK, Direction.UP);
		helper.assertBlockPresent(Ic2.cableBlock(CableType.INSULATED_GOLD_CABLE), BLOCK);
		check(helper, player.getInventory().getItem(5).getCount() == 2, "rubber left " + player.getInventory().getItem(5).getCount());
		check(helper, cutter.getDamageValue() == CutterItem.INSULATE_COST, "insulating wore " + cutter.getDamageValue());

		helper.setBlock(BLOCK.east(2), Ic2.cableBlock(CableType.GLASS_FIBRE_CABLE));
		useOn(helper, player, cutter, BLOCK.east(2), Direction.UP);
		helper.assertBlockPresent(Ic2.cableBlock(CableType.GLASS_FIBRE_CABLE), BLOCK.east(2));
		check(helper, player.getInventory().getItem(5).getCount() == 2, "a glass fibre cable took rubber");
		helper.succeed();
	}

	/**
	 * A player starting to dig a quad insulated HV cable with the cutter strips one layer: the
	 * cable becomes double insulated, one rubber drops at it and the cutter wears 3 points.
	 */
	@GameTest
	public void cutterStripsACableAndDropsRubber(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack cutter = held(player, new ItemStack(Ic2Tools.CUTTER));
		helper.setBlock(BLOCK, Ic2.cableBlock(CableType.QUAD_INSULATED_HV_CABLE));
		BlockPos pos = helper.absolutePos(BLOCK);
		helper.getBlockState(BLOCK).attack(helper.getLevel(), pos, player);
		helper.assertBlockPresent(Ic2.cableBlock(CableType.DOUBLE_INSULATED_HV_CABLE), BLOCK);
		helper.assertItemEntityPresent(Ic2Resources.RUBBER, BLOCK, 2.0);
		check(helper, cutter.getDamageValue() == CutterItem.STRIP_COST, "stripping wore " + cutter.getDamageValue());

		helper.setBlock(BLOCK.east(2), Ic2.cableBlock(CableType.HV_CABLE));
		helper.getBlockState(BLOCK.east(2)).attack(helper.getLevel(), helper.absolutePos(BLOCK.east(2)), player);
		helper.assertBlockPresent(Ic2.cableBlock(CableType.HV_CABLE), BLOCK.east(2));
		check(helper, cutter.getDamageValue() == CutterItem.STRIP_COST, "a bare cable wore " + cutter.getDamageValue());
		helper.succeed();
	}

	/** At 512 points of wear the cutter still works, as in 1.2.5; the next point breaks it. */
	@GameTest
	public void cutterBreaksWhenItsWearPasses512(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack cutter = held(player, new ItemStack(Ic2Tools.CUTTER));
		cutter.setDamageValue(511);
		player.getInventory().setItem(5, new ItemStack(Ic2Resources.RUBBER, 3));
		helper.setBlock(BLOCK, Ic2.cableBlock(CableType.GOLD_CABLE));
		useOn(helper, player, cutter, BLOCK, Direction.UP);
		check(helper, !cutter.isEmpty() && cutter.getDamageValue() == 512, "the use that wears the 512th point left " + cutter);
		useOn(helper, player, cutter, BLOCK, Direction.UP);
		helper.assertBlockPresent(Ic2.cableBlock(CableType.DOUBLE_INSULATED_GOLD_CABLE), BLOCK);
		check(helper, cutter.isEmpty(), "the cutter outlasted 513 points: " + cutter);
		helper.succeed();
	}

	/** Without rubber in the inventory the cutter leaves a bare copper cable bare and wears nothing. */
	@GameTest
	public void cutterDoesNothingWithoutRubber(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack cutter = held(player, new ItemStack(Ic2Tools.CUTTER));
		helper.setBlock(BLOCK, Ic2.cableBlock(CableType.UNINSULATED_COPPER_CABLE));
		useOn(helper, player, cutter, BLOCK, Direction.UP);
		helper.assertBlockPresent(Ic2.cableBlock(CableType.UNINSULATED_COPPER_CABLE), BLOCK);
		check(helper, cutter.getDamageValue() == 0, "the cutter wore " + cutter.getDamageValue());
		helper.succeed();
	}

	/**
	 * Through the game's own right-click order (the block's item use, then its use without an
	 * item, then the item's): the wrench turns a BatBox instead of opening its screen.
	 */
	@GameTest
	public void wrenchActsBeforeTheBatBoxScreen(GameTestHelper helper) {
		ServerPlayer player = survivalServerPlayer(helper);
		try {
			ItemStack wrench = held(player, new ItemStack(Ic2Tools.WRENCH));
			helper.setBlock(BLOCK, Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.NORTH));
			rightClick(helper, player, wrench, BLOCK, Direction.EAST);
			helper.assertBlockProperty(BLOCK, EuStorageBlock.FACING, Direction.EAST);
			check(helper, player.containerMenu == player.inventoryMenu, "the BatBox screen opened: " + player.containerMenu);
			check(helper, wrench.getDamageValue() == 1, "the turn wore " + wrench.getDamageValue());
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** Through the game's own right-click order, the EU meter reads a BatBox instead of opening its screen. */
	@GameTest
	public void meterReadsABatBoxBeforeItsScreen(GameTestHelper helper) {
		ServerPlayer player = survivalServerPlayer(helper);
		try {
			ItemStack meter = held(player, new ItemStack(Ic2Tools.EU_METER));
			helper.setBlock(BLOCK, Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.NORTH));
			rightClick(helper, player, meter, BLOCK, Direction.EAST);
			EuMeterItem.Reading reading = meter.get(Ic2Tools.METER_READING);
			check(helper, reading != null && reading.pos().equals(helper.absolutePos(BLOCK)), "the meter took no reading: " + reading);
			check(helper, player.containerMenu == player.inventoryMenu, "the BatBox screen opened: " + player.containerMenu);
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	private static ServerPlayer survivalServerPlayer(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
		return player;
	}

	/** The server's handling of a right-click of {@code player} on face {@code face} of {@code pos}, not sneaking. */
	private static void rightClick(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos, Direction face) {
		BlockPos absolute = helper.absolutePos(pos);
		Vec3 hit = Vec3.atCenterOf(absolute).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, absolute, false));
	}

	/** What the key receiver gets from a connection, without one. */
	private static ServerPlayNetworking.Context context(GameTestHelper helper, ServerPlayer player) {
		return new ServerPlayNetworking.Context() {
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
		};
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

	/** A survival player under Strength of the given amplifier (0 = Strength I). */
	private static Player strong(GameTestHelper helper, int amplifier) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, amplifier));
		return player;
	}

	/** A full-strength hit of {@code player} with {@code weapon} takes {@code damage} from a fresh iron golem (no armour). */
	private static void assertGolemLoses(GameTestHelper helper, Player player, ItemStack weapon, float damage) {
		IronGolem target = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, BLOCK);
		wielded(player, weapon);
		attack(helper, player, target);
		float lost = target.getMaxHealth() - target.getHealth();
		target.discard();
		check(helper, Math.abs(lost - damage) < 0.001F, weapon + " took " + lost + ", not " + damage);
	}

	/** What a hit of {@code player} with {@code weapon}, at the lowest attack strength, takes from a fresh iron golem. */
	private static float tiredHit(GameTestHelper helper, Player player, ItemStack weapon) {
		IronGolem target = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, BLOCK);
		wielded(player, weapon);
		player.attack(target);
		float lost = target.getMaxHealth() - target.getHealth();
		target.discard();
		return lost;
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
