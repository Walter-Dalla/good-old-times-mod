package com.goodoldtimes.ee2.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2KeyItem;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.LootBallEntity;
import com.goodoldtimes.ee2.LootBallItem;
import com.goodoldtimes.ee2.storage.AttractRule.Params;
import com.goodoldtimes.ee2.storage.AttractRule.Piece;
import com.goodoldtimes.ee2.storage.CondenseRule.Eaten;
import com.goodoldtimes.ee2.storage.CondenseRule.Product;
import com.goodoldtimes.ee2.storage.CondenseRule.Step;
import com.goodoldtimes.ee2.storage.StorageEffects.Slot;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Runs the rules of this package on real stacks: the only place that turns stacks into {@link Slot} and back.
 * The alchemical chest and the alchemy bag both call it, on the server.
 */
public final class StorageAdapter {
	/** What the condenser makes, dearest first. */
	private static final List<Item> PRODUCTS = List.of(Ee2Materials.RED_MATTER, Ee2Materials.DARK_MATTER, Items.DIAMOND, Items.GOLD_INGOT,
			Items.IRON_INGOT);
	/**
	 * The condenser spares a block that has a block entity, as the original does, but by the original's blocks: these
	 * had one there and have none here, and the sign, which has one here, was a plain item there.
	 */
	private static final Set<Item> SPARED = Set.of(Items.NOTE_BLOCK, Ee2Materials.DARK_MATTER_BLOCK_ITEM, Ee2Materials.RED_MATTER_BLOCK_ITEM);
	private static final Set<Item> EATEN = Set.of(Items.OAK_SIGN);

	private StorageAdapter() {
	}

	/**
	 * What the content does. Switches on every gem, ring and band it finds; that alone does not call
	 * {@link Container#setChanged()}, so a storage may ask from there.
	 */
	public static StorageEffects effects(Container storage, int visible) {
		StorageEffects effects = StorageEffects.of(slots(storage, visible, StorageAdapter::worn), visible);
		for (int slot : effects.active()) {
			ItemStack stack = storage.getItem(slot);
			if (!stack.getOrDefault(Ee2Components.ACTIVE, false)) {
				stack.set(Ee2Components.ACTIVE, true);
			}
		}
		return effects;
	}

	/** Takes 1 point of damage off each damaged item, but not off the chargeable items of the mod. */
	public static void repair(Container storage, int visible) {
		List<Integer> repaired = RepairRule.repaired(slots(storage, visible, StorageAdapter::worn), visible);
		for (int slot : repaired) {
			ItemStack stack = storage.getItem(slot);
			stack.setDamageValue(stack.getDamageValue() - 1);
		}
		if (!repaired.isEmpty()) {
			storage.setChanged();
		}
	}

	/**
	 * One tick of condensing ({@link CondenseRule}), written back to the storage; the EMC left over stays on the
	 * working gem or ring. Does nothing without one.
	 */
	public static void condense(Container storage, int visible) {
		condense(storage, 0, visible);
	}

	/**
	 * The same for a storage whose slots before {@code first} are not part of its content, as the target of the energy
	 * condenser: a gem or ring there works too, and see {@link CondenseRule#step} for what else counts of them.
	 */
	public static void condense(Container storage, int first, int visible) {
		int working = effects(storage, visible).workingSlot();
		if (working < 0) {
			return;
		}
		ItemStack keeper = storage.getItem(working);
		long stored = keeper.getOrDefault(Ee2Components.STORED_EMC, 0L);
		List<Product> chain = PRODUCTS.stream().map(ItemStack::new)
				.map(product -> new Product(id(product), Ee2Emc.of(product), storage.getMaxStackSize(product))).toList();
		Step step = CondenseRule.step(slots(storage, visible, stack -> full(storage, visible, stack)), first, working, stored, visible, chain);
		if (step.stored() != stored) {
			if (step.stored() > 0) {
				keeper.set(Ee2Components.STORED_EMC, step.stored());
			} else {
				keeper.remove(Ee2Components.STORED_EMC);
			}
			storage.setChanged();
		}
		for (Eaten eaten : step.eaten()) {
			storage.removeItem(eaten.slot(), eaten.count());
		}
		if (step.product() != null) {
			Item product = BuiltInRegistries.ITEM.getValue(Identifier.parse(step.product().id()));
			place(storage, step.productSlot(), new ItemStack(product));
		}
	}

