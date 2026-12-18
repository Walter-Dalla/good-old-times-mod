package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;

/**
 * The gun pedestal's foot, column and clamp ({@link PedestalGeometry}), in the game's model space: y
 * down from the head, the feet at 24 pixels, drawn through a pose turned upside down. Nothing moves:
 * the renderer turns the whole pose to the pedestal's yaw.
 */
public class GunPedestalModel extends EntityModel<EntityRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(GoodOldTimes.id("portal_gun_pedestal"), "main");
	public static final Identifier TEXTURE = GoodOldTimes.id("textures/entity/portalgun/pedestal.png");
	/** Height of the feet in model space, in pixels. */
	private static final int FEET = 24;
	/** The same height in blocks: how far the upside-down pose is lifted. */
	static final float FEET_BLOCKS = FEET / 16.0F;

	public GunPedestalModel(ModelPart root) {
		super(root);
	}

	/** The layer of {@link #LAYER}: one cube per box of {@link PedestalGeometry#PARTS}. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		for (PedestalGeometry.Box box : PedestalGeometry.PARTS) {
			// The pose is turned upside down: y and x change sign, z stays.
			root.addOrReplaceChild(box.name(), CubeListBuilder.create().texOffs(box.u(), box.v())
					.addBox(-(box.x() + box.w()), FEET - (box.y() + box.h()), box.z(), box.w(), box.h(), box.d()), PartPose.ZERO);
		}
		return LayerDefinition.create(mesh, PedestalGeometry.SKIN_WIDTH, PedestalGeometry.SKIN_HEIGHT);
	}
}
