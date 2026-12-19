package com.ascend.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Hellfire Archer (Demon Wastes): a burning skeleton; every arrow is on fire. */
public class HellfireArcherEntity extends Skeleton {
	public HellfireArcherEntity(EntityType<? extends Skeleton> type, Level level) {
		super(type, level);
	}

	@Override
	protected boolean isSunBurnTick() {
		return false;
	}

	@Override
	protected void doFreezeConversion() {
	}

	@Override
	protected AbstractArrow getArrow(ItemStack arrow, float power, ItemStack weapon) {
		AbstractArrow a = super.getArrow(arrow, power, weapon);
		a.igniteForSeconds(100f);
		return a;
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
