package com.goodoldtimes.client.redpower;

import java.util.List;

import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.JacketItem;
import com.goodoldtimes.redpower.MicroPart;
import com.goodoldtimes.redpower.RedPowerMicro;
import com.goodoldtimes.redpower.WireItem;
import com.goodoldtimes.redpower.wiring.WireGeometry;
import com.goodoldtimes.redpower.wiring.WireGeometry.Look;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.mojang.serialization.MapCodec;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * A wire as an item, held and shown as a block is: joined on its four sides, red alloy as if at full strength; a
 * jacketed one is the jacket open on its six sides, with a dark wire. Without a material a jacket draws nothing.
 */
final class WireItemModel {
	private static final int FULL = 255;
	private static final int NO_COLOUR = -1;

	private WireItemModel() {
	}

	static void register() {
		Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, GoodOldTimes.id("redpower_wire"), Unbaked.CODEC);
	}

	private record Baked(ItemTransforms transforms, Matrix4fc transform, MicroModels.Sprites sprites) implements ItemModel {
		@Override
		public void update(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context,
				@Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
			state.appendModelIdentityElement(this);
			if (stack.getItem() instanceof WireItem wire) {
				state.appendModelIdentityElement(wire);
				draw(state, stack, context, wire.kind(), wire.colour(), null);
			} else if (stack.getItem() instanceof JacketItem jacket) {
				MicroPart part = stack.get(RedPowerMicro.PART);
				if (part != null) {
					state.appendModelIdentityElement(jacket);
					state.appendModelIdentityElement(part);
					draw(state, stack, context, jacket.kind(), NO_COLOUR, part);
				}
			}
		}

		private void draw(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context, WireKind kind, int colour, @Nullable MicroPart jacket) {
			List<WireGeometry.Piece> pieces = WireGeometry.itemBoxes(kind.width(), kind.height(), jacket != null);
			ItemStackRenderState.LayerRenderState layer = state.newLayer();
			if (stack.hasFoil()) {
				layer.setFoilType(ItemStackRenderState.FoilType.STANDARD);
				state.setAnimated();
				state.appendModelIdentityElement(ItemStackRenderState.FoilType.STANDARD);
			}
			layer.setUsesBlockLight(true);
			layer.setExtents(() -> extents(pieces));
			layer.setLocalTransform(transform);
			layer.setItemTransform(transforms.getTransform(context));
			layer.setParticleMaterial(jacket == null ? WireDraw.dust(WireGeometry.tile(kind, colour, false, Look.SIDE)) : sprites.of(jacket, 0));
			int strength = jacket == null && kind == WireKind.RED_ALLOY ? FULL : 0;
			WireDraw.emit(layer.emitter(), pieces, kind, colour, strength, face -> sprites.of(jacket, face), false);
		}

		private static Vector3fc[] extents(List<WireGeometry.Piece> pieces) {
			return pieces.stream().map(WireGeometry.Piece::box)
					.flatMap(box -> List.<Vector3fc>of(new Vector3f(box.x0(), box.y0(), box.z0()), new Vector3f(box.x1(), box.y1(), box.z1())).stream())
					.toArray(Vector3fc[]::new);
		}
	}

	private record Unbaked() implements ItemModel.Unbaked {
		private static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());
		/** The game's parent of every block model: how a block is held and shown. */
		private static final Identifier AS_A_BLOCK = Identifier.withDefaultNamespace("block/block");

		@Override
		public MapCodec<Unbaked> type() {
			return CODEC;
		}

		@Override
		public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transform) {
			return new Baked(context.blockModelBaker().getModel(AS_A_BLOCK).getTopTransforms(), transform, new MicroModels.Sprites());
		}

		@Override
		public void resolveDependencies(Resolver resolver) {
			resolver.markDependency(AS_A_BLOCK);
		}
	}
}
