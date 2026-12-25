package com.goodoldtimes.ee2.element;

import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.nova.BlastBinding;
import com.goodoldtimes.ee2.nova.BlastRule;
import com.goodoldtimes.ee2.power.PowerPayer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * The shot of the two lenses: it explodes where it is when something is ahead, if the shooter can pay for it then. With
 * a player near it only goes out, free.
 */
public class HyperkinesisEntity extends EssenceEntity {
	/** Blocks to each side, besides the power, in which a player puts the shot out. */
	private static final int SAFE = 2;

	private int power;
	private int cost = 1;

	public HyperkinesisEntity(EntityType<? extends HyperkinesisEntity> type, Level level) {
		super(type, level);
	}

	/**
	 * @param power decides the size of the explosion ({@link BlastRule#lensSize})
	 * @param cost  the price, in units of 384 EMC
	 */
	public static HyperkinesisEntity fire(ServerLevel level, ServerPlayer shooter, int power, int cost) {
		HyperkinesisEntity shot = new HyperkinesisEntity(Ee2Elements.HYPERKINESIS, level);
		shot.power = power;
		shot.cost = cost;
		return launch(shot, level, shooter, SPEED);
	}

	/** Only blocks and creatures are hit: water puts it out from inside. */
	@Override
	protected boolean stopsAtLiquids() {
		return false;
	}

	@Override
	protected boolean hitsBehindBlocks() {
		return false;
	}

	@Override
	protected void hitEntity(ServerLevel level, ServerPlayer shooter, Entity target) {
		impact(level, shooter);
	}

	@Override
	protected void hitBlock(ServerLevel level, ServerPlayer shooter) {
		impact(level, shooter);
	}

	private void impact(ServerLevel level, ServerPlayer shooter) {
		double side = 2 * (SAFE + power);
		AABB near = AABB.ofSize(position(), side, side, side);
		if (!level.getEntitiesOfClass(Player.class, near, player -> !player.isSpectator()).isEmpty()) {
			fizzle(level);
		} else if (pay(shooter, cost)) {
			BlastBinding.explode(level, BlastRule.COMBUSTION, BlastRule.lensSize(power), position(), null);
		}
	}

	/** The first source that has the whole price. */
	private static boolean pay(ServerPlayer player, int cost) {
		return PowerPayer.payStar(player, 384 * cost)
				|| PowerPayer.payItem(player, Items.GLOWSTONE_DUST, cost)
				|| PowerPayer.payItem(player, Items.GUNPOWDER, 2 * cost)
				|| PowerPayer.payItem(player, Items.COAL, 3 * cost)
				|| PowerPayer.payItem(player, Items.REDSTONE, 6 * cost)
				|| PowerPayer.payItem(player, Items.CHARCOAL, 12 * cost);
	}
}
