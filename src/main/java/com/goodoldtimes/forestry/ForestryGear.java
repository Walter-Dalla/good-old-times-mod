package com.goodoldtimes.forestry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreEvents;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.forestry.storage.InfuserRule;
import com.mojang.serialization.MapCodec;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Registration of Forestry's gear ({@code docs/modpack/forestry-equipamento.md}): the bronze tools, what is left
 * of them and their kits, the food and the infuser. The creative tab lists the items in this order.
 */
public final class ForestryGear {
	/** The antidote of a curative mead, {@code good-old-times:antidote}: its chance to work, in percent. Saved and sent. */
	public static final DataComponentType<Integer> ANTIDOTE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("antidote"), DataComponentType.<Integer>builder()
					.persistent(ExtraCodecs.POSITIVE_INT)
					.networkSynchronized(ByteBufCodecs.VAR_INT)
					.build());
	/** What a curative mead does when drunk, {@code good-old-times:antidote}. */
	private static final ConsumeEffect.Type<AntidoteEffect> ANTIDOTE_EFFECT = Registry.register(BuiltInRegistries.CONSUME_EFFECT_TYPE,
			GoodOldTimes.id("antidote"), new ConsumeEffect.Type<>(MapCodec.unit(AntidoteEffect.INSTANCE), StreamCodec.unit(AntidoteEffect.INSTANCE)));
	/** The antidote of a mead that did not come out of an infuser: the one of the common pollen. */
	private static final int DEFAULT_ANTIDOTE = 100;

	private static final int TOOL_USES = 200;
	private static final float TOOL_SPEED = 6.0F;

	/** Harvests as a diamond pickaxe; obsidian and redstone ore it digs no faster than the hand. */
	public static final Item FORESTRY_BRONZE_PICKAXE = CoreItems.register("forestry_bronze_pickaxe", BronzeTool::new, new Item.Properties().durability(TOOL_USES)
			.delayedComponent(DataComponents.TOOL, registries -> tool(registries, BlockTags.MINEABLE_WITH_PICKAXE,
					Tool.Rule.overrideSpeed(HolderSet.direct(Block::builtInRegistryHolder, Blocks.OBSIDIAN, Blocks.REDSTONE_ORE,
							Blocks.DEEPSLATE_REDSTONE_ORE), 1.0F))));
	public static final Item FORESTRY_BRONZE_SHOVEL = CoreItems.register("forestry_bronze_shovel", BronzeTool::new, new Item.Properties().durability(TOOL_USES)
			.delayedComponent(DataComponents.TOOL, registries -> tool(registries, BlockTags.MINEABLE_WITH_SHOVEL))
			.delayedHolderComponent(DataComponents.BLOCK_TRANSFORMER, BlockTransformers.SHOVEL));
	public static final Item BROKEN_BRONZE_PICKAXE = CoreItems.register("broken_bronze_pickaxe", Item::new, new Item.Properties());
	public static final Item BROKEN_BRONZE_SHOVEL = CoreItems.register("broken_bronze_shovel", Item::new, new Item.Properties());
	public static final KitItem PICKAXE_KIT = CoreItems.register("pickaxe_kit", properties -> new KitItem(properties, FORESTRY_BRONZE_PICKAXE), new Item.Properties());
	public static final KitItem SHOVEL_KIT = CoreItems.register("shovel_kit", properties -> new KitItem(properties, FORESTRY_BRONZE_SHOVEL), new Item.Properties());
	public static final Item CARTON = CoreItems.register("carton", Item::new, new Item.Properties());
	public static final Item HONEYED_SLICE = CoreItems.register("honeyed_slice", Item::new, new Item.Properties().food(food(10, 0.6F).build()));
	public static final Item HONEY_POT = CoreItems.register("honey_pot", Item::new,
			new Item.Properties().food(food(2, 0.2F).build(), Consumables.DEFAULT_DRINK));
	/**
	 * Drunk at any time, it regenerates for 40 seconds. The original gave level I, which healed every 25 ticks; today
	 * that is level II.
	 */
	public static final Item AMBROSIA = CoreItems.register("ambrosia", Item::new, new Item.Properties()
			.food(food(8, 0.6F).alwaysEdible().build(), Consumables.defaultDrink()
					.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.REGENERATION, 800, 1))).build())
			.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));
	public static final Item SHORT_MEAD = CoreItems.register("short_mead", Mead::new, mead());
	public static final Item CURATIVE_MEAD = CoreItems.register("curative_mead", Mead::new,
			mead(AntidoteEffect.INSTANCE).component(ANTIDOTE, DEFAULT_ANTIDOTE));
	public static final Item INFUSER = CoreItems.register("infuser", Infuser::new, new Item.Properties().stacksTo(1));
	/** The screen of the infuser, {@code good-old-times:infuser}. */
	public static final MenuType<InfuserMenu> INFUSER_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id("infuser"),
			new MenuType<>(InfuserMenu::client, FeatureFlags.VANILLA_SET));

	/** What a tool leaves when it breaks. */
	private static final Map<Item, Item> REMAINS = Map.of(FORESTRY_BRONZE_PICKAXE, BROKEN_BRONZE_PICKAXE,
			FORESTRY_BRONZE_SHOVEL, BROKEN_BRONZE_SHOVEL);

	private ForestryGear() {
	}

	/** Hunger points and the saturation modifier, which the game multiplies by twice the points, as 1.2.5 did. */
	private static FoodProperties.Builder food(int nutrition, float saturationModifier) {
		return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturationModifier);
	}

	/** A mead, one to a stack, drunk at any time: one time in five it gives 500 ticks of nausea, and only then acts {@code after}. */
	private static Item.Properties mead(ConsumeEffect... after) {
		Consumable.Builder drink = Consumables.defaultDrink()
				.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.NAUSEA, 500, 0), 0.2F));
		for (ConsumeEffect effect : after) {
			drink.onConsume(effect);
		}
		return new Item.Properties().stacksTo(1).food(food(1, 0.2F).alwaysEdible().build(), drink.build());
	}

	/** Fast on {@code mineable} but for {@code exceptions}, with the diamond level. The wear is {@link BronzeTool}'s. */
	private static Tool tool(HolderLookup.Provider registries, TagKey<Block> mineable, Tool.Rule... exceptions) {
		List<Tool.Rule> rules = new ArrayList<>();
		rules.add(Tool.Rule.deniesDrops(registries.getOrThrow(BlockTags.INCORRECT_FOR_DIAMOND_TOOL)));
		rules.addAll(List.of(exceptions));
		rules.add(Tool.Rule.minesAndDrops(registries.getOrThrow(mineable), TOOL_SPEED));
		return new Tool(rules, 1.0F, 0, true);
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, FORESTRY_BRONZE_PICKAXE, FORESTRY_BRONZE_SHOVEL, BROKEN_BRONZE_PICKAXE,
				BROKEN_BRONZE_SHOVEL, PICKAXE_KIT, SHOVEL_KIT, CARTON, HONEYED_SLICE, HONEY_POT, AMBROSIA,
				SHORT_MEAD, CURATIVE_MEAD, INFUSER);
		CoreEvents.ITEM_BROKEN.register((holder, brokenCopy, slot) -> {
			Item remains = REMAINS.get(brokenCopy.getItem());
			if (remains != null && holder instanceof Player && holder.level() instanceof ServerLevel level) {
				KitItem.dropAt(level, holder, new ItemStack(remains));
			}
		});
	}

	/** Wears one use on every block it breaks, also on those that break at once, which the game's tools are spared; none on a hit. */
	private static final class BronzeTool extends Item {
		private BronzeTool(Properties properties) {
			super(properties);
		}

		@Override
		public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
			stack.hurtAndBreak(1, miner, EquipmentSlot.MAINHAND);
			return true;
		}
	}

	/** A mead: its tooltip says what it does. */
	private static final class Mead extends Item {
		private static final String LANG = "mead.good-old-times.";

		private Mead(Properties properties) {
			super(properties);
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
			lines.accept(Component.translatable(LANG + "alcohol").withStyle(ChatFormatting.GRAY));
			Integer antidote = stack.get(ANTIDOTE);
			if (antidote != null) {
				lines.accept(Component.translatable(LANG + "antidote", Math.min(antidote, 100)).withStyle(ChatFormatting.GRAY));
			}
		}
	}

	/** Takes every effect away, good ones too, when the mead's {@link #ANTIDOTE} works. */
	private record AntidoteEffect() implements ConsumeEffect {
		private static final AntidoteEffect INSTANCE = new AntidoteEffect();

		@Override
		public Type<AntidoteEffect> getType() {
			return ANTIDOTE_EFFECT;
		}

		@Override
		public boolean apply(Level level, ItemStack stack, LivingEntity drinker) {
			return InfuserRule.cures(stack.getOrDefault(ANTIDOTE, 0), drinker.getRandom().nextFloat()) && drinker.removeAllEffects();
		}
	}

	/** The infuser: used in the hand, opens its screen. */
	private static final class Infuser extends Item {
		private Infuser(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (!level.isClientSide()) {
				player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> InfuserMenu.server(containerId, inventory),
						player.getItemInHand(hand).getHoverName()));
			}
			return InteractionResult.SUCCESS;
		}
	}
}
