package com.ascend;

import com.ascend.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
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
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Hidden bosses of The Abyss. Seal Stones (glowing rune blocks, rare on the surface) each hold one.
 * Touch a Seal and its boss wakes up: which one depends on the biome. Big XP, Prismatic Cores, rare loot.
 */
public final class HiddenBosses {
	private HiddenBosses() {}

	public static final String TAG = "ascend_hidden_boss";

	public enum Kind {
		CRYSTAL("Crystal Colossus", "The ground cracks with amethyst...", 0xFFB07CFF, BossEvent.BossBarColor.PURPLE),
		AURORA("Aurora Wraith", "The northern lights scream...", 0xFF5CF0C8, BossEvent.BossBarColor.GREEN),
		NEON("Neon Stalker", "Something glows in the dark...", 0xFFFF4FD8, BossEvent.BossBarColor.PINK),
		VOID("Void Knight", "The sky tears open...", 0xFF8A5CFF, BossEvent.BossBarColor.BLUE);

		public final String title, omen;
		public final int color;
		public final BossEvent.BossBarColor bar;

		Kind(String title, String omen, int color, BossEvent.BossBarColor bar) {
			this.title = title;
			this.omen = omen;
			this.color = color;
			this.bar = bar;
		}

		EntityType<? extends Mob> type() {
			return switch (this) {
				case CRYSTAL -> ModEntities.CRYSTAL_COLOSSUS;
				case AURORA -> ModEntities.AURORA_WRAITH;
				case NEON -> ModEntities.NEON_STALKER;
				case VOID -> ModEntities.VOID_KNIGHT;
			};
		}

		static Kind forBiome(Holder<Biome> biome, net.minecraft.util.RandomSource r) {
			String id = Abyss.base(biome.unwrapKey().map(k -> k.location().getPath()).orElse(""));
			return switch (id) {
				case "crystal_expanse" -> CRYSTAL;
				case "aurora_tundra" -> AURORA;
				case "neon_fungal_forest", "neon_caverns" -> NEON;
				case "void_scar" -> VOID;
				default -> values()[r.nextInt(values().length)];
			};
		}
	}

	private static class Fight {
		UUID boss;
		Kind kind;
		int power; // the level of the player who woke it
		ServerBossEvent bar;
		int clock, idle;
		boolean enraged;
		Vec3 home; // where its Seal stood: it guards that spot and never strays far from it
		long shellUntil; // Crystal Colossus: Crystal Shell
	}

	private static final double LEASH = 18;

	private static final Map<UUID, Fight> FIGHTS = new HashMap<>();

	// ---------------------------------------------------------------- waking a boss

	public static void awaken(ServerLevel level, BlockPos seal, ServerPlayer p) {
		if (!Abyss.isAbyss(level)) return;
		PlayerData d = Progress.data(p);
		Kind kind = Kind.forBiome(level.getBiome(seal), level.random);
		Mob boss = kind.type().create(level);
		if (boss == null) return;

		level.setBlock(seal, StructureBlocks.SHATTERED_SEAL.defaultBlockState(), 3); // the seal shatters
		Vec3 at = Vec3.atBottomCenterOf(seal.above());
		boss.moveTo(at.x + 3, at.y, at.z, level.random.nextFloat() * 360, 0);
		boss.addTag(TAG);
		boss.addTag(TAG + ":" + kind.ordinal() + ":" + d.level);
		boss.addTag(TAG + "_home:" + seal.getX() + ":" + seal.getY() + ":" + seal.getZ());
		boss.finalizeSpawn(level, level.getCurrentDifficultyAt(boss.blockPosition()), MobSpawnType.EVENT, null);
		setup(boss, kind, d.level);
		level.addFreshEntity(boss);
		boss.setTarget(p);
		attach(boss, kind, d.level);

		LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
		if (bolt != null) {
			bolt.moveTo(boss.getX(), boss.getY(), boss.getZ(), 0, 0);
			bolt.setVisualOnly(true);
			level.addFreshEntity(bolt);
		}
		for (int i = 0; i < 5; i++) {
			final double r = 1 + i * 1.5;
			Fx.later(i * 3, () -> Fx.ring(level, Fx.dust(kind.color & 0xFFFFFF, 2f), at.add(0, 0.2, 0), r, (int) (r * 12)));
		}
		Fx.particles(level, ParticleTypes.EXPLOSION_EMITTER, at, 1, 0, 0);
		Fx.sound(level, at, SoundEvents.WITHER_SPAWN, 1.2f, 0.8f);
		Anims.play(boss, Anim.ROAR);
		for (ServerPlayer o : level.players()) {
			if (o.distanceToSqr(boss) > 64 * 64) continue;
			Progress.bigTitle(o, "HIDDEN BOSS", kind.title, kind.color);
			Fx.system(o, "[WARNING] A Seal has been broken", kind.omen, kind.color);
			Fx.impact(o, Fx.IMPACT_VIOLET, 0.7f);
		}
	}

