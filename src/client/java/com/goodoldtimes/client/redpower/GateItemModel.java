package com.goodoldtimes.client.redpower;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.redpower.GateGeometry.Held;
import com.goodoldtimes.client.redpower.GateGeometry.Quad;
import com.goodoldtimes.redpower.logic.GateKind;
import com.mojang.serialization.MapCodec;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * A gate as an item, held and shown as a block is, with the plate, the torches and the pointer that the original's item
 * has ({@link GateGeometry#item}), which are not always those of a gate just placed.
 */
final class GateItemModel {
	private GateItemModel() {
	}

	static void register() {
		Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, GoodOldTimes.id("redpower_gate"), Unbaked.CODEC);
	}

	private static Held held(ItemDisplayContext context) {
		return switch (context) {
			case GUI -> Held.SLOT;
			case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> Held.THIRD_PERSON;
			default -> Held.ELSEWHERE;
		};
	}

	/** A gate, and where it is seen. */
	private record Shown(GateKind kind, Held held) {
	}

	/** @param drawn what is drawn of each, worked out at its first use after a load of the resources */
	private record Baked(ItemTransforms transforms, Matrix4fc transform, Map<Shown, List<Quad>> drawn) implements ItemModel {
		@Override
		public void update(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context,
				@Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
			state.appendModelIdentityElement(this);
			GateKind kind = GateKind.byId(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
			if (kind == null) {
				return;
			}
			Shown shown = new Shown(kind, held(context));
			state.appendModelIdentityElement(shown);
			List<Quad> quads = drawn.computeIfAbsent(shown, gate -> GateGeometry.item(gate.kind, GateDraw.models(), gate.held));
			ItemStackRenderState.LayerRenderState layer = state.newLayer();
			if (stack.hasFoil()) {
				layer.setFoilType(ItemStackRenderState.FoilType.STANDARD);
				state.setAnimated();
				state.appendModelIdentityElement(ItemStackRenderState.FoilType.STANDARD);
			}
			layer.setUsesBlockLight(true);
			layer.setExtents(() -> extents(quads));
			layer.setLocalTransform(transform);
			layer.setItemTransform(transforms.getTransform(context));
			layer.setParticleMaterial(GateDraw.dust());
			GateDraw.emit(layer.emitter(), quads, false);
		}

		private static Vector3fc[] extents(List<Quad> quads) {
			return quads.stream().flatMap(quad -> quad.points().stream())
					.map(point -> new Vector3f((float) point.x(), (float) point.y(), (float) point.z())).toArray(Vector3fc[]::new);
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
			return new Baked(context.blockModelBaker().getModel(AS_A_BLOCK).getTopTransforms(), transform, new ConcurrentHashMap<>());
		}

		@Override
		public void resolveDependencies(Resolver resolver) {
			resolver.markDependency(AS_A_BLOCK);
		}
	}
}
