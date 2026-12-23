package com.goodoldtimes.forestry;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import com.goodoldtimes.forestry.factory.StillRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The still in the world: the slots, the recipes and the pipes of its {@link StillRule}. Pipes fill
 * the resource tank with the input of some recipe and drain the product tank. Automation, on every
 * face, puts filled containers of an input and empty containers in and takes the filled ones out.
 * <p>
 * Besides what every machine saves: {@code DistillationTime} and {@code DistillationTotalTime},
 * named as in the original. The batch's recipe is found again by the liquid of the resource tank,
 * saved even when the batch emptied it.
 */
public class StillBlockEntity extends FactoryMachineBlockEntity {
	private static final String DISTILLATION_TIME_TAG = "DistillationTime";
	private static final String DISTILLATION_TOTAL_TIME_TAG = "DistillationTotalTime";

	private final StillRule rule = new StillRule(new Host());

	public StillBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryBrewing.STILL_ENTITY, pos, state, StillRule.SLOTS,
				new MjBuffer(StillRule.MIN_MJ, StillRule.MAX_MJ, StillRule.ACTIVATION_MJ, StillRule.CAPACITY_MJ));
	}

	/** The rule's slots and recipes. */
	private final class Host extends Slots implements StillRule.Host {
		@Override
		public StillRule.@Nullable Recipe findRecipe(String fluid) {
			return ForestryRecipes.still(level, fluid);
		}
	}

	/** The rule (gametests and the menu read it). */
	public StillRule rule() {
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
		return Objects.hash(rule.distillationTime(), rule.distillationTotalTime());
	}

	@Override
	public Tank resourceTank() {
		return rule.resourceTank();
	}

	@Override
	public Tank productTank() {
		return rule.productTank();
	}

	@Override
	protected int fillResource(String fluid, int units, boolean doFill) {
		return rule.isInput(fluid) ? rule.resourceTank().fill(fluid, units, doFill) : 0;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		String item = idOf(stack);
		return item != null && slot == rule.slotFor(item, ForestryEngineBlockEntity.pouredFluid(stack));
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return StillRule.canExtract(slot);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		rule.restore(input.getIntOr(DISTILLATION_TIME_TAG, 0), input.getIntOr(DISTILLATION_TOTAL_TIME_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(DISTILLATION_TIME_TAG, rule.distillationTime());
		output.putInt(DISTILLATION_TOTAL_TIME_TAG, rule.distillationTotalTime());
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return StillMenu.server(containerId, inventory, this);
	}
}
