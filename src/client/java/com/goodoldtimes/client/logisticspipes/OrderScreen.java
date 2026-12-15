package com.goodoldtimes.client.logisticspipes;

import java.util.List;

import com.goodoldtimes.client.logisticspipes.OrderGeometry.Box;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.OrderPayloads;
import com.goodoldtimes.logisticspipes.logic.OrderList;

import org.joml.Vector2i;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.ScrollWheelHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The order screen of a logistics pipe (220 × 200): what its network has and can make, 70 items a
 * page. A click chooses an item, the buttons or the wheel set the amount and Request orders it; with
 * Shift the wheel turns the page. The list comes from the server and only changes when asked for:
 * on opening, on coming back from the history, on a change of filter, after an order and with Refresh.
 * <p>
 * The choice is the item clicked: it holds when the page turns or the filter hides it, until a click
 * on an empty cell or a list that no longer has it. The original keeps the place clicked instead,
 * and whatever item comes to that place becomes the chosen one.
 * <p>
 * Esc or the inventory key closes it; the game goes on behind.
 */
public class OrderScreen extends Screen {
	private static final String KEY = "container.good-old-times.logistics.order.";
	private static final int BLACK = 0xFF000000;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int LIGHT_GREY = 0xFFC6C6C6;
	private static final int MIDDLE_GREY = 0xFF8B8B8B;
	private static final int DARK_GREY = 0xFF555555;
	private static final int TEXT_COLOUR = 0xFF404040;
	private static final int BIG_STEP = 10;

	private final BlockPos pos;
	private final boolean history;
	private final ScrollWheelHandler wheel = new ScrollWheelHandler();
	private List<OrderList.Entry<ItemKey>> entries = List.of();
	private OrderList.Filter filter = OrderList.Filter.BOTH;
	private OrderList<ItemKey> list = new OrderList<>(entries, ItemKey.ORDER, filter);
	private @Nullable ItemKey selected;
	private int page;
	private int amount = 1;
	private int left;
	private int top;

	/**
	 * @param pos     the pipe that orders
	 * @param history whether the pipe keeps a history to ask for
	 */
	public OrderScreen(BlockPos pos, boolean history) {
		super(text("title"));
		this.pos = pos;
		this.history = history;
	}

	/** The pipe that orders. */
	BlockPos pos() {
		return pos;
	}

	/** Takes what the server says the network offers, in any order; an item gone from it is no longer chosen. */
	void setEntries(List<OrderList.Entry<ItemKey>> entries) {
		this.entries = entries;
		if (entries.stream().noneMatch(entry -> entry.item().equals(selected))) {
			selected = null;
		}
		rebuildList();
	}

	private void rebuildList() {
		list = new OrderList<>(entries, ItemKey.ORDER, filter);
		turnPage(0);
	}

	/** Asks the server what the network offers now. */
	private void requestList() {
		send(new OrderPayloads.ListRequest(pos));
	}

	private static void send(CustomPacketPayload payload) {
		if (ClientPlayNetworking.canSend(payload.type())) {
			ClientPlayNetworking.send(payload);
		}
	}

	/** Also when the history closes: a list that arrived behind it was not taken. */
	@Override
	public void added() {
		super.added();
		requestList();
	}

	@Override
	protected void init() {
		super.init();
		left = (width - OrderGeometry.WIDTH) / 2;
		top = (height - OrderGeometry.HEIGHT) / 2;
		addButton(OrderGeometry.REQUEST, text("request"), button -> order());
		addButton(OrderGeometry.NEXT_PAGE, Component.literal(">"), button -> turnPage(1));
		addButton(OrderGeometry.PREVIOUS_PAGE, Component.literal("<"), button -> turnPage(-1));
		addButton(OrderGeometry.REFRESH, text("refresh"), button -> requestList());
		addButton(OrderGeometry.MINUS_TEN, Component.literal("--"), button -> changeAmount(-BIG_STEP));
		addButton(OrderGeometry.MINUS_ONE, Component.literal("-"), button -> changeAmount(-1));
		addButton(OrderGeometry.PLUS_ONE, Component.literal("+"), button -> changeAmount(1));
		addButton(OrderGeometry.PLUS_TEN, Component.literal("++"), button -> changeAmount(BIG_STEP));
		if (history) {
			addButton(OrderGeometry.HISTORY, text("history"), button -> requestHistory());
		}
		addButton(OrderGeometry.FILTER, filterName(), this::nextFilter);
	}

