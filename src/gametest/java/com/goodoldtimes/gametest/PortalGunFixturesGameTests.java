package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.portalgun.DissolvingFieldBlock;
import com.goodoldtimes.portalgun.DissolvingFieldEmitterBlock;
import com.goodoldtimes.portalgun.FixturePayloads;
import com.goodoldtimes.portalgun.LaunchPlateBlock;
import com.goodoldtimes.portalgun.LaunchPlateBlockEntity;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.PortalGunFixtures;
import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.PortalProjectileEntity;
import com.goodoldtimes.portalgun.SignalIndicatorBlock;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.FieldRule;
import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.PlateRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.goodoldtimes.portalgun.rule.PortalPlane;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.level.storage.TagValueInput;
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

	/**
	 * One item per indicator broken by a player, in survival and in creative, or replaced by a
	 * command's block; a change of its light drops none.
	 */
	@GameTest
	public void indicatorDropsOneItemHoweverRemoved(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, new BlockPos(2, 2, 0));
		BlockPos cell = new BlockPos(2, 2, 2);
		BlockPos at = helper.absolutePos(cell);
		helper.setBlock(new BlockPos(2, 2, 3), Blocks.STONE);
		BlockState state = PortalGunFixtures.SIGNAL_INDICATOR.defaultBlockState();
		for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
			helper.setBlock(cell, state);
			player.setGameMode(mode);
			check(helper, player.gameMode.destroyBlock(at), "not broken in " + mode);
			helper.assertItemEntityCountIs(PortalGunFixtures.SIGNAL_INDICATOR_ITEM, cell, 2.0, 1);
			helper.killAllEntitiesOfClass(ItemEntity.class);
		}
		helper.setBlock(cell, state);
		helper.setBlock(cell, state.setValue(SignalIndicatorBlock.LIT, true));
		helper.assertItemEntityCountIs(PortalGunFixtures.SIGNAL_INDICATOR_ITEM, cell, 2.0, 0);
		helper.setBlock(cell, Blocks.AIR);
		helper.assertItemEntityCountIs(PortalGunFixtures.SIGNAL_INDICATOR_ITEM, cell, 2.0, 1);
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/**
	 * Taken without telling the neighbours: the plate's top cell still drops its item at once and the
	 * bottom one nothing, while the indicator, which has no block entity, drops nothing at all.
	 */
	@GameTest
	public void removalWithoutNeighbourUpdates(GameTestHelper helper) {
		BlockPos bottom = floorPlate(helper);
		BlockPos indicator = new BlockPos(0, 2, 0);
		helper.setBlock(indicator.south(), Blocks.STONE);
		helper.setBlock(indicator, PortalGunFixtures.SIGNAL_INDICATOR);
		helper.setBlock(indicator, Blocks.AIR, Block.UPDATE_CLIENTS);
		helper.assertItemEntityCountIs(PortalGunFixtures.SIGNAL_INDICATOR_ITEM, indicator, 2.0, 0);

		helper.setBlock(bottom, Blocks.AIR, Block.UPDATE_CLIENTS);
		helper.assertItemEntityCountIs(PortalGunFixtures.LAUNCH_PLATE_ITEM, bottom, 4.0, 0);
		helper.setBlock(bottom.south(), Blocks.AIR, Block.UPDATE_CLIENTS);
		helper.assertItemEntityCountIs(PortalGunFixtures.LAUNCH_PLATE_ITEM, bottom, 4.0, 1);
		helper.succeed();
	}

	/**
	 * On a floor the clicked cell is the first and the next one ahead of the player the top, with the
	 * type of that direction, for the four directions; one cell without support and nothing is placed.
	 */
	@GameTest
	public void plateTakesTwoCellsByThePlayersYaw(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos first = new BlockPos(3, 2, 3);
		floor(helper, 3, 3, 1);
		for (Direction ahead : Direction.Plane.HORIZONTAL) {
			plate(helper, player, first.below(), Direction.UP, ahead.toYRot(), 0.0F);
			BlockPos second = first.relative(ahead);
			PortalPlane firstPlane = plateAt(helper, first).plane();
			int type = switch (ahead) {
				case NORTH -> 1;
				case WEST -> 2;
				case SOUTH -> 3;
				default -> 4;
			};
			check(helper, firstPlane.equals(new PortalPlane(PortalPlane.FLOOR, type, false)), ahead + ": first " + firstPlane);
			check(helper, plateAt(helper, second).plane().equals(new PortalPlane(PortalPlane.FLOOR, type, true)),
					ahead + ": second " + plateAt(helper, second).plane());
			check(helper, helper.absolutePos(second).equals(plateAt(helper, first).pair())
					&& helper.absolutePos(first).equals(plateAt(helper, second).pair()), ahead + ": the cells do not point at each other");
			helper.assertBlockProperty(first, LaunchPlateBlock.FACE, Direction.DOWN);
			helper.setBlock(first, Blocks.AIR);
			helper.assertBlockPresent(Blocks.AIR, second);
		}
		helper.setBlock(new BlockPos(3, 1, 4), Blocks.GLASS);
		plate(helper, player, first.below(), Direction.UP, 0.0F, 0.0F);
		helper.assertBlockPresent(Blocks.AIR, first);
		helper.assertBlockPresent(Blocks.AIR, first.south());
		helper.killAllEntitiesOfClass(ItemEntity.class);
		helper.succeed();
	}

	/** On a wall the second cell is above when the player looks up and below when not; the clicked one is the top one either way. */
	@GameTest
	public void wallPlateGoesUpWhenThePlayerLooksUp(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (int y = 1; y <= 3; y++) {
			helper.setBlock(new BlockPos(3, y, 4), Blocks.STONE);
		}
		BlockPos clicked = new BlockPos(3, 2, 3);
		plate(helper, player, new BlockPos(3, 2, 4), Direction.NORTH, 0.0F, -10.0F);
		helper.assertBlockPresent(PortalGunFixtures.LAUNCH_PLATE, clicked.above());
		helper.assertBlockPresent(Blocks.AIR, clicked.below());
		check(helper, plateAt(helper, clicked).plane().equals(new PortalPlane(PortalPlane.WALL, 3, true)), "plane " + plateAt(helper, clicked).plane());
		helper.assertBlockProperty(clicked, LaunchPlateBlock.FACE, Direction.SOUTH);
		helper.setBlock(clicked, Blocks.AIR);

		plate(helper, player, new BlockPos(3, 2, 4), Direction.NORTH, 0.0F, 0.0F);
		helper.assertBlockPresent(PortalGunFixtures.LAUNCH_PLATE, clicked.below());
		helper.assertBlockPresent(Blocks.AIR, clicked.above());
		check(helper, plateAt(helper, clicked).plane().top() && !plateAt(helper, clicked.below()).plane().top(), "the clicked cell is not the top one");
		helper.succeed();
	}

	/** The support of one cell goes: both cells leave and one item drops. */
	@GameTest
	public void plateLeavesWhenItsSupportGoes(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos first = new BlockPos(3, 2, 3);
		floor(helper, 3, 3, 1);
		plate(helper, player, first.below(), Direction.UP, 0.0F, 0.0F);
		helper.setBlock(first.south().below(), Blocks.AIR);
		helper.assertBlockPresent(Blocks.AIR, first);
		helper.assertBlockPresent(Blocks.AIR, first.south());
		helper.assertItemEntityCountIs(PortalGunFixtures.LAUNCH_PLATE_ITEM, first, 4.0, 1);
		helper.succeed();
	}

	/** Either cell broken, with no drop asked for as in creative, takes the other and drops one plate. */
	@GameTest
	public void breakingEitherCellDropsOnePlate(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos first = new BlockPos(3, 2, 3);
		floor(helper, 3, 3, 1);
		for (BlockPos broken : List.of(first, first.south())) {
			plate(helper, player, first.below(), Direction.UP, 0.0F, 0.0F);
			helper.assertBlockPresent(PortalGunFixtures.LAUNCH_PLATE, first.south());
			helper.getLevel().destroyBlock(helper.absolutePos(broken), false, player, Block.UPDATE_LIMIT);
			helper.assertBlockPresent(Blocks.AIR, first);
			helper.assertBlockPresent(Blocks.AIR, first.south());
			helper.assertItemEntityCountIs(PortalGunFixtures.LAUNCH_PLATE_ITEM, first, 4.0, 1);
			helper.killAllEntitiesOfClass(ItemEntity.class);
		}
		helper.succeed();
	}

	/** The top cell taken with no neighbour update drops the item; the bottom one notices by itself, goes and drops nothing more. */
	@GameTest
	public void bottomCellLeavesWhenTheTopWentUnannounced(GameTestHelper helper) {
		BlockPos bottom = floorPlate(helper);
		check(helper, !plateAt(helper, bottom).plane().top(), "the first cell is the top one");
		checkLoneCellLeaves(helper, bottom.south(), bottom);
	}

	/** The bottom cell taken with no neighbour update drops nothing; the top one notices by itself, goes and drops the item. */
	@GameTest
	public void topCellLeavesWhenTheBottomWentUnannounced(GameTestHelper helper) {
		BlockPos bottom = floorPlate(helper);
		check(helper, plateAt(helper, bottom.south()).plane().top(), "the second cell is not the top one");
		checkLoneCellLeaves(helper, bottom, bottom.south());
	}

	/** A cell whose other one is in a chunk that is not loaded stays: that one is not known to be gone. */
	@GameTest
	public void cellWithItsOtherUnloadedStays(GameTestHelper helper) {
		BlockPos cell = new BlockPos(3, 2, 3);
		helper.setBlock(cell.below(), Blocks.STONE);
		helper.setBlock(cell, PortalGunFixtures.LAUNCH_PLATE);
		LaunchPlateBlockEntity plate = plateAt(helper, cell);
		BlockPos far = helper.absolutePos(cell).east(100_000);
		CompoundTag tag = plate.getUpdateTag(helper.getLevel().registryAccess());
		tag.store("pair", BlockPos.CODEC, far);
		plate.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					helper.assertBlockPresent(PortalGunFixtures.LAUNCH_PLATE, cell);
					check(helper, far.equals(plate.pair()), "pair " + plate.pair());
					check(helper, !helper.getLevel().hasChunkAt(far), "the far chunk was loaded");
				})
				.thenSucceed();
	}

	/** {@code gone} is taken without telling its neighbours, then {@code left} leaves, with one item in all. */
	private static void checkLoneCellLeaves(GameTestHelper helper, BlockPos gone, BlockPos left) {
		helper.setBlock(gone, Blocks.AIR, Block.UPDATE_CLIENTS);
		helper.assertBlockPresent(PortalGunFixtures.LAUNCH_PLATE, left);
		helper.startSequence()
				.thenIdle(3)
				.thenExecute(() -> {
					helper.assertBlockPresent(Blocks.AIR, left);
					helper.assertItemEntityCountIs(PortalGunFixtures.LAUNCH_PLATE_ITEM, left, 4.0, 1);
				})
				.thenSucceed();
	}

	/** A new plate has strengths 3 and 3 and needs no power; every field comes back from the update tag, which is what is saved. */
	@GameTest
	public void plateDataSurvivesSaving(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos first = new BlockPos(3, 2, 3);
		floor(helper, 3, 3, 1);
		plate(helper, player, first.below(), Direction.UP, 90.0F, 0.0F);
		LaunchPlateBlockEntity plate = plateAt(helper, first.west());
		check(helper, plate.horizontal() == 3 && plate.vertical() == 3 && !plate.needsPower(), "a new plate has other options");
		plate.setOptions(5, 1, true);
		CompoundTag tag = plate.getUpdateTag(helper.getLevel().registryAccess());
		for (String key : List.of("set", "type", "top", "pair", "horizontal", "vertical", "needs_power")) {
			check(helper, tag.contains(key), key + " is not in " + tag);
		}
		LaunchPlateBlockEntity loaded = new LaunchPlateBlockEntity(plate.getBlockPos(), plate.getBlockState());
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		check(helper, loaded.plane().equals(new PortalPlane(PortalPlane.FLOOR, 2, true)), "plane " + loaded.plane());
		check(helper, helper.absolutePos(first).equals(loaded.pair()), "pair " + loaded.pair());
		check(helper, loaded.horizontal() == 5 && loaded.vertical() == 1 && loaded.needsPower(), "options from " + tag);
		helper.succeed();
	}

	/**
	 * An item resting on a floor plate is first lifted by the rule's lift, then leaves with exactly the
	 * rule's speed; both cells show the launch and stop after the rule's time.
	 */
	@GameTest(maxTicks = 80)
	public void floorPlateThrowsAnItemWithTheRuleSpeeds(GameTestHelper helper) {
		BlockPos first = floorPlate(helper);
		ItemEntity item = plateItem(helper, first);
		double y = item.getY();
		item.setOnGround(true);
		touch(helper, first, item);
		check(helper, Math.abs(item.getY() - y - PlateRule.LIFT_FLOOR) < 1.0E-6 && !item.onGround(), "lifted by " + (item.getY() - y));
		check(helper, item.getDeltaMovement().lengthSqr() == 0.0, "launched on the first contact: " + item.getDeltaMovement());
		helper.assertBlockProperty(first, LaunchPlateBlock.LAUNCHING, false);

		item.setDeltaMovement(0.3, -0.2, 0.1);
		touch(helper, first, item);
		checkLaunch(helper, item, PlateRule.launch(PortalPlane.FLOOR, 3, PlateRule.DEFAULT_HORIZONTAL, PlateRule.DEFAULT_VERTICAL, false));
		helper.assertBlockProperty(first, LaunchPlateBlock.LAUNCHING, true);
		helper.assertBlockProperty(first.south(), LaunchPlateBlock.LAUNCHING, true);
		item.discard();
		helper.startSequence()
				.thenIdle(PlateRule.ANIMATION - 3)
				.thenExecute(() -> helper.assertBlockProperty(first, LaunchPlateBlock.LAUNCHING, true))
				.thenIdle(6)
				.thenExecute(() -> {
					helper.assertBlockProperty(first, LaunchPlateBlock.LAUNCHING, false);
					helper.assertBlockProperty(first.south(), LaunchPlateBlock.LAUNCHING, false);
				})
				.thenSucceed();
	}

	/** With the redstone option on, nothing is thrown until either cell has a signal: here the one that is not touched. */
	@GameTest
	public void plateThatNeedsRedstoneWaitsForPower(GameTestHelper helper) {
		BlockPos first = floorPlate(helper);
		plateAt(helper, first).setOptions(3, 3, true);
		plateAt(helper, first.south()).setOptions(3, 3, true);
		ItemEntity item = plateItem(helper, first);
		touch(helper, first, item);
		check(helper, item.getDeltaMovement().lengthSqr() == 0.0, "launched with no signal: " + item.getDeltaMovement());
		helper.setBlock(first.south(2), Blocks.REDSTONE_BLOCK);
		touch(helper, first, item);
		checkLaunch(helper, item, PlateRule.launch(PortalPlane.FLOOR, 3, 3, 3, false));
		helper.succeed();
	}

	/** A living entity in the air leaves with the rule's speed after one tick of gravity and drag, a player's server side included. */
	@GameTest
	public void livingThingsLeaveWithOneTickOfDrag(GameTestHelper helper) {
		BlockPos first = floorPlate(helper);
		PlateRule.Launch expected = PlateRule.afterAirTick(PlateRule.launch(PortalPlane.FLOOR, 3, 3, 3, true));
		Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(first));
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, Vec3.atBottomCenterOf(first));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(at);
		for (Entity entity : List.of(cow, player)) {
			entity.setOnGround(false);
			touch(helper, first, entity);
			checkLaunch(helper, entity, expected);
		}
		Vec3 known = player.getKnownMovement();
		check(helper, known.equals(player.getDeltaMovement()), "the server reads " + known + " for the player");
		cow.discard();
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/**
	 * A player standing on a floor plate: the first contact only teleports it up by the lift, and the
	 * second sends the launch's speed, after the teleport, whose own speed would undo it.
	 */
	@GameTest
	public void playerGetsTheLaunchAfterTheLift(GameTestHelper helper) {
		BlockPos first = floorPlate(helper);
		ServerPlayer player = playerAt(helper, first);
		player.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(first)));
		double y = player.getY();
		player.setOnGround(true);
		List<Packet<?>> sent = sentTo(helper, player);
		touch(helper, first, player);
		check(helper, sent.size() == 1 && sent.getFirst() instanceof ClientboundPlayerPositionPacket position
				&& Math.abs(position.change().position().y - y - PlateRule.LIFT_FLOOR) < 1.0E-6, "the lift sent " + sent);
		check(helper, Math.abs(player.getY() - y - PlateRule.LIFT_FLOOR) < 1.0E-6 && !player.onGround(), "lifted by " + (player.getY() - y));

		touch(helper, first, player);
		PlateRule.Launch expected = PlateRule.afterAirTick(PlateRule.launch(PortalPlane.FLOOR, 3, 3, 3, true));
		List<ClientboundSetEntityMotionPacket> motions = sent.subList(1, sent.size()).stream()
				.filter(ClientboundSetEntityMotionPacket.class::isInstance).map(ClientboundSetEntityMotionPacket.class::cast).toList();
		check(helper, motions.size() == 1 && motions.getFirst().id() == player.getId()
				&& motions.getFirst().movement().equals(new Vec3(expected.vx(), expected.vy(), expected.vz())), "after the lift came " + sent);
		check(helper, sent.stream().filter(ClientboundPlayerPositionPacket.class::isInstance).count() == 1, "teleported again: " + sent);
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/** Everything the server sends a player from now on, in order. */
	private static List<Packet<?>> sentTo(GameTestHelper helper, ServerPlayer player) {
		List<Packet<?>> sent = new ArrayList<>();
		// The constructor makes itself the player's connection.
		new ServerGamePacketListenerImpl(helper.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND), player,
				CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
			@Override
			public void send(Packet<?> packet) {
				sent.add(packet);
			}
		};
		return sent;
	}

	/**
	 * A cow thrown straight up by the weakest plate, with a fall distance that would hurt it: the plate
	 * clears it once the cow stops rising, so the landing on the stone does not hurt. The way down
	 * from the top still counts, as in the original.
	 */
	@GameTest(maxTicks = 100)
	public void launchedCowLandsUnhurt(GameTestHelper helper) {
		BlockPos first = floorPlate(helper);
		plateAt(helper, first).setOptions(0, 1, false);
		plateAt(helper, first.south()).setOptions(0, 1, false);
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, Vec3.atBottomCenterOf(first));
		float health = cow.getHealth();
		boolean[] thrown = {false};
		helper.onEachTick(() -> {
			double vy = cow.getDeltaMovement().y;
			if (!thrown[0] && vy > 0.2) {
				thrown[0] = true;
				cow.fallDistance = 20.0;
			}
			// On its way down the plate goes, so that the cow lands on the stone instead of flying again.
			if (thrown[0] && vy < -0.2 && helper.getBlockState(first).is(PortalGunFixtures.LAUNCH_PLATE)) {
				helper.setBlock(first, Blocks.AIR);
			}
		});
		helper.succeedWhen(() -> {
			check(helper, thrown[0] && helper.getBlockState(first).isAir(), "the cow has not flown");
			check(helper, cow.onGround(), "the cow is in the air");
			check(helper, cow.isAlive() && cow.getHealth() == health, "health " + cow.getHealth() + " of " + health);
		});
	}

	/** A plate on a ceiling launches at once, with no lift, and downwards; it wants the entity against it. */
	@GameTest
	public void ceilingPlatePushesDown(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos first = new BlockPos(3, 3, 3);
		helper.setBlock(first.above(), Blocks.STONE);
		helper.setBlock(first.above().south(), Blocks.STONE);
		plate(helper, player, first.above(), Direction.DOWN, 0.0F, 0.0F);
		ItemEntity item = plateItem(helper, first);
		touch(helper, first, item);
		check(helper, item.getDeltaMovement().lengthSqr() == 0.0, "launched away from the ceiling");
		item.setDeltaMovement(0.0, 0.9, 0.0);
		item.setOnGround(true);
		touch(helper, first, item);
		PlateRule.Launch expected = PlateRule.launch(PortalPlane.CEILING, 3, 3, 3, false);
		check(helper, expected.vy() < 0.0, "the rule pushes up: " + expected);
		checkLaunch(helper, item, expected);
		helper.succeed();
	}

	/** An arrow and the gun's shot keep their speed in a plate cell. */
	@GameTest
	public void plateIgnoresAnArrow(GameTestHelper helper) {
		BlockPos first = floorPlate(helper);
		Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(first));
		Arrow arrow = new Arrow(EntityTypes.ARROW, helper.getLevel());
		PortalProjectileEntity shot = new PortalProjectileEntity(PortalGun.PORTAL_PROJECTILE, helper.getLevel());
		for (Entity entity : List.of(arrow, shot)) {
			entity.setPos(at);
			entity.setDeltaMovement(0.0, -0.5, 0.0);
			touch(helper, first, entity);
			check(helper, entity.getDeltaMovement().equals(new Vec3(0.0, -0.5, 0.0)), entity + " left with " + entity.getDeltaMovement());
		}
		helper.assertBlockProperty(first, LaunchPlateBlock.LAUNCHING, false);
		helper.succeed();
	}

	/** The answer of the plate's screen reaches both cells, whichever it names. */
	@GameTest
	public void plateAnswerWritesBothCells(GameTestHelper helper) {
		BlockPos clicked = wallPlate(helper);
		ServerPlayer player = playerAt(helper, clicked);
		answer(helper, player, clicked.below(), 5, 1, true);
		for (BlockPos cell : List.of(clicked, clicked.below())) {
			checkOptions(helper, cell, 5, 1, true);
		}
		answer(helper, player, clicked, 5, 0, false);
		checkOptions(helper, clicked.below(), 5, 0, false);
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/**
	 * A strength outside 0 to 5, a distant player and a dead one change nothing; 0 on a wall plate's
	 * horizontal axis keeps that strength and writes the rest.
	 */
	@GameTest
	public void plateAnswerOutOfRangeIsIgnored(GameTestHelper helper) {
		BlockPos clicked = wallPlate(helper);
		ServerPlayer player = playerAt(helper, clicked);
		answer(helper, player, clicked, 6, 1, true);
		answer(helper, player, clicked, 4, -1, true);
		checkOptions(helper, clicked, 3, 3, false);
		player.setPos(helper.absoluteVec(Vec3.atCenterOf(clicked).add(0.0, 20.0, 0.0)));
		answer(helper, player, clicked, 4, 1, true);
		checkOptions(helper, clicked, 3, 3, false);
		player.setPos(helper.absoluteVec(Vec3.atCenterOf(clicked)));
		answer(helper, player, clicked, 0, 1, true);
		checkOptions(helper, clicked, 3, 1, true);
		checkOptions(helper, clicked.below(), 3, 1, true);
		player.setHealth(0.0F);
		answer(helper, player, clicked, 4, 4, false);
		checkOptions(helper, clicked, 3, 1, true);
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/** A player in adventure mode changes nothing; the same answer in survival is written. */
	@GameTest
	public void plateAnswerFromAnAdventurePlayerIsIgnored(GameTestHelper helper) {
		BlockPos clicked = wallPlate(helper);
		ServerPlayer player = playerAt(helper, clicked);
		player.setGameMode(GameType.ADVENTURE);
		answer(helper, player, clicked, 5, 1, true);
		checkOptions(helper, clicked, 3, 3, false);
		player.setGameMode(GameType.SURVIVAL);
		answer(helper, player, clicked, 5, 1, true);
		checkOptions(helper, clicked, 5, 1, true);
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/** Each of the four payloads comes back whole from its codec. */
	@GameTest
	public void fixturePayloadsSurviveTheirCodecs(GameTestHelper helper) {
		BlockPos pos = new BlockPos(-5, 70, 12);
		checkCodec(helper, FixturePayloads.PlateOpen.CODEC, new FixturePayloads.PlateOpen(pos, PortalPlane.WALL, 5, 1, true));
		checkCodec(helper, FixturePayloads.PlateSet.CODEC, new FixturePayloads.PlateSet(pos, 5, 1, true));
		checkCodec(helper, FixturePayloads.CheckpointOpen.CODEC, new FixturePayloads.CheckpointOpen(pos, true, 2, false, true, false, 3));
		checkCodec(helper, FixturePayloads.CheckpointSet.CODEC, new FixturePayloads.CheckpointSet(pos, false, 1, true, false, true, 2));
		helper.succeed();
	}

	private static <T> void checkCodec(GameTestHelper helper, StreamCodec<ByteBuf, T> codec, T payload) {
		ByteBuf buffer = Unpooled.buffer();
		codec.encode(buffer, payload);
		T read = codec.decode(buffer);
		check(helper, payload.equals(read) && !buffer.isReadable(), payload + " came back as " + read);
	}

	private static void answer(GameTestHelper helper, ServerPlayer player, BlockPos cell, int horizontal, int vertical, boolean needsPower) {
		FixturePayloads.setPlate(new FixturePayloads.PlateSet(helper.absolutePos(cell), horizontal, vertical, needsPower), context(helper, player));
	}

	private static void checkOptions(GameTestHelper helper, BlockPos cell, int horizontal, int vertical, boolean needsPower) {
		LaunchPlateBlockEntity plate = plateAt(helper, cell);
		check(helper, plate.horizontal() == horizontal && plate.vertical() == vertical && plate.needsPower() == needsPower,
				cell + " has " + plate.horizontal() + ", " + plate.vertical() + ", " + plate.needsPower());
	}

	private static ServerPlayer playerAt(GameTestHelper helper, BlockPos cell) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(helper.absoluteVec(Vec3.atCenterOf(cell)));
		return player;
	}

	private static ServerPlayNetworking.Context context(GameTestHelper helper, ServerPlayer player) {
		return new ServerPlayNetworking.Context() {
			@Override
			public MinecraftServer server() {
				return helper.getLevel().getServer();
			}

			@Override
			public ServerPlayer player() {
				return player;
			}

			@Override
			public PacketSender responseSender() {
				// the receiver answers nothing
				return null;
			}
		};
	}

	/** A plate on a stone wall to the south, with cells (3, 3, 3), returned, and the one below it. */
	private static BlockPos wallPlate(GameTestHelper helper) {
		BlockPos clicked = new BlockPos(3, 3, 3);
		helper.setBlock(clicked.south(), Blocks.STONE);
		helper.setBlock(clicked.south().below(), Blocks.STONE);
		plate(helper, helper.makeMockPlayer(GameType.SURVIVAL), clicked.south(), Direction.NORTH, 0.0F, 0.0F);
		return clicked;
	}

	/** A plate on stone whose cells are (3, 2, 3) and (3, 2, 4), so of type 3; returns the first. */
	private static BlockPos floorPlate(GameTestHelper helper) {
		BlockPos first = new BlockPos(3, 2, 3);
		floor(helper, 3, 3, 2);
		plate(helper, helper.makeMockPlayer(GameType.SURVIVAL), first.below(), Direction.UP, 0.0F, 0.0F);
		return first;
	}

	/** An item with no speed on the bottom of {@code cell}, not added to the level: only {@link #touch} acts on it. */
	private static ItemEntity plateItem(GameTestHelper helper, BlockPos cell) {
		Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(cell));
		return new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(Items.STONE), 0.0, 0.0, 0.0);
	}

	private static void checkLaunch(GameTestHelper helper, Entity entity, PlateRule.Launch expected) {
		Vec3 speed = entity.getDeltaMovement();
		check(helper, speed.equals(new Vec3(expected.vx(), expected.vy(), expected.vz())), "speed " + speed + ", not " + expected);
	}

	/** Stone under a square of cells {@code radius} around (x, z), its top at y 2. */
	private static void floor(GameTestHelper helper, int x, int z, int radius) {
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				helper.setBlock(new BlockPos(x + dx, 1, z + dz), Blocks.STONE);
			}
		}
	}

	private static void plate(GameTestHelper helper, Player player, BlockPos clicked, Direction face, float yaw, float pitch) {
		player.setYRot(yaw);
		player.setXRot(pitch);
		use(helper, player, new ItemStack(PortalGunFixtures.LAUNCH_PLATE_ITEM), clicked, face);
	}

	private static LaunchPlateBlockEntity plateAt(GameTestHelper helper, BlockPos cell) {
		return helper.getBlockEntity(cell, LaunchPlateBlockEntity.class);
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
