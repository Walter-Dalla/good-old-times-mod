package com.goodoldtimes.buildcraft;

import java.util.Objects;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.builders.Blueprint;
import com.goodoldtimes.buildcraft.builders.BlueprintName;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

/**
 * Registration of the blueprints of BuildCraft Builders: the template, the blueprint, the architect table, the builder, the library and the blueprint store. Called from {@link BuildCraft#register()}.
 */
public final class BuildCraftBlueprints {
	/** The template item; blank until the architect table writes it. */
	public static final BlueprintItem TEMPLATE = CoreItems.register("template", properties -> new BlueprintItem(Blueprint.Kind.TEMPLATE, properties),
			new Item.Properties().stacksTo(1));
	/** The blueprint item; blank until the architect table writes it. */
	public static final BlueprintItem BLUEPRINT = CoreItems.register("blueprint", properties -> new BlueprintItem(Blueprint.Kind.BLUEPRINT, properties),
			new Item.Properties().stacksTo(1));

	/** Id of the architect table's block, item, block entity and menu. */
	public static final String ARCHITECT_TABLE_ID = "architect_table";
	/** The architect table: metal, strength 0.5, a pickaxe mines it fastest. */
	public static final ArchitectBlock ARCHITECT_TABLE = CoreBlocks.register(ARCHITECT_TABLE_ID, ArchitectBlock::new,
			BlockBehaviour.Properties.of().strength(0.5F).sound(BlockSoundSets.METAL), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem ARCHITECT_TABLE_ITEM = CoreItems.register(ARCHITECT_TABLE_ID,
			properties -> new BlockItem(ARCHITECT_TABLE, properties), new Item.Properties().useBlockDescriptionPrefix());
	/** The architect table's block entity, {@code good-old-times:architect_table}. */
	public static final BlockEntityType<ArchitectBlockEntity> ARCHITECT_TABLE_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id(ARCHITECT_TABLE_ID),
			FabricBlockEntityTypeBuilder.create(ArchitectBlockEntity::new, ARCHITECT_TABLE).build());
	/** The screen of the architect table, {@code good-old-times:architect_table}; the opening data is the table's position. */
	private static final ExtendedMenuType<ArchitectMenu, BlockPos> ARCHITECT_TABLE_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id(ARCHITECT_TABLE_ID), new ExtendedMenuType<>(ArchitectMenu::client, BlockPos.STREAM_CODEC));

	/** Id of the builder's block, item, block entity and menu. */
	public static final String BUILDER_ID = "builder";
	/** The builder: metal, strength 0.7, a pickaxe mines it fastest. */
	public static final BuilderBlock BUILDER = CoreBlocks.register(BUILDER_ID, BuilderBlock::new,
			BlockBehaviour.Properties.of().strength(0.7F).sound(BlockSoundSets.METAL), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem BUILDER_ITEM = CoreItems.register(BUILDER_ID, properties -> new BlockItem(BUILDER, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The builder's block entity, {@code good-old-times:builder}. */
	public static final BlockEntityType<BuilderBlockEntity> BUILDER_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(BUILDER_ID), FabricBlockEntityTypeBuilder.create(BuilderBlockEntity::new, BUILDER).build());
	/** The screen of the builder, {@code good-old-times:builder}; the opening data is the builder's position. */
	private static final ExtendedMenuType<BuilderMenu, BlockPos> BUILDER_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id(BUILDER_ID), new ExtendedMenuType<>(BuilderMenu::client, BlockPos.STREAM_CODEC));

	/** Id of the blueprint library's block, item, block entity and menu. */
	public static final String BLUEPRINT_LIBRARY_ID = "blueprint_library";
	/** The blueprint library: wood, strength 0.7, an axe mines it fastest. */
	public static final BlueprintLibraryBlock BLUEPRINT_LIBRARY = CoreBlocks.register(BLUEPRINT_LIBRARY_ID, BlueprintLibraryBlock::new,
			BlockBehaviour.Properties.of().strength(0.7F).sound(BlockSoundSets.WOOD), CoreBlocks.Tool.AXE, CoreBlocks.Tier.ANY);
	public static final BlockItem BLUEPRINT_LIBRARY_ITEM = CoreItems.register(BLUEPRINT_LIBRARY_ID,
			properties -> new BlockItem(BLUEPRINT_LIBRARY, properties), new Item.Properties().useBlockDescriptionPrefix());
	/** The blueprint library's block entity, {@code good-old-times:blueprint_library}. */
	public static final BlockEntityType<BlueprintLibraryBlockEntity> BLUEPRINT_LIBRARY_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id(BLUEPRINT_LIBRARY_ID),
			FabricBlockEntityTypeBuilder.create(BlueprintLibraryBlockEntity::new, BLUEPRINT_LIBRARY).build());
	/** The screen of the blueprint library, {@code good-old-times:blueprint_library}; the opening data is the library's position. */
	private static final ExtendedMenuType<BlueprintLibraryMenu, BlockPos> BLUEPRINT_LIBRARY_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id(BLUEPRINT_LIBRARY_ID), new ExtendedMenuType<>(BlueprintLibraryMenu::client, BlockPos.STREAM_CODEC));

	/**
	 * The name typed on the architect table's screen, id {@code good-old-times:blueprint_name},
	 * client to server: the whole text of the field, sent on each change. The server keeps it
	 * through {@link BlueprintName#clean} and only for a player whose open menu is an architect
	 * table's.
	 */
	public record BlueprintNamePayload(String name) implements CustomPacketPayload {
		public static final Type<BlueprintNamePayload> TYPE = new Type<>(GoodOldTimes.id("blueprint_name"));
		/** The longest text the payload carries: room for a kept name with control characters and spaces around it. */
		public static final int MAX_SENT_LENGTH = 4 * BlueprintName.MAX_LENGTH;
		/** A longer text is refused when the packet is read. */
		public static final StreamCodec<ByteBuf, BlueprintNamePayload> CODEC = ByteBufCodecs.stringUtf8(MAX_SENT_LENGTH)
				.map(BlueprintNamePayload::new, BlueprintNamePayload::name);

		public BlueprintNamePayload {
			Objects.requireNonNull(name);
		}

		@Override
		public Type<BlueprintNamePayload> type() {
			return TYPE;
		}
	}

	private BuildCraftBlueprints() {
	}

	/** The menu type of the architect table. */
	public static ExtendedMenuType<ArchitectMenu, BlockPos> architectTableMenu() {
		return ARCHITECT_TABLE_MENU;
	}

	/** The menu type of the builder. */
	public static ExtendedMenuType<BuilderMenu, BlockPos> builderMenu() {
		return BUILDER_MENU;
	}

	/** The menu type of the blueprint library. */
	public static ExtendedMenuType<BlueprintLibraryMenu, BlockPos> blueprintLibraryMenu() {
		return BLUEPRINT_LIBRARY_MENU;
	}

	/** Called once from {@link BuildCraft#register()}. */
	static void register() {
		BlueprintBlockRules.registerVanillaRules();
		BuildCraftBlueprintRules.register();
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_BUILDERS, TEMPLATE, BLUEPRINT);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_BUILDERS, ARCHITECT_TABLE_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_BUILDERS, BUILDER_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_BUILDERS, BLUEPRINT_LIBRARY_ITEM);
		BuildCraftEnergy.MJ.registerForBlockEntity((builder, context) -> builder.mjReceiver(), BUILDER_BLOCK_ENTITY);
		// pipes and hoppers reach the material slots only (the builder's sided slots)
		ItemStorage.SIDED.registerForBlockEntity(ContainerStorage::of, BUILDER_BLOCK_ENTITY);
		PayloadTypeRegistry.clientboundPlay().register(BlueprintLibraryMenu.PagePayload.TYPE, BlueprintLibraryMenu.PagePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(BlueprintNamePayload.TYPE, BlueprintNamePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(BlueprintNamePayload.TYPE,
				(payload, context) -> applyName(context.player(), payload.name()));
	}

	/**
	 * The receiver of {@link BlueprintNamePayload}: the cleaned name goes to the sender's open
	 * architect table; with any other menu open it is ignored. Public for the gametests.
	 */
	public static void applyName(ServerPlayer player, String typed) {
		if (player.containerMenu instanceof ArchitectMenu menu) {
			menu.acceptName(BlueprintName.clean(typed));
		}
	}
}
