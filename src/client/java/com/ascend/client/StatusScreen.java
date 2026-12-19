package com.ascend.client;

import com.ascend.Content;
import com.ascend.Forge;
import com.ascend.Formulas;
import com.ascend.Job;
import com.ascend.PlayerData;
import com.ascend.Shop;
import com.ascend.Titles;
import com.ascend.net.Payloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** The blue System window (press V): Status, Skills, Quest, Titles, Shop and Forge tabs. */
public class StatusScreen extends FitScreen {
	static final int W = 340, H = 300;
	final int BLUE = theme.accent(), WHITE = 0xFFFFFFFF, GREY = theme.muted();
	static final int GOLD = 0xFFFFC94A;
	private static final String[] TABS = {"Status", "Skills", "Quest", "Titles", "Shop", "Forge"};
	private static int tab = 0; // remembered between openings
	private static int page = 0;
	private static final int TITLES_PER_PAGE = 12, SHOP_PER_PAGE = 11, FORGE_PER_PAGE = 4;

	private record Toggle(Button button, BooleanSupplier active) {}

	private final List<Toggle> toggles = new ArrayList<>();
	private int left, top;
	private boolean confirmRespec = false;
	private final long opened = System.currentTimeMillis();
	private static int forgeCat = 0;
	private static boolean passivesPage = false; // 2.29: Skills tab shows skills or passives
	private static boolean finalPage = false;    // 2.35: Quest tab shows the Daily Quest or the Final Quest

	public StatusScreen() {
		super(Component.literal("Status"));
		if (ClientState.d.tutStep == 0) ClientPlayNetworking.send(new Payloads.SetOption(3, 0)); // 2.28 tutorial
	}

	private Button button(String label, int x, int y, int w, int h, Runnable action, BooleanSupplier active) {
		Button b = addRenderableWidget(new Ui.SysButton(x, y, w, h, label, action, BLUE, false));
		if (active != null) {
			toggles.add(new Toggle(b, active));
			b.active = active.getAsBoolean();
		}
		return b;
	}

