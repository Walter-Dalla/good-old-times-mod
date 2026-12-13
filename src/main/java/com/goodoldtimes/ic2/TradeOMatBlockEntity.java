package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.device.TradeRule;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The trade-o-mat ({@code docs/modpack/industrialcraft-2-pessoais.md} § Máquina de troca): the
 * four slots of {@link TradeRule}, an owner (the first player to use it, as the safe), a trade
 * counter, and every tick a trade against the stocks beside it. Hoppers and pipes reach the
 * payment slot from every face but the bottom, and take the goods from the bottom. Saved as the
 * vanilla container ({@code Items}) plus {@code owner}, {@code owner_name} and
 * {@code total_trades}.
 */
public class TradeOMatBlockEntity extends BaseContainerBlockEntity
		implements WorldlyContainer, MachineBlock.Ticking, ExtendedMenuProvider<Boolean> {
	public static final int SLOTS = TradeRule.SLOTS;
	/** The faces tried for a stock, in the 1.2.5 order: west, east, down, up, north, south. */
	private static final Direction[] STOCK_ORDER = {Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP, Direction.NORTH,
			Direction.SOUTH};
	private static final int[] BOTTOM = {TradeRule.GOODS};
	private static final int[] OTHER_FACES = {TradeRule.PAYMENT};
	private static final String OWNER = "owner";
	private static final String OWNER_NAME = "owner_name";
	private static final String TOTAL_TRADES = "total_trades";

	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	private @Nullable UUID owner;
	private String ownerName = "";
	private int totalTrades;
	/** The offered items in the stocks, recounted when a customer opens the screen and after a trade; not saved. */
	private int stock;

	public TradeOMatBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Personal.TRADE_O_MAT_ENTITY, pos, state);
	}

	/** The owner's account id; {@code null} while nobody has used the machine. */
	public @Nullable UUID owner() {
		return owner;
	}

	/** The owner's name when the machine was claimed; empty while it has no owner. */
	public String ownerName() {
		return ownerName;
	}

	/** Trades done since the machine was made. */
	public int totalTrades() {
		return totalTrades;
	}

	/** The offered items in the stocks at the last count. */
	public int stock() {
		return stock;
	}

	/**
	 * Whether {@code player} uses the machine as its owner. A machine with no owner takes
	 * {@code player} as its owner; the owner and an operator count as the owner; anyone else is a
	 * customer (no message: the machine is for them too).
	 */
	public boolean canAccess(Player player) {
		if (owner == null) {
			owner = player.getUUID();
			ownerName = player.getScoreboardName();
			setChanged();
			return true;
		}
		return PersonalBlock.isOwner(player, owner);
	}

	/** Whether the wrench may take the machine out for {@code player}: only for its owner. */
	public boolean wrenchCanRemove(Player player) {
		return canAccess(player);
	}

	@Override
	public void serverTick(ServerLevel level) {
		TradeRule.Stack demand = stack(items.get(TradeRule.DEMAND));
		TradeRule.Stack offer = stack(items.get(TradeRule.OFFER));
		TradeRule.Stack payment = stack(items.get(TradeRule.PAYMENT));
		TradeRule.Stack goods = stack(items.get(TradeRule.GOODS));
		if (!TradeRule.ready(demand, offer, payment, goods)) {
			return;
		}
		for (Container target : stocks(level)) {
			TradeRule.Trade trade = TradeRule.trade(demand, offer, payment, goods, stacks(target));
			if (trade.trades() > 0) {
				perform(target, trade);
				totalTrades += trade.trades();
				setChanged();
				Ic2Sounds.play(level, worldPosition, Ic2Sounds.O_MAT);
				countStock();
				return;
			}
		}
	}

	private void perform(Container target, TradeRule.Trade trade) {
		ItemStack paid = items.get(TradeRule.PAYMENT).split(trade.paid());
		ItemStack taken = take(target, items.get(TradeRule.OFFER), trade.goods());
		ItemStack goods = items.get(TradeRule.GOODS);
		if (goods.isEmpty()) {
			items.set(TradeRule.GOODS, taken);
		} else {
			goods.grow(taken.getCount());
		}
		putIn(target, paid);
		target.setChanged();
	}

	/** Takes {@code count} items like {@code sample} out of {@code target}, from the first slot on. */
	private static ItemStack take(Container target, ItemStack sample, int count) {
		int taken = 0;
		for (int slot = 0; slot < target.getContainerSize() && taken < count; slot++) {
			ItemStack held = target.getItem(slot);
			if (!held.isEmpty() && ItemStack.isSameItemSameComponents(held, sample)) {
				int moved = Math.min(count - taken, held.getCount());
				held.shrink(moved);
				taken += moved;
				if (held.isEmpty()) {
					target.setItem(slot, ItemStack.EMPTY);
				}
			}
		}
		return sample.copyWithCount(taken);
	}

	/** Puts {@code stack} into {@code target}: onto equal stacks first, then into empty slots. */
	private static void putIn(Container target, ItemStack stack) {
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
			if (target.getItem(slot).isEmpty()) {
				target.setItem(slot, stack.split(Math.min(stack.getCount(), stack.getMaxStackSize())));
			}
		}
	}

	/** Recounts {@link #stock}: the offered items in every stock beside the machine. */
	public void countStock() {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		TradeRule.Stack offer = stack(items.get(TradeRule.OFFER));
		int count = 0;
		for (Container target : stocks(serverLevel)) {
			count += TradeRule.available(offer, stacks(target));
		}
		stock = count;
	}

	/**
	 * The inventories beside the machine that count as a stock, in {@link #STOCK_ORDER}: at least
	 * {@link TradeRule#MIN_STOCK_SLOTS} slots, and a personal safe only with the machine's owner.
	 */
	private List<Container> stocks(ServerLevel level) {
		List<Container> stocks = new ArrayList<>();
		for (Direction side : STOCK_ORDER) {
			if (level.getBlockEntity(worldPosition.relative(side)) instanceof Container target
					&& target.getContainerSize() >= TradeRule.MIN_STOCK_SLOTS
					&& !(target instanceof PersonalSafeBlockEntity safe && !Objects.equals(safe.owner(), owner))) {
				stocks.add(target);
			}
		}
		return stocks;
	}

	private static List<TradeRule.@Nullable Stack> stacks(Container target) {
		List<TradeRule.@Nullable Stack> stacks = new ArrayList<>(target.getContainerSize());
		for (int slot = 0; slot < target.getContainerSize(); slot++) {
			stacks.add(stack(target.getItem(slot)));
		}
		return stacks;
	}

	private static TradeRule.@Nullable Stack stack(ItemStack stack) {
		return stack.isEmpty() ? null : new TradeRule.Stack(ItemVariant.of(stack), stack.getCount(), stack.getMaxStackSize());
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.DOWN ? BOTTOM.clone() : OTHER_FACES.clone();
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return slot == TradeRule.PAYMENT && side != Direction.DOWN;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot == TradeRule.GOODS && side == Direction.DOWN;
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

	/** The owner's shape for whom {@link #canAccess} lets in, the customer's for anyone else, who sees the stock counted now. */
	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		boolean asOwner = canAccess(inventory.player);
		if (!asOwner) {
			countStock();
		}
		return TradeOMatMenu.server(containerId, inventory, this, asOwner);
	}

	/** The shape the screen opens in; the same answer as {@link #createMenu}, since the first call already claimed an unowned machine. */
	@Override
	public Boolean getScreenOpeningData(ServerPlayer player) {
		return canAccess(player);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		owner = input.read(OWNER, UUIDUtil.CODEC).orElse(null);
		ownerName = input.getStringOr(OWNER_NAME, "");
		totalTrades = input.getIntOr(TOTAL_TRADES, 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.storeNullable(OWNER, UUIDUtil.CODEC, owner);
		output.putString(OWNER_NAME, ownerName);
		output.putInt(TOTAL_TRADES, totalTrades);
	}
}
