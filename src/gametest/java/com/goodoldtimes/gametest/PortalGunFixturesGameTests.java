package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.portalgun.DissolvingFieldBlock;
import com.goodoldtimes.portalgun.DissolvingFieldEmitterBlock;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.PortalGunFixtures;
import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.SignalIndicatorBlock;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.FieldRule;
import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Portal Gun: the dissolving field, the signal indicator and the launch plate. */
public class PortalGunFixturesGameTests {
	/**
	 * Two emitters placed on facing walls: the air, the snow layer and the fire between them become
	 * veil along their axis. An emitter is not placed on a top face, on glass or on leaves.
	 */
	@GameTest
	public void fieldFillsBetweenTwoEmitters(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.setBlock(new BlockPos(3, 1, 2), Blocks.STONE);
		helper.setBlock(new BlockPos(3, 2, 2), Blocks.SNOW);
		helper.setBlock(new BlockPos(4, 1, 2), Blocks.NETHERRACK);
		helper.setBlock(new BlockPos(4, 2, 2), Blocks.FIRE);
		field(helper, player, 2);
		for (int x = 2; x <= 5; x++) {
			BlockPos cell = new BlockPos(x, 2, 2);
			helper.assertBlockPresent(PortalGunFixtures.DISSOLVING_FIELD, cell);
			helper.assertBlockProperty(cell, DissolvingFieldBlock.AXIS, Direction.Axis.X);
		}
		helper.assertBlockProperty(new BlockPos(1, 2, 2), DissolvingFieldEmitterBlock.FACING, Direction.EAST);
		helper.assertBlockProperty(new BlockPos(6, 2, 2), DissolvingFieldEmitterBlock.FACING, Direction.WEST);

		helper.setBlock(new BlockPos(2, 1, 5), Blocks.GLASS);
		helper.setBlock(new BlockPos(5, 1, 5), Blocks.OAK_LEAVES);
		use(helper, player, emitter(), new BlockPos(2, 1, 5), Direction.EAST);
		use(helper, player, emitter(), new BlockPos(5, 1, 5), Direction.WEST);
		use(helper, player, emitter(), new BlockPos(0, 2, 2), Direction.UP);
		for (BlockPos cell : List.of(new BlockPos(3, 1, 5), new BlockPos(4, 1, 5), new BlockPos(0, 3, 2))) {
			helper.assertBlockPresent(Blocks.AIR, cell);
		}
		helper.succeed();
	}

	/** An emitter with nothing in front makes no veil, nor one that faces an emitter of the other axis. */
	@GameTest
	public void emitterAloneMakesNoField(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.setBlock(new BlockPos(0, 2, 2), Blocks.STONE);
		use(helper, player, emitter(), new BlockPos(0, 2, 2), Direction.EAST);
		helper.assertBlockPresent(PortalGunFixtures.DISSOLVING_FIELD_EMITTER, new BlockPos(1, 2, 2));
		helper.assertBlockPresent(Blocks.AIR, new BlockPos(2, 2, 2));

		helper.setBlock(new BlockPos(4, 2, 5), Blocks.STONE);
		helper.setBlock(new BlockPos(0, 2, 4), Blocks.STONE);
		use(helper, player, emitter(), new BlockPos(4, 2, 5), Direction.NORTH);
		use(helper, player, emitter(), new BlockPos(0, 2, 4), Direction.EAST);
		helper.assertBlockPresent(PortalGunFixtures.DISSOLVING_FIELD_EMITTER, new BlockPos(4, 2, 4));
		helper.assertBlockPresent(PortalGunFixtures.DISSOLVING_FIELD_EMITTER, new BlockPos(1, 2, 4));
		helper.assertBlockPresent(Blocks.AIR, new BlockPos(2, 2, 4));
		helper.succeed();
	}

