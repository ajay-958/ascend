package com.ascend.entity;

import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Aurelion, Monarch of Light: a winged seraph. 2.19: the Evoker's own spells (fangs, vexes, sheep) are gone; every
 * attack is its own (Monarchs). It no longer runs from you either: it holds its ground in the arena.
 */
public class AurelionEntity extends Evoker implements MonarchForm {
	public AurelionEntity(EntityType<? extends Evoker> type, Level level) {
		super(type, level);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		// Evoker goals: 1 casting pose, 2 avoid players, 4 vexes, 5 fangs, 6 sheep
		this.goalSelector.getAvailableGoals().removeIf(g -> g.getPriority() == 2 || g.getPriority() == 4 || g.getPriority() == 5 || g.getPriority() == 6);
		this.goalSelector.addGoal(3, new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(this, 1.0, true));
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

	// 2.19: forms (normal, Awakened, Final Form), synced so the client can swap to the Final Form body
	private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> FORM =
			net.minecraft.network.syncher.SynchedEntityData.defineId(AurelionEntity.class, net.minecraft.network.syncher.EntityDataSerializers.INT);

	@Override
	protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(FORM, 0);
	}

	@Override
	public int form() {
		return this.entityData.get(FORM);
	}

	@Override
	public void setForm(int form) {
		this.entityData.set(FORM, form);
	}
}
