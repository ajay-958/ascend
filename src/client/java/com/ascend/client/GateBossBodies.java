package com.ascend.client;

import com.ascend.Anim;
import com.ascend.client.model.GateBossModels;
import com.ascend.client.model.MonarchModels;
import com.ascend.entity.ModEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.world.entity.monster.Spider;

import java.util.EnumMap;
import java.util.Map;

/**
 * The six Gate bosses with bodies of their own (see modelgen/gate_bosses.py), and the Abyss hidden bosses that
 * share those bodies in their own colours.
 */
public final class GateBossBodies {
	private GateBossBodies() {}

	private static Map<Anim, Rig.Clip> moves(Object... pairs) {
		Map<Anim, Rig.Clip> m = new EnumMap<>(Anim.class);
		for (int i = 0; i < pairs.length; i += 2) m.put((Anim) pairs[i], (Rig.Clip) pairs[i + 1]);
		return m;
	}

	static final MonarchBodies.Set GOBLIN_CHIEF = new MonarchBodies.Set("head", GateBossAnims.GC_IDLE, GateBossAnims.GC_WALK, GateBossAnims.GC_SWING, null, null,
			moves(Anim.SLAM, GateBossAnims.GC_SLAM, Anim.SUMMON, GateBossAnims.GC_SUMMON, Anim.LEAP, GateBossAnims.GC_LEAP,
					Anim.ROAR, GateBossAnims.GC_ROAR, Anim.WHIRL, GateBossAnims.GC_WHIRL, Anim.CAST, GateBossAnims.GC_SUMMON));
	static final MonarchBodies.Set SPIDER_QUEEN = new MonarchBodies.Set("head", GateBossAnims.SQ_IDLE, GateBossAnims.SQ_WALK, GateBossAnims.SQ_SWING, null, null,
			moves(Anim.SLAM, GateBossAnims.SQ_SLAM, Anim.SUMMON, GateBossAnims.SQ_SUMMON, Anim.LEAP, GateBossAnims.SQ_LEAP,
					Anim.ROAR, GateBossAnims.SQ_ROAR, Anim.REAR, GateBossAnims.SQ_REAR, Anim.CAST, GateBossAnims.SQ_REAR));
	static final MonarchBodies.Set DEATH_KNIGHT = new MonarchBodies.Set("head", GateBossAnims.DK_IDLE, GateBossAnims.DK_WALK, GateBossAnims.DK_SWING, null, null,
			moves(Anim.SLAM, GateBossAnims.DK_SLAM, Anim.SUMMON, GateBossAnims.DK_SUMMON, Anim.LEAP, GateBossAnims.DK_LEAP,
					Anim.ROAR, GateBossAnims.DK_ROAR, Anim.CHARGE, GateBossAnims.DK_CHARGE, Anim.CAST, GateBossAnims.DK_SUMMON));
	static final MonarchBodies.Set ORC_WARLORD = new MonarchBodies.Set("head", GateBossAnims.OW_IDLE, GateBossAnims.OW_WALK, GateBossAnims.OW_SWING, null, null,
			moves(Anim.SLAM, GateBossAnims.OW_SLAM, Anim.SUMMON, GateBossAnims.OW_SUMMON, Anim.LEAP, GateBossAnims.OW_LEAP,
					Anim.ROAR, GateBossAnims.OW_ROAR, Anim.CHOP, GateBossAnims.OW_CHOP, Anim.CAST, GateBossAnims.OW_SUMMON));
	static final MonarchBodies.Set VASKAR = new MonarchBodies.Set("head", GateBossAnims.VA_IDLE, GateBossAnims.VA_WALK, GateBossAnims.VA_SWING, null, null,
			moves(Anim.SLAM, GateBossAnims.VA_SLAM, Anim.SUMMON, GateBossAnims.VA_SUMMON, Anim.LEAP, GateBossAnims.VA_LEAP,
					Anim.ROAR, GateBossAnims.VA_ROAR, Anim.DIVE, GateBossAnims.VA_DIVE, Anim.CAST, GateBossAnims.VA_CAST));
	static final MonarchBodies.Set BEHEMOTH = new MonarchBodies.Set("head", GateBossAnims.BE_IDLE, GateBossAnims.BE_WALK, GateBossAnims.BE_SWING, null, null,
			moves(Anim.SLAM, GateBossAnims.BE_SLAM, Anim.SUMMON, GateBossAnims.BE_SUMMON, Anim.LEAP, GateBossAnims.BE_LEAP,
					Anim.ROAR, GateBossAnims.BE_ROAR, Anim.CHARGE, GateBossAnims.BE_CHARGE, Anim.CAST, GateBossAnims.BE_ROAR));

	static void register() {
		EntityModelLayerRegistry.registerModelLayer(GateBossModels.GATE_GOBLIN_CHIEF, GateBossModels::gate_goblin_chief);
		EntityModelLayerRegistry.registerModelLayer(GateBossModels.GATE_SPIDER_QUEEN, GateBossModels::gate_spider_queen);
		EntityModelLayerRegistry.registerModelLayer(GateBossModels.GATE_DEATH_KNIGHT, GateBossModels::gate_death_knight);
		EntityModelLayerRegistry.registerModelLayer(GateBossModels.GATE_ORC_WARLORD, GateBossModels::gate_orc_warlord);
		EntityModelLayerRegistry.registerModelLayer(GateBossModels.GATE_VASKAR, GateBossModels::gate_vaskar);
		EntityModelLayerRegistry.registerModelLayer(GateBossModels.GATE_BEHEMOTH, GateBossModels::gate_behemoth);

		EntityRendererRegistry.register(ModEntities.GOBLIN_CHIEF, ctx -> new MonarchBodies.Renderer<>(ctx, GateBossModels.GATE_GOBLIN_CHIEF, GOBLIN_CHIEF, "gate_goblin_chief", 0.7f));
		EntityRendererRegistry.register(ModEntities.SPIDER_QUEEN, ctx -> new SpiderBody<>(ctx, GateBossModels.GATE_SPIDER_QUEEN, SPIDER_QUEEN, "gate_spider_queen"));
		EntityRendererRegistry.register(ModEntities.DEATH_KNIGHT, ctx -> new MonarchBodies.Renderer<>(ctx, GateBossModels.GATE_DEATH_KNIGHT, DEATH_KNIGHT, "gate_death_knight", 0.6f));
		EntityRendererRegistry.register(ModEntities.ORC_WARLORD, ctx -> new MonarchBodies.Renderer<>(ctx, GateBossModels.GATE_ORC_WARLORD, ORC_WARLORD, "gate_orc_warlord", 0.8f));
		EntityRendererRegistry.register(ModEntities.VASKAR, ctx -> new MonarchBodies.Renderer<>(ctx, GateBossModels.GATE_VASKAR, VASKAR, "gate_vaskar", 0.6f));
		EntityRendererRegistry.register(ModEntities.BEHEMOTH, ctx -> new MonarchBodies.Renderer<>(ctx, GateBossModels.GATE_BEHEMOTH, BEHEMOTH, "gate_behemoth", 1.4f));
		// the Seal Stone bosses of The Abyss have bodies of their own since 2.17: see LairBodies
	}

	/** Spiders die on their back in vanilla; the queen should too. */
	static class SpiderBody<T extends Spider> extends MonarchBodies.Renderer<T> {
		SpiderBody(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx, net.minecraft.client.model.geom.ModelLayerLocation layer,
				   MonarchBodies.Set set, String name) {
			super(ctx, layer, set, name, 1.0f);
		}
	}
}