	/**
	 * One tick of attraction ({@link AttractRule}): the dropped items and the loot balls in reach gain speed towards
	 * the storage, and those that touch the grab box go in, a loot ball stack by stack. A stack that no slot takes
	 * whole stays in the world, or in its ball.
	 *
	 * @param corner the lowest corner of the block the storage is in, from which {@code params} measures
	 */
	public static void attract(ServerLevel level, Vec3 corner, Container storage, Params params) {
		AABB search = new AABB(corner.add(Params.SEARCH_MIN, Params.SEARCH_MIN, Params.SEARCH_MIN),
				corner.add(Params.SEARCH_MAX, Params.SEARCH_MAX, Params.SEARCH_MAX));
		List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, search, ItemEntity::isAlive);
		List<LootBallEntity> balls = level.getEntitiesOfClass(LootBallEntity.class, search, LootBallEntity::isAlive);
		for (ItemEntity item : items) {
			pull(item, corner, params);
		}
		for (LootBallEntity ball : balls) {
			for (int i = 0; i < params.lootBallPulls(); i++) {
				if (pull(ball, corner, params)) {
					ball.markPulled();
				}
			}
		}
		// As in the original: the chest empties the loot balls before it takes the items, the bag after.
		if (params == AttractRule.CHEST) {
			emptyBalls(balls, corner, storage, params);
			takeItems(items, corner, storage, params);
		} else {
			takeItems(items, corner, storage, params);
			emptyBalls(balls, corner, storage, params);
		}
	}

	private static void emptyBalls(List<LootBallEntity> balls, Vec3 corner, Container storage, Params params) {
		for (LootBallEntity ball : balls) {
			if (touches(ball, corner, params)) {
				ball.empty(stack -> absorb(storage, stack));
			}
		}
	}

	private static void takeItems(List<ItemEntity> items, Vec3 corner, Container storage, Params params) {
		for (ItemEntity item : items) {
			if (!touches(item, corner, params)) {
				continue;
			}
			if (item.getItem().getItem() instanceof LootBallItem) {
				unpack(item, storage);
			} else {
				ItemStack stack = item.getItem().copy();
				if (absorb(storage, stack)) {
					item.discard();
				} else if (stack.getCount() != item.getItem().getCount()) {
					item.setItem(stack);
				}
			}
		}
	}

	/** Takes in what a loot ball lying as an item holds; with stacks left over it stays, with those. */
	private static void unpack(ItemEntity item, Container storage) {
		List<ItemStack> contents = LootBallItem.contents(item.getItem());
		int before = count(contents);
		contents.forEach(stack -> absorb(storage, stack));
		if (contents.stream().allMatch(ItemStack::isEmpty)) {
			item.discard();
		} else if (count(contents) != before) { // a stack set again is sent again to every player near
			ItemStack ball = item.getItem().copy();
			LootBallItem.setContents(ball, contents);
			item.setItem(ball);
		}
	}

	private static int count(List<ItemStack> stacks) {
		return stacks.stream().mapToInt(ItemStack::getCount).sum();
	}

	/**
	 * Puts a stack in the first slot that takes it whole ({@link AttractRule#fit}). A stack is split only when it is
	 * larger than a slot can ever hold: then what is over stays in {@code stack}. What the storage refuses
	 * ({@link Container#canPlaceItem}) stays out.
	 *
	 * @param stack the caller's; emptied when it goes in, untouched when no slot takes it
	 * @return whether nothing is left of it
	 */
	public static boolean absorb(Container storage, ItemStack stack) {
		int visible = storage.getContainerSize();
		while (!stack.isEmpty()) {
			int most = storage.getMaxStackSize(stack);
			int slot = AttractRule.fit(slots(storage, visible, held -> full(storage, visible, held)),
					new Piece(mergeKey(storage, visible, stack), Math.min(stack.getCount(), most), most), visible);
			if (slot < 0 || !storage.canPlaceItem(slot, stack)) {
				return false;
			}
			place(storage, slot, stack.split(most));
		}
		return true;
	}

	/** Whether the entity was in reach. */
	private static boolean pull(Entity entity, Vec3 corner, Params params) {
		Vec3 offset = entity.getBoundingBox().getCenter().subtract(corner);
		AttractRule.Vec speed = params.pull(offset.x, offset.y, offset.z);
		if (speed != null) {
			entity.addDeltaMovement(speed.x(), speed.y(), speed.z());
			entity.needsSync = true;
		}
		return speed != null;
	}

	private static boolean touches(Entity entity, Vec3 corner, Params params) {
		Vec3 offset = entity.getBoundingBox().getCenter().subtract(corner);
		return params.grabs(offset.x, offset.y, offset.z, entity.getBbWidth() / 2, entity.getBbHeight() / 2);
	}

	/** Adds the stack to a slot that is empty or holds one equal to it, with room for all of it. */
	private static void place(Container storage, int slot, ItemStack stack) {
		ItemStack held = storage.getItem(slot);
		storage.setItem(slot, held.isEmpty() ? stack : held.copyWithCount(held.getCount() + stack.getCount()));
	}

	/** Everything the condenser and the attraction read of a stack; {@code excluded} is what the condenser never eats. */
	private static Slot full(Container storage, int visible, ItemStack stack) {
		return new Slot(id(stack), mergeKey(storage, visible, stack), stack.getCount(), Ee2Emc.of(stack), 0, 0, isSpared(stack));
	}

	private static boolean isSpared(ItemStack stack) {
		Item item = stack.getItem();
		return item instanceof KleinStarItem || item == Ee2Materials.RED_MATTER || SPARED.contains(item)
				|| item instanceof BlockItem block && block.getBlock().defaultBlockState().hasBlockEntity() && !EATEN.contains(item);
	}

	/** See {@link Slot#mergeKey}: a stack that differs from a plain one is named after the first slot with one equal to it. */
	private static String mergeKey(Container storage, int visible, ItemStack stack) {
		if (stack.getComponentsPatch().isEmpty()) {
			return id(stack);
		}
		int size = Math.min(visible, storage.getContainerSize());
		int first = 0;
		while (first < size && !ItemStack.isSameItemSameComponents(storage.getItem(first), stack)) {
			first++;
		}
		return id(stack) + "#" + first;
	}

	/** What the effects and the repair read of a stack: its id and its wear, without the value and the merge key. */
	private static Slot worn(ItemStack stack) {
		boolean chargeable = stack.getItem() instanceof Ee2KeyItem item && item.maxCharge() > 0;
		return new Slot(id(stack), id(stack), stack.getCount(), 0, stack.getDamageValue(), stack.isDamageableItem() ? stack.getMaxDamage() : 0,
				chargeable);
	}

	private static List<Slot> slots(Container storage, int visible, Function<ItemStack, Slot> read) {
		int size = Math.min(visible, storage.getContainerSize());
		List<Slot> slots = new ArrayList<>(size);
		for (int i = 0; i < size; i++) {
			ItemStack stack = storage.getItem(i);
			slots.add(stack.isEmpty() ? Slot.EMPTY : read.apply(stack));
		}
		return slots;
	}

	private static String id(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}
}
