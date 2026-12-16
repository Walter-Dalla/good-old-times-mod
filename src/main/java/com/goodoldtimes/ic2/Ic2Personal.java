package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.item.WrenchRule;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of the IndustrialCraft 2 personal blocks; called from {@link Ic2#register()}
 * ({@code docs/modpack/industrialcraft-2-pessoais.md}).
 */
public final class Ic2Personal {
	/** The resistance of the personal blocks to explosions, the same as the unbreakable blocks of the game. */
	public static final float BLAST_RESISTANCE = 6000000.0F;

	/** The personal safe: unbreakable by hand, explosion proof; only the wrench takes it out. */
	public static final PersonalBlock PERSONAL_SAFE = CoreBlocks.register("personal_safe",
			properties -> new PersonalBlock(PersonalSafeBlockEntity::new, WrenchRule.Target.PERSONAL_SAFE, properties),
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.METAL)
					.strength(-1.0F, BLAST_RESISTANCE)
					.sound(BlockSoundSets.METAL),
			CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final BlockItem PERSONAL_SAFE_ITEM = CoreItems.register("personal_safe",
			properties -> new BlockItem(PERSONAL_SAFE, properties), new Item.Properties().useBlockDescriptionPrefix());
	/** The safe's block entity type, id {@code good-old-times:personal_safe}. */
	public static final BlockEntityType<PersonalSafeBlockEntity> PERSONAL_SAFE_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("personal_safe"),
			FabricBlockEntityTypeBuilder.create(PersonalSafeBlockEntity::new, PERSONAL_SAFE).build());

	/** The coin, "Industrial Credit": made of refined iron and back into it, the currency of the trade-o-mat. */
	public static final Item COIN = CoreItems.register("coin", Item::new, new Item.Properties());

	/** The trade-o-mat: a shop without a shopkeeper, as hard to break as the safe; only the owner's wrench takes it out. */
	public static final PersonalBlock TRADE_O_MAT = CoreBlocks.register("trade_o_mat",
			properties -> new PersonalBlock(TradeOMatBlockEntity::new, WrenchRule.Target.TRADE_O_MAT, properties),
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.METAL)
					.strength(-1.0F, BLAST_RESISTANCE)
					.sound(BlockSoundSets.METAL),
			CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final BlockItem TRADE_O_MAT_ITEM = CoreItems.register("trade_o_mat",
			properties -> new BlockItem(TRADE_O_MAT, properties), new Item.Properties().useBlockDescriptionPrefix());
	/** The trade-o-mat's block entity type, id {@code good-old-times:trade_o_mat}. */
	public static final BlockEntityType<TradeOMatBlockEntity> TRADE_O_MAT_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("trade_o_mat"),
			FabricBlockEntityTypeBuilder.create(TradeOMatBlockEntity::new, TRADE_O_MAT).build());
	/** The trade-o-mat's screen, id {@code good-old-times:trade_o_mat}; the opening data says whether it is the owner's shape. */
	public static final ExtendedMenuType<TradeOMatMenu, Boolean> TRADE_O_MAT_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("trade_o_mat"), new ExtendedMenuType<>(TradeOMatMenu::client, ByteBufCodecs.BOOL));

	private Ic2Personal() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, PERSONAL_SAFE_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, TRADE_O_MAT_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, COIN);
	}
}
