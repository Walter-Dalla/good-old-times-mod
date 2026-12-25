package com.goodoldtimes.client.redpower;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.HostCore;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroPart;
import com.goodoldtimes.redpower.RedPowerMicro;
import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroGeometry;
import com.goodoldtimes.redpower.micro.MicroMaterials;
import com.mojang.serialization.MapCodec;

import net.fabricmc.fabric.api.client.model.loading.v1.CustomUnbakedBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableMesh;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The drawing of every microblock: one model of the block and one of the item. {@link MicroGeometry} says
 * which boxes and faces; the sprites are the ones of the material's block, so resource packs apply.
 */
public final class MicroModels {
	private static final int FACES = 6;

	/** Different blocks kept ready to draw, at most: past it, they are all made again. */
	private static final int MOST_READY = 4096;

	/** What draws a kind of core, after the covers of its block. It runs on the threads that build sections. */
	public interface CoreGenerator {
		/** Draws the core: {@code data} has {@link HostCore#renderData} and which faces are closed, hollow and free. */
		void emit(QuadEmitter out, MicroHostBlockEntity.CoreRenderData data);

		/** As above, for a core whose drawing also depends on the {@code getBlockEntityRenderData} of the blocks that touch its own. */
		default void emit(QuadEmitter out, MicroHostBlockEntity.CoreRenderData data, BlockAndTintGetter level, BlockPos pos) {
			emit(out, data);
		}

		/** The dust of a block with no cover. */
		Material.Baked particleMaterial(MicroHostBlockEntity.CoreRenderData data);

		/** {@link BakedQuad#FLAG_TRANSLUCENT} when something of the core is seen through. */
		default int materialFlags(MicroHostBlockEntity.CoreRenderData data) {
			return 0;
		}
	}

	private static final Map<Block, CoreGenerator> CORES = new ConcurrentHashMap<>();

	private static volatile boolean shrink = true;

	private MicroModels() {
	}

