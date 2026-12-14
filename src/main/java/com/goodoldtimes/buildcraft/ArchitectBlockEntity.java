package com.goodoldtimes.buildcraft;

import java.util.OptionalInt;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.builders.Blueprint;
import com.goodoldtimes.buildcraft.builders.BlueprintName;
import com.goodoldtimes.buildcraft.builders.Box;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The architect table in the world ({@code docs/modpack/buildcraft-plantas.md}). On its first
 * server tick it takes the box of the area provider beside it ({@link AreaProvider#nearby}) and
 * takes the provider out of the world. With a blank template or blueprint in slot 0 and slot 1
 * empty it computes for {@link #COMPUTING_TICKS} ticks, then captures the box: a template marks
 * "block" or "no block" for each cell (swapped while the table gets redstone power), a blueprint
 * keeps each block through {@link BlueprintBlockRules#capture}. The capture takes the typed name,
 * is anchored at the table and turned by the table's facing, and is always stored anew in the
 * world's {@link BlueprintStore}; the item, written with the entry's number and name, moves to slot 1.
 * A box the store refuses (above 64 on an axis) leaves the blank item in slot 0 and stops the work.
 *
 * <p>Saves {@code lastTemplateId} (the last number stored; nothing reads it, as in the original),
 * {@code computingTime}, {@code isComputing}, {@code box}, the slots ({@code Items}) and {@code name}.
 * The update tag carries the box and the name; the progress goes through the menu.
 */
public class ArchitectBlockEntity extends BaseContainerBlockEntity implements ExtendedMenuProvider<BlockPos> {
	/** Slots: 0 takes the blank item, 1 gives the written one. */
	public static final int SLOTS = 2;
	public static final int INPUT_SLOT = 0;
	public static final int OUTPUT_SLOT = 1;
	/** Ticks of computing before a capture. */
	public static final int COMPUTING_TICKS = 200;
	private static final String LAST_ID_TAG = "lastTemplateId";
	private static final String COMPUTING_TIME_TAG = "computingTime";
	private static final String IS_COMPUTING_TAG = "isComputing";
	private static final String BOX_TAG = "box";
	private static final String NAME_TAG = "name";

	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	private @Nullable Box box;
	private boolean computing;
	private int computingTime;
	private int lastTemplateId;
	private String name = "";
	/** Whether this instance already looked for an area provider (once per load, as the original's first tick). */
	private boolean initialized;

	public ArchitectBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftBlueprints.ARCHITECT_TABLE_BLOCK_ENTITY, pos, state);
	}

	/** The box the table captures, in world coordinates; null before a provider gave one. */
	public @Nullable Box box() {
		return box;
	}

	/** Ticks computed so far, 0 to {@link #COMPUTING_TICKS}. */
	public int computingTime() {
		return computingTime;
	}

	public boolean isComputing() {
		return computing;
	}

	/** The name the next capture takes; empty for none. */
	public String name() {
		return name;
	}

	/** The number of the last capture stored; nothing reads it. */
	public int lastTemplateId() {
		return lastTemplateId;
	}

	/** Sets the name of the next capture, cleaned by {@link BlueprintName#clean}. */
	public void setName(String typed) {
		String cleaned = BlueprintName.clean(typed);
		if (!cleaned.equals(name)) {
			name = cleaned;
			setChanged();
			sync();
		}
	}

	/** Server ticker: takes the box once, then counts and captures. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, ArchitectBlockEntity table) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		if (!table.initialized) {
			table.initialized = true;
			table.takeBox(server);
		}
		if (table.computing) {
			if (table.computingTime < COMPUTING_TICKS) {
				table.computingTime++;
				table.setChanged();
			} else {
				table.capture(server);
			}
		}
	}

	private void takeBox(ServerLevel server) {
		if (box != null) {
			return;
		}
		AreaProvider provider = AreaProvider.nearby(server, worldPosition);
		if (provider != null) {
			box = provider.box();
			provider.removeFromWorld();
			setChanged();
			sync();
			updateComputing();
		}
	}

	/** Captures the box onto the item of slot 0 when slot 1 is free. */
	private void capture(ServerLevel server) {
		ItemStack input = items.get(INPUT_SLOT);
		if (box == null || !items.get(OUTPUT_SLOT).isEmpty() || !(input.getItem() instanceof BlueprintItem item)) {
			return;
		}
		Blueprint<?> result = item.kind() == Blueprint.Kind.TEMPLATE ? captureTemplate(server, box) : captureBlueprint(server, box);
		BlueprintStore store = BlueprintStore.get(server.getServer());
		OptionalInt number = store.store(result);
		if (number.isEmpty()) {
			computing = false;
			computingTime = 0;
			setChanged();
			return;
		}
		lastTemplateId = number.getAsInt();
		ItemStack written = input.copy();
		BlueprintItem.write(written, lastTemplateId, store.get(lastTemplateId).orElseThrow().name());
		items.set(OUTPUT_SLOT, written);
		items.set(INPUT_SLOT, ItemStack.EMPTY);
		updateComputing();
		setChanged();
	}

	private Blueprint<Boolean> captureTemplate(ServerLevel server, Box area) {
		boolean powered = server.hasNeighborSignal(worldPosition);
		Blueprint<Boolean> result = Blueprint.captureTemplate(area.sizeX(), area.sizeY(), area.sizeZ(),
				(x, y, z) -> !server.getBlockState(new BlockPos(area.xMin() + x, area.yMin() + y, area.zMin() + z)).isAir(), powered);
		place(result, area);
		result.rotateLeft(leftTurns(), cell -> cell);
		return result;
	}

	private Blueprint<BlueprintCell> captureBlueprint(ServerLevel server, Box area) {
		Blueprint<BlueprintCell> result = Blueprint.captureBlueprint(area.sizeX(), area.sizeY(), area.sizeZ(),
				(x, y, z) -> BlueprintBlockRules.capture(server, new BlockPos(area.xMin() + x, area.yMin() + y, area.zMin() + z)));
		place(result, area);
		result.rotateLeft(leftTurns(), BlueprintBlockRules::rotateLeft);
		return result;
	}

	/** The typed name and the anchor at the table. */
	private void place(Blueprint<?> result, Box area) {
		result.setName(name);
		result.anchorAtTable(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), area.xMin(), area.yMin(), area.zMin());
	}

	private int leftTurns() {
		Direction front = getBlockState().hasProperty(ArchitectBlock.FACING) ? getBlockState().getValue(ArchitectBlock.FACING) : Direction.WEST;
		return Blueprint.captureLeftTurns(front.getStepX(), front.getStepZ());
	}

	/**
	 * Starts or stops the work after the slots changed, as the original: with a box, a table at rest
	 * starts (from 0) when slot 0 holds a blank item and slot 1 is empty; a working table stops (back
	 * to 0) only when slot 0 no longer holds a blank item.
	 */
	private void updateComputing() {
		if (box == null) {
			return;
		}
		boolean blank = BlueprintItem.isBlank(items.get(INPUT_SLOT));
		if (!computing) {
			computing = blank && items.get(OUTPUT_SLOT).isEmpty();
			computingTime = 0;
		} else if (!blank) {
			computing = false;
			computingTime = 0;
		}
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		super.setItem(slot, stack);
		updateComputing();
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		ItemStack removed = super.removeItem(slot, amount);
		updateComputing();
		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		ItemStack removed = super.removeItemNoUpdate(slot);
		updateComputing();
		return removed;
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public int getContainerSize() {
		return SLOTS;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("container." + GoodOldTimes.MOD_ID + "." + BuildCraftBlueprints.ARCHITECT_TABLE_ID);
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
		return ArchitectMenu.server(containerId, inventory, this);
	}

	/** The screen finds the table by its position. */
	@Override
	public BlockPos getScreenOpeningData(ServerPlayer player) {
		return worldPosition;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		lastTemplateId = input.getIntOr(LAST_ID_TAG, 0);
		computingTime = input.getIntOr(COMPUTING_TIME_TAG, 0);
		computing = input.getBooleanOr(IS_COMPUTING_TAG, false);
		box = input.getIntArray(BOX_TAG).filter(v -> v.length == 6).map(v -> new Box(v[0], v[1], v[2], v[3], v[4], v[5])).orElse(null);
		name = input.getStringOr(NAME_TAG, "");
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(LAST_ID_TAG, lastTemplateId);
		output.putInt(COMPUTING_TIME_TAG, computingTime);
		output.putBoolean(IS_COMPUTING_TAG, computing);
		writeDrawn(output);
	}

	/** The box (when there is one) and the name, as the client reads them. */
	private void writeDrawn(ValueOutput output) {
		if (box != null) {
			output.putIntArray(BOX_TAG, new int[] { box.xMin(), box.yMin(), box.zMin(), box.xMax(), box.yMax(), box.zMax() });
		}
		output.putString(NAME_TAG, name);
	}

	private void sync() {
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** The box and the name only. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			writeDrawn(output);
			return output.buildResult();
		}
	}
}
