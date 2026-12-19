package com.ascend.client;

import com.ascend.Anim;
import com.ascend.client.model.MonarchModels;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.SpellcasterIllager;

import java.util.EnumMap;
import java.util.Map;

/**
 * The Monarchs' own bodies (not vanilla rigs): a demon titan, a floating frost empress and a six-winged
 * seraph, each with keyframed idle / move / attack animations and signature moves.
 */
public final class MonarchBodies {
	private MonarchBodies() {}

	/** Which clips a body uses. */
	public record Set(String head, Rig.Clip idle, Rig.Clip walk, Rig.Clip swing, Rig.Clip aim, Rig.Clip spell, Map<Anim, Rig.Clip> moves) {}

	static Map<Anim, Rig.Clip> moves(Object... pairs) {
		Map<Anim, Rig.Clip> m = new EnumMap<>(Anim.class);
		for (int i = 0; i < pairs.length; i += 2) m.put((Anim) pairs[i], (Rig.Clip) pairs[i + 1]);
		return m;
	}

	public static final Set AZGAROTH = new Set("head", MonarchAnims.AZ_IDLE, MonarchAnims.AZ_WALK, MonarchAnims.AZ_SWING, null, null,
			moves(Anim.SLAM, MonarchAnims.AZ_SLAM, Anim.SUMMON, MonarchAnims.AZ_SUMMON, Anim.CAST, MonarchAnims.AZ_CAST,
					Anim.ROAR, MonarchAnims.AZ_ROAR, Anim.CLEAVE, MonarchAnims.AZ_CLEAVE, Anim.LEAP, MonarchAnims.AZ_SLAM));
	public static final Set SYLVARA = new Set("head", MonarchAnims.SY_IDLE, MonarchAnims.SY_WALK, MonarchAnims.SY_SWING, MonarchAnims.SY_AIM, null,
			moves(Anim.SLAM, MonarchAnims.SY_SLAM, Anim.SUMMON, MonarchAnims.SY_SUMMON, Anim.CAST, MonarchAnims.SY_CAST,
					Anim.ROAR, MonarchAnims.SY_ROAR, Anim.VOLLEY, MonarchAnims.SY_VOLLEY, Anim.LEAP, MonarchAnims.SY_SLAM));
	public static final Set AURELION = new Set("head", MonarchAnims.AU_IDLE, MonarchAnims.AU_WALK, MonarchAnims.AU_SWING, null, MonarchAnims.AU_SPELL,
			moves(Anim.SLAM, MonarchAnims.AU_SLAM, Anim.SUMMON, MonarchAnims.AU_SUMMON, Anim.CAST, MonarchAnims.AU_CAST,
					Anim.ROAR, MonarchAnims.AU_ROAR, Anim.RADIANCE, MonarchAnims.AU_RADIANCE, Anim.LEAP, MonarchAnims.AU_SLAM));

	// 2.19: the Final Form bodies (generated with the lair bosses: LairBossModels / LairBossAnims)
	public static final Set AZGAROTH_FINAL = new Set("head", LairBossAnims.ZF_IDLE, LairBossAnims.ZF_WALK, LairBossAnims.ZF_SWING, null, null,
			moves(Anim.SLAM, LairBossAnims.ZF_SLAM, Anim.SUMMON, LairBossAnims.ZF_SUMMON, Anim.CAST, LairBossAnims.ZF_CAST,
					Anim.ROAR, LairBossAnims.ZF_ROAR, Anim.CLEAVE, LairBossAnims.ZF_CLEAVE, Anim.LEAP, LairBossAnims.ZF_SLAM));
	public static final Set SYLVARA_FINAL = new Set("head", LairBossAnims.SF_IDLE, LairBossAnims.SF_WALK, LairBossAnims.SF_SWING, LairBossAnims.SF_AIM, null,
			moves(Anim.SLAM, LairBossAnims.SF_SLAM, Anim.SUMMON, LairBossAnims.SF_SUMMON, Anim.CAST, LairBossAnims.SF_CAST,
					Anim.ROAR, LairBossAnims.SF_ROAR, Anim.VOLLEY, LairBossAnims.SF_VOLLEY, Anim.LEAP, LairBossAnims.SF_SLAM));
	public static final Set AURELION_FINAL = new Set("head", LairBossAnims.AF_IDLE, LairBossAnims.AF_WALK, LairBossAnims.AF_SWING, null, LairBossAnims.AF_SPELL,
			moves(Anim.SLAM, LairBossAnims.AF_SLAM, Anim.SUMMON, LairBossAnims.AF_SUMMON, Anim.CAST, LairBossAnims.AF_CAST,
					Anim.ROAR, LairBossAnims.AF_ROAR, Anim.RADIANCE, LairBossAnims.AF_RADIANCE, Anim.LEAP, LairBossAnims.AF_SLAM));

