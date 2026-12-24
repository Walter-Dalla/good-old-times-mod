package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.chest;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;
import static com.goodoldtimes.gametest.LogisticsTestKit.holds;
import static com.goodoldtimes.gametest.LogisticsTestKit.key;

import java.util.List;
import java.util.function.IntSupplier;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BlueprintCell;
import com.goodoldtimes.buildcraft.BlueprintItem;
import com.goodoldtimes.buildcraft.BlueprintStore;
import com.goodoldtimes.buildcraft.BuildCraftBlueprints;
import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.BuildCraftFactoryMachines;
import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.BuilderBlock;
import com.goodoldtimes.buildcraft.BuilderBlockEntity;
import com.goodoldtimes.buildcraft.EngineBlockEntity;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.GateStatements;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.GenericPipeBlockEntity;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.RefineryBlockEntity;
import com.goodoldtimes.buildcraft.builders.Blueprint;
import com.goodoldtimes.buildcraft.energy.CombustionEngineRule;
import com.goodoldtimes.buildcraft.energy.EngineFuel;
import com.goodoldtimes.buildcraft.gate.GateKind;
import com.goodoldtimes.buildcraft.gate.Statements;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.goodoldtimes.forestry.BioGeneratorBlockEntity;
import com.goodoldtimes.forestry.ForestryEnergy;
import com.goodoldtimes.forestry.ForestryEngineBlock;
import com.goodoldtimes.forestry.ForestryEngineBlockEntity;
import com.goodoldtimes.forestry.ForestryEngineKind;
import com.goodoldtimes.forestry.ForestryGenerator;
import com.goodoldtimes.forestry.ForestryWorkshop;
import com.goodoldtimes.forestry.MoistenerBlockEntity;
import com.goodoldtimes.forestry.energy.BiogasEngineRule;
import com.goodoldtimes.forestry.factory.MoistenerRule;
import com.goodoldtimes.logisticspipes.BasicLogic;
import com.goodoldtimes.logisticspipes.BuilderSupplierLogic;
import com.goodoldtimes.logisticspipes.CraftingLogic;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.LiquidSupplierLogic;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsGates;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.LogisticsSupplying;
import com.goodoldtimes.logisticspipes.RequestService;
import com.goodoldtimes.logisticspipes.StockMenu;
import com.goodoldtimes.logisticspipes.SupplierLogic;
import com.goodoldtimes.logisticspipes.routing.TransportMode;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ExtractionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Logistics Pipes: the supplier pipes. */
public class LogisticsSupplyGameTests {
	/** A line of pipes: the provider at one end, the pipe that asks at the other, plain pipes between. */
	private static final BlockPos PROVIDER = new BlockPos(1, 2, 3);
	private static final BlockPos STOCK = PROVIDER.west();
	/** The pipe of the line a test may turn into a basic one, with a chest above it. */
	private static final BlockPos SINK = PROVIDER.east(2);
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

