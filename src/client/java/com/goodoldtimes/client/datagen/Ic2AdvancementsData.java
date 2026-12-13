package com.goodoldtimes.client.datagen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import com.goodoldtimes.GoodOldTimes;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricAdvancementProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.advancements.triggers.ImpossibleTrigger;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.advancements.triggers.PlayerTrigger;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/**
 * Data of the IndustrialCraft 2 advancements area: the "IndustrialCraft 2" tab with the
 * advancements of 1.95b ({@code docs/modpack/industrialcraft-2-conquistas.md}).
 */
final class Ic2AdvancementsData {
	/** The tab's root, granted on the first tick so the tab shows from the start. */
	static final String ROOT = "root";
	/** The one criterion of a special advancement, which only the mod's code grants. */
	static final String DONE = "done";
	/** The one criterion of an item-based advancement. */
	static final String HAS = "has";

	/**
	 * One advancement: its id under {@code good-old-times:ic2/}, parent, icon and how it is earned
	 * ({@code special} = hidden challenge granted by code, else having any of {@code items}).
	 */
	record Entry(String name, String parent, String icon, boolean special, List<String> items) {
	}

	/** The 29 advancements, in the order of 1.95b; an item id without namespace is this mod's. */
	static final List<Entry> ENTRIES = List.of(
			item("acquire_resin", ROOT, "sticky_resin"),
			new Entry("mine_ore", ROOT, "minecraft:copper_ore", false,
					List.of("minecraft:copper_ore", "minecraft:deepslate_copper_ore", "minecraft:raw_copper", "tin_ore", "uranium_drop")),
			item("acquire_refined_iron", ROOT, "refined_iron_ingot"),
			item("build_cable", "acquire_refined_iron", "copper_cable"),
			item("build_generator", "build_cable", "ic2_generator"),
			item("build_macerator", "build_generator", "macerator"),
			item("build_elec_furnace", "build_generator", "electric_furnace"),
			item("build_ind_furnace", "build_elec_furnace", "induction_furnace"),
			item("build_compressor", "build_generator", "compressor"),
			item("compress_uranium", "build_compressor", "uranium_ingot"),
			special("die_from_own_nuke", "compress_uranium", "nuke"),
			item("build_extractor", "build_generator", "extractor"),
			item("build_bat_box", "build_generator", "batbox"),
			item("build_drill", "build_bat_box", "mining_drill"),
			item("build_d_drill", "build_drill", "diamond_drill"),
			item("build_chainsaw", "build_bat_box", "chainsaw"),
			special("kill_creeper_chainsaw", "build_chainsaw", "chainsaw"),
			item("build_mfe", "build_bat_box", "mfe"),
			item("build_mass_fab", "build_bat_box", "mass_fabricator"),
			item("acquire_matter", "build_mass_fab", "uu_matter"),
			new Entry("build_q_armor", "acquire_matter", "quantum_chestplate", false,
					List.of("quantum_helmet", "quantum_chestplate", "quantum_leggings", "quantum_boots")),
			special("starve_with_q_helmet", "build_q_armor", "quantum_helmet"),
			item("build_mining_laser", "build_mfe", "mining_laser"),
			special("kill_dragon_mining_laser", "build_mining_laser", "mining_laser"),
			item("build_mfs", "build_mfe", "mfsu"),
			item("build_teleporter", "build_mfs", "teleporter"),
			special("teleport_far_away", "build_teleporter", "teleporter"),
			item("build_terraformer", "build_mfs", "terraformer"),
			special("terraform_end_cultivation", "build_terraformer", "cultivation_blueprint"));

	private Ic2AdvancementsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Advancements::new);
	}

	private static Entry item(String name, String parent, String item) {
		return new Entry(name, parent, item, false, List.of(item));
	}

	private static Entry special(String name, String parent, String icon) {
		return new Entry(name, parent, icon, true, List.of());
	}

	private static Item itemOf(String id) {
		Identifier key = id.contains(":") ? Identifier.parse(id) : GoodOldTimes.id(id);
		return BuiltInRegistries.ITEM.getOptional(key).orElseThrow(() -> new IllegalStateException("no item " + key));
	}

	private static Component title(String name) {
		return Component.translatable("advancements.good-old-times.ic2." + name + ".title");
	}

	private static Component description(String name) {
		return Component.translatable("advancements.good-old-times.ic2." + name + ".description");
	}

	/** Writes the root and the 29 advancements under {@code data/good-old-times/advancement/ic2/}. */
	static final class Advancements extends FabricAdvancementProvider {
		Advancements(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generateAdvancement(HolderLookup.Provider registries, Consumer<AdvancementHolder> writer) {
			HolderGetter<Item> items = registries.lookupOrThrow(Registries.ITEM);
			Map<String, AdvancementHolder> written = new HashMap<>();
			AdvancementHolder root = Advancement.Builder.advancement()
					.rootDisplay(itemOf("machine_block"), title(ROOT), description(ROOT), GoodOldTimes.id("block/machine_block"),
							AdvancementType.TASK, false, false, false)
					.addCriterion("tick", PlayerTrigger.TriggerInstance.tick())
					.build(GoodOldTimes.id("ic2/" + ROOT));
			writer.accept(root);
			written.put(ROOT, root);
			for (Entry entry : ENTRIES) {
				Advancement.Builder builder = Advancement.Builder.advancement()
						.parent(written.get(entry.parent()))
						.display(itemOf(entry.icon()), title(entry.name()), description(entry.name()),
								entry.special() ? AdvancementType.CHALLENGE : AdvancementType.TASK, true, true, entry.special());
				if (entry.special()) {
					builder.addCriterion(DONE, CriteriaTriggers.IMPOSSIBLE.createCriterion(new ImpossibleTrigger.TriggerInstance()));
				} else {
					Item[] wanted = entry.items().stream().map(Ic2AdvancementsData::itemOf).toArray(Item[]::new);
					builder.addCriterion(HAS, InventoryChangeTrigger.TriggerInstance.hasItems(ItemPredicate.Builder.item().of(items, wanted)));
				}
				AdvancementHolder holder = builder.build(GoodOldTimes.id("ic2/" + entry.name()));
				writer.accept(holder);
				written.put(entry.name(), holder);
			}
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 advancements";
		}
	}
}