	/** Draws a Monarch with its normal body, or its Final Form body once it has transformed. */
	public static class FormRenderer<T extends Mob> extends net.minecraft.client.renderer.entity.EntityRenderer<T> {
		private final Renderer<T> normal, last;

		public FormRenderer(EntityRendererProvider.Context ctx, Renderer<T> normal, Renderer<T> last) {
			super(ctx);
			this.normal = normal;
			this.last = last;
		}

		private Renderer<T> pick(T e) {
			return e instanceof com.ascend.entity.MonarchForm f && f.form() >= 2 ? last : normal;
		}

		@Override
		public void render(T e, float yaw, float partialTick, PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
			pick(e).render(e, yaw, partialTick, pose, buffers, light);
		}

		@Override
		public ResourceLocation getTextureLocation(T e) {
			return pick(e).getTextureLocation(e);
		}
	}

	public static class Model<T extends Mob> extends HierarchicalModel<T> {
		private final ModelPart root;
		private final Set set;
		private final Rig.Parts parts;
		private float aimWeight, spellWeight; // eased so poses blend instead of snapping

		public Model(ModelPart root, Set set) {
			this.root = root;
			this.set = set;
			this.parts = new Rig.Parts(name -> this.getAnyDescendantWithName(name).orElse(null));
		}

		@Override
		public ModelPart root() {
			return root;
		}

		/** Rest pose + idle animation only (for trophy statues, which have no entity). */
		public void poseStatue(float ageInTicks) {
			root.getAllParts().forEach(ModelPart::resetPose);
			ModelPart saddle = parts.get("saddle");
			if (saddle != null) saddle.visible = false;
			Rig.apply(parts, set.idle(), ageInTicks, 1f);
		}

		@Override
		public void setupAnim(T e, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
			root.getAllParts().forEach(ModelPart::resetPose);
			ModelPart saddle = parts.get("saddle");
			if (saddle != null) saddle.visible = e instanceof net.minecraft.world.entity.animal.horse.AbstractHorse h && h.isSaddled();
			Rig.apply(parts, set.idle(), ageInTicks, 1f);
			float move = Math.min(1f, limbSwingAmount * 1.6f);
			Rig.apply(parts, set.walk(), limbSwing * 2.2f, move);
			ModelPart head = parts.get(set.head());
			if (head != null) {
				head.yRot += netHeadYaw * ((float) Math.PI / 180f) * 0.6f;
				head.xRot += headPitch * ((float) Math.PI / 180f) * 0.5f;
			}
			// bow drawn while shooting / spell pose while casting
			boolean aiming = set.aim() != null && e.isAggressive();
			boolean casting = set.spell() != null && e instanceof SpellcasterIllager c && c.isCastingSpell();
			aimWeight += ((aiming ? 1f : 0f) - aimWeight) * 0.15f;
			spellWeight += ((casting ? 1f : 0f) - spellWeight) * 0.15f;
			Poses.Now now = Poses.now(e, ageInTicks);
			float moveW = now == null ? 0f : now.weight();
			Rig.apply(parts, set.aim(), 0f, aimWeight * (1f - moveW));
			Rig.apply(parts, set.spell(), 0f, spellWeight * (1f - moveW));
			float attack = attackTime;
			if (e instanceof net.minecraft.world.entity.monster.Ravager rv && rv.getAttackTick() > 0) attack = 1f - rv.getAttackTick() / 10f;
			if (attack > 0f && set.swing() != null) Rig.apply(parts, set.swing(), attack * set.swing().length(), 1f - moveW);
			if (now != null) {
				Rig.Clip clip = set.moves().get(now.anim());
				if (clip != null) Rig.apply(parts, clip, now.ticks() * clip.length() / now.anim().ticks, now.weight());
			}
		}
	}

