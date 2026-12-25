package com.goodoldtimes.client.wirelessredstone;

import java.util.Arrays;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.IntFunction;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.wirelessredstone.FrequencyScreenGeometry.Box;
import com.goodoldtimes.client.wirelessredstone.FrequencyScreenGeometry.Layout;
import com.goodoldtimes.client.wirelessredstone.FrequencyScreenGeometry.Step;
import com.goodoldtimes.wirelessredstone.FrequencyPayloads;
import com.goodoldtimes.wirelessredstone.WirelessFrequency;
import com.goodoldtimes.wirelessredstone.ether.Ether;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The frequency screen of a wireless device in hand or of a wireless block ({@code docs/modpack/wireless-redstone.md} § Tela
 * da frequência). The simple mode only steps the frequency; the advanced one also types it, names it,
 * picks it by name and colours it. The names and the colours shown are those the server sent, and every
 * change is a request to it. Escape and the {@code x} go back to the game, which runs on behind.
 */
public final class FrequencyScreen extends Screen {
	private static final String KEY = "gui.good-old-times.wireless.";
	private static final Identifier SMALL = texture("frequency_small");
	private static final Identifier LARGE = texture("frequency_large");
	private static final Identifier ARROW = texture("arrow");
	private static final int SHEET = 256;
	private static final int DEVICE_COLOUR = 0xFF303030;
	private static final int LABEL_COLOUR = 0xFF404040;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int BLACK = 0xFF000000;
	private static final int GREY = 0xFFA0A0A0;

	/** What a right click anywhere in the screen does besides; set by the remote, which transmits from here too. */
	private static Runnable onRightClick = () -> {
	};

	/** What asks the server for a frequency, for the device or for the block. */
	private final IntFunction<CustomPacketPayload> request;
	/** Whether there is still something to set. */
	private final Predicate<Minecraft> present;
	/** The frequency last asked for, shown without waiting for the server so that quick clicks add up. */
	private int frequency;
	private boolean advanced;

	/** The widgets below exist only in the advanced mode. */
	private @Nullable AdvancedWidgets widgets;

	private record AdvancedWidgets(FrequencyField frequency, EditBox name, Button set, Button setName, Button removeName, NameList names,
			LumarSlot lumar, Button pay) {
	}

	FrequencyScreen(InteractionHand hand, ItemStack device) {
		super(device.getHoverName());
		this.request = chosen -> new FrequencyPayloads.SetFrequency(hand, chosen);
		this.present = client -> client.player != null && WirelessFrequency.isDevice(client.player.getItemInHand(hand));
		this.frequency = WirelessFrequency.of(device);
	}

	/** The screen of the block at {@code pos} of the client's level, which the server says is on {@code frequency}. */
	FrequencyScreen(BlockPos pos, int frequency) {
		super(Minecraft.getInstance().level.getBlockState(pos).getBlock().getName());
		BlockEntity block = Minecraft.getInstance().level.getBlockEntity(pos);
		this.request = chosen -> new FrequencyPayloads.SetAt(pos, chosen);
		this.present = client -> client.level != null && client.level.getBlockEntity(pos) == block
				&& client.player != null && client.player.isWithinBlockInteractionRange(pos, Container.DEFAULT_DISTANCE_BUFFER);
		this.frequency = frequency;
	}

	/** Sets what a right click in this screen does, in place of what was set before. */
	public static void onRightClick(Runnable action) {
		onRightClick = action;
	}

	private static Identifier texture(String name) {
		return GoodOldTimes.id("textures/gui/wirelessredstone/" + name + ".png");
	}

	private static Component text(String key) {
		return Component.translatable(KEY + key);
	}

	private static void send(CustomPacketPayload payload) {
		if (ClientPlayNetworking.canSend(payload.type())) {
			ClientPlayNetworking.send(payload);
		}
	}

	private Layout layout() {
		return advanced ? FrequencyScreenGeometry.ADVANCED : FrequencyScreenGeometry.SIMPLE;
	}

