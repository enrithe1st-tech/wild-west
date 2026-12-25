package com.wildwest;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A two-block workbench. RIGHT is false for the blueprint half and true for the vise half. */
public class WorkbenchBlock extends Block {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty RIGHT = BooleanProperty.create("right");
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14, 16);

	public WorkbenchBlock(Properties props) {
		super(props);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(RIGHT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, RIGHT);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	private static BlockPos otherHalf(BlockState state, BlockPos pos) {
		Direction side = state.getValue(FACING).getCounterClockWise();
		return pos.relative(state.getValue(RIGHT) ? side.getOpposite() : side);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
		// Needs a free space to the player's right.
		return context.getLevel().getBlockState(otherHalf(state, context.getClickedPos())).canBeReplaced(context) ? state : null;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		level.setBlock(otherHalf(state, pos), state.setValue(RIGHT, true), 3);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		BlockPos other = otherHalf(state, pos);
		BlockState partner = level.getBlockState(other);
		if (partner.is(this) && partner.getValue(RIGHT) != state.getValue(RIGHT)) level.removeBlock(other, false);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player instanceof ServerPlayer sp) ServerPlayNetworking.send(sp, new Net.OpenBench(pos));
		return InteractionResult.SUCCESS;
	}

	/** Recipes, in the same order as the buttons on the screen. */
	static void craft(ServerLevel level, BlockPos pos, Player player, int recipe) {
		switch (recipe) {
			case 0 -> craft(level, pos, player, new ItemStack(WildWest.BULLET, 8), 1, 0, 1);
			case 1 -> craft(level, pos, player, new ItemStack(WildWest.REVOLVER), 4, 2, 0);
			case 2 -> craft(level, pos, player, new ItemStack(WildWest.RIFLE), 6, 3, 0);
			case 3 -> craft(level, pos, player, new ItemStack(WildWest.SHOTGUN), 5, 4, 0);
			default -> { }
		}
	}

	private static void craft(ServerLevel level, BlockPos pos, Player player, ItemStack result, int iron, int planks, int powder) {
		if (!player.isCreative()) {
			int haveIron = 0, havePlanks = 0, havePowder = 0;
			for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
				ItemStack s = player.getInventory().getItem(i);
				if (s.is(Items.IRON_INGOT)) haveIron += s.getCount();
				else if (s.is(ItemTags.PLANKS)) havePlanks += s.getCount();
				else if (s.is(Items.GUNPOWDER)) havePowder += s.getCount();
			}
			if (haveIron < iron || havePlanks < planks || havePowder < powder) {
				player.sendOverlayMessage(Component.literal("Not enough materials"));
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
