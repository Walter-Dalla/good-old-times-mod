package com.goodoldtimes.client.ee2;

import com.goodoldtimes.ee2.Ee2Rings;
import com.goodoldtimes.ee2.ring.GrimArrowEntity;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.TippableArrowRenderer;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.resources.Identifier;

/** Client side of the rings of Equivalent Exchange 2: the arrow of the Archangel's Smite is drawn as the game's. */
public final class Ee2RingsClient {
	private Ee2RingsClient() {
	}

	static void register() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Ee2Rings.GRIM_ARROW, GrimArrowRenderer::new);
	}

	private static final class GrimArrowRenderer extends ArrowRenderer<GrimArrowEntity, ArrowRenderState> {
		private GrimArrowRenderer(EntityRendererProvider.Context context) {
			super(context);
		}

		@Override
		public ArrowRenderState createRenderState() {
			return new ArrowRenderState();
		}

		@Override
		protected Identifier getTextureLocation(ArrowRenderState state) {
			return TippableArrowRenderer.NORMAL_ARROW_LOCATION;
		}
	}
}
