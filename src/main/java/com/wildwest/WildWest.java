package com.wildwest;

import java.util.function.Function;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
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
	public static Block WORKBENCH;

	@Override
	public void onInitialize() {
		BULLET = item("bullet", Item::new, new Item.Properties());
		// Arguments: shots per load, damage, range in blocks, ticks between shots.
		// Durability is shots + 1, so an empty gun never breaks.
		REVOLVER = item("revolver", p -> new GunItem(p, 6, 6.0F, 40, 8), new Item.Properties().durability(7));
		RIFLE = item("rifle", p -> new GunItem(p, 4, 12.0F, 80, 30), new Item.Properties().durability(5));
		WORKBENCH = block("gunsmith_workbench", WorkbenchBlock::new, BlockBehaviour.Properties.of().strength(2.0F));

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(tab -> {
			tab.accept(REVOLVER);
			tab.accept(RIFLE);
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
