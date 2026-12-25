package com.goodoldtimes.client.redpower;

import java.util.List;
import java.util.Locale;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.redpower.GateScreenGeometry.Box;
import com.goodoldtimes.client.redpower.GateScreenGeometry.Layout;
import com.goodoldtimes.client.redpower.GateScreenGeometry.Step;
import com.goodoldtimes.redpower.GatePayloads;
import com.goodoldtimes.redpower.logic.GateSettings;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;

/**
 * The screen of the timer, the sequencer and the state cell, with a row of buttons for the interval, and the counter's,
 * with a row for each of its three values. An interval is sent once, when the screen closes for whatever reason; the
 * counter's values at each click, all three. Escape and the inventory key go back to the game, which runs on behind.
 */
final class GateScreen extends Screen {
	private static final String KEY = "gui.good-old-times.redpower.";
	private static final Identifier TIMER = GoodOldTimes.id("textures/gui/redpower/timer.png");
	private static final Identifier COUNTER = GoodOldTimes.id("textures/gui/redpower/counter.png");
	private static final int SHEET = 256;
	private static final int WHITE = 0xFFFFFFFF;

	private final BlockPos pos;
	private final Layout layout;
	/** The values shown, those the server is told. */
	private int[] values;
	private int left;
	private int top;

	/** The screen of the gate at {@code pos}, which has {@code values}: as many as {@link GateSettings#hasScreen} takes. */
	GateScreen(Component title, BlockPos pos, int[] values) {
		super(title);
		this.pos = pos;
		this.values = values.clone();
		this.layout = GateScreenGeometry.layout(values.length);
	}

	private boolean isCounter() {
		return values.length == GateSettings.COUNTER_VALUES;
	}

	@Override
	protected void init() {
		super.init();
		left = GateScreenGeometry.start(width, GateScreenGeometry.WIDTH);
		top = GateScreenGeometry.start(height, layout.height());
		List<Step> steps = layout.steps();
		for (int row = 0; row < layout.rows().size(); row++) {
			for (int step = 0; step < steps.size(); step++) {
				addButton(row, layout.button(row, step), steps.get(step));
			}
		}
	}

	private void addButton(int row, Box place, Step step) {
		addRenderableWidget(Button.builder(Component.literal(step.label()), button -> press(row, step.amount()))
				.bounds(left + place.x(), top + place.y(), place.width(), place.height()).build());
	}

	private void press(int row, int amount) {
		values = GateSettings.stepped(values, row, amount);
		if (isCounter()) {
			send();
		}
	}

	private void send() {
		if (ClientPlayNetworking.canSend(GatePayloads.Set.TYPE)) {
			ClientPlayNetworking.send(new GatePayloads.Set(pos, values));
		}
	}

	@Override
	public void removed() {
		super.removed();
		if (!isCounter()) {
			send();
		}
	}

	/**
	 * The counter's closes when the gate is broken or the player is carried away from it. The interval's stays, as in the
	 * original, and what it sends on closing is then refused.
	 */
	@Override
	public void tick() {
		super.tick();
		if (isCounter() && !isGateInReach()) {
			onClose();
		}
	}

	private boolean isGateInReach() {
		return minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof GatePayloads.Target
				&& minecraft.player != null && minecraft.player.isWithinBlockInteractionRange(pos, Container.DEFAULT_DISTANCE_BUFFER);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (super.keyPressed(event)) {
			return true;
		}
		if (minecraft.options.keyInventory.matches(event)) {
			onClose();
			return true;
		}
		return false;
	}

	/** The world is dimmed behind the counter's screen alone, as in the original; an in-game screen has no blur either. */
	@Override
	public void extractTransparentBackground(GuiGraphicsExtractor graphics) {
		if (isCounter()) {
			super.extractTransparentBackground(graphics);
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, isCounter() ? COUNTER : TIMER, left, top, 0.0F, 0.0F, GateScreenGeometry.WIDTH, layout.height(), SHEET, SHEET);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		if (isCounter()) {
			line(graphics, "counter_max", GateSettings.MAXIMUM, Integer.toString(values[GateSettings.MAXIMUM]));
			line(graphics, "counter_up", GateSettings.UP, Integer.toString(values[GateSettings.UP]));
			line(graphics, "counter_down", GateSettings.DOWN, Integer.toString(values[GateSettings.DOWN]));
		} else {
			line(graphics, "timer_interval", 0, GateScreenGeometry.seconds(values[0], Locale.getDefault(Locale.Category.FORMAT)));
		}
	}

	private void line(GuiGraphicsExtractor graphics, String key, int row, String value) {
		graphics.centeredText(font, Component.translatable(KEY + key, value), left + GateScreenGeometry.CENTRE_X, top + layout.rows().get(row).textY(), WHITE);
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
