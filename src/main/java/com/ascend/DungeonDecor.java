package com.ascend;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;

import java.util.HashSet;
import java.util.Set;

/**
 * Makes Gate dungeons look like real places: themed props, room layouts, treasure vaults
 * and a proper boss throne room. Pure block placement; the gameplay lives in Instances and Traps.
 */
public final class DungeonDecor {
	private DungeonDecor() {}

	/** Room layouts for ordinary rooms. */
	public enum Style { PLAIN, HALL, POOL, STOREROOM, SHRINE }

	/** Props for one theme. */
	record Decor(Block hanging, Block banner, Block carpet, Block[] clutter, Block brazier, Block underGlass,
				 Block pool, Block stairs, Block candle, boolean webs) {}

	/** 2.33: each Gate look's own props (ids from PropDefs; null entries fall back to vanilla blocks). */
	private static final java.util.Map<String, Object[]> THEME_PROPS = java.util.Map.ofEntries(
			java.util.Map.entry("Goblin Den", new Object[]{"goblin_totem", "loot_sack", "cook_pot", "bone_rack", "loot_sack", "supply_crate", Blocks.HAY_BLOCK, "bone_pile"}),
			java.util.Map.entry("Spider Nest", new Object[]{"egg_cluster", "cocoon", "webbed_bones", "egg_cluster", "cocoon", Blocks.COBWEB, "bone_pile"}),
			java.util.Map.entry("Undead Crypt", new Object[]{"coffin", "tombstone", "candelabra", "ash_urn", "tombstone", "bone_pile", "relic_urn"}),
			java.util.Map.entry("Orc Fortress", new Object[]{"weapon_rack", "war_drum", "spike_barricade", "meat_rack", "supply_crate", Blocks.ANVIL, Blocks.GRINDSTONE}),
			java.util.Map.entry("Demon Castle", new Object[]{"hell_brazier", "demon_cage", "horned_skull", "rune_altar", "horned_skull", "bone_pile"}),
			java.util.Map.entry("Dragon's Lair", new Object[]{"gold_pile", "dragon_nest", "treasure_heap", "bone_spike", "gold_pile", Blocks.AMETHYST_CLUSTER}),
			java.util.Map.entry("Frozen Hell", new Object[]{"ice_cluster", "frozen_hunter", "snow_drift", "ice_cluster", "bone_pile", Blocks.BLUE_ICE}),
			java.util.Map.entry("Crystal Hollow", new Object[]{"rift_shard", "mana_geode", "rift_shard", "relic_statue", "relic_urn"}),
			java.util.Map.entry("Aurora Vault", new Object[]{"aurora_lamp", "ice_cluster", "relic_statue", "aurora_lamp", "mana_geode"}),
			java.util.Map.entry("Glowshroom Warren", new Object[]{"glow_fungus", "glow_fungus", "egg_cluster", "mana_geode", "relic_urn"}),
			java.util.Map.entry("Void Sanctum", new Object[]{"rift_shard", "relic_statue", "mana_geode", "horned_skull", "relic_urn"}),
			java.util.Map.entry("Neon Grotto", new Object[]{"aurora_lamp", "glow_fungus", "mana_geode", "rift_shard", "supply_crate"}),
			java.util.Map.entry("Temple of Trials", new Object[]{"offering_bowl", "broken_pillar", "relic_urn", "relic_statue", "broken_pillar"}),
			java.util.Map.entry("Penalty Zone", new Object[]{"bleached_bones", "broken_pillar", "bleached_bones", "relic_urn"}));

	static Decor decor(DungeonBuilder.Theme t) {
		Decor base = baseDecor(t);
		Object[] ids = THEME_PROPS.get(t.name());
		if (ids == null) return base;
		java.util.List<Block> clutter = new java.util.ArrayList<>();
		for (Object o : ids) {
			Block b = o instanceof Block blk ? blk : PropBlocks.byId((String) o);
			if (b != null) clutter.add(b);
		}
		if (clutter.isEmpty()) return base;
		return new Decor(base.hanging(), base.banner(), base.carpet(), clutter.toArray(new Block[0]), base.brazier(), base.underGlass(),
				base.pool(), base.stairs(), base.candle(), base.webs());
	}

