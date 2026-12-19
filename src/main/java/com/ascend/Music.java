package com.ascend;

import com.ascend.net.Payloads;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import com.ascend.entity.ModEntities;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 2.31: which music a player should hear. Nothing in the open world (vanilla music plays there); a battle theme that
 * fits the boss while you fight one; an area theme inside a Gate and inside the special structures. Checked once a
 * second; the client is told only when it changes, and fades between tracks.
 */
public final class Music {
	private Music() {}

	private record Contact(UUID boss, long until) {}

	private static final Map<UUID, Contact> CONTACT = new HashMap<>();
	private static final Map<UUID, String> SENT = new HashMap<>();

	/** A boss hit you or you hit a boss (from Combat): battle music for the next 12 s at least. */
	public static void bossContact(ServerPlayer p, LivingEntity boss) {
		CONTACT.put(p.getUUID(), new Contact(boss.getUUID(), p.serverLevel().getGameTime() + 240));
	}

	private static final Map<UUID, Long> AREA_SEEN = new HashMap<>();

	public static void tickSecond(ServerPlayer p) {
		String track = choose(p);
		// 2.40.1: an area theme lingers 10 s after you step out of the structure's bounds, so walking along an
		// edge doesn't restart it again and again (seen on the test server: abyss / none / abyss / none)
		long now = p.serverLevel().getGameTime();
		String prev = SENT.getOrDefault(p.getUUID(), "");
		boolean area = track.equals("abyss") || track.equals("domain") || track.equals("temple") || track.equals("castle") || track.equals("sanctum");
		if (area) AREA_SEEN.put(p.getUUID(), now);
		else if (track.isEmpty() && !prev.isEmpty() && now - AREA_SEEN.getOrDefault(p.getUUID(), -1000L) < 200) track = prev;
		if (!track.equals(SENT.getOrDefault(p.getUUID(), ""))) {
			SENT.put(p.getUUID(), track);
			ServerPlayNetworking.send(p, new Payloads.MusicCue(track));
		}
	}

	public static void forget(ServerPlayer p) {
		AREA_SEEN.remove(p.getUUID());
		CONTACT.remove(p.getUUID());
		SENT.remove(p.getUUID());
	}

	private static String choose(ServerPlayer p) {
		ServerLevel level = p.serverLevel();
		LivingEntity wb = WorldBoss.current(level); // 2.34: the world boss's theme plays as soon as you're near it
		if (wb != null && wb.distanceToSqr(p) < 72 * 72) return battleTheme(p, wb);
		// 2.40.1: a boss that is close and after you (or very close) plays its theme right away, without waiting
		// for the first hit (Monarch fights open with a long intro, so the music used to start late or not at all)
		LivingEntity near = null;
		double best = Double.MAX_VALUE;
		for (net.minecraft.world.entity.Mob m : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(48),
				m -> m.isAlive() && Combat.isBoss(m) && !Shadows.isShadow(m))) {
			double dx = m.getX() - p.getX(), dz = m.getZ() - p.getZ(), d = dx * dx + dz * dz;   // horizontal: flying bosses count too
			if ((m.getTarget() == p || d < 32 * 32) && d < best) {
				best = d;
				near = m;
			}
		}
		if (near == null) near = Monarchs.activeBossFor(p);   // in a Monarch's arena while it's awake
		if (near != null) {
			CONTACT.put(p.getUUID(), new Contact(near.getUUID(), level.getGameTime() + 240));
			return battleTheme(p, near);
		}
		Contact c = CONTACT.get(p.getUUID());
		if (c != null) {
			Entity boss = level.getEntity(c.boss());
			if (boss instanceof LivingEntity b && b.isAlive() && boss.distanceToSqr(p) < 64 * 64 && (level.getGameTime() < c.until() || b.distanceToSqr(p) < 24 * 24)) {
				return battleTheme(p, b);
			}
			CONTACT.remove(p.getUUID());
		}
		if (Instances.isInside(p)) return "dungeon";
		if (RiftThrone.isThrone(level)) return "sanctum"; // 2.35: the Rift Throne before Kamish rises
		var start = level.structureManager().getStructureWithPieceAt(p.blockPosition(),
				h -> h.unwrapKey().map(k -> k.location().getNamespace().equals(Ascend.MOD_ID)).orElse(false));
		if (start != null && start.isValid()) {
			var key = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(start.getStructure());
			String name = key == null ? "" : key.getPath();
			if (name.contains("double_dungeon")) return "temple";
			if (name.contains("demon_castle")) return "castle";
			if (name.contains("shadow_")) return "sanctum";
			if (name.contains("hunter_camp") || name.contains("system_shrine")) return "";
			if (Abyss.isAbyss(level)) return "abyss";
			if (Monarchs.isRealm(level)) return "domain";
		}
		return "";
	}

	/** The battle theme that fits this boss (2.32: one per kind of boss). */
	private static String battleTheme(ServerPlayer p, LivingEntity b) {
		var t = b.getType();
		if (b instanceof EnderDragon) return "dragon";
		if (b.getTags().contains(WorldBoss.TAG)) // 2.34: its own two themes, one per form
			return b instanceof com.ascend.entity.MonarchForm f && f.form() >= 2 ? "calamity_awakened" : "calamity";
		if (t == ModEntities.AZGAROTH) return "monarch_flame";
		if (t == ModEntities.SYLVARA) return "monarch_frost";
		if (t == ModEntities.AURELION) return "monarch_light";
		if (b.getTags().contains(Monarchs.BOSS_TAG)) {
			String n = b.getName().getString();
			return n.contains("Azgaroth") ? "monarch_flame" : n.contains("Sylvara") ? "monarch_frost" : n.contains("Aurelion") ? "monarch_light" : "monarch";
		}
		if (t == ModEntities.DEMON_KING) return "infernal_boss";
		if (t == ModEntities.SHADOW_ECHO) return "shadow_boss";
		if (t == ModEntities.PRISMARA) return "lair_crystal";
		if (t == ModEntities.AURORAX) return "lair_aurora";
		if (t == ModEntities.VORR) return "lair_fungal";
		if (t == ModEntities.NYXERIS) return "lair_void";
		if (t == ModEntities.LUMARA) return "lair_neon";
		if (t == ModEntities.INFERNAL_CHAMPION) return "guardian_flame";
		if (t == ModEntities.FROZEN_REGENT) return "guardian_frost";
		if (t == ModEntities.STAR_ORACLE) return "guardian_star";
		if (t == ModEntities.REN || b.getTags().contains(Rival.TAG)) return "rival";
		if (b.getTags().contains(HiddenBosses.TAG)) return "seal_boss";
		if (Instances.isInside(p) && Instances.inInfernal(p)) return "infernal_boss";
		if (Instances.isInside(p) && Instances.inRed(p)) return "red_gate";
		return "battle";
	}
}
