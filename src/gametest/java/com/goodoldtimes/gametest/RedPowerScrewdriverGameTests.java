package com.goodoldtimes.gametest;

import java.util.List;
import java.util.function.Consumer;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;

import com.goodoldtimes.redpower.RedPowerHandTools;
import com.goodoldtimes.redpower.Rotatable;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of RedPower 2's screwdriver, used through the game's own handling of a right click. */
public class RedPowerScrewdriverGameTests {
	/** The block clicked. */
	private static final BlockPos TARGET = new BlockPos(3, 2, 3);
	/** The most the game allows: the cooldown of an attack is over before its first tick. */
	private static final double NO_COOLDOWN_ATTACK_SPEED = 1024.0;
	/** Ticks a piston is given to extend. */
	private static final int EXTEND_TICKS = 10;
	private static final Identifier TURNTABLE_ID = Identifier.fromNamespaceAndPath("good-old-times-gametest", "turntable");
	private static final Block TURNTABLE = Registry.register(BuiltInRegistries.BLOCK, TURNTABLE_ID,
			new TurntableBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, TURNTABLE_ID))));
	private static final BlockEntityType<Turntable> TURNTABLE_TYPE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, TURNTABLE_ID,
			FabricBlockEntityTypeBuilder.create(Turntable::new, TURNTABLE).build());

	/** The block of {@link Turntable}. */
	private static final class TurntableBlock extends Block implements EntityBlock {
		private TurntableBlock(Properties properties) {
			super(properties);
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return new Turntable(pos, state);
		}
	}

	/** A stand-in for a block with a part that turns, and another rotation for a player who sneaks. */
	private static final class Turntable extends BlockEntity implements Rotatable {
		private int max = 3;
		private boolean aimed = true;
		private int part;
		private int plain;
		private int sneaked;

		private Turntable(BlockPos pos, BlockState state) {
			super(TURNTABLE_TYPE, pos, state);
		}

		@Override
		public int aimedPart(Player player, BlockHitResult hit) {
			return aimed ? Rotatable.super.aimedPart(player, hit) : NO_PART;
		}

		@Override
		public int maxRotation(int part, boolean sneaking) {
			return max;
		}

		@Override
		public int rotation(int part, boolean sneaking) {
			return sneaking ? sneaked : plain;
		}

		@Override
		public void rotate(int part, boolean sneaking, int rotation) {
			this.part = part;
			if (sneaking) {
				sneaked = rotation;
			} else {
				plain = rotation;
			}
		}
	}

	/** Clockwise from above, one use a turn; the delay is not touched, as the block's own use would do. */
	@GameTest
	public void repeaterTurnsAndKeepsItsDelay(GameTestHelper helper) {
		helper.setBlock(TARGET.below(), Blocks.STONE);
		helper.setBlock(TARGET, Blocks.REPEATER.defaultBlockState().setValue(RepeaterBlock.FACING, Direction.NORTH).setValue(RepeaterBlock.DELAY, 3));
		assertCycle(helper, RepeaterBlock.FACING, List.of(Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH));
		int delay = helper.getBlockState(TARGET).getValue(RepeaterBlock.DELAY);
		check(helper, delay == 3, "the delay became " + delay);
		helper.succeed();
	}

	/** A repeater locked from its side is free once that side is its input. */
	@GameTest
	public void turnedRepeaterLooksForItsLockAgain(GameTestHelper helper) {
		helper.setBlock(TARGET.below(), Blocks.STONE);
		helper.setBlock(TARGET.east().below(), Blocks.STONE);
		helper.setBlock(TARGET, Blocks.REPEATER.defaultBlockState().setValue(RepeaterBlock.FACING, Direction.NORTH));
		helper.setBlock(TARGET.east(), Blocks.REPEATER.defaultBlockState().setValue(RepeaterBlock.FACING, Direction.EAST)
				.setValue(RepeaterBlock.POWERED, true));
		check(helper, helper.getBlockState(TARGET).getValue(RepeaterBlock.LOCKED), "the repeater was not locked");
		withPlayer(helper, player -> {
			use(helper, player);
			BlockState turned = helper.getBlockState(TARGET);
			check(helper, turned.getValue(RepeaterBlock.FACING) == Direction.EAST && !turned.getValue(RepeaterBlock.LOCKED), "now " + turned);
		});
		helper.succeed();
	}

	/** Counterclockwise from above, and its screen does not open. */
	@GameTest
	public void dispenserTurnsWithoutOpening(GameTestHelper helper) {
		helper.setBlock(TARGET, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.NORTH));
		assertCycle(helper, DispenserBlock.FACING, List.of(Direction.WEST, Direction.SOUTH, Direction.EAST, Direction.NORTH));
		helper.succeed();
	}

	@GameTest
	public void verticalDispenserEntersTheCycle(GameTestHelper helper) {
		helper.setBlock(TARGET, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.DOWN));
		assertCycle(helper, DispenserBlock.FACING, List.of(Direction.NORTH));
		helper.setBlock(TARGET, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP));
		assertCycle(helper, DispenserBlock.FACING, List.of(Direction.SOUTH));
		helper.succeed();
	}

	@GameTest
	public void retractedPistonsTurn(GameTestHelper helper) {
		for (Block piston : List.of(Blocks.PISTON, Blocks.STICKY_PISTON)) {
			helper.setBlock(TARGET, piston.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.DOWN));
			assertCycle(helper, PistonBaseBlock.FACING,
					List.of(Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.DOWN));
		}
		helper.succeed();
	}

	/** The original left the head loose in the world; here nothing happens and nothing is spent. */
	@GameTest(maxTicks = 40)
	public void extendedPistonStaysWhole(GameTestHelper helper) {
		helper.setBlock(TARGET, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.UP));
		helper.setBlock(TARGET.east(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(EXTEND_TICKS, () -> {
			assertExtended(helper);
			withPlayer(helper, player -> {
				use(helper, player);
				assertExtended(helper);
				assertWear(helper, player, 0);
			});
			helper.succeed();
		});
	}

	private static void assertExtended(GameTestHelper helper) {
		BlockState base = helper.getBlockState(TARGET);
		check(helper, base.is(Blocks.PISTON) && base.getValue(PistonBaseBlock.EXTENDED) && base.getValue(PistonBaseBlock.FACING) == Direction.UP,
				"the base is " + base);
		BlockState head = helper.getBlockState(TARGET.above());
		check(helper, head.is(Blocks.PISTON_HEAD) && head.getValue(PistonHeadBlock.FACING) == Direction.UP, "the head is " + head);
	}

	/** Sneaking only changes which rotation of a part turns: a block of the game turns the same. */
	@GameTest
	public void aSneakingPlayerStillTurnsAGameBlock(GameTestHelper helper) {
		helper.setBlock(TARGET, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.NORTH));
		withPlayer(helper, player -> {
			player.setShiftKeyDown(true);
			use(helper, player);
			Direction facing = helper.getBlockState(TARGET).getValue(DispenserBlock.FACING);
			check(helper, facing == Direction.WEST, "it faces " + facing);
			assertWear(helper, player, 1);
		});
		helper.succeed();
	}

	/** In adventure mode the tool may change no block: neither the game's nor a part turns, and nothing is spent. */
	@GameTest
	public void anAdventurePlayerTurnsNothing(GameTestHelper helper) {
		withPlayer(helper, player -> {
			player.gameMode.changeGameModeForPlayer(GameType.ADVENTURE);
			helper.setBlock(TARGET, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.NORTH));
			check(helper, !player.mayUseItemAt(helper.absolutePos(TARGET), Direction.UP, player.getMainHandItem()), "the player of the test may build");
			use(helper, player);
			player.closeContainer();
			Direction facing = helper.getBlockState(TARGET).getValue(DispenserBlock.FACING);
			check(helper, facing == Direction.NORTH, "the dispenser faces " + facing);
			Turntable table = turntable(helper);
			use(helper, player);
			check(helper, table.plain == 0, "the part turned to " + table.plain);
			assertWear(helper, player, 0);
		});
		helper.succeed();
	}

	/** The dropper did not exist in 1.2.5: the click opens it as any item's would. */
	@GameTest
	public void otherBlocksKeepTheirOwnUse(GameTestHelper helper) {
		BlockState dropper = Blocks.DROPPER.defaultBlockState();
		helper.setBlock(TARGET, dropper);
		withPlayer(helper, player -> {
			use(helper, player);
			check(helper, helper.getBlockState(TARGET) == dropper, "the dropper became " + helper.getBlockState(TARGET));
			check(helper, player.containerMenu != player.inventoryMenu, "the dropper did not open");
			assertWear(helper, player, 0);
			player.closeContainer();
		});
		helper.succeed();
	}

	/** 0, 1, 2, 3 and 0 again, one use each; a sneaking player turns the other rotation. */
	@GameTest
	public void aRotatableBlockEntityTurns(GameTestHelper helper) {
		Turntable table = turntable(helper);
		withPlayer(helper, player -> {
			int[] rotations = {1, 2, 3, 0};
			for (int turn = 0; turn < rotations.length; turn++) {
				use(helper, player);
				check(helper, table.plain == rotations[turn], "turn " + (turn + 1) + " gave " + table.plain);
				assertWear(helper, player, turn + 1);
			}
			check(helper, table.part == 0 && table.sneaked == 0, "part " + table.part + ", sneaking rotation " + table.sneaked);
			player.setShiftKeyDown(true);
			use(helper, player);
			check(helper, table.sneaked == 1 && table.plain == 0, "sneaking gave " + table.sneaked + " and " + table.plain);
			assertWear(helper, player, 5);
		});
		helper.succeed();
	}

	/** Neither a part with no rotations nor a click that aims at no part turns or costs. */
	@GameTest
	public void aRotatableThatRefusesCostsNothing(GameTestHelper helper) {
		Turntable table = turntable(helper);
		withPlayer(helper, player -> {
			table.max = 0;
			use(helper, player);
			check(helper, table.plain == 0, "with no rotations it went to " + table.plain);
			assertWear(helper, player, 0);
			table.max = 3;
			table.aimed = false;
			use(helper, player);
			check(helper, table.plain == 0, "with no part aimed at it went to " + table.plain);
			assertWear(helper, player, 0);
		});
		helper.succeed();
	}

	private static Turntable turntable(GameTestHelper helper) {
		helper.setBlock(TARGET, TURNTABLE);
		return (Turntable) helper.getLevel().getBlockEntity(helper.absolutePos(TARGET));
	}

	/** 6 of damage in all, for 8 uses. */
	@GameTest
	public void hitCostsEightUses(GameTestHelper helper) {
		LivingEntity golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, TARGET);
		withPlayer(helper, player -> {
			ItemStack stack = player.getMainHandItem();
			// The player was not ticked with the item in hand: its attributes are set by hand, and the cooldown is taken out.
			Multimap<Holder<Attribute>, AttributeModifier> modifiers = HashMultimap.create();
			stack.forEachModifier(EquipmentSlot.MAINHAND, modifiers::put);
			player.getAttributes().addTransientAttributeModifiers(modifiers);
			player.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(NO_COOLDOWN_ATTACK_SPEED);
			float before = golem.getHealth();
			player.attack(golem);
			float lost = before - golem.getHealth();
			check(helper, Math.abs(lost - 6.0F) < 0.001F, "the hit took " + lost);
			assertWear(helper, player, 8);
		});
		golem.discard();
		helper.succeed();
	}

	/** The original's 200 and the one more 1.2.5 gave every tool. */
	@GameTest
	public void breaksOnTheTwoHundredAndFirstTurn(GameTestHelper helper) {
		helper.setBlock(TARGET, Blocks.DISPENSER);
		withPlayer(helper, player -> {
			for (int turn = 1; turn <= 200; turn++) {
				use(helper, player);
			}
			assertWear(helper, player, 200);
			use(helper, player);
			check(helper, player.getMainHandItem().isEmpty(), "still held after 201 turns: " + player.getMainHandItem());
		});
		helper.succeed();
	}

	/** As every item that wore out in 1.2.5, two of them make a better one in the grid. */
	@GameTest
	public void twoWornOnesCombine(GameTestHelper helper) {
		ItemStack worn = new ItemStack(RedPowerHandTools.SCREWDRIVER);
		worn.setDamageValue(150);
		CraftingInput input = CraftingInput.of(2, 1, List.of(worn, worn.copy()));
		ItemStack made = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
		check(helper, made.is(RedPowerHandTools.SCREWDRIVER) && made.getDamageValue() < 150, "two worn ones make " + made);
		helper.succeed();
	}

	/** The block at {@link #TARGET} faces each of {@code facings} in turn, for one use each, and no screen opens. */
	private static void assertCycle(GameTestHelper helper, EnumProperty<Direction> property, List<Direction> facings) {
		withPlayer(helper, player -> {
			for (int turn = 0; turn < facings.size(); turn++) {
				use(helper, player);
				Direction facing = helper.getBlockState(TARGET).getValue(property);
				check(helper, facing == facings.get(turn), "turn " + (turn + 1) + " faces " + facing + ", not " + facings.get(turn));
				assertWear(helper, player, turn + 1);
			}
			check(helper, player.containerMenu == player.inventoryMenu, "a screen opened");
		});
	}

	/** Runs {@code act} with a survival player beside {@link #TARGET} who holds a new screwdriver, and takes the player out. */
	private static void withPlayer(GameTestHelper helper, Consumer<ServerPlayer> act) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
			player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RedPowerHandTools.SCREWDRIVER));
			act.accept(player);
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
	}

	/** A right click on the top of {@link #TARGET}, as the server handles the one of a client. */
	private static void use(GameTestHelper helper, ServerPlayer player) {
		BlockPos pos = helper.absolutePos(TARGET);
		player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	private static void assertWear(GameTestHelper helper, Player player, int uses) {
		int wear = player.getMainHandItem().getDamageValue();
		check(helper, wear == uses, wear + " uses spent, not " + uses);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