	private static Decor baseDecor(DungeonBuilder.Theme t) {
		return switch (t.name()) {
			case "Goblin Den" -> new Decor(Blocks.LANTERN, Blocks.GREEN_WALL_BANNER, Blocks.BROWN_CARPET,
					new Block[]{Blocks.BARREL, Blocks.HAY_BLOCK, Blocks.SKELETON_SKULL, Blocks.DECORATED_POT, Blocks.COBWEB, Blocks.CAULDRON},
					Blocks.CAMPFIRE, Blocks.GLOWSTONE, Blocks.WATER, Blocks.SPRUCE_STAIRS, Blocks.CANDLE, true);
			case "Spider Nest" -> new Decor(Blocks.LANTERN, Blocks.PURPLE_WALL_BANNER, Blocks.GRAY_CARPET,
					new Block[]{Blocks.COBWEB, Blocks.COBWEB, Blocks.SKELETON_SKULL, Blocks.BONE_BLOCK, Blocks.DECORATED_POT},
					Blocks.SOUL_CAMPFIRE, Blocks.SHROOMLIGHT, Blocks.WATER, Blocks.DARK_OAK_STAIRS, Blocks.PURPLE_CANDLE, true);
			case "Undead Crypt" -> new Decor(Blocks.SOUL_LANTERN, Blocks.BLACK_WALL_BANNER, Blocks.GRAY_CARPET,
					new Block[]{Blocks.SKELETON_SKULL, Blocks.CANDLE, Blocks.COBWEB, Blocks.BONE_BLOCK, Blocks.DECORATED_POT, Blocks.SKELETON_SKULL},
					Blocks.SOUL_CAMPFIRE, Blocks.SEA_LANTERN, Blocks.WATER, Blocks.STONE_BRICK_STAIRS, Blocks.WHITE_CANDLE, true);
			case "Orc Fortress" -> new Decor(Blocks.LANTERN, Blocks.RED_WALL_BANNER, Blocks.RED_CARPET,
					new Block[]{Blocks.BARREL, Blocks.HAY_BLOCK, Blocks.ANVIL, Blocks.GRINDSTONE, Blocks.SKELETON_SKULL, Blocks.BARREL},
					Blocks.CAMPFIRE, Blocks.SHROOMLIGHT, Blocks.WATER, Blocks.SPRUCE_STAIRS, Blocks.RED_CANDLE, false);
			case "Demon Castle" -> new Decor(Blocks.SOUL_LANTERN, Blocks.BLACK_WALL_BANNER, Blocks.RED_CARPET,
					new Block[]{Blocks.WITHER_SKELETON_SKULL, Blocks.RED_CANDLE, Blocks.BONE_BLOCK, Blocks.SKELETON_SKULL, Blocks.DECORATED_POT},
					Blocks.SOUL_CAMPFIRE, Blocks.LAVA, Blocks.LAVA, Blocks.NETHER_BRICK_STAIRS, Blocks.RED_CANDLE, false);
			case "Dragon's Lair" -> new Decor(Blocks.LANTERN, Blocks.PURPLE_WALL_BANNER, Blocks.PURPLE_CARPET,
					new Block[]{Blocks.GOLD_BLOCK, Blocks.RAW_GOLD_BLOCK, Blocks.AMETHYST_CLUSTER, Blocks.SKELETON_SKULL, Blocks.DECORATED_POT, Blocks.YELLOW_CANDLE},
					Blocks.CAMPFIRE, Blocks.LAVA, Blocks.LAVA, Blocks.POLISHED_BLACKSTONE_STAIRS, Blocks.YELLOW_CANDLE, false);
			default -> new Decor(Blocks.SOUL_LANTERN, Blocks.RED_WALL_BANNER, Blocks.LIGHT_BLUE_CARPET, // Frozen Hell (red gates)
					new Block[]{Blocks.SKELETON_SKULL, Blocks.BLUE_ICE, Blocks.CANDLE, Blocks.WITHER_SKELETON_SKULL, Blocks.SNOW_BLOCK},
					Blocks.SOUL_CAMPFIRE, Blocks.SEA_LANTERN, Blocks.ICE, Blocks.QUARTZ_STAIRS, Blocks.RED_CANDLE, true);
		};
	}