	@Override
	protected void init() {
		fit(W, H);
		left = (vw - W) / 2;
		top = (vh - H) / 2;
		toggles.clear();
		int tw = (W - 16) / TABS.length;
		for (int i = 0; i < TABS.length; i++) {
			final int t = i;
			Ui.SysButton b = addRenderableWidget(new Ui.SysButton(left + 8 + i * tw, top + 8, tw - 2, 16, TABS[i], () -> {
				tab = t;
				page = 0;
				confirmRespec = false;
				clearWidgets();
				init();
			}, BLUE, true));
			b.selected = tab == i;
		}
		addRenderableWidget(new Ui.SysButton(left + W - 112, top - 14, 50, 12, "Guide", () -> Minecraft.getInstance().setScreen(new GuideScreen()), BLUE, false));
		addRenderableWidget(new Ui.SysButton(left + W - 58, top - 14, 58, 12, "Settings", () -> Minecraft.getInstance().setScreen(new SettingsScreen(this)), BLUE, false));
		PlayerData d = ClientState.d;
		switch (tab) {
			case 0 -> {
				for (int i = 0; i < 5; i++) {
					final int stat = i;
					button("+", left + W - 32, top + 112 + i * 22, 20, 18,
							() -> ClientPlayNetworking.send(new Payloads.SpendPoint(stat, Screen.hasShiftDown() ? 5 : 1)),
							() -> ClientState.d.points > 0);
				}
				button("x", left + 140, top + 244, 12, 12, () -> ClientPlayNetworking.send(new Payloads.Unequip(0)), () -> !ClientState.d.ring.isEmpty());
				button("x", left + W - 26, top + 244, 12, 12, () -> ClientPlayNetworking.send(new Payloads.Unequip(1)), () -> !ClientState.d.amulet.isEmpty());
				button("Auto", left + W - 32 - 44, top + 224, 40, 16,
						() -> ClientPlayNetworking.send(new Payloads.AutoAssign(true)),
						() -> ClientState.d.points > 0);
				button(confirmRespec ? "Confirm reset?" : "Reset points", left + 14, top + H - 26, 100, 18, () -> {
					if (confirmRespec) {
						ClientPlayNetworking.send(new Payloads.Respec(true));
						confirmRespec = false;
					} else confirmRespec = true;
					clearWidgets();
					init();
				}, () -> ClientState.d.spentPoints() > 0);
				if (d.level >= Formulas.JOB_CHANGE_LEVEL && d.job() == Job.NONE) {
					button("Job Change", left + W - 114, top + H - 26, 100, 18,
							() -> Minecraft.getInstance().setScreen(new ClassSelectScreen()), null);
				}
			}
			case 1 -> {
				Ui.SysButton b = addRenderableWidget(new Ui.SysButton(left + 14, top + 30, 56, 12, "Skills", () -> {
					passivesPage = false;
					clearWidgets();
					init();
				}, BLUE, true));
				b.selected = !passivesPage;
				Ui.SysButton b2 = addRenderableWidget(new Ui.SysButton(left + W - 70, top + 30, 56, 12, "Passives", () -> {
					passivesPage = true;
					clearWidgets();
					init();
				}, BLUE, true));
				b2.selected = passivesPage;
			}
			case 2 -> {
				Ui.SysButton b = addRenderableWidget(new Ui.SysButton(left + 14, top + H - 17, 56, 12, "Daily", () -> {
					finalPage = false;
					clearWidgets();
					init();
				}, BLUE, true));
				b.selected = !finalPage;
				Ui.SysButton b2 = addRenderableWidget(new Ui.SysButton(left + W - 84, top + H - 17, 70, 12, "Final Quest", () -> {
					finalPage = true;
					clearWidgets();
					init();
				}, 0xFFFF3CC8, true));
				b2.selected = finalPage;
			}
			case 3 -> {
				int y = top + 44;
				for (int i = page * TITLES_PER_PAGE; i < Math.min(Titles.ALL.size(), (page + 1) * TITLES_PER_PAGE); i++) {
					Titles.Title t = Titles.ALL.get(i);
					final String id = t.id();
					button(id.equals(d.title) ? "Remove" : "Equip", left + W - 62, y, 50, 14, () -> {
						ClientPlayNetworking.send(new Payloads.EquipTitle(id.equals(ClientState.d.title) ? "" : id));
						ClientState.d.title = id.equals(ClientState.d.title) ? "" : id;
						clearWidgets();
						init();
					}, () -> ClientState.d.titles.contains(id));
					y += 18;
				}
				pager(Titles.ALL.size(), TITLES_PER_PAGE);
			}
			case 4 -> {
				int y = top + 46;
				for (int i = page * SHOP_PER_PAGE; i < Math.min(Shop.OFFERS.size(), (page + 1) * SHOP_PER_PAGE); i++) {
					final int index = i;
					button("Buy", left + W - 52, y, 40, 14, () -> ClientPlayNetworking.send(new Payloads.Buy(index)),
							() -> ClientState.d.gold >= Shop.OFFERS.get(index).price());
					y += 19;
				}
				pager(Shop.OFFERS.size(), SHOP_PER_PAGE);
			}
			case 5 -> {
				int cw = (W - 28) / Forge.CATEGORIES.length;
				for (int c = 0; c < Forge.CATEGORIES.length; c++) {
					final int cat = c;
					Ui.SysButton b = addRenderableWidget(new Ui.SysButton(left + 14 + c * cw, top + 44, cw - 2, 14, Forge.CATEGORIES[c], () -> {
						forgeCat = cat;
						page = 0;
						clearWidgets();
						init();
					}, 0xFFB07CFF, true));
					b.selected = forgeCat == c;
				}
				List<Integer> list = Forge.inCategory(forgeCat);
				int y = top + 64;
				for (int k = page * FORGE_PER_PAGE; k < Math.min(list.size(), (page + 1) * FORGE_PER_PAGE); k++) {
					final int index = list.get(k);
					button("Forge", left + W - 56, y + 8, 44, 16, () -> ClientPlayNetworking.send(new Payloads.ForgeItem(index)),
							() -> Minecraft.getInstance().player != null && Forge.canAfford(Minecraft.getInstance().player, Forge.RECIPES.get(index)));
					y += 36;
				}
				pager(list.size(), FORGE_PER_PAGE);
			}
			default -> { }
		}
	}

	/** Previous / Next page buttons at the bottom of the panel. */
	private void pager(int total, int perPage) {
		int pages = (total + perPage - 1) / perPage;
		if (page >= pages) page = Math.max(0, pages - 1);
		if (pages <= 1) return;
		button("< Prev", left + 14, top + H - 22, 50, 16, () -> {
			page--;
			clearWidgets();
			init();
		}, () -> page > 0);
		button("Next >", left + W - 64, top + H - 22, 50, 16, () -> {
			page++;
			clearWidgets();
			init();
		}, () -> page < pages - 1);
	}

