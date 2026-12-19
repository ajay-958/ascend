package com.ascend.client;

import com.ascend.Ascend;
import com.ascend.Chests;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.floats.Float2FloatFunction;
import it.unimi.dsi.fastutil.ints.Int2IntFunction;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BrightnessCombiner;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoubleBlockCombiner;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.util.EnumMap;
import java.util.Map;

/** 2.24: draws the themed chests (same model and lid animation as vanilla chests, their own textures). */
public final class ChestStyles implements BlockEntityRenderer<Chests.StyledChestEntity> {
	private final ModelPart lid, lock, bottom, leftLid, leftLock, leftBottom, rightLid, rightLock, rightBottom;
	private static final Map<Chests.Style, Material[]> MATERIALS = new EnumMap<>(Chests.Style.class);

	static {
		for (Chests.Style s : Chests.Style.values()) {
			String n = s.name().toLowerCase();
			MATERIALS.put(s, new Material[]{mat(n), mat(n + "_left"), mat(n + "_right")});
		}
	}

	private static Material mat(String name) {
		return new Material(Sheets.CHEST_SHEET, Ascend.id("entity/chest/" + name));
	}

	public ChestStyles(BlockEntityRendererProvider.Context ctx) {
		ModelPart single = ctx.bakeLayer(ModelLayers.CHEST), left = ctx.bakeLayer(ModelLayers.DOUBLE_CHEST_LEFT), right = ctx.bakeLayer(ModelLayers.DOUBLE_CHEST_RIGHT);
		lid = single.getChild("lid");
		lock = single.getChild("lock");
		bottom = single.getChild("bottom");
		leftLid = left.getChild("lid");
		leftLock = left.getChild("lock");
		leftBottom = left.getChild("bottom");
		rightLid = right.getChild("lid");
		rightLock = right.getChild("lock");
		rightBottom = right.getChild("bottom");
	}

	@Override
	public void render(Chests.StyledChestEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		var level = be.getLevel();
		boolean inWorld = level != null;
		BlockState state = inWorld ? be.getBlockState() : be.getBlockState().setValue(ChestBlock.FACING, Direction.SOUTH);
		ChestType type = state.hasProperty(ChestBlock.TYPE) ? state.getValue(ChestBlock.TYPE) : ChestType.SINGLE;
		if (!(state.getBlock() instanceof AbstractChestBlock<?> chest)) return;
		pose.pushPose();
		pose.translate(0.5f, 0.5f, 0.5f);
		pose.mulPose(Axis.YP.rotationDegrees(-state.getValue(ChestBlock.FACING).toYRot()));
		pose.translate(-0.5f, -0.5f, -0.5f);
		DoubleBlockCombiner.NeighborCombineResult<? extends net.minecraft.world.level.block.entity.ChestBlockEntity> combined =
				inWorld ? chest.combine(state, level, be.getBlockPos(), true) : DoubleBlockCombiner.Combiner::acceptNone;
		float open = ((Float2FloatFunction) combined.apply(ChestBlock.opennessCombiner(be))).get(partialTick);
		open = 1f - open;
		open = 1f - open * open * open;
		int lit = ((Int2IntFunction) combined.apply(new BrightnessCombiner<>())).applyAsInt(light);
		Material[] mats = MATERIALS.get(be.style());
		Material m = type == ChestType.LEFT ? mats[1] : type == ChestType.RIGHT ? mats[2] : mats[0];
		VertexConsumer vc = m.buffer(buffers, RenderType::entityCutout);
		if (type == ChestType.LEFT) draw(pose, vc, leftLid, leftLock, leftBottom, open, lit, overlay);
		else if (type == ChestType.RIGHT) draw(pose, vc, rightLid, rightLock, rightBottom, open, lit, overlay);
		else draw(pose, vc, lid, lock, bottom, open, lit, overlay);
		pose.popPose();
	}

	private static void draw(PoseStack pose, VertexConsumer vc, ModelPart lid, ModelPart lock, ModelPart bottom, float open, int light, int overlay) {
		lid.xRot = -(open * ((float) Math.PI / 2f));
		lock.xRot = lid.xRot;
		lid.render(pose, vc, light, overlay);
		lock.render(pose, vc, light, overlay);
		bottom.render(pose, vc, light, overlay);
	}

	static void register() {
		BlockEntityRendererRegistry.register(Chests.ENTITY, ChestStyles::new);
		for (Chests.Style s : Chests.Style.values()) {
			var block = Chests.of(s);
			Chests.StyledChestEntity dummy = new Chests.StyledChestEntity(BlockPos.ZERO, block.defaultBlockState());
			BuiltinItemRendererRegistry.INSTANCE.register(block.asItem(), (stack, mode, pose, buffers, light, overlay) ->
					net.minecraft.client.Minecraft.getInstance().getBlockEntityRenderDispatcher().renderItem(dummy, pose, buffers, light, overlay));
		}
	}
}
