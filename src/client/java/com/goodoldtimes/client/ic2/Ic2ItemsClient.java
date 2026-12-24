package com.goodoldtimes.client.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.Ic2Keys;
import com.goodoldtimes.ic2.Ic2Laser;
import com.goodoldtimes.ic2.JetpackItem;
import com.goodoldtimes.ic2.QuantumArmorItem;
import com.goodoldtimes.ic2.item.JetpackRule;
import com.goodoldtimes.ic2.item.QuantumRule;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.Registry;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Client registration of the IndustrialCraft 2 electric items, tools, armour and laser; called from {@link Ic2Client#register()}. */
public final class Ic2ItemsClient {
	/** The mod's category in the controls screen, {@code key.category.good-old-times.main}: the one registered object, for the keys of every mod here. */
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(GoodOldTimes.id("main"));
	/** The three keys of the original, with its defaults: left Alt, left Ctrl and M. */
	private static final KeyMapping ALT = key("alt", InputConstants.KEY_LALT);
	private static final KeyMapping BOOST = key("boost", InputConstants.KEY_LCONTROL);
	private static final KeyMapping MODE_SWITCH = key("mode_switch", InputConstants.KEY_M);

	/** The flags last sent; -1 = none yet in this world. */
	private static int sent = -1;
	/** The local player's quantum suit state, as the server keeps its own; new for each player. */
	private static QuantumRule.State quantum = new QuantumRule.State();
	private static @Nullable LocalPlayer quantumOwner;

	private Ic2ItemsClient() {
	}

	private static KeyMapping key(String name, int defaultKey) {
		return new KeyMapping("key." + GoodOldTimes.MOD_ID + "." + name, InputConstants.Type.KEYBOARD, defaultKey, CATEGORY);
	}

	public static void register() {
		KeyMappingHelper.registerKeyMapping(ALT, KeyMappingContext.IN_GAME);
		KeyMappingHelper.registerKeyMapping(BOOST, KeyMappingContext.IN_GAME);
		KeyMappingHelper.registerKeyMapping(MODE_SWITCH, KeyMappingContext.IN_GAME);
		ClientTickEvents.END_CLIENT_TICK.register(Ic2ItemsClient::sendKeys);
		ClientTickEvents.END_CLIENT_TICK.register(Ic2ItemsClient::moveWearer);
		Ic2LoopSounds.register();
		Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, GoodOldTimes.id("battery_charge"),
				BatteryChargeProperty.MAP_CODEC);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Ic2Laser.BEAM, MiningLaserRenderer::new);
	}

	/** Each tick: the local flags for {@link Ic2Keys#isDown} on the client, and a payload to the server when they changed. */
	private static void sendKeys(Minecraft minecraft) {
		if (minecraft.player == null) {
			sent = -1;
			Ic2Keys.setLocal((byte) 0);
			return;
		}
		int flags = 0;
		flags |= physicallyDown(ALT) ? Ic2Keys.Key.ALT.bit() : 0;
		flags |= physicallyDown(BOOST) ? Ic2Keys.Key.BOOST.bit() : 0;
		flags |= physicallyDown(MODE_SWITCH) ? Ic2Keys.Key.MODE_SWITCH.bit() : 0;
		flags |= minecraft.options.keyJump.isDown() ? Ic2Keys.Key.JUMP.bit() : 0;
		flags |= minecraft.options.keyUp.isDown() ? Ic2Keys.Key.FORWARD.bit() : 0;
		Ic2Keys.setLocal((byte) flags);
		if (flags != sent && ClientPlayNetworking.canSend(Ic2Keys.KeysPayload.TYPE)) {
			ClientPlayNetworking.send(new Ic2Keys.KeysPayload((byte) flags));
			sent = flags;
		}
	}

	/**
	 * Whether the key the mapping is bound to is held, read from the keyboard: left Ctrl is also
	 * the game's sprint key, and this does not depend on how the game shares one key between two
	 * mappings. A mapping bound to a mouse button keeps the game's state.
	 */
	private static boolean physicallyDown(KeyMapping mapping) {
		InputConstants.Key bound = KeyMappingHelper.getBoundKeyOf(mapping);
		if (bound.getType() == InputConstants.Type.KEYBOARD) {
			return !bound.equals(InputConstants.UNKNOWN) && InputConstants.isKeyDown(bound.getValue());
		}
		return mapping.isDown();
	}

	/**
	 * Each tick, after the keys: the speed the worn pieces give the local player. A player's
	 * movement is decided on its own client, so the speed is applied here, from the same rule and
	 * inputs the server uses to spend the charge.
	 */
	private static void moveWearer(Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.isPaused()) {
			return;
		}
		ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
		JetpackRule.Flight flight = JetpackItem.flight(player, chest, JetpackItem.hovering(chest), player.getDeltaMovement().y);
		Ic2LoopSounds.jetpackFiring(flight != null && flight.flew());
		if (flight != null && flight.flew()) {
			Vec3 movement = player.getDeltaMovement();
			player.setDeltaMovement(movement.x, flight.verticalSpeed(), movement.z);
			pushForward(player, flight.forwardPush());
		}

		if (quantumOwner != player) {
			quantumOwner = player;
			quantum = new QuantumRule.State();
		}
		ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
		if (legs.getItem() instanceof QuantumArmorItem) {
			QuantumRule.Leggings leggings = QuantumArmorItem.leggings(player, legs, quantum, player.getDeltaMovement());
			pushForward(player, leggings.push());
			if (leggings.rise() != 0) {
				player.setDeltaMovement(player.getDeltaMovement().add(0, leggings.rise(), 0));
			}
		}
		ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);
		if (feet.getItem() instanceof QuantumArmorItem) {
			QuantumRule.Boots boots = QuantumArmorItem.boots(player, feet, quantum, player.getDeltaMovement());
			player.setDeltaMovement(boots.xSpeed(), boots.ySpeed(), boots.zSpeed());
		}
	}

	/** Speed added towards where the player looks, horizontally, as the game's own walking push. */
	private static void pushForward(LocalPlayer player, double push) {
		if (push > 0) {
			player.moveRelative((float) push, new Vec3(0, 0, 1));
		}
	}
}
