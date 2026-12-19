package com.ascend.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.level.Level;

/**
 * Void Caster (Void Scar): keeps the Evoker's fang attack and its habit of keeping distance,
 * but does not summon Vexes or recolour sheep.
 */
public class VoidCasterEntity extends Evoker {
	public VoidCasterEntity(EntityType<? extends Evoker> type, Level level) {
		super(type, level);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		// Evoker goals by priority: 4 = summon Vexes, 6 = "wololo" sheep spell
		this.goalSelector.getAvailableGoals().removeIf(g -> g.getPriority() == 4 || g.getPriority() == 5 || g.getPriority() == 6) /* no Vexes, no fangs, no sheep: casts slow homing void orbs (MobStyles) */;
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
