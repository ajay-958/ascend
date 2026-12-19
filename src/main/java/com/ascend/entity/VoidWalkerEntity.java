package com.ascend.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.monster.Zombie;

/** Void Walker (Void Scar): blinks behind you and withers what it touches. Vanilla Zombie AI; looks are its own (see client/MobModels). */
public class VoidWalkerEntity extends Zombie {
	public VoidWalkerEntity(EntityType<? extends Zombie> type, Level level) {
		super(type, level);
	}

	@Override
	public boolean isBaby() {
		return false;
	}

	@Override
	protected boolean convertsInWater() {
		return false;
	}

	@Override
	protected boolean isSunSensitive() {
		return false;
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit && target instanceof LivingEntity living) {
			living.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0), this);
		}
		return hit;
	}

	private int blinkCooldown = 60;

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		LivingEntity target = getTarget();
		if (--blinkCooldown > 0 || target == null || !target.isAlive()) return;
		double d = distanceTo(target);
		if (d < 5 || d > 24) return;
		blinkCooldown = 80 + getRandom().nextInt(60);
		var look = target.getLookAngle().multiply(1, 0, 1).normalize();
		double x = target.getX() - look.x * 2, z = target.getZ() - look.z * 2;
		double fromX = getX(), fromY = getY(), fromZ = getZ();
		if (randomTeleport(x, target.getY(), z, true) && level() instanceof ServerLevel sl) {
			sl.sendParticles(ParticleTypes.REVERSE_PORTAL, fromX, fromY + 1.2, fromZ, 30, 0.3, 0.8, 0.3, 0.05);
			sl.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.2, getZ(), 30, 0.3, 0.8, 0.3, 0.3);
			sl.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_TELEPORT, getSoundSource(), 1f, 0.6f);
		}
	}

	// 2.19: its own voice (ModSounds / assets/ascend/sounds.json)
	@Override
	protected net.minecraft.sounds.SoundEvent getAmbientSound() {
		net.minecraft.sounds.SoundEvent s = com.ascend.ModSounds.ambient(this);
		return s != null ? s : super.getAmbientSound();
	}

	@Override
	protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
		net.minecraft.sounds.SoundEvent s = com.ascend.ModSounds.hurt(this);
		return s != null ? s : super.getHurtSound(source);
	}

	@Override
	protected net.minecraft.sounds.SoundEvent getDeathSound() {
		net.minecraft.sounds.SoundEvent s = com.ascend.ModSounds.death(this);
		return s != null ? s : super.getDeathSound();
	}
}
