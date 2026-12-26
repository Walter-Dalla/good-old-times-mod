package com.goodoldtimes.gametest;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.goodoldtimes.enderstorage.EnderStorage;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.redpower.MachineBlock;
import com.goodoldtimes.redpower.MachineBlockEntity;
import com.goodoldtimes.redpower.MachineBlockEntity.Flag;
import com.goodoldtimes.redpower.MachineKind;
import com.goodoldtimes.redpower.MachineMenu;
import com.goodoldtimes.redpower.RedPowerMicro;
import com.goodoldtimes.redpower.TubePort;

import io.netty.channel.embedded.EmbeddedChannel;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

/** The machines of RedPower 2 that compare items: the filter, the item detector and the regulator. All of them put out to the east. */
public final class RedPowerSorterGameTests {
	private static final BlockPos POS = new BlockPos(3, 3, 3);
	private static final BlockPos FRONT = POS.west();
	private static final BlockPos OUT = POS.east();
	private static final BlockPos LEVER = POS.above();
	private static final int IN_SIDE = Direction.WEST.get3DDataValue();
	private static final int OUT_SIDE = Direction.EAST.get3DDataValue();

	/** What the tubes of the tests were given, by their place: a lodestone there is a tube that leads somewhere. */
	private static final Map<BlockPos, TubePort.Travel> GIVEN = new HashMap<>();

	static {
		TubePort.LOOKUP.registerForBlocks((level, pos, state, entity, context) -> new Tube(pos), Blocks.LODESTONE);
	}

	private record Tube(BlockPos pos) implements TubePort {
		@Override
		public int sides() {
			return 63;
		}

		@Override
		public int tubeClass() {
			return 0;
		}

		@Override
		public boolean routes() {
			return true;
		}

		@Override
		public boolean canEnter(int side, int mode, Travel item) {
			return mode == 0;
		}

		@Override
		public boolean enter(int side, int mode, Travel item) {
			GIVEN.put(pos.immutable(), item);
			return true;
		}

		@Override
		public int weight(int side, int mode) {
			return 0;
		}

		@Override
		public boolean hasRoute(int side, Travel item) {
			return true;
		}
	}

	private static MachineBlockEntity machine(GameTestHelper helper) {
		return helper.getBlockEntity(POS, MachineBlockEntity.class);
	}

	private static MachineBlockEntity place(GameTestHelper helper, MachineKind kind) {
		helper.setBlock(POS, kind.block().defaultBlockState().setValue(MachineBlock.FACING, Direction.EAST));
		return machine(helper);
	}

