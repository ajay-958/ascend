package com.ascend;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Places the blocks for dungeon rooms, corridors, arenas and doors. */
public final class DungeonBuilder {
	private DungeonBuilder() {}

	/** Block palette for one dungeon style. */
	public record Theme(String name, Block[] floor, Block[] wall, Block ceiling, Block pillar, Block light, Block accent) {
		BlockState pick(Block[] options, RandomSource r) {
			return options[r.nextInt(options.length)].defaultBlockState();
		}
	}

	// 2.24: every dungeon look is built from Ascend's own blocks
	private static final Block[] B(Block... b) { return b; }

	public static final Theme[] RANK_THEMES = {
			new Theme("Goblin Den", B(GateBlocks.DEN_DIRT, GateBlocks.DEN_DIRT, GateBlocks.DEN_STONE), B(GateBlocks.DEN_STONE, GateBlocks.DEN_STONE, GateBlocks.DEN_DIRT),
					GateBlocks.DEN_STONE, GateBlocks.DEN_LOG, GateBlocks.GOBLIN_LANTERN, GateBlocks.DEN_LOG),
			new Theme("Spider Nest", B(GateBlocks.NEST_FLOOR, GateBlocks.NEST_FLOOR, GateBlocks.NEST_STONE), B(GateBlocks.NEST_STONE, GateBlocks.NEST_STONE, GateBlocks.SILK_PILLAR),
					GateBlocks.NEST_STONE, GateBlocks.SILK_PILLAR, GateBlocks.EGG_SAC, GateBlocks.SILK_PILLAR),
			new Theme("Undead Crypt", B(GateBlocks.CRYPT_TILES, GateBlocks.CRYPT_TILES, GateBlocks.CRYPT_BRICKS), B(GateBlocks.CRYPT_BRICKS, GateBlocks.CRYPT_BRICKS, GateBlocks.CRYPT_TILES),
					GateBlocks.CRYPT_BRICKS, GateBlocks.CRYPT_PILLAR, GateBlocks.SOUL_LAMP, GateBlocks.CRYPT_PILLAR),
			new Theme("Orc Fortress", B(GateBlocks.ORC_PLANKS, GateBlocks.ORC_PLANKS, GateBlocks.DEN_DIRT), B(GateBlocks.ORC_STONE, GateBlocks.ORC_STONE, GateBlocks.ORC_PLANKS),
					GateBlocks.ORC_PLANKS, GateBlocks.ORC_LOG, GateBlocks.ORC_BRAZIER, GateBlocks.ORC_LOG),
			new Theme("Demon Castle", B(DomainBlocks.CINDERSTONE, DomainBlocks.CRIMSON_BRICKS, DomainBlocks.BRIMSTONE), B(DomainBlocks.CRIMSON_BRICKS, DomainBlocks.CRIMSON_BRICKS, DomainBlocks.CINDERSTONE),
					DomainBlocks.CINDERSTONE, DomainBlocks.DEMON_BONE, DomainBlocks.EMBER_VENT, DomainBlocks.BRIMSTONE),
			new Theme("Dragon's Lair", B(GateBlocks.DRAGON_TILES, GateBlocks.DRAGON_TILES, GateBlocks.DRAGON_BRICKS), B(GateBlocks.DRAGON_BRICKS, GateBlocks.DRAGON_BRICKS, GateBlocks.DRAGON_TILES),
					GateBlocks.DRAGON_BRICKS, GateBlocks.DRAGONBONE, GateBlocks.DRAGON_EMBER, GateBlocks.DRAGONBONE)
	};

