package com.wildwest.client;

import com.wildwest.Net;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public class BenchScreen extends Screen {
	private static final String[] LABELS = {
			"8 Bullets  (1 iron, 1 gunpowder)",
			"Revolver  (4 iron, 2 planks)",
			"Rifle  (6 iron, 3 planks)",
			"Shotgun  (5 iron, 4 planks)"
	};
	private final BlockPos pos;

	public BenchScreen(BlockPos pos) {
		super(Component.literal("Gunsmith Workbench"));
		this.pos = pos;
	}

	@Override
	protected void init() {
		for (int i = 0; i < LABELS.length; i++) {
			int recipe = i;
			addRenderableWidget(Button.builder(Component.literal(LABELS[i]), b -> ClientPlayNetworking.send(new Net.Craft(pos, recipe)))
					.bounds(width / 2 - 110, height / 2 - 45 + i * 24, 220, 20).build());
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		graphics.text(font, title, width / 2 - font.width(title) / 2, height / 2 - 65, 0xFFFFFFFF, true);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
