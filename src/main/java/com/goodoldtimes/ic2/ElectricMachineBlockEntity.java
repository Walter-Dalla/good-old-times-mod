package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;
import com.goodoldtimes.ic2.machine.MachineBuffer;
import com.goodoldtimes.ic2.machine.MachineKind;
import com.goodoldtimes.ic2.machine.ProcessCycle;
import com.goodoldtimes.ic2.machine.Upgrades;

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
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * An electric machine of the common cycle ({@link MachineKind}): its energy ({@link MachineBuffer}),
 * its cycle ({@link ProcessCycle}) and seven slots: 0 input, 1 the lower slot (redstone dust), 2
 * output, 3 to 6 upgrades. A sink of the EU network on every face. Hoppers reach the input through
 * the top, the lower slot through the bottom and the output through the four sides. Saves
 * {@code energy}, {@code progress} and the slots in the vanilla container form.
 */
public class ElectricMachineBlockEntity extends BaseContainerBlockEntity implements EuSink, WorldlyContainer, MachineBlock.Ticking {
	public static final int INPUT_SLOT = 0;
	public static final int LOWER_SLOT = 1;
	public static final int OUTPUT_SLOT = 2;
	public static final int FIRST_UPGRADE_SLOT = 3;
	public static final int UPGRADE_SLOTS = 4;
	public static final int SLOTS = FIRST_UPGRADE_SLOT + UPGRADE_SLOTS;
	private static final String ENERGY_TAG = "energy";
	private static final String PROGRESS_TAG = "progress";
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	private static final int[] TOP = {INPUT_SLOT};
	private static final int[] BOTTOM = {LOWER_SLOT};
	private static final int[] SIDES = {OUTPUT_SLOT};

	private final MachineKind kind;
	private final MachineBuffer buffer;
	private final ProcessCycle cycle;
	private final RecipeManager.@Nullable CachedCheck<SingleRecipeInput, MachineRecipe> recipes;
	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	/** The level the current tick runs in; the cycle's callbacks read it. */
	private @Nullable ServerLevel tickLevel;

