package com.ascend;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;

/**
 * Hand-shaped landmarks for The Abyss and the Monarchs' Domain, used by the worldgen JSON:
 * <ul>
 *   <li>{@code ascend:ruin} - a broken arch, a crumbling wall or a ring of fallen pillars, built from the biome's own bricks
 *       (the brick mix comes from the configured feature's {@code to_place} provider)</li>
 *   <li>{@code ascend:ribcage} - the bones of a dead giant half-buried in the ash (Demon Wastes)</li>
 * </ul>
 * Everything stays within 7 blocks of the origin so it never reaches past the neighbouring chunks.
 */
public final class Landmarks {
	private Landmarks() {}

	public static Feature<SimpleBlockConfiguration> RUIN;
	public static Feature<NoneFeatureConfiguration> RIBCAGE;

	public static void register() {
		RUIN = Registry.register(BuiltInRegistries.FEATURE, Ascend.id("ruin"), new Ruin());
		RIBCAGE = Registry.register(BuiltInRegistries.FEATURE, Ascend.id("ribcage"), new Ribcage());
	}

	/** Ground height at x/z, or -1 if there is no solid ground there (an island edge or a hole). */
	private static int ground(WorldGenLevel level, int x, int z) {
		int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
		if (y <= level.getMinBuildHeight()) return -1;
		BlockState s = level.getBlockState(new BlockPos(x, y, z));
		return s.isSolid() ? y : -1;
	}

	private static void put(WorldGenLevel level, BlockPos pos, BlockState state) {
		if (pos.getY() <= level.getMinBuildHeight() || pos.getY() >= level.getMaxBuildHeight()) return;
		level.setBlock(pos, state, 2);
	}

	// ------------------------------------------------------------------ ruins
	static final class Ruin extends Feature<SimpleBlockConfiguration> {
		Ruin() {
			super(SimpleBlockConfiguration.CODEC);
		}

		@Override
		public boolean place(FeaturePlaceContext<SimpleBlockConfiguration> ctx) {
			WorldGenLevel level = ctx.level();
			RandomSource r = ctx.random();
			BlockPos o = ctx.origin();
			if (ground(level, o.getX(), o.getZ()) < 0) return false;
			int kind = r.nextInt(3);
			if (kind == 0) arch(ctx, level, r, o);
			else if (kind == 1) wall(ctx, level, r, o);
			else ring(ctx, level, r, o);
			// rubble
			for (int i = 0; i < 6 + r.nextInt(6); i++) {
				int x = o.getX() + r.nextInt(13) - 6, z = o.getZ() + r.nextInt(13) - 6;
				int g = ground(level, x, z);
				if (g >= 0) put(level, new BlockPos(x, g + 1, z), ctx.config().toPlace().getState(r, new BlockPos(x, g + 1, z)));
			}
			return true;
		}

		/** A pillar rising from the ground, sunk 2 blocks into it, with a broken (random) top. */
		private void pillar(FeaturePlaceContext<SimpleBlockConfiguration> ctx, WorldGenLevel level, RandomSource r, int x, int z, int height) {
			int g = ground(level, x, z);
			if (g < 0) return;
			for (int y = g - 2; y <= g + height; y++) {
				BlockPos p = new BlockPos(x, y, z);
				put(level, p, ctx.config().toPlace().getState(r, p));
			}
		}

		private void arch(FeaturePlaceContext<SimpleBlockConfiguration> ctx, WorldGenLevel level, RandomSource r, BlockPos o) {
			boolean alongX = r.nextBoolean();
			int half = 2 + r.nextInt(2), h = 5 + r.nextInt(4);
			int g = ground(level, o.getX(), o.getZ());
			int top = g + h;
			for (int s = -1; s <= 1; s += 2) {
				for (int t = 0; t < 2; t++) { // two-thick legs
					int x = o.getX() + (alongX ? s * half : t), z = o.getZ() + (alongX ? t : s * half);
					int lg = ground(level, x, z);
					if (lg < 0) continue;
					int legTop = (s == 1 && r.nextInt(3) == 0) ? top - 2 - r.nextInt(3) : top; // one leg sometimes broken
					for (int y = lg - 2; y <= legTop; y++) {
						BlockPos p = new BlockPos(x, y, z);
						put(level, p, ctx.config().toPlace().getState(r, p));
					}
				}
			}
			// the span, with a gap where it fell
			int gap = r.nextInt(2 * half + 1) - half;
			for (int i = -half; i <= half; i++) {
				if (Math.abs(i - gap) <= r.nextInt(2) && r.nextBoolean()) continue;
				for (int t = 0; t < 2; t++) {
					int x = o.getX() + (alongX ? i : t), z = o.getZ() + (alongX ? t : i);
					int bump = Math.abs(i) < half ? 1 : 0;
					for (int y = top; y <= top + bump; y++) {
						BlockPos p = new BlockPos(x, y, z);
						put(level, p, ctx.config().toPlace().getState(r, p));
					}
				}
			}
		}

		private void wall(FeaturePlaceContext<SimpleBlockConfiguration> ctx, WorldGenLevel level, RandomSource r, BlockPos o) {
			boolean alongX = r.nextBoolean();
			int len = 3 + r.nextInt(3);
			int h = 2 + r.nextInt(3);
			for (int i = -len; i <= len; i++) {
				h = Math.max(0, Math.min(7, h + r.nextInt(3) - 1));
				if (r.nextInt(6) == 0) continue; // a breach
				int x = o.getX() + (alongX ? i : 0), z = o.getZ() + (alongX ? 0 : i);
				pillar(ctx, level, r, x, z, h);
			}
		}

