package com.goodoldtimes.ee2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.energy.CollectorLevel;
import com.goodoldtimes.ee2.energy.CollectorRule;
import com.goodoldtimes.ee2.energy.EnergyStack;
import com.goodoldtimes.ee2.energy.TimeFactor;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** An energy collector in the world: {@link CollectorRule} over its slots, the light above it and its neighbours. */
public class CollectorBlockEntity extends EnergyMachineBlockEntity implements ExtendedMenuProvider<CollectorLevel> {
	private static final int DROP_PICKUP_DELAY = 10;
	private static final int GAUGE_WIDTH = 48;
	private static final String STORE_TAG = "sunTime";
	private static final String ACCUMULATED_TAG = "accumulate";
	/** The first chest in this order is the only one tried. */
	private static final Direction[] CHEST_ORDER = {Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};
	private static final Direction[] BRIGHTEST_OF = {Direction.UP, Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};

	private static final CollectorRule.Items ITEMS = new CollectorRule.Items() {
		@Override
		public int emc(EnergyStack stack) {
			return EnergyMachineBlockEntity.emc(stack);
		}

		@Override
		public boolean isFuel(EnergyStack stack) {
			return Ee2Emc.isFuel(itemStack(stack));
		}

		@Override
		public int maxCount(EnergyStack stack) {
			return itemStack(stack).getMaxStackSize();
		}

		@Override
		public @Nullable EnergyStack remainder(EnergyStack stack) {
			ItemStackTemplate left = itemStack(stack).getItem().getCraftingRemainder();
			return left == null ? null : energyStack(left.create());
		}
	};

	private final CollectorLevel collectorLevel;
	private final CollectorRule rule;
	/** As they were at the start of the last tick, for the screen. */
	private int storeGauge;
	/** Those of the last star slot 0 held: they stay when it leaves. */
	private int kleinGauge;
	private int kleinPoints;

	public CollectorBlockEntity(BlockPos pos, BlockState state) {
		this(pos, state, ((CollectorBlock) state.getBlock()).collectorLevel());
	}

	private CollectorBlockEntity(BlockPos pos, BlockState state, CollectorLevel collectorLevel) {
		super(Ee2Energy.COLLECTOR_BLOCK_ENTITY, pos, state, collectorLevel.slots());
		this.collectorLevel = collectorLevel;
		this.rule = new CollectorRule(collectorLevel, energySlots, this::neighbour, ITEMS, new CollectorRule.Outlet() {
			@Override
			public boolean store(EnergyStack stack) {
				return level != null && storeInChest(itemStack(stack));
			}

			@Override
			public void drop(EnergyStack stack) {
				throwOut(itemStack(stack));
			}
		});
	}

	public CollectorLevel collectorLevel() {
		return collectorLevel;
	}

	/** Scaled EMC stored. */
	public int store() {
		return rule.store();
	}

	/** Light of the last tick, 1 to 16. */
	int sun() {
		return rule.sun();
	}

	int progress() {
		return rule.progress();
	}

	boolean working() {
		return rule.working();
	}

	int storeGauge() {
		return storeGauge;
	}

	int kleinGauge() {
		return kleinGauge;
	}

	int kleinPoints() {
		return kleinPoints;
	}

