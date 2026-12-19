package com.ascend;

import com.ascend.entity.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Everything that happens inside the dungeon dimension: Gate dungeons, the Job Change trial
 * and the Penalty Zone. Each one is an "instance" built far apart from the others.
 */
public final class Instances {
	private Instances() {}

	public static final ResourceKey<Level> DUNGEON = ResourceKey.create(Registries.DIMENSION, Ascend.id("dungeon"));
	public static final String MOB_TAG = "ascend_dungeon_mob";
	private static final int FLOOR = 64;

	public enum Kind { GATE, TRIAL, PENALTY }

	enum Role { START, MAIN, BOSS, TREASURE, CHAMPION, SHRINE }

	static class Room {
		int minX, maxX, minZ, maxZ;
		int floor = FLOOR, height = 6;
		Role role = Role.MAIN;
		DungeonBuilder.Shape shape = DungeonBuilder.Shape.RECT;
		final List<DungeonBuilder.Door> doors = new ArrayList<>();
		int cellX, cellZ;
		boolean shrineUsed;
		int westDoor = Integer.MIN_VALUE, eastDoor = Integer.MIN_VALUE;
		boolean boss, spawned, cleared;
		final Set<UUID> mobs = new HashSet<>();
		final List<Traps.Trap> traps = new ArrayList<>();
		boolean champion;               // C-rank+: one middle room has a Champion
		int vaultX = Integer.MIN_VALUE; // treasure vault behind the north wall (opens when cleared)
		BlockPos mimic;                 // one of the vault's chests may be a Mimic

		boolean contains(Vec3 p) {
			return p.x > minX + 1.5 && p.x < maxX - 0.5 && p.z > minZ + 1.5 && p.z < maxZ - 0.5;
		}

		Vec3 center() {
			return new Vec3((minX + maxX) / 2.0 + 0.5, floor + 1, (minZ + maxZ) / 2.0 + 0.5);
		}

		int cx() {
			return (minX + maxX) / 2;
		}

		int cz() {
			return (minZ + maxZ) / 2;
		}
	}

	static class Instance {
		int id;
		Kind kind;
		int rank;
		int tier = 1; // Awakening star of S-Rank Gates
		boolean red;
		boolean infernal; // 2.23: an Infernal Gate (Nether): demon castle halls and demons, x1.5 rewards
		int gateId = -1;
		ServerLevel level;
		final List<Room> rooms = new ArrayList<>();
		final Set<UUID> players = new HashSet<>();
		Vec3 start;
		Vec3 exit;          // exit portal after clearing
		boolean entryExit;  // can leave from the start room (normal gates)
		ServerBossEvent bar;
		UUID boss;
		boolean enraged, cleared;
		int timer, wave, bossClock, emptyTicks;
		Job trialJob = Job.NONE;
		int abyssBiome = -1; // Abyss Rift dungeon: its biome (theme, monsters, boss, loot)
	}

	private static final Map<Integer, Instance> INSTANCES = new HashMap<>();

	public static boolean isDungeon(Level level) {
		return level.dimension() == DUNGEON;
	}

	public static ServerLevel dungeonLevel(MinecraftServer server) {
		return server.getLevel(DUNGEON);
	}

	public static boolean isInside(ServerPlayer p) {
		return p.level().dimension() == DUNGEON;
	}

	/** 2.32 music: is this player in a Red Gate? */
	public static boolean inRed(ServerPlayer p) {
		Instance inst = of(p);
		return inst != null && inst.red;
	}

	/** 2.31 music: is this player in an Infernal Gate? */
	public static boolean inInfernal(ServerPlayer p) {
		Instance inst = of(p);
		return inst != null && inst.infernal;
	}

	private static Instance of(ServerPlayer p) {
		for (Instance inst : INSTANCES.values()) if (inst.players.contains(p.getUUID())) return inst;
		return null;
	}

	private static int newId(MinecraftServer server) {
		AscendWorld w = AscendWorld.get(server);
		int id = w.nextInstance++;
		w.setDirty();
		return id;
	}

	// ================================================================ entering and leaving

	private static void rememberReturn(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		if (isInside(p)) return;
		d.returnDim = p.level().dimension().location().toString();
		d.returnX = p.getX();
		d.returnY = p.getY();
		d.returnZ = p.getZ();
	}

	private static void join(ServerPlayer p, Instance inst) {
		ServerLevel level = inst.level;
		rememberReturn(p);
		Shadows.recallAll(p, false);
		inst.players.add(p.getUUID());
		p.teleportTo(level, inst.start.x, inst.start.y, inst.start.z, Set.of(), -90f, 0f);
		if (inst.bar != null) inst.bar.addPlayer(p);
		Fx.sound(level, inst.start, SoundEvents.PORTAL_TRAVEL, 0.4f, 1.2f);
	}

	/** Send a player back to where they were before entering. */
	public static void sendHome(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		Instance inst = of(p);
		if (inst != null) {
			inst.players.remove(p.getUUID());
			if (inst.bar != null) inst.bar.removePlayer(p);
		}
		MinecraftServer server = p.server;
		ServerLevel target = null;
		if (!d.returnDim.isEmpty()) {
			ResourceLocation loc = ResourceLocation.tryParse(d.returnDim);
			if (loc != null) target = server.getLevel(ResourceKey.create(Registries.DIMENSION, loc));
		}
		Shadows.recallAll(p, false);
		if (target == null) {
			target = server.overworld();
			BlockPos spawn = target.getSharedSpawnPos();
			p.teleportTo(target, spawn.getX() + 0.5, spawn.getY() + 1, spawn.getZ() + 0.5, Set.of(), p.getYRot(), 0);
		} else {
			p.teleportTo(target, d.returnX, d.returnY, d.returnZ, Set.of(), p.getYRot(), 0);
		}
		d.returnDim = "";
	}

	/**
	 * Emergency Return: a fatal blow inside the dungeon dimension doesn't kill you (your items would be lost forever).
	 * The System pulls you out with low health and a debuff instead. Returns false to cancel the death.
	 */
	public static boolean emergencyReturn(ServerPlayer p) {
		Instance inst = of(p);
		p.setHealth(Math.max(2f, p.getMaxHealth() * 0.2f));
		p.clearFire();
		p.removeAllEffects();
		Combat.give(p, MobEffects.WEAKNESS, 20 * 60, 0);
		Combat.give(p, MobEffects.MOVEMENT_SLOWDOWN, 20 * 20, 0);
		Combat.give(p, MobEffects.DAMAGE_RESISTANCE, 40, 4); // can't be finished off during the pull-out
		String title = inst == null ? "[Emergency Return]" : switch (inst.kind) {
			case TRIAL -> "[Trial Failed]";
			case PENALTY -> "[Penalty Failed]";
			case GATE -> "[Emergency Return]";
		};
		String body = inst != null && inst.kind == Kind.TRIAL ? "The System pulled you out. Retry any time: Status (V) > Job Change."
				: inst != null && inst.kind == Kind.GATE && !inst.cleared ? "The System pulled you out before you fell. The Gate is still open."
				: "The System pulled you out before you fell.";
		Fx.system(p, title, body, Fx.RED);
		Fx.sound(p, SoundEvents.TOTEM_USE, 0.6f, 0.6f);
		Fx.later(1, () -> {
			if (isInside(p)) sendHome(p);
		});
		return false;
	}

	/** Called when a player respawns after dying. */
	public static void onRespawn(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		Instance inst = of(p);
		if (inst != null) {
			inst.players.remove(p.getUUID());
			if (inst.bar != null) inst.bar.removePlayer(p);
			switch (inst.kind) {
				case TRIAL -> Fx.system(p, "[Trial Failed]", "You can retry any time: Status (V) > Job Change.", Fx.RED);
				case PENALTY -> Fx.system(p, "[Penalty Failed]", "You survived... barely. The System will be watching.", Fx.RED);
				case GATE -> Fx.system(p, "[System]", "You were defeated in the dungeon. The Gate is still open.", Fx.RED);
			}
		}
		d.returnDim = "";
	}

	/** On login: if someone is stuck in the dungeon dimension (e.g. after a restart), bring them back. */
	public static void onJoin(ServerPlayer p) {
		if (isInside(p) && of(p) == null) {
			Fx.later(20, () -> {
				sendHome(p);
				Fx.system(p, "[System]", "You were pulled out of the dungeon while you were away.", Fx.BLUE);
			});
		}
	}

	public static void onLeave(ServerPlayer p) {
		Instance inst = of(p);
		if (inst != null && inst.bar != null) inst.bar.removePlayer(p);
	}

	public static boolean leaveCommand(ServerPlayer p) {
		Instance inst = of(p);
		if (inst == null) {
			if (isInside(p)) {
				sendHome(p);
				return true;
			}
			return false;
		}
		if (inst.kind == Kind.TRIAL || (inst.kind == Kind.GATE && (!inst.red || inst.cleared))) {
			sendHome(p);
			return true;
		}
		Fx.bar(p, "You cannot leave this place.", Fx.RED);
		return false;
	}

	// ================================================================ Gates

	public static void enterGate(ServerPlayer p, AscendWorld.Gate gate) {
		ServerLevel level = dungeonLevel(p.server);
		if (level == null) {
			Fx.system(p, "[Error]", "Dungeon dimension missing. Is the mod installed on the server?", Fx.RED);
			return;
		}
		Instance inst = gate.instance >= 0 ? INSTANCES.get(gate.instance) : null;
		if (inst == null || inst.cleared) {
			inst = buildGate(level, gate);
			gate.instance = inst.id;
		}
		// come back out 3 blocks in front of the gate, not inside it (or you'd walk straight back in)
		double dx = p.getX() - gate.x, dz = p.getZ() - gate.z, len = Math.sqrt(dx * dx + dz * dz);
		if (len < 0.1) {
			dx = 1;
			dz = 0;
			len = 1;
		}
		double backX = gate.x + dx / len * 3, backZ = gate.z + dz / len * 3;
		join(p, inst);
		Tutorial.event(p, Tutorial.Ev.ENTER_GATE);
		PlayerData d = Progress.data(p);
		d.returnX = backX;
		d.returnY = gate.y;
		d.returnZ = backZ;
		DungeonBuilder.Theme theme = themeOf(gate);
		String rank = Formulas.gateName(gate.rank, gate.tier);
		if (gate.red) {
			Fx.system(p, "[WARNING] RED GATE", "The entrance has closed behind you. Defeat the boss to escape.", Fx.RED);
			Fx.sound(p, SoundEvents.WITHER_SPAWN, 0.5f, 0.8f);
		} else {
			Fx.system(p, "[" + rank + (gate.infernal ? " Infernal Gate] " : " Gate] ") + theme.name(), "Clear every room and defeat the boss. Walk into the start portal to retreat."
					+ (gate.infernal ? " (Rewards x1.5)" : ""), gate.infernal ? Gates.INFERNAL_COLOR : Formulas.gateColor(gate.rank, false));
		}
	}

	private static final int CELL = 32;

	private static DungeonBuilder.Theme themeOf(AscendWorld.Gate gate) {
		if (gate.abyssBiome >= 0) return DungeonBuilder.ABYSS_THEMES[gate.abyssBiome];
		if (gate.infernal) return DungeonBuilder.RANK_THEMES[4];
		return gate.red ? DungeonBuilder.RED : DungeonBuilder.RANK_THEMES[gate.rank];
	}

