package com.goodoldtimes.forestry;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import com.goodoldtimes.forestry.factory.SqueezerRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The squeezer in the world: the slots, the recipes, the dice and the pipes of its
 * {@link SqueezerRule}. Pipes only drain its one tank, the product. Automation, on every face, puts
 * empty containers in their slot and anything else in the nine inputs, and takes the filled
 * containers and then the remnant.
 * <p>
 * Besides what every machine saves: {@code ProductionTime} and {@code TimePerItem}, named as in the
 * original; {@code RecipeId}, the recipe they count for, absent when there is none; and the product
 * still waiting for room, absent when there is none: {@code PendingLiquid} ({@code liquidId},
 * {@code quantity}) and {@code PendingRemnant} ({@code id}, {@code count}).
 */
public class SqueezerBlockEntity extends FactoryMachineBlockEntity {
	private static final String PRODUCTION_TIME_TAG = "ProductionTime";
	private static final String TIME_PER_ITEM_TAG = "TimePerItem";
	private static final String RECIPE_ID_TAG = "RecipeId";
	private static final String PENDING_LIQUID_TAG = "PendingLiquid";
	private static final String PENDING_REMNANT_TAG = "PendingRemnant";
	private static final String LIQUID_TAG = "liquidId";
	private static final String QUANTITY_TAG = "quantity";
	private static final String ITEM_TAG = "id";
	private static final String COUNT_TAG = "count";

	private final SqueezerRule rule = new SqueezerRule(new Host());

	public SqueezerBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryBrewing.SQUEEZER_ENTITY, pos, state, SqueezerRule.SLOTS,
				new MjBuffer(SqueezerRule.MIN_MJ, SqueezerRule.MAX_MJ, SqueezerRule.ACTIVATION_MJ, SqueezerRule.CAPACITY_MJ));
	}

	/** The rule's slots and recipes. */
	private final class Host extends Slots implements SqueezerRule.Host {
		@Override
		public boolean add(int slot, String item, int count) {
			return put(slot, item, count);
		}

		@Override
		public SqueezerRule.@Nullable Recipe findRecipe() {
			return ForestryRecipes.squeezer(level, getItems().subList(0, SqueezerRule.INPUT_SLOTS));
		}
	}

	/** The rule (gametests and the menu read it). */
	public SqueezerRule rule() {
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
		return Objects.hash(rule.recipeId(), rule.productionTime(), rule.timePerItem(), rule.pendingLiquid(), rule.pendingRemnant());
	}

	@Override
	public Tank productTank() {
		return rule.productTank();
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		String item = idOf(stack);
		return item != null && rule.canInsert(slot, item);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return rule.canExtract(slot);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		ValueInput liquid = input.childOrEmpty(PENDING_LIQUID_TAG);
		ValueInput remnant = input.childOrEmpty(PENDING_REMNANT_TAG);
		rule.restore(input.getString(RECIPE_ID_TAG).orElse(null), input.getIntOr(PRODUCTION_TIME_TAG, 0), input.getIntOr(TIME_PER_ITEM_TAG, 0),
				liquid.getString(LIQUID_TAG).map(id -> new SqueezerRule.Liquid(id, liquid.getIntOr(QUANTITY_TAG, 0))).orElse(null),
				remnant.getString(ITEM_TAG).map(id -> new SqueezerRule.Remnant(id, remnant.getIntOr(COUNT_TAG, 1))).orElse(null));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(PRODUCTION_TIME_TAG, rule.productionTime());
		output.putInt(TIME_PER_ITEM_TAG, rule.timePerItem());
		if (rule.recipeId() != null) {
			output.putString(RECIPE_ID_TAG, rule.recipeId());
		}
		SqueezerRule.Liquid liquid = rule.pendingLiquid();
		if (liquid != null) {
			ValueOutput child = output.child(PENDING_LIQUID_TAG);
			child.putString(LIQUID_TAG, liquid.fluid());
			child.putInt(QUANTITY_TAG, liquid.amount());
		}
		SqueezerRule.Remnant remnant = rule.pendingRemnant();
		if (remnant != null) {
			ValueOutput child = output.child(PENDING_REMNANT_TAG);
			child.putString(ITEM_TAG, remnant.item());
			child.putInt(COUNT_TAG, remnant.count());
		}
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return SqueezerMenu.server(containerId, inventory, this);
	}
}
