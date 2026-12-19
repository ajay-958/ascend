package com.ascend;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ascend's own equipment: class weapons (5 tiers per class), five armor sets with set bonuses,
 * accessories (one ring + one amulet slot) and consumables.
 * <p>The gear ladder (2.18) follows the monsters you have to beat for it, across both dimensions:
 * <ol>
 *   <li><b>Hunter</b> - Gate monsters (E to B rank).</li>
 *   <li><b>Riftborn</b> - the ordinary monsters and creatures of The Abyss.</li>
 *   <li><b>Abyssal</b> - the Abyss predators and giants, A/S Gates, and Prismatic Cores from the Seal guardians.</li>
 *   <li><b>Lairforged</b> - trophies of the five Abyss lair bosses.</li>
 *   <li><b>Monarch</b> - the Monarchs' Domain: its monsters, the three structure guardians and the Monarchs' Sigils.</li>
 * </ol>
 */
public final class Gear {
	private Gear() {}

	public static final int HUNTER = 1, RIFTBORN = 2, ABYSSAL = 3, LAIRFORGED = 4, MONARCH = 5;
	public static final String[] TIER_NAME = {"", "Hunter", "Riftborn", "Abyssal", "Lairforged", "Monarch"};
	public static final String[] SET_PREFIX = {"", "hunter", "riftborn", "abyssal", "lairforged", "monarch"};
	public static final int[] TIER_COLOR = {0, 0xFF8FD0FF, 0xFF6EE0B0, 0xFFB07CFF, 0xFFFF6E8A, 0xFFFFD27A};
	private static final float[] WEAPON_BONUS = {0f, 0.15f, 0.22f, 0.3f, 0.4f, 0.5f};

	static Rarity rarity(int tier) {
		return tier >= LAIRFORGED ? Rarity.EPIC : tier == ABYSSAL ? Rarity.RARE : Rarity.UNCOMMON;
	}

	// ================================================================ class weapons

	/** Stat bonus a class weapon gives its own class (STR, AGI, VIT, INT, SENSE), by tier. */
	public static int[] classStats(Job job, int tier) {
		int big = new int[]{0, 4, 6, 8, 11, 14}[tier], small = new int[]{0, 2, 3, 5, 6, 8}[tier];
		return switch (job) {
			case BLADE -> new int[]{big, small, 0, 0, 0};
			case MAGE -> new int[]{0, 0, 0, big, small};
			case ASSASSIN -> new int[]{0, big, 0, 0, small};
			case SHADOW -> new int[]{small, 0, 0, big, 0};
			default -> new int[5];
		};
	}

	/** 2.21: the Association Appraiser's verdict on a piece of Ascend gear (null = not gear). */
	public static String appraise(net.minecraft.world.item.ItemStack s) {
		var item = s.getItem();
		if (item instanceof ClassWeapon w)
			return "A " + TIER_NAME[w.tier] + "-grade weapon for a " + w.job.displayName + ": +" + Math.round(WEAPON_BONUS[w.tier] * 100)
					+ "% skill damage while you're one. " + (w.tier >= MONARCH ? "I've only seen a handful like this. Don't ever sell it." : w.tier >= ABYSSAL ? "Fine work. Abyss-forged." : "Solid, honest gear.");
		if (item instanceof SetArmor a)
			return TIER_NAME[a.set] + "-grade armour. Wear the full set for its set bonus. " + (a.set >= LAIRFORGED ? "Lair materials... you've been somewhere dangerous." : "Well made.");
		if (item instanceof RelicWeapon r) return "A relic. Its owner was no ordinary monster. Priceless, frankly.";
		if (item instanceof Accessory) return "An enchanted accessory. Its stats apply while you wear it in the ring or amulet slot.";
		return null;
	}

	public static class ClassWeapon extends SwordItem {
		public final Job job;
		public final int tier;
		private final String lore;

		public ClassWeapon(Job job, int tier, Tier base, int damage, float speed, String lore) {
			super(base, new Item.Properties().attributes(SwordItem.createAttributes(base, damage, speed))
					.rarity(rarity(tier)).fireResistant());
			this.job = job;
			this.tier = tier;
			this.lore = lore;
		}