	private void pageLabel(GuiGraphics g, int total, int perPage) {
		int pages = (total + perPage - 1) / perPage;
		if (pages > 1) g.drawCenteredString(font, "Page " + (page + 1) + " / " + pages, left + W / 2, top + H - 18, GREY);
	}

	@Override
	public void tick() {
		for (Toggle t : toggles) t.button().active = t.active().getAsBoolean();
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(g, mouseX, mouseY, partialTick);
		Ui.window(g, font, left, top, W, H);
		String who = minecraft != null && minecraft.player != null ? minecraft.player.getName().getString() : "";
		g.drawString(font, who, left + 62, top - 10, Ui.alpha(0x88, GREY));
		g.fillGradient(left + 8, top + 26, left + W / 2, top + 27, Ui.alpha(0x10, BLUE), Ui.alpha(0xAA, BLUE));
		g.fillGradient(left + W / 2, top + 26, left + W - 8, top + 27, Ui.alpha(0xAA, BLUE), Ui.alpha(0x10, BLUE));
	}

	@Override
	protected void renderScaled(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderScaled(g, mouseX, mouseY, partialTick);
		if (minecraft == null || minecraft.player == null) return;
		switch (tab) {
			case 0 -> renderStatus(g);
			case 1 -> renderSkills(g);
			case 2 -> renderQuest(g);
			case 3 -> renderTitles(g);
			case 4 -> renderShop(g);
			default -> renderForge(g);
		}
	}

	@Override
	protected void renderUnscaled(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		// the character portrait is scissored, which works in real screen pixels, so it's drawn outside the scaling
		if (tab != 0 || minecraft == null || minecraft.player == null) return;
		int px = left + W - 92, py = top + 40, pw = 78, ph = 66;
		InventoryScreen.renderEntityInInventoryFollowsMouse(g, real(px + 2), real(py + 2), real(px + pw - 2), real(py + ph - 2),
				Math.max(8, real(28)), 0.0625f, mouseX, mouseY, minecraft.player);
	}

	private static String accName(String id) {
		var acc = com.ascend.Gear.accessory(id);
		return acc == null ? "none" : new net.minecraft.world.item.ItemStack(acc).getHoverName().getString();
	}

	private void heading(GuiGraphics g, String text) {
		Ui.glowText(g, font, text, left + W / 2, top + 32, BLUE);
	}

	// ---------------------------------------------------------------- Status tab

