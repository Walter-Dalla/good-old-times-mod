package com.goodoldtimes.logisticspipes;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.logisticspipes.logic.SupplierRule;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Registers the three supplier pipes of Logistics Pipes, and holds what their logics share. */
public final class LogisticsSupplying {
	/** The screen of a supplier pipe, {@code good-old-times:logistics_supplier}. */
	public static final ExtendedMenuType<StockMenu, StockMenu.Opening> SUPPLIER_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("logistics_supplier"), new ExtendedMenuType<>(LogisticsSupplying::supplierMenu, StockMenu.Opening.STREAM_CODEC));

	/** The screen of a liquid supplier pipe, {@code good-old-times:logistics_liquid_supplier}. */
	public static final ExtendedMenuType<StockMenu, StockMenu.Opening> LIQUID_SUPPLIER_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("logistics_liquid_supplier"), new ExtendedMenuType<>(LogisticsSupplying::liquidSupplierMenu, StockMenu.Opening.STREAM_CODEC));

	private LogisticsSupplying() {
	}

	private static StockMenu supplierMenu(int containerId, Inventory inventory, StockMenu.Opening opening) {
		return StockMenu.client(SUPPLIER_MENU, containerId, inventory, opening);
	}

	private static StockMenu liquidSupplierMenu(int containerId, Inventory inventory, StockMenu.Opening opening) {
		return StockMenu.client(LIQUID_SUPPLIER_MENU, containerId, inventory, opening);
	}

	/** Called from {@code LogisticsPipes.register()}. */
	public static void register() {
		PipeLogics.register(LogisticsPipeKind.SUPPLIER, SupplierLogic::new);
		PipeLogics.register(LogisticsPipeKind.BUILDER_SUPPLIER, BuilderSupplierLogic::new);
		PipeLogics.register(LogisticsPipeKind.LIQUID_SUPPLIER, LiquidSupplierLogic::new);
	}

	/**
	 * A pipe that asks the network by itself, in rounds {@link SupplierRule#PERIOD} ticks apart, and
	 * remembers what was accepted and has not come. The wait starts again when an item comes, so that
	 * the next round finds it in its inventory.
	 * <p>
	 * What is lost where no pipe tells it stays counted, so after {@link SupplierRule#FORGET_AFTER}
	 * ticks with something on the way and nothing coming the whole count is forgotten, and the next
	 * round asks again. Only the ticks this pipe runs count: in an unloaded chunk the items on their
	 * way stand still too.
	 * <p>
	 * Saves {@code onTheWay}, a list of {@code item} and {@code count}, and with it
	 * {@code sinceArrival}, those ticks.
	 */
	abstract static class Requester extends PipeLogic {
		private static final String ON_THE_WAY_TAG = "onTheWay";
		private static final String ITEM_TAG = "item";
		private static final String COUNT_TAG = "count";
		private static final String SINCE_ARRIVAL_TAG = "sinceArrival";

		/** Only counts of 1 or more. */
		private final Map<ItemKey, Integer> onTheWay = new HashMap<>();
		private int untilRound;
		/** Ticks run with something on the way since the last arrival; means nothing while nothing is. */
		private int sinceArrival;
		private int forgetAfter = SupplierRule.FORGET_AFTER;

		Requester(PipeHost host) {
			super(host);
		}

		/** Compares what is wanted with what there is, and requests the difference. */
		abstract void round();

		@Override
		public void tick() {
			if (!onTheWay.isEmpty() && SupplierRule.forgets(++sinceArrival, forgetAfter)) {
				onTheWay.clear();
				host.changed();
			}
			if (--untilRound <= 0) {
				round();
				untilRound = SupplierRule.PERIOD;
				if (!onTheWay.isEmpty()) {
					// For sinceArrival, which grows without marking the pipe each tick.
					host.changed();
				}
			}
		}

		/** Test only: another wait than {@link SupplierRule#FORGET_AFTER}, for this pipe until it is loaded again. */
		public void setForgetAfterForTest(int ticks) {
			forgetAfter = ticks;
		}

		/** How many of an item were requested and have neither come, nor been lost, nor been given up by who was to send them. */
		public int onTheWay(ItemKey item) {
			return onTheWay.getOrDefault(item, 0);
		}

		/** Forgets what is on the way of every item but these. */
		void forgetOthers(Set<ItemKey> items) {
			onTheWay.keySet().retainAll(items);
		}

		/**
		 * Asks the network for what is missing.
		 *
		 * @param needed  nothing is asked below 1
		 * @param partial whether less will do
		 * @return false when it was refused
		 */
		boolean request(ItemKey item, int needed, boolean partial) {
			for (int amount : SupplierRule.attempts(needed, partial)) {
				if (RequestService.request(host.level(), host.routerId(), item, amount, null)) {
					if (onTheWay.isEmpty()) {
						sinceArrival = 0;
					}
					onTheWay.merge(item, amount, Integer::sum);
					host.changed();
					return true;
				}
			}
			return needed < 1;
		}

		@Override
		public void arrived(ItemStack stack) {
			untilRound = SupplierRule.PERIOD;
			sinceArrival = 0;
			notComing(ItemKey.of(stack), stack.getCount());
		}

		@Override
		public void lost(ItemStack stack) {
			notComing(ItemKey.of(stack), stack.getCount());
		}

		@Override
		public void givenUp(ItemKey item, int count) {
			notComing(item, count);
		}

		private void notComing(@Nullable ItemKey item, int less) {
			if (item != null) {
				onTheWay.computeIfPresent(item, (key, count) -> count > less ? count - less : null);
				host.changed();
			}
		}

		@Override
		public void save(ValueOutput output) {
			ValueOutput.ValueOutputList list = output.childrenList(ON_THE_WAY_TAG);
			onTheWay.forEach((item, count) -> {
				ValueOutput entry = list.addChild();
				entry.store(ITEM_TAG, ItemKey.CODEC, item);
				entry.putInt(COUNT_TAG, count);
			});
			if (!onTheWay.isEmpty()) {
				output.putInt(SINCE_ARRIVAL_TAG, sinceArrival);
			}
		}

		/** An entry that cannot be read whole is left out. */
		@Override
		public void load(ValueInput input) {
			onTheWay.clear();
			for (ValueInput entry : input.childrenListOrEmpty(ON_THE_WAY_TAG)) {
				ItemKey item = entry.read(ITEM_TAG, ItemKey.CODEC).orElse(null);
				int count = entry.getIntOr(COUNT_TAG, 0);
				if (item != null && count > 0) {
					onTheWay.merge(item, count, Integer::sum);
				}
			}
			sinceArrival = Math.max(0, input.getIntOr(SINCE_ARRIVAL_TAG, 0));
		}
	}

	/**
	 * A {@link Requester} whose list the player writes in a {@link StockMenu}; it asks nothing while
	 * somebody has that menu open. Saves {@code items} and {@code partial} too.
	 */
	abstract static class ListedRequester extends Requester implements StockMenu.Holder {
		private static final String ITEMS_TAG = "items";
		private static final String PARTIAL_TAG = "partial";

		private final StockMenu.Variant variant;
		private final GhostContainer items;
		private boolean partial;

		ListedRequester(PipeHost host, StockMenu.Variant variant) {
			super(host);
			this.variant = variant;
			this.items = variant.newItems();
			items.addListener(host::changed);
		}

		abstract ExtendedMenuType<StockMenu, StockMenu.Opening> menu();

		/** What to keep in stock. */
		@Override
		public GhostContainer items() {
			return items;
		}

		/** Whether less than what is missing may be requested. */
		@Override
		public boolean flag() {
			return partial;
		}

		@Override
		public void setFlag(boolean partial) {
			this.partial = partial;
			host.changed();
		}

		/** Whether a player is changing the list. */
		boolean beingEdited() {
			return host.level().players().stream()
					.anyMatch(player -> player.containerMenu instanceof StockMenu menu && menu.pos().equals(host.pos()));
		}

		@Override
		public InteractionResult wrenched(Player player) {
			StockMenu.open(player, menu(), new StockMenu.Opening(host.pos(), StockMenu.NO_MODULE, variant), this);
			return InteractionResult.SUCCESS;
		}

		@Override
		public void save(ValueOutput output) {
			super.save(output);
			items.save(output, ITEMS_TAG);
			output.putBoolean(PARTIAL_TAG, partial);
		}

		/**
		 * What is on the way of an item no longer listed is forgotten here, and only here: while the
		 * world runs the count stays until {@link SupplierRule#FORGET_AFTER}; the original kept it as
		 * long as the world was open, and lost every count with it.
		 */
		@Override
		public void load(ValueInput input) {
			super.load(input);
			items.load(input, ITEMS_TAG);
			forgetOthers(items.keys());
			partial = input.getBooleanOr(PARTIAL_TAG, false);
		}
	}
}
