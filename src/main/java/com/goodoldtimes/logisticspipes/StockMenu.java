package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.logisticspipes.request.ExtractionMode;

import io.netty.buffer.ByteBuf;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;

/**
 * Nine ghost slots and one or two settings: the screen of what a provider offers and of what a
 * supplier keeps stocked. The ghost slots come first (0 to 8), then the 36 of the player.
 * <p>
 * Each kind of pipe registers its own menu type, all built by {@link #client}.
 */
public final class StockMenu extends GhostMenu {
	/** Ghost slots on each side of the square. */
	public static final int GRID = 3;
	public static final int GRID_X = 72;
	public static final int GRID_Y = 18;
	public static final int INVENTORY_X = 18;
	public static final int INVENTORY_Y = 97;

	/** Menu button that flips {@link Holder#flag()}. */
	public static final int BUTTON_FLAG = 0;
	/** Menu button that goes to the next {@link Holder#mode()}; only {@link Variant#PROVIDER} has it. */
	public static final int BUTTON_MODE = 1;

	/** The module slot of a pipe that shows its own settings, not a module's. */
	public static final int NO_MODULE = -1;

	/** Whose settings the menu shows. */
	public enum Variant {
		/** One of each item; the flag excludes the items instead of including them. */
		PROVIDER(1, "container.good-old-times.logistics.provider.title"),
		/** Counts; the flag allows partial requests. */
		SUPPLIER(127, "container.good-old-times.logistics.supplier.title"),
		/** As {@link #SUPPLIER}, for filled containers. */
		LIQUID_SUPPLIER(127, "container.good-old-times.logistics.liquid_supplier.title");

		static final StreamCodec<ByteBuf, Variant> STREAM_CODEC = ByteBufCodecs.idMapper(
				index -> values()[Math.clamp(index, 0, values().length - 1)], Variant::ordinal);

		private final int limit;
		private final String titleKey;

		Variant(int limit, String titleKey) {
			this.limit = limit;
			this.titleKey = titleKey;
		}

		/** Empty slots for the items of this variant, with its count limit. */
		public GhostContainer newItems() {
			return new GhostContainer(GRID * GRID, limit);
		}

		public Component title() {
			return Component.translatable(titleKey);
		}
	}

	/** The settings the menu reads and changes, in the pipe or module that owns them. */
	public interface Holder {
		/** Made by {@link Variant#newItems()} of the variant the menu opens with. */
		GhostContainer items();

		/** Provider: whether the items are excluded; suppliers: whether partial requests are allowed. */
		boolean flag();

		void setFlag(boolean flag);

		/** The extraction mode of a provider; the suppliers have none. */
		default ExtractionMode mode() {
			return ExtractionMode.NORMAL;
		}

		default void setMode(ExtractionMode mode) {
		}
	}

	/**
	 * What the client needs to build the menu.
	 *
	 * @param moduleSlot the slot of the module in its chassis, {@link #NO_MODULE} for a pipe
	 */
	public record Opening(BlockPos pos, int moduleSlot, Variant variant) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Opening> STREAM_CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Opening::pos,
				ByteBufCodecs.VAR_INT, Opening::moduleSlot,
				Variant.STREAM_CODEC, Opening::variant,
				Opening::new);
	}

	private final Opening opening;
	private final Holder holder;

	private StockMenu(MenuType<?> type, int containerId, Inventory inventory, Opening opening, Holder holder) {
		super(type, containerId, inventory, opening.pos());
		this.opening = opening;
		this.holder = holder;
		addGhostSlots(holder.items(), GRID_X, GRID_Y, GRID, GRID);
		addPlayerInventory(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlot(new DataSlot() {
			@Override
			public int get() {
				return holder.flag() ? 1 : 0;
			}

			@Override
			public void set(int value) {
				holder.setFlag(value != 0);
			}
		});
		addDataSlot(new DataSlot() {
			@Override
			public int get() {
				return holder.mode().ordinal();
			}

			@Override
			public void set(int value) {
				ExtractionMode[] modes = ExtractionMode.values();
				holder.setMode(modes[Math.clamp(value, 0, modes.length - 1)]);
			}
		});
	}

	/** Client side: built by the menu type, over settings the server fills. */
	public static StockMenu client(MenuType<?> type, int containerId, Inventory inventory, Opening opening) {
		return new StockMenu(type, containerId, inventory, opening, new Shown(opening.variant()));
	}

	/** Server side: the menu over the settings of a placed pipe or of a module in it. */
	public static StockMenu server(MenuType<?> type, int containerId, Inventory inventory, Opening opening, Holder holder) {
		return new StockMenu(type, containerId, inventory, opening, holder);
	}

	/** Opens the menu for a player, under the variant's title; does nothing on the client. */
	public static void open(Player player, ExtendedMenuType<StockMenu, Opening> type, Opening opening, Holder holder) {
		if (!(player instanceof ServerPlayer)) {
			return;
		}
		player.openMenu(new ExtendedMenuProvider<Opening>() {
			@Override
			public Opening getScreenOpeningData(ServerPlayer opener) {
				return opening;
			}

			@Override
			public Component getDisplayName() {
				return opening.variant().title();
			}

			@Override
			public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
				return server(type, containerId, inventory, opening, holder);
			}
		});
	}

	public Variant variant() {
		return opening.variant();
	}

	/** The slot of the module whose settings these are, {@link #NO_MODULE} for the pipe's own. */
	public int moduleSlot() {
		return opening.moduleSlot();
	}

	/** {@link Holder#flag()}, on the client as last synced. */
	public boolean flag() {
		return holder.flag();
	}

	/** {@link Holder#mode()}, on the client as last synced. */
	public ExtractionMode mode() {
		return holder.mode();
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (button == BUTTON_FLAG) {
			holder.setFlag(!holder.flag());
			return true;
		}
		if (button == BUTTON_MODE && variant() == Variant.PROVIDER) {
			holder.setMode(holder.mode().next());
			return true;
		}
		return false;
	}

	/** The client's copy of the settings. */
	private static final class Shown implements Holder {
		private final GhostContainer items;
		private boolean flag;
		private ExtractionMode mode = ExtractionMode.NORMAL;

		Shown(Variant variant) {
			this.items = variant.newItems();
		}

		@Override
		public GhostContainer items() {
			return items;
		}

		@Override
		public boolean flag() {
			return flag;
		}

		@Override
		public void setFlag(boolean flag) {
			this.flag = flag;
		}

		@Override
		public ExtractionMode mode() {
			return mode;
		}

		@Override
		public void setMode(ExtractionMode mode) {
			this.mode = mode;
		}
	}
}
