package com.goodoldtimes.ee2.ring;

import java.util.List;

import com.goodoldtimes.ee2.LootBallEntity;
import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.storage.AttractRule;
import com.goodoldtimes.ee2.storage.AttractRule.Params;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What the Black Hole Band and the Void Ring share: pulling what lies around and removing a liquid. */
final class BlackHole {
	private static final double LIQUID_REACH = 5;

	private BlackHole() {
	}

	/**
	 * Pulls dropped items and loot balls to half a block past the player's eyes on each axis, as the original. They
	 * enter the inventory by touching the player, as any other.
	 */
	static void pull(ServerLevel level, ServerPlayer player) {
		Vec3 eye = player.getEyePosition();
		AABB search = new AABB(eye, eye).inflate(Params.SEARCH_MAX);
		// The class exactly: what another mod makes of a dropped item is left alone.
		level.getEntitiesOfClass(ItemEntity.class, search, item -> item.isAlive() && item.getClass() == ItemEntity.class).forEach(item -> pull(item, eye));
		level.getEntitiesOfClass(LootBallEntity.class, search, Entity::isAlive).forEach(ball -> pull(ball, eye));
	}

	private static void pull(Entity entity, Vec3 eye) {
		Vec3 offset = entity.getBoundingBox().getCenter().subtract(eye);
		AttractRule.Vec speed = AttractRule.BAG.pull(offset.x, offset.y, offset.z);
		if (speed != null) {
			entity.addDeltaMovement(speed.x(), speed.y(), speed.z());
			entity.needsSync = true;
		}
	}

	/** Removes the liquid the player looks at, or the one over the block looked at; water before lava. */
	static InteractionResult drain(Level level, Player player, InteractionHand hand) {
		BlockHitResult hit = look(level, player, LIQUID_REACH);
		if (hit.getType() != HitResult.Type.BLOCK) {
			return InteractionResult.PASS;
		}
		for (Block liquid : List.of(Blocks.WATER, Blocks.LAVA)) {
			for (BlockPos pos : List.of(hit.getBlockPos(), hit.getBlockPos().above())) {
				if (level.getBlockState(pos).is(liquid)) {
					if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer
							&& AreaBinding.mayChange(server, serverPlayer, pos, Direction.UP, player.getItemInHand(hand))) {
						server.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
					}
					return InteractionResult.CONSUME;
				}
			}
		}
		return InteractionResult.PASS;
	}

	/** What the player looks at; the source of a liquid stops the look too. */
	static BlockHitResult look(Level level, Player player, double reach) {
		Vec3 eye = player.getEyePosition();
		return level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(reach)), ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY,
				player));
	}
}
