package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.builders.Blueprint;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import io.netty.buffer.ByteBuf;

/**
 * The screen of the blueprint library, menu type {@code good-old-times:blueprint_library}, at the
 * places of the 3.1.5 panel (176 x 225): slot 0 (in) at 153,61, slot 1 (stored) at 109,61, slot 2
 * (blank) at 109,79, slot 3 (out) at 153,79, then the 27 slots of the player inventory and the 9
 * of the hotbar. Data slots: the two counts and whether the library is locked.
 *
 * <p>The list is the opening player's library ({@link BlueprintStore#library}), in pages of
 * {@link #PAGE_SIZE}. The server sends the page shown to the client in a {@link PagePayload}
 * whenever it changes; the client hands it to {@link #acceptPage}. The buttons are menu buttons
 * ({@link #clickMenuButton}): {@link #BUTTON_PREVIOUS}, {@link #BUTTON_NEXT}, {@link #BUTTON_DELETE}
 * (the selected entry leaves the player's list), {@link #BUTTON_LOCK}, and
 * {@link #BUTTON_SELECT_FIRST} + row to select the entry of a row.
 */
public class BlueprintLibraryMenu extends AbstractContainerMenu {
	/** Names per page, as the original. */
	public static final int PAGE_SIZE = 12;
	public static final int BUTTON_PREVIOUS = 0;
	public static final int BUTTON_NEXT = 1;
	public static final int BUTTON_DELETE = 2;
	public static final int BUTTON_LOCK = 3;
	/** Selecting row {@code r} of the page is button {@code BUTTON_SELECT_FIRST + r}. */
	public static final int BUTTON_SELECT_FIRST = 10;

	public static final int LIBRARY_FIRST = 0;
	public static final int INVENTORY_FIRST = LIBRARY_FIRST + BlueprintLibraryBlockEntity.SLOTS;
	public static final int HOTBAR_FIRST = INVENTORY_FIRST + 27;
	public static final int SLOT_COUNT = HOTBAR_FIRST + 9;
	public static final int IN_X = 153;
	public static final int STORED_X = 109;
	public static final int TOP_Y = 61;
	public static final int BOTTOM_Y = 79;
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 140;
	public static final int HOTBAR_Y = 198;
	public static final int DATA_PROGRESS_IN = 0;
	public static final int DATA_PROGRESS_OUT = 1;
	public static final int DATA_LOCKED = 2;
	private static final int DATA_COUNT = 3;

	/** One line of the page: the entry's number, its name and whether it is a template. */
	public record Line(int number, String name, boolean template) {
		public static final StreamCodec<ByteBuf, Line> STREAM_CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Line::number, ByteBufCodecs.STRING_UTF8, Line::name, ByteBufCodecs.BOOL, Line::template, Line::new);

		public Line {
			Objects.requireNonNull(name);
		}

