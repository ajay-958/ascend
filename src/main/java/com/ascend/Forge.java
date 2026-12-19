package com.ascend;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.List;
import java.util.function.Supplier;

/**
 * The System Forge (Status window, Forge tab): turn rare materials into gear with
 * enchantments beyond the vanilla limits. Five tiers: Hunter, Riftborn, Abyssal, Lairforged, Monarch.
 */
public final class Forge {
	private Forge() {}

	/** One material cost. The item is looked up lazily because items are registered at startup. */
	public record Cost(Supplier<Item> item, int count, String label) {}

	/** A Forge recipe. ench: pairs of enchantment key + level (only for enchanted vanilla tools). */
	public record Recipe(String category, String name, String effects, Supplier<Item> base, int count, int color, List<Cost> costs, Object[] ench) {}

	public static final String[] CATEGORIES = {"Weapons", "Armor", "Accessories", "Consumables", "Tools"};

	private static Cost shards(int n) { return new Cost(() -> Content.ABYSS_SHARD, n, "Shards"); }
	private static Cost cores(int n) { return new Cost(() -> Content.MONSTER_CORE, n, "Cores"); }
	private static Cost essence(int n) { return new Cost(() -> Content.AWAKENING_ESSENCE, n, "Essence"); }
	private static Cost prism(int n) { return new Cost(() -> Gear.PRISMATIC_CORE, n, "Prism"); }
	private static Cost sigils(int n) { return new Cost(() -> Content.MONARCH_SIGIL, n, n == 1 ? "Sigil" : "Sigils"); }
	private static Cost horns(int n) { return new Cost(() -> Content.DEMON_HORN, n, "Horns"); }
	private static Cost hearts(int n) { return new Cost(() -> Content.FROST_HEART, n, "Hearts"); }
	private static Cost feathers(int n) { return new Cost(() -> Content.CELESTIAL_FEATHER, n, "Feathers"); }
	private static Cost diamonds(int n) { return new Cost(() -> Items.DIAMOND, n, "Diamonds"); }
	private static Cost netherite(int n) { return new Cost(() -> Items.NETHERITE_INGOT, n, "Netherite"); }
	private static Cost crystal(int n) { return new Cost(() -> Gear.CRYSTAL_SHARD, n, "Crystal"); }
	private static Cost frost(int n) { return new Cost(() -> Gear.AURORA_FROST, n, "Frost"); }
	private static Cost spores(int n) { return new Cost(() -> Gear.GLOWSPORE, n, "Spores"); }
	private static Cost voidf(int n) { return new Cost(() -> Gear.VOID_FRAGMENT, n, "Void"); }
	private static Cost neon(int n) { return new Cost(() -> Gear.NEON_GLAND, n, "Neon"); }
	// monster families and creatures
	private static Cost fangs(int n) { return new Cost(() -> Drops.GOBLIN_FANG, n, "Fangs"); }
	private static Cost silk(int n) { return new Cost(() -> Drops.BROOD_SILK, n, "Silk"); }
	private static Cost dust(int n) { return new Cost(() -> Drops.GRAVE_DUST, n, "Dust"); }
	private static Cost orcIron(int n) { return new Cost(() -> Drops.ORC_IRON, n, "Orc Iron"); }
	private static Cost embers(int n) { return new Cost(() -> Drops.DEMON_EMBER, n, "Embers"); }
	private static Cost scales(int n) { return new Cost(() -> Drops.DRAGON_SCALE, n, "Scales"); }
	private static Cost infernal(int n) { return new Cost(() -> Drops.INFERNAL_PLATE, n, "Infernal"); }
	private static Cost fletching(int n) { return new Cost(() -> Drops.HELLFIRE_FLETCHING, n, "Fletching"); }
	private static Cost frostweave(int n) { return new Cost(() -> Drops.ELVEN_FROSTWEAVE, n, "Frostweave"); }
	private static Cost heartice(int n) { return new Cost(() -> Drops.GIANT_HEARTICE, n, "Heartice"); }
	private static Cost halo(int n) { return new Cost(() -> Drops.FALLEN_HALO_SHARD, n, "Halo"); }
	private static Cost quills(int n) { return new Cost(() -> Drops.SERAPH_QUILL, n, "Quills"); }
	private static Cost antlers(int n) { return new Cost(() -> Drops.CRYSTAL_ANTLER, n, "Antlers"); }
	private static Cost wool(int n) { return new Cost(() -> Drops.AURORA_WOOL, n, "Wool"); }
	private static Cost bristle(int n) { return new Cost(() -> Drops.SHROOM_BRISTLE, n, "Bristle"); }
	private static Cost moth(int n) { return new Cost(() -> Drops.VOID_SILK, n, "Void Silk"); }
	private static Cost shells(int n) { return new Cost(() -> Drops.LUMEN_SHELL, n, "Shells"); }
	private static Cost tusks(int n) { return new Cost(() -> Drops.EMBER_TUSK, n, "Tusks"); }
	private static Cost owl(int n) { return new Cost(() -> Drops.FROST_FEATHER, n, "Owl Feathers"); }
	private static Cost hair(int n) { return new Cost(() -> Drops.STARLIGHT_HAIR, n, "Star Hair"); }
	private static Cost scute(int n) { return new Cost(() -> Drops.SHARD_SCUTE, n, "Scutes"); }
	private static Cost sinew(int n) { return new Cost(() -> Drops.STRIDER_SINEW, n, "Sinew"); }
	private static Cost lynx(int n) { return new Cost(() -> Drops.LYNX_CLAW, n, "Lynx Claws"); }
	private static Cost wolfFang(int n) { return new Cost(() -> Drops.RIME_WOLF_FANG, n, "Wolf Fangs"); }
	private static Cost mantis(int n) { return new Cost(() -> Drops.MANTIS_BLADE, n, "Mantis Blades"); }
	private static Cost maw(int n) { return new Cost(() -> Drops.RIFTMAW_TOOTH, n, "Riftmaw Teeth"); }
	private static Cost hide(int n) { return new Cost(() -> Drops.RHINO_HIDE, n, "Rhino Hide"); }
	private static Cost mammoth(int n) { return new Cost(() -> Drops.MAMMOTH_TUSK, n, "Mammoth Tusk"); }
	private static Cost fleece(int n) { return new Cost(() -> Drops.ASTRAL_FLEECE, n, "Fleece"); }
	private static Cost stalker(int n) { return new Cost(() -> Drops.STALKER_FANG, n, "Stalker Fangs"); }
	private static Cost pelt(int n) { return new Cost(() -> Drops.PROWLER_PELT, n, "Pelts"); }
	private static Cost rift(int n) { return new Cost(() -> Drops.RIFT_ESSENCE, n, "Rift Essence"); }
	private static Cost iron(int n) { return new Cost(() -> Items.IRON_INGOT, n, "Iron"); }
	// boss trophy-materials (2.18): the five lair bosses and the three Domain guardians
	private static Cost titan(int n) { return new Cost(() -> Gear.LAIR_MATS.get(0), n, "Heartshard"); }
	private static Cost crown(int n) { return new Cost(() -> Gear.LAIR_MATS.get(1), n, "Crown-Antler"); }
	private static Cost root(int n) { return new Cost(() -> Gear.LAIR_MATS.get(2), n, "Root Heart"); }
	private static Cost plume(int n) { return new Cost(() -> Gear.LAIR_MATS.get(3), n, "Rift Plume"); }
	private static Cost stinger(int n) { return new Cost(() -> Gear.LAIR_MATS.get(4), n, "Venom Stinger"); }
	private static Cost brand(int n) { return new Cost(() -> Gear.CHAMPION_BRAND, n, "Champion's Brand"); }
	private static Cost rime(int n) { return new Cost(() -> Gear.REGENT_RIME, n, "Eternal Rime"); }
	private static Cost starheart(int n) { return new Cost(() -> Gear.ORACLE_STARHEART, n, "Starheart"); }

