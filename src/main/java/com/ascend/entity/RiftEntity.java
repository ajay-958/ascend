package com.ascend.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * The visible body of a Gate (or a dungeon exit): a solid, swirling oval drawn by the client (client/RiftRenderer).
 * It is only a picture: no collision, can't be hit, never saved. The server keeps it alive while the Gate is
 * there (see Rifts.ensure) and it removes itself when nobody has refreshed it for 2 seconds.
 */
public class RiftEntity extends Entity {
	private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> BEAM = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.BOOLEAN);

	public long lastTouched;

	public RiftEntity(EntityType<? extends RiftEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
		this.setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(COLOR, 0xFF4AA8FF);
		builder.define(SIZE, 1.0f);
		builder.define(BEAM, false);
	}

	/** 2.21: Overworld Gates throw a beam of light into the sky, visible from far away. */
	public boolean beam() {
		return entityData.get(BEAM);
	}

	public void setBeam(boolean beam) {
		if (beam() != beam) entityData.set(BEAM, beam);
	}

	@Override
	public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
		var box = super.getBoundingBoxForCulling();
		return beam() ? box.expandTowards(0, 320, 0) : box;
	}

	public int color() {
		return entityData.get(COLOR);
	}

	public float size() {
		return entityData.get(SIZE);
	}

	public void setLook(int color, float size) {
		if (color() != color) entityData.set(COLOR, color);
		if (size() != size) entityData.set(SIZE, size);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && level().getGameTime() - lastTouched > 40) discard();
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public boolean isAttackable() {
		return false;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distSqr) {
		return distSqr < (beam() ? 256 * 256 : 160 * 160);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
	}
}
