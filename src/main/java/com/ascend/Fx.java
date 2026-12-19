package com.ascend;

import com.ascend.net.Payloads;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import net.minecraft.core.particles.ParticleTypes;

import java.util.ArrayList;
import java.util.List;

/** Small helpers for messages, sounds, particles and delayed actions. */
public final class Fx {
	private Fx() {}

	// System window colours (ARGB)
	public static final int BLUE = 0xFF4FC3F7;
	public static final int GOLD = 0xFFFFC94A;
	public static final int RED = 0xFFFF5A5A;
	public static final int GREEN = 0xFF6BFF8E;
	public static final int PURPLE = 0xFFB07CFF;

	/** Blue System pop-up on the player's screen. */
	public static void system(ServerPlayer p, String title, String body, int color) {
		ServerPlayNetworking.send(p, new Payloads.SystemMessage(title, body, color));
	}

	/** Small text above the hotbar. */
	public static void bar(ServerPlayer p, String text, int color) {
		p.displayClientMessage(Component.literal(text).withStyle(s -> s.withColor(color & 0xFFFFFF)), true);
	}

	/** Chat line. */
	public static void chat(ServerPlayer p, String text, int color) {
		p.sendSystemMessage(Component.literal(text).withStyle(s -> s.withColor(color & 0xFFFFFF)));
	}

	/** Shake the screen of every player near a point. */
	public static void shake(ServerLevel level, Vec3 at, double radius, float strength) {
		for (ServerPlayer p : level.players()) {
			if (p.position().distanceTo(at) <= radius) ServerPlayNetworking.send(p, new Payloads.Fx(0, strength));
		}
	}

	public static void sound(Entity e, SoundEvent sound, float volume, float pitch) {
		e.level().playSound(null, e.getX(), e.getY(), e.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
	}

	public static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
	}

	// Some vanilla sounds are stored as Holders instead of plain SoundEvents; these overloads accept both.
	public static void sound(Entity e, Holder<SoundEvent> sound, float volume, float pitch) {
		e.level().playSound(null, e.getX(), e.getY(), e.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
	}

	public static void sound(ServerLevel level, Vec3 at, Holder<SoundEvent> sound, float volume, float pitch) {
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
	}

	public static void particles(ServerLevel level, ParticleOptions type, Vec3 at, int count, double spread, double speed) {
		// 2.26: explosions get a real flash and shockwave
		if (type == ParticleTypes.EXPLOSION_EMITTER) {
			Vfx.flare(level, at.add(0, 0.8, 0), 4.5, 0xFFC070, 8);
			Vfx.wave(level, at, 6, 0xFFB060, 12);
		} else if (type == ParticleTypes.EXPLOSION) {
			Vfx.flare(level, at.add(0, 0.5, 0), 2.2, 0xFFC070, 6);
			Vfx.wave(level, at, 2.6, 0xFFB060, 9);
		}
		level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, speed);
	}

	/** RGB of a particle type we can draw as glowing shapes (dust uses its own colour), or -1. */
	private static int glowColor(ParticleOptions type) {
		if (type instanceof DustParticleOptions d) {
			Vector3f c = d.getColor();
			return ((int) (Math.min(1f, c.x()) * 255) << 16) | ((int) (Math.min(1f, c.y()) * 255) << 8) | (int) (Math.min(1f, c.z()) * 255);
		}
		if (type == ParticleTypes.FLAME || type == ParticleTypes.SMALL_FLAME || type == ParticleTypes.LAVA) return 0xFF8A30;
		if (type == ParticleTypes.SOUL_FIRE_FLAME || type == ParticleTypes.SOUL) return 0x40E0FF;
		if (type == ParticleTypes.ELECTRIC_SPARK) return 0xBFE8FF;
		if (type == ParticleTypes.END_ROD) return 0xFFF4E0;
		if (type == ParticleTypes.SQUID_INK || type == ParticleTypes.SCULK_SOUL) return 0x6A2CFF;
		if (type == ParticleTypes.REVERSE_PORTAL || type == ParticleTypes.PORTAL || type == ParticleTypes.WITCH) return 0xB060FF;
		if (type == ParticleTypes.DRAGON_BREATH) return 0xE060FF;
		if (type == ParticleTypes.SNOWFLAKE || type == ParticleTypes.ITEM_SNOWBALL) return 0xC8ECFF;
		if (type == ParticleTypes.CRIMSON_SPORE) return 0xFF3030;
		if (type == ParticleTypes.CLOUD || type == ParticleTypes.SWEEP_ATTACK || type == ParticleTypes.CRIT) return 0xFFFFFF;
		if (type == ParticleTypes.HAPPY_VILLAGER || type == ParticleTypes.SPORE_BLOSSOM_AIR) return 0x9AF07A;
		return -1;
	}