	public ElectricMachineBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Machines.ELECTRIC_MACHINE, pos, state);
		this.kind = Ic2Machines.electricKind(state.getBlock());
		this.buffer = kind.buffer(this::explode);
		this.cycle = kind.cycle();
		MachineRecipe.Process process = Ic2Machines.process(kind);
		this.recipes = process == null ? null : RecipeManager.createCheck(process.type());
	}

	public MachineKind kind() {
		return kind;
	}

	public MachineBuffer buffer() {
		return buffer;
	}

	public ProcessCycle cycle() {
		return cycle;
	}

	private void explode() {
		if (!isRemoved() && level instanceof ServerLevel serverLevel) {
			Ic2Energy.explodeMachine(serverLevel, worldPosition);
		}
	}

	/** The upgrades in the four upgrade slots, counted by type (a stack counts its size). */
	public Upgrades upgrades() {
		int overclockers = 0;
		int transformers = 0;
		int storages = 0;
		for (int slot = FIRST_UPGRADE_SLOT; slot < SLOTS; slot++) {
			ItemStack stack = items.get(slot);
			if (stack.is(Ic2Materials.OVERCLOCKER_UPGRADE)) {
				overclockers += stack.getCount();
			} else if (stack.is(Ic2Materials.TRANSFORMER_UPGRADE)) {
				transformers += stack.getCount();
			} else if (stack.is(Ic2Materials.ENERGY_STORAGE_UPGRADE)) {
				storages += stack.getCount();
			}
		}
		return new Upgrades(overclockers, transformers, storages);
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
		return buffer.demands();
	}

	/** The upgrades are counted again first: a transformer upgrade lets a larger packet in. */
	@Override
	public int inject(EuSide from, int amount) {
		buffer.upgrades(upgrades());
		int before = buffer.energy();
		int rest = buffer.inject(amount);
		if (!isRemoved() && buffer.energy() != before) {
			setChanged();
		}
		return rest;
	}

	@Override
	public void serverTick(ServerLevel level) {
		tickLevel = level;
		int energy = buffer.energy();
		int progress = cycle.progress();
		boolean wasActive = getBlockState().getValue(MachineBlock.ACTIVE);
		boolean active = cycle.tick(buffer, upgrades(), wasActive, new Work());
		tickLevel = null;
		if (isRemoved()) {
			return;
		}
		if (active != wasActive) {
			MachineBlock.setActive(level, worldPosition, active);
		}
		if (buffer.energy() != energy || cycle.progress() != progress) {
			setChanged();
		}
	}

	/** The world side of the cycle, for one tick. */
	private final class Work implements ProcessCycle.Work {
		@Override
		public boolean canWork() {
			ItemStack input = items.get(INPUT_SLOT);
			if (input.isEmpty() || tickLevel == null) {
				return false;
			}
			ItemStack result = result(tickLevel, input);
			return !result.isEmpty() && fits(result);
		}

		@Override
		public boolean feed() {
			ItemStack lower = items.get(LOWER_SLOT);
			if (!lower.is(Items.REDSTONE)) {
				return false;
			}
			lower.shrink(1);
			setChanged();
			return true;
		}

		@Override
		public void finish() {
			if (tickLevel == null || !canWork()) {
				return;
			}
			finishOperation(tickLevel);
			setChanged();
		}
	}

	/** What one operation makes of {@code input}; empty when it makes nothing. */
	private ItemStack result(ServerLevel level, ItemStack input) {
		RecipeHolder<MachineRecipe> recipe = recipe(level, input);
		return recipe == null ? ItemStack.EMPTY : recipe.value().assemble(new SingleRecipeInput(input));
	}

	private @Nullable RecipeHolder<MachineRecipe> recipe(ServerLevel level, ItemStack input) {
		return recipes == null ? null : recipes.getRecipeFor(new SingleRecipeInput(input), level).orElse(null);
	}

	/** The output slot is empty, or holds the same item with room for {@code result}. */
	private boolean fits(ItemStack result) {
		ItemStack output = items.get(OUTPUT_SLOT);
		return output.isEmpty()
				|| ItemStack.isSameItemSameComponents(output, result) && output.getCount() + result.getCount() <= output.getMaxStackSize();
	}

	/**
	 * Consumes the input and adds the result. An input item with a crafting remainder becomes the
	 * remainder, as in 1.2.5.
	 */
	private void finishOperation(ServerLevel level) {
		ItemStack input = items.get(INPUT_SLOT);
		RecipeHolder<MachineRecipe> recipe = recipe(level, input);
		if (recipe == null) {
			return;
		}
		ItemStack result = recipe.value().assemble(new SingleRecipeInput(input));
		consume(input, recipe.value().count());
		addToOutput(result);
	}

	private void consume(ItemStack input, int count) {
		ItemStackTemplate remainder = input.getItem().getCraftingRemainder();
		if (remainder != null) {
			items.set(INPUT_SLOT, remainder.create());
		} else {
			input.shrink(count);
		}
	}

	private void addToOutput(ItemStack result) {
		ItemStack output = items.get(OUTPUT_SLOT);
		if (output.isEmpty()) {
			items.set(OUTPUT_SLOT, result);
		} else {
			output.grow(result.getCount());
		}
	}

	/**
	 * What a slot takes: anything in the input, redstone dust in the lower slot (electric items come
	 * with ic2-electric-items), nothing in the output, the three upgrades in the upgrade slots.
	 */
	public static boolean acceptsInSlot(int slot, ItemStack stack) {
		if (slot == INPUT_SLOT) {
			return true;
		}
		if (slot == LOWER_SLOT) {
			return stack.is(Items.REDSTONE);
		}
		if (slot >= FIRST_UPGRADE_SLOT && slot < SLOTS) {
			return isUpgrade(stack);
		}
		return false;
	}

	public static boolean isUpgrade(ItemStack stack) {
		return stack.is(Ic2Materials.OVERCLOCKER_UPGRADE) || stack.is(Ic2Materials.TRANSFORMER_UPGRADE)
				|| stack.is(Ic2Materials.ENERGY_STORAGE_UPGRADE);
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
		return ElectricMachineMenu.server(containerId, inventory, this);
	}

	/** The upgrades are applied before the energy: the saved energy loads whole, even above the ceiling. */
	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		buffer.upgrades(upgrades());
		buffer.setEnergy(input.getIntOr(ENERGY_TAG, 0));
		cycle.setProgress(input.getIntOr(PROGRESS_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(ENERGY_TAG, buffer.energy());
		output.putInt(PROGRESS_TAG, cycle.progress());
	}
}
