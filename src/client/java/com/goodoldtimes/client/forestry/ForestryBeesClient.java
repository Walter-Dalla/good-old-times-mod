package com.goodoldtimes.client.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.client.forestry.FactoryMachineGeometry.Tanks;
import com.goodoldtimes.forestry.ApiaryBlockEntity;
import com.goodoldtimes.forestry.BeeItem;
import com.goodoldtimes.forestry.ForestryApiary;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Client registration of Forestry's bees: the bee tint, the apiary, beealyzer and locator screens and the particles. */
public final class ForestryBeesClient {
	private ForestryBeesClient() {
	}

	static void register() {
		Registry.register(BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, GoodOldTimes.id("bee_look"), LookProperty.TYPE);
		Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, GoodOldTimes.id("bee"), SpeciesTint.MAP_CODEC);
		Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, GoodOldTimes.id("habitat_needle"),
				HabitatLocatorScreen.Needle.MAP_CODEC);
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), ForestryApiary.APIARY_ENTITY,
				context -> new FactoryMachineRenderer(ForestryApiary.APIARY_ID, Tanks.NONE));
		MenuScreens.register(ClientRegistries.menuScreens(), ForestryApiary.APIARY_MENU, ApiaryScreen::new);
		MenuScreens.register(ClientRegistries.menuScreens(), ForestryApiary.BEEALYZER_MENU, BeealyzerScreen::new);
		MenuScreens.register(ClientRegistries.menuScreens(), ForestryApiary.HABITAT_LOCATOR_MENU, HabitatLocatorScreen::new);
		ApiaryBlockEntity.drawSwarmsWith(BeeParticle::drawAround);
	}

	/** {@code good-old-times:bee_look}: the id of {@link BeeItem#look}. */
	public record LookProperty() implements SelectItemModelProperty<String> {
		public static final SelectItemModelProperty.Type<LookProperty, String> TYPE =
				SelectItemModelProperty.Type.create(MapCodec.unit(new LookProperty()), Codec.STRING);

		@Override
		public String get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext context) {
			return BeeItem.look(stack).id();
		}

		@Override
		public Codec<String> valueCodec() {
			return Codec.STRING;
		}

		@Override
		public SelectItemModelProperty.Type<LookProperty, String> type() {
			return TYPE;
		}
	}

	/** {@code good-old-times:bee}: {@link BeeItem#colour}. */
	public record SpeciesTint() implements ItemTintSource {
		public static final MapCodec<SpeciesTint> MAP_CODEC = MapCodec.unit(new SpeciesTint());

		@Override
		public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
			return BeeItem.colour(stack);
		}

		@Override
		public MapCodec<SpeciesTint> type() {
			return MAP_CODEC;
		}
	}

	/** One thing that flies around a working apiary: a bee in the colour of her species, or what her effect throws. */
	private static final class BeeParticle extends SingleQuadParticle {
		private static final Layer BEE = layer("forestry_swarm_bee");
		private static final Layer POISON = layer("forestry_poison");
		private static final Layer EMBER = layer("forestry_ember");
		private static final int WHITE = 0xFFFFFF;
		private static final float SIZE_FACTOR = 0.2F;
		private static final double START_SPEED = 0.12;
		private static final double SPEED_UP = 1.08;

		private final Layer layer;

		/** The picture is a whole texture, not a sprite of an atlas, so the particle has no sprite. */
		private BeeParticle(ClientLevel level, double x, double y, double z, Layer layer, int colour) {
			super(level, x, y, z, 0.0, 0.0, 0.0, null);
			this.layer = layer;
			setColor((colour >> 16 & 0xFF) / 255.0F, (colour >> 8 & 0xFF) / 255.0F, (colour & 0xFF) / 255.0F);
			setSize(0.1F, 0.1F);
			quadSize *= SIZE_FACTOR;
			lifetime = (int) (20.0 / (random.nextDouble() * 0.8 + 0.2));
			hasPhysics = false;
			xd *= START_SPEED;
			yd *= START_SPEED;
			zd *= START_SPEED;
		}

		private static Layer layer(String texture) {
			Identifier location = GoodOldTimes.id("textures/entity/" + texture + ".png");
			return new Layer(true, location, Layer.TRANSLUCENT.pipelineProvider());
		}

		/** One particle for each effect that runs; the two that burn or poison show it half of the times. */
		private static void drawAround(ApiaryBlockEntity apiary) {
			ApiaryBlockEntity.Swarm swarm = apiary.swarm();
			Minecraft minecraft = Minecraft.getInstance();
			if (swarm == null || !(apiary.getLevel() instanceof ClientLevel level)
					|| minecraft.options.particles().get() == ParticleStatus.MINIMAL) {
				return;
			}
			for (String effect : swarm.effects()) {
				Layer thrown = switch (effect) {
					case "miasmic" -> POISON;
					case "ignition" -> EMBER;
					default -> BEE;
				};
				boolean bee = thrown == BEE || level.getRandom().nextBoolean();
				minecraft.particleEngine.add(near(level, apiary.getBlockPos(), bee ? BEE : thrown, bee ? swarm.colour() : WHITE));
			}
		}

		/** Half of them start at the apiary, the others anywhere within 10 blocks to the sides and 10 above. */
		private static BeeParticle near(ClientLevel level, BlockPos pos, Layer layer, int colour) {
			RandomSource random = level.getRandom();
			if (random.nextBoolean()) {
				return new BeeParticle(level, pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5, layer, colour);
			}
			return new BeeParticle(level, pos.getX() + random.nextInt(20) - 10.0, pos.getY() + random.nextInt(10) + 1.0,
					pos.getZ() + random.nextInt(20) - 10.0, layer, colour);
		}

		@Override
		public void tick() {
			xo = x;
			yo = y;
			zo = z;
			move(xd, yd, zd);
			xd *= SPEED_UP;
			yd *= SPEED_UP;
			zd *= SPEED_UP;
			if (lifetime-- <= 0) {
				remove();
			}
		}

		@Override
		protected Layer getLayer() {
			return layer;
		}

		@Override
		protected float getU0() {
			return 0.0F;
		}

		@Override
		protected float getU1() {
			return 1.0F;
		}

		@Override
		protected float getV0() {
			return 0.0F;
		}

		@Override
		protected float getV1() {
			return 1.0F;
		}

		/** They shine in the dark. */
		@Override
		protected int getLightCoords(float partialTick) {
			return LightCoordsUtil.FULL_BRIGHT;
		}
	}
}
