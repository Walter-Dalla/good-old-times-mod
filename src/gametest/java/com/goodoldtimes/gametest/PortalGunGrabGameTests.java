package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.portalgun.GrabbedBlockEntity;
import com.goodoldtimes.portalgun.PortalGunGrab;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;

/** In-world checks of Portal Gun: the grab key, the grabbed block and the moon portal. */
public class PortalGunGrabGameTests {
	/** A lifted block leaves its cell at once and is a block again on the floor below, with no item. */
	@GameTest(maxTicks = 60)
	public void grabbedBlockFallsAndBecomesABlockAgain(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		helper.setBlock(new BlockPos(3, 5, 3), Blocks.GOLD_BLOCK);
		GrabbedBlockEntity grabbed = GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(new BlockPos(3, 5, 3)));
		helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 5, 3));
		check(helper, grabbed.state().is(Blocks.GOLD_BLOCK), "it carries " + grabbed.state());
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.GOLD_BLOCK, new BlockPos(3, 2, 3));
			check(helper, grabbed.isRemoved(), "the entity is still there");
			check(helper, items(helper).isEmpty(), "items dropped: " + items(helper));
		});
	}

	/** A chest holding a stack, turned to the side, lands with both and nothing is spilled on the way. */
	@GameTest(maxTicks = 60)
	public void grabbedChestKeepsItsContents(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		BlockPos start = new BlockPos(3, 4, 3);
		helper.setBlock(start, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
		Direction facing = helper.getBlockState(start).getValue(ChestBlock.FACING);
		helper.getBlockEntity(start, ChestBlockEntity.class).setItem(4, new ItemStack(Items.DIAMOND, 7));
		GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(start));
		check(helper, items(helper).isEmpty(), "the chest spilled when lifted: " + items(helper));
		helper.succeedWhen(() -> {
			BlockPos landed = new BlockPos(3, 2, 3);
			helper.assertBlockPresent(Blocks.CHEST, landed);
			ItemStack stack = helper.getBlockEntity(landed, ChestBlockEntity.class).getItem(4);
			check(helper, stack.is(Items.DIAMOND) && stack.getCount() == 7, "the chest holds " + stack);
			check(helper, helper.getBlockState(landed).getValue(ChestBlock.FACING) == facing, "the chest turned");
			check(helper, items(helper).isEmpty(), "items dropped: " + items(helper));
		});
	}

	/** A flower that comes down on stone cannot stay there: one item, no flower. */
	@GameTest(maxTicks = 60)
	public void grabbedBlockThatCannotBePlacedDropsItsItem(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		helper.setBlock(new BlockPos(3, 2, 3), Blocks.DIRT);
		helper.setBlock(new BlockPos(3, 3, 3), Blocks.POPPY);
		GrabbedBlockEntity grabbed = GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(new BlockPos(3, 3, 3)));
		helper.setBlock(new BlockPos(3, 2, 3), Blocks.AIR);
		helper.succeedWhen(() -> {
			check(helper, grabbed.isRemoved(), "the entity is still there");
			List<ItemEntity> items = items(helper);
			check(helper, items.size() == 1 && items.get(0).getItem().is(Items.POPPY) && items.get(0).getItem().getCount() == 1, "items " + items);
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 3));
		});
	}

	/** A block that comes down into a cell with a block that does not stop it takes its place, and that one drops. */
	@GameTest(maxTicks = 60)
	public void grabbedBlockReplacesWhatWasThere(GameTestHelper helper) {
		floor(helper, Blocks.GRASS_BLOCK);
		helper.setBlock(new BlockPos(3, 2, 3), Blocks.POPPY);
		helper.setBlock(new BlockPos(3, 4, 3), Blocks.GOLD_BLOCK);
		GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(new BlockPos(3, 4, 3)));
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.GOLD_BLOCK, new BlockPos(3, 2, 3));
			List<ItemEntity> items = items(helper);
			check(helper, items.size() == 1 && items.get(0).getItem().is(Items.POPPY), "items " + items);
		});
	}

	/** At two blocks a tick it stays in the cell against the face of the wall it meets. */
	@GameTest(maxTicks = 20)
	public void fastGrabbedBlockStopsAtTheFaceItHits(GameTestHelper helper) {
		helper.setBlock(new BlockPos(6, 3, 3), Blocks.STONE);
		helper.setBlock(new BlockPos(2, 3, 3), Blocks.GOLD_BLOCK);
		BlockPos wall = helper.absolutePos(new BlockPos(6, 3, 3));
		BlockPos start = helper.absolutePos(new BlockPos(2, 3, 3));
		GrabbedBlockEntity.lift(helper.getLevel(), start)
				.setDeltaMovement((wall.getX() - start.getX()) / 2.0, 0.0, (wall.getZ() - start.getZ()) / 2.0);
		helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.GOLD_BLOCK, new BlockPos(5, 3, 3)));
	}

	/** Pulled, it neither falls nor becomes a block; let go, it does both. */
	@GameTest(maxTicks = 60)
	public void pulledBlockOnlyMovesWithItsSpeed(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		helper.setBlock(new BlockPos(3, 4, 3), Blocks.GOLD_BLOCK);
		GrabbedBlockEntity grabbed = GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(new BlockPos(3, 4, 3)));
		grabbed.setPulled(true);
		double height = grabbed.getY();
		helper.runAfterDelay(10, () -> {
			check(helper, grabbed.isPulled() && !grabbed.isRemoved() && grabbed.getY() == height, "pulled, it is at " + grabbed.position());
			grabbed.setPulled(false);
			helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.GOLD_BLOCK, new BlockPos(3, 2, 3)));
		});
	}

	/** The entity's own save and load keep the block's state and the contents; a plain block saves no block entity. */
	@GameTest
	public void grabbedBlockDataSurvivesSaving(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos start = new BlockPos(3, 3, 3);
		helper.setBlock(start, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST));
		helper.getBlockEntity(start, ChestBlockEntity.class).setItem(0, new ItemStack(Items.EMERALD, 3));
		GrabbedBlockEntity chest = GrabbedBlockEntity.lift(level, helper.absolutePos(start));
		CompoundTag saved = save(level, chest);
		check(helper, saved.contains("state") && saved.toString().contains("minecraft:emerald"), "saved " + saved);
		check(helper, saved.contains("block_entity"), "saved " + saved);
		GrabbedBlockEntity loaded = new GrabbedBlockEntity(PortalGunGrab.GRABBED_BLOCK, level);
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
		check(helper, loaded.state() == chest.state(), "loaded " + loaded.state());
		check(helper, save(level, loaded).equals(saved), "saved again " + save(level, loaded) + ", not " + saved);
		chest.discard();

		helper.setBlock(start, Blocks.STONE);
		GrabbedBlockEntity stone = GrabbedBlockEntity.lift(level, helper.absolutePos(start));
		check(helper, !save(level, stone).contains("block_entity"), "a stone saved a block entity");
		stone.discard();
		helper.succeed();
	}

	private static CompoundTag save(ServerLevel level, Entity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		entity.saveWithoutId(output);
		return output.buildResult();
	}

	/** A floor of {@code block} at height 1. */
	private static void floor(GameTestHelper helper, Block block) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(new BlockPos(x, 1, z), block);
			}
		}
	}

	/** The items lying inside the structure. */
	private static List<ItemEntity> items(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, inside(helper));
	}

	private static AABB inside(GameTestHelper helper) {
		return new AABB(helper.absolutePos(BlockPos.ZERO)).minmax(new AABB(helper.absolutePos(new BlockPos(7, 7, 7))));
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
