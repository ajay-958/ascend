package com.ascend;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import com.ascend.entity.ModEntities;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Abyss: a dark cave world reached with the Abyss Key (given at Lv 15, also sold in the Shop).
 * Monsters there are much stronger, give 3x XP and Gold, and drop materials you can't get anywhere else:
 * Monster Cores, Mana Crystals and Essence of Awakening. Abyssal Ore gives Abyss Shards.
 * Spend those at the System Forge (Status window) for gear beyond vanilla limits.
 */
public final class Abyss {
	private Abyss() {}

	public static final ResourceKey<Level> ABYSS = ResourceKey.create(Registries.DIMENSION, Ascend.id("abyss"));
	public static final String TAG = "ascend_abyss";
	public static final int MIN_LEVEL = 15;

	public static boolean isAbyss(Level level) {
		return level.dimension() == ABYSS;
	}

	// ================================================================ travel

	public static void useKey(ServerPlayer p, ItemStack stack) {
		PlayerData d = Progress.data(p);
		if (Instances.isInside(p)) {
			Fx.bar(p, "The key does not work inside a dungeon.", Fx.RED);
			return;
		}
		if (!isAbyss(p.level()) && d.level < MIN_LEVEL) {
			Fx.system(p, "[System]", "Your body cannot endure The Abyss yet. Reach Level " + MIN_LEVEL + ".", Fx.RED);
			return;
		}
		KeyPortals.open(p, KeyPortals.Kind.ABYSS); // the key opens a gate nearby; walking into it calls travel()
	}

	/** Cross over: into The Abyss, or back out of it. */
	public static void travel(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		if (isAbyss(p.level())) {
			leave(p);
			return;
		}
		ServerLevel abyss = p.server.getLevel(ABYSS);
		if (abyss == null) {
			Fx.system(p, "[Error]", "The Abyss dimension is missing.", Fx.RED);
			return;
		}
		d.abyssReturnDim = p.level().dimension().location().toString();
		d.abyssReturnX = p.getX();
		d.abyssReturnY = p.getY();
		d.abyssReturnZ = p.getZ();

		Fx.particles(p.serverLevel(), ParticleTypes.REVERSE_PORTAL, p.position().add(0, 1, 0), 60, 0.5, 0.3);
		Shadows.recallAll(p, false);
		BlockPos spot = surfaceSpot(abyss, BlockPos.containing(p.getX(), 0, p.getZ()));
		p.teleportTo(abyss, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, Set.of(), p.getYRot(), 0);
		Fx.sound(p, SoundEvents.WARDEN_EMERGE, 0.6f, 0.8f);
		if (!d.abyssVisited) {
			d.abyssVisited = true;
			Progress.bigTitle(p, "THE ABYSS", "Here, the monsters are not what they seem", 0xFFB07CFF);
			Fx.system(p, "[System] You have entered The Abyss",
					"Monsters are far stronger but give 3x XP. Glowing Seal Stones hide bosses. The caves below shine.", Fx.PURPLE);
		} else {
			Fx.system(p, "[System]", "You have entered The Abyss. Use the key again to return.", Fx.PURPLE);
		}
	}