	// ================================================================ helpers

	/** Keeps props from landing on top of each other (and off the trap tiles). */
	static final class Ctx {
		final ServerLevel level;
		final RandomSource r;
		final Decor d;
		final DungeonBuilder.Theme t;
		int floor;
		final Set<Long> used = new HashSet<>();

		Ctx(ServerLevel level, DungeonBuilder.Theme t, int floor) {
			this.level = level;
			this.r = level.random;
			this.t = t;
			this.d = decor(t);
			this.floor = floor;
		}

		boolean free(int x, int z) {
			return !used.contains(BlockPos.asLong(x, 0, z));
		}

		void claim(int x, int z) {
			used.add(BlockPos.asLong(x, 0, z));
		}

		void set(int x, int y, int z, BlockState s) {
			level.setBlock(new BlockPos(x, y, z), s, 2);
		}

		void set(int x, int y, int z, Block b) {
			set(x, y, z, b.defaultBlockState());
		}
	}

	/** A lit candle state, or the 2.30 mana candle. */
	static BlockState candle(Ctx c, int n) {
		Block b = PropBlocks.swap(c.d.candle());
		BlockState s = b.defaultBlockState();
		return b instanceof CandleBlock ? s.setValue(CandleBlock.CANDLES, n).setValue(CandleBlock.LIT, true) : s;
	}

	static BlockState prop(Ctx c, Block b) {
		b = PropBlocks.swap(b); // 2.30: Ascend props instead of vanilla clutter
		BlockState s = b.defaultBlockState();
		if (b instanceof SkullBlock) return s.setValue(SkullBlock.ROTATION, c.r.nextInt(16));
		if (b instanceof CandleBlock) return s.setValue(CandleBlock.CANDLES, 1 + c.r.nextInt(4)).setValue(CandleBlock.LIT, true);
		if (b instanceof BarrelBlock) return s.setValue(BarrelBlock.FACING, Direction.UP);
		if (b instanceof GrindstoneBlock) return s.setValue(GrindstoneBlock.FACE, AttachFace.FLOOR)
				.setValue(GrindstoneBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(c.r));
		if (b instanceof HorizontalDirectionalBlock && s.hasProperty(HorizontalDirectionalBlock.FACING))
			return s.setValue(HorizontalDirectionalBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(c.r));
		return s;
	}

	static void hangingLight(Ctx c, int x, int z, int top, int chain) {
		for (int i = 1; i <= chain; i++) c.set(x, top - i, z, Blocks.CHAIN);
		c.set(x, top - chain - 1, z, c.d.hanging().defaultBlockState().setValue(LanternBlock.HANGING, true));
	}