	/** Abyss Rift dungeons, one look per Abyss biome (order = AbyssDungeons.BIOMES). */
	public static final Theme[] ABYSS_THEMES = {
			new Theme("Crystal Hollow", B(AbyssBlocks.PRISMSTONE, AbyssBlocks.PRISM_BRICKS, AbyssBlocks.ABYSSAL_STONE), B(AbyssBlocks.PRISM_BRICKS, AbyssBlocks.PRISMSTONE, AbyssBlocks.ABYSSAL_STONE),
					AbyssBlocks.ABYSSAL_STONE, AbyssBlocks.PRISMWOOD_LOG, AbyssBlocks.PRISM_CRYSTAL, AbyssBlocks.PRISM_CRYSTAL),
			new Theme("Aurora Vault", B(AbyssBlocks.RIMESTONE, AbyssBlocks.RIME_BRICKS, AbyssBlocks.RIMEFROST), B(AbyssBlocks.RIME_BRICKS, AbyssBlocks.RIMESTONE, DomainBlocks.HOARFROST),
					AbyssBlocks.RIMESTONE, AbyssBlocks.FROSTBARK_LOG, DomainBlocks.ECLIPSE_CRYSTAL, DomainBlocks.HOARFROST),
			new Theme("Glowshroom Warren", B(AbyssBlocks.MYCELITE, AbyssBlocks.SPORE_MOSS, AbyssBlocks.FUNGAL_PLANKS), B(AbyssBlocks.MYCELITE_BRICKS, AbyssBlocks.MYCELITE, AbyssBlocks.GLOWCAP_STEM),
					AbyssBlocks.MYCELITE, AbyssBlocks.GLOWCAP_STEM, AbyssBlocks.NEON_CAP_CYAN, AbyssBlocks.NEON_CAP_MAGENTA),
			new Theme("Void Sanctum", B(AbyssBlocks.VOIDSTONE, AbyssBlocks.POLISHED_VOIDSTONE, AbyssBlocks.VOID_BRICKS), B(AbyssBlocks.VOID_BRICKS, AbyssBlocks.VOIDSTONE, AbyssBlocks.POLISHED_VOIDSTONE),
					AbyssBlocks.VOIDSTONE, AbyssBlocks.NULLWOOD_LOG, AbyssBlocks.RIFT_CRYSTAL, AbyssBlocks.RIFT_CRYSTAL),
			new Theme("Neon Grotto", B(AbyssBlocks.NEONITE, AbyssBlocks.NEONITE_BRICKS, AbyssBlocks.ABYSSAL_STONE), B(AbyssBlocks.NEONITE_BRICKS, AbyssBlocks.NEONITE, AbyssBlocks.ABYSSAL_STONE),
					AbyssBlocks.ABYSSAL_STONE, AbyssBlocks.NEONITE_BRICKS, AbyssBlocks.NEON_CAP_CYAN, AbyssBlocks.NEON_CAP_MAGENTA)
	};

	public static final Theme RED = new Theme("Frozen Hell",
			B(DomainBlocks.GLACIER_BRICKS, DomainBlocks.HOARFROST, DomainBlocks.ECLIPSE_SNOW), B(DomainBlocks.GLACIER_BRICKS, DomainBlocks.GLACIAL_ICE, DomainBlocks.HOARFROST),
			DomainBlocks.GLACIAL_ICE, DomainBlocks.GLACIER_BRICKS, DomainBlocks.ECLIPSE_CRYSTAL, DomainBlocks.CRIMSON_BRICKS);

	public static final Theme TRIAL = new Theme("Temple of Trials",
			B(OverworldBlocks.TEMPLE_TILES, OverworldBlocks.TEMPLE_MARBLE, OverworldBlocks.TEMPLE_TILES), B(OverworldBlocks.TEMPLE_BRICKS, OverworldBlocks.TEMPLE_PILLAR),
			OverworldBlocks.TEMPLE_BRICKS, OverworldBlocks.TEMPLE_PILLAR, OverworldBlocks.TEMPLE_SEAL, OverworldBlocks.TEMPLE_MARBLE);

	public static final Theme PENALTY = new Theme("Penalty Zone",
			B(GateBlocks.SCORCHED_SAND, GateBlocks.SCORCHED_SAND, GateBlocks.PENALTY_SANDSTONE), B(GateBlocks.PENALTY_SANDSTONE, GateBlocks.PENALTY_SANDSTONE, GateBlocks.PENALTY_PILLAR),
			GateBlocks.PENALTY_SANDSTONE, GateBlocks.PENALTY_PILLAR, GateBlocks.SUN_LAMP, GateBlocks.PENALTY_PILLAR);

	private static void set(ServerLevel level, int x, int y, int z, BlockState state) {
		level.setBlock(new BlockPos(x, y, z), state, 2);
	}

