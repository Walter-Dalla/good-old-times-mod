package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.DiamondPipeMenu;
import com.goodoldtimes.buildcraft.EngineBlockEntity;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.transport.DiamondFilter;
import com.goodoldtimes.buildcraft.transport.ItemPipeRule;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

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

	/**
	 * A diamond pipe fed from the west, chests north, south and east; iron ingots in the north row,
	 * gold ingots in the south row, the east row empty. Iron ends north, gold south, and a diamond,
	 * in no row, east.
	 */
	@GameTest(maxTicks = 300)
	public void diamondPipeSortsByRow(GameTestHelper helper) {
		BlockPos diamond = new BlockPos(3, 2, 3);
		helper.setBlock(diamond.west(), Blocks.CHEST);
		helper.setBlock(diamond.north(), Blocks.CHEST);
		helper.setBlock(diamond.south(), Blocks.CHEST);
		helper.setBlock(diamond.east(), Blocks.CHEST);
		helper.setBlock(diamond, BuildCraftTransport.block(PipeKind.DIAMOND_TRANSPORT_PIPE));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		DiamondPipeMenu menu = pipe(helper, diamond).filterMenu(1, player.getInventory());
		ghost(menu, player, DiamondFilter.index(MjSide.NORTH, 0), new ItemStack(Items.IRON_INGOT));
		ghost(menu, player, DiamondFilter.index(MjSide.SOUTH, 4), new ItemStack(Items.GOLD_INGOT));
		insert(helper, diamond, Direction.WEST, new ItemStack(Items.IRON_INGOT, 4));
		insert(helper, diamond, Direction.WEST, new ItemStack(Items.GOLD_INGOT, 4));
		insert(helper, diamond, Direction.WEST, new ItemStack(Items.DIAMOND, 4));
		helper.succeedWhen(() -> {
			check(helper, chest(helper, diamond.north()).countItem(Items.IRON_INGOT) == 4, "iron not all north");
			check(helper, chest(helper, diamond.south()).countItem(Items.GOLD_INGOT) == 4, "gold not all south");
			check(helper, chest(helper, diamond.east()).countItem(Items.DIAMOND) == 4, "diamonds not all east");
		});
	}

	/**
	 * Through the menu's click: a stack of 10 in the cursor puts one ghost in the slot and the
	 * cursor keeps 10; shift-click on it moves nothing; a click with an empty cursor clears it.
	 */
	@GameTest
	public void ghostSlotCopiesAndTakesNothing(GameTestHelper helper) {
		BlockPos diamond = new BlockPos(3, 2, 3);
		helper.setBlock(diamond, BuildCraftTransport.block(PipeKind.DIAMOND_TRANSPORT_PIPE));
		ItemPipeBlockEntity pipe = pipe(helper, diamond);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		DiamondPipeMenu menu = pipe.filterMenu(1, player.getInventory());
		int slot = 5;
		menu.setCarried(new ItemStack(Items.REDSTONE, 10));
		menu.clicked(slot, 0, ContainerInput.PICKUP, player);
		check(helper, menu.getCarried().is(Items.REDSTONE) && menu.getCarried().getCount() == 10, "the cursor holds " + menu.getCarried());
		check(helper, pipe.filterSlot(slot).is(Items.REDSTONE) && pipe.filterSlot(slot).getCount() == 1, "the slot holds " + pipe.filterSlot(slot));
		menu.setCarried(ItemStack.EMPTY);
		menu.clicked(slot, 0, ContainerInput.QUICK_MOVE, player);
		check(helper, pipe.filterSlot(slot).is(Items.REDSTONE), "shift-click took the ghost");
		check(helper, player.getInventory().countItem(Items.REDSTONE) == 0, "shift-click gave the player " + player.getInventory().countItem(Items.REDSTONE));
		menu.clicked(slot, 0, ContainerInput.PICKUP, player);
		check(helper, pipe.filterSlot(slot).isEmpty(), "an empty click left " + pipe.filterSlot(slot));
		check(helper, menu.getCarried().isEmpty(), "the empty click gave the cursor " + menu.getCarried());
		helper.succeed();
	}

	/** A diamond pipe with ghosts in two rows, saved and loaded into a new block entity: the same ghosts in the same slots. */
	@GameTest
	public void savedPipeKeepsItsFilter(GameTestHelper helper) {
		BlockPos diamond = new BlockPos(3, 2, 3);
		helper.setBlock(diamond, BuildCraftTransport.block(PipeKind.DIAMOND_TRANSPORT_PIPE));
		ItemPipeBlockEntity pipe = pipe(helper, diamond);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		DiamondPipeMenu menu = pipe.filterMenu(1, player.getInventory());
		ghost(menu, player, 0, new ItemStack(Items.COBBLESTONE));
		ghost(menu, player, DiamondFilter.SIZE - 1, new ItemStack(Items.DIAMOND));
		CompoundTag tag = pipe.saveWithFullMetadata(helper.getLevel().registryAccess());
		check(helper, tag.contains("filters"), "no filters key: " + tag);
		BlockEntity loaded = BlockEntity.loadStatic(pipe.getBlockPos(), pipe.getBlockState(), tag, helper.getLevel().registryAccess());
		check(helper, loaded instanceof ItemPipeBlockEntity, "loaded " + loaded);
		ItemPipeBlockEntity back = (ItemPipeBlockEntity) loaded;
		for (int i = 0; i < DiamondFilter.SIZE; i++) {
			check(helper, ItemStack.matches(pipe.filterSlot(i), back.filterSlot(i)), "slot " + i + " loaded " + back.filterSlot(i));
		}
		check(helper, back.filterSlot(0).is(Items.COBBLESTONE) && back.filterSlot(DiamondFilter.SIZE - 1).is(Items.DIAMOND), "the ghosts are gone");
		helper.succeed();
	}

	/** An obsidian pipe with a chest to the west and no engine: a diamond dropped on it ends in the chest. */
	@GameTest(maxTicks = 300)
	public void obsidianPipeTakesWhatTouchesIt(GameTestHelper helper) {
		BlockPos obsidian = new BlockPos(3, 2, 3);
		helper.setBlock(obsidian.west(), Blocks.CHEST);
		helper.setBlock(obsidian, BuildCraftTransport.block(PipeKind.OBSIDIAN_TRANSPORT_PIPE));
		helper.spawnItem(Items.DIAMOND, new Vec3(3.5, 3.0, 3.5));
		helper.succeedWhen(() -> {
			check(helper, chest(helper, obsidian.west()).countItem(Items.DIAMOND) == 1, "the chest holds no diamond");
			check(helper, groundCount(helper, Items.DIAMOND) == 0, "a diamond on the ground");
		});
	}

	/**
	 * Two obsidian pipes, each with a chest to the west and a diamond lying two blocks east; a
	 * fuelled, powered steam engine on top of one. That one's diamond ends in its chest; the other
	 * diamond stays on the ground.
	 */
	@GameTest(maxTicks = 400)
	public void obsidianPipeSucksWithMj(GameTestHelper helper) {
		BlockPos powered = new BlockPos(3, 2, 2);
		BlockPos plain = new BlockPos(3, 2, 6);
		for (BlockPos pipe : new BlockPos[] {powered, plain}) {
			helper.setBlock(pipe.west(), Blocks.CHEST);
			helper.setBlock(pipe, BuildCraftTransport.block(PipeKind.OBSIDIAN_TRANSPORT_PIPE));
			helper.spawnItem(Items.DIAMOND, new Vec3(pipe.getX() + 2.5, 1.2, pipe.getZ() + 0.5));
		}
		helper.setBlock(powered.above(), BuildCraftEnergy.block(EngineKind.STEAM));
		helper.getBlockEntity(powered.above(), EngineBlockEntity.class).setItem(EngineBlockEntity.SLOT, new ItemStack(Items.COAL, 4));
		helper.setBlock(powered.above(2), Blocks.REDSTONE_BLOCK);
		helper.succeedWhen(() -> {
			check(helper, chest(helper, powered.west()).countItem(Items.DIAMOND) == 1, "the powered pipe's chest holds no diamond");
			check(helper, chest(helper, plain.west()).countItem(Items.DIAMOND) == 0, "the pipe with no engine took its diamond");
			check(helper, groundCount(helper, Items.DIAMOND) == 1, "diamonds on the ground: " + groundCount(helper, Items.DIAMOND));
		});
	}

	/** An obsidian pipe between two chests has two connections: a diamond dropped on it stays on the ground. */
	@GameTest(maxTicks = 100)
	public void obsidianPipeWithTwoConnectionsTakesNothing(GameTestHelper helper) {
		BlockPos obsidian = new BlockPos(3, 2, 3);
		helper.setBlock(obsidian.west(), Blocks.CHEST);
		helper.setBlock(obsidian.east(), Blocks.CHEST);
		helper.setBlock(obsidian, BuildCraftTransport.block(PipeKind.OBSIDIAN_TRANSPORT_PIPE));
		helper.spawnItem(Items.DIAMOND, new Vec3(3.5, 3.0, 3.5));
		helper.runAfterDelay(60, () -> {
			check(helper, pipe(helper, obsidian).items().isEmpty(), "the pipe took the diamond");
			check(helper, groundCount(helper, Items.DIAMOND) == 1, "diamonds on the ground: " + groundCount(helper, Items.DIAMOND));
			helper.succeed();
		});
	}

	/**
	 * A stripes pipe with a chest to the west, a powered redstone engine on top and dirt to the
	 * east: the dirt is broken and its drop ends in the chest.
	 */
	@GameTest(maxTicks = 400)
	public void stripesPipeBreaksTheBlockInFront(GameTestHelper helper) {
		BlockPos stripes = new BlockPos(3, 2, 3);
		helper.setBlock(stripes.west(), Blocks.CHEST);
		helper.setBlock(stripes, BuildCraftTransport.block(PipeKind.STRIPES_TRANSPORT_PIPE));
		helper.setBlock(stripes.east(), Blocks.DIRT);
		helper.setBlock(stripes.above(), BuildCraftEnergy.block(EngineKind.REDSTONE));
		helper.setBlock(stripes.above(2), Blocks.REDSTONE_BLOCK);
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(stripes.east()).isAir(), "the dirt is still there");
			check(helper, chest(helper, stripes.west()).countItem(Items.DIRT) == 1, "the chest holds no dirt");
		});
	}

	/** Cobblestone sent through a stripes pipe whose open end faces an empty space over stone: a cobblestone block stands there. */
	@GameTest(maxTicks = 300)
	public void stripesPipePlacesABlock(GameTestHelper helper) {
		BlockPos stripes = new BlockPos(3, 2, 3);
		helper.setBlock(stripes.west(), Blocks.CHEST);
		helper.setBlock(stripes, BuildCraftTransport.block(PipeKind.STRIPES_TRANSPORT_PIPE));
		helper.setBlock(stripes.east().below(), Blocks.STONE);
		insert(helper, stripes, Direction.WEST, new ItemStack(Items.COBBLESTONE, 3));
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(stripes.east()).is(Blocks.COBBLESTONE), "in front: " + helper.getBlockState(stripes.east()));
			check(helper, groundCount(helper, Items.COBBLESTONE) == 2, "on the ground: " + groundCount(helper, Items.COBBLESTONE));
		});
	}

	/** The same with air under the space in front: the cobblestone block still stands in front of the open end, not below it. */
	@GameTest(maxTicks = 300)
	public void stripesPipePlacesABlockOverAir(GameTestHelper helper) {
		BlockPos stripes = new BlockPos(3, 4, 3);
		helper.setBlock(stripes.west(), Blocks.CHEST);
		helper.setBlock(stripes, BuildCraftTransport.block(PipeKind.STRIPES_TRANSPORT_PIPE));
		insert(helper, stripes, Direction.WEST, new ItemStack(Items.COBBLESTONE));
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(stripes.east()).is(Blocks.COBBLESTONE), "in front: " + helper.getBlockState(stripes.east()));
			check(helper, helper.getBlockState(stripes.east().below()).isAir(), "below the front: " + helper.getBlockState(stripes.east().below()));
		});
	}

	/**
	 * Two cobblestone pipe items sent through a stripes pipe with stone under the next two spaces:
	 * the stripes pipe becomes a cobblestone pipe and a new stripes pipe is placed ahead; the second
	 * item does the same there. The line ends in two cobblestone pipes and a stripes pipe.
	 */
	@GameTest(maxTicks = 500)
	public void stripesPipeBecomesThePipeItCarries(GameTestHelper helper) {
		BlockPos stripes = new BlockPos(2, 2, 3);
		helper.setBlock(stripes.west(), Blocks.CHEST);
		helper.setBlock(stripes, BuildCraftTransport.block(PipeKind.STRIPES_TRANSPORT_PIPE));
		helper.setBlock(stripes.east().below(), Blocks.STONE);
		helper.setBlock(stripes.east(2).below(), Blocks.STONE);
		insert(helper, stripes, Direction.WEST, new ItemStack(BuildCraftTransport.item(PipeKind.COBBLESTONE_TRANSPORT_PIPE), 2));
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(stripes).is(BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE)),
					"the first is " + helper.getBlockState(stripes));
			check(helper, helper.getBlockState(stripes.east()).is(BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE)),
					"the second is " + helper.getBlockState(stripes.east()));
			check(helper, helper.getBlockState(stripes.east(2)).is(BuildCraftTransport.block(PipeKind.STRIPES_TRANSPORT_PIPE)),
					"the third is " + helper.getBlockState(stripes.east(2)));
		});
	}

	/**
	 * A golden pipe item, with diamonds behind it, goes through a stripes pipe that has a way out:
	 * the pipe there becomes the very block that item places, and the diamonds are still in it.
	 */
	@GameTest(maxTicks = 200)
	public void stripesPipeBecomesTheBlockOfThePipeItem(GameTestHelper helper) {
		BlockPos stripes = new BlockPos(2, 2, 3);
		helper.setBlock(stripes.west(), Blocks.CHEST);
		helper.setBlock(stripes, BuildCraftTransport.block(PipeKind.STRIPES_TRANSPORT_PIPE));
		helper.setBlock(stripes.east(), Blocks.CHEST);
		Item golden = BuildCraftTransport.item(PipeKind.GOLDEN_TRANSPORT_PIPE);
		insert(helper, stripes, Direction.WEST, new ItemStack(golden));
		insert(helper, stripes, Direction.WEST, new ItemStack(Items.DIAMOND, 6));
		pipe(helper, stripes).items().get(1).setTag("kept");
		pipe(helper, stripes).setTagCodecForTest(STRING_TAG);
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(stripes).getBlock() == ((BlockItem) golden).getBlock(), "the pipe is " + helper.getBlockState(stripes));
			List<TravelingItem<ItemStack>> kept = pipe(helper, stripes).items();
			check(helper, kept.size() == 1 && kept.get(0).stack().is(Items.DIAMOND) && kept.get(0).stack().getCount() == 6,
					"the new pipe holds " + kept.size() + " items");
			check(helper, "kept".equals(kept.get(0).tag()), "the tag became " + kept.get(0).tag());
			// The new pipe saves with the registered codec, which does not know this tag.
			kept.get(0).setTag(null);
		});
	}

	/** Puts a ghost of {@code shown} in filter slot {@code slot} through the menu's click. */
	private static void ghost(DiamondPipeMenu menu, Player player, int slot, ItemStack shown) {
		menu.setCarried(shown);
		menu.clicked(slot, 0, ContainerInput.PICKUP, player);
		menu.setCarried(ItemStack.EMPTY);
	}

	static GenericPipeBlock.Target target(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockState(pos).getValue(GenericPipeBlock.TARGET);
	}

	/**
	 * The update tag of a pipe carrying an item holds {@code items}; loaded into a block entity out
	 * of the level (as a client loads it), it shows the same items, and its client tick moves each
	 * on by its speed.
	 */
	@GameTest(maxTicks = 100)
	public void updateTagCarriesTheItems(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos.west(), Blocks.CHEST);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.east(), Blocks.CHEST);
		insert(helper, pos, Direction.WEST, new ItemStack(Items.IRON_INGOT, 7));
		helper.runAfterDelay(10, () -> {
			ItemPipeBlockEntity server = pipe(helper, pos);
			CompoundTag tag = server.getUpdateTag(helper.getLevel().registryAccess());
			check(helper, tag.contains("items"), "no items in the update tag: " + tag);
			ItemPipeBlockEntity client = new ItemPipeBlockEntity(server.getBlockPos(), server.getBlockState());
			client.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
			List<TravelingItem<ItemStack>> sent = server.items();
			List<TravelingItem<ItemStack>> shown = client.items();
			check(helper, shown.size() == 1 && sent.size() == 1, "server " + sent.size() + " items, client " + shown.size());
			TravelingItem<ItemStack> a = sent.get(0);
			TravelingItem<ItemStack> b = shown.get(0);
			check(helper, ItemStack.matches(a.stack(), b.stack()) && a.entry() == b.entry() && a.exit() == b.exit()
					&& a.progress() == b.progress() && a.speed() == b.speed(), "the client item differs: " + b.stack() + " at " + b.progress());
			client.clientTick();
			double moved = client.items().get(0).progress() - b.progress();
			check(helper, Math.abs(moved - b.speed()) < 1e-6, "the client tick moved the item by " + moved);
			helper.succeed();
		});
	}

	/**
	 * 101 different items put in one pipe: it blows up the next tick and the items are lost: none
	 * is left in the pipe, if it still stands, and none lies on the ground.
	 */
	@GameTest(maxTicks = 40)
	public void overflowingPipeLosesItsItems(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos.west(), Blocks.CHEST);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		List<Item> sent = new ArrayList<>();
		for (Item item : BuiltInRegistries.ITEM) {
			if (sent.size() > ItemPipeRule.MAX_ITEMS) {
				break;
			}
			if (item != Items.AIR && item != Items.CHEST && !(item instanceof BlockItem block && block.getBlock() instanceof GenericPipeBlock)) {
				sent.add(item);
			}
		}
		for (Item item : sent) {
			insert(helper, pos, Direction.WEST, new ItemStack(item));
		}
		helper.runAfterDelay(5, () -> {
			if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ItemPipeBlockEntity pipe) {
				check(helper, pipe.items().isEmpty(), "the pipe still holds " + pipe.items().size() + " items");
			}
			for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM)) {
				check(helper, !sent.contains(entity.getItem().getItem()), "on the ground: " + entity.getItem());
			}
			helper.succeed();
		});
	}

	/** Saves a tag that is a string. */
	private static final ItemPipeBlockEntity.TagCodec STRING_TAG = new ItemPipeBlockEntity.TagCodec() {
		@Override
		public void save(ValueOutput out, Object tag) {
			out.putString("text", (String) tag);
		}

		@Override
		public Object load(ValueInput in) {
			return in.getString("text").orElse(null);
		}
	};

	/** A new pipe block entity like {@code pipe}, out of the level, loaded from {@code tag}; null {@code codec} = the registered one. */
	private static ItemPipeBlockEntity reload(GameTestHelper helper, ItemPipeBlockEntity pipe, CompoundTag tag, ItemPipeBlockEntity.TagCodec codec) {
		ItemPipeBlockEntity loaded = new ItemPipeBlockEntity(pipe.getBlockPos(), pipe.getBlockState());
		if (codec != null) {
			loaded.setTagCodecForTest(codec);
		}
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		return loaded;
	}

	/**
	 * Two items in a cobblestone pipe, one with a tag: saved and loaded, each comes back with its
	 * stack and the tagged one with its tag. The update tag has no trace of it, and a pipe that
	 * cannot read the tag keeps the item.
	 */
	@GameTest
	public void itemTagSurvivesSaveAndLoadInAPlainPipe(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos.west(), Blocks.CHEST);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		insert(helper, pos, Direction.WEST, new ItemStack(Items.DIAMOND, 3));
		insert(helper, pos, Direction.WEST, new ItemStack(Items.DIAMOND, 4));
		ItemPipeBlockEntity pipe = pipe(helper, pos);
		pipe.setTagCodecForTest(STRING_TAG);
		pipe.items().get(0).setTag("to the north");

		CompoundTag saved = pipe.saveWithFullMetadata(helper.getLevel().registryAccess());
		List<TravelingItem<ItemStack>> after = reload(helper, pipe, saved, STRING_TAG).items();
		check(helper, after.size() == 2, "loaded " + after.size() + " items");
		check(helper, after.get(0).stack().getCount() == 3 && "to the north".equals(after.get(0).tag()), "the tagged item came back as "
				+ after.get(0).stack() + " with " + after.get(0).tag());
		check(helper, after.get(1).stack().getCount() == 4 && after.get(1).tag() == null, "the plain item came back as "
				+ after.get(1).stack() + " with " + after.get(1).tag());

		CompoundTag update = pipe.getUpdateTag(helper.getLevel().registryAccess());
		check(helper, update.contains("items") && !update.toString().contains("routing"), "the update tag: " + update);

		List<TravelingItem<ItemStack>> unread = reload(helper, pipe, saved, null).items();
		check(helper, unread.size() == 2 && unread.get(0).stack().getCount() == 3, "without the codec, loaded " + unread.size() + " items");
		check(helper, !"to the north".equals(unread.get(0).tag()), "a tag read without its codec");
		helper.succeed();
	}

	/** A tagged item goes from one cobblestone pipe into the next with its tag. */
	@GameTest(maxTicks = 300)
	public void itemTagCrossesTwoPipes(GameTestHelper helper) {
		BlockPos first = new BlockPos(2, 2, 3);
		helper.setBlock(first.west(), Blocks.CHEST);
		helper.setBlock(first, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(first.east(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(first.east(2), Blocks.CHEST);
		insert(helper, first, Direction.WEST, new ItemStack(Items.DIAMOND));
		pipe(helper, first).setTagCodecForTest(STRING_TAG);
		pipe(helper, first.east()).setTagCodecForTest(STRING_TAG);
		String tag = "to the east";
		pipe(helper, first).items().get(0).setTag(tag);
		helper.succeedWhen(() -> {
			List<TravelingItem<ItemStack>> there = pipe(helper, first.east()).items();
			check(helper, there.size() == 1, "the second pipe holds " + there.size() + " items");
			check(helper, there.get(0).tag() == tag, "the tag became " + there.get(0).tag());
		});
	}

	/** An ordinary item is saved as before, with no {@code routing}, also by a pipe that has a codec. */
	@GameTest
	public void itemWithoutTagSavesNoRoutingChild(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos.west(), Blocks.CHEST);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		insert(helper, pos, Direction.WEST, new ItemStack(Items.DIAMOND));
		ItemPipeBlockEntity pipe = pipe(helper, pos);
		pipe.setTagCodecForTest(STRING_TAG);
		CompoundTag saved = pipe.saveWithFullMetadata(helper.getLevel().registryAccess());
		CompoundTag item = saved.getListOrEmpty("items").getCompoundOrEmpty(0);
		check(helper, item.contains("stack") && !item.contains("routing"), "saved as " + item);
		List<TravelingItem<ItemStack>> after = reload(helper, pipe, saved, STRING_TAG).items();
		check(helper, after.size() == 1 && after.get(0).tag() == null, "loaded " + after.size() + " items");
		helper.succeed();
	}

	/**
	 * A pipe that extends the item pipe, between two chests: it sends diamonds on to the east chest,
	 * where it takes them itself, holds emeralds, and drives every item at a fifth of a block per
	 * tick. Nothing reaches the chest nor the ground.
	 */
	@GameTest(maxTicks = 60)
	public void subclassDecidesHoldsAndTakesItems(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos.west(), Blocks.CHEST);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.east(), Blocks.CHEST);
		RoutingPipe pipe = new RoutingPipe(helper.absolutePos(pos), helper.getBlockState(pos));
		helper.getLevel().setBlockEntity(pipe);
		insert(helper, pos, Direction.WEST, new ItemStack(Items.DIAMOND, 2));
		insert(helper, pos, Direction.WEST, new ItemStack(Items.EMERALD, 5));
		check(helper, pipe.items().get(0).speed() == 0.2F, "the item entered at " + pipe.items().get(0).speed());
		helper.runAfterDelay(20, () -> {
			check(helper, pipe.seen.equals(List.of("held 5 emerald", "arrived 2 diamond east")), "seen: " + pipe.seen);
			check(helper, pipe.items().isEmpty(), "the pipe still holds " + pipe.items().size() + " items");
			check(helper, chest(helper, pos.east()).isEmpty(), "an item went into the chest");
			check(helper, groundCount(helper, Items.DIAMOND) + groundCount(helper, Items.EMERALD) == 0, "items on the ground");
			helper.succeed();
		});
	}

	/** Its routing is a field, set only after the item pipe's own constructor. */
	private static final class RoutingPipe extends ItemPipeBlockEntity {
		private final List<String> seen = new ArrayList<>();
		private final ItemPipeRule.Routing<ItemStack> routing = new ItemPipeRule.Routing<>() {
			@Override
			public ItemPipeRule.Decision route(TravelingItem<ItemStack> item, List<MjSide> open) {
				return item.stack().is(Items.EMERALD) ? new ItemPipeRule.Decision.Hold() : new ItemPipeRule.Decision.Exit(MjSide.EAST);
			}

			@Override
			public float enteringSpeed(TravelingItem<ItemStack> item, float speed, boolean powered) {
				return 0.2F;
			}
		};

		RoutingPipe(BlockPos pos, BlockState state) {
			super(BuildCraftTransport.ITEM_PIPE, pos, state);
		}

		@Override
		protected ItemPipeRule.Routing<ItemStack> routing() {
			return routing;
		}

		@Override
		protected void held(TravelingItem<ItemStack> item) {
			seen.add("held " + item.stack().getCount() + " " + BuiltInRegistries.ITEM.getKey(item.stack().getItem()).getPath());
		}

		@Override
		protected boolean arrived(TravelingItem<ItemStack> item, Direction face) {
			seen.add("arrived " + item.stack().getCount() + " " + BuiltInRegistries.ITEM.getKey(item.stack().getItem()).getPath() + " " + face.getName());
			return true;
		}
	}

	/** Writes and reads nothing: registered for the whole game, it changes no other test. */
	private static final ItemPipeBlockEntity.TagCodec NO_TAG = new ItemPipeBlockEntity.TagCodec() {
		@Override
		public void save(ValueOutput out, Object tag) {
		}

		@Override
		public Object load(ValueInput in) {
			return null;
		}
	};

	/** Once a codec is registered, by the mod or by this test, another one is refused. */
	@GameTest
	public void tagCodecIsRegisteredOnce(GameTestHelper helper) {
		try {
			ItemPipeBlockEntity.setTagCodec(NO_TAG);
		} catch (IllegalStateException alreadyRegistered) {
			helper.succeed();
			return;
		}
		try {
			ItemPipeBlockEntity.setTagCodec(NO_TAG);
		} catch (IllegalStateException refused) {
			helper.succeed();
			return;
		}
		check(helper, false, "a second codec was taken");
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
