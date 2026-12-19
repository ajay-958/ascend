package com.ascend;

import com.ascend.entity.ModEntities;
import com.mojang.datafixers.util.Pair;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The Abyss lairs: one boss per biome, each waiting in its own arena built from that biome's blocks.
 * <ul>
 *   <li>Step into the lair and the fight starts. The boss never leaves its lair; leave it and the boss heals and waits.</li>
 *   <li>No cooldown: beat it, and it is back a minute later for as many fights as you like.</li>
 *   <li>Each boss has four moves of its own plus a signature attack, gets faster at half health and frenzied at a quarter.</li>
 *   <li>A light pillar marks every lair from far away, and the System tells you which way the nearest one is.</li>
 *   <li>Placement works like vanilla structures: each lair type has one candidate spot per 1200x1200 region, randomly offset
 *       from the world seed, and a lair only exists where that spot falls in (or right beside) its own biome. So they are
 *       rare and irregular: usually you cross several patches of a biome before finding another of its lairs.</li>
 * </ul>
 */
public final class AbyssLairs {
	private AbyssLairs() {}

	public static final String TAG = "ascend_lair_boss";
	static final int R = 12; // arena radius

	public enum Lair {
		CRYSTAL("crystal_expanse", "Prismara, the Shard Titan", "Shard after shard, the titan rises...", 0xFFFF96E6, BossEvent.BossBarColor.PINK),
		AURORA("aurora_tundra", "Aurorax, the Frost Stag King", "The northern lights bow to their king...", 0xFF6EFFC8, BossEvent.BossBarColor.GREEN),
		FUNGAL("neon_fungal_forest", "Mycelord Vorr", "The forest floor breathes...", 0xFF40F0FF, BossEvent.BossBarColor.BLUE),
		VOID("void_scar", "Nyxeris, the Rift Herald", "Space folds around you...", 0xFFB060FF, BossEvent.BossBarColor.PURPLE),
		CAVERNS("neon_caverns", "Lumara, the Cavern Empress", "Something vast skitters in the dark...", 0xFFFF40C8, BossEvent.BossBarColor.RED);

		public final String biome, title, omen;
		public final int color;
		public final BossEvent.BossBarColor bar;

		Lair(String biome, String title, String omen, int color, BossEvent.BossBarColor bar) {
			this.biome = biome;
			this.title = title;
			this.omen = omen;
			this.color = color;
			this.bar = bar;
		}

		boolean underground() {
			return this == CAVERNS;
		}

		ResourceKey<Biome> key() {
			return ResourceKey.create(Registries.BIOME, Ascend.id(biome));
		}

		EntityType<? extends Mob> type() {
			return switch (this) {
				case CRYSTAL -> ModEntities.PRISMARA;
				case AURORA -> ModEntities.AURORAX;
				case FUNGAL -> ModEntities.VORR;
				case VOID -> ModEntities.NYXERIS;
				case CAVERNS -> ModEntities.LUMARA;
			};
		}

		Trophies.Kind trophy() {
			return Trophies.Kind.values()[Trophies.Kind.PRISMARA.ordinal() + ordinal()];
		}

		Supplier<Item> material() {
			return switch (this) {
				case CRYSTAL -> () -> Gear.CRYSTAL_SHARD;
				case AURORA -> () -> Gear.AURORA_FROST;
				case FUNGAL -> () -> Gear.GLOWSPORE;
				case VOID -> () -> Gear.VOID_FRAGMENT;
				case CAVERNS -> () -> Gear.NEON_GLAND;
			};
		}

		/** floor, ring, pillar, pillar cap, under-fill */
		Block[] palette() {
			return switch (this) {
				case CRYSTAL -> new Block[]{AbyssBlocks.PRISM_BRICKS, AbyssBlocks.PRISM_CRYSTAL, AbyssBlocks.PRISMWOOD_LOG, AbyssBlocks.PRISM_CRYSTAL, AbyssBlocks.PRISMSTONE};
				case AURORA -> new Block[]{AbyssBlocks.RIME_BRICKS, AbyssBlocks.AURORA_MOSS, AbyssBlocks.RIMESTONE, AbyssBlocks.AURORA_LEAVES, AbyssBlocks.RIMESTONE};
				case FUNGAL -> new Block[]{AbyssBlocks.MYCELITE_BRICKS, AbyssBlocks.SPORE_MOSS, AbyssBlocks.GLOWCAP_STEM, AbyssBlocks.NEON_CAP_CYAN, AbyssBlocks.MYCELITE};
				case VOID -> new Block[]{AbyssBlocks.POLISHED_VOIDSTONE, AbyssBlocks.VOID_BRICKS, AbyssBlocks.VOID_BRICKS, AbyssBlocks.RIFT_CRYSTAL, AbyssBlocks.VOIDSTONE};
				case CAVERNS -> new Block[]{AbyssBlocks.NEONITE_BRICKS, AbyssBlocks.LUMEN_MOSS, AbyssBlocks.NEONITE, AbyssBlocks.NEON_CAP_MAGENTA, AbyssBlocks.NEONITE};
			};
		}

		ParticleOptions dust(float size) {
			return Fx.dust(color & 0xFFFFFF, size);
		}
	}

	private static class Fight {
		String key;
		AscendWorld.Throne site;
		UUID boss;
		Lair lair;
		ServerBossEvent bar;
		int clock, emptyTicks, power, step;
		boolean enraged, frenzy;
	}

	private static final Map<String, Fight> FIGHTS = new HashMap<>();
	static final int SPACING = 1200, SEPARATION = 300, SNAP = 96;
	private static final Set<String> CHECKED = new HashSet<>(); // candidate spots already evaluated this session

	// ================================================================ finding and building the lairs

	static String key(Lair lair, int rx, int rz) {
		return lair.ordinal() + ":" + rx + ":" + rz;
	}

	/** The candidate spot of one lair type in one region, from the world seed (like a vanilla random_spread structure). */
	private static int[] candidate(ServerLevel level, Lair lair, int rx, int rz) {
		java.util.Random r = new java.util.Random(level.getSeed() ^ (rx * 341873128712L + rz * 132897987541L + 0x5A17L * (lair.ordinal() + 1)));
		int x = rx * SPACING + r.nextInt(SPACING - SEPARATION);
		int z = rz * SPACING + r.nextInt(SPACING - SEPARATION);
		return new int[]{x, z, r.nextInt(48)};
	}

