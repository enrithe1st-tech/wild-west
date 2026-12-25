package com.wildwest;

import java.util.function.Function;

import com.mojang.serialization.Codec;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class WildWest implements ModInitializer {
	public static Item BULLET;
	public static Item REVOLVER;
	public static Item RIFLE;
	public static Item SHOTGUN;
	public static Block WORKBENCH;
	/** Shots fired since the last reload. Kept apart from durability, which is wear. */
	public static DataComponentType<Integer> SHOTS_FIRED;

	@Override
	public void onInitialize() {
		SHOTS_FIRED = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("shots_fired"),
				DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());
		BULLET = item("bullet", Item::new, new Item.Properties());
		// Arguments: shots, damage per pellet, range, ticks between shots, pellets, spread, recoil.
		// Durability is how many shots the gun survives.
		REVOLVER = item("revolver", p -> new GunItem(p, 6, 6.0F, 40, 8, 1, 0.02F, 2.5F), new Item.Properties().durability(600));
		RIFLE = item("rifle", p -> new GunItem(p, 4, 12.0F, 80, 30, 1, 0.006F, 5.0F), new Item.Properties().durability(300));
		SHOTGUN = item("shotgun", p -> new GunItem(p, 2, 2.5F, 20, 20, 8, 0.11F, 7.0F), new Item.Properties().durability(200));
		WORKBENCH = block("gunsmith_workbench", WorkbenchBlock::new, BlockBehaviour.Properties.of().strength(2.0F).noOcclusion());

		Net.register();

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(tab -> {
			tab.accept(REVOLVER);
			tab.accept(RIFLE);
			tab.accept(SHOTGUN);
			tab.accept(BULLET);
			tab.accept(WORKBENCH.asItem());
		});
	}

	private static Identifier id(String name) {
		return Identifier.fromNamespaceAndPath("wildwest", name);
	}

	private static Item item(String name, Function<Item.Properties, Item> factory, Item.Properties props) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(props.setId(key)));
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
		BlockItemId key = BlockItemId.create(id(name), id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key.block(), factory.apply(props.setId(key.block())));
		Registry.register(BuiltInRegistries.ITEM, key.item(),
				new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(key.item())));
		return block;
	}
}
