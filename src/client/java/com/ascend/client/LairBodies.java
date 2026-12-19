package com.ascend.client;

import com.ascend.Anim;
import com.ascend.client.model.LairBossModels;
import com.ascend.entity.ModEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

import java.util.EnumMap;
import java.util.Map;

/** The Abyss lair bosses: their own bodies, with a clip for every move they make in AbyssLairs. */
public final class LairBodies {
	private LairBodies() {}

	private static Map<Anim, Rig.Clip> moves(Rig.Clip slam, Rig.Clip summon, Rig.Clip cast, Rig.Clip roar, Rig.Clip leap, Anim sig, Rig.Clip sigClip) {
		Map<Anim, Rig.Clip> m = new EnumMap<>(Anim.class);
		m.put(Anim.SLAM, slam);
		m.put(Anim.SUMMON, summon);
		m.put(Anim.CAST, cast);
		m.put(Anim.ROAR, roar);
		m.put(Anim.LEAP, leap);
		m.put(sig, sigClip);
		return m;
	}

	public static final MonarchBodies.Set PRISMARA = new MonarchBodies.Set("head", LairBossAnims.PR_IDLE, LairBossAnims.PR_WALK, LairBossAnims.PR_SWING, null, null,
			moves(LairBossAnims.PR_SLAM, LairBossAnims.PR_SUMMON, LairBossAnims.PR_CAST, LairBossAnims.PR_ROAR, LairBossAnims.PR_LEAP, Anim.BEAM, LairBossAnims.PR_BEAM));
	public static final MonarchBodies.Set AURORAX = new MonarchBodies.Set("head", LairBossAnims.AX_IDLE, LairBossAnims.AX_WALK, LairBossAnims.AX_SWING, null, null,
			moves(LairBossAnims.AX_SLAM, LairBossAnims.AX_SUMMON, LairBossAnims.AX_CAST, LairBossAnims.AX_ROAR, LairBossAnims.AX_LEAP, Anim.CHARGE, LairBossAnims.AX_CHARGE));
	public static final MonarchBodies.Set VORR = new MonarchBodies.Set("head", LairBossAnims.VO_IDLE, LairBossAnims.VO_WALK, LairBossAnims.VO_SWING, null, null,
			moves(LairBossAnims.VO_SLAM, LairBossAnims.VO_SUMMON, LairBossAnims.VO_CAST, LairBossAnims.VO_ROAR, LairBossAnims.VO_LEAP, Anim.ERUPT, LairBossAnims.VO_ERUPT));
	public static final MonarchBodies.Set NYXERIS = new MonarchBodies.Set("head", LairBossAnims.NY_IDLE, LairBossAnims.NY_WALK, LairBossAnims.NY_SWING, null, null,
			moves(LairBossAnims.NY_SLAM, LairBossAnims.NY_SUMMON, LairBossAnims.NY_CAST, LairBossAnims.NY_ROAR, LairBossAnims.NY_LEAP, Anim.VORTEX, LairBossAnims.NY_VORTEX));
	public static final MonarchBodies.Set LUMARA = new MonarchBodies.Set("head", LairBossAnims.LU_IDLE, LairBossAnims.LU_WALK, LairBossAnims.LU_SWING, null, null,
			moves(LairBossAnims.LU_SLAM, LairBossAnims.LU_SUMMON, LairBossAnims.LU_CAST, LairBossAnims.LU_ROAR, LairBossAnims.LU_LEAP, Anim.STING, LairBossAnims.LU_STING));

	public static final MonarchBodies.Set CRYSTAL_SENTINEL = new MonarchBodies.Set("head", LairBossAnims.CS_IDLE, LairBossAnims.CS_WALK, LairBossAnims.CS_SWING, null, null,
			java.util.Map.of(Anim.CAST, LairBossAnims.CS_SWING));
	public static final MonarchBodies.Set HIVE_MOTHER = new MonarchBodies.Set("head", LairBossAnims.HM_IDLE, LairBossAnims.HM_WALK, LairBossAnims.HM_SWING, null, null,
			java.util.Map.of(Anim.SUMMON, LairBossAnims.HM_SUMMON));

	// the Seal Stone bosses (2.17): guardians of the Abyss structures
	private static Map<Anim, Rig.Clip> sealMoves(Rig.Clip slam, Rig.Clip summon, Rig.Clip cast, Rig.Clip roar, Rig.Clip leap) {
		Map<Anim, Rig.Clip> m = new EnumMap<>(Anim.class);
		m.put(Anim.SLAM, slam);
		m.put(Anim.SUMMON, summon);
		m.put(Anim.CAST, cast);
		m.put(Anim.ROAR, roar);
		m.put(Anim.LEAP, leap);
		m.put(Anim.CHARGE, leap);
		return m;
	}

