package com.ascend.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Demon Wastes predator: its bite sets you on fire. */
public class AshStalkerEntity extends Predator {
	public AshStalkerEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit) target.igniteForSeconds(4f);
		return hit;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide && this.random.nextInt(4) == 0)
			this.level().addParticle(net.minecraft.core.particles.ParticleTypes.SMALL_FLAME, this.getRandomX(0.5), this.getY() + this.getBbHeight() * 0.9, this.getRandomZ(0.5), 0, 0.02, 0);
	}
}
