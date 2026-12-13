package com.goodoldtimes.ic2;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.device.TerraformProgram;
import com.goodoldtimes.ic2.device.TerraformRule;
import com.goodoldtimes.ic2.device.TerraformRule.Kind;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The terraformer, over {@link TerraformRule}: one slot for a program
 * ({@link TerraformerBlueprintItem}); each server tick the program works on a column around it
 * ({@code docs/modpack/industrialcraft-2-terraformador.md}). A sink of the EU network on every face;
 * a packet above {@link TerraformRule#MAX_INPUT} blows it up. No screen. Saves {@code energy} and
 * {@code blueprint}.
 */
public class TerraformerBlockEntity extends BlockEntity implements EuSink, MachineBlock.Ticking {
	private static final String ENERGY_TAG = "energy";
	private static final String BLUEPRINT_TAG = "blueprint";
	/** Players this close to the terraformer get the advancement of a cultivation hit in the End. */
	private static final double END_ADVANCEMENT_RANGE = 16.0;
	public static final String END_CULTIVATION_ADVANCEMENT = "terraform_end_cultivation";

	private final TerraformRule rule = new TerraformRule();
	private ItemStack blueprint = ItemStack.EMPTY;
	private Random random = new Random();

	public TerraformerBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Terraformer.TERRAFORMER_ENTITY, pos, state);
	}

	/** The terraformer's rule: its energy and where it aims. */
	public TerraformRule rule() {
		return rule;
	}

	/** The blueprint in the slot; empty when none. */
	public ItemStack blueprint() {
		return blueprint;
	}

	/** The draws of the aims and of the programs; replaced by in-world tests to steer the aim. */
	public void useRandom(Random random) {
		this.random = random;
	}

	/** Puts {@code stack} in the slot, throwing out the blueprint that was there. */
	public void insertBlueprint(ItemStack stack) {
		ejectBlueprint();
		blueprint = stack;
		setChanged();
	}

	/** Throws the blueprint out on top of the block; whether there was one. */
	public boolean ejectBlueprint() {
		if (blueprint.isEmpty()) {
			return false;
		}
		if (level != null && !level.isClientSide()) {
			Block.popResourceFromFace(level, worldPosition, Direction.UP, blueprint);
		}
		blueprint = ItemStack.EMPTY;
		setChanged();
		return true;
	}

	private @Nullable TerraformProgram program() {
		return blueprint.getItem() instanceof TerraformerBlueprintItem item ? item.program() : null;
	}

	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return false;
	}

	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return true;
	}

	@Override
	public boolean demands() {
		return rule.demandsEnergy();
	}

	@Override
	public int inject(EuSide from, int amount) {
		if (TerraformRule.overloads(amount)) {
			if (!isRemoved() && level instanceof ServerLevel serverLevel) {
				Ic2Energy.explodeMachine(serverLevel, worldPosition);
			}
			return 0;
		}
		int before = rule.energy();
		int rest = rule.inject(amount);
		if (!isRemoved() && rule.energy() != before) {
			setChanged();
		}
		return rest;
	}

	@Override
	public void serverTick(ServerLevel level) {
		TerraformProgram program = program();
		TerraformRule.Outcome outcome = rule.tick(new Site(level), program, worldPosition.getX(), worldPosition.getY(),
				worldPosition.getZ(), random);
		if (outcome != TerraformRule.Outcome.IDLE) {
			setChanged();
		}
		if (outcome == TerraformRule.Outcome.HIT && program == TerraformProgram.CULTIVATION && level.dimension() == Level.END) {
			Vec3 centre = Vec3.atCenterOf(worldPosition);
			for (ServerPlayer player : List.copyOf(level.players())) {
				if (player.distanceToSqr(centre) <= END_ADVANCEMENT_RANGE * END_ADVANCEMENT_RANGE) {
					Ic2Advancements.award(player, END_CULTIVATION_ADVANCEMENT);
				}
			}
		}
		MachineBlock.setActive(level, worldPosition, rule.active());
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null && !blueprint.isEmpty()) {
			Block.popResource(level, pos, blueprint);
			blueprint = ItemStack.EMPTY;
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		rule.setEnergy(input.getIntOr(ENERGY_TAG, 0));
		blueprint = input.read(BLUEPRINT_TAG, ItemStack.CODEC).orElse(ItemStack.EMPTY);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(ENERGY_TAG, rule.energy());
		if (!blueprint.isEmpty()) {
			output.store(BLUEPRINT_TAG, ItemStack.CODEC, blueprint);
		}
	}

	/** Today's blocks of each {@link Kind} (spec § Os blocos da 1.2.5 hoje). */
	private static final Map<Block, Kind> KINDS = new IdentityHashMap<>();
	/** The leaves of each log's wood. */
	private static final Map<Block, Block> LEAVES_OF = new IdentityHashMap<>();

	static {
		kinds(Kind.WATER, Blocks.WATER);
		kinds(Kind.ICE, Blocks.ICE);
		kinds(Kind.SNOW_LAYER, Blocks.SNOW);
		kinds(Kind.SNOW_BLOCK, Blocks.SNOW_BLOCK);
		kinds(Kind.GRASS_BLOCK, Blocks.GRASS_BLOCK);
		kinds(Kind.DIRT, Blocks.DIRT);
		kinds(Kind.FARMLAND, Blocks.FARMLAND);
		kinds(Kind.SAND, Blocks.SAND, Blocks.RED_SAND);
		kinds(Kind.GRAVEL, Blocks.GRAVEL);
		kinds(Kind.STONE, Blocks.STONE);
		kinds(Kind.LOG, Blocks.OAK_LOG, Blocks.SPRUCE_LOG, Blocks.BIRCH_LOG, Blocks.JUNGLE_LOG);
		kinds(Kind.PLANKS, Blocks.OAK_PLANKS);
		kinds(Kind.LEAVES, Blocks.OAK_LEAVES, Blocks.SPRUCE_LEAVES, Blocks.BIRCH_LEAVES, Blocks.JUNGLE_LEAVES);
		kinds(Kind.SAPLING, Blocks.OAK_SAPLING, Blocks.SPRUCE_SAPLING, Blocks.BIRCH_SAPLING, Blocks.JUNGLE_SAPLING);
		kinds(Kind.TALL_GRASS, Blocks.SHORT_GRASS, Blocks.FERN);
		kinds(Kind.POPPY, Blocks.POPPY);
		kinds(Kind.DANDELION, Blocks.DANDELION);
		kinds(Kind.WHEAT, Blocks.WHEAT);
		kinds(Kind.BROWN_MUSHROOM, Blocks.BROWN_MUSHROOM);
		kinds(Kind.RED_MUSHROOM, Blocks.RED_MUSHROOM);
		kinds(Kind.PUMPKIN, Blocks.PUMPKIN);
		kinds(Kind.MYCELIUM, Blocks.MYCELIUM);
		kinds(Kind.MUSHROOM_BLOCK, Blocks.BROWN_MUSHROOM_BLOCK, Blocks.RED_MUSHROOM_BLOCK, Blocks.MUSHROOM_STEM);
		kinds(Kind.FIRE, Blocks.FIRE);
		kinds(Kind.RUBBER_WOOD, Ic2Resources.RUBBER_WOOD);
		kinds(Kind.RUBBER_LEAVES, Ic2Resources.RUBBER_LEAVES);
		kinds(Kind.RUBBER_SAPLING, Ic2Resources.RUBBER_SAPLING);
		LEAVES_OF.put(Blocks.OAK_LOG, Blocks.OAK_LEAVES);
		LEAVES_OF.put(Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES);
		LEAVES_OF.put(Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES);
		LEAVES_OF.put(Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES);
	}

	private static void kinds(Kind kind, Block... blocks) {
		for (Block block : blocks) {
			KINDS.put(block, kind);
		}
	}

	/** What a block state is to the programs. */
	public static Kind kindOf(BlockState state) {
		if (state.isAir()) {
			return Kind.AIR;
		}
		return KINDS.getOrDefault(state.getBlock(), Kind.OTHER);
	}

	/** The plain block of each {@link Kind}: the first of its row in the spec. */
	public static Block blockOf(Kind kind) {
		return switch (kind) {
			case AIR, OTHER -> Blocks.AIR;
			case WATER -> Blocks.WATER;
			case ICE -> Blocks.ICE;
			case SNOW_LAYER -> Blocks.SNOW;
			case SNOW_BLOCK -> Blocks.SNOW_BLOCK;
			case GRASS_BLOCK -> Blocks.GRASS_BLOCK;
			case DIRT -> Blocks.DIRT;
			case FARMLAND -> Blocks.FARMLAND;
			case SAND -> Blocks.SAND;
			case GRAVEL -> Blocks.GRAVEL;
			case STONE -> Blocks.STONE;
			case LOG -> Blocks.OAK_LOG;
			case PLANKS -> Blocks.OAK_PLANKS;
			case LEAVES -> Blocks.OAK_LEAVES;
			case SAPLING -> Blocks.OAK_SAPLING;
			case TALL_GRASS -> Blocks.SHORT_GRASS;
			case POPPY -> Blocks.POPPY;
			case DANDELION -> Blocks.DANDELION;
			case WHEAT -> Blocks.WHEAT;
			case BROWN_MUSHROOM -> Blocks.BROWN_MUSHROOM;
			case RED_MUSHROOM -> Blocks.RED_MUSHROOM;
			case PUMPKIN -> Blocks.PUMPKIN;
			case MYCELIUM -> Blocks.MYCELIUM;
			case MUSHROOM_BLOCK -> Blocks.BROWN_MUSHROOM_BLOCK;
			case FIRE -> Blocks.FIRE;
			case RUBBER_WOOD -> Ic2Resources.RUBBER_WOOD;
			case RUBBER_LEAVES -> Ic2Resources.RUBBER_LEAVES;
			case RUBBER_SAPLING -> Ic2Resources.RUBBER_SAPLING;
		};
	}

	/** The world around this terraformer, as the programs see it. A position in a chunk that is not loaded reads as air and is not written. */
	private final class Site implements TerraformRule.World {
		private final ServerLevel level;

		Site(ServerLevel level) {
			this.level = level;
		}

		private @Nullable BlockPos loaded(int x, int y, int z) {
			BlockPos pos = new BlockPos(x, y, z);
			return level.isLoaded(pos) ? pos : null;
		}

		private BlockState state(int x, int y, int z) {
			BlockPos pos = loaded(x, y, z);
			return pos == null ? Blocks.AIR.defaultBlockState() : level.getBlockState(pos);
		}

		@Override
		public int minY() {
			return level.getMinY();
		}

		@Override
		public Kind kind(int x, int y, int z) {
			return kindOf(state(x, y, z));
		}

		@Override
		public boolean solid(int x, int y, int z) {
			return state(x, y, z).isSolidRender();
		}

		@Override
		public void set(int x, int y, int z, Kind kind) {
			BlockPos pos = loaded(x, y, z);
			if (pos != null) {
				place(pos, blockOf(kind).defaultBlockState());
			}
		}

		@Override
		public void setLike(int x, int y, int z, Kind kind, int fromX, int fromY, int fromZ) {
			BlockPos pos = loaded(x, y, z);
			if (pos == null) {
				return;
			}
			BlockState log = state(fromX, fromY, fromZ);
			if (kind == Kind.LOG) {
				place(pos, kindOf(log) == Kind.LOG ? log : blockOf(Kind.LOG).defaultBlockState());
			} else {
				place(pos, LEAVES_OF.getOrDefault(log.getBlock(), blockOf(kind)).defaultBlockState());
			}
		}

		/** Sets the block with its shape fitted to its neighbours (leaves learn their distance to the log). */
		private void place(BlockPos pos, BlockState state) {
			level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), Block.UPDATE_ALL);
		}

		@Override
		public boolean canHoldSnowLayer(int x, int y, int z) {
			BlockPos pos = loaded(x, y, z);
			return pos != null && level.getBlockState(pos).canBeReplaced() && Blocks.SNOW.defaultBlockState().canSurvive(level, pos);
		}

		@Override
		public void growSapling(int x, int y, int z) {
			BlockPos pos = loaded(x, y, z);
			if (pos != null && level.getBlockState(pos).getBlock() instanceof SaplingBlock sapling) {
				sapling.advanceTree(level, pos, level.getBlockState(pos).setValue(SaplingBlock.STAGE, 1), level.getRandom());
			}
		}

		@Override
		public boolean growMushroom(int x, int y, int z) {
			BlockPos pos = loaded(x, y, z);
			if (pos == null) {
				return false;
			}
			BlockState state = level.getBlockState(pos);
			return state.getBlock() instanceof MushroomBlock mushroom && mushroom.growMushroom(level, pos, state, level.getRandom());
		}

		@Override
		public void ripen(int x, int y, int z) {
			BlockPos pos = loaded(x, y, z);
			if (pos != null && level.getBlockState(pos).getBlock() instanceof CropBlock crop) {
				level.setBlock(pos, crop.getStateForAge(crop.getMaxAge()), Block.UPDATE_ALL);
			}
		}

		@Override
		public void startRain() {
			level.getWeatherData().setRaining(true);
			level.getWeatherData().setDirty();
		}

		@Override
		public String biomeAt(int x, int z) {
			return level.getBiome(new BlockPos(x, worldPosition.getY(), z)).unwrapKey()
					.map(key -> key.identifier().toString()).orElse("");
		}

		@Override
		public void setBiome(int x, int z, String biome) {
			Holder<Biome> holder = level.registryAccess().lookupOrThrow(Registries.BIOME)
					.getOrThrow(ResourceKey.create(Registries.BIOME, Identifier.parse(biome)));
			FillBiomeCommand.fill(level, new BlockPos(x, level.getMinY(), z), new BlockPos(x, level.getMaxY(), z), holder);
		}
	}
}
