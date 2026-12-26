package com.goodoldtimes.client.redpower;

import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.ExpanderBlock;
import com.goodoldtimes.redpower.RedPowerControl;
import com.goodoldtimes.redpower.machine.ExpanderLamps;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The I/O expander in the world: the model of its block state, whose lamps are dark, and over them each square of lamps
 * with something lit ({@link ExpanderLamps}). The outputs come with the data of the block entity.
 */
final class ExpanderModel extends WrapperBlockStateModel {
	private static final SpriteId SHEET = Sheets.BLOCKS_MAPPER.apply(GoodOldTimes.id("redpower/control"));
	private static final float PIXELS = 16;
	private static final float MIDDLE = 0.5F;
	/** Before the dark ones. */
	private static final float LIT_AT = -2 * ExpanderLamps.RISE / PIXELS;

	private final Direction front;

	private record Key(Object box, int outputs) {
	}

	private ExpanderModel(BlockStateModel box, Direction front) {
		super(box);
		this.front = front;
	}

	static void register() {
		ModelLoadingPlugin.register(plugin -> plugin.modifyBlockModelAfterBake().register((model, context) ->
				context.state().is(RedPowerControl.IO_EXPANDER) ? new ExpanderModel(model, context.state().getValue(ExpanderBlock.FACING)) : model));
	}

	private static int outputs(BlockAndTintGetter level, BlockPos pos) {
		return level.getBlockEntityRenderData(pos) instanceof Integer outputs ? outputs : 0;
	}

	@Override
	public void emitQuads(QuadEmitter out, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
			Predicate<@Nullable Direction> cull) {
		super.emitQuads(out, level, pos, state, random, cull);
		int outputs = outputs(level, pos);
		if (outputs == 0) {
			return;
		}
		Material.Baked sheet = new Material.Baked(Minecraft.getInstance().getAtlasManager().get(SHEET), false);
		for (int square = 0; square < ExpanderLamps.SQUARES; square++) {
			int value = ExpanderLamps.value(outputs, square);
			if (value != 0) {
				emit(out, sheet, ExpanderLamps.place(square), ExpanderLamps.picture(value));
			}
		}
	}

	private void emit(QuadEmitter out, Material.Baked sheet, int[] place, int[] picture) {
		corner(out, 0, place[2], place[3], picture[0], picture[1]);
		corner(out, 1, place[2], place[1], picture[0], picture[3]);
		corner(out, 2, place[0], place[1], picture[2], picture[3]);
		corner(out, 3, place[0], place[3], picture[2], picture[1]);
		out.nominalFace(front);
		out.cullFace(front);
		out.materialBake(sheet, MutableQuadView.BAKE_NORMALIZED);
		out.color(-1, -1, -1, -1);
		out.emit();
	}

	/** x and y in pixels, as in a block that looks north; the block turns about its middle. */
	private void corner(QuadEmitter out, int index, int x, int y, int u, int v) {
		Direction right = front.getClockWise();
		float aside = x / PIXELS - MIDDLE;
		float back = LIT_AT - MIDDLE;
		out.pos(index, MIDDLE + aside * right.getStepX() - back * front.getStepX(), y / PIXELS,
				MIDDLE + aside * right.getStepZ() - back * front.getStepZ());
		out.uv(index, (float) u / ExpanderLamps.SHEET, (float) v / ExpanderLamps.SHEET);
	}

	@Override
	public @Nullable Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
		Object box = super.createGeometryKey(level, pos, state, random);
		return box == null ? null : new Key(box, outputs(level, pos));
	}
}
