package com.ascend.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Star Oracle (2.18): the Sky Sanctum's guardian. It has no legs and never walks: it floats a few blocks over
 * the floor, drifts to keep 6-9 blocks from its target, and fights with starlight (DomainGuardians runs its moves).
 * Every 2.5 s it throws a bolt of starlight at its target.
 */
public class StarOracle extends LairBoss {
	private int boltClock;

	public StarOracle(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		this.setNoGravity(true);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new FloatGoal(this));
		this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24f));
		this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide) {
			if (random.nextInt(3) == 0)
				level().addParticle(ParticleTypes.END_ROD, getRandomX(0.8), getY() + random.nextDouble() * 2.2, getRandomZ(0.8), 0, -0.01, 0);
			return;
		}
		if (isNoAi()) return; // dormant in its observatory
		setNoGravity(true);
		// hover ~2.5 blocks over whatever is below, bobbing a little
		double ground = getY();
		BlockPos.MutableBlockPos p = blockPosition().mutable();
		for (int i = 0; i < 8; i++) {
			p.move(0, -1, 0);
			if (!level().getBlockState(p).isAir()) {
				ground = p.getY() + 1;
				break;
			}
			ground = p.getY();
		}
		double wantY = ground + 2.5 + Math.sin(tickCount * 0.08) * 0.4;
		Vec3 v = getDeltaMovement();
		double vy = Math.max(-0.2, Math.min(0.2, (wantY - getY()) * 0.15));
		LivingEntity t = getTarget();
		double vx = v.x * 0.6, vz = v.z * 0.6;
		if (t != null && t.isAlive()) {
			getLookControl().setLookAt(t, 30f, 30f);
			Vec3 to = t.position().subtract(position()).multiply(1, 0, 1);
			double d = to.length();
			if (d > 0.01) {
				Vec3 dir = to.scale(1 / d);
				double speed = d > 9 ? 0.09 : d < 6 ? -0.08 : 0;
				vx += dir.x * speed;
				vz += dir.z * speed;
				// circle a little so it isn't a sitting target
				vx += -dir.z * 0.03;
				vz += dir.x * 0.03;
			}
			setYRot((float) (Math.atan2(to.z, to.x) * 180 / Math.PI) - 90f);
			yBodyRot = getYRot();
			if (++boltClock >= 50 && d < 20 && hasLineOfSight(t)) {
				boltClock = 0;
				starBolt(t);
			}
		}
		setDeltaMovement(vx, vy, vz);
	}

	/** A bolt of starlight: a line of particles and a magic hit (it never misses, but it's light damage). */
	private void starBolt(LivingEntity t) {
		if (!(level() instanceof ServerLevel sl)) return;
		Vec3 from = position().add(0, 1.6, 0), to = t.position().add(0, 1, 0);
		Vec3 step = to.subtract(from).scale(1 / 12.0);
		for (int i = 0; i <= 12; i++) {
			Vec3 q = from.add(step.scale(i));
			sl.sendParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 1, 0.02, 0.02, 0.02, 0);
		}
		sl.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, getSoundSource(), 1.5f, 1.6f);
		float dmg = (float) Math.max(4, getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 0.6);
		t.hurt(damageSources().indirectMagic(this, this), dmg);
	}

	@Override
	public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
		return false;
	}
}
