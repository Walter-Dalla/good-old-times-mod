package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import io.netty.buffer.ByteBuf;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The static boots ({@code docs/modpack/industrialcraft-2-armaduras.md} § Capacete solar e botas):
 * no protection, no durability. Worn with an electric chest piece, they remember the x and z
 * (truncated) where the wearer stood ({@link #ORIGIN}); riding or in water the remembered place follows the
 * wearer. At 5 blocks or more from it in a straight line they add min(3, distance / 5) EU to the
 * chest piece, past the transfer limit, and remember the new place.
 */
public class StaticBootsItem extends Item implements Ic2ArmorDamage.Absorbing {
	/** Distance in blocks that gives charge. */
	public static final int STEP = 5;
	/** Most EU one step gives. */
	public static final int MAX_EU = 3;

	/** The block x and z the boots remember. */
	public record Origin(int x, int z) {
		public static final Codec<Origin> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.INT.fieldOf("x").forGetter(Origin::x),
				Codec.INT.fieldOf("z").forGetter(Origin::z)).apply(instance, Origin::new));
		public static final StreamCodec<ByteBuf, Origin> STREAM_CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, Origin::x, ByteBufCodecs.VAR_INT, Origin::z, Origin::new);
	}

	public static final DataComponentType<Origin> ORIGIN = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("static_boots_origin"),
			DataComponentType.<Origin>builder().persistent(Origin.CODEC).networkSynchronized(Origin.STREAM_CODEC)
					// The worn boots would replay their equip animation at every new place.
					.ignoreSwapAnimation()
					.build());

	public StaticBootsItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
		if (slot != EquipmentSlot.FEET || !(entity instanceof LivingEntity wearer)) {
			return;
		}
		ItemStack chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
		if (!Ic2Electric.isElectric(chest)) {
			return;
		}
		// Truncated toward zero, as 1.2.5 did, not floored as a block position is.
		Origin here = new Origin((int) wearer.getX(), (int) wearer.getZ());
		Origin origin = stack.get(ORIGIN);
		if (origin == null || wearer.isPassenger() || wearer.isInWater()) {
			stack.set(ORIGIN, here);
			origin = here;
		}
		long dx = here.x() - origin.x();
		long dz = here.z() - origin.z();
		double distance = Math.sqrt(dx * dx + dz * dz);
		if (distance >= STEP) {
			Ic2Electric.charge(chest, Math.min(MAX_EU, (int) distance / STEP), Integer.MAX_VALUE, true, false);
			stack.set(ORIGIN, here);
		}
	}
}
