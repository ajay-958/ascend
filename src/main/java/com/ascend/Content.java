package com.ascend;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.List;
import java.util.function.BiConsumer;

/** New blocks and items: Abyssal Ore and the rare materials found only in The Abyss. */
public final class Content {
	private Content() {}

	/** An item that does something when you right-click with it (on the server). */
	public static class UsableItem extends Item {
		private final BiConsumer<ServerPlayer, ItemStack> action;
		private final String tooltip;
		private final boolean consumed;

		public UsableItem(Properties properties, String tooltip, boolean consumed, BiConsumer<ServerPlayer, ItemStack> action) {
			super(properties);
			this.action = action;
			this.tooltip = tooltip;
			this.consumed = consumed;
		}

		@Override
		public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			if (!level.isClientSide() && player instanceof ServerPlayer sp) {
				action.accept(sp, stack);
				if (consumed && !sp.getAbilities().instabuild) stack.shrink(1);
				sp.getCooldowns().addCooldown(this, consumed ? 10 : 100);
			}
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
		}

		@Override
		public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
			wrap(lines, tooltip, ChatFormatting.GRAY);
		}
	}

	// ---------------------------------------------------------------- 2.40 tooltips: short lines, details on Shift

	/** Set by the client: whether Shift is held (the common code can't see the keyboard). */
	public static java.util.function.BooleanSupplier SHIFT = () -> false;
	public static final int WRAP = 34;

	/** Adds text as several short lines instead of one line across the screen. */
	public static void wrap(List<Component> lines, String text, ChatFormatting... style) {
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			if (line.length() > 0 && line.length() + 1 + word.length() > WRAP) {
				lines.add(Component.literal(line.toString()).withStyle(style));
				line.setLength(0);
			}
			if (line.length() > 0) line.append(' ');
			line.append(word);
		}
		if (line.length() > 0) lines.add(Component.literal(line.toString()).withStyle(style));
	}

	/** A sentence that says what an item is for (shown always); the rest says where it drops (shown on Shift). */
	private static boolean isUse(String sentence) {
		String l = sentence.toLowerCase(java.util.Locale.ROOT);
		return l.contains("gear") || l.contains("needed") || l.contains("used ") || l.contains("use it") || l.contains("craft")
				|| l.contains("right-click") || l.contains("forge") || l.contains("weapon") || l.contains("trade");
	}

	/** Material tooltip: what it's for, then "where to find" behind Shift. */
	public static void materialTooltip(List<Component> lines, String text) {
		StringBuilder use = new StringBuilder(), src = new StringBuilder();
		for (String sentence : text.split("(?<=\\.)\\s+")) {
			boolean u = isUse(sentence);
			StringBuilder b = u ? use : src;
			if (b.length() > 0) b.append(' ');
			String l = sentence.toLowerCase(java.util.Locale.ROOT);
			if (u && !(l.contains("needed") || l.contains("used") || l.contains("right-click") || l.contains("craft") || l.contains("trade") || l.contains("use ")))
				b.append("Used for ");   // "Monarch gear." -> "Used for Monarch gear."
			b.append(sentence);
		}
		wrap(lines, use.length() > 0 ? use.toString() : "Crafting material.", ChatFormatting.GRAY);
		if (src.length() == 0) return;
		if (SHIFT.getAsBoolean()) {
			lines.add(Component.literal("Where to find:").withStyle(ChatFormatting.GOLD));
			wrap(lines, src.toString(), ChatFormatting.GRAY);
		} else lines.add(Component.literal("Hold Shift: where to find").withStyle(ChatFormatting.DARK_GRAY));
	}

	/** A plain material with a tooltip. */
	public static class Material extends Item {
		private final String tooltip;

		public Material(Properties properties, String tooltip) {
			super(properties);
			this.tooltip = tooltip;
		}

		@Override
		public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
			materialTooltip(lines, tooltip);
		}
	}

	/** Seal Stone: found rarely on the surface of The Abyss. Touch it to wake a hidden boss. */
	public static class SealStone extends Block {
		public SealStone(Properties p) {
			super(p);
		}

		@Override
		protected net.minecraft.world.InteractionResult useWithoutItem(net.minecraft.world.level.block.state.BlockState state, Level level,
																		net.minecraft.core.BlockPos pos, Player player, net.minecraft.world.phys.BlockHitResult hit) {
			if (!level.isClientSide() && level instanceof net.minecraft.server.level.ServerLevel sl && player instanceof ServerPlayer sp)
				HiddenBosses.awaken(sl, pos, sp);
			return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide());
		}
	}

	public static Block ABYSSAL_ORE, SEAL_STONE;
	public static Item SEAL_STONE_ITEM;
	public static Item ABYSSAL_ORE_ITEM, ABYSS_SHARD, MONSTER_CORE, MANA_CRYSTAL, AWAKENING_ESSENCE, ABYSS_KEY, DUNGEON_KEY;
	// 2.21: the Overworld's Mana Ore, its shards, and the Gate Compass
	public static Block MANA_ORE, DEEPSLATE_MANA_ORE, GATE_SCAR_STONE;
	public static Item MANA_SHARD, GATE_COMPASS, CALAMITY_KEY;
	public static Item DEMON_CROWN_SHARD, SOVEREIGN_ECHO; // 2.23 boss items
	public static Item DRAGON_HEARTSCALE; // 2.24
	public static Item DEMON_HORN, FROST_HEART, CELESTIAL_FEATHER, MONARCH_SIGIL, MONARCH_KEY;

	private static <T extends Item> T item(String name, T item) {
		return Registry.register(BuiltInRegistries.ITEM, Ascend.id(name), item);
	}

	public static void register() {
		ABYSSAL_ORE = Registry.register(BuiltInRegistries.BLOCK, Ascend.id("abyssal_ore"), new Block(BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_PURPLE).strength(4.5f, 6f).requiresCorrectToolForDrops()
				.sound(SoundType.DEEPSLATE).lightLevel(state -> 5)));
		ABYSSAL_ORE_ITEM = item("abyssal_ore", new BlockItem(ABYSSAL_ORE, new Item.Properties()));
		SEAL_STONE = Registry.register(BuiltInRegistries.BLOCK, Ascend.id("seal_stone"), new SealStone(BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_CYAN).strength(-1f, 3600000f).noLootTable().sound(SoundType.AMETHYST).lightLevel(state -> 13)));
		SEAL_STONE_ITEM = item("seal_stone", new BlockItem(SEAL_STONE, new Item.Properties().rarity(Rarity.EPIC)));

		ABYSS_SHARD = item("abyss_shard", new Material(new Item.Properties().rarity(Rarity.UNCOMMON),
				"Forge material. Mined from Abyssal Ore deep in The Abyss."));

		MONSTER_CORE = item("monster_core", new UsableItem(new Item.Properties().rarity(Rarity.UNCOMMON),
				"Forge material, or right-click to absorb its power (XP).", true, (p, stack) -> {
			int xp = 40 + Progress.data(p).level * 4;
			Fx.sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, 0.8f);
			Fx.bar(p, "Absorbed a Monster Core: +" + xp + " XP", Fx.GOLD);
			Progress.giveXp(p, xp);
		}));

		MANA_ORE = Registry.register(BuiltInRegistries.BLOCK, Ascend.id("mana_ore"), new net.minecraft.world.level.block.DropExperienceBlock(
				net.minecraft.util.valueproviders.UniformInt.of(2, 5), BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3f, 3f)
				.requiresCorrectToolForDrops().sound(SoundType.STONE).lightLevel(state -> 4)));
		DEEPSLATE_MANA_ORE = Registry.register(BuiltInRegistries.BLOCK, Ascend.id("deepslate_mana_ore"), new net.minecraft.world.level.block.DropExperienceBlock(
				net.minecraft.util.valueproviders.UniformInt.of(3, 6), BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(4.5f, 3f)
				.requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE).lightLevel(state -> 4)));
		item("mana_ore", new BlockItem(MANA_ORE, new Item.Properties()));
		// the charred, mana-cracked rock a closed Gate leaves behind; it still leaks a little mana
		GATE_SCAR_STONE = Registry.register(BuiltInRegistries.BLOCK, Ascend.id("gate_scar_stone"), new Block(BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_BLACK).strength(2.5f, 6f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE).lightLevel(state -> 3)) {
			@Override
			public void animateTick(net.minecraft.world.level.block.state.BlockState state, Level level, net.minecraft.core.BlockPos pos, net.minecraft.util.RandomSource r) {
				if (r.nextInt(12) == 0 && level.getBlockState(pos.above()).isAir())
					level.addParticle(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, pos.getX() + r.nextDouble(), pos.getY() + 1.05, pos.getZ() + r.nextDouble(), 0, 0.04, 0);
			}
		});
		item("gate_scar_stone", new BlockItem(GATE_SCAR_STONE, new Item.Properties()));
		item("deepslate_mana_ore", new BlockItem(DEEPSLATE_MANA_ORE, new Item.Properties()));
		MANA_SHARD = item("mana_shard", new UsableItem(new Item.Properties().rarity(Rarity.UNCOMMON),
				"Mana Ore and Gate Scars. Right-click: +20 MP. Crafts Mana Potions, Mana Crystals and the Gate Compass.", true, (p, stack) -> {
			PlayerData d = Progress.data(p);
			d.mana = Math.min(d.maxMana(), d.mana + 20);
			Fx.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.8f);
			Progress.sync(p);
		}));
		GATE_COMPASS = item("gate_compass", new UsableItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON),
				"While held, an arrow on screen points to the nearest open Gate. Right-click for its rank and distance.", false, (p, stack) -> {
			if (p.level() != p.server.overworld() && p.level().dimension() != Level.NETHER) {
				Fx.bar(p, "The compass spins: there are no Gates in this world.", Fx.BLUE);
				return;
			}
			var info = Gates.nearestInfo(p);
			if (info == null) {
				Fx.bar(p, "No Gates are open right now.", Fx.BLUE);
				return;
			}
			int rank = Math.min(5, info.getInt("rank"));
			Fx.bar(p, Formulas.gateName(rank, info.getInt("tier")) + (info.getBoolean("infernal") ? " Infernal" : info.getBoolean("red") ? " Red" : "") + " Gate: " + info.getInt("dist") + "m "
					+ info.getString("dir") + " (" + info.getInt("x") + ", " + info.getInt("z") + ")", Formulas.gateColor(rank, info.getBoolean("red")));
		}));

		MANA_CRYSTAL = item("mana_crystal", new UsableItem(new Item.Properties().rarity(Rarity.RARE),
				"Right-click to fully restore your mana.", true, (p, stack) -> {
			PlayerData d = Progress.data(p);
			d.mana = d.maxMana();
			Fx.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.5f);
			Fx.bar(p, "Mana fully restored", Fx.BLUE);
			Progress.sync(p);
		}));

		AWAKENING_ESSENCE = item("awakening_essence", new UsableItem(new Item.Properties().rarity(Rarity.EPIC),
				"Extremely rare. Right-click for +1 stat point, or use it at the Forge.", true, (p, stack) -> {
			Progress.data(p).points++;
			Fx.sound(p, SoundEvents.TOTEM_USE, 0.6f, 1.4f);
			Fx.system(p, "[System]", "The Essence of Awakening grants you 1 stat point.", Fx.GOLD);
			Progress.sync(p);
		}));

		ABYSS_KEY = item("abyss_key", new UsableItem(new Item.Properties().rarity(Rarity.RARE).stacksTo(1).fireResistant(),
				"Right-click: opens an Abyss Gate nearby (or a way back). Walk into it carrying the key. Requires Lv " + Abyss.MIN_LEVEL + ".", false, Abyss::useKey));

		DUNGEON_KEY = item("dungeon_key", new UsableItem(new Item.Properties().rarity(Rarity.RARE).stacksTo(16),
				"Right-click in the Overworld to open a Gate of your rank right in front of you.", true, Gates::useDungeonKey));

		// Monarchs' Domain materials
		DEMON_CROWN_SHARD = item("demon_crown_shard", new UsableItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant().stacksTo(16),
				"A shard of the Demon King's crown, still crackling. Right-click: +3 stat points, or forge the Demon King's Crown with it.", true, (p, stack) -> {
			PlayerData d = Progress.data(p);
			d.points += 3;
			Fx.sound(p, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8f, 1.4f);
			Fx.system(p, "[Demon Crown Shard]", "The Demon King's power flows into you: +3 stat points.", 0xFFB070FF);
			Progress.sync(p);
		}));
		SOVEREIGN_ECHO = item("sovereign_echo", new UsableItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant().stacksTo(16),
				"What remains of an ancient Shadow Sovereign. Right-click: +3 stat points (Shadow Sovereigns: +2 shadow soldiers, up to 3), or forge the Sovereign's Signet.", true, (p, stack) -> {
			PlayerData d = Progress.data(p);
			d.points += 3;
			boolean sovereign = d.job() == Job.SHADOW && d.echoesAbsorbed < 3;
			if (sovereign) d.echoesAbsorbed++;
			Fx.sound(p, SoundEvents.WITHER_AMBIENT, 0.8f, 0.6f);
			Fx.system(p, "[Sovereign's Echo]", "+3 stat points." + (sovereign ? " Your shadow army can hold 2 more soldiers." : ""), 0xFF7A5CFF);
			Progress.sync(p);
		}));
		DRAGON_HEARTSCALE = item("dragon_heartscale", new UsableItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant().stacksTo(16),
				"A scale from over the Ender Dragon's heart. Right-click: +3 stat points, or forge the Dragonheart Amulet.", true, (p, stack) -> {
			Progress.data(p).points += 3;
			Fx.sound(p, SoundEvents.ENDER_DRAGON_GROWL, 0.5f, 1.4f);
			Fx.system(p, "[Dragon Heartscale]", "The dragon's power flows into you: +3 stat points.", 0xFFC060FF);
			Progress.sync(p);
		}));
		DEMON_HORN = item("demon_horn", new Material(new Item.Properties().rarity(Rarity.RARE).fireResistant(),
				"Monarch-tier Forge material. Dropped by monsters of the Demon Wastes."));
		FROST_HEART = item("frost_heart", new Material(new Item.Properties().rarity(Rarity.RARE),
				"Monarch-tier Forge material. Dropped by monsters of the Frozen Kingdom."));
		CELESTIAL_FEATHER = item("celestial_feather", new Material(new Item.Properties().rarity(Rarity.RARE),
				"Monarch-tier Forge material. Dropped by monsters of the Celestial Highlands."));
		MONARCH_SIGIL = item("monarch_sigil", new Material(new Item.Properties().rarity(Rarity.EPIC).fireResistant(),
				"Proof of defeating a Monarch. The key to Monarch-tier gear at the Forge."));
		MONARCH_KEY = item("monarch_key", new UsableItem(new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant(),
				"Right-click: opens a Monarch Gate nearby (or a way back). Walk into it carrying the key. Requires Lv " + Monarchs.MIN_LEVEL + ".", false, Monarchs::useKey));

		CALAMITY_KEY = item("calamity_key", new UsableItem(new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant(), // 2.35
				"Right-click: opens a Calamity Gate to the Rift Throne (or takes you home from it). Finish the Final Quest first.", false, FinalQuest::useKey));

		Gear.register();
		Drops.register();
		Trophies.register();
		AbyssBlocks.register();
		DomainBlocks.register();
		Landmarks.register();
		StructureBlocks.register();
		OverworldBlocks.register();
		Chests.register();
		GateBlocks.register();
		PropBlocks.register(); // 2.30

		// our own creative tab: "Ascend"
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Ascend.id("items"), FabricItemGroup.builder()
				.title(Component.literal("Ascend"))
				.icon(() -> new ItemStack(ABYSS_KEY))
				.displayItems((params, output) -> {
					output.accept(new ItemStack(ABYSSAL_ORE_ITEM));
					output.accept(new ItemStack(SEAL_STONE_ITEM));
					output.accept(new ItemStack(ABYSS_SHARD));
					output.accept(new ItemStack(MONSTER_CORE));
					output.accept(new ItemStack(MANA_CRYSTAL));
					output.accept(new ItemStack(MANA_SHARD));
					output.accept(new ItemStack(GATE_COMPASS));
					output.accept(new ItemStack(MANA_ORE));
					output.accept(new ItemStack(DEEPSLATE_MANA_ORE));
					output.accept(new ItemStack(GATE_SCAR_STONE));
					output.accept(new ItemStack(AWAKENING_ESSENCE));
					output.accept(new ItemStack(ABYSS_KEY));
					output.accept(new ItemStack(DUNGEON_KEY));
					output.accept(new ItemStack(DEMON_HORN));
					output.accept(new ItemStack(FROST_HEART));
					output.accept(new ItemStack(CELESTIAL_FEATHER));
					output.accept(new ItemStack(MONARCH_SIGIL));
					output.accept(new ItemStack(MONARCH_KEY));
					output.accept(new ItemStack(CALAMITY_KEY));
					for (Item it : Gear.all()) output.accept(new ItemStack(it));
					for (Item it : Drops.ALL) output.accept(new ItemStack(it));
					for (Item it : Trophies.ITEMS) output.accept(new ItemStack(it));
					for (Item it : AbyssBlocks.ITEMS) output.accept(new ItemStack(it));
					for (Item it : DomainBlocks.ITEMS) output.accept(new ItemStack(it));
					for (Item it : StructureBlocks.ITEMS) output.accept(new ItemStack(it));
					for (Item it : OverworldBlocks.ITEMS) output.accept(new ItemStack(it));
					for (Item it : Chests.ITEMS) output.accept(new ItemStack(it));
					for (Item it : GateBlocks.ITEMS) output.accept(new ItemStack(it));
					for (Item it : PropBlocks.ITEMS) output.accept(new ItemStack(it));
				})
				.build());
	}
}
