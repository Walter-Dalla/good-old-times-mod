package com.goodoldtimes.wirelessredstone;

import com.goodoldtimes.redpower.FacePlace;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** A wireless transmitter, receiver or jammer in hand: a click puts it on the face of a block, with its front the way the player looks. */
public final class WirelessPartItem extends Item {
	private final int type;

	/** @param type {@link PartRule#TRANSMITTER}, {@link PartRule#RECEIVER} or {@link PartRule#JAMMER} */
	public WirelessPartItem(Properties properties, int type) {
		super(properties);
		this.type = type;
	}

	public int type() {
		return type;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		WirelessPartBlock block = switch (type) {
			case PartRule.TRANSMITTER -> WirelessParts.TRANSMITTER;
			case PartRule.RECEIVER -> WirelessParts.RECEIVER;
			default -> WirelessParts.JAMMER;
		};
		boolean placed = FacePlace.place(context, block, (face, rotation) -> new WirelessPartCore(type, face, rotation));
		return placed ? InteractionResult.SUCCESS : InteractionResult.FAIL;
	}
}
