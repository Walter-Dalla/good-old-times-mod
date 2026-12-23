package com.goodoldtimes.forestry;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import com.goodoldtimes.forestry.factory.FermenterRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The fermenter in the world: the slots, the recipes and the pipes of its {@link FermenterRule}.
 * Pipes fill the resource tank with the liquid of some recipe and drain the product tank.
 * Automation, on every face, puts each item in the slot it serves and takes the filled containers.
 * <p>
 * Besides what every machine saves: {@code FermentationTime}, {@code FermentationTotalTime},
 * {@code FuelBurnTime}, {@code FuelTotalTime} and {@code FuelCurrentFerment}, named as in the
 * original, and for the batch under way, which the original lost, {@code BatchModifier} and
 * {@code BatchProduct} (a fluid id), both absent when there is none.
 */
public class FermenterBlockEntity extends FactoryMachineBlockEntity {
	private static final String FERMENTATION_TIME_TAG = "FermentationTime";
	private static final String FERMENTATION_TOTAL_TIME_TAG = "FermentationTotalTime";
	private static final String FUEL_BURN_TIME_TAG = "FuelBurnTime";
	private static final String FUEL_TOTAL_TIME_TAG = "FuelTotalTime";
	private static final String FUEL_CURRENT_FERMENT_TAG = "FuelCurrentFerment";
	private static final String BATCH_MODIFIER_TAG = "BatchModifier";
	private static final String BATCH_PRODUCT_TAG = "BatchProduct";

	private final FermenterRule rule = new FermenterRule(new Host());

	public FermenterBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryBrewing.FERMENTER_ENTITY, pos, state, FermenterRule.SLOTS,
				new MjBuffer(FermenterRule.MIN_MJ, FermenterRule.MAX_MJ, FermenterRule.ACTIVATION_MJ, FermenterRule.CAPACITY_MJ));
	}

	/** The rule's slots and recipes. */
	private final class Host extends Slots implements FermenterRule.Host {
		@Override
		public FermenterRule.@Nullable Recipe findRecipe(String fluid) {
			return ForestryRecipes.fermenter(level, getItem(FermenterRule.SLOT_RESOURCE), fluid);
		}

		@Override
		public boolean isResource(String item) {
			return ForestryRecipes.isFermenterResource(level, stackOf(item, 1));
		}

		@Override
		public boolean isRecipeFluid(String fluid) {
			return ForestryRecipes.isFermenterFluid(level, fluid);
		}
	}

	/** The rule (gametests and the menu read it). */
	public FermenterRule rule() {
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
		return Objects.hash(rule.batch(), rule.fermentationTime(), rule.fermentationTotalTime(), rule.fuelBurnTime(), rule.fuelTotalTime(),
				rule.fuelCurrentFerment());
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
		return ForestryRecipes.isFermenterFluid(level, fluid) ? rule.resourceTank().fill(fluid, units, doFill) : 0;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		String item = idOf(stack);
		return item != null && slot == rule.slotFor(item, ForestryEngineBlockEntity.pouredFluid(stack));
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return FermenterRule.canExtract(slot);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		int total = input.getIntOr(FERMENTATION_TOTAL_TIME_TAG, 0);
		FermenterRule.Recipe batch = input.getString(BATCH_PRODUCT_TAG)
				.map(product -> new FermenterRule.Recipe(total, input.getFloatOr(BATCH_MODIFIER_TAG, 1.0F), product)).orElse(null);
		rule.restore(batch, input.getIntOr(FERMENTATION_TIME_TAG, 0), total, input.getIntOr(FUEL_BURN_TIME_TAG, 0),
				input.getIntOr(FUEL_TOTAL_TIME_TAG, 0), input.getIntOr(FUEL_CURRENT_FERMENT_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(FERMENTATION_TIME_TAG, rule.fermentationTime());
		output.putInt(FERMENTATION_TOTAL_TIME_TAG, rule.fermentationTotalTime());
		output.putInt(FUEL_BURN_TIME_TAG, rule.fuelBurnTime());
		output.putInt(FUEL_TOTAL_TIME_TAG, rule.fuelTotalTime());
		output.putInt(FUEL_CURRENT_FERMENT_TAG, rule.fuelCurrentFerment());
		FermenterRule.Recipe batch = rule.batch();
		if (batch != null) {
			output.putFloat(BATCH_MODIFIER_TAG, batch.modifier());
			output.putString(BATCH_PRODUCT_TAG, batch.product());
		}
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return FermenterMenu.server(containerId, inventory, this);
	}
}
