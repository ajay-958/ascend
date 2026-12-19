package com.ascend.entity;

import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Sylvara, Monarch of Frost: an ice elf queen. Keeps the Stray bow AI (slowness arrows). */
public class SylvaraEntity extends Stray implements MonarchForm {
	public SylvaraEntity(EntityType<? extends Stray> type, Level level) {
		super(type, level);
	}

	@Override
	protected boolean isSunBurnTick() {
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

	// 2.19: forms (normal, Awakened, Final Form), synced so the client can swap to the Final Form body
	private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> FORM =
			net.minecraft.network.syncher.SynchedEntityData.defineId(SylvaraEntity.class, net.minecraft.network.syncher.EntityDataSerializers.INT);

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
