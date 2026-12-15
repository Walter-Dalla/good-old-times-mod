package com.goodoldtimes.forestry;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.factory.CentrifugeRule;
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
 * The centrifuge in the world: the slots, the recipes and the draws of its {@link CentrifugeRule}.
 * It has no tank. Automation, on every face, puts any item in the input and takes the outputs.
 * <p>
 * Besides what every machine saves, named as in the original: {@code ProductionTime},
 * {@code TimePerItem} and {@code PendingProducts} (a list of an id and a count, in the rule's order).
 */
public class CentrifugeBlockEntity extends FactoryMachineBlockEntity {
	private static final String PRODUCTION_TIME_TAG = "ProductionTime";
	private static final String TIME_PER_ITEM_TAG = "TimePerItem";
	private static final String PENDING_PRODUCTS_TAG = "PendingProducts";
	private static final Codec<List<CentrifugeRule.Product>> PRODUCTS_CODEC = ForestryWorkshop.productCodec(CentrifugeRule.Product::item,
			CentrifugeRule.Product::count, CentrifugeRule.Product::new).listOf();

	private final CentrifugeRule rule = new CentrifugeRule(new Host());

	public CentrifugeBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryWorkshop.CENTRIFUGE_ENTITY, pos, state, CentrifugeRule.SLOTS, new MjBuffer(CentrifugeRule.MIN_ENERGY,
				CentrifugeRule.MAX_ENERGY, CentrifugeRule.ACTIVATION_ENERGY, CentrifugeRule.ENERGY_CAPACITY));
	}

	/** The rule's slots and recipes. */
	private final class Host extends Slots implements CentrifugeRule.Host {
		@Override
		public void add(int slot, String item, int count) {
			put(slot, item, count);
		}

		@Override
		public CentrifugeRule.@Nullable Recipe recipe() {
			return ForestryRecipes.centrifuge(level, getItem(CentrifugeRule.INPUT_SLOT));
		}
	}

	/** The rule (gametests and the menu read it). */
	public CentrifugeRule rule() {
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
		return Objects.hash(rule.productionTime(), rule.timePerItem(), rule.pendingProducts());
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return rule.canInsert(slot, idOf(stack));
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return rule.canExtract(slot);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		rule.restore(input.getIntOr(PRODUCTION_TIME_TAG, 0), input.getIntOr(TIME_PER_ITEM_TAG, 0),
				input.read(PENDING_PRODUCTS_TAG, PRODUCTS_CODEC).orElse(List.of()));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(PRODUCTION_TIME_TAG, rule.productionTime());
		output.putInt(TIME_PER_ITEM_TAG, rule.timePerItem());
		output.store(PENDING_PRODUCTS_TAG, PRODUCTS_CODEC, rule.pendingProducts());
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return CentrifugeMenu.server(containerId, inventory, this);
	}
}
