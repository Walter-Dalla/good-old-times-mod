package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerMicroKit.aim;
import static com.goodoldtimes.gametest.RedPowerMicroKit.click;
import static com.goodoldtimes.gametest.RedPowerMicroKit.dropped;
import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.isHost;
import static com.goodoldtimes.gametest.RedPowerMicroKit.part;
import static com.goodoldtimes.gametest.RedPowerMicroKit.player;
import static com.goodoldtimes.gametest.RedPowerMicroKit.stack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.CraftToolItem;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroPart;
import com.goodoldtimes.redpower.ProjectTableBlockEntity;
import com.goodoldtimes.redpower.ProjectTableMenu;
import com.goodoldtimes.redpower.RedPowerBench;
import com.goodoldtimes.redpower.RedPowerMaterials;
import com.goodoldtimes.redpower.RedPowerMicro;
import com.goodoldtimes.redpower.RedPowerSaws;
import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroMaterials;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** In-world checks of the microblocks from end to end: cut in a grid, placed by clicks, mined, saved and loaded. */
public class RedPowerMicroFlowGameTests {
	private static final BlockPos STONE = new BlockPos(3, 3, 3);
	private static final BlockPos ABOVE = STONE.above();
	/** Places: the bottom face, the edge of the top and the east, the corner of the top, the south and the west. */
	private static final int BOTTOM = 0;
	private static final int TOP_EAST = 25;
	private static final int TOP_SOUTH_WEST = 11;

	/** Side of the box of the crowd; its outer layer is stone. */
	private static final int CROWD_SIDE = 8;
	private static final int CROWD_BLOCKS = 200;
	private static final long CROWD_SEED = 20261224L;
	/** Five times the clicks the crowd takes with that seed. */
	private static final int CROWD_CLICKS = 100_000;

	static {
		RedPowerMicroKit.register();
	}

	@GameTest
	public void aBlockIsCutPlacedMinedAndSaved(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		ItemStack saw = new ItemStack(RedPowerSaws.DIAMOND_HANDSAW);
		ItemStack covers = craft(player, saw, ItemStack.EMPTY, new ItemStack(Items.STONE), ItemStack.EMPTY);
		assertStack(helper, covers, stack("cover_4", "stone", 2));
		ItemStack strips = craft(player, saw, covers.split(1), ItemStack.EMPTY, ItemStack.EMPTY);
		assertStack(helper, strips, stack("strip_4", "stone", 2));
		ItemStack corners = craft(player, saw, strips.split(1), ItemStack.EMPTY, ItemStack.EMPTY);
		assertStack(helper, corners, stack("corner_4", "stone", 2));

		helper.setBlock(STONE, Blocks.STONE);
		helper.assertTrue(click(helper, player, covers, STONE, Direction.UP, new Vec3(0.5, 1.0, 0.5)).isEmpty(), "the cover was not used up");
		helper.assertTrue(click(helper, player, strips, ABOVE, Direction.UP, new Vec3(0.9, 0.5, 0.5)).isEmpty(), "the strip was not used up");
		helper.assertValueEqual(click(helper, player, corners, ABOVE, Direction.UP, new Vec3(0.1, 0.5, 0.9)).getCount(), 1, "corners left");
		MicroPart cover = part("cover_4", "stone");
		MicroPart corner = part("corner_4", "stone");
		helper.assertValueEqual(host(helper, ABOVE).parts(), Map.of(BOTTOM, cover, TOP_EAST, part("strip_4", "stone"), TOP_SOUTH_WEST, corner),
				"parts placed");

		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		aim(helper, player, new Vec3(3.75, 4.75, 0.5), new Vec3(3.75, 4.75, 3.0));
		player.gameMode.destroyBlock(helper.absolutePos(ABOVE));
		List<ItemStack> dropped = dropped(helper);
		helper.assertTrue(ItemStack.listMatches(dropped, List.of(stack("strip_4", "stone", 1))), "dropped " + dropped);

		reload(helper, ABOVE);
		helper.assertValueEqual(host(helper, ABOVE).parts(), Map.of(BOTTOM, cover, TOP_SOUTH_WEST, corner), "parts after the load");
		helper.succeed();
	}