	private static MobDef[] mobsOf(Instance inst) {
		return inst.abyssBiome >= 0 ? ABYSS_MOBS[inst.abyssBiome] : RANK_MOBS[inst.infernal ? 4 : inst.rank];
	}

	private static MobDef bossOf(Instance inst) {
		return inst.abyssBiome >= 0 ? ABYSS_BOSS[inst.abyssBiome] : RANK_BOSS[inst.infernal ? 4 : inst.rank];
	}

	/** A random walk of n grid cells starting at (0,0), mostly heading east, with the boss cell east of the last. */
	private static List<int[]> layoutPath(net.minecraft.util.RandomSource r, int n) {
		for (int attempt = 0; attempt < 300; attempt++) {
			List<int[]> cells = new ArrayList<>();
			Set<Long> used = new HashSet<>();
			cells.add(new int[]{0, 0});
			used.add(key(0, 0));
			boolean ok = true;
			while (cells.size() < n && ok) {
				int[] last = cells.get(cells.size() - 1);
				int[][] dirs = {{1, 0}, {1, 0}, {1, 0}, {0, 1}, {0, -1}, {0, 1}, {0, -1}, {-1, 0}};
				List<int[]> opts = new ArrayList<>(List.of(dirs));
				java.util.Collections.shuffle(opts, new java.util.Random(r.nextLong()));
				ok = false;
				for (int[] d : opts) {
					int x = last[0] + d[0], z = last[1] + d[1];
					if (x < -1 || x > 8 || Math.abs(z) > 3 || used.contains(key(x, z))) continue;
					cells.add(new int[]{x, z});
					used.add(key(x, z));
					ok = true;
					break;
				}
			}
			int[] last = cells.get(cells.size() - 1);
			if (!ok || last[0] + 1 > 9 || used.contains(key(last[0] + 1, last[1]))) continue;
			cells.add(new int[]{last[0] + 1, last[1]}); // boss: always entered from the west
			return cells;
		}
		List<int[]> line = new ArrayList<>();
		for (int i = 0; i <= n; i++) line.add(new int[]{i, 0});
		return line;
	}

	private static long key(int x, int z) {
		return ((long) x << 32) ^ (z & 0xffffffffL);
	}

	private static Room makeRoom(int ox, int cellX, int cellZ, int sx, int sz, int floor, int height, Role role, DungeonBuilder.Shape shape) {
		Room r = new Room();
		int cx = ox + cellX * CELL, cz = cellZ * CELL;
		r.minX = cx - sx / 2;
		r.maxX = r.minX + sx - 1;
		r.minZ = cz - sz / 2;
		r.maxZ = r.minZ + sz - 1;
		r.floor = floor;
		r.height = height;
		r.role = role;
		r.shape = shape;
		r.cellX = cellX;
		r.cellZ = cellZ;
		r.boss = role == Role.BOSS;
		return r;
	}

	/** Join two rooms in neighbouring cells with doors and a corridor (with stairs if their floors differ). */
	private static DungeonBuilder.Door[] connect(ServerLevel level, DungeonBuilder.Theme theme, Room a, Room b) {
		DungeonBuilder.Door da, db;
		if (b.cellX != a.cellX) {
			boolean east = b.cellX > a.cellX;
			int z = a.cz();
			da = new DungeonBuilder.Door(east ? a.maxX : a.minX, z, a.floor, true);
			db = new DungeonBuilder.Door(east ? b.minX : b.maxX, z, b.floor, true);
		} else {
			boolean south = b.cellZ > a.cellZ;
			int x = a.cx();
			da = new DungeonBuilder.Door(x, south ? a.maxZ : a.minZ, a.floor, false);
			db = new DungeonBuilder.Door(x, south ? b.minZ : b.maxZ, b.floor, false);
		}
		DungeonBuilder.corridorBetween(level, theme, da, db, DungeonDecor.decor(theme).stairs());
		a.doors.add(da);
		b.doors.add(db);
		return new DungeonBuilder.Door[]{da, db};
	}

	private static Instance buildGate(ServerLevel level, AscendWorld.Gate gate) {
		Instance inst = new Instance();
		inst.id = newId(level.getServer());
		inst.kind = Kind.GATE;
		inst.rank = gate.rank;
		inst.red = gate.red;
		inst.tier = Math.max(1, gate.tier);
		inst.gateId = gate.id;
		inst.level = level;
		inst.entryExit = !gate.red;
		inst.abyssBiome = gate.abyssBiome;
		inst.infernal = gate.infernal;
		DungeonBuilder.Theme theme = themeOf(gate);
		var rnd = level.random;

		int ox = inst.id * 1024;
		int mainRooms = Formulas.GATE_ROOMS[gate.rank] + (gate.red ? 1 : 0); // start + fights, then the boss
		List<int[]> cells = layoutPath(rnd, mainRooms);
		int split = Math.max(2, (cells.size() + 1) / 2); // halfway the path goes one floor down
		DungeonBuilder.Shape[] shapes = {DungeonBuilder.Shape.RECT, DungeonBuilder.Shape.RECT, DungeonBuilder.Shape.OCTAGON,
				DungeonBuilder.Shape.CROSS, DungeonBuilder.Shape.ROUND};
		int[] sizes = {13, 15, 17, 19};
		Set<Long> used = new HashSet<>();
		List<Room> main = new ArrayList<>();
		for (int i = 0; i < cells.size(); i++) {
			int[] c = cells.get(i);
			used.add(key(c[0], c[1]));
			int floor = FLOOR - (i >= split ? 8 : 0);
			Room r;
			if (i == 0) r = makeRoom(ox, c[0], c[1], 13, 13, floor, 6, Role.START, DungeonBuilder.Shape.RECT);
			else if (i == cells.size() - 1) r = makeRoom(ox, c[0], c[1], 25, 25, floor, 9, Role.BOSS, DungeonBuilder.Shape.RECT);
			else {
				DungeonBuilder.Shape shape = shapes[rnd.nextInt(shapes.length)];
				int sx = sizes[rnd.nextInt(sizes.length)], sz = sizes[rnd.nextInt(sizes.length)];
				if (shape != DungeonBuilder.Shape.RECT) sz = sx = Math.max(15, sx); // shaped rooms look best square
				boolean tall = shape == DungeonBuilder.Shape.RECT && sx >= 15 && sz >= 15 && rnd.nextInt(3) == 0;
				r = makeRoom(ox, c[0], c[1], sx, sz, floor, tall ? 10 : 6, Role.MAIN, shape);
			}
			main.add(r);
		}
		// side branches: a treasure room always, then Champion arenas and shrines
		List<Room> side = new ArrayList<>();
		int branches = 1 + gate.rank / 2 + (gate.red ? 1 : 0);
		for (int b = 0; b < branches; b++) {
			for (int tries = 0; tries < 30; tries++) {
				int pi = 1 + rnd.nextInt(Math.max(1, main.size() - 2));
				Room parent = main.get(pi);
				int[][] dirs = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
				int[] d = dirs[rnd.nextInt(4)];
				int x = parent.cellX + d[0], z = parent.cellZ + d[1];
				if (used.contains(key(x, z)) || Math.abs(z) > 4 || x < -2 || x > 10) continue;
				used.add(key(x, z));
				Role role = b == 0 ? Role.TREASURE : (gate.rank >= 2 && b % 2 == 1) ? Role.CHAMPION : Role.SHRINE;
				Room r = switch (role) {
					case TREASURE -> makeRoom(ox, x, z, 11, 11, parent.floor, 5, role, DungeonBuilder.Shape.RECT);
					case CHAMPION -> makeRoom(ox, x, z, 17, 17, parent.floor, 7, role, rnd.nextBoolean() ? DungeonBuilder.Shape.ROUND : DungeonBuilder.Shape.OCTAGON);
					default -> makeRoom(ox, x, z, 13, 13, parent.floor, 7, role, DungeonBuilder.Shape.OCTAGON);
				};
				r.westDoor = main.indexOf(parent); // remembers the parent room's index
				side.add(r);
				break;
			}
		}

		// carve rooms, then corridors (corridors cut the doorways)
		for (Room r : main) DungeonBuilder.shapedRoom(level, theme, r.minX, r.minZ, r.maxX - r.minX + 1, r.maxZ - r.minZ + 1, r.floor, r.height, r.shape);
		for (Room r : side) DungeonBuilder.shapedRoom(level, theme, r.minX, r.minZ, r.maxX - r.minX + 1, r.maxZ - r.minZ + 1, r.floor, r.height, r.shape);
		for (int i = 1; i < main.size(); i++) connect(level, theme, main.get(i - 1), main.get(i));
		for (Room r : side) {
			Room parent = main.get(r.westDoor);
			DungeonBuilder.Door[] pair = connect(level, theme, parent, r);
			if (r.role == Role.TREASURE) DungeonBuilder.door(level, pair[0], true); // sealed until its parent room is cleared
			r.westDoor = Integer.MIN_VALUE;
		}

		inst.rooms.addAll(main.subList(0, main.size() - 1));
		inst.rooms.addAll(side);
		inst.rooms.add(main.get(main.size() - 1)); // the boss room stays last
		for (Room r : inst.rooms) {
			if (r.role == Role.START || r.role == Role.TREASURE || r.role == Role.SHRINE) r.spawned = r.cleared = true;
			if (r.role == Role.CHAMPION) r.champion = true;
		}
		Room first = main.get(0);
		inst.start = first.center().add(1, 0, 0);
		decorateGate(level, inst, theme);
		INSTANCES.put(inst.id, inst);
		return inst;
	}

