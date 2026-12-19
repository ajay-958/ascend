package com.ascend;

import com.mojang.datafixers.util.Pair;
import com.ascend.entity.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The Monarchs' Domain: an open-sky endgame realm (Lv 50+, Monarch Key) with three biomes:
 * Demon Wastes, Frozen Kingdom and Celestial Highlands. Monsters there are the strongest in the game
 * and give 5x XP. Each biome has a throne where its Monarch waits. Defeat a Monarch for its Sigil
 * and that region's material, then forge Monarch-tier gear.
 */
public final class Monarchs {
	private Monarchs() {}

	public static final ResourceKey<Level> REALM = ResourceKey.create(Registries.DIMENSION, Ascend.id("monarchs_domain"));
	public static final String TAG = "ascend_realm";
	public static final String BOSS_TAG = "ascend_monarch";
	public static final int MIN_LEVEL = 50;

	public enum Region {
		DEMON("demon_wastes", "Demon Wastes", 0xFFFF5A3C, "Azgaroth, Monarch of Flames", "slayer_of_flames"),
		FROZEN("frozen_kingdom", "Frozen Kingdom", 0xFF8FD8FF, "Sylvara, Monarch of Frost", "frostbreaker"),
		CELESTIAL("celestial_highlands", "Celestial Highlands", 0xFFFFD27A, "Aurelion, Monarch of Light", "heavens_challenger");

		public final ResourceKey<Biome> biome;
		public final String displayName;
		public final int color;
		public final String bossName;
		public final String titleId;

		Region(String biome, String displayName, int color, String bossName, String titleId) {
			this.biome = ResourceKey.create(Registries.BIOME, Ascend.id(biome));
			this.displayName = displayName;
			this.color = color;
			this.bossName = bossName;
			this.titleId = titleId;
		}

		public Item material() {
			return switch (this) {
				case DEMON -> Content.DEMON_HORN;
				case FROZEN -> Content.FROST_HEART;
				case CELESTIAL -> Content.CELESTIAL_FEATHER;
			};
		}

		public static Region at(Level level, BlockPos pos) {
			Holder<Biome> b = level.getBiome(pos);
			for (Region r : values()) if (b.is(r.biome)) return r;
			return null;
		}
	}

	public static boolean isRealm(Level level) {
		return level.dimension() == REALM;
	}

	// ================================================================ travel (Monarch Key)

	public static void useKey(ServerPlayer p, ItemStack stack) {
		PlayerData d = Progress.data(p);
		if (Instances.isInside(p)) {
			Fx.bar(p, "The key does not work inside a dungeon.", Fx.RED);
			return;
		}
		if (!isRealm(p.level()) && d.level < MIN_LEVEL) {
			Fx.system(p, "[System]", "Only those of Level " + MIN_LEVEL + " or higher may enter the Monarchs' Domain.", Fx.RED);
			return;
		}
		KeyPortals.open(p, KeyPortals.Kind.REALM); // the key opens a gate nearby; walking into it calls travel()
	}

	/** Cross over: into the Domain, or back out of it. */
	public static void travel(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		if (isRealm(p.level())) {
			leave(p);
			return;
		}
		ServerLevel realm = p.server.getLevel(REALM);
		if (realm == null) {
			Fx.system(p, "[Error]", "The Monarchs' Domain dimension is missing.", Fx.RED);
			return;
		}
		d.monarchReturnDim = p.level().dimension().location().toString();
		d.monarchReturnX = p.getX();
		d.monarchReturnY = p.getY();
		d.monarchReturnZ = p.getZ();

		Shadows.recallAll(p, false);
		Fx.particles(p.serverLevel(), ParticleTypes.END_ROD, p.position().add(0, 1, 0), 60, 0.6, 0.2);
		int x = (int) Math.floor(p.getX()), z = (int) Math.floor(p.getZ());
		locateThrones(realm, new BlockPos(x, 100, z));
		// never arrive right on top of a throne: shift 250 blocks away if one is within 200
		AscendWorld w = AscendWorld.get(p.server);
		for (AscendWorld.Throne t : w.thrones) {
			double dx = x - t.x, dz = z - t.z, dist = Math.sqrt(dx * dx + dz * dz);
			if (t.located && dist < 200) {
				double len = Math.max(1, dist);
				x = t.x + (int) Math.round(dx / len * 250);
				z = t.z + (int) Math.round(dz / len * 250);
				if (dist < 1) x = t.x + 250;
			}
		}
		// the Domain is floating islands over a void: look for an island near the arrival column
		int[] land = findIsland(realm, x, z);
		x = land[0];
		z = land[1];
		int y = realm.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		if (y <= realm.getMinBuildHeight() + 2) { // still nothing solid: build a small landing platform
			y = 100;
			for (int dx = -2; dx <= 2; dx++)
				for (int dz = -2; dz <= 2; dz++)
					realm.setBlock(new BlockPos(x + dx, y - 1, z + dz), StructureBlocks.padBlock(realm, new BlockPos(x, y, z)), 3);
		}
		p.teleportTo(realm, x + 0.5, y + 0.1, z + 0.5, Set.of(), p.getYRot(), 0);
		p.fallDistance = 0;
		Fx.sound(p, SoundEvents.END_PORTAL_SPAWN, 0.6f, 1.4f);

		Region here = Region.at(realm, p.blockPosition());
		if (!d.monarchVisited) {
			d.monarchVisited = true;
			Progress.bigTitle(p, "MONARCHS' DOMAIN", "Three Monarchs rule this land", 0xFFFFD27A);
			Fx.system(p, "[System] You have entered the Monarchs' Domain",
					"Monsters here are the strongest in existence, and give 5x XP. Find the three thrones.", 0xFFFFD27A);
		} else {
			Fx.system(p, "[System]", "You have entered the Monarchs' Domain" + (here != null ? ": " + here.displayName : "") + ".", 0xFFFFD27A);
		}
		Progress.checkTitles(p);
	}

