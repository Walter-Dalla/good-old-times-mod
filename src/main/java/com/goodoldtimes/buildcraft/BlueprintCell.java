package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.goodoldtimes.GoodOldTimes;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One cell of a blueprint: the block state, the whole data of its block entity (null when the
 * block has none) and the requirements stored at capture (the block's drops; empty when none were
 * stored). A value: never changed after it is built, so a turned blueprint gets new cells.
 *
 * <p>Saved as the block state written by {@link NbtUtils#writeBlockState}, the block entity data
 * and the stacks; a block id unknown on load reads as air, which the store turns into nothing,
 * and a stored stack that no longer reads (an unknown item id) is dropped, so one stale id never
 * loses the rest of the saved data.
 */
public final class BlueprintCell {
	private static final Codec<BlockState> STATE_CODEC = CompoundTag.CODEC.xmap(
			tag -> NbtUtils.readBlockState(BuiltInRegistries.BLOCK, tag), NbtUtils::writeBlockState);

	/** The saved form of a cell. */
	public static final Codec<BlueprintCell> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			STATE_CODEC.fieldOf("state").forGetter(BlueprintCell::state),
			CompoundTag.CODEC.optionalFieldOf("block_entity").forGetter(cell -> Optional.ofNullable(cell.blockEntityData)),
			lenientList(ItemStack.CODEC, null).optionalFieldOf("requirements", List.of()).forGetter(BlueprintCell::requirements))
			.apply(instance, (state, data, requirements) -> new BlueprintCell(state, data.orElse(null), requirements)));

	/**
	 * A list whose elements are read one by one: an element that does not read is replaced by
	 * {@code fallback}, or dropped when the fallback is null, and a warning is logged. Written as
	 * a plain list.
	 */
	static <E> Codec<List<E>> lenientList(Codec<E> element, E fallback) {
		Codec<List<E>> plain = element.listOf();
		return new Codec<>() {
			@Override
			public <T> DataResult<Pair<List<E>, T>> decode(DynamicOps<T> ops, T input) {
				return ops.getList(input).map(list -> {
					List<E> read = new ArrayList<>();
					list.accept(value -> {
						DataResult<E> result = element.parse(ops, value);
						Optional<E> ok = result.result();
						if (ok.isPresent()) {
							read.add(ok.get());
						} else {
							GoodOldTimes.LOGGER.warn("Blueprint data: {} element skipped: {}", fallback == null ? "dropped" : "replaced",
									result.error().map(error -> error.message()).orElse("?"));
							if (fallback != null) {
								read.add(fallback);
							}
						}
					});
					return Pair.of(read, ops.empty());
				});
			}

			@Override
			public <T> DataResult<T> encode(List<E> input, DynamicOps<T> ops, T prefix) {
				return plain.encode(input, ops, prefix);
			}
		};
	}

	private final BlockState state;
	private final CompoundTag blockEntityData;
	private final List<ItemStack> requirements;

	public BlueprintCell(BlockState state, CompoundTag blockEntityData, List<ItemStack> requirements) {
		this.state = Objects.requireNonNull(state);
		this.blockEntityData = blockEntityData == null ? null : blockEntityData.copy();
		this.requirements = requirements.stream().map(ItemStack::copy).toList();
	}

	/** A cell of a state alone: no block entity data, no stored requirements. */
	public static BlueprintCell of(BlockState state) {
		return new BlueprintCell(state, null, List.of());
	}

	public BlockState state() {
		return state;
	}

	/** A copy of the block entity data, or null when the cell has none. */
	public CompoundTag blockEntityData() {
		return blockEntityData == null ? null : blockEntityData.copy();
	}

	public boolean hasBlockEntityData() {
		return blockEntityData != null;
	}

	/** Copies of the stored requirements, in capture order. */
	public List<ItemStack> requirements() {
		return requirements.stream().map(ItemStack::copy).toList();
	}

	/** The same cell with another state (the data and the requirements kept). */
	public BlueprintCell withState(BlockState newState) {
		return new BlueprintCell(newState, blockEntityData, requirements);
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof BlueprintCell other && state == other.state
				&& Objects.equals(blockEntityData, other.blockEntityData)
				&& ItemStack.listMatches(requirements, other.requirements);
	}

	@Override
	public int hashCode() {
		return Objects.hash(state, blockEntityData, requirements.size());
	}

	@Override
	public String toString() {
		return "BlueprintCell[" + state + (blockEntityData != null ? ", " + blockEntityData : "") + ", " + requirements + "]";
	}
}
