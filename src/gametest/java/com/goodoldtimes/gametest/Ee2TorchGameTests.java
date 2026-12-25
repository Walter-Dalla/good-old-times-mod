package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.ee2.Ee2Torch;
import com.goodoldtimes.ee2.torch.InterdictionRule;
import com.goodoldtimes.ee2.torch.InterdictionTorchBlockEntity;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the interdiction torch of Equivalent Exchange 2. Every test takes away what still pushes. */
public class Ee2TorchGameTests {
	private static final BlockPos TORCH = new BlockPos(1, 1, 3);
	private static final BlockPos SIGNAL = TORCH.north();
	private static final double EPSILON = 1.0E-9;

	/** The signal's three pushes come at once, so nothing else has moved anything yet. */
	@GameTest
	public void itPushesMonstersArrowsAndFireballsOnly(GameTestHelper helper) {
		torch(helper, TORCH);
		Vec3 at = new Vec3(3.5, 1.5, 3.5);
		List<Entity> pushed = spawn(helper, at, List.of(EntityTypes.ZOMBIE, EntityTypes.CREAKING, EntityTypes.ARROW, EntityTypes.SMALL_FIREBALL));
		List<Entity> left = spawn(helper, at, List.of(EntityTypes.SLIME, EntityTypes.GHAST, EntityTypes.VILLAGER, EntityTypes.COW));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(helper.absoluteVec(at));
		pushed.forEach(entity -> entity.setDeltaMovement(Vec3.ZERO));
		left.forEach(entity -> entity.setDeltaMovement(Vec3.ZERO));
		player.setDeltaMovement(Vec3.ZERO);

		helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK);