	private static void leave(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		ServerLevel target = null;
		if (!d.monarchReturnDim.isEmpty()) {
			ResourceLocation loc = ResourceLocation.tryParse(d.monarchReturnDim);
			if (loc != null) target = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, loc));
		}
		Shadows.recallAll(p, false);
		if (target == null || isRealm(target)) {
			target = p.server.overworld();
			BlockPos spawn = target.getSharedSpawnPos();
			p.teleportTo(target, spawn.getX() + 0.5, spawn.getY() + 1, spawn.getZ() + 0.5, Set.of(), p.getYRot(), 0);
		} else {
			p.teleportTo(target, d.monarchReturnX, d.monarchReturnY, d.monarchReturnZ, Set.of(), p.getYRot(), 0);
		}
		Fx.sound(p, SoundEvents.PORTAL_TRAVEL, 0.3f, 1.6f);
		Fx.system(p, "[System]", "You have returned from the Monarchs' Domain.", Fx.BLUE);
	}

	/** An island column within ~100 blocks (spiral search, generating chunks as needed), else the start column. */
	static int[] findIsland(ServerLevel realm, int x, int z) {
		for (int r = 0; r <= 112; r += 16) {
			int steps = r == 0 ? 1 : 12;
			for (int i = 0; i < steps; i++) {
				double a = Math.PI * 2 * i / steps;
				int cx = x + (int) Math.round(Math.cos(a) * r), cz = z + (int) Math.round(Math.sin(a) * r);
				realm.getChunk(cx >> 4, cz >> 4);
				int top = realm.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz);
				if (top > realm.getMinBuildHeight() + 10) {
					BlockState below = realm.getBlockState(new BlockPos(cx, top - 1, cz));
					if (below.getFluidState().isEmpty()) return new int[]{cx, cz};
				}
			}
		}
		return new int[]{x, z};
	}

	/** Falling off an island: the System catches you before the void does (it hurts). */
	public static void voidRescue(ServerPlayer p) {
		if (!isRealm(p.level()) || p.getY() > -20 || p.isSpectator() || !p.isAlive()) return;
		ServerLevel realm = p.serverLevel();
		int[] land = findIsland(realm, (int) p.getX(), (int) p.getZ());
		int y = realm.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, land[0], land[1]);
		if (y <= realm.getMinBuildHeight() + 10) {
			y = 100;
			for (int dx = -2; dx <= 2; dx++)
				for (int dz = -2; dz <= 2; dz++)
					realm.setBlock(new BlockPos(land[0] + dx, y - 1, land[1] + dz), StructureBlocks.padBlock(realm, new BlockPos(land[0], y, land[1])), 3);
		}
		p.teleportTo(realm, land[0] + 0.5, y + 0.1, land[1] + 0.5, Set.of(), p.getYRot(), p.getXRot());
		p.setDeltaMovement(Vec3.ZERO);
		p.hurtMarked = true;
		p.fallDistance = 0;
		p.hurt(p.damageSources().fellOutOfWorld(), Math.max(2f, p.getMaxHealth() * 0.3f));
		Fx.system(p, "[System]", "You were pulled back from the void. Do not fall again.", Fx.RED);
		Fx.sound(p, SoundEvents.ENDERMAN_TELEPORT, 1f, 0.6f);
	}

	public static void giveKeyIfEarned(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		if (d.monarchKeyGiven || d.level < MIN_LEVEL) return;
		d.monarchKeyGiven = true;
		ItemStack key = new ItemStack(Content.MONARCH_KEY);
		if (!p.getInventory().add(key)) p.drop(key, false);
		Fx.system(p, "[System] The final realm has been revealed", "You received the Monarch Key. Three Monarchs await.", 0xFFFFD27A);
	}

	// ================================================================ monsters

	private record Named(String name, double scale) {}

	private static final Map<EntityType<?>, Named> DEMON_NAMES = Map.of(
			EntityType.WITHER_SKELETON, new Named("Demon Knight", 0), EntityType.BLAZE, new Named("Infernal Imp", 0),
			EntityType.PIGLIN, new Named("Demon Grunt", 0), EntityType.HOGLIN, new Named("Hellboar", 0.2),
			EntityType.MAGMA_CUBE, new Named("Lava Slime", 0), EntityType.GHAST, new Named("Wailing Demon", 0));
	private static final Map<EntityType<?>, Named> FROZEN_NAMES = Map.of(
			EntityType.STRAY, new Named("Ice Elf Archer", 0), EntityType.ZOMBIE, new Named("Frost Giant", 0.8),
			EntityType.SKELETON, new Named("Frozen Soldier", 0), EntityType.SPIDER, new Named("Frost Weaver", 0),
			EntityType.CREEPER, new Named("Cryo Creeper", 0), EntityType.WITCH, new Named("Snow Witch", 0));
	private static final Map<EntityType<?>, Named> CELESTIAL_NAMES = Map.of(
			EntityType.VINDICATOR, new Named("Fallen Angel Knight", 0), EntityType.EVOKER, new Named("Seraph Caster", 0),
			EntityType.SKELETON, new Named("Heavenly Archer", 0), EntityType.SPIDER, new Named("Star Weaver", 0),
			EntityType.ENDERMAN, new Named("Void Walker", 0), EntityType.WITCH, new Named("Star Witch", 0));

	/** Every monster in the realm is far stronger than anywhere else. */
	public static void onLoad(Entity e, ServerLevel level) {
		initFamilies();
		if (!isRealm(level) || !(e instanceof Mob mob) || !(e instanceof Enemy) || mob.getTags().contains(TAG)) return;
		if (Shadows.isShadow(mob) || mob.getTags().contains(BOSS_TAG) || DomainGuardians.isGuardian(mob)) return;
		mob.addTag(TAG);
		Region region = Region.at(level, mob.blockPosition());
		Map<EntityType<?>, Named> names = region == Region.DEMON ? DEMON_NAMES : region == Region.FROZEN ? FROZEN_NAMES : CELESTIAL_NAMES;
		Named named = names.get(mob.getType());

		Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("realm_hp"), 3.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		Progress.set(mob, Attributes.ATTACK_DAMAGE, Ascend.id("realm_dmg"), 9, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(mob, Attributes.ARMOR, Ascend.id("realm_armor"), 10, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(mob, Attributes.MOVEMENT_SPEED, Ascend.id("realm_speed"), 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		Progress.set(mob, Attributes.FOLLOW_RANGE, Ascend.id("realm_range"), 16, AttributeModifier.Operation.ADD_VALUE);
		if (named != null && named.scale() > 0) {
			Progress.set(mob, Attributes.SCALE, Ascend.id("realm_scale"), named.scale(), AttributeModifier.Operation.ADD_VALUE);
			Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("realm_giant_hp"), 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		}
		mob.setHealth(mob.getMaxHealth());
		if (mob.getType() == EntityType.VINDICATOR) {
			mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
			mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
		} else if (region == Region.CELESTIAL && mob.getType() == EntityType.SKELETON) {
			mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
		}
		for (EquipmentSlot slot : EquipmentSlot.values()) mob.setDropChance(slot, 0f);
		boolean ours = FAMILY_TYPES.contains(mob.getType());
		if (ours) for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
			mob.setItemSlot(slot, ItemStack.EMPTY); // they wear their own armour
		String name = named != null ? named.name() : ours ? mob.getType().getDescription().getString() : "Monarch's " + mob.getType().getDescription().getString();
		mob.setCustomName(Component.literal(name).withStyle(ChatFormatting.GOLD));
	}

	// ---------------------------------------------------------------- the Domain's own monster families

	private record Spawn(EntityType<? extends Mob> type, int weight, int min, int max) {}

	private static java.util.Set<EntityType<?>> FAMILY_TYPES = java.util.Set.of();
	private static Map<Region, List<Spawn>> TABLES;

	private static void initFamilies() {
		if (TABLES != null) return;
		TABLES = Map.of(
				Region.DEMON, List.of(new Spawn(ModEntities.DEMON_LEGIONNAIRE, 55, 1, 3), new Spawn(ModEntities.HELLFIRE_ARCHER, 45, 1, 2),
						new Spawn(ModEntities.ASH_STALKER, 30, 1, 2)),
				Region.FROZEN, List.of(new Spawn(ModEntities.ICE_ELF_ARCHER, 60, 2, 3), new Spawn(ModEntities.FROST_GIANT, 25, 1, 1),
						new Spawn(ModEntities.RIME_PROWLER, 30, 1, 2)),
				Region.CELESTIAL, List.of(new Spawn(ModEntities.FALLEN_ANGEL_KNIGHT, 55, 1, 2), new Spawn(ModEntities.SERAPH_CASTER, 35, 1, 1),
						new Spawn(ModEntities.RIFT_HOUND, 30, 2, 3)));
		FAMILY_TYPES = java.util.Set.of(ModEntities.DEMON_LEGIONNAIRE, ModEntities.HELLFIRE_ARCHER, ModEntities.ICE_ELF_ARCHER,
				ModEntities.FROST_GIANT, ModEntities.FALLEN_ANGEL_KNIGHT, ModEntities.SERAPH_CASTER,
				ModEntities.ASH_STALKER, ModEntities.RIME_PROWLER, ModEntities.RIFT_HOUND);
	}

	/** Every 2 seconds, keep about 14 of the local region's monsters around each player on the islands. */
	public static void tickSpawns(MinecraftServer server, long tick) {
		if (tick % 40 != 21) return;
		ServerLevel realm = server.getLevel(REALM);
		if (realm == null || realm.players().isEmpty() || realm.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
		initFamilies();
		for (ServerPlayer p : realm.players()) {
			if (p.isSpectator()) continue;
			int near = realm.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48, 32, 48),
					m -> m instanceof Enemy && m.getTags().contains(TAG) && !m.getTags().contains(BOSS_TAG)).size();
			if (near >= 14) continue;
			var r = realm.random;
			for (int attempt = 0; attempt < 8; attempt++) {
				double a = r.nextDouble() * Math.PI * 2, dist = 18 + r.nextDouble() * 22;
				int x = (int) Math.floor(p.getX() + Math.cos(a) * dist), z = (int) Math.floor(p.getZ() + Math.sin(a) * dist);
				if (!realm.hasChunkAt(new BlockPos(x, 0, z))) continue;
				BlockPos spot = KeyPortals.standSpot(realm, x, (int) p.getY(), z, 16);
				if (spot == null) continue;
				boolean close = false;
				for (ServerPlayer o : realm.players()) if (o.blockPosition().distSqr(spot) < 16 * 16) close = true;
				if (close) continue;
				Region region = Region.at(realm, spot);
				List<Spawn> table = TABLES.get(region == null ? Region.DEMON : region);
				int total = 0;
				for (Spawn sp : table) total += sp.weight;
				int roll = r.nextInt(total);
				Spawn pick = table.get(0);
				for (Spawn sp : table) {
					roll -= sp.weight;
					if (roll < 0) {
						pick = sp;
						break;
					}
				}
				int count = pick.min + r.nextInt(pick.max - pick.min + 1);
				for (int i = 0; i < count; i++) {
					BlockPos at = i == 0 ? spot : KeyPortals.standSpot(realm, spot.getX() + r.nextInt(5) - 2, spot.getY(), spot.getZ() + r.nextInt(5) - 2, 3);
					if (at == null) continue;
					Mob mob = pick.type.create(realm);
					if (mob == null) continue;
					mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360f, 0);
					if (!realm.noCollision(mob)) {
						mob.discard();
						continue;
					}
					mob.finalizeSpawn(realm, realm.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
					realm.addFreshEntity(mob); // onLoad makes it a Domain monster
				}
				break;
			}
		}
	}

	/** Rare drops: each region drops its own material. */
	public static void onKill(ServerPlayer killer, LivingEntity dead) {
		if (!dead.getTags().contains(TAG)) return;
		boolean elite = dead.getTags().contains(Elites.TAG);
		var r = dead.getRandom();
		Region region = Region.at(dead.level(), dead.blockPosition());
		if (region != null && (elite || r.nextFloat() < 0.30f)) dead.spawnAtLocation(new ItemStack(region.material(), elite ? 2 : 1));
		if (r.nextFloat() < 0.40f) dead.spawnAtLocation(new ItemStack(Content.MONSTER_CORE));
		if (r.nextFloat() < 0.20f) dead.spawnAtLocation(new ItemStack(Content.ABYSS_SHARD));
		if (r.nextFloat() < 0.15f) dead.spawnAtLocation(new ItemStack(Content.MANA_CRYSTAL));
		if (r.nextFloat() < (elite ? 0.15f : 0.03f)) {
			dead.spawnAtLocation(new ItemStack(Content.AWAKENING_ESSENCE));
			Fx.system(killer, "[Rare Drop]", "Essence of Awakening!", Fx.GOLD);
		}
		// the Domain's monsters are a step above The Abyss: now and then they carry Abyssal gear, elites even Lairforged
		Gear.rollGearDrop(killer, dead, Gear.ABYSSAL, elite ? 0.03f : 0.005f);
		if (elite) Gear.rollGearDrop(killer, dead, Gear.LAIRFORGED, 0.005f);
	}

	// ================================================================ thrones

	/** Find the nearest spot of each biome once, and remember it for the whole world. */
	private static void locateThrones(ServerLevel realm, BlockPos from) {
		AscendWorld w = AscendWorld.get(realm.getServer());
		for (Region region : Region.values()) {
			AscendWorld.Throne t = w.throne(region.ordinal());
			if (t.located) continue;
			// coarse search: these biomes are huge, so 64-block steps are plenty and keep it fast
			Pair<BlockPos, Holder<Biome>> found = realm.findClosestBiome3d(b -> b.is(region.biome), from, 4000, 64, 128);
			if (found == null) continue;
			BlockPos pos = found.getFirst();
			t.located = true;
			t.x = pos.getX();
			t.z = pos.getZ();
			w.setDirty();
		}
	}

	/** Arena size (2.19): the fight happens within ARENA_R of the centre; the Frozen arena's lights stand at PILLAR_R. */
	static final int ARENA_R = 20, PILLAR_R = 15;

	/** Where the Monarch sits and returns to: just in front of its throne at the back (north) of the arena. */
	static double homeZ(Region region) {
		return region == Region.CELESTIAL ? -7.5 : -11.5;
	}

	/**
	 * 2.24: the huge landmark arenas (about 160 blocks across): each is a 4x4 grid of templates
	 * monarch_arena_REGION_I_J, piece (i,j) placed at centre + (ARENA_T0 + i*ARENA_TILE, floor - ARENA_FLOOR, ARENA_T0 + j*ARENA_TILE),
	 * the fight floor being at template y ARENA_FLOOR. The templates hold no air: the builder first clears the footprint
	 * (radius ARENA_FOOT, then a blended slope out to ARENA_FOOT + ARENA_BLEND) above the arena's base and fills the ground
	 * under it, one chunk per tick, then places one piece per tick, so the server never freezes.
	 */
	static final int ARENA_STYLE = 3, ARENA_TILE = 41, ARENA_T0 = -82, ARENA_PIECES = 4, ARENA_FLOOR = 48, ARENA_FOOT = 82, ARENA_BLEND = 12;
	/** Per region (demon, frozen, celestial): the lowest template layer that covers the whole footprint, and the outside ground level (relative to the floor block). */
	private static final int[] ARENA_BASE = {-5, -3, -2}, ARENA_GROUND = {1, 1, -2};
	private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> ARENA_TICKET =
			net.minecraft.server.level.TicketType.create("ascend_arena", java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong), 300);
	private static final int ARENA_TICKET_R = (ARENA_FOOT + ARENA_BLEND) / 16 + 2;

	/** A progressive arena build: wait for the chunks, clear/fill them one per tick, then place the pieces one per tick. */
	private static final class ArenaJob {
		final Region region;
		final int cx, cz;
		final net.minecraft.world.level.ChunkPos ticket;
		int y = Integer.MIN_VALUE; // the fight floor's standing height (t.y)
		boolean floating;
		final List<net.minecraft.world.level.ChunkPos> chunks = new ArrayList<>();
		int next, piece, wait;
		long lastTicket = -1000;

		ArenaJob(Region region, int cx, int cz) {
			this.region = region;
			this.cx = cx;
			this.cz = cz;
			this.ticket = new net.minecraft.world.level.ChunkPos(cx >> 4, cz >> 4);
		}
	}

	private static final Map<Integer, ArenaJob> ARENA_JOBS = new HashMap<>();

	private static String arenaName(Region region) {
		return switch (region) {
			case DEMON -> "monarch_arena_demon";
			case FROZEN -> "monarch_arena_frozen";
			default -> "monarch_arena_celestial";
		};
	}

	/**
	 * Start building the throne arena (a player came within 140 blocks). Also rebuilds arenas from older versions once.
	 * Falls back to the small hand-built throne if the templates are missing.
	 */
	private static void buildThrone(ServerLevel level, AscendWorld.Throne t, Region region) {
		if (ARENA_JOBS.containsKey(region.ordinal())) return;
		if (level.getStructureManager().get(Ascend.id(arenaName(region) + "_0_0")).isEmpty()) {
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, t.x, t.z);
			boolean floating = y < level.getMinBuildHeight() + 40;
			buildOldThrone(level, t, region, floating ? 110 : y, floating);
			return;
		}
		ArenaJob job = new ArenaJob(region, t.x, t.z);
		// an arena that already stands (or a build that was interrupted) keeps its floor height
		if (t.built || t.style == -ARENA_STYLE) job.y = t.y;
		ARENA_JOBS.put(region.ordinal(), job);
	}

	private static boolean chunkReady(ServerLevel level, ArenaJob job, int x, int z) {
		return level.getChunkSource().hasChunk(x >> 4, z >> 4) || job.wait > 300;
	}

	/** Runs every tick while an arena is being built. */
	private static void tickArenaJobs(ServerLevel level, long tick) {
		AscendWorld w = AscendWorld.get(level.getServer());
		java.util.Iterator<Map.Entry<Integer, ArenaJob>> it = ARENA_JOBS.entrySet().iterator();
		while (it.hasNext()) {
			ArenaJob job = it.next().getValue();
			AscendWorld.Throne t = w.throne(job.region.ordinal());
			if (tick - job.lastTicket >= 100) { // keep the area loaded (and generating) while we work
				level.getChunkSource().addRegionTicket(ARENA_TICKET, job.ticket, ARENA_TICKET_R, job.ticket);
				job.lastTicket = tick;
			}
			if (job.chunks.isEmpty()) { // phase 0: wait for the centre and the sample points, then decide the floor height
				int far = ARENA_FOOT + 8;
				int[][] samples = {{0, 0}, {far, 0}, {-far, 0}, {0, far}, {0, -far}, {16, 16}, {-16, -16}, {16, -16}, {-16, 16}};
				boolean ready = true;
				for (int[] s : samples) ready &= chunkReady(level, job, job.cx + s[0], job.cz + s[1]);
				if (!ready) {
					job.wait++;
					continue;
				}
				int min = level.getMinBuildHeight(), voids = 0;
				for (int k = 1; k <= 4; k++) {
					int[] s = samples[k];
					level.getChunk((job.cx + s[0]) >> 4, (job.cz + s[1]) >> 4);
					if (level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, job.cx + s[0], job.cz + s[1]) < min + 40) voids++;
				}
				if (job.y == Integer.MIN_VALUE) {
					List<Integer> hs = new ArrayList<>();
					for (int[] s : new int[][]{{0, 0}, {12, 0}, {-12, 0}, {0, 12}, {0, -12}, {9, 9}, {-9, -9}, {9, -9}, {-9, 9}}) {
						level.getChunk((job.cx + s[0]) >> 4, (job.cz + s[1]) >> 4);
						hs.add(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, job.cx + s[0], job.cz + s[1]));
					}
					java.util.Collections.sort(hs);
					int y = hs.get(hs.size() / 2);
					job.floating = y < min + 40;
					job.y = job.floating ? 110 : Math.min(y, level.getMaxBuildHeight() - 130);
					t.y = job.y;          // remembered, so an interrupted build resumes at the same height
					t.style = -ARENA_STYLE;
					w.setDirty();
				} else {
					job.floating = voids >= 3;
				}
				int reach = ARENA_FOOT + ARENA_BLEND;
				for (int x = (job.cx - reach) >> 4; x <= (job.cx + reach) >> 4; x++)
					for (int z = (job.cz - reach) >> 4; z <= (job.cz + reach) >> 4; z++)
						job.chunks.add(new net.minecraft.world.level.ChunkPos(x, z));
				job.wait = 0;
				continue;
			}
			if (job.next < job.chunks.size()) { // phase 1: clear and fill one chunk
				net.minecraft.world.level.ChunkPos cp = job.chunks.get(job.next);
				if (!level.getChunkSource().hasChunk(cp.x, cp.z) && job.wait++ < 200) continue;
				clearArenaChunk(level, job, cp);
				job.next++;
				job.wait = 0;
				continue;
			}
			if (job.piece < ARENA_PIECES * ARENA_PIECES) { // phase 2: place one piece
				int i = job.piece / ARENA_PIECES, j = job.piece % ARENA_PIECES;
				var tpl = level.getStructureManager().get(Ascend.id(arenaName(job.region) + "_" + i + "_" + j));
				if (tpl.isPresent()) {
					BlockPos origin = new BlockPos(job.cx + ARENA_T0 + i * ARENA_TILE, job.y - 1 - ARENA_FLOOR, job.cz + ARENA_T0 + j * ARENA_TILE);
					tpl.get().placeInWorld(level, origin, origin, new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(),
							level.random, 2);
				}
				job.piece++;
				continue;
			}
			// done
			t.y = job.y;
			t.built = true;
			t.style = ARENA_STYLE;
			w.setDirty();
			for (ServerPlayer p : level.players()) { // anyone caught inside the new walls is lifted out
				if (Math.hypot(p.getX() - job.cx, p.getZ() - job.cz) > ARENA_FOOT + 2) continue;
				BlockPos q = p.blockPosition();
				for (int k = 0; k < 64 && !(open(level, q) && open(level, q.above())); k++) q = q.above();
				if (q.getY() != p.blockPosition().getY()) p.teleportTo(p.getX(), q.getY(), p.getZ());
			}
			level.getChunkSource().removeRegionTicket(ARENA_TICKET, job.ticket, ARENA_TICKET_R, job.ticket);
			it.remove();
		}
	}

	private static boolean open(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	/** Clear one chunk of the footprint above the arena's base (sloping out beyond it) and fill the ground below. */
	private static void clearArenaChunk(ServerLevel level, ArenaJob job, net.minecraft.world.level.ChunkPos cp) {
		net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunk(cp.x, cp.z);
		int r = job.region.ordinal();
		int floor = job.y - 1, base = floor + ARENA_BASE[r], ground = floor + ARENA_GROUND[r];
		boolean fill = job.region != Region.CELESTIAL;
		BlockState air = Blocks.AIR.defaultBlockState();
		BlockState top = switch (job.region) {
			case DEMON -> DomainBlocks.ASH_TURF.defaultBlockState();
			case FROZEN -> DomainBlocks.ECLIPSE_SNOW.defaultBlockState();
			default -> DomainBlocks.SKYSHARD_STONE.defaultBlockState();
		};
		BlockState body = switch (job.region) {
			case DEMON -> DomainBlocks.CINDERSTONE.defaultBlockState();
			case FROZEN -> DomainBlocks.GLACIAL_ICE.defaultBlockState();
			default -> DomainBlocks.SKYSHARD_STONE.defaultBlockState();
		};
		BlockState deep = DomainBlocks.MONARCH_STONE.defaultBlockState();
		int min = level.getMinBuildHeight();
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz;
				double d = Math.hypot(x - job.cx, z - job.cz);
				if (d > ARENA_FOOT + ARENA_BLEND) continue;
				int from, fillTop, maxDepth = 64;
				boolean fillHere = fill;
				if (d <= ARENA_FOOT) {
					from = base;
					fillTop = base - 1;
					if (job.floating) maxDepth = 4 + (int) ((ARENA_FOOT - d) * 0.35); // brings its own foundation: a shallow cone
				} else {
					double e = d - ARENA_FOOT;
					from = Math.max(base, ground) + (int) (e * e / 6);
					fillTop = ground - 1 - (int) (e * e / 8);
					if (job.floating) fillHere = false;
				}
				int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, lx, lz);
				for (int y = from; y <= surface; y++) {
					m.set(x, y, z);
					if (!chunk.getBlockState(m).isAir()) level.setBlock(m, air, 2 | 16);
				}
				if (!fillHere) continue;
				for (int y = fillTop, k = 0; y >= min && k < maxDepth; y--, k++) {
					m.set(x, y, z);
					BlockState s = chunk.getBlockState(m);
					if (!s.isAir() && s.getFluidState().isEmpty() && !s.canBeReplaced()) break;
					level.setBlock(m, y == fillTop && d > ARENA_FOOT ? top : (k < 6 ? body : deep), 2 | 16);
				}
			}
		}
	}

	private static void buildOldThrone(ServerLevel level, AscendWorld.Throne t, Region region, int y, boolean floating) {
		int cx = t.x, cz = t.z;
		t.y = y;
		Block floor, accent, pillar, light, under;
		switch (region) {
			case DEMON -> {
				floor = DomainBlocks.CRIMSON_BRICKS;
				accent = DomainBlocks.EMBER_VENT;
				pillar = DomainBlocks.DEMON_BONE;
				light = DomainBlocks.EMBER_VENT;
				under = DomainBlocks.CINDERSTONE;
			}
			case FROZEN -> {
				floor = DomainBlocks.GLACIER_BRICKS;
				accent = DomainBlocks.ECLIPSE_CRYSTAL;
				pillar = DomainBlocks.RUINSTONE;
				light = DomainBlocks.ECLIPSE_CRYSTAL;
				under = DomainBlocks.GLACIAL_ICE;
			}
			default -> {
				floor = DomainBlocks.STARLIT_BRICKS;
				accent = DomainBlocks.ASTRAL_CRYSTAL;
				pillar = DomainBlocks.AETHER_LOG;
				light = DomainBlocks.ASTRAL_CRYSTAL;
				under = DomainBlocks.SKYSHARD_STONE;
			}
		}
		int r = 11;
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				double dist = Math.sqrt(dx * dx + dz * dz);
				if (dist > r + 0.5) continue;
				BlockPos base = new BlockPos(cx + dx, y - 1, cz + dz);
				int depth = floating ? 3 + (int) ((r + 0.5 - dist) * 1.6) : 4; // an upside-down cone of rock under a floating throne
				for (int fill = 1; fill <= depth; fill++) level.setBlock(base.below(fill), (fill > 1 ? under : floor).defaultBlockState(), 2);
				boolean ring = dist > r - 1.5 || (Math.abs(dist - 5) < 0.6);
				level.setBlock(base, (ring ? accent : floor).defaultBlockState(), 2);
				for (int up = 0; up <= 18; up++) level.setBlock(base.above(1 + up), Blocks.AIR.defaultBlockState(), 2);
			}
		}
		for (int i = 0; i < 8; i++) {
			double a = Math.PI * 2 * i / 8;
			int px = cx + (int) Math.round(Math.cos(a) * (r - 2)), pz = cz + (int) Math.round(Math.sin(a) * (r - 2));
			for (int up = 0; up < 6; up++) level.setBlock(new BlockPos(px, y + up, pz), pillar.defaultBlockState(), 2);
			level.setBlock(new BlockPos(px, y + 6, pz), light.defaultBlockState(), 2);
		}
		// the throne itself
		for (int dx = -1; dx <= 1; dx++) {
			level.setBlock(new BlockPos(cx + dx, y, cz - 7), accent.defaultBlockState(), 2);
			level.setBlock(new BlockPos(cx + dx, y + 1, cz - 8), accent.defaultBlockState(), 2);
			level.setBlock(new BlockPos(cx + dx, y + 2, cz - 8), pillar.defaultBlockState(), 2);
		}
		level.setBlock(new BlockPos(cx, y + 3, cz - 8), light.defaultBlockState(), 2);
		t.built = true;
		t.style = 1;
	}

	// ================================================================ 2.42: the thrones' garrisons

	/** The captain each throne's garrison answers to: it must fall before the Monarch rises. */
	static String wardenName(Region region) {
		return switch (region) {
			case DEMON -> "Warden of Cinders";
			case FROZEN -> "Warden of the Frozen Court";
			default -> "Warden of the Sky Temple";
		};
	}

	static String garrisonSite(Region region) {
		return "monarch_" + region.ordinal();
	}

	/**
	 * The guards of each arena, relative to the arena centre at fight-floor standing height (t.x, t.y, t.z; the throne
	 * is to the north, -z). Every post and waypoint was checked against the arena's block data by
	 * structgen/garrison_posts.py (solid floor, two free blocks above; archers open to the sky).
	 */
	static List<Garrison.Post> garrisonPosts(Region region) {
		return switch (region) {
			// sentinels at the skull gate, in the gate passage and at the top of the cliff stair; archers on the
			// gatehouse roof and the colosseum's wall walk; patrols on the causeway and from the gate to the giant throne
			case DEMON -> List.of(
					new Garrison.Post(-3, 0, 58, Garrison.Role.SENTINEL, ModEntities.DEMON_LEGIONNAIRE),
					new Garrison.Post(3, 0, 58, Garrison.Role.SENTINEL, ModEntities.DEMON_LEGIONNAIRE),
					new Garrison.Post(-4, 0, 34, Garrison.Role.SENTINEL, ModEntities.DEMON_LEGIONNAIRE),
					new Garrison.Post(4, 0, 34, Garrison.Role.SENTINEL, ModEntities.DEMON_LEGIONNAIRE),
					new Garrison.Post(-7, 20, -46, Garrison.Role.SENTINEL, ModEntities.DEMON_LEGIONNAIRE),
					new Garrison.Post(7, 20, -46, Garrison.Role.SENTINEL, ModEntities.DEMON_LEGIONNAIRE),
					new Garrison.Post(-6, 31, 44, Garrison.Role.ARCHER, ModEntities.HELLFIRE_ARCHER),
					new Garrison.Post(6, 31, 44, Garrison.Role.ARCHER, ModEntities.HELLFIRE_ARCHER),
					new Garrison.Post(31, 30, 31, Garrison.Role.ARCHER, ModEntities.HELLFIRE_ARCHER),
					new Garrison.Post(11, 31, 42, Garrison.Role.ARCHER, ModEntities.HELLFIRE_ARCHER),
					new Garrison.Post(-11, 31, 42, Garrison.Role.ARCHER, ModEntities.HELLFIRE_ARCHER),
					new Garrison.Post(-31, 30, 31, Garrison.Role.ARCHER, ModEntities.HELLFIRE_ARCHER),
					new Garrison.Post(42, 30, 11, Garrison.Role.ARCHER, ModEntities.HELLFIRE_ARCHER),
					new Garrison.Post(-42, 30, 11, Garrison.Role.ARCHER, ModEntities.HELLFIRE_ARCHER),
					new Garrison.Post(0, 0, 56, Garrison.Role.PATROL, ModEntities.HELL_KNIGHT, new int[][]{{0, 0, 79}, {0, 0, 66}}),
					new Garrison.Post(0, 0, 50, Garrison.Role.PATROL, ModEntities.DEMON_LEGIONNAIRE, new int[][]{{0, 0, 25}, {-12, 20, -42}, {12, 20, -42}, {0, 0, 25}}),
					new Garrison.Post(0, 0, -4, Garrison.Role.CAPTAIN, ModEntities.DEMON_LEGIONNAIRE));
			// sentinels at the portal (a frost giant among them) and on the chancel steps; archers on the west-front
			// towers and the crossing piers; patrols down the nave and from transept to transept
			case FROZEN -> List.of(
					new Garrison.Post(-4, 0, 75, Garrison.Role.SENTINEL, ModEntities.FROST_REVENANT),
					new Garrison.Post(4, 0, 75, Garrison.Role.SENTINEL, ModEntities.FROST_REVENANT),
					new Garrison.Post(0, 0, 79, Garrison.Role.SENTINEL, ModEntities.FROST_GIANT),
					new Garrison.Post(-7, 2, -30, Garrison.Role.SENTINEL, ModEntities.FROST_REVENANT),
					new Garrison.Post(7, 2, -30, Garrison.Role.SENTINEL, ModEntities.FROST_REVENANT),
					new Garrison.Post(-16, 55, 75, Garrison.Role.ARCHER, ModEntities.ICE_ELF_ARCHER),
					new Garrison.Post(14, 55, 75, Garrison.Role.ARCHER, ModEntities.ICE_ELF_ARCHER),
					new Garrison.Post(-23, 55, 62, Garrison.Role.ARCHER, ModEntities.ICE_ELF_ARCHER),
					new Garrison.Post(23, 55, 62, Garrison.Role.ARCHER, ModEntities.ICE_ELF_ARCHER),
					new Garrison.Post(-20, 44, 20, Garrison.Role.ARCHER, ModEntities.ICE_ELF_ARCHER),
					new Garrison.Post(20, 44, 20, Garrison.Role.ARCHER, ModEntities.ICE_ELF_ARCHER),
					new Garrison.Post(-20, 44, -20, Garrison.Role.ARCHER, ModEntities.ICE_ELF_ARCHER),
					new Garrison.Post(20, 44, -20, Garrison.Role.ARCHER, ModEntities.ICE_ELF_ARCHER),
					new Garrison.Post(0, 0, 60, Garrison.Role.PATROL, ModEntities.RIME_PROWLER, new int[][]{{0, 0, 26}, {0, 0, 44}}),
					new Garrison.Post(-50, 0, -5, Garrison.Role.PATROL, ModEntities.RIME_PROWLER, new int[][]{{-24, 0, -5}, {24, 0, -5}, {50, 0, -5}, {24, 0, -5}, {-24, 0, -5}}),
					new Garrison.Post(0, 0, -4, Garrison.Role.CAPTAIN, ModEntities.FROST_GIANT));
			// sentinels under the gateway, at the south bridge and at the top of the grand stairway; archers on the
			// temples' entablatures and the gateway's lintel; patrols on the south bridge and across the side bridges
			default -> List.of(
					new Garrison.Post(-4, 0, 54, Garrison.Role.SENTINEL, ModEntities.FALLEN_ANGEL_KNIGHT),
					new Garrison.Post(4, 0, 54, Garrison.Role.SENTINEL, ModEntities.FALLEN_ANGEL_KNIGHT),
					new Garrison.Post(-2, 0, 26, Garrison.Role.SENTINEL, ModEntities.FALLEN_ANGEL_KNIGHT),
					new Garrison.Post(2, 0, 26, Garrison.Role.SENTINEL, ModEntities.FALLEN_ANGEL_KNIGHT),
					new Garrison.Post(-4, 18, -45, Garrison.Role.SENTINEL, ModEntities.FALLEN_ANGEL_KNIGHT),
					new Garrison.Post(4, 18, -45, Garrison.Role.SENTINEL, ModEntities.FALLEN_ANGEL_KNIGHT),
					new Garrison.Post(-12, 37, -55, Garrison.Role.ARCHER, ModEntities.SERAPH_CASTER),
					new Garrison.Post(12, 37, -55, Garrison.Role.ARCHER, ModEntities.SERAPH_CASTER),
					new Garrison.Post(-14, 36, -64, Garrison.Role.ARCHER, ModEntities.SERAPH_CASTER),
					new Garrison.Post(14, 36, -64, Garrison.Role.ARCHER, ModEntities.SERAPH_CASTER),
					new Garrison.Post(-58, 18, 7, Garrison.Role.ARCHER, ModEntities.SERAPH_CASTER),
					new Garrison.Post(58, 18, 7, Garrison.Role.ARCHER, ModEntities.SERAPH_CASTER),
					new Garrison.Post(-58, 18, -7, Garrison.Role.ARCHER, ModEntities.SERAPH_CASTER),
					new Garrison.Post(58, 18, -7, Garrison.Role.ARCHER, ModEntities.SERAPH_CASTER),
					new Garrison.Post(-10, 26, 53, Garrison.Role.ARCHER, ModEntities.SERAPH_CASTER),
					new Garrison.Post(10, 26, 53, Garrison.Role.ARCHER, ModEntities.SERAPH_CASTER),
					new Garrison.Post(0, 0, 28, Garrison.Role.PATROL, ModEntities.FALLEN_ANGEL_KNIGHT, new int[][]{{0, 0, 46}, {0, 0, 64}}),
					new Garrison.Post(48, 4, 0, Garrison.Role.PATROL, ModEntities.FALLEN_ANGEL_KNIGHT, new int[][]{{28, 1, 0}, {-28, 1, 0}, {-48, 4, 0}, {-28, 1, 0}, {28, 1, 0}}),
					new Garrison.Post(0, 0, -4, Garrison.Role.CAPTAIN, ModEntities.FALLEN_ANGEL_KNIGHT));
		};
	}

	/** Raise the throne's garrison (old guards of this site that are still around are dismissed first). */
	private static void raiseGarrison(ServerLevel level, AscendWorld.Throne t, Region region) {
		String site = garrisonSite(region);
		BlockPos center = new BlockPos(t.x, t.y, t.z);
		for (Mob old : level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(center).inflate(ARENA_FOOT + 8, 96, ARENA_FOOT + 8),
				m -> site.equals(Garrison.siteOf(m))))
			old.discard();
		Garrison.spawn(level, site, center, garrisonPosts(region), wardenName(region), region.color);
		t.garrisonUp = true;
		// should the captain's post ever fail to stand, don't lock the Monarch away for good
		t.wardenDown = Garrison.alive(level, site, center, ARENA_FOOT + 8, true) == 0;
	}

	/** A Throne Warden fell: its Monarch can now be woken. */
	private static void onWardenDeath(ServerLevel level, LivingEntity dead) {
		String site = Garrison.siteOf(dead);
		for (Region region : Region.values()) {
			if (!garrisonSite(region).equals(site)) continue;
			AscendWorld w = AscendWorld.get(level.getServer());
			AscendWorld.Throne t = w.throne(region.ordinal());
			if (t.wardenDown) return;
			t.wardenDown = true;
			w.setDirty();
			for (ServerPlayer p : playersNear(level, dead.position(), 128)) {
				Fx.chat(p, "[System] The Warden has fallen. " + region.bossName + " stirs on its throne.", region.color);
				Fx.system(p, "The Warden has fallen", region.bossName + " stirs on its throne. Stand before it to wake it.", 0xFF000000 | region.color);
			}
			Fx.sound(level, dead.position(), SoundEvents.WITHER_SPAWN, 1.2f, 0.7f);
			return;
		}
	}

	// ================================================================ Monarch bosses

	private static class Fight {
		UUID boss;
		ServerBossEvent bar;
		int clock, emptyTicks, lostTicks;
		int tier = 1; // Awakening star
		boolean enraged, finalForm; // enraged = Awakened form (2/3 health), finalForm = Final Form (1/3 health)
		long transformingUntil;     // the Final Form transformation: untouchable while it happens
		int step;
		long shieldEnd; // Aurelion's Divine Shield: game time it breaks on its own
		List<UUID> shieldGuards = new ArrayList<>();
	}

	private static final Map<Integer, Fight> FIGHTS = new HashMap<>();
	private static final double[] BOSS_HP = {3000, 2800, 2600};

	private static Mob spawnBoss(ServerLevel level, AscendWorld.Throne t, Region region, int tier) {
		EntityType<? extends Mob> type = switch (region) {
			case DEMON -> ModEntities.AZGAROTH;
			case FROZEN -> ModEntities.SYLVARA;
			case CELESTIAL -> ModEntities.AURELION;
		};
		Mob boss = type.create(level);
		if (boss == null) return null;
		boss.moveTo(t.x + 0.5, t.y, t.z + 0.5 + homeZ(region), 0, 0);
		boss.finalizeSpawn(level, level.getCurrentDifficultyAt(boss.blockPosition()), MobSpawnType.EVENT, null);
		double base = boss.getMaxHealth();
		Progress.set(boss, Attributes.MAX_HEALTH, Ascend.id("monarch_hp"), BOSS_HP[region.ordinal()] * Formulas.tierHp(tier) / base - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		Progress.set(boss, Attributes.ATTACK_DAMAGE, Ascend.id("monarch_dmg"), 16 * Formulas.tierDmg(tier), AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.ARMOR, Ascend.id("monarch_armor"), Math.min(26, 12 + 2 * (tier - 1)), AttributeModifier.Operation.ADD_VALUE);
		if (tier >= 3) Progress.set(boss, Attributes.MOVEMENT_SPEED, Ascend.id("monarch_speed"), 0.05 * Math.min(6, tier - 2), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		Progress.set(boss, Attributes.KNOCKBACK_RESISTANCE, Ascend.id("monarch_kb"), 1.0, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.SCALE, Ascend.id("monarch_scale"), region == Region.CELESTIAL ? 1.2 : 1.5, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(boss, Attributes.FOLLOW_RANGE, Ascend.id("monarch_range"), 32, AttributeModifier.Operation.ADD_VALUE);
		boss.setHealth(boss.getMaxHealth());
		switch (region) {
			case DEMON -> {
				// custom model already wears horns + crown, so no helmet
				boss.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
			}
			case FROZEN -> boss.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
			case CELESTIAL -> { }
		}
		for (EquipmentSlot slot : EquipmentSlot.values()) boss.setDropChance(slot, 0f);
		boss.setPersistenceRequired();
		boss.addTag(BOSS_TAG);
		boss.addTag(BOSS_TAG + ":" + region.ordinal());
		String name = region.bossName + Formulas.stars(tier);
		boss.addTag(BOSS_TAG + "_tier:" + tier);
		boss.setCustomName(Component.literal(name).withStyle(s -> s.withColor(region.color & 0xFFFFFF).withBold(true)));
		boss.setCustomNameVisible(false); // 2.24: names only show when you look at the mob

		Fight f = new Fight();
		f.boss = boss.getUUID();
		f.tier = tier;
		f.bar = new ServerBossEvent(Component.literal(name),
				region == Region.DEMON ? BossEvent.BossBarColor.RED : region == Region.FROZEN ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.YELLOW,
				BossEvent.BossBarOverlay.NOTCHED_20);
		FIGHTS.put(region.ordinal(), f);
		level.addFreshEntity(boss);

		LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
		if (bolt != null) {
			bolt.moveTo(boss.getX(), boss.getY(), boss.getZ(), 0, 0);
			bolt.setVisualOnly(true);
			level.addFreshEntity(bolt);
		}
		level.playSound(null, boss.getX(), boss.getY(), boss.getZ(), SoundEvents.WITHER_SPAWN, net.minecraft.sounds.SoundSource.HOSTILE, 2f, 0.6f);
		for (ServerPlayer p : level.players()) {
			if (p.distanceToSqr(boss) > 96 * 96) continue;
			Progress.bigTitle(p, name, tier > 1 ? "A Monarch has reawakened, stronger than before" : "A Monarch has awakened", region.color);
			Fx.system(p, "[WARNING] Monarch " + (tier > 1 ? "Reawakened" : "Awakened"), name + " rises from the throne.", region.color);
			Fx.shake(level, p.position(), 4, 2f);
		}
		return boss;
	}

	private static List<ServerPlayer> playersNear(ServerLevel level, Vec3 at, double radius) {
		List<ServerPlayer> list = new ArrayList<>();
		for (ServerPlayer p : level.players()) {
			if (!p.isSpectator() && !p.isCreative() && p.isAlive() && p.position().distanceTo(at) <= radius) list.add(p);
		}
		return list;
	}

	private static void summon(ServerLevel level, Mob boss, EntityType<? extends Mob> type, int count) {
		for (int i = 0; i < count; i++) {
			Mob m = type.create(level);
			if (m == null) continue;
			m.moveTo(boss.getX() + level.random.nextDouble() * 6 - 3, boss.getY(), boss.getZ() + level.random.nextDouble() * 6 - 3, 0, 0);
			m.finalizeSpawn(level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
			level.addFreshEntity(m); // buffed and named by onLoad
			Fx.particles(level, ParticleTypes.SOUL, m.position().add(0, 0.5, 0), 15, 0.3, 0.05);
			if (boss.getTarget() != null) m.setTarget(boss.getTarget());
		}
	}

	private static void abilities(ServerLevel level, Mob boss, Region region, Fight f) {
		f.clock++;
		List<ServerPlayer> near = playersNear(level, boss.position(), 32);
		if (near.isEmpty()) return;
		// ---- form 2: Awakened, at two thirds of its health
		if (!f.enraged && boss.getHealth() < boss.getMaxHealth() * 0.66f) {
			f.enraged = true;
			if (boss instanceof com.ascend.entity.MonarchForm mf) mf.setForm(1);
			Anims.play(boss, Anim.ROAR);
			Combat.give(boss, MobEffects.DAMAGE_BOOST, 20 * 900, 1);
			Combat.give(boss, MobEffects.MOVEMENT_SPEED, 20 * 900, 1);
			Progress.set(boss, Attributes.SCALE, Ascend.id("monarch_form"), 0.15, AttributeModifier.Operation.ADD_VALUE);
			Fx.particles(level, ParticleTypes.EXPLOSION_EMITTER, boss.position().add(0, 1, 0), 1, 0, 0);
			for (ServerPlayer p : near) {
				Progress.bigTitle(p, "AWAKENED", region.bossName + " unleashes their true power", region.color);
				Fx.shake(level, p.position(), 4, 2.5f);
			}
		}
		// ---- form 3: Final Form, at one third: a transformation, then a new body and new moves
		if (!f.finalForm && boss.getHealth() < boss.getMaxHealth() * 0.33f) {
			f.finalForm = true;
			transform(level, boss, region, f, near);
		}
		if (f.enraged) { // the Awakened aura
			int c = region.color & 0xFFFFFF;
			Fx.ring(level, Fx.dust(c, 1.4f), boss.position().add(0, 0.2, 0), f.finalForm ? 3.2 : 2.2, f.finalForm ? 28 : 18);
		}
		if (level.getGameTime() < f.transformingUntil) return;
		// Divine Shield: Aurelion can't be hurt while its guardians live (15 s at most)
		if (f.shieldEnd > 0) {
			boolean guarded = false;
			for (UUID id : f.shieldGuards) {
				Entity g = level.getEntity(id);
				if (g != null && g.isAlive()) guarded = true;
			}
			if (!guarded || level.getGameTime() > f.shieldEnd) {
				f.shieldEnd = 0;
				boss.setInvulnerable(false);
				Fx.sound(level, boss.position(), SoundEvents.GLASS_BREAK, 2f, 0.6f);
				for (ServerPlayer p : near) Fx.system(p, "[Divine Shield]", "The shield shatters!", region.color);
			} else {
				Fx.ring(level, ParticleTypes.END_ROD, boss.position().add(0, 1.5, 0), 2.2, 24);
			}
		}
		// abilities() runs once a second; higher Awakening stars and later phases attack more often
		int period = Math.max(2, (f.finalForm ? 3 : f.enraged ? 4 : 5) - (f.tier >= 3 ? 1 : 0) - (f.tier >= 6 ? 1 : 0));
		if (f.clock % period != 0) return;
		int move = f.step++ % (f.finalForm ? 9 : f.enraged ? 7 : 6); // 6 moves, +1 Awakened, +2 in the Final Form
		final float dm = (float) Formulas.tierDmg(f.tier) * (f.finalForm ? 1.25f : 1f);
		if (move >= 6) {
			formMoves(level, boss, region, f, near, move - 6, dm);
			return;
		}
		final int extra = f.tier >= 4 ? 1 + (f.tier - 4) / 3 : 0; // more minions from \u26054
		if (move >= 4) {
			newMoves(level, boss, region, f, near, move == 4, dm);
			return;
		}
		switch (region) {
			case DEMON -> {
				if (move == 0) { // Hellfire Ring: raise the blade, slam it down
					Anims.play(boss, Anim.SLAM);
					Fx.telegraph(level, Fx.dust(0xFF5A1E, 1.6f), boss.position().add(0, 0.2, 0), 8, 14); // 2.26: glows until the hit lands
					Fx.later(14, () -> {
						if (!boss.isAlive()) return;
						Fx.ring(level, ParticleTypes.FLAME, boss.position().add(0, 0.3, 0), 7, 60);
						Fx.sound(level, boss.position(), SoundEvents.BLAZE_SHOOT, 1.5f, 0.5f);
						Fx.shake(level, boss.position(), 16, 1.4f);
						for (ServerPlayer p : playersNear(level, boss.position(), 8)) {
							p.igniteForSeconds(6f);
							p.hurt(boss.damageSources().mobAttack(boss), 10 * dm);
							Fx.impact(p, Fx.IMPACT_RED, 0.6f);
						}
					});
				} else if (move == 1) {
					Anims.play(boss, Anim.SUMMON);
					summon(level, boss, level.random.nextBoolean() ? ModEntities.DEMON_LEGIONNAIRE : ModEntities.HELLFIRE_ARCHER, 3 + extra);
				} else if (move == 3) { // Inferno Cleave: one huge horizontal cut in front of him
					Anims.play(boss, Anim.CLEAVE);
					Fx.sound(level, boss.position(), SoundEvents.BLAZE_AMBIENT, 1.5f, 0.5f);
					Fx.later(15, () -> {
						if (!boss.isAlive()) return;
						Vec3 look = boss.getLookAngle().multiply(1, 0, 1).normalize();
						for (int i = -8; i <= 8; i++) { // a fan of flame in front
							double a = Math.toRadians(i * 11);
							Vec3 dir = new Vec3(look.x * Math.cos(a) - look.z * Math.sin(a), 0, look.x * Math.sin(a) + look.z * Math.cos(a));
							for (double d = 2; d <= 9; d += 1.5)
								level.sendParticles(ParticleTypes.FLAME, boss.getX() + dir.x * d, boss.getY() + 1.5, boss.getZ() + dir.z * d, 2, 0.1, 0.2, 0.1, 0.02);
						}
						Fx.sound(level, boss.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 2f, 0.5f);
						Fx.shake(level, boss.position(), 16, 1.2f);
						for (ServerPlayer p : playersNear(level, boss.position(), 10)) {
							Vec3 to = p.position().subtract(boss.position()).multiply(1, 0, 1);
							if (to.lengthSqr() > 1 && to.normalize().dot(look) < -0.1) continue; // only in front of him
							p.hurt(boss.damageSources().mobAttack(boss), 16 * dm);
							p.igniteForSeconds(4f);
							Vec3 push = to.normalize().scale(1.4);
							p.setDeltaMovement(push.x, 0.5, push.z);
							p.hurtMarked = true;
							Fx.impact(p, Fx.IMPACT_RED, 0.8f);
						}
					});
				} else { // meteor on a player
					Anims.play(boss, Anim.CAST);
					ServerPlayer target = near.get(level.random.nextInt(near.size()));
					Vec3 at = target.position();
					Fx.system(target, "[DANGER]", "A meteor is falling on you. Move!", Fx.RED);
					for (int i = 0; i < 30; i += 5) Fx.later(i, () -> Fx.ring(level, ParticleTypes.FLAME, at.add(0, 0.2, 0), 3.5, 30));
					Fx.later(30, () -> {
						level.explode(boss, at.x, at.y, at.z, 3f, Level.ExplosionInteraction.NONE);
						for (ServerPlayer p : playersNear(level, at, 4)) p.hurt(boss.damageSources().mobAttack(boss), 18 * dm);
					});
				}
			}
			case FROZEN -> {
				if (move == 0) { // Blizzard
					Anims.play(boss, Anim.ROAR);
					Fx.particles(level, ParticleTypes.SNOWFLAKE, boss.position().add(0, 2, 0), 200, 8, 0.05);
					Fx.sound(level, boss.position(), SoundEvents.POWDER_SNOW_STEP, 2f, 0.5f);
					for (ServerPlayer p : near) if (p.distanceTo(boss) < 12) {
						Combat.give(p, MobEffects.MOVEMENT_SLOWDOWN, 100, 2);
						Combat.give(p, MobEffects.DIG_SLOWDOWN, 100, 1);
						p.setTicksFrozen(Math.max(p.getTicksFrozen(), 200));
						p.hurt(boss.damageSources().mobAttack(boss), 8 * dm);
					}
				} else if (move == 1) { // Frozen Spikes under every player
					Anims.play(boss, Anim.SLAM);
					for (ServerPlayer p : near) {
						Vec3 at = p.position();
						Fx.telegraph(level, ParticleTypes.SNOWFLAKE, at.add(0, 0.1, 0), 1.5, 25); // 2.26: glows until the hit lands
						Fx.later(25, () -> {
							Fx.particles(level, ParticleTypes.ITEM_SNOWBALL, at.add(0, 0.5, 0), 40, 0.6, 0.2);
							for (ServerPlayer hit : playersNear(level, at, 2)) {
								hit.hurt(boss.damageSources().mobAttack(boss), 14 * dm);
								hit.setDeltaMovement(hit.getDeltaMovement().add(0, 1.0, 0));
								hit.hurtMarked = true;
							}
						});
					}
				} else if (move == 3) { // Glacial Volley: three fans of frost arrows
					Anims.play(boss, Anim.VOLLEY);
					LivingEntity aim = boss.getTarget() != null ? boss.getTarget() : near.get(0);
					for (int shot : new int[]{9, 17, 24}) {
						Fx.later(shot, () -> {
							if (!boss.isAlive() || !aim.isAlive()) return;
							Fx.sound(level, boss.position(), SoundEvents.SKELETON_SHOOT, 1.5f, 1.4f);
							for (int k = -2; k <= 2; k++) {
								net.minecraft.world.entity.projectile.Arrow arrow = new net.minecraft.world.entity.projectile.Arrow(level, boss,
										new ItemStack(Items.ARROW), null);
								arrow.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
								arrow.setBaseDamage(4 * dm);
								double dx = aim.getX() - boss.getX(), dz = aim.getZ() - boss.getZ();
								double dy = aim.getY(0.4) - arrow.getY();
								double yaw = Math.atan2(dz, dx) + k * 0.12;
								double flat = Math.sqrt(dx * dx + dz * dz);
								arrow.shoot(Math.cos(yaw) * flat, dy + flat * 0.15, Math.sin(yaw) * flat, 2.2f, 1f);
								arrow.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
								level.addFreshEntity(arrow);
							}
							Fx.particles(level, ParticleTypes.SNOWFLAKE, boss.position().add(0, 3, 0), 20, 0.6, 0.05);
						});
					}
				} else {
					Anims.play(boss, Anim.SUMMON);
					summon(level, boss, ModEntities.ICE_ELF_ARCHER, 3 + extra);
				}
			}
			case CELESTIAL -> {
				if (move == 0) { // Judgment: lightning on every player after a warning
					Anims.play(boss, Anim.CAST);
					for (ServerPlayer p : near) {
						Vec3 at = p.position();
						Fx.particles(level, ParticleTypes.END_ROD, at.add(0, 3, 0), 30, 0.5, 0.05);
						Fx.later(20, () -> {
							LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
							if (bolt != null) {
								bolt.moveTo(at.x, at.y, at.z, 0, 0);
								bolt.setVisualOnly(true);
								level.addFreshEntity(bolt);
							}
							for (ServerPlayer hit : playersNear(level, at, 2.5)) hit.hurt(boss.damageSources().mobAttack(boss), 14 * dm);
						});
					}
				} else if (move == 1) { // Ascension: lift players, the fall hurts
					Anims.play(boss, Anim.SUMMON);
					for (ServerPlayer p : near) if (p.distanceTo(boss) < 12) Combat.give(p, MobEffects.LEVITATION, 40, 2);
					Fx.sound(level, boss.position(), SoundEvents.EVOKER_CAST_SPELL, 2f, 1.4f);
				} else if (move == 3) { // Radiance: wings wrap, then a burst of light that throws everyone back
					Anims.play(boss, Anim.RADIANCE);
					Fx.particles(level, ParticleTypes.END_ROD, boss.position().add(0, 2, 0), 40, 1, 0.02);
					Fx.later(17, () -> {
						if (!boss.isAlive()) return;
						Fx.ring(level, ParticleTypes.END_ROD, boss.position().add(0, 1, 0), 6, 80);
						Fx.ring(level, ParticleTypes.FIREWORK, boss.position().add(0, 1.5, 0), 10, 100);
						Fx.sound(level, boss.position(), SoundEvents.BEACON_POWER_SELECT, 2f, 1.6f);
						Fx.shake(level, boss.position(), 16, 1.0f);
						for (ServerPlayer p : playersNear(level, boss.position(), 11)) {
							p.hurt(boss.damageSources().mobAttack(boss), 12 * dm);
							Combat.give(p, MobEffects.BLINDNESS, 30, 0);
							Vec3 push = p.position().subtract(boss.position()).multiply(1, 0, 1).normalize().scale(1.8);
							p.setDeltaMovement(push.x, 0.7, push.z);
							p.hurtMarked = true;
							Fx.impact(p, Fx.IMPACT_WHITE, 0.8f);
						}
						boss.heal(boss.getMaxHealth() * 0.02f);
					});
				} else { // summon angels and heal a little
					Anims.play(boss, Anim.SUMMON);
					summon(level, boss, ModEntities.FALLEN_ANGEL_KNIGHT, 2 + extra);
					boss.heal(boss.getMaxHealth() * 0.04f);
					Fx.particles(level, ParticleTypes.HEART, boss.position().add(0, 2, 0), 10, 0.8, 0.1);
				}
			}
		}
	}

	/** The Final Form: three seconds of transformation (untouchable), then the new body. */
	private static void transform(ServerLevel level, Mob boss, Region region, Fight f, List<ServerPlayer> near) {
		f.transformingUntil = level.getGameTime() + 70;
		boss.setInvulnerable(true);
		boss.setNoAi(true);
		boss.setNoGravity(true);
		boss.setDeltaMovement(0, 0.12, 0);
		boss.hurtMarked = true;
		Anims.play(boss, Anim.ROAR);
		int c = region.color & 0xFFFFFF;
		String title = switch (region) {
			case DEMON -> "The Demon King Unleashed";
			case FROZEN -> "Eternal Winter";
			case CELESTIAL -> "Seraph Ascendant";
		};
		for (ServerPlayer p : near) {
			Progress.bigTitle(p, "FINAL FORM", title, region.color);
			Fx.sound(p, SoundEvents.WITHER_SPAWN, 1f, 0.6f);
		}
		for (int k = 0; k < 14; k++) {
			final int kk = k;
			Fx.later(k * 5, () -> {
				if (!boss.isAlive()) return;
				Fx.ring(level, Fx.dust(c, 2f), boss.position().add(0, 0.3 + kk * 0.25, 0), 1.5 + kk * 0.35, 30);
				level.sendParticles(region == Region.DEMON ? ParticleTypes.FLAME : region == Region.FROZEN ? ParticleTypes.SNOWFLAKE : ParticleTypes.END_ROD,
						boss.getX(), boss.getY() + 1.5, boss.getZ(), 25, 0.6, 1.2, 0.6, 0.05);
				if (kk == 4) boss.setDeltaMovement(Vec3.ZERO);
			});
		}
		Fx.later(70, () -> {
			if (!boss.isAlive()) return;
			if (boss instanceof com.ascend.entity.MonarchForm mf) mf.setForm(2);
			boss.setInvulnerable(false);
			boss.setNoAi(false);
			boss.setNoGravity(false);
			Progress.set(boss, Attributes.SCALE, Ascend.id("monarch_form"), 0.4, AttributeModifier.Operation.ADD_VALUE);
			Combat.give(boss, MobEffects.DAMAGE_RESISTANCE, 20 * 900, 0);
			boss.heal(boss.getMaxHealth() * 0.08f);
			Vfx.flare(level, boss.position().add(0, 2.5, 0), 8, region.color & 0xFFFFFF, 12); // the final form bursts out
			Vfx.pillar(level, boss.position(), 14, 3, region.color & 0xFFFFFF, 18);
			Fx.particles(level, ParticleTypes.EXPLOSION_EMITTER, boss.position().add(0, 2, 0), 2, 1, 0);
			Fx.sound(level, boss.position(), SoundEvents.ENDER_DRAGON_GROWL, 2.5f, 0.6f);
			for (ServerPlayer p : playersNear(level, boss.position(), 40)) {
				Fx.shake(level, p.position(), 4, 3f);
				Fx.impact(p, Fx.IMPACT_WHITE, 1f);
				Vec3 away = p.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
				if (p.distanceTo(boss) < 8) {
					p.setDeltaMovement(away.x * 1.6, 0.6, away.z * 1.6);
					p.hurtMarked = true;
				}
			}
		});
	}

	/** A wall that sweeps across the whole arena with one gap in it: find the gap. */
	private static void sweepWall(ServerLevel level, Mob boss, Vec3 center, float damage, ParticleOptions particle, boolean frost) {
		double ang = level.random.nextDouble() * Math.PI * 2;
		Vec3 dir = new Vec3(Math.cos(ang), 0, Math.sin(ang)), side = new Vec3(-dir.z, 0, dir.x);
		double gap = (level.random.nextDouble() - 0.5) * 2 * (ARENA_R - 6);
		java.util.Set<UUID> hit = new java.util.HashSet<>();
		for (int k = 0; k <= 40; k++) {
			final double along = -ARENA_R + k * (2.0 * ARENA_R / 40);
			Fx.later(20 + k, () -> {
				if (!boss.isAlive()) return;
				for (double w = -ARENA_R; w <= ARENA_R; w += 1.0) {
					if (Math.abs(w - gap) < 2.5) continue;
					Vec3 at = center.add(dir.scale(along)).add(side.scale(w));
					if (at.subtract(center).horizontalDistance() > ARENA_R) continue;
					if ((int) (w * 3 + along) % 2 == 0) level.sendParticles(particle, at.x, at.y + 0.6, at.z, 1, 0.1, 0.4, 0.1, 0.01);
				}
				for (ServerPlayer p : playersNear(level, center, ARENA_R + 2)) {
					Vec3 rel = p.position().subtract(center);
					double a = rel.dot(dir), w = rel.dot(side);
					if (Math.abs(a - along) < 1.0 && Math.abs(w - gap) >= 2.5 && hit.add(p.getUUID())) {
						p.hurt(boss.damageSources().mobAttack(boss), damage);
						if (frost) {
							p.setTicksFrozen(Math.max(p.getTicksFrozen(), 200));
							Combat.give(p, MobEffects.MOVEMENT_SLOWDOWN, 60, 2);
						} else p.igniteForSeconds(5);
						Fx.impact(p, Fx.IMPACT_RED, 0.7f);
					}
				}
			});
		}
		// the tell: where the gap is
		Vec3 g0 = center.add(side.scale(gap)).subtract(dir.scale(ARENA_R)), g1 = center.add(side.scale(gap)).add(dir.scale(ARENA_R));
		for (int t = 0; t < 20; t += 5) Fx.later(t, () -> Fx.line(level, Fx.dust(0x80FF80, 1.5f), g0.add(0, 0.2, 0), g1.add(0, 0.2, 0), 1.2));
	}

	/** The Awakened move (index 0) and the two Final Form moves (1, 2) of each Monarch (2.19). */
	private static void formMoves(ServerLevel level, Mob boss, Region region, Fight f, List<ServerPlayer> near, int which, float dm) {
		AscendWorld.Throne t = AscendWorld.get(level.getServer()).throne(region.ordinal());
		Vec3 center = new Vec3(t.x + 0.5, t.y, t.z + 0.5);
		switch (region) {
			case DEMON -> {
				if (which == 0) { // Meteor Rain: burning rocks on marked spots, everyone's included
					Anims.play(boss, Anim.CAST);
					for (ServerPlayer p : near) Fx.bar(p, "Meteor Rain! Get out of the burning circles.", region.color);
					for (int i = 0; i < 14; i++) {
						Vec3 at = i < near.size() ? near.get(i).position() : center.add(level.random.nextGaussian() * 9, 0, level.random.nextGaussian() * 9);
						int delay = i * 4;
						Fx.later(delay, () -> Fx.telegraph(level, Fx.dust(0xFF5A1E, 1.4f), at.add(0, 0.15, 0), 2.5, 24));
						Fx.later(delay + 12, () -> Vfx.orb(level, at.add(0, 14, 0), new Vec3(0, -14 / 12.0, 0), 1.3, 0xFF6A20, 12)); // the meteor
						Fx.later(delay + 24, () -> {
							Fx.particles(level, ParticleTypes.EXPLOSION, at.add(0, 0.5, 0), 2, 0.4, 0);
							Fx.sound(level, at, SoundEvents.GENERIC_EXPLODE, 1f, 0.8f);
							for (ServerPlayer p : playersNear(level, at, 2.6)) {
								p.hurt(boss.damageSources().mobAttack(boss), 13 * dm);
								p.igniteForSeconds(4);
							}
						});
					}
				} else if (which == 1) { // Hellgate Sweep: walls of hellfire cross the arena - find the gap
					Anims.play(boss, Anim.SUMMON);
					for (ServerPlayer p : near) Fx.bar(p, "Walls of hellfire! Stand in the gap (the green line).", region.color);
					sweepWall(level, boss, center, 16 * dm, ParticleTypes.FLAME, false);
					Fx.later(45, () -> { if (boss.isAlive()) sweepWall(level, boss, center, 16 * dm, ParticleTypes.SOUL_FIRE_FLAME, false); });
				} else { // Apocalypse Blade: a full circle of flame at ground level, twice - jump over it
					Anims.play(boss, Anim.CLEAVE);
					for (ServerPlayer p : near) Fx.bar(p, "Apocalypse Blade! JUMP when the fire ring reaches you.", region.color);
					for (int wave = 0; wave < 2; wave++) {
						final int ww = wave;
						for (int k = 1; k <= 20; k++) {
							final double rr = k;
							Fx.later(20 + ww * 30 + k, () -> {
								if (!boss.isAlive()) return;
								Fx.ring(level, ParticleTypes.FLAME, boss.position().add(0, 0.3, 0), rr, (int) (rr * 7));
								for (ServerPlayer p : playersNear(level, boss.position(), rr + 0.7))
									if (p.position().distanceTo(boss.position()) > rr - 0.9 && p.onGround()) {
										p.hurt(boss.damageSources().mobAttack(boss), 20 * dm);
										p.igniteForSeconds(5);
									}
							});
						}
					}
				}
			}
			case FROZEN -> {
				if (which == 0) { // Blizzard Wall: a wall of ice sweeps the cathedral - find the gap
					Anims.play(boss, Anim.CAST);
					for (ServerPlayer p : near) Fx.bar(p, "Blizzard Wall! Stand in the gap (the green line).", region.color);
					sweepWall(level, boss, center, 14 * dm, ParticleTypes.SNOWFLAKE, true);
				} else if (which == 1) { // Shatterstorm: icicles fall from the roof onto everyone, again and again
					Anims.play(boss, Anim.ROAR);
					for (int k = 0; k < 8; k++) {
						Fx.later(k * 10, () -> {
							if (!boss.isAlive()) return;
							for (ServerPlayer p : playersNear(level, center, ARENA_R + 2)) {
								Vec3 at = p.position().add(level.random.nextGaussian() * 0.8, 0, level.random.nextGaussian() * 0.8);
								Fx.telegraph(level, Fx.dust(0xA8D8FF, 1.2f), at.add(0, 0.1, 0), 1.3, 16); // 2.26: glows until the hit lands
								Fx.later(16, () -> {
									Vfx.pillar(level, at, 3, 0.8, 0xC8ECFF, 10); // an icicle spears down
									Vfx.flare(level, at.add(0, 0.5, 0), 1.4, 0xC8ECFF, 5);
									Fx.sound(level, at, SoundEvents.GLASS_BREAK, 0.8f, 1.3f);
									for (ServerPlayer q : playersNear(level, at, 1.5)) q.hurt(boss.damageSources().freeze(), 8 * dm);
								});
							}
						});
					}
				} else { // Glacier Spiral: ice pillars burst up along a spiral from her
					Anims.play(boss, Anim.SLAM);
					Vec3 from = boss.position();
					for (int k = 0; k < 48; k++) {
						double a = k * 0.42, r = 1.5 + k * 0.38;
						Vec3 at = from.add(Math.cos(a) * r, 0, Math.sin(a) * r);
						Fx.later(13 + k, () -> {
							Vfx.pillar(level, at, 2.6, 0.7, 0xC8ECFF, 10); // ice pillar
							level.sendParticles(ParticleTypes.ITEM_SNOWBALL, at.x, at.y + 0.6, at.z, 4, 0.2, 0.3, 0.2, 0.02);
							for (ServerPlayer p : playersNear(level, at, 1.6)) {
								p.hurt(boss.damageSources().freeze(), 11 * dm);
								p.setDeltaMovement(p.getDeltaMovement().add(0, 0.9, 0));
								p.hurtMarked = true;
							}
						});
					}
				}
			}
			case CELESTIAL -> {
				if (which == 0) { // Seraphic Lances: two beams of light turn around him - keep out of their path
					Anims.play(boss, Anim.CAST);
					double start = level.random.nextDouble() * Math.PI * 2;
					for (int kk = 0; kk < 60; kk += 2) {
						final int k = kk;
						final double a = start + k * 0.06;
						Fx.later(k, () -> {
							if (!boss.isAlive()) return;
							for (int beam = 0; beam < 2; beam++) {
								double b = a + beam * Math.PI;
								Vec3 d = new Vec3(Math.cos(b), 0, Math.sin(b));
								Vec3 from = boss.position().add(0, 1.2, 0), to = from.add(d.scale(ARENA_R + 2));
								Fx.line(level, k < 14 ? Fx.dust(0xFFF0A0, 0.8f) : ParticleTypes.END_ROD, from, to, 0.8);
								if (k < 14) continue; // the first moments are only a warning
								for (ServerPlayer p : playersNear(level, from, ARENA_R + 2)) {
									Vec3 rel = p.position().add(0, 1, 0).subtract(from);
									double along = rel.dot(d);
									if (along > 0 && rel.subtract(d.scale(along)).length() < 1.1) p.hurt(boss.damageSources().indirectMagic(boss, boss), 6 * dm);
								}
							}
						});
					}
				} else if (which == 1) { // Heaven's Gate: half the arena is marked, then pillars of light fall there
					Anims.play(boss, Anim.SUMMON);
					for (int wave = 0; wave < 2; wave++) {
						List<int[]> cells = new ArrayList<>();
						for (int gx = -3; gx < 3; gx++) for (int gz = -3; gz < 3; gz++) if (level.random.nextBoolean()) cells.add(new int[]{gx, gz});
						int base = wave * 45;
						for (int k = 0; k < 30; k += 6)
							Fx.later(base + k, () -> { for (int[] c : cells) Fx.ring(level, Fx.dust(0xFFE89A, 1.3f), center.add(c[0] * 7 + 3.5, 0.15, c[1] * 7 + 3.5), 2.6, 12); });
						Fx.later(base + 32, () -> {
							for (int[] c : cells) {
								Vec3 at = center.add(c[0] * 7 + 3.5, 0, c[1] * 7 + 3.5);
								Vfx.pillar(level, at, 10, 3.2, 0xFFE89A, 12); // a column of judgement light
								Vfx.wave(level, at, 3.6, 0xFFF4C0, 10);
								for (ServerPlayer p : playersNear(level, at, 4.2))
									if (Math.abs(p.getX() - at.x) < 3.5 && Math.abs(p.getZ() - at.z) < 3.5) p.hurt(boss.damageSources().indirectMagic(boss, boss), 16 * dm);
							}
							Fx.sound(level, center, SoundEvents.BEACON_POWER_SELECT, 2f, 0.7f);
						});
					}
				} else { // Wings of Judgment: he rises and rains feathers of light on everyone, then lands with a burst
					Anims.play(boss, Anim.RADIANCE);
					boss.setNoGravity(true);
					boss.setDeltaMovement(0, 0.6, 0);
					boss.hurtMarked = true;
					Fx.later(8, () -> boss.setDeltaMovement(Vec3.ZERO));
					for (int k = 0; k < 5; k++)
						Fx.later(10 + k * 7, () -> {
							if (!boss.isAlive()) return;
							for (ServerPlayer p : playersNear(level, boss.position(), ARENA_R + 6))
								MobStyles.bolt(level, boss, p, false, 1.2, ParticleTypes.END_ROD, 40, (v, at) -> v.hurt(boss.damageSources().indirectMagic(boss, boss), 5 * dm));
						});
					Fx.later(50, () -> {
						boss.setNoGravity(false);
						Fx.later(10, () -> {
							if (!boss.isAlive()) return;
							Fx.ring(level, ParticleTypes.END_ROD, boss.position().add(0, 0.5, 0), 7, 80);
							for (ServerPlayer p : playersNear(level, boss.position(), 7)) {
								p.hurt(boss.damageSources().indirectMagic(boss, boss), 14 * dm);
								Vec3 away = p.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
								p.setDeltaMovement(away.x * 1.5, 0.6, away.z * 1.5);
								p.hurtMarked = true;
							}
						});
					});
				}
			}
		}
	}

	/** The two moves each Monarch gained in 2.15 (their style: chains and eruptions / a prison and absolute zero / beams and a shield). */
	private static void newMoves(ServerLevel level, Mob boss, Region region, Fight f, List<ServerPlayer> near, boolean first, float dm) {
		AscendWorld.Throne t = AscendWorld.get(level.getServer()).throne(region.ordinal());
		Vec3 center = new Vec3(t.x + 0.5, t.y, t.z + 0.5);
		LivingEntity target = boss.getTarget() != null ? boss.getTarget() : near.get(0);
		switch (region) {
			case DEMON -> {
				if (first) { // Chains of Hell: drags everyone to him, then the Hellfire Ring goes off
					Anims.play(boss, Anim.CAST);
					for (ServerPlayer p : near) {
						Fx.system(p, "[DANGER]", "Chains of Hell! Break free or burn.", Fx.RED);
						Combat.give(p, MobEffects.MOVEMENT_SLOWDOWN, 30, 2);
					}
					for (int k = 0; k < 16; k += 2) {
						Fx.later(k, () -> {
							if (!boss.isAlive()) return;
							for (ServerPlayer p : near) {
								Fx.line(level, Fx.dust(0x8A1A10, 1.2f), boss.position().add(0, 1.5, 0), p.position().add(0, 1, 0), 0.8);
								Vec3 pull = boss.position().subtract(p.position()).multiply(1, 0, 1);
								if (pull.lengthSqr() < 6) continue;
								Vec3 v = pull.normalize().scale(0.35);
								p.setDeltaMovement(v.x, 0.05, v.z);
								p.hurtMarked = true;
							}
						});
					}
					Fx.later(24, () -> {
						if (!boss.isAlive()) return;
						Anims.play(boss, Anim.SLAM);
						Fx.later(13, () -> {
							if (!boss.isAlive()) return;
							Fx.ring(level, ParticleTypes.FLAME, boss.position().add(0, 0.3, 0), 6, 70);
							Fx.shake(level, boss.position(), 16, 1.6f);
							for (ServerPlayer p : playersNear(level, boss.position(), 6.5)) {
								p.hurt(boss.damageSources().mobAttack(boss), 14 * dm);
								p.igniteForSeconds(5f);
							}
						});
					});
				} else { // Infernal Eruption: waves of fire geysers all over the arena
					Anims.play(boss, Anim.SLAM);
					int waves = f.finalForm ? 4 : 3;
					for (int wave = 0; wave < waves; wave++) {
						List<Vec3> spots = new ArrayList<>();
						for (ServerPlayer p : near) spots.add(p.position());
						for (int i = 0; i < 8; i++) {
							double a = level.random.nextDouble() * Math.PI * 2, r = 2 + level.random.nextDouble() * 13;
							spots.add(center.add(Math.cos(a) * r, 0, Math.sin(a) * r));
						}
						int start = wave * 14;
						for (Vec3 at : spots) for (int i = 0; i < 18; i += 6) Fx.later(start + i, () -> Fx.ring(level, Fx.dust(0xFF5A1E, 1.6f), at.add(0, 0.15, 0), 1.8, 20));
						Fx.later(start + 18, () -> {
							if (!boss.isAlive()) return;
							Set<ServerPlayer> hit = new HashSet<>();
							for (Vec3 at : spots) {
								Vfx.pillar(level, at, 5, 1.4, 0xFF6A1E, 12); // eruption
								Vfx.flare(level, at.add(0, 0.6, 0), 2, 0xFFB040, 6);
								level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.5, at.z, 6, 0.4, 0.2, 0.4, 0);
								for (ServerPlayer p : playersNear(level, at, 2)) if (hit.add(p)) {
									p.hurt(boss.damageSources().mobAttack(boss), 12 * dm);
									p.igniteForSeconds(4f);
									p.setDeltaMovement(p.getDeltaMovement().add(0, 0.8, 0));
									p.hurtMarked = true;
								}
							}
							Fx.sound(level, center, SoundEvents.BLAZE_SHOOT, 2f, 0.5f);
						});
					}
				}
			}
			case FROZEN -> {
				if (first) { // Glacial Prison: the target is frozen in place while she looses arrows at it
					Anims.play(boss, Anim.CAST);
					if (target instanceof ServerPlayer p) {
						Combat.give(p, MobEffects.MOVEMENT_SLOWDOWN, 60, 6);
						Combat.give(p, MobEffects.JUMP, 60, 250);
						p.setTicksFrozen(Math.max(p.getTicksFrozen(), 240));
						Fx.system(p, "[DANGER]", "Glacial Prison! You are frozen in place.", region.color);
						for (int i = 0; i < 60; i += 6)
							for (double h = 0.2; h < 2.4; h += 0.7) {
								final double hh = h;
								Fx.later(i, () -> Fx.ring(level, ParticleTypes.SNOWFLAKE, p.position().add(0, hh, 0), 1.1, 12));
							}
						for (int shot : new int[]{18, 28, 38, 48}) {
							Fx.later(shot, () -> {
								if (!boss.isAlive() || !p.isAlive()) return;
								Anims.play(boss, Anim.VOLLEY);
								net.minecraft.world.entity.projectile.Arrow arrow = new net.minecraft.world.entity.projectile.Arrow(level, boss, new ItemStack(Items.ARROW), null);
								arrow.setBaseDamage(5 * dm);
								arrow.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
								double dx = p.getX() - boss.getX(), dz = p.getZ() - boss.getZ(), flat = Math.sqrt(dx * dx + dz * dz);
								arrow.shoot(dx, p.getY(0.5) - arrow.getY() + flat * 0.12, dz, 2.6f, 0.5f);
								arrow.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
								level.addFreshEntity(arrow);
								Fx.sound(level, boss.position(), SoundEvents.SKELETON_SHOOT, 1.5f, 1.5f);
							});
						}
					}
				} else if (f.enraged) { // Absolute Zero: only the throne's lights keep you alive
					Anims.play(boss, Anim.ROAR);
					List<Vec3> lights = new ArrayList<>();
					for (int i = 0; i < 8; i++) {
						double a = Math.PI * 2 * i / 8;
						lights.add(new Vec3(t.x + 0.5 + Math.round(Math.cos(a) * PILLAR_R), t.y, t.z + 0.5 + Math.round(Math.sin(a) * PILLAR_R)));
					}
					for (ServerPlayer p : near) {
						Progress.bigTitle(p, "ABSOLUTE ZERO", "Stand next to a glowing pillar!", region.color);
						Fx.sound(p, SoundEvents.POWDER_SNOW_STEP, 1f, 0.4f);
					}
					for (int i = 0; i < 60; i += 10) Fx.later(i, () -> { for (Vec3 l : lights) Fx.ring(level, Fx.dust(0xA890FF, 1.5f), l.add(0, 0.2, 0), 2.5, 24); });
					Fx.later(60, () -> {
						if (!boss.isAlive()) return;
						Fx.particles(level, ParticleTypes.SNOWFLAKE, center.add(0, 3, 0), 400, 10, 0.05);
						Fx.sound(level, center, SoundEvents.GLASS_BREAK, 2f, 0.4f);
						for (ServerPlayer p : playersNear(level, center, ARENA_R + 3)) {
							boolean safe = false;
							for (Vec3 l : lights) if (l.multiply(1, 0, 1).distanceToSqr(p.position().multiply(1, 0, 1)) < 3 * 3) safe = true;
							if (safe) continue;
							p.hurt(boss.damageSources().mobAttack(boss), 26 * dm);
							p.setTicksFrozen(Math.max(p.getTicksFrozen(), 300));
							Combat.give(p, MobEffects.MOVEMENT_SLOWDOWN, 100, 3);
							Fx.impact(p, Fx.IMPACT_WHITE, 1f);
						}
					});
				} else { // before her rage: a lighter Frost Nova
					Anims.play(boss, Anim.ROAR);
					Fx.particles(level, ParticleTypes.SNOWFLAKE, boss.position().add(0, 2, 0), 150, 6, 0.05);
					for (ServerPlayer p : playersNear(level, boss.position(), 9)) {
						p.hurt(boss.damageSources().mobAttack(boss), 10 * dm);
						p.setTicksFrozen(Math.max(p.getTicksFrozen(), 200));
					}
				}
			}
			case CELESTIAL -> {
				if (first) { // Halo of Judgment: six beams of light turn around him
					Anims.play(boss, Anim.CAST);
					double base = level.random.nextDouble() * Math.PI;
					int pulses = f.finalForm ? 4 : 3;
					for (int pulse = -1; pulse < pulses; pulse++) {
						final int pp = pulse;
						Fx.later(pulse < 0 ? 0 : 18 + pulse * 8, () -> {
							if (!boss.isAlive()) return;
							Vec3 o = boss.position().add(0, 1, 0);
							for (int k = 0; k < 6; k++) {
								double a = base + k * Math.PI / 3 + Math.max(0, pp) * Math.toRadians(14);
								Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
								if (pp < 0) { // the warning
									Fx.line(level, Fx.dust(0xFFE08A, 1f), o.subtract(0, 0.8, 0), o.add(dir.scale(15)).subtract(0, 0.8, 0), 0.7);
									continue;
								}
								Fx.line(level, ParticleTypes.END_ROD, o, o.add(dir.scale(15)), 0.5);
								for (ServerPlayer p : near) {
									Vec3 rel = p.position().add(0, 1, 0).subtract(o);
									double along = rel.dot(dir);
									if (along < 0 || along > 15) continue;
									if (o.add(dir.scale(along)).distanceToSqr(p.position().add(0, 1, 0)) < 1.5 * 1.5) {
										p.hurt(boss.damageSources().mobAttack(boss), 9 * dm);
										Fx.impact(p, Fx.IMPACT_WHITE, 0.6f);
									}
								}
							}
							if (pp >= 0) Fx.sound(level, o, SoundEvents.BEACON_ACTIVATE, 1.5f, 1.8f);
						});
					}
				} else if (f.enraged && f.shieldEnd == 0) { // Divine Shield: invulnerable until his two guardians fall
					Anims.play(boss, Anim.SUMMON);
					f.shieldGuards.clear();
					for (int i = 0; i < 2; i++) {
						Mob g = ModEntities.SERAPH_CASTER.create(level);
						if (g == null) continue;
						double a = Math.PI * i;
						g.moveTo(center.x + Math.cos(a) * 7, t.y, center.z + Math.sin(a) * 7, 0, 0);
						g.finalizeSpawn(level, level.getCurrentDifficultyAt(g.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
						g.setGlowingTag(true);
						level.addFreshEntity(g);
						f.shieldGuards.add(g.getUUID());
					}
					boss.setInvulnerable(true);
					f.shieldEnd = level.getGameTime() + 20 * 15;
					for (ServerPlayer p : near) Progress.bigTitle(p, "DIVINE SHIELD", "Slay the two glowing Seraphs to break it", region.color);
				} else { // the angels descend, and he heals
					Anims.play(boss, Anim.SUMMON);
					summon(level, boss, ModEntities.FALLEN_ANGEL_KNIGHT, 2);
					boss.heal(boss.getMaxHealth() * 0.03f);
				}
			}
		}
	}

	public static void onDeath(LivingEntity dead, DamageSource source) {
		if (Garrison.isCaptain(dead) && dead.level() instanceof ServerLevel gl && isRealm(gl)) onWardenDeath(gl, dead); // 2.42
		if (!dead.getTags().contains(BOSS_TAG) || !(dead.level() instanceof ServerLevel level)) return;
		for (Region region : Region.values()) {
			Fight f = FIGHTS.get(region.ordinal());
			if (f == null || !dead.getUUID().equals(f.boss)) continue;
			FIGHTS.remove(region.ordinal());
			if (f.bar != null) f.bar.removeAllPlayers();
			AscendWorld w = AscendWorld.get(level.getServer());
			w.throne(region.ordinal()).readyAtMillis = System.currentTimeMillis() + 24L * 3600 * 1000; // rests for one real day
			w.throne(region.ordinal()).garrisonUp = false;   // 2.42: a fresh garrison and Warden return with it
			w.throne(region.ordinal()).wardenDown = false;
			w.setDirty();
			Fx.particles(level, ParticleTypes.TOTEM_OF_UNDYING, dead.position().add(0, 2, 0), 150, 2, 0.6);
			int tier = f.tier;
			double mult = Formulas.tierReward(tier);
			int xp = (int) (15000 * mult), gold = (int) (8000 * mult);
			int sigils = 1 + (tier - 1) / 2, mats = 6 + 2 * (tier - 1), essence = 2 + (tier - 1);
			String name = region.bossName + Formulas.stars(tier);
			for (ServerPlayer p : playersNear(level, dead.position(), 64)) {
				PlayerData d = Progress.data(p);
				boolean first = (d.monarchsSlain & (1 << region.ordinal())) == 0;
				boolean record = tier > d.monarchBestTier;
				d.monarchsSlain |= 1 << region.ordinal();
				d.monarchBestTier = Math.max(d.monarchBestTier, tier);
				d.bossKills++;
				give(p, new ItemStack(Content.MONARCH_SIGIL, sigils));
				give(p, new ItemStack(region.material(), mats));
				give(p, new ItemStack(Content.AWAKENING_ESSENCE, essence));
				Progress.giveGold(p, gold);
				Progress.bigTitle(p, "MONARCH SLAIN", name, region.color);
				Fx.system(p, "[" + (first ? "First Victory" : record && tier > 1 ? "New Record: \u2605" + tier : "Victory") + "] " + name,
						xp + " XP, " + gold + " Gold, " + sigils + " Sigil(s), " + mats + " " + new ItemStack(region.material()).getHoverName().getString() + ", " + essence + " Essence. It returns in 24 hours.", region.color);
				Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.8f);
				Progress.giveXp(p, xp);
				Gear.rollGearDrop(p, dead, Gear.MONARCH, 0.10f + 0.02f * (tier - 1));
				Trophies.award(p, Trophies.Kind.values()[4 + region.ordinal()]); // Azgaroth, Sylvara, Aurelion
				Progress.checkTitles(p);
				if (d.monarchsSlain == 7 && first) {
					Progress.bigTitle(p, "KING OF MONARCHS", "All three Monarchs have fallen", 0xFFFFD27A);
					for (ServerPlayer all : level.getServer().getPlayerList().getPlayers())
						Fx.chat(all, "[System] " + p.getName().getString() + " has defeated all three Monarchs and become the King of Monarchs!", 0xFFFFD27A);
				}
			}
			return;
		}
	}

	private static void give(ServerPlayer p, ItemStack stack) {
		if (!p.getInventory().add(stack)) p.drop(stack, false);
	}

	// ================================================================ ticking

	public static void tick(MinecraftServer server, long tick) {
		ServerLevel realm = server.getLevel(REALM);
		if (realm == null) return;
		if (!ARENA_JOBS.isEmpty()) tickArenaJobs(realm, tick);
		if (tick % 5 != 0) return;
		AscendWorld w = AscendWorld.get(server);
		List<ServerPlayer> players = realm.players();
		for (Region region : Region.values()) {
			AscendWorld.Throne t = w.throne(region.ordinal());
			Fight f = FIGHTS.get(region.ordinal());
			if (!t.located) {
				if (!players.isEmpty() && tick % 200 == 0) locateThrones(realm, players.get(0).blockPosition());
				continue;
			}
			Vec3 center = new Vec3(t.x + 0.5, t.built ? t.y : 100, t.z + 0.5);
			boolean someoneClose = false, someoneAtThrone = false, buildClose = false, garrisonClose = false;
			int strongest = 0;
			for (ServerPlayer p : players) {
				double dx = p.getX() - center.x, dz = p.getZ() - center.z;
				double horiz = Math.sqrt(dx * dx + dz * dz);
				if (horiz < 96) someoneClose = true;
				if (horiz < 140) buildClose = true;
				if (horiz < 110 && !p.isSpectator()) garrisonClose = true;
				if (horiz < ARENA_R && t.built && Math.abs(p.getY() - t.y) < 12 && !p.isSpectator()) {
					someoneAtThrone = true;
					strongest = Math.max(strongest, Progress.data(p).level);
				}
			}
			if (ARENA_JOBS.containsKey(region.ordinal())) continue; // being built: no Monarch until it is finished
			if ((!t.built || (t.style < ARENA_STYLE && f == null)) && buildClose) {
				buildThrone(realm, t, region); // starts the progressive build; also rebuilds older arenas once as the 2.24 ones
				w.setDirty();
				continue;
			}
			if (!t.built) continue;

			// ambient throne glow
			if (someoneClose && tick % 10 == 0 && f == null) {
				realm.sendParticles(ParticleTypes.END_ROD, t.x + 0.5, t.y + 3.5, t.z + 0.5 + homeZ(region) - 4, 3, 0.4, 0.6, 0.4, 0.01);
			}

			if (f == null) {
				long left = t.readyAtMillis - System.currentTimeMillis();
				// 2.42: the garrison stands up when someone approaches a throne whose Monarch is ready
				if (!t.garrisonUp && garrisonClose && left <= 0 && t.style == ARENA_STYLE
						&& realm.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(t.x >> 4, t.z >> 4))) {
					raiseGarrison(realm, t, region);
					w.setDirty();
				}
				if (someoneAtThrone && left > 0) { // resting for a real day after its defeat
					if (tick % 200 == 0) for (ServerPlayer p : players)
						if (Math.hypot(p.getX() - center.x, p.getZ() - center.z) < ARENA_R)
							Fx.bar(p, region.bossName + " is regaining strength. Returns in " + (left / 3600000) + "h " + (left / 60000 % 60) + "m (real time).", region.color);
				} else if (someoneAtThrone && t.style == ARENA_STYLE && (!t.garrisonUp || !t.wardenDown)) {
					// 2.42: the Monarch only rises once its Throne Warden has been beaten
					if (t.garrisonUp && tick % 60 == 0) for (ServerPlayer p : players)
						if (Math.hypot(p.getX() - center.x, p.getZ() - center.z) < ARENA_R)
							Fx.bar(p, "Defeat the " + wardenName(region) + " to wake " + region.bossName + ".", region.color);
				} else if (someoneAtThrone) {
					// 2.40.1: only once the throne's chunks have their entities loaded. Spawning earlier (e.g. right
					// after logging in at the throne) lost the new Monarch when the chunk finished loading (found
					// on the test server), leaving a fight with no boss and no music.
					long throneChunk = net.minecraft.world.level.ChunkPos.asLong((t.x) >> 4, (int) Math.floor(t.z + homeZ(region)) >> 4);
					if (realm.areEntitiesLoaded(throneChunk))
						spawnBoss(realm, t, region, Formulas.awakening(strongest, Formulas.MONARCH_BASE_LEVEL));
				}
				continue;
			}
			Entity e = realm.getEntity(f.boss);
			if (!(e instanceof Mob boss) || !boss.isAlive()) {
				if (e == null && someoneAtThrone && ++f.lostTicks > 40) { // 2.40.1: the boss is gone but players wait: start over
					if (f.bar != null) f.bar.removeAllPlayers();
					FIGHTS.remove(region.ordinal());
					continue;
				}
				if (e == null && !someoneClose) { // unloaded with nobody around: forget the fight
					if (f.bar != null) f.bar.removeAllPlayers();
					FIGHTS.remove(region.ordinal());
				}
				continue;
			}
			f.bar.setProgress(Math.max(0, boss.getHealth() / boss.getMaxHealth()));
			for (ServerPlayer p : players) {
				if (p.distanceTo(boss) < 64) f.bar.addPlayer(p);
				else f.bar.removePlayer(p);
			}
			// the Monarch never leaves its throne arena
			double bx = boss.getX() - center.x, bz = boss.getZ() - center.z;
			if (bx * bx + bz * bz > (ARENA_R + 1) * (ARENA_R + 1) || boss.getY() < t.y - 8) {
				Fx.particles(realm, ParticleTypes.REVERSE_PORTAL, boss.position().add(0, 1, 0), 50, 0.6, 0.1);
				boss.teleportTo(center.x, t.y, center.z + homeZ(region));
				boss.setDeltaMovement(Vec3.ZERO);
			}
			List<ServerPlayer> near = new ArrayList<>();
			for (ServerPlayer p : players)
				if (!p.isSpectator() && p.isAlive() && Math.hypot(p.getX() - center.x, p.getZ() - center.z) < ARENA_R + 4 && Math.abs(p.getY() - t.y) < 16) near.add(p);
			if (near.isEmpty()) { // everyone left the arena: the Monarch returns to its throne; after 30 s it rests, fully healed
				boss.setTarget(null);
				boss.getNavigation().moveTo(center.x, t.y, center.z + homeZ(region), 1.0);
				f.emptyTicks += 5;
				if (f.emptyTicks > 600) {
					boss.discard();
					f.bar.removeAllPlayers();
					FIGHTS.remove(region.ordinal());
				}
				continue;
			}
			f.emptyTicks = 0;
			if (boss.getTarget() == null || !boss.getTarget().isAlive() || !(boss.getTarget() instanceof ServerPlayer tp) || !near.contains(tp))
				boss.setTarget(near.get(realm.random.nextInt(near.size())));
			if (tick % 20 == 0) abilities(realm, boss, region, f);
		}
	}

	/** 2.40.1: the awake Monarch whose arena this player stands in (for its music), or null. */
	public static LivingEntity activeBossFor(ServerPlayer p) {
		if (!isRealm(p.level())) return null;
		AscendWorld w = AscendWorld.get(p.server);
		for (var en : FIGHTS.entrySet()) {
			AscendWorld.Throne t = w.throne(en.getKey());
			if (Math.hypot(p.getX() - t.x - 0.5, p.getZ() - t.z - 0.5) > ARENA_R + 16 || Math.abs(p.getY() - t.y) > 40) continue;
			if (p.serverLevel().getEntity(en.getValue().boss) instanceof LivingEntity b && b.isAlive()) return b;
		}
		return null;
	}

	/** Leftover Monarchs from a previous session are removed when their chunk loads. */
	static boolean isStray(Entity e) {
		if (!e.getTags().contains(BOSS_TAG)) return false;
		for (Fight f : FIGHTS.values()) if (f.boss.equals(e.getUUID())) return false;
		return true;
	}

	public static void clearAll() {
		for (Fight f : FIGHTS.values()) if (f.bar != null) f.bar.removeAllPlayers();
		FIGHTS.clear();
		ARENA_JOBS.clear(); // an unfinished build simply starts again (it is idempotent) next time
	}

	/** HUD info while in the realm: current region and the nearest Monarch you haven't beaten yet. */
	public static CompoundTag info(ServerPlayer p) {
		if (!isRealm(p.level())) return null;
		CompoundTag tag = new CompoundTag();
		Region here = Region.at(p.level(), p.blockPosition());
		if (here != null) {
			tag.putString("region", here.displayName);
			tag.putInt("color", here.color);
		}
		AscendWorld w = AscendWorld.get(p.server);
		PlayerData d = Progress.data(p);
		double best = Double.MAX_VALUE;
		for (Region region : Region.values()) {
			AscendWorld.Throne t = w.throne(region.ordinal());
			if (!t.located) continue;
			boolean slain = (d.monarchsSlain & (1 << region.ordinal())) != 0;
			double dist = Math.hypot(t.x - p.getX(), t.z - p.getZ());
			double score = slain ? dist + 100000 : dist; // prefer Monarchs you haven't beaten
			if (score < best) {
				best = score;
				tag.putString("throne", region.bossName);
				tag.putInt("throneColor", region.color);
				tag.putInt("dist", (int) Math.round(dist));
				tag.putString("dir", Gates.direction(t.x - p.getX(), t.z - p.getZ()));
				tag.putBoolean("slain", slain);
				tag.putBoolean("fighting", FIGHTS.containsKey(region.ordinal()));
				tag.putInt("restMinutes", (int) Math.max(0, (t.readyAtMillis - System.currentTimeMillis()) / 60000));
			}
		}
		tag.putInt("slainMask", d.monarchsSlain);
		tag.putInt("tier", Formulas.awakening(d.level, Formulas.MONARCH_BASE_LEVEL));
		return tag;
	}

	/** Used by Forge/Titles to look up a region's display name for an item. */
	public static Supplier<Item> material(Region r) {
		return r::material;
	}
}
