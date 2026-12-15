package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.chest;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;

import java.util.List;

import com.goodoldtimes.buildcraft.BlueprintCell;
import com.goodoldtimes.buildcraft.BlueprintItem;
import com.goodoldtimes.buildcraft.BlueprintStore;
import com.goodoldtimes.buildcraft.BuildCraftBlueprints;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.BuilderBlock;
import com.goodoldtimes.buildcraft.BuilderBlockEntity;
import com.goodoldtimes.buildcraft.builders.Blueprint;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.logisticspipes.BuilderSupplierLogic;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.SupplierLogic;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;

/** In-world checks of Logistics Pipes: the supplier pipes. */
public class LogisticsSupplyGameTests {
	/** A line of pipes: the provider at one end, the pipe that asks at the other, plain pipes between. */
	private static final BlockPos PROVIDER = new BlockPos(1, 2, 3);
	private static final BlockPos STOCK = PROVIDER.west();
	private static final BlockPos SUPPLIER = PROVIDER.east(4);
	private static final BlockPos TARGET = SUPPLIER.east();

	/** More than the ticks between two rounds of requests. */
	private static final int ROUND = 110;

	/** Ten wanted and four there: six come, and no more. */
	@GameTest(maxTicks = 600)
	public void supplierKeepsTheChestStocked(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 64, 4);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> supplier.items().set(0, key(Items.IRON_INGOT), 10))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 10)).thenIdle(2 * ROUND)
				.thenExecute(() -> {
					holds(helper, TARGET, Items.IRON_INGOT, 10);
					holds(helper, STOCK, Items.IRON_INGOT, 58);
					check(helper, supplier.onTheWay(key(Items.IRON_INGOT)) == 0 && !supplier.failed(), "still on the way: " + supplier.onTheWay(key(Items.IRON_INGOT)));
				}).thenSucceed();
	}

	/** Thirty-seven wanted and five in the network: 37, 18 and 9 are refused and four come; the next round brings the last. */
	@GameTest(maxTicks = 700)
	public void partialRequestTakesWhatThereIs(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 5, 0);
		supplier.setFlag(true);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> supplier.items().set(0, key(Items.IRON_INGOT), 37))
				.thenWaitUntil(() -> onTheWay(helper, supplier, 4))
				.thenExecute(() -> check(helper, !supplier.failed(), "a part was accepted, and the round failed"))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 4))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 5))
				.thenSucceed();
	}

	/** Saved and loaded with the six it asked for still to come, the supplier asks for nothing else. */
	@GameTest(maxTicks = 700)
	public void supplierDoesNotAskAgainAfterAReload(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 64, 4);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> supplier.items().set(0, key(Items.IRON_INGOT), 10))
				.thenWaitUntil(() -> onTheWay(helper, supplier, 6))
				.thenExecute(() -> onTheWay(helper, reload(helper).logic(SupplierLogic.class), 6))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 10)).thenIdle(2 * ROUND)
				.thenExecute(() -> {
					holds(helper, TARGET, Items.IRON_INGOT, 10);
					holds(helper, STOCK, Items.IRON_INGOT, 58);
				}).thenSucceed();
	}

	/**
	 * A blueprint of three cobblestones, one of them already in the builder, and two of glass: the two
	 * and the two come, and nothing else. The builder has no energy, so it uses none of them.
	 */
	@GameTest(maxTicks = 700)
	public void builderGetsTheBlocksItsBlueprintNeeds(GameTestHelper helper) {
		BuilderBlockEntity builder = builder(helper);
		builder.setItem(1, new ItemStack(Items.COBBLESTONE));
		BuilderSupplierLogic supplier = pipe(helper, SUPPLIER).logic(BuilderSupplierLogic.class);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenWaitUntil(() -> check(helper, builder.countItem(Items.COBBLESTONE) == 3 && builder.countItem(Items.GLASS) == 2, "the builder has "
						+ builder.countItem(Items.COBBLESTONE) + " and " + builder.countItem(Items.GLASS)))
				.thenIdle(ROUND).thenExecute(() -> {
					holds(helper, STOCK, Items.COBBLESTONE, 62);
					holds(helper, STOCK, Items.GLASS, 62);
					check(helper, supplier.onTheWay(key(Items.COBBLESTONE)) == 0, "still on the way: " + supplier.onTheWay(key(Items.COBBLESTONE)));
				}).thenSucceed();
	}

	/** Saved and loaded with everything still to come, the pipe asks for nothing twice. */
	@GameTest(maxTicks = 700)
	public void builderSupplierOnTheWaySurvivesSaveAndLoad(GameTestHelper helper) {
		BuilderBlockEntity builder = builder(helper);
		BuilderSupplierLogic supplier = pipe(helper, SUPPLIER).logic(BuilderSupplierLogic.class);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenWaitUntil(() -> check(helper, supplier.onTheWay(key(Items.COBBLESTONE)) == 3, "nothing was requested"))
				.thenExecute(() -> {
					BuilderSupplierLogic loaded = reload(helper).logic(BuilderSupplierLogic.class);
					check(helper, loaded.onTheWay(key(Items.COBBLESTONE)) == 3 && loaded.onTheWay(key(Items.GLASS)) == 2, "loaded with "
							+ loaded.onTheWay(key(Items.COBBLESTONE)) + " and " + loaded.onTheWay(key(Items.GLASS)) + " on the way");
				})
				.thenWaitUntil(() -> check(helper, builder.countItem(Items.COBBLESTONE) == 3 && builder.countItem(Items.GLASS) == 2, "not all came"))
				.thenIdle(ROUND).thenExecute(() -> {
					holds(helper, STOCK, Items.COBBLESTONE, 61);
					holds(helper, STOCK, Items.GLASS, 62);
				}).thenSucceed();
	}

	/**
	 * A builder with no energy beside a builder supplier, with a blueprint of three cobblestones and two
	 * of glass to build above it, and a provider with 64 of each.
	 */
	private static BuilderBlockEntity builder(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.BUILDER_SUPPLIER);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.COBBLESTONE, 64));
		chest(helper, STOCK).setItem(1, new ItemStack(Items.GLASS, 64));
		// Looking west, the builder turns nothing.
		helper.setBlock(TARGET, BuildCraftBlueprints.BUILDER.defaultBlockState().setValue(BuilderBlock.FACING, Direction.WEST));
		BuilderBlockEntity builder = helper.getBlockEntity(TARGET, BuilderBlockEntity.class);
		// The test world is creative, and there a builder needs nothing.
		builder.setCreativeOverride(false);
		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, 1, 5, 1);
		for (int y = 0; y < 5; y++) {
			blueprint.set(0, y, 0, BlueprintCell.of((y < 3 ? Blocks.COBBLESTONE : Blocks.GLASS).defaultBlockState()));
		}
		blueprint.setAnchor(0, -1, 0);
		blueprint.setName("supplied");
		BlueprintStore store = BlueprintStore.get(helper.getLevel().getServer());
		int number = store.store(blueprint).orElseThrow();
		ItemStack item = new ItemStack(BuildCraftBlueprints.BLUEPRINT);
		BlueprintItem.write(item, number, store.get(number).orElseThrow().name());
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, item);
		return builder;
	}

	/** A supplier between {@code there} iron ingots in its chest and {@code stock} in the provider's. */
	private static SupplierLogic supplier(GameTestHelper helper, int stock, int there) {
		line(helper, LogisticsPipeKind.SUPPLIER);
		helper.setBlock(TARGET, Blocks.CHEST);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, stock));
		chest(helper, TARGET).setItem(0, new ItemStack(Items.IRON_INGOT, there));
		return pipe(helper, SUPPLIER).logic(SupplierLogic.class);
	}

	/** The provider with its chest, plain pipes, and at the other end a pipe of {@code kind} with nothing beside it. */
	private static void line(GameTestHelper helper, LogisticsPipeKind kind) {
		helper.setBlock(STOCK, Blocks.CHEST);
		for (BlockPos pos = PROVIDER.east(); !pos.equals(SUPPLIER); pos = pos.east()) {
			helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		}
		helper.setBlock(PROVIDER, LogisticsBlocks.block(LogisticsPipeKind.PROVIDER));
		helper.setBlock(SUPPLIER, LogisticsBlocks.block(kind));
	}

	/** Provider and supplier reach each other. */
	private static void route(GameTestHelper helper) {
		for (BlockPos pos : List.of(PROVIDER, SUPPLIER)) {
			check(helper, pipe(helper, pos).host().joined(), "the pipe at " + pos + " is in no network");
		}
		LogisticsPipeBlockEntity provider = pipe(helper, PROVIDER);
		LogisticsPipeBlockEntity supplier = pipe(helper, SUPPLIER);
		check(helper, provider.net().reachable(provider.routerId(), supplier.routerId())
				&& supplier.net().reachable(supplier.routerId(), provider.routerId()), "no route");
	}

	private static void onTheWay(GameTestHelper helper, SupplierLogic supplier, int count) {
		check(helper, supplier.onTheWay(key(Items.IRON_INGOT)) == count, supplier.onTheWay(key(Items.IRON_INGOT)) + " on the way, not " + count);
	}

	private static void holds(GameTestHelper helper, BlockPos pos, Item item, int count) {
		int there = chest(helper, pos).countItem(item);
		check(helper, there == count, there + " of " + item + " in the chest at " + pos + ", not " + count);
	}

	private static ItemKey key(Item item) {
		return ItemKey.of(new ItemStack(item));
	}

	/** Saves the pipe that asks and puts a loaded copy in its place, as when its chunk goes and comes back. */
	private static LogisticsPipeBlockEntity reload(GameTestHelper helper) {
		LogisticsPipeBlockEntity old = pipe(helper, SUPPLIER);
		LogisticsPipeBlockEntity loaded = loaded(helper, old.saveWithFullMetadata(helper.getLevel().registryAccess()));
		helper.getLevel().removeBlockEntity(old.getBlockPos());
		helper.getLevel().setBlockEntity(loaded);
		return loaded;
	}

	/** A pipe like the one that asks with the data of {@code saved}, out of the level. */
	private static LogisticsPipeBlockEntity loaded(GameTestHelper helper, CompoundTag saved) {
		LogisticsPipeBlockEntity loaded = new LogisticsPipeBlockEntity(helper.absolutePos(SUPPLIER), helper.getBlockState(SUPPLIER));
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		return loaded;
	}
}
