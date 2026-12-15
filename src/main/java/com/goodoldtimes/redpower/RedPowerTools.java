package com.goodoldtimes.redpower;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import java.util.List;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

/**
 * Registration of RedPower 2's tools ({@code docs/modpack/redpower-2-ferramentas.md}): the ruby,
 * emerald and sapphire tools. Called from {@link RedPower#register()}.
 */
public final class RedPowerTools {
	/** Uses of every gem tool. */
	private static final int GEM_USES = 500;
	/** Digging speed of the gem tools, the diamond's. */
	private static final float GEM_SPEED = 8.0F;

	public static final GemTools RUBY = gemTools("ruby", TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "gems/ruby")));
	/** Of the game's emerald. */
	public static final GemTools EMERALD = gemTools("emerald", ConventionalItemTags.EMERALD_GEMS);
	public static final GemTools SAPPHIRE = gemTools("sapphire", TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "gems/sapphire")));

	private RedPowerTools() {
	}

	/** The five tools of one gem; {@code gem} is the item tag that makes and repairs them. */
	public record GemTools(TagKey<Item> gem, Item pickaxe, Item axe, Item shovel, Item sword, Item hoe) {
		/** The five, in creative-tab order. */
		public List<Item> items() {
			return List.of(pickaxe, axe, shovel, sword, hoe);
		}
	}

	/**
	 * Iron's mining level. The damage in all is 1 + the material's bonus + the number given: 1.2.5's
	 * 2, 3, 1, 7 and 1, at the attack speed of the game's wooden tool of each type.
	 */
	private static GemTools gemTools(String name, TagKey<Item> gem) {
		ToolMaterial tools = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, GEM_USES, GEM_SPEED, 0.0F, 15, gem);
		ToolMaterial blade = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, GEM_USES, GEM_SPEED, 3.0F, 10, gem);
		return new GemTools(gem,
				CoreItems.register(name + "_pickaxe", Item::new, new Item.Properties().pickaxe(tools, 1.0F, -2.8F)),
				CoreItems.register(name + "_axe", Item::new, new Item.Properties().axe(tools, 2.0F, -3.2F)),
				CoreItems.register(name + "_shovel", Item::new, new Item.Properties().shovel(tools, 0.0F, -3.0F)),
				CoreItems.register(name + "_sword", Item::new, new Item.Properties().sword(blade, 3.0F, -2.4F)),
				CoreItems.register(name + "_hoe", Item::new, new Item.Properties().hoe(tools, 0.0F, -3.0F)));
	}

	/** The tools of the three gems, in creative-tab order. */
	public static List<GemTools> gemTools() {
		return List.of(RUBY, EMERALD, SAPPHIRE);
	}

	static void register() {
		gemTools().forEach(tools -> CoreCreativeTab.add(tools.items().toArray(Item[]::new)));
	}
}
