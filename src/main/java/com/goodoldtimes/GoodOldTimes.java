package com.goodoldtimes;

import com.goodoldtimes.core.Core;
import com.goodoldtimes.ironchests.IronChests;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GoodOldTimes implements ModInitializer {
	public static final String MOD_ID = "good-old-times";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		Core.register();
		IronChests.register();
		LOGGER.info("Good Old Times: inicializado");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
