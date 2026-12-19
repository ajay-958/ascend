package com.ascend;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.ArrayList;
import java.util.List;

/** The blocks the Monarchs' Domain is made of: an ashen hellscape, an eclipse glacier and a shattered sky. */
public final class DomainBlocks {
	private DomainBlocks() {}

	public static final List<Block> ALL = new ArrayList<>();
	public static final List<Item> ITEMS = new ArrayList<>();

	public static Block MONARCH_STONE, CINDERSTONE, ASH_TURF, EMBER_VENT, CHARRED_LOG, CRIMSON_BRICKS, ASHBLOOM,
			GLACIAL_ICE, ECLIPSE_SNOW, ECLIPSE_CRYSTAL, RUINSTONE, FROSTTHORN,
			SKYSHARD_STONE, NEBULA_GRASS, COSMIC_RIFT, ASTRAL_CRYSTAL, STARFLOWER;

	/** Cracked ground breathing smoke and embers. */
	public static class EmberVent extends Block {
		public EmberVent(BlockBehaviour.Properties p) {
			super(p);
		}

		@Override
		public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
			if (!level.getBlockState(pos.above()).isAir()) return;
			double x = pos.getX() + 0.5, y = pos.getY() + 1.0, z = pos.getZ() + 0.5;
			level.addParticle(ParticleTypes.LARGE_SMOKE, x + (r.nextDouble() - 0.5) * 0.5, y, z + (r.nextDouble() - 0.5) * 0.5, 0, 0.07, 0);
			if (r.nextInt(3) == 0)
				level.addParticle(ParticleTypes.LAVA, x, y, z, 0, 0, 0);
			if (r.nextInt(2) == 0)
				level.addParticle(ParticleTypes.SMALL_FLAME, x + (r.nextDouble() - 0.5) * 0.6, y, z + (r.nextDouble() - 0.5) * 0.6, 0, 0.04, 0);
		}
	}

	/** A shard of open space: stars drift out of it. */
	public static class CosmicRift extends Block {
		public CosmicRift(BlockBehaviour.Properties p) {
			super(p);
		}

		@Override
		public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
			if (r.nextInt(3) != 0 || !level.getBlockState(pos.above()).isAir()) return;
			level.addParticle(ParticleTypes.END_ROD, pos.getX() + r.nextDouble(), pos.getY() + 1.05, pos.getZ() + r.nextDouble(), 0, 0.02, 0);
		}
	}

	private static <B extends Block> B reg(String id, B block) {
		Registry.register(BuiltInRegistries.BLOCK, Ascend.id(id), block);
		ITEMS.add(Registry.register(BuiltInRegistries.ITEM, Ascend.id(id), new BlockItem(block, new Item.Properties())));
		ALL.add(block);
		return block;
	}

	private static BlockBehaviour.Properties stone(MapColor c, float hard, SoundType s) {
		return BlockBehaviour.Properties.of().mapColor(c).strength(hard, 6f).requiresCorrectToolForDrops().sound(s);
	}

	private static Block plant(String id, MapColor c, int light, SoundType sound) {
		Block b = reg(id, new AbyssBlocks.Plant(BlockBehaviour.Properties.of().mapColor(c).noCollission().instabreak().sound(sound)
				.lightLevel(s -> light).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY)));
		AbyssBlocks.CUTOUT.add(b);
		return b;
	}

	// 2.14: fuller sets per region
	public static Block BRIMSTONE, DEMON_BONE, CHARRED_PLANKS, EMBER_GRASS,
			SHADOW_PINE_LOG, SHADOW_PINE_PLANKS, SHADOW_PINE_NEEDLES, HOARFROST, GLACIER_BRICKS,
			AETHER_LOG, AETHER_PLANKS, AETHER_LEAVES, STARGLASS, STARLIT_BRICKS;

	public static void register() {
		MONARCH_STONE = reg("monarch_stone", new Block(stone(MapColor.COLOR_BLACK, 3f, SoundType.DEEPSLATE)));
		// Demon Wastes: an ashen hellscape
		CINDERSTONE = reg("cinderstone", new Block(stone(MapColor.COLOR_GRAY, 2f, SoundType.BASALT)));
		ASH_TURF = reg("ash_turf", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.6f).sound(SoundType.SAND)));
		EMBER_VENT = reg("ember_vent", new EmberVent(stone(MapColor.COLOR_ORANGE, 2f, SoundType.BASALT).lightLevel(s -> 11)));
		CHARRED_LOG = reg("charred_log", new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2f)
				.sound(SoundType.WOOD).lightLevel(s -> 3)));
		CRIMSON_BRICKS = reg("crimson_bricks", new Block(stone(MapColor.COLOR_RED, 2.5f, SoundType.NETHER_BRICKS)));
		ASHBLOOM = plant("ashbloom", MapColor.COLOR_ORANGE, 8, SoundType.GRASS);
		// Frozen Kingdom: an eclipse glacier
		GLACIAL_ICE = reg("glacial_ice", new Block(stone(MapColor.COLOR_BLUE, 1.5f, SoundType.GLASS).friction(0.98f)));
		ECLIPSE_SNOW = reg("eclipse_snow", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.6f).sound(SoundType.SNOW)));
		ECLIPSE_CRYSTAL = reg("eclipse_crystal", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.5f)
				.sound(SoundType.AMETHYST).lightLevel(s -> 12)));
		RUINSTONE = reg("ruinstone", new Block(stone(MapColor.STONE, 3f, SoundType.STONE)));
		FROSTTHORN = plant("frostthorn", MapColor.COLOR_PURPLE, 7, SoundType.AMETHYST_CLUSTER);
		// Celestial Highlands: a shattered sky
		SKYSHARD_STONE = reg("skyshard_stone", new Block(stone(MapColor.COLOR_GRAY, 2f, SoundType.CALCITE).lightLevel(s -> 3)));
		NEBULA_GRASS = reg("nebula_grass", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.6f).sound(SoundType.MOSS)));
		COSMIC_RIFT = reg("cosmic_rift", new CosmicRift(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2f)
				.sound(SoundType.AMETHYST).lightLevel(s -> 10)));
		ASTRAL_CRYSTAL = reg("astral_crystal", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(1.5f)
				.sound(SoundType.AMETHYST_CLUSTER).lightLevel(s -> 13)));
		STARFLOWER = plant("starflower", MapColor.GOLD, 9, SoundType.GRASS);

		// ---- 2.14 Demon Wastes: brimstone, the bones of dead giants, charred planks, ember grass
		BRIMSTONE = reg("brimstone", new Block(stone(MapColor.COLOR_YELLOW, 1.5f, SoundType.NETHERRACK).lightLevel(s -> 4)));
		DEMON_BONE = reg("demon_bone", new RotatedPillarBlock(stone(MapColor.SAND, 2f, SoundType.BONE_BLOCK)));
		CHARRED_PLANKS = AbyssBlocks.planks("charred_planks", MapColor.COLOR_BLACK);
		EMBER_GRASS = plant("ember_grass", MapColor.COLOR_ORANGE, 7, SoundType.GRASS);
		// ---- Frozen Kingdom: shadow pines, hoarfrost, glacier bricks
		SHADOW_PINE_LOG = AbyssBlocks.log("shadow_pine_log", MapColor.COLOR_BLUE, 0);
		SHADOW_PINE_PLANKS = AbyssBlocks.planks("shadow_pine_planks", MapColor.COLOR_BLUE);
		SHADOW_PINE_NEEDLES = AbyssBlocks.leaves("shadow_pine_needles", MapColor.COLOR_BLUE, 3, SoundType.AZALEA_LEAVES);
		HOARFROST = reg("hoarfrost", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.5f).sound(SoundType.POWDER_SNOW).lightLevel(s -> 2)));
		GLACIER_BRICKS = reg("glacier_bricks", new Block(stone(MapColor.COLOR_BLUE, 2f, SoundType.GLASS)));
		// ---- Celestial Highlands: aether trees, starglass, starlit bricks
		AETHER_LOG = AbyssBlocks.log("aether_log", MapColor.SAND, 4);
		AETHER_PLANKS = AbyssBlocks.planks("aether_planks", MapColor.SAND);
		AETHER_LEAVES = AbyssBlocks.leaves("aether_leaves", MapColor.GOLD, 11, SoundType.AZALEA_LEAVES);
		STARGLASS = AbyssBlocks.glass("starglass", MapColor.COLOR_PURPLE, 6);
		STARLIT_BRICKS = reg("starlit_bricks", new Block(stone(MapColor.COLOR_GRAY, 2f, SoundType.DEEPSLATE_BRICKS).lightLevel(s -> 2)));
	}
}
