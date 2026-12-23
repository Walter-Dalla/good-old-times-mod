package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;

import com.goodoldtimes.ic2.crop.CropCard;
import com.goodoldtimes.ic2.crop.CropRule;
import com.goodoldtimes.ic2.crop.CropSite;
import com.goodoldtimes.ic2.crop.CropSpecies;
import com.goodoldtimes.ic2.crop.CropState;
import com.goodoldtimes.ic2.crop.ModernCropSpecies;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
	/** A base seed: the item, how many of it plant one, and the plant it gives. */
	private record BaseSeed(int species, int size, int growth, int gain, int resistance, int count) {
	}

	/**
	 * Game items that plant a species on an empty stick (1.95b's base seeds), by item id. The rose of
	 * 1.2.5 is the poppy. The plants of today's game follow, each planted by its own item.
	 */
	private static final Map<String, BaseSeed> BASE_SEEDS = Map.ofEntries(
			Map.entry("minecraft:wheat_seeds", new BaseSeed(CropSpecies.WHEAT.id(), 1, 1, 1, 1, 1)),
			Map.entry("minecraft:pumpkin_seeds", new BaseSeed(CropSpecies.PUMPKIN.id(), 1, 1, 1, 1, 1)),
			Map.entry("minecraft:melon_seeds", new BaseSeed(CropSpecies.MELON.id(), 1, 1, 1, 1, 1)),
			Map.entry("minecraft:nether_wart", new BaseSeed(CropSpecies.NETHER_WART.id(), 1, 1, 1, 1, 1)),
			Map.entry("good-old-times:terra_wart", new BaseSeed(CropSpecies.TERRA_WART.id(), 1, 1, 1, 1, 1)),
			Map.entry("good-old-times:coffee_beans", new BaseSeed(CropSpecies.COFFEE.id(), 1, 1, 1, 1, 1)),
			Map.entry("minecraft:sugar_cane", new BaseSeed(CropSpecies.REED.id(), 1, 3, 0, 2, 1)),
			Map.entry("minecraft:cocoa_beans", new BaseSeed(CropSpecies.COCOA.id(), 1, 0, 0, 0, 1)),
			Map.entry("minecraft:poppy", new BaseSeed(CropSpecies.ROSE.id(), 4, 1, 1, 1, 4)),
			Map.entry("minecraft:dandelion", new BaseSeed(CropSpecies.DANDELION.id(), 4, 1, 1, 1, 4)),
			Map.entry("minecraft:carrot", new BaseSeed(ModernCropSpecies.CARROT.id(), 1, 1, 1, 1, 1)),
			Map.entry("minecraft:potato", new BaseSeed(ModernCropSpecies.POTATO.id(), 1, 1, 1, 1, 1)),
			Map.entry("minecraft:beetroot_seeds", new BaseSeed(ModernCropSpecies.BEETROOT.id(), 1, 1, 1, 1, 1)),
			Map.entry("minecraft:sweet_berries", new BaseSeed(ModernCropSpecies.SWEET_BERRY.id(), 1, 1, 1, 1, 1)),
			Map.entry("minecraft:glow_berries", new BaseSeed(ModernCropSpecies.GLOW_BERRY.id(), 1, 1, 1, 1, 1)),
			Map.entry("minecraft:bamboo", new BaseSeed(ModernCropSpecies.BAMBOO.id(), 1, 1, 1, 1, 1)),
			Map.entry("minecraft:torchflower_seeds", new BaseSeed(ModernCropSpecies.TORCHFLOWER.id(), 1, 1, 1, 1, 1)),
			Map.entry("minecraft:pitcher_pod", new BaseSeed(ModernCropSpecies.PITCHER_PLANT.id(), 1, 1, 1, 1, 1)));

	/** The ticker of a stick not ticked yet: its first server tick draws where in the cycle it starts. */
	private static final int NOT_STARTED = -1;

	private final CropState crop = new CropState();
	/**
	 * Game ticks counted by this stick; a crop tick falls on each multiple of {@link CropRule#TICK_RATE}.
	 * Each stick starts at its own point of the cycle, so the sticks of a field do not all tick at once.
	 */
	private int ticker = NOT_STARTED;
	/** The level's randomness, as the crop rules read it; gametests may set their own. */
	private RandomGenerator random = () -> level != null ? level.getRandom().nextLong() : 0L;

	public CropBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Crops.CROP_BLOCK_ENTITY, pos, state);
	}

	/** The plant and the storages of this stick. */
	public CropState crop() {
		return crop;
	}

	/** Gametests only: the rolls of the crop rules come from {@code random}. */
	public void setRandomForTest(RandomGenerator random) {
		this.random = random;
	}

	/**
	 * Server ticker: one crop tick every {@link CropRule#TICK_RATE} game ticks, then the block state
	 * follows the plant when the plant changed.
	 */
	public static void serverTick(Level level, BlockPos pos, BlockState state, CropBlockEntity stick) {
		if (stick.ticker == NOT_STARTED) {
			stick.ticker = level.getRandom().nextInt(CropRule.TICK_RATE);
		}
		stick.ticker++;
		if (stick.ticker %CropRule.TICK_RATE == 0) {
			CropRule.tick(stick.crop, stick, stick.ticker, stick.random);
			stick.setChanged();
		}
		stick.updateLook();
	}

	/**
	 * A right click with {@code held} (empty for a bare hand): a crop stick on an empty single stick
	 * makes it double, a base seed plants its species; water, wheat seeds, fertilizer or bone meal, a
	 * hydration cell and weed-ex care for the stick; otherwise, on a plant the species does what a
	 * click does (harvests it, as a rule).
	 *
	 * @return whether the click did something
	 */
	public boolean rightClick(Player player, ItemStack held) {
		if (!held.isEmpty() && !crop.hasPlant()) {
			if (held.is(Ic2Crops.CROP_ITEM) && !crop.upgraded) {
				held.consume(1, player);
				crop.upgraded = true;
				crop.dirty = true;
				return true;
			}
			if (applyBaseSeed(held, player)) {
				return true;
			}
		} else if (crop.hasPlant() && held.is(Ic2Crops.CROPNALYZER)) {
			if (!player.level().isClientSide()) {
				player.sendSystemMessage(CropnalyzerItem.report(crop));
			}
			return true;
		}
		if (held.is(Items.WATER_BUCKET) || held.is(Ic2Materials.WATER_CELL)) {
			// Neither the bucket nor the cell is used up; a full stick still takes the bucket's click.
			if (CropRule.applyWater(crop)) {
				setChanged();
				return true;
			}
			return held.is(Items.WATER_BUCKET);
		}
		if (held.is(Items.WHEAT_SEEDS)) {
			if (CropRule.feedSeeds(crop)) {
				held.consume(1, player);
				setChanged();
				return true;
			}
			return false;
		}
		if (held.is(Items.BONE_MEAL) || held.is(Ic2Crops.FERTILIZER)) {
			if (applyFertilizer(true)) {
				held.consume(1, player);
				return true;
			}
			return false;
		}
		if (held.is(Ic2Crops.HYDRATION_CELL)) {
			return applyHydration(true, held);
		}
		if (held.is(Ic2Crops.WEED_EX) && applyWeedEx(true)) {
			wear(held, 1);
			return true;
		}
		if (!crop.hasPlant()) {
			return false;
		}
		List<CropCard.Drop> drops = new ArrayList<>();
		boolean done = crop.card().rightClick(crop, this, walker(player), random, drops);
		drop(drops);
		return done;
	}

	/**
	 * A left click: on a plant the species does what a click does (picks it, as a rule); an empty
	 * double stick gives its second stick back.
	 *
	 * @return whether the click did something
	 */
	public boolean leftClick(Player player) {
		if (!crop.hasPlant()) {
			if (!crop.upgraded) {
				return false;
			}
			crop.upgraded = false;
			crop.dirty = true;
			Block.popResource(level, worldPosition, new ItemStack(Ic2Crops.CROP_ITEM));
			return true;
		}
		List<CropCard.Drop> drops = new ArrayList<>();
		boolean done = crop.card().leftClick(crop, this, walker(player), random, drops);
		drop(drops);
		return done;
	}

	/** Something walks through the plant: it may trample it, and then the farmland below turns to dirt. */
	public void walkedThrough(Entity entity) {
		if (CropRule.walkThrough(crop, walker(entity), random)) {
			level.setBlock(worldPosition.below(), Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	/**
	 * Fertilizer (or bone meal): +100 nutrients by hand, +90 by machine, only below 100 stored. The
	 * caller uses up the item.
	 */
	public boolean applyFertilizer(boolean byHand) {
		if (!CropRule.applyFertilizer(crop, byHand)) {
			return false;
		}
		setChanged();
		return true;
	}

	/**
	 * A hydration cell fills the water storage (to 200 by hand, 180 by machine), no more than the cell
	 * has left; the cell wears by the water given and is used up when empty.
	 */
	public boolean applyHydration(boolean byHand, ItemStack cell) {
		int applied = CropRule.applyHydration(crop, byHand, cell.getMaxDamage() - cell.getDamageValue());
		if (applied == CropRule.REFUSED) {
			return false;
		}
		wear(cell, applied);
		setChanged();
		return true;
	}

	/** Weed-ex: +50 stored (see {@link CropRule#applyWeedEx}). The caller wears the can by one use. */
	public boolean applyWeedEx(boolean byHand) {
		if (!CropRule.applyWeedEx(crop, byHand, random)) {
			return false;
		}
		setChanged();
		return true;
	}

	/** Wears {@code stack} by {@code amount}; used up when fully worn. */
	static void wear(ItemStack stack, int amount) {
		int damage = stack.getDamageValue() + amount;
		if (damage >= stack.getMaxDamage()) {
			stack.shrink(1);
		} else {
			stack.setDamageValue(damage);
		}
	}

	/** A base seed in the hand plants its species, using up the seeds it needs. */
	/**
	 * What the client can tell of a right click from the block state alone: whether the stick may
	 * use the click ({@link #rightClick}). The storages are not on the client, so a care item counts
	 * as used; a seed bag or any other item on an empty stick passes to the item, as on the server.
	 */
	public static boolean mayUse(BlockState state, ItemStack held) {
		boolean planted = state.getValue(CropBlock.SPECIES) > 0;
		if (!planted && !held.isEmpty()) {
			BaseSeed seed = BASE_SEEDS.get(BuiltInRegistries.ITEM.getKey(held.getItem()).toString());
			boolean upgraded = state.getValue(CropBlock.DOUBLE);
			if (held.is(Ic2Crops.CROP_ITEM) && !upgraded || seed != null && !upgraded && held.getCount() >= seed.count()) {
				return true;
			}
		}
		if (held.is(Items.WATER_BUCKET) || held.is(Ic2Materials.WATER_CELL) || held.is(Items.WHEAT_SEEDS)
				|| held.is(Items.BONE_MEAL) || held.is(Ic2Crops.FERTILIZER) || held.is(Ic2Crops.HYDRATION_CELL)
				|| held.is(Ic2Crops.WEED_EX)) {
			return true;
		}
		return planted;
	}

	private boolean applyBaseSeed(ItemStack held, Player player) {
		BaseSeed seed = BASE_SEEDS.get(BuiltInRegistries.ITEM.getKey(held.getItem()).toString());
		if (seed == null || held.getCount() < seed.count()) {
			return false;
		}
		if (!tryPlantIn(seed.species(), seed.size(), seed.growth(), seed.gain(), seed.resistance(), 1)) {
			return false;
		}
		held.consume(seed.count(), player);
		return true;
	}

	/**
	 * Plants a species on the empty single stick, if the species can grow here.
	 *
	 * @return whether it was planted
	 */
	public boolean tryPlantIn(int species, int size, int growth, int gain, int resistance, int scanLevel) {
		if (crop.hasPlant() || species <= 0 || !CropSpecies.exists(species) || crop.upgraded
				|| !CropSpecies.byId(species).canGrow(crop, this)) {
			return false;
		}
		crop.reset();
		crop.species = species;
		crop.size = size;
		crop.growth = growth;
		crop.gain = gain;
		crop.resistance = resistance;
		crop.scanLevel = scanLevel;
		setChanged();
		return true;
	}

	/** The drops of the rules, as items popped out at the stick; an unknown item id gives nothing. */
	private void drop(List<CropCard.Drop> drops) {
		for (CropCard.Drop drop : drops) {
			ItemStack stack = stackOf(drop);
			if (!stack.isEmpty()) {
				Block.popResource(level, worldPosition, stack);
			}
		}
		setChanged();
	}

	/** The item stack of a drop, empty when its id names no item; a seed bag carries its plant. */
	public static ItemStack stackOf(CropCard.Drop drop) {
		Identifier id = Identifier.tryParse(drop.item());
		Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
		if (item == null || drop.count() <= 0) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = new ItemStack(item, drop.count());
		if (drop.seed() != null && item == Ic2Crops.CROP_SEED) {
			stack.set(Ic2Crops.CROP_SEED_DATA, drop.seed());
		}
		return stack;
	}

	private CropSite.Walker walker(Entity entity) {
		return new EntityWalker(entity);
	}

	/** An entity as the crop rules see it. */
	private record EntityWalker(Entity entity) implements CropSite.Walker {
		@Override
		public boolean living() {
			return entity instanceof LivingEntity;
		}

		@Override
		public boolean falling() {
			return entity.getDeltaMovement().y < 0.0;
		}

		@Override
		public boolean sprinting() {
			return entity.isSprinting();
		}

		@Override
		public boolean player() {
			return entity instanceof Player;
		}

		@Override
		public boolean sneaking() {
			return entity.isShiftKeyDown();
		}

		@Override
		public void poison(int ticks) {
			if (entity instanceof LivingEntity living) {
				living.addEffect(new MobEffectInstance(MobEffects.POISON, ticks, 0));
			}
		}

		/** Only the sweet berry hurts: the damage is that of the game's bush. */
		@Override
		public void hurt(float amount) {
			if (entity.level() instanceof ServerLevel server) {
				entity.hurtServer(server, server.damageSources().sweetBerryBush(), amount);
			}
		}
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
