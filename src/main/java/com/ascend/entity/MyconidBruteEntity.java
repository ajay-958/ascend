package com.ascend.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.level.Level;

/** Myconid Brute (Neon Fungal Forest): a hulking mushroom that bursts spores on every hit. */
public class MyconidBruteEntity extends Vindicator {
	public MyconidBruteEntity(EntityType<? extends Vindicator> type, Level level) {
		super(type, level);
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit && target instanceof LivingEntity living) {
			living.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1), this);
			living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0), this);
			if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 2, getZ(), 25, 0.8, 0.6, 0.8, 0);
		}
		return hit;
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
