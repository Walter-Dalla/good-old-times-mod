package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.chest;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.logisticspipes.BasicLogic;
import com.goodoldtimes.logisticspipes.ChassisLogic;
import com.goodoldtimes.logisticspipes.ChassisMenu;
import com.goodoldtimes.logisticspipes.ExtractorMenu;
import com.goodoldtimes.logisticspipes.ExtractorModule;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.ItemSinkMenu;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;
import com.goodoldtimes.logisticspipes.logic.SneakySide;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

/** In-world checks of Logistics Pipes: the chassis modules. */
public class LogisticsModuleGameTests {
	/** A chassis with a chest above, a plain pipe, and another logistics pipe with its own chest above. */
	private static final BlockPos CHASSIS = new BlockPos(1, 2, 3);
	private static final BlockPos SOURCE = CHASSIS.above();
	private static final BlockPos OTHER = CHASSIS.east(2);
	private static final BlockPos TARGET = OTHER.above();

	@GameTest(maxTicks = 400)
	public void extractorTakesOneItemEveryHundredTicks(GameTestHelper helper) {
		takesOneItemEvery(helper, ModuleKind.EXTRACTOR, 100);
	}

	@GameTest(maxTicks = 200)
	public void extractorMkTwoTakesOneEveryTwentyTicks(GameTestHelper helper) {
		takesOneItemEvery(helper, ModuleKind.EXTRACTOR_MK2, 20);
	}

	/** Between two items that leave pass exactly {@code period} ticks, and what left arrives. */
	private static void takesOneItemEvery(GameTestHelper helper, ModuleKind kind, int period) {
		put(line(helper, LogisticsPipeKind.BASIC), 0, kind);
		basic(helper).setDefaultRoute(true);
		chest(helper, SOURCE).setItem(4, new ItemStack(Items.DIAMOND, 10));
		List<Integer> left = new ArrayList<>(List.of(10));
		List<Long> times = new ArrayList<>();
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecuteFor(3 * period + 1, () -> follow(helper, Items.DIAMOND, left, times))
				.thenExecute(() -> {
					check(helper, left.size() >= 3 && left.subList(0, 3).equals(List.of(10, 9, 8)), "left " + left);
					for (int i = 1; i < times.size(); i++) {
						check(helper, times.get(i) - times.get(i - 1) == period, "taken at " + times);
					}
				}).thenWaitUntil(() -> check(helper, chest(helper, TARGET).countItem(Items.DIAMOND) >= 2, "they did not arrive")).thenSucceed();
	}

