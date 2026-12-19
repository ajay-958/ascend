package com.ascend.entity;

import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Azgaroth, Monarch of Flames: a demon knight. Keeps the Wither Skeleton sword AI. */
public class AzgarothEntity extends WitherSkeleton implements MonarchForm {
	public AzgarothEntity(EntityType<? extends WitherSkeleton> type, Level level) {
		super(type, level);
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
			net.minecraft.network.syncher.SynchedEntityData.defineId(AzgarothEntity.class, net.minecraft.network.syncher.EntityDataSerializers.INT);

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
