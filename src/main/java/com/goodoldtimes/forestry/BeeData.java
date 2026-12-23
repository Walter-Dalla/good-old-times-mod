package com.goodoldtimes.forestry;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.goodoldtimes.forestry.apiculture.BeeTables;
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
 * @param health what is left of the life span; it stops at 0, so ageing a dead bee leaves it at 0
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

	public BeeData {
		health = Math.max(0, health);
	}

	/** A new bee of these genes: all of its life ahead, no mate, not analyzed. */
	public static BeeData fresh(Genome genome) {
		return new BeeData(genome, Optional.empty(), genome.lifespan(), false);
	}

	/** The row of the bee's active species: its name, colours, climate and glint. */
	public BeeTables.Species species() {
		return BeeTables.SPECIES.get(genome.species());
	}

	/** Which of the three painted bodies the species shows. */
	public Look look() {
		return Look.of(species().secondaryColour());
	}

	/** The painted bodies the original drew, told apart by the secondary colour of the species. */
	public enum Look {
		PLAIN, LEPORINE, DARK;

		/** A colour without a picture of its own shows the plain one. */
		public static Look of(int secondaryColour) {
			return switch (secondaryColour) {
				case 0x3CD757 -> LEPORINE;
				case 0x260F29 -> DARK;
				default -> PLAIN;
			};
		}

		/** The name in the item models. */
		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	private static DataResult<Genome> genome(List<String> alleles) {
		try {
			return DataResult.success(Genome.fromText(alleles));
		} catch (IllegalArgumentException e) {
			return DataResult.error(e::getMessage);
		}
	}
}
