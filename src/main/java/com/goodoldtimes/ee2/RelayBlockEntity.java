package com.goodoldtimes.ee2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.energy.EmcNode;
import com.goodoldtimes.ee2.energy.RelayLevel;
import com.goodoldtimes.ee2.energy.RelayRule;
import com.goodoldtimes.ee2.energy.TimeFactor;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** An antimatter relay in the world: {@link RelayRule} over its slots and its neighbours. */
public class RelayBlockEntity extends EnergyMachineBlockEntity implements ExtendedMenuProvider<RelayLevel> {
	private static final String STOCK_TAG = "scaledEnergy";
	private static final String COUNTER_TAG = "arrayCounter";
	private static final int FLAME_HEIGHT = 12;
	private static final int ARROW_WIDTH = 24;
	private static final int STAR_GAUGE_WIDTH = 30;
	private static final int STOCK_GAUGE_WIDTH = 102;

	private final RelayLevel relayLevel;
	private final RelayRule rule;
	/** The slot of the Klein star to charge. */
	private final int last;
	/** These are for the screen, as they were at the start of the last tick. */
	private int burnGauge;
	private int chargeArrow;
	private int drainGauge;
	private int drainPoints;
	private int chargeGauge;
	private int chargePoints;
	private int stockGauge;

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

	int burnGauge() {
		return burnGauge;
	}

	int chargeArrow() {
		return chargeArrow;
	}

	int drainGauge() {
		return drainGauge;
	}

	int drainPoints() {
		return drainPoints;
	}

	int chargeGauge() {
		return chargeGauge;
	}

	int chargePoints() {
		return chargePoints;
	}

	int stockGauge() {
		return stockGauge;
	}

	private void measureGauges() {
		ItemStack fuel = getItem(0);
		// The original looks the value up by the wear too, and only an unworn item, or an empty star, has one there.
		boolean unworn = !fuel.isDamaged() && starPoints(0) == 0;
		burnGauge = unworn && Ee2Emc.of(fuel) > 0 ? FLAME_HEIGHT : 0;
		chargeArrow = isStar(getItem(last)) ? ARROW_WIDTH : 0;
		drainGauge = starGauge(0, STAR_GAUGE_WIDTH);
		drainPoints = starPoints(0);
		chargeGauge = starGauge(last, STAR_GAUGE_WIDTH);
		chargePoints = starPoints(last);
		stockGauge = rule.stock() / EmcNode.SCALE * STOCK_GAUGE_WIDTH / relayLevel.maximum();
	}

	@Override
	void serverTick(ServerLevel level) {
		measureGauges();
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
		return RelayMenu.server(containerId, inventory, this);
	}

	@Override
	public RelayLevel getScreenOpeningData(ServerPlayer player) {
		return relayLevel;
	}

	/** The screen of level 1 has a shorter name than its block. */
	@Override
	protected Component getDefaultName() {
		return relayLevel == RelayLevel.MK1 ? Component.translatable("container." + GoodOldTimes.MOD_ID + ".antimatter_relay") : super.getDefaultName();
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