	/** Does this region hold a lair of this type? If the spot is in (or within ~100 blocks of) its biome, remember it. */
	private static void evaluate(ServerLevel level, AscendWorld w, Lair lair, int rx, int rz) {
		String key = key(lair, rx, rz);
		if (!CHECKED.add(key) || w.lairSites.containsKey(key)) return;
		int[] c = candidate(level, lair, rx, rz);
		int y;
		if (lair.underground()) {
			y = level.getMinBuildHeight() + 20 + c[2];
		} else {
			y = level.getChunkSource().getGenerator().getBaseHeight(c[0], c[1], Heightmap.Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState());
		}
		BlockPos pos = new BlockPos(c[0], y, c[1]);
		if (!level.getBiome(pos).is(lair.key())) {
			Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(b -> b.is(lair.key()), pos, SNAP, 16, lair.underground() ? 8 : 24);
			if (found == null) return; // no lair in this region
			pos = found.getFirst();
		}
		AscendWorld.Throne t = new AscendWorld.Throne();
		t.located = true;
		t.x = pos.getX();
		t.y = pos.getY();
		t.z = pos.getZ();
		w.lairSites.put(key, t);
		w.setDirty();
	}

	static Lair lairOf(String key) {
		return Lair.values()[Integer.parseInt(key.substring(0, key.indexOf(':')))];
	}

	private static void set(ServerLevel level, BlockPos pos, Block block) {
		level.setBlock(pos, block.defaultBlockState(), 2);
	}

