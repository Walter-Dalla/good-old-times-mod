package com.goodoldtimes.client.redpower;

import java.util.List;

import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.TubeBlockItem;
import com.goodoldtimes.redpower.machine.TubeShape;
import com.goodoldtimes.redpower.micro.MicroGeometry.Box;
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

/** A tube as an item, held and shown as a block is: an upright piece of it, dark if it carries redstone. */
final class TubeItemModel {
	private TubeItemModel() {
	}

	static void register() {
		Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, GoodOldTimes.id("redpower_tube"), Unbaked.CODEC);
	}

	private record Baked(ItemTransforms transforms, Matrix4fc transform) implements ItemModel {
		@Override
		public void update(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context,
				@Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
			state.appendModelIdentityElement(this);
			if (!(stack.getItem() instanceof TubeBlockItem tube)) {
				return;
			}
			state.appendModelIdentityElement(tube);
			List<TubeShape.Piece> pieces = TubeShape.itemPieces(tube.kind());
			ItemStackRenderState.LayerRenderState layer = state.newLayer();
			if (stack.hasFoil()) {
				layer.setFoilType(ItemStackRenderState.FoilType.STANDARD);
				state.setAnimated();
				state.appendModelIdentityElement(ItemStackRenderState.FoilType.STANDARD);
			}
			layer.setUsesBlockLight(true);
			// The first piece is the outer wall.
			layer.setExtents(() -> extents(pieces.getFirst().box()));
			layer.setLocalTransform(transform);
			layer.setItemTransform(transforms.getTransform(context));
			layer.setParticleMaterial(TubeDraw.dust());
			TubeDraw.emit(layer.emitter(), pieces, false);
		}

		private static Vector3fc[] extents(Box box) {
			return new Vector3fc[] {new Vector3f(box.x0(), box.y0(), box.z0()), new Vector3f(box.x1(), box.y1(), box.z1())};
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
			return new Baked(context.blockModelBaker().getModel(AS_A_BLOCK).getTopTransforms(), transform);
		}

		@Override
		public void resolveDependencies(Resolver resolver) {
			resolver.markDependency(AS_A_BLOCK);
		}
	}
}
