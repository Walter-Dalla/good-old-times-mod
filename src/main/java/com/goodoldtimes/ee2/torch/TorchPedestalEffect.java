package com.goodoldtimes.ee2.torch;

import com.goodoldtimes.ee2.pedestal.PedestalContext;
import com.goodoldtimes.ee2.pedestal.PedestalEffect;

/** The interdiction torch on a switched-on pedestal: it looks farther than the torch alone and pushes as hard, once a tick. */
public final class TorchPedestalEffect implements PedestalEffect {
	private static final int COOLDOWN = 20;

	@Override
	public void tick(PedestalContext context) {
		if (context.justActivated()) {
			context.setCooldown(COOLDOWN);
		}
		if (context.activated()) {
			Interdiction.push(context.level(), context.pos(), InterdictionRule.PEDESTAL_REACH);
		}
	}
}
