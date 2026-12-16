package com.goodoldtimes.logisticspipes;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Offers the network what the pointed inventory holds and sends what was ordered, as a provider
 * pipe does with the inventories around it. It saves the same keys as {@link ProviderLogic}.
 */
public final class ProviderModule extends PipeModule implements RequestService.Provides {
	private final ProviderLogic provider;

	ProviderModule(Context context) {
		super(context);
		provider = new ProviderLogic(context.host(), this::pointed);
	}

	/** The pointed inventory alone; none while there is none, or its chunk is not loaded. */
	private List<Inventories.Neighbour> pointed() {
		Direction face = context.host().target();
		Storage<ItemVariant> storage = context.pointed();
		return face == null || storage == null ? List.of() : List.of(new Inventories.Neighbour(face, storage));
	}

	/** The filter and the extraction mode. */
	public StockMenu.Holder settings() {
		return provider;
	}

	@Override
	public Map<ItemKey, Integer> available() {
		return provider.available();
	}

	@Override
	public void order(ItemKey item, int count, UUID destination) {
		provider.order(item, count, destination);
	}

	@Override
	public void tick() {
		provider.tick();
	}

	@Override
	public boolean open(ServerPlayer player) {
		StockMenu.open(player, LogisticsRequesting.PROVIDER_MENU,
				new StockMenu.Opening(context.host().pos(), context.slot(), StockMenu.Variant.PROVIDER), provider);
		return true;
	}

	@Override
	public void save(ValueOutput output) {
		provider.save(output);
	}

	@Override
	public void load(ValueInput input) {
		provider.load(input);
	}
}
