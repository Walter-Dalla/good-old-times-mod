package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.LootBallEntity;
import com.goodoldtimes.ee2.LootBallItem;
import com.goodoldtimes.ee2.element.ElementComponents;
import com.goodoldtimes.ee2.element.ElementItem;
import com.goodoldtimes.ee2.element.EssenceEntity;
import com.goodoldtimes.ee2.element.WaterEssenceEntity;
import com.goodoldtimes.ee2.power.PowerPayer;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the elemental items of Equivalent Exchange 2. */
public class Ee2ElementGameTests {
	private static final BlockPos FROM = new BlockPos(1, 1, 1);
	private static final BlockPos TO = new BlockPos(5, 5, 5);
	/** The middle of a cube's north side. */
	private static final BlockPos FRONT = new BlockPos(3, 3, 1);
	/** Inside the structure, whose chunks are the only ones sure to be loaded. */
	private static final Vec3 SHOOTER = new Vec3(0.5, 1.0, 3.5);
	private static final int WALL = 7;
	/** Far enough above the shooter for the widest shot not to be put out by them. */
	private static final int CEILING = 11;

	/** The first tunnel buys with the dust in the inventory, one unit a block. */
	@GameTest
	public void theCatalystDigsATunnelByItsCharge(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		int[] left = new int[2];
		int[] fuel = new int[2];
		for (int charge = 0; charge < 2; charge++) {
			fill(helper, FROM, TO, Blocks.STONE);
			player.getInventory().setItem(9, new ItemStack(Items.GLOWSTONE_DUST));
			ItemStack catalyst = charged(Ee2Elements.DESTRUCTION_CATALYST, charge);
			useOn(helper, player, catalyst, FRONT, Direction.NORTH);
			left[charge] = count(helper, FROM, TO, Blocks.STONE);
			fuel[charge] = PowerPayer.fuel(catalyst);
			check(helper, player.getInventory().getItem(9).isEmpty(), "nothing was bought at charge " + charge);
		}
		leave(player);
		check(helper, left[0] == 125 - 9 && left[1] == 125 - 36, "left " + left[0] + " and " + left[1]);
		check(helper, fuel[0] - fuel[1] == 27, "fuel left " + fuel[0] + " and " + fuel[1]);
		check(helper, count(helper, new BlockPos(2, 2, 1), new BlockPos(4, 4, 4), Blocks.AIR) == 36, "the tunnel is elsewhere");
		helper.succeed();
	}