	/** Six wanted and on the way; then ten: only the four that make the difference are requested. */
	@GameTest(maxTicks = 700)
	public void supplierCountsWhatIsOnTheWay(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 64, 0);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> supplier.items().set(0, key(Items.IRON_INGOT), 6))
				.thenWaitUntil(() -> onTheWay(helper, supplier, 6))
				// A loaded pipe starts a round 20 ticks later, with the six still coming.
				.thenExecute(() -> reload(helper).logic(SupplierLogic.class).items().set(0, key(Items.IRON_INGOT), 10))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 10)).thenIdle(2 * ROUND)
				.thenExecute(() -> {
					holds(helper, TARGET, Items.IRON_INGOT, 10);
					holds(helper, STOCK, Items.IRON_INGOT, 54);
				}).thenSucceed();
	}

	/** Ten wanted, five in the network, only whole requests: nothing moves, and the round failed. */
	@GameTest(maxTicks = 400)
	public void withoutPartialNothingComesWhenStockIsShort(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 5, 0);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> supplier.items().set(0, key(Items.IRON_INGOT), 10))
				.thenWaitUntil(() -> check(helper, supplier.failed(), "no request was refused"))
				.thenExecuteFor(ROUND, () -> onTheWay(helper, supplier, 0))
				.thenExecute(() -> holds(helper, STOCK, Items.IRON_INGOT, 5)).thenSucceed();
	}

	/** An engine that runs on redstone alone takes no item: nothing is requested for it, and nothing fails. */
	@GameTest(maxTicks = 400)
	public void redstoneEngineIsNeverSupplied(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 64, 0);
		helper.setBlock(TARGET, BuildCraftEnergy.block(EngineKind.REDSTONE));
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> {
					supplier.items().set(0, key(Items.IRON_INGOT), 10);
					supplier.items().set(1, key(Items.DIAMOND), 1);
				})
				.thenExecuteFor(2 * ROUND, () -> {
					onTheWay(helper, supplier, 0);
					check(helper, !supplier.failed(), "a request was refused");
				})
				.thenExecute(() -> holds(helper, STOCK, Items.IRON_INGOT, 64)).thenSucceed();
	}

	@GameTest(maxTicks = 700)
	public void supplierAsksAgainForWhatTheProviderGaveUp(GameTestHelper helper) {
		providerGivesUp(helper, false);
	}

	@GameTest(maxTicks = 700)
	public void supplierAsksAgainForWhatTheProviderGaveUpAfterALoad(GameTestHelper helper) {
		providerGivesUp(helper, true);
	}

	/**
	 * The chest is emptied in the tick the twenty are ordered: the provider gives the order up, the
	 * supplier counts nothing on the way, and asks again once the chest is full.
	 *
	 * @param load whether both pipes are saved and loaded before the provider looks for the items
	 */
	private static void providerGivesUp(GameTestHelper helper, boolean load) {
		supplier(helper, 20, 0).items().set(0, key(Items.IRON_INGOT), 20);
		helper.startSequence()
				.thenWaitUntil(() -> {
					int coming = supplier(helper).onTheWay(key(Items.IRON_INGOT));
					check(helper, coming == 20, coming + " on the way, not 20");
				})
				.thenExecute(() -> {
					chest(helper, STOCK).clearContent();
					if (load) {
						reload(helper, PROVIDER);
						reload(helper);
						onTheWay(helper, supplier(helper), 20);
					}
				})
				.thenWaitUntil(() -> {
					ListTag orders = pipe(helper, PROVIDER).saveWithFullMetadata(helper.getLevel().registryAccess())
							.getCompoundOrEmpty("logic").getListOrEmpty("orders");
					check(helper, orders.isEmpty(), "the provider still owes " + orders);
				})
				.thenExecute(() -> {
					// One may have left before the chest was emptied, and still comes.
					int coming = supplier(helper).onTheWay(key(Items.IRON_INGOT));
					check(helper, coming <= 1, coming + " on the way after the order was given up");
					chest(helper, STOCK).setItem(0, new ItemStack(Items.IRON_INGOT, 64));
				})
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 20)).thenIdle(2 * ROUND)
				.thenExecute(() -> {
					holds(helper, TARGET, Items.IRON_INGOT, 20);
					onTheWay(helper, supplier(helper), 0);
				}).thenSucceed();
	}

	/** A crafter with no machine beside it gives up what a supplier ordered: that is on the way no more. */
	@GameTest(maxTicks = 300)
	public void supplierForgetsWhatTheCrafterGaveUp(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 1, 0);
		helper.setBlock(SINK, LogisticsBlocks.block(LogisticsPipeKind.CRAFTING));
		CraftingLogic crafter = pipe(helper, SINK).logic(CraftingLogic.class);
		crafter.slots().set(CraftingLogic.RESULT_SLOT, key(Items.IRON_INGOT), 1);
		chest(helper, STOCK).clearContent();
		helper.startSequence().thenWaitUntil(() -> route(helper, SINK, SUPPLIER))
				.thenExecute(() -> supplier.items().set(0, key(Items.IRON_INGOT), 5))
				.thenWaitUntil(() -> onTheWay(helper, supplier, 5))
				.thenExecute(() -> crafter.slots().set(CraftingLogic.RESULT_SLOT, null, 0))
				.thenWaitUntil(() -> onTheWay(helper, supplier, 0)).thenSucceed();
	}

	/** The line breaks with six on the way: a pipe that takes anything gets them, and once it is mended the supplier asks again. */
	@GameTest(maxTicks = 900)
	public void supplierAsksAgainForWhatWentElsewhere(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 64, 0);
		lostOnTheRoute(helper, true, 6, () -> supplier.items().set(0, key(Items.IRON_INGOT), 6),
				() -> supplier.onTheWay(key(Items.IRON_INGOT)), () -> chest(helper, TARGET).countItem(Items.IRON_INGOT));
	}

	/** As above with nobody to take them: the six fall. */
	@GameTest(maxTicks = 900)
	public void supplierAsksAgainForWhatFell(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 64, 0);
		lostOnTheRoute(helper, false, 6, () -> supplier.items().set(0, key(Items.IRON_INGOT), 6),
				() -> supplier.onTheWay(key(Items.IRON_INGOT)), () -> chest(helper, TARGET).countItem(Items.IRON_INGOT));
	}

	/** Three rounds, in place of the five minutes, and still long after an item sent takes to come. */
	private static final int FORGET = 3 * ROUND;

	/** An item falls out of a broken plain pipe, which tells nobody: it stays on the way until the wait is over, and then the supplier asks again. */
	@GameTest(maxTicks = 1200)
	public void supplierForgetsALostOrderAfterFiveMinutes(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 64, 0);
		supplier.setForgetAfterForTest(FORGET);
		lostInABrokenPipe(helper, supplier, 1)
				.thenIdle(2 * ROUND)
				.thenExecute(() -> {
					onTheWay(helper, supplier, 1);
					holds(helper, TARGET, Items.IRON_INGOT, 0);
				})
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 1)).thenIdle(ROUND)
				.thenExecute(() -> {
					int sent = 64 - count(chest(helper, STOCK));
					int came = count(chest(helper, TARGET));
					check(helper, sent == came + fallen(helper), sent + " left the chest, " + came + " came, " + fallen(helper) + " fell");
					onTheWay(helper, supplier, 0);
				}).thenSucceed();
	}

	/**
	 * Saved and loaded in the middle of the wait, the supplier waits only for the rest, one tick of the
	 * world for each. Nothing is left to send, so what it forgets it cannot ask for again.
	 */
	@GameTest(maxTicks = 1200)
	public void supplierGoesOnWaitingAfterALoad(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 64, 0);
		int[] waited = new int[1];
		long[] loadedAt = new long[1];
		lostInABrokenPipe(helper, supplier, 1)
				.thenExecute(() -> chest(helper, STOCK).clearContent())
				.thenIdle(ROUND)
				.thenExecute(() -> {
					waited[0] = sinceArrival(helper, pipe(helper, SUPPLIER));
					check(helper, waited[0] >= ROUND && waited[0] < FORGET, "waited " + waited[0] + " ticks before the save");
					LogisticsPipeBlockEntity loaded = reload(helper);
					loaded.logic(SupplierLogic.class).setForgetAfterForTest(FORGET);
					loadedAt[0] = helper.getLevel().getGameTime();
					onTheWay(helper, supplier(helper), 1);
					check(helper, sinceArrival(helper, loaded) == waited[0], "loaded with " + sinceArrival(helper, loaded) + " ticks, not " + waited[0]);
				})
				.thenWaitUntil(() -> onTheWay(helper, supplier(helper), 0))
				.thenExecute(() -> {
					long took = helper.getLevel().getGameTime() - loadedAt[0];
					int rest = FORGET - waited[0];
					// A loaded pipe runs its logic from its 21st tick on.
					check(helper, took >= rest && took <= rest + 25, "forgot " + took + " ticks after the load, with " + rest + " left to wait");
				}).thenSucceed();
	}

	/**
	 * Of two asked for one is lost; the other falls too, and is sent again in the middle of the wait.
	 * Its arrival starts the wait again for both: the lost one is forgotten a whole wait after it.
	 * Nothing is left to send, so what the supplier forgets it cannot ask for again.
	 */
	@GameTest(maxTicks = 1500)
	public void anArrivalStartsTheWaitForALostOrderAgain(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 64, 0);
		supplier.setForgetAfterForTest(FORGET);
		long[] arrivedAt = new long[1];
		lostInABrokenPipe(helper, supplier, 2)
				.thenExecute(() -> chest(helper, STOCK).clearContent())
				.thenIdle(ROUND)
				.thenExecute(() -> {
					int waited = sinceArrival(helper, pipe(helper, SUPPLIER));
					check(helper, waited >= ROUND && waited < FORGET, "waited " + waited + " ticks before the second one is sent");
					pipe(helper, PROVIDER).host().send(new ItemStack(Items.IRON_INGOT), Direction.WEST, pipe(helper, SUPPLIER).routerId(), TransportMode.ACTIVE);
				})
				.thenWaitUntil(() -> onTheWay(helper, supplier, 1))
				.thenExecute(() -> arrivedAt[0] = helper.getLevel().getGameTime())
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 1))
				.thenWaitUntil(() -> onTheWay(helper, supplier, 0))
				.thenExecute(() -> {
					long took = helper.getLevel().getGameTime() - arrivedAt[0];
					check(helper, Math.abs(took - FORGET) <= 2, "forgot the lost one " + took + " ticks after the other came, not " + FORGET);
					holds(helper, TARGET, Items.IRON_INGOT, 1);
				}).thenSucceed();
	}

	/** {@code count} ingots are asked for, and the plain pipe in the middle is broken and put back whenever it holds some, until all have fallen. */
	private static GameTestSequence lostInABrokenPipe(GameTestHelper helper, SupplierLogic supplier, int count) {
		BlockPos cut = PROVIDER.east(2);
		return helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> supplier.items().set(0, key(Items.IRON_INGOT), count))
				.thenWaitUntil(() -> {
					if (!helper.getBlockEntity(cut, ItemPipeBlockEntity.class).items().isEmpty()) {
						helper.setBlock(cut, Blocks.AIR);
						helper.setBlock(cut, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
					}
					check(helper, fallen(helper) == count, fallen(helper) + " fell out of the broken pipe, not " + count);
				})
				.thenExecute(() -> onTheWay(helper, supplier, count));
	}

	/** The items lying in the structure. */
	private static int fallen(GameTestHelper helper) {
		return helper.getEntities(EntityTypes.ITEM).stream().mapToInt(entity -> entity.getItem().getCount()).sum();
	}

	/** What the pipe saves of its wait; -1 when it saves none. */
	private static int sinceArrival(GameTestHelper helper, LogisticsPipeBlockEntity pipe) {
		return pipe.saveWithFullMetadata(helper.getLevel().registryAccess()).getCompoundOrEmpty("logic").getIntOr("sinceArrival", -1);
	}

	@GameTest(maxTicks = 900)
	public void builderSupplierAsksAgainForWhatWentElsewhere(GameTestHelper helper) {
		builderLosesOnTheRoute(helper, true);
	}

	@GameTest(maxTicks = 900)
	public void builderSupplierAsksAgainForWhatFell(GameTestHelper helper) {
		builderLosesOnTheRoute(helper, false);
	}

	private static void builderLosesOnTheRoute(GameTestHelper helper, boolean taken) {
		BuilderBlockEntity builder = builder(helper);
		BuilderSupplierLogic supplier = pipe(helper, SUPPLIER).logic(BuilderSupplierLogic.class);
		lostOnTheRoute(helper, taken, 5, () -> { },
				() -> supplier.onTheWay(key(Items.COBBLESTONE)) + supplier.onTheWay(key(Items.GLASS)),
				() -> builder.countItem(Items.COBBLESTONE) + builder.countItem(Items.GLASS));
	}

	/**
	 * Breaks the line after {@link #SINK} when the first of {@code count} items leaves the provider's
	 * chest, waits until all of them are elsewhere, mends it, and expects {@code count} others.
	 * <p>
	 * The pipes find the mended line in different ticks, up to 20 apart. When the round of requests
	 * falls between them, the pipe at SINK has no way on yet for the first items, which are lost too
	 * and asked for again: more than twice {@code count} may leave the chest, but never more than came
	 * and were lost.
	 *
	 * @param taken whether SINK takes them into its chest; otherwise they fall
	 * @param want  makes the pipe want them
	 */
	private static void lostOnTheRoute(GameTestHelper helper, boolean taken, int count, Runnable want, IntSupplier onTheWay, IntSupplier there) {
		BlockPos cut = SINK.east();
		helper.setBlock(SINK, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		if (taken) {
			helper.setBlock(SINK.above(), Blocks.CHEST);
			pipe(helper, SINK).logic(BasicLogic.class).setDefaultRoute(true);
		}
		IntSupplier elsewhere = () -> taken ? count(chest(helper, SINK.above()))
				: fallen(helper);
		int[] stock = new int[1];
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> {
					stock[0] = count(chest(helper, STOCK));
					want.run();
				})
				.thenWaitUntil(() -> check(helper, count(chest(helper, STOCK)) < stock[0], "nothing left the chest"))
				.thenExecute(() -> {
					check(helper, onTheWay.getAsInt() == count, onTheWay.getAsInt() + " on the way, not " + count);
					helper.setBlock(cut, Blocks.AIR);
				})
				.thenWaitUntil(() -> check(helper, elsewhere.getAsInt() == count, elsewhere.getAsInt() + " went elsewhere, not " + count))
				.thenExecute(() -> {
					check(helper, onTheWay.getAsInt() == 0, onTheWay.getAsInt() + " still on the way");
					check(helper, there.getAsInt() == 0, there.getAsInt() + " came through the broken line");
					helper.setBlock(cut, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
				})
				.thenWaitUntil(() -> check(helper, there.getAsInt() == count, there.getAsInt() + " came, not " + count))
				.thenExecute(() -> {
					int sent = stock[0] - count(chest(helper, STOCK));
					check(helper, sent == count + elsewhere.getAsInt() && onTheWay.getAsInt() == 0, sent + " left the chest, " + there.getAsInt() + " came, "
							+ elsewhere.getAsInt() + " went elsewhere, " + onTheWay.getAsInt() + " still on the way");
				})
				.thenSucceed();
	}

	/**
	 * Two providers with four barrels each, under a long trunk of plain pipes, send 512 single items to
	 * a supplier: where they have slowed down more than a pipe holds go through one pipe at a time.
	 * The trunk stands, every item comes, and the supplier counts each of them.
	 */
	@GameTest(maxTicks = 1500, skyAccess = true)
	public void twoProvidersDoNotBurstALongTrunk(GameTestHelper helper) {
		int perBarrel = 64;
		int wanted = 8 * perBarrel;
		BlockPos base = new BlockPos(3, 2, 3);
		BlockPos end = base.above(31);
		for (BlockPos provider : List.of(base, base.below())) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				helper.setBlock(provider.relative(side), Blocks.BARREL);
				barrel(helper, provider.relative(side)).setItem(0, new ItemStack(Items.IRON_INGOT, perBarrel));
			}
			helper.setBlock(provider, LogisticsBlocks.block(LogisticsPipeKind.PROVIDER));
		}
		for (BlockPos pos = base.above(); !pos.equals(end); pos = pos.above()) {
			helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		}
		helper.setBlock(end, LogisticsBlocks.block(LogisticsPipeKind.SUPPLIER));
		helper.setBlock(end.east(), Blocks.BARREL);
		SupplierLogic supplier = pipe(helper, end).logic(SupplierLogic.class);
		helper.startSequence()
				.thenWaitUntil(() -> {
					route(helper, end, base);
					route(helper, end, base.below());
				})
				.thenExecute(() -> {
					for (int slot = 0; slot < 8; slot++) {
						supplier.items().set(slot, key(Items.IRON_INGOT), perBarrel);
					}
				})
				.thenWaitUntil(() -> {
					int there = barrel(helper, end.east()).countItem(Items.IRON_INGOT);
					check(helper, there == wanted, there + " of " + wanted + " came");
				})
				.thenExecute(() -> {
					onTheWay(helper, supplier, 0);
					check(helper, pipe(helper, end).session().received() == wanted, "received " + pipe(helper, end).session());
					for (BlockPos pos = base.below(); !pos.equals(end.above()); pos = pos.above()) {
						helper.setBlock(pos, Blocks.AIR);
					}
					helper.setBlock(end.east(), Blocks.AIR);
				}).thenSucceed();
	}

	private static Container barrel(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, BarrelBlockEntity.class);
	}

	private static int count(Container container) {
		int count = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			count += container.getItem(slot).getCount();
		}
		return count;
	}

	/** The list, its switch and what is on the way come back; an entry on the way with no item or no count is left out. */
	@GameTest
	public void supplierSettingsSurviveSaveAndLoad(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 64, 0);
		check(helper, !supplier.flag(), "a new supplier asks for parts");
		supplier.items().set(2, key(Items.IRON_INGOT), 100);
		supplier.setFlag(true);
		CompoundTag saved = pipe(helper, SUPPLIER).saveWithFullMetadata(helper.getLevel().registryAccess());
		CompoundTag logic = saved.getCompoundOrEmpty("logic");
		check(helper, logic.getListOrEmpty("onTheWay").isEmpty(), "something is on the way: " + logic);
		ListTag onTheWay = new ListTag();
		onTheWay.add(onTheWay("minecraft:iron_ingot", 7));
		onTheWay.add(onTheWay("minecraft:diamond", 0));
		onTheWay.add(onTheWay("good-old-times:no_such_item", 3));
		logic.put("onTheWay", onTheWay);

		SupplierLogic loaded = loaded(helper, saved).logic(SupplierLogic.class);
		check(helper, loaded.flag() && loaded.items().get(2) != null && loaded.items().get(2).count() == 100, "loaded " + loaded.flag() + ", " + loaded.items().keys());
		onTheWay(helper, loaded, 7);
		check(helper, sinceArrival(helper, loaded(helper, saved)) == 0, "a save from before the wait was counted starts it at " + sinceArrival(helper, loaded(helper, saved)));
		LogisticsPipeBlockEntity again = loaded(helper, saved);
		CompoundTag kept = again.saveWithFullMetadata(helper.getLevel().registryAccess()).getCompoundOrEmpty("logic");
		check(helper, kept.getListOrEmpty("onTheWay").size() == 1, "kept " + kept.getListOrEmpty("onTheWay"));

		logic.remove("onTheWay");
		logic.remove("partial");
		SupplierLogic bare = loaded(helper, saved).logic(SupplierLogic.class);
		onTheWay(helper, bare, 0);
		check(helper, !bare.flag(), "with no key it asks for parts");
		helper.succeed();
	}

	/** Taken off the list, an item keeps its count while the world runs; a load forgets it, and the item listed again is requested whole. */
	@GameTest(maxTicks = 300)
	public void loadForgetsWhatIsOnTheWayOfAnUnlistedItem(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 64, 0);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> supplier.items().set(0, key(Items.IRON_INGOT), 6))
				.thenWaitUntil(() -> onTheWay(helper, supplier, 6))
				.thenExecute(() -> {
					supplier.items().set(0, key(Items.DIAMOND), 1);
					onTheWay(helper, supplier, 6);
					CompoundTag saved = pipe(helper, SUPPLIER).saveWithFullMetadata(helper.getLevel().registryAccess());
					onTheWay(helper, loaded(helper, saved).logic(SupplierLogic.class), 0);
				}).thenSucceed();
	}

	private static CompoundTag onTheWay(String item, int count) {
		CompoundTag stack = new CompoundTag();
		stack.putString("id", item);
		stack.putInt("count", 1);
		CompoundTag entry = new CompoundTag();
		entry.put("item", stack);
		entry.putInt("count", count);
		return entry;
	}

	/** The wrench opens the list, whose button allows parts; nothing is requested until the player closes it. */
	@GameTest(maxTicks = 700)
	public void supplierAsksNothingWhileItsScreenIsOpen(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 64, 0);
		ServerPlayer[] player = new ServerPlayer[1];
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> {
					player[0] = helper.makeMockServerPlayerInLevel();
					player[0].setPos(Vec3.atCenterOf(helper.absolutePos(SUPPLIER.above())));
					player[0].setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
					helper.useBlock(SUPPLIER, player[0]);
					check(helper, player[0].containerMenu instanceof StockMenu menu && menu.variant() == StockMenu.Variant.SUPPLIER
							&& menu.getType() == LogisticsSupplying.SUPPLIER_MENU, "the wrench opened " + player[0].containerMenu);
					check(helper, player[0].containerMenu.clickMenuButton(player[0], StockMenu.BUTTON_FLAG) && supplier.flag(), "the button did nothing");
					supplier.items().set(0, key(Items.IRON_INGOT), 2);
				})
				.thenExecuteFor(2 * ROUND, () -> {
					check(helper, player[0].containerMenu instanceof StockMenu, "the screen closed by itself");
					onTheWay(helper, supplier, 0);
				})
				.thenExecute(() -> player[0].closeContainer())
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 2)).thenSucceed();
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

	/** Two buckets of water wanted: the tank gets two, the two empty buckets go to the pipe that takes anything, and the third stays. */
	@GameTest(maxTicks = 800)
	public void waterBucketIsEmptiedIntoTheTankAndTheBucketLeaves(GameTestHelper helper) {
		MoistenerBlockEntity machine = moistener(helper, Items.WATER_BUCKET, 3);
		helper.setBlock(SINK.above(), Blocks.CHEST);
		helper.setBlock(SINK, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		pipe(helper, SINK).logic(BasicLogic.class).setDefaultRoute(true);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> liquid(helper).items().set(0, key(Items.WATER_BUCKET), 2))
				.thenWaitUntil(() -> holds(helper, SINK.above(), Items.BUCKET, 2)).thenIdle(2 * ROUND)
				.thenExecute(() -> {
					check(helper, machine.rule().tank().amount() == 2000, "the tank holds " + machine.rule().tank().amount());
					check(helper, machine.isEmpty(), "a bucket went into the machine's slots");
					holds(helper, STOCK, Items.WATER_BUCKET, 1);
					holds(helper, SINK.above(), Items.BUCKET, 2);
					check(helper, liquid(helper).onTheWay(key(Items.WATER_BUCKET)) == 0, "still on the way");
				}).thenSucceed();
	}

	/** A can of water fills one bucket of the tank and is used up, though its fluid storage would give the empty can back. */
	@GameTest(maxTicks = 600)
	public void canIsEmptiedIntoTheTankAndNoContainerLeaves(GameTestHelper helper) {
		checkUsedUp(helper, item("forestry_can_water"));
	}

	/** So is a water cell: no empty cell goes back to the network. */
	@GameTest(maxTicks = 600)
	public void cellIsEmptiedIntoTheTankAndNoContainerLeaves(GameTestHelper helper) {
		checkUsedUp(helper, item("water_cell"));
	}

	private static void checkUsedUp(GameTestHelper helper, Item can) {
		MoistenerBlockEntity machine = moistener(helper, can, 1);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> liquid(helper).items().set(0, key(can), 1))
				.thenWaitUntil(() -> check(helper, machine.rule().tank().amount() == 1000, "the tank holds " + machine.rule().tank().amount()))
				.thenExecuteFor(80, () -> {
					check(helper, machine.isEmpty() && pipe(helper, SUPPLIER).items().isEmpty() && pipe(helper, SUPPLIER).waiting().isEmpty(), "something is left of " + can);
					check(helper, helper.getEntities(EntityTypes.ITEM).isEmpty(), "something fell: " + helper.getEntities(EntityTypes.ITEM));
				}).thenSucceed();
	}

	/** Of three cans, the tank with room for one takes one; the stack goes on with the other two. */
	@GameTest
	public void onlyTheContainersThatFitWholeAreEmptied(GameTestHelper helper) {
		Item can = item("forestry_can_water");
		MoistenerBlockEntity machine = moistener(helper, can, 1);
		machine.rule().tank().fill("minecraft:water", 8500, true);
		TravelingItem<ItemStack> cans = new TravelingItem<>(new ItemStack(can, 3), 0.1F, 1);
		check(helper, !liquid(helper).takes(cans, Direction.EAST), "the three were taken");
		check(helper, cans.stack().getCount() == 2 && machine.rule().tank().amount() == 9500, cans.stack() + " left, the tank holds " + machine.rule().tank().amount());
		check(helper, !liquid(helper).takes(new TravelingItem<>(new ItemStack(Items.IRON_INGOT), 0.1F, 1), Direction.EAST), "an ingot was taken");
		helper.succeed();
	}

	/** A bucket that does not fit in the full tank stays filled and goes into the machine's slot. */
	@GameTest(maxTicks = 400)
	public void fullTankLeavesTheBucketFilled(GameTestHelper helper) {
		MoistenerBlockEntity machine = moistener(helper, Items.WATER_BUCKET, 1);
		machine.rule().tank().fill("minecraft:water", MoistenerRule.TANK_CAPACITY, true);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> check(helper, request(helper, Items.WATER_BUCKET, 1), "refused"))
				.thenWaitUntil(() -> check(helper, machine.getItem(MoistenerRule.PRODUCT_SLOT).is(Items.WATER_BUCKET), "the slot holds "
						+ machine.getItem(MoistenerRule.PRODUCT_SLOT)))
				.thenExecute(() -> check(helper, machine.rule().tank().amount() == MoistenerRule.TANK_CAPACITY && helper.getEntities(EntityTypes.ITEM).isEmpty(),
						"the tank holds " + machine.rule().tank().amount()))
				.thenSucceed();
	}

	/** Only containers of a whole bucket enter the list; a refused item leaves the slot as it was, also after a load. */
	@GameTest
	public void liquidSupplierRefusesAnEmptyBucketAsGhost(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.LIQUID_SUPPLIER);
		LiquidSupplierLogic supplier = liquid(helper);
		ItemStack bottle = PotionContents.createItemStack(Items.POTION, Potions.WATER);
		for (ItemStack refused : List.of(new ItemStack(Items.BUCKET), new ItemStack(Items.IRON_INGOT), bottle)) {
			supplier.items().set(0, ItemKey.of(refused), 1);
			check(helper, supplier.items().get(0) == null, refused + " was accepted");
		}
		for (Item filled : List.of(Items.WATER_BUCKET, Items.LAVA_BUCKET, item("oil_bucket"), item("fuel_bucket"), item("forestry_can_water"))) {
			supplier.items().set(0, key(filled), 3);
			check(helper, supplier.items().count(key(filled)) == 3, filled + " was refused");
		}
		supplier.items().set(0, key(Items.WATER_BUCKET), 3);
		LiquidSupplierLogic loaded = loaded(helper, pipe(helper, SUPPLIER).saveWithFullMetadata(helper.getLevel().registryAccess())).logic(LiquidSupplierLogic.class);
		loaded.items().set(0, key(Items.BUCKET), 1);
		check(helper, loaded.items().count(key(Items.WATER_BUCKET)) == 3, "the slot shows " + loaded.items().get(0));
		helper.succeed();
	}

	/** A container that shows a bucket of water and gives half of it; only this test uses the item. */
	private static final class ShortContainer implements ExtractionOnlyStorage<FluidVariant>, SingleSlotStorage<FluidVariant> {
		static final Item ITEM = Items.DRAGON_BREATH;

		static {
			FluidStorage.combinedItemApiProvider(ITEM).register(context -> new ShortContainer());
		}

		@Override
		public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			return Math.min(maxAmount, FluidConstants.BUCKET / 2);
		}

		@Override
		public boolean isResourceBlank() {
			return false;
		}

		@Override
		public FluidVariant getResource() {
			return FluidVariant.of(Fluids.WATER);
		}

		@Override
		public long getAmount() {
			return FluidConstants.BUCKET;
		}

		@Override
		public long getCapacity() {
			return FluidConstants.BUCKET;
		}
	}

	/** What does not give all it shows is not emptied: the tank gets nothing and the item goes on. */
	@GameTest
	public void containerThatGivesLessThanItShowsIsNotPoured(GameTestHelper helper) {
		MoistenerBlockEntity machine = moistener(helper, Items.WATER_BUCKET, 1);
		TravelingItem<ItemStack> item = new TravelingItem<>(new ItemStack(ShortContainer.ITEM), 0.1F, 1);
		check(helper, !liquid(helper).takes(item, Direction.EAST) && item.stack().getCount() == 1, "the container was taken");
		check(helper, machine.rule().tank().amount() == 0, "the tank holds " + machine.rule().tank().amount());
		helper.succeed();
	}

	/** An item pipe does not join BuildCraft's tank, which has no slots: the pipe has no arm to it and asks for nothing. */
	@GameTest(maxTicks = 400)
	public void plainTankBesideTheLiquidSupplierIsIgnored(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.LIQUID_SUPPLIER);
		chest(helper, STOCK).setItem(0, new ItemStack(Items.WATER_BUCKET));
		helper.setBlock(TARGET, BuildCraftFactoryMachines.TANK);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> {
					check(helper, !helper.getBlockState(SUPPLIER).getValue(GenericPipeBlock.CONNECTED.get(Direction.EAST)), "the pipe has an arm to the tank");
					liquid(helper).items().set(0, key(Items.WATER_BUCKET), 1);
				})
				.thenExecuteFor(ROUND, () -> check(helper, liquid(helper).onTheWay(key(Items.WATER_BUCKET)) == 0, "a bucket was requested"))
				.thenExecute(() -> holds(helper, STOCK, Items.WATER_BUCKET, 1)).thenSucceed();
	}

	/** Three cans on the way are there after a load; each that is lost or comes lowers the count, never below 0. */
	@GameTest(maxTicks = 700)
	public void liquidSupplierOnTheWaySurvivesSaveAndLoad(GameTestHelper helper) {
		Item can = item("forestry_can_water");
		MoistenerBlockEntity machine = moistener(helper, can, 10);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> liquid(helper).items().set(0, key(can), 3))
				.thenWaitUntil(() -> check(helper, liquid(helper).onTheWay(key(can)) == 3, "nothing was requested"))
				.thenExecute(() -> {
					CompoundTag saved = pipe(helper, SUPPLIER).saveWithFullMetadata(helper.getLevel().registryAccess());
					LiquidSupplierLogic apart = loaded(helper, saved).logic(LiquidSupplierLogic.class);
					apart.lost(new ItemStack(can, 2));
					check(helper, apart.onTheWay(key(can)) == 1, "two lost of three leave " + apart.onTheWay(key(can)));
					apart.lost(new ItemStack(can, 2));
					check(helper, apart.onTheWay(key(can)) == 0, "the count is " + apart.onTheWay(key(can)));
					LiquidSupplierLogic loaded = reload(helper).logic(LiquidSupplierLogic.class);
					check(helper, loaded.onTheWay(key(can)) == 3 && loaded.items().count(key(can)) == 3, "loaded with " + loaded.onTheWay(key(can)));
				})
				.thenWaitUntil(() -> check(helper, machine.rule().tank().amount() == 3000, "the tank holds " + machine.rule().tank().amount()))
				.thenIdle(2 * ROUND).thenExecute(() -> {
					check(helper, machine.rule().tank().amount() == 3000 && liquid(helper).onTheWay(key(can)) == 0, "more came: " + machine.rule().tank().amount());
					holds(helper, STOCK, can, 7);
				}).thenSucceed();
	}

	/**
	 * The bio generator shows nothing of its tank from outside: the pipe still stops at the three cans
	 * the player wants. The generator burns half a unit a tick, far from the bucket that would be missing.
	 */
	@GameTest(maxTicks = 700)
	public void bioGeneratorIsFilledUpToWhatIsWanted(GameTestHelper helper) {
		Item can = item("forestry_can_biofuel");
		line(helper, LogisticsPipeKind.LIQUID_SUPPLIER);
		chest(helper, STOCK).setItem(0, new ItemStack(can, 10));
		helper.setBlock(TARGET, ForestryGenerator.BLOCK);
		BioGeneratorBlockEntity generator = helper.getBlockEntity(TARGET, BioGeneratorBlockEntity.class);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> liquid(helper).items().set(0, key(can), 3))
				.thenWaitUntil(() -> check(helper, liquid(helper).onTheWay(key(can)) == 3, "nothing was requested"))
				.thenWaitUntil(() -> check(helper, liquid(helper).onTheWay(key(can)) == 0, "still on the way"))
				.thenIdle(3 * ROUND).thenExecute(() -> {
					holds(helper, STOCK, can, 7);
					int units = generator.rule().tank().amount();
					check(helper, units > 2000 && units < 3000, "the tank holds " + units);
				}).thenSucceed();
	}

	/** The combustion engine shows nothing of its tanks from outside: the fuel in it is counted all the same. */
	@GameTest(maxTicks = 700)
	public void liquidSupplierReadsTheCombustionEngine(GameTestHelper helper) {
		helper.setBlock(TARGET, BuildCraftEnergy.block(EngineKind.COMBUSTION));
		CombustionEngineRule engine = (CombustionEngineRule) helper.getBlockEntity(TARGET, EngineBlockEntity.class).rule();
		engine.fillFuel(EngineFuel.FUEL, CombustionEngineRule.BUCKET, true);
		engineGetsWhatIsMissing(helper, item("forestry_can_fuel"), engine::fuelQty);
	}

	/** The biogas engine shows nothing of its tanks either, and the biomass in it is counted too. */
	@GameTest(maxTicks = 700)
	public void liquidSupplierReadsTheBiogasEngine(GameTestHelper helper) {
		// The face an engine points to has no tank, and a placed one points west, at the pipe.
		helper.setBlock(TARGET, ForestryEnergy.block(ForestryEngineKind.BIOGAS).defaultBlockState().setValue(ForestryEngineBlock.FACING, Direction.UP));
		BiogasEngineRule engine = (BiogasEngineRule) helper.getBlockEntity(TARGET, ForestryEngineBlockEntity.class).rule();
		engine.fill("good-old-times:biomass", 1000, true);
		engineGetsWhatIsMissing(helper, item("forestry_can_biomass"), () -> engine.fuelTank().amount());
	}

	/**
	 * Three cans wanted in the engine at TARGET, which holds one and, with no redstone, burns nothing:
	 * two are requested, and none once the engine holds the three.
	 *
	 * @param held the units in its fuel tank
	 */
	private static void engineGetsWhatIsMissing(GameTestHelper helper, Item can, IntSupplier held) {
		line(helper, LogisticsPipeKind.LIQUID_SUPPLIER);
		chest(helper, STOCK).setItem(0, new ItemStack(can, 10));
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> {
					check(helper, held.getAsInt() == 1000, "the engine starts with " + held.getAsInt());
					liquid(helper).items().set(0, key(can), 3);
				})
				.thenWaitUntil(() -> check(helper, liquid(helper).onTheWay(key(can)) > 0, "nothing was requested"))
				.thenExecute(() -> check(helper, liquid(helper).onTheWay(key(can)) == 2, liquid(helper).onTheWay(key(can)) + " were requested, not 2"))
				.thenWaitUntil(() -> check(helper, held.getAsInt() == 3000, "the engine holds " + held.getAsInt()))
				.thenExecuteFor(2 * ROUND, () -> check(helper, liquid(helper).onTheWay(key(can)) == 0, "more was requested"))
				.thenExecute(() -> {
					check(helper, held.getAsInt() == 3000, "the engine holds " + held.getAsInt());
					holds(helper, STOCK, can, 8);
				}).thenSucceed();
	}

	/** The refinery shows its result alone: the oil in its inputs is counted all the same. */
	@GameTest(maxTicks = 700)
	public void refineryInputsAreCounted(GameTestHelper helper) {
		Item can = item("forestry_can_oil");
		line(helper, LogisticsPipeKind.LIQUID_SUPPLIER);
		chest(helper, STOCK).setItem(0, new ItemStack(can, 10));
		helper.setBlock(TARGET, BuildCraftFactoryMachines.REFINERY);
		RefineryBlockEntity refinery = helper.getBlockEntity(TARGET, RefineryBlockEntity.class);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> liquid(helper).items().set(0, key(can), 2))
				.thenWaitUntil(() -> check(helper, refinery.amount(0) + refinery.amount(1) == 2000, "the refinery holds " + refinery.amount(0)))
				.thenIdle(2 * ROUND).thenExecute(() -> {
					holds(helper, STOCK, can, 8);
					check(helper, refinery.amount(0) + refinery.amount(1) == 2000, "the refinery holds " + refinery.amount(0));
				}).thenSucceed();
	}

	/** A liquid supplier beside an empty moistener, whose tank takes any liquid, and {@code count} of an item in the provider's chest. */
	private static MoistenerBlockEntity moistener(GameTestHelper helper, Item item, int count) {
		line(helper, LogisticsPipeKind.LIQUID_SUPPLIER);
		int perSlot = new ItemStack(item).getMaxStackSize();
		for (int slot = 0; slot * perSlot < count; slot++) {
			chest(helper, STOCK).setItem(slot, new ItemStack(item, Math.min(perSlot, count - slot * perSlot)));
		}
		helper.setBlock(TARGET, ForestryWorkshop.MOISTENER);
		return helper.getBlockEntity(TARGET, MoistenerBlockEntity.class);
	}

	private static LiquidSupplierLogic liquid(GameTestHelper helper) {
		return pipe(helper, SUPPLIER).logic(LiquidSupplierLogic.class);
	}

	private static Item item(String path) {
		return BuiltInRegistries.ITEM.getValue(GoodOldTimes.id(path));
	}

	/** The gate of a supplier offers the failed trigger and the action that switches the pipe off. */
	@GameTest
	public void gateOnASupplierOffersTheFailedTrigger(GameTestHelper helper) {
		helper.setBlock(SUPPLIER, LogisticsBlocks.block(LogisticsPipeKind.SUPPLIER));
		check(helper, GateStatements.offeredTriggers(helper.getLevel(), helper.absolutePos(SUPPLIER)).isEmpty(), "a pipe with no gate offers triggers");
		pipe(helper, SUPPLIER).gate().setKind(GateKind.SINGLE);
		List<Statements.Trigger> triggers = GateStatements.offeredTriggers(helper.getLevel(), helper.absolutePos(SUPPLIER));
		List<Statements.Action> actions = GateStatements.offeredActions(helper.getLevel(), helper.absolutePos(SUPPLIER));
		check(helper, triggers.contains(LogisticsGates.SUPPLIER_FAILED) && actions.contains(LogisticsGates.DISABLE_PIPE), "offered " + triggers + " and " + actions);
		helper.succeed();
	}

	/** The gate of any other logistics pipe offers the action alone, the other two suppliers included; one of BuildCraft's, neither. */
	@GameTest
	public void gateOnABasicPipeOffersNoFailedTrigger(GameTestHelper helper) {
		for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
			if (kind != LogisticsPipeKind.SUPPLIER) {
				helper.setBlock(SUPPLIER, Blocks.AIR);
				helper.setBlock(SUPPLIER, LogisticsBlocks.block(kind));
				pipe(helper, SUPPLIER).gate().setKind(GateKind.SINGLE);
				check(helper, !GateStatements.pipeTriggers(pipe(helper, SUPPLIER)).contains(LogisticsGates.SUPPLIER_FAILED), kind + " offers the trigger");
				check(helper, GateStatements.pipeActions(pipe(helper, SUPPLIER)).contains(LogisticsGates.DISABLE_PIPE), kind + " does not offer the action");
			}
		}
		helper.setBlock(SINK, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		GenericPipeBlockEntity plain = helper.getBlockEntity(SINK, GenericPipeBlockEntity.class);
		plain.gate().setKind(GateKind.SINGLE);
		check(helper, GateStatements.pipeActions(plain).equals(List.of(Statements.REDSTONE)), "a plain pipe offers " + GateStatements.pipeActions(plain));
		helper.succeed();
	}

	/** Off before any refusal, on after a round with one, off again after the round that gets its items. */
	@GameTest(maxTicks = 700)
	public void failedTriggerFollowsTheLastRound(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 5, 0);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> {
					failed(helper, false);
					supplier.items().set(0, key(Items.IRON_INGOT), 10);
				})
				.thenWaitUntil(() -> failed(helper, true))
				.thenExecute(() -> chest(helper, STOCK).setItem(1, new ItemStack(Items.IRON_INGOT, 5)))
				.thenWaitUntil(() -> failed(helper, false))
				.thenExecute(() -> onTheWay(helper, supplier, 10)).thenSucceed();
	}

	private static void failed(GameTestHelper helper, boolean expected) {
		check(helper, GateStatements.active(pipe(helper, SUPPLIER), LogisticsGates.SUPPLIER_FAILED, ItemStack.EMPTY) == expected, "the trigger is not " + expected);
	}

	/** Without its gate the pipe is on again, and an item sent in reaches its chest. */
	@GameTest(maxTicks = 400)
	public void removingTheGateEnablesThePipeAgain(GameTestHelper helper) {
		sinkWithGate(helper);
		helper.startSequence().thenWaitUntil(() -> route(helper)).thenExecute(() -> disableByGate(helper))
				.thenWaitUntil(() -> check(helper, !pipe(helper, SINK).host().enabled(), "the pipe is still on"))
				.thenExecute(() -> {
					// A gate leaves a standing pipe only with the pipe's data.
					CompoundTag bare = pipe(helper, SINK).saveWithFullMetadata(helper.getLevel().registryAccess());
					bare.remove("gate");
					pipe(helper, SINK).loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), bare));
					check(helper, !pipe(helper, SINK).gate().hasGate(), "the gate is still there");
				})
				.thenWaitUntil(() -> check(helper, sinks(helper), "the pipe stayed off"))
				.thenExecute(() -> pipe(helper, PROVIDER).host().sendUnassigned(new ItemStack(Items.IRON_INGOT), Direction.UP, TransportMode.PASSIVE))
				.thenWaitUntil(() -> holds(helper, SINK.above(), Items.IRON_INGOT, 1)).thenSucceed();
	}

	/** A pipe that takes anything, switched off by its gate: nothing has a destination any more, and an item sent in does not reach its chest. */
	@GameTest(maxTicks = 300)
	public void disableActionStopsThePipeFromSinking(GameTestHelper helper) {
		sinkWithGate(helper);
		helper.startSequence().thenWaitUntil(() -> route(helper)).thenWaitUntil(() -> check(helper, sinks(helper), "no destination"))
				.thenExecute(() -> disableByGate(helper))
				.thenWaitUntil(() -> check(helper, !pipe(helper, SINK).host().enabled(), "the pipe is still on"))
				.thenExecute(() -> {
					check(helper, !sinks(helper), "the disabled pipe is a destination");
					pipe(helper, PROVIDER).host().sendUnassigned(new ItemStack(Items.IRON_INGOT), Direction.UP, TransportMode.PASSIVE);
				})
				.thenExecuteFor(100, () -> holds(helper, SINK.above(), Items.IRON_INGOT, 0))
				.thenSucceed();
	}

	/** Switched off with one of three sent, the provider offers nothing new but sends the other two. */
	@GameTest(maxTicks = 400)
	public void disabledProviderStillSendsItsOrders(GameTestHelper helper) {
		supplier(helper, 64, 0);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> check(helper, request(helper, Items.IRON_INGOT, 3), "refused"))
				.thenWaitUntil(() -> holds(helper, STOCK, Items.IRON_INGOT, 63))
				.thenExecute(() -> {
					pipe(helper, PROVIDER).gateActions(List.of(LogisticsGates.DISABLE_PIPE));
					check(helper, !request(helper, Items.IRON_INGOT, 1), "the disabled provider took an order");
				})
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 3))
				.thenExecute(() -> check(helper, !pipe(helper, PROVIDER).host().enabled(), "the provider is on again"))
				.thenSucceed();
	}

	/** A supplier that is off lets its rounds pass; on again, it asks. */
	@GameTest(maxTicks = 700)
	public void disabledSupplierAsksNothing(GameTestHelper helper) {
		SupplierLogic supplier = supplier(helper, 64, 0);
		helper.startSequence().thenWaitUntil(() -> route(helper))
				.thenExecute(() -> {
					pipe(helper, SUPPLIER).gateActions(List.of(LogisticsGates.DISABLE_PIPE));
					supplier.items().set(0, key(Items.IRON_INGOT), 2);
				})
				.thenExecuteFor(2 * ROUND, () -> onTheWay(helper, supplier, 0))
				.thenExecute(() -> {
					holds(helper, TARGET, Items.IRON_INGOT, 0);
					pipe(helper, SUPPLIER).gateActions(List.of());
				})
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 2)).thenSucceed();
	}

	/** A supplier's line where {@link #SINK} takes anything into the chest above it, and has a gate. */
	private static void sinkWithGate(GameTestHelper helper) {
		line(helper, LogisticsPipeKind.SUPPLIER);
		helper.setBlock(SINK.above(), Blocks.CHEST);
		helper.setBlock(SINK, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		pipe(helper, SINK).logic(BasicLogic.class).setDefaultRoute(true);
		pipe(helper, SINK).gate().setKind(GateKind.SINGLE);
	}

	/** Sets the gate at {@link #SINK} to switch its pipe off while there is no redstone, which is now. */
	private static void disableByGate(GameTestHelper helper) {
		pipe(helper, SINK).gate().setTrigger(0, Statements.REDSTONE_INACTIVE);
		pipe(helper, SINK).gate().setAction(0, LogisticsGates.DISABLE_PIPE);
	}

	/** Whether the provider finds a pipe that takes an ingot. */
	private static boolean sinks(GameTestHelper helper) {
		return pipe(helper, PROVIDER).host().hasDestination(key(Items.IRON_INGOT), true, true);
	}

	/** The pipe at the end of the line asks for an item, apart from its own rounds. */
	private static boolean request(GameTestHelper helper, Item item, int count) {
		return RequestService.request(helper.getLevel(), pipe(helper, SUPPLIER).routerId(), key(item), count, null);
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
		route(helper, PROVIDER, SUPPLIER);
	}

	/** The pipes at two places reach each other. */
	private static void route(GameTestHelper helper, BlockPos a, BlockPos b) {
		for (BlockPos pos : List.of(a, b)) {
			check(helper, pipe(helper, pos).host().joined(), "the pipe at " + pos + " is in no network");
		}
		LogisticsPipeBlockEntity first = pipe(helper, a);
		LogisticsPipeBlockEntity second = pipe(helper, b);
		check(helper, first.net().reachable(first.routerId(), second.routerId())
				&& second.net().reachable(second.routerId(), first.routerId()), "no route between " + a + " and " + b);
	}

	private static void onTheWay(GameTestHelper helper, SupplierLogic supplier, int count) {
		check(helper, supplier.onTheWay(key(Items.IRON_INGOT)) == count, supplier.onTheWay(key(Items.IRON_INGOT)) + " on the way, not " + count);
	}

	private static SupplierLogic supplier(GameTestHelper helper) {
		return pipe(helper, SUPPLIER).logic(SupplierLogic.class);
	}

	/** Saves the pipe that asks and puts a loaded copy in its place, as when its chunk goes and comes back. */
	private static LogisticsPipeBlockEntity reload(GameTestHelper helper) {
		return reload(helper, SUPPLIER);
	}

	private static LogisticsPipeBlockEntity reload(GameTestHelper helper, BlockPos pos) {
		LogisticsPipeBlockEntity old = pipe(helper, pos);
		LogisticsPipeBlockEntity loaded = LogisticsTestKit.loaded(helper, pos, old.saveWithFullMetadata(helper.getLevel().registryAccess()));
		helper.getLevel().removeBlockEntity(old.getBlockPos());
		helper.getLevel().setBlockEntity(loaded);
		return loaded;
	}

	/** A pipe like the one that asks with the data of {@code saved}, out of the level. */
	private static LogisticsPipeBlockEntity loaded(GameTestHelper helper, CompoundTag saved) {
		return LogisticsTestKit.loaded(helper, SUPPLIER, saved);
	}
}