	public static final MonarchBodies.Set CRYSTAL_COLOSSUS = new MonarchBodies.Set("head", LairBossAnims.SC_IDLE, LairBossAnims.SC_WALK, LairBossAnims.SC_SWING, null, null,
			sealMoves(LairBossAnims.SC_SLAM, LairBossAnims.SC_SUMMON, LairBossAnims.SC_CAST, LairBossAnims.SC_ROAR, LairBossAnims.SC_LEAP));
	public static final MonarchBodies.Set AURORA_WRAITH = new MonarchBodies.Set("head", LairBossAnims.SA_IDLE, LairBossAnims.SA_WALK, LairBossAnims.SA_SWING, LairBossAnims.SA_AIM, null,
			sealMoves(LairBossAnims.SA_SLAM, LairBossAnims.SA_SUMMON, LairBossAnims.SA_CAST, LairBossAnims.SA_ROAR, LairBossAnims.SA_LEAP));
	public static final MonarchBodies.Set NEON_STALKER = new MonarchBodies.Set("head", LairBossAnims.SN_IDLE, LairBossAnims.SN_WALK, LairBossAnims.SN_SWING, null, null,
			sealMoves(LairBossAnims.SN_SLAM, LairBossAnims.SN_SUMMON, LairBossAnims.SN_CAST, LairBossAnims.SN_ROAR, LairBossAnims.SN_LEAP));
	public static final MonarchBodies.Set VOID_KNIGHT = new MonarchBodies.Set("head", LairBossAnims.SV_IDLE, LairBossAnims.SV_WALK, LairBossAnims.SV_SWING, null, null,
			sealMoves(LairBossAnims.SV_SLAM, LairBossAnims.SV_SUMMON, LairBossAnims.SV_CAST, LairBossAnims.SV_ROAR, LairBossAnims.SV_LEAP));

	// the Domain structure guardians (2.18)
	private static Map<Anim, Rig.Clip> map(Object... kv) {
		Map<Anim, Rig.Clip> m = new EnumMap<>(Anim.class);
		for (int i = 0; i < kv.length; i += 2) m.put((Anim) kv[i], (Rig.Clip) kv[i + 1]);
		return m;
	}

	public static final MonarchBodies.Set INFERNAL_CHAMPION = new MonarchBodies.Set("head", LairBossAnims.IC_IDLE, LairBossAnims.IC_WALK, LairBossAnims.IC_SWING, null, null,
			map(Anim.SLAM, LairBossAnims.IC_SLAM, Anim.ROAR, LairBossAnims.IC_ROAR, Anim.SUMMON, LairBossAnims.IC_SUMMON, Anim.CAST, LairBossAnims.IC_CAST,
					Anim.WHIRL, LairBossAnims.IC_WHIRL, Anim.CHARGE, LairBossAnims.IC_CHARGE, Anim.LEAP, LairBossAnims.IC_LEAP, Anim.CHAIN, LairBossAnims.IC_CHAIN));
	public static final MonarchBodies.Set FROZEN_REGENT = new MonarchBodies.Set("head", LairBossAnims.FR_IDLE, LairBossAnims.FR_WALK, LairBossAnims.FR_SWING, null, null,
			map(Anim.SLAM, LairBossAnims.FR_SLAM, Anim.CAST, LairBossAnims.FR_CAST, Anim.ROAR, LairBossAnims.FR_ROAR, Anim.SUMMON, LairBossAnims.FR_SUMMON,
					Anim.LEAP, LairBossAnims.FR_LEAP, Anim.DECREE, LairBossAnims.FR_DECREE));
	public static final MonarchBodies.Set STAR_ORACLE = new MonarchBodies.Set("head", LairBossAnims.SO_IDLE, LairBossAnims.SO_WALK, LairBossAnims.SO_SWING, null, null,
			map(Anim.CAST, LairBossAnims.SO_CAST, Anim.VORTEX, LairBossAnims.SO_VORTEX, Anim.STARFALL, LairBossAnims.SO_STARFALL, Anim.LEAP, LairBossAnims.SO_LEAP,
					Anim.ROAR, LairBossAnims.SO_ROAR, Anim.SUMMON, LairBossAnims.SO_SUMMON, Anim.SLAM, LairBossAnims.SO_SLAM));

