package com.ascend;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Gates open randomly near players in the Overworld. Walk into one to enter its dungeon.
 * Leave it too long and it breaks: its monsters pour out into your world.
 */
public final class Gates {
	private Gates() {}

	private static long nextSpawnCheck = 0;

	public static String direction(double dx, double dz) {
		String[] dirs = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};
		double angle = Math.toDegrees(Math.atan2(-dx, dz));
		int i = (int) Math.round(((angle % 360) + 360) % 360 / 45.0) % 8;
		return dirs[i];
	}

	/** Pick a gate rank near the player's own rank: mostly equal, sometimes easier or harder. */
	private static int rollRank(ServerLevel level, int playerLevel) {
		int base = Math.min(5, Formulas.rankIndex(playerLevel));
		int roll = level.random.nextInt(100);
		if (roll < 25) return Math.max(0, base - 1);
		if (roll < 85) return base;
		return Math.min(5, base + 1);
	}

	public static AscendWorld.Gate open(ServerLevel level, Vec3 pos, int rank, boolean red) {
		return open(level, pos, rank, red, 1);
	}

	/** S-Rank Gates opened for a high-level player come with Awakening stars. */
	static int tierFor(ServerPlayer p, int rank) {
		return rank == 5 ? Formulas.awakening(Progress.data(p).level, Formulas.GATE_S_BASE_LEVEL) : 1;
	}

	public static AscendWorld.Gate open(ServerLevel level, Vec3 pos, int rank, boolean red, int tier) {
		return open(level, pos, rank, red, tier, false);
	}

	public static AscendWorld.Gate open(ServerLevel level, Vec3 pos, int rank, boolean red, int tier, boolean infernal) {
		AscendWorld w = AscendWorld.get(level.getServer());
		AscendWorld.Gate g = new AscendWorld.Gate();
		g.infernal = infernal;
		g.id = w.nextGateId++;
		g.x = pos.x;
		g.y = pos.y;
		g.z = pos.z;
		g.rank = rank;
		g.red = red;
		g.tier = Math.max(1, tier);
		g.opened = level.getGameTime();
		w.gates.add(g);
		w.setDirty();

		level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1.5f, 1.2f);
		String rankName = Formulas.gateName(rank, g.tier);
		for (ServerPlayer p : level.players()) {
			double dx = pos.x - p.getX(), dz = pos.z - p.getZ();
			double dist = Math.sqrt(dx * dx + dz * dz);
			if (dist > 300) continue;
			String where = Math.round(dist) + " blocks " + direction(dx, dz) + " (" + Math.round(pos.x) + ", " + Math.round(pos.y) + ", " + Math.round(pos.z) + ")";
			Fx.sound(p, SoundEvents.NOTE_BLOCK_BELL, 1f, red ? 0.5f : 1.2f);
			if (infernal) Fx.system(p, "[WARNING] An Infernal Gate has opened", "Demons stir behind it... " + rankName + ". " + where, INFERNAL_COLOR);
			else if (red) Fx.system(p, "[WARNING] A Gate has opened", "It glows red... " + rankName + ". " + where, Fx.RED);
			else Fx.system(p, "[Alert] A " + rankName + " Gate has opened", where, Formulas.gateColor(rank, false));
		}
		return g;
	}

	/** 2.23: Infernal Gates live in the Nether, the rest in the Overworld. */
	public static ServerLevel levelOf(MinecraftServer server, AscendWorld.Gate g) {
		return g.infernal ? server.getLevel(net.minecraft.world.level.Level.NETHER) : server.overworld();
	}

	public static final int INFERNAL_COLOR = 0xFFFF6A1E;

	public static int colorOf(AscendWorld.Gate g) {
		return g.infernal ? INFERNAL_COLOR : Formulas.gateColor(g.rank, g.red);
	}

	public static void tick(MinecraftServer server, long tick) {
		ServerLevel overworld = server.overworld();
		AscendWorld w = AscendWorld.get(server);

		// visuals and entering
		if (tick % 2 == 0) {
			int beamRange = server.getPlayerList().getViewDistance() * 16 + 16;
			for (AscendWorld.Gate g : w.gates) {
				ServerLevel gl = levelOf(server, g);
				if (gl == null) continue;
				double nearest = Double.MAX_VALUE;
				for (ServerPlayer p : gl.players()) nearest = Math.min(nearest, Math.hypot(p.getX() - g.x, p.getZ() - g.z));
				// the rift + its sky beam exist while anyone is within view distance (and the chunk is loaded);
				// the swirling particles only up close. Infernal Gates have no beam (the Nether has a ceiling).
				if (nearest < beamRange && tick % 10 == 0 && gl.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(g.x, g.y, g.z)))
					Rifts.ensure(gl, (g.infernal ? "infernal:" : "gate:") + g.id, new Vec3(g.x, g.y, g.z), colorOf(g), g.infernal ? 1.2f : 1.0f);
				if (nearest < 80) draw(gl, g, tick);
			}
		}
		if (tick % 5 == 0) {
			List<ServerPlayer> all = new ArrayList<>(overworld.players());
			ServerLevel nether = server.getLevel(net.minecraft.world.level.Level.NETHER);
			if (nether != null) all.addAll(nether.players());
			for (ServerPlayer p : all) {
				if (p.isSpectator()) continue;
				boolean inNether = p.level() == nether;
				for (AscendWorld.Gate g : new ArrayList<>(w.gates)) {
					if (g.infernal != inNether) continue;
					double dx = p.getX() - g.x, dz = p.getZ() - g.z, dy = p.getY() - g.y;
					double horiz = Math.sqrt(dx * dx + dz * dz);
					if (horiz < 1.3 && dy > -1 && dy < 3) {
						Instances.enterGate(p, g);
						break;
					}
					if (horiz < 7 && tick % 40 == 0) {
						int min = Formulas.GATE_MIN_LEVEL[g.rank];
						Fx.bar(p, (g.infernal ? "Infernal " : g.red ? "Red " : "") + Formulas.GATE_LETTER[g.rank] + "-Rank Gate: recommended Lv " + min + "+",
								colorOf(g));
					}
				}
			}
		}

		// dungeon breaks
		if (tick % 100 == 0) {
			long breakAfter = w.gateBreakDays * 24000L;
			for (AscendWorld.Gate g : new ArrayList<>(w.gates)) {
				ServerLevel gl = levelOf(server, g);
				if (gl == null) continue;
				long age = overworld.getGameTime() - g.opened;
				if (!g.warned && age > breakAfter - 6000) {
					g.warned = true;
					w.setDirty();
					for (ServerPlayer p : gl.players())
						Fx.system(p, "[Warning]", "The " + Formulas.GATE_LETTER[g.rank] + "-Rank Gate at (" + Math.round(g.x) + ", " + Math.round(g.z) + ") is unstable! Dungeon Break soon.", Fx.RED);
				}
				if (age > breakAfter) dungeonBreak(gl, g);
			}
		}

		// new gates
		if (w.gatesEnabled && tick >= nextSpawnCheck) {
			nextSpawnCheck = tick + w.gateIntervalMinutes * 1200L;
			if (tick > 1200 && w.gates.size() < w.maxGates) {
				List<ServerPlayer> candidates = new ArrayList<>();
				for (ServerPlayer p : overworld.players()) if (!p.isSpectator()) candidates.add(p);
				if (!candidates.isEmpty()) {
					ServerPlayer p = candidates.get(overworld.random.nextInt(candidates.size()));
					spawnNear(overworld, p, -1, overworld.random.nextInt(100) < 7 * Difficulty.redGateChance(p)); // 2.39 difficulty
				}
			}
		}

		// 2.23: Infernal Gates tear open near hunters in the Nether
		if (w.gatesEnabled && tick >= nextInfernalCheck) {
			nextInfernalCheck = tick + Math.max(2, w.gateIntervalMinutes) * 1200L;
			ServerLevel nether = server.getLevel(net.minecraft.world.level.Level.NETHER);
			int open = 0;
			for (AscendWorld.Gate g : w.gates) if (g.infernal) open++;
			if (nether != null && tick > 1200 && open < 3) {
				List<ServerPlayer> candidates = new ArrayList<>();
				for (ServerPlayer p : nether.players()) if (!p.isSpectator() && Progress.data(p).level >= 15) candidates.add(p);
				if (!candidates.isEmpty()) spawnInfernal(nether, candidates.get(nether.random.nextInt(candidates.size())));
			}
		}
	}

	private static long nextInfernalCheck = 2400;

	/** An Infernal Gate 25-50 blocks from a hunter in the Nether, on open floor (C-Rank or above). */
	public static AscendWorld.Gate spawnInfernal(ServerLevel nether, ServerPlayer p) {
		var r = nether.random;
		for (int tries = 0; tries < 40; tries++) {
			double a = r.nextDouble() * Math.PI * 2, d = 25 + r.nextDouble() * 25;
			int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
			for (int y = Math.min(120, p.getBlockY() + 12); y > Math.max(5, p.getBlockY() - 16); y--) {
				var pos = new net.minecraft.core.BlockPos(x, y, z);
				if (!nether.getBlockState(pos.below()).isSolid() || !nether.getFluidState(pos.below()).isEmpty()) continue;
				boolean room = true;
				for (int k = 0; k < 4; k++) if (!nether.getBlockState(pos.above(k)).isAir()) room = false;
				if (!room) continue;
				int rank = Math.max(2, rollRank(nether, Progress.data(p).level));
				AscendWorld.Gate g = open(nether, new Vec3(x + 0.5, y, z + 0.5), rank, false, tierFor(p, rank), true);
				return g;
			}
		}
		return null;
	}

	/** Instance Dungeon Key: open a gate of your rank 5 blocks in front of you. */
	public static void useDungeonKey(ServerPlayer p, net.minecraft.world.item.ItemStack stack) {
		if (p.level() != p.server.overworld()) {
			Fx.bar(p, "Gates can only be opened in the Overworld.", Fx.RED);
			refund(p);
			return;
		}
		AscendWorld w = AscendWorld.get(p.server);
		if (w.gates.size() >= w.maxGates + 2) {
			Fx.bar(p, "Too many Gates are already open nearby. Clear some first.", Fx.RED);
			refund(p);
			return;
		}
		Vec3 look = p.getLookAngle();
		Vec3 pos = p.position().add(look.x * 5, 0, look.z * 5);
		int rank = Math.min(5, Formulas.rankIndex(Progress.data(p).level));
		Fx.sound(p, SoundEvents.END_PORTAL_FRAME_FILL, 1f, 0.8f);
		AscendWorld.Gate g = open(p.serverLevel(), pos, rank, false, tierFor(p, rank));
		if (g != null) {
			g.keyed = true;
			w.setDirty();
		}
	}

	private static void refund(ServerPlayer p) {
		net.minecraft.world.item.ItemStack key = new net.minecraft.world.item.ItemStack(Content.DUNGEON_KEY);
		if (!p.getInventory().add(key)) p.drop(key, false);
	}

	/**
	 * 2.21: open a gate 120-250 blocks from the player (kept inside their view distance so the sky beam
	 * is visible the moment it opens). rank -1 = pick from the player's level.
	 */
	public static AscendWorld.Gate spawnNear(ServerLevel level, ServerPlayer p, int rank, boolean red) {
		double angle = level.random.nextDouble() * Math.PI * 2;
		double far = Math.max(60, Math.min(250, level.getServer().getPlayerList().getViewDistance() * 16 - 20));
		double near = Math.min(120, far * 0.6);
		double dist = near + level.random.nextDouble() * (far - near);
		int x = (int) Math.floor(p.getX() + Math.cos(angle) * dist);
		int z = (int) Math.floor(p.getZ() + Math.sin(angle) * dist);
		// 2.40.1: make sure the chunk exists first. Asking the height of an unloaded chunk returns the bottom of the
		// world, and Gates used to open at y=-64 (found by the test server).
		level.getChunk(x >> 4, z >> 4);
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		if (y <= level.getMinBuildHeight() + 1) y = Math.max(level.getSeaLevel(), (int) p.getY());
		if (rank < 0) rank = rollRank(level, Progress.data(p).level);
		return open(level, new Vec3(x + 0.5, y, z + 0.5), rank, red, tierFor(p, rank));
	}

	private static void draw(ServerLevel level, AscendWorld.Gate g, long tick) {
		int color = colorOf(g);
		Vector3f rgb = new Vector3f(((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f);
		DustParticleOptions dust = new DustParticleOptions(rgb, 2.0f);
		double t = tick * 0.08;
		// swirling vertical oval
		for (int i = 0; i < 10; i++) {
			double a = t + i * Math.PI / 5;
			double px = g.x + Math.cos(a) * 1.3;
			double py = g.y + 1.6 + Math.sin(a) * 1.8;
			level.sendParticles(dust, px, py, g.z, 1, 0, 0, 0, 0);
		}
		level.sendParticles(g.infernal ? ParticleTypes.FLAME : g.red ? ParticleTypes.CRIMSON_SPORE : ParticleTypes.PORTAL, g.x, g.y + 1.6, g.z, g.infernal ? 3 : 6, 0.5, 0.9, 0.1, g.infernal ? 0.02 : 0.3);
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, g.x, g.y + 1.6, g.z, 2, 0.4, 0.8, 0.1, 0.02);
		if (tick % 60 == 0) level.playSound(null, g.x, g.y, g.z, SoundEvents.PORTAL_AMBIENT, SoundSource.AMBIENT, 0.5f, g.red ? 0.6f : 1.0f);
	}

	/**
	 * 2.21 Gate Scar: when a Gate closes (cleared, broken or collapsed) the ground where it stood becomes a
	 * crater of charred, mana-cracked rock with Mana Ore showing in it. It stays forever. Higher ranks scar wider
	 * and deeper and leave more ore. Player builds (anything with a block entity) and water are left alone.
	 */
	public static void leaveScar(ServerLevel level, AscendWorld.Gate g) {
		if (g.keyed || g.infernal) return;
		var r = level.random;
		int cx = (int) Math.floor(g.x), cz = (int) Math.floor(g.z), baseY = (int) Math.floor(g.y);
		double rad = 3.2 + g.rank * 0.55;
		double deep = 1.4 + g.rank * 0.35;
		int ore = 0, maxOre = 3 + g.rank * 2;
		var scar = Content.GATE_SCAR_STONE.defaultBlockState();
		for (int dx = (int) -Math.ceil(rad + 1); dx <= rad + 1; dx++) {
			for (int dz = (int) -Math.ceil(rad + 1); dz <= rad + 1; dz++) {
				double d = Math.hypot(dx, dz) + (r.nextDouble() - 0.5) * 0.8;
				if (d > rad + 1) continue;
				int x = cx + dx, z = cz + dz;
				int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
				if (Math.abs(top - baseY + 1) > 5) continue; // cliffs / overhangs: leave them
				net.minecraft.core.BlockPos topPos = new net.minecraft.core.BlockPos(x, top, z);
				if (!level.getFluidState(topPos).isEmpty() || level.getBlockEntity(topPos) != null) continue;
				if (d > rad) { // scorched rim, slightly raised
					if (r.nextFloat() < 0.6f) level.setBlock(topPos, scar, 3);
					if (r.nextFloat() < 0.3f && level.getBlockState(topPos.above()).canBeReplaced()) level.setBlock(topPos.above(), scar, 3);
					continue;
				}
				int depth = (int) Math.round(deep * (1 - (d * d) / (rad * rad)));
				// clear plants above the bowl
				for (int y = 1; y <= 2; y++) {
					var up = topPos.above(y);
					if (level.getBlockState(up).canBeReplaced() && level.getFluidState(up).isEmpty()) level.setBlock(up, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
				}
				boolean skip = false;
				for (int y = 0; y < depth; y++) {
					var pos = topPos.below(y);
					if (level.getBlockEntity(pos) != null) { skip = true; break; }
					level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
				}
				if (skip) continue;
				var floor = topPos.below(depth);
				boolean placeOre = ore < maxOre && r.nextFloat() < 0.22f;
				if (level.getBlockEntity(floor) == null) level.setBlock(floor, placeOre ? Content.MANA_ORE.defaultBlockState() : scar, 3);
				if (placeOre) ore++;
				if (level.getBlockEntity(floor.below()) == null && r.nextFloat() < 0.5f) level.setBlock(floor.below(), r.nextFloat() < 0.12f ? Content.MANA_ORE.defaultBlockState() : scar, 3);
			}
		}
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, g.x, g.y, g.z, 40, rad * 0.5, 0.5, rad * 0.5, 0.2);
		level.playSound(null, g.x, g.y, g.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.5f, 0.6f);
	}

	private static void dungeonBreak(ServerLevel level, AscendWorld.Gate g) {
		AscendWorld w = AscendWorld.get(level.getServer());
		w.gates.remove(g);
		w.setDirty();
		leaveScar(level, g);
		Vec3 c = new Vec3(g.x, g.y, g.z);
		boolean anyoneNear = false;
		for (ServerPlayer p : level.players()) if (p.position().distanceTo(c) < 96) anyoneNear = true;
		if (!anyoneNear) {
			for (ServerPlayer p : level.players())
				Fx.system(p, "[System]", "An unattended Gate collapsed on its own.", Fx.BLUE);
			return;
		}
		level.playSound(null, g.x, g.y, g.z, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 2f, 0.7f);
		Fx.particles(level, ParticleTypes.EXPLOSION_EMITTER, c.add(0, 1, 0), 3, 1, 0);
		EntityType<?>[] types = Instances.rankTypes(g.infernal ? 4 : g.rank);
		int count = 6 + g.rank * 2;
		for (int i = 0; i < count; i++) {
			EntityType<?> type = types[level.random.nextInt(types.length)];
			if (!(type.create(level) instanceof Mob mob)) continue;
			double x = g.x + level.random.nextDouble() * 6 - 3, z = g.z + level.random.nextDouble() * 6 - 3;
			mob.moveTo(x, g.y, z, level.random.nextFloat() * 360f, 0);
			mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null);
			Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("break_hp"), Formulas.GATE_HP_MULT[g.rank] - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			mob.setHealth(mob.getMaxHealth());
			mob.setCustomName(Component.literal("Gate Monster"));
			mob.addTag(Instances.MOB_TAG);
			level.addFreshEntity(mob);
		}
		for (ServerPlayer p : level.players())
			Fx.system(p, "[DUNGEON BREAK]", "Monsters are pouring out of a " + Formulas.GATE_LETTER[g.rank] + "-Rank Gate at (" + Math.round(g.x) + ", " + Math.round(g.z) + ")!", Fx.RED);
	}

	/** HUD info: the nearest open gate. */
	public static CompoundTag nearestInfo(ServerPlayer p) {
		boolean nether = p.level().dimension() == net.minecraft.world.level.Level.NETHER;
		if (p.level() != p.server.overworld() && !nether) return null;
		AscendWorld w = AscendWorld.get(p.server);
		AscendWorld.Gate best = null;
		double bestDist = Double.MAX_VALUE;
		for (AscendWorld.Gate g : w.gates) {
			if (g.infernal != nether) continue;
			double d = Math.hypot(g.x - p.getX(), g.z - p.getZ());
			if (d < bestDist) {
				bestDist = d;
				best = g;
			}
		}
		if (best == null) return null;
		CompoundTag t = new CompoundTag();
		t.putInt("rank", best.rank);
		t.putInt("tier", best.tier);
		t.putBoolean("red", best.red);
		t.putBoolean("infernal", best.infernal);
		t.putInt("dist", (int) Math.round(bestDist));
		t.putString("dir", direction(best.x - p.getX(), best.z - p.getZ()));
		t.putInt("x", (int) Math.round(best.x));
		t.putInt("z", (int) Math.round(best.z));
		return t;
	}

	static void resetTimer() {
		nextSpawnCheck = 0;
	}
}
