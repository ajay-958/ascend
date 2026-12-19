package com.ascend;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Dungeon traps. Each one is telegraphed (smoke, a click, a visible tile) so you can dodge it,
 * hits for a little, and switches off once its room is cleared. They only hurt players.
 */
public final class Traps {
	private Traps() {}

	public enum Kind { SPIKES, FLAME, ARROWS, GAS }

	static final class Trap {
		final Kind kind;
		final BlockPos pos;     // the tile (or the dispenser for arrows)
		final Direction facing; // arrows: which way they fly
		final int offset;       // so traps in one room don't fire in sync
		int cooldown;

		Trap(Kind kind, BlockPos pos, Direction facing, int offset) {
			this.kind = kind;
			this.pos = pos;
			this.facing = facing;
			this.offset = offset;
		}
	}

	/** Which traps each dungeon rank uses (E..S). */
	static Kind[] kindsFor(int rank) {
		return switch (rank) {
			case 0 -> new Kind[]{Kind.SPIKES};
			case 1 -> new Kind[]{Kind.SPIKES, Kind.GAS};
			case 2 -> new Kind[]{Kind.SPIKES, Kind.ARROWS};
			case 3 -> new Kind[]{Kind.SPIKES, Kind.ARROWS, Kind.FLAME};
			case 4 -> new Kind[]{Kind.FLAME, Kind.SPIKES, Kind.FLAME};
			default -> new Kind[]{Kind.FLAME, Kind.ARROWS, Kind.GAS, Kind.SPIKES};
		};
	}

