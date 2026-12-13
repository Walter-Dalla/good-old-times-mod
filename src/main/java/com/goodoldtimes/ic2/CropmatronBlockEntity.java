package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.crop.CropmatronRule;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The crop-matron, over {@link CropmatronRule}: scans the crop sticks around it and cares for them
 * with the items of its nine slots, three rows of three (fertilizer 0 to 2, hydration cells 3 to 5,
 * weed-ex 6 to 8). A sink of the EU network on every face; a packet above
 * {@link CropmatronRule#MAX_INPUT} blows it up. Each slot takes only its row's item, from a player
 * or a hopper. Saves {@code energy} and the slots in the vanilla container form.
 */
public class CropmatronBlockEntity extends BaseContainerBlockEntity implements EuSink, MachineBlock.Ticking {
	private static final String ENERGY_TAG = "energy";
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;

	private final CropmatronRule rule = new CropmatronRule();
	private NonNullList<ItemStack> items = NonNullList.withSize(CropmatronRule.SLOTS, ItemStack.EMPTY);

	public CropmatronBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Crops.CROPMATRON_ENTITY, pos, state);
	}

	/** The crop-matron's rule: its energy and scan position. */
	public CropmatronRule rule() {
		return rule;
	}

	/** The item each row takes: fertilizer, hydration cells, weed-ex. */
	public static Item itemOf(CropmatronRule.Row row) {
		return switch (row) {
			case FERTILIZER -> Ic2Crops.FERTILIZER;
			case HYDRATION -> Ic2Crops.HYDRATION_CELL;
			case WEED_EX -> Ic2Crops.WEED_EX;
		};
	}

	/** The row of a slot. */
	public static CropmatronRule.Row rowOf(int slot) {
		return CropmatronRule.Row.values()[slot / CropmatronRule.ROW_SLOTS];
	}

	/** Only the item of the slot's row. */
	public static boolean acceptsInSlot(int slot, ItemStack stack) {
		return slot >= 0 && slot < CropmatronRule.SLOTS && stack.is(itemOf(rowOf(slot)));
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
		return rule.demandsEnergy();
	}

	@Override
	public int inject(EuSide from, int amount) {
		if (amount > CropmatronRule.MAX_INPUT) {
			if (!isRemoved() && level instanceof ServerLevel serverLevel) {
				Ic2Energy.explodeMachine(serverLevel, worldPosition);
			}
			return 0;
		}
		int before = rule.energy();
		int rest = rule.inject(amount);
		if (!isRemoved() && rule.energy() != before) {
			setChanged();
		}
		return rest;
	}

	@Override
	public void serverTick(ServerLevel level) {
		if (rule.tick(new Site(level))) {
			setChanged();
		}
	}

	/** The world side of the rule, around this crop-matron. */
	private final class Site implements CropmatronRule.Site {
		private final ServerLevel level;

		Site(ServerLevel level) {
			this.level = level;
		}

		private @Nullable CropBlockEntity crop(int dx, int dy, int dz) {
			BlockPos pos = worldPosition.offset(dx, dy, dz);
			if (!level.isLoaded(pos)) {
				return null;
			}
			return level.getBlockEntity(pos) instanceof CropBlockEntity crop ? crop : null;
		}

		@Override
		public boolean cropAt(int dx, int dy, int dz) {
			return crop(dx, dy, dz) != null;
		}

		@Override
		public boolean slotEmpty(int slot) {
			return items.get(slot).isEmpty();
		}

		@Override
		public void moveSlot(int from, int to) {
			items.set(to, items.get(from));
			items.set(from, ItemStack.EMPTY);
		}

		@Override
		public boolean holds(CropmatronRule.Row row) {
			return items.get(row.first()).is(itemOf(row));
		}

		@Override
		public boolean apply(CropmatronRule.Row row, int dx, int dy, int dz) {
			CropBlockEntity crop = crop(dx, dy, dz);
			if (crop == null) {
				return false;
			}
			ItemStack stack = items.get(row.first());
			switch (row) {
				case FERTILIZER -> {
					if (!crop.applyFertilizer(false)) {
						return false;
					}
					stack.shrink(1);
				}
				case HYDRATION -> {
					if (!crop.applyHydration(false, stack)) {
						return false;
					}
				}
				case WEED_EX -> {
					if (!crop.applyWeedEx(false)) {
						return false;
					}
					CropBlockEntity.wear(stack, 1);
				}
			}
			return true;
		}
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return acceptsInSlot(slot, stack);
	}

	@Override
	public boolean stillValid(Player player) {
		return level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= MAX_USE_DISTANCE_SQR;
	}

	@Override
	public int getContainerSize() {
		return CropmatronRule.SLOTS;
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
		return CropmatronMenu.server(containerId, inventory, this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(CropmatronRule.SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.setEnergy(input.getIntOr(ENERGY_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(ENERGY_TAG, rule.energy());
	}
}
