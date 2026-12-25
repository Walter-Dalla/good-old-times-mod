package com.goodoldtimes.ee2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.energy.RelayLevel;
import com.goodoldtimes.ee2.energy.RelayRule;
import com.goodoldtimes.ee2.energy.TimeFactor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** An antimatter relay in the world: {@link RelayRule} over its slots and its neighbours. */
public class RelayBlockEntity extends EnergyMachineBlockEntity {
	private static final String STOCK_TAG = "scaledEnergy";
	private static final String COUNTER_TAG = "arrayCounter";

	private final RelayLevel relayLevel;
	private final RelayRule rule;
	/** The slot of the Klein star to charge. */
	private final int last;

	public RelayBlockEntity(BlockPos pos, BlockState state) {
		this(pos, state, ((RelayBlock) state.getBlock()).relayLevel());
	}

	private RelayBlockEntity(BlockPos pos, BlockState state, RelayLevel relayLevel) {
		super(Ee2Energy.RELAY_BLOCK_ENTITY, pos, state, relayLevel.slots());
		this.relayLevel = relayLevel;
		this.last = relayLevel.slots() - 1;
		this.rule = new RelayRule(relayLevel, energySlots, this::neighbour, EnergyMachineBlockEntity::emc);
	}

	public RelayLevel relayLevel() {
		return relayLevel;
	}

	/** Scaled EMC stored. */
	public int scaledEnergy() {
		return rule.stock();
	}

	/** Takes this much scaled EMC from the stock, all of it or nothing: false when the stock is short. */
	public boolean takeScaled(int amount) {
		if (amount < 0 || amount > rule.stock()) {
			return false;
		}
		rule.setStock(rule.stock() - amount);
		markUnsaved();
		return true;
	}

	@Override
	void serverTick(ServerLevel level) {
		int stock = rule.stock();
		int counter = rule.counter();
		rule.tick(TimeFactor.of(level));
		if (rule.stock() != stock || rule.counter() != counter) {
			markUnsaved();
		}
	}

	/** What arrives between two ticks is not saved, so nothing is marked here. */
	@Override
	public boolean receive(int scaled, boolean commit) {
		return rule.receive(scaled, commit);
	}

	@Override
	public int relayBonus() {
		return rule.relayBonus();
	}

	@Override
	public boolean isRelay() {
		return rule.isRelay();
	}

	/**
	 * Anything but a Klein star, from any face, in every slot, the last one only at level 1. A star with a charge in slot
	 * 0 from any face but the top; from the top, one that is not full in the last slot, at level 1 alone.
	 */
	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		if (slot == last && relayLevel != RelayLevel.MK1) {
			return false;
		}
		if (!(stack.getItem() instanceof KleinStarItem star)) {
			return true;
		}
		return side == Direction.UP ? slot == last && KleinStarItem.points(stack) != star.capacity()
				: slot == 0 && KleinStarItem.points(stack) != 0;
	}

	/** Klein stars only: that of the last slot through the top, that of slot 0 through the others, and through the top too while anything else lies in the last slot. */
	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		if (!isStar(stack)) {
			return false;
		}
		if (side != Direction.UP || slot == last) {
			return slot == (side == Direction.UP ? last : 0);
		}
		ItemStack above = getItem(last);
		return slot == 0 && !above.isEmpty() && !isStar(above);
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		throw new UnsupportedOperationException("the relay has no screen yet");
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		rule.load(input.getIntOr(STOCK_TAG, 0), input.getIntOr(COUNTER_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(STOCK_TAG, rule.stock());
		output.putInt(COUNTER_TAG, rule.counter());
	}
}