		InterdictionRule.Push push = InterdictionRule.push(2.5, 0.5, 0.5);
		Vec3 expected = new Vec3(push.x(), push.y(), push.z()).scale(InterdictionRule.NOTICE_PUSHES);
		for (Entity entity : pushed) {
			check(helper, entity.getDeltaMovement().distanceTo(expected) < EPSILON, entity + " has " + entity.getDeltaMovement() + " instead of " + expected);
			check(helper, entity.needsSync, entity + " is not sent to the client");
		}
		for (Entity entity : left) {
			check(helper, entity.getDeltaMovement().equals(Vec3.ZERO), entity + " was pushed");
		}
		check(helper, player.getDeltaMovement().equals(Vec3.ZERO), "the player was pushed");
		pushed.forEach(Entity::discard);
		left.forEach(Entity::discard);
		clear(helper, TORCH);
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void aZombieIsKeptAwayAndAVillagerIsNot(GameTestHelper helper) {
		torch(helper, TORCH);
		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(3.5, 1.0, 1.5));
		Entity villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, new Vec3(3.5, 1.0, 6.5));
		Vec3 zombieStart = zombie.position();
		Vec3 villagerStart = villager.position();
		helper.runAfterDelay(30, () -> {
			check(helper, zombie.getX() - zombieStart.x > 1.5, "the zombie went from " + zombieStart + " to " + zombie.position());
			check(helper, villager.position().distanceTo(villagerStart) < 0.1, "the villager went to " + villager.position());
			zombie.discard();
			villager.discard();
			clear(helper, TORCH);
			helper.succeed();
		});
	}

	/** Its speed is left alone, or the client would show it flying off. */
	@GameTest(maxTicks = 60)
	public void anArrowStuckInABlockStays(GameTestHelper helper) {
		floor(helper);
		Arrow arrow = helper.spawn(EntityTypes.ARROW, new Vec3(3.5, 2.5, 3.5));
		arrow.setDeltaMovement(0.0, -1.0, 0.0);
		helper.runAfterDelay(10, () -> {
			Vec3 stuck = arrow.position();
			Vec3 speed = arrow.getDeltaMovement();
			torch(helper, TORCH);
			helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK);
			helper.runAfterDelay(25, () -> {
				check(helper, arrow.isAlive() && arrow.position().equals(stuck), "it went from " + stuck + " to " + arrow.position());
				check(helper, arrow.getDeltaMovement().equals(speed), "its speed went from " + speed + " to " + arrow.getDeltaMovement());
				arrow.discard();
				clear(helper, TORCH);
				helper.succeed();
			});
		});
	}

	/** The original has one count for every torch of the world. The signal lasts, the count does not. */
	@GameTest(maxTicks = 60)
	public void eachTorchCountsItsOwnSignal(GameTestHelper helper) {
		BlockPos second = TORCH.east(3);
		InterdictionTorchBlockEntity powered = torch(helper, TORCH);
		InterdictionTorchBlockEntity other = torch(helper, second);
		helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK);
		check(helper, powered.poweredTicks() == 16 && other.poweredTicks() == 0, powered.poweredTicks() + " and " + other.poweredTicks());
		helper.runAfterDelay(5, () -> {
			check(helper, powered.poweredTicks() > 0 && powered.poweredTicks() < 16 && other.poweredTicks() == 0,
					"later " + powered.poweredTicks() + " and " + other.poweredTicks());
			CompoundTag saved = powered.saveWithFullMetadata(helper.getLevel().registryAccess());
			InterdictionTorchBlockEntity loaded = new InterdictionTorchBlockEntity(powered.getBlockPos(), powered.getBlockState());
			loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
			check(helper, loaded.poweredTicks() == powered.poweredTicks(), "loaded with " + loaded.poweredTicks());
		});
		helper.runAfterDelay(25, () -> {
			check(helper, powered.poweredTicks() == 0, "still " + powered.poweredTicks());
			clear(helper, TORCH);
			clear(helper, second);
			helper.succeed();
		});
	}

	/** On a wall it is the other block, with the same light, and falls as the same item with its support. */
	@GameTest
	public void theItemPlacesBothForms(GameTestHelper helper) {
		floor(helper);
		BlockPos wall = new BlockPos(4, 2, 3);
		helper.setBlock(wall, Blocks.STONE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.placeAt(player, new ItemStack(Ee2Torch.INTERDICTION_TORCH_ITEM), TORCH.below(), Direction.UP);
		helper.placeAt(player, new ItemStack(Ee2Torch.INTERDICTION_TORCH_ITEM), wall, Direction.EAST);
		helper.assertBlockPresent(Ee2Torch.INTERDICTION_TORCH, TORCH);
		helper.assertBlockPresent(Ee2Torch.INTERDICTION_WALL_TORCH, wall.east());
		helper.assertBlockProperty(wall.east(), WallTorchBlock.FACING, Direction.EAST);
		for (BlockPos pos : List.of(TORCH, wall.east())) {
			check(helper, helper.getBlockState(pos).getLightEmission() == 15, "light " + helper.getBlockState(pos).getLightEmission());
			helper.getBlockEntity(pos, InterdictionTorchBlockEntity.class);
		}
		helper.setBlock(wall, Blocks.AIR);
		helper.assertBlockPresent(Blocks.AIR, wall.east());
		List<ItemEntity> dropped = helper.getEntities(EntityTypes.ITEM, wall.east(), 2.0);
		check(helper, dropped.size() == 1 && dropped.getFirst().getItem().is(Ee2Torch.INTERDICTION_TORCH_ITEM), "dropped " + dropped);
		dropped.getFirst().discard();
		clear(helper, TORCH);
		helper.succeed();
	}

	private static List<Entity> spawn(GameTestHelper helper, Vec3 at, List<EntityType<? extends Entity>> types) {
		return types.stream().<Entity>map(type -> helper.spawn(type, at)).toList();
	}

	private static InterdictionTorchBlockEntity torch(GameTestHelper helper, BlockPos pos) {
		floor(helper);
		helper.setBlock(pos, Ee2Torch.INTERDICTION_TORCH);
		return helper.getBlockEntity(pos, InterdictionTorchBlockEntity.class);
	}

	private static void floor(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 0, 7)) {
			helper.setBlock(pos, Blocks.STONE);
		}
	}

	private static void clear(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Blocks.AIR);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}
}
