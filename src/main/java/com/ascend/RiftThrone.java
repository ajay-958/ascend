package com.ascend;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * 2.35: the Rift Throne, Kamish's own realm. A broken floating arena in a void of rift light: a ringed sigil floor,
 * broken pillars crowned with rift crystals, a black throne at the north end where Kamish sits, an exit portal at the
 * south end, and debris drifting all around. Reached with the Calamity Key once the Final Quest is done.
 * Walk toward the throne and Kamish rises. Leave through the exit portal (or the key) at any time; a fatal blow here
 * pulls you out instead of killing you.
 */
public final class RiftThrone {
	private RiftThrone() {}

	public static final ResourceKey<Level> THRONE = ResourceKey.create(Registries.DIMENSION, Ascend.id("rift_throne"));
	private static final int Y = 100, R = 26;
	private static final BlockPos SEAT = new BlockPos(0, Y + 3, -21); // on the dais, in front of the throne
	private static final Vec3 EXIT = new Vec3(0.5, Y + 1, 22.5);
	private static final Vec3 ARRIVE = new Vec3(0.5, Y + 1, 18.5);
	private static long lastDefeat = -100000;

	public static boolean isThrone(Level level) {
		return level.dimension() == THRONE;
	}

	public static void travel(ServerPlayer p) {
		if (isThrone(p.level())) {
			leave(p);
			return;
		}
		ServerLevel throne = p.server.getLevel(THRONE);
		if (throne == null) {
			Fx.system(p, "[Error]", "The Rift Throne dimension is missing.", Fx.RED);
			return;
		}
		PlayerData d = Progress.data(p);
		d.throneReturnDim = p.level().dimension().location().toString();
		d.throneReturnX = p.getX();
		d.throneReturnY = p.getY();
		d.throneReturnZ = p.getZ();
		Shadows.recallAll(p, false);
		build(throne);
		p.teleportTo(throne, ARRIVE.x, ARRIVE.y, ARRIVE.z, Set.of(), 180f, 0);
		Fx.sound(p, SoundEvents.PORTAL_TRAVEL, 0.4f, 0.5f);
		Fx.system(p, "[The Rift Throne]", "Something vast sits at the far end of the arena. Walk toward it when you are ready. "
				+ "The portal behind you leads home.", 0xFFFF3CC8);
	}

