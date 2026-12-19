package com.ascend.client;

import com.ascend.Ascend;
import com.ascend.client.model.ModModels;
import com.ascend.client.model.MobModels;
import com.ascend.entity.ModEntities;
import com.ascend.entity.RenEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.IllagerModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.RavagerModel;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.IllagerRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.SpellcasterIllager;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;

/** Renderers, model layers and the shadow-soldier aura for Ascend's custom bosses. */
public final class BossRenderers {
	private BossRenderers() {}

	static ResourceLocation tex(String name) {
		return Ascend.id("textures/entity/" + name + ".png");
	}

	// ================================================================ registration

	public static void register() {
		EntityModelLayerRegistry.registerModelLayer(ModModels.AZGAROTH, ModModels::azgaroth);
		EntityModelLayerRegistry.registerModelLayer(ModModels.SYLVARA, ModModels::sylvara);
		EntityModelLayerRegistry.registerModelLayer(ModModels.AURELION, ModModels::aurelion);
		EntityModelLayerRegistry.registerModelLayer(ModModels.GOBLIN_CHIEF, ModModels::goblin_chief);
		EntityModelLayerRegistry.registerModelLayer(ModModels.SPIDER_QUEEN, ModModels::spider_queen);
		EntityModelLayerRegistry.registerModelLayer(ModModels.DEATH_KNIGHT, ModModels::death_knight);
		EntityModelLayerRegistry.registerModelLayer(ModModels.ORC_WARLORD, ModModels::orc_warlord);
		EntityModelLayerRegistry.registerModelLayer(ModModels.VASKAR, ModModels::vaskar);
		EntityModelLayerRegistry.registerModelLayer(ModModels.BEHEMOTH, ModModels::behemoth);

		// hidden bosses of The Abyss: same bodies, new colours
		EntityRendererRegistry.register(ModEntities.REN, RenRenderer::new);
		EntityRendererRegistry.register(ModEntities.HUNTER_CLERK, NpcRenderer::new);
		EntityRendererRegistry.register(ModEntities.HUNTER_APPRAISER, NpcRenderer::new);
		EntityRendererRegistry.register(ModEntities.RANK_EXAMINER, NpcRenderer::new);
		EntityRendererRegistry.register(ModEntities.WANDERING_HUNTER, HunterRenderer::new);
		EntityRendererRegistry.register(ModEntities.TEMPLE_STATUE, StatueRenderer::new);
		MonarchBodies.register(); // Azgaroth, Sylvara, Aurelion: their own bodies
		GateBossBodies.register(); // the six Gate bosses (and the hidden Abyss bosses)
		CreatureBodies.register(); // creatures of the Abyss and the Domain
		LairBodies.register(); // the Abyss lair bosses
		DragonBody.register(); // 2.24: the Ender Dragon's new body
		ChestStyles.register(); // 2.24: themed chests
		net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(com.ascend.Trophies.BLOCK_ENTITY, TrophyRenderer::new);
		EntityRendererRegistry.register(ModEntities.RIFT, RiftRenderer::new);

		// regular Gate monsters: their own bodies (generated in MobModels)
		EntityModelLayerRegistry.registerModelLayer(MobModels.GOBLIN, MobModels::goblin);
		EntityModelLayerRegistry.registerModelLayer(MobModels.GOBLIN_ARCHER, MobModels::goblin_archer);
		EntityModelLayerRegistry.registerModelLayer(MobModels.BROOD_SPIDER, MobModels::brood_spider);
		EntityModelLayerRegistry.registerModelLayer(MobModels.GHOUL, MobModels::ghoul);
		EntityModelLayerRegistry.registerModelLayer(MobModels.SKELETON_WARRIOR, MobModels::skeleton_warrior);
		EntityModelLayerRegistry.registerModelLayer(MobModels.ORC_GRUNT, MobModels::orc_grunt);
		EntityModelLayerRegistry.registerModelLayer(MobModels.DEMON_IMP, MobModels::demon_imp);
		EntityModelLayerRegistry.registerModelLayer(MobModels.DRAGONKIN, MobModels::dragonkin);
		EntityRendererRegistry.register(ModEntities.GOBLIN, ctx -> new Zombieish<>(ctx, new AnimZombieModel<>(ctx.bakeLayer(MobModels.GOBLIN)), "goblin", 0.78f));
		EntityRendererRegistry.register(ModEntities.GHOUL, ctx -> new Zombieish<>(ctx, new AnimZombieModel<>(ctx.bakeLayer(MobModels.GHOUL)), "ghoul"));
		EntityRendererRegistry.register(ModEntities.DEMON_IMP, ctx -> new Zombieish<>(ctx, new AnimZombieModel<>(ctx.bakeLayer(MobModels.DEMON_IMP)), "demon_imp", 0.72f));
		EntityRendererRegistry.register(ModEntities.GOBLIN_ARCHER, ctx -> new Skeletal<>(ctx, new AnimSkeletonModel<>(ctx.bakeLayer(MobModels.GOBLIN_ARCHER)), "goblin_archer", 0.4f, 0.78f));
		EntityRendererRegistry.register(ModEntities.SKELETON_WARRIOR, ctx -> new Skeletal<>(ctx, new AnimSkeletonModel<>(ctx.bakeLayer(MobModels.SKELETON_WARRIOR)), "skeleton_warrior", 0.5f, 1.0f));
		EntityRendererRegistry.register(ModEntities.HELL_KNIGHT, ctx -> new Skeletal<>(ctx, new AnimSkeletonModel<>(ctx.bakeLayer(MobModels.SKELETON_WARRIOR)), "hell_knight", 0.7f, 1.2f));
		EntityRendererRegistry.register(ModEntities.BROOD_SPIDER, ctx -> new Spiderish<>(ctx, new AnimSpiderModel<>(ctx.bakeLayer(MobModels.BROOD_SPIDER)), "brood_spider"));
		EntityRendererRegistry.register(ModEntities.ORC_GRUNT, ctx -> new Illager<>(ctx, new AnimIllagerModel<>(ctx.bakeLayer(MobModels.ORC_GRUNT)), "orc_grunt"));
		EntityRendererRegistry.register(ModEntities.DRAGONKIN, ctx -> new Illager<>(ctx, new AnimIllagerModel<>(ctx.bakeLayer(MobModels.DRAGONKIN)), "dragonkin"));
		EntityRendererRegistry.register(ModEntities.DRAGONKIN_ARCHER, ctx -> new Illager<>(ctx, new AnimIllagerModel<>(ctx.bakeLayer(MobModels.DRAGONKIN)), "dragonkin"));

		// monsters of The Abyss
		EntityModelLayerRegistry.registerModelLayer(MobModels.CRYSTAL_GOLEM, MobModels::crystal_golem);
		EntityModelLayerRegistry.registerModelLayer(MobModels.PRISM_CRAWLER, MobModels::prism_crawler);
		EntityModelLayerRegistry.registerModelLayer(MobModels.FROST_REVENANT, MobModels::frost_revenant);
		EntityModelLayerRegistry.registerModelLayer(MobModels.RIME_ARCHER, MobModels::rime_archer);
		EntityModelLayerRegistry.registerModelLayer(MobModels.SPORELING, MobModels::sporeling);
		EntityModelLayerRegistry.registerModelLayer(MobModels.MYCONID_BRUTE, MobModels::myconid_brute);
		EntityModelLayerRegistry.registerModelLayer(MobModels.VOID_WALKER, MobModels::void_walker);
		EntityModelLayerRegistry.registerModelLayer(MobModels.VOID_CASTER, MobModels::void_caster);
		EntityModelLayerRegistry.registerModelLayer(MobModels.NEON_CRAWLER, MobModels::neon_crawler);
		EntityModelLayerRegistry.registerModelLayer(MobModels.NEON_LURKER, MobModels::neon_lurker);
		EntityRendererRegistry.register(ModEntities.CRYSTAL_GOLEM, ctx -> new Zombieish<>(ctx, new AnimZombieModel<>(ctx.bakeLayer(MobModels.CRYSTAL_GOLEM)), "crystal_golem", 1.12f));
		EntityRendererRegistry.register(ModEntities.FROST_REVENANT, ctx -> new Zombieish<>(ctx, new AnimZombieModel<>(ctx.bakeLayer(MobModels.FROST_REVENANT)), "frost_revenant"));
		EntityRendererRegistry.register(ModEntities.SPORELING, ctx -> new Zombieish<>(ctx, new AnimZombieModel<>(ctx.bakeLayer(MobModels.SPORELING)), "sporeling", 0.68f));
		EntityRendererRegistry.register(ModEntities.VOID_WALKER, ctx -> new Zombieish<>(ctx, new AnimZombieModel<>(ctx.bakeLayer(MobModels.VOID_WALKER)), "void_walker", 1.25f));
		EntityRendererRegistry.register(ModEntities.RIME_ARCHER, ctx -> new Skeletal<>(ctx, new AnimSkeletonModel<>(ctx.bakeLayer(MobModels.RIME_ARCHER)), "rime_archer", 0.5f, 1.0f));
		EntityRendererRegistry.register(ModEntities.NEON_LURKER, ctx -> new Skeletal<>(ctx, new AnimSkeletonModel<>(ctx.bakeLayer(MobModels.NEON_LURKER)), "neon_lurker", 0.5f, 1.0f));
		EntityRendererRegistry.register(ModEntities.PRISM_CRAWLER, ctx -> new Spiderish<>(ctx, new AnimSpiderModel<>(ctx.bakeLayer(MobModels.PRISM_CRAWLER)), "prism_crawler"));
		EntityRendererRegistry.register(ModEntities.NEON_CRAWLER, ctx -> new Spiderish<>(ctx, new AnimSpiderModel<>(ctx.bakeLayer(MobModels.NEON_CRAWLER)), "neon_crawler"));
		EntityRendererRegistry.register(ModEntities.MYCONID_BRUTE, ctx -> new Illager<>(ctx, new AnimIllagerModel<>(ctx.bakeLayer(MobModels.MYCONID_BRUTE)), "myconid_brute", 1.25f));
		EntityRendererRegistry.register(ModEntities.VOID_CASTER, ctx -> new Illager<>(ctx, new AnimIllagerModel<>(ctx.bakeLayer(MobModels.VOID_CASTER)), "void_caster"));

		// monsters of the Monarchs' Domain
		EntityModelLayerRegistry.registerModelLayer(MobModels.DEMON_LEGIONNAIRE, MobModels::demon_legionnaire);
		EntityModelLayerRegistry.registerModelLayer(MobModels.HELLFIRE_ARCHER, MobModels::hellfire_archer);
		EntityModelLayerRegistry.registerModelLayer(MobModels.ICE_ELF_ARCHER, MobModels::ice_elf_archer);
		EntityModelLayerRegistry.registerModelLayer(MobModels.FROST_GIANT, MobModels::frost_giant);
		EntityModelLayerRegistry.registerModelLayer(MobModels.FALLEN_ANGEL_KNIGHT, MobModels::fallen_angel_knight);
		EntityModelLayerRegistry.registerModelLayer(MobModels.SERAPH_CASTER, MobModels::seraph_caster);
		EntityRendererRegistry.register(ModEntities.DEMON_LEGIONNAIRE, ctx -> new Illager<>(ctx, new AnimIllagerModel<>(ctx.bakeLayer(MobModels.DEMON_LEGIONNAIRE)), "demon_legionnaire", 1.1f));
		EntityRendererRegistry.register(ModEntities.HELLFIRE_ARCHER, ctx -> new Skeletal<>(ctx, new AnimSkeletonModel<>(ctx.bakeLayer(MobModels.HELLFIRE_ARCHER)), "hellfire_archer", 0.5f, 1.1f));
		EntityRendererRegistry.register(ModEntities.ICE_ELF_ARCHER, ctx -> new Skeletal<>(ctx, new AnimSkeletonModel<>(ctx.bakeLayer(MobModels.ICE_ELF_ARCHER)), "ice_elf_archer", 0.5f, 1.0f));
		EntityRendererRegistry.register(ModEntities.FROST_GIANT, ctx -> new Zombieish<>(ctx, new AnimZombieModel<>(ctx.bakeLayer(MobModels.FROST_GIANT)), "frost_giant", 1.5f));
		EntityRendererRegistry.register(ModEntities.FALLEN_ANGEL_KNIGHT, ctx -> new Illager<>(ctx, new AnimIllagerModel<>(ctx.bakeLayer(MobModels.FALLEN_ANGEL_KNIGHT)), "fallen_angel_knight", 1.1f));
		EntityRendererRegistry.register(ModEntities.SERAPH_CASTER, ctx -> new Illager<>(ctx, new AnimIllagerModel<>(ctx.bakeLayer(MobModels.SERAPH_CASTER)), "seraph_caster"));

		// shadow soldiers: a dark silhouette and a swirling purple aura over any mob
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> addAura(renderer, helper));
		// 2.30: the Overworld monsters' glowing eyes and the Gate-touched cracks
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> addVanilla(type, renderer, helper));
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void addAura(LivingEntityRenderer<?, ?> renderer, LivingEntityFeatureRendererRegistrationCallback.RegistrationHelper helper) {
		helper.register(new ShadowAura((LivingEntityRenderer) renderer));
	}

	private static final java.util.Map<net.minecraft.world.entity.EntityType<?>, String> VANILLA = java.util.Map.of(
			net.minecraft.world.entity.EntityType.ZOMBIE, "zombie", net.minecraft.world.entity.EntityType.HUSK, "husk",
			net.minecraft.world.entity.EntityType.DROWNED, "drowned", net.minecraft.world.entity.EntityType.SKELETON, "skeleton",
			net.minecraft.world.entity.EntityType.STRAY, "stray", net.minecraft.world.entity.EntityType.CREEPER, "creeper",
			net.minecraft.world.entity.EntityType.SPIDER, "spider", net.minecraft.world.entity.EntityType.CAVE_SPIDER, "cave_spider");

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void addVanilla(net.minecraft.world.entity.EntityType<?> type, LivingEntityRenderer<?, ?> renderer, LivingEntityFeatureRendererRegistrationCallback.RegistrationHelper helper) {
		String name = VANILLA.get(type);
		if (name == null) return;
		// spiders already have vanilla's eyes layer (with our spider_eyes.png)
		if (!name.contains("spider")) helper.register(new Glow((LivingEntityRenderer) renderer, "vanilla/" + name));
		helper.register(new Touched((LivingEntityRenderer) renderer, tex("vanilla/" + name + "_touched")));
	}

	/** 2.30: glowing blue mana cracks on Gate-touched monsters (the server names them "Gate-touched ..."). */
	public static class Touched<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
		private final RenderType type;

		public Touched(RenderLayerParent<T, M> parent, ResourceLocation tex) {
			super(parent);
			this.type = RenderType.eyes(tex);
		}

		@Override
		public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
						   float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
			if (entity.isInvisible() || !entity.hasCustomName() || entity.getCustomName() == null
					|| !entity.getCustomName().getString().startsWith(com.ascend.GateTouched.PREFIX)) return;
			float pulse = 0.65f + 0.35f * (float) Math.sin(ageInTicks * 0.15f);
			int c = (int) (255 * pulse);
			this.getParentModel().renderToBuffer(pose, buffers.getBuffer(type), 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | (c << 16) | (c << 8) | c);
		}
	}

	// ================================================================ glow layer (eyes, lava, crystals, halo)

	public static class Glow<T extends LivingEntity, M extends EntityModel<T>> extends EyesLayer<T, M> {
		private final RenderType type;

		public Glow(RenderLayerParent<T, M> parent, String name) {
			super(parent);
			this.type = RenderType.eyes(tex(name + "_glow"));
		}

		@Override
		public RenderType renderType() {
			return type;
		}
	}

	// ================================================================ renderers by body type

	public static class Skeletal<T extends AbstractSkeleton> extends HumanoidMobRenderer<T, SkeletonModel<T>> {
		private final ResourceLocation texture;
		private final float size;

		public Skeletal(EntityRendererProvider.Context ctx, SkeletonModel<T> model, String name, float shadow) {
			this(ctx, model, name, shadow, shadow >= 0.7f ? 1.2f : 1.0f); // wither-skeleton-sized bodies are drawn 20% bigger, like vanilla
		}

		public Skeletal(EntityRendererProvider.Context ctx, SkeletonModel<T> model, String name, float shadow, float size) {
			super(ctx, model, shadow);
			this.texture = tex(name);
			this.size = size;
			this.addLayer(new Glow<>(this, name));
		}

		@Override
		protected void scale(T entity, PoseStack pose, float partialTick) {
			pose.scale(size, size, size);
		}

		@Override
		public ResourceLocation getTextureLocation(T entity) {
			return texture;
		}
	}

	public static class Zombieish<T extends Zombie> extends HumanoidMobRenderer<T, ZombieModel<T>> {
		private final ResourceLocation texture;
		private final float size;

		public Zombieish(EntityRendererProvider.Context ctx, ZombieModel<T> model, String name) {
			this(ctx, model, name, 1.0f);
		}

		public Zombieish(EntityRendererProvider.Context ctx, ZombieModel<T> model, String name, float size) {
			super(ctx, model, 0.5f * size);
			this.texture = tex(name);
			this.size = size;
			this.addLayer(new Glow<>(this, name));
		}

		@Override
		protected void scale(T entity, PoseStack pose, float partialTick) {
			pose.scale(size, size, size);
		}

		@Override
		public ResourceLocation getTextureLocation(T entity) {
			return texture;
		}
	}

	public static class Illager<T extends AbstractIllager> extends IllagerRenderer<T> {
		private final ResourceLocation texture;
		private final float size;

		@Override
		protected void scale(T entity, PoseStack pose, float partialTick) {
			float s = 0.9375f * size;
			pose.scale(s, s, s);
		}

		public Illager(EntityRendererProvider.Context ctx, IllagerModel<T> model, String name) {
			this(ctx, model, name, 1.0f);
		}

		public Illager(EntityRendererProvider.Context ctx, IllagerModel<T> model, String name, float size) {
			super(ctx, model, 0.5f * size);
			this.size = size;
			this.texture = tex(name);
			// like vanilla vindicators: the weapon only shows when arms are uncrossed (fighting / casting)
			this.addLayer(new ItemInHandLayer<>(this, ctx.getItemInHandRenderer()) {
				@Override
				public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
								   float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
					if (entity.isAggressive() || (entity instanceof SpellcasterIllager c && c.isCastingSpell()))
						super.render(pose, buffers, light, entity, limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
				}
			});
			this.addLayer(new Glow<>(this, name));
		}

		@Override
		public ResourceLocation getTextureLocation(T entity) {
			return texture;
		}
	}

	public static class Spiderish<T extends Spider> extends MobRenderer<T, SpiderModel<T>> {
		private final ResourceLocation texture;

		public Spiderish(EntityRendererProvider.Context ctx, SpiderModel<T> model, String name) {
			super(ctx, model, 0.9f);
			this.texture = tex(name);
			this.addLayer(new Glow<>(this, name));
		}

		@Override
		protected float getFlipDegrees(T entity) {
			return 180.0F;
		}

		@Override
		public ResourceLocation getTextureLocation(T entity) {
			return texture;
		}
	}

	public static class BehemothRenderer extends MobRenderer<Ravager, RavagerModel> {
		private final ResourceLocation texture;

		public BehemothRenderer(EntityRendererProvider.Context ctx, String name) {
			super(ctx, new AnimRavagerModel(ctx.bakeLayer(ModModels.BEHEMOTH)), 1.1f);
			this.texture = tex(name);
			this.addLayer(new Glow<>(this, name));
		}

		@Override
		public ResourceLocation getTextureLocation(Ravager entity) {
			return texture;
		}
	}

	/** 2.21 Hunter Association staff: the player model with their own skins. */
	public static class NpcRenderer extends HumanoidMobRenderer<com.ascend.entity.HunterNpc, PlayerModel<com.ascend.entity.HunterNpc>> {
		private static final ResourceLocation[] TEX = {tex("hunter_clerk"), tex("hunter_appraiser"), tex("rank_examiner")};

		public NpcRenderer(EntityRendererProvider.Context ctx) {
			super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
		}

		@Override
		public ResourceLocation getTextureLocation(com.ascend.entity.HunterNpc entity) {
			return TEX[entity.role().ordinal()];
		}
	}

	/** 2.22 wandering hunters: player model, six skins. */
	public static class HunterRenderer extends HumanoidMobRenderer<com.ascend.entity.WanderingHunter, PlayerModel<com.ascend.entity.WanderingHunter>> {
		private static final ResourceLocation[] TEX = new ResourceLocation[com.ascend.entity.WanderingHunter.SKINS];

		static {
			for (int i = 0; i < TEX.length; i++) TEX[i] = tex("wandering_hunter_" + i);
		}

		public HunterRenderer(EntityRendererProvider.Context ctx) {
			super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
			addLayer(new net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<>(this,
					new net.minecraft.client.model.HumanoidArmorModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
					new net.minecraft.client.model.HumanoidArmorModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), ctx.getModelManager()));
		}

		@Override
		public ResourceLocation getTextureLocation(com.ascend.entity.WanderingHunter entity) {
			return TEX[Math.floorMod(entity.skin(), TEX.length)];
		}
	}

	/** 2.22 Double Dungeon statues: carved stone people (the SCALE attribute makes them 1.6x). */
	public static class StatueRenderer extends HumanoidMobRenderer<com.ascend.entity.TempleStatue, PlayerModel<com.ascend.entity.TempleStatue>> {
		private static final ResourceLocation[] TEX = {tex("temple_statue_0"), tex("temple_statue_1")};

		public StatueRenderer(EntityRendererProvider.Context ctx) {
			super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.8f);
		}

		@Override
		public ResourceLocation getTextureLocation(com.ascend.entity.TempleStatue entity) {
			return TEX[entity.variant() == 0 ? 0 : 1];
		}
	}

	public static class RenRenderer extends HumanoidMobRenderer<RenEntity, PlayerModel<RenEntity>> {
		private static final ResourceLocation TEXTURE = tex("ren");

		public RenRenderer(EntityRendererProvider.Context ctx) {
			super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
		}

		@Override
		public ResourceLocation getTextureLocation(RenEntity entity) {
			return TEXTURE;
		}
	}

	// ================================================================ animated models

	/** Skeleton-bodied bosses (Monarchs of Flame and Frost, Death Knight) with fight poses. */
	public static class AnimSkeletonModel<T extends AbstractSkeleton> extends SkeletonModel<T> {
		public AnimSkeletonModel(ModelPart root) {
			super(root);
		}

		@Override
		public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
			super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
			Poses.humanoid(this, entity, ageInTicks);
		}
	}

	public static class AnimZombieModel<T extends Zombie> extends ZombieModel<T> {
		public AnimZombieModel(ModelPart root) {
			super(root);
		}

		@Override
		public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
			super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
			Poses.humanoid(this, entity, ageInTicks);
		}
	}

	/** Illager-bodied bosses: uncross the arms while a fight pose plays. */
	public static class AnimIllagerModel<T extends AbstractIllager> extends IllagerModel<T> {
		private final Poses.Rig rig;
		private final ModelPart arms, rightArm, leftArm;

		public AnimIllagerModel(ModelPart root) {
			super(root);
			ModelPart head = root.getChild("head");
			this.arms = root.getChild("arms");
			this.rightArm = root.getChild("right_arm");
			this.leftArm = root.getChild("left_arm");
			this.rig = new Poses.Rig(head, null, root.getChild("body"), rightArm, leftArm,
					root.getChild("right_leg"), root.getChild("left_leg"));
		}

		@Override
		public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
			super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
			if (arms.visible && Poses.now(entity, ageInTicks) != null) { // start from relaxed arms instead of crossed ones
				arms.visible = false;
				rightArm.visible = leftArm.visible = true;
				rightArm.xRot = leftArm.xRot = rightArm.yRot = leftArm.yRot = rightArm.zRot = leftArm.zRot = 0f;
				rightArm.x = -5f;
				leftArm.x = 5f;
				rightArm.z = leftArm.z = 0f;
			}
			Poses.pose(rig, entity, ageInTicks);
		}
	}

	public static class AnimSpiderModel<T extends Spider> extends SpiderModel<T> {
		private final ModelPart head;
		private final ModelPart[] legs;

		public AnimSpiderModel(ModelPart root) {
			super(root);
			this.head = root.getChild("head");
			String[] names = {"right_front_leg", "left_front_leg", "right_middle_front_leg", "left_middle_front_leg",
					"right_middle_hind_leg", "left_middle_hind_leg", "right_hind_leg", "left_hind_leg"};
			this.legs = new ModelPart[names.length];
			for (int i = 0; i < names.length; i++) legs[i] = root.getChild(names[i]);
		}

		@Override
		public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
			super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
			Poses.spider(head, legs, entity, ageInTicks);
		}
	}

	public static class AnimRavagerModel extends RavagerModel {
		private final ModelPart neck, head, mouth;
		private final ModelPart[] legs;

		public AnimRavagerModel(ModelPart root) {
			super(root);
			this.neck = root.getChild("neck");
			this.head = neck.getChild("head");
			this.mouth = head.getChild("mouth");
			this.legs = new ModelPart[]{root.getChild("right_front_leg"), root.getChild("left_front_leg"),
					root.getChild("right_hind_leg"), root.getChild("left_hind_leg")};
		}

		@Override
		public void setupAnim(Ravager entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
			super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
			Poses.beast(neck, head, mouth, legs, entity, ageInTicks);
		}
	}

	/** Aurelion: the wings slowly beat while hovering, and flare open on big attacks. */
	public static class SeraphModel<T extends AbstractIllager> extends AnimIllagerModel<T> {
		private final ModelPart rightWing, leftWing;

		public SeraphModel(ModelPart root) {
			super(root);
			this.rightWing = root.getChild("body").getChild("right_wing");
			this.leftWing = root.getChild("body").getChild("left_wing");
		}

		@Override
		public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
			super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
			float flare = Poses.wingFlare(entity, ageInTicks);
			float flap = Mth.sin(ageInTicks * (flare != 0 ? 0.35f : 0.12f)) * 0.22f;
			rightWing.yRot = 0.55f + flare + flap;
			leftWing.yRot = -0.55f - flare - flap;
		}
	}

	/** Vaskar: bat wings beat faster when he moves, and spread wide when he attacks. */
	public static class WingedSkeletonModel<T extends AbstractSkeleton> extends AnimSkeletonModel<T> {
		private final ModelPart rightWing, leftWing;

		public WingedSkeletonModel(ModelPart root) {
			super(root);
			this.rightWing = root.getChild("body").getChild("right_wing");
			this.leftWing = root.getChild("body").getChild("left_wing");
		}

		@Override
		public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
			super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
			float flare = Poses.wingFlare(entity, ageInTicks);
			float flap = Mth.sin(ageInTicks * (0.18f + limbSwingAmount * 0.3f + Math.abs(flare) * 0.4f)) * 0.3f;
			rightWing.yRot = 0.6f + flare + flap;
			leftWing.yRot = -0.6f - flare - flap;
		}
	}

	// ================================================================ awakening auras (any entity, set by the server)

	public static final class Auras {
		private record A(int color, long until) {}

		private static final java.util.Map<Integer, A> MAP = new java.util.HashMap<>();

		static long now() {
			var mc = net.minecraft.client.Minecraft.getInstance();
			return mc.level == null ? 0 : mc.level.getGameTime();
		}

		public static void set(int id, int color, int ticks) {
			if (ticks <= 0) MAP.remove(id);
			else MAP.put(id, new A(color, now() + ticks));
		}

		public static void clear() {
			MAP.clear();
		}

		/** The aura colour for this entity, or 0 for none. */
		static int color(Entity e) {
			A a = MAP.get(e.getId());
			if (a == null) return 0;
			if (now() > a.until()) {
				MAP.remove(e.getId());
				return 0;
			}
			return a.color();
		}
	}

	// ================================================================ shadow soldier aura

	public static class ShadowAura<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
		private static final ResourceLocation SWIRL = ResourceLocation.withDefaultNamespace("textures/entity/creeper/creeper_armor.png");

		public ShadowAura(RenderLayerParent<T, M> parent) {
			super(parent);
		}

		/** Shadows are named "Shadow X" / "Elite Shadow X" by the server, and names are synced to clients. */
		public static boolean isShadow(Entity e) {
			if (!e.hasCustomName() || e.getCustomName() == null) return false;
			String n = e.getCustomName().getString();
			return n.startsWith("Shadow ") || n.startsWith("Elite Shadow ");
		}

		@Override
		public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
						   float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
			int aura = Auras.color(entity);
			if (aura != 0) { // awakened: a bright swirling aura in the class colour (no size change)
				M m = this.getParentModel();
				float t = ageInTicks * 0.02f;
				VertexConsumer swirl = buffers.getBuffer(RenderType.energySwirl(SWIRL, t % 1.0f, (t * 0.7f) % 1.0f));
				pose.pushPose();
				pose.scale(1.06f, 1.06f, 1.06f);
				m.renderToBuffer(pose, swirl, 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | (aura & 0xFFFFFF));
				pose.popPose();
			}
			if (!isShadow(entity)) return;
			M model = this.getParentModel();

			// dark purple-black silhouette over the mob
			VertexConsumer dark = buffers.getBuffer(RenderType.entityTranslucent(this.getTextureLocation(entity)));
			pose.pushPose();
			pose.scale(1.02f, 1.02f, 1.02f);
			model.renderToBuffer(pose, dark, light, OverlayTexture.NO_OVERLAY, 0xE01A0B30);
			pose.popPose();

			// swirling energy aura (the charged-creeper effect, tinted violet)
			float t = ageInTicks * 0.01f;
			VertexConsumer swirl = buffers.getBuffer(RenderType.energySwirl(SWIRL, t % 1.0f, (t * 0.6f) % 1.0f));
			pose.pushPose();
			pose.scale(1.1f, 1.1f, 1.1f);
			model.renderToBuffer(pose, swirl, 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF8A4DFF);
			pose.popPose();
		}
	}
}