	/** Place the trap blocks for one room and return the traps. Claims the tiles so decorations avoid them. */
	static List<Trap> place(DungeonDecor.Ctx c, int minX, int minZ, int maxX, int maxZ, int rank, int count) {
		List<Trap> out = new ArrayList<>();
		RandomSource r = c.r;
		Kind[] kinds = kindsFor(rank);
		int floor = c.floor;
		for (int i = 0, tries = 0; i < count && tries < 30; tries++) {
			Kind k = kinds[r.nextInt(kinds.length)];
			if (k == Kind.ARROWS) {
				// a dispenser in the north or south wall, shooting across the room
				boolean north = r.nextBoolean();
				int x = minX + 3 + r.nextInt(maxX - minX - 5);
				int z = north ? minZ : maxZ;
				Direction dir = north ? Direction.SOUTH : Direction.NORTH;
				if (!c.free(x, z) || !c.level.getBlockState(new BlockPos(x, floor + 2, z + dir.getStepZ())).isAir()) continue;
				c.set(x, floor + 2, z, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, dir));
				c.claim(x, z);
				c.claim(x, z + dir.getStepZ()); // keep the line of fire clear of props
				out.add(new Trap(k, new BlockPos(x, floor + 2, z), dir, r.nextInt(60)));
				i++;
				continue;
			}
			int x = minX + 3 + r.nextInt(maxX - minX - 5);
			int z = minZ + 3 + r.nextInt(maxZ - minZ - 5);
			int cx = (minX + maxX) / 2, cz = (minZ + maxZ) / 2;
			boolean layout = (Math.abs(x - cx) <= 3 && Math.abs(z - cz) <= 3) || z == cz || z == minZ + 4 || z == maxZ - 4; // pool / altar / carpet / pillar rows
			if (!c.level.getBlockState(new BlockPos(x, floor + 1, z)).isAir()) continue; // inside a shaped room's wall
			if (layout || !c.free(x, z) || !c.free(x + 1, z) || !c.free(x - 1, z)) continue;
			switch (k) {
				case SPIKES -> c.set(x, floor + 1, z, Blocks.POLISHED_BLACKSTONE_PRESSURE_PLATE);
				case FLAME -> c.set(x, floor, z, Blocks.MAGMA_BLOCK);
				case GAS -> c.set(x, floor, z, Blocks.MOSS_BLOCK);
				default -> { }
			}
			c.claim(x, z);
			out.add(new Trap(k, new BlockPos(x, floor + 1, z), Direction.UP, r.nextInt(100)));
			i++;
		}
		return out;
	}

	/** Run one room's traps. Called every tick while the room isn't cleared and someone is inside. */
	static void tick(ServerLevel level, List<Trap> traps, List<ServerPlayer> inRoom, int rank, long tick) {
		for (Trap t : traps) {
			if (t.cooldown > 0) t.cooldown--;
			switch (t.kind) {
				case SPIKES -> spikes(level, t, inRoom, rank);
				case FLAME -> flame(level, t, inRoom, rank, tick);
				case ARROWS -> arrows(level, t, inRoom, rank, tick);
				case GAS -> gas(level, t, inRoom, tick);
			}
		}
	}

	private static Vec3 top(BlockPos p) {
		return new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
	}

	private static void spikes(ServerLevel level, Trap t, List<ServerPlayer> players, int rank) {
		if (t.cooldown > 0) return;
		for (ServerPlayer p : players) {
			if (p.getBlockX() != t.pos.getX() || p.getBlockZ() != t.pos.getZ() || Math.abs(p.getY() - t.pos.getY()) > 0.6) continue;
			t.cooldown = 40;
			Vec3 at = top(t.pos);
			level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 0.2, at.z, 25, 0.3, 0.1, 0.3, 0.5);
			Fx.sound(level, at, SoundEvents.ANVIL_PLACE, 0.5f, 1.7f);
			Fx.sound(level, at, SoundEvents.TRIDENT_HIT, 0.8f, 0.8f);
			p.hurt(level.damageSources().cactus(), 2 + rank);
			p.setDeltaMovement(p.getDeltaMovement().x, 0.45, p.getDeltaMovement().z);
			p.hurtMarked = true;
			Fx.bar(p, "Spike trap!", Fx.RED);
			return;
		}
	}

	private static void flame(ServerLevel level, Trap t, List<ServerPlayer> players, int rank, long tick) {
		int phase = (int) ((tick + t.offset) % 100);
		Vec3 at = top(t.pos);
		if (phase >= 60 && phase < 80 && phase % 4 == 0) {
			level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.1, at.z, 3, 0.15, 0.05, 0.15, 0.01);
		} else if (phase >= 80) {
			if (phase == 80) Fx.sound(level, at, SoundEvents.FIRECHARGE_USE, 0.8f, 0.7f);
			if (phase % 2 == 0) {
				level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 1.0, at.z, 12, 0.15, 0.9, 0.15, 0.02);
				level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.2, at.z, 1, 0.1, 0.1, 0.1, 0);
			}
			for (ServerPlayer p : players) {
				double dx = p.getX() - at.x, dz = p.getZ() - at.z;
				if (dx * dx + dz * dz > 0.9 || p.getY() > at.y + 2.5 || p.getY() < at.y - 0.6) continue;
				p.igniteForSeconds(3);
				if (t.cooldown == 0) {
					t.cooldown = 10;
					p.hurt(level.damageSources().inFire(), 1 + rank / 2f);
				}
			}
		}
	}

	private static void arrows(ServerLevel level, Trap t, List<ServerPlayer> players, int rank, long tick) {
		if (players.isEmpty()) return;
		int phase = (int) ((tick + t.offset) % 60);
		Vec3 front = Vec3.atCenterOf(t.pos).add(t.facing.getStepX() * 0.7, 0, t.facing.getStepZ() * 0.7);
		if (phase == 50) {
			level.sendParticles(ParticleTypes.SMOKE, front.x, front.y, front.z, 6, 0.1, 0.1, 0.1, 0.01);
			Fx.sound(level, front, SoundEvents.DISPENSER_FAIL, 0.6f, 1.6f); // the click before it fires
		}
		if (phase != 0) return;
		// aim at the closest player in front of the dispenser
		ServerPlayer target = null;
		double best = Double.MAX_VALUE;
		for (ServerPlayer p : players) {
			Vec3 to = p.position().subtract(front);
			if (to.x * t.facing.getStepX() + to.z * t.facing.getStepZ() <= 0) continue;
			double d = to.lengthSqr();
			if (d < best) {
				best = d;
				target = p;
			}
		}
		if (target == null) return;
		Arrow arrow = new Arrow(level, front.x, front.y, front.z, new ItemStack(Items.ARROW), null);
		Vec3 aim = target.getEyePosition().subtract(front);
		arrow.shoot(aim.x, aim.y + aim.horizontalDistance() * 0.08, aim.z, 1.6f, 4f);
		arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
		arrow.setBaseDamage(1.5 + rank * 0.4);
		level.addFreshEntity(arrow);
		Fx.sound(level, front, SoundEvents.DISPENSER_LAUNCH, 0.8f, 1.2f);
	}

	private static void gas(ServerLevel level, Trap t, List<ServerPlayer> players, long tick) {
		int phase = (int) ((tick + t.offset) % 140);
		Vec3 at = top(t.pos);
		if (phase >= 100 && phase < 120 && phase % 5 == 0) {
			level.sendParticles(ParticleTypes.SNEEZE, at.x, at.y + 0.1, at.z, 4, 0.3, 0.05, 0.3, 0.01);
		}
		if (phase != 120 || players.isEmpty()) return;
		AreaEffectCloud cloud = new AreaEffectCloud(level, at.x, at.y, at.z);
		cloud.setRadius(2.2f);
		cloud.setRadiusPerTick(-0.01f);
		cloud.setDuration(80);
		cloud.setWaitTime(0);
		cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
		level.addFreshEntity(cloud);
		Fx.sound(level, at, SoundEvents.BREWING_STAND_BREW, 0.8f, 0.6f);
	}
}
