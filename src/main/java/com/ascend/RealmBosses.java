package com.ascend;

import com.ascend.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 2.23: the bosses of the Nether and the End. Each sits dormant in its structure (NoAI, invulnerable, tagged
 * "ascend_rboss:&lt;kind&gt;") until a player comes within 8 blocks.
 * <ul>
 *   <li><b>The Demon King</b> (top of the Demon Castle, Nether): Lightning Lash (lightning jumps between hunters),
 *       Thunder Spear (thrown at where you stood: move!), Wings of the Castle (leaps and crashes down), Summon the
 *       Legion, and when enraged, Storm Crown (lightning everywhere, warning circles first).</li>
 *   <li><b>The Shadow Echo</b> (Shadow Sanctum, End): Shadow Step (appears behind you and stabs), Blade Storm,
 *       ARISE (shadow soldiers climb out of the floor), Monarch's Domain (darkness and slowness), and when enraged,
 *       Shadow Exchange (swaps places with a soldier and bursts the ground).</li>
 * </ul>
 * Rewards: big XP and Gold, high-tier gear, their unique item (+3 stat points when used) and a title.
 */
public final class RealmBosses {
	private RealmBosses() {}

	public static final String TAG = "ascend_rboss_on", DORMANT = "ascend_rboss";

	public enum Kind {
		DEMON_KING("The Demon King", "\"Insolent human. You climbed my castle only to die at its top.\"", 0xFFB070FF, BossEvent.BossBarColor.PURPLE, 0.35, Level.NETHER),
		SHADOW_ECHO("The Shadow Echo", "\"...Arise.\" The shadows in the sanctum stand up.", 0xFF7A5CFF, BossEvent.BossBarColor.BLUE, 0.25, Level.END);
		public final String title, omen;
		public final int color;
		final BossEvent.BossBarColor bar;
		final double scale;
		final net.minecraft.resources.ResourceKey<Level> dim;

		Kind(String title, String omen, int color, BossEvent.BossBarColor bar, double scale, net.minecraft.resources.ResourceKey<Level> dim) {
			this.title = title;
			this.omen = omen;
			this.color = color;
			this.bar = bar;
			this.scale = scale;
			this.dim = dim;
		}

		EntityType<? extends Mob> type() {
			return this == DEMON_KING ? ModEntities.DEMON_KING : ModEntities.SHADOW_ECHO;
		}
	}

	static final class Fight {
		UUID boss;
		Kind kind;
		int power, clock, idle;
		boolean enraged;
		Vec3 home;
		ServerBossEvent bar;
		final Set<UUID> minions = new HashSet<>();
	}

	private static final Map<UUID, Fight> FIGHTS = new HashMap<>();

	public static boolean isBoss(Entity e) {
		for (String t : e.getTags()) if (t.startsWith(DORMANT)) return true;
		return false;
	}

	// ================================================================ waking and loading