	private static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos, ItemStack... stacks) {
		helper.setBlock(pos, Blocks.AIR);
		helper.setBlock(pos, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(pos, ChestBlockEntity.class);
		for (int slot = 0; slot < stacks.length; slot++) {
			chest.setItem(slot, stacks[slot]);
		}
		return chest;
	}

	private static ItemStack[] full() {
		ItemStack[] stacks = new ItemStack[27];
		Arrays.setAll(stacks, slot -> new ItemStack(Items.GRAVEL, 64));
		return stacks;
	}

	private static void redstone(GameTestHelper helper, boolean on) {
		helper.setBlock(LEVER, on ? Blocks.REDSTONE_BLOCK : Blocks.AIR);
	}

	private static TubePort.Travel travel(ItemStack stack, int colour) {
		TubePort.Travel travel = new TubePort.Travel();
		travel.stack = stack;
		travel.colour = colour;
		travel.mode = 1;
		return travel;
	}

	/** Gives a stack to the work face, as a tube there does. */
	private static boolean give(MachineBlockEntity machine, ItemStack stack) {
		TubePort.Travel travel = travel(stack, 0);
		return machine.canEnter(IN_SIDE, 1, travel) && machine.enter(IN_SIDE, 1, travel);
	}

	private static ItemStack named(ItemStack stack) {
		stack.set(DataComponents.CUSTOM_NAME, Component.literal("Mine"));
		return stack;
	}

	/** Opens the screen with a click and presses its button once, going back. */
	private static MachineMenu open(GameTestHelper helper, int slots) {
		ServerPlayer player = RedPowerMicroKit.recordedPlayer(helper, GameType.SURVIVAL, new EmbeddedChannel());
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 3, 5.5)));
		RedPowerMicroKit.click(helper, player, POS, Direction.UP, new Vec3(0.5, 1, 0.5));
		helper.assertTrue(player.containerMenu instanceof MachineMenu, "no screen opened");
		MachineMenu menu = (MachineMenu) player.containerMenu;
		helper.assertValueEqual(menu.layout().slots().size(), slots, "slots of the layout");
		return menu;
	}

	/** Chooses the state of a button of the machine, as its screen does. */
	private static void choose(MachineBlockEntity machine, int button, int state) {
		machine.work().press(machine, button, state);
	}

	// ---- the filter ----

	/** One pulse of a filter with this pattern over a chest with these stacks; answers the chest it fills. */
	private static ChestBlockEntity filtered(GameTestHelper helper, List<ItemStack> pattern, ItemStack... stock) {
		redstone(helper, false);
		helper.setBlock(POS, Blocks.AIR);
		ChestBlockEntity to = chest(helper, OUT);
		chest(helper, FRONT, stock);
		MachineBlockEntity filter = place(helper, MachineKind.FILTER);
		for (int slot = 0; slot < pattern.size(); slot++) {
			filter.inventory().setItem(slot, pattern.get(slot));
		}
		redstone(helper, true);
		return to;
	}

	private static ChestBlockEntity from(GameTestHelper helper) {
		return helper.getBlockEntity(FRONT, ChestBlockEntity.class);
	}

	/** The amount of the pattern that the chest completes first, out of several slots; nothing when none is; with no pattern, a whole stack. */
	@GameTest
	public void filterTakesOnlyWhatMatches(GameTestHelper helper) {
		ItemStack[] stock = {new ItemStack(Items.DIRT, 40), new ItemStack(Items.APPLE, 3), new ItemStack(Items.BREAD, 2), new ItemStack(Items.APPLE, 9)};
		ChestBlockEntity to = filtered(helper, List.of(new ItemStack(Items.BREAD, 4), new ItemStack(Items.APPLE, 5)), stock);
		helper.assertTrue(to.getItem(0).is(Items.APPLE) && to.getItem(0).getCount() == 5 && to.getItem(1).isEmpty(), "it sent " + to.getItem(0));
		helper.assertTrue(from(helper).getItem(1).isEmpty() && from(helper).getItem(3).getCount() == 7, "it did not take from the first slots");

		to = filtered(helper, List.of(new ItemStack(Items.BREAD, 4)), new ItemStack(Items.BREAD, 3));
		helper.assertTrue(to.isEmpty() && from(helper).countItem(Items.BREAD) == 3, "it sent less than the pattern asks");

		to = filtered(helper, List.of(), ItemStack.EMPTY, new ItemStack(Items.DIRT, 40), new ItemStack(Items.APPLE, 3));
		helper.assertTrue(to.countItem(Items.DIRT) == 40 && to.countItem(Items.APPLE) == 0, "with no pattern it sent " + to.getItem(0));

		redstone(helper, false);
		MachineBlockEntity filter = machine(helper);
		filter.set(Flag.ACTIVE, false);
		filter.inventory().setItem(8, new ItemStack(Items.APPLE, 5));
		helper.assertFalse(give(filter, new ItemStack(Items.BREAD)), "bread came through by tube");
		helper.assertTrue(give(filter, new ItemStack(Items.APPLE, 2)), "two apples did not come by tube");
		helper.assertValueEqual(to.countItem(Items.APPLE), 2, "apples that came by tube");
		helper.succeed();
	}

	/** Both leave, in stacks of their own; a sword that is worn is another thing than a new one. */
	@GameTest
	public void filterIgnoresEnchantmentAndName(GameTestHelper helper) {
		ItemStack enchanted = new ItemStack(Items.IRON_SWORD);
		enchanted.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 3);
		ItemStack worn = new ItemStack(Items.IRON_SWORD);
		worn.setDamageValue(100);
		ChestBlockEntity to = filtered(helper, List.of(new ItemStack(Items.IRON_SWORD)), worn, enchanted.copy());
		helper.assertTrue(ItemStack.matches(to.getItem(0), enchanted), "it sent " + to.getItem(0));

		to = filtered(helper, List.of(named(new ItemStack(Items.APPLE, 4))), new ItemStack(Items.APPLE, 1), named(new ItemStack(Items.APPLE, 8)));
		helper.assertTrue(to.getItem(0).getCount() == 1 && !to.getItem(0).has(DataComponents.CUSTOM_NAME), "first " + to.getItem(0));
		helper.assertTrue(to.getItem(1).getCount() == 3 && to.getItem(1).has(DataComponents.CUSTOM_NAME), "then " + to.getItem(1));
		helper.succeed();
	}

	@GameTest
	public void filterTellsTwoPotionsApart(GameTestHelper helper) {
		ItemStack healing = PotionContents.createItemStack(Items.POTION, Potions.HEALING);
		ItemStack swiftness = PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS);
		assertPicks(helper, swiftness, healing, new ItemStack(Items.POTION));
		helper.succeed();
	}

	/** What was a number of the item in 1.2.5: the frequency of an ender chest, the shape and the material of a microblock. */
	@GameTest
	public void filterTellsApartWhatHadANumberOfItsOwn(GameTestHelper helper) {
		ItemStack chest = new ItemStack(EnderStorage.ENDER_CHEST);
		chest.set(EnderStorage.FREQUENCY, 0x123);
		ItemStack other = chest.copy();
		other.set(EnderStorage.FREQUENCY, 0x124);
		assertPicks(helper, chest, other);

		assertPicks(helper, part("cover_1", "stone"), part("cover_1", "dirt"), part("cover_2", "stone"));
		helper.succeed();
	}

	private static ItemStack part(String shape, String material) {
		ItemStack part = new ItemStack(RedPowerMicro.ITEM);
		part.set(RedPowerMicro.PART, RedPowerMicroKit.part(shape, material));
		return part;
	}

	/** Full, empty and in between are three things, as when the charge was the wear of the item. */
	@GameTest
	public void filterTellsAFullBatteryFromAnEmptyOne(GameTestHelper helper) {
		ItemStack empty = new ItemStack(Ic2ElectricItems.ENERGY_CRYSTAL);
		ItemStack full = Ic2Electric.charged(Ic2ElectricItems.ENERGY_CRYSTAL);
		ItemStack half = full.copy();
		Ic2Electric.discharge(half, 50_000, 3, true, false);
		assertPicks(helper, full, empty, half);
		assertPicks(helper, empty, full, half);
		ItemStack less = full.copy();
		Ic2Electric.discharge(less, 80_000, 3, true, false);
		helper.assertTrue(ItemStack.matches(filtered(helper, List.of(half), full, empty, less.copy()).getItem(0), less), "two that are partly charged differ");
		helper.succeed();
	}

	/** A filter of this item takes it from behind the others, and takes none of them. */
	private static void assertPicks(GameTestHelper helper, ItemStack wanted, ItemStack... others) {
		ItemStack[] stock = Arrays.copyOf(others, others.length + 1);
		stock[others.length] = wanted;
		stock = Arrays.stream(stock).map(ItemStack::copy).toArray(ItemStack[]::new);
		ChestBlockEntity to = filtered(helper, List.of(wanted.copy()), stock);
		helper.assertTrue(ItemStack.matches(to.getItem(0), wanted), "asked for " + wanted + " it sent " + to.getItem(0));
		stock = Arrays.stream(others).map(ItemStack::copy).toArray(ItemStack[]::new);
		helper.assertTrue(filtered(helper, List.of(wanted.copy()), stock).isEmpty(), "asked for " + wanted + " it sent another");
	}

	/** By a pulse and by tube, whatever the colour it had; the screen chooses it. */
	@GameTest
	public void filterPaintsWhatItSends(GameTestHelper helper) {
		helper.setBlock(OUT, Blocks.LODESTONE);
		chest(helper, FRONT, new ItemStack(Items.APPLE, 3));
		MachineBlockEntity filter = place(helper, MachineKind.FILTER);
		MachineMenu menu = open(helper, 9);
		int button = menu.layout().buttons().getFirst().id();
		choose(filter, button, 6);
		helper.assertValueEqual(menu.state(button), 6, "colour on the screen");
		redstone(helper, true);
		TubePort.Travel given = GIVEN.get(helper.absolutePos(OUT));
		helper.assertTrue(given.stack.getCount() == 3 && given.colour == 6, "the tube got " + given.stack + " of colour " + given.colour);
		redstone(helper, false);
		TubePort.Travel painted = travel(new ItemStack(Items.BREAD), 2);
		helper.assertTrue(filter.enter(IN_SIDE, 1, painted), "it refused bread");
		given = GIVEN.get(helper.absolutePos(OUT));
		helper.assertTrue(given.stack.is(Items.BREAD) && given.colour == 6, "the tube got " + given.stack + " of colour " + given.colour);
		helper.succeed();
	}

	@GameTest
	public void filterKeepsPatternAndColourAcrossAReload(GameTestHelper helper) {
		helper.setBlock(OUT, Blocks.LODESTONE);
		chest(helper, FRONT, new ItemStack(Items.DIRT, 5), new ItemStack(Items.APPLE, 5));
		MachineBlockEntity before = place(helper, MachineKind.FILTER);
		before.inventory().setItem(4, new ItemStack(Items.APPLE, 2));
		choose(before, 0, 16);
		RedPowerHostKit.unloadAndLoad(helper, POS);
		MachineBlockEntity after = machine(helper);
		helper.assertTrue(after.inventory().getItem(4).is(Items.APPLE) && after.inventory().getItem(4).getCount() == 2, "pattern " + after.inventory().getItem(4));
		redstone(helper, true);
		TubePort.Travel given = GIVEN.get(helper.absolutePos(OUT));
		helper.assertTrue(given.stack.is(Items.APPLE) && given.stack.getCount() == 2 && given.colour == 16, "the tube got " + given.stack + " of colour " + given.colour);
		helper.succeed();
	}

	/** The nine slots by the four faces beside, and nothing on the axis; they fall with the block. */
	@GameTest
	public void patternIsReachedFromTheSidesAndFallsWithTheBlock(GameTestHelper helper) {
		for (MachineKind kind : new MachineKind[] {MachineKind.FILTER, MachineKind.ITEM_DETECTOR}) {
			MachineBlockEntity machine = place(helper, kind);
			for (int side = 0; side < 6; side++) {
				helper.assertValueEqual(machine.work().slotsOf(machine, side).length, side == IN_SIDE || side == OUT_SIDE ? 0 : 9, "slots of " + kind + " by the side " + side);
			}
			machine.inventory().setItem(3, new ItemStack(Items.APPLE, 7));
			helper.getLevel().destroyBlock(helper.absolutePos(POS), false);
			helper.assertItemEntityCountIs(Items.APPLE, POS, 1, 7);
			helper.killAllEntities();
		}
		helper.succeed();
	}

	// ---- the item detector ----

	private static final int ITEMS = 0;
	private static final int STACKS = 1;
	private static final int BLOCKED = 2;

	private static MachineBlockEntity detector(GameTestHelper helper, int mode) {
		MachineBlockEntity detector = place(helper, MachineKind.ITEM_DETECTOR);
		choose(detector, 0, mode);
		return detector;
	}

	/** What it gives from now on, a letter for each tick: # lit, . dark. */
	private static StringBuilder watch(GameTestHelper helper) {
		StringBuilder shown = new StringBuilder();
		helper.onEachTick(() -> shown.append(machine(helper).is(Flag.POWERED) ? '#' : '.'));
		return shown;
	}

	/** After so many ticks it gave these pulses, one after the other, and no more. */
	private static void expect(GameTestHelper helper, StringBuilder shown, int ticks, String pulses) {
		helper.startSequence()
				.thenIdle(ticks)
				.thenExecute(() -> {
					String lit = shown.toString().replaceAll("^\\.+|\\.+$", "");
					helper.assertValueEqual(lit, pulses, "pulses in " + shown);
				})
				.thenSucceed();
	}

	/** Weak redstone by its faces, asked as a block on that side does. */
	private static int signal(GameTestHelper helper, Direction face) {
		return helper.getLevel().getSignal(helper.absolutePos(POS), face.getOpposite());
	}

	@GameTest(maxTicks = 40)
	public void detectorGivesAPulseForEachItem(GameTestHelper helper) {
		chest(helper, OUT);
		MachineBlockEntity detector = detector(helper, ITEMS);
		StringBuilder shown = watch(helper);
		helper.assertTrue(give(detector, new ItemStack(Items.APPLE, 3)), "it refused the apples");
		expect(helper, shown, 20, "##..##..##");
	}

	@GameTest(maxTicks = 40)
	public void detectorGivesAPulseForEachStack(GameTestHelper helper) {
		chest(helper, OUT);
		MachineBlockEntity detector = detector(helper, STACKS);
		StringBuilder shown = watch(helper);
		helper.assertTrue(give(detector, new ItemStack(Items.APPLE, 30)) && give(detector, new ItemStack(Items.BREAD, 2)), "it refused a stack");
		expect(helper, shown, 20, "##..##");
	}

	/** On every face, until the last thing left; the next try comes ten ticks after the one before, and the first five after the item. */
	@GameTest(maxTicks = 60)
	public void detectorIsLitWhileItsOutputIsBlocked(GameTestHelper helper) {
		ChestBlockEntity to = chest(helper, OUT, full());
		MachineBlockEntity detector = detector(helper, BLOCKED);
		helper.assertTrue(give(detector, new ItemStack(Items.APPLE, 3)), "it refused the apples");
		for (Direction face : Direction.values()) {
			helper.assertValueEqual(signal(helper, face), 15, "signal by the face " + face);
			helper.assertValueEqual(helper.getLevel().getDirectSignal(helper.absolutePos(POS), face), 0, "strong signal by the face " + face);
		}
		helper.startSequence()
				.thenIdle(8)
				.thenExecute(() -> {
					helper.assertValueEqual(signal(helper, Direction.UP), 15, "signal while blocked");
					to.setItem(7, ItemStack.EMPTY);
				})
				.thenIdle(9)
				.thenExecute(() -> {
					helper.assertValueEqual(to.countItem(Items.APPLE), 3, "apples in the chest");
					helper.assertValueEqual(signal(helper, Direction.UP), 0, "signal after they left");
				})
				.thenIdle(6)
				.thenExecute(() -> helper.assertFalse(detector.is(Flag.ACTIVE), "it is still active"))
				.thenSucceed();
	}

	@GameTest(maxTicks = 40)
	public void detectorCountsOnlyWhatItsPatternAsksFor(GameTestHelper helper) {
		ChestBlockEntity to = chest(helper, OUT);
		MachineBlockEntity detector = detector(helper, ITEMS);
		detector.inventory().setItem(5, new ItemStack(Items.BREAD, 9));
		StringBuilder shown = watch(helper);
		helper.assertTrue(give(detector, new ItemStack(Items.APPLE, 7)) && give(detector, new ItemStack(Items.BREAD, 2)), "it refused a stack");
		helper.assertTrue(to.countItem(Items.APPLE) == 7 && to.countItem(Items.BREAD) == 2, "it did not pass both on");
		expect(helper, shown, 20, "##..##");
	}

	/** With the colour it has, whatever the redstone; nothing more comes in while something waits. */
	@GameTest
	public void detectorPassesTheItemOn(GameTestHelper helper) {
		helper.setBlock(OUT, Blocks.LODESTONE);
		MachineBlockEntity detector = place(helper, MachineKind.ITEM_DETECTOR);
		redstone(helper, true);
		helper.assertTrue(detector.enter(IN_SIDE, 1, travel(new ItemStack(Items.APPLE, 12), 7)), "it refused the apples");
		TubePort.Travel given = GIVEN.get(helper.absolutePos(OUT));
		helper.assertTrue(given.stack.is(Items.APPLE) && given.stack.getCount() == 12 && given.colour == 7, "the tube got " + given.stack + " of colour " + given.colour);
		helper.assertFalse(detector.is(Flag.POWERED), "it took the redstone beside it as its own");
		helper.assertValueEqual(detector.sides(), 1 << IN_SIDE | 1 << OUT_SIDE, "sides that tubes join");
		TubePort.Travel apple = travel(new ItemStack(Items.APPLE), 0);
		helper.assertFalse(detector.canEnter(OUT_SIDE, 1, apple) || detector.canEnter(Direction.UP.get3DDataValue(), 1, apple) || detector.canEnter(IN_SIDE, 0, apple),
				"it takes what it should not");
		chest(helper, OUT, full());
		helper.assertTrue(give(detector, new ItemStack(Items.BREAD)), "it refused bread");
		helper.assertFalse(give(detector, new ItemStack(Items.APPLE)), "it took one more while bread waits");
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void detectorGoesOnAfterAReload(GameTestHelper helper) {
		chest(helper, OUT);
		MachineBlockEntity detector = detector(helper, ITEMS);
		detector.inventory().setItem(0, new ItemStack(Items.APPLE));
		StringBuilder shown = watch(helper);
		helper.assertTrue(give(detector, new ItemStack(Items.APPLE, 4)), "it refused the apples");
		helper.runAfterDelay(6, () -> {
			RedPowerHostKit.unloadAndLoad(helper, POS);
			helper.assertValueEqual(machine(helper).work().button(machine(helper), 0), ITEMS, "mode");
			helper.assertTrue(machine(helper).inventory().getItem(0).is(Items.APPLE), "it lost its pattern");
		});
		expect(helper, shown, 30, "##..##..##..##");
	}
}
