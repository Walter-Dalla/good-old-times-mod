package com.goodoldtimes.ee2;

import java.util.List;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.energy.EmcNode;
import com.goodoldtimes.ee2.machine.CondenserRule;
import com.goodoldtimes.ee2.storage.AttractRule;
import com.goodoldtimes.ee2.storage.StorageAdapter;
import com.goodoldtimes.ee2.storage.StorageEffects;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The 92 slots of an energy condenser, the first being its target, and the energy it stores. {@link CondenserRule} is
 * its work; after it act the gem, the ring and the band lying in it. Saves the items and {@code scaledEnergy}.
 */
public class CondenserBlockEntity extends BaseContainerBlockEntity implements LidBlockEntity, WorldlyContainer, EmcNode {
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	private static final int EVENT_OPEN_COUNT = 1;
	/** How far the lid moves in a tick, 0 being closed and 1 open. */
	private static final float LID_SPEED = 0.1F;
	/** A closing lid sounds when it falls below this. */
	private static final float LID_CLOSING = 0.5F;
	private static final String ENERGY_TAG = "scaledEnergy";
	private static final int[] CONTENT_SLOTS = IntStream.range(CondenserRule.FIRST, CondenserRule.SLOTS).toArray();

	private NonNullList<ItemStack> items = NonNullList.withSize(CondenserRule.SLOTS, ItemStack.EMPTY);
	private final Slots slots = new Slots();
	private final CondenserRule<ItemStack> rule = new CondenserRule<>(slots);
	private final Container content = new Content();
	/**
	 * What the content does; null when it has to be read again, by the next tick. As in the original, what the condenser
	 * itself makes, eats or attracts does not ask for it.
	 */
	private @Nullable StorageEffects effects;
	private boolean working;
	private float lid;
	private float previousLid;
	/** Client side: how many players have it open, as the server last said. */
	private int shownOpenCount;
	/** Server side: who has it open. The sounds come from the lid, not from here. */
	private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
		@Override
		protected void onOpen(Level level, BlockPos pos, BlockState state) {
		}

		@Override
		protected void onClose(Level level, BlockPos pos, BlockState state) {
		}

