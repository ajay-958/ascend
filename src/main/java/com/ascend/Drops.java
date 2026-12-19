package com.ascend;

import com.ascend.entity.ModEntities;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Materials dropped by each monster family (Gates and the Monarchs' Domain) and by the creatures of the
 * Abyss and the Domain. Every Forge recipe now asks for some of them, so each family is worth hunting.
 */
public final class Drops {
	private Drops() {}

	// ---- Gate families (one per rank)
	public static Item GOBLIN_FANG, BROOD_SILK, GRAVE_DUST, ORC_IRON, DEMON_EMBER, DRAGON_SCALE;
	// ---- Domain families (one per monster)
	public static Item INFERNAL_PLATE, HELLFIRE_FLETCHING, ELVEN_FROSTWEAVE, GIANT_HEARTICE, FALLEN_HALO_SHARD, SERAPH_QUILL;
	// ---- creatures (dropped through their loot tables: data/ascend/loot_table/entities)
	public static Item CRYSTAL_ANTLER, AURORA_WOOL, SHROOM_BRISTLE, VOID_SILK, LUMEN_SHELL, EMBER_TUSK, FROST_FEATHER, STARLIGHT_HAIR;
	public static Item PRISM_VENISON, YAK_STEAK, GLOWCAP_PORK, CINDER_HAM;
	// ---- 2.13: the Domain's neutral giants (loot tables) and predators (family drops), and two more Abyss foods
	public static Item RHINO_HIDE, MAMMOTH_TUSK, ASTRAL_FLEECE, STALKER_FANG, PROWLER_PELT, RIFT_ESSENCE;
	// ---- 2.14: the Abyss giants and predators
	public static Item SHARD_SCUTE, STRIDER_SINEW, LYNX_CLAW, RIME_WOLF_FANG, MANTIS_BLADE, RIFTMAW_TOOTH;
	public static Item BEAR_HAUNCH, TOAD_LEG, STRIDER_FLANK, SHARDBACK_EGG;
	public static Item RHINO_BRISKET, MAMMOTH_SHANK, ASTRAL_MUTTON, MOTH_NECTAR, LUMEN_GRUB;

	public static final List<Item> ALL = new ArrayList<>();

	private record Drop(java.util.function.Supplier<Item> item, float chance) {}

	private static final Map<EntityType<?>, Drop> FAMILY = new HashMap<>();
	private static final Map<EntityType<?>, java.util.function.Supplier<Item>> BOSS = new HashMap<>();

	private static Item mat(String id, Rarity rarity, String tip) {
		Item item = Registry.register(BuiltInRegistries.ITEM, Ascend.id(id), new Content.Material(new Item.Properties().rarity(rarity), tip));
		ALL.add(item);
		return item;
	}

	private static Item food(String id, int nutrition, float saturation, MobEffectInstance effect, String tip) {
		FoodProperties.Builder b = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);
		if (effect != null) b.effect(effect, 1f);
		Item item = Registry.register(BuiltInRegistries.ITEM, Ascend.id(id), new Content.Material(new Item.Properties().food(b.build()), tip));
		ALL.add(item);
		return item;
	}

	public static void register() {
		GOBLIN_FANG = mat("goblin_fang", Rarity.COMMON, "Goblins (E-Rank Gates). Hunter gear.");
		BROOD_SILK = mat("brood_silk", Rarity.COMMON, "Brood Spiders (D-Rank Gates). Hunter gear.");
		GRAVE_DUST = mat("grave_dust", Rarity.COMMON, "Skeleton Warriors and Ghouls (C-Rank Gates). Hunter gear.");
		ORC_IRON = mat("orc_iron", Rarity.UNCOMMON, "Orc Grunts and their Warlord (B-Rank Gates). Hunter gear.");
		DEMON_EMBER = mat("demon_ember", Rarity.UNCOMMON, "Demon Imps and Hell Knights (A-Rank Gates). Abyssal gear.");
		DRAGON_SCALE = mat("dragon_scale", Rarity.RARE, "Dragonkin (S-Rank Gates). Abyssal gear.");

		INFERNAL_PLATE = mat("infernal_plate", Rarity.RARE, "Demon Legionnaires (Demon Wastes, Monarchs' Domain). Monarch gear.");
		HELLFIRE_FLETCHING = mat("hellfire_fletching", Rarity.RARE, "Hellfire Archers (Demon Wastes, Monarchs' Domain). Monarch gear.");
		ELVEN_FROSTWEAVE = mat("elven_frostweave", Rarity.RARE, "Ice Elf Archers (Frozen Kingdom, Monarchs' Domain). Monarch gear.");
		GIANT_HEARTICE = mat("giant_heartice", Rarity.EPIC, "Frost Giants (Frozen Kingdom, Monarchs' Domain). Monarch gear.");
		FALLEN_HALO_SHARD = mat("fallen_halo_shard", Rarity.RARE, "Fallen Angel Knights (Celestial Highlands, Monarchs' Domain). Monarch gear.");
		SERAPH_QUILL = mat("seraph_quill", Rarity.RARE, "Seraph Casters (Celestial Highlands, Monarchs' Domain). Monarch gear.");

		CRYSTAL_ANTLER = mat("crystal_antler", Rarity.UNCOMMON, "Prism Stags (Crystal Expanse, The Abyss).");
		AURORA_WOOL = mat("aurora_wool", Rarity.UNCOMMON, "Frost Yaks (Aurora Tundra, The Abyss).");
		SHROOM_BRISTLE = mat("shroom_bristle", Rarity.UNCOMMON, "Shroomhogs (Neon Fungal Forest, The Abyss).");
		VOID_SILK = mat("void_silk", Rarity.UNCOMMON, "Void Moths (Void Scar, The Abyss).");
		LUMEN_SHELL = mat("lumen_shell", Rarity.UNCOMMON, "Lumen Beetles (Neon Caverns, The Abyss).");
		EMBER_TUSK = mat("ember_tusk", Rarity.RARE, "Cinder Boars (Demon Wastes, Monarchs' Domain).");
		FROST_FEATHER = mat("frost_feather", Rarity.RARE, "Snow Owls (Frozen Kingdom, Monarchs' Domain).");
		STARLIGHT_HAIR = mat("starlight_hair", Rarity.RARE, "Star Steeds (Celestial Highlands, Monarchs' Domain).");

		PRISM_VENISON = food("prism_venison", 8, 0.8f, null, "Prism Stag meat. Filling.");
		YAK_STEAK = food("yak_steak", 9, 0.8f, new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 0), "Frost Yak. Resistance for 15 s.");
		GLOWCAP_PORK = food("glowcap_pork", 7, 0.7f, new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0), "Shroomhog. Night Vision for 60 s.");
		CINDER_HAM = food("cinder_ham", 9, 0.9f, new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0), "Cinder Boar, already roasted. Fire Resistance for 30 s.");

		RHINO_HIDE = mat("rhino_hide", Rarity.RARE, "Cinder Rhinos (Demon Wastes, Monarchs' Domain). Monarch gear.");
		MAMMOTH_TUSK = mat("mammoth_tusk", Rarity.RARE, "Glacier Mammoths (Frozen Kingdom, Monarchs' Domain). Monarch gear.");
		ASTRAL_FLEECE = mat("astral_fleece", Rarity.RARE, "Astral Rams (Celestial Highlands, Monarchs' Domain). Monarch gear.");
		STALKER_FANG = mat("stalker_fang", Rarity.RARE, "Ash Stalkers (Demon Wastes, Monarchs' Domain). Monarch gear.");
		PROWLER_PELT = mat("prowler_pelt", Rarity.RARE, "Rime Prowlers (Frozen Kingdom, Monarchs' Domain). Monarch gear.");
		RIFT_ESSENCE = mat("rift_essence", Rarity.EPIC, "Rift Hounds (Celestial Highlands, Monarchs' Domain). Monarch gear.");
		RHINO_BRISKET = food("rhino_brisket", 10, 0.9f, new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 0), "Cinder Rhino, seared in its own heat. Strength for 20 s.");
		MAMMOTH_SHANK = food("mammoth_shank", 12, 1.0f, new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0), "Glacier Mammoth. Feeds a whole party. Resistance for 30 s.");
		ASTRAL_MUTTON = food("astral_mutton", 8, 0.9f, new MobEffectInstance(MobEffects.REGENERATION, 120, 0), "Astral Ram. Regeneration for 6 s.");
		MOTH_NECTAR = food("moth_nectar", 4, 0.6f, new MobEffectInstance(MobEffects.SLOW_FALLING, 600, 0), "Void Moth nectar. Slow Falling for 30 s.");
		LUMEN_GRUB = food("lumen_grub", 5, 0.6f, new MobEffectInstance(MobEffects.NIGHT_VISION, 1800, 0), "Lumen Beetle grub. Night Vision for 90 s.");

		SHARD_SCUTE = mat("shard_scute", Rarity.UNCOMMON, "Shardbacks (Crystal Expanse, The Abyss). Abyssal gear.");
		STRIDER_SINEW = mat("strider_sinew", Rarity.UNCOMMON, "Void Striders (Void Scar, The Abyss). Abyssal gear.");
		LYNX_CLAW = mat("lynx_claw", Rarity.UNCOMMON, "Glass Lynxes (Crystal Expanse, The Abyss). Abyssal gear.");
		RIME_WOLF_FANG = mat("rime_wolf_fang", Rarity.UNCOMMON, "Rime Wolves (Aurora Tundra, The Abyss). Abyssal gear.");
		MANTIS_BLADE = mat("mantis_blade", Rarity.UNCOMMON, "Glow Mantises (Neon Fungal Forest, The Abyss). Abyssal gear.");
		RIFTMAW_TOOTH = mat("riftmaw_tooth", Rarity.RARE, "Riftmaws (Void Scar, The Abyss). Abyssal gear.");
		BEAR_HAUNCH = food("bear_haunch", 10, 0.9f, new MobEffectInstance(MobEffects.ABSORPTION, 600, 0), "Aurora Bear. Absorption for 30 s.");
		TOAD_LEG = food("toad_leg", 6, 0.7f, new MobEffectInstance(MobEffects.JUMP, 600, 1), "Spore Toad. Jump Boost II for 30 s.");
		STRIDER_FLANK = food("strider_flank", 8, 0.8f, new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 0), "Void Strider. Speed for 30 s.");
		SHARDBACK_EGG = food("shardback_egg", 6, 1.0f, new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1), "Shardback egg, boiled hard. Resistance II for 20 s.");

		FAMILY.put(ModEntities.GOBLIN, new Drop(() -> GOBLIN_FANG, 0.4f));
		FAMILY.put(ModEntities.GOBLIN_ARCHER, new Drop(() -> GOBLIN_FANG, 0.4f));
		FAMILY.put(ModEntities.BROOD_SPIDER, new Drop(() -> BROOD_SILK, 0.4f));
		FAMILY.put(ModEntities.SKELETON_WARRIOR, new Drop(() -> GRAVE_DUST, 0.4f));
		FAMILY.put(ModEntities.GHOUL, new Drop(() -> GRAVE_DUST, 0.4f));
		FAMILY.put(ModEntities.ORC_GRUNT, new Drop(() -> ORC_IRON, 0.35f));
		FAMILY.put(ModEntities.DEMON_IMP, new Drop(() -> DEMON_EMBER, 0.35f));
		FAMILY.put(ModEntities.HELL_KNIGHT, new Drop(() -> DEMON_EMBER, 0.35f));
		FAMILY.put(ModEntities.DRAGONKIN, new Drop(() -> DRAGON_SCALE, 0.3f));
		FAMILY.put(ModEntities.DRAGONKIN_ARCHER, new Drop(() -> DRAGON_SCALE, 0.3f));
		FAMILY.put(ModEntities.DEMON_LEGIONNAIRE, new Drop(() -> INFERNAL_PLATE, 0.35f));
		FAMILY.put(ModEntities.HELLFIRE_ARCHER, new Drop(() -> HELLFIRE_FLETCHING, 0.35f));
		FAMILY.put(ModEntities.ICE_ELF_ARCHER, new Drop(() -> ELVEN_FROSTWEAVE, 0.35f));
		FAMILY.put(ModEntities.FROST_GIANT, new Drop(() -> GIANT_HEARTICE, 0.5f));
		FAMILY.put(ModEntities.FALLEN_ANGEL_KNIGHT, new Drop(() -> FALLEN_HALO_SHARD, 0.35f));
		FAMILY.put(ModEntities.SERAPH_CASTER, new Drop(() -> SERAPH_QUILL, 0.35f));
		FAMILY.put(ModEntities.GLASS_LYNX, new Drop(() -> LYNX_CLAW, 0.45f));
		FAMILY.put(ModEntities.RIME_WOLF, new Drop(() -> RIME_WOLF_FANG, 0.4f));
		FAMILY.put(ModEntities.GLOW_MANTIS, new Drop(() -> MANTIS_BLADE, 0.45f));
		FAMILY.put(ModEntities.RIFTMAW, new Drop(() -> RIFTMAW_TOOTH, 0.5f));
		FAMILY.put(ModEntities.ASH_STALKER, new Drop(() -> STALKER_FANG, 0.45f));
		FAMILY.put(ModEntities.RIME_PROWLER, new Drop(() -> PROWLER_PELT, 0.45f));
		FAMILY.put(ModEntities.RIFT_HOUND, new Drop(() -> RIFT_ESSENCE, 0.4f));

		BOSS.put(ModEntities.GOBLIN_CHIEF, () -> GOBLIN_FANG);
		BOSS.put(ModEntities.SPIDER_QUEEN, () -> BROOD_SILK);
		BOSS.put(ModEntities.DEATH_KNIGHT, () -> GRAVE_DUST);
		BOSS.put(ModEntities.ORC_WARLORD, () -> ORC_IRON);
		BOSS.put(ModEntities.VASKAR, () -> DEMON_EMBER);
		BOSS.put(ModEntities.BEHEMOTH, () -> DRAGON_SCALE);
	}

	/** Called for every kill by a player (or their shadows). */
	public static void onKill(ServerPlayer killer, LivingEntity dead) {
		var r = dead.getRandom();
		boolean strong = dead.getTags().contains(Elites.TAG) || dead.hasEffect(MobEffects.GLOWING); // Elites and Gate Champions
		Drop drop = FAMILY.get(dead.getType());
		if (drop != null && (strong || r.nextFloat() < drop.chance)) dead.spawnAtLocation(new ItemStack(drop.item.get(), strong ? 2 + r.nextInt(2) : 1));
		var boss = BOSS.get(dead.getType());
		if (boss != null && dead.getTags().contains(Instances.MOB_TAG)) dead.spawnAtLocation(new ItemStack(boss.get(), 4 + r.nextInt(3)));
	}
}
