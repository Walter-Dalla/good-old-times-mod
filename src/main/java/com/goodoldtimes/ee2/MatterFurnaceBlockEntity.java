package com.goodoldtimes.ee2;

import java.util.Set;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.energy.EmcNode;
import com.goodoldtimes.ee2.energy.TimeFactor;
import com.goodoldtimes.ee2.machine.FurnaceLevel;
import com.goodoldtimes.ee2.machine.FurnaceRule;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A matter furnace of either level: {@link FurnaceRule} over its slots, with the game's smelting recipes, the fuel table
 * of the rule and the chest beside it. Saves the items, {@code BurnTime}, {@code CookTime} and {@code FuelTime}, the time
 * of the last fuel, by which the screen draws the flame.
 */
public class MatterFurnaceBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, ExtendedMenuProvider<FurnaceLevel>, EmcNode {
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	private static final int FUEL_SLOT = 0;
	private static final String BURN_TIME_TAG = "BurnTime";
	private static final String COOK_TIME_TAG = "CookTime";
	private static final String FUEL_TIME_TAG = "FuelTime";
	/** Where a chest is looked for; the first one found takes the products or nobody does. */
	private static final Direction[] CHEST_SIDES = {Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};
	/** The wooden blocks of the original's table that no tag of {@link #isWood} holds. */
	private static final Set<String> WOODEN = Set.of("minecraft:note_block", "minecraft:bookshelf", "minecraft:chest",
			"minecraft:crafting_table", "minecraft:jukebox", "minecraft:brown_mushroom_block", "minecraft:red_mushroom_block",
			"good-old-times:scaffold", "good-old-times:auto_workbench", "good-old-times:blueprint_library");

	private final FurnaceLevel furnaceLevel;
	private final int[] allSlots;
	private final Slots slots = new Slots();
	private final FurnaceRule<ItemStack> rule;
	private final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> smelting = RecipeManager.createCheck(RecipeType.SMELTING);
	private NonNullList<ItemStack> items;
	/** Read on the server only: the arrow of the red matter furnace may move stacks. */
	private final ContainerData data = new ContainerData() {
		@Override
		public int get(int index) {
			return switch (index) {
				case MatterFurnaceMenu.ARROW -> arrow();
				// More than the whole flame, when a relay feeds the fire, shows nothing more in the original either.
				case MatterFurnaceMenu.FLAME -> Math.min(rule.flame(MatterFurnaceMenu.FLAME_FULL), MatterFurnaceMenu.FLAME_FULL);
				default -> rule.isBurning() ? 1 : 0;
			};
		}

		@Override
		public void set(int index, int value) {
		}

		@Override
		public int getCount() {
			return MatterFurnaceMenu.DATA_COUNT;
		}
	};

	public MatterFurnaceBlockEntity(BlockPos pos, BlockState state) {
		super(Ee2Machines.MATTER_FURNACE_BLOCK_ENTITY, pos, state);
		furnaceLevel = ((MatterFurnaceBlock) state.getBlock()).furnaceLevel();
		allSlots = IntStream.range(0, furnaceLevel.slots()).toArray();
		rule = new FurnaceRule<>(furnaceLevel, slots);
		items = NonNullList.withSize(furnaceLevel.slots(), ItemStack.EMPTY);
	}

	static void serverTick(Level level, BlockPos pos, BlockState state, MatterFurnaceBlockEntity furnace) {
		if (level instanceof ServerLevel server) {
			furnace.work(TimeFactor.of(server));
			boolean burning = furnace.rule.isBurning();
			if (state.getValue(MatterFurnaceBlock.LIT) != burning) {
				level.setBlock(pos, state.setValue(MatterFurnaceBlock.LIT, burning), Block.UPDATE_CLIENTS);
			}
		}
	}

