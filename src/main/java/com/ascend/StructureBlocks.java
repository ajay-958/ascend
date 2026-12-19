package com.ascend;

import com.ascend.entity.ModEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Blocks that make the 2.16 structures come alive:
 * <ul>
 *   <li>Spore Pod (Spore Hive): bursts when you get close, releasing Sporelings.</li>
 *   <li>Crawler Nest (Lumen Mine, Geode Heart): keeps hatching Neon Crawlers while you're near, until you break it.</li>
 *   <li>Ember Seal (Molten Colosseum): unbreakable; it seals the vault until the arena's waves are beaten.</li>
 *   <li>Heart Crystal (Geode Heart): the glowing crystal at the geode's core.</li>
 *   <li>Guardian Seal: sits on top of a structure's vault chests (so they can't open) until its guardian dies.</li>
 * </ul>
 */
public final class StructureBlocks {
	private StructureBlocks() {}

	public static Block SPORE_POD, CRAWLER_NEST, EMBER_SEAL, HEART_CRYSTAL, VAULT_SEAL, SHATTERED_SEAL, LUMEN_LADDER;
	public static BlockEntityType<LurkBlockEntity> LURK;
	public static final List<Item> ITEMS = new ArrayList<>();

	public enum Mode {POD, NEST}

	/** A block that watches for players and releases its creatures (the spore pod and the crawler nest). */
	public static class LurkBlock extends BaseEntityBlock {
		private final Mode mode;
		private final MapCodec<LurkBlock> codec;

		LurkBlock(Properties p, Mode mode) {
			super(p);
			this.mode = mode;
			this.codec = simpleCodec(props -> new LurkBlock(props, mode));
		}

		@Override
		protected MapCodec<? extends BaseEntityBlock> codec() {
			return codec;
		}

		@Override
		protected RenderShape getRenderShape(BlockState state) {
			return RenderShape.MODEL;
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return new LurkBlockEntity(pos, state);
		}

		@Override
		public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
			if (level.isClientSide) return null;
			return createTickerHelper(type, LURK, (lvl, pos, st, be) -> lurkTick((ServerLevel) lvl, pos, be, mode));
		}