	public static void tick(MinecraftServer server, long tick) {
		if (tick % 10 == 0) for (Kind k : Kind.values()) {
			ServerLevel level = server.getLevel(k.dim);
			if (level == null) continue;
			for (ServerPlayer p : level.players()) {
				if (p.isCreative() || p.isSpectator()) continue;
				for (Mob m : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(9, 6, 9), RealmBosses::dormant))
					if (Math.hypot(m.getX() - p.getX(), m.getZ() - p.getZ()) < 8) awaken(level, m, kindOf(m), p);
			}
		}
		if (tick % 5 == 0 && !FIGHTS.isEmpty()) run(server);
	}

	private static boolean dormant(Entity e) {
		for (String t : e.getTags()) if (t.startsWith(DORMANT + ":")) return true;
		return false;
	}

	private static Kind kindOf(Entity e) {
		for (String t : e.getTags())
			if (t.startsWith(DORMANT + ":")) {
				try {
					return Kind.values()[Integer.parseInt(t.substring(DORMANT.length() + 1))];
				} catch (RuntimeException ignored) {
				}
			}
		return e.getType() == ModEntities.SHADOW_ECHO ? Kind.SHADOW_ECHO : Kind.DEMON_KING;
	}

	private static void awaken(ServerLevel level, Mob boss, Kind kind, ServerPlayer p) {
		for (String t : List.copyOf(boss.getTags())) if (t.startsWith(DORMANT + ":")) boss.removeTag(t);
		boss.addTag(DORMANT); // still recognised as one of ours
		boss.setNoAi(false);
		boss.setInvulnerable(false);
		int power = Progress.data(p).level;
		double hp = 2200 + 70.0 * power;
		Progress.set(boss, Attributes.MAX_HEALTH, Ascend.id("rboss_hp"), hp - boss.getAttributeBaseValue(Attributes.MAX_HEALTH), AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.ATTACK_DAMAGE, Ascend.id("rboss_dmg"), 8 + power * 0.5, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.ARMOR, Ascend.id("rboss_armor"), Math.min(20, 10 + power / 6.0), AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.SCALE, Ascend.id("rboss_scale"), kind.scale, AttributeModifier.Operation.ADD_VALUE);
		boss.setHealth(boss.getMaxHealth());
		boss.setPersistenceRequired();
		boss.addTag(TAG + ":" + kind.ordinal() + ":" + power);
		boss.addTag(TAG + "_home:" + boss.getBlockX() + ":" + boss.getBlockY() + ":" + boss.getBlockZ());
		boss.setCustomName(Component.literal(kind.title).withStyle(s -> s.withColor(kind.color & 0xFFFFFF).withBold(true)));
		boss.setCustomNameVisible(false); // 2.24: names only show when you look at the mob
		attach(boss, kind, power);
		boss.setTarget(p);
		Anims.play(boss, Anim.ROAR);
		Fx.sound(level, boss.position(), SoundEvents.WITHER_SPAWN, 1.5f, kind == Kind.DEMON_KING ? 0.7f : 1.1f);
		if (kind == Kind.DEMON_KING) strike(level, boss.position(), true);
		else Fx.particles(level, ParticleTypes.SQUID_INK, boss.position().add(0, 1, 0), 120, 2, 0.1);
		for (ServerPlayer o : near(level, boss.position(), 56)) {
			Progress.bigTitle(o, kind == Kind.DEMON_KING ? "KING OF THE DEMON CASTLE" : "ECHO OF THE SHADOW SOVEREIGN", kind.title, kind.color);
			Fx.system(o, "[" + kind.title + "]", kind.omen, kind.color);
			Fx.impact(o, Fx.IMPACT_VIOLET, 0.8f);
			Fx.letterbox(o, 50);
		}
	}

	private static void attach(Mob boss, Kind kind, int power) {
		Fight f = new Fight();
		f.boss = boss.getUUID();
		f.kind = kind;
		f.power = power;
		f.home = boss.position();
		for (String t : boss.getTags()) {
			if (!t.startsWith(TAG + "_home:")) continue;
			String[] s = t.split(":");
			try {
				f.home = new Vec3(Integer.parseInt(s[1]) + 0.5, Integer.parseInt(s[2]), Integer.parseInt(s[3]) + 0.5);
			} catch (RuntimeException ignored) {
			}
		}
		f.bar = new ServerBossEvent(Component.literal(kind.title), kind.bar, BossEvent.BossBarOverlay.NOTCHED_12);
		FIGHTS.put(boss.getUUID(), f);
	}

	/** A woken boss reloaded from disk gets its fight back. */
	public static void onLoad(Entity e, ServerLevel level) {
		if (!(e instanceof Mob mob) || FIGHTS.containsKey(mob.getUUID())) return;
		for (String t : mob.getTags()) {
			if (!t.startsWith(TAG + ":")) continue;
			String[] s = t.split(":");
			try {
				attach(mob, Kind.values()[Integer.parseInt(s[1])], Integer.parseInt(s[2]));
			} catch (RuntimeException ignored) {
			}
			return;
		}
	}

	public static void clearAll() {
		for (Fight f : FIGHTS.values()) f.bar.removeAllPlayers();
		FIGHTS.clear();
	}

	// ================================================================ the fight

	private static List<ServerPlayer> near(ServerLevel level, Vec3 at, double r) {
		List<ServerPlayer> list = new ArrayList<>();
		for (ServerPlayer p : level.players())
			if (!p.isSpectator() && !p.isCreative() && p.isAlive() && p.position().distanceTo(at) <= r) list.add(p);
		return list;
	}

	private static void run(MinecraftServer server) {
		for (Fight f : new ArrayList<>(FIGHTS.values())) {
			ServerLevel level = server.getLevel(f.kind.dim);
			if (level == null) continue;
			Entity e = level.getEntity(f.boss);
			if (!(e instanceof Mob boss)) {
				f.bar.removeAllPlayers();
				continue;
			}
			if (!boss.isAlive()) {
				f.bar.removeAllPlayers();
				FIGHTS.remove(f.boss);
				continue;
			}
			if (boss.tickCount > 60 && boss.position().distanceToSqr(f.home) > 22 * 22) {
				Fx.particles(level, ParticleTypes.REVERSE_PORTAL, boss.position().add(0, 1, 0), 40, 0.6, 0.1);
				boss.teleportTo(f.home.x, f.home.y, f.home.z);
			}
			List<ServerPlayer> close = near(level, f.home, 32);
			if (close.isEmpty()) {
				boss.setTarget(null);
				if (++f.idle > 120) boss.setHealth(boss.getMaxHealth());
				continue;
			}
			f.idle = 0;
			if (boss.getTarget() == null || !boss.getTarget().isAlive()) boss.setTarget(close.get(level.random.nextInt(close.size())));
			f.bar.setProgress(boss.getHealth() / boss.getMaxHealth());
			for (ServerPlayer p : level.players()) {
				if (p.distanceToSqr(boss) < 48 * 48) f.bar.addPlayer(p);
				else f.bar.removePlayer(p);
			}
			f.minions.removeIf(id -> {
				Entity m = level.getEntity(id);
				return m == null || !m.isAlive();
			});
			if (!f.enraged && boss.getHealth() < boss.getMaxHealth() * 0.5f) enrage(level, boss, f);
			f.clock++;
			int period = f.enraged ? 14 : 18;
			if (f.clock % period == 0) {
				ServerPlayer target = boss.getTarget() instanceof ServerPlayer t && close.contains(t) ? t : close.get(level.random.nextInt(close.size()));
				int move = (f.clock / period) % (f.enraged ? 5 : 4);
				if (f.kind == Kind.DEMON_KING) demonKing(level, boss, f, target, move);
				else shadowEcho(level, boss, f, target, move);
			}
		}
	}

	private static void enrage(ServerLevel level, Mob boss, Fight f) {
		f.enraged = true;
		Anims.play(boss, Anim.ROAR);
		Combat.give(boss, MobEffects.DAMAGE_BOOST, 20 * 900, 1);
		Combat.give(boss, MobEffects.MOVEMENT_SPEED, 20 * 900, 0);
		Fx.sound(level, boss.position(), SoundEvents.ENDER_DRAGON_GROWL, 1.4f, 0.8f);
		Fx.ring(level, Fx.dust(f.kind.color & 0xFFFFFF, 2.2f), boss.position().add(0, 0.3, 0), 6, 70);
		String line = f.kind == Kind.DEMON_KING ? "Lightning crowns the Demon King. The castle shakes!" : "The Echo's flames turn black. It moves like a shadow now.";
		for (ServerPlayer p : near(level, boss.position(), 48)) Fx.system(p, "[" + f.kind.title + "]", line, Fx.RED);
	}

	private static float dmg(Fight f) {
		return (float) (12 + f.power * 0.55);
	}

	/** A lightning bolt that looks real but only hurts who we say (and never sets the castle on fire). */
	private static void strike(ServerLevel level, Vec3 at, boolean loud) {
		LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
		if (bolt == null) return;
		bolt.moveTo(at.x, at.y, at.z);
		bolt.setVisualOnly(true);
		level.addFreshEntity(bolt);
		if (loud) Fx.sound(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 2f, 1.1f);
	}

	private static void zap(ServerLevel level, Mob boss, Vec3 at, double radius, float damage) {
		strike(level, at, false);
		Fx.particles(level, ParticleTypes.ELECTRIC_SPARK, at.add(0, 0.5, 0), 40, radius * 0.5, 0.3);
		for (ServerPlayer p : near(level, at, radius)) {
			p.hurt(boss.damageSources().indirectMagic(boss, boss), damage);
			Fx.impact(p, Fx.IMPACT_VIOLET, 0.6f);
		}
	}

	private static void warn(ServerLevel level, Vec3 at, double radius, int rgb) {
		Vfx.warn(level, at, radius, rgb, 28);
	}

	// ---------------------------------------------------------------- the Demon King

	private static void demonKing(ServerLevel level, Mob boss, Fight f, ServerPlayer target, int move) {
		float dmg = dmg(f);
		switch (move) {
			case 0 -> { // Lightning Lash: hits the target and jumps to up to 2 more hunters
				Anims.play(boss, Anim.CHAIN);
				Fx.later(10, () -> {
					if (!boss.isAlive()) return;
					Vec3 from = boss.position().add(0, 2.5, 0);
					List<ServerPlayer> chain = new ArrayList<>(List.of(target));
					for (ServerPlayer p : near(level, target.position(), 10)) if (chain.size() < 3 && !chain.contains(p)) chain.add(p);
					for (ServerPlayer p : chain) {
						Fx.line(level, Fx.dust(0xD8B8FF, 1.3f), from, p.position().add(0, 1, 0), 0.3);
						from = p.position().add(0, 1, 0);
						p.hurt(boss.damageSources().indirectMagic(boss, boss), dmg * 0.9f);
						Fx.particles(level, ParticleTypes.ELECTRIC_SPARK, p.position().add(0, 1, 0), 20, 0.4, 0.3);
						Combat.give(p, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
					}
					Fx.sound(level, boss.position(), SoundEvents.LIGHTNING_BOLT_IMPACT, 2f, 1.4f);
				});
			}
			case 1 -> { // Thunder Spear: aimed at where you stand now - it lands 1 s later
				Anims.play(boss, Anim.CHARGE);
				Vec3 spot = target.position();
				warn(level, spot, 3, 0xD8B8FF);
				Fx.bar(target, "The Demon King takes aim... MOVE!", 0xFFB070FF);
				Fx.later(12, () -> {
					if (!boss.isAlive()) return;
					Fx.line(level, Fx.dust(0xFFFFFF, 1.5f), boss.position().add(0, 2.5, 0), spot.add(0, 0.5, 0), 0.4);
					Fx.later(4, () -> {
						zap(level, boss, spot, 3.2, dmg * 1.6f);
						Fx.particles(level, ParticleTypes.EXPLOSION, spot.add(0, 0.5, 0), 2, 0.5, 0);
						Fx.shake(level, spot, 16, 0.8f);
						Fx.sound(level, spot, SoundEvents.LIGHTNING_BOLT_THUNDER, 2f, 0.9f);
					});
				});
			}
			case 2 -> { // Wings of the Castle: up into the air, then down on the target's position
				Anims.play(boss, Anim.LEAP);
				boss.setDeltaMovement(0, 1.4, 0);
				boss.hurtMarked = true;
				Fx.sound(level, boss.position(), SoundEvents.ENDER_DRAGON_FLAP, 2f, 0.7f);
				Fx.later(14, () -> {
					if (!boss.isAlive() || !target.isAlive()) return;
					Vec3 land = target.position();
					warn(level, land, 4, 0xFF5050);
					Fx.later(8, () -> {
						if (!boss.isAlive()) return;
						boss.teleportTo(land.x, land.y, land.z);
						Fx.particles(level, ParticleTypes.EXPLOSION_EMITTER, land, 1, 0, 0);
						Fx.shake(level, land, 24, 1.3f);
						for (ServerPlayer p : near(level, land, 4.5)) {
							Vec3 away = p.position().subtract(land).normalize();
							p.setDeltaMovement(away.x * 1.6, 0.8, away.z * 1.6);
							p.hurtMarked = true;
							p.hurt(boss.damageSources().mobAttack(boss), dmg * 1.4f);
						}
					});
				});
			}
			case 3 -> { // Summon the Legion
				Anims.play(boss, Anim.SUMMON);
				if (f.minions.size() >= 6) return;
				EntityType<?>[] types = {ModEntities.DEMON_IMP, ModEntities.HELL_KNIGHT, ModEntities.DEMON_LEGIONNAIRE, ModEntities.HELLFIRE_ARCHER};
				for (int i = 0; i < 3; i++) {
					double a = level.random.nextDouble() * Math.PI * 2;
					Vec3 at = boss.position().add(Math.cos(a) * 4, 0, Math.sin(a) * 4);
					if (!(types[level.random.nextInt(types.length)].create(level) instanceof Mob m)) continue;
					m.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360, 0);
					m.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null);
					Progress.set(m, Attributes.MAX_HEALTH, Ascend.id("legion_hp"), 1.5 + f.power * 0.04, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
					m.setHealth(m.getMaxHealth());
					m.addTag(Structures.TAG);
					m.setTarget(target);
					level.addFreshEntity(m);
					f.minions.add(m.getUUID());
					Fx.particles(level, ParticleTypes.FLAME, at.add(0, 1, 0), 30, 0.4, 0.05);
				}
				for (ServerPlayer p : near(level, boss.position(), 40)) Fx.bar(p, "\"Legion! Kill them!\"", 0xFFB070FF);
			}
			default -> { // Storm Crown (enraged): circles under everyone and around the hall, then lightning
				Anims.play(boss, Anim.CAST);
				List<Vec3> spots = new ArrayList<>();
				for (ServerPlayer p : near(level, boss.position(), 30)) spots.add(p.position());
				for (int i = 0; i < 6; i++) {
					double a = level.random.nextDouble() * Math.PI * 2, r = 4 + level.random.nextDouble() * 10;
					spots.add(f.home.add(Math.cos(a) * r, 0, Math.sin(a) * r));
				}
				for (Vec3 s : spots) warn(level, s, 2.2, 0xD8B8FF);
				Fx.later(26, () -> {
					if (!boss.isAlive()) return;
					for (Vec3 s : spots) zap(level, boss, s, 2.4, dmg * 1.2f);
					Fx.sound(level, boss.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 3f, 0.8f);
				});
			}
		}
	}

	// ---------------------------------------------------------------- the Shadow Echo

	private static void shadowEcho(ServerLevel level, Mob boss, Fight f, ServerPlayer target, int move) {
		float dmg = dmg(f);
		switch (move) {
			case 0 -> { // Shadow Step: vanishes, appears behind you, double stab
				Anims.play(boss, Anim.LEAP);
				Fx.particles(level, ParticleTypes.SQUID_INK, boss.position().add(0, 1, 0), 40, 0.5, 0.05);
				Fx.later(6, () -> {
					if (!boss.isAlive() || !target.isAlive()) return;
					Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(2));
					boss.teleportTo(behind.x, target.getY(), behind.z);
					boss.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
					Fx.particles(level, ParticleTypes.SQUID_INK, behind.add(0, 1, 0), 40, 0.5, 0.05);
					Fx.sound(level, behind, SoundEvents.ENDERMAN_TELEPORT, 1.5f, 0.6f);
					Anims.play(boss, Anim.CHARGE);
					Fx.later(10, () -> {
						if (!boss.isAlive()) return;
						if (target.distanceTo(boss) < 3.5) {
							target.hurt(boss.damageSources().mobAttack(boss), dmg * 1.5f);
							Fx.impact(target, Fx.IMPACT_VIOLET, 0.8f);
							Fx.particles(level, ParticleTypes.SWEEP_ATTACK, target.position().add(0, 1, 0), 3, 0.3, 0);
						}
					});
				});
			}
			case 1 -> { // Blade Storm: spins, pulling hunters into the blades
				Anims.play(boss, Anim.WHIRL);
				for (int k = 0; k < 4; k++) {
					Fx.later(k * 5 + 2, () -> {
						if (!boss.isAlive()) return;
						Fx.ring(level, Fx.dust(0x7A5CFF, 1.6f), boss.position().add(0, 1, 0), 3.5, 30);
						Fx.sound(level, boss.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.5f, 0.7f);
						for (ServerPlayer p : near(level, boss.position(), 7)) {
							Vec3 pull = boss.position().subtract(p.position()).normalize().scale(0.45);
							p.setDeltaMovement(p.getDeltaMovement().add(pull.x, 0.05, pull.z));
							p.hurtMarked = true;
							if (p.distanceTo(boss) < 4) p.hurt(boss.damageSources().mobAttack(boss), dmg * 0.45f);
						}
					});
				}
			}
			case 2 -> { // ARISE: shadow soldiers climb out of the floor
				Anims.play(boss, Anim.SUMMON);
				if (f.minions.size() >= 6) return;
				for (ServerPlayer p : near(level, boss.position(), 40)) Fx.system(p, "[" + f.kind.title + "]", "\"Arise.\"", f.kind.color);
				EntityType<?>[] types = {ModEntities.VOID_WALKER, ModEntities.VOID_WALKER, ModEntities.VOID_CASTER};
				for (int i = 0; i < 3; i++) {
					double a = level.random.nextDouble() * Math.PI * 2;
					Vec3 at = boss.position().add(Math.cos(a) * 5, 0, Math.sin(a) * 5);
					Fx.particles(level, ParticleTypes.SQUID_INK, at.add(0, 0.2, 0), 40, 0.6, 0.02);
					Fx.later(14, () -> {
						if (!boss.isAlive() || !(types[level.random.nextInt(types.length)].create(level) instanceof Mob m)) return;
						m.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360, 0);
						m.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null);
						Progress.set(m, Attributes.MAX_HEALTH, Ascend.id("arise_hp"), 1.5 + f.power * 0.04, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
						m.setHealth(m.getMaxHealth());
						m.setCustomName(Component.literal("Shadow Soldier").withStyle(s -> s.withColor(0x7A5CFF)));
						m.addTag(Structures.TAG);
						m.setTarget(target);
						level.addFreshEntity(m);
						f.minions.add(m.getUUID());
					});
				}
			}
			case 3 -> { // Monarch's Domain: darkness pours out; it gets faster inside it
				Anims.play(boss, Anim.CAST);
				Fx.particles(level, ParticleTypes.SQUID_INK, boss.position().add(0, 1, 0), 200, 6, 0.05);
				Fx.sound(level, boss.position(), SoundEvents.WARDEN_ROAR, 1.5f, 0.7f);
				for (ServerPlayer p : near(level, boss.position(), 20)) {
					p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
					p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
					p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
				}
				Combat.give(boss, MobEffects.MOVEMENT_SPEED, 100, 1);
			}
			default -> { // Shadow Exchange (enraged): swaps places with a soldier, then the ground bursts
				Mob swap = null;
				for (UUID id : f.minions) if (level.getEntity(id) instanceof Mob m && m.isAlive()) swap = m;
				Vec3 at = swap != null ? swap.position() : target.position();
				if (swap != null) swap.teleportTo(boss.getX(), boss.getY(), boss.getZ());
				boss.teleportTo(at.x, at.y, at.z);
				Fx.particles(level, ParticleTypes.SQUID_INK, at.add(0, 1, 0), 60, 0.6, 0.05);
				Anims.play(boss, Anim.SLAM);
				warn(level, at, 5, 0x7A5CFF);
				Fx.later(12, () -> {
					if (!boss.isAlive()) return;
					Fx.shake(level, at, 20, 1.2f);
					for (int i = 0; i < 24; i++) {
						double a = i * Math.PI / 12;
						level.sendParticles(ParticleTypes.SQUID_INK, at.x + Math.cos(a) * 4, at.y + 0.5, at.z + Math.sin(a) * 4, 4, 0.2, 0.6, 0.2, 0.02);
					}
					for (ServerPlayer p : near(level, at, 5)) {
						p.hurt(boss.damageSources().mobAttack(boss), dmg * 1.5f);
						p.setDeltaMovement(p.getDeltaMovement().add(0, 0.9, 0));
						p.hurtMarked = true;
					}
				});
			}
		}
	}

	// ================================================================ death and rewards

	public static void onDeath(LivingEntity dead, DamageSource source) {
		if (!(dead.level() instanceof ServerLevel level) || !isBoss(dead) || dormant(dead)) return;
		Fight f = FIGHTS.remove(dead.getUUID());
		Kind kind = kindOf(dead);
		int power = 50;
		for (String t : dead.getTags())
			if (t.startsWith(TAG + ":")) {
				try {
					String[] s = t.split(":");
					kind = Kind.values()[Integer.parseInt(s[1])];
					power = Integer.parseInt(s[2]);
				} catch (RuntimeException ignored) {
				}
			}
		if (f != null) {
			f.bar.removeAllPlayers();
			for (UUID id : f.minions) {
				Entity m = level.getEntity(id);
				if (m != null && m.isAlive()) m.kill();
			}
		}
		var r = level.random;
		dead.spawnAtLocation(new ItemStack(kind == Kind.DEMON_KING ? Content.DEMON_CROWN_SHARD : Content.SOVEREIGN_ECHO, 1));
		dead.spawnAtLocation(new ItemStack(Gear.PRISMATIC_CORE, 3 + r.nextInt(3)));
		dead.spawnAtLocation(new ItemStack(Content.AWAKENING_ESSENCE, 2));
		if (kind == Kind.DEMON_KING) dead.spawnAtLocation(new ItemStack(Content.DEMON_HORN, 4 + r.nextInt(3)));
		Fx.particles(level, ParticleTypes.TOTEM_OF_UNDYING, dead.position().add(0, 1.5, 0), 150, 1.5, 0.5);
		int xp = 5000 + power * 120, gold = 4000 + power * 80;
		for (ServerPlayer p : near(level, dead.position(), 56)) {
			PlayerData d = Progress.data(p);
			Progress.giveGold(p, gold);
			Progress.giveXp(p, xp);
			d.bossKills++;
			if (kind == Kind.DEMON_KING) d.demonKings++;
			else d.echoesSlain++;
			Gear.rollGearDrop(p, dead, Gear.LAIRFORGED, 0.5f);
			Gear.rollGearDrop(p, dead, Gear.MONARCH, kind == Kind.SHADOW_ECHO ? 0.25f : 0.12f);
			Progress.bigTitle(p, "BOSS DEFEATED", kind.title, kind.color);
			Trophies.award(p, kind == Kind.DEMON_KING ? Trophies.Kind.DEMON_KING : Trophies.Kind.SHADOW_ECHO);
			Fx.system(p, "[" + kind.title + " defeated]", "+" + xp + " XP, +" + gold + " Gold.", Fx.GOLD);
			Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.9f);
			Progress.checkTitles(p);
			Progress.sync(p);
		}
	}
}
