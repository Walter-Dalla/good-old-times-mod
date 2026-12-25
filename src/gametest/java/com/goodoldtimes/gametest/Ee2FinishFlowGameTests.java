package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.AlchemicalChestBlockEntity;
import com.goodoldtimes.ee2.CollectorBlockEntity;
import com.goodoldtimes.ee2.CondenserBlockEntity;
import com.goodoldtimes.ee2.Ee2Chest;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2Energy;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Machines;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Nova;
import com.goodoldtimes.ee2.Ee2Passive;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.Ee2Tools;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.LootBallEntity;
import com.goodoldtimes.ee2.LootBallItem;
import com.goodoldtimes.ee2.MatterFurnaceBlockEntity;
import com.goodoldtimes.ee2.NovaLevel;
import com.goodoldtimes.ee2.NovaPrimedEntity;
import com.goodoldtimes.ee2.RelayBlockEntity;
import com.goodoldtimes.ee2.element.EssenceEntity;
import com.goodoldtimes.ee2.energy.CollectorLevel;
import com.goodoldtimes.ee2.energy.CollectorRule;
import com.goodoldtimes.ee2.energy.EmcNode;
import com.goodoldtimes.ee2.energy.EnergySlots;
import com.goodoldtimes.ee2.energy.EnergyStack;
import com.goodoldtimes.ee2.energy.Neighbours;
import com.goodoldtimes.ee2.energy.RelayLevel;
import com.goodoldtimes.ee2.energy.RelayRule;
import com.goodoldtimes.ee2.energy.TimeFactor;
import com.goodoldtimes.ee2.machine.CondenserRule;
import com.goodoldtimes.ee2.power.PowerState;
import com.goodoldtimes.forestry.ApiaryBlockEntity;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.apiculture.ApiaryRule;
import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the flows across machines and power items of Equivalent Exchange 2. */
public class Ee2FinishFlowGameTests {
	private static final BlockPos RELAY = new BlockPos(3, 3, 3);
	/** The four collectors of the flower, in the order they are placed and ticked. */
	private static final List<Direction> PETALS = List.of(Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH);
	/** Light above a collector at noon under the open sky. */
	private static final int NOON_LIGHT = 15;
	private static final int TICKS = 200;

	// The flower.

	/** What the condenser got, in energy and in the redstone made of it, is what the rules alone give for the same machines. */
	@GameTest(maxTicks = 200, skyAccess = true)
	public void aFlowerOfCollectorsFeedsTheCondenserWhatTheRulesGive(GameTestHelper helper) {
		flower(helper);
		afterLight(helper, () -> {
			flower(helper);
			CondenserBlockEntity condenser = helper.getBlockEntity(RELAY.below(), CondenserBlockEntity.class);
			condenser.setItem(CondenserRule.TARGET, new ItemStack(Items.REDSTONE));
			float pace = TimeFactor.of(helper.getLevel());
			ForestryBeeKit.atNoon(helper, () -> tickFlower(helper, TICKS));
			int made = condenser.countItem(Items.REDSTONE) - 1;
			long held = energy(helper, condenser) + (long) made * Ee2Emc.of(new ItemStack(Items.REDSTONE)) * EmcNode.SCALE;
			long expected = flowerByTheRules(TICKS, pace);
			condenser.clearContent();
			check(helper, expected > 0 && made > 0 && held == expected, "the condenser got " + held + " with " + made + " redstone, the rules give " + expected);
		});
	}

	/** The same flower without a world: what its relay passed on, scaled. */
	private static long flowerByTheRules(int ticks, float pace) {
		long[] taken = new long[1];
		EmcNode condenser = (scaled, commit) -> {
			taken[0] += commit ? scaled : 0;
			return true;
		};
		EmcNode[] petals = new EmcNode[PETALS.size()];
		RelayRule relay = new RelayRule(RelayLevel.MK1, emptySlots(), side -> switch (side) {
			case 1 -> condenser;
			case 2 -> petals[2];
			case 3 -> petals[3];
			case 4 -> petals[0];
			case 5 -> petals[1];
			default -> null;
		}, stack -> 0);
		List<CollectorRule> collectors = new ArrayList<>();
		for (int i = 0; i < petals.length; i++) {
			// It makes no difference to a machine on which of its sides the relay is.
			CollectorRule collector = new CollectorRule(CollectorLevel.MK1, emptySlots(), Neighbours.of(null, null, relay, null, null, null), NO_ITEMS, NO_OUTLET);
			collectors.add(collector);
			petals[i] = collector;
		}
		for (int tick = 0; tick < ticks; tick++) {
			collectors.forEach(collector -> collector.tick(NOON_LIGHT, false, pace));
			relay.tick(pace);
		}
		return taken[0];
	}

