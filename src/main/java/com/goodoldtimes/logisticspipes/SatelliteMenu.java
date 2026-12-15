package com.goodoldtimes.logisticspipes;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** The number of a satellite pipe, with a button up and one down; no slots. */
public final class SatelliteMenu extends AbstractContainerMenu {
	public static final int BUTTON_NEXT = 0;
	public static final int BUTTON_PREVIOUS = 1;

	/** The pipe's logic; null on the client. */
	private final @Nullable SatelliteLogic logic;
	private final @Nullable BlockEntity blockEntity;
	private final DataSlot satelliteId;

	private SatelliteMenu(int containerId, Inventory inventory, BlockPos pos, @Nullable SatelliteLogic logic) {
		super(LogisticsCrafting.SATELLITE_MENU, containerId);
		this.logic = logic;
		this.blockEntity = inventory.player.level().getBlockEntity(pos);
		this.satelliteId = addDataSlot(LogisticsCrafting.synced(logic == null ? null : logic::satelliteId));
	}

	/** Client side: built by the menu type; the server sends the number. */
	public static SatelliteMenu client(int containerId, Inventory inventory, BlockPos pos) {
		return new SatelliteMenu(containerId, inventory, pos, null);
	}

	static void open(ServerPlayer player, BlockPos pos, SatelliteLogic logic) {
		LogisticsCrafting.open(player, pos, Component.translatable("container.good-old-times.logistics.satellite.title"),
				(containerId, inventory) -> new SatelliteMenu(containerId, inventory, pos, logic));
	}

	/** The pipe's number, on the client as last synced; 0 = off. */
	public int satelliteId() {
		return satelliteId.get();
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (logic == null || !logic.joined()) {
			return false;
		}
		switch (button) {
			case BUTTON_NEXT -> logic.nextId();
			case BUTTON_PREVIOUS -> logic.previousId();
			default -> {
				return false;
			}
		}
		return true;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return blockEntity != null && Container.stillValidBlockEntity(blockEntity, player);
	}
}
