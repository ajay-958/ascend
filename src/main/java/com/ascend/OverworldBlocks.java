package com.ascend;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.22 Overworld blocks: the System Monolith of the shrines, and the Double Dungeon's temple stone, its prayer
 * tiles, the God statue's eyes, the seals that close the doors and the Commandment tablet.
 */
public final class OverworldBlocks {
	private OverworldBlocks() {}

	public static Block SYSTEM_MONOLITH, TEMPLE_BRICKS, TEMPLE_TILES, TEMPLE_PILLAR, TEMPLE_MARBLE, PRAYER_TILE, TEMPLE_EYE, TEMPLE_SEAL, COMMANDMENT_TABLET;
	public static final List<Item> ITEMS = new ArrayList<>();
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	/** The glowing obelisk of a System shrine: right-click it once for a blessing. */
	public static class Monolith extends Block {
		Monolith(Properties p) {
			super(p);
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (!level.isClientSide() && player instanceof ServerPlayer sp) OverworldSites.useShrine(sp, pos);
			return InteractionResult.sidedSuccess(level.isClientSide());
		}

		@Override
		public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
			for (int i = 0; i < 2; i++)
				level.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5 + (r.nextDouble() - 0.5) * 2, pos.getY() + r.nextDouble() * 2, pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * 2,
						(r.nextDouble() - 0.5) * 0.4, 0.3, (r.nextDouble() - 0.5) * 0.4);
			if (r.nextInt(4) == 0) level.addParticle(ParticleTypes.END_ROD, pos.getX() + r.nextDouble(), pos.getY() + 1.1, pos.getZ() + r.nextDouble(), 0, 0.03, 0);
		}
	}

	/** The God statue's eye: dark until the temple wakes, then burning red (LIT). */
	public static class Eye extends Block {
		Eye(Properties p) {
			super(p);
			registerDefaultState(stateDefinition.any().setValue(LIT, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(LIT);
		}
	}

	/** The stone tablet in the middle of the Double Dungeon: read the Commandments. */
	public static class Tablet extends Block {
		Tablet(Properties p) {
			super(p);
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (!level.isClientSide() && player instanceof ServerPlayer sp) DoubleDungeon.readTablet(sp);
			return InteractionResult.sidedSuccess(level.isClientSide());
		}
	}

	private static BlockBehaviour.Properties stone(MapColor color, float strength) {
		return BlockBehaviour.Properties.of().mapColor(color).strength(strength, 1200f).requiresCorrectToolForDrops().sound(SoundType.STONE);
	}

	private static BlockBehaviour.Properties unbreakable(MapColor color) {
		return BlockBehaviour.Properties.of().mapColor(color).strength(-1f, 3600000f).noLootTable().pushReaction(PushReaction.BLOCK).sound(SoundType.STONE);
	}

	private static Block reg(String id, Block block) {
		Registry.register(BuiltInRegistries.BLOCK, Ascend.id(id), block);
		ITEMS.add(Registry.register(BuiltInRegistries.ITEM, Ascend.id(id), new BlockItem(block, new Item.Properties())));
		return block;
	}

	public static void register() {
		SYSTEM_MONOLITH = reg("system_monolith", new Monolith(unbreakable(MapColor.COLOR_BLUE).lightLevel(s -> 12)));
		TEMPLE_BRICKS = reg("temple_bricks", new Block(stone(MapColor.SAND, 30f)));
		TEMPLE_TILES = reg("temple_tiles", new Block(stone(MapColor.SAND, 30f)));
		TEMPLE_PILLAR = reg("temple_pillar", new Block(stone(MapColor.SAND, 30f)));
		TEMPLE_MARBLE = reg("temple_marble", new Block(stone(MapColor.QUARTZ, 30f)));
		PRAYER_TILE = reg("prayer_tile", new Block(unbreakable(MapColor.GOLD).lightLevel(s -> 4)));
		TEMPLE_EYE = reg("temple_eye", new Eye(unbreakable(MapColor.COLOR_RED).lightLevel(s -> s.getValue(LIT) ? 15 : 2)));
		TEMPLE_SEAL = reg("temple_seal", new Block(unbreakable(MapColor.GOLD).lightLevel(s -> 9)));
		COMMANDMENT_TABLET = reg("commandment_tablet", new Tablet(unbreakable(MapColor.STONE).lightLevel(s -> 5)));
	}
}
