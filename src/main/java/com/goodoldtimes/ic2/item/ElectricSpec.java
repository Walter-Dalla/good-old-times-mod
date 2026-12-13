package com.goodoldtimes.ic2.item;

/**
 * The four numbers of an electric item ({@code docs/modpack/industrialcraft-2-itens.md}).
 *
 * @param maxCharge      the most EU the item holds
 * @param transferLimit  the most EU one charge or discharge moves, unless the caller ignores it
 * @param tier           the item's voltage tier (1 low, 2 medium, 3 high); a source of a lower tier moves nothing
 * @param providesEnergy whether machines, storage blocks and worn pieces may take energy out of it
 */
public record ElectricSpec(int maxCharge, int transferLimit, int tier, boolean providesEnergy) {
}
