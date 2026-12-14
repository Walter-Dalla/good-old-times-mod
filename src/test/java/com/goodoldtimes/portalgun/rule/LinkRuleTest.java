package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.goodoldtimes.portalgun.rule.LinkRule.Entry;
import com.goodoldtimes.portalgun.rule.LinkRule.Opened;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The keys of the pairs and the link between the blue and the orange portal. */
class LinkRuleTest {
	private static final ChannelKey DEF = ChannelKey.of(PortalChannel.DEF, "Steve");
	private static final ChannelKey COOP_B = ChannelKey.of(PortalChannel.COOP_B, "Steve");
	private static final ChannelKey STEVE = ChannelKey.of(PortalChannel.SELF, "Steve");
	private static final ChannelKey ALEX = ChannelKey.of(PortalChannel.SELF, "Alex");

	@Test
	void onlySelfKeepsThePlayer() {
		assertEquals(new ChannelKey(PortalChannel.DEF, ""), DEF);
		assertEquals(DEF, ChannelKey.of(PortalChannel.DEF, "Alex"));
		assertEquals(new ChannelKey(PortalChannel.COOP_A, ""), ChannelKey.of(PortalChannel.COOP_A, "Alex"));
		assertEquals("Steve", STEVE.player());
		assertNotEquals(STEVE, ALEX);
		assertNotEquals(DEF, COOP_B);
		assertEquals("", ChannelKey.of(PortalChannel.SELF, null).player());
		assertEquals("", new ChannelKey(PortalChannel.DEF, null).player());
	}

	@Test
	void theFirstPortalHasNoLink() {
		LinkRule<String> links = new LinkRule<>();
		assertEquals(new Opened<>(Optional.empty(), Optional.empty()), links.open(DEF, PortalColour.BLUE, "b1"));
		assertEquals(Optional.empty(), links.linked(DEF, PortalColour.BLUE));
		assertEquals(Optional.of("b1"), links.linked(DEF, PortalColour.ORANGE));
	}

	@Test
	void theSecondColourLinks() {
		LinkRule<String> links = new LinkRule<>();
		links.open(DEF, PortalColour.BLUE, "b1");
		assertEquals(new Opened<>(Optional.empty(), Optional.of("b1")), links.open(DEF, PortalColour.ORANGE, "o1"));
		assertEquals(Optional.of("o1"), links.linked(DEF, PortalColour.BLUE));
		assertEquals(Optional.of("b1"), links.linked(DEF, PortalColour.ORANGE));
	}

	@Test
	void aNewPortalReplacesTheSameColour() {
		LinkRule<String> links = new LinkRule<>();
		links.open(DEF, PortalColour.BLUE, "b1");
		links.open(DEF, PortalColour.ORANGE, "o1");
		assertEquals(new Opened<>(Optional.of("b1"), Optional.of("o1")), links.open(DEF, PortalColour.BLUE, "b2"));
		assertEquals(Optional.of("b2"), links.linked(DEF, PortalColour.ORANGE));
		assertEquals(Optional.empty(), links.open(DEF, PortalColour.BLUE, "b2").replaced(), "the same portal again");
	}

	@Test
	void keysDoNotMix() {
		LinkRule<String> links = new LinkRule<>();
		links.open(DEF, PortalColour.BLUE, "def");
		links.open(STEVE, PortalColour.BLUE, "steve");
		assertEquals(new Opened<>(Optional.empty(), Optional.empty()), links.open(ALEX, PortalColour.ORANGE, "alex"));
		assertEquals(new Opened<>(Optional.empty(), Optional.empty()), links.open(COOP_B, PortalColour.ORANGE, "coop"));
		assertEquals(Optional.of("steve"), links.portal(STEVE, PortalColour.BLUE));
		assertEquals(Optional.empty(), links.linked(ALEX, PortalColour.ORANGE));
	}

	@Test
	void closingUnlinks() {
		LinkRule<String> links = new LinkRule<>();
		links.open(DEF, PortalColour.BLUE, "b1");
		links.open(DEF, PortalColour.ORANGE, "o1");
		assertEquals(Optional.of("b1"), links.close(DEF, PortalColour.BLUE));
		assertEquals(Optional.empty(), links.linked(DEF, PortalColour.ORANGE));
		assertEquals(Optional.empty(), links.close(DEF, PortalColour.BLUE));
		assertEquals(Optional.empty(), links.close(COOP_B, PortalColour.BLUE));
	}

	@Test
	void theResetClosesTheKey() {
		LinkRule<String> links = new LinkRule<>();
		links.open(DEF, PortalColour.ORANGE, "o1");
		links.open(DEF, PortalColour.BLUE, "b1");
		links.open(COOP_B, PortalColour.BLUE, "c1");
		assertEquals(List.of("b1", "o1"), links.closeKey(DEF));
		assertEquals(List.of(), links.closeKey(DEF));
		assertEquals(0, links.mask(DEF));
		assertEquals(Optional.of("c1"), links.portal(COOP_B, PortalColour.BLUE));
	}

	@Test
	void theMask() {
		LinkRule<String> links = new LinkRule<>();
		assertEquals(0, links.mask(DEF));
		links.open(DEF, PortalColour.BLUE, "b1");
		assertEquals(1, links.mask(DEF));
		links.open(DEF, PortalColour.ORANGE, "o1");
		assertEquals(3, links.mask(DEF));
		links.close(DEF, PortalColour.BLUE);
		assertEquals(2, links.mask(DEF));
		assertEquals(0, links.mask(STEVE));
	}

	@Test
	void entriesListEveryOpenPortal() {
		LinkRule<String> links = new LinkRule<>();
		links.open(STEVE, PortalColour.ORANGE, "so");
		links.open(DEF, PortalColour.BLUE, "db");
		links.open(STEVE, PortalColour.BLUE, "sb");
		assertEquals(List.of(
				new Entry<>(STEVE, PortalColour.BLUE, "sb"),
				new Entry<>(STEVE, PortalColour.ORANGE, "so"),
				new Entry<>(DEF, PortalColour.BLUE, "db")), links.entries());
	}

	@Test
	void entriesRestoreTheSameState() {
		LinkRule<String> links = new LinkRule<>();
		links.open(DEF, PortalColour.BLUE, "b1");
		links.open(ALEX, PortalColour.ORANGE, "a1");
		LinkRule<String> loaded = new LinkRule<>();
		links.entries().forEach(e -> loaded.open(e.key(), e.colour(), e.portal()));
		assertEquals(links.entries(), loaded.entries());
		assertEquals(Optional.of("b1"), loaded.linked(DEF, PortalColour.ORANGE));
	}
}
