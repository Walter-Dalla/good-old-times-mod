package com.goodoldtimes.logisticspipes;

import java.util.UUID;

import com.goodoldtimes.logisticspipes.routing.RouterNet;
import com.goodoldtimes.logisticspipes.routing.TransportMode;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/** The logistics pipe as its {@link PipeLogic} sees it. */
public interface PipeHost {
	/** The level of the pipe; throws {@link IllegalStateException} on the client and out of any level. */
	ServerLevel level();

	BlockPos pos();

	LogisticsPipeKind kind();

	/** Whether the pipe is in the network: not before its first server tick, after it left, nor on the client. */
	boolean joined();

	/** The id of this pipe's router; throws {@link IllegalStateException} while not {@link #joined()}. */
	UUID routerId();

	/** The network; throws {@link IllegalStateException} while not {@link #joined()}. */
	RouterNet net();

	/** Whether no gate has switched the pipe off. */
	boolean enabled();

	/**
	 * Queues a stack to leave through the network; one queued stack enters the pipe each tick. The
	 * pipe keeps a copy: the stack given stays the caller's, here and in the two methods below.
	 *
	 * @param from        the face of this pipe the stack starts on, moving inwards: the side of the
	 *                    inventory it was taken from
	 * @param destination the router it goes to; null = it waits in this pipe first, and only then
	 *                    is offered to the network
	 */
	void send(ItemStack stack, Direction from, @Nullable UUID destination, TransportMode mode);

	/**
	 * Queues a stack as {@link #send} does, for the network to choose its destination as soon as it
	 * reaches the centre; this pipe may be the one chosen.
	 */
	void sendUnassigned(ItemStack stack, Direction from, TransportMode mode);

	/** Puts a stack in the pipe at once, as an item no logistics pipe has seen. */
	void sendUnrouted(ItemStack stack, Direction from, float speed);

	/**
	 * Whether some pipe of the network would take the item now.
	 *
	 * @param allowDefault whether a pipe that takes it only as a default route counts
	 * @param excludeHere  whether this pipe is left out
	 */
	boolean hasDestination(ItemKey item, boolean allowDefault, boolean excludeHere);

	/** The logic's saved data changed. */
	void changed();

	/** The face a chassis points to; null when it points to none, and for every other pipe. */
	@Nullable Direction target();
}