	private static final int HUNTER = 0xFF8FD0FF, RIFT = 0xFF6EE0B0, ABYSS = 0xFFB07CFF, LAIR = 0xFFFF6E8A, MONARCH = 0xFFFFD27A, ITEM = 0xFF9FE8A0;
	private static final Object[] NONE = new Object[0];

	private static Recipe weapon(String id, String name, String fx, int color, Cost... costs) {
		return new Recipe("Weapons", name, fx, () -> Gear.WEAPONS.get(id), 1, color, List.of(costs), NONE);
	}

	private static Recipe relic(Gear.Relic kind, String name, String fx, Cost... costs) {
		return new Recipe("Weapons", name, fx, () -> Gear.RELICS.get(kind), 1, ABYSS, List.of(costs), NONE);
	}

	private static Recipe armor(String prefix, String piece, String name, int color, Cost... costs) {
		int set = java.util.Arrays.asList(Gear.SET_PREFIX).indexOf(prefix);
		return new Recipe("Armor", name, "Set: " + Gear.setBonusText(set), () -> net.minecraft.core.registries.BuiltInRegistries.ITEM.get(Ascend.id(prefix + "_" + piece)), 1, color, List.of(costs), NONE);
	}

	private static Recipe acc(String id, String name, String fx, int color, Cost... costs) {
		return new Recipe("Accessories", name, fx, () -> Gear.ACCESSORIES.get(id), 1, color, List.of(costs), NONE);
	}

