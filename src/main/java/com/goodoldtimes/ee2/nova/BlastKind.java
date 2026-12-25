package com.goodoldtimes.ee2.nova;

/**
 * The numbers that tell one explosion of the walk from the other; the two there are stand in {@link BlastRule}.
 *
 * @param spread a ray starts with the size times 0.7 plus up to this
 * @param step blocks a ray goes at a time
 * @param inPlace a ray loses by the resistance in place, and not by the declared one
 * @param ignored a resistance up to this costs a ray nothing
 * @param added added to every resistance that costs something
 * @param weak a block declared with less than this falls even to a ray that ends in it
 * @param reach entities are reached up to the size times this
 * @param hurts whether it hurts what it pushes
 */
public record BlastKind(float spread, float step, boolean inPlace, float ignored, float added, float weak, float reach, boolean hurts) {
}
