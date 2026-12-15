package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.logisticspipes.logic.SinkRules;
import com.goodoldtimes.logisticspipes.routing.SinkReply;

import org.jspecify.annotations.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The basic logistics pipe: it takes the items of its list and, as a default route, also what no
 * other pipe wants. The wrench opens its list ({@link ItemSinkMenu}). Saves {@code items} and
 * {@code defaultRoute}.
 */
public final class BasicLogic extends PipeLogic implements ItemSinkMenu.Holder {
	private static final String ITEMS_TAG = "items";
	private static final String DEFAULT_ROUTE_TAG = "defaultRoute";

	private final GhostContainer items = new GhostContainer(ItemSinkMenu.SLOTS, ItemSinkMenu.Variant.WANTED.limit());
	private boolean defaultRoute;

	public BasicLogic(PipeHost host) {
		super(host);
		items.addListener(host::changed);
	}

	@Override
	public GhostContainer items() {
		return items;
	}

	@Override
	public boolean defaultRoute() {
		return defaultRoute;
	}

	@Override
	public void setDefaultRoute(boolean defaultRoute) {
		if (this.defaultRoute != defaultRoute) {
			this.defaultRoute = defaultRoute;
			host.changed();
		}
	}

	@Override
	public @Nullable SinkReply sinks(ItemKey item, int count) {
		return SinkRules.itemSink(items.keys(), defaultRoute, item);
	}

	@Override
	public InteractionResult wrenched(Player player) {
		if (player instanceof ServerPlayer serverPlayer) {
			ItemSinkMenu.open(serverPlayer, new ItemSinkMenu.Opening(host.pos(), ItemSinkMenu.NO_MODULE, ItemSinkMenu.Variant.WANTED), this);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void save(ValueOutput output) {
		items.save(output, ITEMS_TAG);
		output.putBoolean(DEFAULT_ROUTE_TAG, defaultRoute);
	}

	@Override
	public void load(ValueInput input) {
		items.load(input, ITEMS_TAG);
		defaultRoute = input.getBooleanOr(DEFAULT_ROUTE_TAG, false);
	}
}
