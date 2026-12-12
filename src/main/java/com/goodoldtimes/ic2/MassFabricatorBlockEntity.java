package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;
import com.goodoldtimes.ic2.machine.MassFabricatorRule;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The mass fabricator over {@link MassFabricatorRule}: 1 000 000 EU become one UU-matter, scrap
 * amplifies the packets it receives, a redstone signal on the block stops it. Two slots: 0 scrap,
 * 1 the output. A sink of the EU network on every face; a packet above 512 removes the block and
 * makes an explosion of {@link MassFabricatorRule#EXPLOSION_POWER}. Hoppers reach the scrap
 * through the bottom and the output through the other five faces. Saves {@code energy},
 * {@code amplifier} and the slots in the vanilla container form.
 */
public class MassFabricatorBlockEntity extends BaseContainerBlockEntity
		implements EuSink, WorldlyContainer, MachineBlock.Ticking, SpecialMachineMenu.Machine {
	public static final int SCRAP_SLOT = 0;
	public static final int OUTPUT_SLOT = 1;
	public static final int SLOTS = 2;
	/** Screen numbers ({@link SpecialMachineMenu#value}). */
	public static final int VALUE_ENERGY = 0;
	public static final int VALUE_AMPLIFIER = 1;
	private static final String ENERGY_TAG = "energy";
	private static final String AMPLIFIER_TAG = "amplifier";
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;

	private final MassFabricatorRule rule = new MassFabricatorRule(this::explode);
	private final Slots slots = new Slots();
	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

	public MassFabricatorBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Machines.MASS_FABRICATOR_ENTITY, pos, state);
	}

	/** The fabricator's rule: its energy and amplifier. */
	public MassFabricatorRule rule() {
		return rule;
	}

	/**
	 * A packet above 512: the block is removed without dropping itself (its content still spills)
	 * and explodes with the fabricator's own power, larger than the other machines'.
	 */
	private void explode() {
		if (!isRemoved() && level instanceof ServerLevel serverLevel) {
			serverLevel.removeBlock(worldPosition, false);
			serverLevel.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
					MassFabricatorRule.EXPLOSION_POWER, Level.ExplosionInteraction.BLOCK);
		}
	}

	private boolean redstonePowered() {
		return level != null && level.hasNeighborSignal(worldPosition);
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
		return rule.demands(redstonePowered());
	}

	@Override
	public int inject(EuSide from, int amount) {
		int energy = rule.energy();
		int amplifier = rule.amplifier();
		int rest = rule.inject(amount);
		if (!isRemoved() && (rule.energy() != energy || rule.amplifier() != amplifier)) {
			setChanged();
		}
		return rest;
	}

	@Override
	public void serverTick(ServerLevel level) {
		int energy = rule.energy();
		int amplifier = rule.amplifier();
		MassFabricatorRule.State look = rule.tick(level.hasNeighborSignal(worldPosition), slots);
		BlockState state = getBlockState();
		boolean active = look != MassFabricatorRule.State.IDLE;
		boolean scrap = look == MassFabricatorRule.State.RUNNING_WITH_SCRAP;
		if (state.hasProperty(MachineBlock.Fabricator.SCRAP)
				&& (state.getValue(MachineBlock.ACTIVE) != active || state.getValue(MachineBlock.Fabricator.SCRAP) != scrap)) {
			level.setBlock(worldPosition, state.setValue(MachineBlock.ACTIVE, active).setValue(MachineBlock.Fabricator.SCRAP, scrap),
					Block.UPDATE_ALL);
		}
		if (rule.energy() != energy || rule.amplifier() != amplifier) {
			setChanged();
		}
	}

	/** The two slots seen by the rule. */
	private final class Slots implements MassFabricatorRule.Slots {
		@Override
		public boolean takeScrap() {
			ItemStack scrap = items.get(SCRAP_SLOT);
			if (!scrap.is(Ic2Materials.SCRAP)) {
				return false;
			}
			scrap.shrink(1);
			setChanged();
			return true;
		}

		@Override
		public boolean makeMatter() {
			ItemStack output = items.get(OUTPUT_SLOT);
			if (output.isEmpty()) {
				items.set(OUTPUT_SLOT, new ItemStack(Ic2Materials.UU_MATTER));
			} else if (output.is(Ic2Materials.UU_MATTER) && output.getCount() < output.getMaxStackSize()) {
				output.grow(1);
			} else {
				return false;
			}
			setChanged();
			return true;
		}
	}

	@Override
	public int menuValue(int index) {
		return switch (index) {
			case VALUE_ENERGY -> rule.energy();
			case VALUE_AMPLIFIER -> rule.amplifier();
			default -> 0;
		};
	}

	/** Scrap in the scrap slot (the only amplifier of the pack), nothing in the output. */
	public static boolean acceptsInSlot(int slot, ItemStack stack) {
		return slot == SCRAP_SLOT && stack.is(Ic2Materials.SCRAP);
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return acceptsInSlot(slot, stack);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.DOWN ? new int[] {SCRAP_SLOT} : new int[] {OUTPUT_SLOT};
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
		return SpecialMachineMenu.server(SpecialMachineMenu.Kind.MASS_FABRICATOR, containerId, inventory, this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.setEnergy(input.getIntOr(ENERGY_TAG, 0));
		rule.setAmplifier(input.getIntOr(AMPLIFIER_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(ENERGY_TAG, rule.energy());
		output.putInt(AMPLIFIER_TAG, rule.amplifier());
	}
}