	/** One tick of work, without the light; {@code pace} as {@link TimeFactor#of} gives it. */
	public void work(float pace) {
		int burnTime = rule.burnTime();
		int cookTime = rule.cookTime();
		rule.tick(pace);
		if (slots.takeChanged() || rule.burnTime() != burnTime || rule.cookTime() != cookTime) {
			setChanged();
		}
	}

	@Override
	public boolean receive(int scaled, boolean commit) {
		boolean taken = rule.receive(scaled, !commit);
		if (slots.takeChanged() || taken && commit) {
			setChanged();
		}
		return taken;
	}

	/** Ticks of fire left. */
	public int burnTime() {
		return rule.burnTime();
	}

	public FurnaceLevel furnaceLevel() {
		return furnaceLevel;
	}

	private int arrow() {
		int arrow = Math.min(rule.arrow(MatterFurnaceMenu.ARROW_FULL), MatterFurnaceMenu.ARROW_FULL);
		if (slots.takeChanged()) {
			setChanged();
		}
		return arrow;
	}

	private ItemStack result(ItemStack input) {
		if (!(level instanceof ServerLevel server)) {
			return ItemStack.EMPTY;
		}
		SingleRecipeInput recipeInput = new SingleRecipeInput(input);
		RecipeHolder<SmeltingRecipe> recipe = smelting.getRecipeFor(recipeInput, server).orElse(null);
		return recipe == null ? ItemStack.EMPTY : recipe.value().assemble(recipeInput);
	}

	private static int fuelTime(ItemStack stack) {
		return FurnaceRule.fuelTime(id(stack), isWood(stack), stack.is(ItemTags.SAPLINGS));
	}

	private static boolean isWood(ItemStack stack) {
		return WOODEN.contains(id(stack)) || !stack.is(ItemTags.NON_FLAMMABLE_WOOD)
				&& (stack.is(ItemTags.PLANKS) || stack.is(ItemTags.LOGS) || stack.is(ItemTags.WOODEN_STAIRS) || stack.is(ItemTags.WOODEN_FENCES)
						|| stack.is(ItemTags.FENCE_GATES) || stack.is(ItemTags.WOODEN_TRAPDOORS) || stack.is(ItemTags.WOODEN_PRESSURE_PLATES));
	}

	private static String id(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	private static boolean isStar(ItemStack stack) {
		return stack.getItem() instanceof KleinStarItem;
	}

	/** Whether it burns here; nothing is spent. The dark matter furnace asks nothing of a star, the red one what it lights the fire with. */
	public static boolean isFuel(FurnaceLevel level, ItemStack stack) {
		return isStar(stack) ? level == FurnaceLevel.DARK_MATTER || KleinStarItem.points(stack) >= FurnaceRule.KLEIN_COST : fuelTime(stack) > 0;
	}

	/** Puts the whole stack in the first chest found, over an equal stack or in an empty slot, or nothing of it. */
	private boolean pushToChest(ItemStack stack) {
		Container chest = chest();
		if (chest == null) {
			return false;
		}
		for (int slot = 0; slot < chest.getContainerSize(); slot++) {
			ItemStack held = chest.getItem(slot);
			if (ItemStack.isSameItemSameComponents(held, stack) && held.getCount() + stack.getCount() <= held.getMaxStackSize()) {
				chest.setItem(slot, held.copyWithCount(held.getCount() + stack.getCount()));
				return true;
			}
		}
		for (int slot = 0; slot < chest.getContainerSize(); slot++) {
			if (chest.getItem(slot).isEmpty()) {
				chest.setItem(slot, stack.copy());
				// The outputs fill up to 64 whatever the item: the chest would cut a stack of an item that stacks to 16.
				chest.getItem(slot).setCount(stack.getCount());
				return true;
			}
		}
		return false;
	}

	private @Nullable Container chest() {
		for (Direction side : CHEST_SIDES) {
			BlockPos pos = worldPosition.relative(side);
			BlockEntity neighbour = level != null && level.hasChunkAt(pos) ? level.getBlockEntity(pos) : null;
			if (neighbour instanceof ChestBlockEntity || neighbour instanceof AlchemicalChestBlockEntity) {
				return (Container) neighbour;
			}
		}
		return null;
	}

	// Pipes and hoppers: the kind of item chooses the slot, whatever the face.

	@Override
	public int[] getSlotsForFace(Direction side) {
		return allSlots;
	}

	/** Fuel goes to its slot, but logs and what else smelts to the inputs; the rest stays out. */
	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		if (isFuel(furnaceLevel, stack) && !stack.is(ItemTags.LOGS)) {
			return slot == FUEL_SLOT;
		}
		return slot >= furnaceLevel.firstInput() && slot <= furnaceLevel.lastInput() && !result(stack).isEmpty();
	}

