package com.goodoldtimes.ee2.ring;

import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import com.goodoldtimes.ee2.area.Shape.Look;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * What the Harvest Goddess Band does to the plants of an area ({@code docs/modpack/equivalent-exchange-2-aneis.md},
 * "Harvest Goddess Band"). Every scan reads the world live, x then y then z rising, so what one block becomes is seen by
 * the next.
 */
public final class Harvest {
	/** Blocks to each side that growing and reaping reach. */
	private static final int REACH = 5;
	/** Blocks to each side a sapling is fertilised in, and any other plant. */
	private static final int SAPLING_REACH = 15;
	private static final int PLANT_REACH = 3;

	/** One draw in this many, for each plant and tick. */
	private static final int CROP_GROWS = 600;
	private static final int CROP_GROWS_WHILE_REAPING = 400;
	private static final int STALK_GROWS = 600;
	private static final int GRASS_SPROUTS = 4000;
	private static final int DIRT_TURNS_GREEN = 800;
	private static final int FLOWER_TRIES = 2;
	private static final int FLOWER_SPREADS_WEST = 800;
	private static final int FLOWER_SPREADS_NORTH = 1800;
	/** Of 100. */
	private static final int TREE_CHANCE = 25;

	/** The chance of each item of the first of the two drops; the second drop is whole. */
	private static final float EXTRA_DROP = 0.05F;
	private static final float EXTRA_STALK_DROP = 0.25F;

	/** Cane and cactus grow while the block this far below is not one of them, and are reaped when it is. */
	private static final int STALK_HEIGHT = 4;

	private static final int FIELD = 5;
	private static final int CACTUS_STEP = 5;
	private static final int WOOD = 8;
	private static final int SAPLING_STEP = 4;

	private Harvest() {
	}

	/**
	 * Where and how it is done.
	 *
	 * @param allowed whether the block at a position may be changed, asked before anything is drawn or paid for it
	 * @param smokes  one change in this many smokes: 8 for the band, 1 for what always smokes
	 */
	public record Garden(ServerLevel level, Predicate<BlockPos> allowed, RandomSource random, int smokes) {
		/** One draw in this many smokes, for the band. */
		public static final int BAND_SMOKES = 8;

		private BlockState at(BlockPos pos) {
			return level.getBlockState(pos);
		}

		private boolean air(BlockPos pos) {
			return at(pos).isAir();
		}

		private boolean drawn(int oneIn) {
			return random.nextInt(oneIn) == 0;
		}

		private void set(BlockPos pos, BlockState state) {
			level.setBlock(pos, state, Block.UPDATE_ALL);
		}

		private void smoke(BlockPos pos) {
			if (drawn(smokes)) {
				// A count of 0 sends the offsets as the particle's speed.
				level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX(), pos.getY(), pos.getZ(), 0, 0.0, 0.05, 0.0, 1.0);
			}
		}

		/** Drops what {@code state} gives, each single item with chance {@code luck}. */
		private void drop(BlockPos pos, BlockState state, float luck) {
			for (ItemStack stack : Block.getDrops(state, level, pos, null, null, ItemStack.EMPTY)) {
				for (int i = 0; i < stack.getCount(); i++) {
					if (random.nextFloat() <= luck) {
						Block.popResource(level, pos, stack.copyWithCount(1));
					}
				}
			}
		}

		/** The first drop of what is reaped, by chance, and the second. */
		private void dropTwice(BlockPos pos, BlockState state, float extra) {
			drop(pos, state, extra);
			drop(pos, state, 1.0F);
		}

