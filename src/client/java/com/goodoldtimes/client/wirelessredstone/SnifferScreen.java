package com.goodoldtimes.client.wirelessredstone;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.wirelessredstone.FrequencyScreenGeometry.Box;
import com.goodoldtimes.wirelessredstone.SnifferPayloads;
import com.goodoldtimes.wirelessredstone.WirelessSniffers;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.FrequencyRule;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The screen of the two sniffers ({@code docs/modpack/wireless-redstone.md} § Farejadores): a square
 * for each frequency, a thousand to a page, bright while the frequency is on. The game runs on behind.
 */
final class SnifferScreen extends Screen {
	private static final String KEY = "gui.good-old-times.wireless.sniffer.";
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/wirelessredstone/sniffer.png");
	private static final int SHEET = 256;
	private static final int TEXT_COLOUR = 0xFF404040;
	private static final int TIP_BACKGROUND = 0xC0000000;
	private static final int TIP_COLOUR = 0xFFFFFFFF;
	private static final int TIP_HEIGHT = 12;

	private final boolean isPrivate;
	private int page;
	private final SnifferGeometry.Lights lights = new SnifferGeometry.Lights();

	SnifferScreen(boolean isPrivate) {
		super((isPrivate ? WirelessSniffers.PRIVATE_SNIFFER : WirelessSniffers.WIRELESS_SNIFFER).getDefaultInstance().getHoverName());
		this.isPrivate = isPrivate;
	}

	private static Component text(String key, Object... values) {
		return Component.translatable(KEY + key, values);
	}

	void receive(SnifferPayloads.State state) {
		lights.setAll(state::isOn);
	}

	void receive(SnifferPayloads.Change change) {
		if (Ether.isFrequency(change.frequency())) {
			lights.set(change.frequency(), change.on());
		}
	}

	void jam() {
		lights.jam();
	}

	@Override
	protected void init() {
		super.init();
		addButton(SnifferGeometry.NEXT, "next", 1);
		addButton(SnifferGeometry.PREVIOUS, "previous", -1);
	}

	private void addButton(Box place, String key, int change) {
		Box at = place.in(width, height);
		addRenderableWidget(Button.builder(text(key), button -> page = SnifferGeometry.turn(page, change))
				.bounds(at.x(), at.y(), at.width(), at.height()).build());
	}

	@Override
	public void tick() {
		super.tick();
		lights.tick();
	}

	@Override
	public void removed() {
		super.removed();
		if (ClientPlayNetworking.canSend(SnifferPayloads.Closed.TYPE)) {
			ClientPlayNetworking.send(SnifferPayloads.Closed.INSTANCE);
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		Box panel = SnifferGeometry.PANEL.in(width, height);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, panel.x(), panel.y(), 0.0F, 0.0F, panel.width(), panel.height(), SHEET, SHEET);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		Box panel = SnifferGeometry.PANEL.in(width, height);
		int first = FrequencyRule.firstOfPage(page);
		int last = first + FrequencyRule.PAGE_SIZE - 1;
		centred(graphics, title, panel.y() + SnifferGeometry.TITLE_Y);
		for (int frequency = first; frequency <= last; frequency++) {
			Box square = SnifferGeometry.square(frequency);
			fill(graphics, panel.x() + square.x(), panel.y() + square.y(), frequency);
		}
		centred(graphics, text("range", first, last), panel.y() + SnifferGeometry.RANGE_Y);
		int pointed = SnifferGeometry.frequencyAt(page, graphics.mouseX() - panel.x(), graphics.mouseY() - panel.y());
		if (pointed != Ether.NO_FREQUENCY) {
			tip(graphics, tipOf(pointed));
		}
	}

	private void fill(GuiGraphicsExtractor graphics, int x, int y, int frequency) {
		int glow = lights.brightness(frequency);
		int far = SnifferGeometry.SQUARE;
		graphics.fill(x, y, x + far, y + far, SnifferGeometry.border(WirelessFrequencyClient.colour(frequency), glow, lights.isJammed()));
		graphics.fill(x + 1, y + 1, x + far - 1, y + far - 1, SnifferGeometry.centre(glow, lights.isJammed()));
	}

	private void centred(GuiGraphicsExtractor graphics, Component text, int y) {
		graphics.text(font, text, width / 2 - font.width(text) / 2, y, TEXT_COLOUR, false);
	}

	private Component tipOf(int frequency) {
		String name = WirelessFrequencyClient.name(frequency);
		return switch (SnifferGeometry.tip(isPrivate, lights.isJammed(), name)) {
			case NUMBER -> Component.literal(Integer.toString(frequency));
			case NUMBER_AND_NAME -> text("named", frequency, name);
			case JAMMED -> text("jammed", frequency);
		};
	}

	/** Over the pointer and starting at it, as in 1.2.5; the game's own tip would cover the squares beside. */
	private void tip(GuiGraphicsExtractor graphics, Component tip) {
		int x = graphics.mouseX();
		int y = graphics.mouseY();
		graphics.fill(x, y - TIP_HEIGHT, x + font.width(tip) + 3, y, TIP_BACKGROUND);
		graphics.text(font, tip, x + 2, y - TIP_HEIGHT + 2, TIP_COLOUR, true);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}
}
