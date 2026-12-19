package com.ascend.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Neon Fungal Forest: neon scythes that leave you weakened. */
public class GlowMantisEntity extends Predator {
	public GlowMantisEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}




	@Override
	public float getVoicePitch() {
		return 1.4f + this.random.nextFloat() * 0.1f;
	}

	@Override
	public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit && target instanceof net.minecraft.world.entity.LivingEntity living)
			living.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 80, 0), this);
		return hit;
	}
}
