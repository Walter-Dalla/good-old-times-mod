package com.goodoldtimes.gametest;

import com.goodoldtimes.ic2.CfPackItem;
import com.goodoldtimes.ic2.FoamWallBlock;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Foam;
import com.goodoldtimes.ic2.SprayerItem;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the IndustrialCraft 2 foam area. */
public class Ic2FoamGameTests {
	/** Sand in hand turns the foam into a light grey wall at once and takes one sand. */
	@GameTest
	public void foamHardensWithSandAtOnce(GameTestHelper helper) {
		BlockPos foam = new BlockPos(2, 1, 2);
		helper.setBlock(foam, Ic2Foam.CONSTRUCTION_FOAM);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SAND, 2));
		helper.useBlock(foam, player);
		assertWall(helper, foam);
		check(helper, player.getMainHandItem().getCount() == 1, "sand left " + player.getMainHandItem().getCount());
		helper.succeed();
	}

	/** Random ticks given to the foam each game tick in {@link #foamHardensInLight}. */
	private static final int TRIES_PER_TICK = 100;

	/** Beside a glowstone the foam's random ticks harden it into a light grey wall. */
	@GameTest
	public void foamHardensInLight(GameTestHelper helper) {
		BlockPos foam = new BlockPos(2, 1, 2);
		helper.setBlock(foam.east(), Blocks.GLOWSTONE);
		helper.setBlock(foam, Ic2Foam.CONSTRUCTION_FOAM);
		ServerLevel level = helper.getLevel();
		BlockPos absolute = helper.absolutePos(foam);
		helper.succeedWhen(() -> {
			// With light 15 one try hardens 91 times in 1000: 100 tries a tick fail all with odds below 1 in 10^4.
			for (int i = 0; i < TRIES_PER_TICK && helper.getBlockState(foam).is(Ic2Foam.CONSTRUCTION_FOAM); i++) {
				helper.getBlockState(foam).randomTick(level, absolute, level.getRandom());
			}
			assertWall(helper, foam);
		});
	}

	/**
	 * A failed draw (the highest, 999, above any light x 6) leaves the foam soft and schedules the
	 * next try {@code 500} ticks later.
	 */
	@GameTest
	public void failedHardeningRetriesLater(GameTestHelper helper) {
		BlockPos foam = new BlockPos(2, 1, 2);
		helper.setBlock(foam, Ic2Foam.CONSTRUCTION_FOAM);
		ServerLevel level = helper.getLevel();
		BlockPos absolute = helper.absolutePos(foam);
		check(helper, !level.getBlockTicks().hasScheduledTick(absolute, Ic2Foam.CONSTRUCTION_FOAM), "a tick before any try");
		helper.getBlockState(foam).randomTick(level, absolute, new HighestDraw());
		check(helper, helper.getBlockState(foam).is(Ic2Foam.CONSTRUCTION_FOAM), "a failed draw hardened the foam");
		check(helper, level.getBlockTicks().hasScheduledTick(absolute, Ic2Foam.CONSTRUCTION_FOAM), "no retry scheduled");
		helper.succeed();
	}

	/** The wall drops nothing, not even to a Silk Touch pickaxe; the foam drops nothing either. */
	@GameTest
	public void wallDropsNothingEvenWithSilkTouch(GameTestHelper helper) {
		BlockPos wall = new BlockPos(2, 1, 2);
		helper.setBlock(wall, Ic2Foam.CONSTRUCTION_FOAM_WALL);
		ServerLevel level = helper.getLevel();
		ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
		pickaxe.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos absolute = helper.absolutePos(wall);
		check(helper, Block.getDrops(helper.getBlockState(wall), level, absolute, null, player, pickaxe).isEmpty(), "the wall dropped with Silk Touch");
		check(helper, Block.getDrops(helper.getBlockState(wall), level, absolute, null, player, new ItemStack(Items.DIAMOND_PICKAXE)).isEmpty(),
				"the wall dropped");
		helper.setBlock(wall, Ic2Foam.CONSTRUCTION_FOAM);
		check(helper, Block.getDrops(helper.getBlockState(wall), level, absolute, null, player, pickaxe).isEmpty(), "the foam dropped");
		helper.succeed();
	}

	/** A random source whose bounded draws are always the highest value. */
	private static final class HighestDraw extends SingleThreadedRandomSource {
		HighestDraw() {
			super(0L);
		}

		@Override
		public int nextInt(int bound) {
			return bound - 1;
		}
	}

	/**
	 * A 3 x 3 x 3 hollow in stone, sprayed through its south wall by a player looking north: 13 of
	 * its 27 cells become foam and the sprayer takes 100 damage. A sprayer past 1501 refuses.
	 */
	@GameTest
	public void sprayerFillsThirteenBlocksOfAHollow(GameTestHelper helper) {
		for (int x = 0; x <= 4; x++) {
			for (int y = 1; y <= 5; y++) {
				for (int z = 0; z <= 4; z++) {
					boolean inside = x >= 1 && x <= 3 && y >= 2 && y <= 4 && z >= 1 && z <= 3;
					helper.setBlock(new BlockPos(x, y, z), inside ? Blocks.AIR : Blocks.STONE);
				}
			}
		}
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setYRot(180.0F);
		player.setXRot(0.0F);
		BlockPos wall = new BlockPos(2, 3, 4);

		ItemStack spent = new ItemStack(Ic2Foam.CF_SPRAYER);
		spent.setDamageValue(SprayerItem.LAST_SPRAY + 1);
		check(helper, spray(helper, player, spent, wall, Direction.NORTH) == InteractionResult.FAIL, "a spent sprayer sprayed");
		check(helper, foamIn(helper) == 0, "a spent sprayer left foam");

		ItemStack sprayer = new ItemStack(Ic2Foam.CF_SPRAYER);
		InteractionResult result = spray(helper, player, sprayer, wall, Direction.NORTH);
		check(helper, result.consumesAction(), "spray result " + result);
		check(helper, foamIn(helper) == 13, "foam cells " + foamIn(helper));
		check(helper, helper.getBlockState(new BlockPos(2, 3, 3)).is(Ic2Foam.CONSTRUCTION_FOAM), "the cell behind the wall is not foam");
		check(helper, sprayer.getDamageValue() == 100, "damage " + sprayer.getDamageValue());
		helper.succeed();
	}

	/**
	 * Sixteen wooden scaffolds on stone: a spray on one turns 13 of them into foam, each dropping
	 * itself, and leaves 3 standing.
	 */
	@GameTest
	public void sprayerTurnsScaffoldsIntoFoam(GameTestHelper helper) {
		for (int x = 0; x < 4; x++) {
			for (int z = 0; z < 4; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
				helper.setBlock(new BlockPos(x, 1, z), Ic2Construction.SCAFFOLD);
			}
		}
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setXRot(90.0F);
		ItemStack sprayer = new ItemStack(Ic2Foam.CF_SPRAYER);
		check(helper, spray(helper, player, sprayer, new BlockPos(0, 1, 0), Direction.UP).consumesAction(), "the spray failed");
		int foam = 0;
		int scaffolds = 0;
		for (int x = 0; x < 4; x++) {
			for (int z = 0; z < 4; z++) {
				BlockState state = helper.getBlockState(new BlockPos(x, 1, z));
				foam += state.is(Ic2Foam.CONSTRUCTION_FOAM) ? 1 : 0;
				scaffolds += state.is(Ic2Construction.SCAFFOLD) ? 1 : 0;
			}
		}
		check(helper, foam == 13 && scaffolds == 3, "foam " + foam + ", scaffolds " + scaffolds);
		int dropped = 0;
		for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
				new AABB(Vec3.atCenterOf(helper.absolutePos(new BlockPos(-1, 0, -1))), Vec3.atCenterOf(helper.absolutePos(new BlockPos(5, 3, 5)))))) {
			dropped += item.getItem().is(Ic2Construction.SCAFFOLD_ITEM) ? item.getItem().getCount() : 0;
		}
		check(helper, dropped == 13, "scaffolds dropped " + dropped);
		check(helper, sprayer.getDamageValue() == 100, "damage " + sprayer.getDamageValue());
		helper.succeed();
	}

	/**
	 * A worn CF pack pays the spray of an empty sprayer: the pack takes one damage and the sprayer
	 * none. A pack at 259 has nothing left and the empty sprayer refuses.
	 */
	@GameTest
	public void wornCfPackPaysTheSpray(GameTestHelper helper) {
		helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setXRot(90.0F);
		ItemStack pack = new ItemStack(Ic2Foam.CF_PACK);
		player.setItemSlot(EquipmentSlot.CHEST, pack);
		ItemStack sprayer = new ItemStack(Ic2Foam.CF_SPRAYER);
		sprayer.setDamageValue(SprayerItem.EMPTY);
		check(helper, spray(helper, player, sprayer, new BlockPos(2, 1, 2), Direction.UP).consumesAction(), "the paid spray failed");
		check(helper, helper.getBlockState(new BlockPos(2, 2, 2)).is(Ic2Foam.CONSTRUCTION_FOAM), "no foam above the stone");
		check(helper, pack.getDamageValue() == 1, "pack damage " + pack.getDamageValue());
		check(helper, sprayer.getDamageValue() == SprayerItem.EMPTY, "sprayer damage " + sprayer.getDamageValue());

		helper.setBlock(new BlockPos(2, 2, 2), Blocks.AIR);
		pack.setDamageValue(CfPackItem.MAX_DAMAGE - 1);
		check(helper, spray(helper, player, sprayer, new BlockPos(2, 1, 2), Direction.UP) == InteractionResult.FAIL, "an empty pack paid");
		check(helper, pack.getDamageValue() == CfPackItem.MAX_DAMAGE - 1, "empty pack damage " + pack.getDamageValue());
		check(helper, helper.getBlockState(new BlockPos(2, 2, 2)).isAir(), "foam without foam");
		helper.succeed();
	}

	/** Uses {@code stack} on the {@code face} of {@code pos} (relative) as {@code player}. */
	static InteractionResult spray(GameTestHelper helper, Player player, ItemStack stack, BlockPos pos, Direction face) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos absolute = helper.absolutePos(pos);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute).relative(face, 0.5), face, absolute, false);
		return stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
	}

	/** Foam cells inside the hollow of {@link #sprayerFillsThirteenBlocksOfAHollow}. */
	private static int foamIn(GameTestHelper helper) {
		int count = 0;
		for (int x = 1; x <= 3; x++) {
			for (int y = 2; y <= 4; y++) {
				for (int z = 1; z <= 3; z++) {
					count += helper.getBlockState(new BlockPos(x, y, z)).is(Ic2Foam.CONSTRUCTION_FOAM) ? 1 : 0;
				}
			}
		}
		return count;
	}

	private static void assertWall(GameTestHelper helper, BlockPos pos) {
		BlockState state = helper.getBlockState(pos);
		check(helper, state.is(Ic2Foam.CONSTRUCTION_FOAM_WALL), "not a wall: " + state);
		check(helper, state.getValue(FoamWallBlock.COLOR) == DyeColor.LIGHT_GRAY, "wall colour " + state.getValue(FoamWallBlock.COLOR));
	}

	static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}
}
