package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;

import net.minecraft.world.item.ItemStack;

/**
 * What a tube or a machine answers to a tube beside it; the six questions of the original tube interface, and one more for a machine that pushes.
 *
 * <p>A side is a face 0 to 5: down, up, north, south, west, east, the number of
 * {@code Direction.get3DDataValue()}; {@code side ^ 1} is the opposite face.
 *
 * <p>The mode says why an item moves:
 * <ul>
 * <li>0: the mode a machine gives when it pushes an item into a tube, and the mode a search asks a tube with
 * to cross it. It is never an item's own mode: a tube accepts it and a machine never does.</li>
 * <li>1: the item looks for a destination; every machine output starts so.</li>
 * <li>2: the item returns after a refusal; a machine takes it back on its output face.</li>
 * <li>3: the item was called by a retriever; tubes and the search honour it.</li>
 * </ul>
 *
 * <p>The colour of an item is 0 for none, or 1 to 16 as painted by a filter or a regulator.
 *
 * <p>The class says which tubes and machines join: 0 is an unpainted tube and every machine, 1 to 16 is a
 * painted tube, the same number as the item colour of that paint, 17 is the accelerator and 18 to 34 are the
 * magtubes.
 */
public interface TubePort {
	BlockApiLookup<TubePort, Void> LOOKUP = BlockApiLookup.get(GoodOldTimes.id("redpower_tube"), TubePort.class, Void.class);
	/** A travelling stack and what goes with it. The receiver owns it after a true {@link #enter}; the caller keeps it after a false one, with whatever the receiver took out of the stack. */
	final class Travel { public ItemStack stack; public int colour; public int power; public int mode; }
	int sides();                       // mask of faces 0-5 on which a tube joins it, closed faces taken out
	int tubeClass();                   // the class, as listed above
	boolean routes();                  // true only for a tube: the search goes on through it
	boolean canEnter(int side, int mode, Travel item);   // side = the face of THIS block the item comes in by; mode 0, 1, 2 or 3 (listed above): a tube says yes only to 0, a machine only to 1 or 2
	boolean enter(int side, int mode, Travel item);
	int weight(int side, int mode);                      // added by a search that comes in by this face in this mode: 0, 1 000 000 for a restriction tube, the stacks waiting in the buffer of a machine asked on its output face in mode 2
	/** A machine in front of face {@code side} asks before it pushes: does a search for a destination, started at the machine, find one through this block? Only a tube says yes; the machine then calls {@code enter(side, 0, item)}. */
	default boolean hasRoute(int side, Travel item) { return false; }
}
