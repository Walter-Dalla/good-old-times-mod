package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.ee2.area.AreaAction;
import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.AreaRule;
import com.goodoldtimes.ee2.area.AreaRule.Outcome;
import com.goodoldtimes.ee2.area.AreaRule.Tool;
import com.goodoldtimes.ee2.area.Shape;
import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Face;
import com.goodoldtimes.redpower.RedPowerOres;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the area effects of Equivalent Exchange 2. */
public class Ee2AreaGameTests {
	private static final Logger LOGGER = LoggerFactory.getLogger(Ee2AreaGameTests.class);
	private static final BlockPos MIDDLE = new BlockPos(3, 3, 3);
	private static final int COAL = 16;

	/** A use with its own fuel and as many reagents of 16 units as it asks for, up to {@code reagents}. */
	private static final class Session {
		private final List<ItemStack> drops = new ArrayList<>();
		private final AreaBinding.Use use;
		private int fuel;
		private int reagents;

		Session(GameTestHelper helper, ServerPlayer player, int fuel, int reagents) {
			this.fuel = fuel;
			this.reagents = reagents;
			IntSupplier purchase = () -> this.reagents-- > 0 ? COAL : 0;
			this.use = new AreaBinding.Use(helper.getLevel(), player, new ItemStack(Items.STICK), () -> this.fuel, left -> this.fuel = left, purchase, drops::add);
		}

		Outcome run(AreaAction action) {
			return AreaBinding.run(action, use);
		}

		int count(Item item) {
			return drops.stream().filter(drop -> drop.is(item)).mapToInt(ItemStack::getCount).sum();
		}
	}