	public static void leave(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		ServerLevel target = null;
		if (!d.throneReturnDim.isEmpty()) {
			ResourceLocation loc = ResourceLocation.tryParse(d.throneReturnDim);
			if (loc != null) target = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, loc));
		}
		Shadows.recallAll(p, false);
		if (target == null || isThrone(target)) {
			target = p.server.overworld();
			BlockPos spawn = target.getSharedSpawnPos();
			p.teleportTo(target, spawn.getX() + 0.5, spawn.getY() + 1, spawn.getZ() + 0.5, Set.of(), p.getYRot(), 0);
		} else {
			p.teleportTo(target, d.throneReturnX, d.throneReturnY, d.throneReturnZ, Set.of(), p.getYRot(), 0);
		}
		Fx.sound(p, SoundEvents.PORTAL_TRAVEL, 0.3f, 1.4f);
		Fx.system(p, "[System]", "You have left the Rift Throne.", Fx.BLUE);
	}

	/** A fatal blow on the Throne: the System pulls you out (you keep everything). Returns false to cancel the death. */
	public static boolean emergencyReturn(ServerPlayer p) {
		p.setHealth(Math.max(2f, p.getMaxHealth() * 0.2f));
		p.clearFire();
		p.removeAllEffects();
		Combat.give(p, MobEffects.WEAKNESS, 20 * 60, 0);
		Combat.give(p, MobEffects.DAMAGE_RESISTANCE, 40, 4);
		Fx.system(p, "[Emergency Return]", "The System tore you out of the Rift Throne before you fell. Kamish waits.", Fx.RED);
		Fx.sound(p, SoundEvents.TOTEM_USE, 0.6f, 0.6f);
		Fx.later(1, () -> {
			if (isThrone(p.level())) leave(p);
		});
		return false;
	}

	/** Every 10 ticks: Kamish rises when someone walks toward the throne; the exit portal takes you home. */
	public static void tick(MinecraftServer server, long tick) {
		if (tick % 10 != 5) return;
		ServerLevel level = server.getLevel(THRONE);
		if (level == null || level.players().isEmpty()) return;
		Rifts.ensure(level, "throne_exit", EXIT, 0xFFFF3CC8, 1.3f);
		int maxTier = 0;
		boolean approach = false;
		for (ServerPlayer p : level.players()) {
			if (p.getY() < Y - 40) { // fell off the edge: back onto the arena
				p.teleportTo(level, ARRIVE.x, ARRIVE.y, ARRIVE.z, Set.of(), 180f, 0);
				p.fallDistance = 0;
				Fx.bar(p, "The rift throws you back onto the arena.", 0xFFFF3CC8);
				continue;
			}
			double dx = p.getX() - EXIT.x, dz = p.getZ() - EXIT.z, dy = p.getY() - EXIT.y;
			if (dx * dx + dz * dz < 1.8 * 1.8 && dy > -1 && dy < 3) {
				leave(p);
				continue;
			}
			maxTier = Math.max(maxTier, Progress.data(p).calamityTier);
			if (!p.isSpectator() && !p.isCreative() && p.getZ() < 12 && p.distanceToSqr(0, Y, 0) < 30 * 30) approach = true;
		}
		if (approach && !WorldBoss.active() && level.getGameTime() - lastDefeat > 20 * 120) {
			if (!WorldBoss.startThrone(level, SEAT, maxTier))
				for (ServerPlayer p : level.players()) Fx.bar(p, "The throne is empty: Kamish is out hunting in the Overworld.", Fx.RED);
		}
	}

	public static void onBossDefeated(ServerLevel level) {
		lastDefeat = level.getGameTime();
		for (ServerPlayer p : level.players())
			Fx.system(p, "[The Rift Throne]", "The throne is empty for now. The portal at the south end leads home.", 0xFFFFD27A);
	}

	// ================================================================ the arena

	private static void set(ServerLevel l, int x, int y, int z, BlockState s) {
		l.setBlock(new BlockPos(x, y, z), s, 2);
	}

	private static void set(ServerLevel l, int x, int y, int z, Block b) {
		set(l, x, y, z, b.defaultBlockState());
	}

	public static void build(ServerLevel l) {
		AscendWorld w = AscendWorld.get(l.getServer());
		if (w.throneBuilt) return;
		w.throneBuilt = true;
		w.setDirty();
		RandomSource r = RandomSource.create(9161);
		for (int cx = -5; cx <= 5; cx++) for (int cz = -5; cz <= 5; cz++) l.getChunk(cx, cz);
		Block scar = Content.GATE_SCAR_STONE, mana = Content.MANA_ORE;
		// the island: a disc that tapers into a jagged root underneath
		for (int x = -R - 1; x <= R + 1; x++) {
			for (int z = -R - 1; z <= R + 1; z++) {
				double d = Math.sqrt(x * x + z * z) + (r.nextDouble() - 0.5) * 1.4;
				if (d > R) continue;
				if (d > R - 2.5 && r.nextFloat() < 0.25f) continue; // a broken, crumbling edge
				int depth = (int) (Math.pow(1 - d / (R + 1), 0.6) * 20) + r.nextInt(3);
				for (int y = Y - depth; y < Y; y++) set(l, x, y, z, y > Y - 3 ? Blocks.POLISHED_BLACKSTONE : r.nextFloat() < 0.15f ? Blocks.CRYING_OBSIDIAN : Blocks.BLACKSTONE);
				// the floor: a ringed sigil
				double dd = Math.sqrt(x * x + z * z);
				double ang = Math.atan2(z, x);
				Block top;
				if (dd < 3) top = Blocks.CRYING_OBSIDIAN;
				else if (dd < 4) top = Blocks.OBSIDIAN;
				else if (Math.abs(dd - 9) < 0.6 || Math.abs(dd - 17) < 0.6) top = Blocks.POLISHED_BLACKSTONE_BRICKS;
				else if (dd > 9 && dd < 17 && Math.abs(Math.sin(ang * 4)) < 0.08) top = Blocks.CRYING_OBSIDIAN; // eight spokes
				else if (r.nextFloat() < 0.12f) top = scar;
				else if (r.nextFloat() < 0.02f) top = mana;
				else top = r.nextFloat() < 0.5f ? Blocks.POLISHED_BLACKSTONE : Blocks.BLACKSTONE;
				set(l, x, Y, z, top);
			}
		}
		// eight broken pillars round the rim, crowned with rift crystals
		for (int i = 0; i < 8; i++) {
			double a = i * Math.PI / 4 + Math.PI / 8;
			int px = (int) Math.round(Math.cos(a) * (R - 4)), pz = (int) Math.round(Math.sin(a) * (R - 4));
			if (pz < -16 && Math.abs(px) < 8) continue; // keep the throne clear
			int h = 6 + r.nextInt(9);
			for (int y = Y + 1; y <= Y + h; y++)
				for (int ox = 0; ox <= 1; ox++) for (int oz = 0; oz <= 1; oz++)
					if (y < Y + h || r.nextFloat() < 0.6f)
						set(l, px + ox, y, pz + oz, y % 4 == 0 ? Blocks.CRYING_OBSIDIAN : Blocks.POLISHED_BLACKSTONE_BRICKS);
			Block crystal = PropBlocks.byId("rift_shard");
			if (crystal != null) set(l, px, Y + h + 1, pz, crystal);
		}
		// the throne: a three-step dais, a black seat, a tall horned back with crying obsidian veins
		for (int x = -6; x <= 6; x++) for (int z = -26; z <= -17; z++) {
			int step = z <= -22 ? 3 : z <= -20 ? 2 : 1;
			if (Math.abs(x) > 3 + step) continue;
			for (int y = Y + 1; y <= Y + step; y++) set(l, x, y, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
		}
		for (int x = -2; x <= 2; x++) {
			for (int y = Y + 3; y <= Y + 11; y++) set(l, x, y, -24, (x == 0 && y > Y + 4) || y == Y + 8 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN);
			set(l, x, Y + 3, -22, Blocks.OBSIDIAN);
			set(l, x, Y + 3, -23, Blocks.OBSIDIAN);
		}
		for (int s = -1; s <= 1; s += 2) { // horns sweeping up from the throne's back
			for (int k = 0; k < 7; k++) set(l, s * (3 + k / 2), Y + 9 + k, -24, k % 3 == 2 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN);
			set(l, s * 3, Y + 4, -22, Blocks.OBSIDIAN); // armrests
			set(l, s * 3, Y + 4, -23, Blocks.OBSIDIAN);
			Block c = PropBlocks.byId("rift_shard");
			if (c != null) set(l, s * 5, Y + 3, -20, c);
		}
		// the exit portal's pad at the south end
		for (int x = -2; x <= 2; x++) for (int z = 20; z <= 24; z++) {
			double d = Math.sqrt(x * x + (z - 22) * (z - 22));
			if (d <= 2.4) set(l, x, Y, z, d < 1.2 ? Blocks.AMETHYST_BLOCK : Blocks.CRYING_OBSIDIAN);
		}
		// debris drifting in the void
		for (int i = 0; i < 18; i++) {
			double a = r.nextDouble() * Math.PI * 2, dist = 34 + r.nextDouble() * 26;
			int cx = (int) (Math.cos(a) * dist), cz = (int) (Math.sin(a) * dist), cy = Y - 12 + r.nextInt(28);
			int rad = 1 + r.nextInt(3);
			for (int x = -rad; x <= rad; x++) for (int y = -rad; y <= rad / 2; y++) for (int z = -rad; z <= rad; z++)
				if (x * x + y * y * 2 + z * z <= rad * rad + 1 && r.nextFloat() < 0.85f)
					set(l, cx + x, cy + y, cz + z, r.nextFloat() < 0.2f ? Blocks.CRYING_OBSIDIAN : r.nextFloat() < 0.5f ? Blocks.OBSIDIAN : Blocks.BLACKSTONE);
			if (r.nextBoolean()) set(l, cx, cy + rad / 2 + 1, cz, Blocks.AMETHYST_CLUSTER);
		}
	}
}