	private void renderStatus(GuiGraphics g) {
		PlayerData d = ClientState.d;
		var player = minecraft.player;
		int c1 = left + 14, c2 = left + 150;
		heading(g, "STATUS");
		// portrait: your character, following the mouse
		int px = left + W - 92, py = top + 40, pw = 78, ph = 66;
		Ui.panel(g, px, py, pw, ph, d.job() == Job.NONE ? BLUE : d.job().color, 0.9f);

		g.drawString(font, "Name: " + player.getName().getString(), c1, top + 46, WHITE);
		g.drawString(font, "Level: " + d.level, c2, top + 46, WHITE);
		g.drawString(font, "Rank: ", c1, top + 58, WHITE);
		g.drawString(font, Formulas.rank(d.level), c1 + font.width("Rank: "), top + 58, Formulas.rankColor(d.level));
		g.drawString(font, "Job: ", c2, top + 58, WHITE);
		g.drawString(font, d.job().displayName, c2 + font.width("Job: "), top + 58, d.job().color);
		Titles.Title title = Titles.byId(d.title);
		g.drawString(font, "Title: " + (title == null ? "None" : title.name()), c1, top + 70, title == null ? GREY : GOLD);
		g.drawString(font, "Gold: " + d.gold, c2, top + 70, 0xFFE8C468);
		g.drawString(font, "HP: " + (int) Math.ceil(player.getHealth()) + " / " + (int) player.getMaxHealth(), c1, top + 82, 0xFFFF8080);
		g.drawString(font, "MP: " + (int) d.mana + " / " + (int) d.maxMana(), c2, top + 82, 0xFF9FDFFF);
		int need = Formulas.xpToNext(d.level);
		g.drawString(font, "XP " + d.xp + " / " + need, c1, top + 94, GREY);
		Ui.bar(g, c2, top + 96, W - 100 - 150 - 6, 4, d.xp / (float) need, GOLD);

		for (int i = 0; i < 5; i++) {
			int y = top + 112 + i * 22;
			int base = d.base(i), total = Formulas.stat(d, i);
			g.drawString(font, Component.literal(Formulas.STAT_NAMES[i]).withStyle(ChatFormatting.BOLD), c1, y, WHITE);
			g.drawString(font, total + (total != base ? "  (+" + (total - base) + ")" : ""), c1 + 84, y, BLUE);
			// 2.40: the next point's worth, so diminishing returns are visible
			int next = (int) Math.round((Formulas.eff(total + 1) - Formulas.eff(total)) * 100);
			if (total > 0) g.drawString(font, "next point: " + next + "%", c1 + 150, y, next >= 70 ? 0xFF6BFF8E : next >= 45 ? 0xFFFFC94A : 0xFFFF9A6B);
			g.drawString(font, describe(d, i), c1, y + 10, GREY);
		}
		g.drawString(font, "Points: " + d.points, c1, top + 226, d.points > 0 ? GOLD : WHITE);
		g.drawString(font, font.plainSubstrByWidth("Ring: " + accName(d.ring), 122), c1, top + 246, d.ring.isEmpty() ? GREY : 0xFFE8C468);
		g.drawString(font, font.plainSubstrByWidth("Amulet: " + accName(d.amulet), 150), c1 + 150, top + 246, d.amulet.isEmpty() ? GREY : 0xFFE8C468);
		g.drawString(font, "Shift-click + for 5", c1 + 80, top + 226, 0xFF667788);
		if (d.level >= Formulas.JOB_CHANGE_LEVEL && d.job() == Job.NONE) {
			g.drawString(font, "[Job Change Quest available]", c1, top + 240, 0xFFB07CFF);
		} else if (d.job() != Job.NONE) {
			g.drawString(font, "Class passive: " + d.job().passive, c1, top + 240, GREY);
		}
		if (confirmRespec) g.drawString(font, "Refunds all spent points.", c1, top + 256, 0xFFFF8080);
	}

	private String describe(PlayerData d, int stat) {
		int v = Formulas.stat(d, stat);
		return switch (stat) {
			case 0 -> String.format("+%.1f attack damage, stronger physical skills", Formulas.strDamage(v));
			case 1 -> String.format("+%d%% speed, +%d%% attack speed", Math.round(Formulas.agiSpeed(v) * 100), Math.round(Formulas.agiAttackSpeed(v) * 100));
			case 2 -> String.format("+%d max health", (int) Formulas.vitHealth(v, d.level));
			case 3 -> String.format("%.1f MP/s, -%d%% cooldowns, stronger magic", Formulas.manaRegenPerSec(d), Math.round(Formulas.intCooldownCut(v) * 100));
			default -> String.format("%d%% crit chance, crits deal +%d%% damage", Math.round(Formulas.critChance(v) * 100),
					Math.round((com.ascend.Passives.critBonus(d) + Formulas.critDamage(v)) * 100));
		};
	}

	// ---------------------------------------------------------------- Skills tab

