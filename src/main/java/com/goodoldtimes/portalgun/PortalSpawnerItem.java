package com.goodoldtimes.portalgun;

import java.util.Optional;

import com.goodoldtimes.portalgun.rule.PlacementRule;
import com.goodoldtimes.portalgun.rule.SpawnerRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/**
 * The portal spawner ({@code docs/modpack/portal-gun-portais.md}, section "Criador de portais"): used
 * on a block face it takes two cells ({@link SpawnerRule#cells}), where a redstone signal opens and
 * closes a portal, and the player gets its screen ({@link PortalSpawnerPayloads}). The cells are {@link PortalBlock}s marked in {@link PortalBlockEntity}.
 */
public class PortalSpawnerItem extends PlacedDeviceItem {
	public PortalSpawnerItem(Item.Properties properties) {
		super(properties, PortalSpawnerItem::place);
	}

	private static boolean place(ServerLevel level, BlockPos cell, Direction face, UseOnContext context) {
		Optional<PlacementRule.Attempt> cells = SpawnerRule.cells(face.get3DDataValue(),
				new PlacementRule.Pos(cell.getX(), cell.getY(), cell.getZ()), context.getRotation(),
				pos -> PortalNetwork.takesSpawner(level, pos, face));
		if (cells.isEmpty()) {
			return false;
		}
		Player player = context.getPlayer();
		PortalNetwork.placeSpawner(level, cells.get(), player == null ? "" : player.getName().getString());
		if (player instanceof ServerPlayer serverPlayer) {
			PortalSpawnerPayloads.open(serverPlayer, cell);
		}
		return true;
	}
}
