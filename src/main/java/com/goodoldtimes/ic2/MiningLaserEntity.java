package com.goodoldtimes.ic2;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.item.LaserRule;
import com.goodoldtimes.wirelessredstone.BoltServer.SpecialResistance;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A beam of the mining laser ({@code docs/modpack/industrialcraft-2-ferramentas.md} § O raio). It
 * moves {@link LaserRule#SPEED} blocks a tick along its direction and pays for what it touches
 * through {@link LaserRule.Beam}; the server decides every hit, the client only moves it for the
 * renderer. Not saved with the world.
 */
public class MiningLaserEntity extends Entity {
	/** The advancement of the player whose beam kills the ender dragon. */
	public static final String DRAGON_ADVANCEMENT = "kill_dragon_mining_laser";
	/**
	 * Blocks no beam breaks: it ends on them. As in the original, the beam's ray does not see
	 * fluids, so lava and water are only reached as part of a solid block: the beam crosses lava,
	 * and water ends it after the move (see {@link #tick()}), without an explosion.
	 */
	private static final Set<Block> NEVER_BROKEN = Set.of(Blocks.BRICKS, Blocks.OBSIDIAN, Blocks.LAVA, Blocks.WATER, Blocks.BEDROCK, Blocks.GLASS);

	private LaserRule.Beam beam = new LaserRule.Beam(0.0f, 0.0f, 0);
	private boolean smelts;
	private boolean explosive;
	private @Nullable LivingEntity owner;
	private int ticksInAir;

	public MiningLaserEntity(EntityType<? extends MiningLaserEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	/**
	 * Adds to the level a beam of {@code mode} from {@code start}, heading by {@code yaw} and
	 * {@code pitch} in degrees as an entity looks.
	 */
	public static MiningLaserEntity fire(Level level, @Nullable LivingEntity owner, LaserRule.Mode mode, Vec3 start, float yaw, float pitch) {
		MiningLaserEntity laser = new MiningLaserEntity(Ic2Laser.BEAM, level);
		laser.owner = owner;
		laser.beam = mode.beam();
		laser.smelts = mode.smelts();
		laser.explosive = mode.explosive();
		laser.setPos(start);
		laser.setHeading(Entity.calculateViewVector(pitch, yaw));
		level.addFreshEntity(laser);
		return laser;
	}

	private void setHeading(Vec3 direction) {
		Vec3 motion = direction.normalize().scale(LaserRule.SPEED);
		setDeltaMovement(motion);
		setYRot((float) Math.toDegrees(Math.atan2(motion.x, motion.z)));
		setXRot((float) Math.toDegrees(Math.atan2(motion.y, Math.sqrt(motion.x * motion.x + motion.z * motion.z))));
		setOldPosAndRot();
	}

	/** What is left of the beam: range, power and breaks. */
	public LaserRule.Beam beam() {
		return beam;
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			setPos(position().add(getDeltaMovement()));
			return;
		}
		if (!beam.alive()) {
			if (explosive) {
				explode(level);
			}
			discard();
			return;
		}
		ticksInAir++;
		Vec3 from = position();
		Vec3 to = from.add(getDeltaMovement());
		BlockHitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		boolean blockHit = block.getType() != HitResult.Type.MISS;
		Entity entity = firstEntity(level, from, blockHit ? block.getLocation() : to);
		if (entity != null || blockHit) {
			if (explosive) {
				explode(level);
				discard();
				return;
			}
			if (entity != null) {
				hitEntity(level, entity);
				discard();
				return;
			}
			if (!hitBlock(level, block.getBlockPos())) {
				discard();
				return;
			}
		} else {
			beam = beam.miss();
		}
		setPos(to);
		beam = beam.moved(LaserRule.SPEED);
		if (level.getFluidState(blockPosition()).getType() == Fluids.WATER) {
			discard();
		}
	}

	/**
	 * The nearest entity whose box, grown by {@link LaserRule#ENTITY_MARGIN}, the segment crosses;
	 * the owner only after {@link LaserRule#OWNER_GRACE_TICKS} ticks.
	 */
	private @Nullable Entity firstEntity(ServerLevel level, Vec3 from, Vec3 to) {
		AABB around = getBoundingBox().expandTowards(getDeltaMovement()).inflate(1.0);
		List<Entity> candidates = level.getEntities(this, around,
				other -> other.isPickable() && (other != owner || ticksInAir >= LaserRule.OWNER_GRACE_TICKS));
		Entity nearest = null;
		double nearestDistance = Double.MAX_VALUE;
		for (Entity other : candidates) {
			Optional<Vec3> hit = other.getBoundingBox().inflate(LaserRule.ENTITY_MARGIN).clip(from, to);
			if (hit.isPresent()) {
				double distance = from.distanceTo(hit.get());
				if (distance < nearestDistance) {
					nearest = other;
					nearestDistance = distance;
				}
			}
		}
		return nearest;
	}

	/**
	 * Damage and seconds of fire of the whole part of the power, when above 0. A player's beam
	 * whose damage lands on the ender dragon, or a part of it, and leaves it dead gives that player
	 * {@link #DRAGON_ADVANCEMENT}.
	 */
	private void hitEntity(ServerLevel level, Entity entity) {
		int damage = beam.entityDamage();
		if (damage <= 0) {
			return;
		}
		DamageSource source = owner instanceof Player player ? level.damageSources().playerAttack(player)
				: owner != null ? level.damageSources().mobAttack(owner) : level.damageSources().generic();
		entity.igniteForSeconds(damage);
		if (entity.hurtServer(level, source, damage) && owner instanceof ServerPlayer player && killsDragon(entity)) {
			Ic2Advancements.award(player, DRAGON_ADVANCEMENT);
		}
	}

	/**
	 * Whether {@code entity}, just hurt, is the ender dragon or a part of it and that dragon is
	 * dead. A dragon that is not sitting takes the killing blow at 1 health in its dying phase,
	 * so that phase counts as dead too.
	 */
	public static boolean killsDragon(Entity entity) {
		EnderDragon dragon = entity instanceof EnderDragon whole ? whole : entity instanceof EnderDragonPart part ? part.parentMob : null;
		return dragon != null
				&& (dragon.isDeadOrDying() || dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING);
	}

	/**
	 * Pays for the block at {@code pos} and breaks it while the power stays at or above 0.
	 *
	 * @return false when the block is one no beam breaks, and the beam ends
	 */
	private boolean hitBlock(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (NEVER_BROKEN.contains(state.getBlock())) {
			return false;
		}
		LaserRule.BlockHit hit = beam.hit(state.getBlock() instanceof SpecialResistance special ? special.blastResistance(level, pos, position())
				: state.getBlock().getExplosionResistance());
		beam = hit.beam();
		if (!hit.breaks()) {
			return true;
		}
		boolean remove = true;
		boolean drop = true;
		if (state.getBlock() instanceof TntBlock) {
			TntBlock.prime(level, pos);
			drop = false;
		} else if (smelts) {
			if (isWood(state)) {
				drop = false;
			} else {
				boolean placed = false;
				for (ItemStack stack : Block.getDrops(state, level, pos, level.getBlockEntity(pos), this, ItemStack.EMPTY)) {
					ItemStack result = smelt(level, stack);
					if (result.isEmpty()) {
						continue;
					}
					drop = false;
					if (!placed && result.getItem() instanceof BlockItem item && item.getBlock() != state.getBlock()) {
						placed = true;
						remove = false;
						level.setBlockAndUpdate(pos, item.getBlock().defaultBlockState());
					} else {
						Block.popResource(level, pos, result);
					}
					beam = beam.spent();
				}
			}
		}
		if (remove) {
			if (drop) {
				for (ItemStack stack : Block.getDrops(state, level, pos, level.getBlockEntity(pos), this, ItemStack.EMPTY)) {
					if (random.nextFloat() <= LaserRule.DROP_CHANCE) {
						Block.popResource(level, pos, stack);
					}
				}
			}
			level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			if (random.nextInt(LaserRule.FIRE_ONE_IN) == 0 && state.ignitedByLava()) {
				level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
			}
		}
		return true;
	}

	/** Wood as the 1.2.5 material: the game marks those blocks with the bass instrument. */
	private static boolean isWood(BlockState state) {
		return state.instrument() == NoteBlockInstrument.BASS;
	}

	private static ItemStack smelt(ServerLevel level, ItemStack stack) {
		SingleRecipeInput input = new SingleRecipeInput(stack);
		return level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level)
				.map(recipe -> recipe.value().assemble(input))
				.orElse(ItemStack.EMPTY);
	}

	/** The IC2 explosion where the beam is. */
	private void explode(ServerLevel level) {
		Ic2Explosives.explode(level, getX(), getY(), getZ(), LaserRule.EXPLOSION_POWER, LaserRule.EXPLOSION_DROP_RATE);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

}
