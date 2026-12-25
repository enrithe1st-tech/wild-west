package com.wildwest.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.wildwest.GunItem;
import com.wildwest.Net;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class WildWestClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("wildwest", "main"));
		KeyMapping reload = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.wildwest.reload", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (reload.consumeClick()) {
				if (client.player != null) ClientPlayNetworking.send(new Net.Reload());
			}
		});

		// Recoil: nudge the view upward.
		ClientPlayNetworking.registerGlobalReceiver(Net.Recoil.TYPE, (payload, context) -> {
			var player = context.client().player;
			if (player != null) player.setXRot(Math.max(-90.0F, player.getXRot() - payload.kick()));
		});

		// Left click fires instead of punching or mining.
		ClientPreAttackCallback.EVENT.register((client, player, clickCount) -> {
			if (!(player.getMainHandItem().getItem() instanceof GunItem)) return false;
			if (clickCount != 0) ClientPlayNetworking.send(new Net.Shoot());
			return true;
		});
	}
}