	static void register() {
		CustomUnbakedBlockStateModel.register(GoodOldTimes.id("microblock"), UnbakedBlock.CODEC);
		Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, GoodOldTimes.id("microblock"), UnbakedItem.CODEC);
	}

	/** Gives the drawing of a kind of core, by its block, whose block state asks for the model {@code good-old-times:microblock}. */
	public static void registerCore(Block block, CoreGenerator generator) {
		CORES.put(block, generator);
	}

	/**
	 * For {@code MicroDrawClientTest} alone, to see its detector fail: with {@code false} the sections built from
	 * then on draw the whole box of each part, with its six faces, and overlap.
	 */
	public static void setShrink(boolean on) {
		shrink = on;
	}

	/** The sprites of each material, by face, read once from the baked models of one load of the resources. */
	static final class Sprites {
		private final Map<String, Material.Baked[]> byMaterial = new ConcurrentHashMap<>();

		Material.Baked of(MicroPart part, int face) {
			return byMaterial.computeIfAbsent(part.material(), unused -> read(part.block()))[face];
		}

		/** As above, for a material that is of no part: the one of a jacket. */
		Material.Baked of(String material, int face) {
			return byMaterial.computeIfAbsent(material, id -> read(new MicroPart(new Micro.Shape(Micro.Family.COVER, 1), id).block()))[face];
		}

		private static Material.Baked[] read(@Nullable Block block) {
			BlockStateModelSet models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
			BlockStateModel model = block == null ? models.missingModel() : models.get(state(block));
			List<BlockStateModelPart> parts = new ArrayList<>();
			model.collectParts(RandomSource.create(0), parts);
			Material.Baked[] sprites = new Material.Baked[FACES];
			for (int face = 0; face < FACES; face++) {
				sprites[face] = sprite(model, parts, Direction.from3DDataValue(face));
			}
			return sprites;
		}

		/** The face of a pumpkin looks south, as 1.2.5's metadata 0 has it. */
		private static BlockState state(Block block) {
			BlockState state = block.defaultBlockState();
			return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
					? state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH) : state;
		}

		private static Material.Baked sprite(BlockStateModel model, List<BlockStateModelPart> parts, Direction face) {
			for (BlockStateModelPart part : parts) {
				for (BakedQuad quad : part.getQuads(face)) {
					// The game's glass asks for the translucent layer: so does its microblock.
					return new Material.Baked(quad.materialInfo().sprite(), quad.materialInfo().layer() == ChunkSectionLayer.TRANSLUCENT);
				}
			}
			return model.particleMaterial();
		}
	}

	/** Draws the parts of a block, each piece with the sprites of the parts its faces show. */
	private static void emitParts(QuadEmitter out, SortedMap<Integer, MicroPart> parts, Sprites sprites) {
		if (!shrink) {
			parts.forEach((place, part) -> emitBox(out,
					new MicroGeometry.Piece(place, MicroGeometry.bounds(place, part.shape()), MicroGeometry.ALL_FACES), parts, sprites));
			return;
		}
		Micro.@Nullable Shape[] shapes = new Micro.Shape[Micro.PLACES];
		int transparent = 0;
		for (Map.Entry<Integer, MicroPart> entry : parts.entrySet()) {
			shapes[entry.getKey()] = entry.getValue().shape();
			if (isTransparent(entry.getValue())) {
				transparent |= 1 << entry.getKey();
			}
		}
		for (MicroGeometry.Piece piece : MicroGeometry.pieces(shapes, transparent)) {
			if (!piece.box().isEmpty()) {
				emitBox(out, piece, parts, sprites);
			}
		}
	}

	/** The whole box of a part, with its six faces, for what is drawn over the level. */
	static Mesh box(int place, MicroPart part) {
		MutableMesh mesh = Renderer.get().mutableMesh();
		emitBox(mesh.emitter(), new MicroGeometry.Piece(place, MicroGeometry.bounds(place, part.shape()), MicroGeometry.ALL_FACES),
				new TreeMap<>(Map.of(place, part)), new Sprites());
		return mesh.immutableCopy();
	}

	private static void emitBox(QuadEmitter out, MicroGeometry.Piece piece, SortedMap<Integer, MicroPart> parts, Sprites sprites) {
		for (int face = 0; face < FACES; face++) {
			if ((piece.faces() & 1 << face) != 0) {
				emitFace(out, piece.box(), face, sprites.of(parts.get(piece.part(face)), face));
			}
		}
	}

	private static void emitFace(QuadEmitter out, MicroGeometry.Box box, int face, Material.Baked sprite) {
		for (int i = 0; i < 4; i++) {
			MicroGeometry.Corner corner = MicroGeometry.corner(box, face, i);
			out.pos(i, corner.x(), corner.y(), corner.z()).uv(i, corner.u(), corner.v());
		}
		Direction direction = Direction.from3DDataValue(face);
		out.nominalFace(direction);
		// A face on the side of the block goes when the neighbour hides it, as any block's does.
		out.cullFace(MicroGeometry.isOnTheSide(box, face) ? direction : null);
		out.materialBake(sprite, MutableQuadView.BAKE_NORMALIZED);
		out.color(-1, -1, -1, -1);
		out.emit();
	}

	private static boolean isTransparent(MicroPart part) {
		MicroMaterials.Material material = part.knownMaterial();
		return material != null && material.transparent();
	}

	private static Material.Baked missing() {
		return Minecraft.getInstance().getModelManager().getBlockStateModelSet().missingModel().particleMaterial();
	}

	/** What a combination of parts draws. */
	private record Ready(Mesh mesh, int flags) {
	}

	/** Reads only the block entity's data, so it draws at any position; without it, nothing. */
	private static final class BlockModel implements BlockStateModel {
		private final Sprites sprites = new Sprites();
		/** By parts; shared by the threads that build sections, and gone with this model at a reload of the resources. */
		private final Map<SortedMap<Integer, MicroPart>, Ready> ready = new ConcurrentHashMap<>();

		private Ready ready(SortedMap<Integer, MicroPart> parts) {
			Ready known = ready.get(parts);
			if (known == null) {
				known = new Ready(mesh(parts), parts.values().stream().anyMatch(MicroModels::isTransparent) ? BakedQuad.FLAG_TRANSLUCENT : 0);
				if (ready.size() >= MOST_READY) {
					ready.clear();
				}
				ready.put(parts, known);
			}
			return known;
		}

		private Mesh mesh(SortedMap<Integer, MicroPart> parts) {
			MutableMesh mesh = Renderer.get().mutableMesh();
			emitParts(mesh.emitter(), parts, sprites);
			return mesh.immutableCopy();
		}

		@Override
		public void emitQuads(QuadEmitter out, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
				Predicate<@Nullable Direction> cull) {
			Object data = level.getBlockEntityRenderData(pos);
			if (data instanceof MicroHostBlockEntity.RenderData covers) {
				emitCovers(out, covers.parts());
			} else if (data instanceof MicroHostBlockEntity.CoreRenderData withCore) {
				// The ready mesh is by covers alone, the same with any core: the core never enters it.
				emitCovers(out, withCore.parts());
				CoreGenerator generator = CORES.get(state.getBlock());
				if (generator != null) {
					generator.emit(out, withCore, level, pos);
				}
			}
		}

		private void emitCovers(QuadEmitter out, SortedMap<Integer, MicroPart> parts) {
			if (shrink) {
				ready(parts).mesh.outputTo(out);
			} else {
				emitParts(out, parts, sprites);
			}
		}

		/** No key: two blocks of the same state differ in their parts. */
		@Override
		public @Nullable Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
			return null;
		}

		/** The dust of the block is the one of its first part, or of its core. */
		@Override
		public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
			Object data = level.getBlockEntityRenderData(pos);
			if (data instanceof MicroHostBlockEntity.RenderData covers) {
				return dust(covers.parts());
			}
			if (data instanceof MicroHostBlockEntity.CoreRenderData withCore) {
				CoreGenerator generator = CORES.get(state.getBlock());
				return generator == null || !withCore.parts().isEmpty() ? dust(withCore.parts()) : generator.particleMaterial(withCore);
			}
			return missing();
		}

		private Material.Baked dust(SortedMap<Integer, MicroPart> parts) {
			return parts.isEmpty() ? missing() : sprites.of(parts.firstEntry().getValue(), 0);
		}

		@Override
		public Material.Baked particleMaterial() {
			return missing();
		}

		@Override
		public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
			Object data = level.getBlockEntityRenderData(pos);
			if (data instanceof MicroHostBlockEntity.RenderData covers) {
				return ready(covers.parts()).flags;
			}
			if (data instanceof MicroHostBlockEntity.CoreRenderData withCore) {
				CoreGenerator generator = CORES.get(state.getBlock());
				return ready(withCore.parts()).flags | (generator == null ? 0 : generator.materialFlags(withCore));
			}
			return 0;
		}

		@Override
		public int materialFlags() {
			return 0;
		}

		@Override
		public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
		}
	}

	private record UnbakedBlock() implements CustomUnbakedBlockStateModel {
		private static final MapCodec<UnbakedBlock> CODEC = MapCodec.unit(new UnbakedBlock());

		@Override
		public MapCodec<UnbakedBlock> codec() {
			return CODEC;
		}

		@Override
		public BlockStateModel bake(ModelBaker baker) {
			return new BlockModel();
		}

		@Override
		public void resolveDependencies(Resolver resolver) {
		}
	}

	/** The part of the stack, alone in the middle, held and shown as a block is. */
	private record PartItemModel(ItemTransforms transforms, Matrix4fc transform, Sprites sprites) implements ItemModel {
		@Override
		public void update(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context,
				@Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
			state.appendModelIdentityElement(this);
			MicroPart part = stack.get(RedPowerMicro.PART);
			if (part == null) {
				return;
			}
			state.appendModelIdentityElement(part);
			List<MicroGeometry.Piece> pieces = MicroGeometry.itemPieces(part.shape());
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
			layer.setParticleMaterial(sprites.of(part, 0));
			QuadEmitter out = layer.emitter();
			for (MicroGeometry.Piece piece : pieces) {
				for (int face = 0; face < FACES; face++) {
					if ((piece.faces() & 1 << face) != 0) {
						emitFace(out, piece.box(), face, sprites.of(part, face));
					}
				}
			}
		}

		private static Vector3fc[] extents(List<MicroGeometry.Piece> pieces) {
			List<Vector3fc> corners = new ArrayList<>();
			for (MicroGeometry.Piece piece : pieces) {
				corners.add(new Vector3f(piece.box().x0(), piece.box().y0(), piece.box().z0()));
				corners.add(new Vector3f(piece.box().x1(), piece.box().y1(), piece.box().z1()));
			}
			return corners.toArray(Vector3fc[]::new);
		}
	}

	private record UnbakedItem() implements ItemModel.Unbaked {
		private static final MapCodec<UnbakedItem> CODEC = MapCodec.unit(new UnbakedItem());
		/** The game's parent of every block model: how a block is held and shown. */
		private static final Identifier AS_A_BLOCK = Identifier.withDefaultNamespace("block/block");

		@Override
		public MapCodec<UnbakedItem> type() {
			return CODEC;
		}

		@Override
		public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transform) {
			return new PartItemModel(context.blockModelBaker().getModel(AS_A_BLOCK).getTopTransforms(), transform, new Sprites());
		}

		@Override
		public void resolveDependencies(Resolver resolver) {
			resolver.markDependency(AS_A_BLOCK);
		}
	}
}