	/** A line from a to b: a glowing beam (lightning for sparks) plus a few of the original particles. */
	public static void line(ServerLevel level, ParticleOptions type, Vec3 a, Vec3 b, double step) {
		int glow = glowColor(type);
		if (glow >= 0 && a.distanceToSqr(b) > 0.04) {
			double w = type instanceof DustParticleOptions d ? Math.max(0.18, d.getScale() * 0.28) : type == ParticleTypes.SWEEP_ATTACK ? 0.6 : 0.3;
			if (type == ParticleTypes.ELECTRIC_SPARK) Vfx.bolt(level, a, b, 0.28, glow, 8);
			else Vfx.beam(level, a, b, w, glow, 7);
			if (type instanceof DustParticleOptions) return;
			step *= 3; // keep a sprinkle of the old particles for texture
		}
		double len = a.distanceTo(b);
		Vec3 dir = b.subtract(a).normalize();
		for (double t = 0; t <= len; t += step) {
			Vec3 p = a.add(dir.scale(t));
			level.sendParticles(type, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
		}
	}

	/** A warning circle on the ground that glows (and pulses) for `ticks`, until the attack it warns about lands. */
	public static void telegraph(ServerLevel level, ParticleOptions type, Vec3 center, double radius, int ticks) {
		int glow = glowColor(type);
		Vfx.warn(level, center, radius, glow >= 0 ? glow : 0xFF5050, ticks + 2);
	}

	/** A horizontal ring: a crisp glowing circle on the ground (plus some of the original particles). */
	public static void ring(ServerLevel level, ParticleOptions type, Vec3 center, double radius, int points) {
		int glow = glowColor(type);
		if (glow >= 0) {
			if (type == ParticleTypes.CLOUD) Vfx.wave(level, center, radius, glow, 10);
			else Vfx.ring(level, center, radius, glow, 9);
			if (type instanceof DustParticleOptions) return;
			points = Math.max(4, points / 4);
		}
		for (int i = 0; i < points; i++) {
			double a = Math.PI * 2 * i / points;
			level.sendParticles(type, center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
		}
	}

	// ---------------------------------------------------------------- anime fight effects

	public static final int IMPACT_WHITE = 1, IMPACT_RED = 2, IMPACT_VIOLET = 3, LETTERBOX = 4;
	/** 2.27 screen effects (edge glows drawn by the client, scaled by the player's /ascend fx setting). */
	public static final int SCREEN_DODGE = 5, SCREEN_PERFECT_DODGE = 6, SCREEN_CRIT = 7, SCREEN_BOSS_KILL = 8;

	/** One of the 2.27 screen effects on this player's screen. */
	public static void screen(ServerPlayer p, int kind, float strength) {
		ServerPlayNetworking.send(p, new Payloads.Fx(kind, strength));
	}

	/** Cinematic black bars on this player's screen for some ticks. */
	public static void letterbox(ServerPlayer p, int ticks) {
		ServerPlayNetworking.send(p, new Payloads.Fx(LETTERBOX, ticks));
	}

	/** An impact frame on one player's screen (flash + burst lines). strength ~0.3 light .. 1.0 huge. */
	public static void impact(ServerPlayer p, int kind, float strength) {
		ServerPlayNetworking.send(p, new Payloads.Fx(kind, strength));
	}

	/** Impact frames for everyone near a point. */
	public static void impact(ServerLevel level, Vec3 at, double radius, int kind, float strength) {
		for (ServerPlayer p : level.players()) if (p.position().distanceTo(at) <= radius) impact(p, kind, strength);
	}

	public static DustParticleOptions dust(int rgb, float size) {
		return new DustParticleOptions(new Vector3f(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f), size);
	}

	/**
	 * A crescent slash trail. forward = the direction of the cut (flat), tilt rotates the crescent around
	 * that direction (0 = horizontal sweep, PI/2 = vertical chop). Two colours: bright edge, coloured body.
	 */
	public static void arc(ServerLevel level, Vec3 center, Vec3 forward, double radius, double tilt, int edge, int body) {
		// 2.25: a real glowing crescent (client-drawn) instead of a cloud of dust
		Vfx.slash(level, center, new Vec3(forward.x, 0, forward.z), radius * 1.15, tilt, body);
	}

	/** The old dust-particle arc (kept for reference / low-key uses). */
	public static void dustArc(ServerLevel level, Vec3 center, Vec3 forward, double radius, double tilt, int edge, int body) {
		Vec3 f = new Vec3(forward.x, 0, forward.z);
		f = f.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : f.normalize();
		Vec3 right = new Vec3(-f.z, 0, f.x);
		Vec3 up = new Vec3(0, 1, 0);
		Vec3 side = right.scale(Math.cos(tilt)).add(up.scale(Math.sin(tilt)));
		DustParticleOptions e = dust(edge, 1.3f), b = dust(body, 1.0f);
		for (int i = 0; i <= 22; i++) {
			double a = -1.25 + 2.5 * i / 22.0;
			double thick = Math.cos(a * 1.25); // fatter in the middle, thin at the tips
			for (int layer = 0; layer < 2; layer++) {
				double r = radius - layer * 0.25 * thick;
				Vec3 pt = center.add(side.scale(Math.sin(a) * r)).add(f.scale(Math.cos(a) * r * 0.7));
				level.sendParticles(layer == 0 ? e : b, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
			}
		}
	}

	/** A ghostly afterimage of a body standing at `feet`, made of coloured dust. */
	public static void afterimage(ServerLevel level, Vec3 feet, float yaw, int rgb, int points) {
		DustParticleOptions d = dust(rgb, 0.9f);
		double rad = Math.toRadians(yaw);
		double fx = -Math.sin(rad), fz = Math.cos(rad); // facing
		double rx = -fz, rz = fx;                       // right
		var r = level.random;
		for (int i = 0; i < points; i++) {
			double side, fwd, y;
			int part = i % 5;
			switch (part) {
				case 0 -> { side = (r.nextDouble() - 0.5) * 0.45; fwd = (r.nextDouble() - 0.5) * 0.45; y = 1.5 + r.nextDouble() * 0.45; } // head
				case 1, 2 -> { side = (r.nextDouble() - 0.5) * 0.5; fwd = (r.nextDouble() - 0.5) * 0.22; y = 0.75 + r.nextDouble() * 0.75; } // body
				case 3 -> { side = (r.nextBoolean() ? 0.36 : -0.36) + (r.nextDouble() - 0.5) * 0.12; fwd = 0; y = 0.8 + r.nextDouble() * 0.65; } // arms
				default -> { side = (r.nextBoolean() ? 0.12 : -0.12) + (r.nextDouble() - 0.5) * 0.12; fwd = 0; y = r.nextDouble() * 0.75; } // legs
			}
			level.sendParticles(d, feet.x + rx * side + fx * fwd, feet.y + y, feet.z + rz * side + fz * fwd, 1, 0, 0, 0, 0);
		}
	}

	/** Afterimages that follow an entity for a few ticks (for dashes). */
	public static void trail(ServerLevel level, Entity e, int rgb, int ticks, int every) {
		for (int t = 0; t < ticks; t += every) {
			later(t, () -> {
				if (e.isAlive()) afterimage(level, e.position(), e.getYRot(), rgb, 22);
			});
		}
	}

	// ---------------------------------------------------------------- scheduler

	private record Task(long runAt, Runnable action) {}

	private static final List<Task> TASKS = new ArrayList<>();
	private static long now;

	/** Run something a number of ticks from now (on the server thread). */
	public static void later(int ticks, Runnable action) {
		TASKS.add(new Task(now + Math.max(1, ticks), action));
	}

	static void tickScheduler(long serverTick) {
		now = serverTick;
		if (TASKS.isEmpty()) return;
		List<Task> due = new ArrayList<>();
		TASKS.removeIf(t -> {
			if (t.runAt() <= serverTick) {
				due.add(t);
				return true;
			}
			return false;
		});
		for (Task t : due) {
			try {
				t.action().run();
			} catch (Exception e) {
				Ascend.LOG.error("[Ascend] scheduled task failed", e);
			}
		}
	}

	static void clearScheduler() {
		TASKS.clear();
	}
}