		private void ring(FeaturePlaceContext<SimpleBlockConfiguration> ctx, WorldGenLevel level, RandomSource r, BlockPos o) {
			int n = 5 + r.nextInt(3);
			double rad = 4 + r.nextDouble() * 1.5;
			for (int i = 0; i < n; i++) {
				double a = Math.PI * 2 * i / n;
				int x = o.getX() + (int) Math.round(Math.cos(a) * rad), z = o.getZ() + (int) Math.round(Math.sin(a) * rad);
				pillar(ctx, level, r, x, z, r.nextInt(4) == 0 ? 0 : 2 + r.nextInt(6));
			}
			// an altar stone in the middle
			int g = ground(level, o.getX(), o.getZ());
			if (g >= 0) put(level, o.atY(g + 1), ctx.config().toPlace().getState(r, o.atY(g + 1)));
		}
	}

	// ------------------------------------------------------------------ the bones of a dead giant
	static final class Ribcage extends Feature<NoneFeatureConfiguration> {
		Ribcage() {
			super(NoneFeatureConfiguration.CODEC);
		}

		private static BlockState bone(Direction.Axis axis) {
			return DomainBlocks.DEMON_BONE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
		}

		@Override
		public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
			WorldGenLevel level = ctx.level();
			RandomSource r = ctx.random();
			BlockPos o = ctx.origin();
			int g0 = ground(level, o.getX(), o.getZ());
			if (g0 < 0) return false;
			boolean alongX = r.nextBoolean();
			Direction.Axis spineAxis = alongX ? Direction.Axis.X : Direction.Axis.Z;
			Direction.Axis across = alongX ? Direction.Axis.Z : Direction.Axis.X;
			int len = 5 + r.nextInt(2); // spine runs -len..len
			int sign = r.nextBoolean() ? 1 : -1;
			// spine, half sunk in the ash
			for (int i = -len; i <= len; i++) {
				int x = o.getX() + (alongX ? i : 0), z = o.getZ() + (alongX ? 0 : i);
				int g = ground(level, x, z);
				if (g < 0) continue;
				put(level, new BlockPos(x, g, z), bone(spineAxis));
			}
			// ribs: rise from the spine on both sides and curve inward, tips left open (like a real ribcage); some snapped off
			for (int i = -len + 2; i <= len - 1; i += 3) {
				double size = 1.0 - (i * sign + len) / (double) (2 * len) * 0.45; // bigger toward the skull end
				int rad = (int) Math.round(3 + 2 * size), h = (int) Math.round(5 + 4 * size);
				int brokenSide = r.nextInt(3) == 0 ? (r.nextBoolean() ? 1 : -1) : 0;
				int g = ground(level, o.getX() + (alongX ? i : 0), o.getZ() + (alongX ? 0 : i));
				if (g < 0) continue;
				for (int s = -1; s <= 1; s += 2) {
					double end = brokenSide == s ? 0.22 : 0.42; // fraction of a half-turn: 0.5 would meet at the top
					BlockPos last = null;
					for (int k = 0; k <= 20; k++) {
						double a = Math.PI * end * k / 20.0;
						int off = s * (int) Math.round(Math.cos(a) * rad);
						int y = g + (int) Math.round(Math.sin(a) * h);
						BlockPos p = alongX ? new BlockPos(o.getX() + i, y, o.getZ() + off) : new BlockPos(o.getX() + off, y, o.getZ() + i);
						if (p.equals(last)) continue;
						last = p;
						put(level, p, bone(Math.sin(a) > 0.85 ? across : Direction.Axis.Y));
					}
					// the rib's foot digs into the ground
					int x = o.getX() + (alongX ? i : s * rad), z = o.getZ() + (alongX ? s * rad : i);
					int fg = ground(level, x, z);
					if (fg >= 0) for (int y = fg; y <= g; y++) put(level, new BlockPos(x, y, z), bone(Direction.Axis.Y));
				}
			}
			// the skull at the head end: a hollow 3x3x3 with eye sockets and two horns
			int hx = o.getX() + (alongX ? sign * (len + 2) : 0), hz = o.getZ() + (alongX ? 0 : sign * (len + 2));
			int hg = ground(level, hx, hz);
			if (hg >= 0) {
				for (int dx = -1; dx <= 1; dx++)
					for (int dy = 0; dy <= 2; dy++)
						for (int dz = -1; dz <= 1; dz++) {
							BlockPos p = new BlockPos(hx + dx, hg + dy, hz + dz);
							boolean inside = dx == 0 && dz == 0 && dy == 1;
							put(level, p, inside ? Blocks.AIR.defaultBlockState() : bone(Direction.Axis.Y));
						}
				// eye sockets glow with embers
				int fx = alongX ? hx + sign : hx, fz = alongX ? hz : hz + sign;
				for (int s = -1; s <= 1; s += 2) {
					BlockPos eye = alongX ? new BlockPos(fx, hg + 1, fz + s) : new BlockPos(fx + s, hg + 1, fz);
					put(level, eye, DomainBlocks.EMBER_VENT.defaultBlockState());
				}
				for (int s = -1; s <= 1; s += 2) {
					for (int k = 0; k < 3; k++) {
						BlockPos horn = alongX ? new BlockPos(hx - sign * k / 2, hg + 3 + k, hz + s * (1 + k / 2))
								: new BlockPos(hx + s * (1 + k / 2), hg + 3 + k, hz - sign * k / 2);
						put(level, horn, bone(Direction.Axis.Y));
					}
				}
			}
			return true;
		}
	}
}