	/** Nothing leaves until a pipe wants the item; then it is taken past the one before it that nobody wants. */
	@GameTest(maxTicks = 300)
	public void extractorWaitsWhileNothingWantsTheItem(GameTestHelper helper) {
		put(line(helper, LogisticsPipeKind.BASIC), 0, ModuleKind.EXTRACTOR_MK2);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.STONE, 3));
		chest(helper, SOURCE).setItem(1, new ItemStack(Items.DIAMOND, 1));
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecuteFor(50, () -> holds(helper, SOURCE, Items.DIAMOND, 1))
				.thenExecute(() -> basic(helper).items().set(0, key(Items.DIAMOND), 1))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.DIAMOND, 1))
				.thenExecute(() -> holds(helper, SOURCE, Items.STONE, 3)).thenSucceed();
	}

	/** The chassis itself takes everything, by an item sink beside the extractor: that is no destination. */
	@GameTest(maxTicks = 200)
	public void extractorNeverSendsToItsOwnChassis(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.BASIC);
		put(logic, 0, ModuleKind.EXTRACTOR_MK2);
		put(logic, 1, ModuleKind.ITEM_SINK);
		((ItemSinkMenu.Holder) logic.module(1)).setDefaultRoute(true);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.DIAMOND, 5));
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecuteFor(50, () -> {
			check(helper, logic.sinks(key(Items.DIAMOND), 1) != null, "the chassis does not take diamonds");
			holds(helper, SOURCE, Items.DIAMOND, 5);
		}).thenSucceed();
	}

	/**
	 * A furnace above the chassis, which touches its lower face: by default the result leaves and
	 * the fuel, which that face shows but does not give, stays; from the top the input leaves, and
	 * from the side the fuel.
	 */
	@GameTest(maxTicks = 400)
	public void extractorTopSideTakesThroughTheTopFace(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.BASIC);
		put(logic, 0, ModuleKind.EXTRACTOR_MK2);
		basic(helper).setDefaultRoute(true);
		helper.setBlock(SOURCE, Blocks.FURNACE);
		FurnaceBlockEntity furnace = helper.getBlockEntity(SOURCE, FurnaceBlockEntity.class);
		furnace.setItem(0, new ItemStack(Items.DIRT, 1));
		furnace.setItem(1, new ItemStack(Items.COAL, 1));
		furnace.setItem(2, new ItemStack(Items.IRON_INGOT, 1));
		helper.startSequence().thenWaitUntil(() -> routed(helper))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.IRON_INGOT, 1)).thenIdle(25)
				.thenExecute(() -> {
					check(helper, furnace.getItem(0).getCount() == 1 && furnace.getItem(1).getCount() == 1, "the lower face gave the input or the fuel");
					extractor(logic).setSide(SneakySide.TOP);
				}).thenWaitUntil(() -> holds(helper, TARGET, Items.DIRT, 1)).thenIdle(25)
				.thenExecute(() -> {
					check(helper, furnace.getItem(1).getCount() == 1, "the top face gave the fuel");
					extractor(logic).setSide(SneakySide.SIDE);
				}).thenWaitUntil(() -> holds(helper, TARGET, Items.COAL, 1)).thenSucceed();
	}

	/** The side comes back by its name; an unknown one is the default. */
	@GameTest
	public void extractorSideSurvivesSaveAndLoad(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.BASIC);
		put(logic, 1, ModuleKind.EXTRACTOR);
		extractor(logic, 1).setSide(SneakySide.BOTTOM);
		CompoundTag saved = saved(helper);
		CompoundTag settings = saved.getCompoundOrEmpty("logic").getCompoundOrEmpty("slot1");
		check(helper, settings.getStringOr("side", "").equals("BOTTOM"), "saved " + settings);
		check(helper, extractor(reload(helper, saved), 1).side() == SneakySide.BOTTOM, "the side was lost");
		settings.putString("side", "INSIDE");
		check(helper, extractor(reload(helper, saved), 1).side() == SneakySide.DEFAULT, "an unknown side did not load as the default");
		helper.succeed();
	}

	/** Each button picks its side, other numbers none; a menu closed gives the chassis back, and the module taken out closes it. */
	@GameTest
	public void extractorMenuButtonsPickTheSide(GameTestHelper helper) {
		ChassisLogic logic = line(helper, LogisticsPipeKind.BASIC);
		put(logic, 1, ModuleKind.EXTRACTOR_MK2);
		ServerPlayer player = wrenchHolder(helper);
		ExtractorMenu menu = openModule(helper, player, 1, ExtractorMenu.class);
		check(helper, menu.module() == 1 && menu.side() == SneakySide.DEFAULT && menu.slots.isEmpty(), "opened with the side " + menu.side());
		SneakySide[] sides = {SneakySide.DEFAULT, SneakySide.TOP, SneakySide.SIDE, SneakySide.BOTTOM};
		for (int button = 3; button >= 0; button--) {
			check(helper, menu.clickMenuButton(player, button) && extractor(logic, 1).side() == sides[button] && menu.side() == sides[button],
					"the button " + button + " picked " + extractor(logic, 1).side());
		}
		menu.clickMenuButton(player, 2);
		check(helper, !menu.clickMenuButton(player, -1) && !menu.clickMenuButton(player, 4) && extractor(logic, 1).side() == SneakySide.SIDE,
				"an unknown button picked " + extractor(logic, 1).side());

		ExtractorMenu client = ExtractorMenu.client(1, player.getInventory(), new ExtractorMenu.Opening(helper.absolutePos(CHASSIS), 1));
		client.setData(0, 3);
		check(helper, client.side() == SneakySide.BOTTOM && !client.clickMenuButton(player, 0), "the client shows " + client.side());

		player.closeContainer();
		pipe(helper, CHASSIS).serverTick();
		check(helper, player.containerMenu instanceof ChassisMenu, "closing it gave " + player.containerMenu);
		openModule(helper, player, 1, ExtractorMenu.class);
		logic.moduleItems().setItem(1, ItemStack.EMPTY);
		check(helper, player.containerMenu == player.inventoryMenu, "without the module the player has " + player.containerMenu);
		helper.succeed();
	}

	/** A hopper has too few slots, whatever it holds; a chest in its place is sorted. */
	@GameTest(maxTicks = 500)
	public void quickSortIgnoresASmallInventory(GameTestHelper helper) {
		put(line(helper, LogisticsPipeKind.BASIC), 0, ModuleKind.QUICK_SORT);
		basic(helper).items().set(0, key(Items.DIAMOND), 1);
		// Turned away from the chassis, which it would feed by itself.
		helper.setBlock(SOURCE, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.NORTH));
		HopperBlockEntity hopper = helper.getBlockEntity(SOURCE, HopperBlockEntity.class);
		hopper.setItem(0, new ItemStack(Items.DIAMOND, 8));
		helper.startSequence().thenWaitUntil(() -> routed(helper))
				.thenExecuteFor(120, () -> check(helper, hopper.getItem(0).getCount() == 8, "the hopper keeps " + hopper.getItem(0)))
				.thenExecute(() -> {
					hopper.clearContent();
					helper.setBlock(SOURCE, Blocks.CHEST);
					chest(helper, SOURCE).setItem(0, new ItemStack(Items.DIAMOND, 8));
				}).thenWaitUntil(() -> holds(helper, TARGET, Items.DIAMOND, 8)).thenSucceed();
	}

	/** The first stack wanted leaves whole, the next one six ticks later, and the stone nobody wants stays. */
	@GameTest(maxTicks = 400)
	public void quickSortSendsAWholeStackToItsSink(GameTestHelper helper) {
		put(line(helper, LogisticsPipeKind.BASIC), 0, ModuleKind.QUICK_SORT);
		basic(helper).items().set(0, key(Items.DIAMOND), 1);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.STONE, 9));
		chest(helper, SOURCE).setItem(5, new ItemStack(Items.DIAMOND, 40));
		chest(helper, SOURCE).setItem(26, new ItemStack(Items.DIAMOND, 7));
		List<Integer> left = new ArrayList<>(List.of(47));
		List<Long> times = new ArrayList<>();
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecuteFor(115, () -> follow(helper, Items.DIAMOND, left, times))
				.thenExecute(() -> {
					check(helper, left.equals(List.of(47, 7, 0)), "left " + left);
					check(helper, times.get(1) - times.get(0) == 6, "sent at " + times);
				}).thenWaitUntil(() -> holds(helper, TARGET, Items.DIAMOND, 47))
				.thenExecute(() -> holds(helper, SOURCE, Items.STONE, 9)).thenSucceed();
	}

	/** A default route is no reason to sort; an item list is. */
	@GameTest(maxTicks = 500)
	public void quickSortIgnoresADefaultRouteOnly(GameTestHelper helper) {
		put(line(helper, LogisticsPipeKind.BASIC), 0, ModuleKind.QUICK_SORT);
		basic(helper).setDefaultRoute(true);
		chest(helper, SOURCE).setItem(0, new ItemStack(Items.DIAMOND, 8));
		helper.startSequence().thenWaitUntil(() -> routed(helper)).thenExecuteFor(120, () -> holds(helper, SOURCE, Items.DIAMOND, 8))
				.thenExecute(() -> basic(helper).items().set(0, key(Items.DIAMOND), 1))
				.thenWaitUntil(() -> holds(helper, TARGET, Items.DIAMOND, 8)).thenSucceed();
	}

	/** Builds the pipes of the test, with a chassis Mk2, and {@code other} at the far end. */
	private static ChassisLogic line(GameTestHelper helper, LogisticsPipeKind other) {
		helper.setBlock(SOURCE, Blocks.CHEST);
		helper.setBlock(TARGET, Blocks.CHEST);
		helper.setBlock(CHASSIS.east(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(CHASSIS, LogisticsBlocks.block(LogisticsPipeKind.CHASSIS_MK2));
		helper.setBlock(OTHER, LogisticsBlocks.block(other));
		return pipe(helper, CHASSIS).logic(ChassisLogic.class);
	}

	/** The two logistics pipes reach each other, and the chassis points up. */
	private static void routed(GameTestHelper helper) {
		LogisticsPipeBlockEntity chassis = pipe(helper, CHASSIS);
		LogisticsPipeBlockEntity other = pipe(helper, OTHER);
		check(helper, chassis.host().joined() && other.host().joined(), "a pipe is in no network");
		check(helper, chassis.net().reachable(chassis.routerId(), other.routerId())
				&& chassis.net().reachable(other.routerId(), chassis.routerId()), "no route between the pipes");
		check(helper, chassis.host().target() == Direction.UP, "the chassis points at " + chassis.host().target());
	}

	private static void put(ChassisLogic logic, int slot, ModuleKind kind) {
		logic.moduleItems().setItem(slot, new ItemStack(LogisticsItems.module(kind)));
	}

	private static ExtractorModule extractor(ChassisLogic logic) {
		return extractor(logic, 0);
	}

	private static ExtractorModule extractor(ChassisLogic logic, int slot) {
		return (ExtractorModule) logic.module(slot);
	}

	private static BasicLogic basic(GameTestHelper helper) {
		return pipe(helper, OTHER).logic(BasicLogic.class);
	}

	private static ItemKey key(Item item) {
		return ItemKey.of(new ItemStack(item));
	}

	private static void holds(GameTestHelper helper, BlockPos pos, Item item, int count) {
		int there = chest(helper, pos).countItem(item);
		check(helper, there == count, there + " of " + item + " in the chest at " + pos + ", not " + count);
	}

	/** Notes the count of an item in the source chest, and the time, when it is another than the last noted. */
	private static void follow(GameTestHelper helper, Item item, List<Integer> left, List<Long> times) {
		int now = chest(helper, SOURCE).countItem(item);
		if (now != left.getLast()) {
			left.add(now);
			times.add(helper.getLevel().getGameTime());
		}
	}

	private static CompoundTag saved(GameTestHelper helper) {
		return pipe(helper, CHASSIS).saveWithFullMetadata(helper.getLevel().registryAccess());
	}

	/** Puts a chassis loaded from {@code saved} in the place of the one there. */
	private static ChassisLogic reload(GameTestHelper helper, CompoundTag saved) {
		LogisticsPipeBlockEntity loaded = new LogisticsPipeBlockEntity(helper.absolutePos(CHASSIS), helper.getBlockState(CHASSIS));
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		helper.getLevel().removeBlockEntity(loaded.getBlockPos());
		helper.getLevel().setBlockEntity(loaded);
		return loaded.logic(ChassisLogic.class);
	}

	/** A player beside the chassis with the wrench in hand. */
	private static ServerPlayer wrenchHolder(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos beside = helper.absolutePos(CHASSIS.south());
		player.snapTo(beside.getX() + 0.5, beside.getY(), beside.getZ() + 0.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
		return player;
	}

	/** Opens the chassis with the wrench, and from there the module in a slot. */
	private static <T extends AbstractContainerMenu> T openModule(GameTestHelper helper, ServerPlayer player, int slot, Class<T> menu) {
		pipe(helper, CHASSIS).serverTick();
		helper.useBlock(CHASSIS, player);
		check(helper, player.containerMenu instanceof ChassisMenu, "the wrench opened " + player.containerMenu);
		check(helper, player.containerMenu.clickMenuButton(player, slot) && menu.isInstance(player.containerMenu), "the button opened " + player.containerMenu);
		return menu.cast(player.containerMenu);
	}
}
