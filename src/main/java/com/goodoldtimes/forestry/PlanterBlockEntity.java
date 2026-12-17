package com.goodoldtimes.forestry;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.cultivation.AreaCursor;
import com.goodoldtimes.forestry.cultivation.FarmOutputRule;
import com.goodoldtimes.forestry.cultivation.PlanterKind;
import com.goodoldtimes.forestry.cultivation.PlanterRule;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A planter in the world: the slots and the cells around it as its {@link PlanterRule} asks for them.
 * Which of the seven it is comes from its block.
 * <p>
 * Besides what every machine saves: {@code IsCleared} and where each walk stopped, {@code SiteCursor},
 * {@code SoilCursor}, {@code WaterCursor} and {@code PlantationCursor} (absent when the planter plants
 * nothing), each with {@code x}, {@code y}, {@code z} and {@code finished}.
 */
public class PlanterBlockEntity extends FactoryMachineBlockEntity implements ExtendedMenuProvider<BlockPos> {
	private static final int MIN_MJ = 10;
	private static final int MAX_MJ = 20;
	private static final int ACTIVATION_MJ = 20;
	private static final int CAPACITY_MJ = 500;

	private static final String CLEARED_TAG = "IsCleared";
	private static final String SITE_TAG = "SiteCursor";
	private static final String SOIL_TAG = "SoilCursor";
	private static final String WATER_TAG = "WaterCursor";
	private static final String PLANTATION_TAG = "PlantationCursor";
	private static final String X_TAG = "x";
	private static final String Y_TAG = "y";
	private static final String Z_TAG = "z";
	private static final String FINISHED_TAG = "finished";

	private final PlanterKind kind;
	private final PlanterRule rule;

	public PlanterBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryPlanters.BLOCK_ENTITY, pos, state, PlanterRule.SLOTS, new MjBuffer(MIN_MJ, MAX_MJ, ACTIVATION_MJ, CAPACITY_MJ));
		this.kind = ((PlanterBlock) state.getBlock()).kind();
		this.rule = new PlanterRule(kind, new Host());
	}

	/** The rule's slots and the cells around the planter. */
	private final class Host extends Slots implements PlanterRule.Host {
		private ServerLevel level() {
			return (ServerLevel) Objects.requireNonNull(level);
		}

		private BlockPos at(int x, int y, int z) {
			return worldPosition.offset(x, y, z);
		}

		private void write(int x, int y, int z, Block block) {
			level().setBlock(at(x, y, z), block.defaultBlockState(), Block.UPDATE_ALL);
		}

		private static Block block(String id) {
			return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
		}

		@Override
		public void add(int slot, String item, int count) {
			put(slot, item, count);
		}

		@Override
		public String blockAt(int x, int y, int z) {
			BlockState state = level().getBlockState(at(x, y, z));
			return state.isAir() ? PlanterRule.AIR : BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
		}

		@Override
		public boolean isHoly(int x, int y, int z) {
			return level().getBlockState(at(x, y, z)).is(ForestrySoil.PLANTER_HOLY);
		}

		@Override
		public boolean isAirOrSnowLayerAbove(int x, int y, int z) {
			BlockState above = level().getBlockState(at(x, y + 1, z));
			return above.isAir() || above.is(Blocks.SNOW);
		}

		/** The drops are those of no tool, whatever tool the block asks for. */
		@Override
		public void removeWithDrops(int x, int y, int z) {
			BlockPos pos = at(x, y, z);
			BlockState state = level().getBlockState(pos);
			Block.getDrops(state, level(), pos, level().getBlockEntity(pos), null, ItemStack.EMPTY)
					.forEach(drop -> Block.popResource(level(), pos, drop));
			removeWithoutDrops(x, y, z);
		}

		/** Written as air: {@code Level.removeBlock} would leave the fluid of the cell behind. */
		@Override
		public void removeWithoutDrops(int x, int y, int z) {
			write(x, y, z, Blocks.AIR);
		}

		/** A plain write: it makes the game spill a container that stood there. */
		@Override
		public void setGround(int x, int y, int z, String blockId) {
			write(x, y, z, block(blockId));
		}

		@Override
		public void setWater(int x, int y, int z) {
			write(x, y, z, Blocks.WATER);
		}

		@Override
		public void plant(int x, int y, int z, String blockId) {
			write(x, y, z, block(blockId));
		}

		/** Whether its block is one of the game's saplings; the azaleas, which the game tags as saplings, are bushes. */
		@Override
		public boolean isSapling(String itemId) {
			return BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId)) instanceof BlockItem item
					&& item.getBlock() instanceof SaplingBlock;
		}

		@Override
		public void pushWaste() {
			for (int slot = PlanterRule.FIRST_WASTE_SLOT; slot < PlanterRule.SLOTS; slot++) {
				ItemStack waste = getItem(slot);
				if (!waste.isEmpty()) {
					ItemStack left = FarmOutput.push(level(), worldPosition, waste, FarmOutputRule.Source.PLANTER_WASTE, level().getRandom());
					if (left.getCount() != waste.getCount()) {
						setItem(slot, left);
					}
				}
			}
		}
	}

	public PlanterKind kind() {
		return kind;
	}

	/** The rule (gametests read it). */
	public PlanterRule rule() {
		return rule;
	}

	@Override
	protected boolean work() {
		return rule.work();
	}

	@Override
	protected void update() {
	}

	@Override
	protected int workState() {
		return rule.save().hashCode();
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return !stack.isEmpty() && rule.canInsert(slot, idOf(stack));
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return !stack.isEmpty() && rule.canExtract(slot, idOf(stack));
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		rule.load(new PlanterRule.Saved(input.getBooleanOr(CLEARED_TAG, false), loadCursor(input, SITE_TAG), loadCursor(input, SOIL_TAG),
				loadCursor(input, WATER_TAG), loadCursor(input, PLANTATION_TAG)));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		PlanterRule.Saved saved = rule.save();
		output.putBoolean(CLEARED_TAG, saved.cleared());
		saveCursor(output, SITE_TAG, saved.site());
		saveCursor(output, SOIL_TAG, saved.soil());
		saveCursor(output, WATER_TAG, saved.water());
		saveCursor(output, PLANTATION_TAG, saved.plantation());
	}

	private static AreaCursor.@Nullable Saved loadCursor(ValueInput input, String name) {
		return input.child(name).map(cursor -> new AreaCursor.Saved(cursor.getIntOr(X_TAG, 0), cursor.getIntOr(Y_TAG, 0),
				cursor.getIntOr(Z_TAG, 0), cursor.getBooleanOr(FINISHED_TAG, false))).orElse(null);
	}

	private static void saveCursor(ValueOutput output, String name, AreaCursor.@Nullable Saved saved) {
		if (saved != null) {
			ValueOutput cursor = output.child(name);
			cursor.putInt(X_TAG, saved.x());
			cursor.putInt(Y_TAG, saved.y());
			cursor.putInt(Z_TAG, saved.z());
			cursor.putBoolean(FINISHED_TAG, saved.finished());
		}
	}

	/** The name of the block: the seven share one block entity type. */
	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return PlanterMenu.server(containerId, inventory, this);
	}

	/** The menu finds the planter by its position. */
	@Override
	public BlockPos getScreenOpeningData(ServerPlayer player) {
		return worldPosition;
	}
}
