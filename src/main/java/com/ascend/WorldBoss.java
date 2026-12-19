package com.ascend;

import com.ascend.entity.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import com.ascend.net.Payloads;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import java.util.Map;
import java.util.UUID;

/**
 * 2.32: National-rank world boss events. Once some hunter is Lv 60+, every few in-game days a Rift Calamity (Kamish)
 * tears into the Overworld 250-400 blocks from the strongest hunter. Every player is told where; a red boss bar shows
 * to everyone within 128 blocks. It is built for a party: health grows with the number of hunters fighting it.
 * Everyone who dealt at least 1% of its health shares the rewards. It leaves if nobody comes within 2 minutes of
 * being left alone (or 20 minutes with nobody ever arriving).
 */
public final class WorldBoss {
	private WorldBoss() {}

	public static final String TAG = "ascend_worldboss";
	public static final int MIN_LEVEL = 60;
	/** 2.35: after you conquer the Rift Throne, Kamish comes back for you every this many levels, one tier stronger. */
	public static final int CYCLE_LEVELS = 5;

	private static UUID boss;
	private static ServerBossEvent bar;
	private static long lastSeen, emptySince;
	private static int nextMove, move, fighters = 1, tier;
	private static boolean throne, restored;
	private static UUID owner;
	private static final Map<UUID, Float> DAMAGE = new HashMap<>();

	/** The level Kamish is in (the Rift Throne or the Overworld). */
	private static ServerLevel home(MinecraftServer server) {
		ServerLevel l = throne ? server.getLevel(RiftThrone.THRONE) : server.overworld();
		return l == null ? server.overworld() : l;
	}

	/** The world boss if it is out and loaded in this level (for the music). */
	public static LivingEntity current(ServerLevel level) {
		if (boss == null) return null;
		return level.getEntity(boss) instanceof LivingEntity e && e.isAlive() ? e : null;
	}

	public static boolean active() {
		return boss != null;
	}

	public static boolean isStray(Entity e) {
		if (!e.getTags().contains(TAG) || e.level().getServer() == null) return false;
		restore(e.level().getServer());
		return !e.getUUID().equals(boss);
	}

	/** 2.35: Kamish (and its fight state) survives quitting: it is saved with the world and picked up again. */
	private static void restore(MinecraftServer server) {
		if (restored) return;
		restored = true;
		AscendWorld w = AscendWorld.get(server);
		if (w.wbUuid.isEmpty()) return;
		try {
			boss = UUID.fromString(w.wbUuid);
		} catch (IllegalArgumentException ex) {
			return;
		}
		tier = w.wbTier;
		throne = w.wbThrone;
		awakened = w.wbAwakened;
		unbound = w.wbUnbound;
		owner = w.wbOwner.isEmpty() ? null : UUID.fromString(w.wbOwner);
		makeBar();
		nextMove = 6;
		lastSeen = server.overworld().getGameTime();
	}

	private static void save(MinecraftServer server) {
		AscendWorld w = AscendWorld.get(server);
		w.wbUuid = boss == null ? "" : boss.toString();
		w.wbTier = tier;
		w.wbThrone = throne;
		w.wbAwakened = awakened;
		w.wbUnbound = unbound;
		w.wbOwner = owner == null ? "" : owner.toString();
		w.setDirty();
	}

	private static void makeBar() {
		String name = (awakened ? "Kamish, the Calamity Unbound" : "Kamish, the Rift Calamity") + (tier > 0 ? "  [Tier " + (tier + 1) + "]" : "");
		bar = new ServerBossEvent(Component.literal(name).withStyle(awakened ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_RED),
				awakened ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_20);
		bar.setDarkenScreen(true);
	}

	/** Damage multiplier for this appearance (every cycle it hits harder). */
	private static float dm() {
		return 1f + 0.2f * tier;
	}

