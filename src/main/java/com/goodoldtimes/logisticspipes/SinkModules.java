package com.goodoldtimes.logisticspipes;

import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import com.goodoldtimes.logisticspipes.logic.ModuleKind;
import com.goodoldtimes.logisticspipes.logic.SinkRules;
import com.goodoldtimes.logisticspipes.request.ProviderRule;
import com.goodoldtimes.logisticspipes.routing.SinkReply;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The four modules that only take items of the network into the pointed inventory, by
 * {@link SinkRules}. The three with a list save it as {@code items}, and the item sink also
 * {@code defaultRoute}.
 */
public final class SinkModules {
	private static final String ITEMS_TAG = "items";
	private static final String DEFAULT_ROUTE_TAG = "defaultRoute";

	private SinkModules() {
	}

	/** Called from {@link LogisticsChassis#register()}. */
	static void register() {
		Modules.register(ModuleKind.ITEM_SINK, ItemSink::new);
		Modules.register(ModuleKind.TERMINUS, Terminus::new);
		Modules.register(ModuleKind.POLYMORPHIC_ITEM_SINK, PolymorphicItemSink::new);
		Modules.register(ModuleKind.PASSIVE_SUPPLIER, PassiveSupplier::new);
	}

	/** A module with a list of items, shown in an {@link ItemSinkMenu}. */
	private abstract static class Listed extends PipeModule implements ItemSinkMenu.Holder {
		private final ItemSinkMenu.Variant variant;
		private final GhostContainer items;

		Listed(Context context, ItemSinkMenu.Variant variant) {
			super(context);
			this.variant = variant;
			items = new GhostContainer(ItemSinkMenu.SLOTS, variant.limit());
			items.addListener(context.host()::changed);
		}

		@Override
		public GhostContainer items() {
			return items;
		}

		@Override
		public boolean defaultRoute() {
			return false;
		}

		@Override
		public void setDefaultRoute(boolean defaultRoute) {
		}

		@Override
		public boolean open(ServerPlayer player) {
			ItemSinkMenu.open(player, new ItemSinkMenu.Opening(context.host().pos(), context.slot(), variant), this);
			return true;
		}

		@Override
		public void save(ValueOutput output) {
			items.save(output, ITEMS_TAG);
		}

		@Override
		public void load(ValueInput input) {
			items.load(input, ITEMS_TAG);
		}
	}

	private static final class ItemSink extends Listed {
		private boolean defaultRoute;

		ItemSink(Context context) {
			super(context, ItemSinkMenu.Variant.WANTED);
		}

		@Override
		public boolean defaultRoute() {
			return defaultRoute;
		}

		@Override
		public void setDefaultRoute(boolean defaultRoute) {
			if (this.defaultRoute != defaultRoute) {
				this.defaultRoute = defaultRoute;
				context.host().changed();
			}
		}

		@Override
		public @Nullable SinkReply sinks(ItemKey item) {
			return SinkRules.itemSink(items().keys(), defaultRoute, item);
		}

		@Override
		public void save(ValueOutput output) {
			super.save(output);
			output.putBoolean(DEFAULT_ROUTE_TAG, defaultRoute);
		}

		@Override
		public void load(ValueInput input) {
			super.load(input);
			defaultRoute = input.getBooleanOr(DEFAULT_ROUTE_TAG, false);
		}
	}

	private static final class Terminus extends Listed {
		Terminus(Context context) {
			super(context, ItemSinkMenu.Variant.TERMINATED);
		}

		@Override
		public @Nullable SinkReply sinks(ItemKey item) {
			return SinkRules.terminus(items().keys(), item);
		}
	}

	private static final class PassiveSupplier extends Listed {
		PassiveSupplier(Context context) {
			super(context, ItemSinkMenu.Variant.KEPT);
		}

		@Override
		public @Nullable SinkReply sinks(ItemKey item) {
			Storage<ItemVariant> pointed = context.pointed();
			return pointed == null ? null
					: SinkRules.passiveSupplier(Map.of(item, items().count(item)), Map.of(item, Inventories.count(pointed, item)), item);
		}
	}

	private static final class PolymorphicItemSink extends PipeModule {
		PolymorphicItemSink(Context context) {
			super(context);
		}

		@Override
		public @Nullable SinkReply sinks(ItemKey item) {
			Storage<ItemVariant> pointed = context.pointed();
			return pointed == null ? null : SinkRules.polymorphic(Inventories.slots(pointed).stream()
					.map(ProviderRule.Slot::item).filter(Objects::nonNull).collect(Collectors.toSet()), item);
		}
	}
}