	@GameTest
	public void aBrokenChestGivesItselfAndSpillsWhatItHeld(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		helper.setBlock(MIDDLE, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(MIDDLE, ChestBlockEntity.class);
		chest.setItem(0, new ItemStack(Items.DIAMOND, 5));
		chest.setItem(26, new ItemStack(Items.APPLE, 64));
		Session session = new Session(helper, player, 3, 0);
		Outcome outcome = session.run(AreaRule.catalyst(cell(helper, MIDDLE), Face.UP, 0));
		int diamonds = fallen(helper, Items.DIAMOND);
		int apples = fallen(helper, Items.APPLE);
		int chests = fallen(helper, Items.CHEST);
		leave(player);
		check(helper, outcome.steps().size() == 1 && session.fuel == 2, "steps " + outcome.steps() + ", fuel " + session.fuel);
		check(helper, session.count(Items.CHEST) == 1 && session.drops.size() == 1, "given " + session.drops);
		check(helper, diamonds == 5 && apples == 64 && chests == 0, "fallen: " + diamonds + " diamonds, " + apples + " apples, " + chests + " chests");
		helper.assertBlockPresent(Blocks.AIR, MIDDLE);
		helper.succeed();
	}

	@GameTest
	public void theToolsLeaveContainersAndBedrockAndPartOfABlock(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		helper.setBlock(MIDDLE, Blocks.FURNACE);
		helper.setBlock(MIDDLE.east(), Blocks.BEDROCK);
		helper.setBlock(MIDDLE.west(), Blocks.STONE_STAIRS);
		helper.setBlock(MIDDLE.north(), Blocks.STONE);
		Session hammer = new Session(helper, player, 9, 0);
		hammer.run(AreaRule.hammer(Tool.HAMMER, cell(helper, MIDDLE), Face.UP, 1));
		int byHammer = 9 - hammer.fuel;
		Session star = new Session(helper, player, 9, 0);
		star.run(AreaRule.hammer(Tool.MORNING_STAR, cell(helper, MIDDLE), Face.UP, 1));
		leave(player);
		check(helper, byHammer == 1 && hammer.count(Items.COBBLESTONE) == 1, "the hammer took " + hammer.drops);
		check(helper, star.fuel == 8 && star.count(Items.STONE_STAIRS) == 1, "the star took " + star.drops);
		helper.assertBlockPresent(Blocks.FURNACE, MIDDLE);
		helper.assertBlockPresent(Blocks.BEDROCK, MIDDLE.east());
		helper.succeed();
	}

	@GameTest
	public void aPlayerWhoMayNotBuildChangesNothing(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.setGameMode(GameType.ADVENTURE);
		check(helper, refused(helper, player), "in adventure mode");
		player.setGameMode(GameType.SURVIVAL);
		WorldBorder border = helper.getLevel().getWorldBorder();
		double x = border.getCenterX();
		double z = border.getCenterZ();
		double size = border.getSize();
		boolean outside;
		try {
			BlockPos middle = helper.absolutePos(MIDDLE);
			border.setCenter(middle.getX() + 1000.0, middle.getZ());
			border.setSize(16.0);
			outside = refused(helper, player);
		} finally {
			border.setCenter(x, z);
			border.setSize(size);
		}
		check(helper, outside, "outside the world border");
		check(helper, !refused(helper, player), "a player who may build is refused too");
		leave(player);
		helper.succeed();
	}

	/** Whether neither a hammer nor a catalyst changes the stone, and only the catalyst buys. */
	private static boolean refused(GameTestHelper helper, ServerPlayer player) {
		helper.setBlock(MIDDLE, Blocks.STONE);
		Session hammer = new Session(helper, player, 0, 1);
		hammer.run(AreaRule.hammer(Tool.HAMMER, cell(helper, MIDDLE), Face.UP, 1));
		Session catalyst = new Session(helper, player, 0, 1);
		catalyst.run(AreaRule.catalyst(cell(helper, MIDDLE), Face.UP, 0));
		return helper.getBlockState(MIDDLE).is(Blocks.STONE) && hammer.fuel == 0 && hammer.reagents == 1 && catalyst.fuel == COAL
				&& hammer.drops.isEmpty() && catalyst.drops.isEmpty();
	}

	@GameTest
	public void aCatalystTakesFlowingLavaAndNoSource(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		BlockState flowing = Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 3);
		setQuietly(helper, MIDDLE, flowing);
		setQuietly(helper, MIDDLE.east(), Blocks.LAVA.defaultBlockState());
		setQuietly(helper, MIDDLE.west(), Blocks.WATER.defaultBlockState());
		setQuietly(helper, MIDDLE.north(), Blocks.OBSIDIAN.defaultBlockState());
		setQuietly(helper, MIDDLE.south(), Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true));
		Session session = new Session(helper, player, 9, 0);
		session.run(AreaRule.catalyst(cell(helper, MIDDLE), Face.UP, 0));
		boolean gone = helper.getBlockState(MIDDLE).isAir();
		boolean kept = helper.getBlockState(MIDDLE.east()).is(Blocks.LAVA) && helper.getBlockState(MIDDLE.west()).is(Blocks.WATER)
				&& helper.getBlockState(MIDDLE.north()).is(Blocks.OBSIDIAN);
		boolean water = helper.getBlockState(MIDDLE.south()).is(Blocks.WATER);
		for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-1, 0, -1), MIDDLE.offset(1, 0, 1))) {
			setQuietly(helper, pos, Blocks.AIR.defaultBlockState());
		}
		leave(player);
		check(helper, gone, "the flowing lava stays");
		check(helper, kept, "a source or the obsidian is gone");
		check(helper, water, "the slab's water is gone");
		check(helper, session.fuel == 7 && session.drops.size() == 1 && session.count(Items.STONE_SLAB) == 1, "fuel " + session.fuel + ", given " + session.drops);
		helper.succeed();
	}

	@GameTest
	public void theKindsNameTheBlocksOfTheirTags(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		Cell middle = cell(helper, MIDDLE);
		List<Block> plants = List.of(Blocks.OAK_LEAVES, Blocks.VINE, Blocks.COBWEB, Blocks.SHORT_GRASS, Blocks.FERN, Blocks.DEAD_BUSH);
		for (Block plant : plants) {
			setQuietly(helper, MIDDLE, plant.defaultBlockState());
			check(helper, new Session(helper, player, 1, 0).run(AreaRule.shears(middle, 1)).steps().size() == 1, "the shears leave " + plant);
		}
		setQuietly(helper, MIDDLE, Blocks.CHERRY_LOG.defaultBlockState());
		setQuietly(helper, MIDDLE.above(), Blocks.CHERRY_LEAVES.defaultBlockState());
		Session axe = new Session(helper, player, 5, 0);
		check(helper, axe.run(AreaRule.axe(middle, 1)).steps().size() == 2 && axe.fuel == 4, "the axe left " + axe.fuel);
		setQuietly(helper, MIDDLE, Blocks.DEEPSLATE_IRON_ORE.defaultBlockState());
		setQuietly(helper, MIDDLE.above(), Blocks.IRON_ORE.defaultBlockState());
		check(helper, new Session(helper, player, 0, 0).run(AreaRule.oreVein(middle)).steps().size() == 1, "the vein ran into the other ore");
		setQuietly(helper, MIDDLE.above(), Blocks.AIR.defaultBlockState());
		setQuietly(helper, MIDDLE, Blocks.SAND.defaultBlockState());
		Session shovel = new Session(helper, player, 1, 0);
		check(helper, shovel.run(AreaRule.plane(Tool.SHOVEL, middle, Face.UP, 1)).steps().size() == 1 && shovel.fuel == 1, "the shovel left " + shovel.fuel);
		leave(player);
		helper.succeed();
	}

	@GameTest
	public void theOresOfRedPowerAreOneVein(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		List<Block> family = List.of(RedPowerOres.RUBY_ORE, RedPowerOres.SAPPHIRE_ORE, RedPowerOres.SILVER_ORE, RedPowerOres.TUNGSTEN_ORE,
				RedPowerOres.NIKOLITE_ORE, Blocks.EMERALD_ORE);
		List<Block> others = List.of(CoreBlocks.TIN_ORE, Blocks.DEEPSLATE_EMERALD_ORE, Blocks.COPPER_ORE);
		for (int first = 0; first < family.size(); first++) {
			for (int i = 0; i < family.size(); i++) {
				setQuietly(helper, new BlockPos(1 + i, 3, 3), family.get((first + i) % family.size()).defaultBlockState());
			}
			for (int i = 0; i < others.size(); i++) {
				setQuietly(helper, new BlockPos(1 + 2 * i, 4, 3), others.get(i).defaultBlockState());
			}
			Outcome outcome = new Session(helper, player, 0, 0).run(AreaRule.oreVein(cell(helper, new BlockPos(1, 3, 3))));
			check(helper, outcome.steps().size() == family.size(), "a vein from " + family.get(first) + " took " + outcome.steps().size());
			for (int i = 0; i < others.size(); i++) {
				helper.assertBlockPresent(others.get(i), new BlockPos(1 + 2 * i, 4, 3));
			}
		}
		Outcome tin = new Session(helper, player, 0, 0).run(AreaRule.oreVein(cell(helper, new BlockPos(1, 4, 3))));
		leave(player);
		check(helper, tin.steps().size() == 1, "a vein from tin took " + tin.steps().size());
		helper.succeed();
	}

	/** Up to 4096 linked blocks, in a column of 8 x 8 x 64, all of them in one tick. */
	@GameTest
	public void aVeinOfFourThousandBlocksFallsInOneTick(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		vein(helper, player, Blocks.IRON_ORE, 8);
		vein(helper, player, Blocks.IRON_ORE, 64);
		vein(helper, player, Blocks.GRAVEL, 64);
		vein(helper, player, Blocks.GRAVEL, 8);
		leave(player);
		helper.succeed();
	}

	private static void vein(GameTestHelper helper, ServerPlayer player, Block block, int height) {
		Cell first = cell(helper, BlockPos.ZERO.above(20));
		Shape column = Shape.box(first, 0, 0, 0, 7, height - 1, 7);
		put(helper, column, block);
		int size = 64 * height;
		Session session = new Session(helper, player, 0, size / COAL);
		long before = System.nanoTime();
		Outcome outcome = session.run(block == Blocks.GRAVEL ? AreaRule.gravelVein(first) : AreaRule.oreVein(first));
		LOGGER.info("a vein of {} blocks of {} took {} ms", outcome.steps().size(), block, (System.nanoTime() - before) / 1_000_000);
		put(helper, column, Blocks.AIR);
		check(helper, outcome.steps().size() == size && outcome.balance() == 0, block + ": " + outcome.steps().size() + " blocks, fuel " + outcome.balance());
		check(helper, outcome.purchases().size() == (block == Blocks.GRAVEL ? size / COAL : 0), "purchases " + outcome.purchases().size());
	}

	private static void put(GameTestHelper helper, Shape shape, Block block) {
		shape.walk((cell, start) -> helper.getLevel().setBlock(AreaBinding.pos(cell), block.defaultBlockState(),
				Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
	}

	private static int fallen(GameTestHelper helper, Item item) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(MIDDLE)).inflate(2.0)).stream()
				.filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
	}

	private static void setQuietly(GameTestHelper helper, BlockPos pos, BlockState state) {
		helper.getLevel().setBlock(helper.absolutePos(pos), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE);
	}

	private static Cell cell(GameTestHelper helper, BlockPos pos) {
		return AreaBinding.cell(helper.absolutePos(pos));
	}

	private static ServerPlayer join(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 6.0, 3.5)));
		return player;
	}

	private static void leave(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, Component.literal(message));
	}
}
