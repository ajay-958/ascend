package com.ascend.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Celestial Highlands predator: blinks through a rift to land behind its prey. */
public class RiftHoundEntity extends Predator {
	private int blinkCooldown = 60;

	public RiftHoundEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		if (blinkCooldown > 0) blinkCooldown--;
		LivingEntity target = this.getTarget();
		if (blinkCooldown > 0 || target == null || !target.isAlive()) return;
		double d = this.distanceToSqr(target);
		if (d < 5 * 5 || d > 24 * 24) return;
		// land 2 blocks behind the target, facing it
		Vec3 back = target.getLookAngle().multiply(1, 0, 1).normalize().scale(-2.0);
		Vec3 from = this.position();
		if (this.randomTeleport(target.getX() + back.x, target.getY(), target.getZ() + back.z, false)) {
			ServerLevel sl = (ServerLevel) this.level();
			sl.sendParticles(ParticleTypes.REVERSE_PORTAL, from.x, from.y + 0.6, from.z, 30, 0.4, 0.5, 0.4, 0.05);
			sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.6, this.getZ(), 20, 0.4, 0.5, 0.4, 0.05);
			sl.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1f, 1.4f);
			this.lookAt(target, 180f, 180f);
			blinkCooldown = 100 + this.random.nextInt(60);
		} else {
			blinkCooldown = 20;
		}
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit && target instanceof LivingEntity living) living.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0), this);
		return hit;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide && this.random.nextInt(3) == 0)
			this.level().addParticle(ParticleTypes.REVERSE_PORTAL, this.getRandomX(0.6), this.getRandomY(), this.getRandomZ(0.6), 0, 0, 0);
	}
}
