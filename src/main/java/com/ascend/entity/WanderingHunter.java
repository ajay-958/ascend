package com.ascend.entity;

import com.ascend.HunterParties;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * 2.22: a hunter from a wandering party. They roam the Overworld in groups of 2-4, fight any monster they see,
 * and talk to you (rumours, or hire the party). Players can't hurt them and they never hurt players.
 * Their party is run by HunterParties; one left over from an earlier session is removed when it loads.
 */
public class WanderingHunter extends PathfinderMob {
	private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(WanderingHunter.class, EntityDataSerializers.INT);
	public static final int SKINS = 6;
	private int dashCooldown = 60;

	public WanderingHunter(EntityType<? extends WanderingHunter> type, Level level) {
		super(type, level);
		setCustomNameVisible(false); // 2.24: names only show when you look at the hunter
	}

	public static AttributeSupplier.Builder attributes() {
		return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.ATTACK_DAMAGE, 6)
				.add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ARMOR, 6);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SKIN, 0);
	}

	/** 2.24: a rogue hunter (hostile party): hunts players instead of monsters, and can be hurt by them. */
	public boolean isRogue() {
		return getTags().contains(HunterParties.ROGUE);
	}

	public int skin() {
		return entityData.get(SKIN);
	}

	public void setSkin(int s) {
		entityData.set(SKIN, Math.floorMod(s, SKINS));
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putInt("Skin", skin());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		setSkin(tag.getInt("Skin"));
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25, true));
		goalSelector.addGoal(2, new FollowGoal());
		goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8f));
		goalSelector.addGoal(6, new RandomLookAroundGoal(this));
		targetSelector.addGoal(0, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
				e -> isRogue() && e instanceof Player p && !p.isCreative() && !p.isSpectator()));
		targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false,
				e -> !isRogue() && e instanceof Enemy && !(e instanceof WanderingHunter) && !(e instanceof net.minecraft.world.entity.monster.Creeper)
						&& !(e instanceof net.minecraft.world.entity.monster.EnderMan) && !e.getTags().contains("ascend_shadow") && !e.getTags().contains("ascend_temple")));
	}

	/** Hired: follow the player who hired them. Otherwise members stay near their leader. */
	class FollowGoal extends Goal {
		FollowGoal() {
			setFlags(EnumSet.of(Flag.MOVE));
		}

		private Entity anchor() {
			return level() instanceof ServerLevel sl ? HunterParties.anchor(sl, WanderingHunter.this) : null;
		}

		@Override
		public boolean canUse() {
			Entity a = anchor();
			return a != null && a != WanderingHunter.this && distanceToSqr(a) > 36;
		}

		@Override
		public boolean canContinueToUse() {
			Entity a = anchor();
			return a != null && distanceToSqr(a) > 9 && getTarget() == null;
		}

		@Override
		public void tick() {
			Entity a = anchor();
			if (a == null) return;
			if (distanceToSqr(a) > 40 * 40 && a instanceof Player) {
				Vec3 p = a.position().add(random.nextDouble() * 4 - 2, 0, random.nextDouble() * 4 - 2);
				teleportTo(p.x, a.getY(), p.z);
				return;
			}
			if (tickCount % 10 == 0) getNavigation().moveTo(a, distanceToSqr(a) > 144 ? 1.3 : 1.0);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) return;
		// the anime touch: hunters flash-step into their target with a slash
		if (dashCooldown > 0) dashCooldown--;
		LivingEntity t = getTarget();
		if (t != null && t.isAlive() && dashCooldown == 0 && distanceToSqr(t) > 16 && distanceToSqr(t) < 100 && hasLineOfSight(t)) {
			dashCooldown = 80 + random.nextInt(60);
			ServerLevel sl = (ServerLevel) level();
			Vec3 from = position(), dir = t.position().subtract(from).normalize();
			Vec3 to = t.position().subtract(dir.scale(1.2));
			for (int i = 0; i < 10; i++) {
				Vec3 q = from.lerp(to, i / 10.0);
				sl.sendParticles(ParticleTypes.CLOUD, q.x, q.y + 1, q.z, 1, 0.05, 0.1, 0.05, 0);
			}
			teleportTo(to.x, t.getY(), to.z);
			sl.sendParticles(ParticleTypes.SWEEP_ATTACK, t.getX(), t.getY() + 1, t.getZ(), 2, 0.3, 0.3, 0.3, 0);
			sl.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, getSoundSource(), 1f, 1.2f);
			doHurtTarget(t);
			t.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.8f);
		}
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		Entity e = source.getEntity();
		if ((e instanceof Player && !isRogue()) || e instanceof WanderingHunter || (e != null && e.getTags().contains("ascend_shadow"))) return false;
		return super.hurt(source, amount);
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		if (isRogue()) return InteractionResult.PASS;
		if (!level().isClientSide() && player instanceof ServerPlayer sp) HunterParties.talk(sp, this);
		return InteractionResult.sidedSuccess(level().isClientSide());
	}

	@Override
	public boolean removeWhenFarAway(double distSqr) {
		return false; // HunterParties decides
	}

	@Override
	protected boolean shouldDespawnInPeaceful() {
		return false;
	}
}
