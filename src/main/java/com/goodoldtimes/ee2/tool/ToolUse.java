package com.goodoldtimes.ee2.tool;

import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.area.AreaAction;
import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.AreaRule;
import com.goodoldtimes.ee2.area.AreaRule.Outcome;
import com.goodoldtimes.ee2.area.AreaRule.Tool;
import com.goodoldtimes.ee2.area.Shape;
import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Look;
import com.goodoldtimes.ee2.power.DropList;
import com.goodoldtimes.ee2.power.PowerPayer;
import com.goodoldtimes.ee2.power.PowerState;
import com.goodoldtimes.ee2.power.PowerState.Mode;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** One use of a matter tool, on the server: who uses what and where, what it yields, and what the kinds of tool do alike. */
final class ToolUse {
	final ServerLevel level;
	final ServerPlayer player;
	final ItemStack stack;
	/** The charge level at the moment of the use, never over the tool's highest. */
	final int charge;
	final AreaBinding.Use area;
	private final InteractionHand hand;
	private final DropList drops = new DropList();

	ToolUse(ServerLevel level, ServerPlayer player, ItemStack stack, InteractionHand hand) {
		this.level = level;
		this.player = player;
		this.stack = stack;
		this.hand = hand;
		this.charge = MatterToolItem.charge(stack);
		this.area = new AreaBinding.Use(level, player, stack, this::fuel, this::setFuel, this::buy, drops::add);
	}

	int fuel() {
		return PowerPayer.fuel(stack);
	}

	void setFuel(int fuel) {
		PowerPayer.setFuel(stack, fuel);
	}

	/** Buys once; the units bought, which are not on the stack yet. */
	int buy() {
		return PowerPayer.buyReagent(player);
	}

	/** The cell of the player's head. */
	Cell head() {
		return Cell.head(player.getX(), player.getY(), player.getZ());
	}

	/** The sound of a tool at work. */
	void flash() {
		level.playSound(null, player.getX(), player.getY(), player.getZ(), Ee2Sounds.FLASH, SoundSource.PLAYERS, 0.8F, 1.5F);
	}

	void swing() {
		player.swing(hand, stack.getInteractAnimation(), true);
	}

	/** Breaks the blocks of {@code action}; what they give falls at {@code at} in one ball. */
	Outcome run(AreaAction action, Cell at) {
		return run(action, (pos, state) -> AreaBinding.breakBlock(area, pos, state), at);
	}

	/** Does {@code change} to the blocks of {@code action}; what they give falls at {@code at} in one ball. */
	Outcome run(AreaAction action, AreaBinding.Change change, Cell at) {
		Outcome outcome = AreaBinding.run(action, area, change);
		drop(at);
		return outcome;
	}

	/** Drops what was collected so far. */
	void drop(Cell at) {
		drops.release(level, at.x(), at.y(), at.z());
	}

	/** The mining mode of the pickaxes, the shovels and the morning star, around the block just broken; whether one is on. */
	boolean impact(Tool tool, BlockPos broken) {
		Cell cell = AreaBinding.cell(broken);
		Look look = Look.of(player.getXRot(), player.getYRot());
		Look heading = Look.heading(player.getYRot());
		Shape shape = switch (modes().get(Mode.TOOL)) {
			case 1 -> Shape.tall(cell, look, heading);
			case 2 -> Shape.wide(cell, heading);
			case 3 -> Shape.deep(cell, look);
			default -> null;
		};
		if (shape == null) {
			return false;
		}
		mine(tool, shape, broken);
		return true;
	}

	/** The mode of the hammers and the morning star, around the block just broken. */
	void megaImpact(Tool tool, BlockPos broken) {
		if (modes().isOn(Mode.HAMMER)) {
			mine(tool, Shape.around(AreaBinding.cell(broken), Look.of(player.getXRot(), player.getYRot())), broken);
		}
	}

	private void mine(Tool tool, Shape shape, BlockPos broken) {
		AreaBinding.run(AreaRule.mining(tool, shape), area);
		// Half a block higher than what a click yields.
		drops.release(level, broken.getX(), broken.getY() + 0.5, broken.getZ());
	}

	/** The extra key on a tool whose mode it changes: tells the player the state it is in now. */
	static void cycle(ServerPlayer player, Mode mode) {
		player.sendSystemMessage(Component.translatable(PowerState.of(player.getUUID()).next(mode)));
	}

	private PowerState modes() {
		return PowerState.of(player.getUUID());
	}
}
