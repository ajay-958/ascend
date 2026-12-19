package com.ascend;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Abyss Rifts: dungeons hidden in The Abyss. Every few minutes a Rift tears open somewhere near a player
 * (the System says where). Inside is a dungeon themed after the biome it opened in, full of that biome's
 * monsters, with a boss of that biome at the end. Clearing it pays out that biome's material, Prismatic Cores
 * and sometimes the biome's relic weapon.
 */
public final class AbyssDungeons {
	private AbyssDungeons() {}

	/** Order matches DungeonBuilder.ABYSS_THEMES and the Instances tables. */
	static final String[] BIOMES = {"crystal_expanse", "aurora_tundra", "neon_fungal_forest", "void_scar", "neon_caverns"};
	private static final int[] COLORS = {0xFFC88CFF, 0xFF7CFFD0, 0xFF3CE0F0, 0xFF9A3CFF, 0xFFFF3CC8};

	private static final class Rift {
		AscendWorld.Gate gate;
		long until;
	}

	private static final List<Rift> RIFTS = new ArrayList<>();
	private static int nextId = 1;
	private static long nextOpen = 0;

	public static boolean isOpen(int gateId) {
		for (Rift r : RIFTS) if (r.gate.id == gateId) return true;
		return false;
	}

	static void closeRift(int gateId) {
		RIFTS.removeIf(r -> r.gate.id == gateId);
	}