	/**
	 * A structure guardian (2.17): it waits in its structure's vault room, still as a statue, until a player comes
	 * close; then it wakes as a full hidden-boss fight, scaled to that player, and stays near its vault.
	 */
	public static void awakenGuardian(ServerLevel level, Mob boss, Kind kind, ServerPlayer p) {
		PlayerData d = Progress.data(p);
		for (String t : List.copyOf(boss.getTags())) if (t.startsWith(Structures.GUARDIAN)) boss.removeTag(t);
		boss.setNoAi(false);
		boss.setInvulnerable(false);
		boss.setSilent(false);
		BlockPos home = boss.blockPosition();
		boss.addTag(TAG);
		boss.addTag(TAG + ":" + kind.ordinal() + ":" + d.level);
		boss.addTag(TAG + "_home:" + home.getX() + ":" + (home.getY() - 1) + ":" + home.getZ());
		setup(boss, kind, d.level);
		boss.setTarget(p);
		attach(boss, kind, d.level);
		Vec3 at = boss.position();
		for (int i = 0; i < 5; i++) {
			final double r = 1 + i * 1.5;
			Fx.later(i * 3, () -> Fx.ring(level, Fx.dust(kind.color & 0xFFFFFF, 2f), at.add(0, 0.2, 0), r, (int) (r * 12)));
		}
		Fx.sound(level, at, SoundEvents.WITHER_SPAWN, 1.2f, 0.9f);
		Anims.play(boss, Anim.ROAR);
		for (ServerPlayer o : level.players()) {
			if (o.distanceToSqr(boss) > 48 * 48) continue;
			Progress.bigTitle(o, "STRUCTURE GUARDIAN", kind.title, kind.color);
			Fx.system(o, "[WARNING] The guardian wakes", "Defeat " + kind.title + " to break the seals on the vault.", kind.color);
		}
	}

