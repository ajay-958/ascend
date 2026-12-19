package com.ascend;

import com.ascend.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.HashSet;
import java.util.Set;

/**
 * 2.23: the Nether's and the End's structures come alive.
 * <ul>
 *   <li><b>Demon Castle</b> (Nether): demons keep coming while you're inside - more and tougher the higher you
 *       climb. The Demon King waits on his throne at the top (RealmBosses).</li>
 *   <li><b>Shadow Ruins</b> (outer End islands): the first time anyone steps in, Shadow Remnants rise (once per
 *       ruin). A chest in the middle.</li>
 *   <li><b>Shadow Sanctum</b> (outer End): a dark cathedral; the Shadow Echo kneels at its altar (RealmBosses).
 *       Shadow soldiers wander its nave.</li>
 * </ul>
 */
public final class RealmSites {
	private RealmSites() {}

	public static final ResourceKey<Structure> CASTLE = ResourceKey.create(Registries.STRUCTURE, Ascend.id("demon_castle"));
	public static final ResourceKey<Structure> RUINS = ResourceKey.create(Registries.STRUCTURE, Ascend.id("shadow_ruins"));
	public static final ResourceKey<Structure> SANCTUM = ResourceKey.create(Registries.STRUCTURE, Ascend.id("shadow_sanctum"));
	private static final Set<String> GREETED = new HashSet<>();

	private static StructureStart at(ServerLevel level, BlockPos pos, ResourceKey<Structure> key) {
		StructureStart s = level.structureManager().getStructureWithPieceAt(pos, (java.util.function.Predicate<Holder<Structure>>) h -> h.is(key));
		return s != null && s.isValid() ? s : null;
	}

