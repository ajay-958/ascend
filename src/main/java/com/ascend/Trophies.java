package com.ascend;

import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Boss trophies: beat a hidden Abyss boss or a Monarch and you get its trophy, a pedestal with a small,
 * slowly animated statue of the boss on top (drawn by client/TrophyRenderer). Place it at home to show off.
 */
public final class Trophies {
	private Trophies() {}

	public enum Kind {
		CRYSTAL_COLOSSUS("Crystal Colossus", 0xFFB07CFF), AURORA_WRAITH("Aurora Wraith", 0xFF5CF0C8),
		NEON_STALKER("Neon Stalker", 0xFFFF4FD8), VOID_KNIGHT("Void Knight", 0xFF8A5CFF),
		AZGAROTH("Azgaroth, Monarch of Flames", 0xFFFF5A3C), SYLVARA("Sylvara, Monarch of Frost", 0xFF8FD8FF),
		AURELION("Aurelion, Monarch of Light", 0xFFFFD27A),
		// 2.15: the Abyss lair bosses (appended so saved trophies keep their kind)
		PRISMARA("Prismara, the Shard Titan", 0xFFFF96E6), AURORAX("Aurorax, the Frost Stag King", 0xFF6EFFC8),
		VORR("Mycelord Vorr", 0xFF40F0FF), NYXERIS("Nyxeris, the Rift Herald", 0xFFB060FF), LUMARA("Lumara, the Cavern Empress", 0xFFFF40C8),
		// 2.18: the Domain structure guardians
		INFERNAL_CHAMPION("The Infernal Champion", 0xFFFF5A1E), FROZEN_REGENT("The Frozen Regent", 0xFFA8D8FF), STAR_ORACLE("The Star Oracle", 0xFFFFD27A),
		// 2.24: the Nether/End bosses and the Ender Dragon
		DEMON_KING("The Demon King", 0xFFB070FF), SHADOW_ECHO("The Shadow Echo", 0xFF7A5CFF), ENDER_DRAGON("The Ender Dragon", 0xFFC060FF);

		public final String title;
		public final int color;

		Kind(String title, int color) {
			this.title = title;
			this.color = color;
		}

		public String id() {
			return "trophy_" + name().toLowerCase();
		}
	}

	public static final List<TrophyBlock> BLOCKS = new ArrayList<>();
	public static final List<Item> ITEMS = new ArrayList<>();
	public static BlockEntityType<TrophyBlockEntity> BLOCK_ENTITY;

	public static class TrophyBlock extends HorizontalDirectionalBlock implements net.minecraft.world.level.block.EntityBlock {
		private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);
		public final Kind kind;
		private final MapCodec<TrophyBlock> codec;

		public TrophyBlock(BlockBehaviour.Properties p, Kind kind) {
			super(p);
			this.kind = kind;
			this.codec = simpleCodec(props -> new TrophyBlock(props, kind));
			registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
		}

		@Override
		protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
			return codec;
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(FACING);
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext ctx) {
			return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
			return SHAPE;
		}

		@Override
		protected RenderShape getRenderShape(BlockState state) {
			return RenderShape.MODEL; // the pedestal; the statue is drawn by the block entity renderer
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return new TrophyBlockEntity(pos, state);
		}
	}

	public static class TrophyBlockEntity extends BlockEntity {
		public TrophyBlockEntity(BlockPos pos, BlockState state) {
			super(BLOCK_ENTITY, pos, state);
		}
	}

	private static class TrophyItem extends BlockItem {
		private final Kind kind;

		TrophyItem(Block block, Kind kind) {
			super(block, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant());
			this.kind = kind;
		}

		@Override
		public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
			lines.add(Component.literal("Trophy: " + kind.title + " defeated").withStyle(s -> s.withColor(kind.color & 0xFFFFFF)));
			lines.add(Component.literal("Place it to show off a small, living statue.").withStyle(ChatFormatting.GRAY));
		}
	}

	public static void register() {
		for (Kind k : Kind.values()) {
			TrophyBlock block = Registry.register(BuiltInRegistries.BLOCK, Ascend.id(k.id()), new TrophyBlock(BlockBehaviour.Properties.of()
					.mapColor(MapColor.GOLD).strength(2f, 6f).noOcclusion().lightLevel(s -> 6), k));
			BLOCKS.add(block);
			ITEMS.add(Registry.register(BuiltInRegistries.ITEM, Ascend.id(k.id()), new TrophyItem(block, k)));
		}
		BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Ascend.id("trophy"),
				net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(TrophyBlockEntity::new, BLOCKS.toArray(new Block[0])).build());
	}

	public static Item item(Kind k) {
		return ITEMS.get(k.ordinal());
	}

	/** Give each player who took part in the fight the boss's trophy. */
	public static void award(ServerPlayer p, Kind k) {
		ItemStack stack = new ItemStack(item(k));
		if (!p.getInventory().add(stack)) p.drop(stack, false);
		Fx.system(p, "[Trophy] " + k.title, "A trophy for your home. Place it to show off.", k.color);
	}
}
