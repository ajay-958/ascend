package com.ascend.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.level.Level;

/** Skeleton Warrior (C-Rank Gates). Keeps the vanilla Skeleton AI; looks are its own (see client/MobModels). */
public class SkeletonWarriorEntity extends Skeleton {
	public SkeletonWarriorEntity(EntityType<? extends Skeleton> type, Level level) {
		super(type, level);
	}

	@Override
	protected boolean isSunBurnTick() {
		return false;
	}

	@Override
	protected void doFreezeConversion() {
		// stays itself in powder snow (no turning into a Stray)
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