	@Override
	void serverTick(ServerLevel level) {
		if (isStar(getItem(0))) {
			kleinGauge = starGauge(0, GAUGE_WIDTH);
			kleinPoints = starPoints(0);
		}
		int store = rule.store();
		storeGauge = store * GAUGE_WIDTH / collectorLevel.limit();
		int accumulated = rule.accumulated();
		boolean waterEvaporates = level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, worldPosition);
		rule.tick(lightAbove(level), waterEvaporates, TimeFactor.of(level));
		if (rule.store() != store || rule.accumulated() != accumulated) {
			markUnsaved();
		}
	}

	/** Light of the block above, the collector's own included. Under a slab, a stair or farmland it is the brightest beside that block. */
	private int lightAbove(ServerLevel level) {
		BlockPos above = worldPosition.above();
		BlockState state = level.getBlockState(above);
		boolean slab = state.is(BlockTags.SLABS) && (!state.hasProperty(SlabBlock.TYPE) || state.getValue(SlabBlock.TYPE) != SlabType.DOUBLE);
		if (!slab && !state.is(BlockTags.STAIRS) && !state.is(Blocks.FARMLAND)) {
			return brightness(level, above);
		}
		int brightest = 0;
		for (Direction side : BRIGHTEST_OF) {
			BlockPos beside = above.relative(side);
			if (level.hasChunkAt(beside)) {
				brightest = Math.max(brightest, brightness(level, beside));
			}
		}
		return brightest;
	}

	/** The End had no sky light in 1.2.5 and has it now: there only the light of the blocks counts. */
	private static int brightness(ServerLevel level, BlockPos pos) {
		return level.dimension() == Level.END ? level.getBrightness(LightLayer.BLOCK, pos)
				: level.getRawBrightness(pos, level.getSkyDarken());
	}

	@Override
	public boolean receive(int scaled, boolean commit) {
		boolean taken = rule.receive(scaled, commit);
		if (taken && commit) {
			markUnsaved();
		}
		return taken;
	}

	/** Puts the whole stack in the first chest found beside the collector, common or alchemical, or nothing of it. */
	private boolean storeInChest(ItemStack stack) {
		for (Direction side : CHEST_ORDER) {
			BlockPos pos = worldPosition.relative(side);
			if (level.hasChunkAt(pos) && isChest(level.getBlockEntity(pos))) {
				return storeIn((Container) level.getBlockEntity(pos), stack);
			}
		}
		return false;
	}

	/**
	 * As the original, slot by slot: on the first equal stack with room for all of it, else in the first empty slot. A
	 * double chest is only the half beside the collector, and a lid that cannot open changes nothing.
	 */
	private static boolean storeIn(Container chest, ItemStack stack) {
		for (int slot = 0; slot < chest.getContainerSize(); slot++) {
			ItemStack there = chest.getItem(slot);
			if (ItemStack.isSameItemSameComponents(there, stack) && there.getCount() + stack.getCount() <= chest.getMaxStackSize(there)) {
				there.grow(stack.getCount());
				chest.setChanged();
				return true;
			}
		}
		for (int slot = 0; slot < chest.getContainerSize(); slot++) {
			if (chest.getItem(slot).isEmpty()) {
				int count = stack.getCount();
				chest.setItem(slot, stack.copy());
				// The chest cuts a pile over the item's limit, as two oil buckets; the original keeps it whole.
				chest.getItem(slot).setCount(count);
				chest.setChanged();
				return true;
			}
		}
		return false;
	}

	private static boolean isChest(@Nullable BlockEntity there) {
		return there instanceof ChestBlockEntity || there instanceof AlchemicalChestBlockEntity;
	}

	private void throwOut(ItemStack stack) {
		if (level != null) {
			ItemEntity thrown = new ItemEntity(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
			thrown.setPickUpDelay(DROP_PICKUP_DELAY);
			level.addFreshEntity(thrown);
		}
	}

	/** Fuel in slot 0 and in the grid, a Klein star only in slot 0, from any face. */
	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return Ee2Emc.isFuel(stack) ? slot < outputSlot() : slot == 0 && isStar(stack);
	}

	/** The Klein star of slot 0, and from the grid and the output what is finished: Aeternalis Fuel and the item of the lock. */
	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		if (slot == 0) {
			return isStar(stack);
		}
		return slot <= outputSlot() && (stack.is(Ee2Materials.AETERNALIS_FUEL) || ItemStack.isSameItemSameComponents(stack, getItem(outputSlot() + 1)));
	}

	private int outputSlot() {
		return collectorLevel.slots() - 2;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return CollectorMenu.server(containerId, inventory, this);
	}

	@Override
	public CollectorLevel getScreenOpeningData(ServerPlayer player) {
		return collectorLevel;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		rule.load(input.getIntOr(STORE_TAG, 0), input.getIntOr(ACCUMULATED_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(STORE_TAG, rule.store());
		output.putInt(ACCUMULATED_TAG, rule.accumulated());
	}
}
