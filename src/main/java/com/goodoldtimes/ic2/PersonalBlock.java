package com.goodoldtimes.ic2;

import java.util.UUID;
import java.util.function.BiFunction;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.item.WrenchRule;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A block of the IndustrialCraft 2 personal family ({@code docs/modpack/industrialcraft-2-pessoais.md}):
 * a machine block that has an owner. The personal safe opens only for its owner and leaves the
 * world only through the wrench, for its owner, empty. The trade-o-mat opens for everyone (the
 * owner's screen or the customer's) and leaves through the wrench only for its owner.
 */
public class PersonalBlock extends MachineBlock {
	private final WrenchRule.Target target;

	public PersonalBlock(BiFunction<BlockPos, BlockState, ? extends BlockEntity> factory, WrenchRule.Target target, Properties properties) {
		super(factory, properties);
		this.target = target;
	}

	/**
	 * Whether {@code player} counts as the owner {@code owner}: the same account, or an operator
	 * of the server (a player who may use the game master commands), who counts as the owner of
	 * every personal block. Nobody is the owner of {@code null}, except an operator.
	 */
	public static boolean isOwner(Player player, @Nullable UUID owner) {
		return player.getUUID().equals(owner) || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}

	@Override
	public WrenchRule.Target wrenchTarget() {
		return target;
	}

	/** Sneaking never opens; a safe opens only for whom {@link PersonalSafeBlockEntity#canAccess} lets in. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof PersonalSafeBlockEntity safe && !safe.canAccess(player)) {
			return InteractionResult.SUCCESS;
		}
		return super.useWithoutItem(state, level, pos, player, hitResult);
	}

	/** A safe: only for its owner, and only empty. A trade-o-mat: only for its owner. */
	@Override
	public boolean wrenchCanRemove(Level level, BlockPos pos, Player player) {
		BlockEntity entity = level.getBlockEntity(pos);
		if (entity instanceof PersonalSafeBlockEntity safe) {
			return safe.wrenchCanRemove(player);
		}
		return !(entity instanceof TradeOMatBlockEntity machine) || machine.wrenchCanRemove(player);
	}
}