	static void banner(Ctx c, int x, int y, int z, Direction facing) {
		c.set(x, y, z, c.d.banner().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing));
	}

	// ================================================================ ordinary rooms

	/**
	 * Decorate an ordinary room. minX/minZ/maxX/maxZ are the outer walls; the doorway lane is z = -1..1.
	 * Returns nothing: trap tiles were claimed in ctx beforehand so props avoid them.
	 */
	static void room(Ctx c, int minX, int minZ, int maxX, int maxZ, int height, Style style, boolean start) {
		int floor = c.floor, top = floor + height + 1;
		int cx = (minX + maxX) / 2, cz = (minZ + maxZ) / 2;

		// keep the door lanes clear

		switch (style) {
			case HALL -> {
				for (int x = minX + 4; x <= maxX - 4; x += 3) {
					for (int z : new int[]{minZ + 4, maxZ - 4}) {
						for (int y = floor + 1; y < top; y++) c.set(x, y, z, c.t.pillar());
						c.set(x, floor + 3, z, c.t.light());
						c.claim(x, z);
					}
				}
				for (int x = minX + 1; x <= maxX - 1; x++) {
					c.set(x, floor + 1, cz, c.d.carpet());
					c.claim(x, cz);
				}
			}
			case POOL -> {
				Block pool = c.d.pool();
				boolean lava = pool == Blocks.LAVA;
				for (int x = cx - 2; x <= cx + 2; x++) {
					for (int z = cz - 2; z <= cz + 2; z++) {
						c.set(x, floor - 1, z, c.t.ceiling());
						c.set(x, floor, z, pool);
						c.claim(x, z);
					}
				}
				if (lava) { // a fenced fire pit: pretty, and you can't walk in by accident
					for (int x = cx - 3; x <= cx + 3; x++) {
						for (int z = cz - 3; z <= cz + 3; z++) {
							if (Math.abs(x - cx) == 3 || Math.abs(z - cz) == 3) {
								c.set(x, floor + 1, z, Blocks.IRON_BARS);
								c.claim(x, z);
							}
						}
					}
				} else if (pool == Blocks.WATER && c.r.nextBoolean()) {
					c.set(cx - 2, floor + 1, cz + 1, Blocks.LILY_PAD);
					c.set(cx + 1, floor + 1, cz - 2, Blocks.LILY_PAD);
				}
				// statue in the middle
				c.set(cx, floor, cz, c.t.pillar());
				c.set(cx, floor + 1, cz, c.t.pillar());
				c.set(cx, floor + 2, cz, c.t.light());
				c.set(cx, floor + 3, cz, candle(c, 4));
			}
			case STOREROOM -> {
				for (int z : new int[]{minZ + 1, maxZ - 1}) {
					for (int x = minX + 3; x <= maxX - 3; x++) {
						if (!c.free(x, z) || c.r.nextInt(4) == 0) continue;
						int roll = c.r.nextInt(5);
						if (roll <= 1) {
							c.set(x, floor + 1, z, prop(c, Blocks.BARREL));
							if (c.r.nextBoolean()) c.set(x, floor + 2, z, prop(c, Blocks.BARREL));
						} else if (roll == 2) {
							c.set(x, floor + 1, z, Blocks.BOOKSHELF);
							c.set(x, floor + 2, z, Blocks.BOOKSHELF);
						} else {
							c.set(x, floor + 1, z, prop(c, c.d.clutter()[c.r.nextInt(c.d.clutter().length)]));
						}
						c.claim(x, z);
					}
				}
			}
			case SHRINE -> {
				for (int x = cx - 1; x <= cx + 1; x++) {
					for (int z = cz - 1; z <= cz + 1; z++) {
						c.set(x, floor + 1, z, c.t.pillar());
						c.claim(x, z);
					}
				}
				c.set(cx, floor + 2, cz, c.t.accent() == Blocks.COBWEB || c.t.accent() == Blocks.HAY_BLOCK ? c.t.light() : c.t.accent());
				c.set(cx, floor + 3, cz, Blocks.END_ROD);
				for (int[] o : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
					c.set(cx + o[0], floor + 2, cz + o[1], candle(c, 3));
				}
			}
			case PLAIN -> { }
		}

		// hanging lanterns at the quarter points
		for (int[] q : new int[][]{{minX + 4, minZ + 4}, {maxX - 4, minZ + 4}, {minX + 4, maxZ - 4}, {maxX - 4, maxZ - 4}}) {
			if (style == Style.HALL) continue; // the hall's pillars carry its lights
			hangingLight(c, q[0], q[1], top, 1);
		}

		// banners on the north and south walls
		banner(c, minX + 4, floor + 4, minZ + 1, Direction.SOUTH);
		banner(c, maxX - 4, floor + 4, minZ + 1, Direction.SOUTH);
		banner(c, minX + 4, floor + 4, maxZ - 1, Direction.NORTH);
		banner(c, maxX - 4, floor + 4, maxZ - 1, Direction.NORTH);

		// clutter along the walls
		int clutter = start ? 3 : 5 + c.r.nextInt(4);
		for (int i = 0, tries = 0; i < clutter && tries < 40; tries++) {
			int x, z;
			if (c.r.nextBoolean()) {
				x = minX + 2 + c.r.nextInt(maxX - minX - 3);
				z = c.r.nextBoolean() ? minZ + 1 : maxZ - 1;
			} else {
				x = c.r.nextBoolean() ? minX + 1 : maxX - 1;
				z = minZ + 2 + c.r.nextInt(maxZ - minZ - 3);
			}
			if (!c.free(x, z) || !c.level.getBlockState(new BlockPos(x, floor + 1, z)).isAir()) continue;
			c.set(x, floor + 1, z, prop(c, c.d.clutter()[c.r.nextInt(c.d.clutter().length)]));
			c.claim(x, z);
			i++;
		}

		// cobwebs in the upper corners
		if (c.d.webs()) {
			for (int[] k : new int[][]{{minX + 2, minZ + 1}, {maxX - 2, minZ + 1}, {minX + 2, maxZ - 1}, {maxX - 2, maxZ - 1}}) {
				if (c.r.nextInt(3) > 0) c.set(k[0], top - 1, k[1], PropBlocks.MANA_WEB);
			}
		}
	}

	/** A few props in a corridor so the walk between rooms isn't bare. */
	static void corridor(Ctx c, int x1, int x2) {
		int floor = c.floor;
		for (int x = x1 + 2; x <= x2 - 2; x += 3) {
			if (c.d.webs() && c.r.nextInt(3) == 0) c.set(x, floor + 4, c.r.nextBoolean() ? -1 : 1, PropBlocks.MANA_WEB);
		}
		int mid = (x1 + x2) / 2;
		c.set(mid, floor + 1, c.r.nextBoolean() ? -1 : 1, prop(c, c.d.candle()));
	}

	// ================================================================ boss throne room

	static void bossRoom(Ctx c, int minX, int minZ, int maxX, int maxZ, int height) {
		int floor = c.floor, top = floor + height + 1, cz = (minZ + maxZ) / 2;

		// raised dais at the east end with a throne
		for (int x = maxX - 5; x <= maxX - 1; x++) {
			for (int z = cz - 5; z <= cz + 5; z++) {
				c.set(x, floor + 1, z, c.t.pick(c.t.floor(), c.r));
				c.claim(x, z);
			}
		}
		for (int z = cz - 5; z <= cz + 5; z++) { // a step up onto the dais
			c.set(maxX - 6, floor + 1, z, c.d.stairs().defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
			c.claim(maxX - 6, z);
		}
		int tx = maxX - 2;
		c.set(tx, floor + 2, cz, c.d.stairs().defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
		for (int y = floor + 2; y <= floor + 5; y++) c.set(tx + 1, y, cz, c.t.pillar());       // backrest
		c.set(tx + 1, floor + 6, cz, c.t.light());
		c.set(tx, floor + 2, cz - 1, c.t.pillar());                                             // arm rests
		c.set(tx, floor + 2, cz + 1, c.t.pillar());
		c.set(tx, floor + 3, cz - 1, candle(c, 2));
		c.set(tx, floor + 3, cz + 1, candle(c, 2));
		if (c.t.name().equals("Dragon's Lair")) {
			c.set(tx + 1, floor + 7, cz, Blocks.DRAGON_HEAD.defaultBlockState().setValue(SkullBlock.ROTATION, 12));
		} else {
			c.set(tx + 1, floor + 7, cz, Blocks.WITHER_SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, 12));
		}
		for (int z : new int[]{cz - 4, cz + 4}) { // treasure heaps on the dais
			c.set(maxX - 2, floor + 2, z, Blocks.GOLD_BLOCK);
			c.set(maxX - 3, floor + 2, z, Blocks.RAW_GOLD_BLOCK);
			c.set(maxX - 2, floor + 3, z, prop(c, c.d.candle()));
		}
		// big banners behind the throne
		banner(c, maxX - 1, floor + 6, cz - 2, Direction.WEST);
		banner(c, maxX - 1, floor + 6, cz + 2, Direction.WEST);

		// glowing strips under glass (lava in fire dungeons, light blocks elsewhere)
		for (int z : new int[]{cz - 7, cz + 7}) {
			for (int x = minX + 3; x <= maxX - 8; x++) {
				c.set(x, floor - 2, z, c.t.ceiling());
				c.set(x, floor - 1, z, c.d.underGlass());
				c.set(x, floor, z, Blocks.GLASS);
			}
		}

		// red carpet from the entrance to the dais
		for (int x = minX + 1; x <= maxX - 7; x++) {
			c.set(x, floor + 1, cz, c.d.carpet());
			c.claim(x, cz);
		}

		// braziers along the side walls and banners above them
		for (int x = minX + 4; x <= maxX - 8; x += 5) {
			for (int z : new int[]{minZ + 2, maxZ - 2}) {
				c.set(x, floor + 1, z, c.t.pillar());
				c.set(x, floor + 2, z, c.d.brazier());
				c.claim(x, z);
			}
			banner(c, x, floor + 6, minZ + 1, Direction.SOUTH);
			banner(c, x, floor + 6, maxZ - 1, Direction.NORTH);
		}

		// chandeliers
		for (int[] q : new int[][]{{minX + 6, cz - 5}, {minX + 6, cz + 5}, {minX + 12, cz - 5}, {minX + 12, cz + 5}}) hangingLight(c, q[0], q[1], top, 2);

		if (c.d.webs()) {
			for (int[] k : new int[][]{{minX + 2, minZ + 1}, {minX + 2, maxZ - 1}}) c.set(k[0], top - 1, k[1], PropBlocks.MANA_WEB);
		}
	}

	// ================================================================ side rooms (v2 layouts)

	/** A small treasure room: chests on a gold-trimmed dais, candles, a hanging lantern. Returns the chest positions. */
	static BlockPos[] treasureRoom(Ctx c, int minX, int minZ, int maxX, int maxZ) {
		int floor = c.floor, cx = (minX + maxX) / 2, cz = (minZ + maxZ) / 2;
		for (int x = cx - 2; x <= cx + 2; x++) for (int z = cz - 1; z <= cz + 1; z++) c.set(x, floor, z, Blocks.GOLD_BLOCK);
		BlockPos[] chests = {new BlockPos(cx - 1, floor + 1, cz), new BlockPos(cx + 1, floor + 1, cz)};
		for (BlockPos p : chests) c.level.setBlock(p, Chests.of(Chests.Style.GATE).defaultBlockState(), 2);
		for (int[] o : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
			c.set(cx + o[0] * 2, floor + 1, cz + o[1] * 2, Blocks.RAW_GOLD_BLOCK);
			c.set(cx + o[0] * 2, floor + 2, cz + o[1] * 2, candle(c, 3));
		}
		c.set(cx, floor + 1, cz - 3, prop(c, Blocks.BARREL));
		c.set(cx, floor + 1, cz + 3, prop(c, Blocks.DECORATED_POT));
		hangingLight(c, cx, cz, floor + 6, 1);
		return chests;
	}

	/** A shrine: a glowing altar on a raised ring, candles and a light shaft. Blesses whoever enters (see Instances). */
	static void shrineRoom(Ctx c, int minX, int minZ, int maxX, int maxZ, int height) {
		int floor = c.floor, cx = (minX + maxX) / 2, cz = (minZ + maxZ) / 2, top = floor + height + 1;
		for (int x = cx - 2; x <= cx + 2; x++) for (int z = cz - 2; z <= cz + 2; z++)
			if (Math.abs(x - cx) + Math.abs(z - cz) <= 3) c.set(x, floor + 1, z, c.t.pillar());
		c.set(cx, floor + 2, cz, Blocks.ENCHANTING_TABLE);
		for (int y = floor + 3; y < top; y++) c.set(cx, y, cz, y == top - 1 ? Blocks.SEA_LANTERN : Blocks.END_ROD);
		for (int[] o : new int[][]{{-2, 0}, {2, 0}, {0, -2}, {0, 2}}) {
			c.set(cx + o[0], floor + 2, cz + o[1], candle(c, 4));
		}
		for (int[] o : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) hangingLight(c, cx + o[0], cz + o[1], top, 2);
	}

	/** Tall halls get a balcony running around the walls at mid-height, with railings and lanterns. Decorative. */
	static void balcony(Ctx c, int minX, int minZ, int maxX, int maxZ) {
		int y = c.floor + 5;
		for (int x = minX + 1; x <= maxX - 1; x++) {
			for (int z = minZ + 1; z <= maxZ - 1; z++) {
				int d = Math.min(Math.min(x - minX, maxX - x), Math.min(z - minZ, maxZ - z));
				if (d > 3) continue;
				if (c.level.getBlockState(new BlockPos(x, y, z)).isAir() && d <= 2) c.set(x, y, z, c.t.pick(c.t.floor(), c.r));
				else if (d == 3 && c.level.getBlockState(new BlockPos(x, y + 1, z)).isAir()) {
					c.set(x, y + 1, z, Blocks.IRON_BARS);
					if ((x + z) % 6 == 0) c.set(x, y + 2, z, c.d.hanging().defaultBlockState());
				}
			}
		}
	}

	// ================================================================ treasure vault

	/**
	 * A small sealed room behind the north wall of a room. Opens when that room is cleared.
	 * Returns the two chest positions; the caller decides which (if any) is a mimic.
	 */
	static BlockPos[] vault(Ctx c, int cx, int roomMinZ) {
		int floor = c.floor;
		int minX = cx - 3, minZ = roomMinZ - 6;
		DungeonBuilder.room(c.level, c.t, minX, minZ, 7, 7, floor, 4, false);
		// re-seal the shared wall (room() hollowed nothing there, but make sure the doorway is barred)
		c.set(cx, floor + 1, roomMinZ, Blocks.IRON_BARS);
		c.set(cx, floor + 2, roomMinZ, Blocks.IRON_BARS);
		c.set(cx, floor + 3, roomMinZ, c.t.pillar());
		for (int x = cx - 1; x <= cx + 1; x++) c.claim(x, roomMinZ); // no arrow trap in the vault wall
		c.claim(cx, roomMinZ + 1); // keep the doorway clear inside the room
		c.claim(cx - 1, roomMinZ + 1);
		c.claim(cx + 1, roomMinZ + 1);

		BlockPos a = new BlockPos(cx - 1, floor + 1, roomMinZ - 4);
		BlockPos b = new BlockPos(cx + 1, floor + 1, roomMinZ - 4);
		c.level.setBlock(a, Chests.of(Chests.Style.GATE).defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), 2);
		c.level.setBlock(b, Chests.of(Chests.Style.GATE).defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), 2);
		// gold heap and candles
		c.set(cx, floor + 1, roomMinZ - 5, Blocks.GOLD_BLOCK);
		c.set(cx, floor + 2, roomMinZ - 5, prop(c, c.d.candle()));
		c.set(cx - 1, floor + 1, roomMinZ - 5, Blocks.RAW_GOLD_BLOCK);
		c.set(cx + 1, floor + 1, roomMinZ - 5, prop(c, Blocks.BARREL));
		c.set(cx, floor + 4, roomMinZ - 3, c.d.hanging().defaultBlockState().setValue(LanternBlock.HANGING, true));
		return new BlockPos[]{a, b};
	}

	/** Open (or close) the vault's barred doorway. */
	static void vaultDoor(ServerLevel level, int cx, int roomMinZ, int floor, boolean closed) {
		BlockState s = closed ? Blocks.IRON_BARS.defaultBlockState() : Blocks.AIR.defaultBlockState();
		level.setBlock(new BlockPos(cx, floor + 1, roomMinZ), s, 2);
		level.setBlock(new BlockPos(cx, floor + 2, roomMinZ), s, 2);
	}

	// ================================================================ floating entrance sign

	static void sign(ServerLevel level, double x, double y, double z, String json, float scale) {
		Display.TextDisplay td = EntityType.TEXT_DISPLAY.create(level);
		if (td == null) return;
		CompoundTag tag = new CompoundTag();
		tag.putString("text", json);
		tag.putString("billboard", "center");
		tag.putString("alignment", "center");
		tag.putInt("background", 0x90100818);
		tag.putBoolean("shadow", true);
		tag.putInt("line_width", 240);
		CompoundTag transform = new CompoundTag();
		transform.put("translation", floats(0, 0, 0));
		transform.put("left_rotation", floats(0, 0, 0, 1));
		transform.put("right_rotation", floats(0, 0, 0, 1));
		transform.put("scale", floats(scale, scale, scale));
		tag.put("transformation", transform);
		td.load(tag);
		td.setPos(x, y, z);
		td.addTag("ascend_sign");
		level.addFreshEntity(td);
	}

	private static ListTag floats(float... values) {
		ListTag list = new ListTag();
		for (float v : values) list.add(FloatTag.valueOf(v));
		return list;
	}
}
