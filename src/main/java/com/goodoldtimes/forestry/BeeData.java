package com.goodoldtimes.forestry;

import java.util.List;
import java.util.Optional;

import com.goodoldtimes.forestry.apiculture.Genome;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * What a bee item holds, the component {@code good-old-times:bee}. No Minecraft class here.
 *
 * <p>Saved form: {@code {genome: [26 allele ids], mate: [26 allele ids], health: int, analyzed: bool}},
 * {@code mate} absent when there is none. An unknown allele, a wrong count of them or a negative health is an error.
 *
 * @param mate the drone's genome, on a mated queen only
 * @param health what is left of the life span
 * @param analyzed whether the genes are shown to the player
 */
public record BeeData(Genome genome, Optional<Genome> mate, int health, boolean analyzed) {
	private static final Codec<Genome> GENOME_CODEC = Codec.STRING.listOf().comapFlatMap(BeeData::genome, Genome::asText);
	private static final Codec<Integer> HEALTH_CODEC = Codec.INT.validate(
			health -> health < 0 ? DataResult.error(() -> "Negative health: " + health) : DataResult.success(health));

	public static final Codec<BeeData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			GENOME_CODEC.fieldOf("genome").forGetter(BeeData::genome),
			GENOME_CODEC.optionalFieldOf("mate").forGetter(BeeData::mate),
			HEALTH_CODEC.fieldOf("health").forGetter(BeeData::health),
			Codec.BOOL.fieldOf("analyzed").forGetter(BeeData::analyzed)).apply(instance, BeeData::new));

	/** A new bee of these genes: all of its life ahead, no mate, not analyzed. */
	public static BeeData fresh(Genome genome) {
		return new BeeData(genome, Optional.empty(), genome.lifespan(), false);
	}

	private static DataResult<Genome> genome(List<String> alleles) {
		try {
			return DataResult.success(Genome.fromText(alleles));
		} catch (IllegalArgumentException e) {
			return DataResult.error(e::getMessage);
		}
	}
}
