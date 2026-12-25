package com.goodoldtimes.ee2.pedestal;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.Ee2Pedestal;
import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.energy.TimeFactor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The one slot of a pedestal and whether it is switched on. The held item's {@link PedestalEffect} runs every tick.
 * Any change of the slot switches the pedestal off, and an item without an effect is thrown out.
 */
public class PedestalBlockEntity extends BaseContainerBlockEntity implements TimeFactor.Pedestal {
	/** As the original, whose distance is not squared: the screen stays open this many blocks away. */
	private static final double MAX_USE_DISTANCE = 64.0;
	private static final int ITEM_PICKUP_DELAY = 10;
	private static final String ACTIVATED_TAG = "activated";
	private static final String TIMER_TAG = "timer";

	private final PedestalContext context = new Context();
	private NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
	private boolean activated;
	private boolean justActivated;
	private boolean justDeactivated;
	private int cooldown;
	private int timer;
	private @Nullable UUID activator;

	public PedestalBlockEntity(BlockPos pos, BlockState state) {
		super(Ee2Pedestal.DARK_MATTER_PEDESTAL_BLOCK_ENTITY, pos, state);
	}

	static void serverTick(Level level, BlockPos pos, BlockState state, PedestalBlockEntity pedestal) {
		if (pedestal.activated && level instanceof ServerLevel server) {
			pedestal.showActive(server);
		}
		PedestalEffect effect = PedestalEffects.get(pedestal.held());
		if (effect != null) {
			effect.tick(pedestal.context);
		}
		pedestal.justActivated = false;
		pedestal.justDeactivated = false;
		if (pedestal.cooldown > 0) {
			pedestal.cooldown--;
		}
	}

	/** The item it holds, empty when none; also on the client. */
	public ItemStack held() {
		return items.getFirst();
	}

	public boolean isActivated() {
		return activated;
	}

	/** The same, for the time factor: whatever it holds. */
	@Override
	public boolean activated() {
		return activated;
	}

