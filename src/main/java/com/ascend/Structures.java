package com.ascend;

import com.ascend.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The 2.16 structures of The Abyss and the Monarchs' Domain (the buildings themselves are worldgen data:
 * data/ascend/worldgen/structure + data/ascend/structure/*.nbt). This class gives them life:
 * <ul>
 *   <li>each structure keeps spawning its own mobs while you're inside it (like Blazes in a Fortress);</li>
 *   <li>the frozen knights of the Frozen Court wake up when you walk past them;</li>
 *   <li>the Molten Colosseum runs a gauntlet of four waves when you step into its pit, and its vault's
 *       Ember Seals break when you win.</li>
 * </ul>
 */
public final class Structures {
	private Structures() {}

	public static final String TAG = "ascend_structure", STATUE = "ascend_statue", WAVE = "ascend_colosseum";
	/** Dormant guardian tag: "ascend_guardian:<HiddenBosses.Kind ordinal>" (see the structure templates). */
	public static final String GUARDIAN = "ascend_guardian";

	/** A structure: its id, the dimension it's in, its title, and the mobs that keep spawning inside it. */
	record Kind(String id, boolean domain, String title, int color, List<EntityType<? extends Mob>> mobs) {
		ResourceKey<Structure> key() {
			return ResourceKey.create(Registries.STRUCTURE, Ascend.id(id));
		}
	}

	static List<Kind> KINDS;

	static void init() {
		if (KINDS != null) return;
		KINDS = List.of(
				new Kind("prism_spire", false, "the Prism Spire", 0xFFFF96E6, List.of(ModEntities.PRISM_CRAWLER, ModEntities.PRISM_CRAWLER, ModEntities.CRYSTAL_GOLEM)),
				new Kind("frozen_leviathan", false, "the Frozen Leviathan", 0xFF6EFFC8, List.of(ModEntities.FROST_REVENANT, ModEntities.RIME_WOLF, ModEntities.RIME_WOLF)),
				new Kind("spore_hive", false, "the Spore Hive", 0xFF40F0FF, List.of(ModEntities.SPORELING, ModEntities.SPORELING, ModEntities.MYCONID_BRUTE)),
				new Kind("shattered_citadel", false, "the Shattered Citadel", 0xFFB060FF, List.of(ModEntities.VOID_WALKER, ModEntities.VOID_CASTER, ModEntities.RIFTMAW)),
				new Kind("lumen_mine", false, "the Lost Lumen Mine", 0xFF40F0FF, List.of(ModEntities.NEON_CRAWLER, ModEntities.NEON_CRAWLER, ModEntities.NEON_LURKER)),
				new Kind("geode_heart", false, "the Geode Heart", 0xFFFF40C8, List.of(ModEntities.NEON_LURKER, ModEntities.NEON_CRAWLER)),
				new Kind("molten_colosseum", true, "the Molten Colosseum", 0xFFFF5A1E, List.of(ModEntities.ASH_STALKER)),
				new Kind("frozen_court", true, "the Frozen Court", 0xFFA890FF, List.of(ModEntities.ICE_ELF_ARCHER, ModEntities.RIME_PROWLER)),
				new Kind("sky_sanctum", true, "the Sky Sanctum", 0xFFFFD27A, List.of(ModEntities.SERAPH_CASTER, ModEntities.FALLEN_ANGEL_KNIGHT)));
	}

	private static final Set<String> GREETED = new HashSet<>();

	public static void tick(MinecraftServer server, long tick) {
		init();
		ServerLevel abyss = server.getLevel(Abyss.ABYSS), domain = server.getLevel(Monarchs.REALM);
		if (tick % 10 == 0 && domain != null) {
			for (ServerPlayer p : domain.players()) {
				if (p.isSpectator()) continue;
				wakeStatues(domain, p);
				DomainGuardians.wakeNear(domain, p);
			}
		}
		if (tick % 10 == 0 && abyss != null) {
			for (ServerPlayer p : abyss.players()) if (!p.isSpectator() && !p.isCreative()) wakeGuardians(abyss, p);
		}
		if (tick % 20 == 0 && domain != null) colosseums(domain, tick);
		if (tick % 100 == 0) {
			for (ServerLevel level : new ServerLevel[]{abyss, domain}) {
				if (level == null) continue;
				for (ServerPlayer p : level.players()) {
					if (p.isSpectator()) continue;
					for (Kind k : KINDS) {
						if (k.domain() != (level == domain)) continue;
						StructureStart start = level.structureManager().getStructureWithPieceAt(p.blockPosition(), (java.util.function.Predicate<net.minecraft.core.Holder<Structure>>) h -> h.is(k.key()));
						if (start == null || !start.isValid()) continue;
						String g = p.getUUID() + "@" + start.getChunkPos().toLong();
						if (GREETED.add(g)) Fx.system(p, "[Structure]", "You found " + k.title() + ".", k.color());
						if (tick % 200 == 0) spawnInside(level, p, k, start.getBoundingBox());
					}
				}
			}
		}
	}

