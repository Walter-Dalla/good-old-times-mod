package com.goodoldtimes.client.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.TradeOMatMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The trade-o-mat's screen (176 × 166) in the two shapes of {@link TradeOMatMenu}: the owner's,
 * with the trades the machine has done ("Performed" / "Trades:" and the number) right of the
 * slots, and the customer's, with "Want:" and "Offer:" beside the two samples and the stock
 * below them, its number red while the stock is empty.
 * <p>
 * The sheets are the original ones: the slots of {@link TradeOMatMenu} are where they draw them. The
 * customer's sheet draws no frame around the two samples, which the texts beside them name.
 */
public class TradeOMatScreen extends AbstractContainerScreen<TradeOMatMenu> {
	private static final Identifier OWNER_BACKGROUND = GoodOldTimes.id("textures/gui/container/trade_o_mat_owner.png");
	private static final Identifier CUSTOMER_BACKGROUND = GoodOldTimes.id("textures/gui/container/trade_o_mat_customer.png");
	private static final String KEY = "container." + GoodOldTimes.MOD_ID + ".trade_o_mat.";
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 176;
	private static final int HEIGHT = 166;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	/** The light red of an empty stock, opaque. */
	private static final int EMPTY_COLOUR = 0xFF000000 | 0xFF5555;
	private static final int INVENTORY_LABEL_Y = HEIGHT - 96 + 2;
	/** The owner's counter: two label lines and the number, right of the slots. */
	static final int TRADES_X = 112;
	static final int TRADES_Y = 20;
	static final int LINE = 8;
	/** The customer's labels: beside the demand and the offer samples, and the stock under them. */
	static final int LABEL_X = 12;
	static final int WANT_Y = 23;
	static final int OFFER_Y = 42;
	static final int STOCK_Y = 60;
	static final int STOCK_X = 50;

	public TradeOMatScreen(TradeOMatMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		Identifier background = menu.owner() ? OWNER_BACKGROUND : CUSTOMER_BACKGROUND;
		graphics.blit(GuiPipeline.TEXTURED, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, (imageWidth - font.width(title)) / 2, 6, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, 8, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
		if (menu.owner()) {
			graphics.text(font, Component.translatable(KEY + "performed"), TRADES_X, TRADES_Y, LABEL_COLOUR, false);
			graphics.text(font, Component.translatable(KEY + "trades"), TRADES_X, TRADES_Y + LINE, LABEL_COLOUR, false);
			graphics.text(font, Component.literal(Integer.toString(menu.totalTrades())), TRADES_X, TRADES_Y + 2 * LINE, LABEL_COLOUR, false);
			return;
		}
		graphics.text(font, Component.translatable(KEY + "want"), LABEL_X, WANT_Y, LABEL_COLOUR, false);
		graphics.text(font, Component.translatable(KEY + "offer"), LABEL_X, OFFER_Y, LABEL_COLOUR, false);
		Component stockLabel = Component.translatable(KEY + "stock");
		graphics.text(font, stockLabel, LABEL_X, STOCK_Y, LABEL_COLOUR, false);
		int stock = menu.stock();
		// The number under the samples, pushed right when a longer translation of the label reaches it.
		int stockX = Math.max(STOCK_X, LABEL_X + font.width(stockLabel) + font.width(" "));
		graphics.text(font, Component.literal(Integer.toString(stock)), stockX, STOCK_Y, stock > 0 ? LABEL_COLOUR : EMPTY_COLOUR, false);
	}
}
