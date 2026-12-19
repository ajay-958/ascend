package com.ascend.entity;

import com.ascend.Anim;
import com.ascend.Anims;
import com.ascend.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Guardian of the Prism Spire: a floating crystal obelisk that never moves. When it sees you, it charges for a
 * second (its halo spins and a thin line marks the aim), then fires a prism beam. Break line of sight to dodge.
 */
public class CrystalSentinel extends Monster {
	private int charge = -1, cooldown = 40;
	private Vec3 aim;

	public CrystalSentinel(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		this.setNoGravity(true);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 20f, 1f));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public void knockback(double strength, double x, double z) {
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		this.setDeltaMovement(Vec3.ZERO);
		ServerLevel level = (ServerLevel) this.level();
		LivingEntity target = this.getTarget();
		if (cooldown > 0) cooldown--;
		if (charge < 0) {
			if (cooldown == 0 && target != null && target.isAlive() && this.distanceTo(target) < 20 && this.hasLineOfSight(target)) {
				charge = 20;
				aim = target.position().add(0, target.getBbHeight() * 0.5, 0);
				Anims.play(this, Anim.CAST);
				level.playSound(null, this.blockPosition(), SoundEvents.BEACON_POWER_SELECT, this.getSoundSource(), 1f, 1.8f);
			}
			return;
		}
		Vec3 eye = this.position().add(0, 1.4, 0);
		if (charge > 0) {
			if (target != null) aim = aim.lerp(target.position().add(0, target.getBbHeight() * 0.5, 0), 0.12); // the aim drifts after you, slowly
			if (charge % 3 == 0) Fx.line(level, Fx.dust(0xFF96E6, 0.6f), eye, aim, 0.8);
			charge--;
			return;
		}
		// fire
		charge = -1;
		cooldown = 50 + this.random.nextInt(30);
		Vec3 dir = aim.subtract(eye).normalize();
		Vec3 end = eye.add(dir.scale(24));
		Fx.line(level, ParticleTypes.END_ROD, eye, end, 0.4);
		Fx.line(level, Fx.dust(0xFF96E6, 2f), eye, end, 0.5);
		level.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, this.getSoundSource(), 2f, 1.6f);
		for (Player p : level.players()) {
			if (p.isSpectator() || p.distanceToSqr(this) > 26 * 26) continue;
			Vec3 rel = p.position().add(0, 1, 0).subtract(eye);
			double along = rel.dot(dir);
			if (along < 0 || along > 24) continue;
			if (eye.add(dir.scale(along)).distanceToSqr(p.position().add(0, 1, 0)) < 1.3 * 1.3) {
				p.hurt(this.damageSources().indirectMagic(this, this), (float) this.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
				p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 25, 0), this);
			}
		}
	}

	@Override
	public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
		return false;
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
