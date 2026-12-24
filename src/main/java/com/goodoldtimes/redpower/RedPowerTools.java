package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import java.util.List;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.references.BlockItemIds;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Registration of RedPower 2's tools ({@code docs/modpack/redpower-2-ferramentas.md}): the ruby,
 * emerald and sapphire tools, the sickles and the athame. Called from {@link RedPower#register()}.
 */
public final class RedPowerTools {
	/** Uses of every gem tool: as every number of uses here, 1.2.5's own plus one, because it broke a tool only past it. */
	private static final int GEM_USES = 501;
	/** Digging speed of the gem tools, the diamond's. */
	private static final float GEM_SPEED = 8.0F;

	public static final GemTools RUBY = gemTools("ruby", TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "gems/ruby")));
	/** Of the game's emerald. */
	public static final GemTools EMERALD = gemTools("emerald", ConventionalItemTags.EMERALD_GEMS);
	public static final GemTools SAPPHIRE = gemTools("sapphire", TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "gems/sapphire")));

	public static final SickleItem WOODEN_SICKLE = sickle("wooden_sickle", 60);
	public static final SickleItem STONE_SICKLE = sickle("stone_sickle", 132);
	public static final SickleItem IRON_SICKLE = sickle("iron_sickle", 251);
	public static final SickleItem GOLDEN_SICKLE = sickle("golden_sickle", 33);
	public static final SickleItem DIAMOND_SICKLE = sickle("diamond_sickle", 1562);
	public static final SickleItem RUBY_SICKLE = sickle("ruby_sickle", GEM_USES);
	public static final SickleItem EMERALD_SICKLE = sickle("emerald_sickle", GEM_USES);
	public static final SickleItem SAPPHIRE_SICKLE = sickle("sapphire_sickle", GEM_USES);

	public static final AthameItem ATHAME = CoreItems.register("athame", AthameItem::new, athame());

	/** The enchantment Disjunction, which is data only: more damage to the creatures the athame is made for. */
	public static final ResourceKey<Enchantment> DISJUNCTION = ResourceKey.create(Registries.ENCHANTMENT, GoodOldTimes.id("disjunction"));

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

	/**
	 * 101 uses, enchant value 30, 1 of damage in all at the sword's attack speed. A sword by its tag
	 * only: it digs everything at the hand's speed, cobweb too, which still drops as with a sword;
	 * as with a sword, a hit costs one use and a block broken two.
	 */
	private static Item.Properties athame() {
		return new Item.Properties().durability(101).enchantable(30)
				.attributes(ItemAttributeModifiers.builder()
						.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 0.0, AttributeModifier.Operation.ADD_VALUE),
								EquipmentSlotGroup.MAINHAND)
						.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.4, AttributeModifier.Operation.ADD_VALUE),
								EquipmentSlotGroup.MAINHAND)
						.build())
				.component(DataComponents.WEAPON, new Weapon(1))
				.delayedComponent(DataComponents.TOOL, registries -> new Tool(
						List.of(Tool.Rule.minesAndDrops(HolderSet.direct(registries.getOrThrow(BlockItemIds.COBWEB.block())), 1.0F)), 1.0F, 2, false));
	}

	/** Durability gives it one to a stack; with no enchant value, the table refuses it. */
	private static SickleItem sickle(String path, int uses) {
		return CoreItems.register(path, SickleItem::new, new Item.Properties().durability(uses));
	}

	/** The eight sickles, in creative-tab order. */
	public static List<Item> sickles() {
		return List.of(WOODEN_SICKLE, STONE_SICKLE, IRON_SICKLE, GOLDEN_SICKLE, DIAMOND_SICKLE, RUBY_SICKLE, EMERALD_SICKLE, SAPPHIRE_SICKLE);
	}

	static void register() {
		gemTools().forEach(tools -> CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WORLD, tools.items().toArray(Item[]::new)));
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WORLD, sickles().toArray(Item[]::new));
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WORLD, ATHAME);
	}
}
