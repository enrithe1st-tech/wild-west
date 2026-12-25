package com.wildwest;

import java.util.HashMap;
import java.util.Map;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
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

/** A gun that hits instantly. Durability is wear; ammo is tracked separately. */
public class GunItem extends Item {
	private final int capacity;
	private final float damage;
	private final int range;
	private final int delay;
	private final int pellets;
	private final float spread;
	private final float recoil;

	public GunItem(Properties props, int capacity, float damage, int range, int delay, int pellets, float spread, float recoil) {
		super(props);
		this.capacity = capacity;
		this.damage = damage;
		this.range = range;
		this.delay = delay;
		this.pellets = pellets;
		this.spread = spread;
		this.recoil = recoil;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		player.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity user) {
		return 72000;
	}

	// Stops the gun dipping every time the ammo count changes.
	@Override
	public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
		return false;
	}

	void fire(ServerLevel level, ServerPlayer player, ItemStack gun) {
		if (player.getCooldowns().isOnCooldown(gun)) return;
		int fired = gun.getOrDefault(WildWest.SHOTS_FIRED, 0);
		if (fired >= capacity) {
			reload(level, player, gun);
			return;
		}
		shoot(level, player);
		if (!player.isCreative()) {
			gun.set(WildWest.SHOTS_FIRED, fired + 1);
			player.sendOverlayMessage(Component.literal("Ammo " + (capacity - fired - 1) + "/" + capacity));
		}
		player.getCooldowns().addCooldown(gun, delay);
		ServerPlayNetworking.send(player, new Net.Recoil(player.isUsingItem() ? recoil * 0.6F : recoil));
		// Wear. This can break the gun, so it comes last.
		gun.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
	}

	void reload(ServerLevel level, Player player, ItemStack gun) {
		if (player.getCooldowns().isOnCooldown(gun)) return;
		int needed = gun.getOrDefault(WildWest.SHOTS_FIRED, 0);
		if (needed == 0) return;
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
		gun.set(WildWest.SHOTS_FIRED, needed - loaded);
		player.sendOverlayMessage(Component.literal("Ammo " + (capacity - needed + loaded) + "/" + capacity));
		player.getCooldowns().addCooldown(gun, 30);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 1.0F, 0.8F);
	}

	private void shoot(ServerLevel level, Player player) {
		Vec3 start = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		// Aiming tightens the spread.
		double scatter = player.isUsingItem() ? spread * 0.35 : spread;
		var random = level.getRandom();
		// Add up pellet damage so every pellet counts.
		Map<LivingEntity, Float> hits = new HashMap<>();

		for (int i = 0; i < pellets; i++) {
			Vec3 dir = look.add(random.nextGaussian() * scatter * 0.6, random.nextGaussian() * scatter * 0.6,
					random.nextGaussian() * scatter * 0.6).normalize();
			Vec3 end = start.add(dir.scale(range));
			HitResult wall = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
			if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();

			LivingEntity target = null;
			double best = start.distanceToSqr(end);
			for (Entity entity : level.getEntities(player, new AABB(start, end).inflate(1.0), e -> e instanceof LivingEntity && e.isAlive())) {
				Vec3 hit = entity.getBoundingBox().inflate(0.2).clip(start, end).orElse(null);
				if (hit != null && start.distanceToSqr(hit) < best) {
					best = start.distanceToSqr(hit);
					target = (LivingEntity) entity;
				}
			}
			if (target != null) hits.merge(target, damage, Float::sum);
		}
		hits.forEach((target, total) -> target.hurtServer(level, level.damageSources().playerAttack(player), total));

		Vec3 muzzle = start.add(look.scale(1.4));
		level.sendParticles(ParticleTypes.SMALL_FLAME, muzzle.x, muzzle.y - 0.2, muzzle.z, 5, 0.02, 0.02, 0.02, 0.01);
		level.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y - 0.2, muzzle.z, 8, 0.05, 0.05, 0.05, 0.02);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1.5F, pellets > 1 ? 0.5F : 0.7F);
	}
}
