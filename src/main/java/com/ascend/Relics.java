package com.ascend;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/** On-hit effects of the Abyss relic weapons (see Gear.RelicWeapon). Only players trigger them. */
public final class Relics {
	private Relics() {}

	public static void onHit(ServerLevel level, Gear.Relic kind, LivingEntity target, LivingEntity attacker) {
		if (!(attacker instanceof ServerPlayer p) || Combat.inSkill) return;
		float base = (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE);
		Vec3 at = target.position().add(0, target.getBbHeight() * 0.6, 0);
		switch (kind) {
			case PRISM -> {
				if (p.getRandom().nextFloat() >= 0.3f) return;
				List<LivingEntity> near = Combat.enemiesNear(p, target.position(), 5);
				int hits = 0;
				for (LivingEntity e : near) {
					if (e == target || hits >= 2) continue;
					beam(level, at, e.position().add(0, e.getBbHeight() * 0.6, 0), new Vector3f(0.95f, 0.6f, 1f));
					Combat.skillDamage(p, e, base * 0.6f);
					hits++;
				}
				Fx.particles(level, ParticleTypes.END_ROD, at, 8, 0.3, 0.05);
				Fx.sound(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.4f);
			}
			case FROST -> {
				boolean slowed = target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
				Combat.give(target, MobEffects.MOVEMENT_SLOWDOWN, 60, 1);
				target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 60, target.getTicksFrozen() + 50));
				Fx.particles(level, ParticleTypes.SNOWFLAKE, at, 10, 0.3, 0.02);
				if (slowed) {
					Combat.skillDamage(p, target, 4f);
					Fx.particles(level, ParticleTypes.ITEM_SNOWBALL, at, 12, 0.3, 0.1);
					Fx.sound(level, at, SoundEvents.GLASS_BREAK, 0.8f, 1.5f);
				}
			}
			case SPORE -> {
				boolean poisoned = target.hasEffect(MobEffects.POISON);
				Combat.give(target, MobEffects.POISON, 80, 1);
				Fx.particles(level, ParticleTypes.SPORE_BLOSSOM_AIR, at, 14, 0.4, 0.02);
				if (poisoned) {
					p.heal(3f);
					Fx.particles(level, ParticleTypes.HAPPY_VILLAGER, p.position().add(0, 1, 0), 5, 0.4, 0);
				}
			}
			case VOID -> {
				Combat.give(target, MobEffects.WITHER, 60, 1);
				float rend = Math.min(40f, target.getMaxHealth() * 0.06f);
				target.invulnerableTime = 0;
				target.hurt(level.damageSources().indirectMagic(p, p), rend); // magic damage ignores armour
				Fx.particles(level, ParticleTypes.REVERSE_PORTAL, at, 16, 0.3, 0.05);
				Fx.sound(level, at, SoundEvents.ENDERMAN_HURT, 0.5f, 0.5f);
			}
			case NEON -> {
				List<LivingEntity> near = Combat.enemiesNear(p, target.position(), 6);
				Vec3 from = at;
				int hits = 0;
				for (LivingEntity e : near) {
					if (e == target || hits >= 2) continue;
					Vec3 to = e.position().add(0, e.getBbHeight() * 0.6, 0);
					beam(level, from, to, hits == 0 ? new Vector3f(0.2f, 0.95f, 1f) : new Vector3f(1f, 0.2f, 0.8f));
					Combat.skillDamage(p, e, base * 0.35f);
					Combat.give(e, MobEffects.GLOWING, 100, 0);
					from = to;
					hits++;
				}
				Combat.give(target, MobEffects.GLOWING, 100, 0);
				Fx.particles(level, ParticleTypes.ELECTRIC_SPARK, at, 12, 0.3, 0.2);
				if (hits > 0) Fx.sound(level, at, SoundEvents.BEACON_DEACTIVATE, 0.6f, 2f);
			}
		}
	}

	private static void beam(ServerLevel level, Vec3 a, Vec3 b, Vector3f rgb) {
		DustParticleOptions dust = new DustParticleOptions(rgb, 1.2f);
		int steps = (int) Math.max(2, a.distanceTo(b) * 4);
		for (int i = 0; i <= steps; i++) {
			Vec3 v = a.lerp(b, i / (double) steps);
			level.sendParticles(dust, v.x, v.y, v.z, 1, 0.02, 0.02, 0.02, 0);
		}
	}
}