	public static void tick(MinecraftServer server, long tick) {
		ServerLevel abyss = server.getLevel(Abyss.ABYSS);
		if (abyss == null) return;
		long now = abyss.getGameTime();
		// draw open rifts and let players in
		if (tick % 5 == 0) {
			Iterator<Rift> it = RIFTS.iterator();
			while (it.hasNext()) {
				Rift r = it.next();
				if (now > r.until && r.gate.instance < 0) {
					it.remove();
					continue;
				}
				Vec3 pos = new Vec3(r.gate.x, r.gate.y, r.gate.z);
				boolean watched = false;
				for (ServerPlayer p : abyss.players()) if (p.position().distanceTo(pos) < 96) watched = true;
				if (!watched) continue;
				if (tick % 10 == 0) Rifts.ensure(abyss, "abyss_rift:" + r.gate.id, pos, COLORS[r.gate.abyssBiome], 1.1f);
				abyss.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y + 1.7, pos.z, 4, 0.5, 0.8, 0.1, 0.02);
				for (ServerPlayer p : new ArrayList<>(abyss.players())) {
					if (p.isSpectator()) continue;
					double dx = p.getX() - pos.x, dz = p.getZ() - pos.z, dy = p.getY() - pos.y;
					if (Math.sqrt(dx * dx + dz * dz) < 1.3 && dy > -1 && dy < 3) {
						if (Progress.data(p).level < Formulas.GATE_MIN_LEVEL[r.gate.rank] - 10) {
							if (tick % 40 == 0) Fx.bar(p, "This Rift is too strong for you.", Fx.RED);
							continue;
						}
						Instances.enterGate(p, r.gate);
					}
				}
			}
		}
		// open a new rift now and then near someone exploring
		if (tick % 100 != 50 || now < nextOpen || abyss.players().isEmpty()) return;
		List<ServerPlayer> players = abyss.players();
		ServerPlayer p = players.get(abyss.random.nextInt(players.size()));
		if (p.isSpectator() || RIFTS.size() >= 3) return;
		for (Rift r : RIFTS) if (r.gate.x - p.getX() < 160 && p.getX() - r.gate.x < 160 && Math.abs(r.gate.z - p.getZ()) < 160) return;
		nextOpen = now + 20 * 60 * 3; // at most one new rift every 3 minutes
		open(abyss, p);
	}

	private static void open(ServerLevel abyss, ServerPlayer p) {
		var r = abyss.random;
		BlockPos spot = null;
		for (int attempt = 0; attempt < 16 && spot == null; attempt++) {
			double a = r.nextDouble() * Math.PI * 2, d = 40 + r.nextDouble() * 50;
			int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
			abyss.getChunk(x >> 4, z >> 4);
			spot = KeyPortals.standSpot(abyss, x, (int) p.getY(), z, 16);
		}
		if (spot == null) return;
		int biome = 0;
		var key = abyss.getBiome(spot).unwrapKey();
		for (int i = 0; i < BIOMES.length; i++)
			if (key.isPresent() && Abyss.base(key.get().location().getPath()).equals(BIOMES[i])) biome = i;
		AscendWorld.Gate g = new AscendWorld.Gate();
		g.id = -1000 - nextId++;
		g.x = spot.getX() + 0.5;
		g.y = spot.getY();
		g.z = spot.getZ() + 0.5;
		int lvl = Progress.data(p).level;
		g.rank = Math.max(2, Math.min(5, Formulas.rankIndex(lvl)));
		g.tier = g.rank == 5 ? Math.max(1, Formulas.awakening(lvl, Formulas.GATE_S_BASE_LEVEL)) : 1;
		g.abyssBiome = biome;
		g.opened = abyss.getGameTime();
		Rift rift = new Rift();
		rift.gate = g;
		rift.until = abyss.getGameTime() + 20 * 60 * 10;
		RIFTS.add(rift);
		String name = DungeonBuilder.ABYSS_THEMES[biome].name();
		double dx = g.x - p.getX(), dz = g.z - p.getZ();
		for (ServerPlayer o : abyss.players()) {
			if (o.position().distanceTo(new Vec3(g.x, g.y, g.z)) > 200) continue;
			Fx.system(o, "[System] An Abyss Rift has opened: " + name,
					Formulas.GATE_LETTER[g.rank] + "-Rank, " + Math.round(Math.sqrt(dx * dx + dz * dz)) + " blocks " + Gates.direction(dx, dz)
							+ " (" + (int) g.x + ", " + (int) g.y + ", " + (int) g.z + "). It closes in 10 minutes.", COLORS[biome]);
			Fx.sound(o, SoundEvents.END_PORTAL_SPAWN, 0.6f, 0.6f);
		}
	}

	/** Extra loot for clearing a Rift (on top of the normal Gate rewards). */
	static void reward(ServerPlayer p, int biome, int rank) {
		var r = p.getRandom();
		net.minecraft.world.item.Item mat = switch (biome) {
			case 0 -> Gear.CRYSTAL_SHARD;
			case 1 -> Gear.AURORA_FROST;
			case 2 -> Gear.GLOWSPORE;
			case 3 -> Gear.VOID_FRAGMENT;
			default -> Gear.NEON_GLAND;
		};
		Gear.Relic relic = Gear.Relic.values()[biome];
		int mats = 6 + rank * 2 + r.nextInt(4);
		give(p, new ItemStack(mat, mats));
		give(p, new ItemStack(Content.ABYSS_SHARD, 4 + rank));
		int prisms = rank >= 5 ? 2 : rank >= 4 ? 1 : (r.nextFloat() < 0.4f ? 1 : 0);
		if (prisms > 0) give(p, new ItemStack(Gear.PRISMATIC_CORE, prisms));
		Fx.chat(p, "[System] Rift spoils: " + mats + " " + new ItemStack(mat).getHoverName().getString() + ", " + (4 + rank) + " Abyss Shards"
				+ (prisms > 0 ? ", " + prisms + " Prismatic Core(s)" : ""), COLORS[biome]);
		if (r.nextFloat() < 0.15f + 0.03f * rank) {
			ItemStack w = new ItemStack(Gear.RELICS.get(relic));
			give(p, w);
			Fx.system(p, "[Rare Drop] Relic weapon!", w.getHoverName().getString() + " was waiting at the heart of the Rift.", COLORS[biome]);
			Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.5f);
		}
	}

	private static void give(ServerPlayer p, ItemStack stack) {
		if (!p.getInventory().add(stack)) p.drop(stack, false);
	}

	public static void clearAll() {
		RIFTS.clear();
		nextOpen = 0;
	}
}
