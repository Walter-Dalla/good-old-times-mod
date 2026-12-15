package com.goodoldtimes.forestry;

import java.util.Arrays;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import com.goodoldtimes.forestry.factory.MoistenerRule;
import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The moistener in the world: the slots, the light, the recipes and the pipes of its
 * {@link MoistenerRule}. Pipes fill its tank with any liquid, one at a time, and never drain it.
 * Automation puts water containers in the product slot from any face, the resource in from above
 * and below and the rest into the stash from the sides, and takes the product and then what
 * finished rotting.
 * <p>
 * Besides what every machine saves, named as in the original: {@code BurnTime}, {@code TotalTime},
 * {@code ProductionTime}, and {@code CurrentProduct} and {@code PendingProduct} (an id and a count,
 * absent when there is none). The original did not save {@code TimePerItem} nor {@code Status} (the
 * name of the rule's status).
 */
public class MoistenerBlockEntity extends FactoryMachineBlockEntity {
	private static final String BURN_TIME_TAG = "BurnTime";
	private static final String TOTAL_TIME_TAG = "TotalTime";
	private static final String PRODUCTION_TIME_TAG = "ProductionTime";
	private static final String TIME_PER_ITEM_TAG = "TimePerItem";
	private static final String CURRENT_PRODUCT_TAG = "CurrentProduct";
	private static final String PENDING_PRODUCT_TAG = "PendingProduct";
	private static final String STATUS_TAG = "Status";
	private static final Codec<MoistenerRule.Product> PRODUCT_CODEC = ForestryWorkshop.productCodec(MoistenerRule.Product::item,
			MoistenerRule.Product::count, MoistenerRule.Product::new);

	private final MoistenerRule rule = new MoistenerRule(new Host());

	public MoistenerBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryWorkshop.MOISTENER_ENTITY, pos, state, MoistenerRule.SLOTS, new MjBuffer(MoistenerRule.MIN_ENERGY,
				MoistenerRule.MAX_ENERGY, MoistenerRule.ACTIVATION_ENERGY, MoistenerRule.ENERGY_CAPACITY));
	}

	/** The rule's slots, recipes and light. */
	private final class Host extends Slots implements MoistenerRule.Host {
		@Override
		public void add(int slot, String item, int count) {
			put(slot, item, count);
		}

		@Override
		public boolean stacks(int slot, int other) {
			return ItemStack.isSameItemSameComponents(getItem(slot), getItem(other));
		}

		@Override
		public void move(int from, int to, int count) {
			ItemStack moved = removeItem(from, count);
			ItemStack there = getItem(to);
			if (there.isEmpty()) {
				setItem(to, moved);
			} else {
				there.grow(moved.getCount());
				setChanged();
			}
		}

		@Override
		public @Nullable String fluidIn(String item) {
			return fluidOf(item);
		}

		@Override
		public MoistenerRule.@Nullable Recipe recipe() {
			return ForestryRecipes.moistener(level, getItem(MoistenerRule.RESOURCE_SLOT));
		}

		@Override
		public int light() {
			return Objects.requireNonNull(level).getMaxLocalRawBrightness(worldPosition.above());
		}
	}

	/** The rule (gametests and the menu read it). */
	public MoistenerRule rule() {
		return rule;
	}

	@Override
	protected boolean work() {
		return rule.work();
	}

	@Override
	protected void update() {
		rule.update();
	}

	@Override
	protected int workState() {
		return Objects.hash(rule.burnTime(), rule.totalTime(), rule.productionTime(), rule.timePerItem(), rule.currentProduct(),
				rule.pendingProduct(), rule.status());
	}

	@Override
	public Tank resourceTank() {
		return rule.tank();
	}

	@Override
	protected int fillResource(String fluid, int units, boolean doFill) {
		return rule.tank().fill(fluid, units, doFill);
	}

	@Override
	public ForestryError error() {
		return ForestryError.of(rule.status());
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return rule.canInsert(slot, idOf(stack), side != null && side.getAxis().isVertical());
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return rule.canExtract(slot);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		String status = input.getStringOr(STATUS_TAG, "");
		rule.restore(input.getIntOr(BURN_TIME_TAG, 0), input.getIntOr(TOTAL_TIME_TAG, 0), input.getIntOr(PRODUCTION_TIME_TAG, 0),
				input.getIntOr(TIME_PER_ITEM_TAG, 0), input.read(CURRENT_PRODUCT_TAG, PRODUCT_CODEC).orElse(null),
				input.read(PENDING_PRODUCT_TAG, PRODUCT_CODEC).orElse(null),
				Arrays.stream(MoistenerRule.Status.values()).filter(value -> value.name().equals(status)).findFirst()
						.orElse(MoistenerRule.Status.NO_RECIPE));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(BURN_TIME_TAG, rule.burnTime());
		output.putInt(TOTAL_TIME_TAG, rule.totalTime());
		output.putInt(PRODUCTION_TIME_TAG, rule.productionTime());
		output.putInt(TIME_PER_ITEM_TAG, rule.timePerItem());
		output.storeNullable(CURRENT_PRODUCT_TAG, PRODUCT_CODEC, rule.currentProduct());
		output.storeNullable(PENDING_PRODUCT_TAG, PRODUCT_CODEC, rule.pendingProduct());
		output.putString(STATUS_TAG, rule.status().name());
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return MoistenerMenu.server(containerId, inventory, this);
	}
}
