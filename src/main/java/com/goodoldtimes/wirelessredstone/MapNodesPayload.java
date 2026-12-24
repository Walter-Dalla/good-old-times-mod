package com.goodoldtimes.wirelessredstone;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.saveddata.maps.MapId;

/**
 * The points of the wireless maps in the player's hands, in place of what the client knew; id
 * {@code good-old-times:wireless_map_nodes}, server to client, on each change. A map with no point is
 * not in the list.
 */
public record MapNodesPayload(List<Layer> layers) implements CustomPacketPayload {
	public static final Type<MapNodesPayload> TYPE = new Type<>(GoodOldTimes.id("wireless_map_nodes"));
	public static final StreamCodec<ByteBuf, MapNodesPayload> CODEC = StreamCodec.composite(
			Layer.CODEC.apply(ByteBufCodecs.list()), MapNodesPayload::layers, MapNodesPayload::new);
	/** What a client knows before the first list. */
	static final MapNodesPayload NONE = new MapNodesPayload(List.of());

	/** The points of one map. */
	public record Layer(MapId map, List<Point> points) {
		private static final StreamCodec<ByteBuf, Layer> CODEC = StreamCodec.composite(
				MapId.STREAM_CODEC, Layer::map, Point.CODEC.apply(ByteBufCodecs.list()), Layer::points, Layer::new);
	}

	/**
	 * An emitter that is on.
	 *
	 * @param x pixels from the left edge of the map, 0 to 128; a block falls between pixels
	 * @param z pixels from the top edge
	 */
	public record Point(float x, float z, int frequency) {
		private static final StreamCodec<ByteBuf, Point> CODEC = StreamCodec.composite(
				ByteBufCodecs.FLOAT, Point::x, ByteBufCodecs.FLOAT, Point::z, ByteBufCodecs.VAR_INT, Point::frequency, Point::new);
	}

	@Override
	public Type<MapNodesPayload> type() {
		return TYPE;
	}
}
