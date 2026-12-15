package com.goodoldtimes.forestry;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import com.goodoldtimes.forestry.factory.CarpenterRule;
import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The carpenter in the world: the slots, the recipes, the neighbours and the pipes of its
 * {@link CarpenterRule}. Pipes fill its tank with any liquid, one at a time, and never drain it.
 * Automation fills the box slot from above and below, only tops up the grid from the sides, and
 * takes the product from any face.
 * <p>
 * Besides what every machine saves, named as in the original: {@code PackageTime},
 * {@code PackageTotalTime}, and {@code CurrentProduct} and {@code PendingProduct} (an id and a
 * count, absent when there is none).
 */
public class CarpenterBlockEntity extends FactoryMachineBlockEntity {
	private static final String CRAFT_TIME_TAG = "PackageTime";
	private static final String TOTAL_TIME_TAG = "PackageTotalTime";
	private static final String CURRENT_PRODUCT_TAG = "CurrentProduct";
	private static final String PENDING_PRODUCT_TAG = "PendingProduct";
	private static final Codec<CarpenterRule.Product> PRODUCT_CODEC = ForestryWorkshop.productCodec(CarpenterRule.Product::item,
			CarpenterRule.Product::count, CarpenterRule.Product::new);

	/** The sides whose inventories restock the grid, in the order they are asked. */
	private static final List<Direction> RESTOCK_SIDES = List.of(Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH);

	private final CarpenterRule rule = new CarpenterRule(new Host());

	public CarpenterBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryWorkshop.CARPENTER_ENTITY, pos, state, CarpenterRule.SLOTS, new MjBuffer(CarpenterRule.MIN_ENERGY,
				CarpenterRule.MAX_ENERGY, CarpenterRule.ACTIVATION_ENERGY, CarpenterRule.ENERGY_CAPACITY));
	}

	/** The rule's slots, recipes and neighbours. */
	private final class Host extends Slots implements CarpenterRule.Host {
		@Override
		public void add(int slot, String item, int count) {
			put(slot, item, count);
		}

		@Override
		public @Nullable String fluidIn(String item) {
			return fluidOf(item);
		}

		@Override
		public CarpenterRule.@Nullable Recipe recipe() {
			return matchingRecipe();
		}

		@Override
		public boolean isRecipeFluid(String fluid) {
			return ForestryRecipes.isCarpenterFluid(level, fluid);
		}

		/** Another machine (what takes MJ) is no source, as in the original; nor does a stack grow past its limit. */
		@Override
		public void pullFromNeighbours(int slot) {
			Level world = Objects.requireNonNull(level);
			ItemStack stack = getItem(slot);
			if (stack.getCount() >= stack.getMaxStackSize()) {
				return;
			}
			ItemVariant wanted = ItemVariant.of(stack);
			for (Direction side : RESTOCK_SIDES) {
				BlockPos neighbour = worldPosition.relative(side);
				if (BuildCraftEnergy.MJ.find(world, neighbour, null) != null) {
					continue;
				}
				Storage<ItemVariant> storage = ItemStorage.SIDED.find(world, neighbour, side.getOpposite());
				if (storage == null) {
					continue;
				}
				try (Transaction transaction = Transaction.openOuter()) {
					if (storage.extract(wanted, 1, transaction) == 1) {
						transaction.commit();
						stack.grow(1);
						setChanged();
						return;
					}
				}
			}
		}
	}

	/** The rule (gametests and the menu read it). */
	public CarpenterRule rule() {
		return rule;
	}

	/** The first recipe, by id, that the grid and the box both match, or null. */
	private CarpenterRule.@Nullable Recipe matchingRecipe() {
		return ForestryRecipes.carpenter(level, getItems().subList(0, CarpenterRule.GRID_SLOTS), getItem(CarpenterRule.BOX_SLOT));
	}

	/** What one craft of the grid and the box gives now, or the empty stack. */
	ItemStack displayedProduct() {
		CarpenterRule.Recipe recipe = matchingRecipe();
		return recipe == null ? ItemStack.EMPTY : stackOf(recipe.product().item(), recipe.product().count());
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
		return Objects.hash(rule.craftTime(), rule.totalTime(), rule.currentProduct(), rule.pendingProduct());
	}

	@Override
	public Tank resourceTank() {
		return rule.tank();
	}

	@Override
	protected int fillResource(String fluid, int units, boolean doFill) {
		return rule.tank().fill(fluid, units, doFill);
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return rule.canInsert(slot, idOf(stack), side != null && side.getAxis().isVertical());
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return rule.canExtract(slot);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		rule.restore(input.getIntOr(CRAFT_TIME_TAG, 0), input.getIntOr(TOTAL_TIME_TAG, 0),
				input.read(CURRENT_PRODUCT_TAG, PRODUCT_CODEC).orElse(null), input.read(PENDING_PRODUCT_TAG, PRODUCT_CODEC).orElse(null));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(CRAFT_TIME_TAG, rule.craftTime());
		output.putInt(TOTAL_TIME_TAG, rule.totalTime());
		output.storeNullable(CURRENT_PRODUCT_TAG, PRODUCT_CODEC, rule.currentProduct());
		output.storeNullable(PENDING_PRODUCT_TAG, PRODUCT_CODEC, rule.pendingProduct());
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return CarpenterMenu.server(containerId, inventory, this);
	}
}
