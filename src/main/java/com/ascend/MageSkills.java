package com.ascend;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Archmage: Flame Lance (Z), Chain Lightning (X), Meteor (C). */
public final class MageSkills {
	private MageSkills() {}

	public static boolean use(ServerPlayer p, PlayerData d, int slot) {
		return switch (slot) {
			case Formulas.SKILL_A -> flameLance(p, d);
			case Formulas.SKILL_B -> chainLightning(p, d);
			case Formulas.ULTIMATE -> meteor(p, d);
			default -> false;
		};
	}

	// ---------------------------------------------------------------- Flame Lance

	private static boolean flameLance(ServerPlayer p, PlayerData d) {
		ServerLevel level = p.serverLevel();
		Vec3 start = p.getEyePosition().add(p.getLookAngle().scale(0.5));
		LivingEntity target = Combat.lookTarget(p, 32);
		Vec3 end = target != null ? target.position().add(0, target.getBbHeight() / 2, 0) : Combat.lookBlock(p, 32);

		Skills.shout(p, "Flame Lance", Fx.GOLD);
		Fx.sound(p, SoundEvents.BLAZE_SHOOT, 1f, 1.2f);
		// a lance of fire flies to the target (2.5 blocks a tick), then bursts
		double dist = start.distanceTo(end);
		int travel = Math.max(1, (int) Math.ceil(dist / 2.5));
		Vec3 vel = end.subtract(start).normalize().scale(dist / travel);
		// launched on the thrust of the arm (3 ticks into the pose)
		Fx.later(3, () -> {
			Vfx.flare(level, start, 0.8, 0xFFB040, 4);
			Vfx.orb(level, start, vel, 0.55, 0xFF7A20, travel);
		});
		final LivingEntity hitTarget = target;
		Fx.later(3 + travel, () -> {
			Vfx.flare(level, end, 1.8, 0xFF8A30, 7);
			Vfx.wave(level, end.add(0, -0.5, 0), 2.2, 0xFF7A20, 9);
			Vfx.burst(level, end, 8, 0.7, 0.9, 0xFFB040);
			Fx.particles(level, ParticleTypes.LAVA, end, 4, 0.3, 0.1);
			if (hitTarget != null && hitTarget.isAlive()) {
				Combat.skillDamage(p, hitTarget, Formulas.magicPower(d) * 1.3f);
				hitTarget.igniteForSeconds(5f);
			}
		});
		return true;
	}

	// ---------------------------------------------------------------- Chain Lightning

	private static boolean chainLightning(ServerPlayer p, PlayerData d) {
		ServerLevel level = p.serverLevel();
		LivingEntity first = Combat.lookTarget(p, 24);
		if (first == null) {
			List<LivingEntity> near = Combat.enemiesNear(p, p.position(), 16);
			if (near.isEmpty()) {
				Fx.bar(p, "No target", Fx.RED);
				return false;
			}
			first = near.get(0);
		}

		Skills.shout(p, "Chain Lightning", Fx.BLUE);
		List<LivingEntity> chain = new ArrayList<>();
		chain.add(first);
		LivingEntity current = first;
		while (chain.size() < 5) {
			LivingEntity next = null;
			for (LivingEntity e : Combat.enemiesNear(p, current.position(), 7)) {
				if (!chain.contains(e)) {
					next = e;
					break;
				}
			}
			if (next == null) break;
			chain.add(next);
			current = next;
		}

		LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
		if (bolt != null) {
			bolt.moveTo(first.getX(), first.getY(), first.getZ(), 0, 0);
			bolt.setVisualOnly(true);
			level.addFreshEntity(bolt);
		}

		float damage = Formulas.magicPower(d) * 1.1f;
		Vec3 from = p.getEyePosition();
		for (LivingEntity e : chain) {
			Vec3 to = e.position().add(0, e.getBbHeight() / 2, 0);
			Vfx.bolt(level, from, to, 0.35, 0x9AD8FF, 9);
			Vfx.hit(level, to, 0xBFE8FF, 1.0);
			Combat.skillDamage(p, e, damage);
			damage *= 0.85f;
			from = to;
		}
		Fx.sound(p, SoundEvents.TRIDENT_THUNDER, 0.6f, 1.4f);
		Fx.impact(p, Fx.IMPACT_WHITE, 0.4f);
		return true;
	}

	// ---------------------------------------------------------------- Meteor (ultimate)

	static boolean meteor(ServerPlayer p, PlayerData d) {
		ServerLevel level = p.serverLevel();
		Vec3 target = Combat.lookBlock(p, 40);
		float damage = Formulas.magicPower(d) * 4f;

		Fx.system(p, "[Ultimate]", "Meteor", Fx.GOLD);
		Skills.shout(p, "Meteor", Fx.GOLD);
		Fx.sound(level, target, SoundEvents.BEACON_ACTIVATE, 1.5f, 0.5f);

		// a burning circle on the ground, and a meteor falling out of the sky onto it
		Vfx.warn(level, target, 6, 0xFF6020, 34);
		Vfx.orb(level, target.add(0, 30, 0), new Vec3(0, -30 / 31.0, 0), 2.6, 0xFF6A20, 31);
		for (int i = 0; i < 30; i += 3) {
			final int step = i;
			Fx.later(i, () -> Fx.particles(level, ParticleTypes.LARGE_SMOKE, target.add(0, 30 - step + 1.5, 0), 6, 0.6, 0.02));
		}
		Fx.later(32, () -> {
			level.explode(p, target.x, target.y, target.z, 4f, Level.ExplosionInteraction.NONE);
			Fx.particles(level, ParticleTypes.EXPLOSION_EMITTER, target, 1, 1, 0);
			Vfx.flare(level, target.add(0, 1, 0), 6, 0xFFB040, 9);
			Vfx.wave(level, target, 9, 0xFF6A20, 16);
			Vfx.wave(level, target, 5, 0xFFE0A0, 10);
			Vfx.pillar(level, target, 9, 2.4, 0xFF7A20, 12);
			Vfx.burst(level, target.add(0, 1, 0), 18, 1.1, 1.6, 0xFFB040);
			Fx.particles(level, ParticleTypes.LAVA, target, 20, 2.5, 0.3);
			Fx.shake(level, target, 40, 2.5f);
			Fx.impact(level, target, 48, Fx.IMPACT_WHITE, 0.85f);
			for (LivingEntity e : Combat.enemiesNear(p, target, 6.5)) {
				Combat.skillDamage(p, e, damage);
				e.igniteForSeconds(6f);
			}
		});
		return true;
	}
}
