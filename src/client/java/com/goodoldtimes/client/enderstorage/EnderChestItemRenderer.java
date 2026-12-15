package com.goodoldtimes.client.enderstorage;

import java.util.function.Consumer;

import com.goodoldtimes.enderstorage.EnderStorage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * The ender chest item, drawn as the chest itself with the button colours of its frequency and the
 * lid closed, as the original draws the chest in the inventory. The pearl moves with the game time
 * (no partial tick: the original renders the item's chest with none).
 */
public final class EnderChestItemRenderer implements SpecialModelRenderer<Integer> {
	@Override
	public void submit(Integer frequency, PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, boolean foil,
			int outlineColour) {
		ClientLevel level = Minecraft.getInstance().level;
		float time = level == null ? 0.0F : level.getGameTime();
		EnderChestRenderer.submitChest(frequency == null ? 0 : frequency, 0.0F, time, poseStack, collector, light);
	}

	/** The eight corners of the block the chest is drawn in. */
	@Override
	public void getExtents(Consumer<Vector3fc> output) {
		for (int corner = 0; corner < 8; corner++) {
			output.accept(new Vector3f(corner & 1, (corner >> 1) & 1, (corner >> 2) & 1));
		}
	}

	@Override
	public Integer extractArgument(ItemStack stack) {
		return stack.getOrDefault(EnderStorage.FREQUENCY, 0);
	}

	/** The renderer's type, {@code good-old-times:ender_chest}, with no field. */
	public record Unbaked() implements SpecialModelRenderer.Unbaked<Integer> {
		public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(new Unbaked());

		@Override
		public SpecialModelRenderer<Integer> bake(SpecialModelRenderer.BakingContext context) {
			return new EnderChestItemRenderer();
		}

		@Override
		public MapCodec<Unbaked> type() {
			return MAP_CODEC;
		}
	}
}
