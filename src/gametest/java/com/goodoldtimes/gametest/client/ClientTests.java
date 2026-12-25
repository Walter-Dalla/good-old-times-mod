package com.goodoldtimes.gametest.client;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * The only client game test entry point: Fabric has no class filter, so this one runs the classes of
 * {@link #TESTS} that {@code -Pclientgametest=<Class>[,<Class>]} names, in list order; all of them
 * without it. A new client test class joins the list.
 */
public class ClientTests implements FabricClientGameTest {
	private static final String SELECTION = "good-old-times.clientgametest";

	/** {@code needs}: the class whose run this one depends on, which must be selected with it. */
	private record ClientTest(Class<? extends FabricClientGameTest> type, Supplier<FabricClientGameTest> create,
			@Nullable Class<? extends FabricClientGameTest> needs) {
		String name() {
			return type.getSimpleName();
		}
	}

	private static final List<ClientTest> TESTS = List.of(
			new ClientTest(PortalViewClientTest.class, PortalViewClientTest::new, null),
			// It uses the helpers of the class before it, and the frame counter that only that class registers.
			new ClientTest(PortalViewCostClientTest.class, PortalViewCostClientTest::new, PortalViewClientTest.class),
			new ClientTest(PortalViewCasesClientTest.class, PortalViewCasesClientTest::new, null),
			new ClientTest(MicroDrawClientTest.class, MicroDrawClientTest::new, null),
			new ClientTest(WirelessPartDrawClientTest.class, WirelessPartDrawClientTest::new, null),
			new ClientTest(GateDrawClientTest.class, GateDrawClientTest::new, null),
			new ClientTest(WirelessPartScreenClientTest.class, WirelessPartScreenClientTest::new, null));

	@Override
	public void runTest(ClientGameTestContext context) {
		for (ClientTest test : selected(System.getProperty(SELECTION, ""))) {
			// Each class starts from the default options, and that is all. Between entry points Fabric also releases the held
			// keys, which its public test API cannot do, and centres the cursor: a class puts back what it held or moved.
			context.restoreDefaultGameOptions();
			test.create().get().runTest(context);
		}
	}

	/** The tests of the selection, refused as a whole before any of them runs. */
	private static List<ClientTest> selected(String selection) {
		Set<String> names = Arrays.stream(selection.split(",")).map(String::trim).filter(name -> !name.isEmpty())
				.collect(Collectors.toSet());
		if (names.isEmpty()) {
			return TESTS;
		}
		List<ClientTest> selected = TESTS.stream().filter(test -> names.contains(test.name())).toList();
		for (String name : names) {
			if (selected.stream().noneMatch(test -> test.name().equals(name))) {
				throw new IllegalArgumentException("No client game test named " + name + " (-Pclientgametest)");
			}
		}
		for (ClientTest test : selected) {
			if (test.needs() != null && !names.contains(test.needs().getSimpleName())) {
				throw new IllegalArgumentException(
						test.name() + " needs " + test.needs().getSimpleName() + " in -Pclientgametest");
			}
		}
		return selected;
	}
}
