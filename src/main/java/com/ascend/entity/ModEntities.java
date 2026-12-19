package com.ascend.entity;

import com.ascend.Ascend;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.Zombie;

/**
 * The custom bosses. Each one extends the vanilla mob whose fighting style it uses, so it keeps proven AI,
 * and gets its own model and texture on the client (see client/BossRenderers).
 */
public final class ModEntities {
	private ModEntities() {}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, Ascend.id(name), builder.build(Ascend.MOD_ID + ":" + name));
	}

	// Monarchs
	public static final EntityType<AzgarothEntity> AZGAROTH = register("azgaroth",
			EntityType.Builder.of(AzgarothEntity::new, MobCategory.MONSTER).sized(0.9f, 3.2f).fireImmune().clientTrackingRange(10));
	public static final EntityType<SylvaraEntity> SYLVARA = register("sylvara",
			EntityType.Builder.of(SylvaraEntity::new, MobCategory.MONSTER).sized(0.8f, 2.8f).clientTrackingRange(10));
	public static final EntityType<AurelionEntity> AURELION = register("aurelion",
			EntityType.Builder.of(AurelionEntity::new, MobCategory.MONSTER).sized(0.8f, 3.0f).fireImmune().clientTrackingRange(10));

	// Gate bosses (E..S)
	public static final EntityType<GoblinChiefEntity> GOBLIN_CHIEF = register("goblin_chief",
			EntityType.Builder.of(GoblinChiefEntity::new, MobCategory.MONSTER).sized(0.9f, 2.4f).clientTrackingRange(8));
	public static final EntityType<SpiderQueenEntity> SPIDER_QUEEN = register("spider_queen",
			EntityType.Builder.of(SpiderQueenEntity::new, MobCategory.MONSTER).sized(1.6f, 1.7f).clientTrackingRange(8));
	public static final EntityType<DeathKnightEntity> DEATH_KNIGHT = register("death_knight",
			EntityType.Builder.of(DeathKnightEntity::new, MobCategory.MONSTER).sized(0.8f, 2.6f).fireImmune().clientTrackingRange(8));
	public static final EntityType<OrcWarlordEntity> ORC_WARLORD = register("orc_warlord",
			EntityType.Builder.of(OrcWarlordEntity::new, MobCategory.MONSTER).sized(1.0f, 2.4f).clientTrackingRange(8));
	public static final EntityType<VaskarEntity> VASKAR = register("vaskar",
			EntityType.Builder.of(VaskarEntity::new, MobCategory.MONSTER).sized(0.8f, 3.0f).fireImmune().clientTrackingRange(8));
	public static final EntityType<BehemothEntity> BEHEMOTH = register("behemoth",
			EntityType.Builder.of(BehemothEntity::new, MobCategory.MONSTER).sized(1.95f, 2.2f).fireImmune().clientTrackingRange(10));

	// Hidden bosses of The Abyss (woken at Seal Stones): same bodies as other bosses, new looks
	public static final EntityType<BehemothEntity> CRYSTAL_COLOSSUS = register("crystal_colossus",
			EntityType.Builder.of(BehemothEntity::new, MobCategory.MONSTER).sized(1.95f, 2.2f).fireImmune().clientTrackingRange(10));
	public static final EntityType<SylvaraEntity> AURORA_WRAITH = register("aurora_wraith",
			EntityType.Builder.of(SylvaraEntity::new, MobCategory.MONSTER).sized(0.8f, 2.8f).clientTrackingRange(10));
	public static final EntityType<SpiderQueenEntity> NEON_STALKER = register("neon_stalker",
			EntityType.Builder.of(SpiderQueenEntity::new, MobCategory.MONSTER).sized(1.6f, 1.7f).clientTrackingRange(10));
	public static final EntityType<DeathKnightEntity> VOID_KNIGHT = register("void_knight",
			EntityType.Builder.of(DeathKnightEntity::new, MobCategory.MONSTER).sized(0.8f, 2.6f).fireImmune().clientTrackingRange(10));

	// Regular Gate monsters (E..S): own models, vanilla AI
	public static final EntityType<GoblinEntity> GOBLIN = register("goblin",
			EntityType.Builder.of(GoblinEntity::new, MobCategory.MONSTER).sized(0.5f, 1.5f).clientTrackingRange(8));
	public static final EntityType<GoblinArcherEntity> GOBLIN_ARCHER = register("goblin_archer",
			EntityType.Builder.of(GoblinArcherEntity::new, MobCategory.MONSTER).sized(0.5f, 1.5f).clientTrackingRange(8));
	public static final EntityType<BroodSpiderEntity> BROOD_SPIDER = register("brood_spider",
			EntityType.Builder.of(BroodSpiderEntity::new, MobCategory.MONSTER).sized(1.2f, 0.8f).clientTrackingRange(8));
	public static final EntityType<GhoulEntity> GHOUL = register("ghoul",
			EntityType.Builder.of(GhoulEntity::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(8));
	public static final EntityType<SkeletonWarriorEntity> SKELETON_WARRIOR = register("skeleton_warrior",
			EntityType.Builder.of(SkeletonWarriorEntity::new, MobCategory.MONSTER).sized(0.6f, 1.99f).clientTrackingRange(8));
	public static final EntityType<HellKnightEntity> HELL_KNIGHT = register("hell_knight",
			EntityType.Builder.of(HellKnightEntity::new, MobCategory.MONSTER).sized(0.7f, 2.4f).fireImmune().clientTrackingRange(8));
	public static final EntityType<OrcGruntEntity> ORC_GRUNT = register("orc_grunt",
			EntityType.Builder.of(OrcGruntEntity::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(8));
	public static final EntityType<DemonImpEntity> DEMON_IMP = register("demon_imp",
			EntityType.Builder.of(DemonImpEntity::new, MobCategory.MONSTER).sized(0.5f, 1.4f).fireImmune().clientTrackingRange(8));
	public static final EntityType<DragonkinEntity> DRAGONKIN = register("dragonkin",
			EntityType.Builder.of(DragonkinEntity::new, MobCategory.MONSTER).sized(0.6f, 1.95f).fireImmune().clientTrackingRange(8));
	public static final EntityType<DragonkinArcherEntity> DRAGONKIN_ARCHER = register("dragonkin_archer",
			EntityType.Builder.of(DragonkinArcherEntity::new, MobCategory.MONSTER).sized(0.6f, 1.95f).fireImmune().clientTrackingRange(8));

	// Monsters of The Abyss: two families per biome
	public static final EntityType<CrystalGolemEntity> CRYSTAL_GOLEM = register("crystal_golem",
			EntityType.Builder.of(CrystalGolemEntity::new, MobCategory.MONSTER).sized(0.9f, 2.3f).clientTrackingRange(8));
	public static final EntityType<PrismCrawlerEntity> PRISM_CRAWLER = register("prism_crawler",
			EntityType.Builder.of(PrismCrawlerEntity::new, MobCategory.MONSTER).sized(1.3f, 0.9f).clientTrackingRange(8));
	public static final EntityType<FrostRevenantEntity> FROST_REVENANT = register("frost_revenant",
			EntityType.Builder.of(FrostRevenantEntity::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(8));
	public static final EntityType<RimeArcherEntity> RIME_ARCHER = register("rime_archer",
			EntityType.Builder.of(RimeArcherEntity::new, MobCategory.MONSTER).sized(0.6f, 1.99f).clientTrackingRange(8));
	public static final EntityType<SporelingEntity> SPORELING = register("sporeling",
			EntityType.Builder.of(SporelingEntity::new, MobCategory.MONSTER).sized(0.5f, 1.3f).clientTrackingRange(8));
	public static final EntityType<MyconidBruteEntity> MYCONID_BRUTE = register("myconid_brute",
			EntityType.Builder.of(MyconidBruteEntity::new, MobCategory.MONSTER).sized(0.8f, 2.5f).clientTrackingRange(8));
	public static final EntityType<VoidWalkerEntity> VOID_WALKER = register("void_walker",
			EntityType.Builder.of(VoidWalkerEntity::new, MobCategory.MONSTER).sized(0.6f, 2.5f).clientTrackingRange(8));
	public static final EntityType<VoidCasterEntity> VOID_CASTER = register("void_caster",
			EntityType.Builder.of(VoidCasterEntity::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(8));
	public static final EntityType<NeonCrawlerEntity> NEON_CRAWLER = register("neon_crawler",
			EntityType.Builder.of(NeonCrawlerEntity::new, MobCategory.MONSTER).sized(1.1f, 0.7f).clientTrackingRange(8));
	public static final EntityType<NeonLurkerEntity> NEON_LURKER = register("neon_lurker",
			EntityType.Builder.of(NeonLurkerEntity::new, MobCategory.MONSTER).sized(0.6f, 1.99f).clientTrackingRange(8));

	// Monsters of the Monarchs' Domain: two families per region
	public static final EntityType<DemonLegionnaireEntity> DEMON_LEGIONNAIRE = register("demon_legionnaire",
			EntityType.Builder.of(DemonLegionnaireEntity::new, MobCategory.MONSTER).sized(0.6f, 2.1f).fireImmune().clientTrackingRange(8));
	public static final EntityType<HellfireArcherEntity> HELLFIRE_ARCHER = register("hellfire_archer",
			EntityType.Builder.of(HellfireArcherEntity::new, MobCategory.MONSTER).sized(0.6f, 2.2f).fireImmune().clientTrackingRange(8));
	public static final EntityType<IceElfArcherEntity> ICE_ELF_ARCHER = register("ice_elf_archer",
			EntityType.Builder.of(IceElfArcherEntity::new, MobCategory.MONSTER).sized(0.6f, 1.99f).clientTrackingRange(8));
	public static final EntityType<FrostGiantEntity> FROST_GIANT = register("frost_giant",
			EntityType.Builder.of(FrostGiantEntity::new, MobCategory.MONSTER).sized(1.1f, 3.0f).clientTrackingRange(8));
	public static final EntityType<FallenAngelKnightEntity> FALLEN_ANGEL_KNIGHT = register("fallen_angel_knight",
			EntityType.Builder.of(FallenAngelKnightEntity::new, MobCategory.MONSTER).sized(0.6f, 2.1f).clientTrackingRange(8));
	public static final EntityType<SeraphCasterEntity> SERAPH_CASTER = register("seraph_caster",
			EntityType.Builder.of(SeraphCasterEntity::new, MobCategory.MONSTER).sized(0.6f, 2.0f).fireImmune().clientTrackingRange(8));

	// Peaceful creatures of The Abyss and the Monarchs' Domain
	public static final EntityType<PrismStagEntity> PRISM_STAG = register("prism_stag",
			EntityType.Builder.of(PrismStagEntity::new, MobCategory.CREATURE).sized(0.9f, 1.6f).clientTrackingRange(10));
	public static final EntityType<FrostYakEntity> FROST_YAK = register("frost_yak",
			EntityType.Builder.of(FrostYakEntity::new, MobCategory.CREATURE).sized(1.2f, 1.4f).clientTrackingRange(10));
	public static final EntityType<ShroomhogEntity> SHROOMHOG = register("shroomhog",
			EntityType.Builder.of(ShroomhogEntity::new, MobCategory.CREATURE).sized(0.9f, 0.9f).clientTrackingRange(10));
	public static final EntityType<VoidMothEntity> VOID_MOTH = register("void_moth",
			EntityType.Builder.of(VoidMothEntity::new, MobCategory.CREATURE).sized(0.5f, 0.7f).clientTrackingRange(10));
	public static final EntityType<LumenBeetleEntity> LUMEN_BEETLE = register("lumen_beetle",
			EntityType.Builder.of(LumenBeetleEntity::new, MobCategory.CREATURE).sized(0.8f, 0.6f).clientTrackingRange(10));
	public static final EntityType<CinderBoarEntity> CINDER_BOAR = register("cinder_boar",
			EntityType.Builder.of(CinderBoarEntity::new, MobCategory.CREATURE).sized(0.9f, 1.0f).fireImmune().clientTrackingRange(10));
	public static final EntityType<SnowOwlEntity> SNOW_OWL = register("snow_owl",
			EntityType.Builder.of(SnowOwlEntity::new, MobCategory.CREATURE).sized(0.5f, 1.0f).clientTrackingRange(10));
	public static final EntityType<StarSteedEntity> STAR_STEED = register("star_steed",
			EntityType.Builder.of(StarSteedEntity::new, MobCategory.CREATURE).sized(1.3964844f, 1.8f).clientTrackingRange(10));

	// 2.13: a neutral giant and a predator for each Domain region
	public static final EntityType<CinderRhinoEntity> CINDER_RHINO = register("cinder_rhino",
			EntityType.Builder.of(CinderRhinoEntity::new, MobCategory.CREATURE).sized(1.4f, 1.6f).fireImmune().clientTrackingRange(10));
	public static final EntityType<GlacierMammothEntity> GLACIER_MAMMOTH = register("glacier_mammoth",
			EntityType.Builder.of(GlacierMammothEntity::new, MobCategory.CREATURE).sized(1.7f, 1.8f).clientTrackingRange(10));
	public static final EntityType<AstralRamEntity> ASTRAL_RAM = register("astral_ram",
			EntityType.Builder.of(AstralRamEntity::new, MobCategory.CREATURE).sized(0.9f, 1.4f).clientTrackingRange(10));
	public static final EntityType<AshStalkerEntity> ASH_STALKER = register("ash_stalker",
			EntityType.Builder.of(AshStalkerEntity::new, MobCategory.MONSTER).sized(0.8f, 1.2f).fireImmune().clientTrackingRange(8));
	public static final EntityType<RimeProwlerEntity> RIME_PROWLER = register("rime_prowler",
			EntityType.Builder.of(RimeProwlerEntity::new, MobCategory.MONSTER).sized(1.0f, 1.3f).clientTrackingRange(8));
	public static final EntityType<RiftHoundEntity> RIFT_HOUND = register("rift_hound",
			EntityType.Builder.of(RiftHoundEntity::new, MobCategory.MONSTER).sized(0.8f, 1.2f).clientTrackingRange(8));

	// 2.14: a neutral giant and a predator for each Abyss surface biome
	public static final EntityType<ShardbackEntity> SHARDBACK = register("shardback",
			EntityType.Builder.of(ShardbackEntity::new, MobCategory.CREATURE).sized(1.4f, 1.3f).clientTrackingRange(10));
	public static final EntityType<AuroraBearEntity> AURORA_BEAR = register("aurora_bear",
			EntityType.Builder.of(AuroraBearEntity::new, MobCategory.CREATURE).sized(1.4f, 1.5f).clientTrackingRange(10));
	public static final EntityType<SporeToadEntity> SPORE_TOAD = register("spore_toad",
			EntityType.Builder.of(SporeToadEntity::new, MobCategory.CREATURE).sized(1.1f, 1.0f).clientTrackingRange(10));
	public static final EntityType<VoidStriderEntity> VOID_STRIDER = register("void_strider",
			EntityType.Builder.of(VoidStriderEntity::new, MobCategory.CREATURE).sized(1.0f, 2.1f).clientTrackingRange(10));
	public static final EntityType<GlassLynxEntity> GLASS_LYNX = register("glass_lynx",
			EntityType.Builder.of(GlassLynxEntity::new, MobCategory.MONSTER).sized(0.8f, 1.2f).clientTrackingRange(8));
	public static final EntityType<RimeWolfEntity> RIME_WOLF = register("rime_wolf",
			EntityType.Builder.of(RimeWolfEntity::new, MobCategory.MONSTER).sized(0.8f, 1.1f).clientTrackingRange(8));
	public static final EntityType<GlowMantisEntity> GLOW_MANTIS = register("glow_mantis",
			EntityType.Builder.of(GlowMantisEntity::new, MobCategory.MONSTER).sized(0.9f, 1.6f).clientTrackingRange(8));
	public static final EntityType<RiftmawEntity> RIFTMAW = register("riftmaw",
			EntityType.Builder.of(RiftmawEntity::new, MobCategory.MONSTER).sized(1.1f, 1.3f).clientTrackingRange(8));

	// 2.15: the Abyss lair bosses, one per biome (fought in their lairs, see AbyssLairs)
	public static final EntityType<LairBoss> PRISMARA = register("prismara",
			EntityType.Builder.<LairBoss>of(LairBoss::new, MobCategory.MONSTER).sized(1.7f, 2.5f).fireImmune().clientTrackingRange(10));
	public static final EntityType<LairBoss> AURORAX = register("aurorax",
			EntityType.Builder.<LairBoss>of(LairBoss::new, MobCategory.MONSTER).sized(1.4f, 2.8f).fireImmune().clientTrackingRange(10));
	public static final EntityType<LairBoss> VORR = register("vorr",
			EntityType.Builder.<LairBoss>of(LairBoss::new, MobCategory.MONSTER).sized(1.6f, 2.5f).fireImmune().clientTrackingRange(10));
	public static final EntityType<LairBoss> NYXERIS = register("nyxeris",
			EntityType.Builder.<LairBoss>of(LairBoss::new, MobCategory.MONSTER).sized(1.0f, 2.8f).fireImmune().clientTrackingRange(10));
	public static final EntityType<LairBoss> LUMARA = register("lumara",
			EntityType.Builder.<LairBoss>of(LairBoss::new, MobCategory.MONSTER).sized(2.0f, 1.3f).fireImmune().clientTrackingRange(10));

	// 2.16 structure mobs
	public static final EntityType<CrystalSentinel> CRYSTAL_SENTINEL = register("crystal_sentinel",
			EntityType.Builder.of(CrystalSentinel::new, MobCategory.MONSTER).sized(0.9f, 1.9f).clientTrackingRange(8));
	public static final EntityType<HiveMother> HIVE_MOTHER = register("hive_mother",
			EntityType.Builder.of(HiveMother::new, MobCategory.MONSTER).sized(1.6f, 1.2f).clientTrackingRange(10));

	// 2.18: the Domain structure guardians
	public static final EntityType<LairBoss> INFERNAL_CHAMPION = register("infernal_champion",
			EntityType.Builder.<LairBoss>of(LairBoss::new, MobCategory.MONSTER).sized(1.2f, 2.6f).fireImmune().clientTrackingRange(10));
	public static final EntityType<LairBoss> FROZEN_REGENT = register("frozen_regent",
			EntityType.Builder.<LairBoss>of(LairBoss::new, MobCategory.MONSTER).sized(1.0f, 2.9f).fireImmune().clientTrackingRange(10));
	// 2.23: the Demon King (Demon Castle, Nether) and the Shadow Echo (Shadow Sanctum, End)
	public static final EntityType<LairBoss> DEMON_KING = register("demon_king",
			EntityType.Builder.<LairBoss>of(LairBoss::new, MobCategory.MONSTER).sized(1.2f, 2.9f).fireImmune().clientTrackingRange(10));
	public static final EntityType<LairBoss> SHADOW_ECHO = register("shadow_echo",
			EntityType.Builder.<LairBoss>of(LairBoss::new, MobCategory.MONSTER).sized(0.9f, 2.4f).fireImmune().clientTrackingRange(10));
	// 2.32/2.33: the National-rank world boss, Kamish (its own body; Attributes.SCALE x2 makes it ~7 blocks tall)
	public static final EntityType<RiftCalamityEntity> RIFT_CALAMITY = register("rift_calamity",
			EntityType.Builder.<RiftCalamityEntity>of(RiftCalamityEntity::new, MobCategory.MONSTER).sized(1.6f, 3.6f).fireImmune().clientTrackingRange(16));
	public static final EntityType<StarOracle> STAR_ORACLE = register("star_oracle",
			EntityType.Builder.<StarOracle>of(StarOracle::new, MobCategory.MONSTER).sized(1.0f, 2.4f).fireImmune().clientTrackingRange(10));

	// The visible body of Gates and dungeon portals (drawn by client/RiftRenderer)
	public static final EntityType<RiftEntity> RIFT = register("rift",
			EntityType.Builder.<RiftEntity>of(RiftEntity::new, MobCategory.MISC).sized(2.6f, 3.6f).noSummon().clientTrackingRange(16).updateInterval(20));

	// Rival
	// 2.21 Hunter Association staff
	public static final EntityType<HunterNpc> HUNTER_CLERK = register("hunter_clerk",
			EntityType.Builder.<HunterNpc>of((t, l) -> new HunterNpc(t, l, com.ascend.HunterAssociation.Role.CLERK), MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(10));
	public static final EntityType<HunterNpc> HUNTER_APPRAISER = register("hunter_appraiser",
			EntityType.Builder.<HunterNpc>of((t, l) -> new HunterNpc(t, l, com.ascend.HunterAssociation.Role.APPRAISER), MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(10));
	public static final EntityType<HunterNpc> RANK_EXAMINER = register("rank_examiner",
			EntityType.Builder.<HunterNpc>of((t, l) -> new HunterNpc(t, l, com.ascend.HunterAssociation.Role.EXAMINER), MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(10));

	public static final EntityType<WanderingHunter> WANDERING_HUNTER = register("wandering_hunter",
			EntityType.Builder.of(WanderingHunter::new, MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(10));

	public static final EntityType<TempleStatue> TEMPLE_STATUE = register("temple_statue",
			EntityType.Builder.of(TempleStatue::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(10));

	public static final EntityType<RenEntity> REN = register("ren",
			EntityType.Builder.of(RenEntity::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(10));

	/** Called first thing at startup: loads this class (registering the types) and their attributes. */
	public static void init() {
		FabricDefaultAttributeRegistry.register(AZGAROTH, AbstractSkeleton.createAttributes());
		FabricDefaultAttributeRegistry.register(SYLVARA, AbstractSkeleton.createAttributes());
		FabricDefaultAttributeRegistry.register(AURELION, Evoker.createAttributes());
		FabricDefaultAttributeRegistry.register(GOBLIN_CHIEF, Zombie.createAttributes());
		FabricDefaultAttributeRegistry.register(SPIDER_QUEEN, Spider.createAttributes());
		FabricDefaultAttributeRegistry.register(DEATH_KNIGHT, AbstractSkeleton.createAttributes());
		FabricDefaultAttributeRegistry.register(ORC_WARLORD, Vindicator.createAttributes());
		FabricDefaultAttributeRegistry.register(VASKAR, AbstractSkeleton.createAttributes());
		FabricDefaultAttributeRegistry.register(BEHEMOTH, Ravager.createAttributes());
		FabricDefaultAttributeRegistry.register(REN, Vindicator.createAttributes());
		FabricDefaultAttributeRegistry.register(HUNTER_CLERK, HunterNpc.attributes());
		FabricDefaultAttributeRegistry.register(WANDERING_HUNTER, WanderingHunter.attributes());
		FabricDefaultAttributeRegistry.register(TEMPLE_STATUE, TempleStatue.attributes());
		FabricDefaultAttributeRegistry.register(HUNTER_APPRAISER, HunterNpc.attributes());
		FabricDefaultAttributeRegistry.register(RANK_EXAMINER, HunterNpc.attributes());
		FabricDefaultAttributeRegistry.register(CRYSTAL_COLOSSUS, Ravager.createAttributes());
		var noReinforcements = Zombie.createAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0.0);
		FabricDefaultAttributeRegistry.register(GOBLIN, noReinforcements);
		FabricDefaultAttributeRegistry.register(GHOUL, Zombie.createAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0.0));
		FabricDefaultAttributeRegistry.register(DEMON_IMP, Zombie.createAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0.0));
		FabricDefaultAttributeRegistry.register(GOBLIN_ARCHER, AbstractSkeleton.createAttributes());
		FabricDefaultAttributeRegistry.register(SKELETON_WARRIOR, AbstractSkeleton.createAttributes());
		FabricDefaultAttributeRegistry.register(HELL_KNIGHT, AbstractSkeleton.createAttributes());
		FabricDefaultAttributeRegistry.register(BROOD_SPIDER, Spider.createAttributes());
		FabricDefaultAttributeRegistry.register(ORC_GRUNT, Vindicator.createAttributes());
		FabricDefaultAttributeRegistry.register(DRAGONKIN, Vindicator.createAttributes());
		FabricDefaultAttributeRegistry.register(DRAGONKIN_ARCHER, net.minecraft.world.entity.monster.Pillager.createAttributes());
		FabricDefaultAttributeRegistry.register(AURORA_WRAITH, AbstractSkeleton.createAttributes());
		FabricDefaultAttributeRegistry.register(NEON_STALKER, Spider.createAttributes());
		FabricDefaultAttributeRegistry.register(VOID_KNIGHT, AbstractSkeleton.createAttributes());
		// Abyss monsters (The Abyss multiplies these again when they spawn)
		FabricDefaultAttributeRegistry.register(CRYSTAL_GOLEM, Zombie.createAttributes()
				.add(Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0.0).add(Attributes.MAX_HEALTH, 40).add(Attributes.ATTACK_DAMAGE, 7)
				.add(Attributes.MOVEMENT_SPEED, 0.19).add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.ARMOR, 6));
		FabricDefaultAttributeRegistry.register(PRISM_CRAWLER, Spider.createAttributes().add(Attributes.MAX_HEALTH, 22).add(Attributes.ATTACK_DAMAGE, 4));
		FabricDefaultAttributeRegistry.register(FROST_REVENANT, Zombie.createAttributes()
				.add(Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0.0).add(Attributes.MAX_HEALTH, 26).add(Attributes.ATTACK_DAMAGE, 4));
		FabricDefaultAttributeRegistry.register(RIME_ARCHER, AbstractSkeleton.createAttributes());
		FabricDefaultAttributeRegistry.register(SPORELING, Zombie.createAttributes()
				.add(Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0.0).add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.3));
		FabricDefaultAttributeRegistry.register(MYCONID_BRUTE, Vindicator.createAttributes()
				.add(Attributes.MAX_HEALTH, 36).add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.KNOCKBACK_RESISTANCE, 0.5));
		FabricDefaultAttributeRegistry.register(VOID_WALKER, Zombie.createAttributes()
				.add(Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0.0).add(Attributes.MAX_HEALTH, 30).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.MOVEMENT_SPEED, 0.26));
		FabricDefaultAttributeRegistry.register(VOID_CASTER, Evoker.createAttributes());
		FabricDefaultAttributeRegistry.register(NEON_CRAWLER, Spider.createAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.MOVEMENT_SPEED, 0.32));
		FabricDefaultAttributeRegistry.register(NEON_LURKER, AbstractSkeleton.createAttributes());
		// Domain monsters (the Domain multiplies these again)
		FabricDefaultAttributeRegistry.register(DEMON_LEGIONNAIRE, Vindicator.createAttributes().add(Attributes.MAX_HEALTH, 34));
		FabricDefaultAttributeRegistry.register(HELLFIRE_ARCHER, AbstractSkeleton.createAttributes().add(Attributes.MAX_HEALTH, 26));
		FabricDefaultAttributeRegistry.register(ICE_ELF_ARCHER, AbstractSkeleton.createAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.3));
		FabricDefaultAttributeRegistry.register(FROST_GIANT, Zombie.createAttributes().add(Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0.0)
				.add(Attributes.MAX_HEALTH, 70).add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.KNOCKBACK_RESISTANCE, 0.8));
		FabricDefaultAttributeRegistry.register(FALLEN_ANGEL_KNIGHT, Vindicator.createAttributes().add(Attributes.MAX_HEALTH, 36));
		FabricDefaultAttributeRegistry.register(SERAPH_CASTER, Evoker.createAttributes().add(Attributes.MAX_HEALTH, 30));
		// creatures
		FabricDefaultAttributeRegistry.register(PRISM_STAG, net.minecraft.world.entity.animal.Cow.createAttributes().add(Attributes.MOVEMENT_SPEED, 0.25));
		FabricDefaultAttributeRegistry.register(FROST_YAK, net.minecraft.world.entity.animal.Cow.createAttributes().add(Attributes.MAX_HEALTH, 18));
		FabricDefaultAttributeRegistry.register(SHROOMHOG, net.minecraft.world.entity.animal.Pig.createAttributes());
		FabricDefaultAttributeRegistry.register(VOID_MOTH, net.minecraft.world.entity.animal.Chicken.createAttributes());
		FabricDefaultAttributeRegistry.register(LUMEN_BEETLE, net.minecraft.world.entity.animal.Pig.createAttributes());
		FabricDefaultAttributeRegistry.register(CINDER_BOAR, net.minecraft.world.entity.animal.Pig.createAttributes().add(Attributes.MAX_HEALTH, 14));
		FabricDefaultAttributeRegistry.register(SNOW_OWL, net.minecraft.world.entity.animal.Chicken.createAttributes());
		FabricDefaultAttributeRegistry.register(STAR_STEED, net.minecraft.world.entity.animal.horse.AbstractHorse.createBaseHorseAttributes());
		FabricDefaultAttributeRegistry.register(CRYSTAL_SENTINEL, net.minecraft.world.entity.monster.Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 40)
				.add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.ARMOR, 10)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0));
		FabricDefaultAttributeRegistry.register(HIVE_MOTHER, net.minecraft.world.entity.monster.Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 220)
				.add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.ARMOR, 8)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.SCALE, 1.4));
		for (EntityType<? extends LairBoss> t : java.util.List.of(PRISMARA, AURORAX, VORR, NYXERIS, LUMARA, INFERNAL_CHAMPION, FROZEN_REGENT, STAR_ORACLE, DEMON_KING, SHADOW_ECHO, RIFT_CALAMITY))
			FabricDefaultAttributeRegistry.register(t, net.minecraft.world.entity.monster.Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 300)
					.add(Attributes.ATTACK_DAMAGE, 10).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.ARMOR, 10)
					.add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.STEP_HEIGHT, 1.5));
		var bear = (java.util.function.Supplier<net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder>) net.minecraft.world.entity.animal.PolarBear::createAttributes;
		FabricDefaultAttributeRegistry.register(CINDER_RHINO, bear.get().add(Attributes.MAX_HEALTH, 60).add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.ARMOR, 8)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.ATTACK_KNOCKBACK, 1.5));
		FabricDefaultAttributeRegistry.register(GLACIER_MAMMOTH, bear.get().add(Attributes.MAX_HEALTH, 90).add(Attributes.ATTACK_DAMAGE, 11).add(Attributes.ARMOR, 6)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.ATTACK_KNOCKBACK, 2.0).add(Attributes.SCALE, 1.4).add(Attributes.MOVEMENT_SPEED, 0.2)
				.add(Attributes.STEP_HEIGHT, 1.0));
		FabricDefaultAttributeRegistry.register(ASTRAL_RAM, bear.get().add(Attributes.MAX_HEALTH, 40).add(Attributes.ATTACK_DAMAGE, 7)
				.add(Attributes.ATTACK_KNOCKBACK, 2.5).add(Attributes.MOVEMENT_SPEED, 0.28));
		var hunter = (java.util.function.Supplier<net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder>) net.minecraft.world.entity.monster.Monster::createMonsterAttributes;
		FabricDefaultAttributeRegistry.register(ASH_STALKER, hunter.get().add(Attributes.MAX_HEALTH, 26).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.MOVEMENT_SPEED, 0.33)
				.add(Attributes.FOLLOW_RANGE, 32));
		FabricDefaultAttributeRegistry.register(RIME_PROWLER, hunter.get().add(Attributes.MAX_HEALTH, 32).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.MOVEMENT_SPEED, 0.31)
				.add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ARMOR, 4));
		FabricDefaultAttributeRegistry.register(SHARDBACK, bear.get().add(Attributes.MAX_HEALTH, 70).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.ARMOR, 16)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.MOVEMENT_SPEED, 0.15).add(Attributes.SCALE, 1.3));
		FabricDefaultAttributeRegistry.register(AURORA_BEAR, bear.get().add(Attributes.MAX_HEALTH, 50).add(Attributes.ATTACK_DAMAGE, 8));
		FabricDefaultAttributeRegistry.register(SPORE_TOAD, bear.get().add(Attributes.MAX_HEALTH, 36).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.MOVEMENT_SPEED, 0.22));
		FabricDefaultAttributeRegistry.register(VOID_STRIDER, bear.get().add(Attributes.MAX_HEALTH, 44).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.MOVEMENT_SPEED, 0.3)
				.add(Attributes.STEP_HEIGHT, 1.5));
		FabricDefaultAttributeRegistry.register(GLASS_LYNX, hunter.get().add(Attributes.MAX_HEALTH, 22).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.34)
				.add(Attributes.FOLLOW_RANGE, 32));
		FabricDefaultAttributeRegistry.register(RIME_WOLF, hunter.get().add(Attributes.MAX_HEALTH, 20).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.33)
				.add(Attributes.FOLLOW_RANGE, 32));
		FabricDefaultAttributeRegistry.register(GLOW_MANTIS, hunter.get().add(Attributes.MAX_HEALTH, 24).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.MOVEMENT_SPEED, 0.3)
				.add(Attributes.FOLLOW_RANGE, 32));
		FabricDefaultAttributeRegistry.register(RIFTMAW, hunter.get().add(Attributes.MAX_HEALTH, 34).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.MOVEMENT_SPEED, 0.28)
				.add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ARMOR, 4));
		FabricDefaultAttributeRegistry.register(RIFT_HOUND, hunter.get().add(Attributes.MAX_HEALTH, 24).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.MOVEMENT_SPEED, 0.32)
				.add(Attributes.FOLLOW_RANGE, 32));
	}
}
