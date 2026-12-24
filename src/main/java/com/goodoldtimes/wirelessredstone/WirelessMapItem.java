package com.goodoldtimes.wirelessredstone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import org.jspecify.annotations.Nullable;

/**
 * The wireless map: a map of the game, eight blocks to a pixel, centred on the block of the player who
 * made it. The layer with the emitters is sent by {@link MapNodes}.
 */
public final class WirelessMapItem extends MapItem {
	/** The scale of every new map of 1.2.5: 1 to 8. */
	private static final byte SCALE = 3;

	public WirelessMapItem(Properties properties) {
		super(properties);
	}

	@Override
	public void onCraftedBy(ItemStack stack, Player player) {
		super.onCraftedBy(stack, player);
		if (player.level() instanceof ServerLevel level) {
			startAt(stack, level, player.blockPosition());
		}
	}

	/** A map that no player crafted (creative tab, command, crafter) starts where it is first carried. */
	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
		if (entity instanceof Player player) {
			startAt(stack, level, player.blockPosition());
		}
		super.inventoryTick(stack, level, entity, slot);
	}

	/** Gives the stack its map; one that already has it keeps it, for a craft may be told twice. */
	private static void startAt(ItemStack stack, ServerLevel level, BlockPos centre) {
		if (stack.isEmpty() || stack.has(DataComponents.MAP_ID)) {
			return;
		}
		MapId id = level.getFreeMapId();
		level.setMapData(id, centredOn(level, centre));
		stack.set(DataComponents.MAP_ID, id);
	}

	/**
	 * An empty map centred on exactly this block. The game only makes maps centred on its grid, so the
	 * centre is replaced in the saved form of one of those.
	 */
	private static MapItemSavedData centredOn(ServerLevel level, BlockPos centre) {
		MapItemSavedData onGrid = MapItemSavedData.createFresh(centre.getX(), centre.getZ(), SCALE, true, false, level.dimension());
		RegistryOps<Tag> ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		CompoundTag saved = (CompoundTag) MapItemSavedData.CODEC.encodeStart(ops, onGrid).getOrThrow();
		saved.putInt("xCenter", centre.getX());
		saved.putInt("zCenter", centre.getZ());
		return MapItemSavedData.CODEC.parse(ops, saved).getOrThrow();
	}
}
