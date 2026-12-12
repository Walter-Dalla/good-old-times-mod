package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;
import com.goodoldtimes.ic2.machine.CannerRule;
import com.goodoldtimes.ic2.machine.ProcessCycle;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.UseRemainder;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The canning machine in food mode, over {@link CannerRule}: one food and as many tin cans as its
 * food value become as many filled tin cans. Four slots: 0 the food, 1 the lower slot (energy
 * items), 2 the output, 3 the tin cans. A sink of the EU network on every face. Hoppers reach the
 * food through the top, the cans through the bottom, the lower slot through the side on the left
 * of the front (seen from the front) and the output through the other three sides. Saves
 * {@code energy}, {@code progress} and the slots in the vanilla container form.
 */
public class CanningMachineBlockEntity extends BaseContainerBlockEntity
		implements EuSink, WorldlyContainer, MachineBlock.Ticking, SpecialMachineMenu.Machine {
	public static final int FOOD_SLOT = 0;
	public static final int LOWER_SLOT = 1;
	public static final int OUTPUT_SLOT = 2;
	public static final int CAN_SLOT = 3;
	public static final int SLOTS = 4;
	/** The tier the machine draws from an electric item at, as the original's (it takes no upgrades). */
	public static final int ITEM_TIER = 1;
	/** Screen numbers ({@link SpecialMachineMenu#value}). */
	public static final int VALUE_ENERGY = 0;
	public static final int VALUE_PROGRESS = 1;
	/** Ticks of the operation on the food in the slot now, 0 for none. */
	public static final int VALUE_TICKS = 2;
	private static final String ENERGY_TAG = "energy";
	private static final String PROGRESS_TAG = "progress";
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;

	private final CannerRule rule = new CannerRule(this::explode);
	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

	public CanningMachineBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Machines.CANNING_MACHINE_ENTITY, pos, state);
	}

	/** The machine's rule: its energy ({@link CannerRule#buffer()}) and progress. */
	public CannerRule rule() {
		return rule;
	}

	private void explode() {
		if (!isRemoved() && level instanceof ServerLevel serverLevel) {
			Ic2Energy.explodeMachine(serverLevel, worldPosition);
		}
	}

	/**
	 * The food value of {@code stack}: the hunger points of its food component ÷ 2, rounded up; the
	 * cake, which has no food component, {@link CannerRule#CAKE_FOOD_VALUE}; 0 for anything else.
	 */
	public static int foodValue(ItemStack stack) {
		if (stack.is(Items.CAKE)) {
			return CannerRule.CAKE_FOOD_VALUE;
		}
		FoodProperties food = stack.get(DataComponents.FOOD);
		return food == null ? 0 : CannerRule.foodValue(food.nutrition());
	}

	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return false;
	}

	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return true;
	}

	@Override
	public boolean demands() {
		return rule.buffer().demands();
	}

	@Override
	public int inject(EuSide from, int amount) {
		int before = rule.buffer().energy();
		int rest = rule.buffer().inject(amount);
		if (!isRemoved() && rule.buffer().energy() != before) {
			setChanged();
		}
		return rest;
	}

	@Override
	public void serverTick(ServerLevel level) {
		int energy = rule.buffer().energy();
		int progress = rule.progress();
		boolean wasActive = getBlockState().getValue(MachineBlock.ACTIVE);
		boolean active = rule.tick(wasActive, foodValue(items.get(FOOD_SLOT)), new Work(level));
		if (isRemoved()) {
			return;
		}
		if (active != wasActive) {
			MachineBlock.setActive(level, worldPosition, active);
		}
		if (rule.buffer().energy() != energy || rule.progress() != progress) {
			setChanged();
		}
	}

	/** The world side of the rule, for one tick. */
	private final class Work implements ProcessCycle.Work {
		private final ServerLevel level;

		Work(ServerLevel level) {
			this.level = level;
		}

		@Override
		public boolean canWork() {
			return CannerRule.canWork(foodValue(items.get(FOOD_SLOT)), cans(), outputSpace());
		}

		/** Redstone dust is taken here and its energy added by the rule; an electric item or a single-use battery adds its own. */
		@Override
		public boolean feed() {
			ItemStack lower = items.get(LOWER_SLOT);
			if (lower.is(Items.REDSTONE)) {
				lower.shrink(1);
				setChanged();
				return true;
			}
			if (ElectricMachineBlockEntity.drawFromItem(lower, rule.buffer(), ITEM_TIER)) {
				setChanged();
			}
			return false;
		}

		@Override
		public void finish() {
			can(level);
			setChanged();
		}
	}

	private int cans() {
		ItemStack cans = items.get(CAN_SLOT);
		return cans.is(Ic2Materials.TIN_CAN) ? cans.getCount() : 0;
	}

	/** Filled tin cans that still fit in the output; 0 when it holds something else. */
	private int outputSpace() {
		ItemStack output = items.get(OUTPUT_SLOT);
		if (output.isEmpty()) {
			return new ItemStack(Ic2Materials.FILLED_TIN_CAN).getMaxStackSize();
		}
		return output.is(Ic2Materials.FILLED_TIN_CAN) ? output.getMaxStackSize() - output.getCount() : 0;
	}

	/**
	 * One food and {@code value} tin cans become {@code value} filled tin cans. A food with a
	 * crafting remainder leaves it as {@link MachineBlock#consume} says; a food that leaves a
	 * container when eaten (the stews, the bowl) leaves it the same way: in the slot when it was the
	 * last one, otherwise on top of the machine.
	 */
	private void can(ServerLevel level) {
		ItemStack food = items.get(FOOD_SLOT);
		int value = foodValue(food);
		if (!CannerRule.canWork(value, cans(), outputSpace())) {
			return;
		}
		UseRemainder container = food.getItem().getCraftingRemainder() == null ? food.get(DataComponents.USE_REMAINDER) : null;
		MachineBlock.consume(level, worldPosition, items, FOOD_SLOT, 1);
		if (container != null) {
			MachineBlock.leave(level, worldPosition, items, FOOD_SLOT, container.convertInto().create());
		}
		items.get(CAN_SLOT).shrink(value);
		ItemStack output = items.get(OUTPUT_SLOT);
		if (output.isEmpty()) {
			items.set(OUTPUT_SLOT, new ItemStack(Ic2Materials.FILLED_TIN_CAN, value));
		} else {
			output.grow(value);
		}
	}

	@Override
	public int menuValue(int index) {
		return switch (index) {
			case VALUE_ENERGY -> rule.buffer().energy();
			case VALUE_PROGRESS -> rule.progress();
			case VALUE_TICKS -> {
				int value = foodValue(items.get(FOOD_SLOT));
				yield value > 0 ? CannerRule.ticks(value) : 0;
			}
			default -> 0;
		};
	}

	/**
	 * A food (value above 0) in the food slot; in the lower slot redstone dust, a single-use battery
	 * or a providing electric item of tier {@link #ITEM_TIER}; tin cans in the can slot.
	 */
	public static boolean acceptsInSlot(int slot, ItemStack stack) {
		return switch (slot) {
			case FOOD_SLOT -> foodValue(stack) > 0;
			case LOWER_SLOT -> ElectricMachineBlockEntity.takesInLowerSlot(stack, ITEM_TIER);
			case CAN_SLOT -> stack.is(Ic2Materials.TIN_CAN);
			default -> false;
		};
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return acceptsInSlot(slot, stack);
	}

	/** Top: food; bottom: cans; the side on the front's left: the lower slot; the other sides: the output. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		if (side == Direction.UP) {
			return new int[] {FOOD_SLOT};
		}
		if (side == Direction.DOWN) {
			return new int[] {CAN_SLOT};
		}
		if (side == getBlockState().getValue(MachineBlock.FACING).getCounterClockWise()) {
			return new int[] {LOWER_SLOT};
		}
		return new int[] {OUTPUT_SLOT};
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return true;
	}

	@Override
	public boolean stillValid(Player player) {
		return level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= MAX_USE_DISTANCE_SQR;
	}

	@Override
	public int getContainerSize() {
		return SLOTS;
	}

	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return SpecialMachineMenu.server(SpecialMachineMenu.Kind.CANNING_MACHINE, containerId, inventory, this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.buffer().setEnergy(input.getIntOr(ENERGY_TAG, 0));
		rule.setProgress(input.getIntOr(PROGRESS_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(ENERGY_TAG, rule.buffer().energy());
		output.putInt(PROGRESS_TAG, rule.progress());
	}
}
