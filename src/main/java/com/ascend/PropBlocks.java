package com.ascend;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.30: Ascend dungeon props that replace the vanilla clutter in Gate dungeons: a bone pile (skulls), a Hunter
 * supply crate (barrels), a relic urn (decorated pots), mana candles (candles) and a mana web (cobwebs).
 * Each model is placed with a random rotation by its blockstate.
 */
public final class PropBlocks {
	private PropBlocks() {}

	public static final List<Item> ITEMS = new ArrayList<>();
	public static Block BONE_PILE, SUPPLY_CRATE, RELIC_URN, MANA_CANDLE, MANA_WEB;

	private static Block reg(String id, Block b) {
		Registry.register(BuiltInRegistries.BLOCK, Ascend.id(id), b);
		ITEMS.add(Registry.register(BuiltInRegistries.ITEM, Ascend.id(id), new BlockItem(b, new Item.Properties())));
		return b;
	}

	private static Block shaped(BlockBehaviour.Properties props, VoxelShape shape) {
		return new Block(props) {
			@Override
			protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
				return shape;
			}
		};
	}

	/** 2.33: every themed prop from PropDefs, by id. */
	public static final java.util.Map<String, Block> THEMED = new java.util.LinkedHashMap<>();

	public static Block byId(String id) {
		return switch (id) { // the 2.30 props, then the themed ones
			case "bone_pile" -> BONE_PILE;
			case "supply_crate" -> SUPPLY_CRATE;
			case "relic_urn" -> RELIC_URN;
			case "mana_candle" -> MANA_CANDLE;
			case "mana_web" -> MANA_WEB;
			default -> THEMED.get(id);
		};
	}

	public static void register() {
		for (PropDefs.Def d : PropDefs.ALL) {
			double[] b = d.shape();
			BlockBehaviour.Properties props = BlockBehaviour.Properties.of().mapColor(MapColor.STONE).sound(d.sound()).strength(1.0f)
					.noOcclusion().pushReaction(PushReaction.DESTROY).lightLevel(st -> d.light());
			if (!d.solid()) props = props.noCollission();
			THEMED.put(d.id(), reg(d.id(), shaped(props, Block.box(b[0], b[1], b[2], b[3], b[4], b[5]))));
		}
		BONE_PILE = reg("bone_pile", shaped(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).sound(SoundType.BONE_BLOCK)
				.strength(0.6f).noOcclusion().pushReaction(PushReaction.DESTROY), Block.box(1, 0, 1, 15, 5, 15)));
		SUPPLY_CRATE = reg("supply_crate", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD)
				.strength(2f).lightLevel(s -> 3)));
		RELIC_URN = reg("relic_urn", shaped(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLACK).sound(SoundType.DECORATED_POT)
				.strength(0.8f).noOcclusion().pushReaction(PushReaction.DESTROY), Block.box(4, 0, 4, 12, 14, 12)));
		MANA_CANDLE = reg("mana_candle", shaped(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).sound(SoundType.CANDLE)
				.strength(0.1f).noOcclusion().lightLevel(s -> 12).pushReaction(PushReaction.DESTROY), Block.box(4, 0, 4, 12, 8, 12)));
		MANA_WEB = reg("mana_web", new net.minecraft.world.level.block.WebBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOL)
				.sound(SoundType.COBWEB).forceSolidOn().noCollission().strength(4f).lightLevel(s -> 4).pushReaction(PushReaction.DESTROY)));
	}

	/** The Ascend prop that stands in for a vanilla one in Gate dungeons (or the block itself). */
	public static Block swap(Block b) {
		if (b == Blocks.SKELETON_SKULL || b == Blocks.WITHER_SKELETON_SKULL) return BONE_PILE;
		if (b == Blocks.BARREL) return SUPPLY_CRATE;
		if (b == Blocks.DECORATED_POT) return RELIC_URN;
		if (b == Blocks.COBWEB) return MANA_WEB;
		if (b instanceof net.minecraft.world.level.block.CandleBlock) return MANA_CANDLE;
		return b;
	}
}
