package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.logisticspipes.request.CraftTemplate;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;

/** The template of a crafting pipe and its satellite, over the player's inventory. */
public final class CraftingPipeMenu extends GhostMenu {
	public static final int BUTTON_NEXT_SATELLITE = 0;
	public static final int BUTTON_PREVIOUS_SATELLITE = 1;
	/** Copies the template of an automatic crafting table beside the pipe. */
	public static final int BUTTON_IMPORT = 2;
	/** Shows the player the way to the satellite, or hides it. */
	public static final int BUTTON_SHOW = 3;

	private static final int INPUTS_X = 18;
	private static final int INPUTS_Y = 18;
	private static final int RESULT_X = 90;
	private static final int RESULT_Y = 64;
	private static final int INVENTORY_X = 18;
	private static final int INVENTORY_Y = 97;

	/** The pipe's logic; null on the client. */
	private final @Nullable CraftingLogic logic;
	private final DataSlot satelliteId;
	private final DataSlot satelliteLinked;

	private CraftingPipeMenu(int containerId, Inventory inventory, BlockPos pos, @Nullable CraftingLogic logic) {
		super(LogisticsCrafting.CRAFTING_MENU, containerId, inventory, pos);
		this.logic = logic;
		GhostContainer template = logic == null ? CraftingLogic.newTemplate() : logic.slots();
		addGhostSlots(template, INPUTS_X, INPUTS_Y, CraftTemplate.INPUTS, 1);
		addGhostSlots(template, CraftingLogic.RESULT_SLOT, RESULT_X, RESULT_Y, 1, 1);
		addPlayerInventory(inventory, INVENTORY_X, INVENTORY_Y);
		this.satelliteId = addDataSlot(LogisticsCrafting.synced(logic == null ? null : logic::satelliteId));
		this.satelliteLinked = addDataSlot(LogisticsCrafting.synced(logic == null ? null
				: () -> logic.joined() && logic.satelliteLinked() ? 1 : 0));
	}

	/** Client side: built by the menu type, over a template of its own that the server fills. */
	public static CraftingPipeMenu client(int containerId, Inventory inventory, BlockPos pos) {
		return new CraftingPipeMenu(containerId, inventory, pos, null);
	}

	static void open(ServerPlayer player, BlockPos pos, CraftingLogic logic) {
		LogisticsCrafting.open(player, pos, Component.translatable("block.good-old-times.crafting_logistics_pipe"),
				(containerId, inventory) -> new CraftingPipeMenu(containerId, inventory, pos, logic));
	}

	/** The number of the satellite, on the client as last synced; 0 = none. */
	public int satelliteId() {
		return satelliteId.get();
	}

	/** Whether the pipe has a route to a satellite of that number, on the client as last synced. */
	public boolean satelliteLinked() {
		return satelliteLinked.get() != 0;
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (logic == null || !logic.joined() || !(player instanceof ServerPlayer serverPlayer)) {
			return false;
		}
		switch (button) {
			case BUTTON_NEXT_SATELLITE -> logic.nextSatellite();
			case BUTTON_PREVIOUS_SATELLITE -> logic.previousSatellite();
			case BUTTON_IMPORT -> logic.importFromTable();
			case BUTTON_SHOW -> logic.showSatellite(serverPlayer);
			default -> {
				return false;
			}
		}
		return true;
	}
}
