package com.ascend.entity;

import com.ascend.AbyssBlocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

/** Neon Fungal Forest neutral giant (The Abyss). Its own body: client/CreatureBodies. */
public class SporeToadEntity extends NeutralGiant {
	public SporeToadEntity(EntityType<? extends PolarBear> type, Level level) {
		super(type, level);
	}

	@Override
	protected ItemLike food() {
		return AbyssBlocks.GLOWSHROOM;
	}

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
		return ModEntities.SPORE_TOAD.create(level);
	}




	@Override
	public float getVoicePitch() {
		return 0.6f + this.random.nextFloat() * 0.1f;
	}

	@Override
	public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit && target instanceof net.minecraft.world.entity.LivingEntity living)
			living.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 80, 0), this);
		return hit;
	}
}
