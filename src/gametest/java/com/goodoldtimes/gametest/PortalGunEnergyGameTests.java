package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.portalgun.FaceDeviceBlock;
import com.goodoldtimes.portalgun.PortalGunEnergy;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Portal Gun: the energy pellet and the heat beam with their devices. */
public class PortalGunEnergyGameTests {
	private static final List<Block> PELLET_DEVICES = List.of(PortalGunEnergy.PELLET_LAUNCHER, PortalGunEnergy.PELLET_CATCHER);
	private static final List<Block> BEAM_DEVICES = List.of(PortalGunEnergy.HEAT_BEAM_EMITTER, PortalGunEnergy.HEAT_BEAM_RECEIVER,
			PortalGunEnergy.HEAT_BEAM_SENSOR);

	/** Each device is placed on the six faces of stone, looking away from it, and on no face of glass. */
	@GameTest
	public void launcherAndCatcherNeedASolidFace(GameTestHelper helper) {
		needASolidFace(helper, PELLET_DEVICES);
	}

	@GameTest
	public void beamDevicesNeedASolidFace(GameTestHelper helper) {
		needASolidFace(helper, BEAM_DEVICES);
	}

	/** Each device, on the six faces, is gone with one item of it left when its support is; a block beside it may go. */
	@GameTest
	public void devicesGoWhenTheSupportGoes(GameTestHelper helper) {
		goWithTheSupport(helper, PELLET_DEVICES);
	}

	@GameTest
	public void beamDevicesGoWhenTheSupportGoes(GameTestHelper helper) {
		goWithTheSupport(helper, BEAM_DEVICES);
	}

	/** Every saved key of a launcher and of a catcher is read back and written again unchanged. */
	@GameTest
	public void pelletDeviceDataSurvivesSaving(GameTestHelper helper) {
		CompoundTag launcher = new CompoundTag();
		launcher.putBoolean("active", true);
		launcher.putInt("active_time", 7);
		launcher.putInt("release_timer", 13);
		launcher.putBoolean("powered", true);
		survivesSaving(helper, PortalGunEnergy.PELLET_LAUNCHER, launcher);
		CompoundTag catcher = new CompoundTag();
		catcher.putBoolean("active", true);
		catcher.putInt("active_time", 0);
		catcher.putInt("release_timer", 0);
		catcher.putBoolean("powered", false);
		catcher.store("origin", BlockPos.CODEC, new BlockPos(3, -4, 5));
		survivesSaving(helper, PortalGunEnergy.PELLET_CATCHER, catcher);
		helper.succeed();
	}

	/** Every saved key of an emitter and of a receiver is read back and written again unchanged. */
	@GameTest
	public void beamDeviceDataSurvivesSaving(GameTestHelper helper) {
		CompoundTag emitter = new CompoundTag();
		emitter.putBoolean("active", false);
		emitter.putBoolean("powered", true);
		emitter.putInt("timeout", 0);
		survivesSaving(helper, PortalGunEnergy.HEAT_BEAM_EMITTER, emitter);
		CompoundTag receiver = new CompoundTag();
		receiver.putBoolean("active", true);
		receiver.putBoolean("powered", false);
		receiver.putInt("timeout", 3);
		survivesSaving(helper, PortalGunEnergy.HEAT_BEAM_RECEIVER, receiver);
		survivesSaving(helper, PortalGunEnergy.HEAT_BEAM_SENSOR, receiver);
		helper.succeed();
	}

	/** An active device gives its signal to every side and, through its support, to what is behind it; an inactive one gives none. */
	@GameTest
	public void activeDevicePowersItsSupport(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos support = new BlockPos(3, 3, 3);
		helper.setBlock(support, Blocks.STONE);
		for (Block block : List.of(PortalGunEnergy.PELLET_CATCHER, PortalGunEnergy.HEAT_BEAM_RECEIVER, PortalGunEnergy.HEAT_BEAM_SENSOR)) {
			for (Direction facing : Direction.values()) {
				BlockPos at = support.relative(facing);
				BlockPos behind = helper.absolutePos(support.relative(facing.getOpposite()));
				BlockPos beside = helper.absolutePos(at.relative(facing));
				for (boolean active : new boolean[] {true, false}) {
					helper.setBlock(at, block.defaultBlockState().setValue(FaceDeviceBlock.FACING, facing).setValue(FaceDeviceBlock.ACTIVE, active));
					String what = block + " facing " + facing + " active " + active;
					check(helper, level.hasNeighborSignal(behind) == active, what + ": wrong signal behind the support");
					check(helper, level.hasNeighborSignal(beside) == active, what + ": wrong signal beside the device");
					check(helper, level.getDirectSignalTo(beside) == 0, what + ": strong signal outside the support");
				}
				helper.setBlock(at, Blocks.AIR);
			}
		}
		helper.succeed();
	}

	/** Each of the five gives light 7. */
	@GameTest
	public void devicesGiveLight(GameTestHelper helper) {
		for (Block block : PELLET_DEVICES) {
			check(helper, block.defaultBlockState().getLightEmission() == 7, block + " gives " + block.defaultBlockState().getLightEmission());
		}
		for (Block block : BEAM_DEVICES) {
			check(helper, block.defaultBlockState().getLightEmission() == 7, block + " gives " + block.defaultBlockState().getLightEmission());
		}
		helper.succeed();
	}

