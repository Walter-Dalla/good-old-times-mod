package com.goodoldtimes.forestry;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.cultivation.AreaCursor;
import com.goodoldtimes.forestry.cultivation.FarmOutputRule;
import com.goodoldtimes.forestry.cultivation.HarvesterKind;
import com.goodoldtimes.forestry.cultivation.HarvesterRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.MangrovePropaguleBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * A harvester in the world, of the kind of its {@link HarvesterBlock}: the slots and the blocks
 * around of its {@link HarvesterRule}.
 * <p>
 * Besides what every machine saves: {@code IsFinished}, named as in the original, and
 * {@code Cursor} and {@code Pending}, where the walk over the area is and the block to look at next
 * (absent when there is none), which the original forgot. Each of the two holds {@code x}, {@code y}
 * and {@code z}: from the corner of the area, and from the harvester.
 */
public class HarvesterBlockEntity extends FactoryMachineBlockEntity {
	private static final int MIN_MJ = 20;
	private static final int MAX_MJ = 40;
	private static final int ACTIVATION_MJ = 40;
	private static final int CAPACITY_MJ = 500;
	private static final String IS_FINISHED_TAG = "IsFinished";
	private static final String CURSOR_TAG = "Cursor";
	private static final String PENDING_TAG = "Pending";
	private static final String X_TAG = "x";
	private static final String Y_TAG = "y";
	private static final String Z_TAG = "z";

	private final HarvesterKind kind;
	private final HarvesterRule<ItemStack> rule;