	/**
	 * A closed room. Floor at floorY, open space from floorY+1 to floorY+height, ceiling above.
	 * minX/minZ are the outer wall corner; size includes the walls.
	 */
	public static void room(ServerLevel level, Theme t, int minX, int minZ, int sizeX, int sizeZ, int floorY, int height, boolean pillars) {
		RandomSource r = level.random;
		int maxX = minX + sizeX - 1, maxZ = minZ + sizeZ - 1, top = floorY + height + 1;
		BlockState air = Blocks.AIR.defaultBlockState();
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				boolean edge = x == minX || x == maxX || z == minZ || z == maxZ;
				set(level, x, floorY - 1, z, t.ceiling().defaultBlockState()); // foundation
				set(level, x, floorY, z, edge ? t.pick(t.wall(), r) : t.pick(t.floor(), r));
				for (int y = floorY + 1; y < top; y++) set(level, x, y, z, edge ? t.pick(t.wall(), r) : air);
				boolean lamp = !edge && (x - minX) % 4 == 2 && (z - minZ) % 4 == 2;
				set(level, x, top, z, lamp ? t.light().defaultBlockState() : t.ceiling().defaultBlockState());
			}
		}
		// corner pillars and accents
		int[][] corners = {{minX + 1, minZ + 1}, {maxX - 1, minZ + 1}, {minX + 1, maxZ - 1}, {maxX - 1, maxZ - 1}};
		for (int[] c : corners) {
			for (int y = floorY + 1; y < top; y++) set(level, c[0], y, c[1], t.pillar().defaultBlockState());
		}
		if (pillars && sizeX >= 17) {
			int[][] inner = {{minX + sizeX / 4, minZ + sizeZ / 4}, {maxX - sizeX / 4, minZ + sizeZ / 4},
					{minX + sizeX / 4, maxZ - sizeZ / 4}, {maxX - sizeX / 4, maxZ - sizeZ / 4}};
			for (int[] c : inner) {
				for (int y = floorY + 1; y < top; y++) set(level, c[0], y, c[1], t.pillar().defaultBlockState());
				set(level, c[0], floorY + 2, c[1], t.light().defaultBlockState());
			}
		}
		for (int i = 0; i < 3; i++) {
			int x = minX + 2 + r.nextInt(Math.max(1, sizeX - 4));
			int z = minZ + 2 + r.nextInt(Math.max(1, sizeZ - 4));
			if (t.accent() == Blocks.COBWEB || t.accent() == Blocks.HAY_BLOCK || t.accent() == Blocks.BONE_BLOCK) {
				set(level, x, floorY + 1, z, t.accent().defaultBlockState());
			} else {
				set(level, x, floorY, z, t.accent().defaultBlockState());
			}
		}
	}

	/** A 3-wide corridor along X from x1 to x2, centred on z. Carves through the room walls at both ends. */
	public static void corridor(ServerLevel level, Theme t, int x1, int x2, int z, int floorY) {
		RandomSource r = level.random;
		BlockState air = Blocks.AIR.defaultBlockState();
		for (int x = x1; x <= x2; x++) {
			for (int dz = -2; dz <= 2; dz++) {
				boolean side = Math.abs(dz) == 2;
				set(level, x, floorY - 1, z + dz, t.ceiling().defaultBlockState());
				set(level, x, floorY, z + dz, side ? t.pick(t.wall(), r) : t.pick(t.floor(), r));
				for (int y = floorY + 1; y <= floorY + 4; y++) {
					boolean isEnd = x == x1 || x == x2;
					if (side && !isEnd) set(level, x, y, z + dz, t.pick(t.wall(), r));
					else if (!side) set(level, x, y, z + dz, air);
				}
				if (!(x == x1 || x == x2) || !side) {
					boolean lamp = dz == 0 && (x - x1) % 3 == 1;
					set(level, x, floorY + 5, z + dz, lamp ? t.light().defaultBlockState() : t.ceiling().defaultBlockState());
				}
			}
		}
	}

	// ================================================================ v2 layouts: shaped rooms, any-direction corridors, stairs

	public enum Shape { RECT, OCTAGON, CROSS, ROUND }

	/** A doorway in a room wall. wallX: the wall runs along Z (east/west wall), so the opening spans Z. */
	public static final class Door {
		public final int x, z, floor;
		public final boolean wallX;

		public Door(int x, int z, int floor, boolean wallX) {
			this.x = x;
			this.z = z;
			this.floor = floor;
			this.wallX = wallX;
		}
	}

	/** Is (dx, dz) from the room centre inside a room of this shape with half-sizes hx, hz? */
	static boolean inside(Shape shape, double dx, double dz, double hx, double hz) {
		double ax = Math.abs(dx), az = Math.abs(dz);
		return switch (shape) {
			case RECT -> true;
			case OCTAGON -> ax / hx + az / hz <= 1.45;
			case CROSS -> ax <= Math.max(2.5, hx * 0.42) || az <= Math.max(2.5, hz * 0.42);
			case ROUND -> (dx * dx) / (hx * hx) + (dz * dz) / (hz * hz) <= 1.12;
		};
	}

	/** A room whose open floor has the given shape; everything outside the shape is solid wall. */
	public static void shapedRoom(ServerLevel level, Theme t, int minX, int minZ, int sizeX, int sizeZ, int floorY, int height, Shape shape) {
		if (shape == Shape.RECT) {
			room(level, t, minX, minZ, sizeX, sizeZ, floorY, height, sizeX >= 17 && sizeZ >= 17);
			return;
		}
		RandomSource r = level.random;
		int maxX = minX + sizeX - 1, maxZ = minZ + sizeZ - 1, top = floorY + height + 1;
		double cx = (minX + maxX) / 2.0, cz = (minZ + maxZ) / 2.0, hx = (sizeX - 2) / 2.0, hz = (sizeZ - 2) / 2.0;
		BlockState air = Blocks.AIR.defaultBlockState();
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				boolean edge = x == minX || x == maxX || z == minZ || z == maxZ;
				boolean open = !edge && inside(shape, x - cx, z - cz, hx, hz);
				set(level, x, floorY - 1, z, t.ceiling().defaultBlockState());
				set(level, x, floorY, z, open ? t.pick(t.floor(), r) : t.pick(t.wall(), r));
				for (int y = floorY + 1; y < top; y++) set(level, x, y, z, open ? air : t.pick(t.wall(), r));
				boolean lamp = open && (x - minX) % 4 == 2 && (z - minZ) % 4 == 2;
				set(level, x, top, z, lamp ? t.light().defaultBlockState() : t.ceiling().defaultBlockState());
			}
		}
	}

	/**
	 * A 3-wide corridor between two doors that face each other along one axis. If the doors are on
	 * different floors, the middle of the corridor becomes a staircase.
	 */
	public static void corridorBetween(ServerLevel level, Theme t, Door a, Door b, Block stairs) {
		RandomSource r = level.random;
		BlockState air = Blocks.AIR.defaultBlockState();
		boolean alongX = a.wallX; // doors in east/west walls: the corridor runs along X
		int from = alongX ? a.x : a.z, to = alongX ? b.x : b.z, side = alongX ? a.z : a.x;
		int dir = to >= from ? 1 : -1, len = Math.abs(to - from);
		int drop = a.floor - b.floor; // positive: going down toward b
		int steps = Math.abs(drop), start = (len - steps) / 2;
		for (int i = 0; i <= len; i++) {
			int pos = from + i * dir;
			int k = Math.max(0, Math.min(steps, i - start));
			int floor = a.floor - Integer.signum(drop) * k;
			boolean stepHere = steps > 0 && i - start >= 1 && i - start <= steps;
			for (int w = -2; w <= 2; w++) {
				int x = alongX ? pos : side + w, z = alongX ? side + w : pos;
				boolean wall = Math.abs(w) == 2, end = i == 0 || i == len;
				if (!wall) for (int y = floor + 1; y <= floor + 4; y++) set(level, x, y, z, air);
				set(level, x, floor - 1, z, t.ceiling().defaultBlockState());
				if (!end || !wall) set(level, x, floor, z, wall ? t.pick(t.wall(), r) : t.pick(t.floor(), r));
				if (wall && !end) for (int y = floor + 1; y <= floor + 4; y++) set(level, x, y, z, t.pick(t.wall(), r));
				if (!end || !wall) {
					boolean lamp = w == 0 && i % 4 == 2;
					set(level, x, floor + 5, z, lamp ? t.light().defaultBlockState() : t.ceiling().defaultBlockState());
				}
				if (stepHere && !wall) { // a stair block so you can walk back up
					Direction up = alongX ? (dir * Integer.signum(drop) > 0 ? Direction.WEST : Direction.EAST)
							: (dir * Integer.signum(drop) > 0 ? Direction.NORTH : Direction.SOUTH);
					set(level, x, floor, z, stairs.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, up));
				}
			}
		}
	}

	/** Bars across (or clear) one doorway. */
	public static void door(ServerLevel level, Door d, boolean closed) {
		BlockState state = closed ? Blocks.IRON_BARS.defaultBlockState() : Blocks.AIR.defaultBlockState();
		for (int w = -1; w <= 1; w++) {
			for (int y = d.floor + 1; y <= d.floor + 4; y++) {
				if (d.wallX) set(level, d.x, y, d.z + w, state);
				else set(level, d.x + w, y, d.z, state);
			}
		}
	}

	/** Iron bars across a doorway (closed = true) or clear them. */
	public static void door(ServerLevel level, int x, int z, int floorY, boolean closed) {
		BlockState state = closed ? Blocks.IRON_BARS.defaultBlockState() : Blocks.AIR.defaultBlockState();
		for (int dz = -1; dz <= 1; dz++) {
			for (int y = floorY + 1; y <= floorY + 4; y++) set(level, x, y, z + dz, state);
		}
	}
}
