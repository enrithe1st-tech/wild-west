package com.wildwest;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** What you hold when you right-click decides what gets made. */
public class WorkbenchBlock extends Block {
	public WorkbenchBlock(Properties props) {
		super(props);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		boolean powder = held.is(Items.GUNPOWDER);
		boolean iron = held.is(Items.IRON_INGOT);
		boolean wood = held.is(ItemTags.PLANKS);
		if (!powder && !iron && !wood) return InteractionResult.TRY_WITH_EMPTY_HAND;
		if (level.isClientSide()) return InteractionResult.SUCCESS;

		if (powder) {
			craft(level, pos, player, new ItemStack(WildWest.BULLET, 8), 1, 0, 1, "1 iron ingot and 1 gunpowder");
		} else if (iron) {
			craft(level, pos, player, new ItemStack(WildWest.REVOLVER), 4, 2, 0, "4 iron ingots and 2 planks");
		} else {
			craft(level, pos, player, new ItemStack(WildWest.RIFLE), 6, 3, 0, "6 iron ingots and 3 planks");
		}
		return InteractionResult.SUCCESS;
	}

	private void craft(Level level, BlockPos pos, Player player, ItemStack result, int iron, int planks, int powder, String needs) {
		if (!player.isCreative()) {
			int haveIron = 0, havePlanks = 0, havePowder = 0;
			for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
				ItemStack s = player.getInventory().getItem(i);
				if (s.is(Items.IRON_INGOT)) haveIron += s.getCount();
				else if (s.is(ItemTags.PLANKS)) havePlanks += s.getCount();
				else if (s.is(Items.GUNPOWDER)) havePowder += s.getCount();
			}
			if (haveIron < iron || havePlanks < planks || havePowder < powder) {
				player.sendOverlayMessage(Component.literal("You need " + needs));
				return;
			}
			for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
				ItemStack s = player.getInventory().getItem(i);
				int take = 0;
				if (s.is(Items.IRON_INGOT)) { take = Math.min(iron, s.getCount()); iron -= take; }
				else if (s.is(ItemTags.PLANKS)) { take = Math.min(planks, s.getCount()); planks -= take; }
				else if (s.is(Items.GUNPOWDER)) { take = Math.min(powder, s.getCount()); powder -= take; }
				s.shrink(take);
			}
		}
		Block.popResource(level, pos.above(), result);
		level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6F, 1.2F);
	}
}
