package com.ascend;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Keys don't teleport you any more. Using a key tears open a portal 50-120 blocks away; the System points the way
 * (direction + distance on screen, and a pillar of light only you can see from afar). Walk into it with the key
 * in your inventory to cross. The portal only exists while you carry the key, and closes after 10 minutes.
 */
public final class KeyPortals {
	private KeyPortals() {}

	public enum Kind {
		ABYSS("Abyss Gate", 0xFFB07CFF), REALM("Monarch Gate", 0xFFFFD27A), CALAMITY("Calamity Gate", 0xFFFF3CC8);

		final String label;
		final int color;

		Kind(String label, int color) {
			this.label = label;
			this.color = color;
		}

		Item key() {
			return this == ABYSS ? Content.ABYSS_KEY : this == REALM ? Content.MONARCH_KEY : Content.CALAMITY_KEY;
		}
	}

	private static final class Portal {
		Kind kind;
		ServerLevel level;
		Vec3 pos;
		long opened;
	}

	private static final Map<UUID, Portal> OPEN = new HashMap<>();
	private static final long LIFETIME = 20 * 60 * 10;

	/** Open (or re-point to) the player's portal for this key. Checks are done by the caller. */
	public static void open(ServerPlayer p, Kind kind) {
		ServerLevel level = p.serverLevel();
		Portal old = OPEN.get(p.getUUID());
		if (old != null && old.kind == kind && old.level == level && old.pos.distanceTo(p.position()) < 160) {
			old.opened = level.getGameTime(); // still there: just remind where it is
			Fx.system(p, "[System] " + kind.label, "Your gate is " + describe(p, old.pos) + ". Walk into it with the key.", kind.color);
			return;
		}
		BlockPos spot = findSpot(level, p);
		Portal portal = new Portal();
		portal.kind = kind;
		portal.level = level;
		portal.pos = Vec3.atBottomCenterOf(spot);
		portal.opened = level.getGameTime();
		OPEN.put(p.getUUID(), portal);
		Fx.sound(p, SoundEvents.END_PORTAL_SPAWN, 0.7f, kind == Kind.ABYSS ? 0.7f : 1.3f);
		Fx.particles(level, ParticleTypes.REVERSE_PORTAL, p.position().add(0, 1, 0), 40, 0.5, 0.2);
		boolean leaving = kind == Kind.ABYSS ? Abyss.isAbyss(level) : kind == Kind.CALAMITY ? RiftThrone.isThrone(level) : Monarchs.isRealm(level);
		Fx.system(p, "[System] " + (leaving ? "A way back has opened" : "The " + kind.label + " has opened"),
				"It is " + describe(p, portal.pos) + ". Walk into it with the key. It closes if you drop the key or wait 10 minutes.", kind.color);
	}

