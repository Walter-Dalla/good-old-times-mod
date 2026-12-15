package com.goodoldtimes.logisticspipes;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;

/**
 * The nine items a pipe or a module takes from the network, over the player's inventory; in the
 * {@link Variant#WANTED} variant also whether it takes everything nobody else does. What it shows
 * belongs to a {@link Holder}, the basic pipe's logic or a module in a chassis.
 */
public final class ItemSinkMenu extends GhostMenu {
	/** Ghost slots of a holder. */
	public static final int SLOTS = 9;
	/** The module slot of a menu that belongs to the pipe itself. */
	public static final int NO_MODULE = -1;
	/** The menu button that flips the default route; it does nothing in the other variants. */
	public static final int BUTTON_DEFAULT_ROUTE = 0;
	private static final int SLOTS_X = 8;
	private static final int SLOTS_Y = 18;
	private static final int INVENTORY_X = 8;
	private static final int INVENTORY_Y = 60;

	/** What the listed items mean. */
	public enum Variant {
		/** The item sink: the items wanted here, with the default route. */
		WANTED("item_sink", 1),
		/** The terminus: the items that end here. */
		TERMINATED("terminus", 1),
		/** The passive supplier: the items to keep here, and how many of each. */
		KEPT("passive_supplier", 64);

		private final String titleKey;
		private final int limit;

		Variant(String title, int limit) {
			this.titleKey = "container.good-old-times.logistics." + title + ".title";
			this.limit = limit;
		}

		public Component title() {
			return Component.translatable(titleKey);
		}

		/** The highest count of a slot. */
		public int limit() {
			return limit;
		}
	}

	/** Whoever has the list. */
	public interface Holder {
		/** The list: {@link #SLOTS} slots, with the limit of the variant it is shown as. */
		GhostContainer items();

		/** Whether it takes what no other pipe wants; always false outside {@link Variant#WANTED}. */
		boolean defaultRoute();

		void setDefaultRoute(boolean defaultRoute);
	}

	/**
	 * What the client is told when the menu opens.
	 *
	 * @param module the slot of the module in its chassis; {@link #NO_MODULE} for the pipe itself
	 */
	public record Opening(BlockPos pos, int module, Variant variant) {
		public static final StreamCodec<ByteBuf, Opening> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Opening::pos,
				ByteBufCodecs.VAR_INT, Opening::module,
				ByteBufCodecs.idMapper(index -> Variant.values()[index], Variant::ordinal), Opening::variant,
				Opening::new);
	}

	private final Opening opening;
	private final Holder holder;

	private ItemSinkMenu(int containerId, Inventory inventory, Opening opening, Holder holder) {
		super(LogisticsBlocks.ITEM_SINK_MENU, containerId, inventory, opening.pos());
		this.opening = opening;
		this.holder = holder;
		addGhostSlots(holder.items(), SLOTS_X, SLOTS_Y, SLOTS, 1);
		addPlayerInventory(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlot(new DataSlot() {
			@Override
			public int get() {
				return holder.defaultRoute() ? 1 : 0;
			}

			@Override
			public void set(int value) {
				holder.setDefaultRoute(value != 0);
			}
		});
	}

	/** Client side: built by the menu type, over a list of its own that the server fills. */
	static ItemSinkMenu client(int containerId, Inventory inventory, Opening opening) {
		return new ItemSinkMenu(containerId, inventory, opening, new Shown(new GhostContainer(SLOTS, opening.variant().limit())));
	}

	/** Server side: opens the list of {@code holder}, which belongs to the pipe at the position given, for a player. */
	public static void open(ServerPlayer player, Opening opening, Holder holder) {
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
				return new ItemSinkMenu(containerId, inventory, opening, holder);
			}
		});
	}

	public Variant variant() {
		return opening.variant();
	}

	/** The slot of the module in its chassis; {@link #NO_MODULE} for the pipe itself. */
	public int module() {
		return opening.module();
	}

	/** Whether the holder takes what no other pipe wants; on the client, as last synced. */
	public boolean defaultRoute() {
		return holder.defaultRoute();
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (button != BUTTON_DEFAULT_ROUTE || variant() != Variant.WANTED) {
			return false;
		}
		holder.setDefaultRoute(!holder.defaultRoute());
		return true;
	}

	/** What the client shows of the server's holder. */
	private static final class Shown implements Holder {
		private final GhostContainer items;
		private boolean defaultRoute;

		Shown(GhostContainer items) {
			this.items = items;
		}

		@Override
		public GhostContainer items() {
			return items;
		}

		@Override
		public boolean defaultRoute() {
			return defaultRoute;
		}

		@Override
		public void setDefaultRoute(boolean defaultRoute) {
			this.defaultRoute = defaultRoute;
		}
	}
}
