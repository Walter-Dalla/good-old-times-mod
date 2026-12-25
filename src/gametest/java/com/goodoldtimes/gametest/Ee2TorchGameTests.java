package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.ee2.Ee2Pedestal;
import com.goodoldtimes.ee2.Ee2Torch;
import com.goodoldtimes.ee2.pedestal.PedestalBlockEntity;
import com.goodoldtimes.ee2.pedestal.PedestalMenu;
import com.goodoldtimes.ee2.torch.InterdictionRule;
import com.goodoldtimes.ee2.torch.InterdictionTorchBlockEntity;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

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
import net.minecraft.world.inventory.ContainerInput;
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

		for (Entity entity : pushed) {
			checkPushes(helper, entity, InterdictionRule.NOTICE_PUSHES);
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

	@GameTest
	public void aTorchOnAWallObeysRedstoneToo(GameTestHelper helper) {
		InterdictionTorchBlockEntity torch = wallTorch(helper);
		Entity zombie = still(helper);
		helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK);
		check(helper, torch.poweredTicks() == InterdictionRule.POWERED_TICKS, "counts " + torch.poweredTicks());
		checkPushes(helper, zombie, InterdictionRule.NOTICE_PUSHES);
		zombie.discard();
		helper.runAfterDelay(5, () -> {
			check(helper, torch.poweredTicks() > 0 && torch.poweredTicks() < InterdictionRule.POWERED_TICKS, "later " + torch.poweredTicks());
			clear(helper, TORCH);
			helper.succeed();
		});
	}

	/** BlockEETorch.java:25: a random tick of the block is one more tick of the torch. */
	@GameTest
	public void aRandomTickPushesOnceMore(GameTestHelper helper) {
		for (boolean wall : new boolean[] {false, true}) {
			if (wall) {
				wallTorch(helper);
			} else {
				torch(helper, TORCH);
			}
			Entity zombie = still(helper);
			helper.getBlockState(TORCH).randomTick(helper.getLevel(), helper.absolutePos(TORCH), helper.getLevel().getRandom());
			checkPushes(helper, zombie, 1);
			check(helper, helper.getBlockState(TORCH).isRandomlyTicking(), "the game gives it no random ticks");
			zombie.discard();
			clear(helper, TORCH);
		}
		helper.succeed();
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

	/** Close to the edge of the six blocks, so it is soon out of reach. */
	@GameTest(maxTicks = 60)
	public void onAPedestalItPushesOnlySwitchedOn(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		pedestal.setItem(0, new ItemStack(Ee2Torch.INTERDICTION_TORCH_ITEM));
		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(TORCH.getX() + 5.0, 1.0, 3.5));
		double start = zombie.getX();
		helper.runAfterDelay(15, () -> {
			check(helper, !pedestal.isActivated() && Math.abs(zombie.getX() - start) < 0.01, "switched off it moved the zombie to " + zombie.getX());
			helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK);
			check(helper, pedestal.isActivated(), "the signal did not switch it on");
		});
		helper.runAfterDelay(45, () -> {
			check(helper, zombie.getX() - start > 0.8, "the zombie went from " + start + " to " + zombie.getX());
			zombie.discard();
			clear(helper, TORCH);
			helper.succeed();
		});
	}

	/** 5.8 blocks from the corner: outside the box the torch alone searches, inside the six blocks of the push. */
	@GameTest(maxTicks = 60)
	public void aPedestalReachesFartherThanTheTorchAlone(GameTestHelper helper) {
		torch(helper, TORCH);
		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(TORCH.getX() + 5.8, 1.0, TORCH.getZ()));
		double start = zombie.getX();
		helper.runAfterDelay(10, () -> {
			check(helper, Math.abs(zombie.getX() - start) < 0.01, "the torch alone moved the zombie to " + zombie.getX());
			pedestal(helper).setItem(0, new ItemStack(Ee2Torch.INTERDICTION_TORCH_ITEM));
			helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK);
		});
		helper.runAfterDelay(25, () -> {
			check(helper, zombie.getX() - start > 0.15, "the zombie went from " + start + " to " + zombie.getX());
			zombie.discard();
			clear(helper, TORCH);
			helper.succeed();
		});
	}

	/** For 20 ticks after it is switched on, and not after it is switched off. */
	@GameTest(maxTicks = 60)
	public void onAPedestalItHoldsTheSwitchFor20Ticks(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		pedestal.setItem(0, new ItemStack(Ee2Torch.INTERDICTION_TORCH_ITEM));
		helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(10, () -> {
			helper.setBlock(TORCH.west(), Blocks.STONE);
			check(helper, pedestal.isActivated(), "switched off after 10 ticks");
		});
		helper.runAfterDelay(25, () -> {
			helper.setBlock(TORCH.west(), Blocks.AIR);
			check(helper, !pedestal.isActivated(), "still on after 25 ticks");
		});
		helper.runAfterDelay(28, () -> {
			helper.setBlock(TORCH.west(), Blocks.STONE);
			check(helper, pedestal.isActivated(), "switching off started a wait");
			clear(helper, TORCH);
			helper.succeed();
		});
	}

	@GameTest
	public void aPedestalShinesHoweverTheTorchGetsThere(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		PedestalMenu menu = new PedestalMenu(1, player.getInventory(), pedestal);
		menu.setCarried(new ItemStack(Ee2Torch.INTERDICTION_TORCH_ITEM));
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		check(helper, light(helper) == 15 && !pedestal.isActivated(), "by the screen: light " + light(helper));
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		check(helper, light(helper) == 0 && pedestal.isEmpty(), "taken by the screen: light " + light(helper));

		ItemVariant torch = ItemVariant.of(Ee2Torch.INTERDICTION_TORCH_ITEM);
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(TORCH), Direction.UP);
		try (Transaction transaction = Transaction.openOuter()) {
			check(helper, storage.insert(torch, 1, transaction) == 1, "a pipe cannot put it in");
			transaction.commit();
		}
		check(helper, light(helper) == 15, "by a pipe: light " + light(helper));
		try (Transaction transaction = Transaction.openOuter()) {
			storage.extract(torch, 1, transaction);
			transaction.commit();
		}
		check(helper, light(helper) == 0, "taken by a pipe: light " + light(helper));
		clear(helper, TORCH);
		helper.succeed();
	}

	/** The slot is full, so the click moves nothing. */
	@GameTest
	public void aClickThatChangesNothingSwitchesThePedestalOff(GameTestHelper helper) {
		PedestalBlockEntity pedestal = pedestal(helper);
		pedestal.setItem(0, new ItemStack(Ee2Torch.INTERDICTION_TORCH_ITEM, 64));
		helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK);
		check(helper, pedestal.isActivated(), "not on");
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		PedestalMenu menu = new PedestalMenu(1, player.getInventory(), pedestal);
		menu.setCarried(new ItemStack(Ee2Torch.INTERDICTION_TORCH_ITEM));
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		check(helper, pedestal.held().getCount() == 64 && menu.getCarried().getCount() == 1, "the click moved something");
		check(helper, !pedestal.isActivated(), "still on");
		check(helper, light(helper) == 15, "it went dark");
		clear(helper, TORCH);
		helper.killAllEntitiesOfClass(ItemEntity.class);
		helper.succeed();
	}

	private static PedestalBlockEntity pedestal(GameTestHelper helper) {
		floor(helper);
		helper.setBlock(TORCH, Ee2Pedestal.DARK_MATTER_PEDESTAL);
		return helper.getBlockEntity(TORCH, PedestalBlockEntity.class);
	}

	private static int light(GameTestHelper helper) {
		return helper.getBlockState(TORCH).getLightEmission();
	}

	/** At {@link #TORCH}, on a block to its west. */
	private static InterdictionTorchBlockEntity wallTorch(GameTestHelper helper) {
		floor(helper);
		helper.setBlock(TORCH.west(), Blocks.STONE);
		helper.setBlock(TORCH, Ee2Torch.INTERDICTION_WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.EAST));
		return helper.getBlockEntity(TORCH, InterdictionTorchBlockEntity.class);
	}

	/** A zombie without speed near {@link #TORCH}, for a check in the same tick. */
	private static Entity still(GameTestHelper helper) {
		Entity zombie = helper.spawn(EntityTypes.ZOMBIE, new Vec3(3.5, 1.5, 3.5));
		zombie.setDeltaMovement(Vec3.ZERO);
		return zombie;
	}

	private static void checkPushes(GameTestHelper helper, Entity entity, int times) {
		InterdictionRule.Push push = InterdictionRule.push(2.5, 0.5, 0.5);
		Vec3 expected = new Vec3(push.x(), push.y(), push.z()).scale(times);
		check(helper, entity.getDeltaMovement().distanceTo(expected) < EPSILON, entity + " has " + entity.getDeltaMovement() + " instead of " + expected);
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
