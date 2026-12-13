package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.device.PumpRule;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The pump, over {@link PumpRule}: takes the water or lava source right below it and turns it into
 * a filled bucket or cell. Two slots: 0 the container (an empty bucket or empty cells), 1 the charge
 * slot (energy items). A sink of the EU network on every face; a packet above
 * {@link PumpRule#MAX_INPUT} blows it up. Hoppers reach the charge slot through the bottom and the
 * container through the other five faces. Saves {@code energy}, {@code pump_charge} and the slots
 * in the vanilla container form.
 */
public class PumpBlockEntity extends BaseContainerBlockEntity implements EuSink, WorldlyContainer, MachineBlock.Ticking {
	public static final int CONTAINER_SLOT = 0;
	public static final int CHARGE_SLOT = 1;
	public static final int SLOTS = 2;
	/** The tier the pump draws from an electric item at. */
	public static final int ITEM_TIER = 1;
	private static final String ENERGY_TAG = "energy";
	private static final String CHARGE_TAG = "pump_charge";
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	/** Ticks before a dropped item can be picked up, as the 1.2.5 drop. */
	private static final int PICK_UP_DELAY = 10;
	/** A dropped item appears within this middle part of the block, as the 1.2.5 drop. */
	private static final double DROP_SPREAD = 0.7;
	/** Where the pump looks for chests and geothermal generators: up, down, east, west, south, north. */
	private static final Direction[] AROUND = {Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};
	/** Where what the pump makes goes first, the 1.2.5 machines' order: west, east, down, up, north, south. */
	private static final Direction[] OUTPUT_ORDER = {Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH};
	/** The smallest inventory the output goes into; smaller ones (a furnace, a hopper) are passed by. */
	private static final int LARGE_INVENTORY = 18;
	private static final int[] BOTTOM = {CHARGE_SLOT};
	private static final int[] OTHER_FACES = {CONTAINER_SLOT};

	private final PumpRule rule = new PumpRule();
	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

	public PumpBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Mining.PUMP_ENTITY, pos, state);
	}

	/** The pump's rule: its energy and pump charge. */
	public PumpRule rule() {
		return rule;
	}

	/** Ready, with a container in the slot or an empty bucket in a chest beside: what the miner asks before handing over a source. */
	public boolean canHarvest() {
		return level instanceof ServerLevel serverLevel && rule.canHarvest(new Site(serverLevel));
	}

	/**
	 * A source of {@code fluid} the miner already took from the world goes where the pump's own
	 * would go; the pump charge goes back to 0.
	 *
	 * @return whether the fluid went somewhere
	 */
	public boolean pumpThis(PumpRule.Fluid fluid) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return false;
		}
		boolean done = rule.pumpThis(new Site(serverLevel), fluid);
		setChanged();
		return done;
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
		if (amount > PumpRule.MAX_INPUT) {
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
		int energy = rule.energy();
		int charge = rule.charge();
		boolean wasActive = getBlockState().getValue(MachineBlock.ACTIVE);
		rule.setActive(wasActive);
		boolean changed = rule.tick(new Site(level));
		if (isRemoved()) {
			return;
		}
		if (rule.active() != wasActive) {
			MachineBlock.setActive(level, worldPosition, rule.active());
		}
		if (changed || rule.energy() != energy || rule.charge() != charge) {
			setChanged();
		}
	}

	/** The world side of the rule, around this pump. */
	private final class Site implements PumpRule.Site {
		private final ServerLevel level;

		Site(ServerLevel level) {
			this.level = level;
		}

		/**
		 * Redstone dust adds a full {@link PumpRule#CAPACITY} whatever the room, as in 1.2.5; a
		 * single-use battery its {@link SingleUseBatteryItem#ENERGY}; a providing electric item is
		 * discharged by up to {@code room} at {@link #ITEM_TIER}.
		 */
		@Override
		public int drawFromChargeSlot(int room) {
			ItemStack charge = items.get(CHARGE_SLOT);
			if (Ic2Electric.provides(charge)) {
				return Ic2Electric.discharge(charge, room, ITEM_TIER, false, false);
			}
			if (charge.is(Items.REDSTONE)) {
				charge.shrink(1);
				return PumpRule.CAPACITY;
			}
			if (charge.is(Ic2ElectricItems.SINGLE_USE_BATTERY)) {
				charge.shrink(1);
				return SingleUseBatteryItem.ENERGY;
			}
			return 0;
		}

		/** Only the plain water or lava block at its source level; a waterlogged block is no source here. */
		@Override
		public PumpRule.@Nullable Fluid sourceBelow() {
			BlockState below = level.getBlockState(worldPosition.below());
			if (!below.getFluidState().isSource()) {
				return null;
			}
			if (below.is(Blocks.WATER)) {
				return PumpRule.Fluid.WATER;
			}
			if (below.is(Blocks.LAVA)) {
				return PumpRule.Fluid.LAVA;
			}
			return null;
		}

		@Override
		public void clearBelow() {
			level.setBlock(worldPosition.below(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}

		/**
		 * The game's bucket pickup of the block below, for a fluid source only (a waterlogged block
		 * gives its water; powder snow, no fluid, is left alone). One bucket of the slot is spent.
		 */
		@Override
		public boolean pickUpOtherBelow() {
			BlockPos pos = worldPosition.below();
			BlockState below = level.getBlockState(pos);
			if (!below.getFluidState().isSource() || !(below.getBlock() instanceof BucketPickup pickup)
					|| !items.get(CONTAINER_SLOT).is(Items.BUCKET)) {
				return false;
			}
			ItemStack filled = pickup.pickupBlock(null, level, pos, below);
			if (filled.isEmpty()) {
				return false;
			}
			items.get(CONTAINER_SLOT).shrink(1);
			sendOut(level, worldPosition, filled);
			return true;
		}

		@Override
		public PumpRule.Container container() {
			return PumpBlockEntity.container(items.get(CONTAINER_SLOT));
		}

		@Override
		public boolean bucketInChestBeside() {
			for (Direction side : AROUND) {
				if (level.getBlockEntity(worldPosition.relative(side)) instanceof ChestBlockEntity chest && bucketSlot(chest) >= 0) {
					return true;
				}
			}
			return false;
		}

		/**
		 * The first chest beside (in {@link #AROUND} order) with an empty bucket: one bucket becomes a
		 * bucket of {@code fluid} in its place. From a stack of buckets one is taken and the filled
		 * one goes into the same chest, or out as anything the pump makes when the chest is full.
		 * Only the chest half touching the pump is searched, never its other half: 1.2.5 did the same
		 * here, while its output (see {@code sendOut}) used the whole double chest.
		 */
		@Override
		public boolean fillBucketInChestBeside(PumpRule.Fluid fluid) {
			for (Direction side : AROUND) {
				if (!(level.getBlockEntity(worldPosition.relative(side)) instanceof ChestBlockEntity chest)) {
					continue;
				}
				int slot = bucketSlot(chest);
				if (slot < 0) {
					continue;
				}
				ItemStack filled = filled(PumpRule.Container.BUCKET, fluid);
				ItemStack buckets = chest.getItem(slot);
				if (buckets.getCount() == 1) {
					chest.setItem(slot, filled);
				} else {
					buckets.shrink(1);
					putIn(chest, filled);
					if (!filled.isEmpty()) {
						sendOut(level, worldPosition, filled);
					}
				}
				chest.setChanged();
				return true;
			}
			return false;
		}

		/** One bucket or one cell of the slot is filled and sent out. */
		@Override
		public void fillContainer(PumpRule.Fluid fluid) {
			ItemStack held = items.get(CONTAINER_SLOT);
			PumpRule.Container container = PumpBlockEntity.container(held);
			if (container == PumpRule.Container.NONE) {
				return;
			}
			held.shrink(1);
			sendOut(level, worldPosition, filled(container, fluid));
		}

		/** Each geothermal generator beside, in {@link #AROUND} order, takes what it can of what is left. */
		@Override
		public int offerLava(int amount) {
			int left = amount;
			for (Direction side : AROUND) {
				if (left <= 0) {
					break;
				}
				if (level.getBlockEntity(worldPosition.relative(side)) instanceof GeneratorBlockEntity generator) {
					left = generator.offerLava(left);
				}
			}
			return left;
		}
	}

	/** The first slot of {@code chest} holding an empty bucket; -1 for none. */
	private static int bucketSlot(Container chest) {
		for (int slot = 0; slot < chest.getContainerSize(); slot++) {
			if (chest.getItem(slot).is(Items.BUCKET)) {
				return slot;
			}
		}
		return -1;
	}

	/** What {@code stack} is to the pump: an empty bucket, empty cells or nothing it fills. */
	static PumpRule.Container container(ItemStack stack) {
		if (stack.is(Items.BUCKET)) {
			return PumpRule.Container.BUCKET;
		}
		if (stack.is(Ic2Materials.EMPTY_CELL)) {
			return PumpRule.Container.CELL;
		}
		return PumpRule.Container.NONE;
	}

	/** A bucket or a cell of {@code fluid}. */
	static ItemStack filled(PumpRule.Container container, PumpRule.Fluid fluid) {
		boolean water = fluid == PumpRule.Fluid.WATER;
		if (container == PumpRule.Container.CELL) {
			return new ItemStack(water ? Ic2Materials.WATER_CELL : Ic2Materials.LAVA_CELL);
		}
		return new ItemStack(water ? Items.WATER_BUCKET : Items.LAVA_BUCKET);
	}

	/**
	 * What the pump makes leaves it, as the 1.2.5 machines' output: into the large inventories
	 * beside it ({@link #LARGE_INVENTORY} slots or more; a chest as the whole double chest), tried in
	 * {@link #OUTPUT_ORDER}; what is left drops at a random spot within the block. The miner sends
	 * what it digs out the same way, from its own position {@code from}.
	 */
	static void sendOut(ServerLevel level, BlockPos from, ItemStack stack) {
		for (Direction side : OUTPUT_ORDER) {
			if (stack.isEmpty()) {
				return;
			}
			BlockPos pos = from.relative(side);
			if (!(level.getBlockEntity(pos) instanceof Container target) || target.getContainerSize() < LARGE_INVENTORY) {
				continue;
			}
			BlockState state = level.getBlockState(pos);
			if (target instanceof ChestBlockEntity && state.getBlock() instanceof ChestBlock chestBlock) {
				Container whole = ChestBlock.getContainer(chestBlock, state, level, pos, true);
				if (whole != null) {
					target = whole;
				}
			}
			putIn(target, stack);
		}
		if (!stack.isEmpty()) {
			drop(level, from, stack);
		}
	}

	/** Moves what fits of {@code stack} into {@code target}: onto equal stacks first, then into empty slots. */
	private static void putIn(Container target, ItemStack stack) {
		int before = stack.getCount();
		for (int slot = 0; slot < target.getContainerSize() && !stack.isEmpty(); slot++) {
			ItemStack held = target.getItem(slot);
			if (!held.isEmpty() && ItemStack.isSameItemSameComponents(held, stack)) {
				int moved = Math.min(stack.getCount(), held.getMaxStackSize() - held.getCount());
				if (moved > 0) {
					held.grow(moved);
					stack.shrink(moved);
				}
			}
		}
		for (int slot = 0; slot < target.getContainerSize() && !stack.isEmpty(); slot++) {
			if (target.getItem(slot).isEmpty() && target.canPlaceItem(slot, stack)) {
				target.setItem(slot, stack.split(Math.min(stack.getCount(), stack.getMaxStackSize())));
			}
		}
		if (stack.getCount() != before) {
			target.setChanged();
		}
	}

	private static void drop(ServerLevel level, BlockPos at, ItemStack stack) {
		double margin = (1.0 - DROP_SPREAD) * 0.5;
		double x = at.getX() + margin + level.getRandom().nextFloat() * DROP_SPREAD;
		double y = at.getY() + margin + level.getRandom().nextFloat() * DROP_SPREAD;
		double z = at.getZ() + margin + level.getRandom().nextFloat() * DROP_SPREAD;
		ItemEntity entity = new ItemEntity(level, x, y, z, stack);
		entity.setPickUpDelay(PICK_UP_DELAY);
		level.addFreshEntity(entity);
	}

	/** An empty bucket or empty cells in the container slot; in the charge slot what a tier 1 machine's lower slot takes. */
	public static boolean acceptsInSlot(int slot, ItemStack stack) {
		return switch (slot) {
			case CONTAINER_SLOT -> container(stack) != PumpRule.Container.NONE;
			case CHARGE_SLOT -> ElectricMachineBlockEntity.takesInLowerSlot(stack, ITEM_TIER);
			default -> false;
		};
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return acceptsInSlot(slot, stack);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.DOWN ? BOTTOM.clone() : OTHER_FACES.clone();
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
		return PumpMenu.server(containerId, inventory, this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.setEnergy(input.getIntOr(ENERGY_TAG, 0));
		rule.setCharge(input.getIntOr(CHARGE_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(ENERGY_TAG, rule.energy());
		output.putInt(CHARGE_TAG, rule.charge());
	}
}