		@Override
		public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource r) {
			if (r.nextInt(3) == 0)
				level.addParticle(mode == Mode.POD ? ParticleTypes.SPORE_BLOSSOM_AIR : ParticleTypes.GLOW, pos.getX() + r.nextDouble(), pos.getY() + 1.05, pos.getZ() + r.nextDouble(), 0, 0.02, 0);
		}
	}

	public static class LurkBlockEntity extends BlockEntity {
		int clock;

		public LurkBlockEntity(BlockPos pos, BlockState state) {
			super(LURK, pos, state);
		}
	}

	private static void lurkTick(ServerLevel level, BlockPos pos, LurkBlockEntity be, Mode mode) {
		be.clock++;
		if (mode == Mode.POD) {
			if (be.clock % 10 != 0) return;
			Player p = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3.5, false);
			if (p == null || p.isSpectator()) return;
			// burst: a cloud of spores and two or three Sporelings
			level.removeBlock(pos, false);
			level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 40, 0.6, 0.6, 0.6, 0.02);
			level.sendParticles(Fx.dust(0x40F0FF, 1.4f), pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 30, 0.7, 0.7, 0.7, 0);
			level.playSound(null, pos, SoundEvents.PUFFER_FISH_BLOW_UP, SoundSource.HOSTILE, 1.2f, 0.6f);
			int n = 2 + level.random.nextInt(2);
			for (int i = 0; i < n; i++) spawn(level, ModEntities.SPORELING, pos, p);
		} else {
			if (be.clock % 100 != 0) return;
			Player p = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 14, false);
			if (p == null || p.isSpectator()) return;
			int near = level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(10), m -> m.getType() == ModEntities.NEON_CRAWLER).size();
			if (near >= 4) return;
			level.sendParticles(ParticleTypes.GLOW, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 20, 0.4, 0.3, 0.4, 0.02);
			level.playSound(null, pos, SoundEvents.SNIFFER_EGG_CRACK, SoundSource.HOSTILE, 1f, 1.4f);
			spawn(level, ModEntities.NEON_CRAWLER, pos, p);
		}
	}

	private static void spawn(ServerLevel level, EntityType<? extends Mob> type, BlockPos pos, Player target) {
		Mob m = type.create(level);
		if (m == null) return;
		m.moveTo(pos.getX() + 0.5 + level.random.nextGaussian() * 0.5, pos.getY() + 0.2, pos.getZ() + 0.5 + level.random.nextGaussian() * 0.5, level.random.nextFloat() * 360, 0);
		m.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.SPAWNER, null);
		m.setTarget(target);
		level.addFreshEntity(m);
	}

	private static Block reg(String id, Block block) {
		Registry.register(BuiltInRegistries.BLOCK, Ascend.id(id), block);
		ITEMS.add(Registry.register(BuiltInRegistries.ITEM, Ascend.id(id), new BlockItem(block, new Item.Properties())));
		return block;
	}

	public static void register() {
		SPORE_POD = reg("spore_pod", new LurkBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).strength(0.6f)
				.sound(SoundType.WART_BLOCK).lightLevel(s -> 8).pushReaction(PushReaction.DESTROY), Mode.POD));
		CRAWLER_NEST = reg("crawler_nest", new LurkBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(2.5f)
				.sound(SoundType.SCULK).lightLevel(s -> 6), Mode.NEST));
		EMBER_SEAL = reg("ember_seal", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(-1f, 3600000f)
				.lightLevel(s -> 12).noLootTable().sound(SoundType.NETHER_BRICKS)));
		HEART_CRYSTAL = reg("heart_crystal", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(3f)
				.sound(SoundType.AMETHYST).lightLevel(s -> 15).requiresCorrectToolForDrops()));
		VAULT_SEAL = reg("vault_seal", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1f, 3600000f)
				.lightLevel(s -> 10).noLootTable().sound(SoundType.AMETHYST)));
		// 2.19: our own blocks where vanilla ones were still used
		SHATTERED_SEAL = reg("shattered_seal", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3f, 9f)
				.lightLevel(s -> 3).sound(SoundType.AMETHYST).requiresCorrectToolForDrops()));
		LUMEN_LADDER = reg("lumen_ladder", new net.minecraft.world.level.block.LadderBlock(BlockBehaviour.Properties.of().strength(0.4f)
				.sound(SoundType.LADDER).noOcclusion().lightLevel(s -> 7).pushReaction(PushReaction.DESTROY)) {});
		LURK = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Ascend.id("lurk"),
				net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(LurkBlockEntity::new, SPORE_POD, CRAWLER_NEST).build());
	}

	/** The brick an emergency landing pad is built from: the local biome's own bricks. */
	public static net.minecraft.world.level.block.state.BlockState padBlock(ServerLevel level, BlockPos at) {
		String biome = Abyss.base(level.getBiome(at).unwrapKey().map(k -> k.location().getPath()).orElse(""));
		Block b = switch (biome) {
			case "crystal_expanse" -> AbyssBlocks.PRISM_BRICKS;
			case "aurora_tundra" -> AbyssBlocks.RIME_BRICKS;
			case "neon_fungal_forest", "neon_caverns" -> AbyssBlocks.MYCELITE_BRICKS;
			case "void_scar" -> AbyssBlocks.VOID_BRICKS;
			case "demon_wastes" -> DomainBlocks.CRIMSON_BRICKS;
			case "frozen_kingdom" -> DomainBlocks.GLACIER_BRICKS;
			case "celestial_highlands" -> DomainBlocks.STARLIT_BRICKS;
			default -> Abyss.isAbyss(level) ? AbyssBlocks.VOID_BRICKS : DomainBlocks.RUINSTONE;
		};
		return b.defaultBlockState();
	}

	/** Take away every Ember Seal and Guardian Seal inside a box (a beaten gauntlet or a slain guardian). */
	public static int breakSeals(ServerLevel level, net.minecraft.world.level.levelgen.structure.BoundingBox box) {
		int n = 0;
		for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			if (level.getBlockState(p).is(EMBER_SEAL) || level.getBlockState(p).is(VAULT_SEAL)) {
				level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
				level.sendParticles(ParticleTypes.LAVA, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0);
				n++;
			}
		}
		return n;
	}
}