	private static EnergySlots emptySlots() {
		return new EnergySlots() {
			@Override
			public EnergyStack get(int slot) {
				return null;
			}

			@Override
			public void set(int slot, EnergyStack stack) {
				throw new IllegalStateException("nothing moves in empty slots");
			}
		};
	}

	private static final CollectorRule.Items NO_ITEMS = new CollectorRule.Items() {
		@Override
		public int emc(EnergyStack stack) {
			return 0;
		}

		@Override
		public boolean isFuel(EnergyStack stack) {
			return false;
		}

		@Override
		public int maxCount(EnergyStack stack) {
			return 0;
		}

		@Override
		public EnergyStack remainder(EnergyStack stack) {
			return null;
		}
	};

	private static final CollectorRule.Outlet NO_OUTLET = new CollectorRule.Outlet() {
		@Override
		public boolean store(EnergyStack stack) {
			return false;
		}

		@Override
		public void drop(EnergyStack stack) {
			throw new IllegalStateException("nothing to drop");
		}
	};

	/**
	 * The flower at work, with a furnace on the relay: loaded from what it saved in the middle, it holds the same and
	 * ends where it would have ended without the reload.
	 */
	@GameTest(maxTicks = 200, skyAccess = true)
	public void theFlowerGoesOnAfterSaveAndLoad(GameTestHelper helper) {
		flower(helper);
		afterLight(helper, () -> {
			flower(helper);
			fresh(helper, RELAY.above(), Ee2Machines.DARK_MATTER_FURNACE);
			MatterFurnaceBlockEntity furnace = helper.getBlockEntity(RELAY.above(), MatterFurnaceBlockEntity.class);
			furnace.setItem(0, new ItemStack(Items.COAL, 3));
			furnace.setItem(1, new ItemStack(Items.COBBLESTONE, 40));
			helper.getBlockEntity(RELAY.below(), CondenserBlockEntity.class).setItem(CondenserRule.TARGET, new ItemStack(Items.REDSTONE));
			helper.getBlockEntity(RELAY, RelayBlockEntity.class).setItem(0, new ItemStack(Items.COAL, 9));
			helper.getBlockEntity(RELAY.east(), CollectorBlockEntity.class).setItem(0, new ItemStack(Items.REDSTONE, 9));
			ForestryBeeKit.atNoon(helper, () -> {
				tickFlower(helper, 50);
				List<CompoundTag> middle = saved(helper);
				check(helper, middle.get(4).getIntOr("scaledEnergy", 0) > 0 && middle.get(4).getIntOr("arrayCounter", 0) > 0, "relay " + middle.get(4));
				check(helper, middle.get(0).getIntOr("sunTime", 0) > 0, "collector " + middle.get(0));
				check(helper, middle.get(6).getIntOr("BurnTime", 0) > 0 && middle.get(6).getIntOr("CookTime", 0) > 0, "furnace " + middle.get(6));
				tickFlower(helper, 50);
				List<CompoundTag> end = saved(helper);
				List<BlockPos> places = places();
				for (int i = 0; i < places.size(); i++) {
					load(helper, places.get(i), middle.get(i));
				}
				same(helper, middle, saved(helper), "right after the reload");
				tickFlower(helper, 50);
				same(helper, end, saved(helper), "50 ticks after the reload");
				check(helper, !end.equals(middle), "nothing worked");
			});
			places().forEach(pos -> helper.getBlockEntity(pos, BaseContainerBlockEntity.class).clearContent());
		});
	}

	/** Four collectors, the relay, the condenser below it and, when there is one, the furnace on it: the order of the ticks. */
	private static List<BlockPos> places() {
		List<BlockPos> places = new ArrayList<>(PETALS.stream().map(RELAY::relative).toList());
		places.addAll(List.of(RELAY, RELAY.below(), RELAY.above()));
		return places;
	}

