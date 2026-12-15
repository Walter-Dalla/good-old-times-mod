package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.logisticspipes.logic.ChassisRule;
import com.goodoldtimes.logisticspipes.routing.SinkReply;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What the module in one slot of a chassis does to the inventory the chassis points at; each
 * {@link com.goodoldtimes.logisticspipes.logic.ModuleKind} has its own ({@link Modules}). Every hook
 * does nothing by default.
 * <p>
 * It exists while its item is in the slot, and its settings go with it. {@link #tick}, {@link #sinks}
 * and {@link #open} are called only on the server and while the pipe is in the network;
 * {@link #load} and {@link #save} also outside it. A module that offers items to requests implements
 * {@link RequestService.Provides}.
 */
public abstract class PipeModule implements ChassisRule.Module<ItemKey> {
	/**
	 * Where a module is.
	 *
	 * @param slot its slot in the chassis, from 0
	 */
	public record Context(PipeHost host, int slot) {
		/**
		 * The inventory the chassis points at, through the face that touches it; null when there is
		 * none there. Found again at each call. To look through another face, or to know which one the
		 * chassis points to, ask {@link PipeHost#target()}.
		 */
		public @Nullable Storage<ItemVariant> pointed() {
			Direction face = host.target();
			return face == null ? null : Inventories.at(host.level(), host.pos(), face, null);
		}
	}

	protected final Context context;

	protected PipeModule(Context context) {
		this.context = context;
	}

	/** Every server tick while the chassis is enabled, the modules in slot order. */
	public void tick() {
	}

	/**
	 * Whether it wants an item the network has no destination for. Asked only when at least one fits
	 * in the pointed inventory; the chassis puts that room in the reply.
	 */
	@Override
	public @Nullable SinkReply sinks(ItemKey item) {
		return null;
	}

	/** Writes the settings into the child of its slot. */
	public void save(ValueOutput output) {
	}

	/** Reads what {@link #save} wrote; every key may be missing. */
	public void load(ValueInput input) {
	}

	/**
	 * Opens its menu for a player.
	 *
	 * @return false when it has none
	 */
	public boolean open(ServerPlayer player) {
		return false;
	}
}
