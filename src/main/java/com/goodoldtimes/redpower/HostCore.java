package com.goodoldtimes.redpower;

import java.util.List;
import java.util.Map;

import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroGeometry.Box;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What shares a block with covers: a wire, a tube, a gate, a frame. The contract line by line, with the
 * test of each: {@code docs/modpack/redpower-2-hospedeiro.md} § Contrato do núcleo.
 *
 * <p><b>A new kind of core</b> brings a block that extends {@link MicroHostBlock}, a block entity that
 * extends {@link MicroHostBlockEntity} and makes the core in {@code newCore()}, and this interface; no class
 * here is edited. The properties of the block have {@code dynamicShape()}, or the game keeps for good the shape that
 * the state has with no block entity, and {@code noOcclusion()}, or it hides the faces of the blocks around. Its item places it with {@link MicroHostSwap#place}.
 *
 * <p><b>Who owns what.</b> A core belongs to one block entity, given to {@link #attach} before any other hook
 * but {@link #entersCoveredBlock}, {@link #occupied}, {@link #wires}, {@link #jacket}, {@link #acceptsCover},
 * {@link #collisionBoxes} and {@link #light}, which are also asked of a core not placed yet. After a swap the covers live in another
 * block entity, so a core keeps no part and reads them through its host each time. The host copies the maps and
 * lists it is given, and asks for them again only after {@link MicroHostBlockEntity#coreChanged}: a core that
 * changes its boxes, its light or its drawing calls it.
 *
 * <p><b>Where it runs.</b> On the server's thread, or the client's for what both ask: the boxes,
 * {@link #destroyTime}, {@link #maxRotation}, {@link #use}, {@link #renderData}, {@link #load} and
 * {@link #connectsRedstone}, by which the client too turns the dust. The notices, the signals and {@link #tick} are the
 * server's alone.
 *
 * <p><b>More than one behaviour.</b> A core may be several things at once: a redstone tube is a tube and a wire.
 * Each behaviour is an interface of its own that the core also implements, and a neighbour asks
 * {@code host.core() instanceof ...}, never which block it is. A core with two networks of one kind answers for
 * each by the side and the edge asked about, so no method here speaks of "the" network.
 *
 * <p><b>Parts.</b> A core's part has the number of the face it lies on, 0 to 5, or {@link #CENTRE}. A place taken
 * by the core never holds a cover, so a number names one thing in the block.
 */
public interface HostCore {
	/** The part in the middle of the block, after the {@link Micro#PLACES} of the covers. */
	int CENTRE = 29;

	/** The {@code edge} of a question from a block that has none, as every block of the game. */
	int ANY_EDGE = -1;

	/** Answers of {@link #connectClass}. */
	int REDSTONE = 0;
	int CABLE = 18;
	int RIBBON = 66;

	/** The block entity that now holds this core. It may have no level yet: it is read from disk before it enters one. */
	void attach(MicroHostBlockEntity host);

	// ---- what fits with it ----

	/** The places it takes, as a mask: bits 0 to 5 for the faces, and bit {@link #CENTRE}. No cover goes on a face in it, nor a column with the centre. */
	int occupied();

	/** Whether it takes a cover that already fits by {@link Micro#fits}: it can only refuse more. */
	boolean acceptsCover(int place, Micro.Shape shape);

	/** Whether it may be placed where a cover already is; a gate and a wireless part may not. */
	boolean entersCoveredBlock();

	/** The faces with a wire, as a mask, for {@link Micro#fits}. No cover goes on one of them. */
	int wires();

	/** Whether it has a jacketed wire in the middle, for {@link Micro#fits}. */
	boolean jacket();

	/**
	 * Whether what holds it is still there. Asked after {@link #coverChanged} and after {@link #neighbourChanged};
	 * on false the host drops {@link #drops()} and takes the core out as a break does, and the covers stay.
	 */
	boolean stays();

	// ---- shape ----

	/** The box to aim at of each part, by the part's number. */
	Map<Integer, Box> aimBoxes();

	/** What stops entities; it need not have anything of {@link #aimBoxes}. */
	List<Box> collisionBoxes();

	/** The light it gives, 0 to 15; it counts only in a block that has {@link MicroHostBlock#LIGHT}. */
	int light();

	/** What the client's generator draws: an immutable value, never the core itself, since it is read on another thread. */
	Object renderData();

	// ---- notices: the block and its block entity are whole when each comes ----

	/** A cover was added or removed. It may end the core: see {@link #stays}. */
	void coverChanged();

	/** The block heard of a change around it, of its own included; it may come many times in a tick. */
	default void neighbourChanged() {
	}

	/** It entered the level by a player or a machine; its neighbours are told right after. */
	void placed();

	/**
	 * It came back from disk, or a command wrote it. It may run inside the load of its chunk, where asking the level
	 * for a chunk stops the server for good: only take note.
	 */
	void loaded();

	/**
	 * Its chunk leaves, and is saved after this. The core still exists: a wireless emitter goes on emitting. What it
	 * changes from here on is lost, and it does not call {@link MicroHostBlockEntity#coreChanged}.
	 */
	void unloaded();

	/** It left for good, by any break or by a command that wrote the block without it. The block has already changed, and the neighbours are told right after: do not tell them. */
	void removed();

	/** It was taken up to land elsewhere: not a removal. The block is already gone, and the state was saved before. */
	void lifted();

	/** It is down again, with its state, in another block entity and maybe in another place. */
	void landed();

	// ---- state ----

	/** Once a tick, when its block gives {@link MicroHostBlock#coreTicker} as its ticker. */
	default void tick() {
	}

	/** Writes all of its state, for the disk, the client and a move: no absolute position, and nothing left only in memory. */
	void save(ValueOutput output);

	/** Reads what {@link #save} wrote, over any state it had; there may be no level yet. */
	void load(ValueInput input);

	// ---- redstone and connections ----

	/**
	 * The signal it gives through a side of its block, 0 to 15.
	 *
	 * @param side the side of this block that is asked
	 * @param edge the face, 0 to 5, that both blocks have the thing on, as two wires along a floor; {@link #ANY_EDGE}
	 *             for a block that has no edges
	 */
	int weakPower(Direction side, int edge);

	/** As {@link #weakPower}, the signal that goes through a solid block. */
	int strongPower(Direction side, int edge);

	/** Whether the game's dust beside this side of the block turns to it. Asked on both sides: answer from what {@link #save} sends. */
	boolean connectsRedstone(Direction side);

	/** What connects to a side: {@link #REDSTONE}, {@link #CABLE}, {@link #RIBBON} or a number of the family's own. */
	int connectClass(Direction side);

	// ---- the player: every hook gets the part aimed at ----

	/** As {@link Rotatable#maxRotation}. */
	int maxRotation(int part, boolean sneaking);

	/** As {@link Rotatable#rotation}. */
	int rotation(int part, boolean sneaking);

	/** As {@link Rotatable#rotate}; the host measures, saves and sends the change by itself. */
	void rotate(int part, boolean sneaking, int rotation);

	/** A click on a part, on both sides; only the server changes anything. False lets the click go on. */
	boolean use(Player player, int part);

	/** The hardness of a part, as a block's destroy time; -1 never breaks. */
	float destroyTime(int part);

	/** The items of one part, as when a player breaks it. Asked before {@link #breakPart}. */
	List<ItemStack> drops(int part);

	/** The items of the whole core. */
	List<ItemStack> drops();

	/** Takes a part out, as one wire of several; true when nothing is left of the core, which the host then removes. */
	default boolean breakPart(int part) {
		return true;
	}
}
