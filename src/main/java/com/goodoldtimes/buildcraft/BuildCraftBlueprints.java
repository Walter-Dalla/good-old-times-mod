package com.goodoldtimes.buildcraft;

import com.goodoldtimes.buildcraft.builders.Blueprint;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/**
 * Registration of the blueprints of BuildCraft Builders: the template, the blueprint, the architect table, the builder, the library and the blueprint store. Called from {@link BuildCraft#register()}.
 */
public final class BuildCraftBlueprints {
	/** The template item, id {@code good-old-times:template}; blank until the architect table writes it. */
	public static final BlueprintItem TEMPLATE = CoreItems.register("template", properties -> new BlueprintItem(Blueprint.Kind.TEMPLATE, properties),
			new Item.Properties().stacksTo(1));
	/** The blueprint item, id {@code good-old-times:blueprint}; blank until the architect table writes it. */
	public static final BlueprintItem BLUEPRINT = CoreItems.register("blueprint", properties -> new BlueprintItem(Blueprint.Kind.BLUEPRINT, properties),
			new Item.Properties().stacksTo(1));

	private BuildCraftBlueprints() {
	}

	/** Called once from {@link BuildCraft#register()}. */
	static void register() {
		BlueprintBlockRules.registerVanillaRules();
		CoreCreativeTab.add(TEMPLATE, BLUEPRINT);
	}
}
