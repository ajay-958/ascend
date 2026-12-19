package com.ascend;

import com.ascend.entity.ModEntities;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;

/**
 * One fighting style per normal mob (2.19). Each mob has a single signature trick that fits its biome, like the
 * Enderman's teleporting; full move lists stay with the bosses. Styles run from three hooks: a tick every
 * 5 game ticks (see {@link #tick}), hits the mob lands (arrows included) and hits it takes.
 */
public final class MobStyles {
	private MobStyles() {}

	private static final class State {
		int cd = 20;      // cooldown in 5-tick steps
		long lastSwing;   // game time of the mob's last swing (Skeleton Warrior's shield)
		int hurtCd;
	}

	private static final Map<Mob, State> STATE = new WeakHashMap<>();
	private static java.util.Set<EntityType<?>> styled;

	private static boolean styled(Mob m) {
		if (styled == null) styled = java.util.Set.of(ModEntities.GOBLIN, ModEntities.GOBLIN_ARCHER, ModEntities.BROOD_SPIDER, ModEntities.GHOUL,
				ModEntities.SKELETON_WARRIOR, ModEntities.HELL_KNIGHT, ModEntities.ORC_GRUNT, ModEntities.DEMON_IMP, ModEntities.DRAGONKIN,
				ModEntities.DRAGONKIN_ARCHER, ModEntities.CRYSTAL_GOLEM, ModEntities.PRISM_CRAWLER, ModEntities.FROST_REVENANT, ModEntities.RIME_ARCHER,
				ModEntities.SPORELING, ModEntities.MYCONID_BRUTE, ModEntities.VOID_CASTER, ModEntities.NEON_CRAWLER, ModEntities.NEON_LURKER,
				ModEntities.DEMON_LEGIONNAIRE, ModEntities.HELLFIRE_ARCHER, ModEntities.ICE_ELF_ARCHER, ModEntities.FROST_GIANT,
				ModEntities.FALLEN_ANGEL_KNIGHT, ModEntities.SERAPH_CASTER, ModEntities.GLASS_LYNX, ModEntities.RIME_WOLF, ModEntities.GLOW_MANTIS,
				ModEntities.RIFTMAW, ModEntities.ASH_STALKER, ModEntities.RIME_PROWLER, ModEntities.RIFT_HOUND, ModEntities.SHARDBACK,
				ModEntities.AURORA_BEAR, ModEntities.SPORE_TOAD, ModEntities.VOID_STRIDER, ModEntities.CINDER_RHINO, ModEntities.GLACIER_MAMMOTH,
				ModEntities.ASTRAL_RAM);
		return styled.contains(m.getType());
	}

	private static State st(Mob m) {
		return STATE.computeIfAbsent(m, k -> {
			State s = new State();
			s.cd = 8 + k.getRandom().nextInt(16); // don't all fire at once
			return s;
		});
	}

	private static float dmg(Mob m, float k) {
		return (float) Math.max(2, m.getAttributeValue(Attributes.ATTACK_DAMAGE) * k);
	}

	private static boolean is(Mob m, EntityType<?>... types) {
		for (EntityType<?> t : types) if (m.getType() == t) return true;
		return false;
	}

	private static List<ServerPlayer> playersNear(ServerLevel level, Vec3 at, double r) {
		List<ServerPlayer> out = new ArrayList<>();
		for (ServerPlayer p : level.players())
			if (p.isAlive() && !p.isSpectator() && !p.isCreative() && p.position().distanceTo(at) <= r) out.add(p);
		return out;
	}

	private static void push(LivingEntity e, Vec3 dir, double h, double up) {
		e.setDeltaMovement(dir.x * h, up, dir.z * h);
		e.hurtMarked = true;
	}

	private static Vec3 flat(Vec3 v) {
		Vec3 f = new Vec3(v.x, 0, v.z);
		return f.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : f.normalize();
	}

	// ================================================================ the tick