	public HarvesterBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryHarvesters.BLOCK_ENTITY, pos, state, HarvesterRule.SLOTS,
				new MjBuffer(MIN_MJ, MAX_MJ, ACTIVATION_MJ, CAPACITY_MJ));
		this.kind = ((HarvesterBlock) state.getBlock()).kind();
		this.rule = new HarvesterRule<>(kind, new Host());
	}

	/** The rule's slots, the blocks around the harvester and what lies on the ground. */
	private final class Host extends Slots implements HarvesterRule.Host<ItemStack> {
		private ServerLevel world() {
			return (ServerLevel) Objects.requireNonNull(level);
		}

		private BlockPos at(int dx, int dy, int dz) {
			return worldPosition.offset(dx, dy, dz);
		}

		private BlockState state(int dx, int dy, int dz) {
			return world().getBlockState(at(dx, dy, dz));
		}

		@Override
		public String idAt(int dx, int dy, int dz) {
			return BuiltInRegistries.BLOCK.getKey(state(dx, dy, dz).getBlock()).toString();
		}

		@Override
		public boolean isNaturalLog(int dx, int dy, int dz) {
			return state(dx, dy, dz).is(BlockTags.OVERWORLD_NATURAL_LOGS);
		}

		/** The game's own saplings by their class: the azaleas, in the same tag, are bushes; a propagule hanging from its tree is a fruit. */
		@Override
		public boolean isSapling(int dx, int dy, int dz) {
			BlockState state = state(dx, dy, dz);
			return state.getBlock() instanceof SaplingBlock && !state.getValueOrElse(MangrovePropaguleBlock.HANGING, false);
		}

		@Override
		public int ageAt(int dx, int dy, int dz) {
			BlockState state = state(dx, dy, dz);
			if (state.getBlock() instanceof CropBlock crop) {
				return crop.getAge(state);
			}
			return state.getValue(state.is(ForestryResources.BOG_EARTH) ? BogEarthBlock.MATURITY : NetherWartBlock.AGE);
		}

		@Override
		public @Nullable String itemOf(ItemStack stack) {
			return idOf(stack);
		}

		@Override
		public boolean hasRoom(int slot, ItemStack stack) {
			ItemStack there = getItem(slot);
			return there.isEmpty() || ItemStack.isSameItemSameComponents(there, stack) && there.getCount() < there.getMaxStackSize();
		}

		@Override
		public boolean putWhole(int slot, ItemStack stack) {
			ItemStack there = getItem(slot);
			if (there.isEmpty()) {
				setItem(slot, stack.copy());
				return true;
			}
			if (!ItemStack.isSameItemSameComponents(there, stack) || there.getCount() + stack.getCount() > there.getMaxStackSize()) {
				return false;
			}
			there.grow(stack.getCount());
			setChanged();
			return true;
		}

		@Override
		public List<ItemStack> cut(int dx, int dy, int dz, HarvesterKind.Cut cut) {
			BlockPos pos = at(dx, dy, dz);
			List<ItemStack> given = cut.givesOwnDrops()
					? Block.getDrops(world().getBlockState(pos), world(), pos, null, null, ItemStack.EMPTY)
					: List.of(stackOf(cut.item(), 1));
			Block left = BuiltInRegistries.BLOCK.getValue(Identifier.parse(cut.leaves()));
			world().setBlock(pos, left.defaultBlockState(), Block.UPDATE_ALL);
			return given;
		}

		@Override
		public void collectWindfall(Predicate<ItemStack> keep) {
			BlockPos corner = at(HarvesterKind.OFFSET_XZ, HarvesterKind.OFFSET_Y, HarvesterKind.OFFSET_XZ);
			AABB area = new AABB(corner.getX(), corner.getY(), corner.getZ(), corner.getX() + HarvesterKind.SIZE_XZ,
					corner.getY() + kind.sizeY(), corner.getZ() + HarvesterKind.SIZE_XZ);
			for (ItemEntity lying : world().getEntitiesOfClass(ItemEntity.class, area, Entity::isAlive)) {
				if (keep.test(lying.getItem())) {
					lying.discard();
				}
			}
		}

		@Override
		public void push() {
			for (int slot = 0; slot < HarvesterRule.SLOTS; slot++) {
				ItemStack stack = getItem(slot);
				if (stack.isEmpty()) {
					continue;
				}
				ItemStack left = FarmOutput.push(world(), worldPosition, stack, sourceOf(stack), world().getRandom());
				if (left.getCount() != stack.getCount()) {
					setItem(slot, left);
				}
			}
		}

		private FarmOutputRule.Source sourceOf(ItemStack stack) {
			if (!kind.sideSensitive()) {
				return FarmOutputRule.Source.HARVESTER_ANY;
			}
			return kind.isWindfall(itemOf(stack)) ? FarmOutputRule.Source.HARVESTER_SIDED_WINDFALL
					: FarmOutputRule.Source.HARVESTER_SIDED_PRODUCT;
		}
	}

	/** The rule (gametests read where its work is). */
	public HarvesterRule<ItemStack> rule() {
		return rule;
	}

	@Override
	protected boolean work() {
		return rule.work();
	}

	/** Nothing: a harvester only works on its energy. */
	@Override
	protected void update() {
	}

	@Override
	protected int workState() {
		return rule.save().hashCode();
	}

	/** Never: what it holds comes only from its own work. */
	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return false;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return rule.canExtract(slot, face(side));
	}

	private static FarmOutputRule.Face face(Direction side) {
		return switch (side) {
			case DOWN -> FarmOutputRule.Face.DOWN;
			case UP -> FarmOutputRule.Face.UP;
			case NORTH -> FarmOutputRule.Face.NORTH;
			case SOUTH -> FarmOutputRule.Face.SOUTH;
			case WEST -> FarmOutputRule.Face.WEST;
			case EAST -> FarmOutputRule.Face.EAST;
		};
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		ValueInput cursor = input.childOrEmpty(CURSOR_TAG);
		rule.load(new HarvesterRule.Saved(
				new AreaCursor.Saved(cursor.getIntOr(X_TAG, 0), cursor.getIntOr(Y_TAG, 0), cursor.getIntOr(Z_TAG, 0),
						input.getBooleanOr(IS_FINISHED_TAG, false)),
				input.child(PENDING_TAG).map(cell -> new HarvesterKind.Cell(cell.getIntOr(X_TAG, 0), cell.getIntOr(Y_TAG, 0),
						cell.getIntOr(Z_TAG, 0))).orElse(null)));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		HarvesterRule.Saved work = rule.save();
		output.putBoolean(IS_FINISHED_TAG, work.cursor().finished());
		saveCell(output.child(CURSOR_TAG), work.cursor().x(), work.cursor().y(), work.cursor().z());
		HarvesterKind.Cell pending = work.pending();
		if (pending != null) {
			saveCell(output.child(PENDING_TAG), pending.dx(), pending.dy(), pending.dz());
		}
	}

	private static void saveCell(ValueOutput output, int x, int y, int z) {
		output.putInt(X_TAG, x);
		output.putInt(Y_TAG, y);
		output.putInt(Z_TAG, z);
	}

	/** Never reached: {@link HarvesterBlock} gives no menu. */
	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		throw new UnsupportedOperationException("a harvester has no screen");
	}
}
