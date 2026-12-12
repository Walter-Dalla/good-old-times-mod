package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import java.util.List;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.PipeTransport;
import com.goodoldtimes.buildcraft.transport.TravelingItem;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/** In-world checks of the BuildCraft pipes that carry items. */
public class BuildCraftItemPipeGameTests {
	/** Every item pipe, placed, has an {@code item_pipe} block entity of its own kind. */
	@GameTest
	public void itemPipesHaveTheirBlockEntity(GameTestHelper helper) {
		BuildCraftTransportGameTests.checkBlockEntities(helper, PipeTransport.ITEMS, BuildCraftTransport.ITEM_PIPE);
		helper.succeed();
	}

	/**
	 * Eight cobblestone pipes in a row, a chest north of the first (the face items are put in by)
	 * and a chest south of the last: 64 cobblestone put in the first pipe all reach the last
	 * chest, none on the ground.
	 */
	@GameTest(maxTicks = 1200)
	public void lineDeliversEveryItem(GameTestHelper helper) {
		BlockPos first = new BlockPos(0, 2, 1);
		BlockPos last = new BlockPos(7, 2, 1);
		helper.setBlock(first.north(), Blocks.CHEST);
		helper.setBlock(last.south(), Blocks.CHEST);
		for (int x = 0; x < 8; x++) {
			helper.setBlock(first.east(x), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		}
		check(helper, insert(helper, first, Direction.NORTH, new ItemStack(Items.COBBLESTONE, 64)) == 64, "the first pipe did not take 64");
		helper.succeedWhen(() -> {
			int delivered = chest(helper, last.south()).countItem(Items.COBBLESTONE);
			check(helper, delivered == 64, "the last chest holds " + delivered);
			check(helper, groundCount(helper, Items.COBBLESTONE) == 0, "cobblestone on the ground");
		});
	}

	/** A chest, then two pipes with nothing after them: the item drops at the open end. */
	@GameTest(maxTicks = 400)
	public void itemDropsAtAnOpenEnd(GameTestHelper helper) {
		BlockPos first = new BlockPos(2, 2, 3);
		helper.setBlock(first.west(), Blocks.CHEST);
		helper.setBlock(first, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(first.east(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		check(helper, insert(helper, first, Direction.WEST, new ItemStack(Items.DIAMOND, 3)) == 3, "the pipe did not take the diamonds");
		helper.succeedWhen(() -> {
			check(helper, groundCount(helper, Items.DIAMOND) == 3, "diamonds on the ground: " + groundCount(helper, Items.DIAMOND));
			check(helper, pipe(helper, first.east()).items().isEmpty() && pipe(helper, first).items().isEmpty(), "a pipe still holds items");
		});
	}

	/**
	 * A pipe between a chest and another pipe, two stacks put in, one of them already past the
	 * centre: saved and loaded into a new block entity, every item comes back with its stack, entry,
	 * exit, progress and speed.
	 */
	@GameTest(maxTicks = 200)
	public void savedPipeKeepsItsItems(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos.west(), Blocks.CHEST);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.east(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.east(2), Blocks.CHEST);
		insert(helper, pos, Direction.WEST, new ItemStack(Items.COBBLESTONE, 10));
		helper.runAfterDelay(60, () -> {
			insert(helper, pos, Direction.WEST, new ItemStack(Items.IRON_INGOT, 5));
			ItemPipeBlockEntity pipe = pipe(helper, pos);
			List<TravelingItem<ItemStack>> before = pipe.items();
			check(helper, before.size() == 2, "the pipe holds " + before.size() + " items");
			check(helper, !before.get(0).toCentre(), "the first item has no exit yet");
			CompoundTag tag = pipe.saveWithFullMetadata(helper.getLevel().registryAccess());
			check(helper, tag.contains("items"), "no items key: " + tag);
			BlockEntity loaded = BlockEntity.loadStatic(pipe.getBlockPos(), pipe.getBlockState(), tag, helper.getLevel().registryAccess());
			check(helper, loaded instanceof ItemPipeBlockEntity, "loaded " + loaded);
			List<TravelingItem<ItemStack>> after = ((ItemPipeBlockEntity) loaded).items();
			check(helper, after.size() == before.size(), "loaded " + after.size() + " items");
			for (int i = 0; i < before.size(); i++) {
				TravelingItem<ItemStack> a = before.get(i);
				TravelingItem<ItemStack> b = after.get(i);
				check(helper, ItemStack.matches(a.stack(), b.stack()), "stack " + b.stack() + ", not " + a.stack());
				check(helper, a.entry() == b.entry() && a.exit() == b.exit(), "faces " + b.entry() + "/" + b.exit() + ", not " + a.entry() + "/" + a.exit());
				check(helper, a.progress() == b.progress() && a.speed() == b.speed(), "progress " + b.progress() + " speed " + b.speed());
			}
			helper.succeed();
		});
	}

	/**
	 * A chest of 64 cobblestone, a wooden pipe east of it, two cobblestone pipes and a second chest;
	 * a redstone engine south of the wooden pipe, powered by a redstone block. After the engine's
	 * first strokes the second chest holds cobblestone, and the two chests, the pipes and the ground
	 * hold 64 together, nothing on the ground.
	 */
	@GameTest(maxTicks = 1500)
	public void enginePullsOneItemPerStroke(GameTestHelper helper) {
		BlockPos source = new BlockPos(1, 2, 3);
		BlockPos wood = source.east();
		BlockPos target = source.east(4);
		helper.setBlock(source, Blocks.CHEST);
		chest(helper, source).setItem(0, new ItemStack(Items.COBBLESTONE, 64));
		helper.setBlock(wood, BuildCraftTransport.block(PipeKind.WOODEN_TRANSPORT_PIPE));
		helper.setBlock(wood.east(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(wood.east(2), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(target, Blocks.CHEST);
		helper.setBlock(wood.south(), BuildCraftEnergy.block(EngineKind.REDSTONE));
		helper.setBlock(wood.south(2), Blocks.REDSTONE_BLOCK);
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(wood).getValue(GenericPipeBlock.TARGET) == GenericPipeBlock.Target.WEST,
					"the wooden pipe points " + helper.getBlockState(wood).getValue(GenericPipeBlock.TARGET));
			int delivered = chest(helper, target).countItem(Items.COBBLESTONE);
			check(helper, delivered > 0, "nothing reached the second chest");
			int inPipes = 0;
			for (BlockPos pipe : new BlockPos[] {wood, wood.east(), wood.east(2)}) {
				for (TravelingItem<ItemStack> item : pipe(helper, pipe).items()) {
					inPipes += item.stack().getCount();
				}
			}
			int total = chest(helper, source).countItem(Items.COBBLESTONE) + delivered + inPipes;
			check(helper, groundCount(helper, Items.COBBLESTONE) == 0, "cobblestone on the ground");
			check(helper, total == 64, "the chests and the pipes hold " + total);
		});
	}

	/** A wooden pipe between two chests points to the west one; a wrench click turns it to the east one. */
	@GameTest
	public void wrenchTurnsTheSource(GameTestHelper helper) {
		BlockPos wood = new BlockPos(3, 2, 3);
		helper.setBlock(wood.west(), Blocks.CHEST);
		helper.setBlock(wood.east(), Blocks.CHEST);
		helper.setBlock(wood, BuildCraftTransport.block(PipeKind.WOODEN_TRANSPORT_PIPE));
		helper.runAfterDelay(2, () -> {
			check(helper, target(helper, wood) == GenericPipeBlock.Target.WEST, "placed, it points " + target(helper, wood));
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
			helper.useBlock(wood, player);
			check(helper, target(helper, wood) == GenericPipeBlock.Target.EAST, "wrenched, it points " + target(helper, wood));
			helper.succeed();
		});
	}

	/**
	 * An iron pipe fed from a chest to the west, with chests north and south: placed, it points
	 * north and every item goes there; after a wrench click it points south and the next batch goes
	 * there.
	 */
	@GameTest(maxTicks = 400)
	public void ironPipeSendsEverythingToItsExit(GameTestHelper helper) {
		BlockPos iron = new BlockPos(3, 2, 3);
		helper.setBlock(iron.west(), Blocks.CHEST);
		helper.setBlock(iron.north(), Blocks.CHEST);
		helper.setBlock(iron.south(), Blocks.CHEST);
		helper.setBlock(iron, BuildCraftTransport.block(PipeKind.IRON_TRANSPORT_PIPE));
		helper.runAfterDelay(1, () -> {
			check(helper, target(helper, iron) == GenericPipeBlock.Target.NORTH, "placed, it points " + target(helper, iron));
			insert(helper, iron, Direction.WEST, new ItemStack(Items.IRON_INGOT, 5));
			insert(helper, iron, Direction.WEST, new ItemStack(Items.GOLD_INGOT, 5));
		});
		helper.runAfterDelay(150, () -> {
			check(helper, chest(helper, iron.north()).countItem(Items.IRON_INGOT) == 5
					&& chest(helper, iron.north()).countItem(Items.GOLD_INGOT) == 5, "the north chest misses the first batch");
			check(helper, chest(helper, iron.south()).isEmpty(), "the south chest got items");
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
			helper.useBlock(iron, player);
			check(helper, target(helper, iron) == GenericPipeBlock.Target.SOUTH, "wrenched, it points " + target(helper, iron));
			insert(helper, iron, Direction.WEST, new ItemStack(Items.COPPER_INGOT, 5));
		});
		helper.runAfterDelay(300, () -> {
			check(helper, chest(helper, iron.south()).countItem(Items.COPPER_INGOT) == 5, "the south chest misses the second batch");
			check(helper, chest(helper, iron.north()).countItem(Items.COPPER_INGOT) == 0, "the second batch went north");
			helper.succeed();
		});
	}

	/** An iron pipe with chests north, south and east points north; a redstone signal on turns it south, off again turns it east. */
	@GameTest
	public void redstoneTurnsTheIronPipe(GameTestHelper helper) {
		BlockPos iron = new BlockPos(3, 2, 3);
		helper.setBlock(iron.north(), Blocks.CHEST);
		helper.setBlock(iron.south(), Blocks.CHEST);
		helper.setBlock(iron.east(), Blocks.CHEST);
		helper.setBlock(iron, BuildCraftTransport.block(PipeKind.IRON_TRANSPORT_PIPE));
		helper.runAfterDelay(2, () -> {
			check(helper, target(helper, iron) == GenericPipeBlock.Target.NORTH, "placed, it points " + target(helper, iron));
			helper.setBlock(iron.below(), Blocks.REDSTONE_BLOCK);
			check(helper, target(helper, iron) == GenericPipeBlock.Target.SOUTH, "signal on, it points " + target(helper, iron));
			helper.setBlock(iron.below(), Blocks.AIR);
			check(helper, target(helper, iron) == GenericPipeBlock.Target.EAST, "signal off, it points " + target(helper, iron));
			helper.succeed();
		});
	}

	/**
	 * Two lines of a chest, a golden pipe, a cobblestone pipe and a chest; one golden pipe has a
	 * redstone block under it. An item put in each golden pipe at the same tick reaches the end of
	 * the powered line first.
	 */
	@GameTest(maxTicks = 400)
	public void goldenPipeSpeedsUpWithRedstone(GameTestHelper helper) {
		BlockPos powered = new BlockPos(2, 2, 1);
		BlockPos plain = new BlockPos(2, 2, 5);
		for (BlockPos gold : new BlockPos[] {powered, plain}) {
			helper.setBlock(gold.west(), Blocks.CHEST);
			helper.setBlock(gold, BuildCraftTransport.block(PipeKind.GOLDEN_TRANSPORT_PIPE));
			helper.setBlock(gold.east(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
			helper.setBlock(gold.east(2), Blocks.CHEST);
		}
		helper.setBlock(powered.below(), Blocks.REDSTONE_BLOCK);
		long[] arrived = {-1, -1};
		helper.runAfterDelay(1, () -> {
			insert(helper, powered, Direction.WEST, new ItemStack(Items.EMERALD));
			insert(helper, plain, Direction.WEST, new ItemStack(Items.EMERALD));
		});
		helper.succeedWhen(() -> {
			BlockPos[] ends = {powered.east(2), plain.east(2)};
			for (int i = 0; i < ends.length; i++) {
				if (arrived[i] < 0 && chest(helper, ends[i]).countItem(Items.EMERALD) > 0) {
					arrived[i] = helper.getTick();
				}
			}
			check(helper, arrived[0] >= 0 && arrived[1] >= 0, "not both arrived");
			check(helper, arrived[0] < arrived[1], "powered line took " + arrived[0] + " ticks, plain " + arrived[1]);
		});
	}

	static GenericPipeBlock.Target target(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockState(pos).getValue(GenericPipeBlock.TARGET);
	}

	/** Puts {@code stack} in the pipe at {@code pos} through its item storage on {@code face}; the count taken. */
	static long insert(GameTestHelper helper, BlockPos pos, Direction face, ItemStack stack) {
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), face);
		check(helper, storage != null, "no item storage on the " + face + " face of the pipe at " + pos);
		try (Transaction transaction = Transaction.openOuter()) {
			long inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), transaction);
			transaction.commit();
			return inserted;
		}
	}

	static ItemPipeBlockEntity pipe(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, ItemPipeBlockEntity.class);
	}

	static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, ChestBlockEntity.class);
	}

	/** Items of {@code item} lying as item entities in the test area. */
	static int groundCount(GameTestHelper helper, Item item) {
		int count = 0;
		for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM)) {
			if (entity.getItem().is(item)) {
				count += entity.getItem().getCount();
			}
		}
		return count;
	}
}
