package com.goodoldtimes.buildcraft;

import java.util.Objects;
import java.util.function.BiConsumer;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.builders.Blueprint;
import com.goodoldtimes.buildcraft.builders.BlueprintName;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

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

	/**
	 * The name typed on the architect table's screen, id {@code good-old-times:blueprint_name},
	 * client to server: the whole text of the field, sent on each change. The server keeps it
	 * through {@link BlueprintName#clean} and only for a player whose open menu is an architect
	 * table's.
	 */
	public record BlueprintNamePayload(String name) implements CustomPacketPayload {
		public static final Type<BlueprintNamePayload> TYPE = new Type<>(GoodOldTimes.id("blueprint_name"));
		public static final StreamCodec<ByteBuf, BlueprintNamePayload> CODEC = ByteBufCodecs.STRING_UTF8.map(BlueprintNamePayload::new,
				BlueprintNamePayload::name);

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

	/** Called once from {@link BuildCraft#register()}. */
	static void register() {
		BlueprintBlockRules.registerVanillaRules();
		CoreCreativeTab.add(TEMPLATE, BLUEPRINT);
		PayloadTypeRegistry.serverboundPlay().register(BlueprintNamePayload.TYPE, BlueprintNamePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(BlueprintNamePayload.TYPE,
				(payload, context) -> applyName(context.player(), payload.name()));
	}

	/** The receiver of {@link BlueprintNamePayload}: the cleaned name goes to the sender's open architect table. */
	static void applyName(ServerPlayer player, String typed) {
		nameTarget.accept(player, BlueprintName.clean(typed));
	}

	/** Where a cleaned name goes; nowhere until the architect table's menu exists. */
	static BiConsumer<ServerPlayer, String> nameTarget = (player, name) -> {
	};
}
