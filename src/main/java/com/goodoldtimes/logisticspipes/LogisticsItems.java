package com.goodoldtimes.logisticspipes;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.item.Item;

/** Registers the tools and the module items of Logistics Pipes. */
public final class LogisticsItems {
	/** Opens the statistics of a pipe. */
	public static final Item NETWORK_MONITOR = CoreItems.register("logistics_network_monitor", Item::new, new Item.Properties());
	/** Orders items from a distance. */
	public static final Item REMOTE_ORDERER = CoreItems.register("logistics_remote_orderer", Item::new, new Item.Properties());

	private static final Map<ModuleKind, Item> MODULES = registerModules();

	private LogisticsItems() {
	}

	private static Map<ModuleKind, Item> registerModules() {
		Map<ModuleKind, Item> modules = new EnumMap<>(ModuleKind.class);
		for (ModuleKind kind : ModuleKind.values()) {
			modules.put(kind, CoreItems.register(kind.id(), Item::new, new Item.Properties()));
		}
		return Collections.unmodifiableMap(modules);
	}

	/** The item of a module kind. */
	public static Item module(ModuleKind kind) {
		return MODULES.get(kind);
	}

	/** The module kind of an item; null when it is no module. */
	public static @Nullable ModuleKind moduleKind(Item item) {
		for (Map.Entry<ModuleKind, Item> module : MODULES.entrySet()) {
			if (module.getValue() == item) {
				return module.getKey();
			}
		}
		return null;
	}

	/** Called from {@code LogisticsPipes.register()}, after the pipes. */
	public static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.LOGISTICS_PIPES, NETWORK_MONITOR, REMOTE_ORDERER);
		MODULES.values().forEach(item -> CoreCreativeTab.add(CoreCreativeTab.Tab.LOGISTICS_PIPES, item));
	}
}