	/**
	 * Every block ends with no room for any of the 31 shapes, each item used is one part in the world, and the save
	 * keeps them all. One test, since the crowd takes seconds to fill.
	 */
	@GameTest
	public void aCrowdTakesOnlyWhatFitsAndIsSaved(GameTestHelper helper) {
		Crowd crowd = crowd(helper);
		Set<String> materials = new HashSet<>();
		int placed = 0;
		int loaded = 0;
		for (BlockPos pos : crowd.blocks) {
			Map<Integer, MicroPart> parts = Map.copyOf(host(helper, pos).parts());
			helper.assertTrue(Micro.fits(shapes(parts), 0, false), "parts that do not fit together at " + pos + ": " + parts);
			helper.assertTrue(whatFits(parts).isEmpty(), "room is left at " + pos + ": " + parts);
			parts.values().forEach(part -> materials.add(part.material()));
			placed += parts.size();
			reload(helper, pos);
			helper.assertValueEqual(host(helper, pos).parts(), parts, "parts after the load at " + pos);
			loaded += host(helper, pos).parts().size();
		}
		helper.assertValueEqual(crowd.blocks.size(), CROWD_BLOCKS, "blocks");
		helper.assertValueEqual(placed, crowd.used, "parts in the world and items used");
		helper.assertValueEqual(loaded, crowd.used, "parts loaded and items used");
		helper.assertValueEqual(materials.size(), 59, "materials used");
		helper.assertTrue(dropped(helper).isEmpty(), "dropped " + dropped(helper));
		helper.succeed();
	}