	/** Every second. */
	public static void tick(MinecraftServer server) {
		restore(server);
		if (boss == null) return;
		ServerLevel level = home(server);
		long time = level.getGameTime();
		Entity e = level.getEntity(boss);
		if (!(e instanceof Mob mob) || !mob.isAlive()) {
			if (bar != null) bar.removeAllPlayers();
			if (throne && e == null && time - lastSeen > 20 * 60) end(server, null); // the Throne emptied and unloaded: it rests
			return;
		}
		lastSeen = time;
		if (mob instanceof com.ascend.entity.MonarchForm f && awakened && f.form() < 2 && time > transformingUntil) f.setForm(2);
		int near = 0;
		for (ServerPlayer p : level.players()) {
			double d = p.distanceToSqr(mob);
			if (d < 128 * 128) bar.addPlayer(p);
			else bar.removePlayer(p);
			if (d < 48 * 48 && !p.isSpectator()) near++;
		}
		for (ServerPlayer p : server.getPlayerList().getPlayers()) if (p.level() != level) bar.removePlayer(p);
		bar.setProgress(mob.getHealth() / mob.getMaxHealth());
		// its presence: a rift light into the sky, the core pulsing, shards orbiting
		Vec3 c = mob.position();
		Vfx.beam(level, c.add(0, 4, 0), c.add(0, 90, 0), 1.2, 0xFF3CC8, 24);
		Vfx.flare(level, c.add(0, mob.getBbHeight() * 0.62, 0).add(mob.getLookAngle().scale(0.8)), 1.6, 0xFF5AC8, 22);
		double spin = time * 0.05;
		for (int i = 0; i < 3; i++) {
			double a = spin + i * Math.PI * 2 / 3;
			Vfx.orb(level, c.add(Math.cos(a) * 4, mob.getBbHeight() * 0.8, Math.sin(a) * 4), new Vec3(-Math.sin(a) * 0.2, 0, Math.cos(a) * 0.2), 0.6, 0xB040FF, 20);
		}
		// health grows with the party: the most hunters seen fighting it at once
		if (near > fighters) {
			float frac = mob.getHealth() / mob.getMaxHealth();
			fighters = near;
			Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("worldboss_party"), 0.45 * (fighters - 1), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
			mob.setHealth(mob.getMaxHealth() * frac);
		}
		if (throne) {
			// nobody left on the Throne for a minute: it returns to its seat, fully healed
			if (level.players().isEmpty()) {
				if (emptySince == 0) emptySince = time;
				if (time - emptySince > 20 * 60) end(server, null);
				return;
			}
			emptySince = 0;
		} else hunt(level, mob, time);
		checkPhases(level, mob);
		if (level.getGameTime() < transformingUntil) return;
		if (near > 0 && mob.getTarget() != null && --nextMove <= 0) {
			nextMove = unbound ? 3 : awakened ? 5 : 6;
			attack(level, mob);
		}
	}

	/** In the Overworld it hunts its hunter: every 45 s it rift-steps closer if they're far. Leave the Overworld to escape it. */
	private static void hunt(ServerLevel level, Mob mob, long time) {
		if (owner == null || time % (45 * 20) >= 20) return;
		ServerPlayer p = level.getServer().getPlayerList().getPlayer(owner);
		if (p == null || p.level() != level || p.isSpectator() || p.distanceToSqr(mob) < 70 * 70) return;
		for (int i = 0; i < 8; i++) {
			double a = level.random.nextDouble() * Math.PI * 2, dist = 30 + level.random.nextDouble() * 15;
			int x = (int) (p.getX() + Math.cos(a) * dist), z = (int) (p.getZ() + Math.sin(a) * dist);
			BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
			if (!level.getFluidState(top.below()).isEmpty()) continue;
			Vfx.pillar(level, mob.position(), 20, 2.5, 0xB040FF, 16);
			mob.teleportTo(top.getX() + 0.5, top.getY(), top.getZ() + 0.5);
			Vfx.pillar(level, mob.position(), 20, 2.5, 0xFF3CC8, 16);
			Vfx.wave(level, mob.position().add(0, 0.2, 0), 8, 0xFF3CC8, 12);
			Fx.system(p, "[WARNING] Kamish is hunting you", "It tore through the rift and is " + (int) Math.sqrt(p.distanceToSqr(mob))
					+ " blocks away. Fight, or leave the Overworld to escape it.", Fx.RED);
			Fx.sound(p, SoundEvents.ENDER_DRAGON_GROWL, 0.8f, 0.6f);
			return;
		}
	}

	/** Ops: bring it now, near you (at your next Calamity tier). */
	public static int startCommand(ServerPlayer p) {
		if (boss != null) {
			Fx.chat(p, "Kamish is already out.", Fx.RED);
			return 0;
		}
		return startHunt(p, Progress.data(p).calamityTier) ? 1 : 0;
	}

	public static int where(ServerPlayer p) {
		restore(p.server);
		Entity e = boss == null ? null : home(p.server).getEntity(boss);
		if (boss == null) Fx.chat(p, "Kamish is not out right now.", Fx.BLUE);
		else if (throne) Fx.chat(p, "Kamish waits on the Rift Throne.", Fx.PURPLE);
		else if (e == null) Fx.chat(p, "Kamish is in the Overworld, somewhere nobody is (it waits where it was).", Fx.BLUE);
		else Fx.chat(p, "Kamish (Tier " + (tier + 1) + "): " + (int) e.getX() + ", " + (int) e.getY() + ", " + (int) e.getZ()
				+ (p.level() == e.level() ? "  (" + (int) Math.sqrt(e.distanceToSqr(p)) + " m from you)" : ""), Fx.RED);
		return 1;
	}

