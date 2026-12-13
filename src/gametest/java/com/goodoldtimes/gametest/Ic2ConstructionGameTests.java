package com.goodoldtimes.gametest;

import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.IronFenceBlock;
import com.goodoldtimes.ic2.ScaffoldBlock;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** In-world checks of the IndustrialCraft 2 construction area. */
public class Ic2ConstructionGameTests {
	/** A hand click leaves the reinforced door shut; a redstone block beside it opens it. */
	@GameTest
	public void reinforcedDoorOpensOnlyWithRedstone(GameTestHelper helper) {
		BlockPos lower = new BlockPos(2, 1, 2);
		helper.setBlock(lower.below(), Blocks.STONE);
		BlockState door = Ic2Construction.REINFORCED_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
		helper.setBlock(lower, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		helper.setBlock(lower.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		check(helper, Ic2Construction.REINFORCED_DOOR.getExplosionResistance() == Ic2Construction.BLAST_RESISTANCE,
				"door blast resistance " + Ic2Construction.REINFORCED_DOOR.getExplosionResistance());
		check(helper, Ic2Construction.REINFORCED_STONE.getExplosionResistance() == 90.0F,
				"stone blast resistance " + Ic2Construction.REINFORCED_STONE.getExplosionResistance());
		check(helper, Ic2Construction.REINFORCED_GLASS.getExplosionResistance() == 90.0F,
				"glass blast resistance " + Ic2Construction.REINFORCED_GLASS.getExplosionResistance());
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.useBlock(lower, player);
		helper.useBlock(lower.above(), player);
		check(helper, !helper.getBlockState(lower).getValue(DoorBlock.OPEN), "a hand opened the door");
		helper.setBlock(lower.east(), Blocks.REDSTONE_BLOCK);
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(lower).getValue(DoorBlock.OPEN), "redstone left the lower half shut");
			check(helper, helper.getBlockState(lower.above()).getValue(DoorBlock.OPEN), "redstone left the upper half shut");
		});
	}

	/**
	 * A lone iron fence is a thin pole; with a second fence beside it, it collides a block and a
	 * half high. A player in iron boots inside a charged pole takes one charge and rises; in
	 * leather boots nothing happens.
	 */
	@GameTest
	public void ironFencePoleIsThinAndAChargedPoleLosesPower(GameTestHelper helper) {
		BlockPos pole = new BlockPos(2, 1, 2);
		helper.setBlock(pole, Ic2Construction.IRON_FENCE.defaultBlockState().setValue(IronFenceBlock.POWER, 3));
		BlockPos absolute = helper.absolutePos(pole);
		AABB bounds = helper.getBlockState(pole).getCollisionShape(helper.getLevel(), absolute).bounds();
		check(helper, bounds.minX == 0.375 && bounds.maxX == 0.625 && bounds.minZ == 0.375 && bounds.maxZ == 0.625 && bounds.maxY == 1.0,
				"pole collision " + bounds);

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(Vec3.atBottomCenterOf(absolute));
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
		player.setDeltaMovement(Vec3.ZERO);
		helper.getBlockState(pole).entityInside(helper.getLevel(), absolute, player, InsideBlockEffectApplier.NOOP, true);
		check(helper, helper.getBlockState(pole).getValue(IronFenceBlock.POWER) == 3, "leather boots took charge");
		check(helper, player.getDeltaMovement().y == 0.0, "leather boots lifted: " + player.getDeltaMovement());

		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
		player.fallDistance = 5.0;
		helper.getBlockState(pole).entityInside(helper.getLevel(), absolute, player, InsideBlockEffectApplier.NOOP, true);
		check(helper, helper.getBlockState(pole).getValue(IronFenceBlock.POWER) == 2,
				"power after a climb tick: " + helper.getBlockState(pole).getValue(IronFenceBlock.POWER));
		// 0.075F then x 1.03F, as floats widened to double.
		double lifted = (double) 0.075F * (double) 1.03F;
		check(helper, Math.abs(player.getDeltaMovement().y - lifted) < 1.0E-9, "lift " + player.getDeltaMovement().y + " expected " + lifted);
		check(helper, player.fallDistance == 0.0, "fall distance " + player.fallDistance);

		helper.setBlock(pole.east(), Ic2Construction.IRON_FENCE);
		check(helper, helper.getBlockState(pole).getValue(IronFenceBlock.EAST), "the fences did not join");
		AABB joined = helper.getBlockState(pole).getCollisionShape(helper.getLevel(), absolute).bounds();
		check(helper, joined.minX == 0.0 && joined.maxX == 1.0 && joined.maxY == 1.5, "joined collision " + joined);
		helper.succeed();
	}

	/**
	 * A sheet held by a stone beside it, over air: an item falling into it at 0.6 per tick is
	 * thrown back up. A sheet with nothing beside it cannot stay.
	 */
	@GameTest
	public void rubberSheetBouncesAFallingItem(GameTestHelper helper) {
		BlockPos sheet = new BlockPos(2, 3, 2);
		BlockPos lone = new BlockPos(5, 3, 5);
		helper.setBlock(sheet.west(), Blocks.STONE);
		helper.setBlock(sheet, Ic2Construction.RUBBER_SHEET);
		check(helper, !Ic2Construction.RUBBER_SHEET.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(lone)),
				"a sheet with nothing beside it can stay");
		ItemEntity item = helper.spawnItem(Items.STICK, new Vec3(2.5, 4.5, 2.5));
		item.setDeltaMovement(0.0, -0.6, 0.0);
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(sheet).is(Ic2Construction.RUBBER_SHEET), "the sheet is gone");
			check(helper, item.getDeltaMovement().y > 0.3, "the item did not bounce: " + item.getDeltaMovement());
		});
	}

	/**
	 * A wooden scaffold on a stone gets strength 2 and the one beside it 1; with the stone gone,
	 * both fall and leave two scaffold items.
	 */
	@GameTest(maxTicks = 60)
	public void scaffoldFallsWithoutSupport(GameTestHelper helper) {
		BlockPos support = new BlockPos(2, 2, 2);
		BlockPos base = support.above();
		BlockPos overhang = base.east();
		helper.setBlock(support, Blocks.STONE);
		helper.setBlock(base, Ic2Construction.SCAFFOLD);
		helper.setBlock(overhang, Ic2Construction.SCAFFOLD);
		helper.startSequence()
				.thenWaitUntil(() -> {
					check(helper, strength(helper, base) == 2, "scaffold on the stone has strength " + strength(helper, base));
					check(helper, strength(helper, overhang) == 1, "overhang has strength " + strength(helper, overhang));
				})
				.thenExecute(() -> {
					check(helper, !Ic2Construction.SCAFFOLD.defaultBlockState().canSurvive(helper.getLevel(),
							helper.absolutePos(overhang.east().east())), "a scaffold three blocks out can stand");
					helper.setBlock(support, Blocks.AIR);
				})
				.thenWaitUntil(() -> {
					check(helper, helper.getBlockState(base).isAir(), "the base scaffold still stands");
					check(helper, helper.getBlockState(overhang).isAir(), "the overhang still stands");
				})
				.thenExecute(() -> {
					int dropped = helper.getEntities(EntityTypes.ITEM, base, 4.0).stream()
							.filter(item -> item.getItem().is(Ic2Construction.SCAFFOLD_ITEM))
							.mapToInt(item -> item.getItem().getCount()).sum();
					check(helper, dropped == 2, "scaffold items dropped: " + dropped);
				})
				.thenSucceed();
	}

	private static int strength(GameTestHelper helper, BlockPos pos) {
		BlockState state = helper.getBlockState(pos);
		return state.is(Ic2Construction.SCAFFOLD) ? state.getValue(ScaffoldBlock.STRENGTH) : -1;
	}

	static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}
}
