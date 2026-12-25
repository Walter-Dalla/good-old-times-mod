package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.logic.GateKind;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** A logic gate in hand: a click puts it on the face of a block, with its front the way the player looks. */
public class GateItem extends Item {
	private final GateKind kind;

	public GateItem(Properties properties, GateKind kind) {
		super(properties);
		this.kind = kind;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		boolean placed = FacePlace.place(context, RedPowerLogic.GATE_BLOCK, (face, rotation) -> GateCore.of(kind, face, rotation));
		return placed ? InteractionResult.SUCCESS : InteractionResult.FAIL;
	}
}
