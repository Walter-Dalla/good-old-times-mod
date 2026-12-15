package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.GateMenu;
import com.goodoldtimes.buildcraft.gate.GateKind;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsClicks;
import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.PipeHost;
import com.goodoldtimes.logisticspipes.PipeLogic;
import com.goodoldtimes.logisticspipes.routing.SinkReply;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Logistics Pipes: items moving through the pipes. */
public class LogisticsTransportGameTests {
	/** A click with the wrench reaches the pipe's logic, once, standing or sneaking; not before the pipe joined. */
	@GameTest
	public void wrenchReachesTheLogic(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		Probe logic = logistics(helper, pos);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
		helper.useBlock(pos, player);
		check(helper, logic.wrenches == 0, "the wrench reached a pipe out of the network");
		helper.startSequence().thenWaitUntil(() -> joined(helper, pos))
				.thenExecute(() -> {
					helper.useBlock(pos, player);
					check(helper, logic.wrenches == 1, "one click reached the logic " + logic.wrenches + " times");
					player.setShiftKeyDown(true);
					InteractionResult result = gameClick(helper, player, pos);
					check(helper, result == InteractionResult.SUCCESS && logic.wrenches == 2, "the sneaking click: " + result + ", " + logic.wrenches + " in all");
				})
				.thenSucceed();
	}

	/**
	 * On a pipe with a gate the wrench goes to the logic and the gate stays shut; a stone opens the
	 * gate and fires none of the pipe's own clicks, which the tools and the sneaking empty hand do.
	 */
	@GameTest
	public void logisticsClickComesBeforeWiresAndGates(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		Probe logic = logistics(helper, pos);
		pipe(helper, pos).gate().setKind(GateKind.SINGLE);
		helper.startSequence().thenWaitUntil(() -> joined(helper, pos)).thenExecute(() -> {
			List<LogisticsClicks> fired = new ArrayList<>();
			List<LogisticsClicks.Handler> before = new ArrayList<>();
			for (LogisticsClicks click : LogisticsClicks.values()) {
				before.add(click.set((player, pipe) -> {
					check(helper, pipe == pipe(helper, pos), click + " got another pipe");
					fired.add(click);
					return InteractionResult.SUCCESS;
				}));
			}
			try {
				ServerPlayer player = helper.makeMockServerPlayerInLevel();
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
				helper.useBlock(pos, player);
				check(helper, logic.wrenches == 1, "one click reached the logic " + logic.wrenches + " times");
				check(helper, !(player.containerMenu instanceof GateMenu), "the wrench opened the gate");

				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
				helper.useBlock(pos, player);
				check(helper, player.containerMenu instanceof GateMenu, "the stone did not open the gate");
				check(helper, fired.isEmpty() && logic.wrenches == 1, "the stone fired " + fired);
				player.closeContainer();

				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(LogisticsItems.NETWORK_MONITOR));
				helper.useBlock(pos, player);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(LogisticsItems.REMOTE_ORDERER));
				helper.useBlock(pos, player);
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				player.setShiftKeyDown(true);
				helper.useBlock(pos, player);
				check(helper, fired.equals(List.of(LogisticsClicks.MONITOR, LogisticsClicks.ORDERER, LogisticsClicks.DISPLAY)), "fired " + fired);
				check(helper, !(player.containerMenu instanceof GateMenu), "one of them opened the gate");
			} finally {
				for (LogisticsClicks click : LogisticsClicks.values()) {
					click.set(before.get(click.ordinal()));
				}
			}
		}).thenSucceed();
	}

	/** A logic a test steers and reads. */
	private static final class Probe extends PipeLogic {
		private int wrenches;
		/** What it answers for any item; null = it wants none. */
		private SinkReply reply;

		Probe(PipeHost host) {
			super(host);
		}

		@Override
		public SinkReply sinks(ItemKey item, int count) {
			return reply;
		}

		@Override
		public InteractionResult wrenched(Player player) {
			wrenches++;
			return InteractionResult.SUCCESS;
		}
	}

	/** Places a basic logistics pipe whose logic the test steers. */
	private static Probe logistics(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		LogisticsPipeBlockEntity pipe = pipe(helper, pos);
		Probe logic = new Probe(pipe.host());
		pipe.setLogicForTest(logic);
		return logic;
	}

	private static void joined(GameTestHelper helper, BlockPos pos) {
		check(helper, pipe(helper, pos).host().joined(), "the pipe at " + pos + " is in no network");
	}

	/** A right click as the game starts it, which is all of it for a player who sneaks with an item. */
	private static InteractionResult gameClick(GameTestHelper helper, Player player, BlockPos pos) {
		BlockPos at = helper.absolutePos(pos);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
		return UseBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND, hit);
	}
}
