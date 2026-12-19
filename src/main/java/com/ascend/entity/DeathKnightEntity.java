package com.ascend.entity;

import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Death Knight (C-Rank Gate boss). */
public class DeathKnightEntity extends WitherSkeleton {
	public DeathKnightEntity(EntityType<? extends WitherSkeleton> type, Level level) {
		super(type, level);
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