	/** The saw is worn and stays, though the stock has a new one; the block comes from the stock. */
	@GameTest
	public void theProjectTableCutsAndRefills(GameTestHelper helper) {
		helper.setBlock(STONE, RedPowerBench.PROJECT_TABLE);
		ProjectTableBlockEntity table = helper.getBlockEntity(STONE, ProjectTableBlockEntity.class);
		int stock = ProjectTableBlockEntity.STOCK_FIRST;
		table.setItem(1, new ItemStack(RedPowerSaws.DIAMOND_HANDSAW));
		table.setItem(4, new ItemStack(Items.STONE));
		table.setItem(stock, new ItemStack(RedPowerSaws.DIAMOND_HANDSAW));
		table.setItem(stock + 1, new ItemStack(Items.STONE, 3));
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		helper.useBlock(STONE, player);
		helper.assertTrue(player.containerMenu instanceof ProjectTableMenu, "the right click opened " + player.containerMenu);
		player.containerMenu.clicked(ProjectTableMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
		assertStack(helper, player.containerMenu.getCarried(), stack("cover_4", "stone", 2));
		player.containerMenu.setCarried(ItemStack.EMPTY);
		assertWorn(helper, table.getItem(1), 1);
		assertStack(helper, table.getItem(4), new ItemStack(Items.STONE));
		assertWorn(helper, table.getItem(stock), 0);
		assertStack(helper, table.getItem(stock + 1), new ItemStack(Items.STONE, 2));
		helper.succeed();
	}

	@GameTest
	public void aBouleGivesSixteenWafers(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		ItemStack saw = new ItemStack(RedPowerSaws.DIAMOND_HANDSAW);
		ItemStack wafers = craft(player, saw, new ItemStack(RedPowerMaterials.SILICON_BOULE), ItemStack.EMPTY, ItemStack.EMPTY);
		assertStack(helper, wafers, new ItemStack(RedPowerMaterials.SILICON_WAFER, 16));
		assertWorn(helper, player.inventoryMenu.getSlot(InventoryMenu.CRAFT_SLOT_START).getItem(), 1);
		helper.assertTrue(player.inventoryMenu.getSlot(InventoryMenu.CRAFT_SLOT_START + 1).getItem().isEmpty(), "the boule is left");
		helper.succeed();
	}

	/** Puts four stacks in the grid of the player's own inventory and takes the result with a click. */
	private static ItemStack craft(ServerPlayer player, ItemStack... cells) {
		InventoryMenu menu = player.inventoryMenu;
		for (int cell = 0; cell < cells.length; cell++) {
			menu.getSlot(InventoryMenu.CRAFT_SLOT_START + cell).set(cells[cell].copy());
		}
		menu.clicked(InventoryMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
		ItemStack made = menu.getCarried();
		menu.setCarried(ItemStack.EMPTY);
		return made;
	}

	private static void assertStack(GameTestHelper helper, ItemStack stack, ItemStack expected) {
		helper.assertTrue(ItemStack.matches(stack, expected), stack + " " + stack.get(RedPowerMicro.PART) + " instead of " + expected + " "
				+ expected.get(RedPowerMicro.PART));
	}

	private static void assertWorn(GameTestHelper helper, ItemStack saw, int uses) {
		helper.assertTrue(saw.is(RedPowerSaws.DIAMOND_HANDSAW) && CraftToolItem.damage(saw) == uses, "the saw is " + saw + ", worn "
				+ CraftToolItem.damage(saw));
	}

	/** The block entity of a place gives way to one made from what it saved, as when its chunk unloads and loads. */
	private static void reload(GameTestHelper helper, BlockPos pos) {
		ServerLevel level = helper.getLevel();
		MicroHostBlockEntity old = host(helper, pos);
		CompoundTag saved = old.saveWithFullMetadata(level.registryAccess());
		old.setRemoved();
		level.setBlockEntity(BlockEntity.loadStatic(old.getBlockPos(), old.getBlockState(), saved, level.registryAccess()));
		helper.assertTrue(host(helper, pos) != old, "the block entity at " + pos + " did not come back as another");
	}

	/** Blocks filled with parts, and the items it took. */
	private record Crowd(List<BlockPos> blocks, int used) {
	}

	/**
	 * A box of stone whose inside a player fills by clicks, each for a random block that still has room and with a
	 * random shape of those that fit there. Every other click is on what is in sight from inside the block; the
	 * rest, on the blocks around, fill what no look reaches. It ends when nothing more fits anywhere.
	 */
	private static Crowd crowd(GameTestHelper helper) {
		List<BlockPos> blocks = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, CROWD_SIDE - 1, CROWD_SIDE - 1, CROWD_SIDE - 1)) {
			boolean isInside = isInside(pos.getX()) && isInside(pos.getY()) && isInside(pos.getZ());
			if (isInside && blocks.size() < CROWD_BLOCKS) {
				blocks.add(pos.immutable());
			} else {
				helper.setBlock(pos.immutable(), Blocks.STONE);
			}
		}
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(0.5, CROWD_SIDE + 1.0, 0.5)));
		RandomSource random = RandomSource.create(CROWD_SEED);
		List<MicroMaterials.Material> materials = MicroMaterials.all();
		List<BlockPos> open = new ArrayList<>(blocks);
		// What fits in a block, and the places taken when that was worked out: no part leaves the crowd.
		Map<BlockPos, List<Micro.Shape>> known = new HashMap<>();
		Map<BlockPos, Set<Integer>> knownFor = new HashMap<>();
		int used = 0;
		for (int attempt = 0; !open.isEmpty(); attempt++) {
			helper.assertTrue(attempt < CROWD_CLICKS, "no click fills " + open.size() + " blocks, the first at " + open.getFirst() + " with "
					+ partsAt(helper, open.getFirst()) + ", where " + whatFits(partsAt(helper, open.getFirst())) + " fit");
			int index = random.nextInt(open.size());
			BlockPos pos = open.get(index);
			Map<Integer, MicroPart> parts = partsAt(helper, pos);
			List<Micro.Shape> fitting = known.get(pos);
			if (fitting == null || !parts.keySet().equals(knownFor.get(pos))) {
				fitting = whatFits(parts);
				known.put(pos, fitting);
				knownFor.put(pos, Set.copyOf(parts.keySet()));
			}
			if (fitting.isEmpty()) {
				open.remove(index);
				continue;
			}
			BlockHitResult clicked = attempt % 2 == 0 ? look(helper, pos, random) : touch(helper, pos, random);
			if (clicked == null) {
				continue;
			}
			Micro.Shape shape = fitting.get(random.nextInt(fitting.size()));
			ItemStack items = RedPowerMicro.stack(shape, materials.get(used % materials.size()).id(), 2);
			player.setItemInHand(InteractionHand.MAIN_HAND, items);
			player.gameMode.useItemOn(player, helper.getLevel(), items, InteractionHand.MAIN_HAND, clicked);
			used += 2 - player.getMainHandItem().getCount();
		}
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return new Crowd(blocks, used);
	}

	private static boolean isInside(int coordinate) {
		return coordinate > 0 && coordinate < CROWD_SIDE - 1;
	}

	/** What is in sight from a random point of a block, in a random direction; null from inside a part. */
	private static @Nullable BlockHitResult look(GameTestHelper helper, BlockPos pos, RandomSource random) {
		Vec3 eyes = helper.absoluteVec(Vec3.atLowerCornerOf(pos).add(random.nextDouble(), random.nextDouble(), random.nextDouble()));
		Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
		BlockHitResult hit = helper.getLevel().clip(new ClipContext(eyes, eyes.add(way.scale(2.0 * CROWD_SIDE)), ClipContext.Block.OUTLINE,
				ClipContext.Fluid.NONE, CollisionContext.empty()));
		return hit.getType() == HitResult.Type.BLOCK && !hit.isInside() ? hit : null;
	}

	/** A random point of a random block beside, on the side that looks at this one; null where there is no block yet. */
	private static @Nullable BlockHitResult touch(GameTestHelper helper, BlockPos pos, RandomSource random) {
		Direction way = Direction.getRandom(random);
		if (helper.getBlockState(pos.relative(way)).isAir()) {
			return null;
		}
		Vec3 inside = new Vec3(random.nextDouble(), random.nextDouble(), random.nextDouble());
		Vec3 onSide = inside.with(way.getAxis(), way.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1.0 : 0.0);
		return new BlockHitResult(helper.absoluteVec(Vec3.atLowerCornerOf(pos).add(onSide)), way.getOpposite(), helper.absolutePos(pos.relative(way)),
				false);
	}

	private static Map<Integer, MicroPart> partsAt(GameTestHelper helper, BlockPos pos) {
		return isHost(helper, pos) ? host(helper, pos).parts() : Map.of();
	}

	private static Micro.@Nullable Shape[] shapes(Map<Integer, MicroPart> parts) {
		Micro.@Nullable Shape[] shapes = new Micro.Shape[Micro.PLACES];
		parts.forEach((place, part) -> shapes[place] = part.shape());
		return shapes;
	}

	/** The shapes that {@link Micro#fits} takes in some free place beside the parts, once for each place. */
	private static List<Micro.Shape> whatFits(Map<Integer, MicroPart> parts) {
		List<Micro.Shape> fitting = new ArrayList<>();
		Micro.@Nullable Shape[] shapes = shapes(parts);
		for (int place = 0; place < Micro.PLACES; place++) {
			if (shapes[place] != null) {
				continue;
			}
			for (Micro.Shape shape : Micro.SHAPES) {
				if (shape.family() == Micro.familyAt(place, shape.family() == Micro.Family.HOLLOW)) {
					shapes[place] = shape;
					if (Micro.fits(shapes, 0, false)) {
						fitting.add(shape);
					}
				}
			}
			shapes[place] = null;
		}
		return fitting;
	}
}