	private static Recipe use(Supplier<Item> item, int count, String name, String fx, Cost... costs) {
		return new Recipe("Consumables", name, fx, item, count, ITEM, List.of(costs), NONE);
	}

	public static final List<Recipe> RECIPES = List.of(
			// ---------------- weapons. The ladder follows the monsters: every tier asks for drops of harder ones.
			// 1 Hunter: Gate monsters (Hunter weapons are also sold in the Shop)
			weapon("hunter_blade", "Hunter's Blade", "Blade Master, +15% skill damage", HUNTER, cores(4), fangs(6), orcIron(3)),
			weapon("hunter_staff", "Hunter's Staff", "Archmage, +15% skill damage", HUNTER, cores(4), dust(6), silk(3)),
			weapon("hunter_dagger", "Hunter's Dagger", "Assassin, +15% skill damage", HUNTER, cores(4), silk(6), fangs(3)),
			weapon("hunter_scythe", "Hunter's Scythe", "Shadow Sovereign, +15% skill damage", HUNTER, cores(4), dust(6), orcIron(3)),
			// 2 Riftborn: the ordinary monsters and creatures of The Abyss
			weapon("riftborn_saber", "Riftborn Saber", "Blade Master, +22% skill damage", RIFT, shards(6), crystal(6), antlers(2), cores(4), iron(4)),
			weapon("riftborn_rod", "Riftborn Rod", "Archmage, +22% skill damage", RIFT, shards(6), spores(6), moth(2), cores(4), iron(2)),
			weapon("riftborn_shiv", "Riftborn Shiv", "Assassin, +22% skill damage", RIFT, shards(6), neon(6), shells(2), cores(4), iron(2)),
			weapon("riftborn_sickle", "Riftborn Sickle", "Shadow Sovereign, +22% skill damage", RIFT, shards(6), voidf(6), wool(2), cores(4), iron(3)),
			// 3 Abyssal: the Abyss predators and giants, A/S Gates, Prismatic Cores (Seal guardians)
			weapon("abyssal_katana", "Abyssal Katana", "Blade Master, +30% skill damage", ABYSS, shards(8), lynx(4), scute(2), embers(4), prism(1), diamonds(3)),
			weapon("aurora_staff", "Aurora Staff", "Archmage, +30% skill damage", ABYSS, shards(8), wolfFang(4), frost(4), embers(4), prism(1), diamonds(3)),
			weapon("neon_fang", "Neon Fang", "Assassin, +30% skill damage", ABYSS, shards(8), mantis(4), neon(4), scales(2), prism(1), diamonds(3)),
			weapon("void_reaper", "Void Reaper", "Shadow Sovereign, +30% skill damage", ABYSS, shards(8), maw(3), sinew(2), scales(2), prism(1), diamonds(3)),
			// Abyss relic weapons: any class, power is in the on-hit effect
			relic(Gear.Relic.PRISM, "Prism Edge", "Refraction: hits split into 2 nearby enemies", crystal(10), antlers(2), shards(6), cores(4), diamonds(2)),
			relic(Gear.Relic.FROST, "Frostbite Glaive", "Frostbite: slow, freeze, shatter for +4", frost(10), wool(3), shards(6), cores(4), diamonds(2)),
			relic(Gear.Relic.SPORE, "Sporebloom Cleaver", "Spore Bloom: Poison II, heals you on poisoned foes", spores(10), bristle(3), shards(6), cores(4), diamonds(2)),
			relic(Gear.Relic.VOID, "Voidrend", "Rend: Wither II + 6% max-health true damage", voidf(10), moth(3), shards(6), cores(4), diamonds(2)),
			relic(Gear.Relic.NEON, "Neon Stinger", "Chain Spark: arcs to 2 more enemies", neon(10), shells(3), shards(6), cores(4), diamonds(2)),
			// 4 Lairforged: the five Abyss lair bosses
			weapon("titanshard_claymore", "Titanshard Claymore", "Blade Master, +40% skill damage", LAIR, titan(3), crown(1), scute(3), prism(2), diamonds(4)),
			weapon("herald_staff", "Rift Herald's Staff", "Archmage, +40% skill damage", LAIR, plume(3), crown(1), sinew(3), prism(2), diamonds(4)),
			weapon("empress_stinger", "Empress Stinger", "Assassin, +40% skill damage", LAIR, stinger(3), plume(1), mantis(3), prism(2), diamonds(4)),
			weapon("mycelord_harvester", "Mycelord's Harvester", "Shadow Sovereign, +40% skill damage", LAIR, root(3), stinger(1), maw(3), prism(2), diamonds(4)),
			// 5 Monarch: the Monarchs' Domain - its monsters, the three structure guardians, the Monarchs' Sigils
			weapon("monarch_greatblade", "Monarch Greatblade", "Blade Master, +50% skill damage", MONARCH, sigils(2), horns(6), infernal(6), tusks(3), brand(2), prism(2), netherite(1)),
			weapon("starfall_scepter", "Starfall Scepter", "Archmage, +50% skill damage", MONARCH, sigils(2), feathers(6), quills(6), hair(3), starheart(2), prism(2), netherite(1)),
			weapon("phantom_kris", "Phantom Kris", "Assassin, +50% skill damage", MONARCH, sigils(2), hearts(6), frostweave(6), stalker(3), rime(2), prism(2), netherite(1)),
			weapon("monarch_scythe", "Monarch Scythe", "Shadow Sovereign, +50% skill damage", MONARCH, sigils(2), halo(6), heartice(2), rift(2), starheart(1), rime(1), netherite(1)),

			// ---------------- armor sets (same ladder)
			armor("hunter", "helmet", "Hunter Helmet", HUNTER, cores(3), orcIron(4)),
			armor("hunter", "chestplate", "Hunter Chestplate", HUNTER, cores(5), orcIron(6), silk(2)),
			armor("hunter", "leggings", "Hunter Leggings", HUNTER, cores(4), dust(4), silk(2)),
			armor("hunter", "boots", "Hunter Boots", HUNTER, cores(3), fangs(5)),
			armor("riftborn", "helmet", "Riftborn Hood", RIFT, shards(4), crystal(4), antlers(1), cores(2)),
			armor("riftborn", "chestplate", "Riftborn Jerkin", RIFT, shards(7), frost(5), wool(2), voidf(3), cores(3)),
			armor("riftborn", "leggings", "Riftborn Legwraps", RIFT, shards(6), spores(5), bristle(2), cores(3)),
			armor("riftborn", "boots", "Riftborn Boots", RIFT, shards(4), neon(4), shells(1), cores(2)),
			armor("abyssal", "helmet", "Abyssal Helmet", ABYSS, shards(6), lynx(2), scute(2), scales(2), prism(1), diamonds(2)),
			armor("abyssal", "chestplate", "Abyssal Chestplate", ABYSS, shards(10), scute(3), maw(2), scales(4), prism(1), diamonds(4)),
			armor("abyssal", "leggings", "Abyssal Leggings", ABYSS, shards(8), wolfFang(3), sinew(2), embers(3), prism(1), diamonds(3)),
			armor("abyssal", "boots", "Abyssal Boots", ABYSS, shards(6), mantis(2), sinew(2), embers(2), diamonds(2)),
			armor("lairforged", "helmet", "Lairforged Helm", LAIR, crown(2), titan(1), lynx(2), prism(1), diamonds(3)),
			armor("lairforged", "chestplate", "Lairforged Cuirass", LAIR, titan(3), root(1), scute(3), prism(2), diamonds(5)),
			armor("lairforged", "leggings", "Lairforged Tassets", LAIR, root(2), plume(1), wolfFang(3), prism(1), diamonds(4)),
			armor("lairforged", "boots", "Lairforged Sabatons", LAIR, stinger(2), sinew(2), prism(1), diamonds(3)),
			armor("monarch", "helmet", "Monarch Crown", MONARCH, sigils(1), halo(4), feathers(4), hair(2), starheart(1), prism(1)),
			armor("monarch", "chestplate", "Monarch Plate", MONARCH, sigils(2), infernal(6), horns(6), hide(3), brand(2), prism(2)),
			armor("monarch", "leggings", "Monarch Greaves", MONARCH, sigils(1), frostweave(5), hearts(5), mammoth(2), rime(1), prism(1)),
			armor("monarch", "boots", "Monarch Treads", MONARCH, sigils(1), fletching(4), tusks(2), pelt(2), brand(1), prism(1)),

			// ---------------- accessories
			acc("ring_of_strength", "Ring of Strength", "+6 Strength", ABYSS, shards(6), cores(4), embers(3), essence(1)),
			acc("ring_of_swiftness", "Ring of Swiftness", "+6 Agility", ABYSS, shards(6), cores(4), moth(3), sinew(2), essence(1)),
			acc("ring_of_insight", "Ring of Insight", "+6 Sense", ABYSS, shards(6), cores(4), shells(3), essence(1)),
			acc("amulet_of_vitality", "Amulet of Vitality", "+6 Vitality", ABYSS, shards(6), cores(4), wool(3), essence(1)),
			acc("archmage_amulet", "Archmage's Amulet", "+6 Intelligence", ABYSS, shards(6), cores(4), bristle(3), essence(1)),
			acc("antler_charm", "Antler Charm", "+4 Agility, +4 Sense", ABYSS, antlers(4), crystal(6), essence(1)),
			acc("ember_tusk_ring", "Ember Tusk Ring", "+7 Strength, +2 Vitality", MONARCH, tusks(4), infernal(3), essence(1)),
			acc("owl_feather_ring", "Owl Feather Ring", "+7 Agility, +2 Sense", MONARCH, owl(6), frostweave(2), essence(1)),
			acc("starlight_amulet", "Starlight Amulet", "+6 Intelligence, +3 Vitality", MONARCH, hair(6), quills(2), essence(1)),
			acc("demon_kings_crown", "Demon King's Crown", "+8 Strength, +4 Vitality, +2 Sense", MONARCH,
					new Cost(() -> Content.DEMON_CROWN_SHARD, 1, "Crown Shard"), new Cost(() -> Content.DEMON_HORN, 8, "Demon Horns"), prism(3), essence(2)),
			acc("sovereigns_signet", "Sovereign's Signet", "+6 Agility, +6 Sense, +2 Intelligence", MONARCH,
					new Cost(() -> Content.SOVEREIGN_ECHO, 1, "Sovereign's Echo"), moth(4), prism(3), essence(2)),
			acc("dragonheart_amulet", "Dragonheart Amulet", "+6 to every stat", MONARCH,
					new Cost(() -> Content.DRAGON_HEARTSCALE, 1, "Heartscale"), prism(4), essence(3), rift(2)),
			acc("monarch_amulet", "Monarch's Amulet", "+5 to every stat", MONARCH, sigils(2), essence(2), prism(3), hair(4), rift(1)),

			// ---------------- consumables
			use(() -> Gear.GREATER_MANA_POTION, 3, "Greater Mana Potion x3", "Fully restore your mana", cores(1)),
			use(() -> Gear.XP_SCROLL, 1, "XP Scroll", "+50% XP from kills for 10 minutes", cores(3)),
			use(() -> Gear.FURY_ELIXIR, 2, "Elixir of Fury x2", "Strength II and Speed II for 90 s", cores(2), shards(1)),
			use(() -> Gear.BURST_CRYSTAL, 1, "Burst Crystal", "+50% Ultimate gauge, or +50% Burst while awakened", shards(4), essence(1)),
			use(() -> Content.DUNGEON_KEY, 1, "Instance Dungeon Key", "Open a Gate of your rank anywhere", cores(4)),

			// ---------------- enchanted tools (vanilla items with enchantments beyond the vanilla limits)
			new Recipe("Tools", "Abyssal Pickaxe", "Efficiency VII, Fortune IV, Unbreaking V, Mending", () -> Items.NETHERITE_PICKAXE, 1, ABYSS,
					List.of(shards(8), cores(4)), new Object[]{Enchantments.EFFICIENCY, 7, Enchantments.FORTUNE, 4, Enchantments.UNBREAKING, 5, Enchantments.MENDING, 1}),
			new Recipe("Tools", "Abyssal Bow", "Power VII, Flame, Infinity, Unbreaking V", () -> Items.BOW, 1, ABYSS,
					List.of(shards(8), cores(6)), new Object[]{Enchantments.POWER, 7, Enchantments.FLAME, 1, Enchantments.INFINITY, 1, Enchantments.UNBREAKING, 5}),
			new Recipe("Tools", "Sylvara's Longbow", "Power X, Punch III, Flame, Infinity, Unbreaking X", () -> Items.BOW, 1, MONARCH,
					List.of(sigils(1), hearts(12)), new Object[]{Enchantments.POWER, 10, Enchantments.PUNCH, 3, Enchantments.FLAME, 1, Enchantments.INFINITY, 1, Enchantments.UNBREAKING, 10}),
			new Recipe("Tools", "Celestial Wings", "Elytra with Unbreaking X and Mending", () -> Items.ELYTRA, 1, MONARCH,
					List.of(sigils(1), feathers(16)), new Object[]{Enchantments.UNBREAKING, 10, Enchantments.MENDING, 1}),
			new Recipe("Tools", "Monarch's Pickaxe", "Efficiency X, Fortune V, Unbreaking X, Mending", () -> Items.NETHERITE_PICKAXE, 1, MONARCH,
					List.of(sigils(1), horns(4), hearts(4), feathers(4)), new Object[]{Enchantments.EFFICIENCY, 10, Enchantments.FORTUNE, 5, Enchantments.UNBREAKING, 10, Enchantments.MENDING, 1})
	);