	/** Room layouts, props, traps, treasure, shrines and the entrance sign. */
	private static void decorateGate(ServerLevel level, Instance inst, DungeonBuilder.Theme theme) {
		DungeonDecor.Ctx ctx = new DungeonDecor.Ctx(level, theme, FLOOR);
		List<DungeonDecor.Style> styles = new ArrayList<>(List.of(DungeonDecor.Style.HALL, DungeonDecor.Style.POOL,
				DungeonDecor.Style.STOREROOM, DungeonDecor.Style.SHRINE));
		java.util.Collections.shuffle(styles, new java.util.Random(level.random.nextLong()));
		int styleIndex = 0;
		for (Room r : inst.rooms) {
			ctx.used.clear();
			ctx.floor = r.floor;
			// keep a lane clear in front of every door
			for (DungeonBuilder.Door d : r.doors) {
				for (int depth = 0; depth <= 3; depth++) {
					for (int w = -2; w <= 2; w++) {
						if (d.wallX) ctx.claim(d.x + (d.x == r.minX ? depth : -depth), d.z + w);
						else ctx.claim(d.x + w, d.z + (d.z == r.minZ ? depth : -depth));
					}
				}
			}
			switch (r.role) {
				case BOSS -> DungeonDecor.bossRoom(ctx, r.minX, r.minZ, r.maxX, r.maxZ, r.height);
				case START -> DungeonDecor.room(ctx, r.minX, r.minZ, r.maxX, r.maxZ, r.height, DungeonDecor.Style.PLAIN, true);
				case TREASURE -> {
					BlockPos[] chests = DungeonDecor.treasureRoom(ctx, r.minX, r.minZ, r.maxX, r.maxZ);
					boolean mimic = level.random.nextInt(100) < 35;
					int fake = level.random.nextInt(chests.length);
					for (int k = 0; k < chests.length; k++) {
						if (mimic && k == fake) {
							r.mimic = chests[k];
							continue;
						}
						if (level.getBlockEntity(chests[k]) instanceof ChestBlockEntity chest)
							chest.setLootTable(lootFor(inst.rank).get(0), level.random.nextLong());
					}
				}
				case SHRINE -> DungeonDecor.shrineRoom(ctx, r.minX, r.minZ, r.maxX, r.maxZ, r.height);
				case CHAMPION -> DungeonDecor.room(ctx, r.minX, r.minZ, r.maxX, r.maxZ, r.height, DungeonDecor.Style.PLAIN, false);
				default -> {
					boolean rect = r.shape == DungeonBuilder.Shape.RECT;
					r.traps.addAll(Traps.place(ctx, r.minX, r.minZ, r.maxX, r.maxZ, inst.rank, 1 + Math.min(2, inst.rank / 2) + (inst.red ? 1 : 0)));
					DungeonDecor.Style style = rect ? styles.get(styleIndex++ % styles.size())
							: (level.random.nextBoolean() ? DungeonDecor.Style.POOL : DungeonDecor.Style.SHRINE);
					DungeonDecor.room(ctx, r.minX, r.minZ, r.maxX, r.maxZ, r.height, style, false);
					if (r.height >= 10) DungeonDecor.balcony(ctx, r.minX, r.minZ, r.maxX, r.maxZ);
				}
			}
		}
		int last = 0;
		for (Room r : inst.rooms) if (r.role == Role.MAIN) last++;

		// floating sign in the start room
		String color = String.format("#%06X", Formulas.gateColor(inst.rank, inst.red) & 0xFFFFFF);
		String title = inst.red ? "\u2694 RED GATE \u2694" : "\u2694 " + Formulas.gateName(inst.rank, inst.tier) + " Gate \u2694";
		String json = "[{\"text\":\"" + title + "\\n\",\"color\":\"" + color + "\",\"bold\":true},"
				+ "{\"text\":\"" + theme.name() + "\\n\",\"color\":\"white\"},"
				+ "{\"text\":\"Rooms: " + last + "  |  Boss: " + bossOf(inst).name() + "\",\"color\":\"gray\"}]";
		Room startRoom = first(inst);
		Vec3 c = startRoom.center();
		DungeonDecor.sign(level, c.x + 1, startRoom.floor + 4.2, c.z, json, 1.4f);
	}

	private static Room first(Instance inst) {
		return inst.rooms.get(0);
	}

