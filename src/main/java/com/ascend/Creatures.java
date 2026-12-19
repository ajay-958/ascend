package com.ascend;

import com.ascend.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.biome.Biome;

import java.util.Map;

/**
 * Peaceful creatures for The Abyss and the Monarchs' Domain, one kind per biome (their own versions of cows,
 * pigs, chickens and horses). Like vanilla animals they never despawn; this just keeps a few around each player.
 */
public final class Creatures {
	private Creatures() {}

	private record Herd(EntityType<? extends Animal> type, int min, int max) {}

	private static Map<ResourceKey<Biome>, java.util.List<Herd>> HERDS;

	private static ResourceKey<Biome> biome(String name) {
		return ResourceKey.create(Registries.BIOME, Ascend.id(name));
	}

	private static void init() {
		if (HERDS != null) return;
		HERDS = Abyss.withVariants(Map.of(
				biome("crystal_expanse"), java.util.List.of(new Herd(ModEntities.PRISM_STAG, 2, 4), new Herd(ModEntities.SHARDBACK, 1, 2)),
				biome("aurora_tundra"), java.util.List.of(new Herd(ModEntities.FROST_YAK, 2, 4), new Herd(ModEntities.AURORA_BEAR, 1, 2)),
				biome("neon_fungal_forest"), java.util.List.of(new Herd(ModEntities.SHROOMHOG, 2, 4), new Herd(ModEntities.SPORE_TOAD, 1, 3)),
				biome("void_scar"), java.util.List.of(new Herd(ModEntities.VOID_MOTH, 2, 3), new Herd(ModEntities.VOID_STRIDER, 1, 2)),
				biome("neon_caverns"), java.util.List.of(new Herd(ModEntities.LUMEN_BEETLE, 2, 4)),
				// the Domain: a small passive kind and a neutral giant per region
				biome("demon_wastes"), java.util.List.of(new Herd(ModEntities.CINDER_BOAR, 2, 4), new Herd(ModEntities.CINDER_RHINO, 1, 2)),
				biome("frozen_kingdom"), java.util.List.of(new Herd(ModEntities.SNOW_OWL, 1, 3), new Herd(ModEntities.GLACIER_MAMMOTH, 1, 2)),
				biome("celestial_highlands"), java.util.List.of(new Herd(ModEntities.STAR_STEED, 1, 3), new Herd(ModEntities.ASTRAL_RAM, 2, 3))));
	}

	public static void tick(MinecraftServer server, long tick) {
		if (tick % 200 != 77) return;
		init();
		for (ServerLevel level : new ServerLevel[]{server.getLevel(Abyss.ABYSS), server.getLevel(Monarchs.REALM)}) {
			if (level == null) continue;
			for (ServerPlayer p : level.players()) {
				if (p.isSpectator()) continue;
				int near = level.getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(64, 32, 64)).size();
				if (near >= 8) continue;
				spawnHerd(level, p);
			}
		}
	}

	private static void spawnHerd(ServerLevel level, ServerPlayer p) {
		var r = level.random;
		for (int attempt = 0; attempt < 8; attempt++) {
			double a = r.nextDouble() * Math.PI * 2, d = 24 + r.nextDouble() * 24;
			int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
			if (!level.hasChunkAt(new BlockPos(x, 0, z))) continue;
			BlockPos spot = KeyPortals.standSpot(level, x, (int) p.getY(), z, 16);
			if (spot == null) continue;
			java.util.List<Herd> herds = level.getBiome(spot).unwrapKey().map(HERDS::get).orElse(null);
			if (herds == null || herds.isEmpty()) continue;
			Herd herd = herds.get(r.nextInt(herds.size()));
			int count = herd.min + r.nextInt(herd.max - herd.min + 1);
			for (int i = 0; i < count; i++) {
				BlockPos at = i == 0 ? spot : KeyPortals.standSpot(level, spot.getX() + r.nextInt(7) - 3, spot.getY(), spot.getZ() + r.nextInt(7) - 3, 3);
				if (at == null) continue;
				Mob mob = herd.type.create(level);
				if (mob == null) continue;
				mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360f, 0);
				if (!level.noCollision(mob)) {
					mob.discard();
					continue;
				}
				mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
				if (mob instanceof Animal animal && r.nextInt(5) == 0) animal.setAge(-24000); // some young ones
				level.addFreshEntity(mob);
			}
			return;
		}
	}
}
