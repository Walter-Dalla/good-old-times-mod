package com.goodoldtimes.logisticspipes.logic;

/** The nine module kinds of the chassis pipes; pure, with no Minecraft class. */
public enum ModuleKind {
	BLANK("logistics_module_blank", false),
	ITEM_SINK("logistics_module_item_sink", true),
	PASSIVE_SUPPLIER("logistics_module_passive_supplier", true),
	EXTRACTOR("logistics_module_extractor", true),
	EXTRACTOR_MK2("logistics_module_extractor_mk2", true),
	POLYMORPHIC_ITEM_SINK("logistics_module_polymorphic_item_sink", false),
	QUICK_SORT("logistics_module_quick_sort", false),
	TERMINUS("logistics_module_terminus", true),
	PROVIDER("logistics_module_provider", true);

	private final String id;
	private final boolean hasScreen;

	ModuleKind(String id, boolean hasScreen) {
		this.id = id;
		this.hasScreen = hasScreen;
	}

	/** The registry path of the module's item. */
	public String id() {
		return id;
	}

	/** Whether using the module in a chassis opens a screen. */
	public boolean hasScreen() {
		return hasScreen;
	}

	/** The kind with this registry path, or null when none has it. */
	public static ModuleKind byId(String id) {
		for (ModuleKind kind : values()) {
			if (kind.id.equals(id)) {
				return kind;
			}
		}
		return null;
	}
}
