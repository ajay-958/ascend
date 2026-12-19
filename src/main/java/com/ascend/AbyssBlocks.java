package com.ascend;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/** The blocks The Abyss is made of: its own stone, turf, crystals, wood, giant-mushroom parts and plants. */
public final class AbyssBlocks {
	private AbyssBlocks() {}

	public static final List<Block> ALL = new ArrayList<>();
	public static final List<Block> CUTOUT = new ArrayList<>();
	public static final List<Block> TRANSLUCENT = new ArrayList<>();
	public static final List<Item> ITEMS = new ArrayList<>();

	public static Block ABYSSAL_STONE, PRISMSTONE, PRISM_TURF, PRISM_CRYSTAL, RIMEFROST, FROSTGLASS, FROSTBARK_LOG, FROSTBARK_PLANKS, AURORA_LEAVES,
			NEON_MOSS, MYCELITE, GLOWCAP_STEM, NEON_CAP_CYAN, NEON_CAP_MAGENTA, VOIDSTONE, VOID_TURF, RIFT_CRYSTAL, NEONITE,
			PRISM_BLOOM, AURORA_FERN, NEON_SPROUTS, VOID_TENDRIL, NEON_CRYSTAL;
	// 2.14: fuller sets per biome
	public static Block PRISM_BRICKS, PRISM_GLASS, PRISMWOOD_LOG, PRISMWOOD_PLANKS, PRISM_LEAVES,
			RIMESTONE, RIME_BRICKS, AURORA_MOSS, FROST_LILY,
			FUNGAL_PLANKS, SPORE_MOSS, MYCELITE_BRICKS, GLOWSHROOM,
			VOID_BRICKS, POLISHED_VOIDSTONE, VOIDGLASS, NULLWOOD_LOG, NULLWOOD_PLANKS, NULLWOOD_LEAVES, RIFT_BLOOM,
			NEONITE_BRICKS, LUMEN_MOSS, GLOWROOT;

	/** A small glowing plant that grows on any solid ground. */
	public static class Plant extends BushBlock {
		private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 12, 13);
		public static final MapCodec<Plant> CODEC = simpleCodec(Plant::new);

		public Plant(BlockBehaviour.Properties p) {
			super(p);
		}

		@Override
		protected MapCodec<? extends BushBlock> codec() {
			return CODEC;
		}