	/**
	 * Breaking one emitter takes the whole row and leaves the other emitter; taking the wall of an
	 * emitter drops it as an item and takes the row too. The veil itself drops nothing.
	 */
	@GameTest
	public void breakingAnEmitterCollapsesTheField(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		field(helper, player, 2);
		field(helper, player, 5);
		helper.setBlock(new BlockPos(1, 2, 2), Blocks.AIR);
		helper.setBlock(new BlockPos(0, 2, 5), Blocks.AIR);
		helper.assertBlockPresent(Blocks.AIR, new BlockPos(1, 2, 5));
		for (int z : new int[] {2, 5}) {
			for (int x = 2; x <= 5; x++) {
				helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, 2, z));
			}
			helper.assertBlockPresent(PortalGunFixtures.DISSOLVING_FIELD_EMITTER, new BlockPos(6, 2, z));
		}
		helper.assertItemEntityCountIs(PortalGunFixtures.DISSOLVING_FIELD_EMITTER_ITEM, new BlockPos(1, 2, 5), 2.0, 1);
		helper.assertItemEntityNotPresent(PortalGunFixtures.DISSOLVING_FIELD_EMITTER_ITEM, new BlockPos(1, 2, 2), 1.5);
		helper.succeed();
	}

	/** A player in the veil loses both portals of a gun in the inventory, whatever is in hand; the gun stays. */
	@GameTest
	public void carryingAGunThroughTheFieldClosesItsPortals(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		field(helper, player, 2);
		ItemStack gun = selfGun(GunRule.Single.NONE);
		player.getInventory().setItem(20, gun);
		ChannelKey key = playerKey(player);
		openPair(helper, key);
		touch(helper, new BlockPos(3, 2, 2), player);
		check(helper, PortalNetwork.of(helper.getLevel()).mask(key) == 0, "mask " + PortalNetwork.of(helper.getLevel()).mask(key));
		check(helper, player.getInventory().getItem(20).is(PortalGun.PORTAL_GUN), "the field took the gun");
		helper.succeed();
	}

	/** A gun of one colour carried through closes its own colour and leaves the other. */
	@GameTest
	public void singleColourGunClosesOnlyItsColour(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		field(helper, player, 2);
		player.getInventory().setItem(3, selfGun(GunRule.Single.of(PortalColour.ORANGE)));
		ChannelKey key = playerKey(player);
		openPair(helper, key);
		touch(helper, new BlockPos(3, 2, 2), player);
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		int mask = network.mask(key);
		network.closeKey(helper.getLevel(), key);
		check(helper, mask == PortalColour.BLUE.bit(), "mask " + mask);
		helper.succeed();
	}

	/**
	 * A gun of a shared pair lying in the veil closes that pair as it ticks there, and stays; a gun
	 * of one pair per player has no player on the ground and closes nothing.
	 */
	@GameTest
	public void droppedGunInTheFieldClosesItsPortals(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		field(helper, player, 2);
		ServerLevel level = helper.getLevel();
		PortalNetwork network = PortalNetwork.of(level);
		ChannelKey self = playerKey(player);
		openPair(helper, self);
		touch(helper, new BlockPos(3, 2, 2), itemAt(helper, selfGun(GunRule.Single.NONE)));
		int selfMask = network.mask(self);
		network.closeKey(level, self);
		check(helper, selfMask == 3, "a dropped gun with no player closed portals: mask " + selfMask);

		ChannelKey shared = new ChannelKey(PortalChannel.COOP_A, "");
		openPair(helper, shared);
		ItemStack gun = new ItemStack(PortalGun.PORTAL_GUN);
		gun.set(PortalGun.CHANNEL, PortalChannel.COOP_A);
		ItemEntity dropped = itemAt(helper, gun);
		level.addFreshEntity(dropped);
		helper.runAfterDelay(3, () -> {
			int mask = network.mask(shared);
			network.closeKey(level, shared);
			check(helper, mask == 0, "mask " + mask);
			check(helper, dropped.isAlive(), "the field took the dropped gun");
			helper.succeed();
		});
	}

	/** An emitter with veil beside it closes the portals as the veil does; an emitter alone does not. */
	@GameTest
	public void touchingAnEmitterThatIsOnClosesThePortalsToo(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(20, selfGun(GunRule.Single.NONE));
		ChannelKey key = playerKey(player);
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		helper.setBlock(new BlockPos(0, 2, 2), Blocks.STONE);
		use(helper, player, emitter(), new BlockPos(0, 2, 2), Direction.EAST);
		openPair(helper, key);
		touch(helper, new BlockPos(1, 2, 2), player);
		int off = network.mask(key);
		helper.setBlock(new BlockPos(7, 2, 2), Blocks.STONE);
		use(helper, player, emitter(), new BlockPos(7, 2, 2), Direction.WEST);
		touch(helper, new BlockPos(1, 2, 2), player);
		int on = network.mask(key);
		network.closeKey(helper.getLevel(), key);
		check(helper, off == 3, "an emitter alone closed portals: mask " + off);
		check(helper, on == 0, "an emitter that is on left portals open: mask " + on);
		helper.succeed();
	}

	/** The field does not hold up sand: sand put right on the veil or on an emitter falls. */
	@GameTest
	public void sandAboveTheFieldFalls(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		field(helper, player, 2);
		for (int x : new int[] {1, 3}) {
			helper.setBlock(new BlockPos(x, 3, 2), Blocks.SAND);
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, 3, 2));
		}
		helper.assertEntitiesPresent(EntityTypes.FALLING_BLOCK, 2);
		helper.killAllEntitiesOfClass(FallingBlockEntity.class);
		helper.succeed();
	}

	/**
	 * The plate lights while the block behind it has a signal, or while glowstone under that block has
	 * a direct one; it is placed on no top face and on no glass.
	 */
	@GameTest(maxTicks = 40)
	public void indicatorLightsWhenTheBlockBehindIsPowered(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos cell = new BlockPos(2, 2, 2);
		indicator(helper, player);
		BlockPos overGlowstone = new BlockPos(5, 2, 2);
		helper.setBlock(new BlockPos(5, 1, 3), Blocks.GLOWSTONE);
		helper.setBlock(new BlockPos(5, 2, 3), Blocks.STONE);
		use(helper, player, new ItemStack(PortalGunFixtures.SIGNAL_INDICATOR_ITEM), new BlockPos(5, 2, 3), Direction.NORTH);

		helper.setBlock(new BlockPos(0, 2, 6), Blocks.GLASS);
		use(helper, player, new ItemStack(PortalGunFixtures.SIGNAL_INDICATOR_ITEM), new BlockPos(0, 2, 6), Direction.NORTH);
		helper.assertBlockPresent(Blocks.AIR, new BlockPos(0, 2, 5));
		use(helper, player, new ItemStack(PortalGunFixtures.SIGNAL_INDICATOR_ITEM), new BlockPos(2, 2, 3), Direction.UP);
		helper.assertBlockPresent(Blocks.AIR, new BlockPos(2, 3, 3));

		helper.startSequence()
				.thenIdle(3)
				.thenExecute(() -> {
					helper.assertBlockProperty(cell, SignalIndicatorBlock.LIT, false);
					helper.assertBlockProperty(overGlowstone, SignalIndicatorBlock.LIT, false);
					helper.setBlock(new BlockPos(2, 2, 4), Blocks.REDSTONE_BLOCK);
					// A lever on the glowstone's far side gives it a direct signal, and the stone above it none.
					helper.setBlock(new BlockPos(5, 1, 4), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL)
							.setValue(LeverBlock.FACING, Direction.SOUTH).setValue(LeverBlock.POWERED, true));
				})
				.thenIdle(3)
				.thenExecute(() -> {
					helper.assertBlockProperty(cell, SignalIndicatorBlock.LIT, true);
					helper.assertBlockProperty(overGlowstone, SignalIndicatorBlock.LIT, true);
					helper.setBlock(new BlockPos(2, 2, 4), Blocks.AIR);
					helper.setBlock(new BlockPos(5, 1, 4), Blocks.AIR);
				})
				.thenIdle(3)
				.thenExecute(() -> {
					helper.assertBlockProperty(cell, SignalIndicatorBlock.LIT, false);
					helper.assertBlockProperty(overGlowstone, SignalIndicatorBlock.LIT, false);
				})
				.thenSucceed();
	}

	/** Dust beside the block behind the plate changes its power, and nobody tells the plate: it still follows, both ways. */
	@GameTest(maxTicks = 40)
	public void indicatorFollowsASignalThatGivesItNoNeighbourUpdate(GameTestHelper helper) {
		BlockPos cell = new BlockPos(2, 2, 2);
		indicator(helper, helper.makeMockPlayer(GameType.SURVIVAL));
		BlockPos dust = new BlockPos(3, 2, 3);
		helper.setBlock(dust.below(), Blocks.STONE);
		BlockState line = Blocks.REDSTONE_WIRE.defaultBlockState().setValue(RedstoneWireBlock.EAST, RedstoneSide.SIDE)
				.setValue(RedstoneWireBlock.WEST, RedstoneSide.SIDE);
		int silent = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE;
		helper.setBlock(dust, line, silent);
		helper.startSequence()
				.thenIdle(3)
				.thenExecute(() -> {
					helper.assertBlockProperty(cell, SignalIndicatorBlock.LIT, false);
					helper.setBlock(dust, line.setValue(RedstoneWireBlock.POWER, 15), silent);
				})
				.thenIdle(3)
				.thenExecute(() -> {
					helper.assertBlockProperty(cell, SignalIndicatorBlock.LIT, true);
					helper.setBlock(dust, line, silent);
				})
				.thenIdle(3)
				.thenExecute(() -> helper.assertBlockProperty(cell, SignalIndicatorBlock.LIT, false))
				.thenSucceed();
	}

	/** Without its wall the plate leaves the world and drops itself once. */
	@GameTest
	public void indicatorPopsOffWithoutItsWall(GameTestHelper helper) {
		BlockPos cell = new BlockPos(2, 2, 2);
		indicator(helper, helper.makeMockPlayer(GameType.SURVIVAL));
		helper.setBlock(new BlockPos(2, 2, 3), Blocks.AIR);
		helper.assertBlockPresent(Blocks.AIR, cell);
		helper.assertItemEntityCountIs(PortalGunFixtures.SIGNAL_INDICATOR_ITEM, cell, 2.0, 1);
		helper.succeed();
	}

	/** A plate at (2, 2, 2) on the stone at (2, 2, 3). */
	private static void indicator(GameTestHelper helper, Player player) {
		helper.setBlock(new BlockPos(2, 2, 3), Blocks.STONE);
		use(helper, player, new ItemStack(PortalGunFixtures.SIGNAL_INDICATOR_ITEM), new BlockPos(2, 2, 3), Direction.NORTH);
		helper.assertBlockPresent(PortalGunFixtures.SIGNAL_INDICATOR, new BlockPos(2, 2, 2));
	}

	/** Emitters on stone at (0, 2, z) and (7, 2, z), so the gap of four cells, x 2 to 5, is within reach. */
	private static void field(GameTestHelper helper, Player player, int z) {
		check(helper, FieldRule.REACH >= 4, "reach " + FieldRule.REACH);
		helper.setBlock(new BlockPos(0, 2, z), Blocks.STONE);
		helper.setBlock(new BlockPos(7, 2, z), Blocks.STONE);
		use(helper, player, emitter(), new BlockPos(0, 2, z), Direction.EAST);
		use(helper, player, emitter(), new BlockPos(7, 2, z), Direction.WEST);
	}

	private static ItemStack emitter() {
		return new ItemStack(PortalGunFixtures.DISSOLVING_FIELD_EMITTER_ITEM);
	}

	private static ItemStack selfGun(GunRule.Single single) {
		ItemStack gun = new ItemStack(PortalGun.PORTAL_GUN);
		gun.set(PortalGun.CHANNEL, PortalChannel.SELF);
		gun.set(PortalGun.SINGLE, single);
		return gun;
	}

	private static ChannelKey playerKey(Player player) {
		return new ChannelKey(PortalChannel.SELF, player.getName().getString());
	}

	/** Opens both portals of {@code key} on two stone walls at z 7, away from the fields. */
	private static void openPair(GameTestHelper helper, ChannelKey key) {
		for (PortalColour colour : PortalColour.values()) {
			int x = colour == PortalColour.BLUE ? 1 : 5;
			helper.setBlock(new BlockPos(x, 1, 7), Blocks.STONE);
			helper.setBlock(new BlockPos(x, 2, 7), Blocks.STONE);
			check(helper, PortalNetwork.of(helper.getLevel()).open(helper.getLevel(), key, colour, helper.absolutePos(new BlockPos(x, 2, 7)),
					Direction.NORTH, 0.0F).isPresent(), colour + " did not open");
		}
	}

	private static ItemEntity itemAt(GameTestHelper helper, ItemStack stack) {
		Vec3 at = helper.absoluteVec(new Vec3(3.5, 2.2, 2.5));
		return new ItemEntity(helper.getLevel(), at.x, at.y, at.z, stack, 0.0, 0.0, 0.0);
	}

	/** What the game does each tick an entity overlaps the cell. */
	private static void touch(GameTestHelper helper, BlockPos cell, Entity entity) {
		BlockPos pos = helper.absolutePos(cell);
		BlockState state = helper.getLevel().getBlockState(pos);
		state.entityInside(helper.getLevel(), pos, entity, InsideBlockEffectApplier.NOOP, true);
	}

	/** A use of {@code stack} on {@code face} of the block at {@code clicked}. */
	private static void use(GameTestHelper helper, Player player, ItemStack stack, BlockPos clicked, Direction face) {
		BlockPos pos = helper.absolutePos(clicked);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false)));
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
