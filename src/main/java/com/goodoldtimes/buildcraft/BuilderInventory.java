package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.builders.BlueprintBuild;
import com.goodoldtimes.buildcraft.builders.BlueprintBuild.ItemCount;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The materials a builder reaches, as {@link BlueprintBuild} sees them: the builder's own slots
 * (its template slot gives nothing), then the container of each neighbour in the order down, up,
 * north, south, west, east, one after the other as a single row of slots. A chest counts with the
 * chest joined to it. A neighbour that is itself a builder gives nothing from its template slot;
 * every slot of any other container gives materials. A neighbour whose chunk is not loaded is left
 * out. Built anew for each step of the builder, as the original's surrounding inventory.
 */
public final class BuilderInventory implements BlueprintBuild.Inventory {
	/** The neighbours asked, in order. */
	static final Direction[] NEIGHBOURS = { Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST };

	private record Part(Container container, boolean builder) {
	}

	private final List<Part> parts = new ArrayList<>();
	private final Map<ItemCount, ItemStack> taken;
	private int size;

	/**
	 * The builder's slots and its neighbours'. {@code taken} receives each stack {@link #remove}
	 * hands out, by the count it returned (compared by identity), so the robot can use the real stack.
	 */
	public BuilderInventory(BuilderBlockEntity builder, Level level, BlockPos pos, Map<ItemCount, ItemStack> taken) {
		this.taken = taken;
		add(builder, true);
		for (Direction direction : NEIGHBOURS) {
			BlockPos at = pos.relative(direction);
			if (!level.isLoaded(at)) {
				continue;
			}
			Container container = container(level, at);
			if (container != null) {
				add(container, container instanceof BuilderBlockEntity);
			}
		}
	}

	private void add(Container container, boolean builder) {
		parts.add(new Part(container, builder));
		size += container.getContainerSize();
	}

	/** The container at {@code at}: a chest with the one joined to it, any other container block entity as it is. */
	private static @Nullable Container container(Level level, BlockPos at) {
		BlockEntity blockEntity = level.getBlockEntity(at);
		if (!(blockEntity instanceof Container container)) {
			return null;
		}
		BlockState state = level.getBlockState(at);
		if (state.getBlock() instanceof ChestBlock chest) {
			Container joined = ChestBlock.getContainer(chest, state, level, at, true);
			return joined != null ? joined : container;
		}
		return container;
	}

	@Override
	public int size() {
		return size;
	}

	/** The part holding the row's slot, and the slot inside it. */
	private record Place(Part part, int slot) {
	}

	private @Nullable Place place(int slot) {
		int first = 0;
		for (Part part : parts) {
			int partSize = part.container().getContainerSize();
			if (slot < first + partSize) {
				return new Place(part, slot - first);
			}
			first += partSize;
		}
		return null;
	}

	@Override
	public boolean isBuildingMaterial(int slot) {
		Place place = place(slot);
		if (place == null) {
			return false;
		}
		return !place.part().builder() || place.slot() != BuilderBlockEntity.TEMPLATE_SLOT;
	}

	@Override
	public @Nullable ItemCount get(int slot) {
		Place place = place(slot);
		return place == null ? null : count(place.part().container().getItem(place.slot()));
	}

	/**
	 * Writes a stack the rule changed back: an emptied one leaves the slot empty; the same item keeps
	 * the stack's other data with the new count and damage; another item (a container left by an
	 * emptied stack) becomes a plain stack of it.
	 */
	@Override
	public void set(int slot, @Nullable ItemCount stack) {
		Place place = place(slot);
		if (place == null) {
			return;
		}
		Container container = place.part().container();
		ItemStack current = container.getItem(place.slot());
		ItemStack result;
		if (stack == null || stack.count() <= 0) {
			result = ItemStack.EMPTY;
		} else if (!current.isEmpty() && id(current.getItem()) == stack.item()) {
			result = current.copyWithCount(stack.count());
			if (result.isDamageableItem()) {
				result.setDamageValue(stack.damage());
			}
		} else {
			result = stack(stack);
		}
		container.setItem(place.slot(), result);
		container.setChanged();
	}

	@Override
	public @Nullable ItemCount remove(int slot, int count) {
		Place place = place(slot);
		if (place == null) {
			return null;
		}
		ItemStack removed = place.part().container().removeItem(place.slot(), count);
		place.part().container().setChanged();
		ItemCount result = count(removed);
		if (result != null) {
			taken.put(result, removed);
		}
		return result;
	}

	/** The game's number of an item, as the counts carry it. */
	static int id(Item item) {
		return BuiltInRegistries.ITEM.getId(item);
	}

	/** The count of a stack: its item number, size, damage, maximum damage and the container an emptied one leaves; null when empty. */
	static @Nullable ItemCount count(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		int maxDamage = stack.isDamageableItem() ? stack.getMaxDamage() : 0;
		return new ItemCount(id(stack.getItem()), stack.getCount(), stack.getDamageValue(), maxDamage, remainder(stack.getItem()));
	}

	/** One of the item an emptied stack of {@code item} turns into (a bucket's), or null. */
	private static @Nullable ItemCount remainder(Item item) {
		ItemStackTemplate template = item.getCraftingRemainder();
		if (template == null) {
			return null;
		}
		ItemStack left = template.create();
		if (left.isEmpty()) {
			return null;
		}
		int maxDamage = left.isDamageableItem() ? left.getMaxDamage() : 0;
		return new ItemCount(id(left.getItem()), 1, 0, maxDamage, null);
	}

	/** A plain stack of a count. */
	static ItemStack stack(ItemCount count) {
		ItemStack result = new ItemStack(BuiltInRegistries.ITEM.byId(count.item()), count.count());
		if (result.isDamageableItem() && count.damage() > 0) {
			result.setDamageValue(count.damage());
		}
		return result;
	}
}