	/**
	 * Only the products leave. Through the top of the dark matter furnace a Klein star in the fuel slot goes first, and
	 * without any fuel nothing leaves there, as in the original.
	 */
	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		if (furnaceLevel == FurnaceLevel.DARK_MATTER && side == Direction.UP) {
			ItemStack fuel = items.get(FUEL_SLOT);
			if (fuel.isEmpty() || isStar(fuel)) {
				return slot == FUEL_SLOT;
			}
		}
		return slot >= furnaceLevel.firstOutput();
	}

	@Override
	public int getContainerSize() {
		return furnaceLevel.slots();
	}

	@Override
	public int getMaxStackSize() {
		return 64;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("container.good-old-times."
				+ (furnaceLevel == FurnaceLevel.RED_MATTER ? "red_matter_furnace" : "dark_matter_furnace"));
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
		return new MatterFurnaceMenu(containerId, inventory, this, data, furnaceLevel);
	}

	@Override
	public FurnaceLevel getScreenOpeningData(ServerPlayer player) {
		return furnaceLevel;
	}

	@Override
	public boolean stillValid(Player player) {
		return level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= MAX_USE_DISTANCE_SQR;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(furnaceLevel.slots(), ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.load(input.getIntOr(BURN_TIME_TAG, 0), input.getIntOr(FUEL_TIME_TAG, 0), input.getIntOr(COOK_TIME_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(BURN_TIME_TAG, rule.burnTime());
		output.putInt(COOK_TIME_TAG, rule.cookTime());
		output.putInt(FUEL_TIME_TAG, rule.fuelTime());
	}

	private final class Slots extends Ee2Machines.StackSlots implements FurnaceRule.Furnace<ItemStack> {
		Slots() {
			super(() -> items);
		}

		@Override
		public @Nullable ItemStack result(ItemStack input) {
			ItemStack result = MatterFurnaceBlockEntity.this.result(input);
			return result.isEmpty() ? null : result;
		}

		@Override
		public boolean isOre(ItemStack input) {
			return input.is(ConventionalItemTags.ORES) || input.is(ConventionalItemTags.RAW_MATERIALS);
		}

		@Override
		public @Nullable ItemStack remainder(ItemStack stack) {
			ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
			return remainder == null ? null : remainder.create();
		}

		@Override
		public boolean isKleinStar(ItemStack stack) {
			return isStar(stack);
		}

		@Override
		public boolean payKlein(int emc) {
			ItemStack star = items.get(FUEL_SLOT);
			long points = KleinStarItem.points(star);
			if (points < emc) {
				return false;
			}
			ItemStack paid = star.copy();
			KleinStarItem.setPoints(paid, points - emc);
			set(FUEL_SLOT, paid);
			return true;
		}

		@Override
		public int fuelTime(ItemStack stack) {
			return MatterFurnaceBlockEntity.fuelTime(stack);
		}

		@Override
		public boolean push(ItemStack stack) {
			return pushToChest(stack);
		}

		@Override
		public boolean coin() {
			return level != null && level.getRandom().nextBoolean();
		}
	}
}
