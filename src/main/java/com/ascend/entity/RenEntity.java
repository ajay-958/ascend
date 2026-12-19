package com.ascend.entity;

import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Ren Kurogane, your rival hunter. Rendered with the player model and his own skin. */
public class RenEntity extends Vindicator {
	public RenEntity(EntityType<? extends Vindicator> type, Level level) {
		super(type, level);
	}

	// 2.19: its own voice (ModSounds / assets/ascend/sounds.json)
	@Override
	protected net.minecraft.sounds.SoundEvent getAmbientSound() {
		return null; // 2.40.1: Ren has no idle sound (its sounds.json entry is intentionally empty)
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
