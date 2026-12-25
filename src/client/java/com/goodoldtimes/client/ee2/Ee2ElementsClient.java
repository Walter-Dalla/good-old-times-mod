package com.goodoldtimes.client.ee2;

import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.element.EssenceEntity;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

/** Client side of the elemental items of Equivalent Exchange 2: how their projectiles are drawn. */
public final class Ee2ElementsClient {
	private Ee2ElementsClient() {
	}

	static void register() {
		draw(Ee2Elements.HYPERKINESIS);
		draw(Ee2Elements.WATER_ESSENCE);
		draw(Ee2Elements.LAVA_ESSENCE);
		draw(Ee2Elements.WIND_ESSENCE);
		// The original drew it from its fifth tick on, and it ends in the first.
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Ee2Elements.PYROKINESIS, NoopRenderer::new);
	}

	/** With the picture named after the entity. */
	private static <T extends EssenceEntity> void draw(EntityType<T> type) {
		String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, type, context -> new EssenceRenderer<>(context, id));
	}
}
