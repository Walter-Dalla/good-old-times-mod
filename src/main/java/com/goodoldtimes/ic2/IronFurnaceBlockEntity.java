package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.machine.IronFurnaceRule;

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
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;

/**
 * The iron furnace over {@link IronFurnaceRule}: the game's smelting recipes in 160 ticks, burning
 * the game's fuels, no EU. Three slots: 0 input, 1 fuel, 2 output; hoppers reach the input through
 * the top, the fuel through the bottom and the output through the four sides. Saves {@code fuel},
 * {@code max_fuel}, {@code progress} and the slots in the vanilla container form.
 */
public class IronFurnaceBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, MachineBlock.Ticking {
	public static final int INPUT_SLOT = 0;
	public static final int FUEL_SLOT = 1;
	public static final int OUTPUT_SLOT = 2;
	public static final int SLOTS = 3;
	private static final String FUEL_TAG = "fuel";
	private static final String MAX_FUEL_TAG = "max_fuel";
	private static final String PROGRESS_TAG = "progress";
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	private static final int[] TOP = {INPUT_SLOT};
	private static final int[] BOTTOM = {FUEL_SLOT};
	private static final int[] SIDES = {OUTPUT_SLOT};

	private final IronFurnaceRule rule = new IronFurnaceRule();
	private final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> smelting = RecipeManager.createCheck(RecipeType.SMELTING);
	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

	public IronFurnaceBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Machines.IRON_FURNACE_ENTITY, pos, state);
	}

	public IronFurnaceRule rule() {
		return rule;
	}

	@Override
	public void serverTick(ServerLevel level) {
		int fuel = rule.fuel();
		int progress = rule.progress();
		boolean wasBurning = getBlockState().getValue(MachineBlock.ACTIVE);
		boolean burning = rule.tick(() -> hasWork(level), () -> nextFuel(level), () -> operate(level));
		if (burning != wasBurning) {
			MachineBlock.setActive(level, worldPosition, burning);
		}
		if (rule.fuel() != fuel || rule.progress() != progress) {
			setChanged();
		}
	}

	/**
	 * The burn ticks of {@code stack} in the game's furnace, 0 for no fuel. The game reads them from
	 * the item's {@link DataComponents#COOKING_FUEL} component, a {@link ResolvableInt} resolved
	 * against the container's loot context (block state, block entity, origin, container), as
	 * {@code AbstractFurnaceBlockEntity.getBurnDuration} does; this furnace gives the same context.
	 */
	int burnTicks(ServerLevel level, ItemStack stack) {
		if (stack.isEmpty()) {
			return 0;
		}
		return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, getLootContext(level), 0);
	}

	/**
	 * Takes one fuel item: a lava bucket counts {@link IronFurnaceRule#LAVA_BUCKET_FUEL} and leaves
	 * the bucket; any other fuel counts the game's burn time, and an item with a crafting remainder
	 * leaves the remainder.
	 *
	 * @return the burn ticks, 0 when the fuel slot holds no fuel
	 */
	private int nextFuel(ServerLevel level) {
		ItemStack stack = items.get(FUEL_SLOT);
		if (stack.is(Items.LAVA_BUCKET)) {
			items.set(FUEL_SLOT, new ItemStack(Items.BUCKET));
			setChanged();
			return IronFurnaceRule.LAVA_BUCKET_FUEL;
		}
		int ticks = burnTicks(level, stack);
		if (ticks > 0) {
			takeOne(FUEL_SLOT, stack);
			setChanged();
		}
		return ticks;
	}

	/** One item leaves the slot; an item with a crafting remainder becomes the remainder, as in 1.2.5. */
	private void takeOne(int slot, ItemStack stack) {
		ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
		if (remainder != null) {
			items.set(slot, remainder.create());
		} else {
			stack.shrink(1);
		}
	}

	/** The smelting result of the input, empty when it has none. */
	private ItemStack result(ServerLevel level, ItemStack input) {
		if (input.isEmpty()) {
			return ItemStack.EMPTY;
		}
		SingleRecipeInput recipeInput = new SingleRecipeInput(input);
		RecipeHolder<SmeltingRecipe> recipe = smelting.getRecipeFor(recipeInput, level).orElse(null);
		return recipe == null ? ItemStack.EMPTY : recipe.value().assemble(recipeInput);
	}

	/** There is an input with a smelting result and the output has room for it. */
	private boolean hasWork(ServerLevel level) {
		ItemStack result = result(level, items.get(INPUT_SLOT));
		if (result.isEmpty()) {
			return false;
		}
		ItemStack output = items.get(OUTPUT_SLOT);
		return output.isEmpty()
				|| ItemStack.isSameItemSameComponents(output, result) && output.getCount() + result.getCount() <= output.getMaxStackSize();
	}

	/** One input item becomes its result; no experience, as in 1.2.5. */
	private void operate(ServerLevel level) {
		if (!hasWork(level)) {
			return;
		}
		ItemStack input = items.get(INPUT_SLOT);
		ItemStack result = result(level, input);
		takeOne(INPUT_SLOT, input);
		ItemStack output = items.get(OUTPUT_SLOT);
		if (output.isEmpty()) {
			items.set(OUTPUT_SLOT, result);
		} else {
			output.grow(result.getCount());
		}
		setChanged();
	}

	/** Anything in the input and the fuel slot (as in 1.2.5), nothing in the output. */
	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot != OUTPUT_SLOT;
	}

	/** Whether shift-click sends {@code stack} to the fuel slot: a lava bucket or an item the game burns. */
	public static boolean isFuel(ItemStack stack) {
		return stack.is(Items.LAVA_BUCKET) || stack.has(DataComponents.COOKING_FUEL);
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
		return IronFurnaceMenu.server(containerId, inventory, this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.setFuel(input.getIntOr(FUEL_TAG, 0));
		rule.setMaxFuel(input.getIntOr(MAX_FUEL_TAG, 0));
		rule.setProgress(input.getIntOr(PROGRESS_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(FUEL_TAG, rule.fuel());
		output.putInt(MAX_FUEL_TAG, rule.maxFuel());
		output.putInt(PROGRESS_TAG, rule.progress());
	}
}