		@Override
		protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
			return state.isFaceSturdy(level, pos, Direction.UP);
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
			return SHAPE;
		}
	}

	private static <B extends Block> B reg(String id, B block) {
		Registry.register(BuiltInRegistries.BLOCK, Ascend.id(id), block);
		ITEMS.add(Registry.register(BuiltInRegistries.ITEM, Ascend.id(id), new BlockItem(block, new Item.Properties())));
		ALL.add(block);
		return block;
	}

	private static BlockBehaviour.Properties stone(MapColor c, float hard) {
		return BlockBehaviour.Properties.of().mapColor(c).strength(hard, 6f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE);
	}

	private static Block plant(String id, MapColor c, int light, SoundType sound) {
		Block b = reg(id, new Plant(BlockBehaviour.Properties.of().mapColor(c).noCollission().instabreak().sound(sound)
				.lightLevel(s -> light).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY)));
		CUTOUT.add(b);
		return b;
	}

	static Block log(String id, MapColor c, int light) {
		return reg(id, new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(c).strength(2f).sound(SoundType.WOOD).lightLevel(s -> light)));
	}

	static Block planks(String id, MapColor c) {
		return reg(id, new Block(BlockBehaviour.Properties.of().mapColor(c).strength(2f, 3f).sound(SoundType.WOOD)));
	}

	static Block leaves(String id, MapColor c, int light, SoundType sound) {
		Block b = reg(id, new LeavesBlock(BlockBehaviour.Properties.of().mapColor(c).strength(0.2f).randomTicks()
				.sound(sound).noOcclusion().lightLevel(s -> light).isValidSpawn((s, l, p, t) -> false)
				.isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).pushReaction(PushReaction.DESTROY)));
		CUTOUT.add(b);
		return b;
	}

	static Block glass(String id, MapColor c, int light) {
		Block b = reg(id, new TransparentBlock(BlockBehaviour.Properties.of().mapColor(c).strength(0.4f)
				.sound(SoundType.GLASS).noOcclusion().lightLevel(s -> light).isValidSpawn((s, l, p, t) -> false)
				.isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)) {});
		TRANSLUCENT.add(b);
		return b;
	}

	static Block solid(String id, BlockBehaviour.Properties p) {
		return reg(id, new Block(p));
	}

	static Block ground(String id, MapColor c, SoundType sound, int light) {
		return reg(id, new Block(BlockBehaviour.Properties.of().mapColor(c).strength(0.6f).sound(sound).lightLevel(s -> light)));
	}

	static Block flower(String id, MapColor c, int light, SoundType sound) {
		return plant(id, c, light, sound);
	}

	public static void register() {
		ABYSSAL_STONE = reg("abyssal_stone", new Block(stone(MapColor.COLOR_BLUE, 2f)));
		// Crystal Expanse
		PRISMSTONE = reg("prismstone", new Block(stone(MapColor.COLOR_PURPLE, 1.5f).sound(SoundType.CALCITE)));
		PRISM_TURF = reg("prism_turf", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.8f).sound(SoundType.AMETHYST)));
		PRISM_CRYSTAL = reg("prism_crystal", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(1.5f)
				.sound(SoundType.AMETHYST_CLUSTER).lightLevel(s -> 12)));
		PRISM_BLOOM = plant("prism_bloom", MapColor.COLOR_PINK, 9, SoundType.SMALL_AMETHYST_BUD);
		// Aurora Tundra
		RIMEFROST = reg("rimefrost", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.6f).sound(SoundType.SNOW)));
		FROSTGLASS = reg("frostglass", new TransparentBlock(BlockBehaviour.Properties.of().mapColor(MapColor.ICE).strength(0.8f)
				.sound(SoundType.GLASS).noOcclusion().friction(0.98f).lightLevel(s -> 4)) {});
		TRANSLUCENT.add(FROSTGLASS);
		FROSTBARK_LOG = reg("frostbark_log", new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(2f).sound(SoundType.WOOD)));
		FROSTBARK_PLANKS = reg("frostbark_planks", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(2f, 3f).sound(SoundType.WOOD)));
		AURORA_LEAVES = reg("aurora_leaves", new LeavesBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.2f).randomTicks()
				.sound(SoundType.AZALEA_LEAVES).noOcclusion().lightLevel(s -> 7).isValidSpawn((s, l, p, t) -> false)
				.isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).pushReaction(PushReaction.DESTROY)));
		CUTOUT.add(AURORA_LEAVES);
		AURORA_FERN = plant("aurora_fern", MapColor.COLOR_CYAN, 6, SoundType.GRASS);
		// Neon Fungal Forest
		MYCELITE = reg("mycelite", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PURPLE).strength(0.6f).sound(SoundType.ROOTED_DIRT)));
		NEON_MOSS = reg("neon_moss", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WARPED_NYLIUM).strength(0.6f).sound(SoundType.MOSS).lightLevel(s -> 2)));
		GLOWCAP_STEM = reg("glowcap_stem", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.4f).sound(SoundType.FUNGUS)));
		NEON_CAP_CYAN = reg("neon_cap_cyan", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.4f).sound(SoundType.WART_BLOCK).lightLevel(s -> 13)));
		NEON_CAP_MAGENTA = reg("neon_cap_magenta", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).strength(0.4f).sound(SoundType.WART_BLOCK).lightLevel(s -> 13)));
		NEON_SPROUTS = plant("neon_sprouts", MapColor.COLOR_CYAN, 7, SoundType.NETHER_SPROUTS);
		// Void Scar
		VOIDSTONE = reg("voidstone", new Block(stone(MapColor.COLOR_BLACK, 2.5f)));
		VOID_TURF = reg("void_turf", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.8f).sound(SoundType.NYLIUM)));
		RIFT_CRYSTAL = reg("rift_crystal", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.5f)
				.sound(SoundType.AMETHYST).lightLevel(s -> 13)));
		VOID_TENDRIL = plant("void_tendril", MapColor.COLOR_PURPLE, 7, SoundType.CAVE_VINES);
		// Neon Caverns
		NEONITE = reg("neonite", new Block(stone(MapColor.COLOR_CYAN, 2f).lightLevel(s -> 3)));
		NEON_CRYSTAL = plant("neon_crystal", MapColor.COLOR_CYAN, 11, SoundType.AMETHYST_CLUSTER);

		// ---- 2.14 Crystal Expanse: crystal-leaf trees, prism bricks and glass
		PRISM_BRICKS = solid("prism_bricks", stone(MapColor.COLOR_PURPLE, 1.5f).sound(SoundType.CALCITE));
		PRISM_GLASS = glass("prism_glass", MapColor.COLOR_PINK, 0);
		PRISMWOOD_LOG = log("prismwood_log", MapColor.COLOR_PURPLE, 2);
		PRISMWOOD_PLANKS = planks("prismwood_planks", MapColor.COLOR_PURPLE);
		PRISM_LEAVES = leaves("prism_leaves", MapColor.COLOR_PINK, 9, SoundType.AMETHYST);
		// ---- Aurora Tundra: rimestone cliffs and ruins, glowing aurora moss, frost lilies
		RIMESTONE = solid("rimestone", stone(MapColor.COLOR_LIGHT_BLUE, 1.5f).sound(SoundType.STONE));
		RIME_BRICKS = solid("rime_bricks", stone(MapColor.COLOR_LIGHT_BLUE, 2f).sound(SoundType.DEEPSLATE_BRICKS));
		AURORA_MOSS = ground("aurora_moss", MapColor.COLOR_CYAN, SoundType.MOSS, 6);
		FROST_LILY = plant("frost_lily", MapColor.COLOR_LIGHT_BLUE, 8, SoundType.GRASS);
		// ---- Neon Fungal Forest: glowcap planks, spore moss, mycelite bricks, glowshrooms
		FUNGAL_PLANKS = planks("fungal_planks", MapColor.WOOL);
		SPORE_MOSS = ground("spore_moss", MapColor.COLOR_MAGENTA, SoundType.MOSS, 6);
		MYCELITE_BRICKS = solid("mycelite_bricks", stone(MapColor.TERRACOTTA_PURPLE, 1.5f).sound(SoundType.MUD_BRICKS));
		GLOWSHROOM = plant("glowshroom", MapColor.COLOR_CYAN, 10, SoundType.FUNGUS);
		// ---- Void Scar: nullwood trees, void bricks, voidglass, rift blooms
		VOID_BRICKS = solid("void_bricks", stone(MapColor.COLOR_BLACK, 2.5f));
		POLISHED_VOIDSTONE = solid("polished_voidstone", stone(MapColor.COLOR_BLACK, 2.5f));
		VOIDGLASS = glass("voidglass", MapColor.COLOR_PURPLE, 4);
		NULLWOOD_LOG = log("nullwood_log", MapColor.COLOR_BLACK, 3);
		NULLWOOD_PLANKS = planks("nullwood_planks", MapColor.COLOR_BLACK);
		NULLWOOD_LEAVES = leaves("nullwood_leaves", MapColor.COLOR_PURPLE, 7, SoundType.AZALEA_LEAVES);
		RIFT_BLOOM = plant("rift_bloom", MapColor.COLOR_PURPLE, 10, SoundType.GRASS);
		// ---- Neon Caverns: neonite bricks, lumen moss, glowroots
		NEONITE_BRICKS = solid("neonite_bricks", stone(MapColor.COLOR_CYAN, 2f).lightLevel(s -> 3));
		LUMEN_MOSS = ground("lumen_moss", MapColor.COLOR_CYAN, SoundType.MOSS, 7);
		GLOWROOT = plant("glowroot", MapColor.COLOR_CYAN, 9, SoundType.HANGING_ROOTS);
	}
}
