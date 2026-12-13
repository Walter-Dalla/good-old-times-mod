package com.goodoldtimes.client.ic2;

import com.goodoldtimes.ic2.DynamiteEntity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

/** Draws a lit stick of dynamite as its item, facing the camera, as 1.95b drew it. */
public class DynamiteRenderer extends ThrownItemRenderer<DynamiteEntity> {
	public DynamiteRenderer(EntityRendererProvider.Context context) {
		super(context);
	}
}
