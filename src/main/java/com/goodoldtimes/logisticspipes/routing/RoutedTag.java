package com.goodoldtimes.logisticspipes.routing;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** What an item in flight knows about its own way. Plain pipes carry it untouched. */
public final class RoutedTag {
	private @Nullable UUID source;
	private @Nullable UUID destination;
	private TransportMode mode;
	private boolean doNotBuffer;

	/** The tag of an item that no logistics pipe has seen yet. */
	public RoutedTag() {
		this(null, null, TransportMode.UNKNOWN, false);
	}

	public RoutedTag(@Nullable UUID source, @Nullable UUID destination, TransportMode mode, boolean doNotBuffer) {
		this.source = source;
		this.destination = destination;
		this.mode = mode;
		this.doNotBuffer = doNotBuffer;
	}

	/** The pipe that sent the item, or the last one that looked for a destination for it. */
	public @Nullable UUID source() {
		return source;
	}

	public void setSource(@Nullable UUID source) {
		this.source = source;
	}

	/** The pipe the item is going to. */
	public @Nullable UUID destination() {
		return destination;
	}

	public void setDestination(@Nullable UUID destination) {
		this.destination = destination;
	}

	public TransportMode mode() {
		return mode;
	}

	public void setMode(TransportMode mode) {
		this.mode = mode;
	}

	/** Whether the item drops, instead of waiting in the pipe, when it finds no exit. */
	public boolean doNotBuffer() {
		return doNotBuffer;
	}

	public void setDoNotBuffer(boolean doNotBuffer) {
		this.doNotBuffer = doNotBuffer;
	}

	/** An independent tag with the same values. */
	public RoutedTag copy() {
		return new RoutedTag(source, destination, mode, doNotBuffer);
	}
}
