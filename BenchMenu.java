package com.wildwest;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A 3x3 grid with the gunsmith's own recipes, so they work nowhere else.
 * It has the same slots as a crafting table, so the game shows that screen.
 */
public class BenchMenu extends AbstractContainerMenu {
	private final ContainerLevelAccess access;
	private final SimpleContainer result = new SimpleContainer(1);
	private final SimpleContainer grid = new SimpleContainer(9) {
		@Override
		public void setChanged() {
			super.setChanged();
			updateResult();
		}
	};

	public BenchMenu(int id, Inventory inventory, ContainerLevelAccess access) {
		super(MenuType.CRAFTING, id);
		this.access = access;
		addSlot(new Slot(result, 0, 124, 35) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return false;
			}

			@Override
			public void onTake(Player player, ItemStack stack) {
				for (int i = 0; i < 9; i++) {
					if (!grid.getItem(i).isEmpty()) grid.removeItem(i, 1);
				}
				super.onTake(player, stack);
			}
		});
		for (int i = 0; i < 9; i++) addSlot(new Slot(grid, i, 30 + (i % 3) * 18, 17 + (i / 3) * 18));
		addStandardInventorySlots(inventory, 8, 84);
	}

	private void updateResult() {
		StringBuilder cells = new StringBuilder();
		for (int i = 0; i < 9; i++) cells.append(letter(grid.getItem(i)));
		result.setItem(0, switch (shift(cells.toString())) {
			case "I__G_____" -> new ItemStack(WildWest.BULLET, 8);
			case "III_IP__P" -> gun(WildWest.REVOLVER);
			case "IIIIIIPPP" -> gun(WildWest.RIFLE);
			case "IIIIIPPPP" -> gun(WildWest.SHOTGUN);
			default -> ItemStack.EMPTY;
		});
	}

	private static ItemStack gun(Item item) {
		return new ItemStack(item);
	}

	private static char letter(ItemStack stack) {
		if (stack.isEmpty()) return '_';
		if (stack.is(Items.IRON_INGOT)) return 'I';
		if (stack.is(ItemTags.PLANKS)) return 'P';
		if (stack.is(Items.GUNPOWDER)) return 'G';
		return '?';
	}

	/** Slides a pattern to the top left, so small recipes work anywhere in the grid. */
	private static String shift(String cells) {
		if (cells.equals("_________")) return cells;
		while (cells.startsWith("___")) cells = cells.substring(3) + "___";
		while (cells.charAt(0) == '_' && cells.charAt(3) == '_' && cells.charAt(6) == '_') {
			cells = cells.substring(1, 3) + "_" + cells.substring(4, 6) + "_" + cells.substring(7) + "_";
		}
		return cells;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		ItemStack copy = stack.copy();

		if (index == 0) {
			if (!moveItemStackTo(stack, 10, 46, true)) return ItemStack.EMPTY;
			if (!stack.isEmpty()) player.drop(stack.copy(), false);
			slot.set(ItemStack.EMPTY);
			slot.onTake(player, copy);
			return copy;
		}
		boolean moved = index < 10 ? moveItemStackTo(stack, 10, 46, false) : moveItemStackTo(stack, 1, 10, false);
		if (!moved) return ItemStack.EMPTY;
		if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
		else slot.setChanged();
		return copy;
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
		return slot.container != result && super.canTakeItemForPickAll(stack, slot);
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		access.execute((level, pos) -> clearContainer(player, grid));
	}

	@Override
	public boolean stillValid(Player player) {
		return access.evaluate((level, pos) -> level.getBlockState(pos).is(WildWest.WORKBENCH)
				&& player.blockPosition().distSqr(pos) <= 64, true);
	}
}