	/**
	 * The Gate's own loot (2.19, replacing vanilla dungeon loot): that rank's monster materials, Monster Cores,
	 * potions and scrolls, a chance at accessories/Essence/Shards, and Hunter gear (Riftborn too from A-Rank).
	 * One chest for E/D, two for C-A, three for S.
	 */
	static List<ResourceKey<LootTable>> lootFor(int rank) {
		int r = Math.max(0, Math.min(5, rank));
		ResourceKey<LootTable> key = ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, Ascend.id("chests/gate_" + "edcbas".charAt(r)));
		return java.util.Collections.nCopies(r <= 1 ? 1 : r <= 4 ? 2 : 3, key);
	}

	// mob tables per rank: entity type + display name
	private record MobDef(EntityType<? extends Mob> type, String name) {}

	private static final MobDef[][] RANK_MOBS = {
			{new MobDef(ModEntities.GOBLIN, "Goblin"), new MobDef(ModEntities.GOBLIN, "Goblin Raider"), new MobDef(ModEntities.GOBLIN_ARCHER, "Goblin Archer")},
			{new MobDef(ModEntities.BROOD_SPIDER, "Brood Spider"), new MobDef(ModEntities.BROOD_SPIDER, "Spiderling"), new MobDef(ModEntities.GOBLIN_ARCHER, "Nest Hunter")},
			{new MobDef(ModEntities.SKELETON_WARRIOR, "Skeleton Warrior"), new MobDef(ModEntities.GHOUL, "Ghoul"), new MobDef(ModEntities.SKELETON_WARRIOR, "Bone Archer"), new MobDef(ModEntities.GHOUL, "Ghoul")},
			{new MobDef(ModEntities.ORC_GRUNT, "Orc Grunt"), new MobDef(ModEntities.ORC_GRUNT, "Orc Berserker"), new MobDef(ModEntities.GOBLIN_ARCHER, "Orc Scout")},
			{new MobDef(ModEntities.DEMON_IMP, "Demon Imp"), new MobDef(ModEntities.HELL_KNIGHT, "Hell Knight"), new MobDef(ModEntities.DEMON_IMP, "Greater Imp")},
			{new MobDef(ModEntities.DRAGONKIN, "Dragonkin"), new MobDef(ModEntities.DRAGONKIN_ARCHER, "Dragonkin Sharpshooter"), new MobDef(ModEntities.HELL_KNIGHT, "Drake Knight"), new MobDef(ModEntities.DRAGONKIN, "Dragonkin")}
	};

	/** The regular monsters of a rank (used by Gate breaks as well). */
	public static EntityType<?>[] rankTypes(int rank) {
		MobDef[] t = RANK_MOBS[Math.max(0, Math.min(RANK_MOBS.length - 1, rank))];
		EntityType<?>[] out = new EntityType<?>[t.length];
		for (int i = 0; i < t.length; i++) out[i] = t[i].type();
		return out;
	}

	/** Weapons and sizes for the regular monsters (by their dungeon name). */
	public static void outfit(Mob mob, String name) {
		java.util.function.BiConsumer<EquipmentSlot, net.minecraft.world.item.Item> set = (slot, item) -> mob.setItemSlot(slot, new ItemStack(item));
		for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
			mob.setItemSlot(slot, ItemStack.EMPTY); // models wear their own armour
		if (name.endsWith("Goblin")) set.accept(EquipmentSlot.MAINHAND, Items.WOODEN_SWORD);
		else if (name.endsWith("Goblin Raider")) set.accept(EquipmentSlot.MAINHAND, Items.STONE_AXE);
		else if (name.endsWith("Skeleton Warrior")) {
			set.accept(EquipmentSlot.MAINHAND, Items.IRON_SWORD);
			set.accept(EquipmentSlot.OFFHAND, Items.SHIELD);
		} else if (name.endsWith("Ghoul") || name.endsWith("Imp") || name.endsWith("Brood Spider") || name.endsWith("Spiderling"))
			set.accept(EquipmentSlot.MAINHAND, net.minecraft.world.item.Items.AIR);
		else if (name.endsWith("Orc Berserker")) set.accept(EquipmentSlot.MAINHAND, Items.DIAMOND_AXE);
		else if (name.endsWith("Hell Knight") || name.endsWith("Drake Knight")) set.accept(EquipmentSlot.MAINHAND, Items.NETHERITE_SWORD);
		else if (name.endsWith("Dragonkin")) set.accept(EquipmentSlot.MAINHAND, Items.DIAMOND_AXE);
		if (mob instanceof net.minecraft.world.entity.monster.AbstractSkeleton sk) sk.reassessWeaponGoal();
		double scale = name.endsWith("Spiderling") ? -0.45 : name.endsWith("Berserker") ? 0.25 : name.endsWith("Greater Imp") ? 0.35 : 0;
		if (scale != 0) Progress.set(mob, net.minecraft.world.entity.ai.attributes.Attributes.SCALE, Ascend.id("gate_size"), scale,
				net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE);
		if (mob.getVehicle() != null) { // no chicken jockeys in a dungeon
			Entity v = mob.getVehicle();
			mob.stopRiding();
			v.discard();
		}
	}

	/** Abyss Rift dungeons: the biome's own families, and a boss of that biome. */
	private static final MobDef[][] ABYSS_MOBS = {
			{new MobDef(ModEntities.CRYSTAL_GOLEM, "Crystal Golem"), new MobDef(ModEntities.PRISM_CRAWLER, "Prism Crawler"), new MobDef(ModEntities.PRISM_CRAWLER, "Prism Crawler")},
			{new MobDef(ModEntities.FROST_REVENANT, "Frost Revenant"), new MobDef(ModEntities.RIME_ARCHER, "Rime Archer")},
			{new MobDef(ModEntities.SPORELING, "Sporeling"), new MobDef(ModEntities.SPORELING, "Sporeling"), new MobDef(ModEntities.MYCONID_BRUTE, "Myconid Brute")},
			{new MobDef(ModEntities.VOID_WALKER, "Void Walker"), new MobDef(ModEntities.VOID_CASTER, "Void Caster")},
			{new MobDef(ModEntities.NEON_CRAWLER, "Neon Crawler"), new MobDef(ModEntities.NEON_LURKER, "Neon Lurker")}
	};
	private static final MobDef[] ABYSS_BOSS = {
			new MobDef(ModEntities.CRYSTAL_COLOSSUS, "Crystal Colossus"),
			new MobDef(ModEntities.AURORA_WRAITH, "Aurora Wraith"),
			new MobDef(ModEntities.MYCONID_BRUTE, "Myconid King"),
			new MobDef(ModEntities.VOID_KNIGHT, "Void Knight"),
			new MobDef(ModEntities.NEON_STALKER, "Neon Stalker")
	};

	private static final MobDef[] RANK_BOSS = {
			new MobDef(ModEntities.GOBLIN_CHIEF, "Goblin Chieftain"),
			new MobDef(ModEntities.SPIDER_QUEEN, "Spider Queen"),
			new MobDef(ModEntities.DEATH_KNIGHT, "Death Knight"),
			new MobDef(ModEntities.ORC_WARLORD, "Orc Warlord"),
			new MobDef(ModEntities.VASKAR, "Demon Lord Vaskar"),
			new MobDef(ModEntities.BEHEMOTH, "Ancient Behemoth Ignarok")
	};

	private static final BossEvent.BossBarColor[] BAR_COLOR = {
			BossEvent.BossBarColor.WHITE, BossEvent.BossBarColor.GREEN, BossEvent.BossBarColor.BLUE,
			BossEvent.BossBarColor.PURPLE, BossEvent.BossBarColor.RED, BossEvent.BossBarColor.YELLOW
	};

	/** Spawn a dungeon mob whose max health ends up at targetHp, whatever its vanilla health is. */
	private static Mob spawnWithHp(Instance inst, Room room, EntityType<? extends Mob> type, String name, Vec3 pos,
								   double targetHp, double dmgAdd, double scaleAdd) {
		Mob probe = type.create(inst.level);
		double base = probe == null ? 20 : probe.getMaxHealth();
		if (probe != null) probe.discard();
		return spawn(inst, room, type, name, pos, targetHp / base, dmgAdd, scaleAdd);
	}

	private static Mob spawn(Instance inst, Room room, EntityType<? extends Mob> type, String name, Vec3 pos,
							 double hpMult, double dmgAdd, double scaleAdd) {
		ServerLevel level = inst.level;
		Mob mob = type.create(level);
		if (mob == null) return null;
		mob.moveTo(pos.x, pos.y, pos.z, level.random.nextFloat() * 360f, 0);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
		if (hpMult != 1) Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("dungeon_hp"), Math.max(-0.5, hpMult - 1), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		if (dmgAdd > 0) Progress.set(mob, Attributes.ATTACK_DAMAGE, Ascend.id("dungeon_dmg"), dmgAdd, AttributeModifier.Operation.ADD_VALUE);
		if (scaleAdd > 0) Progress.set(mob, Attributes.SCALE, Ascend.id("dungeon_scale"), scaleAdd, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(mob, Attributes.FOLLOW_RANGE, Ascend.id("dungeon_range"), 24, AttributeModifier.Operation.ADD_VALUE);
		mob.setHealth(mob.getMaxHealth());
		mob.setPersistenceRequired();
		mob.addTag(MOB_TAG);
		mob.addTag("ascend_inst:" + inst.id);
		mob.setCustomName(Component.literal(name));
		mob.setCustomNameVisible(false); // 2.24: names only show when you look at the mob
		for (EquipmentSlot slot : EquipmentSlot.values()) mob.setDropChance(slot, 0f);
		level.addFreshEntity(mob);
		if (room != null) room.mobs.add(mob.getUUID());
		ServerPlayer nearest = nearestPlayer(inst, pos);
		if (nearest != null) mob.setTarget(nearest);
		return mob;
	}

	private static ServerPlayer nearestPlayer(Instance inst, Vec3 pos) {
		ServerPlayer best = null;
		double bestDist = Double.MAX_VALUE;
		for (ServerPlayer p : inst.level.players()) {
			if (!inst.players.contains(p.getUUID()) || p.isSpectator() || p.isCreative()) continue;
			double dist = p.position().distanceTo(pos);
			if (dist < bestDist) {
				bestDist = dist;
				best = p;
			}
		}
		return best;
	}

	private static Vec3 randomIn(Instance inst, Room r, int margin) {
		Vec3 pos = r.center();
		for (int tries = 0; tries < 12; tries++) {
			double x = r.minX + margin + inst.level.random.nextDouble() * (r.maxX - r.minX - margin * 2);
			double z = r.minZ + margin + inst.level.random.nextDouble() * (r.maxZ - r.minZ - margin * 2);
			BlockPos feet = BlockPos.containing(x, r.floor + 1, z);
			if (inst.level.getBlockState(feet).isAir() && inst.level.getBlockState(feet.above()).isAir()
					&& inst.level.getBlockState(feet.below()).isSolid()) return new Vec3(x, r.floor + 1, z); // open floor, not in a pool or a wall
			pos = r.center();
		}
		return pos;
	}

	private static void lockRoom(Instance inst, Room r, boolean closed) {
		if (r.westDoor != Integer.MIN_VALUE) DungeonBuilder.door(inst.level, r.westDoor, 0, r.floor, closed);
		if (r.eastDoor != Integer.MIN_VALUE) DungeonBuilder.door(inst.level, r.eastDoor, 0, r.floor, closed);
		for (DungeonBuilder.Door d : r.doors) DungeonBuilder.door(inst.level, d, closed);
	}

	private static void startRoom(Instance inst, Room r) {
		r.spawned = true;
		lockRoom(inst, r, true);
		Fx.sound(inst.level, r.center(), SoundEvents.IRON_DOOR_CLOSE, 1f, 0.6f);
		int rank = inst.rank;
		double red = inst.red ? 1.4 : 1.0;
		double hp = Formulas.GATE_MOB_HP[rank] * red * Formulas.tierHp(inst.tier);
		double dmg = Formulas.GATE_DMG_ADD[rank] * Formulas.tierDmg(inst.tier) + 2 * (inst.tier - 1);
		String prefix = inst.red ? "Frozen " : "";
		String stars = Formulas.stars(inst.tier);
		MobDef[] table = mobsOf(inst);

		if (r.boss) {
			MobDef b = bossOf(inst);
			Vec3 c = r.center();
			double bossScale = inst.abyssBiome == 2 ? 1.2 : inst.abyssBiome >= 0 ? 0.6 : rank >= 4 ? 1.5 : 1.0; // the Myconid King is a giant Brute
			Mob boss = spawnWithHp(inst, r, b.type(), prefix + b.name(), c.add(4, 0, 0), Formulas.GATE_BOSS_HP[rank] * red * Formulas.tierHp(inst.tier) * (inst.abyssBiome >= 0 ? 1.3 : 1), dmg + 3, bossScale);
			if (boss != null) {
				inst.boss = boss.getUUID();
				boss.addTag("ascend_boss"); // 2.27: boss-kill moment
				equipBoss(boss, rank);
				boss.setCustomName(Component.literal(prefix + b.name() + stars).withStyle(ChatFormatting.BOLD, ChatFormatting.RED));
				inst.bar = new ServerBossEvent(Component.literal(prefix + b.name() + stars), inst.red ? BossEvent.BossBarColor.RED : BAR_COLOR[rank], BossEvent.BossBarOverlay.NOTCHED_10);
				for (ServerPlayer p : inst.level.players()) if (inst.players.contains(p.getUUID())) inst.bar.addPlayer(p);
			}
			for (int i = 0; i < 2 + rank / 2; i++) {
				MobDef m = table[inst.level.random.nextInt(table.length)];
				spawnWithHp(inst, r, m.type(), prefix + m.name(), randomIn(inst, r, 3), hp, dmg, 0);
			}
			for (ServerPlayer p : inst.level.players()) {
				if (!inst.players.contains(p.getUUID())) continue;
				Progress.bigTitle(p, prefix + b.name(), "Dungeon Boss", inst.red ? Fx.RED : Formulas.RANK_COLOR[rank]);
			}
			Fx.sound(inst.level, c, SoundEvents.ENDER_DRAGON_GROWL, 1f, 0.8f);
		} else {
			int count = r.role == Role.CHAMPION ? 2 : Formulas.GATE_MOBS_PER_ROOM[rank] + (inst.red ? 2 : 0);
			if (r.height >= 10) count += 1; // big halls hold a few more
			for (int i = 0; i < count; i++) {
				MobDef m = table[inst.level.random.nextInt(table.length)];
				Mob mob = spawnWithHp(inst, r, m.type(), prefix + m.name(), randomIn(inst, r, 3), hp, dmg, 0);
				if (mob != null) outfit(mob, m.name());
			}
			if (r.champion) {
				MobDef m = table[inst.level.random.nextInt(table.length)];
				Mob ch = spawnWithHp(inst, r, m.type(), prefix + m.name() + " Champion", randomIn(inst, r, 3), hp * 4, dmg + 2, 0.35);
				if (ch != null) {
					outfit(ch, m.name());
					if (ch instanceof Zombie z) z.setBaby(false);
					ch.setCustomName(Component.literal(prefix + m.name() + " Champion").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
					ch.addEffect(new MobEffectInstance(MobEffects.GLOWING, -1, 0, false, false));
					Progress.set(ch, Attributes.KNOCKBACK_RESISTANCE, Ascend.id("champion_kb"), 0.6, AttributeModifier.Operation.ADD_VALUE);
					for (ServerPlayer p : inst.level.players())
						if (inst.players.contains(p.getUUID())) Fx.bar(p, "A Champion guards this room!", Fx.GOLD);
				}
			}
			Fx.particles(inst.level, ParticleTypes.LARGE_SMOKE, r.center(), 40, 4, 0.02);
		}
	}

	private static void equipBoss(Mob boss, int rank) {
		ItemStack weapon = switch (rank) {
			case 0 -> new ItemStack(Items.IRON_AXE);
			case 2 -> new ItemStack(Items.IRON_SWORD);
			case 3 -> new ItemStack(Items.DIAMOND_AXE);
			case 4 -> new ItemStack(Items.NETHERITE_SWORD);
			default -> ItemStack.EMPTY;
		};
		if (boss instanceof net.minecraft.world.entity.monster.Stray) weapon = new ItemStack(Items.BOW); // archer bosses keep their bow
		if (!weapon.isEmpty()) boss.setItemSlot(EquipmentSlot.MAINHAND, weapon);
		if (boss instanceof net.minecraft.world.entity.monster.AbstractSkeleton sk) sk.reassessWeaponGoal();
		// bosses have their own armoured models now, so no vanilla armour pieces (they would cover the model)
		Progress.set(boss, Attributes.ARMOR, Ascend.id("boss_armor"), 4 + rank * 2, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.KNOCKBACK_RESISTANCE, Ascend.id("boss_kb"), 0.8, AttributeModifier.Operation.ADD_VALUE);
	}

	private static void clearGate(Instance inst) {
		inst.cleared = true;
		Room bossRoom = inst.rooms.get(inst.rooms.size() - 1);
		lockRoom(inst, bossRoom, false);
		if (inst.bar != null) {
			inst.bar.removeAllPlayers();
			inst.bar = null;
		}
		Vec3 c = bossRoom.center();
		inst.exit = c.add(-5, 0, 0);

		// loot chests
		List<ResourceKey<LootTable>> loot = lootFor(inst.rank);
		List<ResourceKey<LootTable>> chests = new ArrayList<>(loot);
		if (inst.red) chests.add(loot.get(0));
		for (int i = 0; i < chests.size(); i++) {
			BlockPos pos = BlockPos.containing(c.x - 1 + i * 2, bossRoom.floor + 1, c.z + 4);
			inst.level.setBlock(pos, Chests.of(Chests.Style.GATE).defaultBlockState(), 3);
			if (inst.level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
				chest.setLootTable(chests.get(i), inst.level.random.nextLong());
			}
		}

		float infernalMult = inst.infernal ? 1.5f : 1f;
		int xp = (int) (Formulas.GATE_XP[inst.rank] * (inst.red ? 2 : 1) * Formulas.tierReward(inst.tier) * infernalMult);
		int gold = (int) (Formulas.GATE_GOLD[inst.rank] * (inst.red ? 2 : 1) * Formulas.tierReward(inst.tier) * infernalMult);
		String rank = Formulas.gateName(inst.rank, inst.tier);
		for (ServerPlayer p : inst.level.players()) {
			if (!inst.players.contains(p.getUUID())) continue;
			PlayerData d = Progress.data(p);
			d.gatesCleared++;
			d.bossKills++;
			HunterAssociation.onGateCleared(p, inst.rank);
			if (inst.red) d.redGatesCleared++;
			if (inst.rank == 5) d.gateBestTier = Math.max(d.gateBestTier, inst.tier);
			if (inst.rank == 5) d.sRankCleared = true; // 2.35 Final Quest
			Entity bossEntity = inst.boss == null ? null : inst.level.getEntity(inst.boss);
			if (bossEntity instanceof LivingEntity be) Gear.rollGearDrop(p, be, inst.rank >= 4 ? Gear.RIFTBORN : Gear.HUNTER, inst.rank >= 2 ? 0.15f : 0.06f);
			else if (inst.rank >= 2 && p.getRandom().nextFloat() < 0.15f) { // boss already gone: give it directly
				Gear.ClassWeapon w = Gear.weaponFor(d.job(), 1);
				if (w != null) give(p, new ItemStack(w));
			}
			Progress.giveGold(p, gold);
			int cores = Math.max(0, inst.rank - 2) * 2 + (inst.red ? 2 : 0) + (inst.tier - 1) * 2;
			int essence = (inst.rank >= 5 ? 1 : 0) + (inst.red && inst.rank >= 3 ? 1 : 0) + (inst.tier - 1) / 2;
			if (cores > 0) give(p, new ItemStack(Content.MONSTER_CORE, cores));
			if (essence > 0) give(p, new ItemStack(Content.AWAKENING_ESSENCE, essence));
			if (cores > 0 || essence > 0) Fx.chat(p, "[System] Boss materials: " + cores + " Monster Core(s)" + (essence > 0 ? ", " + essence + " Essence of Awakening" : ""), Fx.PURPLE);
			if (inst.abyssBiome >= 0) AbyssDungeons.reward(p, inst.abyssBiome, inst.rank);
			Progress.bigTitle(p, inst.abyssBiome >= 0 ? "RIFT CLEARED" : "GATE CLEARED", inst.abyssBiome >= 0
					? DungeonBuilder.ABYSS_THEMES[inst.abyssBiome].name() : rank + (inst.red ? " Red Gate" : " Gate"), Fx.GOLD);
			Fx.system(p, "[Dungeon Cleared]", "Rewards: " + xp + " XP, " + gold + " Gold. Loot chests have appeared. Walk into the portal to leave.", Fx.GOLD);
			Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
			Progress.giveXp(p, xp);
			Progress.checkTitles(p);
		}

		if (inst.abyssBiome >= 0) AbyssDungeons.closeRift(inst.gateId);
		// close the Gate in the overworld
		AscendWorld w = AscendWorld.get(inst.level.getServer());
		AscendWorld.Gate gate = w.gate(inst.gateId);
		if (gate != null) {
			w.gates.remove(gate);
			w.setDirty();
			Gates.leaveScar(inst.level.getServer().overworld(), gate);
		}
	}

	private static void give(ServerPlayer p, ItemStack stack) {
		if (!p.getInventory().add(stack)) p.drop(stack, false);
	}

	private static void bossAbilities(Instance inst, Mob boss, ServerPlayer target) {
		ServerLevel level = inst.level;
		inst.bossClock++;
		if (!inst.enraged && boss.getHealth() < boss.getMaxHealth() * 0.5f) {
			inst.enraged = true;
			Combat.give(boss, MobEffects.DAMAGE_BOOST, 20 * 600, 0);
			Combat.give(boss, MobEffects.MOVEMENT_SPEED, 20 * 600, 0);
			Anims.play(boss, Anim.ROAR);
			Fx.particles(level, ParticleTypes.FLAME, boss.position().add(0, 1, 0), 80, 1.2, 0.1);
			Fx.sound(level, boss.position(), SoundEvents.ENDER_DRAGON_GROWL, 1f, 1.2f);
			for (ServerPlayer p : level.players())
				if (inst.players.contains(p.getUUID())) Fx.system(p, "[Warning]", boss.getCustomName().getString() + " is enraged!", Fx.RED);
		}
		if (inst.bossClock % (inst.enraged ? 5 : 7) != 0) return; // called every 20 ticks
		int move = (inst.bossClock / 7) % 5; // slam, summon, leap, then the boss's two moves of its own
		if (move == 3 && signature(inst, boss, target)) return;
		if (move == 4 && signature2(inst, boss, target)) return;
		if (move >= 3) move = 0;
		if (move == 0) {
			// shockwave: the boss raises its arms (a tell you can react to), then smashes the ground
			Anims.play(boss, Anim.SLAM);
			Fx.telegraph(level, Fx.dust(0xFF5A3C, 1.4f), boss.position().add(0, 0.15, 0), 6, 13); // 2.26: glows until the hit lands
			Fx.later(13, () -> {
				if (!boss.isAlive()) return;
				Fx.ring(level, ParticleTypes.EXPLOSION, boss.position().add(0, 0.5, 0), 4, 16);
				Fx.ring(level, ParticleTypes.CLOUD, boss.position().add(0, 0.2, 0), 5.5, 40);
				Fx.sound(level, boss.position(), SoundEvents.GENERIC_EXPLODE, 0.8f, 0.8f);
				Fx.shake(level, boss.position(), 14, 1.2f);
				for (ServerPlayer p : level.players()) {
					if (!inst.players.contains(p.getUUID()) || p.distanceTo(boss) > 6) continue;
					Vec3 away = p.position().subtract(boss.position()).normalize();
					p.setDeltaMovement(away.x * 1.6, 0.6, away.z * 1.6);
					p.hurtMarked = true;
					p.hurt(boss.damageSources().mobAttack(boss), (float) ((4 + inst.rank * 3) * Formulas.tierDmg(inst.tier)));
					Fx.impact(p, Fx.IMPACT_RED, 0.6f);
				}
			});
		} else if (move == 1) {
			// summon minions
			Anims.play(boss, Anim.SUMMON);
			Room r = inst.rooms.get(inst.rooms.size() - 1);
			MobDef[] table = mobsOf(inst);
			Fx.sound(level, boss.position(), SoundEvents.EVOKER_PREPARE_SUMMON, 1f, 0.8f);
			for (int i = 0; i < 2; i++) {
				MobDef m = table[level.random.nextInt(table.length)];
				Vec3 pos = boss.position().add(level.random.nextDouble() * 4 - 2, 0, level.random.nextDouble() * 4 - 2);
				Fx.particles(level, ParticleTypes.SOUL, pos.add(0, 0.5, 0), 15, 0.3, 0.05);
				Mob minion = spawnWithHp(inst, r, m.type(), (inst.red ? "Frozen " : "") + m.name(), pos, Formulas.GATE_MOB_HP[inst.rank] * Formulas.tierHp(inst.tier), Formulas.GATE_DMG_ADD[inst.rank] * Formulas.tierDmg(inst.tier), 0);
				if (minion != null) outfit(minion, m.name());
			}
		} else if (target != null) {
			// leap at the player
			Anims.play(boss, Anim.LEAP);
			Fx.trail(level, boss, 0xFF7A50, 10, 2);
			Vec3 to = target.position().subtract(boss.position());
			boss.setDeltaMovement(to.x * 0.18, 0.7, to.z * 0.18);
			Fx.particles(level, ParticleTypes.CLOUD, boss.position(), 20, 0.6, 0.05);
			Fx.sound(level, boss.position(), SoundEvents.RAVAGER_ROAR, 0.8f, 1.1f);
		}
	}

	/** Players of this instance within r of a point. */
	private static List<ServerPlayer> playersNear(Instance inst, Vec3 at, double r) {
		List<ServerPlayer> list = new ArrayList<>();
		for (ServerPlayer p : inst.level.players())
			if (inst.players.contains(p.getUUID()) && p.isAlive() && !p.isSpectator() && p.position().distanceTo(at) <= r) list.add(p);
		return list;
	}

	/** Each boss's own move. Returns false if this boss has none (it then does a normal move). */
	private static boolean signature(Instance inst, Mob boss, ServerPlayer target) {
		ServerLevel level = inst.level;
		float dmg = (float) ((5 + inst.rank * 3) * Formulas.tierDmg(inst.tier));
		java.util.Set<UUID> hit = new HashSet<>();
		if (boss instanceof com.ascend.entity.GoblinChiefEntity) { // Whirlwind Club
			Anims.play(boss, Anim.WHIRL);
			Fx.sound(level, boss.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.5f, 0.6f);
			for (int t = 4; t <= 26; t += 3) {
				Fx.later(t, () -> {
					if (!boss.isAlive()) return;
					Fx.ring(level, ParticleTypes.SWEEP_ATTACK, boss.position().add(0, 1, 0), 3.2, 8);
					for (ServerPlayer p : playersNear(inst, boss.position(), 4)) {
						p.hurt(boss.damageSources().mobAttack(boss), dmg * 0.4f);
						Vec3 away = p.position().subtract(boss.position()).normalize();
						p.setDeltaMovement(away.x * 0.9, 0.35, away.z * 0.9);
						p.hurtMarked = true;
					}
				});
			}
			return true;
		}
		if (boss instanceof com.ascend.entity.SpiderQueenEntity) { // Web Storm: webs land on everyone, then venom
			Anims.play(boss, Anim.REAR);
			Fx.sound(level, boss.position(), SoundEvents.SPIDER_AMBIENT, 2f, 0.5f);
			Fx.later(9, () -> {
				if (!boss.isAlive()) return;
				for (ServerPlayer p : playersNear(inst, boss.position(), 14)) {
					BlockPos at = p.blockPosition();
					List<BlockPos> webs = new ArrayList<>();
					for (BlockPos w : new BlockPos[]{at, at.above(), at.north(), at.south(), at.east(), at.west()})
						if (level.getBlockState(w).isAir()) {
							level.setBlock(w, Blocks.COBWEB.defaultBlockState(), 3);
							webs.add(w);
						}
					Combat.give(p, MobEffects.POISON, 100, 1);
					Fx.particles(level, ParticleTypes.ITEM_SLIME, p.position().add(0, 1, 0), 20, 0.6, 0.1);
					Fx.later(100, () -> {
						for (BlockPos w : webs) if (level.getBlockState(w).is(Blocks.COBWEB)) level.setBlock(w, Blocks.AIR.defaultBlockState(), 3);
					});
				}
			});
			return true;
		}
		if (boss instanceof com.ascend.entity.DeathKnightEntity) { // Soul Harvest: drains everyone close, healing himself
			Anims.play(boss, Anim.CAST);
			Fx.sound(level, boss.position(), SoundEvents.SOUL_ESCAPE.value(), 2f, 0.6f);
			Fx.ring(level, ParticleTypes.SOUL_FIRE_FLAME, boss.position().add(0, 0.2, 0), 7, 60);
			for (int k = 1; k <= 4; k++) {
				Fx.later(k * 8, () -> {
					if (!boss.isAlive()) return;
					for (ServerPlayer p : playersNear(inst, boss.position(), 7)) {
						Fx.line(level, ParticleTypes.SOUL, p.position().add(0, 1, 0), boss.position().add(0, 1.5, 0), 0.6);
						p.hurt(boss.damageSources().magic(), dmg * 0.35f);
						boss.heal(dmg * 0.3f);
					}
				});
			}
			return true;
		}
		if (boss instanceof com.ascend.entity.BehemothEntity) { // Molten Charge
			if (target == null) return false;
			boolean beast = true;
			Anims.play(boss, Anim.CHARGE);
			Vec3 dir = target.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
			Fx.sound(level, boss.position(), beast ? SoundEvents.RAVAGER_ROAR : SoundEvents.WITHER_SHOOT, 1.5f, beast ? 0.7f : 0.6f);
			for (int t = 5; t <= 19; t += 2) {
				Fx.later(t, () -> {
					if (!boss.isAlive()) return;
					boss.setDeltaMovement(dir.x * (beast ? 0.85 : 1.1), boss.getDeltaMovement().y, dir.z * (beast ? 0.85 : 1.1));
					boss.hurtMarked = true;
					Fx.particles(level, beast ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME, boss.position().add(0, 0.6, 0), 12, 0.6, 0.02);
					for (ServerPlayer p : playersNear(inst, boss.position(), beast ? 3.2 : 2.4)) {
						if (!hit.add(p.getUUID())) continue;
						p.hurt(boss.damageSources().mobAttack(boss), dmg * 1.2f);
						p.setDeltaMovement(dir.x * 1.8, 0.7, dir.z * 1.8);
						p.hurtMarked = true;
						if (beast) p.igniteForSeconds(4f);
						Fx.impact(p, Fx.IMPACT_RED, 0.7f);
						Fx.shake(level, p.position(), 6, 1.2f);
					}
				});
			}
			return true;
		}
		if (boss instanceof com.ascend.entity.OrcWarlordEntity) { // Earthsplitter: a line of eruptions in front of him
			Anims.play(boss, Anim.CHOP);
			Vec3 dir = boss.getLookAngle().multiply(1, 0, 1).normalize();
			Vec3 from = boss.position();
			Fx.later(15, () -> {
				if (!boss.isAlive()) return;
				Fx.sound(level, from, SoundEvents.GENERIC_EXPLODE, 1f, 0.6f);
				Fx.shake(level, from, 16, 1.5f);
			});
			for (int i = 1; i <= 10; i++) {
				final int step = i;
				Fx.later(15 + i, () -> {
					Vec3 at = from.add(dir.scale(step * 1.2));
					Fx.particles(level, ParticleTypes.EXPLOSION, at.add(0, 0.3, 0), 1, 0, 0);
					Fx.particles(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, at.add(0, 0.3, 0), 3, 0.3, 0.05);
					for (ServerPlayer p : playersNear(inst, at, 1.8)) {
						if (!hit.add(p.getUUID())) continue;
						p.hurt(boss.damageSources().mobAttack(boss), dmg * 1.3f);
						p.setDeltaMovement(p.getDeltaMovement().add(0, 1.0, 0));
						p.hurtMarked = true;
						Fx.impact(p, Fx.IMPACT_RED, 0.7f);
					}
				});
			}
			return true;
		}
		if (boss instanceof com.ascend.entity.VaskarEntity) { // Hellfire Dive
			if (target == null) return false;
			Anims.play(boss, Anim.DIVE);
			Fx.sound(level, boss.position(), SoundEvents.ENDER_DRAGON_FLAP, 2f, 0.7f);
			Fx.later(2, () -> {
				boss.setDeltaMovement(0, 1.1, 0);
				boss.hurtMarked = true;
			});
			Fx.later(14, () -> {
				if (!boss.isAlive() || !target.isAlive()) return;
				Vec3 to = target.position().subtract(boss.position());
				boss.setDeltaMovement(to.x * 0.25, -1.4, to.z * 0.25);
				boss.hurtMarked = true;
				Fx.trail(level, boss, 0xFF5A1E, 8, 1);
			});
			Fx.later(21, () -> {
				if (!boss.isAlive()) return;
				Fx.ring(level, ParticleTypes.FLAME, boss.position().add(0, 0.2, 0), 5, 50);
				Fx.particles(level, ParticleTypes.EXPLOSION_EMITTER, boss.position().add(0, 0.5, 0), 1, 0, 0);
				Fx.sound(level, boss.position(), SoundEvents.GENERIC_EXPLODE, 1.2f, 0.7f);
				for (ServerPlayer p : playersNear(inst, boss.position(), 5.5)) {
					p.hurt(boss.damageSources().mobAttack(boss), dmg * 1.4f);
					p.igniteForSeconds(5f);
					Vec3 away = p.position().subtract(boss.position()).normalize();
					p.setDeltaMovement(away.x * 1.4, 0.6, away.z * 1.4);
					p.hurtMarked = true;
					Fx.impact(p, Fx.IMPACT_RED, 0.8f);
				}
			});
			return true;
		}
		return false;
	}

	/** Each Gate boss's second move of its own (2.19). */
	private static boolean signature2(Instance inst, Mob boss, ServerPlayer target) {
		ServerLevel level = inst.level;
		float dmg = (float) ((5 + inst.rank * 3) * Formulas.tierDmg(inst.tier));
		if (boss instanceof com.ascend.entity.GoblinChiefEntity) { // Bomb Toss: three fizzing bombs, then boom
			Anims.play(boss, Anim.CHOP);
			for (ServerPlayer p : playersNear(inst, boss.position(), 16)) {
				for (int i = 0; i < 2; i++) {
					Vec3 at = p.position().add(level.random.nextGaussian() * 1.5, 0, level.random.nextGaussian() * 1.5);
					Fx.telegraph(level, Fx.dust(0xFF8A30, 1.2f), at.add(0, 0.1, 0), 1.8, 32); // 2.26: glows until the hit lands
					for (int k = 0; k < 5; k++) Fx.later(k * 6, () -> level.sendParticles(ParticleTypes.SMOKE, at.x, at.y + 0.3, at.z, 3, 0.1, 0.1, 0.1, 0.01));
					Fx.later(32, () -> {
						Fx.particles(level, ParticleTypes.EXPLOSION, at.add(0, 0.5, 0), 2, 0.3, 0);
						Fx.sound(level, at, SoundEvents.GENERIC_EXPLODE, 0.8f, 1.2f);
						for (ServerPlayer q : playersNear(inst, at, 2.2)) q.hurt(boss.damageSources().explosion(boss, boss), dmg * 0.9f);
					});
				}
			}
			return true;
		}
		if (boss instanceof com.ascend.entity.SpiderQueenEntity) { // Brood Burst: egg sacs land around you and hatch
			Anims.play(boss, Anim.REAR);
			Room r = inst.rooms.get(inst.rooms.size() - 1);
			for (ServerPlayer p : playersNear(inst, boss.position(), 16)) {
				Vec3 at = p.position().add(level.random.nextGaussian() * 2, 0, level.random.nextGaussian() * 2);
				Fx.particles(level, ParticleTypes.ITEM_SLIME, at.add(0, 0.3, 0), 20, 0.4, 0.05);
				Fx.later(40, () -> {
					if (!boss.isAlive()) return;
					for (int i = 0; i < 2; i++)
						spawnWithHp(inst, r, ModEntities.BROOD_SPIDER, "Spiderling", at, Formulas.GATE_MOB_HP[inst.rank] * 0.5 * Formulas.tierHp(inst.tier),
								Formulas.GATE_DMG_ADD[inst.rank] * 0.6 * Formulas.tierDmg(inst.tier), 0);
					Fx.sound(level, at, SoundEvents.TURTLE_EGG_HATCH, 1.5f, 0.8f);
				});
			}
			return true;
		}
		if (boss instanceof com.ascend.entity.DeathKnightEntity) { // Grave Rise: rings of soul spikes spread outward
			Anims.play(boss, Anim.SLAM);
			Vec3 c = boss.position();
			for (int ring = 1; ring <= 4; ring++) {
				final double rr = ring * 2.2;
				Fx.later(13 + ring * 6, () -> {
					Fx.ring(level, ParticleTypes.SOUL_FIRE_FLAME, c.add(0, 0.3, 0), rr, (int) (rr * 9));
					Fx.sound(level, c, SoundEvents.SKELETON_HURT, 1f, 0.5f);
					for (ServerPlayer p : playersNear(inst, c, rr + 0.8))
						if (p.position().distanceTo(c) > rr - 1.4) {
							p.hurt(boss.damageSources().mobAttack(boss), dmg * 0.9f);
							p.setDeltaMovement(p.getDeltaMovement().add(0, 0.7, 0));
							p.hurtMarked = true;
						}
				});
			}
			return true;
		}
		if (boss instanceof com.ascend.entity.OrcWarlordEntity) { // War Cry: a shout that blasts you back, and he hardens
			Anims.play(boss, Anim.ROAR);
			Fx.sound(level, boss.position(), SoundEvents.RAVAGER_ROAR, 2f, 0.6f);
			Combat.give(boss, MobEffects.DAMAGE_RESISTANCE, 100, 1);
			Vec3 look = boss.getLookAngle().multiply(1, 0, 1).normalize();
			Fx.later(8, () -> {
				for (int i = 1; i <= 6; i++) Fx.ring(level, ParticleTypes.CLOUD, boss.position().add(look.scale(i * 1.2)).add(0, 1, 0), 0.6 + i * 0.3, 10);
				for (ServerPlayer p : playersNear(inst, boss.position(), 9)) {
					Vec3 to = p.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
					if (to.dot(look) < 0.3) continue;
					p.hurt(boss.damageSources().mobAttack(boss), dmg * 0.8f);
					p.setDeltaMovement(to.x * 2.0, 0.6, to.z * 2.0);
					p.hurtMarked = true;
					Combat.give(p, MobEffects.WEAKNESS, 80, 0);
				}
			});
			return true;
		}
		if (boss instanceof com.ascend.entity.VaskarEntity) { // Flame Breath: a sweeping cone of fire
			Anims.play(boss, Anim.ROAR);
			Fx.sound(level, boss.position(), SoundEvents.ENDER_DRAGON_SHOOT, 1.5f, 0.7f);
			for (int k = 0; k < 10; k++) {
				final int kk = k;
				Fx.later(6 + k * 3, () -> {
					if (!boss.isAlive()) return;
					double yaw = Math.toRadians(boss.getYRot()) + Math.toRadians(-50 + kk * 11);
					Vec3 dir = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
					Vec3 eye = boss.getEyePosition();
					for (int i = 0; i < 10; i++) level.sendParticles(ParticleTypes.FLAME, eye.x, eye.y - 0.3, eye.z, 0, dir.x + level.random.nextGaussian() * 0.08, -0.08, dir.z + level.random.nextGaussian() * 0.08, 0.5);
					for (ServerPlayer p : playersNear(inst, boss.position(), 8)) {
						Vec3 to = p.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
						if (to.dot(dir) > 0.85) {
							p.hurt(boss.damageSources().inFire(), dmg * 0.35f);
							p.igniteForSeconds(4f);
						}
					}
				});
			}
			return true;
		}
		if (boss instanceof com.ascend.entity.BehemothEntity) { // Magma Quake: rings of erupting rock, keep moving
			Anims.play(boss, Anim.SLAM);
			Vec3 c = boss.position();
			Fx.shake(level, c, 24, 1.6f);
			for (int ring = 1; ring <= 4; ring++) {
				final double rr = ring * 2.5;
				Fx.later(13 + ring * 7, () -> {
					Fx.ring(level, ParticleTypes.LAVA, c.add(0, 0.3, 0), rr, (int) (rr * 6));
					Fx.ring(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, c.add(0, 0.3, 0), rr, (int) (rr * 4));
					Fx.sound(level, c, SoundEvents.GENERIC_EXPLODE, 0.7f, 0.5f);
					for (ServerPlayer p : playersNear(inst, c, rr + 0.9))
						if (p.position().distanceTo(c) > rr - 1.5 && p.onGround()) {
							p.hurt(boss.damageSources().mobAttack(boss), dmg);
							p.igniteForSeconds(3f);
							p.setDeltaMovement(p.getDeltaMovement().add(0, 0.8, 0));
							p.hurtMarked = true;
						}
				});
			}
			return true;
		}
		return false;
	}

	// ================================================================ Job Change trial

	public static void startTrial(ServerPlayer p, Job job) {
		PlayerData d = Progress.data(p);
		if (d.level < Formulas.JOB_CHANGE_LEVEL || job == Job.NONE) return;
		if (d.job() != Job.NONE) {
			Fx.system(p, "[System]", "You already have a class. Use /ascend job reset to change it.", Fx.RED);
			return;
		}
		if (isInside(p)) {
			Fx.system(p, "[System]", "Finish what you are doing first.", Fx.RED);
			return;
		}
		ServerLevel level = dungeonLevel(p.server);
		if (level == null) return;

		Instance inst = new Instance();
		inst.id = newId(p.server);
		inst.kind = Kind.TRIAL;
		inst.level = level;
		inst.trialJob = job;
		int ox = inst.id * 1024;
		Room arena = new Room();
		arena.minX = ox;
		arena.maxX = ox + 26;
		arena.minZ = -13;
		arena.maxZ = 13;
		arena.spawned = true;
		DungeonBuilder.room(level, DungeonBuilder.TRIAL, arena.minX, arena.minZ, 27, 27, FLOOR, 10, true);
		inst.rooms.add(arena);
		inst.start = new Vec3(ox + 4.5, FLOOR + 1, 0.5);
		inst.timer = 100; // first wave after 5 s
		INSTANCES.put(inst.id, inst);
		join(p, inst);
		Fx.system(p, "[Job Change Quest] " + job.displayName, "Defeat 3 waves of the Temple's guardians.", Fx.PURPLE);
		Fx.later(40, () -> Fx.system(p, "[System Blessing]", "The System lends you strength for this trial. Your gear doesn't matter here.", Fx.GOLD));
		Progress.bigTitle(p, "Job Change Trial", job.displayName, job.color);
	}

	private static void tickTrial(Instance inst) {
		Room arena = inst.rooms.get(0);
		// System Blessing: the trial tests you, not your inventory (strength, protection, healing while inside)
		for (ServerPlayer p : inst.level.players()) {
			if (!inst.players.contains(p.getUUID())) continue;
			bless(p, MobEffects.DAMAGE_BOOST, 1);
			bless(p, MobEffects.DAMAGE_RESISTANCE, 1);
			bless(p, MobEffects.REGENERATION, 0);
		}
		arena.mobs.removeIf(id -> !(inst.level.getEntity(id) instanceof LivingEntity e) || !e.isAlive());
		if (inst.timer > 0) {
			inst.timer -= 5;
			if (inst.timer <= 0) spawnTrialWave(inst, arena);
			return;
		}
		if (!arena.mobs.isEmpty() || inst.cleared) return;
		if (inst.wave < 3) {
			inst.timer = 80;
			for (ServerPlayer p : inst.level.players()) {
				if (!inst.players.contains(p.getUUID())) continue;
				p.setHealth(p.getMaxHealth());
				p.getFoodData().eat(20, 1f);
			}
			message(inst, "[Trial]", "Wave " + inst.wave + " cleared. Health restored. Next wave incoming...", Fx.PURPLE);
		} else {
			completeTrial(inst);
		}
	}

	/** Keep a trial buff topped up (long duration so Regeneration can actually tick). */
	private static void bless(ServerPlayer p, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int amp) {
		MobEffectInstance cur = p.getEffect(effect);
		if (cur == null || cur.getAmplifier() < amp || (cur.getDuration() >= 0 && cur.getDuration() < 100))
			p.addEffect(new MobEffectInstance(effect, 400, amp, true, true));
	}

	private static Mob squire(Instance inst, Room arena) {
		Mob m = spawn(inst, arena, EntityType.ZOMBIE, "Trial Squire", randomIn(inst, arena, 5), 1.0, 0, 0);
		if (m != null) {
			if (m instanceof Zombie z) z.setBaby(false);
			for (EquipmentSlot slot : EquipmentSlot.values()) m.setItemSlot(slot, ItemStack.EMPTY);
			m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WOODEN_SWORD));
		}
		return m;
	}

	private static void spawnTrialWave(Instance inst, Room arena) {
		inst.wave++;
		message(inst, "[Trial] Wave " + inst.wave + "/3", inst.wave == 3 ? "The Knight of Trials has appeared!" : "Defeat the guardians.", Fx.PURPLE);
		switch (inst.wave) {
			case 1 -> { // three squires with wooden swords
				for (int i = 0; i < 3; i++) squire(inst, arena);
			}
			case 2 -> { // two archers and two squires (no Vindicators: their axes hit far too hard at Lv 10)
				for (int i = 0; i < 2; i++) {
					Mob a = spawn(inst, arena, EntityType.SKELETON, "Trial Archer", randomIn(inst, arena, 5), 1.0, 0, 0);
					if (a != null) a.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
				}
				for (int i = 0; i < 2; i++) squire(inst, arena);
			}
			default -> {
				Mob boss = spawnWithHp(inst, arena, EntityType.ZOMBIE, "Knight of Trials", arena.center().add(6, 0, 0), 80, 0, 0.5);
				if (boss != null) {
					if (boss instanceof Zombie z) z.setBaby(false);
					if (boss.getVehicle() != null) {
						Entity v = boss.getVehicle();
						boss.stopRiding();
						v.discard();
					}
					for (EquipmentSlot slot : EquipmentSlot.values()) boss.setItemSlot(slot, ItemStack.EMPTY);
					boss.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
					boss.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
					boss.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
					Progress.set(boss, Attributes.KNOCKBACK_RESISTANCE, Ascend.id("boss_kb"), 0.4, AttributeModifier.Operation.ADD_VALUE);
					boss.setCustomName(Component.literal("Knight of Trials").withStyle(ChatFormatting.BOLD, ChatFormatting.GOLD));
					inst.boss = boss.getUUID();
					boss.addTag("ascend_boss");
					inst.bar = new ServerBossEvent(Component.literal("Knight of Trials"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
					for (ServerPlayer p : inst.level.players()) if (inst.players.contains(p.getUUID())) inst.bar.addPlayer(p);
					Fx.sound(inst.level, boss.position(), SoundEvents.WITHER_SPAWN, 0.6f, 1.2f);
				}
			}
		}
	}

	private static void completeTrial(Instance inst) {
		inst.cleared = true;
		if (inst.bar != null) {
			inst.bar.removeAllPlayers();
			inst.bar = null;
		}
		Job job = inst.trialJob;
		for (ServerPlayer p : inst.level.players()) {
			if (!inst.players.contains(p.getUUID())) continue;
			PlayerData d = Progress.data(p);
			d.jobId = job.id;
			d.cooldown = new int[Formulas.SLOTS];
			Progress.applyStats(p);
			Progress.bigTitle(p, job.displayName, "Job Change Complete", job.color);
			Fx.system(p, "[Job Change Complete]", "You are now a " + job.displayName + ". " + job.passive + ".", job.color);
			Fx.system(p, "[New Skill Acquired]", job.skillNames[0] + " (Z key).", Fx.GREEN);
			if (d.level >= Formulas.SKILL_B_LEVEL) Fx.system(p, "[New Skill Acquired]", job.skillNames[1] + " (X key).", Fx.GREEN);
			if (d.level >= Formulas.ULTIMATE_LEVEL) Fx.system(p, "[Ultimate Unlocked]", job.skillNames[2] + " (C key).", Fx.GOLD);
			Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
			Fx.particles(inst.level, ParticleTypes.TOTEM_OF_UNDYING, p.position().add(0, 1, 0), 80, 0.8, 0.5);
			Progress.giveXp(p, 100);
			Progress.sync(p);
			Fx.later(100, () -> {
				if (isInside(p)) sendHome(p);
			});
		}
	}

	// ================================================================ Penalty Zone

	public static void startPenalty(ServerPlayer p) {
		if (!p.isAlive() || isInside(p)) return;
		ServerLevel level = dungeonLevel(p.server);
		if (level == null) return;
		Instance inst = new Instance();
		inst.id = newId(p.server);
		inst.kind = Kind.PENALTY;
		inst.level = level;
		int ox = inst.id * 1024;
		Room arena = new Room();
		arena.minX = ox;
		arena.maxX = ox + 22;
		arena.minZ = -11;
		arena.maxZ = 11;
		arena.spawned = true;
		DungeonBuilder.room(level, DungeonBuilder.PENALTY, arena.minX, arena.minZ, 23, 23, FLOOR, 8, false);
		inst.rooms.add(arena);
		inst.start = arena.center();
		inst.timer = 1800; // 90 s
		inst.bar = new ServerBossEvent(Component.literal("Penalty Zone: survive"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
		INSTANCES.put(inst.id, inst);
		join(p, inst);
		Progress.bigTitle(p, "PENALTY ZONE", "Survive for 90 seconds", Fx.RED);
		Fx.sound(p, SoundEvents.WITHER_SPAWN, 0.6f, 0.6f);
	}

	private static void tickPenalty(Instance inst) {
		Room arena = inst.rooms.get(0);
		arena.mobs.removeIf(id -> !(inst.level.getEntity(id) instanceof LivingEntity e) || !e.isAlive());
		inst.timer -= 5;
		if (inst.bar != null) {
			inst.bar.setProgress(Math.max(0, inst.timer / 1800f));
			inst.bar.setName(Component.literal("Penalty Zone: survive " + (inst.timer / 20) + "s"));
		}
		if (inst.timer <= 0) {
			inst.cleared = true;
			for (UUID id : arena.mobs) {
				Entity e = inst.level.getEntity(id);
				if (e != null) e.discard();
			}
			if (inst.bar != null) {
				inst.bar.removeAllPlayers();
				inst.bar = null;
			}
			for (ServerPlayer p : inst.level.players()) {
				if (!inst.players.contains(p.getUUID())) continue;
				PlayerData d = Progress.data(p);
				d.penaltiesSurvived++;
				Fx.system(p, "[Penalty Quest Complete]", "You survived the Penalty Zone.", Fx.GOLD);
				Progress.giveXp(p, 200);
				Progress.checkTitles(p);
				Fx.later(40, () -> {
					if (isInside(p)) sendHome(p);
				});
			}
			return;
		}
		if (inst.timer % 30 == 0 && arena.mobs.size() < 20) {
			int level = 1;
			for (ServerPlayer p : inst.level.players()) if (inst.players.contains(p.getUUID())) level = Math.max(level, Progress.data(p).level);
			double hp = 1 + level / 20.0, dmg = level / 10.0;
			for (int i = 0; i < 3; i++) {
				boolean scorpion = inst.level.random.nextInt(3) == 0;
				spawn(inst, arena, scorpion ? EntityType.CAVE_SPIDER : EntityType.SILVERFISH,
						scorpion ? "Desert Scorpion" : "Giant Centipede", randomIn(inst, arena, 2), hp, dmg, scorpion ? 0.3 : 0.6);
			}
		}
	}

	// ================================================================ ticking

	public static void onDeath(LivingEntity dead) {
		if (!dead.getTags().contains(MOB_TAG)) return;
		for (Instance inst : INSTANCES.values()) {
			for (Room r : inst.rooms) r.mobs.remove(dead.getUUID());
			if (dead.getUUID().equals(inst.boss)) inst.boss = null;
		}
	}

	private static void message(Instance inst, String title, String body, int color) {
		for (ServerPlayer p : inst.level.players()) if (inst.players.contains(p.getUUID())) Fx.system(p, title, body, color);
	}

	private static final DustParticleOptions EXIT_DUST = new DustParticleOptions(new Vector3f(0.3f, 0.8f, 1f), 1.5f);

	public static void tick(MinecraftServer server, long tick) {
		if (INSTANCES.isEmpty()) return;
		Iterator<Instance> it = INSTANCES.values().iterator();
		while (it.hasNext()) {
			Instance inst = it.next();

			// keep the player list honest
			inst.players.removeIf(id -> {
				ServerPlayer p = server.getPlayerList().getPlayer(id);
				return p == null || p.level() != inst.level;
			});
			if (inst.players.isEmpty()) {
				inst.emptyTicks++;
				boolean gateOpen = inst.kind == Kind.GATE && !inst.cleared && (AscendWorld.get(server).gate(inst.gateId) != null || AbyssDungeons.isOpen(inst.gateId));
				if (!gateOpen && inst.emptyTicks > 200) {
					if (inst.bar != null) inst.bar.removeAllPlayers();
					it.remove();
				}
				continue;
			}
			inst.emptyTicks = 0;

			// portals (every tick for smooth particles)
			if (inst.entryExit && tick % 2 == 0) portal(inst.level, inst.start.add(-3, 0, 0), EXIT_DUST);
			if (inst.exit != null && tick % 2 == 0) portal(inst.level, inst.exit, EXIT_DUST);
			if (tick % 10 == 0) {
				if (inst.entryExit) Rifts.ensure(inst.level, "inst:" + inst.id + ":in", inst.start.add(-3, 0, 0), 0xFF4CCBFF, 0.62f);
				if (inst.exit != null) Rifts.ensure(inst.level, "inst:" + inst.id + ":out", inst.exit, 0xFF4CCBFF, 0.62f);
			}
			if (tick % 5 != 0) continue;

			for (ServerPlayer p : new ArrayList<>(inst.level.players())) { // copy: sendHome moves players out of this level
				if (!inst.players.contains(p.getUUID())) continue;
				if (inst.entryExit && p.position().distanceTo(inst.start.add(-3, 0, 0)) < 1.2) {
					sendHome(p);
					continue;
				}
				if (inst.exit != null && p.position().distanceTo(inst.exit) < 1.4) {
					sendHome(p);
					continue;
				}
				if (inst.kind == Kind.GATE && !inst.cleared) {
					for (Room r : inst.rooms) {
						if (!r.spawned && r.contains(p.position())) startRoom(inst, r);
					}
				}
			}
			if (inst.players.isEmpty()) continue;

			switch (inst.kind) {
				case GATE -> tickGate(inst, tick);
				case TRIAL -> tickTrial(inst);
				case PENALTY -> tickPenalty(inst);
			}
			if (inst.bar != null && inst.boss != null && inst.level.getEntity(inst.boss) instanceof LivingEntity b) {
				inst.bar.setProgress(Math.max(0, b.getHealth() / b.getMaxHealth()));
			}
		}
	}

	private static void tickGate(Instance inst, long tick) {
		if (tick % 5 == 0) {
			checkMimics(inst);
			checkShrines(inst);
		}
		if (inst.cleared) return;
		int clearedRooms = 0;
		for (Room r : inst.rooms) {
			if (!r.cleared && !r.traps.isEmpty()) {
				List<ServerPlayer> inside = new ArrayList<>();
				for (ServerPlayer p : inst.level.players())
					if (inst.players.contains(p.getUUID()) && !p.isSpectator() && !p.isCreative() && r.contains(p.position())) inside.add(p);
				if (!inside.isEmpty()) Traps.tick(inst.level, r.traps, inside, inst.rank, tick);
			}
			if (r.spawned && !r.cleared) {
				r.mobs.removeIf(id -> !(inst.level.getEntity(id) instanceof LivingEntity e) || !e.isAlive());
				if (r.mobs.isEmpty() && (!r.boss || inst.boss == null)) {
					r.cleared = true;
					if (r.boss) {
						clearGate(inst);
						return;
					}
					lockRoom(inst, r, false);
					Fx.sound(inst.level, r.center(), SoundEvents.IRON_DOOR_OPEN, 1f, 0.8f);
					if (opensTreasure(inst, r)) {
						Fx.sound(inst.level, r.center(), SoundEvents.CHEST_LOCKED, 1f, 0.6f);
						Fx.sound(inst.level, r.center(), SoundEvents.PLAYER_LEVELUP, 0.6f, 1.6f);
						for (ServerPlayer p : inst.level.players())
							if (inst.players.contains(p.getUUID())) Fx.system(p, "[Hidden Vault]", "A sealed door has opened: a treasure room lies beyond.", Fx.GOLD);
					}
					if (r.role == Role.CHAMPION) {
						BlockPos chestPos = BlockPos.containing(r.center());
						inst.level.setBlock(chestPos, Chests.of(Chests.Style.GATE).defaultBlockState(), 3);
						if (inst.level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
							List<ResourceKey<LootTable>> l = lootFor(inst.rank);
							chest.setLootTable(l.get(l.size() - 1), inst.level.random.nextLong());
						}
						Fx.particles(inst.level, ParticleTypes.TOTEM_OF_UNDYING, r.center().add(0, 1, 0), 40, 0.6, 0.3);
					}
				}
			}
			if (r.cleared) clearedRooms++;
		}
		if (tick % 20 == 0 && inst.boss != null && inst.level.getEntity(inst.boss) instanceof Mob boss && boss.isAlive()) {
			bossAbilities(inst, boss, nearestPlayer(inst, boss.position()));
		}
		inst.timer = clearedRooms;
	}

	/** Does one of this room's doors lead to a treasure room? (Those doors start sealed.) */
	private static boolean opensTreasure(Instance inst, Room r) {
		for (Room o : inst.rooms) {
			if (o.role != Role.TREASURE) continue;
			for (DungeonBuilder.Door d : o.doors) {
				for (DungeonBuilder.Door mine : r.doors) {
					boolean facing = d.wallX == mine.wallX && (d.wallX ? d.z == mine.z : d.x == mine.x)
							&& Math.abs(d.wallX ? d.x - mine.x : d.z - mine.z) <= CELL;
					if (facing) return true;
				}
			}
		}
		return false;
	}

	/** Shrine rooms bless whoever walks in first. */
	private static void checkShrines(Instance inst) {
		for (Room r : inst.rooms) {
			if (r.role != Role.SHRINE || r.shrineUsed) continue;
			for (ServerPlayer p : inst.level.players()) {
				if (!inst.players.contains(p.getUUID()) || !r.contains(p.position())) continue;
				r.shrineUsed = true;
				for (ServerPlayer q : inst.level.players()) {
					if (!inst.players.contains(q.getUUID())) continue;
					Combat.give(q, MobEffects.DAMAGE_BOOST, 20 * 180, 0);
					Combat.give(q, MobEffects.DAMAGE_RESISTANCE, 20 * 180, 0);
					Combat.give(q, MobEffects.REGENERATION, 20 * 30, 1);
					q.setHealth(q.getMaxHealth());
					Fx.system(q, "[Shrine]", "An old shrine blesses you: Strength and Resistance for 3 minutes.", Fx.GOLD);
				}
				Fx.particles(inst.level, ParticleTypes.TOTEM_OF_UNDYING, r.center().add(0, 1.5, 0), 60, 1.0, 0.3);
				Fx.sound(inst.level, r.center(), SoundEvents.BEACON_ACTIVATE, 1f, 1.2f);
				break;
			}
		}
	}

	// ================================================================ mimics

	public static final String MIMIC_TAG = "ascend_mimic";

	private static void checkMimics(Instance inst) {
		for (Room r : inst.rooms) {
			if (r.mimic == null || !r.cleared) continue;
			Vec3 at = Vec3.atBottomCenterOf(r.mimic);
			ServerPlayer near = null;
			for (ServerPlayer p : inst.level.players())
				if (inst.players.contains(p.getUUID()) && !p.isSpectator() && p.position().distanceTo(at) < 2.4) near = p;
			if (near == null) continue;
			BlockPos pos = r.mimic;
			r.mimic = null;
			inst.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
			Mob m = spawnWithHp(inst, null, EntityType.ZOMBIE, "Mimic", at, Formulas.GATE_MOB_HP[inst.rank] * 3 * Formulas.tierHp(inst.tier), Formulas.GATE_DMG_ADD[inst.rank] + 2, 0);
			if (m == null) continue;
			if (m.getVehicle() != null) {
				Entity v = m.getVehicle();
				m.stopRiding();
				v.discard();
			}
			if (m instanceof Zombie z) z.setBaby(false);
			for (EquipmentSlot slot : EquipmentSlot.values()) m.setItemSlot(slot, ItemStack.EMPTY);
			m.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CHEST));
			m.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, -1, 0, false, false));
			m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, -1, 1, false, false));
			m.addTag(MIMIC_TAG);
			m.addTag(MIMIC_TAG + ":" + inst.rank);
			m.setCustomName(Component.literal("Mimic").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
			m.setTarget(near);
			Fx.sound(inst.level, at, SoundEvents.CHEST_OPEN, 1f, 0.5f);
			Fx.sound(inst.level, at, SoundEvents.ZOMBIE_VILLAGER_CURE, 0.7f, 1.8f);
			Fx.particles(inst.level, ParticleTypes.POOF, at.add(0, 0.5, 0), 20, 0.4, 0.05);
			Fx.system(near, "[Warning]", "That chest has teeth! Defeat the Mimic to claim its treasure.", Fx.RED);
		}
	}

	/** A slain Mimic leaves a proper treasure chest behind. */
	public static void onDeath(LivingEntity dead, net.minecraft.world.damagesource.DamageSource source) {
		if (!dead.getTags().contains(MIMIC_TAG) || !(dead.level() instanceof ServerLevel level)) return;
		int rank = 0;
		for (String t : dead.getTags()) if (t.startsWith(MIMIC_TAG + ":")) rank = Integer.parseInt(t.substring(MIMIC_TAG.length() + 1));
		BlockPos pos = dead.blockPosition();
		for (int i = 0; i < 3 && !level.getBlockState(pos).canBeReplaced(); i++) pos = pos.above();
		level.setBlock(pos, Chests.of(Chests.Style.GATE).defaultBlockState(), 3);
		List<ResourceKey<LootTable>> loot = lootFor(rank);
		if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) chest.setLootTable(loot.get(loot.size() - 1), level.random.nextLong());
		Fx.particles(level, ParticleTypes.TOTEM_OF_UNDYING, Vec3.atCenterOf(pos), 40, 0.5, 0.3);
		Fx.sound(level, Vec3.atCenterOf(pos), SoundEvents.PLAYER_LEVELUP, 1f, 1.2f);
		if (source.getEntity() instanceof ServerPlayer p) {
			Progress.giveGold(p, 50 + rank * 60);
			Fx.bar(p, "The Mimic's treasure is yours! +" + (50 + rank * 60) + " Gold", Fx.GOLD);
		}
	}

	private static void portal(ServerLevel level, Vec3 at, DustParticleOptions dust) {
		double t = level.getGameTime() * 0.15;
		for (int i = 0; i < 6; i++) {
			double a = t + i * Math.PI / 3;
			level.sendParticles(dust, at.x + Math.cos(a) * 0.9, at.y + 1 + Math.sin(a) * 1.4, at.z, 1, 0, 0, 0, 0);
		}
		level.sendParticles(ParticleTypes.PORTAL, at.x, at.y + 1, at.z, 2, 0.3, 0.6, 0.3, 0.2);
	}

	/** HUD info about the instance the player is in. */
	public static CompoundTag info(ServerPlayer p) {
		Instance inst = of(p);
		if (inst == null) return null;
		CompoundTag t = new CompoundTag();
		t.putString("kind", inst.kind.name());
		t.putInt("rank", inst.rank);
		t.putInt("tier", inst.tier);
		t.putBoolean("red", inst.red);
		t.putBoolean("cleared", inst.cleared);
		if (inst.kind == Kind.GATE) {
			int cleared = 0;
			for (Room r : inst.rooms) if (r.cleared) cleared++;
			t.putInt("rooms", inst.rooms.size());
			t.putInt("roomsCleared", cleared);
		}
		if (inst.kind == Kind.PENALTY) t.putInt("timer", inst.timer);
		if (inst.kind == Kind.TRIAL) t.putInt("wave", inst.wave);
		return t;
	}

	public static void clearAll() {
		for (Instance inst : INSTANCES.values()) if (inst.bar != null) inst.bar.removeAllPlayers();
		INSTANCES.clear();
	}
}
