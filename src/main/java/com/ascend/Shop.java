package com.ascend;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** The System Shop (Status window, Shop tab). Spend Gold from kills, quests and dungeons. */
public final class Shop {
	private Shop() {}

	/** A shop line: name, price in Gold, and what it gives (null = a special effect handled in buy()). */
	public record Offer(String name, int price, Function<ServerPlayer, ItemStack> give) {}

	private static Offer item(String name, int price, Supplier<ItemStack> give) {
		return new Offer(name, price, p -> give.get());
	}

	private static ItemStack potion(Holder<Potion> potion) {
		return PotionContents.createItemStack(Items.POTION, potion);
	}

	private static ItemStack book(ServerPlayer p, ResourceKey<Enchantment> key, int level) {
		Holder<Enchantment> ench = p.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key);
		return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(ench, level));
	}

	private static ItemStack rockets(int count) {
		ItemStack s = new ItemStack(Items.FIREWORK_ROCKET, count);
		s.set(DataComponents.FIREWORKS, new Fireworks(3, List.of()));
		return s;
	}

	// Consumables, class weapons, keys and everyday essentials. Rare drops (shards, cores, essence, sigils,
	// diamonds and netherite) can't be bought: you earn them in The Abyss, Gates and the Monarchs' Domain.
	public static final List<Offer> OFFERS = List.of(
			item("Mana Potion (half MP)", 40, () -> new ItemStack(Gear.MANA_POTION)),
			item("Greater Mana Potion (full MP)", 100, () -> new ItemStack(Gear.GREATER_MANA_POTION)),
			item("Healing Elixir", 60, () -> new ItemStack(Gear.HEALING_ELIXIR)),
			item("Elixir of Fury (Strength II, Speed II)", 150, () -> new ItemStack(Gear.FURY_ELIXIR)),
			item("XP Scroll (+50% XP, 10 min)", 400, () -> new ItemStack(Gear.XP_SCROLL)),
			new Offer("Elixir of Growth (+1 stat point)", 1000, null),
			item("Hunter's Blade (Blade Master)", 500, () -> new ItemStack(Gear.WEAPONS.get("hunter_blade"))),
			item("Hunter's Staff (Archmage)", 500, () -> new ItemStack(Gear.WEAPONS.get("hunter_staff"))),
			item("Hunter's Dagger (Assassin)", 500, () -> new ItemStack(Gear.WEAPONS.get("hunter_dagger"))),
			item("Hunter's Scythe (Shadow Sovereign)", 500, () -> new ItemStack(Gear.WEAPONS.get("hunter_scythe"))),
			item("Instance Dungeon Key", 300, () -> new ItemStack(Content.DUNGEON_KEY)),
			item("Abyss Key (replacement)", 500, () -> new ItemStack(Content.ABYSS_KEY)),
			item("Monarch Key (replacement)", 3000, () -> new ItemStack(Content.MONARCH_KEY)),
			// ---- essentials
			item("Ender Pearl x4", 120, () -> new ItemStack(Items.ENDER_PEARL, 4)),
			item("Golden Apple", 150, () -> new ItemStack(Items.GOLDEN_APPLE)),
			item("Enchanted Golden Apple", 2500, () -> new ItemStack(Items.ENCHANTED_GOLDEN_APPLE)),
			item("Totem of Undying", 1500, () -> new ItemStack(Items.TOTEM_OF_UNDYING)),
			item("Bottle o' Enchanting x16", 300, () -> new ItemStack(Items.EXPERIENCE_BOTTLE, 16)),
			item("Golden Carrot x16", 150, () -> new ItemStack(Items.GOLDEN_CARROT, 16)),
			item("Steak x16", 60, () -> new ItemStack(Items.COOKED_BEEF, 16)),
			item("Torch x64", 40, () -> new ItemStack(Items.TORCH, 64)),
			item("Arrow x64", 80, () -> new ItemStack(Items.ARROW, 64)),
			item("Potion of Fire Resistance (8 min)", 150, () -> potion(Potions.LONG_FIRE_RESISTANCE)),
			item("Potion of Slow Falling (4 min)", 120, () -> potion(Potions.LONG_SLOW_FALLING)),
			item("Potion of Night Vision (8 min)", 100, () -> potion(Potions.LONG_NIGHT_VISION)),
			item("Potion of Water Breathing (8 min)", 100, () -> potion(Potions.LONG_WATER_BREATHING)),
			item("Recovery Compass (points to where you died)", 300, () -> new ItemStack(Items.RECOVERY_COMPASS)),
			item("Firework Rocket x16 (flight 3)", 200, () -> rockets(16)),
			item("Elytra", 5000, () -> new ItemStack(Items.ELYTRA)),
			item("Shulker Box", 1200, () -> new ItemStack(Items.SHULKER_BOX)),
			item("Ender Chest", 600, () -> new ItemStack(Items.ENDER_CHEST)),
			item("Obsidian x8", 200, () -> new ItemStack(Items.OBSIDIAN, 8)),
			item("Name Tag", 100, () -> new ItemStack(Items.NAME_TAG)),
			item("Saddle", 100, () -> new ItemStack(Items.SADDLE)),
			new Offer("Enchanted Book: Mending", 2000, p -> book(p, Enchantments.MENDING, 1)),
			new Offer("Enchanted Book: Unbreaking III", 800, p -> book(p, Enchantments.UNBREAKING, 3))
	);

	public static void buy(ServerPlayer p, int index) {
		if (index < 0 || index >= OFFERS.size()) return;
		Offer offer = OFFERS.get(index);
		PlayerData d = Progress.data(p);
		if (d.gold < offer.price()) {
			Fx.bar(p, "Not enough Gold (" + offer.price() + " needed)", Fx.RED);
			return;
		}
		d.gold -= offer.price();
		ItemStack stack = offer.give() == null ? ItemStack.EMPTY : offer.give().apply(p);
		if (offer.give() == null) d.points++; // Elixir of Growth
		if (!stack.isEmpty() && !p.getInventory().add(stack)) p.drop(stack, false);
		Fx.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
		Fx.bar(p, "Purchased: " + offer.name(), Fx.GOLD);
		Progress.sync(p);
	}
}
