package com.goodoldtimes.ic2;

import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.item.ElectricSpec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The chainsaw ({@code docs/modpack/industrialcraft-2-ferramentas.md} § Motosserra). A hit the
 * charge can pay two operations for hits for {@link #CHARGED_DAMAGE}, with or without Strength, any
 * other for 1 (plus Strength), under the game's attack cooldown. Two operations also shear: a
 * shearable animal on right-click, and a block the game's shears cut, which then drops itself
 * besides its own drops.
 */
public class ChainsawItem extends ElectricToolItem {
	/** What a paid hit deals in all, at full attack strength. */
	public static final float CHARGED_DAMAGE = 10.0F;
	/** The advancement of the player who kills a creeper with a chainsaw hit. */
	public static final String CREEPER_ADVANCEMENT = "kill_creeper_chainsaw";
	/** The blocks that drop themselves when the chainsaw cuts them with two operations paid, besides {@code minecraft:leaves}. */
	private static final Set<Block> SHEARABLE = Set.of(Blocks.COBWEB, Blocks.VINE, Blocks.SHORT_GRASS, Blocks.FERN, Blocks.DEAD_BUSH);
	/** Ticks before a player can pick up a sheared block. */
	private static final int PICK_UP_DELAY = 10;

	public ChainsawItem(Properties properties, ElectricSpec spec, int operationCost, float speed, Mining mining) {
		super(properties, spec, operationCost, speed, mining);
	}

	/**
	 * Raises the hit to {@link #CHARGED_DAMAGE}, in the proportion of the attack strength, when the
	 * charge pays two operations. In 1.2.5 the game's own hit (1 plus Strength) and the chainsaw's
	 * 10 fell in one hurt window, where the larger counts: a game's hit already above it stays. The
	 * charge is spent once the hit lands, in {@link #hurtEnemy}.
	 */
	@Override
	public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
		ItemStack weapon = source.getWeaponItem();
		if (weapon == null || !weapon.is(this) || !Ic2Electric.canUse(weapon, 2 * operationCost())) {
			return 0.0F;
		}
		return Math.max(0.0F, CHARGED_DAMAGE * attackScale(damage, source) - damage);
	}

	/**
	 * The attack-strength factor inside {@code damage}, the value the game gives
	 * {@link #getAttackDamageBonus}: the attacker's attack damage, effects included, times that
	 * factor (the cooldown itself has already restarted by then). 0 when the attacker deals none.
	 */
	static float attackScale(float damage, DamageSource source) {
		if (!(source.getEntity() instanceof LivingEntity attacker)) {
			return 1.0F;
		}
		float full = (float) attacker.getAttributeValue(Attributes.ATTACK_DAMAGE);
		return full > 0.0F ? Math.min(1.0F, damage / full) : 0.0F;
	}

	/**
	 * Two operations, one after the other: the second is not tried when the first fails. A player
	 * whose hit, paid or not, leaves a creeper dead gets {@link #CREEPER_ADVANCEMENT}.
	 */
	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		payTwice(stack, attacker instanceof Player player ? player : null);
		if (target instanceof Creeper && target.isDeadOrDying() && attacker instanceof ServerPlayer player) {
			Ic2Advancements.award(player, CREEPER_ADVANCEMENT);
		}
	}

	/**
	 * A shearable animal: two operations are spent first and, once paid, it is sheared if it can
	 * be; a sheared sheep costs them all the same.
	 */
	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		if (!(target instanceof Shearable shearable)) {
			return InteractionResult.PASS;
		}
		if (!(player.level() instanceof ServerLevel level)) {
			return Ic2Electric.canUse(stack, 2 * operationCost()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		if (!payTwice(stack, player)) {
			return InteractionResult.PASS;
		}
		if (shearable.readyForShearing()) {
			shearable.shear(level, SoundSource.PLAYERS, stack);
		}
		return InteractionResult.SUCCESS;
	}

	/** A block the game's shears cut drops itself when two operations are paid; then the block's operation. */
	@Override
	public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
		if (level instanceof ServerLevel server && isShearable(state) && payTwice(stack, null)) {
			ItemEntity drop = new ItemEntity(server, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(state.getBlock()));
			drop.setPickUpDelay(PICK_UP_DELAY);
			server.addFreshEntity(drop);
		}
		Ic2Sounds.play(level, pos, Ic2Sounds.CHAINSAW_USE);
		return super.mineBlock(stack, level, state, pos, miner);
	}

	private static boolean isShearable(BlockState state) {
		return state.is(BlockTags.LEAVES) || SHEARABLE.contains(state.getBlock());
	}

	private boolean payTwice(ItemStack stack, @Nullable Player player) {
		return Ic2Electric.use(stack, operationCost(), player) && Ic2Electric.use(stack, operationCost(), player);
	}
}
