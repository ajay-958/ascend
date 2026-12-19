package com.ascend.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.level.Level;

/** Snow Owl (Frozen Kingdom). Vanilla Chicken behaviour; its own body (client/CreatureBodies). */
public class SnowOwlEntity extends Chicken {
	public SnowOwlEntity(EntityType<? extends Chicken> type, Level level) {
		super(type, level);
	}

	@Override
	public Chicken getBreedOffspring(ServerLevel level, AgeableMob other) {
		return ModEntities.SNOW_OWL.create(level);
	}

	@Override
	public void aiStep() {
		this.eggTime = 6000; // no eggs
		super.aiStep();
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
