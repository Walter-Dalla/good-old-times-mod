package com.goodoldtimes.forestry;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import com.goodoldtimes.forestry.factory.BottlerRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The bottler in the world: the slots and the pipes of its {@link BottlerRule}. Pipes fill its tank
 * with any liquid some container holds, one at a time, and never drain it. Automation, on every
 * face, puts empty containers in and takes the filled ones out; the filled containers that supply
 * the tank only go in by hand.
 * <p>
 * Besides what every machine saves: {@code FillingTime} and {@code FillingTotalTime}, named as in
 * the original; {@code PendingProduct} (an id, absent when there is none), where the original kept
 * a list that never held more than one; and {@code Filling} (the filled container under way, an id,
 * absent when there is none), which the original looked up again on loading.
 */
public class BottlerBlockEntity extends FactoryMachineBlockEntity {
	private static final int SLOT_COUNT = 3;
	private static final String FILLING_TAG = "Filling";
	private static final String FILLING_TIME_TAG = "FillingTime";
	private static final String FILLING_TOTAL_TIME_TAG = "FillingTotalTime";
	private static final String PENDING_PRODUCT_TAG = "PendingProduct";

	private final BottlerRule rule = new BottlerRule(new Host());

	public BottlerBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryBottling.BOTTLER_ENTITY, pos, state, SLOT_COUNT,
				new MjBuffer(BottlerRule.MIN_MJ, BottlerRule.MAX_MJ, BottlerRule.ACTIVATION_MJ, BottlerRule.CAPACITY_MJ));
	}

	/** The rule's slots. */
	private final class Host extends Slots implements BottlerRule.Host {
		@Override
		public void add(int slot, String id, int count) {
			put(slot, id, count);
		}
	}

	/** The rule (gametests and the menu read it). */
	public BottlerRule rule() {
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
		return Objects.hash(rule.filling(), rule.fillingTime(), rule.fillingTotalTime(), rule.pendingProduct());
	}

	@Override
	public Tank resourceTank() {
		return rule.tank();
	}

	@Override
	protected int fillResource(String fluid, int units, boolean doFill) {
		return rule.fill(fluid, units, doFill);
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return slot == BottlerRule.EMPTY_SLOT && BottlerRule.acceptsEmpty(idOf(stack));
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot == BottlerRule.PRODUCT_SLOT;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		rule.restore(rule.tank().fluid(), rule.tank().amount(), input.getString(FILLING_TAG).orElse(null),
				input.getIntOr(FILLING_TIME_TAG, 0), input.getIntOr(FILLING_TOTAL_TIME_TAG, 0),
				input.getString(PENDING_PRODUCT_TAG).orElse(null));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(FILLING_TIME_TAG, rule.fillingTime());
		output.putInt(FILLING_TOTAL_TIME_TAG, rule.fillingTotalTime());
		if (rule.filling() != null) {
			output.putString(FILLING_TAG, rule.filling());
		}
		if (rule.pendingProduct() != null) {
			output.putString(PENDING_PRODUCT_TAG, rule.pendingProduct());
		}
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return BottlerMenu.server(containerId, inventory, this);
	}
}
