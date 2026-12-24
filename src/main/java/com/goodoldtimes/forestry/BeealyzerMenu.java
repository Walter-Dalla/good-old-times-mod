package com.goodoldtimes.forestry;

import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.apiculture.BeeTables;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * The beealyzer's screen. With honey, the bee put in {@link #SPECIMEN} is analyzed and moves to the first of the four
 * page slots, if all of them are empty; a bee already analyzed moves for free. The slot a bee is in is the page the
 * screen shows. The data slots carry the mutations known in this world, one bit each.
 */
public final class BeealyzerMenu extends HoneyToolMenu {
	/** The page slots, from {@link #READ} on. */
	public static final int PAGES = 4;
	/** A data slot travels as 16 bits. */
	private static final int BITS = 16;
	private static final List<String> MUTATIONS = BeeTables.MUTATIONS.stream().map(BeeTables.Mutation::id).toList();
	private static final int WORDS = (MUTATIONS.size() + BITS - 1) / BITS;
	private static final int SLOTS_X = 172;
	private static final int INVENTORY_X = 18;
	private static final int INVENTORY_Y = 156;

	private final ContainerData known = new SimpleContainerData(WORDS);
	/** Null on the client. */
	private final @Nullable ServerLevel level;

	/** The page the screen shows, from 1, and its bee. */
	public record Page(int number, BeeData bee) {
	}

	private BeealyzerMenu(int containerId, Inventory inventory, InteractionHand hand, ServerLevel level) {
		super(ForestryApiary.BEEALYZER_MENU, containerId, inventory, hand, PAGES, SLOTS_X, INVENTORY_X, INVENTORY_Y);
		this.level = level;
		addDataSlots(known);
		readKnown(level);
	}

	private BeealyzerMenu(int containerId, Inventory inventory) {
		super(ForestryApiary.BEEALYZER_MENU, containerId, inventory, ForestryApiary.BEEALYZER, PAGES, SLOTS_X, INVENTORY_X, INVENTORY_Y);
		level = null;
		addDataSlots(known);
	}

	/** Server side: the screen over the beealyzer in {@code hand}. */
	public static BeealyzerMenu server(int containerId, Inventory inventory, InteractionHand hand, ServerLevel level) {
		return new BeealyzerMenu(containerId, inventory, hand, level);
	}

	/** Client side: built by the menu type. */
	public static BeealyzerMenu client(int containerId, Inventory inventory) {
		return new BeealyzerMenu(containerId, inventory);
	}

	@Override
	protected void read() {
		BeeData bee = bee(SPECIMEN);
		if (bee == null) {
			return;
		}
		for (int page = 0; page < PAGES; page++) {
			if (getSlot(READ + page).hasItem()) {
				return;
			}
		}
		if (!bee.analyzed()) {
			if (!spendHoney()) {
				return;
			}
			getSlot(SPECIMEN).getItem().set(ForestryBees.BEE, new BeeData(bee.genome(), bee.mate(), bee.health(), true));
		}
		moveSpecimen();
	}

	@Override
	public void broadcastChanges() {
		if (level != null) {
			readKnown(level);
		}
		super.broadcastChanges();
	}

	private void readKnown(ServerLevel level) {
		Set<String> mutations = BeeTracker.get(level).mutations();
		int[] words = new int[WORDS];
		for (int index = 0; index < MUTATIONS.size(); index++) {
			if (mutations.contains(MUTATIONS.get(index))) {
				words[index / BITS] |= 1 << index % BITS;
			}
		}
		for (int word = 0; word < WORDS; word++) {
			known.set(word, words[word]);
		}
	}

	/** Whether the mutation, one of {@link BeeTables#MUTATIONS}, is known in this world. */
	public boolean knows(BeeTables.Mutation mutation) {
		int index = MUTATIONS.indexOf(mutation.id());
		return (known.get(index / BITS) >> index % BITS & 1) != 0;
	}

	/** The first page slot with an analyzed bee; null when the screen shows its overview. */
	public @Nullable Page page() {
		for (int page = 0; page < PAGES; page++) {
			BeeData bee = bee(READ + page);
			if (bee != null && bee.analyzed()) {
				return new Page(page + 1, bee);
			}
		}
		return null;
	}

	/** The beealyzer: used, it opens its screen. */
	static final class Beealyzer extends Item {
		Beealyzer(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (level instanceof ServerLevel serverLevel) {
				player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> server(containerId, inventory, hand, serverLevel),
						Component.translatable(getDescriptionId())));
			}
			return InteractionResult.SUCCESS;
		}
	}
}
