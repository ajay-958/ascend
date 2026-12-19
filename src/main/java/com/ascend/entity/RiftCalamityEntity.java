package com.ascend.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** 2.34: Kamish, the Rift Calamity. Form 0 = Rift Calamity, 2 = Awakened (wings, rift blades); synced for the body swap. */
public class RiftCalamityEntity extends LairBoss implements MonarchForm {
	private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(RiftCalamityEntity.class, EntityDataSerializers.INT);

	public RiftCalamityEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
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