	/** Sand, red sand and gravel set right above a device fall at once, and so does sand that was there before it. */
	@GameTest
	public void sandAboveADeviceFalls(GameTestHelper helper) {
		List<Block> falling = List.of(Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL);
		for (int i = 0; i < falling.size(); i++) {
			BlockPos at = new BlockPos(1 + 2 * i, 2, 2);
			helper.setBlock(at.below(), Blocks.STONE);
			helper.setBlock(at, BEAM_DEVICES.get(i));
			helper.setBlock(at.above(), falling.get(i));
			check(helper, helper.getBlockState(at.above()).isAir(), falling.get(i) + " stayed above " + BEAM_DEVICES.get(i));
		}
		BlockPos under = new BlockPos(3, 2, 5);
		helper.setBlock(under.below(), Blocks.STONE);
		helper.setBlock(under.above(), Blocks.SAND);
		helper.setBlock(under, PortalGunEnergy.PELLET_CATCHER);
		check(helper, helper.getBlockState(under.above()).isAir(), "the sand stayed above a new catcher");
		check(helper, helper.getEntities(EntityTypes.FALLING_BLOCK).size() == 4, "falling " + helper.getEntities(EntityTypes.FALLING_BLOCK));
		helper.killAllEntitiesOfClass(FallingBlockEntity.class);
		helper.succeed();
	}

	/** Sand on a launcher, a full cube, lands on it and falls again, over and over, as in the original. */
	@GameTest(maxTicks = 60)
	public void sandOnALauncherNeverSettles(GameTestHelper helper) {
		BlockPos at = new BlockPos(3, 2, 3);
		helper.setBlock(at.below(), Blocks.STONE);
		helper.setBlock(at, PortalGunEnergy.PELLET_LAUNCHER);
		helper.setBlock(at.above(), Blocks.SAND);
		helper.runAfterDelay(30, () -> {
			check(helper, helper.getBlockState(at.above()).isAir(), "the sand settled on the launcher");
			check(helper, helper.getEntities(EntityTypes.FALLING_BLOCK).size() == 1, "falling " + helper.getEntities(EntityTypes.FALLING_BLOCK));
			helper.setBlock(at, Blocks.AIR);
			helper.killAllEntitiesOfClass(FallingBlockEntity.class);
			helper.succeed();
		});
	}

	private static void needASolidFace(GameTestHelper helper, List<Block> devices) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos support = new BlockPos(3, 3, 3);
		for (Block block : devices) {
			for (Direction face : Direction.values()) {
				helper.setBlock(support, Blocks.GLASS);
				ItemStack stack = new ItemStack(block);
				useOn(helper, player, stack, support, face);
				check(helper, helper.getBlockState(support.relative(face)).isAir() && stack.getCount() == 1, block + " on the glass, " + face);
				helper.setBlock(support, Blocks.STONE);
				useOn(helper, player, stack, support, face);
				BlockState placed = helper.getBlockState(support.relative(face));
				check(helper, placed.is(block) && placed.getValue(FaceDeviceBlock.FACING) == face, block + " on " + face + " gave " + placed);
				check(helper, stack.isEmpty(), block + ": the item was kept");
				helper.setBlock(support.relative(face), Blocks.AIR);
			}
		}
		helper.succeed();
	}

	private static void useOn(GameTestHelper helper, Player player, ItemStack stack, BlockPos pos, Direction face) {
		BlockPos absolute = helper.absolutePos(pos);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		Vec3 at = Vec3.atCenterOf(absolute).relative(face, 0.5);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(at, face, absolute, false)));
	}

	private static void goWithTheSupport(GameTestHelper helper, List<Block> devices) {
		BlockPos support = new BlockPos(3, 3, 3);
		for (Block block : devices) {
			for (Direction facing : Direction.values()) {
				BlockPos at = support.relative(facing);
				helper.setBlock(support, Blocks.STONE);
				helper.setBlock(at, block.defaultBlockState().setValue(FaceDeviceBlock.FACING, facing));
				helper.setBlock(at.relative(facing), Blocks.STONE);
				helper.setBlock(at.relative(facing), Blocks.AIR);
				helper.assertBlockPresent(block, at);
				helper.setBlock(support, Blocks.AIR);
				helper.assertBlockPresent(Blocks.AIR, at);
			}
			helper.assertItemEntityCountIs(block.asItem(), support, 3.0, Direction.values().length);
		}
		helper.succeed();
	}

	/** {@code saved} loaded into a new block entity of {@code block} is written again as it was. */
	private static void survivesSaving(GameTestHelper helper, Block block, CompoundTag saved) {
		CompoundTag again = reload(helper, block, saved).saveCustomOnly(helper.getLevel().registryAccess());
		check(helper, again.equals(saved), block + " wrote " + again + ", not " + saved);
	}

	private static BlockEntity reload(GameTestHelper helper, Block block, CompoundTag saved) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos.below(), Blocks.STONE);
		helper.setBlock(pos, block);
		BlockEntity device = helper.getBlockEntity(pos, BlockEntity.class);
		device.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		return device;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