	public static void tick(MinecraftServer server, long tick) {
		if (tick % 5 != 0) return;
		for (ServerLevel level : server.getAllLevels()) {
			for (Entity e : level.getAllEntities()) {
				if (!(e instanceof Mob m) || !m.isAlive() || m.isNoAi() || !styled(m)) continue;
				if (m.swinging && is(m, ModEntities.SKELETON_WARRIOR)) st(m).lastSwing = level.getGameTime();
				LivingEntity t = m.getTarget();
				// the Prism Crawler and Glass Lynx fade while they stalk, even before they reach you
				if (is(m, ModEntities.PRISM_CRAWLER, ModEntities.GLASS_LYNX)) stalk(level, m, t);
				if (is(m, ModEntities.NEON_LURKER)) lurk(level, m, t);
				if (t == null || !t.isAlive() || t.level() != level) continue;
				State s = st(m);
				if (s.hurtCd > 0) s.hurtCd--;
				if (--s.cd > 0) continue;
				int next = style(level, m, t, m.distanceTo(t));
				s.cd = next > 0 ? next : 2; // nothing fired: look again in 10 ticks
			}
		}
	}

	/** Runs the mob's signature move if it can; returns the cooldown (in 5-tick steps) or 0 if nothing happened. */
	private static int style(ServerLevel level, Mob m, LivingEntity t, double d) {
		boolean sees = m.hasLineOfSight(t);
		var type = m.getType();
		// ---------------------------------------------------------------- Gate monsters
		if (type == ModEntities.GOBLIN_ARCHER && d < 16 && sees && m instanceof RangedAttackMob r) { // a quick 3-arrow volley
			for (int i = 1; i <= 2; i++)
				Fx.later(i * 4, () -> {
					if (m.isAlive() && t.isAlive()) r.performRangedAttack(t, 1f);
				});
			return 20;
		}
		if (type == ModEntities.BROOD_SPIDER && d > 3 && d < 12 && sees) { // web spit: slows you before the bite
			bolt(level, m, t, false, 0.9, ParticleTypes.ITEM_COBWEB, 30, (v, at) -> {
				v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2), m);
				Fx.particles(level, ParticleTypes.ITEM_COBWEB, at, 15, 0.4, 0.02);
			});
			Fx.sound(m, ModSounds.WEB_SPIT, 1f, 1.1f);
			return 24;
		}
		if (type == ModEntities.GHOUL && d > 2.5 && d < 7 && m.onGround()) { // leaps onto you
			Vec3 dir = flat(t.position().subtract(m.position()));
			push(m, dir, 0.9, 0.42);
			Fx.sound(m, SoundEvents.ZOMBIE_VILLAGER_STEP, 1f, 0.6f);
			return 20;
		}
		if (type == ModEntities.HELL_KNIGHT && d > 4 && d < 14 && sees) { // flaming charge
			charge(level, m, t, 1.25, 8, 2.2f, 1.1f, true, 0xFF6A20);
			return 28;
		}
		if (type == ModEntities.ORC_GRUNT && d < 3.5) { // ground stomp
			stomp(level, m, 3.5, dmg(m, 0.7f), 1.1, 0.45, ParticleTypes.CAMPFIRE_COSY_SMOKE, false);
			return 20;
		}
		if (type == ModEntities.DEMON_IMP && d > 3 && d < 16 && sees) { // hops around throwing fireballs
			if (m.onGround() && m.getRandom().nextBoolean()) push(m, flat(new Vec3(m.getRandom().nextGaussian(), 0, m.getRandom().nextGaussian())), 0.4, 0.45);
			bolt(level, m, t, false, 0.8, ParticleTypes.FLAME, 30, (v, at) -> {
				v.hurt(m.damageSources().mobAttack(m), dmg(m, 0.8f));
				v.igniteForSeconds(3);
				Fx.particles(level, ParticleTypes.FLAME, at, 12, 0.3, 0.05);
			});
			Fx.sound(m, ModSounds.FIRE_BURST, 0.8f, 1.5f);
			return 12;
		}
		if (type == ModEntities.DRAGONKIN && d < 6 && sees) { // fire breath in a cone
			Fx.sound(m, ModSounds.FIRE_BURST, 1f, 0.9f);
			for (int k = 0; k < 6; k++)
				Fx.later(k * 4, () -> {
					if (!m.isAlive()) return;
					Vec3 look = flat(m.getLookAngle()), eye = m.getEyePosition();
					for (int i = 0; i < 8; i++) {
						Vec3 v = look.add(m.getRandom().nextGaussian() * 0.25, m.getRandom().nextGaussian() * 0.1, m.getRandom().nextGaussian() * 0.25);
						level.sendParticles(ParticleTypes.FLAME, eye.x, eye.y - 0.2, eye.z, 0, v.x, v.y, v.z, 0.35);
					}
					for (ServerPlayer p : playersNear(level, m.position(), 6)) {
						Vec3 to = flat(p.position().subtract(m.position()));
						if (to.dot(look) > 0.6) {
							p.hurt(m.damageSources().mobAttack(m), dmg(m, 0.35f));
							p.igniteForSeconds(3);
						}
					}
				});
			return 28;
		}
		// ---------------------------------------------------------------- The Abyss
		if (type == ModEntities.FROST_REVENANT && d > 3 && d < 16 && sees) { // shoots ice shards that slow you
			bolt(level, m, t, false, 1.0, ParticleTypes.SNOWFLAKE, 24, (v, at) -> {
				v.hurt(m.damageSources().freeze(), dmg(m, 0.8f));
				v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), m);
				v.setTicksFrozen(Math.max(v.getTicksFrozen(), 120));
				Fx.particles(level, ParticleTypes.ITEM_SNOWBALL, at, 14, 0.3, 0.05);
				Fx.sound(level, at, SoundEvents.GLASS_BREAK, 0.6f, 1.6f);
			});
			Fx.sound(m, ModSounds.ICE_SHARD, 1f, 1.1f);
			return 12;
		}
		if (type == ModEntities.SPORELING && d < 2.8) { // a poison spore cloud
			sporeCloud(level, m.position(), 2.2f, 80);
			return 24;
		}
		if (type == ModEntities.MYCONID_BRUTE && d < 3.5) { // spore slam: knocks you up and leaves a toxic patch
			stomp(level, m, 3.5, dmg(m, 0.8f), 0.4, 0.85, ParticleTypes.SPORE_BLOSSOM_AIR, false);
			sporeCloud(level, m.position(), 3f, 100);
			return 28;
		}
		if (type == ModEntities.VOID_CASTER && d < 18 && sees) { // slow homing void orbs
			bolt(level, m, t, true, 0.45, ParticleTypes.PORTAL, 70, (v, at) -> {
				v.hurt(m.damageSources().indirectMagic(m, m), dmg(m, 1.1f) + 3);
				v.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 0), m);
				Fx.particles(level, ParticleTypes.REVERSE_PORTAL, at, 30, 0.4, 0.1);
			});
			Fx.sound(m, ModSounds.VOID_ORB, 1f, 1f);
			return 16;
		}
		if (type == ModEntities.NEON_CRAWLER) { // climbs up and drops on you from above
			double dy = m.getY() - t.getY();
			if (dy > 2.5 && Math.hypot(m.getX() - t.getX(), m.getZ() - t.getZ()) < 4) {
				Vec3 dir = flat(t.position().subtract(m.position()));
				push(m, dir, 0.35, -0.6);
				Fx.later(8, () -> {
					if (m.isAlive() && m.distanceTo(t) < 2.2) {
						t.hurt(m.damageSources().mobAttack(m), dmg(m, 1.2f));
						t.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), m);
						Fx.particles(level, ParticleTypes.GLOW, t.position().add(0, 1, 0), 20, 0.4, 0.05);
					}
				});
				return 20;
			}
			if (d < 5 && d > 2 && m.onGround()) {
				push(m, flat(t.position().subtract(m.position())), 0.7, 0.5);
				return 16;
			}
			return 0;
		}
		// ---------------------------------------------------------------- the Monarchs' Domain
		if (type == ModEntities.DEMON_LEGIONNAIRE && d > 4 && d < 12 && sees) { // shield charge
			m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 2));
			charge(level, m, t, 1.15, 8, 2.2f, 1.0f, false, 0xC03020);
			return 26;
		}
		if (type == ModEntities.ICE_ELF_ARCHER && d < 6) { // keeps its distance
			Vec3 away = flat(m.position().subtract(t.position()));
			if (m.onGround()) push(m, away, 0.8, 0.42);
			return 8;
		}
		if (type == ModEntities.FROST_GIANT && d > 6 && d < 20 && sees) { // throws an ice boulder
			Anims.play(m, Anim.SLAM);
			Fx.later(8, () -> {
				if (!m.isAlive() || !t.isAlive()) return;
				Vec3 aim = t.position();
				lob(level, m, aim, 20, (at) -> {
					Fx.particles(level, ParticleTypes.ITEM_SNOWBALL, at, 40, 0.8, 0.1);
					Fx.particles(level, ParticleTypes.SNOWFLAKE, at, 30, 1.2, 0.05);
					Fx.sound(level, at, ModSounds.ICE_SHARD, 1.5f, 0.6f);
					for (ServerPlayer p : playersNear(level, at, 2.6)) {
						p.hurt(m.damageSources().mobAttack(m), dmg(m, 1.0f));
						p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), m);
					}
				});
			});
			return 30;
		}
		if (type == ModEntities.FALLEN_ANGEL_KNIGHT && d > 3 && d < 14 && m.onGround()) { // flies up, then dives down on you
			push(m, Vec3.ZERO, 0, 1.25);
			Fx.particles(level, ParticleTypes.END_ROD, m.position(), 20, 0.4, 0.1);
			Fx.sound(m, SoundEvents.PHANTOM_FLAP, 1.2f, 0.8f);
			Fx.later(14, () -> {
				if (!m.isAlive() || !t.isAlive()) return;
				Vec3 to = t.position().subtract(m.position());
				m.setDeltaMovement(to.normalize().scale(1.6));
				m.hurtMarked = true;
				m.fallDistance = 0;
				Fx.later(8, () -> {
					if (!m.isAlive()) return;
					m.fallDistance = 0;
					Fx.telegraph(level, ParticleTypes.END_ROD, m.position().add(0, 0.2, 0), 2.5, 15); // 2.26: glows until the hit lands
					for (ServerPlayer p : playersNear(level, m.position(), 2.6)) p.hurt(m.damageSources().mobAttack(m), dmg(m, 1.2f));
				});
			});
			return 32;
		}
		if (type == ModEntities.SERAPH_CASTER && d < 20 && sees) { // a lance of light: a line appears, then the beam
			Vec3 from = m.getEyePosition(), to = t.position().add(0, 1, 0);
			Fx.line(level, ParticleTypes.END_ROD, from, to, 0.8);
			Fx.sound(m, ModSounds.LIGHT_LANCE, 1f, 1f);
			Fx.later(15, () -> {
				if (!m.isAlive()) return;
				Fx.line(level, ParticleTypes.FLASH, from, to, 2.5);
				Fx.line(level, Fx.dust(0xFFF4C0, 1.6f), from, to, 0.3);
				Fx.sound(level, to, SoundEvents.FIREWORK_ROCKET_BLAST, 1f, 1.6f);
				for (ServerPlayer p : playersNear(level, from, 22))
					if (distToSegment(p.position().add(0, 1, 0), from, to) < 1.1)
						p.hurt(m.damageSources().indirectMagic(m, m), dmg(m, 1.2f) + 3);
			});
			return 18;
		}
		// ---------------------------------------------------------------- predators
		if (type == ModEntities.RIME_WOLF) { // a howl that spurs on its pack
			Fx.sound(m, SoundEvents.WOLF_HOWL, 1.5f, 0.8f);
			for (Mob w : level.getEntitiesOfClass(Mob.class, m.getBoundingBox().inflate(12), x -> x.getType() == ModEntities.RIME_WOLF)) {
				w.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 1));
				w.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 120, 0));
				Fx.particles(level, ParticleTypes.SNOWFLAKE, w.position().add(0, 1, 0), 10, 0.4, 0.02);
			}
			return 60;
		}
		if (type == ModEntities.GLOW_MANTIS && d < 6) { // a blinding flash
			level.sendParticles(ParticleTypes.FLASH, m.getX(), m.getY() + 1, m.getZ(), 1, 0, 0, 0, 0);
			Fx.particles(level, ParticleTypes.GLOW, m.position().add(0, 1, 0), 30, 0.8, 0.1);
			Fx.sound(m, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5f, 1.8f);
			for (ServerPlayer p : playersNear(level, m.position(), 6)) p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0), m);
			return 36;
		}
		if (type == ModEntities.RIFTMAW && d > 3 && d < 9 && sees) { // a bite that drags you in
			Vec3 pull = flat(m.position().subtract(t.position()));
			push(t, pull, 1.3, 0.3);
			Fx.line(level, ParticleTypes.REVERSE_PORTAL, m.getEyePosition(), t.position().add(0, 1, 0), 0.5);
			Fx.sound(m, SoundEvents.EVOKER_FANGS_ATTACK, 1.2f, 0.6f);
			Fx.later(8, () -> {
				if (m.isAlive() && m.distanceTo(t) < 3) m.doHurtTarget(t);
			});
			return 24;
		}
		if (type == ModEntities.ASH_STALKER && d > 4 && d < 12 && sees) { // ember dash that leaves fire behind
			Vec3 start = m.position();
			charge(level, m, t, 1.4, 6, 1.8f, 0.9f, true, 0xFF7A30);
			Fx.later(6, () -> {
				Vec3 end = m.position();
				for (int k = 0; k < 8; k++) {
					final int kk = k;
					Fx.later(k * 5, () -> {
						Fx.line(level, ParticleTypes.FLAME, start, end, 0.7);
						if (kk % 2 == 0) for (ServerPlayer p : playersNear(level, start.add(end).scale(0.5), start.distanceTo(end) / 2 + 1))
							if (distToSegment(p.position(), start, end) < 1.0) p.igniteForSeconds(3);
					});
				}
			});
			return 24;
		}
		if (type == ModEntities.RIFT_HOUND && d > 5 && d < 16) { // teleports in, then pounces
			Vec3 front = t.position().add(flat(m.position().subtract(t.position())).scale(2.5));
			Fx.particles(level, ParticleTypes.REVERSE_PORTAL, m.position().add(0, 0.6, 0), 25, 0.3, 0.05);
			if (m.randomTeleport(front.x, t.getY(), front.z, true)) {
				Fx.sound(m, SoundEvents.ENDERMAN_TELEPORT, 1f, 1.3f);
				push(m, flat(t.position().subtract(m.position())), 0.8, 0.35);
			}
			return 24;
		}
		// ---------------------------------------------------------------- neutral giants (only once provoked)
		if (type == ModEntities.SHARDBACK && d > 4 && d < 12) { // a spiked roll
			charge(level, m, t, 1.2, 10, 2.4f, 1.2f, false, 0xFF9AD0);
			return 26;
		}
		if (type == ModEntities.SPORE_TOAD && d > 3 && d < 9 && sees) { // tongue pull
			Fx.line(level, Fx.dust(0xFF70B0, 1.2f), m.getEyePosition(), t.position().add(0, 1, 0), 0.3);
			push(t, flat(m.position().subtract(t.position())), 1.2, 0.35);
			t.hurt(m.damageSources().mobAttack(m), dmg(m, 0.4f));
			Fx.sound(m, SoundEvents.FROG_TONGUE, 1.5f, 0.7f);
			return 22;
		}
		if (type == ModEntities.VOID_STRIDER && d < 4) {
			stomp(level, m, 4, dmg(m, 0.8f), 1.0, 0.4, ParticleTypes.REVERSE_PORTAL, false);
			return 22;
		}
		if (type == ModEntities.GLACIER_MAMMOTH && d < 4.5) {
			stomp(level, m, 4.5, dmg(m, 0.8f), 1.0, 0.4, ParticleTypes.SNOWFLAKE, true);
			return 22;
		}
		if (type == ModEntities.CINDER_RHINO && d > 5 && d < 14) {
			charge(level, m, t, 1.35, 10, 2.4f, 1.6f, true, 0xFF5A20);
			return 26;
		}
		return 0;
	}

	// ================================================================ hits

	/** A styled mob landed a hit (melee or arrow): on-hit effects. Called from Combat.afterDamage. */
	public static void onHit(Mob m, LivingEntity v, DamageSource source) {
		if (!(m.level() instanceof ServerLevel level) || !styled(m)) return;
		var type = m.getType();
		if (type == ModEntities.GOBLIN && source.getDirectEntity() == m) { // hit-and-run
			push(m, flat(m.position().subtract(v.position())), 0.7, 0.35);
			m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1));
		} else if (type == ModEntities.GHOUL && source.getDirectEntity() == m) { // drains health
			m.heal(Math.max(1, m.getMaxHealth() * 0.08f));
			Fx.particles(level, Fx.dust(0x80FF60, 1f), v.position().add(0, 1, 0), 10, 0.3, 0.02);
		} else if (type == ModEntities.DRAGONKIN_ARCHER && source.getDirectEntity() != m) { // fire arrows leave a burning patch
			firePatch(level, m, v.position(), 1.6, 3);
		} else if (type == ModEntities.RIME_ARCHER && source.getDirectEntity() != m) { // frost arrows freeze you in place
			v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 22, 6), m);
			v.setTicksFrozen(Math.max(v.getTicksFrozen(), 140));
			Fx.particles(level, ParticleTypes.SNOWFLAKE, v.position().add(0, 0.5, 0), 20, 0.4, 0.02);
		} else if (type == ModEntities.HELLFIRE_ARCHER && source.getDirectEntity() != m) { // arrows that rain fire
			for (int k = 0; k < 3; k++) {
				double a = m.getRandom().nextDouble() * Math.PI * 2;
				Vec3 at = v.position().add(Math.cos(a) * 1.5, 0, Math.sin(a) * 1.5);
				Fx.later(5 + k * 5, () -> firePatch(level, m, at, 1.4, 1));
			}
		} else if (type == ModEntities.ICE_ELF_ARCHER && source.getDirectEntity() != m) { // piercing ice: part of it ignores armor
			v.hurt(m.damageSources().indirectMagic(m, m), 2.5f);
			v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0), m);
		} else if (type == ModEntities.GLASS_LYNX) { // it shows itself when it strikes
			m.removeEffect(MobEffects.INVISIBILITY);
			st(m).hurtCd = 12;
		} else if (type == ModEntities.RIME_PROWLER) { // freezing pounce
			v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2), m);
			v.setTicksFrozen(Math.max(v.getTicksFrozen(), 140));
		} else if (type == ModEntities.AURORA_BEAR && source.getDirectEntity() == m) { // maul: a second swipe
			Fx.later(6, () -> {
				if (m.isAlive() && v.isAlive() && m.distanceTo(v) < 3) {
					v.hurt(m.damageSources().mobAttack(m), dmg(m, 0.5f));
					m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
				}
			});
		} else if (type == ModEntities.ASTRAL_RAM && source.getDirectEntity() == m) { // headbutt that launches you
			push(v, flat(v.position().subtract(m.position())), 0.9, 1.0);
			Fx.particles(level, ParticleTypes.END_ROD, v.position(), 15, 0.4, 0.1);
		}
	}

	/** A styled mob was hit. */
	public static void onHurt(Mob m, DamageSource source) {
		if (!(m.level() instanceof ServerLevel level) || !styled(m)) return;
		if (m.getType() == ModEntities.CRYSTAL_GOLEM) { // sprays crystal shards around itself
			State s = st(m);
			if (s.hurtCd > 0) return;
			s.hurtCd = 6;
			Fx.particles(level, ParticleTypes.END_ROD, m.position().add(0, 1.2, 0), 30, 0.6, 0.25);
			Fx.ring(level, Fx.dust(0xFFC4DE, 1.3f), m.position().add(0, 1, 0), 2.5, 24);
			Fx.sound(m, ModSounds.CRYSTAL_BURST, 1.2f, 1.1f);
			for (ServerPlayer p : playersNear(level, m.position(), 3.5)) p.hurt(m.damageSources().thorns(m), dmg(m, 0.45f));
		} else if (m.getType() == ModEntities.PRISM_CRAWLER || m.getType() == ModEntities.GLASS_LYNX) {
			m.removeEffect(MobEffects.INVISIBILITY); // a hit knocks the shimmer off for a moment
			st(m).hurtCd = 8;
		}
	}

	/** Shields: the Skeleton Warrior blocks hits from the front unless it is mid-swing. Called from Combat.allowDamage. */
	public static boolean blocks(LivingEntity victim, DamageSource source) {
		if (!(victim instanceof Mob m) || m.getType() != ModEntities.SKELETON_WARRIOR || m.isNoAi()) return false;
		Vec3 from = source.getSourcePosition();
		if (from == null || source.getEntity() == null) return false;
		if (m.level().getGameTime() - st(m).lastSwing < 16) return false; // open while it swings
		Vec3 look = Vec3.directionFromRotation(0, m.getYRot());
		if (look.dot(flat(from.subtract(m.position()))) < 0.4) return false; // side or back: it lands
		if (m.level() instanceof ServerLevel level) {
			Fx.sound(m, SoundEvents.SHIELD_BLOCK, 1f, 1.1f);
			Fx.particles(level, ParticleTypes.CRIT, m.position().add(look.scale(0.6)).add(0, 1.1, 0), 6, 0.2, 0.1);
			if (source.getEntity() instanceof ServerPlayer p) Fx.bar(p, "Blocked by its shield. Strike when it swings, or from the side.", 0xFFCCCCCC);
		}
		return true;
	}

	public static void onDeath(LivingEntity dead, DamageSource source) {
		if (dead instanceof Mob m && m.getType() == ModEntities.SPORELING && m.level() instanceof ServerLevel level)
			sporeCloud(level, m.position(), 2.5f, 100); // bursts when it dies
	}

	// ================================================================ always-on behaviours

	/** Prism Crawler / Glass Lynx: nearly invisible while closing in, visible again up close or when hit. */
	private static void stalk(ServerLevel level, Mob m, LivingEntity t) {
		State s = st(m);
		boolean far = t != null && t.isAlive() && m.distanceTo(t) > 3;
		if (far && s.hurtCd <= 0) {
			m.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false));
			if (m.getRandom().nextInt(4) == 0)
				level.sendParticles(m.getType() == ModEntities.PRISM_CRAWLER ? Fx.dust(0xFFC4DE, 0.8f) : Fx.dust(0xC8F0FF, 0.8f),
						m.getX(), m.getY() + 0.5, m.getZ(), 2, 0.3, 0.2, 0.3, 0);
		} else if (t != null && m.distanceTo(t) <= 3) {
			m.removeEffect(MobEffects.INVISIBILITY);
		}
		if (s.hurtCd > 0) s.hurtCd--;
	}

	/** Neon Lurker: hidden until you come within 7 blocks, then it jumps out. */
	private static void lurk(ServerLevel level, Mob m, LivingEntity t) {
		boolean close = t != null && t.isAlive() && m.distanceTo(t) < 7;
		if (!close) {
			m.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false));
			return;
		}
		if (m.hasEffect(MobEffects.INVISIBILITY)) { // the ambush
			m.removeEffect(MobEffects.INVISIBILITY);
			Fx.particles(level, ParticleTypes.GLOW, m.position().add(0, 1, 0), 30, 0.5, 0.1);
			Fx.sound(m, SoundEvents.WARDEN_SONIC_CHARGE, 0.6f, 2f);
			m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
			push(m, flat(t.position().subtract(m.position())), 0.6, 0.45);
		}
	}

	// ================================================================ shared pieces

	/** A shot that travels a tick at a time (so you can dodge it); homing shots turn toward you as they fly. */
	static void bolt(ServerLevel level, Mob src, LivingEntity target, boolean homing, double speed, ParticleOptions p, int maxSteps,
							 BiConsumer<LivingEntity, Vec3> onHit) {
		Vec3 start = src.getEyePosition().add(flat(src.getLookAngle()).scale(0.6));
		Vec3 aim = target.position().add(0, target.getBbHeight() * 0.6, 0);
		step(level, src, target, homing, speed, p, start, aim.subtract(start).normalize(), maxSteps, onHit);
	}

	private static void step(ServerLevel level, Mob src, LivingEntity target, boolean homing, double speed, ParticleOptions p,
							 Vec3 pos, Vec3 dir, int left, BiConsumer<LivingEntity, Vec3> onHit) {
		if (left <= 0) return;
		Vec3 d = dir;
		if (homing && target.isAlive()) {
			Vec3 want = target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(pos).normalize();
			d = dir.scale(0.85).add(want.scale(0.15)).normalize();
		}
		Vec3 next = pos.add(d.scale(speed));
		level.sendParticles(p, next.x, next.y, next.z, 3, 0.05, 0.05, 0.05, 0.01);
		if (!level.getBlockState(net.minecraft.core.BlockPos.containing(next)).getCollisionShape(level, net.minecraft.core.BlockPos.containing(next)).isEmpty()) {
			level.sendParticles(p, next.x, next.y, next.z, 8, 0.2, 0.2, 0.2, 0.02);
			return;
		}
		for (Player pl : level.players())
			if (pl.isAlive() && !pl.isSpectator() && pl.getBoundingBox().inflate(0.3).contains(next)) {
				onHit.accept(pl, next);
				return;
			}
		final Vec3 dd = d;
		Fx.later(1, () -> {
			if (src.isAlive()) step(level, src, target, homing, speed, p, next, dd, left - 1, onHit);
		});
	}

	/** An arcing throw that lands on a spot. */
	private static void lob(ServerLevel level, Mob src, Vec3 aim, int ticks, java.util.function.Consumer<Vec3> onLand) {
		Vec3 start = src.getEyePosition();
		for (int k = 1; k <= ticks; k++) {
			final double f = k / (double) ticks;
			Fx.later(k, () -> {
				Vec3 at = start.lerp(aim, f).add(0, Math.sin(Math.PI * f) * 5, 0);
				level.sendParticles(ParticleTypes.ITEM_SNOWBALL, at.x, at.y, at.z, 4, 0.2, 0.2, 0.2, 0);
				level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 2, 0.2, 0.2, 0.2, 0);
				if (f >= 1) onLand.accept(aim);
			});
		}
	}

	/** A straight-line rush: anyone it reaches is hit and knocked back. */
	private static void charge(ServerLevel level, Mob m, LivingEntity t, double speed, int ticks, float reach, float dmgK, boolean fire, int rgb) {
		Vec3 dir = flat(t.position().subtract(m.position()));
		Fx.sound(m, SoundEvents.RAVAGER_ROAR, 0.6f, 1.4f);
		boolean[] hitOnce = {false};
		for (int k = 0; k < ticks; k++) {
			Fx.later(k, () -> {
				if (!m.isAlive() || hitOnce[0]) return;
				m.setDeltaMovement(dir.x * speed, m.getDeltaMovement().y, dir.z * speed);
				m.hurtMarked = true;
				level.sendParticles(fire ? ParticleTypes.FLAME : Fx.dust(rgb, 1.2f), m.getX(), m.getY() + 0.5, m.getZ(), 4, 0.3, 0.3, 0.3, 0.01);
				for (ServerPlayer p : playersNear(level, m.position(), reach)) {
					hitOnce[0] = true;
					p.hurt(m.damageSources().mobAttack(m), dmg(m, dmgK));
					if (fire) p.igniteForSeconds(3);
					push(p, dir, 1.2, 0.45);
				}
			});
		}
	}

	private static void stomp(ServerLevel level, Mob m, double r, float dmg, double out, double up, ParticleOptions p, boolean frost) {
		m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
		Fx.ring(level, p, m.position().add(0, 0.15, 0), r, (int) (r * 10));
		Fx.sound(m, ModSounds.QUAKE, 1f, 1f);
		for (ServerPlayer pl : playersNear(level, m.position(), r)) {
			pl.hurt(m.damageSources().mobAttack(m), dmg);
			push(pl, flat(pl.position().subtract(m.position())), out, up);
			if (frost) pl.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), m);
		}
	}

	private static void sporeCloud(ServerLevel level, Vec3 at, float radius, int ticks) {
		AreaEffectCloud c = new AreaEffectCloud(level, at.x, at.y, at.z);
		c.setRadius(radius);
		c.setDuration(ticks);
		c.setRadiusPerTick(-radius / ticks * 0.5f);
		c.setParticle(ParticleTypes.SPORE_BLOSSOM_AIR);
		c.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
		level.addFreshEntity(c);
		Fx.sound(level, at, ModSounds.SPORE_PUFF, 1f, 1f);
	}

	private static void firePatch(ServerLevel level, Mob src, Vec3 at, double r, int pulses) {
		for (int k = 0; k < pulses * 2; k++) {
			Fx.later(k * 10, () -> {
				Fx.ring(level, ParticleTypes.FLAME, at.add(0, 0.1, 0), r * 0.7, 10);
				level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.3, at.z, 8, r * 0.4, 0.2, r * 0.4, 0.01);
				for (ServerPlayer p : playersNear(level, at, r)) {
					p.igniteForSeconds(2);
					p.hurt(src.damageSources().inFire(), 1.5f);
				}
			});
		}
	}

	private static double distToSegment(Vec3 p, Vec3 a, Vec3 b) {
		Vec3 ab = b.subtract(a);
		double t = Math.max(0, Math.min(1, p.subtract(a).dot(ab) / Math.max(1e-6, ab.lengthSqr())));
		return p.distanceTo(a.add(ab.scale(t)));
	}
}
