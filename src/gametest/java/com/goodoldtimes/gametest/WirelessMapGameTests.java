package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import com.goodoldtimes.wirelessredstone.WirelessMaps;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the wireless map. Frequencies 4500 to 4599. */
public class WirelessMapGameTests {
	private static final int SCALE = 3;
	/** Blocks between the centres of the game's own maps of this scale. */
	private static final int GRID = 128 << SCALE;

	@GameTest
	public void theMapIsCentredOnItsMaker(GameTestHelper helper) {
		Player player = playerAt(helper, new Vec3(2.7, 2.0, 5.2));
		ItemStack map = new ItemStack(WirelessMaps.WIRELESS_MAP);
		map.getItem().onCraftedBy(map, player);
		BlockPos maker = helper.absolutePos(new BlockPos(2, 2, 5));
		assertCentre(helper, data(helper, map), maker);

		MapId made = map.get(DataComponents.MAP_ID);
		player.snapTo(helper.absoluteVec(new Vec3(6.5, 2.0, 1.5)));
		map.getItem().onCraftedBy(map, player);
		check(helper, made.equals(map.get(DataComponents.MAP_ID)), "a craft told twice made another map");
		map.getItem().inventoryTick(map, helper.getLevel(), player, null);
		check(helper, made.equals(map.get(DataComponents.MAP_ID)), "carrying the map made another one");

		ItemStack other = new ItemStack(WirelessMaps.WIRELESS_MAP);
		other.getItem().inventoryTick(other, helper.getLevel(), player, null);
		assertCentre(helper, data(helper, other), helper.absolutePos(new BlockPos(6, 2, 1)));
		check(helper, !made.equals(other.get(DataComponents.MAP_ID)), "two maps share one drawing");
		helper.succeed();
	}

	private static void assertCentre(GameTestHelper helper, MapItemSavedData map, BlockPos centre) {
		check(helper, Math.floorMod(centre.getX() + 64, GRID) != GRID / 2 || Math.floorMod(centre.getZ() + 64, GRID) != GRID / 2,
				"the test stands on a centre of the grid and proves nothing");
		check(helper, map.centerX == centre.getX() && map.centerZ == centre.getZ(),
				"the centre is " + map.centerX + ", " + map.centerZ + ", not " + centre.getX() + ", " + centre.getZ());
		check(helper, map.scale == SCALE, "the scale is " + map.scale);
		check(helper, map.dimension.equals(helper.getLevel().dimension()), "the map is of " + map.dimension);
	}

	private static MapItemSavedData data(GameTestHelper helper, ItemStack map) {
		MapItemSavedData data = MapItem.getSavedData(map, helper.getLevel());
		check(helper, data != null, "the stack has no map");
		return data;
	}

	private static Player playerAt(GameTestHelper helper, Vec3 at) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(at));
		return player;
	}
}
