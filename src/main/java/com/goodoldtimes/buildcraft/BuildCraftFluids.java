package com.goodoldtimes.buildcraft;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The fluids of BuildCraft Energy 3.1.5: oil, which lies in the world as a block and flows like the
 * water of 1.2.5 (same material) but never makes a new source; and fuel, which in 3.1.5 is never a
 * block and only lives in a bucket (and, in later runs, in tanks). Their buckets are here too.
 * Called from {@link BuildCraft#register()}.
 */
public final class BuildCraftFluids {
	/** Translation key of the fuel's name in a tank or a tooltip (its legacy block is air). */
	public static final String FUEL_NAME_KEY = "fluid.good-old-times.fuel";

	/** 1.2.5's tick rate of a water-material liquid, in ticks. */
	public static final int OIL_TICK_DELAY = 5;
	/** How much the level falls per block of horizontal flow. */
	public static final int OIL_DROP_OFF = 1;
	/** How far the flow looks for a way down. */
	public static final int OIL_SLOPE_FIND_DISTANCE = 4;
	/** The oil blocks' strength 100 of 1.2.5, as the explosion resistance of the fluid. */
	public static final float OIL_EXPLOSION_RESISTANCE = 100.0F;

	private static final ResourceKey<Item> OIL_BUCKET_KEY = ResourceKey.create(Registries.ITEM, GoodOldTimes.id("oil_bucket"));
	private static final ResourceKey<Item> FUEL_BUCKET_KEY = ResourceKey.create(Registries.ITEM, GoodOldTimes.id("fuel_bucket"));

	/**
	 * Oil, {@code good-old-times:oil}. Water's drag, fall reset, drowning, boats and fog: 1.2.5 gave
	 * oil the water material, and an entity in it behaved and saw as in water.
	 */
	public static final OilFluid OIL = Registry.register(BuiltInRegistries.FLUID, GoodOldTimes.id("oil"), new OilFluid(Fluid.Properties.of()
			.bucketItem(OIL_BUCKET_KEY)
			.soundEvent(SoundEvents.BUCKET_FILL)
			.explosionResistance(OIL_EXPLOSION_RESISTANCE)
			.drag(0.8F)
			.fallDistanceMultiplier(0.0F)
			.fogType(FogType.WATER)
			.canDrownIn()
			.supportsBoats()));

	/** Fuel, {@code good-old-times:fuel}: no block, always a full source. */
	public static final FuelFluid FUEL = Registry.register(BuiltInRegistries.FLUID, GoodOldTimes.id("fuel"), new FuelFluid(Fluid.Properties.of()
			.bucketItem(FUEL_BUCKET_KEY)));

	/**
	 * The oil in the world, {@code good-old-times:oil}: the game's water block values (replaceable,
	 * no collision, strength 100, popped by a piston, no loot, no sound), black on the map. No item.
	 */
	public static final LiquidBlock OIL_BLOCK = CoreBlocks.register("oil", properties -> new LiquidBlock(OIL, properties),
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_BLACK)
					.replaceable()
					.noCollision()
					.strength(OIL_EXPLOSION_RESISTANCE)
					.pushReaction(PushReaction.POPPED)
					.noLootTable()
					.liquid()
					.noSound(),
			CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);

	/** Pours and picks up oil; one per stack, the empty bucket stays in the grid after crafting. */
	public static final BucketItem OIL_BUCKET = CoreItems.register("oil_bucket", properties -> new BucketItem(OIL, properties),
			new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET));
	/** A bucket of fuel: a plain item in 3.1.5, it cannot be poured. One per stack, the empty bucket stays after crafting. */
	public static final Item FUEL_BUCKET = CoreItems.register("fuel_bucket", Item::new,
			new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET));

	private BuildCraftFluids() {
	}

	static void register() {
		// The fuel bucket is no BucketItem, so Fabric's bucket storages skip it: one bucket of fuel inside,
		// and the empty bucket takes one bucket of fuel.
		FluidStorage.combinedItemApiProvider(FUEL_BUCKET).register(context ->
				new FullItemFluidStorage(context, Items.BUCKET, FluidVariant.of(FUEL), FluidConstants.BUCKET));
		FluidStorage.combinedItemApiProvider(Items.BUCKET).register(context ->
				new EmptyItemFluidStorage(context, FUEL_BUCKET, FUEL, FluidConstants.BUCKET));
		FluidVariantAttributes.register(FUEL, new FluidVariantAttributeHandler() {
			@Override
			public Component getName(FluidVariant variant) {
				return Component.translatable(FUEL_NAME_KEY);
			}
		});
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_ENERGY, OIL_BUCKET, FUEL_BUCKET);
	}

	/**
	 * Oil: the water's flow (delay 5, drop-off 1, slope distance 4) except that two sources never
	 * make a third (3.1.5's flowing oil counted the neighbouring sources and never read the count).
	 */
	public static final class OilFluid extends FlowingFluid {
		OilFluid(Fluid.Properties properties) {
			super(properties);
		}

		@Override
		protected boolean canConvertToSource(ServerLevel level) {
			return false;
		}

		@Override
		public int getSlopeFindDistance(LevelReader level) {
			return OIL_SLOPE_FIND_DISTANCE;
		}

		@Override
		public int getDropOff(LevelReader level) {
			return OIL_DROP_OFF;
		}

		@Override
		public int getTickDelay(LevelReader level) {
			return OIL_TICK_DELAY;
		}

		@Override
		public BlockState createLegacyBlock(FluidState state) {
			return OIL_BLOCK.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
		}

		/** Another fluid flowing down replaces it, as for water. */
		@Override
		public boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState other, Direction direction) {
			return direction == Direction.DOWN && !other.is(this);
		}
	}

	/** Fuel: never in the world (its block is air), always a full source with no shape and no flow. */
	public static final class FuelFluid extends Fluid {
		FuelFluid(Fluid.Properties properties) {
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
