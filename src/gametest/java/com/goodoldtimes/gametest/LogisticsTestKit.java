package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.chest;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;

import com.goodoldtimes.logisticspipes.ChassisLogic;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.RequestService;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;

/** What the gametest classes of Logistics Pipes share. It holds no test. */
final class LogisticsTestKit {
	private LogisticsTestKit() {
	}

	static ItemKey key(Item item) {
		return ItemKey.of(new ItemStack(item));
	}

	/** The chest at {@code pos} has exactly {@code count} of an item. */
	static void holds(GameTestHelper helper, BlockPos pos, Item item, int count) {
		int there = chest(helper, pos).countItem(item);
		check(helper, there == count, there + " of " + item + " in the chest at " + pos + ", not " + count);
	}

	/** The logistics pipe at {@code pos} is in the network. */
	static void joined(GameTestHelper helper, BlockPos pos) {
		check(helper, pipe(helper, pos).host().joined(), "the pipe at " + pos + " is in no network");
	}

	/** Puts a module in a slot of a chassis. */
	static void put(ChassisLogic logic, int slot, ModuleKind kind) {
		logic.moduleItems().setItem(slot, new ItemStack(LogisticsItems.module(kind)));
	}

	/**
	 * The pipe at {@code pos} asks the network for an item.
	 *
	 * @param player who is told the outcome; null for nobody
	 * @return whether the items were ordered
	 */
	static boolean request(GameTestHelper helper, BlockPos pos, Item item, int count, ServerPlayer player) {
		return RequestService.request(helper.getLevel(), pipe(helper, pos).routerId(), key(item), count, player);
	}

	/** A pipe like the one at {@code pos} with the data of {@code saved}, out of the level. */
	static LogisticsPipeBlockEntity loaded(GameTestHelper helper, BlockPos pos, CompoundTag saved) {
		LogisticsPipeBlockEntity loaded = new LogisticsPipeBlockEntity(helper.absolutePos(pos), helper.getBlockState(pos));
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		return loaded;
	}
}