	private static void build(ServerLevel level, AscendWorld.Throne t, Lair lair) {
		Block[] p = lair.palette();
		Block floor = p[0], ring = p[1], pillar = p[2], cap = p[3], under = p[4];
		int cx = t.x, cz = t.z;
		int y;
		if (lair.underground()) {
			y = Math.max(level.getMinBuildHeight() + 12, Math.min(t.y, 40));
		} else {
			y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz);
			if (y < level.getMinBuildHeight() + 20) y = 90;
		}
		t.y = y;
		for (int dx = -R; dx <= R; dx++) {
			for (int dz = -R; dz <= R; dz++) {
				double dist = Math.sqrt(dx * dx + dz * dz);
				if (dist > R + 0.5) continue;
				BlockPos base = new BlockPos(cx + dx, y - 1, cz + dz);
				// a solid plinth under the floor (deeper toward the middle, so cliffs get a proper base)
				int depth = 4 + (int) ((R + 0.5 - dist) * 0.8);
				for (int fill = 1; fill <= depth; fill++) {
					BlockPos b = base.below(fill);
					if (level.getBlockState(b).isAir() || !level.getBlockState(b).isSolid() || fill <= 3) set(level, b, under);
				}
				boolean edge = dist > R - 1.5, inner = Math.abs(dist - 5) < 0.6, cross = (dx == 0 || dz == 0) && dist < 4.5;
				set(level, base, edge || inner ? ring : cross ? pillar : floor);
				int clear = lair.underground() ? (int) Math.round(11 - dist / R * 4) : 20;
				for (int up = 0; up <= clear; up++) set(level, base.above(1 + up), Blocks.AIR);
				if (lair.underground() && dist > R - 1.5) // the cave wall
					for (int up = 1; up <= clear + 1; up++) if (level.getBlockState(base.above(up)).isAir() && dist > R - 0.5) set(level, base.above(up), under);
			}
		}
		// eight pillars with glowing caps
		for (int i = 0; i < 8; i++) {
			double a = Math.PI * 2 * i / 8;
			int px = cx + (int) Math.round(Math.cos(a) * (R - 2)), pz = cz + (int) Math.round(Math.sin(a) * (R - 2));
			int h = lair.underground() ? 5 : 6 + (i % 2) * 2;
			for (int up = 0; up < h; up++) {
				BlockPos b = new BlockPos(px, y + up, pz);
				level.setBlock(b, pillar.defaultBlockState(), 2);
			}
			set(level, new BlockPos(px, y + h, pz), cap);
		}
		set(level, new BlockPos(cx, y - 1, cz), cap);
		if (lair.underground()) shaft(level, cx + R - 3, y, cz, under, ring);
		t.built = true;
		t.style = 1;
	}

	/** A ladder shaft from the cavern lair up to the surface, framed in the lair's stone. */
	private static void shaft(ServerLevel level, int x, int y, int z, Block wall, Block marker) {
		int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		for (int yy = y; yy <= top + 1; yy++) {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					BlockPos b = new BlockPos(x + dx, yy, z + dz);
					boolean inside = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
					if (inside) set(level, b, Blocks.AIR);
					else if (yy < top && !level.getBlockState(b).isSolid()) set(level, b, wall);
				}
			}
			BlockState ladder = StructureBlocks.LUMEN_LADDER.defaultBlockState().setValue(LadderBlock.FACING, net.minecraft.core.Direction.SOUTH);
			if (yy <= top) {
				set(level, new BlockPos(x, yy, z - 2), wall);
				level.setBlock(new BlockPos(x, yy, z - 1), ladder, 2);
			}
		}
		// a ring of glowing moss marks the way down
		for (int dx = -3; dx <= 3; dx++)
			for (int dz = -3; dz <= 3; dz++)
				if (Math.max(Math.abs(dx), Math.abs(dz)) == 3) set(level, new BlockPos(x + dx, top - 1, z + dz), marker);
	}

	// ================================================================ the fight

	private static Mob spawnBoss(ServerLevel level, String key, AscendWorld.Throne t, Lair lair, int power) {
		Mob boss = lair.type().create(level);
		if (boss == null) return null;
		boss.moveTo(t.x + 0.5, t.y, t.z + 0.5, level.random.nextFloat() * 360, 0);
		boss.finalizeSpawn(level, level.getCurrentDifficultyAt(boss.blockPosition()), MobSpawnType.EVENT, null);
		double hp = 700 + 45.0 * power;
		Progress.set(boss, Attributes.MAX_HEALTH, Ascend.id("lair_hp"), hp - boss.getAttributeBaseValue(Attributes.MAX_HEALTH), AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.ATTACK_DAMAGE, Ascend.id("lair_dmg"), power * 0.4, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.ARMOR, Ascend.id("lair_armor"), Math.min(14, power / 5.0), AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.SCALE, Ascend.id("lair_scale"), switch (lair) { case CRYSTAL, FUNGAL -> 0.5; case AURORA -> 0.3; case VOID -> 0.35; case CAVERNS -> 0.6; }, AttributeModifier.Operation.ADD_VALUE);
		boss.setHealth(boss.getMaxHealth());
		boss.setPersistenceRequired();
		boss.addTag(TAG);
		boss.setCustomName(Component.literal(lair.title).withStyle(s -> s.withColor(lair.color & 0xFFFFFF).withBold(true)));
		boss.setCustomNameVisible(false); // 2.24: names only show when you look at the mob
		Fight f = new Fight();
		f.key = key;
		f.site = t;
		f.boss = boss.getUUID();
		f.lair = lair;
		f.power = power;
		f.bar = new ServerBossEvent(Component.literal(lair.title), lair.bar, BossEvent.BossBarOverlay.NOTCHED_12);
		FIGHTS.put(key, f);
		level.addFreshEntity(boss);

		Vec3 at = boss.position();
		LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
		if (bolt != null) {
			bolt.moveTo(at.x, at.y, at.z, 0, 0);
			bolt.setVisualOnly(true);
			level.addFreshEntity(bolt);
		}
		for (int i = 0; i < 6; i++) {
			final double r = 1 + i * 2;
			Fx.later(i * 3, () -> Fx.ring(level, lair.dust(2f), at.add(0, 0.2, 0), r, (int) (r * 12)));
		}
		Fx.sound(level, at, SoundEvents.WITHER_SPAWN, 1.4f, 0.8f);
		Anims.play(boss, Anim.ROAR);
		for (ServerPlayer o : level.players()) {
			if (o.distanceToSqr(boss) > 64 * 64) continue;
			Progress.bigTitle(o, lair.title.split(",")[0].toUpperCase(), lair.omen, lair.color);
			Fx.system(o, "[WARNING] You entered a lair", lair.title + " awakens. Leave the lair to retreat.", lair.color);
			Fx.shake(level, o.position(), 4, 1.6f);
		}
		return boss;
	}

	private static List<ServerPlayer> inside(ServerLevel level, AscendWorld.Throne t, double extra) {
		List<ServerPlayer> out = new ArrayList<>();
		for (ServerPlayer p : level.players()) {
			if (p.isSpectator() || !p.isAlive()) continue;
			double dx = p.getX() - (t.x + 0.5), dz = p.getZ() - (t.z + 0.5);
			if (dx * dx + dz * dz <= (R + extra) * (R + extra) && Math.abs(p.getY() - t.y) < 14) out.add(p);
		}
		return out;
	}

	private static List<ServerPlayer> near(ServerLevel level, Vec3 at, double r) {
		List<ServerPlayer> out = new ArrayList<>();
		for (ServerPlayer p : level.players()) if (!p.isSpectator() && p.isAlive() && p.position().distanceToSqr(at) <= r * r) out.add(p);
		return out;
	}

	public static void tick(MinecraftServer server, long tick) {
		if (tick % 5 != 0) return;
		ServerLevel level = server.getLevel(Abyss.ABYSS);
		if (level == null) return;
		List<ServerPlayer> players = level.players();
		AscendWorld w = AscendWorld.get(server);
		// look for lairs in the regions around each player (a few candidate spots at a time, so it never lags)
		if (tick % 100 == 0) {
			int budget = 8;
			for (ServerPlayer p : players) {
				int prx = Math.floorDiv((int) p.getX(), SPACING), prz = Math.floorDiv((int) p.getZ(), SPACING);
				for (int dx = -1; dx <= 1 && budget > 0; dx++)
					for (int dz = -1; dz <= 1 && budget > 0; dz++)
						for (Lair lair : Lair.values()) {
							if (budget <= 0) break;
							String k = key(lair, prx + dx, prz + dz);
							if (CHECKED.contains(k) || w.lairSites.containsKey(k)) continue;
							evaluate(level, w, lair, prx + dx, prz + dz);
							budget--;
						}
			}
		}
		for (Map.Entry<String, AscendWorld.Throne> e : w.lairSites.entrySet()) {
			String key = e.getKey();
			AscendWorld.Throne t = e.getValue();
			Lair lair = lairOf(key);
			Fight f = FIGHTS.get(key);
			boolean someoneClose = false, inView = false;
			for (ServerPlayer p : players) {
				double dx = p.getX() - t.x, dz = p.getZ() - t.z, d2 = dx * dx + dz * dz;
				if (d2 < 96 * 96) someoneClose = true;
				if (d2 < 320 * 320) inView = true;
			}
			if (!inView && f == null) continue;
			if (!t.built) {
				if (someoneClose && level.hasChunkAt(new BlockPos(t.x, 0, t.z))) {
					build(level, t, lair);
					w.setDirty();
				}
				continue;
			}
			if (tick % 40 == 0 && f == null) beacon(level, t, lair);

			if (f == null) {
				List<ServerPlayer> in = inside(level, t, -2);
				if (!in.isEmpty() && level.getGameTime() >= t.nextSpawn
						&& level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(t.x >> 4, t.z >> 4))) { // 2.40.1: see Monarchs
					int power = 0;
					for (ServerPlayer p : in) power = Math.max(power, Progress.data(p).level);
					spawnBoss(level, key, t, lair, power);
				}
				continue;
			}
			Entity ent = level.getEntity(f.boss);
			if (!(ent instanceof Mob boss) || !boss.isAlive()) {
				if (ent == null && !someoneClose) end(f);
				continue;
			}
			// the boss never leaves its lair
			double bx = boss.getX() - (t.x + 0.5), bz = boss.getZ() - (t.z + 0.5);
			if (bx * bx + bz * bz > (R + 1) * (R + 1) || boss.getY() < t.y - 6) {
				Fx.particles(level, ParticleTypes.REVERSE_PORTAL, boss.position().add(0, 1, 0), 40, 0.6, 0.1);
				boss.teleportTo(t.x + 0.5, t.y, t.z + 0.5);
				boss.setDeltaMovement(Vec3.ZERO);
			}
			f.bar.setProgress(Math.max(0, boss.getHealth() / boss.getMaxHealth()));
			List<ServerPlayer> in = inside(level, t, 4);
			for (ServerPlayer p : players) {
				if (in.contains(p) || p.distanceTo(boss) < 40) f.bar.addPlayer(p);
				else f.bar.removePlayer(p);
			}
			if (in.isEmpty()) { // everyone left: the boss stops chasing, and after 20 s it heals and waits again
				boss.setTarget(null);
				boss.getNavigation().moveTo(t.x + 0.5, t.y, t.z + 0.5, 1.0);
				f.emptyTicks += 5;
				if (f.emptyTicks > 400) {
					boss.discard();
					end(f);
				}
				continue;
			}
			f.emptyTicks = 0;
			if (boss.getTarget() == null || !boss.getTarget().isAlive() || !(boss.getTarget() instanceof ServerPlayer tp) || !in.contains(tp))
				boss.setTarget(in.get(level.random.nextInt(in.size())));
			if (tick % 20 == 0) abilities(level, boss, f, in, t);
		}
		if (tick % 400 == 0) hints(level, w);
	}

	private static void end(Fight f) {
		if (f.bar != null) f.bar.removeAllPlayers();
		FIGHTS.remove(f.key);
	}

	/** A light pillar over every waiting lair, visible from far away. */
	private static void beacon(ServerLevel level, AscendWorld.Throne t, Lair lair) {
		for (ServerPlayer p : level.players()) {
			double dx = p.getX() - t.x, dz = p.getZ() - t.z;
			if (dx * dx + dz * dz > 320 * 320) continue;
			for (int k = 0; k < 48; k += 2)
				level.sendParticles(p, lair.dust(3f), true, t.x + 0.5, t.y + 1 + k, t.z + 0.5, 1, 0.15, 0.4, 0.15, 0);
			level.sendParticles(p, ParticleTypes.END_ROD, true, t.x + 0.5, t.y + 2, t.z + 0.5, 4, 0.3, 1.5, 0.3, 0.02);
		}
	}

	/** Every 20 s, point each player to the nearest known lair (one of the biome they're in first). */
	private static void hints(ServerLevel level, AscendWorld w) {
		for (ServerPlayer p : level.players()) {
			Holder<Biome> here = level.getBiome(p.blockPosition());
			String bestKey = null;
			double bestD = Double.MAX_VALUE;
			for (Map.Entry<String, AscendWorld.Throne> e : w.lairSites.entrySet()) {
				AscendWorld.Throne t = e.getValue();
				if (FIGHTS.containsKey(e.getKey())) continue;
				double d = Math.hypot(p.getX() - t.x, p.getZ() - t.z);
				if (d < R + 4 || d > 2000) continue;
				boolean sameBiome = here.is(lairOf(e.getKey()).key());
				double score = sameBiome ? d * 0.5 : d; // prefer the lair of the biome you're in
				if (score < bestD) {
					bestD = score;
					bestKey = e.getKey();
				}
			}
			if (bestKey == null) continue;
			Lair best = lairOf(bestKey);
			AscendWorld.Throne t = w.lairSites.get(bestKey);
			int dist = (int) Math.hypot(p.getX() - t.x, p.getZ() - t.z);
			Fx.bar(p, "\u2694 Lair of " + best.title.split(",")[0] + ": " + dist + " blocks " + direction(t.x - p.getX(), t.z - p.getZ())
					+ (best.underground() ? " (underground: look for the glowing shaft)" : ""), best.color);
		}
	}

	static String direction(double dx, double dz) {
		double a = Math.toDegrees(Math.atan2(dx, -dz)); // 0 = north
		String[] names = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
		return names[(int) Math.round(((a % 360) + 360) % 360 / 45) % 8];
	}

	// ================================================================ the moves

	private static void hurt(Mob boss, ServerPlayer p, float amount) {
		p.hurt(boss.damageSources().mobAttack(boss), amount);
	}

	private static void summon(ServerLevel level, Mob boss, EntityType<? extends Mob> type, int count) {
		int alive = level.getEntitiesOfClass(Mob.class, boss.getBoundingBox().inflate(R + 4), m -> m.getTags().contains(TAG + "_minion")).size();
		for (int i = 0; i < Math.min(count, 6 - alive); i++) {
			Mob m = type.create(level);
			if (m == null) continue;
			double a = level.random.nextDouble() * Math.PI * 2;
			m.moveTo(boss.getX() + Math.cos(a) * 3, boss.getY(), boss.getZ() + Math.sin(a) * 3, 0, 0);
			m.finalizeSpawn(level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
			m.addTag(TAG + "_minion");
			if (boss.getTarget() != null) m.setTarget(boss.getTarget());
			level.addFreshEntity(m);
			Fx.particles(level, ParticleTypes.REVERSE_PORTAL, m.position().add(0, 1, 0), 20, 0.4, 0.1);
		}
	}

	/** Jump at a target: lift off, then land with a shockwave. */
	private static void leapAt(ServerLevel level, Mob boss, LivingEntity target, Lair lair, float dmg) {
		Vec3 to = target.position().subtract(boss.position());
		Vec3 flat = new Vec3(to.x, 0, to.z);
		double d = Math.min(14, flat.length());
		Vec3 v = d < 0.5 ? Vec3.ZERO : flat.normalize().scale(d * 0.11);
		boss.setDeltaMovement(v.x, 1.0, v.z);
		boss.hurtMarked = true;
		Fx.later(16, () -> {
			if (!boss.isAlive()) return;
			Fx.ring(level, lair.dust(2f), boss.position().add(0, 0.2, 0), 4, 50);
			Fx.particles(level, ParticleTypes.EXPLOSION, boss.position(), 3, 1.5, 0);
			Fx.shake(level, boss.position(), 12, 1.2f);
			Fx.sound(level, boss.position(), SoundEvents.GENERIC_EXPLODE.value(), 1f, 0.7f);
			for (ServerPlayer p : near(level, boss.position(), 4.5)) {
				hurt(boss, p, dmg);
				Vec3 push = p.position().subtract(boss.position()).multiply(1, 0, 1).normalize().scale(1.1);
				p.setDeltaMovement(push.x, 0.6, push.z);
				p.hurtMarked = true;
			}
		});
	}

	/** Danger markers under each spot, then a burst on each after `delay` ticks. */
	private static void markedBursts(ServerLevel level, Mob boss, Lair lair, List<Vec3> spots, int delay, double radius, ParticleOptions burst, BurstHit onHit) {
		for (Vec3 at : spots)
			for (int i = 0; i < delay; i += 5) Fx.later(i, () -> Fx.ring(level, lair.dust(1.6f), at.add(0, 0.15, 0), radius, (int) (radius * 14)));
		Fx.later(delay, () -> {
			if (!boss.isAlive()) return;
			Set<ServerPlayer> hit = new HashSet<>();
			for (Vec3 at : spots) {
				Fx.particles(level, burst, at.add(0, 0.6, 0), 40, radius * 0.5, 0.15);
				Fx.sound(level, at, SoundEvents.AMETHYST_BLOCK_BREAK, 1.2f, 0.6f);
				for (ServerPlayer p : near(level, at, radius)) if (hit.add(p)) onHit.hit(p);
			}
		});
	}

	@FunctionalInterface
	private interface BurstHit {
		void hit(ServerPlayer p);
	}

	private static List<Vec3> spots(ServerLevel level, AscendWorld.Throne t, List<ServerPlayer> in, int extra) {
		List<Vec3> out = new ArrayList<>();
		for (ServerPlayer p : in) out.add(p.position());
		for (int i = 0; i < extra; i++) {
			double a = level.random.nextDouble() * Math.PI * 2, r = 2 + level.random.nextDouble() * (R - 3);
			out.add(new Vec3(t.x + 0.5 + Math.cos(a) * r, t.y, t.z + 0.5 + Math.sin(a) * r));
		}
		return out;
	}

	private static void abilities(ServerLevel level, Mob boss, Fight f, List<ServerPlayer> in, AscendWorld.Throne t) {
		f.clock++;
		Lair lair = f.lair;
		if (!f.enraged && boss.getHealth() < boss.getMaxHealth() * 0.5f) {
			f.enraged = true;
			Anims.play(boss, Anim.ROAR);
			Combat.give(boss, MobEffects.DAMAGE_BOOST, 20 * 900, 0);
			Combat.give(boss, MobEffects.MOVEMENT_SPEED, 20 * 900, 0);
			for (ServerPlayer p : in) Fx.system(p, "[WARNING]", lair.title.split(",")[0] + " is enraged!", Fx.RED);
		}
		if (!f.frenzy && boss.getHealth() < boss.getMaxHealth() * 0.25f) {
			f.frenzy = true;
			Anims.play(boss, Anim.ROAR);
			Fx.particles(level, ParticleTypes.EXPLOSION_EMITTER, boss.position().add(0, 1, 0), 1, 0, 0);
			for (ServerPlayer p : in) {
				Fx.system(p, "[DANGER]", lair.title.split(",")[0] + " enters a frenzy: attacks come faster!", Fx.RED);
				Fx.shake(level, p.position(), 4, 2f);
			}
		}
		int period = f.frenzy ? 3 : f.enraged ? 4 : 5;
		if (f.clock % period != 0) return;
		int move = f.step++ % 5;
		float dm = 1f + f.power / 60f;
		LivingEntity target = boss.getTarget() != null ? boss.getTarget() : in.get(0);
		switch (lair) {
			case CRYSTAL -> crystal(level, boss, f, in, t, move, dm, target);
			case AURORA -> aurora(level, boss, f, in, t, move, dm, target);
			case FUNGAL -> fungal(level, boss, f, in, t, move, dm, target);
			case VOID -> voidMoves(level, boss, f, in, t, move, dm, target);
			case CAVERNS -> caverns(level, boss, f, in, t, move, dm, target);
		}
	}

	// ---------------------------------------------------------------- Prismara, the Shard Titan
	private static void crystal(ServerLevel level, Mob boss, Fight f, List<ServerPlayer> in, AscendWorld.Throne t, int move, float dm, LivingEntity target) {
		Lair lair = f.lair;
		switch (move) {
			case 0 -> { // Shard Rain: crystals burst out of the ground under everyone
				Anims.play(boss, Anim.SLAM);
				markedBursts(level, boss, lair, spots(level, t, in, f.enraged ? 5 : 3), 26, 2.2, ParticleTypes.END_ROD, p -> {
					hurt(boss, p, 12 * dm);
					p.setDeltaMovement(p.getDeltaMovement().add(0, 0.9, 0));
					p.hurtMarked = true;
				});
			}
			case 1 -> { // Crystal Prison: the target is locked in a cage of light, then the cage shatters
				Anims.play(boss, Anim.CAST);
				if (target instanceof ServerPlayer p) {
					Combat.give(p, MobEffects.MOVEMENT_SLOWDOWN, 50, 6);
					Combat.give(p, MobEffects.JUMP, 50, 250);
					Fx.system(p, "[DANGER]", "You are trapped in a Crystal Prison!", lair.color);
					for (int i = 0; i < 40; i += 5)
						for (double h = 0.2; h < 2.4; h += 0.7) {
							final double hh = h;
							Fx.later(i, () -> Fx.ring(level, ParticleTypes.END_ROD, p.position().add(0, hh, 0), 1.1, 10));
						}
					Fx.later(40, () -> {
						if (!boss.isAlive()) return;
						Fx.particles(level, lair.dust(2f), p.position().add(0, 1, 0), 60, 0.8, 0.2);
						Fx.sound(level, p.position(), SoundEvents.GLASS_BREAK, 1.5f, 0.6f);
						if (p.distanceToSqr(boss) < 40 * 40) hurt(boss, p, 14 * dm);
					});
				}
			}
			case 2 -> {
				Anims.play(boss, Anim.SUMMON);
				summon(level, boss, ModEntities.PRISM_CRAWLER, 2);
				if (f.enraged) summon(level, boss, ModEntities.CRYSTAL_GOLEM, 1);
			}
			case 3 -> {
				Anims.play(boss, Anim.LEAP);
				leapAt(level, boss, target, lair, 13 * dm);
			}
			default -> { // Prism Beam: a line of light from the chest core, four pulses
				Anims.play(boss, Anim.BEAM);
				Vec3 dir = target.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
				if (dir.lengthSqr() < 0.01) dir = boss.getLookAngle().multiply(1, 0, 1).normalize();
				final Vec3 d = dir;
				for (int i = 0; i < 12; i += 3)
					Fx.later(i, () -> Fx.line(level, lair.dust(1.2f), boss.position().add(0, 0.3, 0), boss.position().add(d.scale(22)).add(0, 0.3, 0), 0.6));
				for (int pulse = 0; pulse < 4; pulse++) {
					Fx.later(14 + pulse * 5, () -> {
						if (!boss.isAlive()) return;
						Vec3 a = boss.position().add(0, 1.8, 0), b = a.add(d.scale(22));
						Fx.line(level, ParticleTypes.END_ROD, a, b, 0.4);
						Fx.line(level, lair.dust(2.5f), a, b, 0.5);
						Fx.sound(level, boss.position(), SoundEvents.BEACON_ACTIVATE, 1.5f, 1.8f);
						for (ServerPlayer p : in) {
							Vec3 rel = p.position().add(0, 1, 0).subtract(a);
							double along = rel.dot(d);
							if (along < 0 || along > 22) continue;
							Vec3 closest = a.add(d.scale(along));
							if (closest.distanceToSqr(p.position().add(0, 1, 0)) < 1.7 * 1.7) {
								hurt(boss, p, 8 * dm);
								Combat.give(p, MobEffects.BLINDNESS, 25, 0);
								Fx.impact(p, Fx.IMPACT_WHITE, 0.6f);
							}
						}
					});
				}
			}
		}
	}

	// ---------------------------------------------------------------- Aurorax, the Frost Stag King
	private static void aurora(ServerLevel level, Mob boss, Fight f, List<ServerPlayer> in, AscendWorld.Throne t, int move, float dm, LivingEntity target) {
		Lair lair = f.lair;
		switch (move) {
			case 0 -> { // Aurora Curtains: three walls of light sweep up across the lair
				Anims.play(boss, Anim.CAST);
				Vec3 c = new Vec3(t.x + 0.5, t.y, t.z + 0.5);
				Vec3 along = target.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
				if (along.lengthSqr() < 0.01) along = new Vec3(1, 0, 0);
				Vec3 across = new Vec3(-along.z, 0, along.x);
				List<Vec3[]> lines = new ArrayList<>();
				double base = target.position().subtract(c).dot(along);
				for (int k = -1; k <= 1; k++) {
					Vec3 mid = c.add(along.scale(base + k * 4));
					lines.add(new Vec3[]{mid.add(across.scale(-R)), mid.add(across.scale(R))});
				}
				for (int i = 0; i < 24; i += 4)
					Fx.later(i, () -> { for (Vec3[] l : lines) Fx.line(level, Fx.dust(0x6EFFC8, 1.4f), l[0].add(0, 0.2, 0), l[1].add(0, 0.2, 0), 0.7); });
				Fx.later(26, () -> {
					if (!boss.isAlive()) return;
					Fx.sound(level, c, SoundEvents.AMETHYST_BLOCK_RESONATE, 2f, 0.6f);
					for (Vec3[] l : lines)
						for (double h = 0; h < 5; h += 1) {
							Fx.line(level, Fx.dust(h < 2.5 ? 0x6EFFC8 : 0xB070FF, 2f), l[0].add(0, h, 0), l[1].add(0, h, 0), 0.8);
						}
					for (ServerPlayer p : in) {
						for (Vec3[] l : lines) {
							Vec3 rel = p.position().subtract(l[0]);
							Vec3 dirL = l[1].subtract(l[0]).normalize();
							Vec3 closest = l[0].add(dirL.scale(Math.max(0, Math.min(2 * R, rel.dot(dirL)))));
							if (closest.multiply(1, 0, 1).distanceToSqr(p.position().multiply(1, 0, 1)) < 1.3 * 1.3) {
								hurt(boss, p, 12 * dm);
								Combat.give(p, MobEffects.MOVEMENT_SLOWDOWN, 60, 2);
								p.setTicksFrozen(Math.max(p.getTicksFrozen(), 160));
								break;
							}
						}
					}
				});
			}
			case 1 -> { // Antler Quake: a ring of frost rolls outward; jump over it
				Anims.play(boss, Anim.SLAM);
				Set<ServerPlayer> hit = new HashSet<>();
				Vec3 c = boss.position();
				for (int k = 0; k < 10; k++) {
					final double r = 2 + k;
					Fx.later(13 + k, () -> {
						if (!boss.isAlive()) return;
						Fx.ring(level, ParticleTypes.SNOWFLAKE, c.add(0, 0.2, 0), r, (int) (r * 10));
						Fx.ring(level, Fx.dust(0x6EFFC8, 1.5f), c.add(0, 0.4, 0), r, (int) (r * 6));
						for (ServerPlayer p : in) {
							double d = Math.sqrt(p.distanceToSqr(c.x, p.getY(), c.z));
							if (Math.abs(d - r) < 0.9 && p.onGround() && hit.add(p)) {
								hurt(boss, p, 13 * dm);
								p.setDeltaMovement(p.getDeltaMovement().add(0, 0.7, 0));
								p.hurtMarked = true;
							}
						}
					});
				}
				for (ServerPlayer p : in) Fx.bar(p, "Jump over the frost wave!", lair.color);
			}
			case 2 -> { // Blizzard Howl
				Anims.play(boss, Anim.SUMMON);
				Fx.particles(level, ParticleTypes.SNOWFLAKE, boss.position().add(0, 3, 0), 200, R * 0.6, 0.05);
				Fx.sound(level, boss.position(), SoundEvents.WOLF_HOWL, 2f, 0.5f);
				for (ServerPlayer p : in) {
					hurt(boss, p, 6 * dm);
					Combat.give(p, MobEffects.MOVEMENT_SLOWDOWN, 80, 1);
					p.setTicksFrozen(Math.max(p.getTicksFrozen(), 200));
				}
				summon(level, boss, ModEntities.RIME_WOLF, f.enraged ? 3 : 2);
			}
			case 3 -> {
				Anims.play(boss, Anim.LEAP);
				leapAt(level, boss, target, lair, 12 * dm);
			}
			default -> { // Stampede: three charges in a row, trailing aurora
				int dashes = f.frenzy ? 4 : 3;
				for (int n = 0; n < dashes; n++) {
					Fx.later(n * 18, () -> {
						if (!boss.isAlive() || boss.getTarget() == null) return;
						Anims.play(boss, Anim.CHARGE);
						Vec3 dir = boss.getTarget().position().subtract(boss.position()).multiply(1, 0, 1).normalize();
						boss.setYRot((float) Math.toDegrees(Math.atan2(-dir.x, dir.z)));
						Set<ServerPlayer> hit = new HashSet<>();
						for (int k = 0; k < 12; k += 2) {
							Fx.later(4 + k, () -> {
								if (!boss.isAlive()) return;
								boss.setDeltaMovement(dir.x * 1.3, boss.getDeltaMovement().y, dir.z * 1.3);
								boss.hurtMarked = true;
								Fx.particles(level, Fx.dust(0x6EFFC8, 2f), boss.position().add(0, 1, 0), 8, 0.6, 0.02);
								for (ServerPlayer p : near(level, boss.position(), 2.6)) {
									if (!hit.add(p)) continue;
									hurt(boss, p, 15 * dm);
									p.setDeltaMovement(dir.x * 1.6, 0.6, dir.z * 1.6);
									p.hurtMarked = true;
									Fx.impact(p, Fx.IMPACT_WHITE, 0.7f);
								}
							});
						}
					});
				}
			}
		}
	}

	// ---------------------------------------------------------------- Mycelord Vorr
	private static void fungal(ServerLevel level, Mob boss, Fight f, List<ServerPlayer> in, AscendWorld.Throne t, int move, float dm, LivingEntity target) {
		Lair lair = f.lair;
		switch (move) {
			case 0 -> { // Spore Clouds: lingering poison where everyone stands
				Anims.play(boss, Anim.CAST);
				Fx.sound(level, boss.position(), SoundEvents.PUFFER_FISH_BLOW_UP, 2f, 0.5f);
				for (Vec3 at : spots(level, t, in, f.enraged ? 3 : 1)) {
					AreaEffectCloud cloud = new AreaEffectCloud(level, at.x, at.y, at.z);
					cloud.setRadius(3f);
					cloud.setDuration(140);
					cloud.setRadiusPerTick(-0.01f);
					cloud.setWaitTime(10);
					cloud.setParticle(Fx.dust(0x40F0FF, 1.2f));
					cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
					cloud.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0));
					cloud.setOwner(boss);
					level.addFreshEntity(cloud);
				}
			}
			case 1 -> { // Cap Slam: the whole cap comes down
				Anims.play(boss, Anim.SLAM);
				Fx.later(14, () -> {
					if (!boss.isAlive()) return;
					Fx.ring(level, Fx.dust(0xE040C0, 2f), boss.position().add(0, 0.3, 0), 6, 70);
					Fx.particles(level, ParticleTypes.SPORE_BLOSSOM_AIR, boss.position().add(0, 1, 0), 80, 3, 0.05);
					Fx.shake(level, boss.position(), 14, 1.4f);
					for (ServerPlayer p : near(level, boss.position(), 6.5)) {
						hurt(boss, p, 14 * dm);
						Combat.give(p, MobEffects.CONFUSION, 100, 0);
						Vec3 push = p.position().subtract(boss.position()).multiply(1, 0, 1).normalize().scale(1.3);
						p.setDeltaMovement(push.x, 0.5, push.z);
						p.hurtMarked = true;
					}
				});
			}
			case 2 -> {
				Anims.play(boss, Anim.SUMMON);
				summon(level, boss, ModEntities.SPORELING, 3);
				if (f.enraged) summon(level, boss, ModEntities.MYCONID_BRUTE, 1);
			}
			case 3 -> {
				Anims.play(boss, Anim.LEAP);
				leapAt(level, boss, target, lair, 12 * dm);
			}
			default -> { // Root Eruption: fists into the ground, roots burst up under everyone
				Anims.play(boss, Anim.ERUPT);
				Fx.later(12, () -> Fx.shake(level, boss.position(), 16, 1f));
				markedBursts(level, boss, lair, spots(level, t, in, f.frenzy ? 6 : 4), 28, 1.9, ParticleTypes.SPORE_BLOSSOM_AIR, p -> {
					hurt(boss, p, 16 * dm);
					Combat.give(p, MobEffects.POISON, 80, 1);
					p.setDeltaMovement(p.getDeltaMovement().add(0, 1.1, 0));
					p.hurtMarked = true;
				});
			}
		}
	}

	// ---------------------------------------------------------------- Nyxeris, the Rift Herald
	private static void voidMoves(ServerLevel level, Mob boss, Fight f, List<ServerPlayer> in, AscendWorld.Throne t, int move, float dm, LivingEntity target) {
		Lair lair = f.lair;
		switch (move) {
			case 0 -> { // Void Orbs: rifts open and collapse
				Anims.play(boss, Anim.CAST);
				markedBursts(level, boss, lair, spots(level, t, in, f.enraged ? 5 : 3), 30, 2.5, ParticleTypes.REVERSE_PORTAL, p -> {
					hurt(boss, p, 12 * dm);
					Combat.give(p, MobEffects.WITHER, 60, 0);
				});
			}
			case 1 -> { // Gravity Collapse: everyone is lifted, then hurled down
				Anims.play(boss, Anim.SLAM);
				for (ServerPlayer p : in) {
					Combat.give(p, MobEffects.LEVITATION, 22, 2);
					Fx.particles(level, ParticleTypes.REVERSE_PORTAL, p.position(), 30, 0.5, 0.1);
				}
				Fx.later(26, () -> {
					if (!boss.isAlive()) return;
					Fx.sound(level, boss.position(), SoundEvents.ENDER_DRAGON_FLAP, 2f, 0.5f);
					for (ServerPlayer p : in) {
						p.removeEffect(MobEffects.LEVITATION);
						p.setDeltaMovement(0, -2.4, 0);
						p.hurtMarked = true;
						hurt(boss, p, 7 * dm);
					}
				});
			}
			case 2 -> {
				Anims.play(boss, Anim.SUMMON);
				summon(level, boss, ModEntities.VOID_WALKER, 2);
				if (f.enraged) summon(level, boss, ModEntities.RIFTMAW, 1);
			}
			case 3 -> { // Blink Strikes: appears behind the target and strikes, twice
				for (int n = 0; n < 2; n++) {
					Fx.later(n * 16, () -> {
						if (!boss.isAlive() || boss.getTarget() == null) return;
						LivingEntity tg = boss.getTarget();
						Vec3 back = tg.getLookAngle().multiply(1, 0, 1).normalize().scale(-2);
						Fx.particles(level, ParticleTypes.REVERSE_PORTAL, boss.position().add(0, 1, 0), 40, 0.5, 0.1);
						boss.teleportTo(tg.getX() + back.x, tg.getY(), tg.getZ() + back.z);
						boss.lookAt(tg, 180, 180);
						Anims.play(boss, Anim.LEAP);
						Fx.sound(level, boss.position(), SoundEvents.ENDERMAN_TELEPORT, 1.5f, 0.6f);
						Fx.later(6, () -> {
							if (boss.isAlive() && tg instanceof ServerPlayer p && p.distanceTo(boss) < 4) {
								hurt(boss, p, 11 * dm);
								Fx.impact(p, Fx.IMPACT_VIOLET, 0.7f);
							}
						});
					});
				}
			}
			default -> { // Rift Pull: drags everyone in, then implodes
				Anims.play(boss, Anim.VORTEX);
				for (ServerPlayer p : in) Fx.bar(p, "The rift pulls you in: run!", lair.color);
				for (int k = 0; k < 32; k += 2) {
					final int kk = k;
					Fx.later(k, () -> {
						if (!boss.isAlive()) return;
						Fx.ring(level, ParticleTypes.REVERSE_PORTAL, boss.position().add(0, 1, 0), 8 - kk * 0.2, 30);
						for (ServerPlayer p : in) {
							Vec3 pull = boss.position().subtract(p.position()).multiply(1, 0, 1);
							if (pull.lengthSqr() < 1) continue;
							Vec3 v = pull.normalize().scale(0.16);
							p.setDeltaMovement(p.getDeltaMovement().add(v.x, 0, v.z));
							p.hurtMarked = true;
						}
					});
				}
				Fx.later(34, () -> {
					if (!boss.isAlive()) return;
					Fx.particles(level, ParticleTypes.EXPLOSION_EMITTER, boss.position().add(0, 1, 0), 1, 0, 0);
					Fx.ring(level, lair.dust(2.5f), boss.position().add(0, 0.5, 0), 5, 60);
					Fx.sound(level, boss.position(), SoundEvents.GENERIC_EXPLODE.value(), 2f, 0.5f);
					for (ServerPlayer p : near(level, boss.position(), 5.5)) {
						hurt(boss, p, 18 * dm);
						Combat.give(p, MobEffects.BLINDNESS, 40, 0);
						Fx.impact(p, Fx.IMPACT_VIOLET, 0.9f);
					}
				});
			}
		}
	}

	// ---------------------------------------------------------------- Lumara, the Cavern Empress
	private static void caverns(ServerLevel level, Mob boss, Fight f, List<ServerPlayer> in, AscendWorld.Throne t, int move, float dm, LivingEntity target) {
		Lair lair = f.lair;
		switch (move) {
			case 0 -> { // Acid Spray: a cone of neon venom in front of her
				Anims.play(boss, Anim.CAST);
				Vec3 look = target.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
				Fx.later(8, () -> {
					if (!boss.isAlive()) return;
					for (int i = -6; i <= 6; i++) {
						double a = Math.toRadians(i * 5);
						Vec3 dir = new Vec3(look.x * Math.cos(a) - look.z * Math.sin(a), 0, look.x * Math.sin(a) + look.z * Math.cos(a));
						for (double d = 1.5; d <= 10; d += 1.5)
							level.sendParticles(Fx.dust(i % 2 == 0 ? 0x40F0FF : 0xFF40C8, 1.4f), boss.getX() + dir.x * d, boss.getY() + 1, boss.getZ() + dir.z * d, 2, 0.2, 0.2, 0.2, 0);
					}
					Fx.sound(level, boss.position(), SoundEvents.LLAMA_SPIT, 2f, 0.5f);
					for (ServerPlayer p : near(level, boss.position(), 10.5)) {
						Vec3 to = p.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
						if (to.dot(look) < Math.cos(Math.toRadians(35))) continue;
						hurt(boss, p, 10 * dm);
						Combat.give(p, MobEffects.POISON, 100, 1);
					}
				});
			}
			case 1 -> { // Claw Crush
				Anims.play(boss, Anim.SLAM);
				Fx.later(13, () -> {
					if (!boss.isAlive()) return;
					Fx.ring(level, lair.dust(2f), boss.position().add(0, 0.3, 0), 5, 50);
					Fx.shake(level, boss.position(), 12, 1.2f);
					for (ServerPlayer p : near(level, boss.position(), 5.5)) {
						hurt(boss, p, 14 * dm);
						Combat.give(p, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
					}
				});
			}
			case 2 -> {
				Anims.play(boss, Anim.SUMMON);
				summon(level, boss, ModEntities.NEON_CRAWLER, 3);
				if (f.enraged) summon(level, boss, ModEntities.NEON_LURKER, 1);
			}
			case 3 -> { // Burrow: vanishes underground and erupts under a player
				Anims.play(boss, Anim.LEAP);
				Fx.particles(level, ParticleTypes.CLOUD, boss.position(), 40, 1, 0.05);
				Fx.later(10, () -> {
					if (!boss.isAlive()) return;
					boss.setInvisible(true);
					boss.setInvulnerable(true);
				});
				Vec3 at = target.position();
				for (int i = 14; i < 40; i += 5) Fx.later(i, () -> Fx.ring(level, lair.dust(1.6f), at.add(0, 0.15, 0), 2.5, 30));
				Fx.later(40, () -> {
					if (!boss.isAlive()) return;
					boss.teleportTo(at.x, at.y, at.z);
					boss.setInvisible(false);
					boss.setInvulnerable(false);
					Fx.particles(level, ParticleTypes.EXPLOSION, at.add(0, 0.5, 0), 6, 1.2, 0);
					Fx.shake(level, at, 12, 1.4f);
					for (ServerPlayer p : near(level, at, 3)) {
						hurt(boss, p, 16 * dm);
						p.setDeltaMovement(p.getDeltaMovement().add(0, 1.0, 0));
						p.hurtMarked = true;
					}
				});
			}
			default -> { // Neon Sting: a huge stab with the tail
				Anims.play(boss, Anim.STING);
				Fx.later(12, () -> {
					if (!boss.isAlive() || !(boss.getTarget() instanceof ServerPlayer p)) return;
					Vec3 tip = boss.position().add(boss.getLookAngle().multiply(1, 0, 1).normalize().scale(3)).add(0, 0.5, 0);
					Fx.particles(level, lair.dust(2.5f), tip, 30, 0.6, 0.1);
					Fx.sound(level, tip, SoundEvents.TRIDENT_HIT, 2f, 0.5f);
					if (p.distanceTo(boss) < 7) {
						hurt(boss, p, 20 * dm);
						Combat.give(p, MobEffects.POISON, 100, 2);
						Combat.give(p, MobEffects.CONFUSION, 80, 0);
						Fx.impact(p, Fx.IMPACT_RED, 0.9f);
					}
				});
			}
		}
	}

	// ================================================================ rewards

	public static void onDeath(LivingEntity dead, DamageSource source) {
		if (!dead.getTags().contains(TAG) || !(dead.level() instanceof ServerLevel level)) return;
		Fight f = null;
		for (Fight x : FIGHTS.values()) if (x.boss.equals(dead.getUUID())) f = x;
		if (f == null) return;
		end(f);
		AscendWorld w = AscendWorld.get(level.getServer());
		f.site.nextSpawn = level.getGameTime() + 1200; // back in a minute: fight it as often as you like
		w.setDirty();
		// minions crumble with their master
		for (Mob m : level.getEntitiesOfClass(Mob.class, dead.getBoundingBox().inflate(R + 8), m -> m.getTags().contains(TAG + "_minion"))) m.discard();
		Lair lair = f.lair;
		var r = level.random;
		Fx.particles(level, ParticleTypes.TOTEM_OF_UNDYING, dead.position().add(0, 1.5, 0), 140, 1.6, 0.5);
		int xp = 1500 + f.power * 50, gold = 800 + f.power * 25;
		for (ServerPlayer p : near(level, dead.position(), 48)) {
			PlayerData d = Progress.data(p);
			boolean first = (d.lairsSlain & (1 << lair.ordinal())) == 0;
			d.lairsSlain |= 1 << lair.ordinal();
			d.bossKills++;
			give(p, new ItemStack(Gear.PRISMATIC_CORE, 2 + r.nextInt(2)));
			give(p, new ItemStack(lair.material().get(), 6 + r.nextInt(5)));
			give(p, new ItemStack(Content.ABYSS_SHARD, 4 + r.nextInt(3)));
			if (first || r.nextFloat() < 0.35f) give(p, new ItemStack(Content.AWAKENING_ESSENCE));
			Progress.giveGold(p, gold);
			Progress.giveXp(p, xp);
			give(p, new ItemStack(Gear.LAIR_MATS.get(lair.ordinal()), 2 + r.nextInt(2)));
			Gear.rollGearDrop(p, dead, Gear.LAIRFORGED, 0.15f);
			Gear.rollGearDrop(p, dead, Gear.ABYSSAL, 0.20f);
			if (first) Trophies.award(p, lair.trophy());
			Progress.bigTitle(p, "LAIR BOSS SLAIN", lair.title, lair.color);
			Fx.system(p, "[" + (first ? "First Victory" : "Victory") + "] " + lair.title,
					xp + " XP, " + gold + " Gold, Prismatic Cores, " + new ItemStack(Gear.LAIR_MATS.get(lair.ordinal())).getHoverName().getString() + " and " + new ItemStack(lair.material().get()).getHoverName().getString()
							+ ". It returns in a minute if you want a rematch.", lair.color);
			Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.9f);
			Progress.checkTitles(p);
		}
	}

	private static void give(ServerPlayer p, ItemStack stack) {
		if (!p.getInventory().add(stack)) p.drop(stack, false);
	}

	/** A lair boss left over from a previous session (its fight is gone): remove it, the lair re-arms itself. */
	public static boolean isStray(Entity e) {
		if (!e.getTags().contains(TAG) && !e.getTags().contains(TAG + "_minion")) return false;
		if (e.getTags().contains(TAG + "_minion")) return FIGHTS.isEmpty();
		for (Fight f : FIGHTS.values()) if (f.boss.equals(e.getUUID())) return false;
		return true;
	}

	public static boolean isLairMob(Entity e) {
		return e.getTags().contains(TAG) || e.getTags().contains(TAG + "_minion");
	}

	public static void clearAll() {
		for (Fight f : new ArrayList<>(FIGHTS.values())) end(f);
	}

	/** For the System window / commands: the nearest known lair of each kind. */
	public static List<String> describe(ServerPlayer p) {
		List<String> out = new ArrayList<>();
		AscendWorld w = AscendWorld.get(p.server);
		for (Lair lair : Lair.values()) {
			AscendWorld.Throne best = null;
			double bestD = Double.MAX_VALUE;
			for (Map.Entry<String, AscendWorld.Throne> e : w.lairSites.entrySet()) {
				if (lairOf(e.getKey()) != lair) continue;
				double d = Math.hypot(p.getX() - e.getValue().x, p.getZ() - e.getValue().z);
				if (d < bestD) {
					bestD = d;
					best = e.getValue();
				}
			}
			out.add(lair.title + (best != null ? " - " + best.x + ", " + best.z + " (" + (int) bestD + " blocks)" : " - none found nearby yet"));
		}
		return out;
	}
}
