package com.goodoldtimes.redpower;

import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.base.AlloyFurnaceRule;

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
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;

/**
 * The alloy furnace over {@link AlloyFurnaceRule}: the {@link AlloyRecipe} recipes in 200 ticks,
 * burning the game's fuels. Slots 0 to 8 are the inputs, 9 the fuel, 10 the output. Automation
 * reaches the inputs through the top, the fuel through the side clockwise from the front (seen from
 * above) and the output through the opposite side. Saves {@code total_burn}, {@code burn_time},
 * {@code cook_time} and the slots in the vanilla container form; whether it is lit is the block's state.
 */
public class AlloyFurnaceBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	public static final int INPUT_SLOTS = 9;
	public static final int FUEL_SLOT = 9;
	public static final int OUTPUT_SLOT = 10;
	public static final int SLOTS = 11;
	private static final int MAX_STACK_SIZE = 64;
	private static final String TOTAL_BURN_TAG = "total_burn";
	private static final String BURN_TIME_TAG = "burn_time";
	private static final String COOK_TIME_TAG = "cook_time";
	/** The screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	private static final int[] INPUTS = {0, 1, 2, 3, 4, 5, 6, 7, 8};
	private static final int[] FUEL = {FUEL_SLOT};
	private static final int[] OUTPUT = {OUTPUT_SLOT};
	private static final int[] NONE = {};

	private final AlloyFurnaceRule rule = new AlloyFurnaceRule();
	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	/** The last recipe search, not saved; {@code null} before the first one. */
	private @Nullable Search lastSearch;

	public AlloyFurnaceBlockEntity(BlockPos pos, BlockState state) {
		super(RedPowerAlloy.ALLOY_FURNACE_ENTITY, pos, state);
	}

	public AlloyFurnaceRule rule() {
		return rule;
	}

	void serverTick(ServerLevel level) {
		int burnTime = rule.burnTime();
		int cookTime = rule.cookTime();
		rule.tick(new Host(level));
		BlockState state = getBlockState();
		if (state.getValue(AlloyFurnaceBlock.LIT) != rule.active()) {
			level.setBlock(worldPosition, state.setValue(AlloyFurnaceBlock.LIT, rule.active()), Block.UPDATE_ALL);
		}
		if (rule.burnTime() != burnTime || rule.cookTime() != cookTime) {
			setChanged();
		}
	}

	/**
	 * What a search of the recipes found.
	 *
	 * @param recipes the recipes searched; a reload of the data makes new ones
	 * @param inputs  copies of the input slots, so that a stack changed in its slot no longer matches them
	 * @param found   the recipe, empty when none matches
	 */
	private record Search(RecipeManager recipes, List<ItemStack> inputs, Optional<RecipeHolder<AlloyRecipe>> found) {
		private boolean answers(ServerLevel level, AlloyRecipe.Input input) {
			return recipes == level.recipeAccess() && ItemStack.listMatches(inputs, input.stacks());
		}
	}

	/** The slots and the recipes the rule works on, for one tick. */
	private final class Host implements AlloyFurnaceRule.Host {
		private final ServerLevel level;

		private Host(ServerLevel level) {
			this.level = level;
		}

		@Override
		public boolean canSmelt() {
			AlloyRecipe.Input input = input();
			return findRecipe(level, input).filter(recipe -> fits(recipe.value().assemble(input))).isPresent();
		}

		@Override
		public int takeFuel() {
			ItemStack fuel = items.get(FUEL_SLOT);
			int ticks = burnTicks(level, fuel);
			if (ticks <= 0) {
				return 0;
			}
			ItemStackTemplate remainder = fuel.getCraftingRemainder();
			fuel.shrink(1);
			if (fuel.isEmpty()) {
				items.set(FUEL_SLOT, remainder == null ? ItemStack.EMPTY : remainder.create());
			}
			setChanged();
			return ticks;
		}

		@Override
		public void smelt() {
			AlloyRecipe.Input input = input();
			RecipeHolder<AlloyRecipe> recipe = findRecipe(level, input).orElse(null);
			if (recipe == null) {
				return;
			}
			ItemStack result = recipe.value().assemble(input);
			List<ItemStack> left = recipe.value().consume(input);
			for (int slot = 0; slot < INPUT_SLOTS; slot++) {
				items.set(slot, left.get(slot));
			}
			ItemStack output = items.get(OUTPUT_SLOT);
			if (output.isEmpty()) {
				items.set(OUTPUT_SLOT, result);
			} else {
				output.grow(result.getCount());
			}
			setChanged();
		}
	}

	private AlloyRecipe.Input input() {
		return new AlloyRecipe.Input(items.subList(0, INPUT_SLOTS));
	}

	/** {@link AlloyRecipe#find}, searched again only when the inputs or the recipes are not those of the last search. */
	private Optional<RecipeHolder<AlloyRecipe>> findRecipe(ServerLevel level, AlloyRecipe.Input input) {
		if (lastSearch == null || !lastSearch.answers(level, input)) {
			List<ItemStack> inputs = input.stacks().stream().map(ItemStack::copy).toList();
			lastSearch = new Search(level.recipeAccess(), inputs, AlloyRecipe.find(level, input));
		}
		return lastSearch.found();
	}

	/** The output slot is empty, or holds the same item with room for the whole result. */
	private boolean fits(ItemStack result) {
		ItemStack output = items.get(OUTPUT_SLOT);
		return output.isEmpty()
				|| ItemStack.isSameItemSameComponents(output, result) && output.getCount() + result.getCount() <= getMaxStackSize(result);
	}

	/** The burn ticks of {@code stack} in the game's furnace, resolved as it does against this block; 0 for no fuel. */
	private int burnTicks(ServerLevel level, ItemStack stack) {
		if (stack.isEmpty()) {
			return 0;
		}
		return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, getLootContext(level), 0);
	}

	@Override
	public int getMaxStackSize() {
		return MAX_STACK_SIZE;
	}

	/** Anything in the inputs and in the fuel slot, nothing in the output. */
	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot != OUTPUT_SLOT;
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		if (side == Direction.UP) {
			return INPUTS.clone();
		}
		Direction front = getBlockState().getValue(AlloyFurnaceBlock.FACING);
		if (side == front.getClockWise()) {
			return FUEL.clone();
		}
		return side == front.getCounterClockWise() ? OUTPUT.clone() : NONE;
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
		return AlloyFurnaceMenu.server(containerId, inventory, this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.restore(input.getIntOr(TOTAL_BURN_TAG, 0), input.getIntOr(BURN_TIME_TAG, 0), input.getIntOr(COOK_TIME_TAG, 0),
				getBlockState().getValue(AlloyFurnaceBlock.LIT));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(TOTAL_BURN_TAG, rule.totalBurn());
		output.putInt(BURN_TIME_TAG, rule.burnTime());
		output.putInt(COOK_TIME_TAG, rule.cookTime());
	}
}
