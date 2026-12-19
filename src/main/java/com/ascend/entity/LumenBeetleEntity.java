package com.ascend.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.Level;

/** Lumen Beetle (Neon Caverns). Vanilla Pig behaviour; its own body (client/CreatureBodies). */
public class LumenBeetleEntity extends Pig {
	public LumenBeetleEntity(EntityType<? extends Pig> type, Level level) {
		super(type, level);
	}

	@Override
	public Pig getBreedOffspring(ServerLevel level, AgeableMob other) {
		return ModEntities.LUMEN_BEETLE.create(level);
	}

	@Override
	public void thunderHit(ServerLevel level, net.minecraft.world.entity.LightningBolt bolt) {
		// stays itself (no zombified piglin)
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
