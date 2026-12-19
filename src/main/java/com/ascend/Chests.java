package com.ascend;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 2.24: themed chests for the structures and Gates (they behave exactly like vanilla chests, double chests
 * included; drawn by client/ChestStyles with their own textures in textures/entity/chest/).
 */
public final class Chests {
	private Chests() {}

	public enum Style {
		ABYSS(MapColor.COLOR_CYAN), DEMON(MapColor.CRIMSON_NYLIUM), FROST(MapColor.ICE), CELESTIAL(MapColor.GOLD), SHADOW(MapColor.COLOR_BLACK), GATE(MapColor.COLOR_BLUE);
		final MapColor color;

		Style(MapColor color) {
			this.color = color;
		}

		public String id() {
			return name().toLowerCase() + "_chest";
		}
	}

	public static final Map<Style, Block> BLOCKS = new EnumMap<>(Style.class);
	public static final List<Item> ITEMS = new ArrayList<>();
	public static BlockEntityType<StyledChestEntity> ENTITY;

	public static class StyledChestEntity extends ChestBlockEntity {
		public StyledChestEntity(BlockPos pos, BlockState state) {
			super(ENTITY, pos, state);
		}

		public Style style() {
			return getBlockState().getBlock() instanceof StyledChest c ? c.style : Style.GATE;
		}
	}

	public static class StyledChest extends ChestBlock {
		public final Style style;
		private final MapCodec<StyledChest> codec;

		StyledChest(Properties p, Style style) {
			super(p, () -> ENTITY);
			this.style = style;
			this.codec = simpleCodec(props -> new StyledChest(props, style));
		}

		@Override
		public MapCodec<? extends ChestBlock> codec() {
			return codec;
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return new StyledChestEntity(pos, state);
		}
	}

	public static Block of(Style s) {
		return BLOCKS.get(s);
	}

	public static void register() {
		for (Style s : Style.values()) {
			Block b = Registry.register(BuiltInRegistries.BLOCK, Ascend.id(s.id()), new StyledChest(BlockBehaviour.Properties.of().mapColor(s.color)
					.strength(2.5f).sound(s == Style.FROST ? SoundType.GLASS : SoundType.STONE).noOcclusion(), s));
			BLOCKS.put(s, b);
			ITEMS.add(Registry.register(BuiltInRegistries.ITEM, Ascend.id(s.id()), new BlockItem(b, new Item.Properties())));
		}
		ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Ascend.id("styled_chest"),
				net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(StyledChestEntity::new, BLOCKS.values().toArray(new Block[0])).build());
	}
}