		@Override
		protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int previous, int current) {
			level.blockEvent(pos, state.getBlock(), EVENT_OPEN_COUNT, current);
		}

		@Override
		public boolean isOwnContainer(Player player) {
			return player.containerMenu instanceof CondenserMenu menu && menu.condenser() == CondenserBlockEntity.this;
		}
	};

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(int index) {
			return switch (index) {
				case CondenserMenu.PROGRESS -> rule.progress(CondenserMenu.PROGRESS_FULL);
				case CondenserMenu.EMC_LOW -> rule.emc() & CondenserMenu.HALF_MASK;
				default -> rule.emc() >>> CondenserMenu.HALF_BITS;
			};
		}

		@Override
		public void set(int index, int value) {
		}

		@Override
		public int getCount() {
			return CondenserMenu.DATA_COUNT;
		}
	};

	public CondenserBlockEntity(BlockPos pos, BlockState state) {
		super(Ee2Machines.ENERGY_CONDENSER_BLOCK_ENTITY, pos, state);
	}

	static void serverTick(Level level, BlockPos pos, BlockState state, CondenserBlockEntity condenser) {
		if (condenser.effects == null) {
			condenser.effects = StorageAdapter.effects(condenser, CondenserRule.SLOTS);
		}
		condenser.moveLid(condenser.openCount() > 0);
		if (condenser.previousLid == 0 && condenser.lid > 0) {
			playSound(level, pos, SoundEvents.CHEST_OPEN);
		} else if (condenser.previousLid >= LID_CLOSING && condenser.lid < LID_CLOSING) {
			playSound(level, pos, SoundEvents.CHEST_CLOSE);
		}
		condenser.working = true;
		condenser.rule.tick();
		if (condenser.slots.takeChanged()) {
			condenser.setChanged();
		}
		if (condenser.effects.condense()) {
			StorageAdapter.condense(condenser, CondenserRule.FIRST, CondenserRule.SLOTS);
		}
		if (condenser.effects.attract() && level instanceof ServerLevel server) {
			StorageAdapter.attract(server, Vec3.atLowerCornerOf(pos), condenser.content, AttractRule.CHEST);
		}
		condenser.working = false;
	}

	static void clientTick(Level level, BlockPos pos, BlockState state, CondenserBlockEntity condenser) {
		condenser.moveLid(condenser.shownOpenCount > 0);
	}

	private void moveLid(boolean open) {
		previousLid = lid;
		lid = Math.clamp(lid + (open ? LID_SPEED : -LID_SPEED), 0.0F, 1.0F);
	}

	private static void playSound(Level level, BlockPos pos, SoundEvent sound) {
		level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, SoundSource.BLOCKS, 0.5F,
				level.getRandom().nextFloat() * 0.1F + 0.9F);
	}

	/** Where the lid is between the last two ticks, 0 closed to 1 open, without easing. */
	@Override
	public float getOpenNess(float partialTicks) {
		return Mth.lerp(partialTicks, previousLid, lid);
	}

	/** How many players have it open (server side). */
	public int openCount() {
		return openers.getOpenerCount();
	}

	@Override
	public boolean triggerEvent(int id, int value) {
		if (id == EVENT_OPEN_COUNT) {
			shownOpenCount = value;
			return true;
		}
		return super.triggerEvent(id, value);
	}

	@Override
	public void startOpen(ContainerUser user) {
		if (!remove && !user.getLivingEntity().isSpectator() && level != null) {
			openers.incrementOpeners(user.getLivingEntity(), level, worldPosition, getBlockState(), user.getContainerInteractionRange());
		}
	}

	@Override
	public void stopOpen(ContainerUser user) {
		if (!remove && !user.getLivingEntity().isSpectator() && level != null) {
			openers.decrementOpeners(user.getLivingEntity(), level, worldPosition, getBlockState());
		}
	}

	@Override
	public List<ContainerUser> getEntitiesWithContainerOpen() {
		return level == null ? List.of() : openers.getEntitiesWithContainerOpen(level, worldPosition);
	}

	/** Called by the block's scheduled tick while someone has it open: forgets players who left without closing it. */
	void recheckOpen() {
		if (!remove && level != null) {
			openers.recheckOpeners(level, worldPosition, getBlockState());
		}
	}

	@Override
	public boolean receive(int scaled, boolean commit) {
		boolean taken = rule.receive(scaled, !commit);
		if (taken && commit) {
			super.setChanged();
		}
		return taken;
	}

	/** The whole EMC stored. */
	public int emc() {
		return rule.emc();
	}

	@Override
	public void setChanged() {
		if (!working) {
			effects = null;
		}
		super.setChanged();
	}

	// The game changes the content in the ways below without calling setChanged: the next tick reads the effects again.

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		effects = null;
		return super.removeItemNoUpdate(slot);
	}

	@Override
	public void clearContent() {
		super.clearContent();
		effects = null;
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter components) {
		super.applyImplicitComponents(components);
		effects = null;
	}

	@Override
	public int getContainerSize() {
		return CondenserRule.SLOTS;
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
		effects = null;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new CondenserMenu(containerId, inventory, this, data);
	}

	@Override
	public boolean stillValid(Player player) {
		return level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= MAX_USE_DISTANCE_SQR;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(CondenserRule.SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.load(input.getIntOr(ENERGY_TAG, 0));
		effects = null;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(ENERGY_TAG, rule.energy());
	}

	// Pipes and hoppers: the target is never automated, and every face is alike.

	@Override
	public int[] getSlotsForFace(Direction side) {
		return CONTENT_SLOTS;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return slot >= CondenserRule.FIRST;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return rule.givesOut(slot);
	}

	private final class Slots extends Ee2Machines.StackSlots implements CondenserRule.Condenser<ItemStack> {
		Slots() {
			super(() -> items);
		}

		@Override
		public int value(ItemStack stack) {
			return Ee2Emc.of(stack);
		}

		@Override
		public boolean isWorn(ItemStack stack) {
			return stack.isDamaged();
		}

		@Override
		public boolean isKleinStar(ItemStack stack) {
			return stack.getItem() instanceof KleinStarItem;
		}

		@Override
		public ItemStack product(ItemStack target) {
			return new ItemStack(target.getItem());
		}

		@Override
		public boolean isTarget(ItemStack stack, ItemStack target) {
			return ItemStack.isSameItem(stack, target) && stack.getDamageValue() == target.getDamageValue();
		}
	}

	/** The slots without the target: where the attracted items go. */
	private final class Content implements Container {
		@Override
		public int getContainerSize() {
			return CONTENT_SLOTS.length;
		}

		@Override
		public int getMaxStackSize() {
			return CondenserBlockEntity.this.getMaxStackSize();
		}

		@Override
		public boolean isEmpty() {
			return items.stream().skip(CondenserRule.FIRST).allMatch(ItemStack::isEmpty);
		}

		@Override
		public ItemStack getItem(int slot) {
			return CondenserBlockEntity.this.getItem(slot + CondenserRule.FIRST);
		}

		@Override
		public ItemStack removeItem(int slot, int count) {
			return CondenserBlockEntity.this.removeItem(slot + CondenserRule.FIRST, count);
		}

		@Override
		public ItemStack removeItemNoUpdate(int slot) {
			return CondenserBlockEntity.this.removeItemNoUpdate(slot + CondenserRule.FIRST);
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
			CondenserBlockEntity.this.setItem(slot + CondenserRule.FIRST, stack);
		}

		@Override
		public void setChanged() {
			CondenserBlockEntity.this.setChanged();
		}

		@Override
		public boolean stillValid(Player player) {
			return CondenserBlockEntity.this.stillValid(player);
		}

		@Override
		public void clearContent() {
			for (int slot : CONTENT_SLOTS) {
				CondenserBlockEntity.this.setItem(slot, ItemStack.EMPTY);
			}
		}
	}
}
