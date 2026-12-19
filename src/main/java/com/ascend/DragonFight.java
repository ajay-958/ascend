package com.ascend;

import com.ascend.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.24: a harder, better-looking Ender Dragon (its new body is drawn client-side by DragonBody).
 * <ul>
 *   <li>Scaled to the strongest hunter in the End when the fight starts: 1500 + 50 per level HP, and its hits grow
 *       with that level too.</li>
 *   <li>Every ~9 s one of: <b>Void Meteors</b> (warning circles, then blasts that leave dragon's breath),
 *       <b>Wing Tempest</b> (knocks everyone near it away), and below 66% <b>Call of the Dragonkin</b>.</li>
 *   <li>At 33%: <b>Ender Wrath</b> - it roars, three End Crystals re-form on the pillars, and its attacks come faster.</li>
 *   <li>Death: big XP and Gold to everyone in the End, a Dragon Heartscale (+3 stat points), and gear.</li>
 * </ul>
 * The arena also changes once (first visit): a glowing rune circle round the portal, void spires between the
 * pillars, and crying-obsidian bands on the pillar tops.
 */
public final class DragonFight {
	private DragonFight() {}

	public static final String TAG = "ascend_dragon";
	private static int clock;

	private static int power(EnderDragon d) {
		for (String t : d.getTags()) if (t.startsWith(TAG + ":")) {
			try {
				return Integer.parseInt(t.substring(TAG.length() + 1));
			} catch (NumberFormatException ignored) {
			}
		}
		return 0;
	}

	private static boolean wrath(EnderDragon d) {
		return d.getTags().contains(TAG + "_wrath");
	}

	/** Damage multiplier for the dragon's own hits on players. */
	public static float damageMult(Entity attacker) {
		if (!(attacker instanceof EnderDragon d)) return 1f;
		return 1f + power(d) * 0.04f + (wrath(d) ? 0.3f : 0f);
	}

	public static void tick(MinecraftServer server, long tick) {
		ServerLevel end = server.getLevel(Level.END);
		if (end == null || tick % 5 != 0) return;
		if (tick % 40 == 0) arena(end);
		List<? extends EnderDragon> dragons = end.getDragons();
		if (dragons.isEmpty()) return;
		EnderDragon d = dragons.get(0);
		if (!d.isAlive() || d.dragonDeathTime > 0) return;
		List<ServerPlayer> players = near(end, Vec3.ZERO.add(0, 64, 0), 200);
		if (players.isEmpty()) return;
		if (power(d) == 0) empower(end, d, players);
		if (!wrath(d) && d.getHealth() < d.getMaxHealth() * 0.33f) enderWrath(end, d, players);
		clock++;
		int period = wrath(d) ? 26 : 36; // in 5-tick steps
		if (clock % period != 0) return;
		ServerPlayer target = players.get(end.random.nextInt(players.size()));
		int roll = end.random.nextInt(d.getHealth() < d.getMaxHealth() * 0.66f ? 3 : 2);
		switch (roll) {
			case 0 -> meteors(end, d, players);
			case 1 -> {
				if (d.distanceTo(target) < 40) tempest(end, d);
				else meteors(end, d, players);
			}
			default -> dragonkin(end, d, players);
		}
	}

	private static List<ServerPlayer> near(ServerLevel level, Vec3 at, double r) {
		List<ServerPlayer> out = new ArrayList<>();
		for (ServerPlayer p : level.players())
			if (p.isAlive() && !p.isSpectator() && !p.isCreative() && Math.hypot(p.getX() - at.x, p.getZ() - at.z) < r) out.add(p);
		return out;
	}

	private static void empower(ServerLevel end, EnderDragon d, List<ServerPlayer> players) {
		int lvl = 1;
		for (ServerPlayer p : players) lvl = Math.max(lvl, Progress.data(p).level);
		double hp = 1500 + 50.0 * lvl;
		Progress.set(d, Attributes.MAX_HEALTH, Ascend.id("dragon_hp"), hp - d.getAttributeBaseValue(Attributes.MAX_HEALTH), AttributeModifier.Operation.ADD_VALUE);
		d.setHealth(d.getMaxHealth());
		d.addTag(TAG + ":" + lvl);
		for (ServerPlayer p : end.players()) {
			Progress.bigTitle(p, "THE ENDER DRAGON", "The ruler of the End has noticed you", 0xFFB070FF);
			Fx.letterbox(p, 60);
		}
		Fx.sound(end, d.position(), SoundEvents.ENDER_DRAGON_GROWL, 4f, 0.6f);
		Anims.play(d, Anim.ROAR);
	}

	private static void warn(ServerLevel level, Vec3 at, double r) {
		Vfx.warn(level, at, r, 0xC060FF, 40);
	}

	/** Void Meteors: circles under every hunter (and a few around them), then blasts that leave dragon's breath. */
	private static void meteors(ServerLevel level, EnderDragon d, List<ServerPlayer> players) {
		Anims.play(d, Anim.CAST);
		List<Vec3> spots = new ArrayList<>();
		for (ServerPlayer p : players) {
			spots.add(p.position());
			for (int i = 0; i < 2; i++) spots.add(p.position().add(level.random.nextDouble() * 12 - 6, 0, level.random.nextDouble() * 12 - 6));
		}
		for (ServerPlayer p : players) Fx.bar(p, "Void Meteors! Get out of the circles!", 0xFFC060FF);
		Fx.sound(level, d.position(), SoundEvents.ENDER_DRAGON_GROWL, 3f, 1.3f);
		for (Vec3 s0 : spots) {
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(s0.x), (int) Math.floor(s0.z));
			Vec3 s = new Vec3(s0.x, y, s0.z);
			warn(level, s, 3);
			Fx.later(30, () -> {
				for (int k = 0; k < 10; k++) level.sendParticles(ParticleTypes.DRAGON_BREATH, s.x, s.y + 12 - k, s.z, 6, 0.3, 0.2, 0.3, 0.01);
			});
			Fx.later(36, () -> {
				level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, s.x, s.y + 0.5, s.z, 1, 0, 0, 0, 0);
				Fx.sound(level, s, SoundEvents.GENERIC_EXPLODE.value(), 2f, 0.7f);
				float dmg = 8 + power(d) * 0.35f;
				for (ServerPlayer p : near(level, s, 3.2)) {
					if (Math.abs(p.getY() - s.y) > 4) continue;
					p.hurt(d.damageSources().indirectMagic(d, d), dmg);
					p.setDeltaMovement(p.getDeltaMovement().add(0, 0.7, 0));
					p.hurtMarked = true;
				}
				AreaEffectCloud cloud = new AreaEffectCloud(level, s.x, s.y, s.z);
				cloud.setOwner(d);
				cloud.setParticle(ParticleTypes.DRAGON_BREATH);
				cloud.setRadius(2.5f);
				cloud.setDuration(100);
				cloud.setRadiusPerTick(-0.01f);
				cloud.addEffect(new MobEffectInstance(MobEffects.HARM, 1, 1));
				level.addFreshEntity(cloud);
			});
		}
	}

	/** Wing Tempest: a huge beat of the wings. */
	private static void tempest(ServerLevel level, EnderDragon d) {
		Anims.play(d, Anim.ROAR);
		Fx.sound(level, d.position(), SoundEvents.ENDER_DRAGON_FLAP, 4f, 0.5f);
		Fx.particles(level, ParticleTypes.CLOUD, d.position(), 120, 6, 0.6);
		for (ServerPlayer p : near(level, d.position(), 28)) {
			Vec3 away = p.position().subtract(d.position()).multiply(1, 0, 1).normalize();
			p.setDeltaMovement(away.x * 2.4, 1.0, away.z * 2.4);
			p.hurtMarked = true;
			p.hurt(d.damageSources().mobAttack(d), 6 + power(d) * 0.2f);
			Fx.impact(p, Fx.IMPACT_VIOLET, 0.6f);
		}
	}

	/** Call of the Dragonkin: they drop out of the sky around the hunters. */
	private static void dragonkin(ServerLevel level, EnderDragon d, List<ServerPlayer> players) {
		Anims.play(d, Anim.ROAR);
		int alive = level.getEntitiesOfClass(Mob.class, d.getBoundingBox().inflate(160), m -> m.getTags().contains(TAG + "_kin")).size();
		if (alive >= 6) {
			meteors(level, d, players);
			return;
		}
		Fx.sound(level, d.position(), SoundEvents.ENDER_DRAGON_GROWL, 4f, 0.8f);
		for (ServerPlayer p : players) Fx.system(p, "[Ender Dragon]", "It calls its kin from the void!", 0xFFC060FF);
		for (int i = 0; i < 3; i++) {
			ServerPlayer t = players.get(level.random.nextInt(players.size()));
			EntityType<?> type = i == 2 ? ModEntities.DRAGONKIN_ARCHER : ModEntities.DRAGONKIN;
			if (!(type.create(level) instanceof Mob m)) continue;
			double a = level.random.nextDouble() * Math.PI * 2;
			double x = t.getX() + Math.cos(a) * 7, z = t.getZ() + Math.sin(a) * 7;
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
			if (y < 10) continue;
			m.moveTo(x, y, z, level.random.nextFloat() * 360, 0);
			m.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), MobSpawnType.MOB_SUMMONED, null);
			Progress.set(m, Attributes.MAX_HEALTH, Ascend.id("kin_hp"), 1 + power(d) * 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			m.setHealth(m.getMaxHealth());
			m.addTag(TAG + "_kin");
			m.setTarget(t);
			level.addFreshEntity(m);
			level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y + 1, z, 40, 0.4, 1, 0.4, 0.1);
		}
	}

	/** Ender Wrath (33%): three End Crystals re-form on the pillars. */
	private static void enderWrath(ServerLevel level, EnderDragon d, List<ServerPlayer> players) {
		d.addTag(TAG + "_wrath");
		Anims.play(d, Anim.ROAR);
		Fx.sound(level, d.position(), SoundEvents.ENDER_DRAGON_GROWL, 5f, 0.5f);
		for (ServerPlayer p : players) {
			Progress.bigTitle(p, "ENDER WRATH", "The crystals answer its call", 0xFFC060FF);
			Fx.impact(p, Fx.IMPACT_VIOLET, 1f);
			Fx.shake(level, p.position(), 4, 1.2f);
		}
		List<SpikeFeature.EndSpike> spikes = new ArrayList<>(SpikeFeature.getSpikesForLevel(level));
		java.util.Collections.shuffle(spikes, new java.util.Random(level.random.nextLong()));
		int made = 0;
		for (SpikeFeature.EndSpike s : spikes) {
			if (made >= 3) break;
			BlockPos top = new BlockPos(s.getCenterX(), s.getHeight(), s.getCenterZ());
			if (!level.getEntitiesOfClass(EndCrystal.class, new net.minecraft.world.phys.AABB(top).inflate(3)).isEmpty()) continue;
			EndCrystal c = EntityType.END_CRYSTAL.create(level);
			if (c == null) continue;
			level.setBlockAndUpdate(top, Blocks.BEDROCK.defaultBlockState());
			c.moveTo(top.getX() + 0.5, top.getY() + 1, top.getZ() + 0.5, 0, 0);
			c.setShowBottom(true);
			level.addFreshEntity(c);
			Fx.particles(level, ParticleTypes.END_ROD, c.position(), 60, 1, 0.2);
			made++;
		}
	}

	public static void onDeath(LivingEntity dead) {
		if (!(dead instanceof EnderDragon d) || !(dead.level() instanceof ServerLevel level)) return;
		int power = Math.max(1, power(d));
		int xp = 8000 + power * 150, gold = 6000 + power * 100;
		for (ServerPlayer p : level.players()) {
			if (p.isSpectator() || Math.hypot(p.getX(), p.getZ()) > 250) continue;
			Progress.giveXp(p, xp);
			Progress.giveGold(p, gold);
			Progress.data(p).dragonSlain = true;
			Progress.data(p).bossKills++;
			give(p, new ItemStack(Content.DRAGON_HEARTSCALE));
			Trophies.award(p, Trophies.Kind.ENDER_DRAGON);
			give(p, new ItemStack(Gear.PRISMATIC_CORE, 4));
			Gear.rollGearDrop(p, p, Gear.MONARCH, 0.3f);
			Gear.rollGearDrop(p, p, Gear.LAIRFORGED, 0.6f);
			Progress.bigTitle(p, "THE ENDER DRAGON FALLS", "+" + xp + " XP  +" + gold + " Gold", 0xFFFFD27A);
			Progress.checkTitles(p);
			Progress.sync(p);
		}
		for (Mob m : level.getEntitiesOfClass(Mob.class, d.getBoundingBox().inflate(200), m -> m.getTags().contains(TAG + "_kin"))) m.kill();
	}

	private static void give(ServerPlayer p, ItemStack s) {
		if (!p.getInventory().add(s)) p.drop(s, false);
	}

	// ================================================================ the arena (once per world)

	private static void arena(ServerLevel end) {
		AscendWorld w = AscendWorld.get(end.getServer());
		if (w.endArenaDone) return;
		boolean someone = false;
		for (ServerPlayer p : end.players()) if (Math.hypot(p.getX(), p.getZ()) < 140) someone = true;
		if (!someone || !end.isLoaded(BlockPos.ZERO) || !end.isLoaded(new BlockPos(48, 64, 48)) || !end.isLoaded(new BlockPos(-48, 64, -48))) return;
		w.endArenaDone = true;
		w.setDirty();
		var r = end.random;
		var voidstone = AbyssBlocks.VOIDSTONE.defaultBlockState();
		var crystal = AbyssBlocks.RIFT_CRYSTAL.defaultBlockState();
		// a rune circle round the exit portal
		for (int x = -15; x <= 15; x++) {
			for (int z = -15; z <= 15; z++) {
				double d = Math.hypot(x, z);
				if (d < 11.5 || d > 13.5) continue;
				int y = end.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
				if (y < 40) continue;
				BlockPos pos = new BlockPos(x, y, z);
				if (!end.getBlockState(pos).is(Blocks.END_STONE)) continue;
				double ang = Math.toDegrees(Math.atan2(z, x)) + 360;
				end.setBlockAndUpdate(pos, (int) ang % 30 < 4 ? crystal : Math.abs(d - 12.5) < 0.5 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : voidstone);
			}
		}
		// void spires between the pillars
		for (int i = 0; i < 10; i++) {
			double a = (i + 0.5) * Math.PI * 2 / 10;
			int x = (int) Math.round(Math.cos(a) * 30), z = (int) Math.round(Math.sin(a) * 30);
			int y = end.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
			if (y < 40) continue;
			int h = 5 + r.nextInt(5);
			for (int k = 0; k < h; k++) {
				int w2 = k < h / 2 ? 1 : 0;
				for (int dx = -w2; dx <= w2; dx++)
					for (int dz = -w2; dz <= w2; dz++)
						if (Math.abs(dx) + Math.abs(dz) <= w2) end.setBlockAndUpdate(new BlockPos(x + dx, y + k, z + dz), k % 3 == 2 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : voidstone);
			}
			end.setBlockAndUpdate(new BlockPos(x, y + h, z), crystal);
		}
		// crying-obsidian bands near the pillar tops
		for (SpikeFeature.EndSpike s : SpikeFeature.getSpikesForLevel(end)) {
			int rad = s.getRadius();
			for (int band : new int[]{s.getHeight() - 4, s.getHeight() - 10}) {
				for (int dx = -rad; dx <= rad; dx++)
					for (int dz = -rad; dz <= rad; dz++) {
						BlockPos p = new BlockPos(s.getCenterX() + dx, band, s.getCenterZ() + dz);
						if (end.getBlockState(p).is(Blocks.OBSIDIAN) && dx * dx + dz * dz >= (rad - 1) * (rad - 1))
							end.setBlockAndUpdate(p, Blocks.CRYING_OBSIDIAN.defaultBlockState());
					}
			}
		}
	}
}