	private static void leave(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		ServerLevel target = null;
		if (!d.abyssReturnDim.isEmpty()) {
			ResourceLocation loc = ResourceLocation.tryParse(d.abyssReturnDim);
			if (loc != null) target = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, loc));
		}
		Shadows.recallAll(p, false);
		if (target == null || isAbyss(target)) {
			target = p.server.overworld();
			BlockPos spawn = target.getSharedSpawnPos();
			p.teleportTo(target, spawn.getX() + 0.5, spawn.getY() + 1, spawn.getZ() + 0.5, Set.of(), p.getYRot(), 0);
		} else {
			p.teleportTo(target, d.abyssReturnX, d.abyssReturnY, d.abyssReturnZ, Set.of(), p.getYRot(), 0);
		}
		Fx.sound(p, SoundEvents.PORTAL_TRAVEL, 0.3f, 1.4f);
		Fx.system(p, "[System]", "You have returned from The Abyss.", Fx.BLUE);
	}

	/** Land on the open surface (generating the chunk first), avoiding water; falls back to a cave spot. */
	private static BlockPos surfaceSpot(ServerLevel level, BlockPos around) {
		int[][] offsets = {{0, 0}, {24, 0}, {0, 24}, {-24, 0}, {0, -24}, {48, 48}, {-48, 48}, {48, -48}, {-48, -48}};
		for (int[] o : offsets) {
			int x = around.getX() + o[0], z = around.getZ() + o[1];
			level.getChunk(x >> 4, z >> 4);
			int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			if (y <= level.getMinBuildHeight() + 2) continue;
			BlockState below = level.getBlockState(new BlockPos(x, y - 1, z));
			if (below.getFluidState().isEmpty() && below.blocksMotion()) return new BlockPos(x, y, z);
		}
		return safeSpot(level, around);
	}

	/** Find a cave floor with 2 blocks of air above near this column, or carve a small chamber. */
	private static BlockPos safeSpot(ServerLevel level, BlockPos around) {
		for (int r = 0; r <= 24; r += 4) {
			for (int dx = -r; dx <= r; dx += Math.max(1, r)) {
				for (int dz = -r; dz <= r; dz += Math.max(1, r)) {
					int x = around.getX() + dx, z = around.getZ() + dz;
					for (int y = 100; y > -50; y--) {
						BlockPos floor = new BlockPos(x, y, z);
						BlockState below = level.getBlockState(floor);
						if (below.blocksMotion() && below.getFluidState().isEmpty()
								&& level.getBlockState(floor.above()).isAir() && level.getBlockState(floor.above(2)).isAir()) {
							return floor.above();
						}
					}
				}
			}
		}
		// nothing found: carve a lit room at y 40
		BlockPos base = new BlockPos(around.getX(), 40, around.getZ());
		for (int x = -2; x <= 2; x++)
			for (int z = -2; z <= 2; z++) {
				level.setBlock(base.offset(x, -1, z), Blocks.DEEPSLATE_TILES.defaultBlockState(), 3);
				for (int y = 0; y < 4; y++) level.setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
			}
		level.setBlock(base.offset(2, 0, 2), Blocks.SOUL_LANTERN.defaultBlockState(), 3);
		return base;
	}

	// ================================================================ harder monsters

	public static void onLoad(Entity e, ServerLevel level) {
		if (!isAbyss(level) || !(e instanceof Mob mob) || !(e instanceof Enemy) || mob.getTags().contains(TAG)) return;
		if (Shadows.isShadow(mob) || mob.getTags().contains(Rival.TAG) || mob.getTags().contains(HiddenBosses.TAG) || mob.getTags().contains(AbyssLairs.TAG) || Structures.isGuardian(mob)) return;
		mob.addTag(TAG);
		Progress.set(mob, Attributes.MAX_HEALTH, Ascend.id("abyss_hp"), 2.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		Progress.set(mob, Attributes.ATTACK_DAMAGE, Ascend.id("abyss_dmg"), 5, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(mob, Attributes.MOVEMENT_SPEED, Ascend.id("abyss_speed"), 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		Progress.set(mob, Attributes.ARMOR, Ascend.id("abyss_armor"), 6, AttributeModifier.Operation.ADD_VALUE);
		Progress.set(mob, Attributes.FOLLOW_RANGE, Ascend.id("abyss_range"), 16, AttributeModifier.Operation.ADD_VALUE);
		mob.setHealth(mob.getMaxHealth());
		// 2.40: no "Abyssal ___" custom name any more (Minecraft showed it whenever you looked at the mob)
		if (familyOf(mob.getType()) != null) { // our models wear their own armour
			for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
				mob.setItemSlot(slot, ItemStack.EMPTY);
		}
	}

	// ================================================================ biome monsters and spawning

	/** A monster type of one biome: how often it shows up and in what group size, and what it drops. */
	private record Spawn(EntityType<? extends Mob> type, int weight, int min, int max) {}

	private record Family(java.util.function.Supplier<Item> drop, Gear.Relic relic) {}

	private static Map<ResourceKey<Biome>, List<Spawn>> TABLES;
	private static Map<EntityType<?>, Family> FAMILIES;

	private static ResourceKey<Biome> biome(String name) {
		return ResourceKey.create(Registries.BIOME, Ascend.id(name));
	}

	/** 2.31 biome variants and the biome they belong to (same monsters, materials, sky family and lairs). */
	public static final Map<String, String> VARIANTS = Map.of(
			"prism_shardlands", "crystal_expanse", "rift_glacier", "aurora_tundra",
			"glowcap_grove", "neon_fungal_forest", "bone_hollows", "void_scar");

	/** The base Abyss biome for a biome path (a variant's parent, or the path itself). */
	public static String base(String path) {
		return VARIANTS.getOrDefault(path, path);
	}

	/** The same lookup table, with every variant pointing at its parent's entry. */
	public static <V> Map<ResourceKey<Biome>, V> withVariants(Map<ResourceKey<Biome>, V> table) {
		Map<ResourceKey<Biome>, V> out = new java.util.HashMap<>(table);
		VARIANTS.forEach((v, parent) -> {
			V val = table.get(biome(parent));
			if (val != null) out.put(biome(v), val);
		});
		return out;
	}

	private static void init() {
		if (TABLES != null) return;
		TABLES = withVariants(Map.of(
				biome("crystal_expanse"), List.of(new Spawn(ModEntities.CRYSTAL_GOLEM, 40, 1, 2), new Spawn(ModEntities.PRISM_CRAWLER, 60, 2, 3),
						new Spawn(ModEntities.GLASS_LYNX, 30, 1, 2)),
				biome("aurora_tundra"), List.of(new Spawn(ModEntities.FROST_REVENANT, 60, 2, 3), new Spawn(ModEntities.RIME_ARCHER, 40, 1, 2),
						new Spawn(ModEntities.RIME_WOLF, 35, 2, 4)),
				biome("neon_fungal_forest"), List.of(new Spawn(ModEntities.SPORELING, 60, 2, 4), new Spawn(ModEntities.MYCONID_BRUTE, 35, 1, 1),
						new Spawn(ModEntities.GLOW_MANTIS, 30, 1, 2)),
				biome("void_scar"), List.of(new Spawn(ModEntities.VOID_WALKER, 55, 1, 2), new Spawn(ModEntities.VOID_CASTER, 30, 1, 1),
						new Spawn(ModEntities.RIFTMAW, 30, 1, 1)),
				biome("neon_caverns"), List.of(new Spawn(ModEntities.NEON_CRAWLER, 55, 2, 3), new Spawn(ModEntities.NEON_LURKER, 45, 1, 2))));
		Family crystal = new Family(() -> Gear.CRYSTAL_SHARD, Gear.Relic.PRISM), frost = new Family(() -> Gear.AURORA_FROST, Gear.Relic.FROST),
				spore = new Family(() -> Gear.GLOWSPORE, Gear.Relic.SPORE), voidf = new Family(() -> Gear.VOID_FRAGMENT, Gear.Relic.VOID),
				neon = new Family(() -> Gear.NEON_GLAND, Gear.Relic.NEON);
		FAMILIES = Map.ofEntries(Map.entry(ModEntities.CRYSTAL_GOLEM, crystal), Map.entry(ModEntities.PRISM_CRAWLER, crystal), Map.entry(ModEntities.GLASS_LYNX, crystal),
				Map.entry(ModEntities.FROST_REVENANT, frost), Map.entry(ModEntities.RIME_ARCHER, frost), Map.entry(ModEntities.RIME_WOLF, frost),
				Map.entry(ModEntities.SPORELING, spore), Map.entry(ModEntities.MYCONID_BRUTE, spore), Map.entry(ModEntities.GLOW_MANTIS, spore),
				Map.entry(ModEntities.VOID_WALKER, voidf), Map.entry(ModEntities.VOID_CASTER, voidf), Map.entry(ModEntities.RIFTMAW, voidf),
				Map.entry(ModEntities.NEON_CRAWLER, neon), Map.entry(ModEntities.NEON_LURKER, neon));
	}

	private static Family familyOf(EntityType<?> type) {
		init();
		return FAMILIES.get(type);
	}

	/** Monsters kept around each player in The Abyss (vanilla's spawner would give far fewer). */
	private static final int CAP_PER_PLAYER = 18;

	/** Called every tick: every 2 seconds, top up the monsters around each player with the local biome's families. */
	public static void tick(net.minecraft.server.MinecraftServer server, long tick) {
		if (tick % 40 != 7) return;
		ServerLevel level = server.getLevel(ABYSS);
		if (level == null || level.players().isEmpty() || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
		init();
		for (ServerPlayer p : level.players()) {
			if (p.isSpectator()) continue;
			int near = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48, 32, 48),
					m -> m instanceof Enemy && m.getTags().contains(TAG) && !m.getTags().contains(HiddenBosses.TAG)).size();
			if (near >= CAP_PER_PLAYER) continue;
			spawnGroup(level, p);
		}
	}

	private static void spawnGroup(ServerLevel level, ServerPlayer p) {
		var r = level.random;
		for (int attempt = 0; attempt < 8; attempt++) {
			double angle = r.nextDouble() * Math.PI * 2, dist = 18 + r.nextDouble() * 22;
			int x = (int) Math.floor(p.getX() + Math.cos(angle) * dist), z = (int) Math.floor(p.getZ() + Math.sin(angle) * dist);
			if (!level.hasChunkAt(new BlockPos(x, 0, z))) continue;
			BlockPos spot = standSpot(level, x, (int) p.getY(), z);
			if (spot == null || tooCloseToPlayer(level, spot)) continue;
			Holder<Biome> b = level.getBiome(spot);
			List<Spawn> table = b.unwrapKey().map(TABLES::get).orElse(null);
			if (table == null) continue;
			Spawn s = pick(table, r);
			int count = s.min + r.nextInt(s.max - s.min + 1);
			for (int i = 0; i < count; i++) {
				BlockPos at = i == 0 ? spot : standSpot(level, spot.getX() + r.nextInt(5) - 2, spot.getY(), spot.getZ() + r.nextInt(5) - 2);
				if (at == null) continue;
				Mob mob = s.type.create(level);
				if (mob == null) continue;
				mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360f, 0);
				if (!level.noCollision(mob)) {
					mob.discard();
					continue;
				}
				mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
				level.addFreshEntity(mob); // onLoad makes it Abyssal (and maybe Elite)
			}
			return;
		}
	}

	/** The monster families of the biome at pos (all of them if it is not an Abyss biome). */
	public static EntityType<?>[] minionsFor(ServerLevel level, BlockPos pos) {
		init();
		List<Spawn> table = level.getBiome(pos).unwrapKey().map(TABLES::get).orElse(null);
		if (table == null) return FAMILIES.keySet().toArray(new EntityType<?>[0]);
		return table.stream().map(Spawn::type).toArray(EntityType<?>[]::new);
	}

	private static Spawn pick(List<Spawn> table, net.minecraft.util.RandomSource r) {
		int total = 0;
		for (Spawn s : table) total += s.weight;
		int roll = r.nextInt(total);
		for (Spawn s : table) {
			roll -= s.weight;
			if (roll < 0) return s;
		}
		return table.get(0);
	}

	/** A floor block with 3 blocks of air above it, searched near the player's height (works on the surface and in caves). */
	private static BlockPos standSpot(ServerLevel level, int x, int aroundY, int z) {
		int top = Math.min(aroundY + 12, level.getMaxBuildHeight() - 4), bottom = Math.max(aroundY - 16, level.getMinBuildHeight() + 1);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = top; y >= bottom; y--) {
			pos.set(x, y - 1, z);
			BlockState floor = level.getBlockState(pos);
			if (!floor.isFaceSturdy(level, pos, net.minecraft.core.Direction.UP) || !floor.getFluidState().isEmpty()) continue;
			boolean clear = true;
			for (int h = 0; h < 3 && clear; h++) {
				pos.set(x, y + h, z);
				BlockState s = level.getBlockState(pos);
				clear = !s.blocksMotion() && s.getFluidState().isEmpty();
			}
			if (clear) return new BlockPos(x, y, z);
		}
		return null;
	}

	private static boolean tooCloseToPlayer(ServerLevel level, BlockPos pos) {
		for (ServerPlayer p : level.players()) if (p.blockPosition().distSqr(pos) < 16 * 16) return true;
		return false;
	}

	/** Rare material drops from Abyss monsters. */
	public static void onKill(ServerPlayer killer, LivingEntity dead) {
		if (!dead.getTags().contains(TAG)) return;
		boolean elite = dead.getTags().contains(Elites.TAG);
		var r = dead.getRandom();
		// biome drop: every monster family drops its own material, and rarely the relic weapon made from it
		Family fam = familyOf(dead.getType());
		if (fam != null) {
			if (elite || r.nextFloat() < 0.5f) dead.spawnAtLocation(new ItemStack(fam.drop.get(), elite ? 2 + r.nextInt(2) : 1 + (r.nextFloat() < 0.25f ? 1 : 0)));
			if (r.nextFloat() < (elite ? 0.04f : 0.006f)) {
				Item relic = Gear.RELICS.get(fam.relic);
				dead.spawnAtLocation(new ItemStack(relic));
				Fx.system(killer, "[Rare Drop] Relic weapon!", new ItemStack(relic).getHoverName().getString() + " dropped.", Gear.TIER_COLOR[Gear.ABYSSAL]);
				Fx.sound(killer, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.5f);
			}
		}
		// gear: ordinary Abyss monsters sometimes carry Riftborn gear; its predators, Abyssal
		boolean predator = dead.getType() == ModEntities.GLASS_LYNX || dead.getType() == ModEntities.RIME_WOLF
				|| dead.getType() == ModEntities.GLOW_MANTIS || dead.getType() == ModEntities.RIFTMAW;
		Gear.rollGearDrop(killer, dead, Gear.RIFTBORN, elite ? 0.03f : 0.004f);
		if (predator) Gear.rollGearDrop(killer, dead, Gear.ABYSSAL, elite ? 0.02f : 0.003f);
		if (elite || r.nextFloat() < 0.35f) dead.spawnAtLocation(new ItemStack(Content.MONSTER_CORE, elite ? 2 : 1));
		if (r.nextFloat() < (elite ? 0.4f : 0.12f)) dead.spawnAtLocation(new ItemStack(Content.MANA_CRYSTAL));
		if (r.nextFloat() < 0.15f) dead.spawnAtLocation(new ItemStack(Content.ABYSS_SHARD));
		if (r.nextFloat() < (elite ? 0.06f : 0.01f)) dead.spawnAtLocation(new ItemStack(Gear.PRISMATIC_CORE));
		if (r.nextFloat() < (elite ? 0.10f : 0.015f)) {
			dead.spawnAtLocation(new ItemStack(Content.AWAKENING_ESSENCE));
			Fx.system(killer, "[Rare Drop]", "Essence of Awakening!", Fx.GOLD);
			Fx.sound(killer, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.6f);
		}
	}

	/** Free key when you first reach the required level. */
	public static void giveKeyIfEarned(ServerPlayer p) {
		PlayerData d = Progress.data(p);
		if (d.abyssKeyGiven || d.level < MIN_LEVEL) return;
		d.abyssKeyGiven = true;
		ItemStack key = new ItemStack(Content.ABYSS_KEY);
		if (!p.getInventory().add(key)) p.drop(key, false);
		Fx.system(p, "[System] A new world has been revealed", "You received the Abyss Key. Right-click it to enter The Abyss.", Fx.PURPLE);
	}
}