	private void renderSkills(GuiGraphics g) {
		if (passivesPage) {
			renderPassives(g);
			return;
		}
		PlayerData d = ClientState.d;
		heading(g, "SKILLS");
		int x = left + 14, y = top + 46;
		for (int i = 0; i < Formulas.SLOTS; i++) {
			boolean unlocked = Formulas.unlocked(d, i);
			String key = AscendClient.keyName(AscendClient.SKILL_KEYS[i]);
			g.fill(x - 2, y - 2, x + 18, y + 18, 0xAA000000);
			g.renderOutline(x - 2, y - 2, 20, 20, unlocked ? BLUE : 0xFF333A44);
			Ui.drawIcon(g, Ui.iconId(d, i), x, y, 16, unlocked ? 1f : 0.5f);
			g.drawString(font, "[" + key + "] " + Formulas.skillName(d, i), x + 24, y, unlocked ? 0xFF6BFF8E : GREY);
			String state;
			if (!unlocked) {
				state = (i >= Formulas.SKILL_A && i <= Formulas.ULTIMATE && d.job() == Job.NONE) ? "Needs a class" : "Unlocks at Lv " + Formulas.unlockLevel(i);
			} else {
				state = i == Formulas.ULTIMATE
						? (d.awaken > 0 ? "AWAKENED, Burst " + (int) d.burst + "%" : "Gauge " + (int) d.ult + "%")
						: Formulas.manaCost(d, i) + " MP, " + Formulas.seconds(Formulas.cooldownTicks(d, i)) + " cooldown";
			}
			g.drawString(font, state, left + W - 14 - font.width(state), y, unlocked ? BLUE : 0xFF667788);
			g.drawWordWrap(font, Component.literal(Formulas.skillDescription(d, i)), x + 24, y + 11, W - 52, GREY);
			y += i == Formulas.ULTIMATE ? 46 : 36;
		}
		g.drawString(font, "Passive: Limit Break (Lv " + Formulas.LIMIT_BREAK_LEVEL + ")", x, y, d.level >= Formulas.LIMIT_BREAK_LEVEL ? 0xFFFF6B6B : GREY);
		g.drawWordWrap(font, Component.literal("Below 25% health: Strength II, Speed II, Regeneration II, Resistance for 12s. 3 min cooldown."), x + 8, y + 11, W - 36, GREY);
		if (d.job() == Job.SHADOW) {
			g.drawString(font, "Shadow army: " + d.shadows.size() + "/" + (Formulas.shadowCapacity(d.level) + d.echoesAbsorbed * 2), x, y + 34, 0xFF8A5CFF);
		}
	}

	/** 2.29: the class passive, Limit Break, and the three rank passives (Lv 40 / 60 / 80). */
	private void renderPassives(GuiGraphics g) {
		PlayerData d = ClientState.d;
		heading(g, "PASSIVES");
		int x = left + 14, y = top + 50, wrap = W - 36;
		Job job = d.job();
		g.drawString(font, "Class: " + (job == Job.NONE ? "none yet" : job.displayName), x, y, job == Job.NONE ? GREY : job.color);
		if (job != Job.NONE) g.drawString(font, job.passive, x + 8, y + 11, GREY);
		y += 28;
		boolean lb = d.level >= Formulas.LIMIT_BREAK_LEVEL;
		g.drawString(font, "Limit Break  (Lv " + Formulas.LIMIT_BREAK_LEVEL + ")", x, y, lb ? 0xFFFF6B6B : GREY);
		g.drawWordWrap(font, Component.literal("Below 25% health: Strength II, Speed II, Regeneration II, Resistance for 12 s. 3 min cooldown."), x + 8, y + 11, wrap, GREY);
		y += 34;
		String[] ranks = {"A-Rank", "S-Rank", "National Level"};
		for (int i = 0; i < 3; i++) {
			boolean on = com.ascend.Passives.has(d, job, i);
			String name = job == Job.NONE ? "Rank passive" : com.ascend.Passives.name(job, i);
			g.fill(x - 4, y - 3, x - 2, y + 30, on ? GOLD : 0xFF333A44);
			g.drawString(font, name, x, y, on ? GOLD : WHITE);
			String state = on ? "Active" : ranks[i] + ", Lv " + com.ascend.Passives.LEVELS[i];
			g.drawString(font, state, left + W - 14 - font.width(state), y, on ? 0xFF6BFF8E : 0xFF667788);
			g.drawWordWrap(font, Component.literal(com.ascend.Passives.desc(job, i)), x + 8, y + 11, wrap, on ? 0xFFC8D8E8 : GREY);
			y += 42;
		}
	}

	// ---------------------------------------------------------------- Quest tab