	/** The flower with new block entities. */
	private static void flower(GameTestHelper helper) {
		PETALS.forEach(side -> fresh(helper, RELAY.relative(side), Ee2Energy.ENERGY_COLLECTOR));
		fresh(helper, RELAY, Ee2Energy.ANTIMATTER_RELAY);
		fresh(helper, RELAY.below(), Ee2Machines.ENERGY_CONDENSER);
	}

	private static void fresh(GameTestHelper helper, BlockPos pos, Block block) {
		if (!helper.getBlockState(pos).is(block)) {
			helper.setBlock(pos, block);
		}
		BlockState state = helper.getBlockState(pos);
		helper.getLevel().setBlockEntity(Objects.requireNonNull(helper.getLevel().getBlockEntity(helper.absolutePos(pos))).getType()
				.create(helper.absolutePos(pos), state));
	}

	/** Runs the machines' own tickers. The relay comes after the collectors: what it received since its last tick is not saved. */
	private static void tickFlower(GameTestHelper helper, int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			for (BlockPos pos : places()) {
				BlockEntity machine = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
				if (machine != null) {
					tick(helper, machine);
				}
			}
		}
	}

	private static void tick(GameTestHelper helper, BlockEntity machine) {
		ServerLevel level = helper.getLevel();
		BlockState state = machine.getBlockState();
		@SuppressWarnings("unchecked")
		BlockEntityTicker<BlockEntity> ticker = (BlockEntityTicker<BlockEntity>) state.getTicker(level, machine.getType());
		Objects.requireNonNull(ticker).tick(level, machine.getBlockPos(), state, machine);
	}

	private static List<CompoundTag> saved(GameTestHelper helper) {
		return places().stream().map(pos -> save(helper, helper.getBlockEntity(pos, BlockEntity.class))).toList();
	}

	private static CompoundTag save(GameTestHelper helper, BlockEntity machine) {
		return machine.saveWithFullMetadata(helper.getLevel().registryAccess());
	}

	/** Puts at {@code pos} a new block entity with this saved data. */
	private static void load(GameTestHelper helper, BlockPos pos, CompoundTag tag) {
		BlockEntity old = helper.getBlockEntity(pos, BlockEntity.class);
		BlockEntity loaded = Objects.requireNonNull(old.getType().create(old.getBlockPos(), old.getBlockState()));
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		helper.getLevel().setBlockEntity(loaded);
	}

	private static void same(GameTestHelper helper, List<CompoundTag> expected, List<CompoundTag> found, String when) {
		for (int i = 0; i < expected.size(); i++) {
			check(helper, expected.get(i).equals(found.get(i)), when + ": " + found.get(i) + ", expected " + expected.get(i));
		}
	}

	private static int energy(GameTestHelper helper, CondenserBlockEntity condenser) {
		return save(helper, condenser).getIntOr("scaledEnergy", 0);
	}

	/** Runs once the light engine, which works beside the ticks, has spread what was placed; then the test succeeds. */
	private static void afterLight(GameTestHelper helper, Runnable action) {
		AtomicReference<CompletableFuture<?>> spread = new AtomicReference<>();
		helper.startSequence().thenExecute(() -> {
			ChunkPos chunk = ChunkPos.containing(helper.absolutePos(RELAY));
			spread.set(helper.getLevel().getChunkSource().getLightEngine().waitForPendingTasks(chunk.x(), chunk.z()));
		}).thenWaitUntil(() -> check(helper, spread.get().isDone(), "the light has not spread")).thenExecute(action).thenSucceed();
	}

	// The crowd.

	/** C, collector; R, relay; D and M, the two furnaces; E, the condenser. */
	private static final List<String> CROWD = List.of("CCRCCC", "CRDRCC", "CCRECR", "CCMRCC", "CCCCC ");
	private static final List<Block> COLLECTORS = List.of(Ee2Energy.ENERGY_COLLECTOR, Ee2Energy.ENERGY_COLLECTOR_MK2, Ee2Energy.ENERGY_COLLECTOR_MK3);
	private static final List<Block> RELAYS = List.of(Ee2Energy.ANTIMATTER_RELAY, Ee2Energy.ANTIMATTER_RELAY_MK2, Ee2Energy.ANTIMATTER_RELAY_MK3);

	/** Twenty collectors, six relays, two furnaces and a condenser side by side, by the ticks of the server, some with work of their own. */
	@GameTest(maxTicks = 160, skyAccess = true)
	public void aCrowdOfMachinesKeepsWithinItsLimits(GameTestHelper helper) {
		List<CollectorBlockEntity> collectors = new ArrayList<>();
		List<RelayBlockEntity> relays = new ArrayList<>();
		List<MatterFurnaceBlockEntity> furnaces = new ArrayList<>();
		CondenserBlockEntity[] condenser = new CondenserBlockEntity[1];
		for (int z = 0; z < CROWD.size(); z++) {
			for (int x = 0; x < CROWD.get(z).length(); x++) {
				BlockPos pos = new BlockPos(1 + x, 2, 1 + z);
				switch (CROWD.get(z).charAt(x)) {
					case 'C' -> {
						helper.setBlock(pos, COLLECTORS.get(collectors.size() % 3));
						CollectorBlockEntity collector = helper.getBlockEntity(pos, CollectorBlockEntity.class);
						if (collectors.size() % 4 == 1) {
							collector.setItem(0, new ItemStack(Items.REDSTONE, 16));
						} else if (collectors.size() % 4 == 3) {
							collector.setItem(0, new ItemStack(Ee2Klein.KLEIN_STAR_EIN));
						}
						collectors.add(collector);
					}
					case 'R' -> {
						helper.setBlock(pos, RELAYS.get(relays.size() % 3));
						RelayBlockEntity relay = helper.getBlockEntity(pos, RelayBlockEntity.class);
						relay.setItem(0, new ItemStack(Items.COAL, 5));
						relays.add(relay);
					}
					case 'D', 'M' -> {
						helper.setBlock(pos, CROWD.get(z).charAt(x) == 'D' ? Ee2Machines.DARK_MATTER_FURNACE : Ee2Machines.RED_MATTER_FURNACE);
						MatterFurnaceBlockEntity furnace = helper.getBlockEntity(pos, MatterFurnaceBlockEntity.class);
						furnace.setItem(1, new ItemStack(Items.COBBLESTONE, 64));
						furnaces.add(furnace);
					}
					case 'E' -> {
						helper.setBlock(pos, Ee2Machines.ENERGY_CONDENSER);
						condenser[0] = helper.getBlockEntity(pos, CondenserBlockEntity.class);
						condenser[0].setItem(CondenserRule.TARGET, new ItemStack(Items.DIAMOND));
					}
					default -> {
					}
				}
			}
		}
		check(helper, collectors.size() == 20 && relays.size() == 6 && furnaces.size() == 2 && condenser[0] != null, "the crowd is not whole");
		Runnable limits = () -> {
			for (CollectorBlockEntity collector : collectors) {
				check(helper, collector.store() >= 0 && collector.store() <= collector.collectorLevel().limit(), "a collector stores " + collector.store());
				ItemStack first = collector.getItem(0);
				check(helper, !(first.getItem() instanceof KleinStarItem star) || KleinStarItem.points(first) <= star.capacity(), "a star holds too much");
			}
			for (RelayBlockEntity relay : relays) {
				check(helper, relay.scaledEnergy() >= 0 && relay.scaledEnergy() <= relay.relayLevel().maximum() * EmcNode.SCALE,
						"a relay stores " + relay.scaledEnergy());
			}
			int energy = energy(helper, condenser[0]);
			check(helper, energy >= 0 && energy <= CondenserRule.CAPACITY, "the condenser stores " + energy);
			for (MatterFurnaceBlockEntity furnace : furnaces) {
				check(helper, furnace.burnTime() >= 0 && furnace.countItem(Items.COBBLESTONE) + furnace.countItem(Items.STONE) == 64,
						"a furnace burns for " + furnace.burnTime());
			}
		};
		for (int tick = 10; tick < 100; tick += 10) {
			helper.runAfterDelay(tick, limits);
		}
		helper.runAfterDelay(100, () -> {
			limits.run();
			check(helper, furnaces.stream().allMatch(furnace -> furnace.countItem(Items.STONE) > 0), "a furnace made nothing");
			check(helper, energy(helper, condenser[0]) + condenser[0].countItem(Items.DIAMOND) - 1 > 0, "the condenser got nothing");
			collectors.forEach(CollectorBlockEntity::clearContent);
			relays.forEach(RelayBlockEntity::clearContent);
			furnaces.forEach(MatterFurnaceBlockEntity::clearContent);
			condenser[0].clearContent();
			helper.succeed();
		});
	}

	// Loot balls.

	/** The vein falls as one loot ball item, which the band in a chest pulls in and opens. The player is gone before it could touch the ball. */
	@GameTest(maxTicks = 120)
	public void aBandInAChestOpensTheBallOfAVein(GameTestHelper helper) {
		BlockPos chestPos = new BlockPos(3, 2, 3);
		helper.setBlock(chestPos, Ee2Chest.ALCHEMICAL_CHEST);
		AlchemicalChestBlockEntity chest = helper.getBlockEntity(chestPos, AlchemicalChestBlockEntity.class);
		List<BlockPos> vein = List.of(new BlockPos(2, 4, 5), new BlockPos(3, 4, 5), new BlockPos(4, 4, 5));
		vein.forEach(pos -> helper.setBlock(pos, Blocks.COAL_ORE));
		ItemStack pickaxe = new ItemStack(Ee2Tools.DARK_MATTER_PICKAXE);
		pickaxe.set(Ee2Components.CHARGE, 1);
		ServerPlayer player = join(helper, new Vec3(3.5, 3.0, 2.5));
		player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
		BlockPos ore = helper.absolutePos(vein.getFirst());
		player.gameMode.useItemOn(player, helper.getLevel(), pickaxe, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(ore), Direction.NORTH, ore, false));
		leave(player);
		vein.forEach(pos -> helper.assertBlockPresent(Blocks.AIR, pos));
		List<ItemEntity> balls = inTheTest(helper, ItemEntity.class);
		check(helper, balls.size() == 1 && balls.getFirst().getItem().getItem() instanceof LootBallItem, "on the ground: " + balls);
		check(helper, inTheTest(helper, LootBallEntity.class).isEmpty(), "a tool made the ball of an explosion");
		chest.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		helper.succeedWhen(() -> {
			check(helper, chest.countItem(Items.COAL) == 3 && !balls.getFirst().isAlive(), "coal in the chest: " + chest.countItem(Items.COAL));
			for (int slot = 0; slot < chest.getContainerSize(); slot++) {
				check(helper, !(chest.getItem(slot).getItem() instanceof LootBallItem), "the ball was stored closed");
			}
			chest.clearContent();
		});
	}

	/** A nova leaves one ball with more than one stack; a condenser with a band takes every one. */
	@GameTest(maxTicks = 120)
	public void aBandInACondenserTakesEveryStackOfANova(GameTestHelper helper) {
		BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(7, 7, 7)).forEach(pos -> {
			if (Math.min(Math.min(pos.getX(), pos.getY()), pos.getZ()) == 0 || Math.max(Math.max(pos.getX(), pos.getY()), pos.getZ()) == 7) {
				helper.setBlock(pos, Blocks.OBSIDIAN);
			}
		});
		Map<Block, Item> blocks = Map.of(Blocks.STONE, Items.COBBLESTONE, Blocks.DIRT, Items.DIRT, Blocks.OAK_PLANKS, Items.OAK_PLANKS, Blocks.GOLD_BLOCK,
				Items.GOLD_BLOCK);
		int x = 1;
		for (Block block : blocks.keySet()) {
			helper.setBlock(new BlockPos(x, 1, 2), block);
			helper.setBlock(new BlockPos(x++, 1, 4), block);
		}
		BlockPos nova = new BlockPos(3, 3, 3);
		helper.setBlock(nova, Ee2Nova.NOVA_CATALYST);
		BlockPos absolute = helper.absolutePos(nova);
		Ee2Nova.NOVA_CATALYST.ignitedByBlast(helper.getLevel(), absolute, helper.getBlockState(nova));
		helper.setBlock(nova, Blocks.AIR);
		List<NovaPrimedEntity> lit = inTheTest(helper, NovaPrimedEntity.class);
		check(helper, lit.size() == 1, lit.size() + " lit novas");
		lit.getFirst().tick();
		List<LootBallEntity> balls = inTheTest(helper, LootBallEntity.class);
		check(helper, balls.size() == 1 && balls.getFirst().items().size() == blocks.size(), "loot balls " + balls);
		helper.setBlock(new BlockPos(3, 1, 3), Ee2Machines.ENERGY_CONDENSER);
		CondenserBlockEntity condenser = helper.getBlockEntity(new BlockPos(3, 1, 3), CondenserBlockEntity.class);
		condenser.setItem(CondenserRule.FIRST, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		helper.succeedWhen(() -> {
			check(helper, !balls.getFirst().isAlive(), "the ball is still there");
			for (Item item : blocks.values()) {
				check(helper, condenser.countItem(item) == 2, item + ": " + condenser.countItem(item));
			}
			check(helper, inTheTest(helper, ItemEntity.class).isEmpty() && condenser.getItem(CondenserRule.TARGET).isEmpty(), "a stack went elsewhere");
			condenser.clearContent();
		});
	}

	// The bees.

	private static final int DARKENED_COST = 139264 * EmcNode.SCALE;
	private static final int REDDENED_COST = 466944 * EmcNode.SCALE;

	/** Every side of the young that mutates takes the cost from the relay of level 2; on another block none does. */
	@GameTest
	public void aRelayPaysForTheDarkenedBees(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		BlockPos relayPos = ForestryBeeKit.APIARY.north();
		int stock = 3 * DARKENED_COST + 7;

		helper.setBlock(ForestryBeeKit.APIARY.below(), Ee2Materials.RED_MATTER_BLOCK);
		check(helper, darkened(helper, apiary, relay(helper, relayPos, Ee2Energy.ANTIMATTER_RELAY_MK2, stock)) == 0, "darkened on red matter");
		check(helper, stockAt(helper, relayPos) == stock, "red matter paid " + stockAt(helper, relayPos));

		helper.setBlock(ForestryBeeKit.APIARY.below(), Ee2Materials.DARK_MATTER_BLOCK);
		check(helper, darkened(helper, apiary, relay(helper, relayPos, Ee2Energy.ANTIMATTER_RELAY_MK3, stock)) == 0, "darkened by a relay of level 3");
		check(helper, stockAt(helper, relayPos) == stock, "the relay of level 3 paid");

		int mutated = darkened(helper, apiary, relay(helper, relayPos, Ee2Energy.ANTIMATTER_RELAY_MK2, stock));
		// Of the six sides, each turns common first about 7 times in 100: at least one is darkened all but always.
		check(helper, mutated > 0 && mutated <= 3 && stockAt(helper, relayPos) == stock - mutated * DARKENED_COST,
				mutated + " darkened sides, " + stockAt(helper, relayPos) + " left of " + stock);
		apiary.clearContent();
		helper.succeed();
	}

	/** A relay on any of the four sides of the apiary pays; one above it or at its corner does not. */
	@GameTest
	public void onlyARelayOnASideOfTheApiaryPays(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		BlockPos at = ForestryBeeKit.APIARY;
		helper.setBlock(at.below(), Ee2Materials.DARK_MATTER_BLOCK);
		int stock = 3 * DARKENED_COST;
		for (BlockPos pos : List.of(at.east(), at.west(), at.south(), at.north())) {
			int mutated = darkened(helper, apiary, relay(helper, pos, Ee2Energy.ANTIMATTER_RELAY_MK2, stock));
			int left = stockAt(helper, pos);
			helper.setBlock(pos, Blocks.AIR);
			check(helper, mutated > 0 && left == stock - mutated * DARKENED_COST, "relay at " + pos + ": " + mutated + " darkened sides, " + left + " left");
		}
		for (BlockPos pos : List.of(at.above(), at.north().east())) {
			int mutated = darkened(helper, apiary, relay(helper, pos, Ee2Energy.ANTIMATTER_RELAY_MK2, stock));
			int left = stockAt(helper, pos);
			helper.setBlock(pos, Blocks.AIR);
			check(helper, mutated == 0 && left == stock, "relay at " + pos + ": " + mutated + " darkened sides, " + left + " left");
		}
		apiary.clearContent();
		helper.succeed();
	}

	/** The reddened bee asks for the red matter block and a relay of level 3. */
	@GameTest
	public void aRelayPaysForTheReddenedBeesOnRedMatter(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		BlockPos relayPos = ForestryBeeKit.APIARY.east();
		int stock = 3 * REDDENED_COST;
		relay(helper, relayPos, Ee2Energy.ANTIMATTER_RELAY_MK3, stock);

		helper.setBlock(ForestryBeeKit.APIARY.below(), Ee2Materials.DARK_MATTER_BLOCK);
		check(helper, sides(helper, apiary, "darkened", "tropical", "reddened") == 0 && stockAt(helper, relayPos) == stock, "reddened on dark matter");

		helper.setBlock(ForestryBeeKit.APIARY.below(), Ee2Materials.RED_MATTER_BLOCK);
		int mutated = sides(helper, apiary, "darkened", "tropical", "reddened");
		check(helper, mutated > 0 && stockAt(helper, relayPos) == stock - mutated * REDDENED_COST,
				mutated + " reddened sides, " + stockAt(helper, relayPos) + " left of " + stock);
		apiary.clearContent();
		helper.succeed();
	}

	/** How many sides of the young of modest and wintry are darkened, with this relay placed. */
	private static int darkened(GameTestHelper helper, ApiaryBlockEntity apiary, RelayBlockEntity relay) {
		return sides(helper, apiary, "modest", "wintry", "darkened");
	}

	/** Lets a queen die; how many sides of her young are of the species {@code child}. */
	private static int sides(GameTestHelper helper, ApiaryBlockEntity apiary, String queen, String mate, String child) {
		apiary.clearContent();
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(Genome.template(queen), Genome.template(mate), 0));
		ForestryBeeKit.ticks(helper, apiary, 1);
		int sides = 0;
		for (int slot = ApiaryRule.PRODUCT_SLOT; slot < ApiaryRule.SLOTS; slot++) {
			BeeData bee = ForestryBeeKit.beeIn(apiary, slot);
			if (bee != null) {
				Genome.Pair species = bee.genome().pair(Gene.SPECIES);
				sides += (species.primary().equals(child) ? 1 : 0) + (species.secondary().equals(child) ? 1 : 0);
			}
		}
		return sides;
	}

	private static RelayBlockEntity relay(GameTestHelper helper, BlockPos pos, Block block, int stock) {
		helper.setBlock(pos, block);
		CompoundTag tag = save(helper, helper.getBlockEntity(pos, RelayBlockEntity.class));
		tag.putInt("scaledEnergy", stock);
		load(helper, pos, tag);
		return helper.getBlockEntity(pos, RelayBlockEntity.class);
	}

	private static int stockAt(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, RelayBlockEntity.class).scaledEnergy();
	}

	/** On her block a darkened bee makes her specialty in a climate that is not hers; on another she makes none. */
	@GameTest
	public void theDarkenedBeeMakesHerSpecialtyOnHerBlock(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		Genome darkened = ForestryBeeKit.with(ForestryBeeKit.with(ForestryBeeKit.with(ForestryBeeKit.hardy("darkened"), Gene.TEMPERATURE_TOLERANCE,
				"tolerance_both_2"), Gene.HUMIDITY_TOLERANCE, "tolerance_both_1"), Gene.SPEED, "speed_fastest");
		BeeTables.Species species = BeeTables.SPECIES.get("darkened");
		Item specialty = BuiltInRegistries.ITEM.getValue(Identifier.parse(species.specialties().getFirst().item()));
		check(helper, species.products().stream().noneMatch(product -> product.item().equals(species.specialties().getFirst().item())), "not only a specialty");
		helper.setBlock(ForestryBeeKit.APIARY.below(), Blocks.STONE);
		check(helper, specialties(helper, apiary, darkened, specialty) == 0, "a specialty on stone");
		helper.setBlock(ForestryBeeKit.APIARY.below(), Ee2Materials.DARK_MATTER_BLOCK);
		check(helper, specialties(helper, apiary, darkened, specialty) > 0, "no specialty in 100 cycles on dark matter");
		apiary.clearContent();
		helper.succeed();
	}

	/** How many of the item a hundred cycles make. */
	private static int specialties(GameTestHelper helper, ApiaryBlockEntity apiary, Genome genome, Item specialty) {
		int made = 0;
		for (int cycle = 0; cycle < 100; cycle++) {
			apiary.clearContent();
			apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(genome, null, 20));
			ForestryBeeKit.ticks(helper, apiary, ApiaryRule.CYCLE_TICKS);
			made += ForestryBeeKit.products(apiary, specialty);
		}
		return made;
	}

	// The lens.

	/** The shot takes the nova out of its place as a lit one that explodes in its next tick; it drops nothing. */
	@GameTest
	public void aHyperkineticShotLightsANova(GameTestHelper helper) {
		BlockPos nova = new BlockPos(6, 2, 3);
		helper.setBlock(nova, Ee2Nova.NOVA_CATALYST);
		ServerPlayer player = join(helper, new Vec3(0.5, 1.0, 3.5));
		player.setNoGravity(true);
		player.snapTo(player.position(), -90.0F, 0.0F);
		player.getInventory().setItem(9, new ItemStack(Items.GLOWSTONE_DUST));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ee2Elements.HYPERKINETIC_LENS));
		Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
		List<EssenceEntity> shots = helper.getLevel().getEntitiesOfClass(EssenceEntity.class, player.getBoundingBox().inflate(1.0));
		check(helper, shots.size() == 1, shots.size() + " shots");
		for (int tick = 0; tick < 20 && !shots.getFirst().isRemoved(); tick++) {
			shots.getFirst().tick();
		}
		leave(player);
		List<NovaPrimedEntity> lit = inTheTest(helper, NovaPrimedEntity.class);
		lit.forEach(Entity::discard);
		check(helper, player.getInventory().getItem(9).isEmpty(), "the shot was not paid");
		helper.assertBlockPresent(Blocks.AIR, nova);
		check(helper, lit.size() == 1 && lit.getFirst().nova() == NovaLevel.CATALYST && lit.getFirst().getFuse() == 0, "lit novas " + lit);
		check(helper, inTheTest(helper, ItemEntity.class).isEmpty() && inTheTest(helper, LootBallEntity.class).isEmpty(), "it also dropped something");
		helper.succeed();
	}

	// The Void Ring.

	/** The band and the gem go into the ring only while they are off; what a gem remembers does not matter. */
	@GameTest
	public void theVoidRingTakesTheGemAndTheBandOnlyWhenOff(GameTestHelper helper) {
		ItemStack band = new ItemStack(Ee2Passive.BLACK_HOLE_BAND);
		ItemStack gem = new ItemStack(Ee2Passive.GEM_OF_ETERNAL_DENSITY);
		gem.set(Ee2Passive.DENSITY_TARGET, GoodOldTimes.id("dark_matter"));
		check(helper, voidRing(helper, band, gem), "refused while both are off");
		check(helper, !voidRing(helper, switched(band, true), gem), "took a band that is on");
		check(helper, !voidRing(helper, band, switched(gem, true)), "took a gem that is on");
		check(helper, voidRing(helper, switched(band, false), switched(gem, false)), "refused a component that says off");
		helper.succeed();
	}

	private static ItemStack switched(ItemStack stack, boolean on) {
		ItemStack copy = stack.copy();
		copy.set(Ee2Components.ACTIVE, on);
		return copy;
	}

	private static boolean voidRing(GameTestHelper helper, ItemStack band, ItemStack gem) {
		CraftingInput input = CraftingInput.of(2, 2, List.of(band, gem, new ItemStack(Ee2Materials.RED_MATTER), new ItemStack(Ee2Materials.RED_MATTER)));
		return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY).is(Ee2Passive.VOID_RING);
	}

	// Kit.

	/** The living entities of a kind in the test. */
	private static <T extends Entity> List<T> inTheTest(GameTestHelper helper, Class<T> type) {
		return helper.getLevel().getEntitiesOfClass(type, new AABB(helper.absolutePos(new BlockPos(3, 3, 3))).inflate(5.0), Entity::isAlive);
	}

	/** A survival player with an empty inventory. */
	private static ServerPlayer join(GameTestHelper helper, Vec3 pos) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.getInventory().clearContent();
		player.snapTo(helper.absoluteVec(pos));
		return player;
	}

	private static void leave(ServerPlayer player) {
		PowerState.forget(player.getUUID());
		player.level().getServer().getPlayerList().remove(player);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}
}