	// ---------------------------------------------------------------- living structures

	private static void spawnInside(ServerLevel level, ServerPlayer p, Kind k, BoundingBox box) {
		if (k.mobs().isEmpty()) return;
		int near = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24), m -> m.getTags().contains(TAG)).size();
		if (near >= 6) return;
		for (int tries = 0; tries < 12; tries++) {
			int x = p.getBlockX() + level.random.nextInt(25) - 12, z = p.getBlockZ() + level.random.nextInt(25) - 12;
			if (Math.abs(x - p.getBlockX()) < 5 && Math.abs(z - p.getBlockZ()) < 5) continue;
			for (int y = p.getBlockY() + 6; y >= p.getBlockY() - 6; y--) {
				BlockPos pos = new BlockPos(x, y, z);
				if (!box.isInside(pos)) continue;
				if (level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir() && level.getBlockState(pos.below()).isSolid()) {
					EntityType<? extends Mob> type = k.mobs().get(level.random.nextInt(k.mobs().size()));
					Mob m = type.create(level);
					if (m == null) return;
					m.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360, 0);
					m.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
					m.addTag(TAG);
					level.addFreshEntity(m);
					return;
				}
			}
		}
	}

	// ---------------------------------------------------------------- guardians and vaults

	public static boolean isGuardian(Entity e) {
		for (String t : e.getTags()) if (t.startsWith(GUARDIAN)) return true;
		return DomainGuardians.isGuardian(e);
	}

	private static void wakeGuardians(ServerLevel level, ServerPlayer p) {
		for (Mob m : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(9, 5, 9), Structures::isGuardian)) {
			int kind = 0;
			for (String t : m.getTags())
				if (t.startsWith(GUARDIAN + ":")) {
					try {
						kind = Integer.parseInt(t.substring(GUARDIAN.length() + 1));
					} catch (NumberFormatException ignored) {
					}
				}
			HiddenBosses.awakenGuardian(level, m, HiddenBosses.Kind.values()[Math.max(0, Math.min(3, kind))], p);
		}
	}

	/** A guardian died at `pos`: if that's inside one of our structures, every seal in it breaks. */
	public static void openVault(ServerLevel level, BlockPos pos) {
		init();
		StructureStart start = level.structureManager().getStructureWithPieceAt(pos,
				(java.util.function.Predicate<net.minecraft.core.Holder<Structure>>) h -> KINDS.stream().anyMatch(k -> h.is(k.key())));
		if (start == null || !start.isValid()) return;
		int n = StructureBlocks.breakSeals(level, start.getBoundingBox());
		if (n == 0) return;
		Fx.sound(level, Vec3.atCenterOf(pos), SoundEvents.BEACON_DEACTIVATE, 2f, 0.7f);
		for (ServerPlayer p : level.players())
			if (p.blockPosition().closerThan(pos, 48)) Fx.system(p, "[Vault]", "The seals break. The vault is open.", 0xFFC8A0FF);
	}

	public static void onDeath(net.minecraft.world.entity.LivingEntity dead, net.minecraft.world.damagesource.DamageSource source) {
		if (dead.getType() == ModEntities.HIVE_MOTHER && dead.level() instanceof ServerLevel level) {
			openVault(level, dead.blockPosition());
			if (source.getEntity() instanceof ServerPlayer p) Gear.rollGearDrop(p, dead, Gear.ABYSSAL, 0.10f);
		}
	}

	// ---------------------------------------------------------------- the Frozen Court's statues

	private static void wakeStatues(ServerLevel level, ServerPlayer p) {
		List<Mob> statues = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(7, 3, 7), m -> m.getTags().contains(STATUE));
		if (statues.isEmpty()) return;
		for (Mob m : statues) wakeStatue(level, m, p);
		Fx.system(p, "[DANGER]", "The frozen knights awaken!", 0xFFA890FF);
	}

	/** One frozen knight breaks out of its rime-glass shell (also used by the Frozen Regent's Royal Decree). */
	static void wakeStatue(ServerLevel level, Mob m, net.minecraft.world.entity.LivingEntity target) {
		m.removeTag(STATUE);
		m.setNoAi(false);
		m.setInvulnerable(false);
		m.setSilent(false);
		BlockPos base = m.blockPosition();
		int r = m.getBbWidth() > 1.2f ? 1 : 0;
		for (BlockPos q : BlockPos.betweenClosed(base.offset(-r, 0, -r), base.offset(r + 1, (int) Math.ceil(m.getBbHeight()), r + 1)))
			if (level.getBlockState(q).is(AbyssBlocks.FROSTGLASS)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
		level.sendParticles(ParticleTypes.SNOWFLAKE, m.getX(), m.getY() + 1, m.getZ(), 40, 0.5, 0.8, 0.5, 0.05);
		level.playSound(null, base, SoundEvents.GLASS_BREAK, m.getSoundSource(), 1.4f, 0.6f);
		m.setTarget(target);
	}

	// ---------------------------------------------------------------- the Molten Colosseum

	private static class Gauntlet {
		long id;
		BoundingBox box;
		Vec3 center;
		int pitY, wave;
		boolean champion; // the fifth wave: the Infernal Champion
		final Set<UUID> alive = new HashSet<>();
		int emptyTicks, pause;
		ServerBossEvent bar;
	}

	private static final Map<Long, Gauntlet> GAUNTLETS = new HashMap<>();
	static final int WAVES = 4;
	static final int PIT_FLOOR = 26; // the pit floor's height above the bottom of the colosseum template

	private static void colosseums(ServerLevel level, long tick) {
		Kind k = KINDS.get(6);
		AscendWorld w = AscendWorld.get(level.getServer());
		for (ServerPlayer p : level.players()) {
			if (p.isSpectator()) continue;
			StructureStart start = level.structureManager().getStructureWithPieceAt(p.blockPosition(), (java.util.function.Predicate<net.minecraft.core.Holder<Structure>>) h -> h.is(k.key()));
			if (start == null || !start.isValid()) continue;
			long id = start.getChunkPos().toLong();
			if (GAUNTLETS.containsKey(id) || w.clearedColosseums.contains(id)) continue;
			BoundingBox box = start.getBoundingBox();
			Vec3 c = new Vec3((box.minX() + box.maxX() + 1) / 2.0, 0, (box.minZ() + box.maxZ() + 1) / 2.0);
			int pitY = box.minY() + PIT_FLOOR;
			if (Math.hypot(p.getX() - c.x, p.getZ() - c.z) < 10 && p.getY() >= pitY && p.getY() < pitY + 4) {
				Gauntlet g = new Gauntlet();
				g.id = id;
				g.box = box;
				g.center = new Vec3(c.x, pitY + 1, c.z);
				g.pitY = pitY;
				g.bar = new ServerBossEvent(Component.literal("Molten Colosseum"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6);
				GAUNTLETS.put(id, g);
				for (ServerPlayer o : level.players())
					if (o.distanceToSqr(g.center) < 40 * 40) Progress.bigTitle(o, "THE GAUNTLET BEGINS", "Survive " + WAVES + " waves, then face the Champion", k.color());
				Fx.sound(level, g.center, SoundEvents.RAID_HORN.value(), 3f, 0.8f);
				g.pause = 3;
			}
		}
		for (Gauntlet g : new ArrayList<>(GAUNTLETS.values())) runGauntlet(level, w, g);
	}

	private static void runGauntlet(ServerLevel level, AscendWorld w, Gauntlet g) {
		List<ServerPlayer> inside = new ArrayList<>();
		for (ServerPlayer p : level.players())
			if (!p.isSpectator() && p.isAlive() && p.position().distanceToSqr(g.center) < 26 * 26) inside.add(p);
		for (ServerPlayer p : level.players()) {
			if (inside.contains(p)) g.bar.addPlayer(p);
			else g.bar.removePlayer(p);
		}
		if (inside.isEmpty()) { // everyone left: after 15 s the gauntlet resets
			if (++g.emptyTicks > 15) {
				for (UUID id : g.alive) {
					Entity e = level.getEntity(id);
					if (e != null) e.discard();
				}
				g.bar.removeAllPlayers();
				GAUNTLETS.remove(g.id);
			}
			return;
		}
		g.emptyTicks = 0;
		g.alive.removeIf(id -> {
			Entity e = level.getEntity(id);
			return e == null || !e.isAlive();
		});
		if (!g.alive.isEmpty()) {
			if (!g.champion) g.bar.setName(Component.literal("Molten Colosseum: wave " + g.wave + "/" + WAVES + " (" + g.alive.size() + " left)"));
			return;
		}
		if (g.pause > 0) {
			g.pause--;
			return;
		}
		if (g.wave >= WAVES && !g.champion) { // the fifth wave: the Champion himself
			g.champion = true;
			g.pause = 3;
			Mob boss = DomainGuardians.spawnChampion(level, g.center, inside.get(level.random.nextInt(inside.size())));
			if (boss != null) g.alive.add(boss.getUUID());
			g.bar.setName(Component.literal("Molten Colosseum: the Champion"));
			g.bar.setProgress(1f);
			for (ServerPlayer p : inside) Progress.bigTitle(p, "FINAL WAVE", "The Infernal Champion enters the arena", 0xFFFF5A1E);
			Fx.sound(level, g.center, SoundEvents.RAID_HORN.value(), 3f, 0.6f);
			return;
		}
		if (g.wave >= WAVES) { // victory: the Champion is dead
			int n = StructureBlocks.breakSeals(level, g.box);
			w.clearedColosseums.add(g.id);
			w.setDirty();
			for (ServerPlayer p : inside) {
				Progress.bigTitle(p, "CHAMPION DEFEATED", "The Ember Seals break: the vault is open", 0xFFFF5A1E);
				Progress.giveXp(p, 3000);
				Progress.giveGold(p, 1500);
			}
			Fx.sound(level, g.center, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 2f, 1f);
			g.bar.removeAllPlayers();
			GAUNTLETS.remove(g.id);
			return;
		}
		g.wave++;
		g.pause = 4;
		g.bar.setProgress((float) g.wave / WAVES);
		List<EntityType<? extends Mob>> wave = new ArrayList<>();
		for (int i = 0; i < 2 + g.wave; i++) wave.add(ModEntities.DEMON_LEGIONNAIRE);
		for (int i = 0; i < g.wave - 1; i++) wave.add(ModEntities.HELLFIRE_ARCHER);
		if (g.wave >= 3) for (int i = 0; i < g.wave - 2; i++) wave.add(ModEntities.ASH_STALKER);
		for (EntityType<? extends Mob> type : wave) {
			Mob m = type.create(level);
			if (m == null) continue;
			double a = level.random.nextDouble() * Math.PI * 2;
			m.moveTo(g.center.x + Math.cos(a) * 7, g.pitY + 1, g.center.z + Math.sin(a) * 7, level.random.nextFloat() * 360, 0);
			m.finalizeSpawn(level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.EVENT, null);
			m.addTag(WAVE);
			m.setPersistenceRequired();
			m.setTarget(inside.get(level.random.nextInt(inside.size())));
			level.addFreshEntity(m);
			level.sendParticles(ParticleTypes.FLAME, m.getX(), m.getY() + 1, m.getZ(), 20, 0.4, 0.6, 0.4, 0.02);
			g.alive.add(m.getUUID());
		}
		for (ServerPlayer p : inside) Fx.system(p, "[Colosseum]", "Wave " + g.wave + " of " + WAVES + "!", 0xFFFF5A1E);
		Fx.sound(level, g.center, SoundEvents.BLAZE_SHOOT, 2f, 0.6f);
	}

	public static void clearAll() {
		for (Gauntlet g : GAUNTLETS.values()) g.bar.removeAllPlayers();
		GAUNTLETS.clear();
		GREETED.clear();
	}

	/** Wave mobs left over from a previous session are removed (the gauntlet restarts when you step in again). */
	public static boolean isStray(Entity e) {
		return e.getTags().contains(WAVE) && GAUNTLETS.isEmpty();
	}
}
