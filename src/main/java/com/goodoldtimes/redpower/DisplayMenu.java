package com.goodoldtimes.redpower;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.control.DisplayRule;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * The open screen of a monitor, menu type {@code good-old-times:redpower_monitor}, with no slot. The server sends the whole
 * screen when it opens and then, each tick, only what changed; the client keeps here what it was sent.
 */
public class DisplayMenu extends AbstractContainerMenu {
	private static final long NOTHING = -1;

	/** The monitor and who looks at it, on the server only. */
	private final @Nullable DisplayBlockEntity monitor;
	private final @Nullable ServerPlayer viewer;
	/** The {@link DisplayRule#version} the viewer was last sent, or {@link #NOTHING}. */
	private long seen = NOTHING;

	private final byte[] screen = new byte[DisplayRule.COLUMNS * DisplayRule.ROWS];
	private int cursorColumn;
	private int cursorRow;
	private int cursorMode;

	private DisplayMenu(int containerId, @Nullable DisplayBlockEntity monitor, @Nullable ServerPlayer viewer) {
		super(RedPowerControl.MONITOR_MENU, containerId);
		this.monitor = monitor;
		this.viewer = viewer;
		Arrays.fill(screen, (byte) ' ');
	}

	static DisplayMenu server(int containerId, DisplayBlockEntity monitor, Player player) {
		return new DisplayMenu(containerId, monitor, player instanceof ServerPlayer viewer ? viewer : null);
	}

	/** Client side: blank until the first {@link DisplayPayloads.Rows}. */
	public static DisplayMenu client(int containerId, Inventory inventory) {
		return new DisplayMenu(containerId, null, null);
	}

	/** When the menu opens, and then once per tick. */
	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (monitor == null || viewer == null) {
			return;
		}
		DisplayRule rule = monitor.rule();
		long changed = rule.changedSince(seen);
		int column = rule.read(DisplayRule.CURSOR_COLUMN);
		int row = rule.read(DisplayRule.CURSOR_ROW);
		int mode = rule.read(DisplayRule.CURSOR_MODE);
		if (seen != NOTHING && changed == 0 && column == cursorColumn && row == cursorRow && mode == cursorMode) {
			return;
		}
		seen = rule.version();
		cursorColumn = column;
		cursorRow = row;
		cursorMode = mode;
		if (ServerPlayNetworking.canSend(viewer, DisplayPayloads.Rows.TYPE)) {
			ServerPlayNetworking.send(viewer, new DisplayPayloads.Rows(containerId, column, row, mode, rows(rule, changed)));
		}
	}

	private static List<DisplayPayloads.Row> rows(DisplayRule rule, long mask) {
		List<DisplayPayloads.Row> rows = new ArrayList<>();
		for (int row = 0; row < DisplayRule.ROWS; row++) {
			if ((mask & 1L << row) != 0) {
				rows.add(new DisplayPayloads.Row(row, rule.row(row)));
			}
		}
		return rows;
	}

	/** Client side: what the server sent takes its place. */
	public void show(DisplayPayloads.Rows sent) {
		cursorColumn = sent.cursorColumn();
		cursorRow = sent.cursorRow();
		cursorMode = sent.cursorMode();
		for (DisplayPayloads.Row row : sent.rows()) {
			if (row.row() >= 0 && row.row() < DisplayRule.ROWS && row.characters().length == DisplayRule.COLUMNS) {
				System.arraycopy(row.characters(), 0, screen, row.row() * DisplayRule.COLUMNS, DisplayRule.COLUMNS);
			}
		}
	}

	/** Client side: the character of a cell, 0 to 255. */
	public int character(int column, int row) {
		return screen[row * DisplayRule.COLUMNS + column] & 0xFF;
	}

	public boolean isCursor(int column, int row) {
		return column == cursorColumn && row == cursorRow;
	}

	/** As {@link DisplayRule#CURSOR_MODE}. */
	public int cursorMode() {
		return cursorMode;
	}

	/** Server side: a key typed by the viewer. */
	void type(byte key) {
		if (monitor != null) {
			monitor.key(key);
		}
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return monitor == null || Container.stillValidBlockEntity(monitor, player);
	}
}
