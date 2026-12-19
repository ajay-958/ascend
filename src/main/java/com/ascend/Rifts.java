package com.ascend;

import com.ascend.entity.ModEntities;
import com.ascend.entity.RiftEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Keeps one RiftEntity alive per Gate / dungeon portal while it is being drawn. */
public final class Rifts {
	private Rifts() {}

	private static final Map<String, UUID> LIVE = new HashMap<>();

	/** Call at least once a second while the portal should be visible. pos = the portal's base (feet level). */
	public static void ensure(ServerLevel level, String key, Vec3 pos, int color, float size) {
		UUID id = LIVE.get(key);
		Entity e = id == null ? null : level.getEntity(id);
		RiftEntity rift = e instanceof RiftEntity r && r.isAlive() ? r : null;
		if (rift == null) {
			rift = ModEntities.RIFT.create(level);
			if (rift == null) return;
			rift.moveTo(pos.x, pos.y, pos.z, 0, 0);
			rift.lastTouched = level.getGameTime();
			level.addFreshEntity(rift);
			LIVE.put(key, rift.getUUID());
		}
		rift.lastTouched = level.getGameTime();
		rift.setLook(color, size);
		rift.setBeam(key.startsWith("gate:")); // only the Overworld's Gates have the sky beam
	}
}