	@Override
	protected void init() {
		super.init();
		advanced = WirelessFrequencyClient.isAdvanced();
		widgets = null;
		addButton(layout().close(), Component.literal("x"), button -> onClose());
		for (Step step : layout().steps()) {
			addButton(step.box(), Component.literal(step.label()), button -> choose(step.from(frequency)));
		}
		addButton(layout().mode(), text(advanced ? "simple" : "advanced"), button -> {
			WirelessFrequencyClient.setAdvanced(!advanced);
			rebuildWidgets();
		});
		if (advanced) {
			addAdvancedWidgets();
			refresh();
		}
	}

	private void addAdvancedWidgets() {
		Button set = addButton(FrequencyScreenGeometry.SET, text("set"), button -> setTyped());
		Button setName = addButton(FrequencyScreenGeometry.NAME_BUTTON, text("set_name"), button -> setName());
		Button removeName = addButton(FrequencyScreenGeometry.NAME_BUTTON, text("remove"), button -> removeName());
		Button pay = addButton(FrequencyScreenGeometry.PAY, text("phase_shift"), button -> pay());
		FrequencyField typed = addRenderableWidget(new FrequencyField(font, FrequencyScreenGeometry.FREQUENCY_FIELD.in(width, height)));
		Box nameBox = FrequencyScreenGeometry.NAME_FIELD.in(width, height);
		EditBox name = addRenderableWidget(new EditBox(font, nameBox.x(), nameBox.y(), nameBox.width(), nameBox.height(), text("name")));
		name.setMaxLength(Ether.NAME_LENGTH);
		name.setValue(WirelessFrequencyClient.name(frequency));
		NameList names = addRenderableWidget(new NameList(FrequencyScreenGeometry.NAMES.in(width, height)));
		LumarSlot lumar = addRenderableWidget(new LumarSlot(FrequencyScreenGeometry.LUMAR.in(width, height)));
		addRenderableWidget(new ArrowButton(FrequencyScreenGeometry.PREVIOUS_LUMAR.in(width, height), text("previous_lumar"), 3,
				button -> lumar.cycle(-1)));
		addRenderableWidget(new ArrowButton(FrequencyScreenGeometry.NEXT_LUMAR.in(width, height), text("next_lumar"), 1,
				button -> lumar.cycle(1)));
		widgets = new AdvancedWidgets(typed, name, set, setName, removeName, names, lumar, pay);
	}

	private Button addButton(Box place, Component label, Button.OnPress action) {
		return addRenderableWidget(new LabelButton(font, place.in(width, height), label, action));
	}

	/** The device may leave the hand, or the block its place, while the screen is open: there is nothing left to set. */
	@Override
	public void tick() {
		super.tick();
		if (!present.test(minecraft)) {
			onClose();
			return;
		}
		refresh();
	}

	/** Puts the advanced widgets in step with what is typed, held and known of the frequencies. */
	private void refresh() {
		if (widgets == null) {
			return;
		}
		List<String> all = WirelessFrequencyClient.names();
		String name = WirelessFrequencyClient.name(frequency);
		String typed = widgets.name().getValue();
		boolean named = FrequencyScreenGeometry.isItsName(name, typed);
		widgets.set().active = FrequencyScreenGeometry.typedFrequency(widgets.frequency().getValue()) != Ether.NOT_FOUND;
		widgets.setName().setVisible(!named);
		widgets.setName().active = !named && FrequencyScreenGeometry.canName(frequency, typed, all);
		widgets.removeName().setVisible(named);
		widgets.removeName().active = named;
		widgets.names().show(FrequencyScreenGeometry.listed(all, name, typed), named ? "" : typed);
		widgets.lumar().search();
		OptionalInt colour = widgets.lumar().colour();
		widgets.pay().active = Ether.isFrequency(frequency) && colour.isPresent()
				&& colour.getAsInt() != WirelessFrequencyClient.colour(frequency);
	}

	/** Asks for the frequency and shows its name. */
	private void choose(int chosen) {
		frequency = chosen;
		send(request.apply(chosen));
		if (widgets != null) {
			widgets.name().setValue(WirelessFrequencyClient.name(chosen));
			refresh();
		}
	}

