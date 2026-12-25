package com.wildwest;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A gun that hits instantly. The item's damage value counts the shots fired. */
public class GunItem extends Item {
	private final int capacity;
	private final float damage;
	private final int range;
	private final int delay;

	public GunItem(Properties props, int capacity, float damage, int range, int delay) {
		super(props);
		this.capacity = capacity;
		this.damage = damage;
		this.range = range;
		this.delay = delay;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack gun = player.getItemInHand(hand);
		if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;

		int fired = gun.getDamageValue();
		// Reload when empty, or when sneaking with a part-used gun.
		if (fired >= capacity || (player.isShiftKeyDown() && fired > 0)) {
			reload(server, player, gun);
		} else {
			shoot(server, player);
			if (!player.isCreative()) gun.setDamageValue(fired + 1);
			player.getCooldowns().addCooldown(gun, delay);
		}
		return InteractionResult.SUCCESS;
	}

	private void reload(ServerLevel level, Player player, ItemStack gun) {
		int needed = gun.getDamageValue();
		int loaded = 0;
		for (int i = 0; i < player.getInventory().getContainerSize() && loaded < needed; i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (!stack.is(WildWest.BULLET)) continue;
			int take = Math.min(needed - loaded, stack.getCount());
			stack.shrink(take);
			loaded += take;
		}
		if (loaded == 0) {
			player.sendOverlayMessage(Component.literal("Out of bullets!"));
			return;
		}
		gun.setDamageValue(needed - loaded);
		player.getCooldowns().addCooldown(gun, 30);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 1.0F, 0.8F);
	}

	private void shoot(ServerLevel level, Player player) {
		Vec3 start = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Vec3 end = start.add(look.scale(range));

		// Walls stop bullets.
		HitResult wall = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();

		// Find the closest living thing on the line.
		LivingEntity target = null;
		double best = start.distanceToSqr(end);
		for (Entity entity : level.getEntities(player, new AABB(start, end).inflate(1.0), e -> e instanceof LivingEntity && e.isAlive())) {
			Vec3 hit = entity.getBoundingBox().inflate(0.2).clip(start, end).orElse(null);
			if (hit != null && start.distanceToSqr(hit) < best) {
				best = start.distanceToSqr(hit);
				target = (LivingEntity) entity;
			}
		}
		if (target != null) target.hurtServer(level, level.damageSources().playerAttack(player), damage);

		Vec3 muzzle = start.add(look.scale(1.2));
		level.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y - 0.2, muzzle.z, 8, 0.05, 0.05, 0.05, 0.02);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1.5F, 0.7F);
	}
}