	public static void tick(MinecraftServer server, long tick) {
		if (tick % 10 != 3 || OPEN.isEmpty()) return;
		Iterator<Map.Entry<UUID, Portal>> it = OPEN.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Portal> e = it.next();
			Portal portal = e.getValue();
			ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
			if (p == null || portal.level.getGameTime() - portal.opened > LIFETIME) {
				it.remove();
				continue;
			}
			boolean hasKey = p.getInventory().countItem(portal.kind.key()) > 0;
			if (!hasKey) {
				it.remove();
				Fx.bar(p, "Without the key, the " + portal.kind.label + " closes.", Fx.RED);
				continue;
			}
			if (p.serverLevel() != portal.level) continue; // it stays where it was; you just can't see it from here
			Rifts.ensure(portal.level, "key:" + e.getKey(), portal.pos, portal.kind.color, 1.25f);
			// a pillar of light that only the owner gets, so it can be seen from far away
			for (int y = 0; y < 48; y += 3)
				portal.level.sendParticles(p, ParticleTypes.END_ROD, true, portal.pos.x, portal.pos.y + 4 + y, portal.pos.z, 1, 0.15, 0.6, 0.15, 0);
			double dx = portal.pos.x - p.getX(), dz = portal.pos.z - p.getZ(), dy = p.getY() - portal.pos.y;
			double dist = Math.sqrt(dx * dx + dz * dz);
			if (dist < 1.6 && dy > -1 && dy < 3.5) {
				it.remove();
				cross(p, portal.kind);
				continue;
			}
			if (tick % 20 == 3) Fx.bar(p, "◆ " + portal.kind.label + "  " + Math.round(dist) + " m  " + arrow(p, dx, dz), portal.kind.color);
		}
	}

	private static void cross(ServerPlayer p, Kind kind) {
		Fx.sound(p, SoundEvents.PORTAL_TRAVEL, 0.4f, kind == Kind.ABYSS ? 0.8f : 1.5f);
		if (kind == Kind.ABYSS) Abyss.travel(p);
		else if (kind == Kind.CALAMITY) RiftThrone.travel(p);
		else Monarchs.travel(p);
	}

	public static void clear(ServerPlayer p) {
		OPEN.remove(p.getUUID());
	}

	// ================================================================ helpers

	private static String describe(ServerPlayer p, Vec3 pos) {
		double dx = pos.x - p.getX(), dz = pos.z - p.getZ();
		return Math.round(Math.sqrt(dx * dx + dz * dz)) + " blocks " + Gates.direction(dx, dz);
	}

	/** An arrow pointing where to go relative to where the player is looking. */
	private static String arrow(ServerPlayer p, double dx, double dz) {
		double target = Math.toDegrees(Math.atan2(-dx, dz));
		double rel = ((target - p.getYRot()) % 360 + 540) % 360 - 180; // -180..180, 0 = straight ahead
		String[] arrows = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
		int i = (int) Math.round(((rel + 360) % 360) / 45.0) % 8;
		return arrows[i];
	}

	/** Somewhere 50-120 blocks away to stand on: near the player's height first (caves, islands), else the surface. */
	private static BlockPos findSpot(ServerLevel level, ServerPlayer p) {
		var r = level.random;
		int py = (int) Math.floor(p.getY());
		for (int attempt = 0; attempt < 24; attempt++) {
			double a = r.nextDouble() * Math.PI * 2, d = 50 + r.nextDouble() * 70;
			int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
			level.getChunk(x >> 4, z >> 4); // generate it so the terrain is real
			BlockPos near = standSpot(level, x, py, z, 20);
			if (near != null) return near;
			if (level.dimensionType().hasCeiling()) continue;
			int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			if (top > level.getMinBuildHeight() + 2) {
				BlockPos s = standSpot(level, x, top + 1, z, 3);
				if (s != null) return s;
			}
		}
		// nothing found (open void, ocean): build a small floating platform
		double a = r.nextDouble() * Math.PI * 2;
		int x = (int) Math.floor(p.getX() + Math.cos(a) * 60), z = (int) Math.floor(p.getZ() + Math.sin(a) * 60);
		int y = Math.max(level.getMinBuildHeight() + 5, Math.min(py, level.getMaxBuildHeight() - 10));
		for (int dx = -2; dx <= 2; dx++)
			for (int dz = -2; dz <= 2; dz++) {
				level.setBlock(new BlockPos(x + dx, y - 1, z + dz), StructureBlocks.padBlock(level, new BlockPos(x, y, z)), 3);
				for (int h = 0; h < 4; h++) level.setBlock(new BlockPos(x + dx, y + h, z + dz), Blocks.AIR.defaultBlockState(), 3);
			}
		return new BlockPos(x, y, z);
	}

	/** A sturdy dry floor with 3 blocks of air above, within `range` of aroundY. */
	static BlockPos standSpot(ServerLevel level, int x, int aroundY, int z, int range) {
		int top = Math.min(aroundY + range, level.getMaxBuildHeight() - 4), bottom = Math.max(aroundY - range, level.getMinBuildHeight() + 1);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockPos best = null;
		for (int y = top; y >= bottom; y--) {
			pos.set(x, y - 1, z);
			BlockState floor = level.getBlockState(pos);
			if (!floor.isFaceSturdy(level, pos, Direction.UP) || !floor.getFluidState().isEmpty()) continue;
			boolean clear = true;
			for (int h = 0; h < 3 && clear; h++) {
				pos.set(x, y + h, z);
				BlockState s = level.getBlockState(pos);
				clear = !s.blocksMotion() && s.getFluidState().isEmpty();
			}
			if (clear && (best == null || Math.abs(y - aroundY) < Math.abs(best.getY() - aroundY))) best = new BlockPos(x, y, z);
		}
		return best;
	}
}
