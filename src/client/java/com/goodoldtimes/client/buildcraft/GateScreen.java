package com.goodoldtimes.client.buildcraft;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.GateMenu;
import com.goodoldtimes.buildcraft.GenericPipeBlockEntity;
import com.goodoldtimes.buildcraft.PipeGate;
import com.goodoldtimes.buildcraft.gate.GateKind;
import com.goodoldtimes.buildcraft.gate.Statements;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The gate screen (175 × 207), as the 3.1.5 one: the gate's trigger and action pairs at the
 * original places for its tier, a parameter beside each trigger on the two upper tiers, a lit mark
 * beside each trigger that holds, and the player's inventory. The panel is the original one of the
 * tier ({@code gui/container/gate_single|gate_iron|gate_gold|gate_diamond.png}).
 * <p>
 * The chosen statements come from the pipe at the menu's position, as its update tag left them;
 * the offered lists come from the menu ({@link GateMenu#offeredTriggers}, {@link GateMenu#offeredActions}).
 * A left click on a trigger or an action steps to the next offered statement and any other button
 * to the previous one; an empty slot takes the first offered one, and stepping past either end
 * empties it ({@link #step}). A click on a parameter sets it to the item on the cursor. Each choice
 * is a menu button ({@link GateMenu#triggerButton}, {@link GateMenu#actionButton},
 * {@link GateMenu#parameterButton}); the server applies it and the pipe's update shows it.
 * <p>
 * Whether a trigger holds is read on the server and synced by the menu ({@link GateMenu#lit}): the
 * client level does not know the neighbours' inventories, tanks or machine states.
 */
public class GateScreen extends AbstractContainerScreen<GateMenu> {
	private static final int TEXTURE_SIZE = 256;
	static final int WIDTH = 175;
	static final int HEIGHT = 207;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	/** Title of the single gate; the other tiers start further left. */
	static final int SINGLE_TITLE_X = 75;
	static final int TITLE_X = 60;
	static final int TITLE_Y = 15;
	/** Right margin a title keeps when a long name pulls it left of its place. */
	static final int TITLE_MARGIN = 8;
	static final int INVENTORY_LABEL_X = 8;
	static final int INVENTORY_LABEL_Y = HEIGHT - 97;
	/** Side of a statement's icon; the click area reaches one pixel further, as the original's. */
	static final int ICON = 16;
	static final int ROW_PITCH = 18;
	/** The lit mark: an 18 × 4 strip of the panel's texture. */
	static final int LIT_U = 176;
	static final int LIT_V = 18;
	static final int LIT_WIDTH = 18;
	static final int LIT_HEIGHT = 4;
	/** The cover over a parameter place whose trigger takes none: an 18 × 18 square of the texture. */
	static final int COVER_U = 176;
	static final int COVER_V = 0;
	static final int COVER = 18;
	/** What {@link #buttonAt} returns for a click on no statement place. */
	private static final int NO_BUTTON = Integer.MIN_VALUE;

	public GateScreen(GateMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	/** The panel of the gate's tier. */
	static Identifier background(GateKind kind) {
		String name = switch (kind) {
			case AND_2, OR_2 -> "gate_iron";
			case AND_3, OR_3 -> "gate_gold";
			case AND_4, OR_4 -> "gate_diamond";
			case NONE, SINGLE -> "gate_single";
		};
		return GoodOldTimes.id("textures/gui/container/" + name + ".png");
	}

	/** Place of the trigger of {@code slot} in the panel, {x, y}. */
	static int[] triggerAt(GateKind kind, int slot) {
		return switch (kind) {
			case NONE, SINGLE -> new int[] {65, 54};
			case AND_2, OR_2 -> new int[] {65, 46 + ROW_PITCH * slot};
			case AND_3, OR_3 -> new int[] {60, 36 + ROW_PITCH * slot};
			case AND_4, OR_4 -> new int[] {slot % 2 == 0 ? 8 : 100, 36 + ROW_PITCH * (slot / 2)};
		};
	}

	/** Place of the action of {@code slot} in the panel, {x, y}. */
	static int[] actionAt(GateKind kind, int slot) {
		return switch (kind) {
			case NONE, SINGLE -> new int[] {99, 54};
			case AND_2, OR_2 -> new int[] {99, 46 + ROW_PITCH * slot};
			case AND_3, OR_3 -> new int[] {112, 36 + ROW_PITCH * slot};
			case AND_4, OR_4 -> new int[] {slot % 2 == 0 ? 60 : 152, 36 + ROW_PITCH * (slot / 2)};
		};
	}

	/** Place of the parameter of {@code slot}, {x, y}: one icon right of its trigger (only on tiers with parameters). */
	static int[] parameterAt(GateKind kind, int slot) {
		int[] trigger = triggerAt(kind, slot);
		return new int[] {trigger[0] + ROW_PITCH, trigger[1]};
	}

	/**
	 * The index in {@code offered} a click moves {@code current} to, as the original's cycle: an
	 * empty slot takes the first offered statement; otherwise the next one ({@code forward}) or the
	 * previous one; past the end, or when the current one is no longer offered,
	 * {@link GateMenu#CLEAR}.
	 */
	static <T> int step(List<T> offered, @Nullable T current, boolean forward) {
		if (current == null) {
			return 0;
		}
		int index = offered.indexOf(current);
		if (index < 0) {
			return GateMenu.CLEAR;
		}
		int next = forward ? index + 1 : index - 1;
		return next < 0 || next >= offered.size() ? GateMenu.CLEAR : next;
	}

	private static boolean inside(int[] at, double x, double y) {
		return x >= at[0] && x <= at[0] + ICON && y >= at[1] && y <= at[1] + ICON;
	}

	private static Identifier icon(Statements.Statement statement) {
		String prefix = statement instanceof Statements.Trigger ? "trigger_" : "action_";
		return GoodOldTimes.id("textures/gui/gate/" + prefix + statement.id() + ".png");
	}

	private static Component name(Statements.Statement statement) {
		String kind = statement instanceof Statements.Trigger ? "trigger" : "action";
		return Component.translatable("gate." + GoodOldTimes.MOD_ID + "." + kind + "." + statement.id());
	}

	private @Nullable PipeGate gate() {
		GenericPipeBlockEntity pipe = menu.pipe();
		return pipe == null ? null : pipe.gate();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		GateKind kind = menu.kind();
		Identifier background = background(kind);
		graphics.blit(GuiPipeline.TEXTURED, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		PipeGate gate = gate();
		if (gate == null) {
			return;
		}
		boolean parameters = kind.parameterSlots();
		for (int slot = 0; slot < kind.slots(); slot++) {
			int[] at = triggerAt(kind, slot);
			Statements.Trigger trigger = gate.trigger(slot);
			int litOffset = parameters ? ICON + 1 + ROW_PITCH : ICON + 1;
			if (menu.lit(slot)) {
				graphics.blit(GuiPipeline.TEXTURED, background, leftPos + at[0] + litOffset, topPos + at[1] + 6, LIT_U, LIT_V, LIT_WIDTH, LIT_HEIGHT,
						TEXTURE_SIZE, TEXTURE_SIZE);
			}
			if (parameters && (trigger == null || !trigger.parameter())) {
				graphics.blit(GuiPipeline.TEXTURED, background, leftPos + at[0] + ICON + 1, topPos + at[1] - 1, COVER_U, COVER_V, COVER, COVER,
						TEXTURE_SIZE, TEXTURE_SIZE);
			}
			if (trigger != null) {
				graphics.blit(GuiPipeline.TEXTURED, icon(trigger), leftPos + at[0], topPos + at[1], 0.0F, 0.0F, ICON, ICON, ICON, ICON);
			}
			Statements.Action action = gate.action(slot);
			if (action != null) {
				int[] place = actionAt(kind, slot);
				graphics.blit(GuiPipeline.TEXTURED, icon(action), leftPos + place[0], topPos + place[1], 0.0F, 0.0F, ICON, ICON, ICON, ICON);
			}
			if (parameters) {
				ItemStack parameter = gate.parameter(slot);
				if (!parameter.isEmpty()) {
					int[] place = parameterAt(kind, slot);
					graphics.item(parameter, leftPos + place[0], topPos + place[1]);
					graphics.itemDecorations(font, parameter, leftPos + place[0], topPos + place[1]);
				}
			}
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		int place = menu.kind() == GateKind.SINGLE ? SINGLE_TITLE_X : TITLE_X;
		int titleX = Math.min(place, imageWidth - TITLE_MARGIN - font.width(title));
		graphics.text(font, title, titleX, TITLE_Y, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, INVENTORY_LABEL_X, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}

	/** The name of the statement or the parameter under the mouse. */
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		PipeGate gate = gate();
		if (gate == null) {
			return;
		}
		GateKind kind = menu.kind();
		double x = graphics.mouseX() - leftPos;
		double y = graphics.mouseY() - topPos;
		for (int slot = 0; slot < kind.slots(); slot++) {
			Component tooltip = null;
			Statements.Trigger trigger = gate.trigger(slot);
			Statements.Action action = gate.action(slot);
			ItemStack parameter = gate.parameter(slot);
			if (trigger != null && inside(triggerAt(kind, slot), x, y)) {
				tooltip = name(trigger);
			} else if (action != null && inside(actionAt(kind, slot), x, y)) {
				tooltip = name(action);
			} else if (kind.parameterSlots() && !parameter.isEmpty() && inside(parameterAt(kind, slot), x, y)) {
				tooltip = parameter.getHoverName();
			}
			if (tooltip != null) {
				graphics.setTooltipForNextFrame(font, tooltip, graphics.mouseX(), graphics.mouseY());
				return;
			}
		}
	}

	/** A click on a trigger, an action or a parameter sends the choice; any other click is the container's. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		PipeGate gate = gate();
		if (gate != null && minecraft != null && minecraft.gameMode != null) {
			int button = buttonAt(gate, event.x() - leftPos, event.y() - topPos, event.button() == 0);
			if (button != NO_BUTTON) {
				minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	/** The menu button a click at {@code (x, y)} in the panel sends, or {@link #NO_BUTTON}. */
	private int buttonAt(PipeGate gate, double x, double y, boolean forward) {
		GateKind kind = menu.kind();
		for (int slot = 0; slot < kind.slots(); slot++) {
			if (inside(triggerAt(kind, slot), x, y)) {
				List<Statements.Trigger> offered = menu.offeredTriggers();
				return offered.isEmpty() ? NO_BUTTON : GateMenu.triggerButton(slot, step(offered, gate.trigger(slot), forward));
			}
			if (inside(actionAt(kind, slot), x, y)) {
				List<Statements.Action> offered = menu.offeredActions();
				return offered.isEmpty() ? NO_BUTTON : GateMenu.actionButton(slot, step(offered, gate.action(slot), forward));
			}
			if (kind.parameterSlots() && inside(parameterAt(kind, slot), x, y)) {
				Statements.Trigger trigger = gate.trigger(slot);
				return trigger != null && trigger.parameter() ? GateMenu.parameterButton(slot) : NO_BUTTON;
			}
		}
		return NO_BUTTON;
	}
}
