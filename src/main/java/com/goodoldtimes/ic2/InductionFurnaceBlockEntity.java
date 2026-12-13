package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;
import com.goodoldtimes.ic2.machine.InductionRule;
import com.goodoldtimes.ic2.machine.ProcessCycle;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The induction furnace over {@link InductionRule}: two inputs smelted by the game's smelting
 * recipes, each into its own output, both in the same finish; the hotter it is, the faster.
 * Five slots: 0 and 1 the inputs, 2 the lower slot (energy items), 3 and 4 the outputs (input 0
 * goes to 3, input 1 to 4). A sink of the EU network on every face; a redstone signal on the block
 * keeps it heating with no work. Hoppers reach the inputs through the top, the lower slot through
 * the bottom and the outputs through the four sides. Saves {@code energy}, {@code heat},
 * {@code progress} and the slots in the vanilla container form.
 */
public class InductionFurnaceBlockEntity extends BaseContainerBlockEntity
		implements EuSink, WorldlyContainer, MachineBlock.Ticking, SpecialMachineMenu.Machine {
	public static final int INPUT_SLOT = 0;
	public static final int SECOND_INPUT_SLOT = 1;
	public static final int LOWER_SLOT = 2;
	public static final int OUTPUT_SLOT = 3;
	public static final int SECOND_OUTPUT_SLOT = 4;
	public static final int SLOTS = 5;
	/** The tier the furnace draws from an electric item at, as the original's (it takes no upgrades). */
	public static final int ITEM_TIER = 2;
	/** Screen numbers ({@link SpecialMachineMenu#value}). */
	public static final int VALUE_ENERGY = 0;
	public static final int VALUE_HEAT = 1;
	public static final int VALUE_PROGRESS = 2;
	private static final String ENERGY_TAG = "energy";
	private static final String HEAT_TAG = "heat";
	private static final String PROGRESS_TAG = "progress";
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	private static final int[] TOP = {INPUT_SLOT, SECOND_INPUT_SLOT};
	private static final int[] BOTTOM = {LOWER_SLOT};
	private static final int[] SIDES = {OUTPUT_SLOT, SECOND_OUTPUT_SLOT};

	private final InductionRule rule = new InductionRule(this::explode);
	private final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> smelting = RecipeManager.createCheck(RecipeType.SMELTING);
	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

	public InductionFurnaceBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Machines.INDUCTION_FURNACE_ENTITY, pos, state);
	}

	/** The furnace's rule: its energy ({@link InductionRule#buffer()}), heat and progress. */
	public InductionRule rule() {
		return rule;
	}

	private void explode() {
		if (!isRemoved() && level instanceof ServerLevel serverLevel) {
			Ic2Energy.explodeMachine(serverLevel, worldPosition);
		}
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
		int heat = rule.heat();
		int progress = rule.progress();
		boolean wasActive = getBlockState().getValue(MachineBlock.ACTIVE);
		boolean active = rule.tick(wasActive, level.hasNeighborSignal(worldPosition), new Work(level));
		if (isRemoved()) {
			return;
		}
		if (active != wasActive) {
			MachineBlock.setActive(level, worldPosition, active);
		}
		if (rule.buffer().energy() != energy || rule.heat() != heat || rule.progress() != progress) {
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
			return canSmelt(level, INPUT_SLOT, OUTPUT_SLOT) || canSmelt(level, SECOND_INPUT_SLOT, SECOND_OUTPUT_SLOT);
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
			smelt(level, INPUT_SLOT, OUTPUT_SLOT);
			smelt(level, SECOND_INPUT_SLOT, SECOND_OUTPUT_SLOT);
			setChanged();
		}
	}

	/** The smelting result of the item in {@code input}, empty when it has none. */
	private ItemStack result(ServerLevel level, int input) {
		ItemStack stack = items.get(input);
		if (stack.isEmpty()) {
			return ItemStack.EMPTY;
		}
		SingleRecipeInput recipeInput = new SingleRecipeInput(stack);
		RecipeHolder<SmeltingRecipe> recipe = smelting.getRecipeFor(recipeInput, level).orElse(null);
		return recipe == null ? ItemStack.EMPTY : recipe.value().assemble(recipeInput);
	}

	/** {@code input} has a smelting result and {@code output} has room for it. */
	private boolean canSmelt(ServerLevel level, int input, int output) {
		ItemStack result = result(level, input);
		if (result.isEmpty()) {
			return false;
		}
		ItemStack held = items.get(output);
		return held.isEmpty()
				|| ItemStack.isSameItemSameComponents(held, result) && held.getCount() + result.getCount() <= held.getMaxStackSize();
	}

	/** One item of {@code input} becomes its result in {@code output}; no experience, as in 1.2.5. */
	private void smelt(ServerLevel level, int input, int output) {
		if (!canSmelt(level, input, output)) {
			return;
		}
		ItemStack result = result(level, input);
		MachineBlock.consume(level, worldPosition, items, input, 1);
		ItemStack held = items.get(output);
		if (held.isEmpty()) {
			items.set(output, result);
		} else {
			held.grow(result.getCount());
		}
	}

	@Override
	public int menuValue(int index) {
		return switch (index) {
			case VALUE_ENERGY -> rule.buffer().energy();
			case VALUE_HEAT -> rule.heat();
			case VALUE_PROGRESS -> rule.progress();
			default -> 0;
		};
	}

	/**
	 * Anything in the inputs; in the lower slot redstone dust, a single-use battery or a providing
	 * electric item of tier {@link #ITEM_TIER} at most; nothing in the outputs.
	 */
	public static boolean acceptsInSlot(int slot, ItemStack stack) {
		return switch (slot) {
			case INPUT_SLOT, SECOND_INPUT_SLOT -> true;
			case LOWER_SLOT -> ElectricMachineBlockEntity.takesInLowerSlot(stack, ITEM_TIER);
			default -> false;
		};
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return acceptsInSlot(slot, stack);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return switch (side) {
			case UP -> TOP.clone();
			case DOWN -> BOTTOM.clone();
			default -> SIDES.clone();
		};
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
		return SpecialMachineMenu.server(SpecialMachineMenu.Kind.INDUCTION_FURNACE, containerId, inventory, this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.buffer().setEnergy(input.getIntOr(ENERGY_TAG, 0));
		rule.setHeat(input.getIntOr(HEAT_TAG, 0));
		rule.setProgress(input.getIntOr(PROGRESS_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(ENERGY_TAG, rule.buffer().energy());
		output.putInt(HEAT_TAG, rule.heat());
		output.putInt(PROGRESS_TAG, rule.progress());
	}
}