	private void renderQuest(GuiGraphics g) {
		if (finalPage) {
			renderFinalQuest(g);
			return;
		}
		PlayerData d = ClientState.d;
		heading(g, "DAILY QUEST: TRAINING TO BECOME STRONG");
		int x = left + 14, y = top + 50, barX = left + 170, barW = W - 184;
		y = questRow(g, x, y, barX, barW, "Kill monsters", d.questKills, Formulas.questKills(d.level));
		y = questRow(g, x, y, barX, barW, "Run (meters)", (int) d.questMeters, Formulas.questMeters(d.level));
		y = questRow(g, x, y, barX, barW, "Mine blocks", d.questBlocks, Formulas.questBlocks(d.level));
		y += 6;
		if (d.questDone) {
			g.drawString(font, "Completed! Come back tomorrow.", x, y, 0xFF6BFF8E);
		} else {
			g.drawString(font, "Reward: XP, 3 stat points, 100 Gold, full recovery.", x, y, GOLD);
			if (ClientState.penalty) g.drawString(font, "Warning: ignoring it sends you to the Penalty Zone.", x, y + 12, 0xFFFF8080);
		}
		long left24 = 24000 - (ClientState.dayTime % 24000);
		long secs = left24 / 20;
		g.drawString(font, String.format("New quest in %d:%02d (next Minecraft day)", secs / 60, secs % 60), x, y + 26, GREY);

		y += 50;
		g.drawString(font, Component.literal("RECORDS").withStyle(ChatFormatting.BOLD), x, y, BLUE);
		y += 14;
		String[] lines = {
				"Monsters killed: " + d.kills, "Daily quests done: " + d.questsCompleted,
				"Gates cleared: " + d.gatesCleared, "Red Gates cleared: " + d.redGatesCleared,
				"Dungeon bosses: " + d.bossKills, "Penalty Zones survived: " + d.penaltiesSurvived,
				"Rival wins: " + d.rivalWins + " / 4", "Overdrive used: " + d.overdriveUses,
				"Best kill combo: " + d.bestCombo, "Shadow army: " + d.shadows.size(),
				"Monarchs slain: " + Integer.bitCount(d.monarchsSlain) + " / 3",
				"Best Monarch: " + (d.monarchBestTier == 0 ? "-" : "\u2605" + d.monarchBestTier),
				"Best S-Rank Gate: " + (d.gateBestTier == 0 ? "-" : "\u2605" + d.gateBestTier)};
		for (int i = 0; i < lines.length; i++) {
			g.drawString(font, lines[i], x + (i % 2) * 160, y + (i / 2) * 12, WHITE);
		}
	}

	/** 2.35: the Final Quest - every great threat, then the Rift Throne, then the Calamity cycle. */
	private void renderFinalQuest(GuiGraphics g) {
		PlayerData d = ClientState.d;
		heading(g, "FINAL QUEST: THE RIFT CALAMITY");
		int x = left + 14, y = top + 50;
		int done = com.ascend.FinalQuest.done(d), all = com.ascend.FinalQuest.REQS.length;
		g.drawString(font, "Defeat every great threat of this world. There is no time limit.", x, y, GREY);
		y += 14;
		for (com.ascend.FinalQuest.Req r : com.ascend.FinalQuest.REQS) {
			boolean ok = r.done().test(d);
			String prog = r.progress().apply(d);
			g.drawString(font, (ok ? "\u2714 " : "\u25CB ") + r.label(), x, y, ok ? 0xFF6BFF8E : WHITE);
			if (!prog.isEmpty()) g.drawString(font, prog, left + W - 14 - font.width(prog), y, ok ? 0xFF6BFF8E : GREY);
			y += 13;
		}
		Ui.bar(g, x, y + 2, W - 28, 4, done / (float) all, done == all ? 0xFFFF3CC8 : BLUE);
		y += 14;
		if (!d.calamityUnlocked) {
			g.drawString(font, done + " / " + all + " done. Reward: the way to the Rift Throne.", x, y, GOLD);
		} else if (!d.throneConquered) {
			g.drawWordWrap(font, Component.literal("UNLOCKED. Right-click the Calamity Key when you are ready: a Calamity Gate opens nearby. "
					+ "Walk toward the throne to wake Kamish. You can leave through the portal any time."), x, y, W - 28, 0xFFFF3CC8);
		} else {
			g.drawString(font, "\u2605 Conqueror of the Rift Throne", x, y, GOLD);
			g.drawString(font, "Kamish returns every " + com.ascend.WorldBoss.CYCLE_LEVELS + " levels, stronger each time.", x, y + 12, GREY);
			String next = d.calamityPending ? "It is coming for you now (in the Overworld)." : "Next return: Lv " + d.nextCalamityLevel + "  (Tier " + (d.calamityTier + 2) + ")";
			g.drawString(font, next, x, y + 24, 0xFFFF3CC8);
		}
	}

	private int questRow(GuiGraphics g, int x, int y, int barX, int barW, String label, int have, int need) {
		boolean done = have >= need;
		g.drawString(font, (done ? "✔ " : "") + label + "  " + Math.min(have, need) + " / " + need, x, y, done ? 0xFF6BFF8E : WHITE);
		Ui.bar(g, barX, y + 2, barW, 4, have / (float) need, done ? 0xFF6BFF8E : BLUE);
		return y + 16;
	}

