package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.buildcraft.EngineBlockEntity;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.logisticspipes.logic.SupplierRule;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;

import net.minecraft.core.Direction;

/**
 * Keeps in each inventory around the pipe the items of a list, requesting what is missing. It asks
 * nothing while a gate has it switched off. Spec: {@code docs/modpack/logistics-pipes-telas.md}.
 */
public class SupplierLogic extends LogisticsSupplying.ListedRequester {
	private boolean failed;

	public SupplierLogic(PipeHost host) {
		super(host, StockMenu.Variant.SUPPLIER);
	}

	/** Whether the network refused some request of the last round; not saved. */
	public boolean failed() {
		return failed;
	}

	@Override
	ExtendedMenuType<StockMenu, StockMenu.Opening> menu() {
		return LogisticsSupplying.SUPPLIER_MENU;
	}

	@Override
	void round() {
		if (!host.enabled() || beingEdited()) {
			return;
		}
		boolean refused = false;
		for (Inventories.Neighbour neighbour : Inventories.around(host.level(), host.pos())) {
			if (redstoneEngine(neighbour.face()) || Inventories.slotCount(neighbour.storage()) < 1) {
				continue;
			}
			for (ItemKey item : items().keys()) {
				int needed = SupplierRule.needed(items().count(item), Inventories.count(neighbour.storage(), item), onTheWay(item));
				refused |= !request(item, needed, flag());
			}
		}
		failed = refused;
	}

	private boolean redstoneEngine(Direction face) {
		return host.level().getBlockEntity(host.pos().relative(face)) instanceof EngineBlockEntity engine && engine.kind() == EngineKind.REDSTONE;
	}
}
