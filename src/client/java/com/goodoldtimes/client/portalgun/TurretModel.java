package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.portalgun.TurretGeometry.Box;
import com.goodoldtimes.client.portalgun.TurretGeometry.Part;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * The turret's model, built from {@link TurretGeometry}: the body, eye and legs stand still, the two
 * side panels slide out with the opening and turn with the head's yaw and pitch. The renderer draws it
 * twice from two bakes: once without the eye, tinted when bouncy, and once the eye alone, never tinted.
 */
public class TurretModel extends EntityModel<TurretModel.State> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(GoodOldTimes.id("test_turret"), "main");

	private final ModelPart leftPanel;
	private final ModelPart rightPanel;

	/**
	 * What the model reads besides the head's yaw from the body ({@code yRot}) and its pitch
	 * ({@code xRot}): the opening now and a tick ago, and how far the frame is between the two.
	 */
	public static class State extends LivingEntityRenderState {
		int retraction;
		int previousRetraction;
		float partialTick;
	}

	/**
	 * @param eyeOnly the model of the eye alone, drawn without the bouncy tint; otherwise everything
	 *                but the eye
	 */
	public TurretModel(ModelPart root, boolean eyeOnly) {
		super(root);
		this.leftPanel = root.getChild(TurretGeometry.LEFT_PANEL.name());
		this.rightPanel = root.getChild(TurretGeometry.RIGHT_PANEL.name());
		for (Part part : TurretGeometry.PARTS) {
			root.getChild(part.name()).visible = (part == TurretGeometry.EYE) == eyeOnly;
		}
	}

	/** Registers the model's layer; called once by the client entrypoint. */
	public static void registerLayer() {
		ModelLayerRegistry.registerModelLayer(LAYER, TurretModel::createLayer);
	}

	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		for (Part part : TurretGeometry.PARTS) {
			CubeListBuilder cubes = CubeListBuilder.create();
			for (Box box : part.boxes()) {
				cubes.texOffs(box.u(), box.v()).addBox(box.x(), box.y(), box.z(), box.width(), box.height(), box.depth());
			}
			root.addOrReplaceChild(part.name(), cubes,
					PartPose.offsetAndRotation(part.pivotX(), part.pivotY(), part.pivotZ(), part.xRot(), part.yRot(), part.zRot()));
		}
		return LayerDefinition.create(mesh, TurretGeometry.TEXTURE_SIZE, TurretGeometry.TEXTURE_SIZE);
	}

	@Override
	public void setupAnim(State state) {
		super.setupAnim(state);
		float offset = TurretGeometry.panelOffset(state.retraction, state.previousRetraction, state.partialTick);
		float yaw = (float) Math.toRadians(state.yRot);
		float pitch = (float) Math.toRadians(state.xRot);
		leftPanel.x += offset;
		rightPanel.x -= offset;
		for (ModelPart panel : new ModelPart[] {leftPanel, rightPanel}) {
			panel.yRot = yaw;
			panel.xRot = pitch;
		}
	}
}
