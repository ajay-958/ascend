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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The guardians of the Monarchs' Domain structures (2.18). Each one fits its structure:
 * <ul>
 *   <li><b>The Infernal Champion</b> - the Molten Colosseum's fifth and final wave. He drops into the pit in flames;
 *       the Ember Seals on the vault break only when he dies. Chain Hook, Bulwark Charge (his shield blocks hits
 *       from the front), Arena Eruption, Rally the Legion, and when enraged, the Chain Whirl.</li>
 *   <li><b>The Frozen Regent</b> - sits frozen on the Frozen Court's throne until you reach the dais. Glacial Spikes,
 *       Winter's Grasp (an ice cage), Royal Decree (the frozen knights rise again) and Blizzard. His death unseals
 *       the vault behind the throne.</li>
 *   <li><b>The Star Oracle</b> - floats over the star map in the Sky Sanctum's observatory. Starfall, Gravity Well,
 *       Inversion, Astral Blink and, enraged, Supernova. Its death unseals the observatory chests.</li>
 * </ul>
 * Stronger than the Abyss lair bosses, weaker than the Monarchs. They can be fought again whenever the
 * structure has another one (the Colosseum's gauntlet can only be won once per colosseum).
 */
public final class DomainGuardians {
	private DomainGuardians() {}

	public static final String TAG = "ascend_domain_guardian";
	/** Dormant tag in the structure templates: "ascend_dguardian:<Kind ordinal>". */
	public static final String DORMANT = "ascend_dguardian";

	public enum Kind {
		CHAMPION("The Infernal Champion", "The crowd roars. Something heavy drops into the pit...", 0xFFFF5A1E, BossEvent.BossBarColor.RED, 0.25),
		REGENT("The Frozen Regent", "The ice on the throne cracks. The king opens his eyes.", 0xFFA8D8FF, BossEvent.BossBarColor.BLUE, 0.1),
		ORACLE("The Star Oracle", "The star map lights up. Something above it is watching you.", 0xFFFFD27A, BossEvent.BossBarColor.YELLOW, 0.15);

		public final String title, omen;
		public final int color;
		public final BossEvent.BossBarColor bar;
		final double scale;

		Kind(String title, String omen, int color, BossEvent.BossBarColor bar, double scale) {
			this.title = title;
			this.omen = omen;
			this.color = color;
			this.bar = bar;
			this.scale = scale;
		}

		EntityType<? extends Mob> type() {
			return switch (this) {
				case CHAMPION -> ModEntities.INFERNAL_CHAMPION;
				case REGENT -> ModEntities.FROZEN_REGENT;
				case ORACLE -> ModEntities.STAR_ORACLE;
			};
		}

		double leash() {
			return switch (this) {
				case CHAMPION -> 11;
				case REGENT -> 20;
				case ORACLE -> 10;
			};
		}

		Trophies.Kind trophy() {
			return Trophies.Kind.values()[Trophies.Kind.INFERNAL_CHAMPION.ordinal() + ordinal()];
		}

		net.minecraft.world.item.Item material() {
			return switch (this) {
				case CHAMPION -> Gear.CHAMPION_BRAND;
				case REGENT -> Gear.REGENT_RIME;
				case ORACLE -> Gear.ORACLE_STARHEART;
			};
		}
	}

	private static class Fight {
		UUID boss;
		Kind kind;
		int power;
		ServerBossEvent bar;
		Vec3 home;
		int clock, idle;
		boolean enraged;
		long guardUntil; // Champion: Bulwark (frontal hits are blocked)
		final Set<UUID> minions = new HashSet<>();
	}

	private static final Map<UUID, Fight> FIGHTS = new HashMap<>();

	// ================================================================ waking

	/** A dormant guardian in a structure (the Regent on his throne, the Oracle over its star map) wakes. */
	public static void awaken(ServerLevel level, Mob boss, Kind kind, ServerPlayer p) {
		for (String t : List.copyOf(boss.getTags())) if (t.startsWith(DORMANT)) boss.removeTag(t);
		boss.setNoAi(false);
		boss.setInvulnerable(false);
		boss.setSilent(false);
		if (kind == Kind.REGENT) { // the ice around the throne shatters
			BlockPos base = boss.blockPosition();
			for (BlockPos q : BlockPos.betweenClosed(base.offset(-2, -1, -2), base.offset(2, 4, 2)))
				if (level.getBlockState(q).is(AbyssBlocks.FROSTGLASS)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
			Fx.particles(level, ParticleTypes.SNOWFLAKE, boss.position().add(0, 1.5, 0), 120, 1.2, 0.1);
			Fx.sound(level, boss.position(), SoundEvents.GLASS_BREAK, 2f, 0.5f);
		}
		start(level, boss, kind, Progress.data(p).level, boss.position());
		boss.setTarget(p);
	}

	/** The Colosseum's fifth wave: the Champion drops into the pit from above, in flames. */
	public static Mob spawnChampion(ServerLevel level, Vec3 pitCenter, ServerPlayer target) {
		Mob boss = Kind.CHAMPION.type().create(level);
		if (boss == null) return null;
		boss.moveTo(pitCenter.x, pitCenter.y + 14, pitCenter.z, level.random.nextFloat() * 360, 0);
		boss.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(pitCenter)), MobSpawnType.EVENT, null);
		boss.addTag(Structures.WAVE); // part of the gauntlet: removed with it if everyone leaves
		start(level, boss, Kind.CHAMPION, Progress.data(target).level, pitCenter);
		level.addFreshEntity(boss);
		boss.setTarget(target);
		Fx.trail(level, boss, 0xFF5A1E, 30, 1);
		Fx.later(24, () -> {
			if (!boss.isAlive()) return;
			Fx.particles(level, ParticleTypes.EXPLOSION_EMITTER, boss.position(), 1, 0, 0);
			Fx.ring(level, ParticleTypes.FLAME, boss.position().add(0, 0.2, 0), 5, 60);
			Fx.shake(level, boss.position(), 30, 1.6f);
			Fx.sound(level, boss.position(), SoundEvents.GENERIC_EXPLODE, 2f, 0.6f);
			Anims.play(boss, Anim.ROAR);
		});
		return boss;
	}

	private static void start(ServerLevel level, Mob boss, Kind kind, int power, Vec3 home) {
		double hp = 1400 + 55.0 * power;
		Progress.set(boss, Attributes.MAX_HEALTH, Ascend.id("dguard_hp"), hp - boss.getAttributeBaseValue(Attributes.MAX_HEALTH), AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.ATTACK_DAMAGE, Ascend.id("dguard_dmg"), 6 + power * 0.45, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.ARMOR, Ascend.id("dguard_armor"), Math.min(18, 8 + power / 6.0), AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.SCALE, Ascend.id("dguard_scale"), kind.scale, AttributeModifier.Operation.ADD_VALUE);
		boss.setHealth(boss.getMaxHealth());
		boss.setPersistenceRequired();
		boss.addTag(TAG);
		boss.addTag(TAG + ":" + kind.ordinal() + ":" + power);
		boss.addTag(TAG + "_home:" + (int) Math.floor(home.x) + ":" + (int) Math.floor(home.y) + ":" + (int) Math.floor(home.z));
		boss.setCustomName(Component.literal(kind.title).withStyle(s -> s.withColor(kind.color & 0xFFFFFF).withBold(true)));
		boss.setCustomNameVisible(false); // 2.24: names only show when you look at the mob
		attach(boss, kind, power);
		Vec3 at = boss.position();
		for (int i = 0; i < 5; i++) {
			final double r = 1 + i * 1.5;
			Fx.later(i * 3, () -> Fx.ring(level, Fx.dust(kind.color & 0xFFFFFF, 2f), at.add(0, 0.2, 0), r, (int) (r * 12)));
		}
		Fx.sound(level, at, SoundEvents.WITHER_SPAWN, 1.3f, kind == Kind.ORACLE ? 1.3f : 0.8f);
		Anims.play(boss, Anim.ROAR);
		for (ServerPlayer o : level.players()) {
			if (o.distanceToSqr(at) > 56 * 56) continue;
			Progress.bigTitle(o, "DOMAIN GUARDIAN", kind.title, kind.color);
			Fx.system(o, "[WARNING]", kind.omen, kind.color);
			Fx.impact(o, Fx.IMPACT_RED, 0.6f);
		}
	}

	private static void attach(Mob boss, Kind kind, int power) {
		Fight f = new Fight();
		f.boss = boss.getUUID();
		f.kind = kind;
		f.power = power;
		f.bar = new ServerBossEvent(Component.literal("Domain Guardian: " + kind.title), kind.bar, BossEvent.BossBarOverlay.NOTCHED_12);
		f.home = boss.position();
		for (String t : boss.getTags()) {
			if (!t.startsWith(TAG + "_home:")) continue;
			String[] p = t.split(":");
			try {
				f.home = new Vec3(Integer.parseInt(p[1]) + 0.5, Integer.parseInt(p[2]), Integer.parseInt(p[3]) + 0.5);
			} catch (RuntimeException ignored) {
			}
		}
		FIGHTS.put(boss.getUUID(), f);
	}

	/** A woken guardian reloaded from disk gets its fight back. */
	public static void onLoad(Entity e, ServerLevel level) {
		if (!(e instanceof Mob mob) || !mob.getTags().contains(TAG) || FIGHTS.containsKey(mob.getUUID())) return;
		for (String t : mob.getTags()) {
			if (!t.startsWith(TAG + ":")) continue;
			String[] parts = t.split(":");
			try {
				attach(mob, Kind.values()[Integer.parseInt(parts[1])], Integer.parseInt(parts[2]));
			} catch (RuntimeException ignored) {
				attach(mob, Kind.REGENT, 60);
			}
			return;
		}
	}

	public static boolean isGuardian(Entity e) {
		if (e.getTags().contains(TAG)) return true;
		for (String t : e.getTags()) if (t.startsWith(DORMANT)) return true;
		return false;
	}

	/** Dormant guardians in the Domain wake when a player comes close (called by Structures every 10 ticks). */
	static void wakeNear(ServerLevel level, ServerPlayer p) {
		if (p.isCreative() || p.isSpectator()) return;
		for (Mob m : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(8, 5, 8), DomainGuardians::isDormant)) {
			int kind = 1;
			for (String t : m.getTags())
				if (t.startsWith(DORMANT + ":")) {
					try {
						kind = Integer.parseInt(t.substring(DORMANT.length() + 1));
					} catch (NumberFormatException ignored) {
					}
				}
			Kind k = Kind.values()[Math.max(0, Math.min(2, kind))];
			double reach = k == Kind.REGENT ? 5.5 : 8; // the Regent waits until you're on the dais
			if (Math.hypot(m.getX() - p.getX(), m.getZ() - p.getZ()) > reach) continue;
			awaken(level, m, k, p);
		}
	}

	private static boolean isDormant(Entity e) {
		for (String t : e.getTags()) if (t.startsWith(DORMANT)) return true;
		return false;
	}

	// ================================================================ the fight

	public static void tick(MinecraftServer server, long tick) {
		if (FIGHTS.isEmpty() || tick % 5 != 0) return;
		ServerLevel level = server.getLevel(Monarchs.REALM);
		if (level == null) return;
		for (Fight f : new ArrayList<>(FIGHTS.values())) {
			Entity e = level.getEntity(f.boss);
			if (!(e instanceof Mob boss) || !boss.isAlive()) {
				if (e == null) {
					f.bar.removeAllPlayers();
					if (f.kind == Kind.CHAMPION) FIGHTS.remove(f.boss); // the gauntlet was abandoned
				} else if (!e.isAlive()) {
					f.bar.removeAllPlayers();
					FIGHTS.remove(f.boss);
				}
				continue;
			}
			double leash = f.kind.leash();
			if (boss.tickCount > 60 && boss.position().distanceToSqr(f.home) > leash * leash) { // it guards its hall: pulled back if it strays
				Fx.particles(level, ParticleTypes.REVERSE_PORTAL, boss.position().add(0, 1, 0), 40, 0.6, 0.1);
				boss.teleportTo(f.home.x, f.home.y + (f.kind == Kind.ORACLE ? 2 : 0), f.home.z);
				boss.setDeltaMovement(Vec3.ZERO);
			}
			List<ServerPlayer> close = near(level, f.home, leash + 10);
			if (close.isEmpty()) {
				boss.setTarget(null);
				if (++f.idle > 120) boss.setHealth(boss.getMaxHealth()); // 30 s alone: fully healed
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
			int period = f.enraged ? 15 : 20; // in 5-tick steps: every 3.75-5 seconds
			if (f.clock % period == 0) {
				int moves = f.enraged ? 5 : 4;
				move(level, boss, f, (f.clock / period) % moves);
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
		String line = switch (f.kind) {
			case CHAMPION -> "The Champion's armor splits. Magma pours out of the cracks!";
			case REGENT -> "\"You will kneel before the throne.\" Ice armor closes over the Regent!";
			case ORACLE -> "The Oracle's halo burns white. Its eyes are all open now!";
		};
		if (f.kind == Kind.REGENT) {
			Combat.give(boss, MobEffects.DAMAGE_RESISTANCE, 20 * 20, 1);
			Combat.give(boss, MobEffects.ABSORPTION, 20 * 60, 9);
		}
		for (ServerPlayer p : near(level, boss.position(), 48)) Fx.system(p, "[" + f.kind.title + "]", line, Fx.RED);
	}

	private static List<ServerPlayer> near(ServerLevel level, Vec3 at, double r) {
		List<ServerPlayer> list = new ArrayList<>();
		for (ServerPlayer p : level.players())
			if (!p.isSpectator() && !p.isCreative() && p.isAlive() && p.position().distanceTo(at) <= r) list.add(p);
		return list;
	}

	private static float dmg(Fight f) {
		return (float) (10 + f.power * 0.5);
	}

	private static void move(ServerLevel level, Mob boss, Fight f, int move) {
		List<ServerPlayer> targets = near(level, boss.position(), 26);
		if (targets.isEmpty()) return;
		ServerPlayer target = boss.getTarget() instanceof ServerPlayer t && targets.contains(t) ? t : targets.get(level.random.nextInt(targets.size()));
		switch (f.kind) {
			case CHAMPION -> champion(level, boss, f, target, move);
			case REGENT -> regent(level, boss, f, target, move);
			case ORACLE -> oracle(level, boss, f, target, move);
		}
	}

	// ---------------------------------------------------------------- the Infernal Champion

	private static void champion(ServerLevel level, Mob boss, Fight f, ServerPlayer target, int move) {
		float dmg = dmg(f);
		switch (move) {
			case 0 -> { // Chain Hook: the flail flies at you, then drags you in for a smash
				Anims.play(boss, Anim.CHAIN);
				Fx.sound(level, boss.position(), SoundEvents.CHAIN_PLACE, 2f, 0.5f);
				Fx.later(9, () -> {
					if (!boss.isAlive() || !target.isAlive() || target.distanceTo(boss) > 20) return;
					Fx.line(level, Fx.dust(0xA89890, 1.2f), boss.position().add(0, 1.6, 0), target.position().add(0, 1, 0), 0.4);
					Vec3 pull = boss.position().subtract(target.position()).normalize();
					target.setDeltaMovement(pull.x * 2.2, 0.55, pull.z * 2.2);
					target.hurtMarked = true;
					target.hurt(boss.damageSources().mobAttack(boss), dmg * 0.6f);
					Fx.sound(level, target.position(), SoundEvents.CHAIN_BREAK, 2f, 0.6f);
					Fx.impact(target, Fx.IMPACT_RED, 0.5f);
				});
				Fx.later(18, () -> {
					if (!boss.isAlive()) return;
					Anims.play(boss, Anim.SLAM);
					Fx.later(13, () -> {
						if (!boss.isAlive()) return;
						Fx.ring(level, ParticleTypes.LAVA, boss.position().add(0, 0.3, 0), 3, 20);
						for (ServerPlayer p : near(level, boss.position(), 3.8)) {
							p.hurt(boss.damageSources().mobAttack(boss), dmg * 1.2f);
							p.igniteForSeconds(4);
						}
					});
				});
			}
			case 1 -> { // Bulwark Charge: shield up (blocks hits from the front), then a straight charge
				Anims.play(boss, Anim.CHARGE);
				f.guardUntil = level.getGameTime() + 70;
				Fx.sound(level, boss.position(), SoundEvents.SHIELD_BLOCK, 2f, 0.5f);
				for (ServerPlayer p : near(level, boss.position(), 30)) Fx.bar(p, "The Champion raises his burning shield. Hit him from behind!", 0xFFFF5A1E);
				Fx.later(30, () -> {
					if (!boss.isAlive() || !target.isAlive()) return;
					Vec3 dir = target.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
					boss.setDeltaMovement(dir.x * 1.6, 0.1, dir.z * 1.6);
					boss.hurtMarked = true;
					Fx.trail(level, boss, 0xFF5A1E, 12, 1);
					Fx.sound(level, boss.position(), SoundEvents.RAVAGER_ROAR, 1.5f, 0.8f);
					Fx.later(8, () -> {
						if (!boss.isAlive()) return;
						for (ServerPlayer p : near(level, boss.position(), 3.2)) {
							Vec3 away = p.position().subtract(boss.position()).normalize();
							p.setDeltaMovement(away.x * 2.0, 0.7, away.z * 2.0);
							p.hurtMarked = true;
							p.hurt(boss.damageSources().mobAttack(boss), dmg * 1.3f);
							Fx.impact(p, Fx.IMPACT_RED, 0.7f);
						}
					});
				});
			}
			case 2 -> { // Arena Eruption: the flail into the floor, then lava geysers burst under everyone
				Anims.play(boss, Anim.SLAM);
				Fx.later(13, () -> {
					if (!boss.isAlive()) return;
					Fx.shake(level, boss.position(), 24, 1.2f);
					Fx.sound(level, boss.position(), SoundEvents.GENERIC_EXPLODE, 1.4f, 0.6f);
					List<Vec3> spots = new ArrayList<>();
					for (ServerPlayer p : near(level, boss.position(), 22)) spots.add(p.position());
					for (int i = 0; i < (f.enraged ? 6 : 3); i++) {
						double a = level.random.nextDouble() * Math.PI * 2, r = 3 + level.random.nextDouble() * 6;
						spots.add(f.home.add(Math.cos(a) * r, 0, Math.sin(a) * r));
					}
					for (Vec3 s : spots) {
						Fx.telegraph(level, ParticleTypes.FLAME, s.add(0, 0.15, 0), 1.5, 20); // 2.26: glows until the hit lands
						Fx.later(20, () -> {
							Vfx.pillar(level, s, 4, 1.2, 0xFF6A1E, 12); // a geyser of fire
							Vfx.flare(level, s.add(0, 0.6, 0), 1.8, 0xFFB040, 6);
							level.sendParticles(ParticleTypes.LAVA, s.x, s.y + 0.5, s.z, 6, 0.3, 0.3, 0.3, 0);
							level.sendParticles(ParticleTypes.FLAME, s.x, s.y + 1.5, s.z, 12, 0.4, 1.2, 0.4, 0.05);
							Fx.sound(level, s, SoundEvents.FIRECHARGE_USE, 1.2f, 0.6f);
							for (ServerPlayer q : near(level, s, 1.8)) {
								q.hurt(boss.damageSources().inFire(), dmg * 1.1f);
								q.igniteForSeconds(5);
								q.setDeltaMovement(q.getDeltaMovement().add(0, 0.9, 0));
								q.hurtMarked = true;
							}
						});
					}
				});
			}
			case 3 -> { // Rally the Legion: beats his shield and the legion answers
				Anims.play(boss, Anim.ROAR);
				Fx.sound(level, boss.position(), SoundEvents.RAID_HORN.value(), 2f, 1.2f);
				int n = Math.min(f.enraged ? 3 : 2, 5 - f.minions.size());
				for (int i = 0; i < n; i++) {
					Mob m = (i == 2 ? ModEntities.HELLFIRE_ARCHER : ModEntities.DEMON_LEGIONNAIRE).create(level);
					if (m == null) continue;
					double a = level.random.nextDouble() * Math.PI * 2;
					m.moveTo(f.home.x + Math.cos(a) * 7, f.home.y, f.home.z + Math.sin(a) * 7, 0, 0);
					m.finalizeSpawn(level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
					m.addTag(Structures.WAVE);
					level.addFreshEntity(m);
					m.setTarget(target);
					f.minions.add(m.getUUID());
					Fx.particles(level, ParticleTypes.FLAME, m.position().add(0, 1, 0), 20, 0.4, 0.03);
				}
			}
			default -> { // enraged: Chain Whirl - two turns of the flail, keep away
				Anims.play(boss, Anim.WHIRL);
				Fx.ring(level, Fx.dust(0xFF5A1E, 1.6f), boss.position().add(0, 0.2, 0), 5, 50);
				for (int k = 1; k <= 3; k++) {
					Fx.later(k * 9, () -> {
						if (!boss.isAlive()) return;
						Fx.ring(level, ParticleTypes.FLAME, boss.position().add(0, 1.2, 0), 4.5, 36);
						Fx.sound(level, boss.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.5f, 0.6f);
						for (ServerPlayer p : near(level, boss.position(), 5)) {
							p.hurt(boss.damageSources().mobAttack(boss), dmg * 0.7f);
							Vec3 away = p.position().subtract(boss.position()).normalize();
							p.setDeltaMovement(away.x * 1.2, 0.4, away.z * 1.2);
							p.hurtMarked = true;
						}
					});
				}
			}
		}
	}

	/** The Champion's Bulwark: while it's up, hits from in front of him are blocked (called from Combat.allowDamage). */
	public static boolean blocks(LivingEntity victim, DamageSource source) {
		if (!victim.getTags().contains(TAG) || victim.getType() != ModEntities.INFERNAL_CHAMPION) return false;
		Fight f = FIGHTS.get(victim.getUUID());
		if (f == null || victim.level().getGameTime() > f.guardUntil) return false;
		Vec3 from = source.getSourcePosition();
		if (from == null) return false;
		Vec3 look = Vec3.directionFromRotation(0, victim.getYRot());
		Vec3 to = from.subtract(victim.position()).multiply(1, 0, 1).normalize();
		if (look.dot(to) < 0.35) return false; // from the side or behind: it lands
		if (victim.level() instanceof ServerLevel level) {
			Fx.sound(level, victim.position(), SoundEvents.SHIELD_BLOCK, 1.5f, 0.7f);
			Fx.particles(level, ParticleTypes.FLAME, victim.position().add(look.scale(1.2)).add(0, 1.3, 0), 12, 0.3, 0.05);
			if (source.getEntity() instanceof ServerPlayer p) Fx.bar(p, "Blocked! Get behind him.", 0xFFFF5A1E);
		}
		return true;
	}

	// ---------------------------------------------------------------- the Frozen Regent

	private static final Map<BlockPos, Long> CAGES = new HashMap<>();

	private static void regent(ServerLevel level, Mob boss, Fight f, ServerPlayer target, int move) {
		float dmg = dmg(f);
		switch (move) {
			case 0 -> { // Glacial Spikes: a line of ice erupts along the floor toward you
				Anims.play(boss, Anim.CAST);
				Vec3 from = boss.position(), dir = target.position().subtract(from).multiply(1, 0, 1).normalize();
				for (int lane = -1; lane <= 1; lane++) {
					Vec3 side = new Vec3(-dir.z, 0, dir.x).scale(lane * 1.6);
					for (int k = 1; k <= 14; k++) {
						Vec3 at = from.add(dir.scale(k * 1.2)).add(side.scale(k / 14.0 * 2));
						final int kk = k;
						Fx.later(6 + k, () -> {
							level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 0.2, at.z, 6, 0.2, 0.05, 0.2, 0.01);
							if (kk % 2 == 0) level.sendParticles(ParticleTypes.ITEM_SNOWBALL, at.x, at.y + 0.8, at.z, 6, 0.15, 0.6, 0.15, 0.05);
							Fx.sound(level, at, SoundEvents.GLASS_BREAK, 0.4f, 1.5f);
							for (ServerPlayer q : near(level, at, 1.1)) {
								q.hurt(boss.damageSources().freeze(), dmg * 0.8f);
								q.setDeltaMovement(q.getDeltaMovement().add(0, 0.7, 0));
								q.hurtMarked = true;
								q.setTicksFrozen(Math.max(q.getTicksFrozen(), 160));
							}
						});
					}
				}
			}
			case 1 -> { // Winter's Grasp: the scepter strikes the ice and you're caged in rime glass
				Anims.play(boss, Anim.SLAM);
				Fx.telegraph(level, Fx.dust(0xA8D8FF, 1.5f), target.position().add(0, 0.1, 0), 1.4, 13); // 2.26: glows until the hit lands
				Fx.later(13, () -> {
					if (!boss.isAlive() || !target.isAlive()) return;
					BlockPos c = target.blockPosition();
					long until = level.getGameTime() + 60;
					for (int y = 0; y <= 2; y++)
						for (int dx = -1; dx <= 1; dx++)
							for (int dz = -1; dz <= 1; dz++) {
								boolean shell = y == 2 || Math.abs(dx) == 1 || Math.abs(dz) == 1;
								BlockPos q = c.offset(dx, y, dz);
								if (shell && level.getBlockState(q).isAir()) {
									level.setBlock(q, AbyssBlocks.FROSTGLASS.defaultBlockState(), 3);
									CAGES.put(q.immutable(), until);
								}
							}
					target.hurt(boss.damageSources().freeze(), dmg * 0.6f);
					target.setTicksFrozen(Math.max(target.getTicksFrozen(), 200));
					Combat.give(target, MobEffects.MOVEMENT_SLOWDOWN, 60, 3);
					Fx.sound(level, target.position(), SoundEvents.GLASS_PLACE, 2f, 0.6f);
					Fx.bar(target, "Winter's Grasp! Break out of the ice.", 0xFFA8D8FF);
				});
			}
			case 2 -> { // Royal Decree: the frozen knights wake, and the fallen rise again from the ice
				Anims.play(boss, Anim.DECREE);
				Fx.sound(level, boss.position(), SoundEvents.EVOKER_PREPARE_SUMMON, 1.5f, 0.6f);
				for (ServerPlayer p : near(level, boss.position(), 40)) Fx.system(p, "[" + f.kind.title + "]", "\"Rise, my knights.\"", f.kind.color);
				Fx.later(15, () -> {
					if (!boss.isAlive()) return;
					int woken = 0; // statues still sleeping in the nave wake first
					for (Mob m : level.getEntitiesOfClass(Mob.class, boss.getBoundingBox().inflate(30, 8, 30), m -> m.getTags().contains(Structures.STATUE))) {
						if (woken >= 2) break;
						Structures.wakeStatue(level, m, target);
						f.minions.add(m.getUUID());
						woken++;
					}
					int n = Math.min((f.enraged ? 3 : 2) - woken, 5 - f.minions.size());
					for (int i = 0; i < n; i++) {
						Mob m = ModEntities.ICE_ELF_ARCHER.create(level);
						if (m == null) continue;
						double a = level.random.nextDouble() * Math.PI * 2;
						m.moveTo(boss.getX() + Math.cos(a) * 4, boss.getY(), boss.getZ() + Math.sin(a) * 4, 0, 0);
						m.finalizeSpawn(level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
						m.addTag(Structures.TAG);
						level.addFreshEntity(m);
						m.setTarget(target);
						f.minions.add(m.getUUID());
						Fx.particles(level, ParticleTypes.SNOWFLAKE, m.position().add(0, 1, 0), 40, 0.4, 0.05);
						Fx.sound(level, m.position(), SoundEvents.GLASS_BREAK, 1f, 0.7f);
					}
				});
			}
			case 3 -> { // Blizzard: four pulses of freezing wind around the throne room
				Anims.play(boss, Anim.ROAR);
				for (int k = 0; k < 4; k++) {
					Fx.later(8 + k * 10, () -> {
						if (!boss.isAlive()) return;
						Fx.ring(level, ParticleTypes.SNOWFLAKE, boss.position().add(0, 1.5, 0), 10, 90);
						Fx.sound(level, boss.position(), SoundEvents.POWDER_SNOW_STEP, 2f, 0.5f);
						for (ServerPlayer p : near(level, boss.position(), 12)) {
							Combat.give(p, MobEffects.MOVEMENT_SLOWDOWN, 50, 1);
							p.setTicksFrozen(Math.max(p.getTicksFrozen(), 160));
							p.hurt(boss.damageSources().freeze(), dmg * 0.3f);
						}
					});
				}
			}
			default -> { // enraged: Absolute Throne - he slams the scepter down and a ring of spikes bursts out
				Anims.play(boss, Anim.SLAM);
				Fx.telegraph(level, Fx.dust(0xA8D8FF, 1.8f), boss.position().add(0, 0.15, 0), 7, 13); // 2.26: glows until the hit lands
				Fx.later(13, () -> {
					if (!boss.isAlive()) return;
					for (int ring = 1; ring <= 3; ring++) {
						final double r = ring * 2.5;
						Fx.later(ring * 4, () -> {
							Fx.ring(level, ParticleTypes.ITEM_SNOWBALL, boss.position().add(0, 0.6, 0), r, (int) (r * 10));
							for (ServerPlayer p : near(level, boss.position(), r + 0.8))
								if (p.distanceTo(boss) > r - 2) {
									p.hurt(boss.damageSources().freeze(), dmg);
									p.setDeltaMovement(p.getDeltaMovement().add(0, 0.8, 0));
									p.hurtMarked = true;
								}
						});
					}
				});
			}
		}
	}

	/** Winter's Grasp cages melt after 3 seconds. */
	private static void meltCages(MinecraftServer server) {
		if (CAGES.isEmpty()) return;
		ServerLevel level = server.getLevel(Monarchs.REALM);
		if (level == null) return;
		long now = level.getGameTime();
		CAGES.entrySet().removeIf(en -> {
			if (en.getValue() > now) return false;
			if (level.getBlockState(en.getKey()).is(AbyssBlocks.FROSTGLASS)) level.setBlock(en.getKey(), Blocks.AIR.defaultBlockState(), 3);
			return true;
		});
	}

	// ---------------------------------------------------------------- the Star Oracle

	private static void oracle(ServerLevel level, Mob boss, Fight f, ServerPlayer target, int move) {
		float dmg = dmg(f);
		switch (move) {
			case 0 -> { // Starfall: marked circles, then stars crash into them
				Anims.play(boss, Anim.STARFALL);
				List<Vec3> spots = new ArrayList<>();
				for (ServerPlayer p : near(level, boss.position(), 24)) spots.add(p.position());
				for (int i = 0; i < (f.enraged ? 5 : 3); i++) {
					double a = level.random.nextDouble() * Math.PI * 2, r = 2 + level.random.nextDouble() * 7;
					spots.add(f.home.add(Math.cos(a) * r, 0, Math.sin(a) * r));
				}
				for (Vec3 s : spots) {
					Fx.telegraph(level, Fx.dust(0xFFE89A, 1.4f), s.add(0, 0.15, 0), 2, 14); // 2.26: glows until the hit lands
					for (int k = 0; k < 6; k++) {
						final int kk = k;
						Fx.later(14 + k * 2, () -> level.sendParticles(ParticleTypes.END_ROD, s.x, s.y + 12 - kk * 2, s.z, 2, 0.1, 0.1, 0.1, 0));
					}
					Fx.later(14, () -> Vfx.orb(level, s.add(0, 12, 0), new Vec3(0, -1, 0), 0.9, 0xFFE89A, 12)); // a falling star
					Fx.later(26, () -> {
						Vfx.flare(level, s.add(0, 0.6, 0), 2.6, 0xFFE89A, 7);
						Vfx.wave(level, s, 2.8, 0xFFE89A, 10);
						Vfx.pillar(level, s, 5, 0.9, 0xFFF4C0, 10);
						level.sendParticles(ParticleTypes.END_ROD, s.x, s.y + 0.5, s.z, 12, 0.3, 0.3, 0.3, 0.15);
						Fx.sound(level, s, SoundEvents.FIREWORK_ROCKET_BLAST, 1.5f, 0.8f);
						for (ServerPlayer q : near(level, s, 2.2)) {
							q.hurt(boss.damageSources().indirectMagic(boss, boss), dmg * 1.1f);
							Fx.impact(q, Fx.IMPACT_WHITE, 0.5f);
						}
					});
				}
			}
			case 1 -> { // Gravity Well: everyone is pulled in for two seconds, then thrown out
				Anims.play(boss, Anim.VORTEX);
				Fx.sound(level, boss.position(), SoundEvents.PORTAL_TRIGGER, 1f, 1.6f);
				for (int k = 0; k < 8; k++) {
					Fx.later(k * 4, () -> {
						if (!boss.isAlive()) return;
						Fx.ring(level, ParticleTypes.REVERSE_PORTAL, boss.position().add(0, 1, 0), 8, 40);
						for (ServerPlayer p : near(level, boss.position(), 14)) {
							Vec3 in = boss.position().subtract(p.position()).normalize().scale(f.enraged ? 0.38 : 0.28);
							p.setDeltaMovement(p.getDeltaMovement().add(in.x, 0.02, in.z));
							p.hurtMarked = true;
						}
					});
				}
				Fx.later(34, () -> {
					if (!boss.isAlive()) return;
					Vfx.flare(level, boss.position().add(0, 1.2, 0), 3, 0xFFE89A, 8);
					Vfx.wave(level, boss.position(), 5, 0xFFE89A, 12);
					Fx.sound(level, boss.position(), SoundEvents.GENERIC_EXPLODE, 1.2f, 1.4f);
					for (ServerPlayer p : near(level, boss.position(), 5)) {
						Vec3 away = p.position().subtract(boss.position()).normalize();
						p.setDeltaMovement(away.x * 2, 0.8, away.z * 2);
						p.hurtMarked = true;
						p.hurt(boss.damageSources().indirectMagic(boss, boss), dmg * 1.3f);
					}
				});
			}
			case 2 -> { // Inversion: gravity flips - everyone close floats up, then drops
				Anims.play(boss, Anim.CAST);
				Fx.sound(level, boss.position(), SoundEvents.SHULKER_SHOOT, 1.5f, 0.6f);
				for (ServerPlayer p : near(level, boss.position(), 16)) {
					Combat.give(p, MobEffects.LEVITATION, 30, 2);
					Fx.particles(level, ParticleTypes.END_ROD, p.position().add(0, 0.5, 0), 20, 0.4, 0.05);
					Fx.bar(p, "Inversion! Gravity bends around the Oracle.", 0xFFFFD27A);
				}
			}
			case 3 -> { // Astral Blink: it vanishes and reappears across the room, leaving star mines behind
				Anims.play(boss, Anim.LEAP);
				Vec3 old = boss.position();
				double a = level.random.nextDouble() * Math.PI * 2;
				Vec3 to = f.home.add(Math.cos(a) * 5, 2, Math.sin(a) * 5);
				Fx.particles(level, ParticleTypes.END_ROD, old.add(0, 1, 0), 40, 0.6, 0.1);
				boss.teleportTo(to.x, to.y, to.z);
				Fx.sound(level, to, SoundEvents.ENDERMAN_TELEPORT, 1.2f, 1.4f);
				for (int i = 0; i < 3; i++) {
					double b = i * Math.PI * 2 / 3;
					Vec3 mine = old.add(Math.cos(b) * 2, 0, Math.sin(b) * 2);
					for (int k = 0; k < 4; k++) Fx.later(k * 8, () -> level.sendParticles(ParticleTypes.END_ROD, mine.x, mine.y + 0.3, mine.z, 3, 0.1, 0.1, 0.1, 0));
					Fx.later(36, () -> {
						Vfx.flare(level, mine.add(0, 0.5, 0), 1.8, 0xFFE89A, 6);
						Vfx.burst(level, mine.add(0, 0.5, 0), 8, 0.6, 0.9, 0xFFF4C0);
						for (ServerPlayer q : near(level, mine, 1.8)) q.hurt(boss.damageSources().indirectMagic(boss, boss), dmg * 0.9f);
					});
				}
			}
			default -> { // enraged: Supernova - a long charge, then everything within 9 blocks is hit hard. Run!
				Anims.play(boss, Anim.SUMMON);
				for (ServerPlayer p : near(level, boss.position(), 30)) Fx.system(p, "[" + f.kind.title + "]", "SUPERNOVA - get away from it!", Fx.RED);
				for (int k = 0; k < 5; k++) {
					final double r = 9 - k * 1.6;
					Fx.later(k * 6, () -> Fx.ring(level, Fx.dust(0xFFFFFF, 2f), boss.position().add(0, 0.5, 0), r, (int) (r * 10)));
				}
				Fx.later(40, () -> {
					if (!boss.isAlive()) return;
					Vfx.flare(level, boss.position().add(0, 1.5, 0), 9, 0xFFFFFF, 10); // SUPERNOVA
					Vfx.wave(level, boss.position(), 10, 0xFFE89A, 16);
					Vfx.wave(level, boss.position(), 6, 0xFFFFFF, 10);
					Vfx.burst(level, boss.position().add(0, 1.5, 0), 24, 1.4, 2.0, 0xFFF4C0);
					level.sendParticles(ParticleTypes.END_ROD, boss.getX(), boss.getY() + 1, boss.getZ(), 40, 1, 1, 1, 0.5);
					Fx.shake(level, boss.position(), 30, 1.5f);
					Fx.sound(level, boss.position(), SoundEvents.GENERIC_EXPLODE, 2f, 1.2f);
					for (ServerPlayer p : near(level, boss.position(), 9)) {
						p.hurt(boss.damageSources().indirectMagic(boss, boss), dmg * 2.2f);
						Fx.impact(p, Fx.IMPACT_WHITE, 0.9f);
					}
				});
			}
		}
	}

	// ================================================================ rewards

	public static void onDeath(LivingEntity dead, DamageSource source) {
		if (!dead.getTags().contains(TAG) || !(dead.level() instanceof ServerLevel level)) return;
		Fight f = FIGHTS.remove(dead.getUUID());
		Kind kind = Kind.CHAMPION;
		int power = 60;
		for (String t : dead.getTags())
			if (t.startsWith(TAG + ":")) {
				try {
					String[] parts = t.split(":");
					kind = Kind.values()[Integer.parseInt(parts[1])];
					power = Integer.parseInt(parts[2]);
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
		dead.spawnAtLocation(new ItemStack(kind.material(), 2 + r.nextInt(2)));
		dead.spawnAtLocation(new ItemStack(Gear.PRISMATIC_CORE, 2 + r.nextInt(2)));
		dead.spawnAtLocation(new ItemStack(Content.AWAKENING_ESSENCE, 1));
		dead.spawnAtLocation(new ItemStack(switch (kind) {
			case CHAMPION -> Content.DEMON_HORN;
			case REGENT -> Content.FROST_HEART;
			case ORACLE -> Content.CELESTIAL_FEATHER;
		}, 3 + r.nextInt(3)));
		Fx.particles(level, ParticleTypes.TOTEM_OF_UNDYING, dead.position().add(0, 1.5, 0), 150, 1.5, 0.5);
		if (kind != Kind.CHAMPION) Structures.openVault(level, dead.blockPosition()); // the Colosseum's gauntlet breaks its own seals
		int xp = 3000 + power * 90, gold = 2000 + power * 50;
		for (ServerPlayer p : near(level, dead.position(), 56)) {
			Progress.giveGold(p, gold);
			Progress.giveXp(p, xp);
			Progress.data(p).bossKills++;
			Gear.rollGearDrop(p, dead, 4, 0.30f);
			Gear.rollGearDrop(p, dead, 5, 0.05f);
			int bit = 1 << kind.ordinal();
			PlayerData d = Progress.data(p);
			if ((d.guardiansSlain & bit) == 0) {
				d.guardiansSlain |= bit;
				Trophies.award(p, kind.trophy());
			}
			Progress.bigTitle(p, "GUARDIAN SLAIN", kind.title, kind.color);
			Fx.system(p, "[Victory] " + kind.title, xp + " XP, " + gold + " Gold, " + new ItemStack(kind.material()).getHoverName().getString() + " and Prismatic Cores.", kind.color);
			Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.9f);
			Progress.checkTitles(p);
		}
	}

	public static void tickAll(MinecraftServer server, long tick) {
		tick(server, tick);
		if (tick % 10 == 0) meltCages(server);
	}

	public static void clearAll() {
		for (Fight f : FIGHTS.values()) f.bar.removeAllPlayers();
		FIGHTS.clear();
		CAGES.clear();
	}
}