	private static void setup(Mob boss, Kind kind, int power) {
		double hp = 400 + 30.0 * power;
		Progress.set(boss, Attributes.MAX_HEALTH, Ascend.id("hidden_hp"), hp - boss.getAttributeBaseValue(Attributes.MAX_HEALTH), AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.ATTACK_DAMAGE, Ascend.id("hidden_dmg"), 6 + power * 0.35, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.ARMOR, Ascend.id("hidden_armor"), 10, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.KNOCKBACK_RESISTANCE, Ascend.id("hidden_kb"), 0.8, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.FOLLOW_RANGE, Ascend.id("hidden_range"), 32, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.SCALE, Ascend.id("hidden_scale"), kind == Kind.NEON || kind == Kind.CRYSTAL ? 0.5 : 0.8, AttributeModifier.Operation.ADD_VALUE);
		boss.setHealth(boss.getMaxHealth());
		boss.setPersistenceRequired();
		boss.setCustomName(Component.literal(kind.title).withStyle(s -> s.withColor(kind.color & 0xFFFFFF).withBold(true)));
		boss.setCustomNameVisible(false); // 2.24: names only show when you look at the mob
		for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) boss.setDropChance(slot, 0f);
		if (kind == Kind.VOID) boss.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.NETHERITE_SWORD));
		if (kind == Kind.AURORA) boss.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.BOW));
	}

	private static void attach(Mob boss, Kind kind, int power) {
		Fight f = new Fight();
		f.boss = boss.getUUID();
		f.kind = kind;
		f.power = power;
		f.bar = new ServerBossEvent(Component.literal("Hidden Boss: " + kind.title), kind.bar, BossEvent.BossBarOverlay.NOTCHED_12);
		f.home = boss.position();
		for (String t : boss.getTags()) {
			if (!t.startsWith(TAG + "_home:")) continue;
			String[] p = t.split(":");
			try {
				f.home = new Vec3(Integer.parseInt(p[1]) + 0.5, Integer.parseInt(p[2]) + 1, Integer.parseInt(p[3]) + 0.5);
			} catch (RuntimeException ignored) {
			}
		}
		FIGHTS.put(boss.getUUID(), f);
	}

	/** A hidden boss reloaded from disk (or after a restart) gets its fight back. */
	public static void onLoad(Entity e, ServerLevel level) {
		if (!(e instanceof Mob mob) || !mob.getTags().contains(TAG) || FIGHTS.containsKey(mob.getUUID())) return;
		for (String t : mob.getTags()) {
			if (!t.startsWith(TAG + ":")) continue;
			String[] parts = t.split(":");
			try {
				attach(mob, Kind.values()[Integer.parseInt(parts[1])], Integer.parseInt(parts[2]));
			} catch (RuntimeException ignored) {
				attach(mob, Kind.CRYSTAL, 30);
			}
			return;
		}
	}

	// ---------------------------------------------------------------- the fight

	public static void tick(MinecraftServer server, long tick) {
		if (FIGHTS.isEmpty() || tick % 5 != 0) return;
		ServerLevel abyss = server.getLevel(Abyss.ABYSS);
		if (abyss == null) return;
		for (Fight f : new ArrayList<>(FIGHTS.values())) {
			Entity e = abyss.getEntity(f.boss);
			if (!(e instanceof Mob boss) || !boss.isAlive()) {
				if (e == null) { // unloaded: hide the bar, keep the fight for when it loads again
					f.bar.removeAllPlayers();
				}
				continue;
			}
			// it guards its Seal: pulled back if it strays, and it heals if everyone leaves
			if (f.home != null && boss.position().distanceToSqr(f.home) > LEASH * LEASH) {
				Fx.particles(abyss, ParticleTypes.REVERSE_PORTAL, boss.position().add(0, 1, 0), 40, 0.6, 0.1);
				boss.teleportTo(f.home.x, f.home.y, f.home.z);
				boss.setDeltaMovement(Vec3.ZERO);
			}
			if (f.home != null && near(abyss, f.home, LEASH + 8).isEmpty()) {
				boss.setTarget(null);
				if (++f.idle > 120) boss.setHealth(boss.getMaxHealth()); // 30 s alone: fully healed
				continue;
			}
			f.idle = 0;
			if (f.home != null && boss.getTarget() != null && boss.getTarget().position().distanceToSqr(f.home) > (LEASH + 6) * (LEASH + 6))
				boss.setTarget(null);
			// boss bar for everyone nearby
			f.bar.setProgress(boss.getHealth() / boss.getMaxHealth());
			for (ServerPlayer p : abyss.players()) {
				if (p.distanceToSqr(boss) < 48 * 48) f.bar.addPlayer(p);
				else f.bar.removePlayer(p);
			}
			if (!f.enraged && boss.getHealth() < boss.getMaxHealth() * 0.5f) {
				f.enraged = true;
				Anims.play(boss, Anim.ROAR);
				Combat.give(boss, MobEffects.DAMAGE_BOOST, 20 * 600, 1);
				Combat.give(boss, MobEffects.MOVEMENT_SPEED, 20 * 600, 0);
				Fx.sound(abyss, boss.position(), SoundEvents.ENDER_DRAGON_GROWL, 1.2f, 0.9f);
				Fx.ring(abyss, Fx.dust(f.kind.color & 0xFFFFFF, 2f), boss.position().add(0, 0.3, 0), 5, 60);
				for (ServerPlayer p : near(abyss, boss.position(), 40)) Fx.system(p, "[" + f.kind.title + "]", "It's enraged!", Fx.RED);
			}
			f.clock++;
			int period = f.enraged ? 16 : 22; // in 5-tick steps: every 4-5.5 seconds
			if (f.clock % period == 0) ability(abyss, boss, f, (f.clock / period) % 6);
		}
	}

	private static List<ServerPlayer> near(ServerLevel level, Vec3 at, double r) {
		List<ServerPlayer> list = new ArrayList<>();
		for (ServerPlayer p : level.players())
			if (!p.isSpectator() && !p.isCreative() && p.isAlive() && p.position().distanceTo(at) <= r) list.add(p);
		return list;
	}

	private static void ability(ServerLevel level, Mob boss, Fight f, int move) {
		List<ServerPlayer> targets = near(level, boss.position(), 24);
		if (targets.isEmpty()) return;
		ServerPlayer target = targets.get(level.random.nextInt(targets.size()));
		float dmg = (float) (8 + f.power * 0.4);
		int rgb = f.kind.color & 0xFFFFFF;
		switch (move) {
			case 0 -> { // ground slam with a tell
				Anims.play(boss, Anim.SLAM);
				Fx.telegraph(level, Fx.dust(rgb, 1.6f), boss.position().add(0, 0.15, 0), 6, 13); // 2.26: glows until the hit lands
				Fx.later(13, () -> {
					if (!boss.isAlive()) return;
					Fx.ring(level, ParticleTypes.EXPLOSION, boss.position().add(0, 0.5, 0), 4, 16);
					Fx.shake(level, boss.position(), 20, 1.4f);
					Fx.sound(level, boss.position(), SoundEvents.GENERIC_EXPLODE, 1f, 0.7f);
					for (ServerPlayer p : near(level, boss.position(), 6.5)) {
						Vec3 away = p.position().subtract(boss.position()).normalize();
						p.setDeltaMovement(away.x * 1.5, 0.6, away.z * 1.5);
						p.hurtMarked = true;
						p.hurt(boss.damageSources().mobAttack(boss), dmg * 1.4f);
						Fx.impact(p, Fx.IMPACT_RED, 0.6f);
					}
				});
			}
			case 1 -> { // summon abyssal minions
				Anims.play(boss, Anim.SUMMON);
				EntityType<?>[] pool = Abyss.minionsFor(level, boss.blockPosition());
				for (int i = 0; i < 3 + (f.enraged ? 2 : 0); i++) {
					Entity m = pool[level.random.nextInt(pool.length)].create(level);
					if (!(m instanceof Mob mob)) continue;
					double a = level.random.nextDouble() * Math.PI * 2;
					mob.moveTo(boss.getX() + Math.cos(a) * 3, boss.getY(), boss.getZ() + Math.sin(a) * 3, 0, 0);
					mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
					level.addFreshEntity(mob);
					mob.setTarget(target);
					Fx.particles(level, ParticleTypes.SCULK_SOUL, mob.position().add(0, 0.5, 0), 10, 0.3, 0.05);
				}
				Fx.sound(level, boss.position(), SoundEvents.EVOKER_PREPARE_SUMMON, 1.2f, 0.7f);
			}
			case 2 -> { // leap onto a player
				Anims.play(boss, Anim.LEAP);
				Fx.trail(level, boss, rgb, 10, 2);
				Vec3 to = target.position().subtract(boss.position());
				boss.setDeltaMovement(to.x * 0.18, 0.9, to.z * 0.18);
				boss.hurtMarked = true;
				Fx.later(18, () -> {
					if (!boss.isAlive()) return;
					Fx.ring(level, ParticleTypes.CLOUD, boss.position().add(0, 0.2, 0), 3.5, 30);
					for (ServerPlayer p : near(level, boss.position(), 4)) p.hurt(boss.damageSources().mobAttack(boss), dmg);
				});
			}
			case 3 -> special(level, boss, f, target, dmg, rgb);
			case 4 -> special2(level, boss, f, target, dmg, rgb);
			default -> special3(level, boss, f, target, dmg, rgb);
		}
	}

	/** Each Seal boss's second move of its own (2.19). */
	private static void special2(ServerLevel level, Mob boss, Fight f, ServerPlayer target, float dmg, int rgb) {
		Anims.play(boss, Anim.CAST);
		switch (f.kind) {
			case CRYSTAL -> { // Shard Barrage: a fan of crystal shards at everyone in range
				for (ServerPlayer p : near(level, boss.position(), 20))
					for (int i = 0; i < 3; i++)
						Fx.later(i * 5, () -> MobStyles.bolt(level, boss, p, false, 1.1, Fx.dust(0xFFC4DE, 1.2f), 26, (v, at) -> {
							v.hurt(boss.damageSources().mobAttack(boss), dmg * 0.5f);
							Fx.particles(level, ParticleTypes.END_ROD, at, 8, 0.2, 0.05);
						}));
				Fx.sound(level, boss.position(), ModSounds.CRYSTAL_BURST, 2f, 0.7f);
			}
			case AURORA -> { // Ice Lances: piercing shards that freeze
				for (ServerPlayer p : near(level, boss.position(), 22))
					for (int i = 0; i < 3; i++)
						Fx.later(i * 6, () -> MobStyles.bolt(level, boss, p, false, 1.3, ParticleTypes.SNOWFLAKE, 24, (v, at) -> {
							v.hurt(boss.damageSources().freeze(), dmg * 0.55f);
							v.setTicksFrozen(Math.max(v.getTicksFrozen(), 160));
							Combat.give(v, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
						}));
				Fx.sound(level, boss.position(), ModSounds.ICE_SHARD, 2f, 0.8f);
			}
			case NEON -> { // Web Volley: sticky shots that root you
				for (ServerPlayer p : near(level, boss.position(), 18))
					MobStyles.bolt(level, boss, p, false, 0.9, ParticleTypes.ITEM_COBWEB, 30, (v, at) -> {
						Combat.give(v, MobEffects.MOVEMENT_SLOWDOWN, 40, 6);
						Combat.give(v, MobEffects.POISON, 60, 1);
						Fx.particles(level, ParticleTypes.ITEM_COBWEB, at, 20, 0.5, 0.02);
					});
				Fx.sound(level, boss.position(), ModSounds.WEB_SPIT, 2f, 0.7f);
			}
			case VOID -> { // Void Rend: a line of rifts tears along the ground toward you
				Vec3 from = boss.position(), dir = target.position().subtract(from).multiply(1, 0, 1).normalize();
				for (int k = 1; k <= 12; k++) {
					Vec3 at = from.add(dir.scale(k * 1.3));
					Fx.later(5 + k * 2, () -> {
						level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 0.4, at.z, 14, 0.25, 0.4, 0.25, 0.05);
						level.sendParticles(Fx.dust(0x8A3AFF, 1.5f), at.x, at.y + 0.1, at.z, 6, 0.3, 0.05, 0.3, 0);
						for (ServerPlayer q : near(level, at, 1.4)) {
							q.hurt(boss.damageSources().mobAttack(boss), dmg * 0.9f);
							Combat.give(q, MobEffects.WITHER, 60, 1);
						}
					});
				}
				Fx.sound(level, boss.position(), ModSounds.VOID_ORB, 2f, 0.7f);
			}
		}
	}

	/** Each Seal boss's third move of its own (2.19). */
	private static void special3(ServerLevel level, Mob boss, Fight f, ServerPlayer target, float dmg, int rgb) {
		switch (f.kind) {
			case CRYSTAL -> { // Crystal Shell: hardens for 4 s; hitting it then sprays shards back at you
				Anims.play(boss, Anim.ROAR);
				Combat.give(boss, MobEffects.DAMAGE_RESISTANCE, 80, 2);
				f.shellUntil = level.getGameTime() + 80;
				Fx.sound(level, boss.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 2f, 0.5f);
				for (int k = 0; k < 8; k++)
					Fx.later(k * 10, () -> {
						if (boss.isAlive()) Fx.ring(level, Fx.dust(0xFFC4DE, 1.6f), boss.position().add(0, 1.2, 0), 2.2, 20);
					});
				for (ServerPlayer p : near(level, boss.position(), 30)) Fx.bar(p, "Crystal Shell: hitting it now sprays shards back!", rgb);
			}
			case AURORA -> { // Whiteout: she vanishes into a blizzard, then reappears behind someone
				Anims.play(boss, Anim.CAST);
				Combat.give(boss, MobEffects.INVISIBILITY, 60, 0);
				for (int k = 0; k < 6; k++)
					Fx.later(k * 10, () -> {
						Fx.ring(level, ParticleTypes.SNOWFLAKE, boss.position().add(0, 1, 0), 8, 60);
						for (ServerPlayer p : near(level, boss.position(), 10)) Combat.give(p, MobEffects.MOVEMENT_SLOWDOWN, 30, 1);
					});
				Fx.later(60, () -> {
					if (!boss.isAlive() || !target.isAlive()) return;
					Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(2.5));
					boss.teleportTo(behind.x, target.getY(), behind.z);
					boss.removeEffect(MobEffects.INVISIBILITY);
					target.hurt(boss.damageSources().freeze(), dmg);
					Fx.impact(target, Fx.IMPACT_WHITE, 0.6f);
				});
			}
			case NEON -> { // Ceiling Drop: leaps high and crashes down, leaving a pool of venom
				Anims.play(boss, Anim.LEAP);
				boss.setDeltaMovement(0, 1.3, 0);
				boss.hurtMarked = true;
				Fx.later(14, () -> {
					if (!boss.isAlive() || !target.isAlive()) return;
					Vec3 to = target.position().subtract(boss.position());
					boss.setDeltaMovement(to.normalize().scale(1.5));
					boss.hurtMarked = true;
				});
				Fx.later(24, () -> {
					if (!boss.isAlive()) return;
					boss.fallDistance = 0;
					Fx.ring(level, Fx.dust(rgb, 1.8f), boss.position().add(0, 0.2, 0), 4, 40);
					for (ServerPlayer p : near(level, boss.position(), 4)) p.hurt(boss.damageSources().mobAttack(boss), dmg * 1.3f);
					net.minecraft.world.entity.AreaEffectCloud c = new net.minecraft.world.entity.AreaEffectCloud(level, boss.getX(), boss.getY(), boss.getZ());
					c.setRadius(3.5f);
					c.setDuration(120);
					c.setParticle(ParticleTypes.GLOW);
					c.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 60, 1));
					level.addFreshEntity(c);
				});
			}
			case VOID -> { // Gravity Collapse: everyone close is pulled in, then a crushing blast
				Anims.play(boss, Anim.SLAM);
				for (int k = 0; k < 6; k++)
					Fx.later(k * 4, () -> {
						if (!boss.isAlive()) return;
						Fx.ring(level, ParticleTypes.REVERSE_PORTAL, boss.position().add(0, 1, 0), 9, 50);
						for (ServerPlayer p : near(level, boss.position(), 12)) {
							Vec3 in = boss.position().subtract(p.position()).normalize().scale(0.35);
							p.setDeltaMovement(p.getDeltaMovement().add(in.x, 0.02, in.z));
							p.hurtMarked = true;
						}
					});
				Fx.later(28, () -> {
					if (!boss.isAlive()) return;
					Fx.particles(level, ParticleTypes.EXPLOSION_EMITTER, boss.position().add(0, 0.5, 0), 1, 0, 0);
					Fx.sound(level, boss.position(), SoundEvents.GENERIC_EXPLODE, 1.5f, 0.5f);
					for (ServerPlayer p : near(level, boss.position(), 5)) {
						p.hurt(boss.damageSources().mobAttack(boss), dmg * 1.5f);
						Combat.give(p, MobEffects.DARKNESS, 60, 0);
					}
				});
			}
		}
	}

	/** Crystal Shell: while it's up, hitting the Colossus sprays shards back at you (called from Combat.afterDamage). */
	public static void onHurt(LivingEntity victim, DamageSource source) {
		Fight f = FIGHTS.get(victim.getUUID());
		if (f == null || f.kind != Kind.CRYSTAL || victim.level().getGameTime() > f.shellUntil) return;
		if (source.getEntity() instanceof ServerPlayer p && victim.level() instanceof ServerLevel level) {
			p.hurt(victim.damageSources().thorns(victim), 3f + f.power * 0.1f);
			Fx.particles(level, ParticleTypes.END_ROD, p.position().add(0, 1, 0), 10, 0.3, 0.1);
		}
	}

	/** Each hidden boss has one move of its own. */
	private static void special(ServerLevel level, Mob boss, Fight f, ServerPlayer target, float dmg, int rgb) {
		Anims.play(boss, Anim.CAST);
		switch (f.kind) {
			case CRYSTAL -> { // crystal shards erupt under every player
				for (ServerPlayer p : near(level, boss.position(), 20)) {
					Vec3 at = p.position();
					Fx.telegraph(level, Fx.dust(rgb, 1.4f), at.add(0, 0.1, 0), 1.6, 15); // 2.26: glows until the hit lands
					Fx.later(15, () -> {
						Vfx.pillar(level, at, 2.6, 0.8, rgb, 10); // crystal spike
						Vfx.flare(level, at.add(0, 0.5, 0), 1.4, rgb, 5);
						Fx.sound(level, at, SoundEvents.AMETHYST_BLOCK_BREAK, 1.5f, 0.6f);
						for (ServerPlayer q : near(level, at, 1.8)) {
							q.hurt(boss.damageSources().mobAttack(boss), dmg * 1.2f);
							q.setDeltaMovement(q.getDeltaMovement().add(0, 0.8, 0));
							q.hurtMarked = true;
						}
					});
				}
			}
			case AURORA -> { // freezing light: slows and weakens everyone close
				Fx.ring(level, ParticleTypes.SNOWFLAKE, boss.position().add(0, 1, 0), 9, 70);
				Fx.sound(level, boss.position(), SoundEvents.POWDER_SNOW_STEP, 2f, 0.5f);
				for (ServerPlayer p : near(level, boss.position(), 10)) {
					Combat.give(p, MobEffects.MOVEMENT_SLOWDOWN, 80, 2);
					Combat.give(p, MobEffects.WEAKNESS, 80, 0);
					p.setTicksFrozen(Math.max(p.getTicksFrozen(), 140));
					p.hurt(boss.damageSources().freeze(), dmg * 0.6f);
				}
			}
			case NEON -> { // toxic neon burst
				Fx.ring(level, Fx.dust(rgb, 1.8f), boss.position().add(0, 0.3, 0), 8, 60);
				Fx.sound(level, boss.position(), SoundEvents.SPIDER_AMBIENT, 2f, 0.5f);
				for (ServerPlayer p : near(level, boss.position(), 8)) {
					Combat.give(p, MobEffects.POISON, 100, 1);
					Combat.give(p, MobEffects.MOVEMENT_SLOWDOWN, 60, 1);
					p.hurt(boss.damageSources().mobAttack(boss), dmg * 0.7f);
				}
			}
			case VOID -> { // blink behind the target and blind them
				Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(2));
				Fx.particles(level, ParticleTypes.REVERSE_PORTAL, boss.position().add(0, 1, 0), 40, 0.5, 0.2);
				boss.teleportTo(behind.x, target.getY(), behind.z);
				Fx.sound(level, behind, SoundEvents.ENDERMAN_TELEPORT, 1.2f, 0.6f);
				Combat.give(target, MobEffects.DARKNESS, 80, 0);
				target.hurt(boss.damageSources().mobAttack(boss), dmg);
				Fx.impact(target, Fx.IMPACT_VIOLET, 0.6f);
			}
		}
	}

	// ---------------------------------------------------------------- rewards

	public static void onDeath(LivingEntity dead, DamageSource source) {
		if (!dead.getTags().contains(TAG) || !(dead.level() instanceof ServerLevel level)) return;
		Fight f = FIGHTS.remove(dead.getUUID());
		Kind kind = f != null ? f.kind : Kind.CRYSTAL;
		int power = f != null ? f.power : 30;
		if (f != null) f.bar.removeAllPlayers();

		var r = level.random;
		dead.spawnAtLocation(new ItemStack(Gear.PRISMATIC_CORE, 3 + r.nextInt(3)));
		dead.spawnAtLocation(new ItemStack(Content.ABYSS_SHARD, 4 + r.nextInt(4)));
		dead.spawnAtLocation(new ItemStack(Content.MONSTER_CORE, 3 + r.nextInt(3)));
		dead.spawnAtLocation(new ItemStack(Content.AWAKENING_ESSENCE, 1));
		if (r.nextFloat() < 0.35f) { // sometimes a ready-made ring or amulet
			List<Gear.Accessory> pool = new ArrayList<>(Gear.ACCESSORIES.values());
			pool.removeIf(a -> a == Gear.ACCESSORIES.get("monarch_amulet"));
			dead.spawnAtLocation(new ItemStack(pool.get(r.nextInt(pool.size()))));
		}
		Fx.particles(level, ParticleTypes.TOTEM_OF_UNDYING, dead.position().add(0, 1.5, 0), 120, 1.5, 0.5);
		Structures.openVault(level, dead.blockPosition()); // a structure guardian's vault opens
		int xp = 1500 + power * 60, gold = 1000 + power * 30;
		for (ServerPlayer p : near(level, dead.position(), 48)) {
			Progress.giveGold(p, gold);
			Progress.giveXp(p, xp);
			Progress.data(p).bossKills++;
			Gear.rollGearDrop(p, dead, Gear.ABYSSAL, 0.15f);
			Trophies.award(p, Trophies.Kind.values()[kind.ordinal()]); // same order: Crystal, Aurora, Neon, Void
			Progress.bigTitle(p, "HIDDEN BOSS SLAIN", kind.title, kind.color);
			Fx.system(p, "[Victory] " + kind.title, xp + " XP, " + gold + " Gold, Prismatic Cores and rare materials.", kind.color);
			Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.9f);
			Progress.checkTitles(p);
		}
	}

	public static boolean isHiddenBoss(Entity e) {
		return e.getTags().contains(TAG);
	}
}