	/** The Throne fight: Kamish rises from its seat. */
	public static boolean startThrone(ServerLevel level, BlockPos seat, int t) {
		if (boss != null) return false;
		throne = true;
		owner = null;
		Mob mob = spawn(level, seat, t, 180);
		if (mob == null) return false;
		for (ServerPlayer p : level.players()) {
			Progress.bigTitle(p, "KAMISH", "The Rift Calamity rises from its throne", 0xFFFF3CC8);
			Fx.letterbox(p, 60);
			Fx.sound(p, SoundEvents.WITHER_SPAWN, 0.8f, 0.5f);
		}
		return true;
	}

	/** The Calamity cycle: it tears into the Overworld near its hunter. */
	public static boolean startHunt(ServerPlayer near, int t) {
		if (boss != null) return false;
		ServerLevel level = near.server.overworld();
		if (near.level() != level) return false;
		var r = level.random;
		BlockPos spot = null;
		for (int i = 0; i < 12 && spot == null; i++) {
			double a = r.nextDouble() * Math.PI * 2, dist = 60 + r.nextDouble() * 40;
			int x = (int) (near.getX() + Math.cos(a) * dist), z = (int) (near.getZ() + Math.sin(a) * dist);
			level.getChunk(x >> 4, z >> 4);
			BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
			if (level.getFluidState(top.below()).isEmpty()) spot = top;
		}
		if (spot == null) return false;
		throne = false;
		owner = near.getUUID();
		Mob mob = spawn(level, spot, t, r.nextFloat() * 360);
		if (mob == null) return false;
		AscendWorld.Gate crater = new AscendWorld.Gate(); // it lands hard: a crater of Gate Scar Stone with Mana Ore
		crater.x = spot.getX() + 0.5;
		crater.y = spot.getY();
		crater.z = spot.getZ() + 0.5;
		crater.rank = 6;
		Gates.leaveScar(level, crater);
		Vfx.pillar(level, Vec3.atBottomCenterOf(spot), 60, 3, 0xFF2040, 200);
		for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
			boolean mine = p == near;
			Fx.system(p, mine ? "[THE CALAMITY RETURNS] Tier " + (t + 1) : "[EMERGENCY] Kamish has returned",
					mine ? "Kamish has come back for you, stronger than before, " + (int) Math.sqrt(near.distanceToSqr(mob)) + " blocks away. Fight it, or leave the Overworld to escape."
							: "It is hunting " + near.getName().getString() + " near " + spot.getX() + ", " + spot.getZ() + ".", Fx.RED);
			Fx.sound(p, SoundEvents.WITHER_SPAWN, 0.6f, 0.6f);
		}
		return true;
	}

	private static Mob spawn(ServerLevel level, BlockPos spot, int t, float yaw) {
		Mob mob = ModEntities.RIFT_CALAMITY.create(level);
		if (mob == null) return null;
		tier = Math.max(0, t);
		mob.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, yaw, 0);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
		Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("worldboss_hp"), 8000 * (1 + 0.4 * tier) - 300, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(mob, Attributes.ATTACK_DAMAGE, Ascend.id("worldboss_dmg"), 26 * dm(), AttributeModifier.Operation.ADD_VALUE);
		Progress.set(mob, Attributes.ARMOR, Ascend.id("worldboss_armor"), Math.min(20, 12 + tier * 2), AttributeModifier.Operation.ADD_VALUE);
		Progress.set(mob, Attributes.SCALE, Ascend.id("worldboss_scale"), 1.0, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(mob, Attributes.FOLLOW_RANGE, Ascend.id("worldboss_follow"), 24, AttributeModifier.Operation.ADD_VALUE);
		mob.setHealth(mob.getMaxHealth());
		mob.addTag(TAG);
		mob.addTag("ascend_boss");
		mob.setCustomName(Component.literal("Kamish, the Rift Calamity").withStyle(ChatFormatting.DARK_RED));
		mob.setCustomNameVisible(false);
		mob.setPersistenceRequired();
		boss = mob.getUUID(); // before adding it, or the entity-load check would take it for a leftover
		awakened = unbound = false;
		level.addFreshEntity(mob);
		lastSeen = level.getGameTime();
		emptySince = 0;
		fighters = 1;
		nextMove = 6;
		move = 0;
		transformingUntil = 0;
		HOUNDS.clear();
		DAMAGE.clear();
		makeBar();
		save(level.getServer());
		return mob;
	}

	private static void end(MinecraftServer server, String message) {
		ServerLevel level = home(server);
		Entity e = boss == null ? null : level.getEntity(boss);
		if (e != null && e.isAlive()) e.discard();
		if (bar != null) bar.removeAllPlayers();
		boss = null;
		bar = null;
		owner = null;
		DAMAGE.clear();
		save(server);
		if (message != null) for (ServerPlayer p : server.getPlayerList().getPlayers()) Fx.chat(p, message, Fx.PURPLE);
	}

	/** Server stopping: forget the in-memory state (it is saved with the world). */
	public static void reset(MinecraftServer server) {
		if (bar != null) bar.removeAllPlayers();
		boss = null;
		bar = null;
		owner = null;
		restored = false;
		DAMAGE.clear();
	}

	/** 2.35: the Calamity cycle, checked on level-up and every second (for a pending return). */
	public static void checkCycle(ServerPlayer p, PlayerData d) {
		if (!d.throneConquered) return;
		if (d.level >= d.nextCalamityLevel && d.nextCalamityLevel > 0) {
			d.calamityPending = true;
			d.nextCalamityLevel += CYCLE_LEVELS;
			while (d.nextCalamityLevel <= d.level) d.nextCalamityLevel += CYCLE_LEVELS;
		}
		if (d.calamityPending && boss == null && p.level() == p.server.overworld() && !p.isSpectator()) {
			d.calamityTier++;
			if (startHunt(p, d.calamityTier)) d.calamityPending = false;
			else d.calamityTier--;
			Progress.sync(p);
		}
	}

	// ================================================================ the fight (2.34: two forms, thirteen moves)

	private static long transformingUntil;
	private static boolean awakened, unbound;
	private static final java.util.Set<UUID> HOUNDS = new java.util.HashSet<>();

	private static final String[] P1 = {"slam", "meteors", "rend", "barrage", "eruption", "sweep", "hounds", "rend", "slam", "barrage"};
	private static final String[] P2 = {"breath", "crash", "pull", "tempest", "storm", "rend", "breath", "slam", "hounds", "crash", "eruption", "pull"};

	/** Players in the fight (within 40 blocks, not spectating). */
	private static List<ServerPlayer> targets(ServerLevel level, Mob mob) {
		List<ServerPlayer> out = new ArrayList<>();
		for (ServerPlayer p : level.players()) if (!p.isSpectator() && !p.isCreative() && p.distanceToSqr(mob) < 40 * 40) out.add(p);
		return out;
	}

	private static void hit(ServerLevel level, Mob mob, Vec3 center, double r, float dmg, double knock, double up) {
		for (ServerPlayer p : level.players()) {
			if (p.isSpectator() || p.position().distanceToSqr(center) > r * r) continue;
			p.hurt(mob.damageSources().mobAttack(mob), dmg * dm());
			if (knock != 0 || up != 0) {
				Vec3 d = p.position().subtract(center);
				d = d.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : d.normalize();
				p.push(d.x * knock, up, d.z * knock);
				p.hurtMarked = true;
			}
		}
	}

	private static void checkPhases(ServerLevel level, Mob mob) {
		float frac = mob.getHealth() / mob.getMaxHealth();
		if (!awakened && frac < 0.55f) transform(level, mob);
		if (awakened && !unbound && frac < 0.2f && level.getGameTime() > transformingUntil) {
			unbound = true;
			save(level.getServer());
			for (ServerPlayer p : level.players()) {
				if (p.distanceToSqr(mob) > 128 * 128) continue;
				Progress.bigTitle(p, "THE RIFT IS COLLAPSING", "Kamish burns everything it has left", 0xFFFF3CC8);
				ServerPlayNetworking.send(p, new Payloads.Aura(mob.getId(), 0xFF3CC8, 20 * 60 * 10));
			}
			Progress.set(mob, Attributes.MOVEMENT_SPEED, Ascend.id("worldboss_unbound"), 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		}
	}

	/** Awakening: about 3.5 s untouchable, rising in a storm of rift light, then the winged body. */
	private static void transform(ServerLevel level, Mob mob) {
		awakened = true;
		save(level.getServer());
		transformingUntil = level.getGameTime() + 70;
		mob.setInvulnerable(true);
		mob.setNoAi(true);
		mob.setDeltaMovement(0, 0.15, 0);
		mob.hurtMarked = true;
		Anims.play(mob, Anim.ROAR);
		hit(level, mob, mob.position(), 10, 8, 2.2, 0.6);
		for (ServerPlayer p : level.players()) {
			if (p.distanceToSqr(mob) > 128 * 128) continue;
			Progress.bigTitle(p, "AWAKENING", "Kamish, the Calamity Unbound", 0xFFB040FF);
			Fx.letterbox(p, 70);
			Fx.sound(p, SoundEvents.ENDER_DRAGON_GROWL, 1f, 0.6f);
			Fx.sound(p, SoundEvents.WITHER_SPAWN, 0.8f, 0.5f);
		}
		for (int k = 0; k < 14; k++) {
			final int kk = k;
			Fx.later(k * 5, () -> {
				if (!mob.isAlive()) return;
				Vec3 c = mob.position();
				Vfx.wave(level, c.add(0, 0.2, 0), 3 + kk * 0.8, 0xFF3CC8, 10);
				Vfx.pillar(level, c, 12 + kk, 1.5 + kk * 0.15, 0xB040FF, 10);
				if (kk == 5) mob.setDeltaMovement(Vec3.ZERO);
			});
		}
		Fx.later(70, () -> {
			if (!mob.isAlive()) return;
			if (mob instanceof com.ascend.entity.MonarchForm f) f.setForm(2);
			mob.setInvulnerable(false);
			mob.setNoAi(false);
			Progress.set(mob, Attributes.ATTACK_DAMAGE, Ascend.id("worldboss_awakened"), 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
			Vfx.flare(level, mob.position().add(0, 4, 0), 10, 0xFF5AC8, 14);
			Vfx.wave(level, mob.position().add(0, 0.2, 0), 14, 0xFF3CC8, 14);
			Fx.shake(level, mob.position(), 64, 2.2f);
			if (bar != null) {
				bar.setName(Component.literal("Kamish, the Calamity Unbound" + (tier > 0 ? "  [Tier " + (tier + 1) + "]" : "")).withStyle(ChatFormatting.LIGHT_PURPLE));
				bar.setColor(BossEvent.BossBarColor.PURPLE);
			}
		});
	}

	private static void attack(ServerLevel level, Mob mob) {
		List<ServerPlayer> tg = targets(level, mob);
		if (tg.isEmpty()) return;
		ServerPlayer focus = mob.getTarget() instanceof ServerPlayer sp && tg.contains(sp) ? sp : tg.get(level.random.nextInt(tg.size()));
		String m;
		if (unbound && move % 3 == 2) m = "collapse";
		else m = awakened ? P2[move % P2.length] : P1[move % P1.length];
		move++;
		switch (m) {
			case "slam" -> slam(level, mob);
			case "meteors" -> meteors(level, mob, tg);
			case "rend" -> rend(level, mob, focus);
			case "barrage" -> barrage(level, mob, tg, 2, Anim.STARFALL);
			case "storm" -> barrage(level, mob, tg, 4, Anim.STARFALL);
			case "eruption" -> eruption(level, mob);
			case "sweep" -> sweep(level, mob, false);
			case "tempest" -> sweep(level, mob, true);
			case "hounds" -> hounds(level, mob);
			case "breath" -> breath(level, mob, focus);
			case "crash" -> crash(level, mob, focus);
			case "pull" -> pull(level, mob, tg);
			default -> collapse(level, mob);
		}
	}

	/** Rift Slam: both fists, a big circle round it (fists land on tick 17). */
	private static void slam(ServerLevel level, Mob mob) {
		double r = awakened ? 10 : 8;
		Anims.play(mob, Anim.SLAM);
		Fx.telegraph(level, ParticleTypes.FLAME, mob.position(), r, 17);
		Fx.later(17, () -> {
			if (!mob.isAlive()) return;
			Vec3 c = mob.position();
			Vfx.wave(level, c.add(0, 0.2, 0), r + 1, 0xFF3050, 12);
			Vfx.flare(level, c.add(0, 1, 0), 6, 0xFF4060, 10);
			Fx.shake(level, c, 32, 1.6f);
			hit(level, mob, c, r, awakened ? 28 : 22, 0.4, 1.1);
		});
	}

	/** Rift Meteors: a roar, then a meteor on every hunter (two each once awakened). */
	private static void meteors(ServerLevel level, Mob mob, List<ServerPlayer> tg) {
		Anims.play(mob, Anim.ROAR);
		for (ServerPlayer p : tg) {
			for (int k = 0; k < (awakened ? 2 : 1); k++) {
				Vec3 target = p.position().add(k == 0 ? 0 : level.random.nextDouble() * 6 - 3, 0, k == 0 ? 0 : level.random.nextDouble() * 6 - 3);
				int land = 30 + k * 8;
				Fx.telegraph(level, ParticleTypes.FLAME, target, 3.5, land);
				Fx.later(land - 12, () -> Vfx.orb(level, target.add(0, 18, 0), new Vec3(0, -1.4, 0), 1.6, 0xFF2050, 12));
				Fx.later(land, () -> {
					Vfx.flare(level, target.add(0, 0.5, 0), 4, 0xFF5060, 10);
					Vfx.wave(level, target.add(0, 0.2, 0), 4, 0xFF3050, 10);
					hit(level, mob, target, 3.5, 16, 0, 0.4);
				});
			}
		}
	}

	/** Claw Rend: a glowing line toward one hunter, then it lunges down it raking everything (dash from tick 8). */
	private static void rend(ServerLevel level, Mob mob, ServerPlayer focus) {
		Vec3 from = mob.position();
		Vec3 dir = focus.position().subtract(from).multiply(1, 0, 1);
		dir = dir.lengthSqr() < 0.01 ? mob.getLookAngle().multiply(1, 0, 1).normalize() : dir.normalize();
		final Vec3 d = dir;
		mob.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
		Anims.play(mob, Anim.CHARGE);
		for (int i = 2; i <= 16; i += 2) Fx.telegraph(level, ParticleTypes.FLAME, from.add(d.scale(i)), 2.2, 8);
		java.util.Set<UUID> struck = new java.util.HashSet<>();
		for (int t = 8; t <= 14; t++) {
			final int tt = t;
			Fx.later(t, () -> {
				if (!mob.isAlive()) return;
				if (tt == 8) {
					mob.setDeltaMovement(d.x * 2.4, 0.1, d.z * 2.4);
					mob.hurtMarked = true;
				}
				Vec3 c = mob.position();
				Vfx.slash(level, c.add(0, 2.5, 0), d, 4.5, tt % 2 == 0 ? 0.4 : 0.4 + Math.PI, 0xFF3CC8);
				for (ServerPlayer p : level.players())
					if (!p.isSpectator() && p.position().distanceToSqr(c) < 4 * 4 && struck.add(p.getUUID())) {
						p.hurt(mob.damageSources().mobAttack(mob), (awakened ? 24 : 18) * dm());
						p.push(d.x * 1.2, 0.4, d.z * 1.2);
						p.hurtMarked = true;
					}
			});
		}
	}

	/** Shard Barrage / Shard Storm: the halo shards are flung at every hunter (volley at tick 14, they land at 24+). */
	private static void barrage(ServerLevel level, Mob mob, List<ServerPlayer> tg, int each, Anim anim) {
		Anims.play(mob, anim);
		for (ServerPlayer p : tg) {
			for (int k = 0; k < each; k++) {
				Vec3 target = p.position().add(level.random.nextDouble() * 5 - 2.5, 0, level.random.nextDouble() * 5 - 2.5);
				int land = 24 + k * 4;
				Fx.telegraph(level, ParticleTypes.FLAME, target, 2.5, land);
				final int kk = k;
				Fx.later(14 + kk * 2, () -> {
					if (!mob.isAlive()) return;
					Vec3 a = mob.position().add(0, mob.getBbHeight() * 0.8, 0);
					Vec3 v = target.subtract(a).scale(1.0 / (land - 14 - kk * 2));
					Vfx.orb(level, a, v, 0.9, 0xB040FF, land - 14 - kk * 2);
				});
				Fx.later(land, () -> {
					Vfx.flare(level, target.add(0, 0.5, 0), 2.5, 0xD060FF, 8);
					hit(level, mob, target, 2.5, 12, 0, 0.3);
				});
			}
		}
	}

	/** Rift Eruption: claws into the ground (tick 12), rings of rift fire burst outward one after another. */
	private static void eruption(ServerLevel level, Mob mob) {
		Anims.play(mob, Anim.ERUPT);
		Vec3 c0 = mob.position();
		for (int i = 0; i < 4; i++) {
			double r = 4 + i * 4;
			int at = 12 + i * 6;
			Fx.later(i * 3, () -> Vfx.warn(level, c0, r, 0xFF3050, at - (int) (r / 4 - 1) * 3 + 2));
			Fx.later(at, () -> {
				for (int k = 0; k < 14; k++) {
					double a = k * Math.PI * 2 / 14;
					Vfx.pillar(level, c0.add(Math.cos(a) * r, 0, Math.sin(a) * r), 4, 0.8, 0xFF3CC8, 10);
				}
				for (ServerPlayer p : level.players()) {
					double d = Math.sqrt(p.position().distanceToSqr(c0));
					if (!p.isSpectator() && Math.abs(d - r) < 1.8) {
						p.hurt(mob.damageSources().mobAttack(mob), (16) * dm());
						p.push(0, 0.9, 0);
						p.hurtMarked = true;
					}
				}
			});
		}
	}

	/** Tail Sweep (Wing Tempest once awakened): one full turn, everything near it thrown away. */
	private static void sweep(ServerLevel level, Mob mob, boolean tempest) {
		Anims.play(mob, Anim.WHIRL);
		double r = tempest ? 9 : 6;
		Fx.telegraph(level, ParticleTypes.FLAME, mob.position(), r, 14);
		Fx.later(14, () -> {
			if (!mob.isAlive()) return;
			Vfx.wave(level, mob.position().add(0, 1, 0), r + 2, tempest ? 0xD060FF : 0xFF3CC8, 12);
			hit(level, mob, mob.position(), r, tempest ? 18 : 14, tempest ? 3.0 : 2.0, 0.6);
		});
	}

	private static void hounds(ServerLevel level, Mob mob) {
		HOUNDS.removeIf(id -> !(level.getEntity(id) instanceof LivingEntity h) || !h.isAlive());
		Anims.play(mob, Anim.SUMMON);
		int n = Math.min(awakened ? 6 : 4, 8 - HOUNDS.size());
		Vec3 at = mob.position();
		for (int i = 0; i < n; i++) {
			Mob hound = ModEntities.RIFT_HOUND.create(level);
			if (hound == null) continue;
			double a = i * Math.PI * 2 / Math.max(1, n);
			hound.moveTo(at.x + Math.cos(a) * 4, at.y, at.z + Math.sin(a) * 4, 0, 0);
			hound.addTag(Instances.MOB_TAG); // no elite / touched rolls
			level.addFreshEntity(hound);
			HOUNDS.add(hound.getUUID());
			Vfx.pillar(level, hound.position(), 3, 0.8, 0xB040FF, 12);
		}
	}

	/** Rift Breath (awakened): head back, then a beam from the jaw sweeps across the hunter's side (fires 12 -> 30). */
	private static void breath(ServerLevel level, Mob mob, ServerPlayer focus) {
		Anims.play(mob, Anim.BEAM);
		Vec3 base = focus.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
		mob.setYRot((float) Math.toDegrees(Math.atan2(-base.x, base.z)));
		double start = Math.atan2(base.z, base.x) - Math.toRadians(30);
		for (int i = 3; i <= 18; i += 3) {
			for (int s = -1; s <= 1; s++) {
				double a = start + Math.toRadians(30 + s * 30);
				Fx.telegraph(level, ParticleTypes.FLAME, mob.position().add(Math.cos(a) * i, 0, Math.sin(a) * i), 1.6, 12);
			}
		}
		java.util.Map<UUID, Integer> lastHit = new java.util.HashMap<>();
		for (int t = 12; t <= 30; t += 2) {
			final int tt = t;
			Fx.later(t, () -> {
				if (!mob.isAlive()) return;
				double a = start + Math.toRadians(60.0 * (tt - 12) / 18.0);
				Vec3 mouth = mob.position().add(Math.cos(a) * 1.5, mob.getBbHeight() * 0.85, Math.sin(a) * 1.5);
				Vec3 end = mob.position().add(Math.cos(a) * 20, 0.5, Math.sin(a) * 20);
				Vfx.beam(level, mouth, end, 1.4, 0xFF3CC8, 4);
				Vfx.flare(level, end, 2.2, 0xFF5AC8, 4);
				for (ServerPlayer p : level.players()) {
					if (p.isSpectator()) continue;
					Vec3 q = p.position().add(0, 1, 0);
					Vec3 ab = end.subtract(mouth);
					double k = Math.max(0, Math.min(1, q.subtract(mouth).dot(ab) / ab.lengthSqr()));
					if (q.distanceToSqr(mouth.add(ab.scale(k))) < 2.2 * 2.2 && tt - lastHit.getOrDefault(p.getUUID(), -10) >= 4) {
						lastHit.put(p.getUUID(), tt);
						p.hurt(mob.damageSources().mobAttack(mob), (9) * dm());
						p.igniteForSeconds(3);
					}
				}
			});
		}
	}

	/** Sky Crash (awakened): it takes off on its wings and comes down on a hunter (lands at tick 22). */
	private static void crash(ServerLevel level, Mob mob, ServerPlayer focus) {
		Anims.play(mob, Anim.DIVE);
		Vec3 target = focus.position();
		Fx.telegraph(level, ParticleTypes.FLAME, target, 7, 22);
		Fx.later(6, () -> {
			if (!mob.isAlive()) return;
			mob.setNoGravity(true);
			mob.setDeltaMovement(0, 1.1, 0);
			mob.hurtMarked = true;
			Vfx.wave(level, mob.position().add(0, 0.2, 0), 6, 0xD060FF, 10);
		});
		Fx.later(17, () -> {
			if (!mob.isAlive()) return;
			mob.teleportTo(target.x, mob.getY(), target.z);
			mob.setDeltaMovement(0, -3.2, 0);
			mob.hurtMarked = true;
		});
		Fx.later(22, () -> {
			mob.setNoGravity(false);
			mob.fallDistance = 0;
			if (!mob.isAlive()) return;
			Vfx.flare(level, target.add(0, 1, 0), 8, 0xFF5AC8, 12);
			Vfx.wave(level, target.add(0, 0.2, 0), 9, 0xFF3CC8, 14);
			Fx.shake(level, target, 40, 2.0f);
			hit(level, mob, target, 7, 30, 1.6, 0.9);
		});
	}

	/** Calamity Pull (awakened): everyone is dragged in, then the claws clench and the rift blasts (tick 24). */
	private static void pull(ServerLevel level, Mob mob, List<ServerPlayer> tg) {
		Anims.play(mob, Anim.VORTEX);
		for (int t = 4; t <= 18; t += 2) {
			Fx.later(t, () -> {
				if (!mob.isAlive()) return;
				for (ServerPlayer p : tg) {
					if (p.distanceToSqr(mob) > 26 * 26) continue;
					Vec3 pullV = mob.position().subtract(p.position()).normalize().scale(0.45);
					p.push(pullV.x, 0.05, pullV.z);
					p.hurtMarked = true;
					Vfx.beam(level, p.position().add(0, 1, 0), mob.position().add(0, 3, 0), 0.25, 0xB040FF, 3);
				}
			});
		}
		Fx.telegraph(level, ParticleTypes.FLAME, mob.position(), 7, 24);
		Fx.later(24, () -> {
			if (!mob.isAlive()) return;
			Vfx.wave(level, mob.position().add(0, 0.2, 0), 8, 0xB040FF, 12);
			Vfx.flare(level, mob.position().add(0, 3, 0), 6, 0xD060FF, 10);
			hit(level, mob, mob.position(), 7, 22, 1.4, 0.6);
		});
	}

	/** Rift Collapse (under 20%): three rings of rift fire race outward across the field. Dash through them. */
	private static void collapse(ServerLevel level, Mob mob) {
		Anims.play(mob, Anim.ROAR);
		for (ServerPlayer p : level.players())
			if (p.distanceToSqr(mob) < 64 * 64) Fx.bar(p, "RIFT COLLAPSE - dash through the rings!", 0xFFFF3CC8);
		Vec3 c0 = mob.position();
		for (int w = 0; w < 3; w++) {
			int start = 14 + w * 12;
			java.util.Set<UUID> struck = new java.util.HashSet<>();
			for (int s = 0; s <= 10; s++) {
				final double r = 2 + s * 1.8;
				Fx.later(start + s * 2, () -> {
					Vfx.ring(level, c0.add(0, 0.3, 0), r, 0xFF3CC8, 4);
					for (ServerPlayer p : level.players()) {
						double d = Math.sqrt(p.position().distanceToSqr(c0));
						if (!p.isSpectator() && Math.abs(d - r) < 1.2 && struck.add(p.getUUID())) p.hurt(mob.damageSources().mobAttack(mob), (16) * dm());
					}
				});
			}
		}
	}

	// ================================================================ damage and rewards

	/** A player (or their shadow) hurt the world boss. */
	public static void recordDamage(ServerPlayer p, LivingEntity target, float amount) {
		if (boss == null || !target.getUUID().equals(boss)) return;
		DAMAGE.merge(p.getUUID(), amount, Float::sum);
	}

	public static void onDeath(LivingEntity dead) {
		if (boss == null || !dead.getUUID().equals(boss) || !(dead.level() instanceof ServerLevel level)) return;
		float need = dead.getMaxHealth() * 0.01f;
		UUID top = DAMAGE.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
		int count = 0;
		for (var en : DAMAGE.entrySet()) {
			if (en.getValue() < need) continue;
			ServerPlayer p = level.getServer().getPlayerList().getPlayer(en.getKey());
			if (p == null) continue;
			count++;
			PlayerData d = Progress.data(p);
			int xp = Math.round(25000 * (1 + 0.5f * tier)), gold = Math.round(15000 * (1 + 0.5f * tier)), pts = 5 + tier;
			Progress.giveXp(p, xp);
			Progress.giveGold(p, gold);
			d.points += pts;
			d.worldBossKills++;
			if (throne && !d.throneConquered) { // 2.35: the Rift Throne conquered; the Calamity cycle starts
				d.throneConquered = true;
				d.nextCalamityLevel = (d.level / CYCLE_LEVELS + 1) * CYCLE_LEVELS;
				Progress.bigTitle(p, "FINAL QUEST COMPLETE", "Conqueror of the Rift Throne", 0xFFFFD27A);
				Fx.system(p, "[System] The Calamity will return",
						"Kamish is not gone. Every " + CYCLE_LEVELS + " levels (next: Lv " + d.nextCalamityLevel + ") it will tear back into the Overworld to hunt you, stronger each time.", 0xFFFF3CC8);
			}
			give(p, new ItemStack(Content.AWAKENING_ESSENCE, 3));
			give(p, new ItemStack(Gear.PRISMATIC_CORE, 2));
			Gear.rollGearDrop(p, dead, Gear.MONARCH, en.getKey().equals(top) ? 0.6f : 0.3f);
			Gear.rollGearDrop(p, dead, Gear.LAIRFORGED, 1.0f);
			Fx.system(p, "[Kamish defeated" + (tier > 0 ? " - Tier " + (tier + 1) : "") + "]", "+" + xp + " XP, +" + gold + " Gold, +" + pts + " stat points" + (en.getKey().equals(top) ? ". Top damage!" : "."), Fx.GOLD);
			Progress.checkTitles(p);
			Progress.sync(p);
		}
		String names = count + " hunter" + (count == 1 ? "" : "s");
		for (ServerPlayer p : level.getServer().getPlayerList().getPlayers())
			Fx.system(p, "[System] The Rift Calamity has fallen", "Brought down by " + names + ".", Fx.GOLD);
		if (bar != null) bar.removeAllPlayers();
		boss = null;
		bar = null;
		owner = null;
		DAMAGE.clear();
		save(level.getServer());
		if (throne) RiftThrone.onBossDefeated(level);
	}

	private static void give(ServerPlayer p, ItemStack s) {
		if (!p.getInventory().add(s)) p.drop(s, false);
	}
}