	// ---------------------------------------------------------------- Titles tab

	private void renderTitles(GuiGraphics g) {
		PlayerData d = ClientState.d;
		heading(g, "TITLES  (" + d.titles.size() + "/" + Titles.ALL.size() + ", equip one for bonus stats)");
		int y = top + 47;
		for (int i = page * TITLES_PER_PAGE; i < Math.min(Titles.ALL.size(), (page + 1) * TITLES_PER_PAGE); i++) {
			Titles.Title t = Titles.ALL.get(i);
			boolean has = d.titles.contains(t.id());
			boolean equipped = t.id().equals(d.title);
			int color = equipped ? GOLD : has ? WHITE : 0xFF667788;
			g.drawString(font, (equipped ? "» " : "") + t.name(), left + 14, y, color);
			String info = has ? Titles.bonusText(t) : t.howToEarn();
			g.drawString(font, info, left + 140, y, has ? BLUE : 0xFF667788);
			y += 18;
		}
		pageLabel(g, Titles.ALL.size(), TITLES_PER_PAGE);
	}

	// ---------------------------------------------------------------- Shop tab

	private void renderShop(GuiGraphics g) {
		heading(g, "SYSTEM SHOP    Gold: " + ClientState.d.gold);
		int y = top + 49;
		for (int i = page * SHOP_PER_PAGE; i < Math.min(Shop.OFFERS.size(), (page + 1) * SHOP_PER_PAGE); i++) {
			Shop.Offer o = Shop.OFFERS.get(i);
			g.drawString(font, o.name(), left + 14, y, WHITE);
			String price = o.price() + " G";
			g.drawString(font, price, left + W - 62 - font.width(price), y, ClientState.d.gold >= o.price() ? 0xFFE8C468 : 0xFF886644);
			y += 19;
		}
		pageLabel(g, Shop.OFFERS.size(), SHOP_PER_PAGE);
	}

	// ---------------------------------------------------------------- Forge tab

	private void renderForge(GuiGraphics g) {
		heading(g, "SYSTEM FORGE");
		var inv = minecraft.player.getInventory();
		List<Integer> list = Forge.inCategory(forgeCat);
		int y = top + 64;
		for (int k = page * FORGE_PER_PAGE; k < Math.min(list.size(), (page + 1) * FORGE_PER_PAGE); k++) {
			Forge.Recipe r = Forge.RECIPES.get(list.get(k));
			var stack = new net.minecraft.world.item.ItemStack(r.base().get());
			g.renderItem(stack, left + 14, y + 4);
			g.drawString(font, r.name(), left + 36, y + 1, r.color());
			int costColor = Forge.canAfford(minecraft.player, r) ? 0xFF6BFF8E : 0xFF886666;
			String cost = "Cost: " + Forge.costText(r);
			int maxW = W - 110;
			if (font.width(cost) <= maxW) {
				g.drawString(font, font.plainSubstrByWidth(r.effects(), maxW), left + 36, y + 11, GREY);
				g.drawString(font, cost, left + 36, y + 21, costColor);
			} else { // long recipes: the cost takes both lines
				String first = font.plainSubstrByWidth(cost, maxW);
				int cut = first.lastIndexOf(", ");
				if (cut > 0) first = first.substring(0, cut + 1);
				g.drawString(font, first, left + 36, y + 11, costColor);
				g.drawString(font, font.plainSubstrByWidth("  " + cost.substring(first.length()).trim(), maxW), left + 36, y + 21, costColor);
			}
			y += 36;
		}
		String have = inv.countItem(Content.ABYSS_SHARD) + " Shards  " + inv.countItem(Content.MONSTER_CORE) + " Cores  "
				+ inv.countItem(Content.AWAKENING_ESSENCE) + " Essence  " + inv.countItem(com.ascend.Gear.PRISMATIC_CORE) + " Prismatic  "
				+ inv.countItem(Content.MONARCH_SIGIL) + " Sigils";
		g.drawCenteredString(font, have, left + W / 2, top + H - 32, GREY);
		pageLabel(g, list.size(), FORGE_PER_PAGE);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (AscendClient.statusKey.matches(keyCode, scanCode)) {
			onClose();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
