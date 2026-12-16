package com.goodoldtimes.client.logisticspipes;

import com.goodoldtimes.logisticspipes.LogisticsDisplay.StatsPayload;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * What the network monitor shows of a logistics pipe (170 × 200): the stacks it sent, the items it
 * received and the stacks it relayed, since it was loaded and since it was placed. It is a snapshot
 * of the moment of the click. Esc, the inventory key or a click closes it; the game goes on behind.
 * <p>
 * The outbound line is the number of stacks in flight that started at the pipe. The inbound line is
 * always 0, as in the original, which never counts a stack there.
 */
public class RoutingStatsScreen extends Screen {
	private static final int WIDTH = 170;
	private static final int HEIGHT = 200;
	private static final int BLACK = 0xFF000000;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int LIGHT_GREY = 0xFFC6C6C6;
	private static final int DARK_GREY = 0xFF555555;
	private static final int NAME_COLOUR = 0xFF83601C;
	private static final int TEXT_COLOUR = 0xFF303030;
	private static final int CLOSE_COLOUR = 0xFF404040;
	/** Right end of the labels of the lines, and the middles of the columns of numbers. */
	private static final int LABEL_RIGHT = 60;
	private static final int TRAFFIC_X = 80;
	private static final int SESSION_X = 85;
	private static final int LIFETIME_X = 130;
	private static final int NAME_Y = 10;
	private static final int INBOUND_Y = 25;
	private static final int OUTBOUND_Y = 40;
	private static final int HEADER_Y = 55;
	private static final int SENT_Y = 65;
	private static final int RECEIVED_Y = 80;
	private static final int RELAYED_Y = 95;
	private static final int CLOSE_Y = HEIGHT - 20;

	/** What the inbound line shows, whatever is on its way to the pipe. */
	private static final int INBOUND = 0;

	private final StatsPayload stats;
	private int left;
	private int top;

	public RoutingStatsScreen(StatsPayload stats) {
		super(Component.translatable(stats.name()));
		this.stats = stats;
	}

	/** Called from {@link LogisticsCoreClient#register()}. */
	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(StatsPayload.TYPE,
				(payload, context) -> context.client().gui.setScreen(new RoutingStatsScreen(payload)));
	}

	@Override
	protected void init() {
		super.init();
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int right = left + WIDTH;
		int bottom = top + HEIGHT;
		graphics.fill(left + 2, top, right - 3, top + 1, BLACK);
		graphics.fill(left + 3, bottom - 1, right - 2, bottom, BLACK);
		graphics.fill(left, top + 2, left + 1, bottom - 3, BLACK);
		graphics.fill(right - 1, top + 3, right, bottom - 2, BLACK);
		graphics.fill(left + 3, top + 3, right - 1, bottom - 1, DARK_GREY);
		graphics.fill(left + 1, top + 1, right - 3, bottom - 3, WHITE);
		graphics.fill(left + 3, top + 3, right - 3, bottom - 3, LIGHT_GREY);
		// The rounded corners, pixel by pixel.
		LogisticsScreenText.point(graphics, left + 1, top + 1, BLACK);
		LogisticsScreenText.point(graphics, left + 3, top + 3, WHITE);
		LogisticsScreenText.point(graphics, right - 3, top + 1, BLACK);
		LogisticsScreenText.point(graphics, right - 2, top + 2, BLACK);
		LogisticsScreenText.point(graphics, right - 3, top + 2, LIGHT_GREY);
		LogisticsScreenText.point(graphics, left + 1, bottom - 3, BLACK);
		LogisticsScreenText.point(graphics, left + 2, bottom - 2, BLACK);
		LogisticsScreenText.point(graphics, left + 2, bottom - 3, LIGHT_GREY);
		LogisticsScreenText.point(graphics, right - 2, bottom - 2, BLACK);
		LogisticsScreenText.point(graphics, right - 4, bottom - 4, DARK_GREY);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		LogisticsScreenText.centred(graphics, font, title, left + WIDTH / 2, top + NAME_Y, NAME_COLOUR);
		label(graphics, "inbound", INBOUND_Y);
		number(graphics, INBOUND, TRAFFIC_X, INBOUND_Y);
		label(graphics, "outbound", OUTBOUND_Y);
		number(graphics, stats.outbound(), TRAFFIC_X, OUTBOUND_Y);
		LogisticsScreenText.centred(graphics, font, text("session"), left + SESSION_X, top + HEADER_Y, TEXT_COLOUR);
		LogisticsScreenText.centred(graphics, font, text("lifetime"), left + LIFETIME_X, top + HEADER_Y, TEXT_COLOUR);
		row(graphics, "sent", stats.session().sent(), stats.lifetime().sent(), SENT_Y);
		row(graphics, "received", stats.session().received(), stats.lifetime().received(), RECEIVED_Y);
		row(graphics, "relayed", stats.session().relayed(), stats.lifetime().relayed(), RELAYED_Y);
		LogisticsScreenText.centred(graphics, font, text("close"), left + WIDTH / 2, top + CLOSE_Y, CLOSE_COLOUR);
	}

	private static Component text(String key) {
		return Component.translatable("container.good-old-times.logistics.stats." + key);
	}

	private void row(GuiGraphicsExtractor graphics, String key, long session, long lifetime, int y) {
		label(graphics, key, y);
		number(graphics, session, SESSION_X, y);
		number(graphics, lifetime, LIFETIME_X, y);
	}

	private void label(GuiGraphicsExtractor graphics, String key, int y) {
		Component label = text(key);
		LogisticsScreenText.label(graphics, font, label, left + LABEL_RIGHT - font.width(label), top + y, TEXT_COLOUR);
	}

	private void number(GuiGraphicsExtractor graphics, long number, int x, int y) {
		LogisticsScreenText.centred(graphics, font, Component.literal(Long.toString(number)), left + x, top + y, TEXT_COLOUR);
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

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		onClose();
		return true;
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