	public static class Renderer<T extends Mob> extends MobRenderer<T, Model<T>> {
		private final ResourceLocation texture;

		public Renderer(EntityRendererProvider.Context ctx, ModelLayerLocation layer, Set set, String name, float shadow) {
			super(ctx, new Model<>(ctx.bakeLayer(layer), set), shadow);
			this.texture = BossRenderers.tex(name);
			this.addLayer(new BossRenderers.Glow<>(this, name));
		}

		@Override
		public ResourceLocation getTextureLocation(T entity) {
			return texture;
		}

		@Override
		protected void scale(T entity, PoseStack pose, float partialTick) {
			if (entity.isBaby()) pose.scale(0.55f, 0.55f, 0.55f);
		}

		@Override
		protected float getFlipDegrees(T entity) {
			return 0f; // Monarchs don't fall over sideways when they die; they sink (see setupRotations)
		}

		@Override
		protected void setupRotations(T entity, PoseStack pose, float bob, float bodyYaw, float partialTick, float scale) {
			super.setupRotations(entity, pose, bob, bodyYaw, partialTick, scale);
			if (entity.deathTime > 0) pose.translate(0, -Math.min(1f, (entity.deathTime + partialTick) / 20f) * 0.8f, 0);
		}
	}

	static void register() {
		net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(MonarchModels.MONARCH_AZGAROTH, MonarchModels::monarch_azgaroth);
		net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(MonarchModels.MONARCH_SYLVARA, MonarchModels::monarch_sylvara);
		net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(MonarchModels.MONARCH_AURELION, MonarchModels::monarch_aurelion);
		net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(com.ascend.client.model.LairBossModels.MONARCH_AZGAROTH_FINAL, com.ascend.client.model.LairBossModels::monarch_azgaroth_final);
		net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(com.ascend.client.model.LairBossModels.MONARCH_SYLVARA_FINAL, com.ascend.client.model.LairBossModels::monarch_sylvara_final);
		net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(com.ascend.client.model.LairBossModels.MONARCH_AURELION_FINAL, com.ascend.client.model.LairBossModels::monarch_aurelion_final);
		net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(com.ascend.entity.ModEntities.AZGAROTH,
				ctx -> new FormRenderer<>(ctx, new Renderer<>(ctx, MonarchModels.MONARCH_AZGAROTH, AZGAROTH, "monarch_azgaroth", 1.1f),
						new Renderer<>(ctx, com.ascend.client.model.LairBossModels.MONARCH_AZGAROTH_FINAL, AZGAROTH_FINAL, "monarch_azgaroth_final", 1.4f)));
		net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(com.ascend.entity.ModEntities.SYLVARA,
				ctx -> new FormRenderer<>(ctx, new Renderer<>(ctx, MonarchModels.MONARCH_SYLVARA, SYLVARA, "monarch_sylvara", 0.7f),
						new Renderer<>(ctx, com.ascend.client.model.LairBossModels.MONARCH_SYLVARA_FINAL, SYLVARA_FINAL, "monarch_sylvara_final", 1.0f)));
		net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(com.ascend.entity.ModEntities.AURELION,
				ctx -> new FormRenderer<>(ctx, new Renderer<>(ctx, MonarchModels.MONARCH_AURELION, AURELION, "monarch_aurelion", 0.8f),
						new Renderer<>(ctx, com.ascend.client.model.LairBossModels.MONARCH_AURELION_FINAL, AURELION_FINAL, "monarch_aurelion_final", 1.1f)));
	}
}
