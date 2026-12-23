package com.goodoldtimes.advancedmachines;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.ElectricMachineBlockEntity;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Energy;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Sounds;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.MachineRecipe;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;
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
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
 * An Advanced Machines machine, one class for the three {@link AdvancedKind}s: its energy
 * ({@link AdvancedBuffer}), its spin ({@link SpinRule}) and its slots: 0 input, 1 the lower slot,
 * then the {@link AdvancedKind#outputs()} outputs, then four upgrades, then for the rotary macerator
 * the supplement. Each tick runs the spin rule over the recipes of the machine's type
 * ({@link #process(AdvancedKind)}); the rotary macerator's result also depends on its supplement
 * ({@link RotarySupplement}). A sink of the EU network on every face. Hoppers reach the input through the top,
 * the lower slot through the bottom and the outputs through the four sides; the supplement only by
 * hand. Saves {@code energy}, {@code speed}, {@code progress} and the slots in the vanilla
 * container form.
 */
public class AdvancedMachineBlockEntity extends BaseContainerBlockEntity implements EuSink, WorldlyContainer, MachineBlock.Ticking {
	public static final int INPUT_SLOT = 0;
	public static final int LOWER_SLOT = 1;
	public static final int FIRST_OUTPUT_SLOT = 2;
	public static final int UPGRADE_SLOTS = 4;
	private static final String ENERGY_TAG = "energy";
	private static final String SPEED_TAG = "speed";
	private static final String PROGRESS_TAG = "progress";
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	private static final int[] TOP = {INPUT_SLOT};
	private static final int[] BOTTOM = {LOWER_SLOT};
	private static final List<SpinRule.Event> SOUND_ORDER = List.of(SpinRule.Event.END, SpinRule.Event.INTERRUPT, SpinRule.Event.START);

	private final AdvancedKind kind;
	private final AdvancedBuffer buffer;
	private final SpinRule spin = new SpinRule();
	private final int[] sides;
	private final RecipeManager.CachedCheck<SingleRecipeInput, MachineRecipe> recipes;
	/** The macerating recipe of the rotary macerator's supplement, read apart so the input's stays cached. */
	private final RecipeManager.CachedCheck<SingleRecipeInput, MachineRecipe> supplementRecipes;
	/** The batch of the rotary macerator's supplement; not saved, as in 4.1. */
	private final RotarySupplement supplement = new RotarySupplement();
	private NonNullList<ItemStack> items;
	/** The level the current tick runs in; the rule's callbacks read it. */
	private @Nullable ServerLevel tickLevel;
	/** The operation events sent, kept only once a gametest asks for them. */
	private @Nullable List<SpinRule.Event> sentEventsForTest;

	public AdvancedMachineBlockEntity(BlockPos pos, BlockState state) {
		super(AdvancedMachines.ADVANCED_MACHINE, pos, state);
		this.kind = state.getBlock() instanceof AdvancedMachineBlock block ? block.kind() : AdvancedKind.ROTARY_MACERATOR;
		this.buffer = new AdvancedBuffer(this::explode);
		this.sides = new int[kind.outputs()];
		for (int i = 0; i < sides.length; i++) {
			sides[i] = FIRST_OUTPUT_SLOT + i;
		}
		this.items = NonNullList.withSize(slots(kind), ItemStack.EMPTY);
		this.recipes = RecipeManager.createCheck(process(kind).type());
		this.supplementRecipes = RecipeManager.createCheck(MachineRecipe.Process.MACERATING.type());
	}

	/** The recipe type a machine reads: the one of the IC2 machine it is the fast version of. */
	public static MachineRecipe.Process process(AdvancedKind kind) {
		return switch (kind) {
			case ROTARY_MACERATOR -> MachineRecipe.Process.MACERATING;
			case SINGULARITY_COMPRESSOR -> MachineRecipe.Process.COMPRESSING;
			case CENTRIFUGE_EXTRACTOR -> MachineRecipe.Process.EXTRACTING;
		};
	}

	/** First upgrade slot: right after the outputs. */
	public static int firstUpgradeSlot(AdvancedKind kind) {
		return FIRST_OUTPUT_SLOT + kind.outputs();
	}

	/** The supplement slot, after the upgrades; only the rotary macerator has it. */
	public static int supplementSlot(AdvancedKind kind) {
		return firstUpgradeSlot(kind) + UPGRADE_SLOTS;
	}

	/** Number of slots of a machine. */
	public static int slots(AdvancedKind kind) {
		return supplementSlot(kind) + (kind.hasSupplement() ? 1 : 0);
	}

	public AdvancedKind kind() {
		return kind;
	}

	public AdvancedBuffer buffer() {
		return buffer;
	}

	public SpinRule spin() {
		return spin;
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
		int first = firstUpgradeSlot(kind);
		for (int slot = first; slot < first + UPGRADE_SLOTS; slot++) {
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

	/** The upgrades are counted again first, as 4.1 did: a transformer upgrade lets a larger packet in. */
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

	/** Test only: starts the spin at {@code speed}, so a test need not spin a machine up for 7500 ticks. */
	public void setSpeedForTest(int speed) {
		spin.setSpeed(speed);
	}

	/** Test only: from now on, keeps every operation event the machine sends, in order. */
	public void recordEventsForTest() {
		sentEventsForTest = new ArrayList<>();
	}

	/** Test only: the operation events sent since {@link #recordEventsForTest()}, in order. */
	public List<SpinRule.Event> sentEventsForTest() {
		return sentEventsForTest == null ? List.of() : List.copyOf(sentEventsForTest);
	}

	/**
	 * One tick of the spin rule; the block is lit as the rule says. The upgrades are counted first,
	 * so the lower slot reads an item at the tier the transformer upgrades in the slots give now,
	 * even in a machine no packet reached yet.
	 */
	@Override
	public void serverTick(ServerLevel level) {
		tickLevel = level;
		int energy = buffer.energy();
		int speed = spin.speed();
		int progress = spin.progress();
		Upgrades upgrades = upgrades();
		buffer.upgrades(upgrades);
		SpinRule.Tick tick = spin.tick(buffer, upgrades, new Work());
		tickLevel = null;
		if (isRemoved()) {
			return;
		}
		MachineBlock.setActive(level, worldPosition, tick.active());
		operationSounds(level, tick.events());
		if (buffer.energy() != energy || spin.speed() != speed || spin.progress() != progress) {
			setChanged();
		}
	}

	/**
	 * The operation events of the tick (advanced-machines.md, § Sons), in a fixed order whatever
	 * the set's: an end or a cut first, then a start, so a machine that finishes and spins on is cut
	 * and starts again in the same tick.
	 */
	private void operationSounds(ServerLevel level, Set<SpinRule.Event> events) {
		for (SpinRule.Event event : SOUND_ORDER) {
			if (events.contains(event)) {
				Ic2Sounds.operation(level, worldPosition, switch (event) {
					case START -> Ic2Sounds.OPERATION_START;
					case END -> Ic2Sounds.OPERATION_END;
					case INTERRUPT -> Ic2Sounds.OPERATION_INTERRUPT;
				});
				if (sentEventsForTest != null) {
					sentEventsForTest.add(event);
				}
			}
		}
	}

	/** Operation events reach the clients and, there, the operation sound. */
	@Override
	public boolean triggerEvent(int id, int value) {
		if (level != null && Ic2Sounds.operationEvent(level, worldPosition, id, value)) {
			return true;
		}
		return super.triggerEvent(id, value);
	}

	/** The world side of the spin rule, for one tick. */
	private final class Work implements SpinRule.Machine {
		@Override
		public boolean canOperate() {
			return tickLevel != null && operation(tickLevel) != null;
		}

		@Override
		public boolean redstone() {
			return tickLevel != null && tickLevel.hasNeighborSignal(worldPosition);
		}

		@Override
		public void feed() {
			if (kind.readsLowerSlot() && feedFromLowerSlot()) {
				setChanged();
			}
		}

		@Override
		public void finish() {
			if (tickLevel == null) {
				return;
			}
			Operation operation = operation(tickLevel);
			if (operation == null) {
				return;
			}
			MachineBlock.consume(tickLevel, worldPosition, items, INPUT_SLOT, operation.count());
			int placed = place(operation.result());
			if (kind.hasSupplement()) {
				for (int i = 0; i < placed; i++) {
					ItemStack stack = items.get(supplementSlot(kind));
					if (supplement.placed(!stack.isEmpty())) {
						stack.shrink(1);
					}
				}
			}
			setChanged();
		}
	}

	/** Placements left in the supplement's batch; 0 with no batch. */
	public int supplementBatchLeft() {
		return supplement.left();
	}

	/**
	 * The player clicked the rotary macerator's supplement slot: with a batch going, the supplement
	 * loses one item and the batch ends.
	 */
	public void supplementClicked() {
		if (!kind.hasSupplement()) {
			return;
		}
		ItemStack stack = items.get(supplementSlot(kind));
		if (supplement.slotClicked(!stack.isEmpty())) {
			stack.shrink(1);
			setChanged();
		}
	}

	/**
	 * The lower slot, as 4.1 read it: a providing electric item is discharged by up to the room left
	 * under the ceiling, at the tier the transformer upgrades give; redstone dust adds a whole ceiling
	 * and a single-use battery 1000, each spent.
	 *
	 * @return whether energy was added
	 */
	private boolean feedFromLowerSlot() {
		ItemStack lower = items.get(LOWER_SLOT);
		if (lower.isEmpty()) {
			return false;
		}
		if (Ic2Electric.provides(lower)) {
			int gain = Ic2Electric.discharge(lower, buffer.room(), buffer.itemTier(), false, false);
			buffer.addDischarged(gain);
			return gain > 0;
		}
		if (lower.is(Items.REDSTONE)) {
			buffer.addRedstone();
			lower.shrink(1);
			return true;
		}
		if (lower.is(Ic2ElectricItems.SINGLE_USE_BATTERY)) {
			buffer.addSingleUseBattery();
			lower.shrink(1);
			return true;
		}
		return false;
	}

	/** One operation: how many of the input it takes and what it makes. */
	private record Operation(int count, ItemStack result) {
	}

	/**
	 * The operation the input allows now: a recipe of the machine's type that the input matches with
	 * at least its count, and outputs with room for all of the result; null otherwise.
	 */
	private @Nullable Operation operation(ServerLevel level) {
		ItemStack input = items.get(INPUT_SLOT);
		if (input.isEmpty()) {
			return null;
		}
		SingleRecipeInput recipeInput = new SingleRecipeInput(input);
		RecipeHolder<MachineRecipe> recipe = recipes.getRecipeFor(recipeInput, level).orElse(null);
		if (recipe == null) {
			return null;
		}
		ItemStack result = recipe.value().assemble(recipeInput);
		if (kind.hasSupplement()) {
			result = supplemented(level, result);
		}
		if (result.isEmpty() || room(result) < result.getCount()) {
			return null;
		}
		return new Operation(recipe.value().count(), result);
	}

	/**
	 * The rotary macerator's result, given its normal macerating result and the supplement: the
	 * normal one, a special one of the pair (which starts a batch when none is going), or nothing
	 * while a batch goes on with a supplement that no longer pairs.
	 */
	private ItemStack supplemented(ServerLevel level, ItemStack normal) {
		RotarySupplement.Result result = supplement.result(normal(normal), supplementOf(level, items.get(supplementSlot(kind))));
		return switch (result) {
			case NORMAL -> normal;
			case NONE -> ItemStack.EMPTY;
			case REFINED_IRON_DUST -> special(AdvancedMachines.REFINED_IRON_DUST, result, normal);
			case BRONZE_DUST -> special(Ic2Materials.BRONZE_DUST, result, normal);
			case HYDRATED_COAL_DUST -> special(Ic2Materials.HYDRATED_COAL_DUST, result, normal);
		};
	}

	private static ItemStack special(Item item, RotarySupplement.Result result, ItemStack normal) {
		return new ItemStack(item, result.count(normal.getCount()));
	}

	/** The normal result, as far as the supplement cares. */
	private static RotarySupplement.Normal normal(ItemStack result) {
		if (result.is(Ic2Materials.IRON_DUST)) {
			return RotarySupplement.Normal.IRON_DUST;
		}
		if (result.is(Ic2Materials.COPPER_DUST)) {
			return RotarySupplement.Normal.COPPER_DUST;
		}
		if (result.is(Ic2Materials.COAL_DUST)) {
			return RotarySupplement.Normal.COAL_DUST;
		}
		return RotarySupplement.Normal.OTHER;
	}

	/** The supplement slot, as far as the pairs care; null when empty. */
	private RotarySupplement.@Nullable Supplement supplementOf(ServerLevel level, ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		if (stack.is(ItemTags.COALS)) {
			return RotarySupplement.Supplement.COAL;
		}
		if (stack.is(Ic2Materials.WATER_CELL)) {
			return RotarySupplement.Supplement.WATER_CELL;
		}
		SingleRecipeInput input = new SingleRecipeInput(stack);
		RecipeHolder<MachineRecipe> recipe = supplementRecipes.getRecipeFor(input, level).orElse(null);
		if (recipe != null && recipe.value().assemble(input).is(Ic2Materials.TIN_DUST)) {
			return RotarySupplement.Supplement.TIN_DUST_SOURCE;
		}
		return RotarySupplement.Supplement.OTHER;
	}

	/** How many of {@code result} the outputs take together: a full stack in an empty one, the free room in one holding the same item. */
	private int room(ItemStack result) {
		int room = 0;
		for (int slot : sides) {
			ItemStack output = items.get(slot);
			if (output.isEmpty()) {
				room += result.getMaxStackSize();
			} else if (ItemStack.isSameItemSameComponents(output, result)) {
				room += Math.max(0, output.getMaxStackSize() - output.getCount());
			}
		}
		return room;
	}

	/**
	 * Places {@code result} in the outputs in order, each taking what it can, the rest going on.
	 *
	 * @return the number of output slots that received items
	 */
	private int place(ItemStack result) {
		int placed = 0;
		for (int slot : sides) {
			if (result.isEmpty()) {
				break;
			}
			ItemStack output = items.get(slot);
			if (output.isEmpty()) {
				items.set(slot, result.split(result.getMaxStackSize()));
				placed++;
			} else if (ItemStack.isSameItemSameComponents(output, result) && output.getCount() < output.getMaxStackSize()) {
				int moved = Math.min(result.getCount(), output.getMaxStackSize() - output.getCount());
				output.grow(moved);
				result.shrink(moved);
				placed++;
			}
		}
		return placed;
	}

	/**
	 * What a slot of {@code kind} takes: anything in the input and the supplement; in the lower slot
	 * what an IC2 machine's lower slot takes, and nothing in the rotary macerator's, which is never
	 * read; nothing in the outputs; the three upgrades in the upgrade slots.
	 */
	public static boolean acceptsInSlot(AdvancedKind kind, int slot, ItemStack stack) {
		if (slot == INPUT_SLOT) {
			return true;
		}
		if (slot == LOWER_SLOT) {
			return kind.readsLowerSlot() && ElectricMachineBlockEntity.takesInLowerSlot(stack, Integer.MAX_VALUE);
		}
		int firstUpgrade = firstUpgradeSlot(kind);
		if (slot >= firstUpgrade && slot < firstUpgrade + UPGRADE_SLOTS) {
			return ElectricMachineBlockEntity.isUpgrade(stack);
		}
		return kind.hasSupplement() && slot == supplementSlot(kind);
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return acceptsInSlot(kind, slot, stack);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return switch (side) {
			case UP -> TOP.clone();
			case DOWN -> BOTTOM.clone();
			default -> sides.clone();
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
		return items.size();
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
		return AdvancedMachineMenu.server(containerId, inventory, this);
	}

	/** The upgrades are applied before the energy: the saved energy loads whole, even above the ceiling. */
	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(slots(kind), ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		buffer.upgrades(upgrades());
		buffer.setEnergy(input.getIntOr(ENERGY_TAG, 0));
		spin.setSpeed(input.getIntOr(SPEED_TAG, 0));
		spin.setProgress(input.getIntOr(PROGRESS_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(ENERGY_TAG, buffer.energy());
		output.putInt(SPEED_TAG, spin.speed());
		output.putInt(PROGRESS_TAG, spin.progress());
	}
}