	private void addButton(Box box, Component label, Button.OnPress action) {
		addRenderableWidget(Button.builder(label, action).bounds(left + box.x(), top + box.y(), box.width(), box.height()).build());
	}

	private static Component text(String key, Object... values) {
		return Component.translatable(KEY + key, values);
	}

	private Component filterName() {
		return text(switch (filter) {
			case BOTH -> "filter.both";
			case CRAFT -> "filter.craft";
			case SUPPLY -> "filter.supply";
		});
	}

	private void order() {
		if (selected != null) {
			send(new OrderPayloads.Order(pos, selected.stack(1), amount));
			requestList();
		}
	}

	private void requestHistory() {
		if (selected != null) {
			send(new OrderPayloads.HistoryRequest(pos, selected.stack(1)));
		}
	}

	private void nextFilter(Button button) {
		filter = filter.next();
		button.setMessage(filterName());
		rebuildList();
		requestList();
	}

	private void turnPage(int pages) {
		page = Math.clamp(page + pages, 0, list.pages() - 1);
	}

	private void changeAmount(int delta) {
		amount = OrderList.step(amount, delta);
	}

	/** The entry at a point of the window, null where there is none. */
	private OrderList.@Nullable Entry<ItemKey> entryAt(double x, double y) {
		int cell = OrderGeometry.cellAt(x - left, y - top);
		List<OrderList.Entry<ItemKey>> shown = list.page(page);
		return cell == OrderGeometry.NO_CELL || cell >= shown.size() ? null : shown.get(cell);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		extractPanel(graphics, left, top, OrderGeometry.WIDTH, OrderGeometry.HEIGHT);
	}

	/** The raised grey panel of the mod's screens that have no image. */
	static void extractPanel(GuiGraphicsExtractor graphics, int left, int top, int width, int height) {
		int right = left + width;
		int bottom = top + height;
		graphics.fill(left + 2, top, right - 3, top + 1, BLACK);
		graphics.fill(left + 3, bottom - 1, right - 2, bottom, BLACK);
		graphics.fill(left, top + 2, left + 1, bottom - 3, BLACK);
		graphics.fill(right - 1, top + 3, right, bottom - 2, BLACK);
		graphics.fill(left + 3, top + 3, right - 1, bottom - 1, DARK_GREY);
		graphics.fill(left + 1, top + 1, right - 3, bottom - 3, WHITE);
		graphics.fill(left + 3, top + 3, right - 3, bottom - 3, LIGHT_GREY);
		// The rounded corners, pixel by pixel.
		point(graphics, left + 1, top + 1, BLACK);
		point(graphics, left + 3, top + 3, WHITE);
		point(graphics, right - 3, top + 1, BLACK);
		point(graphics, right - 2, top + 2, BLACK);
		point(graphics, right - 3, top + 2, LIGHT_GREY);
		point(graphics, left + 1, bottom - 3, BLACK);
		point(graphics, left + 2, bottom - 2, BLACK);
		point(graphics, left + 2, bottom - 3, LIGHT_GREY);
		point(graphics, right - 2, bottom - 2, BLACK);
		point(graphics, right - 4, bottom - 4, DARK_GREY);
	}

	private static void point(GuiGraphicsExtractor graphics, int x, int y, int colour) {
		graphics.fill(x, y, x + 1, y + 1, colour);
	}