	private void setTyped() {
		choose(FrequencyScreenGeometry.typedFrequency(widgets.frequency().getValue()));
	}

	private void setName() {
		send(new FrequencyPayloads.SetName(frequency, widgets.name().getValue()));
	}

	private void removeName() {
		send(new FrequencyPayloads.RemoveName(frequency));
		widgets.name().setValue("");
	}

	private void pay() {
		send(new FrequencyPayloads.SetColour(frequency, widgets.lumar().slot()));
	}

	/** Enter in a field, in the list or in the slot presses the button beside it. */
	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isConfirmation() && widgets != null) {
			if (getFocused() == widgets.names()) {
				widgets.names().choose();
				return true;
			}
			Button beside = getFocused() == widgets.frequency() ? widgets.set()
					: getFocused() == widgets.name() ? widgets.setName()
					: getFocused() == widgets.lumar() ? widgets.pay() : null;
			if (beside != null) {
				refresh();
				if (beside.active) {
					beside.onPress(event);
				}
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.isRightMouse()) {
			onRightClick.run();
		}
		boolean taken = super.mouseClicked(event, doubleClick);
		if (!taken) {
			clearFocus();
		}
		return taken;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		Box panel = layout().panel().in(width, height);
		graphics.blit(GuiPipeline.TEXTURED, advanced ? LARGE : SMALL, panel.x(), panel.y(), 0.0F, 0.0F, panel.width(), panel.height(), SHEET, SHEET);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		centred(graphics, title, layout().deviceY(), DEVICE_COLOUR);
		centred(graphics, Component.literal(Integer.toString(frequency)), layout().valueY(), WHITE);
		if (advanced) {
			label(graphics, "value", FrequencyScreenGeometry.VALUE_LABEL, LABEL_COLOUR);
			label(graphics, "name", FrequencyScreenGeometry.NAME_LABEL, LABEL_COLOUR);
			label(graphics, "spectrum", FrequencyScreenGeometry.SPECTRUM_LABEL, WirelessFrequencyClient.argb(frequency));
		} else {
			centred(graphics, text("frequency"), FrequencyScreenGeometry.FREQUENCY_LABEL_Y, LABEL_COLOUR);
		}
	}

	private void centred(GuiGraphicsExtractor graphics, Component text, int y, int colour) {
		graphics.text(font, text, width / 2 - font.width(text) / 2, height / 2 + y, colour, false);
	}

	private void label(GuiGraphicsExtractor graphics, String key, Box place, int colour) {
		Box at = place.in(width, height);
		graphics.text(font, text(key), at.x(), at.y(), colour, false);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}

	/** A button whose label may touch the border, as the game's scrolls "+1000" for one pixel; a longer label still scrolls. */
	private static final class LabelButton extends Button {
		private static final int BORDER = 1;
		private static final int TEXT_HEIGHT = 8;
		private final Font font;

		LabelButton(Font font, Box box, Component label, OnPress action) {
			super(box.x(), box.y(), box.width(), box.height(), label, action, DEFAULT_NARRATION);
			this.font = font;
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor graphics) {
			extractDefaultSprite(graphics);
			if (font.width(getMessage()) <= getWidth() - 2 * BORDER) {
				graphics.centeredText(font, getMessage(), getX() + getWidth() / 2, getY() + (getHeight() - TEXT_HEIGHT) / 2, active ? WHITE : GREY);
			} else {
				extractDefaultLabel(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
			}
		}
	}

	/** A button with one of the four arrows of the sheet; its label is only narrated. */
	private static final class ArrowButton extends Button {
		private static final int SIZE = 8;
		private static final int ARROWS = 4;
		private static final int HOVERED = 0xFFFFFFA0;
		private final int arrow;

		ArrowButton(Box box, Component label, int arrow, OnPress action) {
			super(box.x(), box.y(), box.width(), box.height(), label, action, DEFAULT_NARRATION);
			this.arrow = arrow;
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor graphics) {
			extractDefaultSprite(graphics);
			graphics.blit(GuiPipeline.TEXTURED, ARROW, getX() + getWidth() / 2 - 2, getY() + (getHeight() - SIZE) / 2, (float) (arrow * SIZE), 0.0F,
					SIZE, SIZE, SIZE, SIZE, SIZE * ARROWS, SIZE, isHovered() ? HOVERED : WHITE);
		}
	}

	/** The frequency typed: digits only. */
	private static final class FrequencyField extends EditBox {
		FrequencyField(Font font, Box box) {
			super(font, box.x(), box.y(), box.width(), box.height(), text("value"));
			setMaxLength(FrequencyScreenGeometry.FREQUENCY_DIGITS);
		}

		@Override
		public void insertText(String text) {
			super.insertText(text.replaceAll("[^0-9]", ""));
		}
	}

	/** The names in use: a click selects one, a second click on it or Enter sets the device to its frequency. */
	private final class NameList extends AbstractWidget {
		private static final int BORDER = 0xFFA0A0A0;
		private static final int GROOVE = 0xFF808080;
		private static final int BAR = 0xFFE0E0E0;
		private static final int SELECTED = 0xFFF0F0F0;
		private static final int MATCHES = 0xFFA0A0A0;
		private static final int DIFFERS = 0xFF707070;

		private List<String> names = List.of();
		private String typed = "";
		private @Nullable String selected;
		private int scroll;
		/** While the bar is held, how far under its top the mouse took it. */
		private OptionalInt held = OptionalInt.empty();

		NameList(Box box) {
			super(box.x(), box.y(), box.width(), box.height(), text("names"));
		}

		/** Takes the names in the order to show; those that do not start with {@code typed} are darker. */
		void show(List<String> names, String typed) {
			this.names = names;
			this.typed = typed;
			scroll = FrequencyScreenGeometry.clampScroll(names.size(), scroll);
			if (selected != null && !names.contains(selected)) {
				selected = null;
			}
		}

		void choose() {
			int named = selected == null ? Ether.NOT_FOUND : WirelessFrequencyClient.findByName(selected);
			if (named != Ether.NOT_FOUND) {
				FrequencyScreen.this.choose(named);
			}
		}

		/** The original's was silent. */
		@Override
		public void playDownSound(SoundManager sounds) {
		}

		private boolean isBar(double x) {
			return FrequencyScreenGeometry.maxScroll(names.size()) > 0 && x >= getRight() - FrequencyScreenGeometry.BAR_WIDTH;
		}

		@Override
		public void onClick(MouseButtonEvent event, boolean doubleClick) {
			double y = event.y() - getY();
			if (isBar(event.x())) {
				int rows = names.size();
				int top = FrequencyScreenGeometry.barTop(rows, scroll);
				int bar = FrequencyScreenGeometry.barHeight(rows);
				if (y < top) {
					scroll = FrequencyScreenGeometry.scrollOfBar(rows, (int) y);
				} else if (y > top + bar) {
					scroll = FrequencyScreenGeometry.scrollOfBar(rows, (int) y - bar + 1);
				} else {
					held = OptionalInt.of((int) y - top);
				}
				return;
			}
			int row = FrequencyScreenGeometry.rowAt(names.size(), scroll, y);
			String clicked = row == FrequencyScreenGeometry.NO_ROW ? null : names.get(row);
			if (doubleClick && clicked != null && clicked.equals(selected)) {
				choose();
			} else {
				selected = clicked;
			}
		}

		@Override
		protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
			if (held.isPresent()) {
				scroll = FrequencyScreenGeometry.scrollOfBar(names.size(), (int) event.y() - getY() - held.getAsInt());
			}
		}

		@Override
		public void onRelease(MouseButtonEvent event) {
			held = OptionalInt.empty();
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (selected == null || !event.isUp() && !event.isDown()) {
				return false;
			}
			int row = Math.clamp(names.indexOf(selected) + (event.isDown() ? 1 : -1), 0, names.size() - 1);
			selected = names.get(row);
			scroll = FrequencyScreenGeometry.scrollTo(names.size(), scroll, row);
			return true;
		}

		@Override
		public void setFocused(boolean focused) {
			super.setFocused(focused);
			if (!focused) {
				selected = null;
			}
		}

		@Override
		protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
			graphics.fill(getX() - 1, getY() - 1, getRight() + 1, getBottom() + 1, BORDER);
			graphics.fill(getX(), getY(), getRight(), getBottom(), BLACK);
			int barX = getRight() - FrequencyScreenGeometry.BAR_WIDTH;
			graphics.enableScissor(getX(), getY(), barX - 1, getBottom());
			for (int row = 0; row < names.size(); row++) {
				String name = names.get(row);
				int y = getY() + FrequencyScreenGeometry.ROWS_Y - scroll + row * FrequencyScreenGeometry.ROW_HEIGHT;
				if (y > getY() - FrequencyScreenGeometry.ROW_HEIGHT && y < getBottom()) {
					graphics.text(font, name, getX() + FrequencyScreenGeometry.ROWS_X, y, name.equals(selected) ? SELECTED
							: FrequencyScreenGeometry.startsWith(name, typed) ? MATCHES : DIFFERS, false);
				}
			}
			graphics.disableScissor();
			int top = getY() + FrequencyScreenGeometry.barTop(names.size(), scroll);
			graphics.fill(barX - 1, getY(), barX, getBottom(), GROOVE);
			graphics.fill(barX, top, getRight(), top + FrequencyScreenGeometry.barHeight(names.size()), BAR);
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			defaultButtonNarrationText(output);
		}
	}

	/** The lumar that pays: goes through the kinds the player has, white first, with the arrows beside it or of the keyboard. */
	private final class LumarSlot extends AbstractWidget {
		private static final int DARK = 0xFF373737;
		private static final int MIDDLE = 0xFF8B8B8B;

		/** Per kind, the first slot of the inventory that holds it, or -1. */
		private final int[] slots = new int[FrequencyScreenGeometry.LUMARS];
		private int kind = FrequencyScreenGeometry.REMOVER;

		LumarSlot(Box box) {
			super(box.x(), box.y(), box.width(), box.height(), text("lumar"));
		}

		private NonNullList<ItemStack> inventory() {
			return minecraft.player.getInventory().getNonEquipmentItems();
		}

		/** Looks for the lumar in the inventory; when the kind shown ran out, the next one takes its place. */
		void search() {
			Arrays.fill(slots, -1);
			NonNullList<ItemStack> inventory = inventory();
			for (int slot = inventory.size() - 1; slot >= 0; slot--) {
				OptionalInt colour = FrequencyPayloads.paidWith(inventory.get(slot));
				if (colour.isPresent()) {
					slots[colour.getAsInt() == Ether.NO_COLOUR ? FrequencyScreenGeometry.REMOVER : colour.getAsInt()] = slot;
				}
			}
			if (slots[kind] < 0) {
				cycle(1);
			}
		}

		void cycle(int direction) {
			kind = FrequencyScreenGeometry.cycle(slots, kind, direction);
		}

		/** The slot of the inventory shown, or -1. */
		int slot() {
			return slots[kind];
		}

		/** What the lumar shown gives, {@link Ether#NO_COLOUR} for the white one; empty when the player has none. */
		OptionalInt colour() {
			return slot() < 0 ? OptionalInt.empty() : FrequencyPayloads.paidWith(inventory().get(slot()));
		}

		/** The original's was silent. */
		@Override
		public void playDownSound(SoundManager sounds) {
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (!event.isLeft() && !event.isRight()) {
				return false;
			}
			cycle(event.isRight() ? 1 : -1);
			return true;
		}

		@Override
		protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
			graphics.fill(getX() - 1, getY() - 1, getRight() + 1, getBottom() + 1, MIDDLE);
			graphics.fill(getX() - 1, getY() - 1, getRight(), getBottom(), DARK);
			graphics.fill(getX(), getY(), getRight() + 1, getBottom() + 1, WHITE);
			graphics.fill(getX(), getY(), getRight(), getBottom(), MIDDLE);
			if (slot() >= 0) {
				ItemStack lumar = inventory().get(slot());
				graphics.item(lumar, getX(), getY());
				graphics.itemDecorations(font, lumar, getX(), getY());
			}
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			defaultButtonNarrationText(output);
		}
	}
}
