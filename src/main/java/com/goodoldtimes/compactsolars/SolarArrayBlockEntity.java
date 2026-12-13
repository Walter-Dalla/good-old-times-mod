package com.goodoldtimes.compactsolars;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.GeneratorBlockEntity;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2Energy;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSource;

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
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A solar array in the world: the {@link SolarArrayRule} of its kind, the slot of the item it
 * charges, and a source of the EU network on every face (a sink on none). Saves only the slot.
 * <p>
 * The rule is made on the first server tick, its start phase drawn from the level's random (not
 * saved: a reloaded array draws a new one).
 */
public class SolarArrayBlockEntity extends BaseContainerBlockEntity implements EuSource, WorldlyContainer {
	/** The one slot, for an electric item to charge. */
	public static final int SLOT = 0;
	/** The 1.2.5 slot held stacks of up to 64. */
	private static final int MAX_STACK = 64;
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	private static final int[] EVERY_FACE = {SLOT};

	private final SolarArrayKind kind;
	private NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
	private @Nullable SolarArrayRule rule;

	public SolarArrayBlockEntity(BlockPos pos, BlockState state) {
		super(CompactSolars.BLOCK_ENTITY, pos, state);
		this.kind = state.getBlock() instanceof SolarArrayBlock block ? block.kind() : SolarArrayKind.LV;
	}

	public SolarArrayKind kind() {
		return kind;
	}

	/** Whether the sun was visible at the last look; false before the first. */
	public boolean sun() {
		return rule != null && rule.sun();
	}

	/**
	 * Gametests only: the rule starts over with {@code phase} (0 … 63) as its start phase, so the
	 * first look comes on tick {@code phase + 1} from now.
	 */
	public void setPhaseForTest(int phase) {
		rule = newRule(phase);
	}

	private SolarArrayRule newRule(int phase) {
		return new SolarArrayRule(kind, phase, this::sunVisible);
	}

	/** Day, open sky over the block above, no rain unless the biome has none: the IC2 solar panel's test. */
	private boolean sunVisible() {
		return level instanceof ServerLevel serverLevel && GeneratorBlockEntity.sunVisible(serverLevel, worldPosition.above());
	}

	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return true;
	}

	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return false;
	}

	/** The kind's output, the largest packet it sends. */
	@Override
	public int maxOutput() {
		return kind.output();
	}

	/**
	 * Server ticker: in a dimension with sky light, one tick of the rule; the item in the slot is
	 * charged at the kind's tier and what it leaves goes out as one packet.
	 */
	public static void serverTick(Level level, BlockPos pos, BlockState state, SolarArrayBlockEntity array) {
		if (!(level instanceof ServerLevel serverLevel) || !level.dimensionType().hasSkyLight()) {
			return;
		}
		if (array.rule == null) {
			array.rule = array.newRule(level.getRandom().nextInt(SolarArrayRule.COUNTER_RESET));
		}
		array.rule.tick(amount -> array.charge(amount),
				amount -> Ic2Energy.network(serverLevel).emit(Ic2Energy.euPos(pos), amount));
	}

	/** Charges the item in the slot with up to {@code amount} EU; returns what it took. */
	private int charge(int amount) {
		int taken = Ic2Electric.charge(items.get(SLOT), amount, kind.tier(), false, false);
		if (taken > 0) {
			setChanged();
		}
		return taken;
	}

	/** The slot takes an electric item, of any tier: one the array cannot charge just stays there. */
	public static boolean acceptsInSlot(ItemStack stack) {
		return Ic2Electric.isElectric(stack);
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return acceptsInSlot(stack);
	}

	/** Hoppers reach the slot through every face. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return EVERY_FACE;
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
	public int getMaxStackSize() {
		return MAX_STACK;
	}

	@Override
	public boolean stillValid(Player player) {
		return level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= MAX_USE_DISTANCE_SQR;
	}

	@Override
	public int getContainerSize() {
		return items.size();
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
		return SolarArrayMenu.server(containerId, inventory, this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(1, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
	}
}