	/** The buttons come last: a long amount goes under them. */
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		label(graphics, title, OrderGeometry.titleX(font.width(title)), OrderGeometry.HEADER_Y);
		centred(graphics, text("page", page + 1, list.pages()), OrderGeometry.PAGE_X, OrderGeometry.HEADER_Y);
		centred(graphics, text("amount"), OrderGeometry.CENTRE_X, OrderGeometry.AMOUNT_LABEL_Y);
		centred(graphics, Component.literal(Integer.toString(amount)), OrderGeometry.CENTRE_X, OrderGeometry.AMOUNT_Y);
		if (selected != null) {
			centred(graphics, fitted(selected.stack(1).getHoverName()), OrderGeometry.CENTRE_X, OrderGeometry.NAME_Y);
		}
		Box grid = OrderGeometry.GRID;
		graphics.fill(left + grid.x(), top + grid.y(), left + grid.right(), top + grid.bottom(), MIDDLE_GREY);
		List<OrderList.Entry<ItemKey>> shown = list.page(page);
		for (int i = 0; i < shown.size(); i++) {
			extractEntry(graphics, shown.get(i), OrderGeometry.cell(i));
		}
		super.extractRenderState(graphics);
		OrderList.Entry<ItemKey> hovered = entryAt(graphics.mouseX(), graphics.mouseY());
		if (hovered != null) {
			graphics.setTooltipForNextFrame(font, hovered.item().stack(1), graphics.mouseX(), graphics.mouseY());
		}
	}

	/** An item that can only be made shows the count 0. */
	private void extractEntry(GuiGraphicsExtractor graphics, OrderList.Entry<ItemKey> entry, Box cell) {
		int x = left + cell.x();
		int y = top + cell.y();
		if (entry.item().equals(selected)) {
			graphics.fill(x - 4, y - 2, x + 18, y + 18, BLACK);
			graphics.fill(x - 3, y - 1, x + 17, y + 17, WHITE);
			graphics.fill(x - 2, y, x + 16, y + 16, DARK_GREY);
		}
		graphics.item(entry.item().stack(1), x, y);
		String count = OrderList.countText(entry.available());
		graphics.text(font, count, left + OrderGeometry.countX(cell, font.width(count)), top + OrderGeometry.countY(cell), WHITE, true);
	}

	/** The name, cut to the room between the buttons beside it. */
	private Component fitted(Component name) {
		if (font.width(name) <= OrderGeometry.NAME_WIDTH) {
			return name;
		}
		int room = OrderGeometry.NAME_WIDTH - font.width(CommonComponents.ELLIPSIS);
		String whole = name.getString();
		return Component.literal(font.substrByWidth(name, room).getString(whole.length())).append(CommonComponents.ELLIPSIS);
	}

	private void label(GuiGraphicsExtractor graphics, Component text, int x, int y) {
		graphics.text(font, text, left + x, top + y, TEXT_COLOUR, false);
	}

	private void centred(GuiGraphicsExtractor graphics, Component text, int x, int y) {
		label(graphics, text, x - font.width(text) / 2, y);
	}

	/** A click on an empty cell chooses nothing. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		if (OrderGeometry.cellAt(event.x() - left, event.y() - top) == OrderGeometry.NO_CELL) {
			return false;
		}
		OrderList.Entry<ItemKey> entry = entryAt(event.x(), event.y());
		selected = entry == null ? null : entry.item();
		return true;
	}

	/** Up lowers the amount, or goes back a page with Shift. */
	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		Vector2i notches = wheel.onMouseScroll(scrollX, scrollY);
		// Some systems turn the wheel sideways while Shift is down.
		int up = notches.y == 0 ? -notches.x : notches.y;
		if (up == 0) {
			return false;
		}
		if (minecraft.hasShiftDown()) {
			turnPage(up > 0 ? -1 : 1);
		} else {
			changeAmount(-up);
		}
		return true;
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
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}
}
