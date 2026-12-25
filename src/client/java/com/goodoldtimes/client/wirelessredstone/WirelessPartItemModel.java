package com.goodoldtimes.client.wirelessredstone;

import java.util.function.Consumer;

import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.WirelessPartItem;
import com.goodoldtimes.wirelessredstone.ether.PartRule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;

import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * A wireless part as an item, held and shown as a block is. As the original's {@code renderInvBlock} draws it
 * ({@code RenderRPWireless.java:313-382}):
 *
 * <ul>
 * <li>the state is off, for the three: the plate with its dark top, and its underside too;
 * <li>the plate alone is shaded, by its own shades and by the light of the directions; the rod or the dish and the pearl
 * have their full colour, whatever the brightness of the place;
 * <li>the pearl does not turn, not even that of a jammer, which works while it is off. It stands with one corner on top,
 * leaning on the dish of a receiver, and bobs with the time of the world, as one at 0, 0, 0 would;
 * <li>no frequency is written on the plate.
 * </ul>
 */
final class WirelessPartItemModel {
	private WirelessPartItemModel() {
	}

	static void register() {
		Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, GoodOldTimes.id("wireless_part"), Unbaked.CODEC);
	}

	/**
	 * The rotation, on the floor, that shows the front of the part where the original had it. Its drawing is one and the
	 * same, with the front to the north; but 1.2.5 turned a block by another angle than the game does now, in the
	 * inventory and in the hand of a player seen from outside ({@code ItemRenderer.java:154-164}, {@code PlayerRenderer.java:273-275}).
	 */
	private static int rotation(ItemDisplayContext context) {
		return switch (context) {
			case GUI -> 2;
			case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> 0;
			default -> 3;
		};
	}

	/** What stands on the plate. */
	private record Standing(int type, int rotation) {
	}

	private record Baked(ItemTransforms transforms, Matrix4fc transform) implements ItemModel {
		@Override
		public void update(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context,
				@Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
			state.appendModelIdentityElement(this);
			if (stack.getItem() instanceof WirelessPartItem part) {
				Standing standing = new Standing(part.type(), rotation(context));
				state.appendModelIdentityElement(standing);
				// The pearl bobs: the inventory may not keep its picture.
				state.setAnimated();
				ItemStackRenderState.LayerRenderState plate = layer(state, context);
				plate.setExtents(() -> new Vector3fc[] {new Vector3f(0.0F, 0.0F, 0.0F), new Vector3f(1.0F, 0.125F, 1.0F)});
				WirelessPartDraw.plate(plate.emitter(), false, 0, standing.rotation, false);
				layer(state, context).setupSpecialModel(StandingRenderer.ONLY, standing);
			}
		}

		private ItemStackRenderState.LayerRenderState layer(ItemStackRenderState state, ItemDisplayContext context) {
			ItemStackRenderState.LayerRenderState layer = state.newLayer();
			layer.setUsesBlockLight(true);
			layer.setLocalTransform(transform);
			layer.setItemTransform(transforms.getTransform(context));
			layer.setParticleMaterial(WirelessPartDraw.dust());
			return layer;
		}
	}

	/** The rod or the dish, and the pearl. */
	private static final class StandingRenderer implements SpecialModelRenderer<Standing> {
		private static final StandingRenderer ONLY = new StandingRenderer();
		private static final float HIGHEST = 0.9F;

		@Override
		public void submit(@Nullable Standing standing, PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, boolean foil,
				int outlineColour) {
			if (standing == null) {
				return;
			}
			Minecraft minecraft = Minecraft.getInstance();
			ClientLevel level = minecraft.level;
			double bob = level == null ? 0.0 : PartRule.bob(level.getGameTime(), 0, 0, 0,
					minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false), PartRule.bobAmplitude(standing.type));
			WirelessPartRenderer.submitStanding(poseStack, collector, standing.type, standing.rotation, light);
			WirelessPartRenderer.submitPearl(poseStack, collector, standing.type, new WirelessPartGeometry.Pearl(0.0F, bob, 1.0F), 0, standing.rotation, light);
		}

		/** The whole plate below, up to over the pearl. */
		@Override
		public void getExtents(Consumer<Vector3fc> output) {
			output.accept(new Vector3f(0.0F, 0.0F, 0.0F));
			output.accept(new Vector3f(1.0F, HIGHEST, 1.0F));
		}

		/** Never asked: the model gives what is drawn, which also depends on where it is shown. */
		@Override
		public @Nullable Standing extractArgument(ItemStack stack) {
			return null;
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
