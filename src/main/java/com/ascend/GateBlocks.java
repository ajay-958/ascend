package com.ascend;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.24: the Gate dungeons' own blocks (floor, wall, pillar, lamp) for the looks that used to be vanilla:
 * Goblin Den, Spider Nest, Undead Crypt, Orc Fortress, Dragon's Lair and the Penalty Zone.
 */
public final class GateBlocks {
	private GateBlocks() {}

	public static final List<Item> ITEMS = new ArrayList<>();
	public static Block DEN_DIRT, DEN_STONE, DEN_LOG, GOBLIN_LANTERN, NEST_FLOOR, NEST_STONE, SILK_PILLAR, EGG_SAC,
			CRYPT_TILES, CRYPT_BRICKS, CRYPT_PILLAR, SOUL_LAMP, ORC_PLANKS, ORC_STONE, ORC_LOG, ORC_BRAZIER,
			DRAGON_TILES, DRAGON_BRICKS, DRAGONBONE, DRAGON_EMBER, SCORCHED_SAND, PENALTY_SANDSTONE, PENALTY_PILLAR, SUN_LAMP;

	private static Block reg(String id, MapColor color, SoundType sound, float strength, int light) {
		Block b = Registry.register(BuiltInRegistries.BLOCK, Ascend.id(id), new Block(BlockBehaviour.Properties.of().mapColor(color)
				.strength(strength, 6f).sound(sound).lightLevel(s -> light)));
		ITEMS.add(Registry.register(BuiltInRegistries.ITEM, Ascend.id(id), new BlockItem(b, new Item.Properties())));
		return b;
	}

	public static void register() {
		DEN_DIRT = reg("den_dirt", MapColor.DIRT, SoundType.GRAVEL, 0.8f, 0);
		DEN_STONE = reg("den_stone", MapColor.STONE, SoundType.STONE, 1.5f, 0);
		DEN_LOG = reg("den_log", MapColor.WOOD, SoundType.WOOD, 2f, 0);
		GOBLIN_LANTERN = reg("goblin_lantern", MapColor.COLOR_ORANGE, SoundType.LANTERN, 1f, 15);
		NEST_FLOOR = reg("nest_floor", MapColor.COLOR_BLACK, SoundType.MUD, 0.8f, 0);
		NEST_STONE = reg("nest_stone", MapColor.COLOR_GRAY, SoundType.STONE, 1.5f, 0);
		SILK_PILLAR = reg("silk_pillar", MapColor.WOOL, SoundType.WOOL, 1f, 0);
		EGG_SAC = reg("egg_sac", MapColor.COLOR_LIGHT_GREEN, SoundType.SLIME_BLOCK, 0.5f, 13);
		CRYPT_TILES = reg("crypt_tiles", MapColor.COLOR_GRAY, SoundType.STONE, 2f, 0);
		CRYPT_BRICKS = reg("crypt_bricks", MapColor.COLOR_GRAY, SoundType.DEEPSLATE_BRICKS, 2f, 0);
		CRYPT_PILLAR = reg("crypt_pillar", MapColor.COLOR_GRAY, SoundType.STONE, 2f, 0);
		SOUL_LAMP = reg("soul_lamp", MapColor.COLOR_CYAN, SoundType.GLASS, 1f, 14);
		ORC_PLANKS = reg("orc_planks", MapColor.WOOD, SoundType.WOOD, 2f, 0);
		ORC_STONE = reg("orc_stone", MapColor.TERRACOTTA_BROWN, SoundType.STONE, 2f, 0);
		ORC_LOG = reg("orc_log", MapColor.WOOD, SoundType.WOOD, 2f, 0);
		ORC_BRAZIER = reg("orc_brazier", MapColor.COLOR_ORANGE, SoundType.METAL, 1.5f, 15);
		DRAGON_TILES = reg("dragon_tiles", MapColor.COLOR_BLACK, SoundType.DEEPSLATE_TILES, 3f, 0);
		DRAGON_BRICKS = reg("dragon_bricks", MapColor.COLOR_BLACK, SoundType.DEEPSLATE_BRICKS, 3f, 0);
		DRAGONBONE = reg("dragonbone", MapColor.SAND, SoundType.BONE_BLOCK, 2f, 0);
		DRAGON_EMBER = reg("dragon_ember", MapColor.COLOR_ORANGE, SoundType.STONE, 1.5f, 15);
		SCORCHED_SAND = reg("scorched_sand", MapColor.SAND, SoundType.SAND, 0.8f, 0);
		PENALTY_SANDSTONE = reg("penalty_sandstone", MapColor.SAND, SoundType.STONE, 1.5f, 0);
		PENALTY_PILLAR = reg("penalty_pillar", MapColor.SAND, SoundType.STONE, 1.5f, 0);
		SUN_LAMP = reg("sun_lamp", MapColor.GOLD, SoundType.GLASS, 1f, 15);
	}
}
