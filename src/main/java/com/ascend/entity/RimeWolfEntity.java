package com.ascend.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Aurora Tundra: hunts in packs; its bite slows you. */
public class RimeWolfEntity extends Predator {
	public RimeWolfEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	@Override
	public float getVoicePitch() {
		return 0.9f + this.random.nextFloat() * 0.1f;
	}

	@Override
	public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit && target instanceof net.minecraft.world.entity.LivingEntity living)
			living.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 50, 1), this);
		return hit;
	}
}
