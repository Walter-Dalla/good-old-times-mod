package com.goodoldtimes.logisticspipes;

import java.util.List;

import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.goodoldtimes.logisticspipes.routing.SinkReply;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What one logistics pipe does besides relaying items; each {@link LogisticsPipeKind} has its own
 * ({@link PipeLogics}). Every hook does nothing by default.
 * <p>
 * It is built with its pipe, on both sides and before the pipe is in a level. {@link #tick},
 * {@link #sinks}, {@link #stillWants}, {@link #arrived}, {@link #lost}, {@link #givenUp},
 * {@link #takes} and {@link #wrenched} are called only on the server and while the pipe is in the network
 * ({@link PipeHost#joined()}); {@link #load}, {@link #save} and {@link #drops} also outside it, so
 * they never ask for the router, the network or the level.
 */
public abstract class PipeLogic {
	protected final PipeHost host;

	protected PipeLogic(PipeHost host) {
		this.host = host;
	}

	/**
	 * The pipe has just joined the network, for the first time or again: before any search finds a
	 * way to or from it, and, after a load, well before the first {@link #tick()}.
	 */
	public void joinedNet() {
	}

	/**
	 * Every server tick, after the pipe's items, its search and its queue; also while a gate has the
	 * pipe switched off: a logic that then stops asks {@link PipeHost#enabled()} itself.
	 */
	public void tick() {
	}

	/**
	 * Whether this pipe takes items of the network that have no destination, and how strongly. Only
	 * a question: nothing is on its way yet. Not asked of a disabled pipe.
	 *
	 * @param count how many there are
	 * @return null when it does not want them
	 */
	public @Nullable SinkReply sinks(ItemKey item, int count) {
		return null;
	}

	/**
	 * Whether this pipe, the destination of a stack that reached its centre, still wants it; if not,
	 * the stack is sent elsewhere. Asked of a disabled pipe too.
	 *
	 * @param stack the travelling stack itself: shrinking it leaves a part of it here, to be sent
	 *              apart; never down to nothing
	 */
	public boolean stillWants(ItemStack stack) {
		return true;
	}

	/** A stack sent to this pipe reached its centre and is about to leave by the face it is delivered to. Read only. */
	public void arrived(ItemStack stack) {
	}

	/** A stack sent to this pipe will not come: it got another destination, or none. Read only. */
	public void lost(ItemStack stack) {
	}

	/**
	 * A pipe that had accepted to send items here gave the order up: they never left, and nobody sends
	 * them any more. A pipe that asked once, for a player or for a craft, has nothing to do about it.
	 *
	 * @param count how many were still to be sent
	 */
	public void givenUp(ItemKey item, int count) {
	}

	/**
	 * An item about to go into the inventory on a face.
	 *
	 * @return true when the logic took the item: nothing is inserted nor dropped
	 */
	public boolean takes(TravelingItem<ItemStack> item, Direction face) {
		return false;
	}

	/** A click with BuildCraft's wrench, sneaking or not. */
	public InteractionResult wrenched(Player player) {
		return InteractionResult.SUCCESS;
	}

	/** Writes the logic's data into a child of the pipe's. */
	public void save(ValueOutput output) {
	}

	/** Reads what {@link #save} wrote; every key may be missing. */
	public void load(ValueInput input) {
	}

	/** What the pipe drops for the logic when it breaks, besides itself and the items in it. */
	public List<ItemStack> drops() {
		return List.of();
	}
}
