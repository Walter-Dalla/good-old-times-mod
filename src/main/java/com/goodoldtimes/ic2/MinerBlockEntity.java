package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.device.MinerRule;
import com.goodoldtimes.ic2.device.MinerSite;
import com.goodoldtimes.ic2.device.PumpRule;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;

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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The miner, over {@link MinerRule} ({@code docs/modpack/industrialcraft-2-mineracao.md} § Minerador):
 * digs a shaft of mining pipes under itself. Four slots: 0 the charge slot (tier 1: no lapotron
 * crystal), 1 the scanner, 2 the mining pipes (or a block to put back while pulling them up), 3 the
 * drill (the mining drill or the diamond drill). A sink of the EU network on every face; a packet
 * above {@link MinerRule#MAX_INPUT} blows it up. Hoppers reach the charge slot through the bottom,
 * the pipe slot through the top, the drill slot through the face counter-clockwise from the front
 * seen from above (west for a miner facing north) and the scanner slot through the other three. Saves {@code energy}, {@code target_x/y/z},
 * {@code ticker}, {@code stuck_on} and the slots in the vanilla container form.
 */
public class MinerBlockEntity extends BaseContainerBlockEntity implements EuSink, WorldlyContainer, MachineBlock.Ticking {
	public static final int CHARGE_SLOT = 0;
	public static final int SCANNER_SLOT = 1;
	public static final int PIPE_SLOT = 2;
	public static final int DRILL_SLOT = 3;
	public static final int SLOTS = 4;
	private static final String ENERGY_TAG = "energy";
	private static final String TARGET_X_TAG = "target_x";
	private static final String TARGET_Y_TAG = "target_y";
	private static final String TARGET_Z_TAG = "target_z";
	private static final String TICKER_TAG = "ticker";
	private static final String STUCK_ON_TAG = "stuck_on";
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	/** Where the miner looks for pumps, in the 1.95b order: up, down, east, west, south, north. */
	private static final Direction[] AROUND = {Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};

	private final MinerRule rule = new MinerRule();
	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

	public MinerBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Mining.MINER_ENTITY, pos, state);
	}

	/** The miner's rule: its energy, target, ticker and what it is stuck on. */
	public MinerRule rule() {
		return rule;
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
		if (amount > MinerRule.MAX_INPUT) {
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
		int ticker = rule.ticker();
		boolean changed = rule.tick(new Site(level));
		if (isRemoved()) {
			return;
		}
		MachineBlock.setActive(level, worldPosition, rule.active());
		if (changed || rule.energy() != energy || rule.ticker() != ticker) {
			setChanged();
		}
	}

	/** The world side of the rule, around this miner. */
	private final class Site implements MinerSite {
		private final ServerLevel level;
		private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		Site(ServerLevel level) {
			this.level = level;
		}

		@Override
		public int x() {
			return worldPosition.getX();
		}

		@Override
		public int y() {
			return worldPosition.getY();
		}

		@Override
		public int z() {
			return worldPosition.getZ();
		}

		private BlockState state(int x, int y, int z) {
			return level.getBlockState(pos.set(x, y, z));
		}

		/**
		 * Water and lava by their block (source or flowing); another fluid's block cannot be mined;
		 * a block no tool breaks is unbreakable; a block that needs no tool and the cobweb are
		 * minable; the rest when the drill in the slot is the correct tool for it.
		 */
		@Override
		public Kind kind(int x, int y, int z) {
			if (level.isOutsideBuildHeight(y)) {
				return Kind.UNBREAKABLE;
			}
			BlockState state = state(x, y, z);
			if (state.isAir()) {
				return Kind.AIR;
			}
			if (state.is(Ic2Mining.MINING_PIPE)) {
				return Kind.PIPE;
			}
			if (state.is(Ic2Mining.MINING_PIPE_TIP)) {
				return Kind.TIP;
			}
			if (state.is(Blocks.WATER)) {
				return state.getFluidState().isSource() ? Kind.WATER_SOURCE : Kind.WATER_FLOWING;
			}
			if (state.is(Blocks.LAVA)) {
				return state.getFluidState().isSource() ? Kind.LAVA_SOURCE : Kind.LAVA_FLOWING;
			}
			if (state.getBlock() instanceof LiquidBlock) {
				return Kind.NOT_MINABLE;
			}
			if (state.getDestroySpeed(level, pos) < 0.0F) {
				return Kind.UNBREAKABLE;
			}
			if (!state.requiresCorrectToolForDrops() || state.is(Blocks.COBWEB)) {
				return Kind.MINABLE;
			}
			return items.get(DRILL_SLOT).isCorrectToolForDrops(state) ? Kind.MINABLE : Kind.NOT_MINABLE;
		}

		/** The block's translation key: the screen never shows it, as in 1.95b, but it is kept. */
		@Override
		public String name(int x, int y, int z) {
			return state(x, y, z).getBlock().getDescriptionId();
		}

		@Override
		public int oreValue(int x, int y, int z) {
			return ScannerItem.oreValue(state(x, y, z));
		}

		/** The block's drops, as broken with no tool and no luck, go out as the pump's output does. */
		@Override
		public void breakBlock(int x, int y, int z) {
			BlockPos at = new BlockPos(x, y, z);
			BlockState state = level.getBlockState(at);
			for (ItemStack drop : Block.getDrops(state, level, at, level.getBlockEntity(at), null, ItemStack.EMPTY)) {
				PumpBlockEntity.sendOut(level, worldPosition, drop);
			}
			level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}

		@Override
		public void clear(int x, int y, int z) {
			level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}

		@Override
		public void placePipe(int x, int y, int z) {
			level.setBlock(new BlockPos(x, y, z), Ic2Mining.MINING_PIPE.defaultBlockState(), Block.UPDATE_ALL);
		}

		@Override
		public void placeTip(int x, int y, int z) {
			level.setBlock(new BlockPos(x, y, z), Ic2Mining.MINING_PIPE_TIP.defaultBlockState(), Block.UPDATE_ALL);
		}

		@Override
		public Drill drill() {
			return MinerBlockEntity.drill(items.get(DRILL_SLOT));
		}

		@Override
		public PipeSlot pipeSlot() {
			ItemStack held = items.get(PIPE_SLOT);
			if (held.isEmpty()) {
				return PipeSlot.NONE;
			}
			if (held.is(Ic2Mining.MINING_PIPE_ITEM)) {
				return PipeSlot.PIPE;
			}
			return held.getItem() instanceof BlockItem ? PipeSlot.BLOCK : PipeSlot.OTHER;
		}

		@Override
		public void takePipe() {
			items.get(PIPE_SLOT).shrink(1);
		}

		/** The block of the item's default state; one item leaves the slot. */
		@Override
		public void placeFromPipeSlot(int x, int y, int z) {
			ItemStack held = items.get(PIPE_SLOT);
			if (held.getItem() instanceof BlockItem blockItem) {
				level.setBlock(new BlockPos(x, y, z), blockItem.getBlock().defaultBlockState(), Block.UPDATE_ALL);
				held.shrink(1);
			}
		}

		/** As 1.95b, the drill spends the whole amount or nothing. */
		@Override
		public void useDrill(int eu) {
			Ic2Electric.use(items.get(DRILL_SLOT), eu, null);
		}

		/**
		 * Redstone dust adds a full {@link MinerRule#CAPACITY} whatever the room, as in 1.2.5; a
		 * single-use battery its {@link SingleUseBatteryItem#ENERGY}; a providing electric item is
		 * discharged by up to {@code room} at {@link MinerRule#CHARGE_TIER}.
		 */
		@Override
		public int drawFromChargeSlot(int room) {
			ItemStack charge = items.get(CHARGE_SLOT);
			if (Ic2Electric.provides(charge)) {
				return Ic2Electric.discharge(charge, room, MinerRule.CHARGE_TIER, false, false);
			}
			if (charge.is(Items.REDSTONE)) {
				charge.shrink(1);
				return MinerRule.CAPACITY;
			}
			if (charge.is(Ic2ElectricItems.SINGLE_USE_BATTERY)) {
				charge.shrink(1);
				return SingleUseBatteryItem.ENERGY;
			}
			return 0;
		}

		@Override
		public int chargeScanner(int amount, int tier) {
			if (amount <= 0) {
				return 0;
			}
			return Ic2Electric.charge(items.get(SCANNER_SLOT), amount, tier, false, false);
		}

		@Override
		public int chargeDrill(int amount, int tier) {
			if (amount <= 0) {
				return 0;
			}
			return Ic2Electric.charge(items.get(DRILL_SLOT), amount, tier, false, false);
		}

		@Override
		public int startLayerScan() {
			return ScannerItem.startLayerScan(items.get(SCANNER_SLOT));
		}

		@Override
		public boolean pumpReady() {
			return readyPump(level) != null;
		}

		@Override
		public boolean pumpBeside() {
			for (Direction side : AROUND) {
				if (level.getBlockEntity(worldPosition.relative(side)) instanceof PumpBlockEntity) {
					return true;
				}
			}
			return false;
		}

		@Override
		public void usePump(Kind source) {
			PumpBlockEntity pump = readyPump(level);
			if (pump != null) {
				pump.pumpThis(source.lava() ? PumpRule.Fluid.LAVA : PumpRule.Fluid.WATER);
			}
		}
	}

	/** The first pump beside the miner, in {@link #AROUND} order, that can take fluid now. */
	private @Nullable PumpBlockEntity readyPump(ServerLevel level) {
		for (Direction side : AROUND) {
			if (level.getBlockEntity(worldPosition.relative(side)) instanceof PumpBlockEntity pump && pump.canHarvest()) {
				return pump;
			}
		}
		return null;
	}

	/** What the drill slot holds, for the rule. */
	static MinerSite.Drill drill(ItemStack stack) {
		if (stack.isEmpty()) {
			return MinerSite.Drill.NONE;
		}
		if (stack.is(Ic2Tools.MINING_DRILL)) {
			return MinerSite.Drill.MINING;
		}
		if (stack.is(Ic2Tools.DIAMOND_DRILL)) {
			return MinerSite.Drill.DIAMOND;
		}
		return MinerSite.Drill.OTHER;
	}

	/**
	 * The charge slot takes what a tier 1 machine's lower slot takes; the scanner slot a scanner;
	 * the pipe slot any block item (mining pipes or a block to put back); the drill slot only the
	 * mining drill and the diamond drill.
	 */
	public static boolean acceptsInSlot(int slot, ItemStack stack) {
		return switch (slot) {
			case CHARGE_SLOT -> ElectricMachineBlockEntity.takesInLowerSlot(stack, MinerRule.CHARGE_TIER);
			case SCANNER_SLOT -> stack.getItem() instanceof ScannerItem;
			case PIPE_SLOT -> stack.getItem() instanceof BlockItem;
			case DRILL_SLOT -> stack.is(Ic2Tools.MINING_DRILL) || stack.is(Ic2Tools.DIAMOND_DRILL);
			default -> false;
		};
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return acceptsInSlot(slot, stack);
	}

	/**
	 * As 1.95b: the bottom the charge slot, the top the pipe slot, the face counter-clockwise from the
	 * front seen from above the drill (west for a miner facing north, on the right of a player looking
	 * at the front), the rest the scanner.
	 */
	@Override
	public int[] getSlotsForFace(Direction side) {
		Direction front = getBlockState().getValue(MachineBlock.FACING);
		if (side == front.getCounterClockWise()) {
			return new int[] {DRILL_SLOT};
		}
		return switch (side) {
			case DOWN -> new int[] {CHARGE_SLOT};
			case UP -> new int[] {PIPE_SLOT};
			default -> new int[] {SCANNER_SLOT};
		};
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
		return MinerMenu.server(containerId, inventory, this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.setEnergy(input.getIntOr(ENERGY_TAG, 0));
		rule.setTarget(input.getIntOr(TARGET_X_TAG, 0), input.getIntOr(TARGET_Y_TAG, MinerRule.NO_TARGET), input.getIntOr(TARGET_Z_TAG, 0));
		rule.setTicker(input.getIntOr(TICKER_TAG, 0));
		rule.setStuckOn(input.getString(STUCK_ON_TAG).orElse(null));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(ENERGY_TAG, rule.energy());
		output.putInt(TARGET_X_TAG, rule.targetX());
		output.putInt(TARGET_Y_TAG, rule.targetY());
		output.putInt(TARGET_Z_TAG, rule.targetZ());
		output.putInt(TICKER_TAG, rule.ticker());
		if (rule.stuckOn() != null) {
			output.putString(STUCK_ON_TAG, rule.stuckOn());
		}
	}
}
