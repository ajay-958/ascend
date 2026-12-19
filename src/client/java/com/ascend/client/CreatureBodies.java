package com.ascend.client;

import com.ascend.client.model.CreatureModels;
import com.ascend.entity.ModEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

import java.util.Map;

/** Peaceful creatures of The Abyss and the Domain: their own bodies with idle and walk animations. */
public final class CreatureBodies {
	private CreatureBodies() {}

	private static MonarchBodies.Set set(Rig.Clip idle, Rig.Clip walk) {
		return new MonarchBodies.Set("head", idle, walk, null, null, null, Map.of());
	}

	private static MonarchBodies.Set fighter(Rig.Clip idle, Rig.Clip walk, Rig.Clip swing) {
		return new MonarchBodies.Set("head", idle, walk, swing, null, null, Map.of());
	}

	static void register() {
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.PRISM_STAG, CreatureModels::prism_stag);
		MonarchBodies.Set ps = set(CreatureAnims.PS_IDLE, CreatureAnims.PS_WALK);
		EntityRendererRegistry.register(ModEntities.PRISM_STAG, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.PRISM_STAG, ps, "prism_stag", 0.5f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.FROST_YAK, CreatureModels::frost_yak);
		MonarchBodies.Set fy = set(CreatureAnims.FY_IDLE, CreatureAnims.FY_WALK);
		EntityRendererRegistry.register(ModEntities.FROST_YAK, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.FROST_YAK, fy, "frost_yak", 0.8f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.SHROOMHOG, CreatureModels::shroomhog);
		MonarchBodies.Set sh = set(CreatureAnims.SH_IDLE, CreatureAnims.SH_WALK);
		EntityRendererRegistry.register(ModEntities.SHROOMHOG, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.SHROOMHOG, sh, "shroomhog", 0.6f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.VOID_MOTH, CreatureModels::void_moth);
		MonarchBodies.Set vm = set(CreatureAnims.VM_IDLE, CreatureAnims.VM_WALK);
		EntityRendererRegistry.register(ModEntities.VOID_MOTH, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.VOID_MOTH, vm, "void_moth", 0.3f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.LUMEN_BEETLE, CreatureModels::lumen_beetle);
		MonarchBodies.Set lb = set(CreatureAnims.LB_IDLE, CreatureAnims.LB_WALK);
		EntityRendererRegistry.register(ModEntities.LUMEN_BEETLE, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.LUMEN_BEETLE, lb, "lumen_beetle", 0.5f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.CINDER_BOAR, CreatureModels::cinder_boar);
		MonarchBodies.Set cb = set(CreatureAnims.CB_IDLE, CreatureAnims.CB_WALK);
		EntityRendererRegistry.register(ModEntities.CINDER_BOAR, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.CINDER_BOAR, cb, "cinder_boar", 0.6f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.SNOW_OWL, CreatureModels::snow_owl);
		MonarchBodies.Set so = set(CreatureAnims.SO_IDLE, CreatureAnims.SO_WALK);
		EntityRendererRegistry.register(ModEntities.SNOW_OWL, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.SNOW_OWL, so, "snow_owl", 0.3f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.STAR_STEED, CreatureModels::star_steed);
		MonarchBodies.Set ss = set(CreatureAnims.SS_IDLE, CreatureAnims.SS_WALK);
		EntityRendererRegistry.register(ModEntities.STAR_STEED, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.STAR_STEED, ss, "star_steed", 0.8f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.CINDER_RHINO, CreatureModels::cinder_rhino);
		MonarchBodies.Set cr = fighter(CreatureAnims.CR_IDLE, CreatureAnims.CR_WALK, CreatureAnims.CR_SWING);
		EntityRendererRegistry.register(ModEntities.CINDER_RHINO, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.CINDER_RHINO, cr, "cinder_rhino", 1.0f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.GLACIER_MAMMOTH, CreatureModels::glacier_mammoth);
		MonarchBodies.Set gm = fighter(CreatureAnims.GM_IDLE, CreatureAnims.GM_WALK, CreatureAnims.GM_SWING);
		EntityRendererRegistry.register(ModEntities.GLACIER_MAMMOTH, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.GLACIER_MAMMOTH, gm, "glacier_mammoth", 1.3f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.ASTRAL_RAM, CreatureModels::astral_ram);
		MonarchBodies.Set ar = fighter(CreatureAnims.AR_IDLE, CreatureAnims.AR_WALK, CreatureAnims.AR_SWING);
		EntityRendererRegistry.register(ModEntities.ASTRAL_RAM, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.ASTRAL_RAM, ar, "astral_ram", 0.6f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.ASH_STALKER, CreatureModels::ash_stalker);
		MonarchBodies.Set as = fighter(CreatureAnims.AS_IDLE, CreatureAnims.AS_WALK, CreatureAnims.AS_SWING);
		EntityRendererRegistry.register(ModEntities.ASH_STALKER, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.ASH_STALKER, as, "ash_stalker", 0.5f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.RIME_PROWLER, CreatureModels::rime_prowler);
		MonarchBodies.Set rp = fighter(CreatureAnims.RP_IDLE, CreatureAnims.RP_WALK, CreatureAnims.RP_SWING);
		EntityRendererRegistry.register(ModEntities.RIME_PROWLER, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.RIME_PROWLER, rp, "rime_prowler", 0.6f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.RIFT_HOUND, CreatureModels::rift_hound);
		MonarchBodies.Set rh = fighter(CreatureAnims.RH_IDLE, CreatureAnims.RH_WALK, CreatureAnims.RH_SWING);
		EntityRendererRegistry.register(ModEntities.RIFT_HOUND, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.RIFT_HOUND, rh, "rift_hound", 0.5f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.SHARDBACK, CreatureModels::shardback);
		MonarchBodies.Set sb_ = fighter(CreatureAnims.SB_IDLE, CreatureAnims.SB_WALK, CreatureAnims.SB_SWING);
		EntityRendererRegistry.register(ModEntities.SHARDBACK, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.SHARDBACK, sb_, "shardback", 1.1f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.AURORA_BEAR, CreatureModels::aurora_bear);
		MonarchBodies.Set ab_ = fighter(CreatureAnims.AB_IDLE, CreatureAnims.AB_WALK, CreatureAnims.AB_SWING);
		EntityRendererRegistry.register(ModEntities.AURORA_BEAR, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.AURORA_BEAR, ab_, "aurora_bear", 1.0f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.SPORE_TOAD, CreatureModels::spore_toad);
		MonarchBodies.Set st_ = fighter(CreatureAnims.ST_IDLE, CreatureAnims.ST_WALK, CreatureAnims.ST_SWING);
		EntityRendererRegistry.register(ModEntities.SPORE_TOAD, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.SPORE_TOAD, st_, "spore_toad", 0.8f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.VOID_STRIDER, CreatureModels::void_strider);
		MonarchBodies.Set vs_ = fighter(CreatureAnims.VS_IDLE, CreatureAnims.VS_WALK, CreatureAnims.VS_SWING);
		EntityRendererRegistry.register(ModEntities.VOID_STRIDER, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.VOID_STRIDER, vs_, "void_strider", 0.7f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.GLASS_LYNX, CreatureModels::glass_lynx);
		MonarchBodies.Set gl_ = fighter(CreatureAnims.GL_IDLE, CreatureAnims.GL_WALK, CreatureAnims.GL_SWING);
		EntityRendererRegistry.register(ModEntities.GLASS_LYNX, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.GLASS_LYNX, gl_, "glass_lynx", 0.5f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.RIME_WOLF, CreatureModels::rime_wolf);
		MonarchBodies.Set rw_ = fighter(CreatureAnims.RW_IDLE, CreatureAnims.RW_WALK, CreatureAnims.RW_SWING);
		EntityRendererRegistry.register(ModEntities.RIME_WOLF, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.RIME_WOLF, rw_, "rime_wolf", 0.5f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.GLOW_MANTIS, CreatureModels::glow_mantis);
		MonarchBodies.Set gm2_ = fighter(CreatureAnims.GM2_IDLE, CreatureAnims.GM2_WALK, CreatureAnims.GM2_SWING);
		EntityRendererRegistry.register(ModEntities.GLOW_MANTIS, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.GLOW_MANTIS, gm2_, "glow_mantis", 0.5f));
		EntityModelLayerRegistry.registerModelLayer(CreatureModels.RIFTMAW, CreatureModels::riftmaw);
		MonarchBodies.Set rm_ = fighter(CreatureAnims.RM_IDLE, CreatureAnims.RM_WALK, CreatureAnims.RM_SWING);
		EntityRendererRegistry.register(ModEntities.RIFTMAW, ctx -> new MonarchBodies.Renderer<>(ctx, CreatureModels.RIFTMAW, rm_, "riftmaw", 0.8f));
	}
}
