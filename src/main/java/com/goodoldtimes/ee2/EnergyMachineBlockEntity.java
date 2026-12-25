package com.goodoldtimes.ee2;

import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.energy.EmcNode;
import com.goodoldtimes.ee2.energy.EnergySlots;
import com.goodoldtimes.ee2.energy.EnergyStack;
import com.goodoldtimes.ee2.energy.Neighbours;

import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * What the energy collectors and the antimatter relays share: the slots, as the rules read and write them, the
 * machines beside them and the automation. Pipes and hoppers follow one rule, the one the original had for pipes.
 *
 * <p>A slot may hold more of an item than the item stacks to (two equal Klein stars): the count is never cut.
 */
public abstract class EnergyMachineBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, EmcNode {
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	/** In the order of {@link Neighbours}. */
	private static final Direction[] SIDES = {Direction.UP, Direction.DOWN, Direction.SOUTH, Direction.NORTH, Direction.EAST, Direction.WEST};

	private final int[] allSlots;
	private NonNullList<ItemStack> items;
	protected final EnergySlots energySlots = new EnergySlots() {
		@Override
		public @Nullable EnergyStack get(int slot) {
			return energyStack(items.get(slot));
		}

		@Override
		public void set(int slot, @Nullable EnergyStack stack) {
			items.set(slot, itemStack(stack));
			markUnsaved();
		}
	};

	protected EnergyMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
		super(type, pos, state);
		this.allSlots = IntStream.range(0, slots).toArray();
		this.items = NonNullList.withSize(slots, ItemStack.EMPTY);
	}

	/** Opens the slots of a machine type to pipes; with no face, as from below. */
	static void registerLookup(BlockEntityType<? extends EnergyMachineBlockEntity> type) {
		ItemStorage.SIDED.registerForBlockEntity((machine, side) -> ContainerStorage.of(machine, side == null ? Direction.DOWN : side), type);
	}

	abstract void serverTick(ServerLevel level);

	/** The machine on a side, in the order of {@link Neighbours}; null = none, or its chunk is not loaded. */
	protected final @Nullable EmcNode neighbour(int side) {
		BlockPos pos = worldPosition.relative(SIDES[side]);
		return level != null && level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof EmcNode node ? node : null;
	}

	/** The state changed in a way no neighbour can see. */
	protected final void markUnsaved() {
		if (level != null) {
			level.blockEntityChanged(worldPosition);
		}
	}

	/** The stack as the rules see it; null when empty. */
	static @Nullable EnergyStack energyStack(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		DataComponentPatch data = stack.getComponentsPatch();
		long points = Ee2Emc.kleinPoints(stack);
		if (points > 0) {
			data = data.forget(type -> type == Ee2Components.KLEIN_POINTS);
		}
		return new EnergyStack(id, stack.getCount(), points, data.isEmpty() ? null : data);
	}

	static ItemStack itemStack(@Nullable EnergyStack stack) {
		if (stack == null) {
			return ItemStack.EMPTY;
		}
		ItemStack made = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(stack.id())), stack.count());
		if (stack.data() instanceof DataComponentPatch data) {
			made.applyComponents(data);
		}
		if (stack.points() > 0) {
			KleinStarItem.setPoints(made, stack.points());
		}
		return made;
	}

	static int emc(EnergyStack stack) {
		return Ee2Emc.of(itemStack(stack));
	}

	static boolean isStar(ItemStack stack) {
		return stack.getItem() instanceof KleinStarItem;
	}

	/** Points of the star in the slot, in the original's 32 bits; 0 = no star. */
	protected final int starPoints(int slot) {
		return isStar(items.get(slot)) ? (int) KleinStarItem.points(items.get(slot)) : 0;
	}

	// Gauges are computed in the machines, not in the screens' geometry: the server sends the value of the start of the tick.
	/** How much of {@code width} the charge of the star in the slot fills, in the original's 32 bits, which a big charge overflows. */
	protected final int starGauge(int slot, int width) {
		return items.get(slot).getItem() instanceof KleinStarItem star ? starPoints(slot) * width / (int) star.capacity() : 0;
	}

	/** Every slot: {@link #canPlaceItemThroughFace} and {@link #canTakeItemThroughFace} say which take and give what. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return allSlots;
	}

	@Override
	public int getContainerSize() {
		return allSlots.length;
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		stack.limitSize(getMaxStackSize());
		items.set(slot, stack);
		setChanged();
	}

	@Override
	public int getMaxStackSize() {
		return 64;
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
	public boolean stillValid(Player player) {
		return level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= MAX_USE_DISTANCE_SQR;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(allSlots.length, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
	}
}
