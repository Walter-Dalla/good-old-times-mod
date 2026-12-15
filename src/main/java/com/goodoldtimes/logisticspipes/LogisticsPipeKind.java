package com.goodoldtimes.logisticspipes;

/** The 13 logistics pipes, in creative-tab order. */
public enum LogisticsPipeKind {
	BASIC("basic_logistics_pipe", 0),
	REQUEST("request_logistics_pipe", 0),
	PROVIDER("provider_logistics_pipe", 0),
	CRAFTING("crafting_logistics_pipe", 0),
	SATELLITE("satellite_logistics_pipe", 0),
	SUPPLIER("supplier_logistics_pipe", 0),
	BUILDER_SUPPLIER("builder_supplier_logistics_pipe", 0),
	LIQUID_SUPPLIER("liquid_supplier_logistics_pipe", 0),
	CHASSIS_MK1("logistics_chassis_mk1", 1),
	CHASSIS_MK2("logistics_chassis_mk2", 2),
	CHASSIS_MK3("logistics_chassis_mk3", 3),
	CHASSIS_MK4("logistics_chassis_mk4", 4),
	CHASSIS_MK5("logistics_chassis_mk5", 8);

	private final String id;
	private final int moduleSlots;

	LogisticsPipeKind(String id, int moduleSlots) {
		this.id = id;
		this.moduleSlots = moduleSlots;
	}

	/** The path of the block's and the item's id. */
	public String id() {
		return id;
	}

	/** The modules the pipe holds; 0 for a pipe that is not a chassis. */
	public int moduleSlots() {
		return moduleSlots;
	}

	/** Whether it is a chassis: it holds modules and points to one of its faces. */
	public boolean chassis() {
		return moduleSlots > 0;
	}
}