		/** The kind of the entry. */
		public Blueprint.Kind kind() {
			return template ? Blueprint.Kind.TEMPLATE : Blueprint.Kind.BLUEPRINT;
		}
	}

	/**
	 * The page a library screen shows, id {@code good-old-times:blueprint_library_page}, server to
	 * client: the menu it is for, the index of its first line in the player's list, the list's
	 * size, the selected entry's number (0 for none) and up to {@link #PAGE_SIZE} lines.
	 */
	public record PagePayload(int containerId, int first, int total, int selected, List<Line> lines) implements CustomPacketPayload {
		public static final Type<PagePayload> TYPE = new Type<>(GoodOldTimes.id("blueprint_library_page"));
		public static final StreamCodec<RegistryFriendlyByteBuf, PagePayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, PagePayload::containerId, ByteBufCodecs.VAR_INT, PagePayload::first,
				ByteBufCodecs.VAR_INT, PagePayload::total, ByteBufCodecs.VAR_INT, PagePayload::selected,
				Line.STREAM_CODEC.apply(ByteBufCodecs.list(PAGE_SIZE)), PagePayload::lines, PagePayload::new);

		public PagePayload {
			lines = List.copyOf(lines);
		}

		@Override
		public Type<PagePayload> type() {
			return TYPE;
		}
	}

	/** The library: on the server the one opened, on the client the one at the opening position (null if not loaded). */
	private final @Nullable BlueprintLibraryBlockEntity library;
	private final Player player;
	private final boolean server;
	private final Container container;
	private final ContainerData data;
	/** Server side: the index of the page's first line. Client side: as last received. */
	private int first;
	/** Client side: the page as last received; server side: as last sent. */
	private @Nullable PagePayload page;

	private BlueprintLibraryMenu(int containerId, Inventory inventory, Container container, ContainerData data,
			@Nullable BlueprintLibraryBlockEntity library, boolean server) {
		super(BuildCraftBlueprints.blueprintLibraryMenu(), containerId);
		checkContainerSize(container, BlueprintLibraryBlockEntity.SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.library = library;
		this.player = inventory.player;
		this.server = server;
		this.container = container;
		this.data = data;
		addSlot(new Slot(container, BlueprintLibraryBlockEntity.IN_SLOT, IN_X, TOP_Y, Slot.Section.CONTAINER));
		addSlot(new Slot(container, BlueprintLibraryBlockEntity.STORED_SLOT, STORED_X, TOP_Y, Slot.Section.CONTAINER));
		addSlot(new Slot(container, BlueprintLibraryBlockEntity.BLANK_SLOT, STORED_X, BOTTOM_Y, Slot.Section.CONTAINER));
		addSlot(new Slot(container, BlueprintLibraryBlockEntity.OUT_SLOT, IN_X, BOTTOM_Y, Slot.Section.CONTAINER));
		addInventoryExtendedSlots(inventory, INVENTORY_X, INVENTORY_Y);
		addInventoryHotbarSlots(inventory, INVENTORY_X, HOTBAR_Y);
		addDataSlots(data);
	}

	/** Server side: the menu over a placed library, listing the opening player's library. */
	public static BlueprintLibraryMenu server(int containerId, Inventory inventory, BlueprintLibraryBlockEntity library) {
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case DATA_PROGRESS_IN -> library.progressIn();
					case DATA_PROGRESS_OUT -> library.progressOut();
					default -> library.locked() ? 1 : 0;
				};
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return DATA_COUNT;
			}
		};
		return new BlueprintLibraryMenu(containerId, inventory, library, data, library, true);
	}

	/** Client side: built by the menu type with the library's position. */
	public static BlueprintLibraryMenu client(int containerId, Inventory inventory, BlockPos pos) {
		BlueprintLibraryBlockEntity library = inventory.player.level().getBlockEntity(pos) instanceof BlueprintLibraryBlockEntity found
				? found : null;
		return new BlueprintLibraryMenu(containerId, inventory, new SimpleContainer(BlueprintLibraryBlockEntity.SLOTS),
				new SimpleContainerData(DATA_COUNT), library, false);
	}

	/** The library, null on the client when it is not loaded. */
	public @Nullable BlueprintLibraryBlockEntity library() {
		return library;
	}

	/** Ticks counted toward moving slot 0 to slot 1, as last synced. */
	public int progressIn() {
		return data.get(DATA_PROGRESS_IN);
	}

	/** Ticks counted toward writing slot 2 into slot 3, as last synced. */
	public int progressOut() {
		return data.get(DATA_PROGRESS_OUT);
	}

	public boolean locked() {
		return data.get(DATA_LOCKED) != 0;
	}

	/** The page shown: on the server the one worked out now, on the client the last one received (empty before any). */
	public PagePayload page() {
		if (server) {
			return currentPage();
		}
		return page != null ? page : new PagePayload(containerId, 0, 0, 0, List.of());
	}

	/** Client side: takes the page the server sent, when it is for this menu. */
	public void acceptPage(PagePayload received) {
		if (received.containerId() == containerId) {
			page = received;
			first = received.first();
		}
	}

	/** The player's list, sorted by name; empty on the client. */
	private List<BlueprintStore.Entry> entries() {
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return List.of();
		}
		return BlueprintStore.get(serverPlayer.level().getServer()).library(player.getUUID());
	}

	private PagePayload currentPage() {
		List<BlueprintStore.Entry> entries = entries();
		first = Math.max(0, Math.min(first, (Math.max(0, entries.size() - 1) / PAGE_SIZE) * PAGE_SIZE));
		List<Line> lines = new ArrayList<>();
		for (int i = first; i < Math.min(entries.size(), first + PAGE_SIZE); i++) {
			BlueprintStore.Entry entry = entries.get(i);
			lines.add(new Line(entry.number(), entry.name(), entry.kind() == Blueprint.Kind.TEMPLATE));
		}
		return new PagePayload(containerId, first, entries.size(), library == null ? 0 : library.selected(), lines);
	}

	/** Sends the page when it changed since the last one sent. */
	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (server && player instanceof ServerPlayer serverPlayer) {
			PagePayload current = currentPage();
			if (!current.equals(page) && ServerPlayNetworking.canSend(serverPlayer, PagePayload.TYPE)) {
				page = current;
				ServerPlayNetworking.send(serverPlayer, current);
			}
		}
	}

	/**
	 * A button of the screen. On the client it only says whether the id names a button, so the
	 * click goes on to the server.
	 */
	@Override
	public boolean clickMenuButton(Player clicker, int id) {
		boolean known = id >= BUTTON_PREVIOUS && id <= BUTTON_LOCK || id >= BUTTON_SELECT_FIRST && id < BUTTON_SELECT_FIRST + PAGE_SIZE;
		if (!server || !known || library == null) {
			return known && library != null;
		}
		PagePayload current = currentPage();
		switch (id) {
			case BUTTON_PREVIOUS -> first = Math.max(0, first - PAGE_SIZE);
			case BUTTON_NEXT -> {
				if (first + PAGE_SIZE < current.total()) {
					first += PAGE_SIZE;
				}
			}
			case BUTTON_DELETE -> {
				if (library.selected() > 0 && clicker instanceof ServerPlayer serverPlayer) {
					BlueprintStore.get(serverPlayer.level().getServer()).removeFromLibrary(clicker.getUUID(), library.selected());
					library.setSelected(0);
				}
			}
			case BUTTON_LOCK -> library.toggleLocked();
			default -> {
				int row = id - BUTTON_SELECT_FIRST;
				if (row >= current.lines().size()) {
					return false;
				}
				library.setSelected(current.lines().get(row).number());
			}
		}
		return true;
	}

	/** Shift-click: the library to the inventory, the inventory into the library. */
	@Override
	public ItemStack quickMoveStack(Player clicker, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved = slotIndex < INVENTORY_FIRST
				? moveItemStackTo(stack, INVENTORY_FIRST, SLOT_COUNT, true)
				: moveItemStackTo(stack, LIBRARY_FIRST, INVENTORY_FIRST, false);
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		if (stack.getCount() == before.getCount()) {
			return ItemStack.EMPTY;
		}
		slot.onTake(clicker, stack);
		return before;
	}

	@Override
	public boolean stillValid(Player clicker) {
		return container.stillValid(clicker);
	}
}
