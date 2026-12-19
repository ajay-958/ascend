package com.ascend.entity;

import com.ascend.Anim;
import com.ascend.Anims;
import com.ascend.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The brood queen at the core of the Spore Hive (a structure mini-boss). Her bite poisons; every few seconds her
 * sac swells and releases a brood of Sporelings, and at half health she leaves poison clouds where she walks.
 */
public class HiveMother extends Monster {
	private final ServerBossEvent bar = new ServerBossEvent(Component.literal("The Hive Mother"), BossEvent.BossBarColor.PINK, BossEvent.BossBarOverlay.NOTCHED_6);
	private int clock;

	public HiveMother(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		this.xpReward = 120;
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new FloatGoal(this));
		this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, true));
		this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16f));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		bar.setProgress(this.getHealth() / this.getMaxHealth());
		ServerLevel level = (ServerLevel) this.level();
		LivingEntity target = this.getTarget();
		if (target == null) return;
		clock++;
		if (clock % 160 == 0) { // brood
			Anims.play(this, Anim.SUMMON);
			int alive = level.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(16), m -> m.getType() == ModEntities.SPORELING).size();
			for (int i = 0; i < Math.min(3, 8 - alive); i++) {
				Mob m = ModEntities.SPORELING.create(level);
				if (m == null) continue;
				m.moveTo(this.getX() + this.random.nextGaussian(), this.getY() + 0.5, this.getZ() + this.random.nextGaussian(), 0, 0);
				m.finalizeSpawn(level, level.getCurrentDifficultyAt(this.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
				m.setTarget(target);
				level.addFreshEntity(m);
			}
			level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, this.getX(), this.getY() + 1, this.getZ(), 60, 1.2, 0.6, 1.2, 0.02);
			level.playSound(null, this.blockPosition(), SoundEvents.SLIME_SQUISH, this.getSoundSource(), 2f, 0.5f);
		}
		if (this.getHealth() < this.getMaxHealth() * 0.5f && clock % 60 == 0) { // poison trail
			AreaEffectCloud cloud = new AreaEffectCloud(level, this.getX(), this.getY(), this.getZ());
			cloud.setRadius(2.5f);
			cloud.setDuration(120);
			cloud.setParticle(Fx.dust(0x40F0FF, 1.2f));
			cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
			cloud.setOwner(this);
			level.addFreshEntity(cloud);
		}
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit && target instanceof LivingEntity living) living.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), this);
		return hit;
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		bar.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		bar.removePlayer(player);
	}




	@Override
	public float getVoicePitch() {
		return 0.5f;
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