	public static void tick(MinecraftServer server, long tick) {
		if (tick % 40 != 0) return;
		ServerLevel nether = server.getLevel(Level.NETHER), end = server.getLevel(Level.END);
		if (nether != null) for (ServerPlayer p : nether.players()) {
			if (p.isSpectator()) continue;
			if (tick % 80 == 0) garrisonNear(nether, p);   // 2.42: guards stand ready before you reach the walls
			StructureStart c = at(nether, p.blockPosition(), CASTLE);
			if (c == null) continue;
			if (GREETED.add(p.getUUID() + "@castle" + c.getChunkPos().toLong()))
				Fx.system(p, "[Demon Castle]", "A fortress of the demon race. Its king waits at the top. (Recommended Lv 45+)", 0xFFB070FF);
			if (tick % 200 == 0 && !p.isCreative()) spawnDemons(nether, p, c.getBoundingBox());
		}
		if (end != null) for (ServerPlayer p : end.players()) {
			if (p.isSpectator()) continue;
			StructureStart r = at(end, p.blockPosition(), RUINS);
			if (r != null) {
				long id = r.getChunkPos().toLong();
				if (GREETED.add(p.getUUID() + "@ruins" + id))
					Fx.system(p, "[Shadow Ruins]", "Broken stone and black crystal. The shadows here are too long.", 0xFF7A5CFF);
				AscendWorld w = AscendWorld.get(server);
				if (!p.isCreative() && w.ambushedRuins.add(id)) {
					w.setDirty();
					rise(end, p, 3 + end.random.nextInt(2));
				}
			}
			StructureStart s = at(end, p.blockPosition(), SANCTUM);
			if (s != null) {
				if (GREETED.add(p.getUUID() + "@sanctum" + s.getChunkPos().toLong()))
					Fx.system(p, "[Shadow Sanctum]", "Someone kneels at the altar. You feel it has been waiting a very long time. (Recommended Lv 55+)", 0xFF7A5CFF);
				if (tick % 400 == 0 && !p.isCreative()
						&& end.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24), m -> m.getTags().contains(Structures.TAG)).size() < 3)
					rise(end, p, 1);
			}
		}
	}

	private static void spawnDemons(ServerLevel level, ServerPlayer p, BoundingBox box) {
		int near = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24), m -> m.getTags().contains(Structures.TAG)).size();
		if (near >= 6) return;
		int height = p.getBlockY() - box.minY(); // higher floors: harder demons
		EntityType<?>[] low = {ModEntities.DEMON_IMP, ModEntities.DEMON_IMP, ModEntities.HELLFIRE_ARCHER};
		EntityType<?>[] high = {ModEntities.HELL_KNIGHT, ModEntities.DEMON_LEGIONNAIRE, ModEntities.HELLFIRE_ARCHER};
		EntityType<?>[] types = height > 30 ? high : low;
		for (int tries = 0; tries < 12; tries++) {
			int x = p.getBlockX() + level.random.nextInt(17) - 8, z = p.getBlockZ() + level.random.nextInt(17) - 8;
			if (Math.abs(x - p.getBlockX()) < 4 && Math.abs(z - p.getBlockZ()) < 4) continue;
			for (int y = p.getBlockY() + 3; y >= p.getBlockY() - 3; y--) {
				BlockPos pos = new BlockPos(x, y, z);
				if (!box.isInside(pos) || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir() || !level.getBlockState(pos.below()).isSolid()) continue;
				if (!(types[level.random.nextInt(types.length)].create(level) instanceof Mob m)) return;
				m.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360, 0);
				m.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
				Progress.set(m, Attributes.MAX_HEALTH, Ascend.id("castle_hp"), 1.0 + Math.max(0, height) * 0.03, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
				m.setHealth(m.getMaxHealth());
				m.addTag(Structures.TAG);
				level.addFreshEntity(m);
				level.sendParticles(ParticleTypes.FLAME, x + 0.5, y + 1, z + 0.5, 20, 0.3, 0.6, 0.3, 0.02);
				return;
			}
		}
	}

	// ---------------------------------------------------------------- 2.42: the castle garrison

	/** Looks around the player (up to ~56 blocks) for a Demon Castle that has no garrison yet, and posts one. */
	private static void garrisonNear(ServerLevel level, ServerPlayer p) {
		AscendWorld w = AscendWorld.get(level.getServer());
		for (int r = 0; r <= 56; r += 28) {
			for (int i = 0; i < (r == 0 ? 1 : 8); i++) {
				double a = Math.PI * 2 * i / 8;
				BlockPos q = BlockPos.containing(p.getX() + Math.cos(a) * r, p.getY(), p.getZ() + Math.sin(a) * r);
				if (!level.hasChunkAt(q)) continue;
				Structure castle = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(CASTLE);
				if (castle == null) return;
				StructureStart c = at(level, q, CASTLE);   // inside a castle piece (same check as the greeting)
				if (c == null) c = level.structureManager().getStructureAt(q, castle);
				if (c == null || !c.isValid()) continue;
				long id = c.getChunkPos().toLong();
				if (w.castleGarrisons.contains(id)) return;
				BoundingBox box = c.getBoundingBox();
				if (!level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(box.getCenter().getX() >> 4, box.getCenter().getZ() >> 4))) return;
				var posts = castlePosts(level, box);
				int n = Garrison.spawn(level, "castle_" + id, BlockPos.ZERO, posts, "Castle Warden", 0xFFFF5A1E);
				if (n == 0) return;
				w.castleGarrisons.add(id);
				w.setDirty();
				Fx.system(p, "[Demon Castle]", "Its garrison has seen you: guards at the gates, archers on the walls, and a Castle Warden.", 0xFFB070FF);
				return;
			}
		}
	}

	/**
	 * Guard posts for a castle, found by looking at the real blocks (castles are assembled from pieces, so the layout
	 * varies): sentinels on the ground floor near the outer edge (the gates), archers high up on open walls and
	 * towers, two patrols walking the ground floor, and the Warden in the middle of a middle floor.
	 */
	private static java.util.List<Garrison.Post> castlePosts(ServerLevel level, BoundingBox box) {
		var r = level.random;
		java.util.List<BlockPos> ground = new java.util.ArrayList<>(), high = new java.util.ArrayList<>(), mid = new java.util.ArrayList<>();
		int h = box.getYSpan();
		for (int x = box.minX() + 1; x < box.maxX(); x += 2) {
			for (int z = box.minZ() + 1; z < box.maxZ(); z += 2) {
				boolean edge = x - box.minX() < 7 || box.maxX() - x < 7 || z - box.minZ() < 7 || box.maxZ() - z < 7;
				for (int y = box.minY() + 1; y < box.maxY(); y++) {
					BlockPos q = new BlockPos(x, y, z);
					if (!level.getBlockState(q.below()).isSolid() || !level.getBlockState(q).getCollisionShape(level, q).isEmpty()
							|| !level.getBlockState(q.above()).getCollisionShape(level, q.above()).isEmpty() || !level.getFluidState(q).isEmpty()) continue;
					int rel = y - box.minY();
					if (rel < Math.max(6, h / 5)) {
						if (edge) ground.add(q);
					} else if (rel > h * 0.55 && edge && level.canSeeSky(q)) high.add(q);
					else if (rel > h * 0.3 && rel < h * 0.6 && !edge) mid.add(q);
				}
			}
		}
		java.util.List<Garrison.Post> posts = new java.util.ArrayList<>();
		java.util.Collections.shuffle(ground, new java.util.Random(r.nextLong()));
		java.util.Collections.shuffle(high, new java.util.Random(r.nextLong()));
		for (BlockPos q : spread(ground, 5, 10)) posts.add(new Garrison.Post(q.getX(), q.getY(), q.getZ(), Garrison.Role.SENTINEL,
				r.nextBoolean() ? ModEntities.DEMON_LEGIONNAIRE : ModEntities.HELL_KNIGHT));
		for (BlockPos q : spread(high, 7, 8)) posts.add(new Garrison.Post(q.getX(), q.getY(), q.getZ(), Garrison.Role.ARCHER, ModEntities.HELLFIRE_ARCHER));
		java.util.List<BlockPos> loop = spread(ground, 4, 14);
		for (int k = 0; k < 2 && loop.size() >= 3; k++) {
			BlockPos start = loop.get(k);
			int[][] route = new int[loop.size() - 1][];
			for (int j = 1; j < loop.size(); j++) {
				BlockPos q = loop.get((k + j) % loop.size());
				route[j - 1] = new int[]{q.getX(), q.getY(), q.getZ()};
			}
			posts.add(new Garrison.Post(start.getX(), start.getY(), start.getZ(), Garrison.Role.PATROL, ModEntities.DEMON_LEGIONNAIRE, route));
		}
		BlockPos c = box.getCenter();
		BlockPos warden = mid.stream().min(java.util.Comparator.comparingDouble(q -> q.distSqr(c))).orElse(ground.isEmpty() ? null : ground.get(0));
		if (warden != null) posts.add(new Garrison.Post(warden.getX(), warden.getY(), warden.getZ(), Garrison.Role.CAPTAIN, ModEntities.HELL_KNIGHT));
		return posts;
	}

	/** Up to n positions from the list, at least `gap` blocks apart. */
	private static java.util.List<BlockPos> spread(java.util.List<BlockPos> from, int n, int gap) {
		java.util.List<BlockPos> out = new java.util.ArrayList<>();
		for (BlockPos q : from) {
			if (out.size() >= n) break;
			if (out.stream().allMatch(o -> o.distSqr(q) >= gap * gap)) out.add(q);
		}
		return out;
	}

	/** Shadow Remnants climb out of the floor around the player. */
	private static void rise(ServerLevel level, ServerPlayer p, int n) {
		if (n > 1) {
			Fx.system(p, "[WARNING]", "The shadows stand up.", Fx.PURPLE);
			Fx.sound(p, SoundEvents.WITHER_AMBIENT, 0.7f, 0.5f);
		}
		EntityType<?>[] types = {ModEntities.VOID_WALKER, ModEntities.VOID_WALKER, ModEntities.VOID_CASTER};
		int lvl = Progress.data(p).level;
		for (int i = 0; i < n; i++) {
			for (int tries = 0; tries < 10; tries++) {
				double a = level.random.nextDouble() * Math.PI * 2, d = 4 + level.random.nextDouble() * 5;
				BlockPos pos = BlockPos.containing(p.getX() + Math.cos(a) * d, p.getY(), p.getZ() + Math.sin(a) * d);
				if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).isSolid()) continue;
				if (!(types[level.random.nextInt(types.length)].create(level) instanceof Mob m)) return;
				m.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
				m.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
				Progress.set(m, Attributes.MAX_HEALTH, Ascend.id("remnant_hp"), 0.5 + lvl * 0.03, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
				m.setHealth(m.getMaxHealth());
				m.setCustomName(Component.literal("Shadow Remnant").withStyle(s -> s.withColor(0x7A5CFF)));
				m.addTag(Structures.TAG);
				m.setTarget(p);
				level.addFreshEntity(m);
				level.sendParticles(ParticleTypes.SQUID_INK, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 30, 0.4, 0.2, 0.4, 0.02);
				break;
			}
		}
	}
}
