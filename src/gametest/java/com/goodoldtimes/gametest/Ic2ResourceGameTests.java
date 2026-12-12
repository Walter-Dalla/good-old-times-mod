package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.RubberWoodBlock;
import com.goodoldtimes.ic2.RubberWoodBlock.Resin;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the IndustrialCraft 2 resources: the treetap, the resin sheet, the rubber tree. */
public class Ic2ResourceGameTests {
	/** The rubber wood or the resin sheet's support under test. */
	private static final BlockPos BLOCK = new BlockPos(3, 1, 3);

	/** A wet hole tapped on its side turns dry, gives 1 to 3 resin and wears the treetap by one. */
	@GameTest
	public void treetapDrainsAWetHole(GameTestHelper helper) {
		helper.setBlock(BLOCK, hole(Resin.WET, Direction.NORTH));
		ItemStack treetap = new ItemStack(Ic2Resources.TREETAP);
		useOn(helper, treetap, BLOCK, Direction.NORTH);
		BlockState state = helper.getBlockState(BLOCK);
		check(helper, state.getValue(RubberWoodBlock.RESIN) == Resin.DRY, "the hole is " + state);
		int resin = resin(helper);
		check(helper, resin >= 1 && resin <= 3, "resin popped out: " + resin);
		check(helper, treetap.getDamageValue() == 1, "treetap damage " + treetap.getDamageValue());
		check(helper, helper.getLevel().getBlockTicks().hasScheduledTick(helper.absolutePos(BLOCK), Ic2Resources.RUBBER_WOOD),
				"no look at the dry hole was scheduled");
		helper.succeed();
	}

	/** On a side with no hole the treetap gets nothing, the hole stays wet, and the tool still wears by one. */
	@GameTest
	public void treetapOnTheWrongSideOnlyWearsTheTool(GameTestHelper helper) {
		helper.setBlock(BLOCK, hole(Resin.WET, Direction.NORTH));
		ItemStack treetap = new ItemStack(Ic2Resources.TREETAP);
		useOn(helper, treetap, BLOCK, Direction.EAST);
		BlockState state = helper.getBlockState(BLOCK);
		check(helper, state.getValue(RubberWoodBlock.RESIN) == Resin.WET, "the hole is " + state);
		check(helper, resin(helper) == 0, "resin popped out: " + resin(helper));
		check(helper, treetap.getDamageValue() == 1, "treetap damage " + treetap.getDamageValue());
		helper.succeed();
	}

	/**
	 * Resin used on top of stone lays a sheet; an entity in the sheet keeps 60 % of its horizontal
	 * speed, 85 % of its vertical speed and 75 % of its fall distance; the sheet goes with the stone.
	 */
	@GameTest
	public void resinSheetSlowsAndBreaksWithItsSupport(GameTestHelper helper) {
		helper.setBlock(BLOCK, Blocks.STONE);
		ItemStack resin = new ItemStack(Ic2Resources.STICKY_RESIN, 2);
		useOn(helper, resin, BLOCK, Direction.UP);
		BlockPos sheet = BLOCK.above();
		check(helper, helper.getBlockState(sheet).is(Ic2Resources.RESIN_SHEET), "no sheet: " + helper.getBlockState(sheet));
		check(helper, resin.getCount() == 1, "resin left: " + resin.getCount());

		ItemEntity entity = helper.spawnItem(Items.STONE, Vec3.atBottomCenterOf(sheet));
		entity.setDeltaMovement(1.0, -1.0, 0.5);
		entity.fallDistance = 4.0;
		helper.getBlockState(sheet).entityInside(helper.getLevel(), helper.absolutePos(sheet), entity, InsideBlockEffectApplier.NOOP, false);
		Vec3 speed = entity.getDeltaMovement();
		check(helper, near(speed.x, 0.6) && near(speed.y, -0.85) && near(speed.z, 0.3), "speed in the sheet: " + speed);
		check(helper, near(entity.fallDistance, 3.0), "fall distance in the sheet: " + entity.fallDistance);
		entity.discard();

		helper.setBlock(BLOCK, Blocks.AIR);
		check(helper, helper.getBlockState(sheet).isAir(), "the sheet outlived its support: " + helper.getBlockState(sheet));
		helper.succeed();
	}

	private static BlockState hole(Resin resin, Direction side) {
		return Ic2Resources.RUBBER_WOOD.defaultBlockState().setValue(RubberWoodBlock.RESIN, resin).setValue(RubberWoodBlock.FACING, side);
	}

	/** A survival player uses {@code stack} on face {@code face} of {@code pos}. */
	private static void useOn(GameTestHelper helper, ItemStack stack, BlockPos pos, Direction face) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos absolute = helper.absolutePos(pos);
		Vec3 hit = Vec3.atCenterOf(absolute).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
		stack.getItem().useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack,
				new BlockHitResult(hit, face, absolute, false)));
	}

	/** Sticky resin lying around {@link #BLOCK}. */
	private static int resin(GameTestHelper helper) {
		List<ItemEntity> items = helper.getEntities(EntityTypes.ITEM, BLOCK, 2.0);
		return items.stream().map(ItemEntity::getItem).filter(stack -> stack.is(Ic2Resources.STICKY_RESIN)).mapToInt(ItemStack::getCount).sum();
	}

	private static boolean near(double value, double expected) {
		return Math.abs(value - expected) < 1.0E-6;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