		@Override
		public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
			lines.add(Component.literal(TIER_NAME[tier] + " tier " + job.displayName + " weapon").withStyle(s -> s.withColor(TIER_COLOR[tier] & 0xFFFFFF)));
			lines.add(Component.literal("When used by a " + job.displayName + ":").withStyle(ChatFormatting.GOLD));
			lines.add(Component.literal(" +" + Math.round(WEAPON_BONUS[tier] * 100) + "% skill damage").withStyle(ChatFormatting.GREEN));
			String[] names = {"Strength", "Agility", "Vitality", "Intelligence", "Sense"};
			int[] st = classStats(job, tier);
			for (int i = 0; i < 5; i++) if (st[i] > 0) lines.add(Component.literal(" +" + st[i] + " " + names[i]).withStyle(ChatFormatting.GREEN));
			lines.add(Component.literal("Other classes only get the base damage.").withStyle(ChatFormatting.DARK_GRAY));
			Content.wrap(lines, lore, ChatFormatting.GRAY, ChatFormatting.ITALIC);
		}
	}

	public static final Map<String, ClassWeapon> WEAPONS = new LinkedHashMap<>();

	// ================================================================ Abyss biome weapons (any class)

	public enum Relic { PRISM, FROST, SPORE, VOID, NEON }

	/** A weapon forged from one Abyss biome's drops. Any class can use it; its power is the on-hit effect. */
	public static class RelicWeapon extends SwordItem {
		public final Relic kind;
		private final String effect, lore;

		public RelicWeapon(Relic kind, Tier base, int damage, float speed, String effect, String lore) {
			super(base, new Item.Properties().attributes(SwordItem.createAttributes(base, damage, speed)).rarity(Rarity.RARE).fireResistant());
			this.kind = kind;
			this.effect = effect;
			this.lore = lore;
		}

		@Override
		public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
			lines.add(Component.literal("Abyss relic weapon (any class)").withStyle(s -> s.withColor(TIER_COLOR[ABYSSAL] & 0xFFFFFF)));
			Content.wrap(lines, effect, ChatFormatting.GREEN);
			Content.wrap(lines, lore, ChatFormatting.GRAY, ChatFormatting.ITALIC);
		}

		@Override
		public boolean hurtEnemy(ItemStack stack, net.minecraft.world.entity.LivingEntity target, net.minecraft.world.entity.LivingEntity attacker) {
			if (attacker.level() instanceof net.minecraft.server.level.ServerLevel level) Relics.onHit(level, kind, target, attacker);
			return super.hurtEnemy(stack, target, attacker);
		}
	}

	public static final Map<Relic, RelicWeapon> RELICS = new EnumMap<>(Relic.class);
	public static Item CRYSTAL_SHARD, AURORA_FROST, GLOWSPORE, VOID_FRAGMENT, NEON_GLAND;

	// ================================================================ armor sets

	public static Holder<ArmorMaterial> HUNTER_MAT, RIFTBORN_MAT, ABYSSAL_MAT, LAIRFORGED_MAT, MONARCH_MAT;

	public static class SetArmor extends ArmorItem {
		public final int set;

		public SetArmor(Holder<ArmorMaterial> material, Type type, int set, int durability) {
			super(material, type, new Item.Properties().durability(type.getDurability(durability))
					.rarity(rarity(set)).fireResistant());
			this.set = set;
		}

		@Override
		public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
			lines.add(Component.literal(TIER_NAME[set] + " set (4 pieces):").withStyle(s -> s.withColor(TIER_COLOR[set] & 0xFFFFFF)));
			Content.wrap(lines, setBonusText(set), ChatFormatting.GREEN);
		}
	}

	public static String setBonusText(int set) {
		return switch (set) {
			case HUNTER -> "Speed I, +10% XP from kills";
			case RIFTBORN -> "Night Vision, Haste I, +15% XP in The Abyss";
			case ABYSSAL -> "Night Vision, Resistance I, +25% XP in The Abyss";
			case LAIRFORGED -> "Resistance I, Strength I, +10% skill damage";
			case MONARCH -> "Strength I, Regeneration I, Fire Resistance, +20% skill damage";
			default -> "";
		};
	}

	public static final List<Item> ARMOR = new ArrayList<>();

	// ================================================================ accessories

	public enum Slot { RING, AMULET }

	public static class Accessory extends Item {
		public final Slot slot;
		public final int[] bonus; // STR, AGI, VIT, INT, SENSE
		private final String extra;

		public Accessory(Slot slot, int[] bonus, String extra, Rarity rarity) {
			super(new Item.Properties().stacksTo(1).rarity(rarity).fireResistant());
			this.slot = slot;
			this.bonus = bonus;
			this.extra = extra;
		}

		@Override
		public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			if (!level.isClientSide() && player instanceof ServerPlayer sp) equip(sp, stack);
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
		}

		@Override
		public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
			lines.add(Component.literal(slot == Slot.RING ? "Ring" : "Amulet").withStyle(ChatFormatting.GOLD));
			String[] names = {"Strength", "Agility", "Vitality", "Intelligence", "Sense"};
			for (int i = 0; i < 5; i++) if (bonus[i] > 0) lines.add(Component.literal("+" + bonus[i] + " " + names[i]).withStyle(ChatFormatting.GREEN));
			if (!extra.isEmpty()) Content.wrap(lines, extra, ChatFormatting.GREEN);
			Content.wrap(lines, "Right-click to wear it. Take it off in Status (V).", ChatFormatting.GRAY);
		}
	}

	public static final Map<String, Accessory> ACCESSORIES = new LinkedHashMap<>();

	public static Accessory accessory(String id) {
		return id == null || id.isEmpty() ? null : ACCESSORIES.get(id);
	}

	/** Stat bonus from the worn ring + amulet. */
	public static int accessoryBonus(PlayerData d, int stat) {
		int b = 0;
		Accessory r = accessory(d.ring), a = accessory(d.amulet);
		if (r != null) b += r.bonus[stat];
		if (a != null) b += a.bonus[stat];
		return b;
	}

	static void equip(ServerPlayer p, ItemStack stack) {
		if (!(stack.getItem() instanceof Accessory acc)) return;
		PlayerData d = Progress.data(p);
		String id = BuiltInRegistries.ITEM.getKey(acc).getPath();
		String old = acc.slot == Slot.RING ? d.ring : d.amulet;
		if (acc.slot == Slot.RING) d.ring = id;
		else d.amulet = id;
		stack.shrink(1);
		if (!old.isEmpty()) giveBack(p, old);
		Progress.applyStats(p);
		Fx.sound(p, SoundEvents.ARMOR_EQUIP_GOLD.value(), 1f, 1.3f);
		Fx.bar(p, "Equipped " + new ItemStack(acc).getHoverName().getString(), Fx.GOLD);
		Progress.sync(p);
	}

	/** Take off the ring (slot 0) or amulet (slot 1). */
	public static void unequip(ServerPlayer p, int slot) {
		PlayerData d = Progress.data(p);
		String id = slot == 0 ? d.ring : d.amulet;
		if (id.isEmpty()) return;
		if (slot == 0) d.ring = "";
		else d.amulet = "";
		giveBack(p, id);
		Progress.applyStats(p);
		Progress.sync(p);
	}

	private static void giveBack(ServerPlayer p, String id) {
		Accessory acc = accessory(id);
		if (acc == null) return;
		ItemStack back = new ItemStack(acc);
		if (!p.getInventory().add(back)) p.drop(back, false);
	}

	// ================================================================ consumables

	public static Item MANA_POTION, GREATER_MANA_POTION, HEALING_ELIXIR, FURY_ELIXIR, XP_SCROLL, BURST_CRYSTAL, PRISMATIC_CORE;

	// ================================================================ boss trophy-materials (2.18)

	/** One per Abyss lair boss (AbyssLairs.Lair order): Lairforged gear is made from them. */
	public static final List<Item> LAIR_MATS = new ArrayList<>();
	/** One per Domain structure guardian: Monarch gear needs them. */
	public static Item CHAMPION_BRAND, REGENT_RIME, ORACLE_STARHEART;

	// ================================================================ registration

	private static <T extends Item> T item(String name, T item) {
		return Registry.register(BuiltInRegistries.ITEM, Ascend.id(name), item);
	}

	private static Holder<ArmorMaterial> material(String name, int[] def, int ench, Holder<net.minecraft.sounds.SoundEvent> sound,
												  float tough, float kb, java.util.function.Supplier<Ingredient> repair) {
		EnumMap<ArmorItem.Type, Integer> map = Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
			m.put(ArmorItem.Type.HELMET, def[0]);
			m.put(ArmorItem.Type.CHESTPLATE, def[1]);
			m.put(ArmorItem.Type.LEGGINGS, def[2]);
			m.put(ArmorItem.Type.BOOTS, def[3]);
			m.put(ArmorItem.Type.BODY, def[1]);
		});
		return Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, Ascend.id(name),
				new ArmorMaterial(map, ench, sound, repair, List.of(new ArmorMaterial.Layer(Ascend.id(name))), tough, kb));
	}

	private static void weapon(String id, Job job, int tier, Tier base, int dmg, float speed, String lore) {
		WEAPONS.put(id, item(id, new ClassWeapon(job, tier, base, dmg, speed, lore)));
	}

	private static void relic(String id, Relic kind, int dmg, float speed, String effect, String lore) {
		RELICS.put(kind, item(id, new RelicWeapon(kind, Tiers.DIAMOND, dmg, speed, effect, lore)));
	}

	private static void armorSet(String prefix, Holder<ArmorMaterial> mat, int set, int durability) {
		ARMOR.add(item(prefix + "_helmet", new SetArmor(mat, ArmorItem.Type.HELMET, set, durability)));
		ARMOR.add(item(prefix + "_chestplate", new SetArmor(mat, ArmorItem.Type.CHESTPLATE, set, durability)));
		ARMOR.add(item(prefix + "_leggings", new SetArmor(mat, ArmorItem.Type.LEGGINGS, set, durability)));
		ARMOR.add(item(prefix + "_boots", new SetArmor(mat, ArmorItem.Type.BOOTS, set, durability)));
	}

	private static void acc(String id, Slot slot, int[] bonus, String extra, Rarity r) {
		ACCESSORIES.put(id, item(id, new Accessory(slot, bonus, extra, r)));
	}

	public static void register() {
		// ---- weapons: Blade (swords), Mage (staves), Assassin (daggers), Shadow (scythes)
		weapon("hunter_blade", Job.BLADE, HUNTER, Tiers.IRON, 4, -2.4f, "Standard issue for Hunters who fight up close.");
		weapon("riftborn_saber", Job.BLADE, RIFTBORN, Tiers.IRON, 5, -2.3f, "Abyss shards set along an iron edge. It drinks the light.");
		weapon("abyssal_katana", Job.BLADE, ABYSSAL, Tiers.DIAMOND, 5, -2.2f, "Forged from crystal that hums in the dark.");
		weapon("titanshard_claymore", Job.BLADE, LAIRFORGED, Tiers.DIAMOND, 6, -2.3f, "Cut from the Shard Titan's own heart. It still rings when struck.");
		weapon("monarch_greatblade", Job.BLADE, MONARCH, Tiers.NETHERITE, 7, -2.4f, "It remembers every Monarch it has cut.");
		weapon("hunter_staff", Job.MAGE, HUNTER, Tiers.IRON, 1, -2.6f, "A simple focus for channelling mana.");
		weapon("riftborn_rod", Job.MAGE, RIFTBORN, Tiers.IRON, 2, -2.6f, "A glowspore lamp on a void-silk wrapped rod.");
		weapon("aurora_staff", Job.MAGE, ABYSSAL, Tiers.DIAMOND, 2, -2.6f, "The northern lights swirl inside its crystal.");
		weapon("herald_staff", Job.MAGE, LAIRFORGED, Tiers.DIAMOND, 3, -2.6f, "Nyxeris's plume, still pulling at the space around it.");
		weapon("starfall_scepter", Job.MAGE, MONARCH, Tiers.NETHERITE, 3, -2.6f, "Raise it, and the sky answers.");
		weapon("hunter_dagger", Job.ASSASSIN, HUNTER, Tiers.IRON, 2, -1.6f, "Light, quick, quiet.");
		weapon("riftborn_shiv", Job.ASSASSIN, RIFTBORN, Tiers.IRON, 3, -1.5f, "A sliver of neon gland glass. Barely there.");
		weapon("neon_fang", Job.ASSASSIN, ABYSSAL, Tiers.DIAMOND, 3, -1.5f, "Glows faintly, right before it strikes.");
		weapon("empress_stinger", Job.ASSASSIN, LAIRFORGED, Tiers.DIAMOND, 4, -1.4f, "The Cavern Empress's stinger. The venom never dries.");
		weapon("phantom_kris", Job.ASSASSIN, MONARCH, Tiers.NETHERITE, 4, -1.4f, "You never see the second cut.");
		weapon("hunter_scythe", Job.SHADOW, HUNTER, Tiers.IRON, 5, -3.0f, "Heavy, and a little too cold to hold.");
		weapon("riftborn_sickle", Job.SHADOW, RIFTBORN, Tiers.IRON, 6, -3.0f, "Void fragments hammered into a curve.");
		weapon("void_reaper", Job.SHADOW, ABYSSAL, Tiers.DIAMOND, 6, -2.9f, "Shadows lean toward it.");
		weapon("mycelord_harvester", Job.SHADOW, LAIRFORGED, Tiers.DIAMOND, 7, -2.9f, "Vorr's root-heart is in the haft. Things grow where it cuts.");
		weapon("monarch_scythe", Job.SHADOW, MONARCH, Tiers.NETHERITE, 8, -2.9f, "The army kneels when it is raised.");

		// ---- armor sets
		HUNTER_MAT = material("hunter", new int[]{2, 6, 5, 2}, 12, SoundEvents.ARMOR_EQUIP_IRON, 1f, 0f, () -> Ingredient.of(Content.MONSTER_CORE));
		RIFTBORN_MAT = material("riftborn", new int[]{3, 7, 5, 2}, 13, SoundEvents.ARMOR_EQUIP_CHAIN, 1.5f, 0f, () -> Ingredient.of(Content.ABYSS_SHARD));
		ABYSSAL_MAT = material("abyssal", new int[]{3, 8, 6, 3}, 15, SoundEvents.ARMOR_EQUIP_DIAMOND, 3f, 0.05f, () -> Ingredient.of(Content.ABYSS_SHARD));
		LAIRFORGED_MAT = material("lairforged", new int[]{4, 9, 7, 3}, 18, SoundEvents.ARMOR_EQUIP_DIAMOND, 3.5f, 0.1f, () -> Ingredient.of(PRISMATIC_CORE));
		MONARCH_MAT = material("monarch", new int[]{4, 10, 8, 4}, 20, SoundEvents.ARMOR_EQUIP_NETHERITE, 4f, 0.15f, () -> Ingredient.of(Content.MONARCH_SIGIL));
		armorSet("hunter", HUNTER_MAT, HUNTER, 22);
		armorSet("riftborn", RIFTBORN_MAT, RIFTBORN, 28);
		armorSet("abyssal", ABYSSAL_MAT, ABYSSAL, 38);
		armorSet("lairforged", LAIRFORGED_MAT, LAIRFORGED, 44);
		armorSet("monarch", MONARCH_MAT, MONARCH, 50);

		// ---- accessories
		acc("ring_of_strength", Slot.RING, new int[]{6, 0, 0, 0, 0}, "", Rarity.RARE);
		acc("ring_of_swiftness", Slot.RING, new int[]{0, 6, 0, 0, 0}, "", Rarity.RARE);
		acc("ring_of_insight", Slot.RING, new int[]{0, 0, 0, 0, 6}, "", Rarity.RARE);
		acc("amulet_of_vitality", Slot.AMULET, new int[]{0, 0, 6, 0, 0}, "", Rarity.RARE);
		acc("archmage_amulet", Slot.AMULET, new int[]{0, 0, 0, 6, 0}, "", Rarity.RARE);
		acc("monarch_amulet", Slot.AMULET, new int[]{5, 5, 5, 5, 5}, "Worn by the King of Monarchs.", Rarity.EPIC);
		acc("antler_charm", Slot.AMULET, new int[]{0, 4, 0, 0, 4}, "Carved from a Prism Stag's crystal antler.", Rarity.RARE);
		acc("ember_tusk_ring", Slot.RING, new int[]{7, 0, 2, 0, 0}, "Still warm.", Rarity.EPIC);
		acc("owl_feather_ring", Slot.RING, new int[]{0, 7, 0, 0, 2}, "Light as falling snow.", Rarity.EPIC);
		acc("starlight_amulet", Slot.AMULET, new int[]{0, 0, 3, 6, 0}, "Woven from a Star Steed's mane.", Rarity.EPIC);
		// 2.24: forged from the Nether/End bosses' items
		acc("demon_kings_crown", Slot.AMULET, new int[]{8, 0, 4, 0, 2}, "Lightning still crawls over it.", Rarity.EPIC);
		acc("sovereigns_signet", Slot.RING, new int[]{0, 6, 0, 2, 6}, "Your shadow feels heavier when you wear it.", Rarity.EPIC);
		acc("dragonheart_amulet", Slot.AMULET, new int[]{6, 6, 6, 6, 6}, "It beats, faintly.", Rarity.EPIC);

		// ---- consumables and materials
		MANA_POTION = item("mana_potion", new Content.UsableItem(new Item.Properties().stacksTo(16),
				"Right-click: restore half your mana.", true, (p, s) -> {
			PlayerData d = Progress.data(p);
			d.mana = Math.min(d.maxMana(), d.mana + d.maxMana() * 0.5f);
			Fx.sound(p, SoundEvents.GENERIC_DRINK, 1f, 1.2f);
			Progress.sync(p);
		}));
		GREATER_MANA_POTION = item("greater_mana_potion", new Content.UsableItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
				"Right-click: fully restore your mana.", true, (p, s) -> {
			PlayerData d = Progress.data(p);
			d.mana = d.maxMana();
			Fx.sound(p, SoundEvents.GENERIC_DRINK, 1f, 1.0f);
			Progress.sync(p);
		}));
		HEALING_ELIXIR = item("healing_elixir", new Content.UsableItem(new Item.Properties().stacksTo(16),
				"Right-click: heal 10 hearts and regenerate for 5 seconds.", true, (p, s) -> {
			p.heal(20f);
			Combat.give(p, MobEffects.REGENERATION, 100, 1);
			Fx.sound(p, SoundEvents.GENERIC_DRINK, 1f, 0.9f);
		}));
		FURY_ELIXIR = item("fury_elixir", new Content.UsableItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
				"Right-click: Strength II and Speed II for 90 seconds.", true, (p, s) -> {
			Combat.give(p, MobEffects.DAMAGE_BOOST, 1800, 1);
			Combat.give(p, MobEffects.MOVEMENT_SPEED, 1800, 1);
			Fx.sound(p, SoundEvents.GENERIC_DRINK, 1f, 0.7f);
			Fx.bar(p, "Fury flows through you", Fx.RED);
		}));
		XP_SCROLL = item("xp_scroll", new Content.UsableItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
				"Right-click: +50% XP from kills for 10 minutes.", true, (p, s) -> {
			Progress.data(p).xpBoost = 20 * 600;
			Fx.sound(p, SoundEvents.BOOK_PAGE_TURN, 1f, 1f);
			Fx.system(p, "[System]", "XP Scroll read: +50% XP from kills for 10 minutes.", Fx.GOLD);
		}));
		BURST_CRYSTAL = item("burst_crystal", new Content.UsableItem(new Item.Properties().stacksTo(8).rarity(Rarity.EPIC),
				"Right-click: +50% Ultimate gauge (or +50% Burst while awakened).", true, (p, s) -> {
			PlayerData d = Progress.data(p);
			if (d.awaken > 0) d.burst = Math.min(100f, d.burst + 50f);
			else d.ult = Math.min(100f, d.ult + 50f);
			Fx.sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, 1.6f);
			Progress.sync(p);
		}));
		PRISMATIC_CORE = item("prismatic_core", new Content.Material(new Item.Properties().rarity(Rarity.EPIC).fireResistant(),
				"Dropped by the Seal guardians, lair bosses and elites of The Abyss. Needed for Abyssal gear and up."));
		for (String[] m : new String[][]{
				{"prismara_heartshard", "Prismara, the Shard Titan (Crystal Expanse lair). Lairforged gear."},
				{"aurorax_crown", "Aurorax, the Frost Stag King (Aurora Tundra lair). Lairforged gear."},
				{"vorr_rootheart", "Mycelord Vorr (Neon Fungal Forest lair). Lairforged gear."},
				{"nyxeris_plume", "Nyxeris, the Rift Herald (Void Scar lair). Lairforged gear."},
				{"lumara_stinger", "Lumara, the Cavern Empress (Neon Caverns lair). Lairforged gear."}})
			LAIR_MATS.add(item(m[0], new Content.Material(new Item.Properties().rarity(Rarity.EPIC).fireResistant(), m[1])));
		CHAMPION_BRAND = item("champion_brand", new Content.Material(new Item.Properties().rarity(Rarity.EPIC).fireResistant(),
				"The Infernal Champion (Molten Colosseum, Demon Wastes). Monarch gear."));
		REGENT_RIME = item("regent_rime", new Content.Material(new Item.Properties().rarity(Rarity.EPIC).fireResistant(),
				"The Frozen Regent (Frozen Court, Frozen Kingdom). Monarch gear."));
		ORACLE_STARHEART = item("oracle_starheart", new Content.Material(new Item.Properties().rarity(Rarity.EPIC).fireResistant(),
				"The Star Oracle (Sky Sanctum, Celestial Highlands). Monarch gear."));

		// ---- Abyss biome drops and the relic weapons made from them
		CRYSTAL_SHARD = item("crystal_shard", new Content.Material(new Item.Properties().rarity(Rarity.UNCOMMON),
				"Dropped by Crystal Golems and Prism Crawlers (Crystal Expanse, The Abyss)."));
		AURORA_FROST = item("aurora_frost", new Content.Material(new Item.Properties().rarity(Rarity.UNCOMMON),
				"Dropped by Frost Revenants and Rime Archers (Aurora Tundra, The Abyss)."));
		GLOWSPORE = item("glowspore", new Content.Material(new Item.Properties().rarity(Rarity.UNCOMMON),
				"Dropped by Sporelings and Myconid Brutes (Neon Fungal Forest, The Abyss)."));
		VOID_FRAGMENT = item("void_fragment", new Content.Material(new Item.Properties().rarity(Rarity.UNCOMMON).fireResistant(),
				"Dropped by Void Walkers and Void Casters (Void Scar, The Abyss)."));
		NEON_GLAND = item("neon_gland", new Content.Material(new Item.Properties().rarity(Rarity.UNCOMMON),
				"Dropped by Neon Crawlers and Neon Lurkers (Neon Caverns, deep in The Abyss)."));
		relic("prism_edge", Relic.PRISM, 5, -2.3f, "Refraction: 30% chance to split the hit into 2 nearby enemies",
				"Light bends around the blade, and so does the damage.");
		relic("frostbite_glaive", Relic.FROST, 6, -2.6f, "Frostbite: slows and freezes; hitting a slowed enemy shatters it for +4 damage",
				"Cut from the ice under the aurora.");
		relic("sporebloom_cleaver", Relic.SPORE, 7, -3.0f, "Spore Bloom: Poison II; hitting a poisoned enemy heals you 1.5 hearts",
				"It grows back where it chips.");
		relic("voidrend", Relic.VOID, 5, -2.2f, "Rend: Wither II, plus true damage equal to 6% of the target's max health",
				"Where it cuts, there is nothing left to bleed.");
		relic("neon_stinger", Relic.NEON, 3, -1.6f, "Chain Spark: every hit arcs to 2 more enemies for 35% damage and marks them",
				"Hums like a cave full of lights.");
	}

	/** Everything for the creative tab. */
	public static List<Item> all() {
		List<Item> list = new ArrayList<>(WEAPONS.values());
		list.addAll(ARMOR);
		list.addAll(ACCESSORIES.values());
		list.addAll(List.of(MANA_POTION, GREATER_MANA_POTION, HEALING_ELIXIR, FURY_ELIXIR, XP_SCROLL, BURST_CRYSTAL, PRISMATIC_CORE));
		list.addAll(RELICS.values());
		list.addAll(List.of(CRYSTAL_SHARD, AURORA_FROST, GLOWSPORE, VOID_FRAGMENT, NEON_GLAND));
		list.addAll(LAIR_MATS);
		list.addAll(List.of(CHAMPION_BRAND, REGENT_RIME, ORACLE_STARHEART));
		return list;
	}

	// ================================================================ per-second effects

	public static void tickSecond(ServerPlayer p, PlayerData d) {
		// class weapon bonus
		ItemStack held = p.getMainHandItem();
		boolean match = held.getItem() instanceof ClassWeapon w && w.job == d.job();
		ClassWeapon cw = match ? (ClassWeapon) held.getItem() : null;
		d.weaponBonus = match ? WEAPON_BONUS[cw.tier] : 0f;
		int[] st = match ? classStats(cw.job, cw.tier) : new int[5];
		if (!java.util.Arrays.equals(st, d.weaponStats)) { // switching weapons changes your stats
			d.weaponStats = st;
			Progress.applyStats(p);
			Progress.sync(p);
		}
		// armor set bonus
		int set = 0;
		for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			int s = p.getItemBySlot(slot).getItem() instanceof SetArmor a ? a.set : -1;
			if (set == 0) set = s;
			else if (set != s) set = -1;
			if (s < 0) set = -1;
		}
		d.setBonus = Math.max(0, set);
		switch (d.setBonus) {
			case HUNTER -> Combat.give(p, MobEffects.MOVEMENT_SPEED, 40, 0);
			case RIFTBORN -> {
				Combat.give(p, MobEffects.NIGHT_VISION, 400, 0);
				Combat.give(p, MobEffects.DIG_SPEED, 40, 0);
			}
			case ABYSSAL -> {
				Combat.give(p, MobEffects.NIGHT_VISION, 400, 0);
				Combat.give(p, MobEffects.DAMAGE_RESISTANCE, 40, 0);
			}
			case LAIRFORGED -> {
				Combat.give(p, MobEffects.DAMAGE_RESISTANCE, 40, 0);
				Combat.give(p, MobEffects.DAMAGE_BOOST, 40, 0);
			}
			case MONARCH -> {
				Combat.give(p, MobEffects.DAMAGE_BOOST, 40, 0);
				Combat.give(p, MobEffects.REGENERATION, 60, 0);
				Combat.give(p, MobEffects.FIRE_RESISTANCE, 40, 0);
			}
			default -> { }
		}
		if (d.xpBoost > 0) d.xpBoost = Math.max(0, d.xpBoost - 20);
	}

	/** The class weapon of a tier for this player's class (null without a class). */
	public static ClassWeapon weaponFor(Job job, int tier) {
		for (ClassWeapon w : WEAPONS.values()) if (w.job == job && w.tier == tier) return w;
		return null;
	}

	/** Rare boss drop: a weapon for the killer's own class. */
	public static void rollWeaponDrop(ServerPlayer p, net.minecraft.world.entity.LivingEntity boss, int tier, float chance) {
		PlayerData d = Progress.data(p);
		ClassWeapon w = weaponFor(d.job(), tier);
		if (w == null || p.getRandom().nextFloat() >= chance) return;
		boss.spawnAtLocation(new ItemStack(w));
		Fx.system(p, "[Rare Drop] " + TIER_NAME[tier] + " weapon!", new ItemStack(w).getHoverName().getString() + " dropped for your class.", TIER_COLOR[tier]);
		Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.5f);
	}

	/** One piece of a tier's armor set, at random. */
	public static Item armorPiece(int tier, net.minecraft.util.RandomSource r) {
		String[] pieces = {"helmet", "chestplate", "leggings", "boots"};
		return BuiltInRegistries.ITEM.get(Ascend.id(SET_PREFIX[tier] + "_" + pieces[r.nextInt(4)]));
	}

	/**
	 * Rare drop from a strong monster or boss: a piece of gear of that tier - your class's weapon (55%) or one
	 * piece of the tier's armor set (45%). Without a class it's always armor.
	 */
	public static void rollGearDrop(ServerPlayer p, net.minecraft.world.entity.LivingEntity from, int tier, float chance) {
		if (tier < HUNTER || tier > MONARCH || p.getRandom().nextFloat() >= chance) return;
		ClassWeapon w = weaponFor(Progress.data(p).job(), tier);
		Item item = w != null && p.getRandom().nextFloat() < 0.55f ? w : armorPiece(tier, p.getRandom());
		from.spawnAtLocation(new ItemStack(item));
		Fx.system(p, "[Rare Drop] " + TIER_NAME[tier] + " gear!", new ItemStack(item).getHoverName().getString() + " dropped.", TIER_COLOR[tier]);
		Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.5f);
	}

	/** Multiplier for skill damage from your weapon and armor set. */
	public static float skillMult(PlayerData d) {
		return (1f + d.weaponBonus) * (d.setBonus == MONARCH ? 1.2f : d.setBonus == LAIRFORGED ? 1.1f : 1f);
	}

	/** Multiplier for kill XP from armor sets and scrolls. */
	public static float xpMult(PlayerData d, boolean inAbyss) {
		float m = 1f;
		if (d.setBonus == HUNTER) m *= 1.1f;
		if (d.setBonus == RIFTBORN && inAbyss) m *= 1.15f;
		if (d.setBonus == ABYSSAL && inAbyss) m *= 1.25f;
		if (d.xpBoost > 0) m *= 1.5f;
		return m;
	}
}
