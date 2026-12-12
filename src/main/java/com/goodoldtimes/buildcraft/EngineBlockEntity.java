package com.goodoldtimes.buildcraft;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.energy.CombustionEngineRule;
import com.goodoldtimes.buildcraft.energy.EnergyStage;
import com.goodoldtimes.buildcraft.energy.EngineRule;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.energy.SteamEngineRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/**
 * An engine in the world: carries the rule of its {@link EngineKind} and ties it to the level (the
 * redstone signal, the world time, the receiver in front, the explosion). The rule decides; this
 * class only feeds it and saves it.
 * <p>
 * One slot, for every kind: the fuel of the steam engine, open to automation on every face; the
 * bucket of the combustion engine, closed to it; unused by the redstone engine. Its content spills
 * when the block goes.
 * <p>
 * Saves {@code energy}, {@code progress} and {@code mj} (the store that takes MJ from other
 * engines), the slot in the vanilla container form and, for the steam engine, {@code burnTime} and
 * {@code totalBurnTime}. The client gets the stage, the stroke, the piston speed and the burning look in the
 * update tag when a stroke starts and every {@link #SYNC_PERIOD} ticks; between two, it moves the
 * stroke on by itself.
 */
public class EngineBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	/** The one slot. */
	public static final int SLOT = 0;
	/** World ticks between two syncs when no stroke starts. */
	static final int SYNC_PERIOD = 20;
	private static final String ENERGY_TAG = "energy";
	private static final String PROGRESS_TAG = "progress";
	private static final String MJ_TAG = "mj";
	private static final String STAGE_TAG = "stage";
	private static final String STROKE_TAG = "strokePart";
	private static final String SPEED_TAG = "pistonSpeed";
	private static final String BURNING_TAG = "burning";
	private static final String BURN_TIME_TAG = "burnTime";
	private static final String TOTAL_BURN_TIME_TAG = "totalBurnTime";
	private static final int[] ALL_SLOTS = {SLOT};
	private static final int[] NO_SLOTS = {};

	private final EngineKind kind;
	private final EngineRule rule;
	private NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
	/** Client side: what the last sync said. */
	private EnergyStage syncedStage = EnergyStage.BLUE;
	private float syncedSpeed;
	private boolean syncedBurning;

	public EngineBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftEnergy.BLOCK_ENTITY, pos, state);
		this.kind = state.getBlock() instanceof EngineBlock block ? block.kind() : EngineKind.REDSTONE;
		this.rule = kind.createRule(this);
		rule.setFacing(side(state.getValue(EngineBlock.FACING)));
	}

	public EngineKind kind() {
		return kind;
	}

	/** The rule of the engine's kind (gametests read and push it). */
	public EngineRule rule() {
		return rule;
	}

	private boolean client() {
		return level != null && level.isClientSide();
	}

	/** The colour of the engine: the rule's on the server, the last synced one on the client. */
	public EnergyStage stage() {
		return client() ? syncedStage : rule.stage();
	}

	/** Where the piston is in its stroke, 0 to 1. */
	public float progress() {
		return rule.progress();
	}

	/** Whether the engine looks lit: the rule's on the server, the last synced one on the client. */
	public boolean burning() {
		return client() ? syncedBurning : rule.burning();
	}

	/** Server ticker: one tick of the rule with the level's signal, time and receiver in front. */
	@SuppressWarnings("deprecation")
	public static void serverTick(Level level, BlockPos pos, BlockState state, EngineBlockEntity engine) {
		if (engine.getBlockState() != state) {
			// turned inside its own placement: the chunk handed the block entity the state from before the turn
			engine.setBlockState(state);
		}
		Direction facing = state.getValue(EngineBlock.FACING);
		MjReceiver front = BuildCraftEnergy.MJ.find(level, pos.relative(facing), null);
		int savedBefore = engine.savedState();
		boolean started = engine.rule.tick(level.hasNeighborSignal(pos), level.getGameTime(), front);
		if (engine.isRemoved()) {
			// it blew up
			return;
		}
		if (engine.savedState() != savedBefore) {
			engine.setChanged();
		}
		if (started || level.getGameTime() % SYNC_PERIOD == 0) {
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
		}
	}

	/** Client ticker: the stroke goes on at the synced speed and stops past the end. */
	public static void clientTick(Level level, BlockPos pos, BlockState state, EngineBlockEntity engine) {
		EngineRule rule = engine.rule;
		if (rule.strokePart() != EngineRule.IDLE) {
			rule.setProgress(rule.progress() + engine.syncedSpeed);
			if (rule.progress() > 1.0F) {
				rule.setStrokePart(EngineRule.IDLE);
			}
		}
	}

	/** The rule's explosion: at the block's centre, the range as power, breaking blocks (the engine with them). */
	void explode(int range) {
		if (level instanceof ServerLevel serverLevel) {
			serverLevel.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, range,
					Level.ExplosionInteraction.BLOCK);
		}
	}

	/** A digest of what is saved besides the slot, to mark the block changed only when it moved. */
	private int savedState() {
		int state = Objects.hash(rule.energy(), rule.progress(), rule.buffer().stored());
		if (rule instanceof SteamEngineRule steam) {
			state = Objects.hash(state, steam.burnTime(), steam.totalBurnTime());
		}
		return state;
	}

	/**
	 * The steam rule's fuel: the furnace burn ticks of the slot's item (its {@code cooking_fuel}
	 * component, resolved as the furnace does), and that item consumed; the last item of a stack
	 * leaves its crafting remainder (a lava bucket leaves the empty bucket). 0, and nothing taken,
	 * when the item is no fuel.
	 */
	int takeFuel() {
		ItemStack stack = items.get(SLOT);
		if (stack.isEmpty() || !(level instanceof ServerLevel serverLevel)) {
			return 0;
		}
		int ticks = ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, getLootContext(serverLevel), 0);
		if (ticks <= 0) {
			return 0;
		}
		ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
		if (stack.getCount() == 1 && remainder != null) {
			items.set(SLOT, remainder.create());
		} else {
			stack.shrink(1);
		}
		setChanged();
		return ticks;
	}

	/** The combustion rule's bucket step: empties a full bucket of the slot into a tank. */
	void tryBucket(CombustionEngineRule combustion) {
	}

	/** The facing is a block state property: every change reaches the rule. */
	@Override
	@SuppressWarnings("deprecation")
	public void setBlockState(BlockState state) {
		super.setBlockState(state);
		rule.setFacing(side(state.getValue(EngineBlock.FACING)));
	}

	private static MjSide side(Direction direction) {
		return switch (direction) {
			case DOWN -> MjSide.DOWN;
			case UP -> MjSide.UP;
			case NORTH -> MjSide.NORTH;
			case SOUTH -> MjSide.SOUTH;
			case WEST -> MjSide.WEST;
			case EAST -> MjSide.EAST;
		};
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(1, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.setEnergy(input.getIntOr(ENERGY_TAG, 0));
		rule.setProgress(input.getFloatOr(PROGRESS_TAG, 0.0F));
		rule.buffer().setStored(input.getFloatOr(MJ_TAG, 0.0F));
		rule.setFacing(side(getBlockState().getValue(EngineBlock.FACING)));
		if (rule instanceof SteamEngineRule steam) {
			steam.setBurnTime(input.getIntOr(BURN_TIME_TAG, 0));
			steam.setTotalBurnTime(input.getIntOr(TOTAL_BURN_TIME_TAG, 0));
		}
		// only in the update tag
		rule.setStrokePart(input.getIntOr(STROKE_TAG, EngineRule.IDLE));
		syncedStage = input.getString(STAGE_TAG).map(EngineBlockEntity::stageNamed).orElse(EnergyStage.BLUE);
		syncedSpeed = input.getFloatOr(SPEED_TAG, 0.0F);
		syncedBurning = input.getBooleanOr(BURNING_TAG, false);
	}

	private static EnergyStage stageNamed(String name) {
		for (EnergyStage stage : EnergyStage.values()) {
			if (stage.name().equals(name)) {
				return stage;
			}
		}
		return EnergyStage.BLUE;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(ENERGY_TAG, rule.energy());
		output.putFloat(PROGRESS_TAG, rule.progress());
		output.putFloat(MJ_TAG, rule.buffer().stored());
		ContainerHelper.saveAllItems(output, items);
		if (rule instanceof SteamEngineRule steam) {
			output.putInt(BURN_TIME_TAG, steam.burnTime());
			output.putInt(TOTAL_BURN_TIME_TAG, steam.totalBurnTime());
		}
	}

	/** The steam engine's slot takes and gives on every face; the other kinds expose none. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return kind == EngineKind.STEAM ? ALL_SLOTS : NO_SLOTS;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return kind == EngineKind.STEAM && canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return kind == EngineKind.STEAM;
	}

	@Override
	public int getContainerSize() {
		return items.size();
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	/** {@code container.good-old-times.<kind>}. */
	@Override
	protected Component getDefaultName() {
		return Component.translatable("container." + GoodOldTimes.MOD_ID + "." + kind.id());
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return EngineMenu.server(containerId, inventory, this);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			output.putString(STAGE_TAG, rule.stage().name());
			output.putFloat(PROGRESS_TAG, rule.progress());
			output.putInt(STROKE_TAG, rule.strokePart());
			output.putFloat(SPEED_TAG, rule.pistonSpeed());
			output.putBoolean(BURNING_TAG, rule.burning());
			return output.buildResult();
		}
	}
}
