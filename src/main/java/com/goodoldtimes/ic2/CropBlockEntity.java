package com.goodoldtimes.ic2;

import java.util.EnumSet;
import java.util.Set;

import com.goodoldtimes.ic2.crop.CropSite;
import com.goodoldtimes.ic2.crop.CropState;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What one crop stick holds ({@link CropState}) and the world around it as the crop rules read it
 * ({@link CropSite}). Every field of the state is saved; the three cached readings are not.
 */
public class CropBlockEntity extends BlockEntity implements CropSite {
	private final CropState crop = new CropState();

	public CropBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Crops.CROP_BLOCK_ENTITY, pos, state);
	}

	/** The plant and the storages of this stick. */
	public CropState crop() {
		return crop;
	}

	/** Server ticker: brings the block state in line with the plant when the plant changed. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, CropBlockEntity stick) {
		stick.updateLook();
	}

	/** Sets the block state from the plant if it changed; marks the stick to be saved. */
	void updateLook() {
		if (!crop.dirty || level == null || level.isClientSide()) {
			return;
		}
		crop.dirty = false;
		setChanged();
		BlockState state = getBlockState();
		BlockState look = CropBlock.look(state, crop);
		if (look != state && state.is(Ic2Crops.CROP)) {
			level.setBlock(worldPosition, look, Block.UPDATE_ALL);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("species", crop.species);
		output.putInt("size", crop.size);
		output.putInt("growth", crop.growth);
		output.putInt("gain", crop.gain);
		output.putInt("resistance", crop.resistance);
		output.putInt("scan_level", crop.scanLevel);
		output.putInt("growth_points", crop.growthPoints);
		output.putInt("nutrient_storage", crop.nutrientStorage);
		output.putInt("water_storage", crop.waterStorage);
		output.putInt("weed_ex_storage", crop.weedExStorage);
		output.putBoolean("upgraded", crop.upgraded);
		int[] data = new int[crop.data.length];
		for (int i = 0; i < data.length; i++) {
			data[i] = crop.data[i];
		}
		output.putIntArray("data", data);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		crop.species = input.getIntOr("species", CropState.EMPTY);
		crop.size = input.getIntOr("size", 0);
		crop.growth = input.getIntOr("growth", 0);
		crop.gain = input.getIntOr("gain", 0);
		crop.resistance = input.getIntOr("resistance", 0);
		crop.scanLevel = input.getIntOr("scan_level", 0);
		crop.growthPoints = input.getIntOr("growth_points", 0);
		crop.nutrientStorage = input.getIntOr("nutrient_storage", 0);
		crop.waterStorage = input.getIntOr("water_storage", 0);
		crop.weedExStorage = input.getIntOr("weed_ex_storage", 0);
		crop.upgraded = input.getBooleanOr("upgraded", false);
		crop.data = new short[16];
		int[] data = input.getIntArray("data").orElse(new int[0]);
		for (int i = 0; i < Math.min(data.length, crop.data.length); i++) {
			crop.data[i] = (short) data[i];
		}
		crop.humidity = CropState.UNKNOWN;
		crop.nutrients = CropState.UNKNOWN;
		crop.airQuality = CropState.UNKNOWN;
		crop.dirty = true;
	}

	// ------------------------------------------------ CropSite

	private Level world() {
		return level;
	}

	private String idAt(BlockPos pos) {
		BlockState state = world().getBlockState(pos);
		return state.isAir() ? AIR : BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
	}

	private BlockPos beside(Side side) {
		return worldPosition.offset(side.dx, 0, side.dz);
	}

	@Override
	public int lightLevel() {
		return world().getMaxLocalRawBrightness(worldPosition);
	}

	@Override
	public boolean skyAbove() {
		return world().canSeeSky(worldPosition.above());
	}

	@Override
	public Set<Biome> biome() {
		Holder<net.minecraft.world.level.biome.Biome> biome = world().getBiome(worldPosition);
		Set<Biome> kinds = EnumSet.noneOf(Biome.class);
		if (biome.is(BiomeTags.IS_RIVER) || biome.is(ConventionalBiomeTags.IS_RIVER)) {
			kinds.add(Biome.RIVER);
		}
		if (biome.is(ConventionalBiomeTags.IS_SWAMP)) {
			kinds.add(Biome.SWAMP);
		}
		if (biome.is(BiomeTags.IS_FOREST) || biome.is(ConventionalBiomeTags.IS_FOREST)) {
			kinds.add(Biome.FOREST);
		}
		if (biome.is(BiomeTags.IS_JUNGLE) || biome.is(ConventionalBiomeTags.IS_JUNGLE)) {
			kinds.add(Biome.JUNGLE);
		}
		if (biome.is(ConventionalBiomeTags.IS_DESERT)) {
			kinds.add(Biome.DESERT);
		}
		if (biome.is(ConventionalBiomeTags.IS_MUSHROOM)) {
			kinds.add(Biome.MUSHROOM);
		}
		return kinds;
	}

	@Override
	public int farmlandMoisture() {
		BlockState below = world().getBlockState(worldPosition.below());
		return below.is(Blocks.FARMLAND) ? below.getValue(FarmlandBlock.MOISTURE) : 0;
	}

	@Override
	public int y() {
		return worldPosition.getY();
	}

	@Override
	public boolean closedAt(int dx, int dz) {
		BlockPos pos = worldPosition.offset(dx, 0, dz);
		return world().getBlockState(pos).isSolidRender() || world().getBlockEntity(pos) instanceof CropBlockEntity;
	}

	@Override
	public String blockBelow(int depth) {
		return idAt(worldPosition.below(depth));
	}

	@Override
	public boolean powered() {
		return world().hasNeighborSignal(worldPosition);
	}

	@Override
	public CropState neighbour(Side side) {
		BlockPos pos = beside(side);
		return world().isLoaded(pos) && world().getBlockEntity(pos) instanceof CropBlockEntity stick ? stick.crop : null;
	}

	@Override
	public String blockAt(Side side) {
		return idAt(beside(side));
	}

	@Override
	public String blockUnder(Side side) {
		return idAt(beside(side).below());
	}

	@Override
	public void overgrow(Side side) {
		BlockPos pos = beside(side);
		world().setBlock(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		world().setBlock(pos, Blocks.SHORT_GRASS.defaultBlockState(), Block.UPDATE_ALL);
	}
}