	/** Indices into RECIPES for one category. */
	public static List<Integer> inCategory(int cat) {
		List<Integer> list = new java.util.ArrayList<>();
		for (int i = 0; i < RECIPES.size(); i++) if (RECIPES.get(i).category().equals(CATEGORIES[cat])) list.add(i);
		return list;
	}

	public static boolean canAfford(Player p, Recipe r) {
		for (Cost c : r.costs()) if (p.getInventory().countItem(c.item().get()) < c.count()) return false;
		return true;
	}

	public static String costText(Recipe r) {
		StringBuilder sb = new StringBuilder();
		for (Cost c : r.costs()) {
			if (sb.length() > 0) sb.append(", ");
			sb.append(c.count()).append(" ").append(c.label());
		}
		return sb.toString();
	}

	@SuppressWarnings("unchecked")
	public static void craft(ServerPlayer p, int index) {
		if (index < 0 || index >= RECIPES.size()) return;
		Recipe r = RECIPES.get(index);
		if (!canAfford(p, r)) {
			Fx.bar(p, "Not enough materials for " + r.name(), Fx.RED);
			return;
		}
		for (Cost c : r.costs()) {
			Item item = c.item().get();
			p.getInventory().clearOrCountMatchingItems(s -> s.is(item), c.count(), p.inventoryMenu.getCraftSlots());
		}

		ItemStack stack = new ItemStack(r.base().get(), r.count());
		Registry<Enchantment> registry = p.server.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
		Object[] e = r.ench();
		for (int i = 0; i < e.length; i += 2) {
			Holder<Enchantment> holder = registry.getHolderOrThrow((ResourceKey<Enchantment>) e[i]);
			stack.enchant(holder, (Integer) e[i + 1]);
		}
		if (e.length > 0) { // enchanted vanilla tools get a name and epic rarity
			stack.set(DataComponents.CUSTOM_NAME, Component.literal(r.name()).withStyle(s -> s.withColor(r.color() & 0xFFFFFF).withItalic(false)));
			stack.set(DataComponents.RARITY, Rarity.EPIC);
		}
		if (!p.getInventory().add(stack)) p.drop(stack, false);

		Fx.sound(p, SoundEvents.ANVIL_USE, 0.8f, 0.8f);
		Fx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.3f);
		Fx.system(p, "[System Forge]", "Forged: " + r.name(), r.color());
		p.inventoryMenu.broadcastChanges();
	}
}
