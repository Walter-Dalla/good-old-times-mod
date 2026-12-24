package com.goodoldtimes.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributeHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.EmptyItemFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.FullItemFluidStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The liquids of Forestry, never a block in the world. Biomass and biofuel live in their buckets
 * and in tanks; their buckets are plain items that cannot be poured, one per stack, leaving the
 * empty bucket in the crafting grid. Seed oil, apple juice, honey, mead and milk have no bucket of
 * their own: they live in tanks, pipes and containers. Called from {@link Forestry#register()}.
 */
public final class ForestryFluids {
	/** Translation key of the biomass name in a tank or a tooltip (its legacy block is air). */
	public static final String BIOMASS_NAME_KEY = "fluid.good-old-times.biomass";
	/** Translation key of the biofuel name in a tank or a tooltip. */
	public static final String BIOFUEL_NAME_KEY = "fluid.good-old-times.biofuel";

	private static final ResourceKey<Item> BIOMASS_BUCKET_KEY = ResourceKey.create(Registries.ITEM, GoodOldTimes.id("biomass_bucket"));
	private static final ResourceKey<Item> BIOFUEL_BUCKET_KEY = ResourceKey.create(Registries.ITEM, GoodOldTimes.id("biofuel_bucket"));

	/** Biomass, {@code good-old-times:biomass}: no block, always a full source. */
	public static final BioFluid BIOMASS = Registry.register(BuiltInRegistries.FLUID, GoodOldTimes.id("biomass"),
			new BioFluid(Fluid.Properties.of().bucketItem(BIOMASS_BUCKET_KEY)));
	/** Biofuel, {@code good-old-times:biofuel}: no block, always a full source. */
	public static final BioFluid BIOFUEL = Registry.register(BuiltInRegistries.FLUID, GoodOldTimes.id("biofuel"),
			new BioFluid(Fluid.Properties.of().bucketItem(BIOFUEL_BUCKET_KEY)));

	/** Seed oil, {@code good-old-times:seed_oil}. */
	public static final BioFluid SEED_OIL = withoutBucket("seed_oil");
	/** Apple juice, {@code good-old-times:apple_juice}. */
	public static final BioFluid APPLE_JUICE = withoutBucket("apple_juice");
	/** Honey, {@code good-old-times:honey}. */
	public static final BioFluid HONEY = withoutBucket("honey");
	/** Mead, {@code good-old-times:mead}: its container is the bottle of short mead. */
	public static final BioFluid MEAD = withoutBucket("mead");
	/** Milk, {@code good-old-times:milk}: its container is the game's milk bucket. */
	public static final BioFluid MILK = withoutBucket("milk");

	public static final Item BIOMASS_BUCKET = bucket("biomass_bucket");
	public static final Item BIOFUEL_BUCKET = bucket("biofuel_bucket");

	private ForestryFluids() {
	}

	private static BioFluid withoutBucket(String path) {
		return Registry.register(BuiltInRegistries.FLUID, GoodOldTimes.id(path), new BioFluid(Fluid.Properties.of()));
	}

	private static Item bucket(String path) {
		return CoreItems.register(path, Item::new, new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET));
	}

	static void register() {
		// The buckets are no BucketItem, so Fabric's bucket storages skip them: one bucket of the
		// liquid inside, and the empty bucket takes one bucket of either.
		storages(BIOMASS_BUCKET, BIOMASS, BIOMASS_NAME_KEY);
		storages(BIOFUEL_BUCKET, BIOFUEL, BIOFUEL_NAME_KEY);
		name(SEED_OIL, "fluid.good-old-times.seed_oil");
		name(APPLE_JUICE, "fluid.good-old-times.apple_juice");
		name(HONEY, "fluid.good-old-times.honey");
		name(MEAD, "fluid.good-old-times.mead");
		name(MILK, "fluid.good-old-times.milk");
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, BIOMASS_BUCKET, BIOFUEL_BUCKET);
	}

	private static void storages(Item bucket, Fluid fluid, String nameKey) {
		FluidStorage.combinedItemApiProvider(bucket).register(context ->
				new FullItemFluidStorage(context, Items.BUCKET, FluidVariant.of(fluid), FluidConstants.BUCKET));
		FluidStorage.combinedItemApiProvider(Items.BUCKET).register(context ->
				new EmptyItemFluidStorage(context, bucket, fluid, FluidConstants.BUCKET));
		name(fluid, nameKey);
	}

	/** The name in a tank or a tooltip: the legacy block, which would give it, is air. */
	private static void name(Fluid fluid, String nameKey) {
		FluidVariantAttributes.register(fluid, new FluidVariantAttributeHandler() {
			@Override
			public Component getName(FluidVariant variant) {
				return Component.translatable(nameKey);
			}
		});
	}

	/** A liquid never in the world (its block is air), always a full source with no shape and no flow. */
	public static final class BioFluid extends Fluid {
		BioFluid(Fluid.Properties properties) {
			super(properties);
		}

		@Override
		public boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState other, Direction direction) {
			return true;
		}

		@Override
		public Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState state) {
			return Vec3.ZERO;
		}

		@Override
		public int getTickDelay(LevelReader level) {
			return 0;
		}

		@Override
		public float getHeight(FluidState state, BlockGetter level, BlockPos pos) {
			return getOwnHeight(state);
		}

		@Override
		public float getOwnHeight(FluidState state) {
			return FluidState.AMOUNT_FULL / 9.0F;
		}

		@Override
		public BlockState createLegacyBlock(FluidState state) {
			return Blocks.AIR.defaultBlockState();
		}

		@Override
		public boolean isSource(FluidState state) {
			return true;
		}

		@Override
		public boolean isFalling(FluidState state) {
			return false;
		}

		@Override
		public int getAmount(FluidState state) {
			return FluidState.AMOUNT_FULL;
		}

		@Override
		public VoxelShape getShape(FluidState state, BlockGetter level, BlockPos pos) {
			return Shapes.empty();
		}
	}
}
