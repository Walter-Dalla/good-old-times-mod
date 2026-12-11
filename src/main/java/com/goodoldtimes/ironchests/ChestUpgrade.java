package com.goodoldtimes.ironchests;

/**
 * The chest upgrades of Iron Chests: each turns one placed chest into the next tier,
 * keeping its contents. Two of them start from the game's own copper chest.
 */
public enum ChestUpgrade {
	IRON_TO_GOLD("iron_to_gold_chest_upgrade", Source.of(ChestVariant.IRON), ChestVariant.GOLD),
	GOLD_TO_DIAMOND("gold_to_diamond_chest_upgrade", Source.of(ChestVariant.GOLD), ChestVariant.DIAMOND),
	COPPER_TO_SILVER("copper_to_silver_chest_upgrade", Source.VANILLA_COPPER, ChestVariant.SILVER),
	SILVER_TO_GOLD("silver_to_gold_chest_upgrade", Source.of(ChestVariant.SILVER), ChestVariant.GOLD),
	COPPER_TO_IRON("copper_to_iron_chest_upgrade", Source.VANILLA_COPPER, ChestVariant.IRON),
	DIAMOND_TO_CRYSTAL("diamond_to_crystal_chest_upgrade", Source.of(ChestVariant.DIAMOND), ChestVariant.CRYSTAL);

	private final String id;
	private final Source source;
	private final ChestVariant target;

	ChestUpgrade(String id, Source source, ChestVariant target) {
		this.id = id;
		this.source = source;
		this.target = target;
	}

	/** Registry path of the upgrade item. */
	public String id() {
		return id;
	}

	public Source source() {
		return source;
	}

	public ChestVariant target() {
		return target;
	}

	/** True when this upgrade starts from the game's copper chest. */
	public boolean fromVanillaCopper() {
		return source == Source.VANILLA_COPPER;
	}

	/** True only for this upgrade's own source. */
	public boolean canUpgrade(Source candidate) {
		return source.equals(candidate);
	}

	/** True only when {@code variant} is this upgrade's own source tier. */
	public boolean canUpgrade(ChestVariant variant) {
		return variant != null && canUpgrade(Source.of(variant));
	}

	/** What an upgrade can be applied to: one of our tiers or the game's copper chest. */
	public sealed interface Source permits Source.Tier, Source.VanillaCopper {
		/** The game's copper chest (27 slots). */
		Source VANILLA_COPPER = VanillaCopper.INSTANCE;

		static Source of(ChestVariant variant) {
			return new Tier(variant);
		}

		int slots();

		record Tier(ChestVariant variant) implements Source {
			public Tier {
				if (variant == null) {
					throw new IllegalArgumentException("variant");
				}
			}

			@Override
			public int slots() {
				return variant.slots();
			}
		}

		enum VanillaCopper implements Source {
			INSTANCE;

			@Override
			public int slots() {
				return 27;
			}
		}
	}
}
