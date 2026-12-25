package com.wildwest;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class Net {
	private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
		return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("wildwest", name));
	}

	public record Reload() implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Reload> TYPE = Net.type("reload");
		public static final StreamCodec<RegistryFriendlyByteBuf, Reload> CODEC = StreamCodec.unit(new Reload());
		@Override public CustomPacketPayload.Type<Reload> type() { return TYPE; }
	}

	public record Recoil(float kick) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Recoil> TYPE = Net.type("recoil");
		public static final StreamCodec<RegistryFriendlyByteBuf, Recoil> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Recoil::kick, Recoil::new);
		@Override public CustomPacketPayload.Type<Recoil> type() { return TYPE; }
	}

	public record Shoot() implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Shoot> TYPE = Net.type("shoot");
		public static final StreamCodec<RegistryFriendlyByteBuf, Shoot> CODEC = StreamCodec.unit(new Shoot());
		@Override public CustomPacketPayload.Type<Shoot> type() { return TYPE; }
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Reload.TYPE, Reload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Shoot.TYPE, Shoot.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Recoil.TYPE, Recoil.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(Reload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			ItemStack held = player.getMainHandItem();
			if (held.getItem() instanceof GunItem gun) gun.reload(player.level(), player, held);
		});

		ServerPlayNetworking.registerGlobalReceiver(Shoot.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			ItemStack held = player.getMainHandItem();
			if (!player.isSpectator() && held.getItem() instanceof GunItem gun) gun.fire(player.level(), player, held);
		});
	}
}