		/** The two drops of a plant that is reaped, which then is gone. */
		private void reap(BlockPos pos, BlockState state, float extra) {
			dropTwice(pos, state, extra);
			set(pos, Blocks.AIR.defaultBlockState());
		}
	}

	/** One tick of slow growth around {@code centre}. */
	public static void grow(Garden garden, BlockPos centre) {
		cube(centre, REACH, pos -> grow(garden, pos, garden.at(pos)));
	}

	private static void grow(Garden garden, BlockPos pos, BlockState state) {
		if (isCrop(state)) {
			if (!isRipe(state) && garden.allowed.test(pos) && garden.drawn(CROP_GROWS)) {
				garden.set(pos, older(state));
			}
		} else if (isFlower(state)) {
			if (garden.drawn(FLOWER_TRIES)) {
				spread(garden, pos, state);
			}
		} else if (state.is(Blocks.GRASS_BLOCK)) {
			BlockPos above = pos.above();
			if (garden.air(above) && garden.allowed.test(above) && garden.drawn(GRASS_SPROUTS)) {
				garden.set(above, Blocks.SHORT_GRASS.defaultBlockState());
			}
		} else if (state.is(Blocks.DIRT)) {
			if (garden.air(pos.above()) && garden.allowed.test(pos) && garden.drawn(DIRT_TURNS_GREEN)) {
				garden.set(pos, Blocks.GRASS_BLOCK.defaultBlockState());
			}
		} else if (isStalk(state)) {
			BlockPos above = pos.above();
			if (garden.air(above) && !isStalk(garden.at(pos.below(STALK_HEIGHT))) && garden.allowed.test(above) && garden.drawn(STALK_GROWS)) {
				garden.set(above, state.getBlock().defaultBlockState());
				garden.smoke(pos);
			}
		}
	}

	/** A flower spreads to the west, or to the north when there is no room there, over grass only. */
	private static void spread(Garden garden, BlockPos pos, BlockState state) {
		BlockPos west = pos.west();
		BlockPos north = pos.north();
		if (hasRoomOnGrass(garden, west)) {
			spread(garden, west, state, FLOWER_SPREADS_WEST);
		} else if (hasRoomOnGrass(garden, north)) {
			spread(garden, north, state, FLOWER_SPREADS_NORTH);
		}
	}

	private static void spread(Garden garden, BlockPos to, BlockState state, int oneIn) {
		if (garden.allowed.test(to) && garden.drawn(oneIn)) {
			garden.set(to, state);
			garden.smoke(to);
		}
	}

	private static boolean hasRoomOnGrass(Garden garden, BlockPos pos) {
		return garden.air(pos) && garden.at(pos.below()).is(Blocks.GRASS_BLOCK);
	}

	/** One tick of reaping around {@code centre}: what is ripe drops twice, the first time only by chance. */
	public static void reap(Garden garden, BlockPos centre) {
		cube(centre, REACH, pos -> reap(garden, pos, garden.at(pos)));
	}

	private static void reap(Garden garden, BlockPos pos, BlockState state) {
		if (isCrop(state)) {
			if (!garden.allowed.test(pos)) {
				return;
			}
			if (isRipe(state)) {
				garden.reap(pos, state, EXTRA_DROP);
				garden.smoke(pos);
			} else if (garden.drawn(CROP_GROWS_WHILE_REAPING)) {
				garden.set(pos, older(state));
			}
		} else if (isFlower(state) || isGrass(state)) {
			if (garden.allowed.test(pos)) {
				garden.reap(pos, state, EXTRA_DROP);
				garden.smoke(pos);
			}
		} else if (isStalk(state) && garden.at(pos.below(STALK_HEIGHT)).is(state.getBlock())) {
			// A cane keeps its lowest block; a cactus is taken from the root.
			BlockPos cut = pos.below(state.is(Blocks.SUGAR_CANE) ? STALK_HEIGHT - 1 : STALK_HEIGHT);
			if (garden.allowed.test(cut)) {
				garden.dropTwice(cut, state, EXTRA_STALK_DROP);
				// Two canes may stand one over the other with something else between them, which the original deleted: it
				// stays, and the cane that stands on it falls all the same.
				if (garden.at(cut).is(state.getBlock())) {
					garden.set(cut, Blocks.AIR.defaultBlockState());
				}
				fall(garden, cut.above(), state.getBlock());
				garden.smoke(pos.below(STALK_HEIGHT - 1));
			}
		}
	}

	/** The stalk that stood on the cut falls at once, before the scan reads it, each block for its one drop. */
	private static void fall(Garden garden, BlockPos from, Block stalk) {
		for (BlockPos pos = from; garden.at(pos).is(stalk); pos = pos.above()) {
			garden.drop(pos, garden.at(pos), 1.0F);
			garden.set(pos, Blocks.AIR.defaultBlockState());
		}
	}

	/**
	 * Fertilises saplings and, nearer, the other plants. The price is asked once, at the first plant that has a use for
	 * it, and again at the next one as long as it is not paid.
	 *
	 * @param paidByAnother runs once, when that first plant is not a crop
	 */
	public static void fertilise(Garden garden, BlockPos centre, BooleanSupplier pay, Runnable paidByAnother) {
		boolean[] paid = new boolean[1];
		Predicate<Boolean> pays = crop -> {
			if (!paid[0] && pay.getAsBoolean()) {
				paid[0] = true;
				if (!crop) {
					paidByAnother.run();
				}
			}
			return paid[0];
		};
		cube(centre, SAPLING_REACH, pos -> {
			BlockState state = garden.at(pos);
			if (state.isAir()) {
				return;
			}
			if (isSapling(state)) {
				if (garden.allowed.test(pos) && pays.test(false) && garden.random.nextInt(100) < TREE_CHANCE) {
					garden.smoke(pos);
					growTree(garden, pos, state);
				}
			} else if (pos.distChessboard(centre) <= PLANT_REACH) {
				fertilise(garden, pos, state, pays);
			}
		});
	}

	private static void fertilise(Garden garden, BlockPos pos, BlockState state, Predicate<Boolean> pays) {
		if (isCrop(state)) {
			if (!isRipe(state) && garden.allowed.test(pos) && pays.test(true)) {
				garden.smoke(pos);
				garden.set(pos, older(state));
			}
		} else if (isStalk(state)) {
			BlockPos above = pos.above();
			if (!garden.at(pos.below(STALK_HEIGHT)).is(state.getBlock()) && garden.air(above) && garden.allowed.test(above) && pays.test(false)) {
				garden.set(above, state.getBlock().defaultBlockState());
			}
		} else if (isFlower(state)) {
			// Unlike the slow spreading, whatever is below: a flower may hang in the air until something touches it.
			BlockPos to = garden.air(pos.west()) ? pos.west() : pos.north();
			if (garden.air(to) && garden.allowed.test(to) && pays.test(false)) {
				garden.set(to, state);
			}
		}
	}

	/** Grows the tree whatever the light and the stage of the sapling, which stays as it was when there is no room. */
	private static void growTree(Garden garden, BlockPos pos, BlockState state) {
		if (state.getBlock() instanceof SaplingBlock sapling) {
			BlockState ready = state.setValue(SaplingBlock.STAGE, 1);
			sapling.advanceTree(garden.level, pos, ready, garden.random);
			if (garden.at(pos) == ready) {
				garden.level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		} else if (state.getBlock() instanceof BonemealableBlock plant
				&& plant.isValidBonemealTarget(garden.level, pos, state, BonemealSource.INTERACTION)) {
			plant.performBonemeal(garden.level, garden.random, pos, state, BonemealSource.INTERACTION);
		}
	}

	/** Whether a click on {@code state} plants something; {@link #plant} does nothing on any other. */
	public static boolean isPlantable(BlockState state) {
		return state.is(Blocks.FARMLAND) || state.is(BlockTags.SAND) || isSoil(state) || isGrass(state);
	}

	/**
	 * Plants around a clicked block: wheat on farmland, cactus on sand, cane on soil with water beside the click, else trees.
	 *
	 * @param pay takes one of the item from whoever plants, asked once for each plant
	 */
	public static void plant(Garden garden, BlockPos clicked, Look look, Predicate<Item> pay) {
		BlockState state = garden.at(clicked);
		if (state.is(Blocks.FARMLAND)) {
			square(clicked, FIELD, 1, ground -> {
				if (garden.at(ground).is(Blocks.FARMLAND) && plantOne(garden, ground, Items.WHEAT_SEEDS, Blocks.WHEAT, pay)) {
					garden.smoke(ground);
				}
			});
		} else if (state.is(BlockTags.SAND)) {
			// Moved ahead of a player who looks to the side; the vertical looks step along y only.
			square(clicked.offset(look.x * FIELD, 0, look.z * FIELD), FIELD, CACTUS_STEP, ground -> {
				if (garden.at(ground).is(BlockTags.SAND) && plantOne(garden, ground, Items.CACTUS, Blocks.CACTUS, pay)) {
					garden.smoke(ground);
				}
			});
		} else if (isGrass(state)) {
			if (garden.allowed.test(clicked)) {
				mow(garden, clicked, state);
				plantOnSoil(garden, clicked.below(), pay);
			}
		} else if (isSoil(state)) {
			plantOnSoil(garden, clicked, pay);
		}
	}

	private static void plantOnSoil(Garden garden, BlockPos clicked, Predicate<Item> pay) {
		if (hasWaterBeside(garden, clicked)) {
			square(clicked, WOOD, 1, ground -> {
				if (isSoil(garden.at(ground)) && hasWaterBeside(garden, ground)) {
					plantOne(garden, ground, Items.SUGAR_CANE, Blocks.SUGAR_CANE, pay);
				}
			});
			return;
		}
		square(clicked, WOOD, SAPLING_STEP, ground -> {
			BlockPos above = ground.above();
			BlockState cover = garden.at(above);
			if (!isSoil(garden.at(ground)) || !cover.isAir() && !isGrass(cover) || !garden.allowed.test(above)) {
				return;
			}
			Block sapling = paidSapling(pay);
			if (sapling != null) {
				if (isGrass(cover)) {
					mow(garden, above, cover);
				}
				garden.set(above, sapling.defaultBlockState());
				garden.smoke(ground);
			}
		});
	}

	/** Oak first, then spruce, then birch; the original never plants its fourth, the jungle's. */
	private static Block paidSapling(Predicate<Item> pay) {
		for (Block sapling : new Block[] {Blocks.OAK_SAPLING, Blocks.SPRUCE_SAPLING, Blocks.BIRCH_SAPLING}) {
			if (pay.test(sapling.asItem())) {
				return sapling;
			}
		}
		return null;
	}

	private static boolean plantOne(Garden garden, BlockPos ground, Item price, Block plant, Predicate<Item> pay) {
		BlockPos above = ground.above();
		if (!garden.air(above) || !garden.allowed.test(above) || !pay.test(price)) {
			return false;
		}
		garden.set(above, plant.defaultBlockState());
		return true;
	}

	private static void mow(Garden garden, BlockPos pos, BlockState grass) {
		garden.drop(pos, grass, 1.0F);
		garden.set(pos, Blocks.AIR.defaultBlockState());
	}

	private static boolean hasWaterBeside(Garden garden, BlockPos pos) {
		return isWater(garden, pos.east()) || isWater(garden, pos.west()) || isWater(garden, pos.south()) || isWater(garden, pos.north());
	}

	private static boolean isWater(Garden garden, BlockPos pos) {
		return garden.level.getFluidState(pos).is(FluidTags.WATER);
	}

	private static boolean isSoil(BlockState state) {
		return state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK);
	}

	/** The crops of today that grow by age, as wheat did. */
	private static boolean isCrop(BlockState state) {
		return state.is(BlockTags.CROPS) && state.getBlock() instanceof CropBlock;
	}

	private static boolean isRipe(BlockState crop) {
		return ((CropBlock) crop.getBlock()).isMaxAge(crop);
	}

	private static BlockState older(BlockState state) {
		CropBlock crop = (CropBlock) state.getBlock();
		return crop.getStateForAge(crop.getAge(state) + 1);
	}

	/** The small flowers of today and the two mushrooms. */
	private static boolean isFlower(BlockState state) {
		return state.is(BlockTags.SMALL_FLOWERS) || state.is(Blocks.BROWN_MUSHROOM) || state.is(Blocks.RED_MUSHROOM);
	}

	/** What was one block, the tall grass, in 1.2.5. */
	private static boolean isGrass(BlockState state) {
		return state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN);
	}

	private static boolean isStalk(BlockState state) {
		return state.is(Blocks.SUGAR_CANE) || state.is(Blocks.CACTUS);
	}

	/** Not the mangrove's fruit still hanging from its leaves. */
	private static boolean isSapling(BlockState state) {
		return state.is(BlockTags.SAPLINGS) && !state.getValueOrElse(BlockStateProperties.HANGING, false);
	}

	private interface Visit {
		void at(BlockPos pos);
	}

	private static void cube(BlockPos centre, int reach, Visit visit) {
		for (int x = -reach; x <= reach; x++) {
			for (int y = -reach; y <= reach; y++) {
				for (int z = -reach; z <= reach; z++) {
					visit.at(centre.offset(x, y, z));
				}
			}
		}
	}

	/** The positions at the height of {@code centre}, {@code step} apart counted from it. */
	private static void square(BlockPos centre, int reach, int step, Visit visit) {
		for (int x = -reach; x <= reach; x++) {
			for (int z = -reach; z <= reach; z++) {
				if (x % step == 0 && z % step == 0) {
					visit.at(centre.offset(x, 0, z));
				}
			}
		}
	}
}