	// 2.23 the Demon King and the Shadow Echo
	public static final MonarchBodies.Set DEMON_KING = new MonarchBodies.Set("head", LairBossAnims.DK_IDLE, LairBossAnims.DK_WALK, LairBossAnims.DK_SWING, null, null,
			map(Anim.CHAIN, LairBossAnims.DK_CHAIN, Anim.CHARGE, LairBossAnims.DK_CHARGE, Anim.LEAP, LairBossAnims.DK_LEAP, Anim.SLAM, LairBossAnims.DK_SLAM,
					Anim.ROAR, LairBossAnims.DK_ROAR, Anim.SUMMON, LairBossAnims.DK_SUMMON, Anim.CAST, LairBossAnims.DK_CAST, Anim.WHIRL, LairBossAnims.DK_WHIRL));
	public static final MonarchBodies.Set SHADOW_ECHO = new MonarchBodies.Set("head", LairBossAnims.SE_IDLE, LairBossAnims.SE_WALK, LairBossAnims.SE_SWING, null, null,
			map(Anim.LEAP, LairBossAnims.SE_LEAP, Anim.WHIRL, LairBossAnims.SE_WHIRL, Anim.SUMMON, LairBossAnims.SE_SUMMON, Anim.CAST, LairBossAnims.SE_CAST,
					Anim.CHARGE, LairBossAnims.SE_CHARGE, Anim.SLAM, LairBossAnims.SE_SLAM, Anim.ROAR, LairBossAnims.SE_ROAR));

	// 2.33: Kamish, the Rift Calamity
	public static final MonarchBodies.Set RIFT_CALAMITY = new MonarchBodies.Set("head", LairBossAnims.RC_IDLE, LairBossAnims.RC_WALK, LairBossAnims.RC_SWING, null, null,
			MonarchBodies.moves(Anim.SLAM, LairBossAnims.RC_SLAM, Anim.SUMMON, LairBossAnims.RC_SUMMON, Anim.CAST, LairBossAnims.RC_CAST, Anim.ROAR, LairBossAnims.RC_ROAR,
					Anim.LEAP, LairBossAnims.RC_LEAP, Anim.VORTEX, LairBossAnims.RC_VORTEX, Anim.CHARGE, LairBossAnims.RC_CHARGE, Anim.STARFALL, LairBossAnims.RC_STARFALL,
					Anim.WHIRL, LairBossAnims.RC_WHIRL, Anim.ERUPT, LairBossAnims.RC_ERUPT));
	// 2.34: the Awakened Calamity (rift wings, burning claws), its own moves on top
	public static final MonarchBodies.Set RIFT_AWAKENED = new MonarchBodies.Set("head", LairBossAnims.RA_IDLE, LairBossAnims.RA_WALK, LairBossAnims.RA_SWING, null, null,
			MonarchBodies.moves(Anim.SLAM, LairBossAnims.RA_SLAM, Anim.SUMMON, LairBossAnims.RA_SUMMON, Anim.CAST, LairBossAnims.RA_CAST, Anim.ROAR, LairBossAnims.RA_ROAR,
					Anim.LEAP, LairBossAnims.RA_LEAP, Anim.VORTEX, LairBossAnims.RA_VORTEX, Anim.CHARGE, LairBossAnims.RA_CHARGE, Anim.STARFALL, LairBossAnims.RA_STARFALL,
					Anim.WHIRL, LairBossAnims.RA_WHIRL, Anim.ERUPT, LairBossAnims.RA_ERUPT, Anim.BEAM, LairBossAnims.RA_BEAM, Anim.DIVE, LairBossAnims.RA_DIVE));

