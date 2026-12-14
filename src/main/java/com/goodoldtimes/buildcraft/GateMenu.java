package com.goodoldtimes.buildcraft;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.gate.GateKind;
import com.goodoldtimes.buildcraft.gate.Statements;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The gate screen's menu, of the type {@link BuildCraftGates#gateMenu()}: no slot of its own, only the
 * 27 slots of the player inventory at (8, 123) and the 9 of the hotbar at (8, 181), the places of
 * the 3.1.5 panel. The opening data is the pipe's position.
 * <p>
 * Both sides list what the gate offers from the level at that position
 * ({@link GateStatements#offeredTriggers}, {@link GateStatements#offeredActions}). A choice is a
 * menu button: {@link #triggerButton}, {@link #actionButton} and {@link #parameterButton} encode it
 * in one int (slot kind, slot index, index in the offered list or {@link #CLEAR}). The chosen
 * statements reach the client in the pipe's update tag. Which triggers hold is read on the server
 * ({@link PipeGate#triggerValue}) and reaches the client as one data slot, a bit per trigger slot
 * ({@link #lit}): the client level does not know the neighbours' contents. The menu closes when
 * the pipe or its gate is gone.
 */
public class GateMenu extends AbstractContainerMenu {
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 123;
	public static final int HOTBAR_Y = 181;
	/** The choice that empties a trigger or an action slot. */
	public static final int CLEAR = -1;

	/** The three kinds of slot a button names. */
	private static final int TRIGGER = 0;
	private static final int ACTION = 1;
	private static final int PARAMETER = 2;
	/** Bits of the button id below the slot kind and the slot: the offered index plus one (0 = clear). */
	private static final int CHOICE_BITS = 16;
	private static final int CHOICE_MASK = (1 << CHOICE_BITS) - 1;

	private final Level level;
	private final BlockPos pos;
	/** On the server, the pipe opened; null on the client, which looks the pipe up at {@link #pos}. */
	private final @Nullable GenericPipeBlockEntity opened;
	private final boolean server;
	/** One value: bit {@code slot} set while the trigger of that slot holds. */
	private final ContainerData lit;

	private GateMenu(int containerId, Inventory inventory, BlockPos pos, @Nullable GenericPipeBlockEntity opened) {
		super(BuildCraftGates.gateMenu(), containerId);
		this.level = inventory.player.level();
		this.pos = pos.immutable();
		this.opened = opened;
		this.server = opened != null;
		this.lit = opened != null ? new LitTriggers(opened) : new SimpleContainerData(1);
		addInventoryExtendedSlots(inventory, INVENTORY_X, INVENTORY_Y);
		addInventoryHotbarSlots(inventory, INVENTORY_X, HOTBAR_Y);
		addDataSlots(lit);
	}

	/** Server side: the mask of the triggers that hold now, read each time the menu syncs. */
	private record LitTriggers(GenericPipeBlockEntity pipe) implements ContainerData {
		@Override
		public int get(int index) {
			PipeGate gate = pipe.gate();
			int mask = 0;
			for (int slot = 0; slot < gate.kind().slots(); slot++) {
				if (gate.triggerValue(slot)) {
					mask |= 1 << slot;
				}
			}
			return mask;
		}

		@Override
		public void set(int index, int value) {
		}

		@Override
		public int getCount() {
			return 1;
		}
	}

	/** Server side: the menu over the gate of {@code pipe}. */
	public static GateMenu server(int containerId, Inventory inventory, GenericPipeBlockEntity pipe) {
		return new GateMenu(containerId, inventory, pipe.getBlockPos(), pipe);
	}

	/** Client side: built by the menu type with the pipe's position. */
	public static GateMenu client(int containerId, Inventory inventory, BlockPos pos) {
		return new GateMenu(containerId, inventory, pos, null);
	}

	/** The button that sets the trigger of {@code slot} to the offered trigger at {@code index}, or empties it with {@link #CLEAR}. */
	public static int triggerButton(int slot, int index) {
		return button(TRIGGER, slot, index);
	}

	/** The button that sets the action of {@code slot} to the offered action at {@code index}, or empties it with {@link #CLEAR}. */
	public static int actionButton(int slot, int index) {
		return button(ACTION, slot, index);
	}

	/** The button that gives the trigger of {@code slot} one item of the kind on the cursor (an empty cursor empties it). */
	public static int parameterButton(int slot) {
		return button(PARAMETER, slot, CLEAR);
	}

	private static int button(int kind, int slot, int index) {
		if (slot < 0 || slot >= GateKind.MAX_SLOTS || index < CLEAR || index >= CHOICE_MASK) {
			throw new IllegalArgumentException("no gate button for slot " + slot + " and index " + index);
		}
		return (kind * GateKind.MAX_SLOTS + slot) << CHOICE_BITS | index + 1;
	}

	/** The pipe's position. */
	public BlockPos pos() {
		return pos;
	}

	/** The pipe: on the server the one opened, on the client the one at the menu's position (null when not loaded). */
	public @Nullable GenericPipeBlockEntity pipe() {
		if (opened != null) {
			return opened;
		}
		return level.getBlockEntity(pos) instanceof GenericPipeBlockEntity pipe ? pipe : null;
	}

	/** The gate's kind, {@link GateKind#NONE} when the pipe or its gate is gone. */
	public GateKind kind() {
		GenericPipeBlockEntity pipe = pipe();
		return pipe == null ? GateKind.NONE : pipe.gate().kind();
	}

	/** Whether the trigger of {@code slot} holds: on the server read now, on the client as last synced. */
	public boolean lit(int slot) {
		return slot >= 0 && slot < GateKind.MAX_SLOTS && (lit.get(0) & 1 << slot) != 0;
	}

	/** The triggers the gate offers: the pipe's, then the neighbours'. */
	public List<Statements.Trigger> offeredTriggers() {
		return GateStatements.offeredTriggers(level, pos);
	}

	/** The actions the gate offers: the pipe's, then the neighbours'. */
	public List<Statements.Action> offeredActions() {
		return GateStatements.offeredActions(level, pos);
	}

	/**
	 * Applies the choice {@code id} names; false when it is refused: a slot beyond the gate's count,
	 * an index outside the offered list, a parameter on a gate without parameter slots or for a
	 * trigger that takes none. A new trigger empties its parameter. On the client it only says
	 * whether the server would take it.
	 */
	@Override
	public boolean clickMenuButton(Player player, int id) {
		GenericPipeBlockEntity pipe = pipe();
		if (pipe == null || pipe.isRemoved() || id < 0) {
			return false;
		}
		PipeGate gate = pipe.gate();
		int kind = (id >>> CHOICE_BITS) / GateKind.MAX_SLOTS;
		int slot = (id >>> CHOICE_BITS) % GateKind.MAX_SLOTS;
		int index = (id & CHOICE_MASK) - 1;
		if (slot >= gate.kind().slots()) {
			return false;
		}
		switch (kind) {
			case TRIGGER -> {
				List<Statements.Trigger> offered = offeredTriggers();
				if (index >= offered.size()) {
					return false;
				}
				Statements.Trigger trigger = index == CLEAR ? null : offered.get(index);
				if (server && trigger != gate.trigger(slot)) {
					gate.setTrigger(slot, trigger);
					gate.setParameter(slot, ItemStack.EMPTY);
				}
				return true;
			}
			case ACTION -> {
				List<Statements.Action> offered = offeredActions();
				if (index >= offered.size()) {
					return false;
				}
				if (server) {
					gate.setAction(slot, index == CLEAR ? null : offered.get(index));
				}
				return true;
			}
			case PARAMETER -> {
				Statements.Trigger trigger = gate.trigger(slot);
				if (index != CLEAR || !gate.kind().parameterSlots() || trigger == null || !trigger.parameter()) {
					return false;
				}
				if (server) {
					gate.setParameter(slot, getCarried());
				}
				return true;
			}
			default -> {
				return false;
			}
		}
	}

	/** Nothing moves on a shift-click: the gate has no slot to move to. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		return ItemStack.EMPTY;
	}

	/** Open while the pipe stands, keeps its gate and the player is close enough. */
	@Override
	public boolean stillValid(Player player) {
		GenericPipeBlockEntity pipe = pipe();
		return pipe != null && pipe.gate().hasGate() && Container.stillValidBlockEntity(pipe, player);
	}
}
