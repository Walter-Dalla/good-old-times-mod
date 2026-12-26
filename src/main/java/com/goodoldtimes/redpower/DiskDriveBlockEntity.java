package com.goodoldtimes.redpower;

import java.nio.ByteBuffer;

import com.goodoldtimes.redpower.control.DiskRule;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.redpower.wiring.WireMask;
import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The disk drive of the computer: a device of the bus with one slot, open to pipes on every face. Anything goes into the
 * slot, as in the original, and what is no disk is thrown out through the front at the next tick.
 */
public class DiskDriveBlockEntity extends BlockEntity implements Container, WireWorld.PlainNode, BusDevice {
	private static final String DISK = "disk";
	private static final String BUFFER = "buffer";
	private static final String SECTOR = "sector";
	private static final String COMMAND = "command";
	private static final String LIT = "lit";
	private static final String ADDRESS = "address";
	private static final int FIRST_ADDRESS = 2;
	private static final int LARGEST_ADDRESS = 255;
	private static final int LARGEST_STACK = 64;
	private static final double EJECT_SPEED = 0.3;
	private static final int EJECT_PICKUP_DELAY = 10;

	/** Joins a ribbon cable on any face of a block beside it, and gives and reads no signal. */
	private static final SignalNode NODE = new SignalNode() {
		@Override
		public int offered() {
			return WireMask.ALL_EDGES;
		}

		@Override
		public int connectClass(int face) {
			return WireClass.RIBBON;
		}

		@Override
		public int cornerMode() {
			return 0;
		}

		@Override
		public int powering(int channel) {
			return 0;
		}

		@Override
		public void inputChanged() {
		}
	};

	private final DiskRule rule = new DiskRule();
	private ItemStack disk = ItemStack.EMPTY;
	private int address = FIRST_ADDRESS;

	public DiskDriveBlockEntity(BlockPos pos, BlockState state) {
		super(RedPowerDisks.DISK_DRIVE_ENTITY, pos, state);
	}

	@Override
	public SignalNode signalNode() {
		return NODE;
	}

	@Override
	public int address() {
		return address;
	}

	@Override
	public void address(int address) {
		this.address = address & LARGEST_ADDRESS;
		setChanged();
	}

	@Override
	public int read(int register) {
		return rule.read(register);
	}

	@Override
	public void write(int register, int value) {
		rule.write(register, value);
		level.blockEntityChanged(worldPosition);
	}

	void serverTick(ServerLevel server) {
		if (!disk.isEmpty() && !(disk.getItem() instanceof DiskItem)) {
			eject(server);
		}
		if (rule.tick(DiskFiles.of(server, disk))) {
			server.blockEntityChanged(worldPosition);
		}
		showState();
	}

	/** Takes one disk out of a stack; false, and nothing taken, when something is in the drive. */
	boolean insert(ItemStack stack) {
		if (!disk.isEmpty()) {
			return false;
		}
		setItem(0, stack.split(1));
		showState();
		return true;
	}

	/** Throws what is in the drive out through the front, unless the drive is at work. */
	boolean release(ServerLevel server) {
		if (disk.isEmpty() || rule.active()) {
			return false;
		}
		eject(server);
		showState();
		return true;
	}

	private void eject(ServerLevel server) {
		Direction front = getBlockState().getValue(DiskDriveBlock.FACING);
		Vec3 at = Vec3.atCenterOf(worldPosition.relative(front));
		Vec3 speed = front.getUnitVec3().scale(EJECT_SPEED);
		ItemEntity item = new ItemEntity(server, at.x, at.y, at.z, disk, speed.x, speed.y, speed.z);
		item.setPickUpDelay(EJECT_PICKUP_DELAY);
		disk = ItemStack.EMPTY;
		setChanged();
		server.addFreshEntity(item);
	}

	/** What the front shows. The neighbours are not asked: nothing of theirs hangs on it. */
	private void showState() {
		BlockState state = getBlockState();
		BlockState shown = state.setValue(DiskDriveBlock.DISK, !disk.isEmpty()).setValue(DiskDriveBlock.ACTIVE, rule.active());
		if (shown != state) {
			level.setBlock(worldPosition, shown, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	@Override
	public int getContainerSize() {
		return 1;
	}

	@Override
	public int getMaxStackSize() {
		return LARGEST_STACK;
	}

	@Override
	public boolean isEmpty() {
		return disk.isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		return disk;
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		ItemStack taken = disk.split(count);
		if (!taken.isEmpty()) {
			setChanged();
		}
		return taken;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		ItemStack taken = disk;
		disk = ItemStack.EMPTY;
		return taken;
	}

	/** Does no more than hold the stack: a pipe may put one here only to see whether it fits. */
	@Override
	public void setItem(int slot, ItemStack stack) {
		disk = stack;
		disk.limitSize(getMaxStackSize(stack));
		setChanged();
	}

	@Override
	public boolean stillValid(Player player) {
		return Container.stillValidBlockEntity(this, player);
	}

	@Override
	public void clearContent() {
		disk = ItemStack.EMPTY;
		setChanged();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		disk = input.read(DISK, ItemStack.CODEC).orElse(ItemStack.EMPTY);
		byte[] buffer = input.read(BUFFER, Codec.BYTE_BUFFER).map(saved -> {
			byte[] bytes = new byte[saved.remaining()];
			saved.duplicate().get(bytes);
			return bytes;
		}).orElseGet(() -> new byte[DiskRule.SECTOR]);
		rule.restore(buffer, input.getIntOr(SECTOR, 0), input.getIntOr(COMMAND, DiskRule.DONE), input.getIntOr(LIT, 0));
		address = input.getIntOr(ADDRESS, FIRST_ADDRESS) & LARGEST_ADDRESS;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (!disk.isEmpty()) {
			output.store(DISK, ItemStack.CODEC, disk);
		}
		output.store(BUFFER, Codec.BYTE_BUFFER, ByteBuffer.wrap(rule.buffer()));
		output.putInt(SECTOR, rule.sector());
		output.putInt(COMMAND, rule.command());
		output.putInt(LIT, rule.lit());
		output.putInt(ADDRESS, address);
	}
}