	static void register() {
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.BOSS_DEMON_KING, LairBossModels::boss_demon_king);
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.BOSS_SHADOW_ECHO, LairBossModels::boss_shadow_echo);
		EntityRendererRegistry.register(ModEntities.DEMON_KING, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.BOSS_DEMON_KING, DEMON_KING, "boss_demon_king", 1.2f));
		EntityRendererRegistry.register(ModEntities.SHADOW_ECHO, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.BOSS_SHADOW_ECHO, SHADOW_ECHO, "boss_shadow_echo", 0.9f));
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.GUARDIAN_INFERNAL_CHAMPION, LairBossModels::guardian_infernal_champion);
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.GUARDIAN_FROZEN_REGENT, LairBossModels::guardian_frozen_regent);
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.GUARDIAN_STAR_ORACLE, LairBossModels::guardian_star_oracle);
		EntityRendererRegistry.register(ModEntities.INFERNAL_CHAMPION, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.GUARDIAN_INFERNAL_CHAMPION, INFERNAL_CHAMPION, "guardian_infernal_champion", 1.2f));
		EntityRendererRegistry.register(ModEntities.FROZEN_REGENT, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.GUARDIAN_FROZEN_REGENT, FROZEN_REGENT, "guardian_frozen_regent", 0.9f));
		EntityRendererRegistry.register(ModEntities.STAR_ORACLE, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.GUARDIAN_STAR_ORACLE, STAR_ORACLE, "guardian_star_oracle", 0.6f));
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.SEAL_CRYSTAL_COLOSSUS, LairBossModels::seal_crystal_colossus);
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.SEAL_AURORA_WRAITH, LairBossModels::seal_aurora_wraith);
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.SEAL_NEON_STALKER, LairBossModels::seal_neon_stalker);
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.SEAL_VOID_KNIGHT, LairBossModels::seal_void_knight);
		EntityRendererRegistry.register(ModEntities.CRYSTAL_COLOSSUS, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.SEAL_CRYSTAL_COLOSSUS, CRYSTAL_COLOSSUS, "seal_crystal_colossus", 1.2f));
		EntityRendererRegistry.register(ModEntities.AURORA_WRAITH, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.SEAL_AURORA_WRAITH, AURORA_WRAITH, "seal_aurora_wraith", 0.8f));
		EntityRendererRegistry.register(ModEntities.NEON_STALKER, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.SEAL_NEON_STALKER, NEON_STALKER, "seal_neon_stalker", 1.4f));
		EntityRendererRegistry.register(ModEntities.VOID_KNIGHT, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.SEAL_VOID_KNIGHT, VOID_KNIGHT, "seal_void_knight", 0.7f));
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.LAIR_CRYSTAL_SENTINEL, LairBossModels::lair_crystal_sentinel);
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.LAIR_HIVE_MOTHER, LairBossModels::lair_hive_mother);
		EntityRendererRegistry.register(ModEntities.CRYSTAL_SENTINEL, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.LAIR_CRYSTAL_SENTINEL, CRYSTAL_SENTINEL, "lair_crystal_sentinel", 0.5f));
		EntityRendererRegistry.register(ModEntities.HIVE_MOTHER, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.LAIR_HIVE_MOTHER, HIVE_MOTHER, "lair_hive_mother", 1.2f));
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.LAIR_PRISMARA, LairBossModels::lair_prismara);
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.LAIR_AURORAX, LairBossModels::lair_aurorax);
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.LAIR_VORR, LairBossModels::lair_vorr);
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.LAIR_NYXERIS, LairBossModels::lair_nyxeris);
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.LAIR_LUMARA, LairBossModels::lair_lumara);
		EntityRendererRegistry.register(ModEntities.PRISMARA, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.LAIR_PRISMARA, PRISMARA, "lair_prismara", 1.5f));
		EntityRendererRegistry.register(ModEntities.AURORAX, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.LAIR_AURORAX, AURORAX, "lair_aurorax", 1.4f));
		EntityRendererRegistry.register(ModEntities.VORR, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.LAIR_VORR, VORR, "lair_vorr", 1.5f));
		EntityRendererRegistry.register(ModEntities.NYXERIS, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.LAIR_NYXERIS, NYXERIS, "lair_nyxeris", 1.0f));
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.BOSS_RIFT_CALAMITY, LairBossModels::boss_rift_calamity);
		EntityModelLayerRegistry.registerModelLayer(LairBossModels.BOSS_RIFT_CALAMITY_AWAKENED, LairBossModels::boss_rift_calamity_awakened);
		EntityRendererRegistry.register(ModEntities.RIFT_CALAMITY, ctx -> new MonarchBodies.FormRenderer<>(ctx, // 2.33/2.34 world boss: two forms
				new MonarchBodies.Renderer<>(ctx, LairBossModels.BOSS_RIFT_CALAMITY, RIFT_CALAMITY, "boss_rift_calamity", 3.0f),
				new MonarchBodies.Renderer<>(ctx, LairBossModels.BOSS_RIFT_CALAMITY_AWAKENED, RIFT_AWAKENED, "boss_rift_calamity_awakened", 3.5f)));
		EntityRendererRegistry.register(ModEntities.LUMARA, ctx -> new MonarchBodies.Renderer<>(ctx, LairBossModels.LAIR_LUMARA, LUMARA, "lair_lumara", 1.8f));
	}
}