	/** Everything the tunnel gave is in one loot ball at the clicked block; bedrock stays. */
	@GameTest
	public void theCatalystGivesALootBallAndLeavesBedrock(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		fill(helper, FROM, new BlockPos(5, 5, 1), Blocks.STONE);
		helper.setBlock(FRONT, Blocks.BEDROCK);
		player.getInventory().setItem(9, new ItemStack(Items.GLOWSTONE_DUST));
		useOn(helper, player, charged(Ee2Elements.DESTRUCTION_CATALYST, 0), FRONT, Direction.NORTH);
		leave(player);
		helper.assertBlockPresent(Blocks.BEDROCK, FRONT);
		List<ItemEntity> balls = helper.getLevel().getEntitiesOfClass(ItemEntity.class, AABB.ofSize(helper.absoluteVec(Vec3.atCenterOf(FRONT)), 3, 3, 3));
		check(helper, balls.size() == 1 && balls.getFirst().getItem().getItem() instanceof LootBallItem, "dropped " + balls);
		List<ItemStack> inside = LootBallItem.contents(balls.getFirst().getItem());
		check(helper, inside.size() == 1 && inside.getFirst().is(Items.COBBLESTONE) && inside.getFirst().getCount() == 8, "the ball holds " + inside);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void theCatalystWaitsFiveTicks(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.getInventory().setItem(9, new ItemStack(Items.GLOWSTONE_DUST, 4));
		fill(helper, FROM, TO, Blocks.STONE);
		ItemStack catalyst = charged(Ee2Elements.DESTRUCTION_CATALYST, 0);
		useOn(helper, player, catalyst, FRONT, Direction.NORTH);
		useOn(helper, player, catalyst, FRONT.south(), Direction.NORTH);
		check(helper, count(helper, FROM, TO, Blocks.STONE) == 125 - 9, "it did not wait");
		helper.runAfterDelay(4, () -> {
			useOn(helper, player, catalyst, FRONT.south(), Direction.NORTH);
			check(helper, count(helper, FROM, TO, Blocks.STONE) == 125 - 9, "it waited less than 5 ticks");
		});
		helper.runAfterDelay(5, () -> {
			useOn(helper, player, catalyst, FRONT.south(), Direction.NORTH);
			leave(player);
			check(helper, count(helper, FROM, TO, Blocks.STONE) == 125 - 18, "it waited more than 5 ticks");
			helper.succeed();
		});
	}

	/** Through the air the tunnel starts beside the head, and without fuel to buy nothing breaks. */
	@GameTest
	public void theCatalystDigsFromTheAirOnlyWhenPaid(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 0.5)), 0.0F, 0.0F);
		fill(helper, FROM, TO, Blocks.STONE);
		press(player, charged(Ee2Elements.DESTRUCTION_CATALYST, 1), Ee2Power.KEY_RELEASE);
		int unpaid = count(helper, FROM, TO, Blocks.STONE);
		player.getInventory().setItem(9, new ItemStack(Items.GLOWSTONE_DUST));
		press(player, charged(Ee2Elements.DESTRUCTION_CATALYST, 1), Ee2Power.KEY_RELEASE);
		leave(player);
		check(helper, unpaid == 125, "dug without fuel");
		check(helper, count(helper, new BlockPos(2, 2, 1), new BlockPos(4, 4, 4), Blocks.AIR) == 36
				&& count(helper, FROM, TO, Blocks.STONE) == 125 - 36, "the tunnel is elsewhere");
		helper.succeed();
	}

	/** Neither the wait nor the charge bobs the hand, and the wait leaves nothing on the stack. */
	@GameTest(maxTicks = 40)
	public void theWaitOfTheCatalystEnds(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		ItemStack lens = charged(Ee2Elements.CATALYTIC_LENS, 2);
		useOn(helper, player, lens, FRONT, Direction.NORTH);
		check(helper, lens.has(ElementComponents.READY), "it does not wait");
		check(helper, !lens.getItem().allowComponentsUpdateAnimation(player, InteractionHand.MAIN_HAND, charged(Ee2Elements.CATALYTIC_LENS, 1), lens),
				"the hand bobs");
		helper.runAfterDelay(5, () -> {
			lens.inventoryTick(helper.getLevel(), player, null);
			leave(player);
			check(helper, !lens.has(ElementComponents.READY), "the wait is still on the stack");
			helper.succeed();
		});
	}

	/** Charge, glowstone dust it costs, and the item. */
	@GameTest(skyAccess = true)
	public void aHyperkineticShotIsPaidWhereItExplodes(GameTestHelper helper) {
		shotCosts(helper, charged(Ee2Elements.HYPERKINETIC_LENS, 1), Ee2Power.KEY_LEFT_CLICK, 2);
	}

	@GameTest(skyAccess = true)
	public void aFullHyperkineticShotCostsSix(GameTestHelper helper) {
		shotCosts(helper, charged(Ee2Elements.HYPERKINETIC_LENS, 3), Ee2Power.KEY_RELEASE, 6);
	}

	@GameTest(skyAccess = true)
	public void aCatalyticShotOfFourChargesCostsTwo(GameTestHelper helper) {
		shotCosts(helper, charged(Ee2Elements.CATALYTIC_LENS, 4), Ee2Power.KEY_RELEASE, 2);
	}

	@GameTest(skyAccess = true)
	public void aFullCatalyticShotCostsFour(GameTestHelper helper) {
		shotCosts(helper, charged(Ee2Elements.CATALYTIC_LENS, 7), Ee2Power.KEY_RELEASE, 4);
	}

	/** With one dust more than the price, that one is left. */
	private static void shotCosts(GameTestHelper helper, ItemStack lens, int key, int price) {
		BlockPos from = new BlockPos(0, CEILING, 0);
		BlockPos to = new BlockPos(6, CEILING, 6);
		fill(helper, from, to, Blocks.STONE);
		ServerPlayer player = join(helper);
		player.setNoGravity(true);
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 1.0, 3.5)), 0.0F, -90.0F);
		player.getInventory().setItem(9, new ItemStack(Items.GLOWSTONE_DUST, price + 1));
		press(player, lens, key);
		int before = player.getInventory().getItem(9).getCount();
		fly(helper, player);
		leave(player);
		int holes = 49 - count(helper, from, to, Blocks.STONE);
		fill(helper, from, to, Blocks.AIR);
		List<LootBallEntity> balls = helper.getLevel().getEntitiesOfClass(LootBallEntity.class, AABB.ofSize(helper.absoluteVec(new Vec3(3.5, CEILING, 3.5)), 8, 8, 8));
		balls.forEach(LootBallEntity::discard);
		check(helper, before == price + 1, "paid before the impact");
		check(helper, player.getInventory().getItem(9).getCount() == 1, "left " + player.getInventory().getItem(9));
		check(helper, holes > 0 && balls.size() == 1, holes + " holes, " + balls.size() + " loot balls");
		helper.succeed();
	}

	@GameTest
	public void anUnpaidShotDoesNotExplode(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(9, new ItemStack(Items.GLOWSTONE_DUST));
		press(player, charged(Ee2Elements.HYPERKINETIC_LENS, 1), Ee2Power.KEY_RELEASE);
		fly(helper, player);
		leave(player);
		check(helper, wallHoles(helper) == 0 && player.getInventory().getItem(9).getCount() == 1, "it exploded");
		helper.succeed();
	}

	/** Another player beside the impact puts the shot out, and it costs nothing. */
	@GameTest
	public void aPlayerNearPutsTheShotOut(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		ServerPlayer near = join(helper);
		near.snapTo(helper.absoluteVec(new Vec3(5.5, 1.0, 5.5)));
		player.getInventory().setItem(9, star(384));
		press(player, charged(Ee2Elements.HYPERKINETIC_LENS, 0), Ee2Power.KEY_RELEASE);
		fly(helper, player);
		leave(near);
		leave(player);
		check(helper, wallHoles(helper) == 0 && KleinStarItem.points(player.getInventory().getItem(9)) == 384, "it exploded");
		helper.succeed();
	}

	/** The server moves the shot by itself too. */
	@GameTest(maxTicks = 100)
	public void aShotFliesByTheTicksOfTheServer(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		press(player, charged(Ee2Elements.HYPERKINETIC_LENS, 0), Ee2Power.KEY_RELEASE);
		EssenceEntity shot = shots(helper, player).getFirst();
		helper.succeedWhen(() -> {
			check(helper, shot.isRemoved(), "the shot did not end");
			leave(player);
		});
	}

	/** A chunk far from everything, loaded only by asking for it, does not tick: the shot ends before the wall ahead. */
	@GameTest
	public void aShotEndsWhereNothingTicks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos far = helper.absolutePos(BlockPos.ZERO).offset(3000, 0, 3000).atY(200);
		level.getChunk(far);
		ServerPlayer player = join(helper);
		player.setNoGravity(true);
		player.snapTo(Vec3.atCenterOf(far), 0.0F, -90.0F);
		boolean ticks = level.isPositionEntityTicking(far);
		EssenceEntity shot = WaterEssenceEntity.fire(level, player);
		shot.tick();
		leave(player);
		check(helper, level.hasChunkAt(far) && !ticks && shot.isRemoved(), "ticks " + ticks + ", removed " + shot.isRemoved());
		helper.succeed();
	}

	/** Without a charge one block beside the clicked face; with one, a line along the look, through what is in the way. */
	@GameTest
	public void theEvertidePoursOneOrALine(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.setYRot(-90.0F);
		helper.setBlock(new BlockPos(1, 1, 3), Blocks.STONE);
		useOn(helper, player, charged(Ee2Elements.EVERTIDE_AMULET, 0), new BlockPos(1, 1, 3), Direction.EAST);
		int one = sources(helper);
		dry(helper);
		helper.setBlock(new BlockPos(3, 1, 3), Blocks.OAK_PLANKS);
		helper.setBlock(new BlockPos(4, 1, 3), Blocks.SNOW);
		useOn(helper, player, charged(Ee2Elements.EVERTIDE_AMULET, 3), new BlockPos(1, 1, 3), Direction.EAST);
		int line = sources(helper);
		boolean kept = helper.getBlockState(new BlockPos(3, 1, 3)).is(Blocks.OAK_PLANKS);
		dry(helper);
		leave(player);
		check(helper, one == 1 && line == 3 && kept, "poured " + one + " and " + line);
		helper.succeed();
	}

	@GameTest
	public void theEvertidePoursASquareLookingDown(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.setXRot(90.0F);
		helper.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
		useOn(helper, player, charged(Ee2Elements.EVERTIDE_AMULET, 4), new BlockPos(3, 1, 3), Direction.UP);
		int poured = sources(helper);
		dry(helper);
		leave(player);
		check(helper, poured == 9, "poured " + poured);
		helper.succeed();
	}

	/** What is not solid gives way in the air use, but falls as an item. */
	@GameTest
	public void theEvertideWashesATorchOff(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		BlockPos floor = new BlockPos(3, 1, 3);
		helper.setBlock(floor, Blocks.STONE);
		helper.setBlock(floor.above(), Blocks.TORCH);
		player.snapTo(helper.absoluteVec(new Vec3(3.1, 3.0, 3.1)), 0.0F, 90.0F);
		player.setItemInHand(InteractionHand.MAIN_HAND, charged(Ee2Elements.EVERTIDE_AMULET, 0));
		player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
		int poured = sources(helper);
		dry(helper);
		leave(player);
		check(helper, poured == 1, "poured " + poured);
		helper.assertItemEntityPresent(Items.TORCH);
		helper.succeed();
	}

	/** Two of the five blocks are paid; the charge stays. */
	@GameTest
	public void theVolcaniteStopsWhereThePaymentEnds(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.setYRot(-90.0F);
		player.getInventory().setItem(9, new ItemStack(Items.REDSTONE));
		player.getInventory().setItem(10, new ItemStack(Items.CHARCOAL, 3));
		helper.setBlock(new BlockPos(0, 1, 3), Blocks.STONE);
		ItemStack amulet = charged(Ee2Elements.VOLCANITE_AMULET, 4);
		useOn(helper, player, amulet, new BlockPos(0, 1, 3), Direction.EAST);
		int poured = count(helper, new BlockPos(1, 1, 3), new BlockPos(2, 1, 3), Blocks.LAVA);
		int beyond = count(helper, new BlockPos(3, 1, 3), new BlockPos(6, 1, 3), Blocks.LAVA);
		dry(helper);
		leave(player);
		check(helper, poured == 2 && beyond == 0, "poured " + poured + " and " + beyond);
		check(helper, player.getInventory().getItem(9).isEmpty() && player.getInventory().getItem(10).getCount() == 1, "the price is another");
		check(helper, amulet.getOrDefault(Ee2Components.CHARGE, 0) == 4, "the charge is lost");
		helper.succeed();
	}

	/** Two blocks to each side at charge 1; a slab stays without its water. */
	@GameTest
	public void theVolcaniteDriesACube(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 3.5)));
		still(helper, new BlockPos(1, 3, 3), Blocks.WATER.defaultBlockState());
		still(helper, new BlockPos(0, 3, 3), Blocks.WATER.defaultBlockState());
		BlockPos slab = new BlockPos(5, 5, 5);
		still(helper, slab, Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
		press(player, charged(Ee2Elements.VOLCANITE_AMULET, 1), Ee2Power.KEY_EXTRA);
		boolean near = helper.getBlockState(new BlockPos(1, 3, 3)).isAir();
		boolean far = helper.getBlockState(new BlockPos(0, 3, 3)).getFluidState().isSource();
		dry(helper);
		leave(player);
		check(helper, near && far, "dried near " + near + ", left far " + far);
		check(helper, !helper.getBlockState(slab).getValue(BlockStateProperties.WATERLOGGED), "the slab is wet");
		helper.succeed();
	}

	/** A barrier gives its water only to a creative player: for another it stays as it is, and the kelp falls. */
	@GameTest
	public void theVolcaniteLeavesABlockThatKeepsItsWater(GameTestHelper helper) {
		ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
		player.setPos(helper.absoluteVec(new Vec3(3.5, 2.0, 3.5)));
		BlockPos barrier = new BlockPos(3, 4, 3);
		BlockPos kelp = new BlockPos(4, 3, 3);
		BlockState wet = Blocks.BARRIER.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true);
		still(helper, barrier, wet);
		still(helper, kelp, Blocks.KELP.defaultBlockState());
		Ee2Elements.VOLCANITE_AMULET.onExtra(new ItemStack(Ee2Elements.VOLCANITE_AMULET), helper.getLevel(), player);
		boolean kept = helper.getBlockState(barrier) == wet;
		still(helper, barrier, Blocks.AIR.defaultBlockState());
		check(helper, kept && helper.getBlockState(kelp).isAir(), "barrier kept " + kept + ", kelp " + helper.getBlockState(kelp));
		helper.assertItemEntityPresent(Items.KELP);
		helper.succeed();
	}

	/** Lava in the way hardens before the wall gets its water. */
	@GameTest
	public void theWaterShotHardensLavaAndPours(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		still(helper, new BlockPos(4, 3, 3), Blocks.LAVA.defaultBlockState());
		still(helper, new BlockPos(4, 3, 4), Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 4));
		press(player, charged(Ee2Elements.EVERTIDE_AMULET, 0), Ee2Power.KEY_RELEASE);
		fly(helper, player);
		int poured = sources(helper);
		dry(helper);
		leave(player);
		helper.assertBlockPresent(Blocks.OBSIDIAN, new BlockPos(4, 3, 3));
		helper.assertBlockPresent(Blocks.COBBLESTONE, new BlockPos(4, 3, 4));
		check(helper, poured == 1, "poured " + poured);
		helper.succeed();
	}

	/** It goes through the water it dries, and pays one redstone for the lava. */
	@GameTest
	public void theLavaShotDriesWaterAndPours(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(9, new ItemStack(Items.REDSTONE, 2));
		still(helper, new BlockPos(4, 2, 3), Blocks.WATER.defaultBlockState());
		press(player, charged(Ee2Elements.VOLCANITE_AMULET, 0), Ee2Power.KEY_RELEASE);
		fly(helper, player);
		int water = count(helper, BlockPos.ZERO, new BlockPos(7, 7, 7), Blocks.WATER);
		int lava = sources(helper);
		dry(helper);
		leave(player);
		check(helper, water == 0 && lava == 1, "water " + water + ", lava " + lava);
		check(helper, player.getInventory().getItem(9).getCount() == 1, "the price is another");
		helper.succeed();
	}

	@GameTest
	public void theLavaShotBurnsByWhatIsPaid(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		List<Float> lost = new ArrayList<>();
		List<Integer> fire = new ArrayList<>();
		for (int paid = 0; paid < 2; paid++) {
			player.getInventory().setItem(9, new ItemStack(Items.REDSTONE, 1 + paid));
			Mob golem = helper.spawn(EntityTypes.IRON_GOLEM, new Vec3(4.5, 1.0, 3.5));
			golem.setNoAi(true);
			press(player, charged(Ee2Elements.VOLCANITE_AMULET, 0), Ee2Power.KEY_RELEASE);
			fly(helper, player);
			lost.add(golem.getMaxHealth() - golem.getHealth());
			fire.add(golem.getRemainingFireTicks());
			golem.discard();
		}
		leave(player);
		check(helper, lost.equals(List.of(1.0F, 12.0F)) && fire.equals(List.of(200, 12000)), "lost " + lost + ", burns " + fire);
		check(helper, player.getInventory().getItem(9).isEmpty(), "not paid");
		helper.succeed();
	}

	/** The whole flight above the clouds in one tick, so that no other test sees the weather. */
	@GameTest
	public void theAmuletsDecideTheRain(GameTestHelper helper) {
		Weather before = new Weather(helper);
		WeatherData weather = helper.getLevel().getWeatherData();
		ServerPlayer player = join(helper);
		player.setNoGravity(true);
		Vec3 ground = helper.absoluteVec(new Vec3(3.5, 0.0, 3.5));
		player.snapTo(new Vec3(ground.x, 256.0, ground.z), 0.0F, -90.0F);
		player.getInventory().setItem(9, star(1));
		weather.setRaining(false);
		press(player, charged(Ee2Elements.EVERTIDE_AMULET, 0), Ee2Power.KEY_RELEASE);
		fly(helper, player);
		boolean began = weather.isRaining() && weather.getRainTime() == 600;
		press(player, charged(Ee2Elements.EVERTIDE_AMULET, 0), Ee2Power.KEY_RELEASE);
		fly(helper, player);
		boolean longer = weather.isRaining() && weather.getRainTime() == 1200;
		weather.setThundering(true);
		press(player, charged(Ee2Elements.VOLCANITE_AMULET, 0), Ee2Power.KEY_RELEASE);
		fly(helper, player);
		boolean ended = !weather.isRaining() && !weather.isThundering();
		weather.setRaining(true);
		press(player, charged(Ee2Elements.VOLCANITE_AMULET, 0), Ee2Power.KEY_RELEASE);
		fly(helper, player);
		boolean unpaid = weather.isRaining();
		before.restore();
		leave(player);
		check(helper, began && longer, "rain began " + began + ", longer " + longer);
		check(helper, ended && unpaid, "rain ended " + ended + ", unpaid " + unpaid);
		helper.succeed();
	}

	@GameTest
	public void theVolcaniteOnTheHotbarStopsFire(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.setGameMode(GameType.SURVIVAL);
		DamageSources sources = helper.getLevel().damageSources();
		LargeFireball ball = new LargeFireball(EntityTypes.FIREBALL, helper.getLevel());
		boolean without = allows(player, sources.lava());
		player.getInventory().setItem(9, new ItemStack(Ee2Elements.VOLCANITE_AMULET));
		boolean inTheBag = allows(player, sources.lava());
		player.getInventory().setItem(8, new ItemStack(Ee2Elements.VOLCANITE_AMULET));
		boolean lava = allows(player, sources.lava());
		boolean burning = allows(player, sources.onFire());
		boolean ghast = allows(player, sources.fireball(ball, null));
		boolean fall = allows(player, sources.fall());
		leave(player);
		check(helper, without && inTheBag, "stopped without the amulet on the hotbar");
		check(helper, !lava && !burning, "fire hurts");
		check(helper, ghast && fall, "more than fire is stopped");
		helper.succeed();
	}

	/** Flying as long as there is water around, by the ticks of the server itself; the leave to fly goes with the amulet. */
	@GameTest(maxTicks = 40)
	public void theEvertideFliesInWater(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.setGameMode(GameType.SURVIVAL);
		player.setNoGravity(true);
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 3.5)));
		player.setAirSupply(-5);
		player.getInventory().setItem(3, new ItemStack(Ee2Elements.EVERTIDE_AMULET));
		still(helper, new BlockPos(3, 2, 3), Blocks.WATER.defaultBlockState());
		helper.runAfterDelay(3, () -> {
			check(helper, player.getAbilities().flying && player.getAbilities().mayfly, "it does not fly");
			check(helper, player.getAirSupply() >= 0, "out of breath: " + player.getAirSupply());
			player.getInventory().setItem(3, ItemStack.EMPTY);
		});
		helper.runAfterDelay(6, () -> {
			boolean grounded = !player.getAbilities().flying && !player.getAbilities().mayfly;
			dry(helper);
			leave(player);
			check(helper, grounded, "it still flies");
			helper.succeed();
		});
	}

	/** Another source of flight is not taken away with the amulet. */
	@GameTest(maxTicks = 40)
	public void theFlightOfAnotherSourceStays(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.setGameMode(GameType.SURVIVAL);
		player.setNoGravity(true);
		player.getAbilities().mayfly = true;
		player.getInventory().setItem(3, new ItemStack(Ee2Elements.EVERTIDE_AMULET));
		helper.runAfterDelay(4, () -> {
			boolean may = player.getAbilities().mayfly;
			leave(player);
			check(helper, may, "it was taken away");
			helper.succeed();
		});
	}

	@GameTest
	public void anAmuletStaysInTheGridWithoutItsCharge(GameTestHelper helper) {
		for (Item amulet : List.of(Ee2Elements.EVERTIDE_AMULET, Ee2Elements.VOLCANITE_AMULET)) {
			ItemStackTemplate left = charged(amulet, 2).getCraftingRemainder();
			check(helper, left != null && ItemStack.matches(left.create(), new ItemStack(amulet)), "left " + left);
		}
		helper.succeed();
	}

	/** Off the ground the ring switches itself on and pays; back on the ground, off. */
	@GameTest(maxTicks = 60)
	public void theGaleIsPaidInTheAir(GameTestHelper helper) {
		ServerPlayer player = flyer(helper);
		ItemStack gale = new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE);
		player.getInventory().setItem(4, gale);
		player.getInventory().setItem(9, new ItemStack(Items.REDSTONE, 2));
		helper.runAfterDelay(3, () -> {
			check(helper, player.getAbilities().mayfly && !player.getAbilities().flying && !ElementItem.isOn(gale), "not ready to fly");
			player.getAbilities().flying = true;
		});
		helper.runAfterDelay(6, () -> {
			check(helper, player.getAbilities().flying && ElementItem.isOn(gale), "it does not fly");
			check(helper, player.getInventory().getItem(9).getCount() == 1, "the price is another");
			int left = PowerPayer.duration(player, gale.getItem());
			check(helper, left > 120 && left <= 128, "time left: " + left);
			player.getAbilities().flying = false;
		});
		helper.runAfterDelay(9, () -> {
			boolean on = ElementItem.isOn(gale);
			player.getInventory().setItem(4, ItemStack.EMPTY);
			check(helper, !on, "it is on on the ground");
		});
		helper.runAfterDelay(12, () -> {
			boolean may = player.getAbilities().mayfly;
			leave(player);
			check(helper, !may, "it flies without the ring");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void theGaleDoesNotFlyUnpaid(GameTestHelper helper) {
		ServerPlayer player = flyer(helper);
		ItemStack gale = new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE);
		player.getInventory().setItem(4, gale);
		player.getAbilities().flying = true;
		helper.runAfterDelay(4, () -> {
			boolean flying = player.getAbilities().flying;
			leave(player);
			check(helper, !flying && !ElementItem.isOn(gale), "it flies for free");
			helper.succeed();
		});
	}

	/** The flight of the creative and spectator modes is the game's own, with the ring, when it goes and without it. */
	@GameTest(maxTicks = 60)
	public void theFlightFollowsTheGameMode(GameTestHelper helper) {
		ServerPlayer player = flyer(helper);
		ItemStack gale = new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE);
		player.getInventory().setItem(4, gale);
		helper.runAfterDelay(3, () -> {
			check(helper, player.getAbilities().mayfly, "the ring does not lift");
			player.setGameMode(GameType.CREATIVE);
			player.getAbilities().flying = true;
		});
		helper.runAfterDelay(6, () -> {
			check(helper, player.getAbilities().mayfly && player.getAbilities().flying && !ElementItem.isOn(gale), "creative with the ring");
			player.getInventory().setItem(4, ItemStack.EMPTY);
		});
		helper.runAfterDelay(9, () -> {
			check(helper, player.getAbilities().mayfly && player.getAbilities().flying, "creative flight went with the ring");
			player.setGameMode(GameType.SPECTATOR);
		});
		helper.runAfterDelay(12, () -> {
			check(helper, player.getAbilities().mayfly && player.getAbilities().flying, "spectator flight is gone");
			player.setGameMode(GameType.SURVIVAL);
		});
		helper.runAfterDelay(15, () -> {
			check(helper, !player.getAbilities().mayfly && !player.getAbilities().flying, "survival flies without the ring");
			player.getInventory().setItem(4, gale);
		});
		helper.runAfterDelay(18, () -> {
			boolean again = player.getAbilities().mayfly;
			leave(player);
			check(helper, again, "the ring does not lift again");
			helper.succeed();
		});
	}

	/** Who dies in the air comes back on the ground, and flies again only with a ring on the hotbar. */
	@GameTest(maxTicks = 60)
	public void deathEndsTheFlight(GameTestHelper helper) {
		ServerPlayer player = flyer(helper);
		player.getInventory().setItem(4, new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE));
		player.getInventory().setItem(9, new ItemStack(Items.REDSTONE));
		player.getAbilities().flying = true;
		ServerPlayer[] back = new ServerPlayer[1];
		helper.runAfterDelay(3, () -> {
			check(helper, player.getAbilities().mayfly && player.getAbilities().flying, "it does not fly");
			player.getInventory().clearContent();
			player.setHealth(0.0F);
			back[0] = helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
			back[0].setNoGravity(true);
		});
		helper.runAfterDelay(6, () -> {
			check(helper, !back[0].getAbilities().mayfly && !back[0].getAbilities().flying, "it flies after death");
			back[0].getInventory().setItem(4, new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE));
		});
		helper.runAfterDelay(9, () -> {
			boolean again = back[0].getAbilities().mayfly;
			leave(back[0]);
			check(helper, again, "the ring does not lift again");
			helper.succeed();
		});
	}

	/** An amulet that lifts the player for free does not switch the gale on, nor is anything paid. */
	@GameTest(maxTicks = 40)
	public void theGaleStaysOffWhileAnAmuletLifts(GameTestHelper helper) {
		ServerPlayer player = flyer(helper);
		ItemStack gale = new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE);
		still(helper, new BlockPos(3, 2, 3), Blocks.WATER.defaultBlockState());
		player.getInventory().setItem(3, new ItemStack(Ee2Elements.EVERTIDE_AMULET));
		player.getInventory().setItem(9, new ItemStack(Items.REDSTONE, 2));
		// The amulet finds the water at its first turn; the ring comes after that.
		helper.runAfterDelay(3, () -> player.getInventory().setItem(4, gale));
		helper.runAfterDelay(8, () -> {
			boolean flying = player.getAbilities().flying;
			dry(helper);
			leave(player);
			check(helper, flying && !ElementItem.isOn(gale), "flying " + flying + ", ring on " + ElementItem.isOn(gale));
			check(helper, player.getInventory().getItem(9).getCount() == 2, "something was paid");
			helper.succeed();
		});
	}

	@GameTest
	public void noFallHurtsWithTheGale(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.getInventory().setItem(4, new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE));
		DamageSources sources = helper.getLevel().damageSources();
		boolean fall = allows(player, sources.fall());
		boolean pearl = allows(player, sources.enderPearl());
		boolean fire = allows(player, sources.lava());
		leave(player);
		check(helper, !fall && pearl && fire, "fall " + fall + ", pearl " + pearl + ", fire " + fire);
		helper.succeed();
	}

	/** Paid, a turn pushes the zombie away and not the cow; unpaid, the mode ends and the flight does not change. */
	@GameTest(maxTicks = 40)
	public void theSecondModePushesMonstersAway(GameTestHelper helper) {
		ServerPlayer player = flyer(helper);
		Mob zombie = spawnStill(helper, EntityTypes.ZOMBIE, new Vec3(5.5, 2.0, 3.5));
		Mob cow = spawnStill(helper, EntityTypes.COW, new Vec3(1.5, 2.0, 3.5));
		ItemStack gale = new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE);
		player.getInventory().setItem(0, gale);
		player.getInventory().setSelectedSlot(0);
		Ee2Power.handle(player, Ee2Power.KEY_EXTRA);
		boolean on = Ee2Elements.SWIFTWOLFS_RENDING_GALE.secondMode(gale);
		Ee2Elements.SWIFTWOLFS_RENDING_GALE.active(gale, helper.getLevel(), player);
		double away = zombie.getDeltaMovement().x;
		double cowSpeed = cow.getDeltaMovement().horizontalDistance();
		zombie.discard();
		cow.discard();
		check(helper, on && Math.abs(away - 0.12) < 1.0E-6 && cowSpeed == 0.0, "on " + on + ", zombie " + away + ", cow " + cowSpeed);
		helper.runAfterDelay(3, () -> {
			boolean still = Ee2Elements.SWIFTWOLFS_RENDING_GALE.secondMode(gale);
			leave(player);
			check(helper, !still && !ElementItem.isOn(gale), "the mode goes on unpaid");
			helper.succeed();
		});
	}

	@GameTest
	public void theWindThrowsACreatureInGoodWeather(GameTestHelper helper) {
		Weather weather = new Weather(helper);
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(9, new ItemStack(Items.CHARCOAL, 2));
		Mob golem = spawnStill(helper, EntityTypes.IRON_GOLEM, new Vec3(5.5, 1.0, 3.5));
		weather.set(false, 0, false, 0);
		press(player, new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE), Ee2Power.KEY_RELEASE);
		fly(helper, player);
		weather.restore();
		Vec3 speed = golem.getDeltaMovement();
		golem.discard();
		leave(player);
		check(helper, speed.distanceTo(new Vec3(3.982, 1.267, 0.0)) < 1.0E-3, "thrown at " + speed);
		check(helper, player.getInventory().getItem(9).isEmpty(), "not paid");
		helper.succeed();
	}

	/** On a creature the rain strikes twice, each time for two dust; on a block once. */
	@GameTest(skyAccess = true)
	public void theWindCallsLightningInTheRain(GameTestHelper helper) {
		Weather weather = new Weather(helper);
		ServerPlayer player = shooter(helper);
		player.getInventory().setItem(9, new ItemStack(Items.GLOWSTONE_DUST, 7));
		Mob golem = spawnStill(helper, EntityTypes.IRON_GOLEM, new Vec3(5.5, 1.0, 3.5));
		weather.set(true, 1000, false, 1000);
		press(player, new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE), Ee2Power.KEY_RELEASE);
		fly(helper, player);
		golem.discard();
		int onCreature = bolts(helper);
		press(player, new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE), Ee2Power.KEY_RELEASE);
		fly(helper, player);
		weather.restore();
		int onBlock = bolts(helper);
		leave(player);
		check(helper, onCreature == 2 && onBlock == 1, "bolts " + onCreature + " and " + onBlock);
		check(helper, player.getInventory().getItem(9).getCount() == 1, "left " + player.getInventory().getItem(9));
		helper.succeed();
	}

	@GameTest
	public void theWindMakesAStormOfTheRain(GameTestHelper helper) {
		Weather weather = new Weather(helper);
		ServerPlayer player = join(helper);
		player.setNoGravity(true);
		Vec3 ground = helper.absoluteVec(new Vec3(3.5, 0.0, 3.5));
		player.snapTo(new Vec3(ground.x, 126.0, ground.z), 0.0F, -90.0F);
		player.getInventory().setItem(9, star(64));
		List<Integer> storms = new ArrayList<>();
		for (boolean raining : new boolean[] {false, true, true}) {
			weather.set(raining, 1000, false, 0);
			press(player, new ItemStack(Ee2Elements.SWIFTWOLFS_RENDING_GALE), Ee2Power.KEY_RELEASE);
			fly(helper, player);
			storms.add(helper.getLevel().getWeatherData().isThundering() ? helper.getLevel().getWeatherData().getThunderTime() : 0);
		}
		weather.restore();
		leave(player);
		check(helper, storms.equals(List.of(0, 300, 0)), "storms " + storms);
		helper.succeed();
	}

	/** At charge 1, three along the look and seven across it, on the floor alone; nothing without a charge. */
	@GameTest
	public void theWallOfFireStandsOnTheGround(GameTestHelper helper) {
		ServerPlayer player = onFloor(helper);
		press(player, charged(Ee2Elements.RING_OF_IGNITION, 0), Ee2Power.KEY_RELEASE);
		int uncharged = count(helper, BlockPos.ZERO, new BlockPos(7, 7, 7), Blocks.FIRE);
		player.setYRot(-90.0F);
		press(player, charged(Ee2Elements.RING_OF_IGNITION, 1), Ee2Power.KEY_RELEASE);
		int all = count(helper, BlockPos.ZERO, new BlockPos(7, 7, 7), Blocks.FIRE);
		int wall = count(helper, new BlockPos(2, 1, 0), new BlockPos(4, 1, 6), Blocks.FIRE);
		noFire(helper);
		leave(player);
		check(helper, uncharged == 0 && all == 21 && wall == 21, "fire " + uncharged + ", " + all + ", in the wall " + wall);
		helper.succeed();
	}

	@GameTest
	public void theIgnitionPutsOutTheFireAtTheFeet(GameTestHelper helper) {
		ServerPlayer player = onFloor(helper);
		fill(helper, new BlockPos(1, 1, 1), new BlockPos(5, 1, 5), Blocks.FIRE);
		Ee2Elements.RING_OF_IGNITION.passive(new ItemStack(Ee2Elements.RING_OF_IGNITION), helper.getLevel(), player);
		int left = count(helper, BlockPos.ZERO, new BlockPos(7, 7, 7), Blocks.FIRE);
		boolean feet = count(helper, new BlockPos(2, 1, 2), new BlockPos(4, 1, 4), Blocks.FIRE) == 0;
		noFire(helper);
		player.getInventory().setItem(4, new ItemStack(Ee2Elements.RING_OF_IGNITION));
		boolean burns = allows(player, helper.getLevel().damageSources().inFire());
		leave(player);
		check(helper, left == 16 && feet, "fire left " + left);
		check(helper, !burns, "its player burns");
		helper.succeed();
	}

	/** Each block touches a log out of the ring's reach. Turns enough for every cell to be drawn many times. */
	@GameTest
	public void theIgnitionBurnsAwayOnlyWhatBurns(GameTestHelper helper) {
		ServerPlayer player = onFloor(helper);
		List<Block> stay = List.of(Blocks.STONE, Blocks.BEDROCK, Blocks.CHEST, Blocks.SHULKER_BOX, Blocks.LECTERN);
		List<Block> go = List.of(Blocks.OAK_PLANKS, Blocks.OAK_LEAVES);
		List<BlockPos> places = new ArrayList<>();
		for (int i = 0; i < stay.size() + go.size(); i++) {
			BlockPos pos = new BlockPos(i % 4 * 2, 6, i / 4 * 4);
			places.add(pos);
			helper.setBlock(pos.above(), Blocks.OAK_LOG);
			helper.setBlock(pos, i < stay.size() ? stay.get(i) : go.get(i - stay.size()));
			if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof Container container) {
				container.setItem(0, new ItemStack(Items.DIAMOND));
			}
		}
		ItemStack ring = new ItemStack(Ee2Elements.RING_OF_IGNITION);
		for (int turn = 0; turn < 3000; turn++) {
			Ee2Elements.RING_OF_IGNITION.active(ring, helper.getLevel(), player);
		}
		List<String> wrong = new ArrayList<>();
		for (int i = 0; i < places.size(); i++) {
			Block put = i < stay.size() ? stay.get(i) : go.get(i - stay.size());
			if (helper.getBlockState(places.get(i)).is(put) != i < stay.size()) {
				wrong.add(put.getDescriptionId());
			}
			if ((i == 2 || i == 3) && !(helper.getLevel().getBlockEntity(helper.absolutePos(places.get(i))) instanceof Container container
					&& container.getItem(0).is(Items.DIAMOND))) {
				wrong.add("content of " + put.getDescriptionId());
			}
		}
		noFire(helper);
		places.forEach(pos -> helper.setBlock(pos.above(), Blocks.AIR));
		leave(player);
		check(helper, wrong.isEmpty(), "wrong: " + wrong);
		helper.succeed();
	}

	@GameTest
	public void theIgnitionBurnsMonstersAlone(GameTestHelper helper) {
		ServerPlayer player = onFloor(helper);
		Mob zombie = spawnStill(helper, EntityTypes.ZOMBIE, new Vec3(5.5, 1.0, 5.5));
		Mob cow = spawnStill(helper, EntityTypes.COW, new Vec3(1.5, 1.0, 1.5));
		ItemStack ring = new ItemStack(Ee2Elements.RING_OF_IGNITION);
		for (int turn = 0; turn < 2000 && zombie.getRemainingFireTicks() <= 0; turn++) {
			Ee2Elements.RING_OF_IGNITION.active(ring, helper.getLevel(), player);
		}
		int burning = zombie.getRemainingFireTicks();
		boolean hurt = zombie.getHealth() < zombie.getMaxHealth();
		int cowBurning = cow.getRemainingFireTicks();
		zombie.discard();
		cow.discard();
		noFire(helper);
		leave(player);
		check(helper, burning == 1200 && hurt && cowBurning <= 0, "zombie burns " + burning + ", hurt " + hurt + ", cow " + cowBurning);
		helper.succeed();
	}

	/** The ball of the left click sets nothing on fire and is gone in one tick. */
	@GameTest
	public void theFireballIsOnlyAFlash(GameTestHelper helper) {
		ServerPlayer player = shooter(helper);
		press(player, charged(Ee2Elements.RING_OF_IGNITION, 4), Ee2Power.KEY_LEFT_CLICK);
		EssenceEntity shot = shots(helper, player).getFirst();
		shot.tick();
		int fire = count(helper, BlockPos.ZERO, new BlockPos(7, 7, 7), Blocks.FIRE);
		leave(player);
		check(helper, shot.isRemoved() && fire == 0, "removed " + shot.isRemoved() + ", fire " + fire);
		helper.succeed();
	}

	/** At charge 1 two to each side: snow on the floor, ice, and obsidian from a source but not from a flow; the new obsidian gets its snow too. */
	@GameTest
	public void theZeroRingFreezesAround(GameTestHelper helper) {
		ServerPlayer player = onFloor(helper);
		still(helper, new BlockPos(1, 1, 1), Blocks.WATER.defaultBlockState());
		still(helper, new BlockPos(5, 1, 5), Blocks.LAVA.defaultBlockState());
		still(helper, new BlockPos(5, 1, 1), Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 3));
		press(player, charged(Ee2Elements.ZERO_RING, 1), Ee2Power.KEY_RELEASE);
		int snow = count(helper, new BlockPos(1, 1, 1), new BlockPos(5, 1, 5), Blocks.SNOW);
		int all = count(helper, BlockPos.ZERO, new BlockPos(7, 7, 7), Blocks.SNOW);
		boolean onObsidian = helper.getBlockState(new BlockPos(5, 2, 5)).is(Blocks.SNOW);
		boolean flow = helper.getBlockState(new BlockPos(5, 1, 1)).is(Blocks.LAVA);
		dry(helper);
		leave(player);
		helper.assertBlockPresent(Blocks.ICE, new BlockPos(1, 1, 1));
		helper.assertBlockPresent(Blocks.OBSIDIAN, new BlockPos(5, 1, 5));
		check(helper, snow == 22 && all == 23 && onObsidian && flow, "snow " + snow + " of " + all + ", the flow stays " + flow);
		helper.succeed();
	}

	/** Only going east or south is a monster slowed. */
	@GameTest
	public void theZeroRingSlowsMonsters(GameTestHelper helper) {
		ServerPlayer player = onFloor(helper);
		Mob zombie = spawnStill(helper, EntityTypes.ZOMBIE, new Vec3(5.5, 1.0, 5.5));
		ItemStack ring = new ItemStack(Ee2Elements.ZERO_RING);
		zombie.setDeltaMovement(1.0, 0.5, -1.0);
		Ee2Elements.ZERO_RING.active(ring, helper.getLevel(), player);
		Vec3 east = zombie.getDeltaMovement();
		zombie.setDeltaMovement(-1.0, 0.5, -1.0);
		Ee2Elements.ZERO_RING.active(ring, helper.getLevel(), player);
		Vec3 west = zombie.getDeltaMovement();
		zombie.discard();
		leave(player);
		check(helper, east.distanceTo(new Vec3(0.2, 0.5, -0.2)) < 1.0E-6 && west.equals(new Vec3(-1.0, 0.5, -1.0)), "east " + east + ", west " + west);
		helper.succeed();
	}

	@GameTest
	public void theZeroRingThrowsAFreeSnowball(GameTestHelper helper) {
		ServerPlayer player = onFloor(helper);
		ItemStack ring = new ItemStack(Ee2Elements.ZERO_RING);
		press(player, ring, Ee2Power.KEY_LEFT_CLICK);
		List<Snowball> balls = helper.getLevel().getEntitiesOfClass(Snowball.class, player.getBoundingBox().inflate(2.0));
		balls.forEach(Snowball::discard);
		leave(player);
		check(helper, balls.size() == 1 && ring.getCount() == 1, balls.size() + " snowballs");
		helper.succeed();
	}

	/** Who may not build leaves the world as it is. */
	@GameTest
	public void whoMayNotBuildChangesNothing(GameTestHelper helper) {
		ServerPlayer player = onFloor(helper);
		player.getInventory().setItem(9, new ItemStack(Items.GLOWSTONE_DUST));
		player.getAbilities().mayBuild = false;
		press(player, charged(Ee2Elements.RING_OF_IGNITION, 2), Ee2Power.KEY_RELEASE);
		press(player, charged(Ee2Elements.ZERO_RING, 2), Ee2Power.KEY_RELEASE);
		player.setXRot(90.0F);
		press(player, charged(Ee2Elements.DESTRUCTION_CATALYST, 2), Ee2Power.KEY_RELEASE);
		player.gameMode.useItem(player, helper.getLevel(), charged(Ee2Elements.EVERTIDE_AMULET, 0), InteractionHand.MAIN_HAND);
		int floor = count(helper, new BlockPos(0, 0, 0), new BlockPos(6, 0, 6), Blocks.STONE);
		int air = count(helper, new BlockPos(0, 1, 0), new BlockPos(6, 6, 6), Blocks.AIR);
		leave(player);
		check(helper, floor == 49 && air == 7 * 7 * 6, "floor " + floor + ", air " + air);
		helper.succeed();
	}

	/** In the middle of a floor of stone, looking south. */
	private static ServerPlayer onFloor(GameTestHelper helper) {
		fill(helper, BlockPos.ZERO, new BlockPos(6, 0, 6), Blocks.STONE);
		ServerPlayer player = join(helper);
		player.setNoGravity(true);
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 1.0, 3.5)), 0.0F, 0.0F);
		return player;
	}

	private static void noFire(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(-2, -4, -2), new BlockPos(8, 8, 8))) {
			if (helper.getBlockState(pos).is(Blocks.FIRE)) {
				helper.setBlock(pos, Blocks.AIR);
			}
		}
	}

	/** The lightning just called, taken out before it strikes. */
	private static int bolts(GameTestHelper helper) {
		List<LightningBolt> bolts = helper.getLevel().getEntitiesOfClass(LightningBolt.class, AABB.ofSize(helper.absoluteVec(new Vec3(3.5, 3.0, 3.5)), 14, 14, 14));
		bolts.forEach(LightningBolt::discard);
		return bolts.size();
	}

	/** In survival, still in the air. */
	private static ServerPlayer flyer(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.setGameMode(GameType.SURVIVAL);
		player.setNoGravity(true);
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 3.5)));
		return player;
	}

	private static Mob spawnStill(GameTestHelper helper, EntityType<? extends Mob> type, Vec3 pos) {
		Mob mob = helper.spawn(type, pos);
		mob.setNoAi(true);
		mob.setDeltaMovement(Vec3.ZERO);
		return mob;
	}

	/** The one weather of the world, changed and put back in the same tick. */
	private static final class Weather {
		private final WeatherData data;
		private final int clear;
		private final boolean rain;
		private final int rainTime;
		private final boolean thunder;
		private final int thunderTime;

		private Weather(GameTestHelper helper) {
			data = helper.getLevel().getWeatherData();
			clear = data.getClearWeatherTime();
			rain = data.isRaining();
			rainTime = data.getRainTime();
			thunder = data.isThundering();
			thunderTime = data.getThunderTime();
		}

		private void set(boolean raining, int rains, boolean thundering, int thunders) {
			data.setRaining(raining);
			data.setRainTime(rains);
			data.setThundering(thundering);
			data.setThunderTime(thunders);
		}

		private void restore() {
			data.setClearWeatherTime(clear);
			set(rain, rainTime, thunder, thunderTime);
		}
	}

	private static boolean allows(ServerPlayer player, DamageSource source) {
		return ServerLivingEntityEvents.ALLOW_DAMAGE.invoker().allowDamage(player, source, 1.0F);
	}

	/** Sources of water or lava in the structure. */
	private static int sources(GameTestHelper helper) {
		int count = 0;
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(7, 7, 7))) {
			if (helper.getBlockState(pos).getBlock() instanceof LiquidBlock && helper.getBlockState(pos).getFluidState().isSource()) {
				count++;
			}
		}
		return count;
	}

	/** Takes every liquid away, before it runs. */
	private static void dry(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(-3, 0, -3), new BlockPos(10, 8, 10))) {
			if (helper.getBlockState(pos).getBlock() instanceof LiquidBlock) {
				helper.setBlock(pos, Blocks.AIR);
			}
		}
	}

	/** Puts a block down without waking the ones beside, so that a liquid does not run. */
	private static void still(GameTestHelper helper, BlockPos pos, BlockState state) {
		helper.getLevel().setBlock(helper.absolutePos(pos), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	/** The whole flight of the one shot just fired, in this tick. */
	private static void fly(GameTestHelper helper, ServerPlayer player) {
		EssenceEntity shot = shots(helper, player).getFirst();
		for (int tick = 0; tick < 20 && !shot.isRemoved(); tick++) {
			shot.tick();
		}
		check(helper, shot.isRemoved(), "the shot did not end");
	}

	private static List<EssenceEntity> shots(GameTestHelper helper, ServerPlayer player) {
		List<EssenceEntity> shots = helper.getLevel().getEntitiesOfClass(EssenceEntity.class, player.getBoundingBox().inflate(1.0));
		check(helper, shots.size() == 1, shots.size() + " shots");
		return shots;
	}

	/** A player on a floor, looking east at a wall. */
	private static ServerPlayer shooter(GameTestHelper helper) {
		fill(helper, new BlockPos(WALL, 0, 0), new BlockPos(WALL, 6, 6), Blocks.STONE);
		ServerPlayer player = join(helper);
		player.setNoGravity(true);
		player.snapTo(helper.absoluteVec(SHOOTER), -90.0F, 0.0F);
		return player;
	}

	private static int wallHoles(GameTestHelper helper) {
		return 49 - count(helper, new BlockPos(WALL, 0, 0), new BlockPos(WALL, 6, 6), Blocks.STONE);
	}

	private static void press(ServerPlayer player, ItemStack stack, int key) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		Ee2Power.handle(player, key);
	}

	private static ItemStack charged(Item item, int charge) {
		ItemStack stack = new ItemStack(item);
		if (charge > 0) {
			stack.set(Ee2Components.CHARGE, charge);
		}
		return stack;
	}

	private static ItemStack star(long points) {
		ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_EIN);
		KleinStarItem.setPoints(star, points);
		return star;
	}

	private static void useOn(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos, Direction face) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos absolute = helper.absolutePos(pos);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false));
	}

	private static void fill(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
		BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, block));
	}

	private static int count(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
		int count = 0;
		for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
			if (helper.getBlockState(pos).is(block)) {
				count++;
			}
		}
		return count;
	}

	/** With an empty inventory: a payment looks at all of it. */
	private static ServerPlayer join(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().clearContent();
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 6.0, 3.5)));
		return player;
	}

	private static void leave(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
