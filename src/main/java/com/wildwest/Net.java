package com.wildwest;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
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

	public record OpenBench(BlockPos pos) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<OpenBench> TYPE = Net.type("open_bench");
		public static final StreamCodec<RegistryFriendlyByteBuf, OpenBench> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, OpenBench::pos, OpenBench::new);
		@Override public CustomPacketPayload.Type<OpenBench> type() { return TYPE; }
	}

	public record Craft(BlockPos pos, int recipe) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Craft> TYPE = Net.type("craft");
		public static final StreamCodec<RegistryFriendlyByteBuf, Craft> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Craft::pos, ByteBufCodecs.INT, Craft::recipe, Craft::new);
		@Override public CustomPacketPayload.Type<Craft> type() { return TYPE; }
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Reload.TYPE, Reload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Craft.TYPE, Craft.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Recoil.TYPE, Recoil.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenBench.TYPE, OpenBench.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(Reload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			ItemStack held = player.getMainHandItem();
			if (held.getItem() instanceof GunItem gun) gun.reload(player.level(), player, held);
		});

		ServerPlayNetworking.registerGlobalReceiver(Craft.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			BlockPos pos = payload.pos();
			// Only craft if the player is really standing at a workbench.
			if (player.blockPosition().distSqr(pos) > 64 || !player.level().getBlockState(pos).is(WildWest.WORKBENCH)) return;
			WorkbenchBlock.craft(player.level(), pos, player, payload.recipe());
		});
	}
}
