package com.ascend;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Blade Master: Dash Slash (Z), Thousand Cuts (X), Heaven Splitter (C). */
public final class BladeSkills {
	private BladeSkills() {}

	public static boolean use(ServerPlayer p, PlayerData d, int slot) {
		return switch (slot) {
			case Formulas.SKILL_A -> dashSlash(p, d);
			case Formulas.SKILL_B -> thousandCuts(p, d);
			case Formulas.ULTIMATE -> heavenSplitter(p, d);
			default -> false;
		};
	}

	private static Vec3 flatLook(ServerPlayer p) {
		Vec3 look = p.getLookAngle();
		Vec3 flat = new Vec3(look.x, 0, look.z);
		return flat.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : flat.normalize();
	}

	/** Enemies within `width` of the line from a to b. */
	private static List<LivingEntity> alongLine(ServerPlayer p, Vec3 a, Vec3 b, double width) {
		AABB box = new AABB(a, b).inflate(width + 1);
		Vec3 ab = b.subtract(a);
		double len2 = ab.lengthSqr();
		return p.serverLevel().getEntitiesOfClass(LivingEntity.class, box, e -> {
			if (!Combat.isHostile(p, e)) return false;
			Vec3 c = e.position().add(0, e.getBbHeight() / 2, 0);
			double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, c.subtract(a).dot(ab) / len2));
			Vec3 closest = a.add(ab.scale(t));
			double dx = c.x - closest.x, dz = c.z - closest.z;
			boolean nearLine = Math.sqrt(dx * dx + dz * dz) <= width + e.getBbWidth() / 2;
			boolean heightOk = closest.y >= e.getY() - 1.5 && closest.y <= e.getY() + e.getBbHeight() + 1.5;
			return nearLine && heightOk;
		});
	}

	// ---------------------------------------------------------------- Dash Slash

	private static boolean dashSlash(ServerPlayer p, PlayerData d) {
		ServerLevel level = p.serverLevel();
		Vec3 dir = flatLook(p);
		Vec3 start = p.position().add(0, 1, 0);
		Vec3 end = start.add(dir.scale(8));
		float damage = Formulas.physPower(d) * 1.3f;

		p.setDeltaMovement(dir.x * 2.6, 0.25, dir.z * 2.6);
		p.hurtMarked = true;
		d.noFall = 30;

		Skills.shout(p, "Dash Slash", Fx.RED);
		Fx.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 0.8f);
		Fx.sound(p, SoundEvents.TRIDENT_RIPTIDE_1, 0.8f, 1.4f);
		// 2.25 effects: a kick of dust, a streak of red light along the dash, speed lines, then the cut itself
		Vfx.wave(level, p.position(), 1.8, 0xFFFFFF, 8);
		Vfx.beam(level, start, end, 0.45, 0xFF4848, 7);
		for (int i = 0; i < 6; i++) {
			Vec3 at = start.add(dir.scale(level.random.nextDouble() * 8)).add((level.random.nextDouble() - 0.5) * 1.6, (level.random.nextDouble() - 0.5) * 1.4, (level.random.nextDouble() - 0.5) * 1.6);
			Vfx.streak(level, at, dir.scale(-1.2), 1.6, 0xFFD0D0, 6);
		}
		Fx.trail(level, p, 0xFF6B6B, 8, 2);
		Fx.later(3, () -> Vfx.slash(level, p.position().add(0, 1.1, 0).add(dir.scale(0.8)), dir, 2.8, -0.35, 0xFF4040));

		// Hit everything on the dash line now, then keep checking along the path you actually travel
		// for 8 ticks (so mobs that step in, or that you dash into at an angle, still get cut). Each enemy once.
		java.util.Set<java.util.UUID> cut = new java.util.HashSet<>();
		slashAlong(p, start, end, damage, dir, cut);
		Vec3[] last = {start};
		for (int t = 1; t <= 8; t++) {
			Fx.later(t, () -> {
				if (!p.isAlive()) return;
				Vec3 now = p.position().add(0, 1, 0);
				slashAlong(p, last[0], now.add(dir.scale(1.5)), damage, dir, cut);
				last[0] = now;
			});
		}
		return true;
	}

	private static void slashAlong(ServerPlayer p, Vec3 a, Vec3 b, float damage, Vec3 dir, java.util.Set<java.util.UUID> cut) {
		boolean any = false;
		for (LivingEntity e : alongLine(p, a, b, 2.0)) {
			if (!cut.add(e.getUUID())) continue;
			Combat.skillDamage(p, e, damage);
			e.knockback(0.6, -dir.x, -dir.z);
			Vfx.hit(p.serverLevel(), e.position().add(0, e.getBbHeight() * 0.6, 0), 0xFF5050, 1.1);
			any = true;
		}
		if (any) Fx.impact(p, Fx.IMPACT_WHITE, 0.45f);
	}

	// ---------------------------------------------------------------- Thousand Cuts

	private static boolean thousandCuts(ServerPlayer p, PlayerData d) {
		ServerLevel level = p.serverLevel();
		float damage = Formulas.physPower(d) * 0.45f;
		Skills.shout(p, "Thousand Cuts", Fx.RED);
		for (int i = 0; i < 8; i++) {
			final int hit = i;
			Fx.later(i * 4, () -> {
				if (!p.isAlive()) return;
				Vec3 look = flatLook(p);
				Vec3 center = p.position().add(look.scale(2)).add(0, 1, 0);
				p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
				// each cut at a new angle, alternating sides, slightly offset - a storm of crescents
				Vec3 off = new Vec3((level.random.nextDouble() - 0.5) * 0.8, (level.random.nextDouble() - 0.5) * 0.6, (level.random.nextDouble() - 0.5) * 0.8);
				// right arm (forehand) then left arm (backhand), like the Flurry pose
				double tilt = (0.2 + level.random.nextDouble() * 0.8) * (level.random.nextBoolean() ? 1 : -1) + (hit % 2 == 0 ? 0 : Math.PI);
				Vfx.slash(level, center.add(off), look, 2.2, tilt, hit % 2 == 0 ? 0xFF3A3A : 0xFF9A9A);
				if (hit == 7) Vfx.wave(level, p.position().add(look.scale(2)), 3.5, 0xFF6060, 10);
				Fx.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, 1.0f + hit * 0.1f);
				for (LivingEntity e : Combat.enemiesNear(p, p.position(), 4.5)) {
					Vec3 to = e.position().subtract(p.position()).normalize();
					if (to.x * look.x + to.z * look.z > 0.2) {
						Combat.skillDamage(p, e, damage);
						Vfx.hit(level, e.position().add(0, e.getBbHeight() * 0.6, 0), 0xFF6060, 0.8);
					}
				}
			});
		}
		return true;
	}

	// ---------------------------------------------------------------- Heaven Splitter (ultimate)

	static boolean heavenSplitter(ServerPlayer p, PlayerData d) {
		ServerLevel level = p.serverLevel();
		Fx.system(p, "[Ultimate]", "Heaven Splitter", Fx.RED);
		Fx.sound(p, SoundEvents.BEACON_POWER_SELECT, 1f, 0.5f);
		Fx.particles(level, ParticleTypes.ELECTRIC_SPARK, p.position().add(0, 1, 0), 60, 0.8, 0.2);
		// energy gathers: a golden circle under you, light gathering on the raised sword
		Vfx.warn(level, p.position(), 3.2, 0xFFD27A, 14);
		Vfx.pillar(level, p.position(), 4, 0.7, 0xFFE0A0, 14);
		for (int i = 0; i < 12; i += 3) {
			final int k = i;
			Fx.later(i, () -> Vfx.flare(level, p.position().add(0, 2.6, 0), 0.6 + k * 0.08, 0xFFE0A0, 4));
		}
		float damage = Formulas.physPower(d) * 3.5f;

		Fx.later(12, () -> {
			if (!p.isAlive()) return;
			Vec3 dir = flatLook(p);
			Vec3 start = p.position().add(0, 1, 0);
			Vec3 end = start.add(dir.scale(24));
			Skills.shout(p, "Heaven Splitter", Fx.RED);
			Fx.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.5f, 0.5f);
			Fx.sound(level, start, SoundEvents.GENERIC_EXPLODE, 1f, 0.6f);
			Fx.shake(level, start, 32, 2.0f);
			// a colossal vertical cut, then the world splits along a line of light
			Vfx.slash(level, start.add(dir.scale(2)), dir, 5.5, Math.PI / 2, 0xFFB060);
			Vfx.beam(level, start, end, 2.6, 0xFFD27A, 14);
			Vfx.beam(level, start.add(0, -0.9, 0), end.add(0, -0.9, 0), 1.2, 0xFFFFFF, 18);
			Vfx.wave(level, p.position(), 5, 0xFFD27A, 12);
			for (int i = 0; i < 8; i++) {
				final int k = i;
				Fx.later(i, () -> {
					Vec3 at = start.add(dir.scale(3 + k * 2.6));
					Vfx.flare(level, at, 1.6, 0xFFB060, 6);
					Vfx.burst(level, at, 3, 0.6, 1.0, 0xFFE0A0);
				});
			}
			Fx.impact(p, Fx.IMPACT_WHITE, 0.9f);
			Set<LivingEntity> hit = new HashSet<>(alongLine(p, start, end, 3.0));
			for (LivingEntity e : hit) {
				Combat.skillDamage(p, e, damage);
				Vfx.hit(level, e.position().add(0, e.getBbHeight() * 0.6, 0), 0xFFD27A, 1.6);
				e.knockback(1.2, -dir.x, -dir.z);
			}
		});
		return true;
	}
}
