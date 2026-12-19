package com.ascend.entity;

import com.ascend.DoubleDungeon;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 2.22: a statue of the Double Dungeon. Variant 0 = musician (the "Praise the God" puzzle: hit them in the order
 * they light up), 1 = warrior (wakes for "Prove your faith"). While dormant (NoAI) it can't be hurt: hits go to
 * DoubleDungeon.onStatueHit instead.
 */
public class TempleStatue extends Monster {
	private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(TempleStatue.class, EntityDataSerializers.INT);

	public TempleStatue(EntityType<? extends TempleStatue> type, Level level) {
		super(type, level);
		setPersistenceRequired();
		xpReward = 40;
	}

	public static AttributeSupplier.Builder attributes() {
		return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 150).add(Attributes.ATTACK_DAMAGE, 10)
				.add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
				.add(Attributes.FOLLOW_RANGE, 40).add(Attributes.SCALE, 1.6);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(VARIANT, 1);
	}

	public int variant() {
		return entityData.get(VARIANT);
	}

	public boolean musician() {
		return variant() == 0;
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putInt("Variant", variant());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		entityData.set(VARIANT, tag.getInt("Variant"));
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1, true));
		targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (isNoAi()) {
			if (!level().isClientSide() && source.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) DoubleDungeon.onStatueHit(this, sp);
			return false;
		}
		return super.hurt(source, amount);
	}

	@Override
	public boolean isPushable() {
		return !isNoAi() && super.isPushable();
	}

	@Override
	public boolean removeWhenFarAway(double distSqr) {
		return false;
	}

	@Override
	protected boolean shouldDespawnInPeaceful() {
		return false;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.STONE_HIT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.STONE_BREAK;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		playSound(SoundEvents.DEEPSLATE_BRICKS_STEP, 0.6f, 0.6f);
	}
}