	/** A player, or a projectile of that player, switches it on or off; the sound comes even when nothing changes. */
	public void activate(ServerPlayer player) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		server.playSound(null, player.getX(), player.getY(), player.getZ(), Ee2Sounds.TRANSMUTE, SoundSource.BLOCKS, 0.6F, 1.0F);
		if (cooldown <= 0 && PedestalEffects.get(held()) != null) {
			toggle(server);
		}
		activator = player.getUUID();
	}

	/**
	 * Redstone switches it on or off. There is no memory of the signal: every notice of a powered neighbour counts, also
	 * two in one tick, because only the effect starts the cooldown, a tick later.
	 */
	void activateByRedstone() {
		if (!(level instanceof ServerLevel server) || cooldown > 0) {
			return;
		}
		server.playSound(null, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), Ee2Sounds.TRANSMUTE, SoundSource.BLOCKS, 0.6F, 1.0F);
		if (PedestalEffects.get(held()) != null) {
			if (!PedestalRule.obeysRedstone(id(held()))) {
				return;
			}
			toggle(server);
		}
		activator = null;
	}

	private void toggle(ServerLevel server) {
		activated = !activated;
		if (activated) {
			justActivated = true;
		} else {
			justDeactivated = true;
		}
		server.blockEntityChanged(worldPosition);
		RandomSource random = server.getRandom();
		for (int i = 0; i < 4; i++) {
			Vec3 at = Vec3.atLowerCornerOf(worldPosition).add(0.5 + random.nextFloat() / 16.0F, 1.0 + random.nextFloat() / 16.0F,
					0.5 + random.nextFloat() / 16.0F);
			particle(server, activated ? ParticleTypes.FLAME : ParticleTypes.SMOKE, at, new Vec3(0.0, activated ? 0.0 : 0.02, 0.0));
		}
	}

	/** Now and then a portal particle that flies off, and flames on a square around the foot. */
	private void showActive(ServerLevel server) {
		RandomSource random = server.getRandom();
		Vec3 corner = Vec3.atLowerCornerOf(worldPosition);
		if (random.nextInt(8) == 0) {
			int sideX = random.nextBoolean() ? 1 : -1;
			int sideZ = random.nextBoolean() ? 1 : -1;
			particle(server, ParticleTypes.PORTAL, corner.add(0.5 + 0.25 * sideX, random.nextFloat(), 0.5 + 0.25 * sideZ),
					new Vec3(random.nextFloat() * 2.0F * sideX, (random.nextFloat() - 0.5) * 0.5, random.nextFloat() * 2.0F * sideZ));
		}
		Vec3 middle = corner.add(0.45 + random.nextFloat() / 16.0F, 0.3 + random.nextFloat() / 16.0F, 0.45 + random.nextFloat() / 16.0F);
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				// The corner of lowest x and z burns a little more often than the other seven places, as in the original.
				if ((x != 0 || z != 0) && random.nextInt(x == -1 && z == -1 ? 5 : 8) == 0) {
					particle(server, ParticleTypes.FLAME, middle.add(0.2 * x, 0.0, 0.2 * z), Vec3.ZERO);
				}
			}
		}
	}

	private static void particle(ServerLevel server, ParticleOptions particle, Vec3 at, Vec3 speed) {
		// A count of 0 sends the offsets as the particle's speed.
		server.sendParticles(particle, at.x, at.y, at.z, 0, speed.x, speed.y, speed.z, 1.0);
	}

	private static String id(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	/** Called by whoever changed the slot, or clicked it. */
	@Override
	public void setChanged() {
		// While the block goes away its content is dropped by the game, and there is nothing left to switch.
		if (level instanceof ServerLevel server && server.getBlockState(worldPosition).is(Ee2Pedestal.DARK_MATTER_PEDESTAL)
				&& server.getBlockEntity(worldPosition) == this) {
			slotChanged(server);
		}
		super.setChanged();
	}

	private void slotChanged(ServerLevel server) {
		activated = false;
		justActivated = false;
		justDeactivated = false;
		timer = 0;
		ItemStack stack = held();
		if (!stack.isEmpty() && PedestalEffects.get(stack) == null) {
			items.set(0, ItemStack.EMPTY);
			ItemEntity thrown = new ItemEntity(server, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack.copy());
			thrown.setPickUpDelay(ITEM_PICKUP_DELAY);
			server.addFreshEntity(thrown);
		}
		BlockState state = getBlockState();
		BlockState lit = state.setValue(PedestalBlock.LIT, PedestalRule.shines(id(held())));
		if (lit != state) {
			server.setBlock(worldPosition, lit, Block.UPDATE_CLIENTS);
		}
		server.sendBlockUpdated(worldPosition, state, lit, Block.UPDATE_CLIENTS);
	}

	@Override
	public int getContainerSize() {
		return 1;
	}

	@Override
	public int getMaxStackSize() {
		return 64;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("container.good-old-times.dark_matter_pedestal");
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new PedestalMenu(containerId, inventory, this);
	}

	@Override
	public boolean stillValid(Player player) {
		return level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= MAX_USE_DISTANCE * MAX_USE_DISTANCE;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(1, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		activated = input.getBooleanOr(ACTIVATED_TAG, false);
		timer = input.getIntOr(TIMER_TAG, 0);
		justActivated = activated && PedestalRule.startsAgainOnLoad(id(held()));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putBoolean(ACTIVATED_TAG, activated);
		output.putInt(TIMER_TAG, timer);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** All that is saved; the client draws the held item. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	private final class Context implements PedestalContext {
		@Override
		public ServerLevel level() {
			return (ServerLevel) level;
		}

		@Override
		public BlockPos pos() {
			return worldPosition;
		}

		@Override
		public ItemStack stack() {
			return held();
		}

		@Override
		public boolean activated() {
			return activated;
		}

		@Override
		public boolean justActivated() {
			return justActivated;
		}

		@Override
		public boolean justDeactivated() {
			return justDeactivated;
		}

		@Override
		public void deactivate() {
			activated = false;
			level().blockEntityChanged(worldPosition);
		}

		@Override
		public int cooldown() {
			return cooldown;
		}

		@Override
		public void setCooldown(int ticks) {
			cooldown = ticks;
		}

		@Override
		public @Nullable ServerPlayer activator() {
			return activator == null ? null : level().getServer().getPlayerList().getPlayer(activator);
		}

		@Override
		public int timer() {
			return timer;
		}

		@Override
		public void setTimer(int value) {
			timer = value;
			level().blockEntityChanged(worldPosition);
		}
	}
}
