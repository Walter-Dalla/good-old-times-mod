package com.goodoldtimes.gametest.client;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Harness check: a world opens, renders and gives a screenshot and a frame time. */
public class ViewSmokeClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			Path shot = context.takeScreenshot("view-smoke");
			long start = System.nanoTime();
			context.waitTicks(100);
			long nanos = System.nanoTime() - start;
			int fps = context.computeOnClient(client -> client.getFps());
			System.out.println("VIEW-SMOKE shot=" + shot + " ticks100ms=" + nanos / 1_000_000 + " fps=" + fps);
		}
	}
}
