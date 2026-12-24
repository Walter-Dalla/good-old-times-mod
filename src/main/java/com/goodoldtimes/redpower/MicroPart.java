package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroMaterials;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

/**
 * One part: what the item carries and what a place of the block holds. Both are saved as text.
 *
 * @param material the id of a {@link MicroMaterials.Material}, or one that this version does not know, kept as it is
 */
public record MicroPart(Micro.Shape shape, String material) {
	private static final Codec<Micro.Shape> SHAPE_CODEC = Codec.STRING.comapFlatMap(text -> {
		Micro.Shape shape = Micro.Shape.parse(text);
		return shape == null ? DataResult.error(() -> "unknown microblock shape " + text) : DataResult.success(shape);
	}, Micro.Shape::name);

	public static final Codec<MicroPart> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			SHAPE_CODEC.fieldOf("shape").forGetter(MicroPart::shape),
			Codec.STRING.fieldOf("material").forGetter(MicroPart::material)).apply(instance, MicroPart::new));

	private static final StreamCodec<ByteBuf, Micro.Shape> SHAPE_STREAM_CODEC = ByteBufCodecs.STRING_UTF8.map(text -> {
		Micro.Shape shape = Micro.Shape.parse(text);
		if (shape == null) {
			throw new DecoderException("unknown microblock shape " + text);
		}
		return shape;
	}, Micro.Shape::name);

	public static final StreamCodec<ByteBuf, MicroPart> STREAM_CODEC = StreamCodec.composite(
			SHAPE_STREAM_CODEC, MicroPart::shape,
			ByteBufCodecs.STRING_UTF8, MicroPart::material,
			MicroPart::new);

	/** The row of the material; null for one that this version does not know. */
	public MicroMaterials.@Nullable Material knownMaterial() {
		return MicroMaterials.byId(material);
	}

	/** The block the material is taken from; null for a material that this version does not know. */
	public @Nullable Block block() {
		MicroMaterials.Material known = knownMaterial();
		return known == null ? null : BuiltInRegistries.BLOCK.getOptional(Identifier.parse(known.block())).orElse(null);
	}
}
