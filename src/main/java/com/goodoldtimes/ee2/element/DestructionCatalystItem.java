package com.goodoldtimes.ee2.element;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.area.AreaAction;
import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.AreaRule;
import com.goodoldtimes.ee2.area.Shape;
import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Face;
import com.goodoldtimes.ee2.area.Shape.Look;
import com.goodoldtimes.ee2.power.DropList;
import com.goodoldtimes.ee2.power.PowerPayer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/**
 * The Destruction Catalyst: digs a tunnel of 3 by 3, (charge + 1)² deep, one unit of fuel a block
 * ({@code docs/modpack/equivalent-exchange-2-elementos.md}, Catalisadores).
 */
public class DestructionCatalystItem extends ElementItem {
	/** Ticks between two tunnels. */
	public static final int WAIT = 5;

	public DestructionCatalystItem(Item.Properties properties) {
		this(properties, 3);
	}

	protected DestructionCatalystItem(Item.Properties properties, int maxCharge) {
		super(properties, maxCharge);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		ItemStack stack = context.getItemInHand();
		// The client only learns that the click was taken: the server swings the arm when the catalyst works.
		if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
			return InteractionResult.CONSUME;
		}
		boolean ready = startWait(stack, level);
		if (ready || clickSoundsWhileWaiting()) {
			destructSound(level, player);
		}
		if (!ready) {
			// The game of 1.2.5 went on to the use in the air.
			useInAir(stack, level, player);
			return InteractionResult.CONSUME;
		}
		BlockPos clicked = context.getClickedPos();
		Face face = Face.values()[context.getClickedFace().get3DDataValue()];
		dig(AreaRule.catalyst(AreaBinding.cell(clicked), face, charge(stack)), stack, level, player, clicked.getX(), clicked.getY(), clicked.getZ());
		return InteractionResult.SUCCESS_SERVER;
	}

	/** Whether a click on a block that comes too early sounds by itself, besides the use in the air it becomes. */
	protected boolean clickSoundsWhileWaiting() {
		return true;
	}

	@Override
	protected void useInAir(ItemStack stack, ServerLevel level, ServerPlayer player) {
		destructSound(level, player);
		if (startWait(stack, level)) {
			swing(stack, player);
			Cell head = Cell.head(player.getX(), player.getY(), player.getZ());
			dig(AreaRule.catalyst(head, Look.of(player.getXRot(), player.getYRot()), charge(stack)), stack, level, player,
					player.getX(), player.getY() + Shape.EYES, player.getZ());
		}
	}

	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		useInAir(stack, level, player);
	}

	private static void dig(AreaAction tunnel, ItemStack stack, ServerLevel level, ServerPlayer player, double x, double y, double z) {
		DropList drops = new DropList();
		AreaBinding.run(tunnel, new AreaBinding.Use(level, player, stack, () -> PowerPayer.fuel(stack), fuel -> PowerPayer.setFuel(stack, fuel),
				() -> PowerPayer.buyReagent(player), drops::add));
		drops.release(level, x, y, z);
	}

	private static void destructSound(ServerLevel level, ServerPlayer player) {
		sound(level, player, Ee2Sounds.DESTRUCT, 0.5F, 1.0F);
	}

	/** Whether a tunnel may be dug now; if so, the next one waits {@link #WAIT} ticks. */
	private static boolean startWait(ItemStack stack, ServerLevel level) {
		if (waits(stack, level)) {
			return false;
		}
		stack.set(ElementComponents.READY, level.getGameTime() + WAIT);
		return true;
	}

	/** A time further away than one wait comes from another world, and does not count. */
	private static boolean waits(ItemStack stack, ServerLevel level) {
		Long ready = stack.get(ElementComponents.READY);
		return ready != null && level.getGameTime() < ready && ready - level.getGameTime() <= WAIT;
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (stack.has(ElementComponents.READY) && !waits(stack, level)) {
			stack.remove(ElementComponents.READY);
		}
		super.inventoryTick(stack, level, owner, slot);
	}
}
