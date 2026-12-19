package com.ascend.client;

import com.ascend.Formulas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.28: the Hunter's Guide (H). Chapters on the left, the page on the right (scroll with the mouse wheel).
 * Lines starting with "## " are sub-headings, "- " are bullets. Key names follow the player's own bindings.
 */
public class GuideScreen extends FitScreen {
	private static final int W = 384, H = 272, NAV = 104;
	private final int BLUE = theme.accent(), WHITE = theme.text(), GREY = theme.muted();
	static final int GOLD = 0xFFFFC94A;
	private static int chapter = 0;
	private int left, top;
	private double scroll;
	private final List<Line> lines = new ArrayList<>();
	private final long opened = System.currentTimeMillis();

	private record Line(FormattedCharSequence text, int color, int indent, int gapBefore) {}

	private record Chapter(String name, String[] body) {}

	public GuideScreen() {
		super(Component.literal("Hunter's Guide"));
		if (ClientState.d.tutStep == 1) net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.ascend.net.Payloads.SetOption(3, 1)); // tutorial
	}

	private static String k(net.minecraft.client.KeyMapping key) {
		return AscendClient.keyName(key);
	}

	private static Chapter[] chapters() {
		String status = k(AscendClient.statusKey), dash = k(AscendClient.dashKey), army = k(AscendClient.armyKey), info = k(AscendClient.infoKey);
		String od = k(AscendClient.SKILL_KEYS[Formulas.OVERDRIVE]), a = k(AscendClient.SKILL_KEYS[Formulas.SKILL_A]),
				b = k(AscendClient.SKILL_KEYS[Formulas.SKILL_B]), c = k(AscendClient.SKILL_KEYS[Formulas.ULTIMATE]),
				auth = k(AscendClient.SKILL_KEYS[Formulas.AUTHORITY]);
		return new Chapter[]{
				new Chapter("Getting started", new String[]{
						"You have been chosen as a Player. Monsters give you XP, levels make you stronger, and the System gives you quests, skills and rewards.",
						"## Your screen",
						"- Top left: your level and rank. Press " + info + " to see the full info panel for a few seconds.",
						"- Above the hotbar: health and MP (mana, the blue bar).",
						"- Right of the hotbar: the skill bar with your " + a + " " + b + " " + c + " " + od + " " + auth + " skills.",
						"- Right side: the current System Tutorial step (hide it in Settings).",
						"## First things to do",
						"- Press " + status + " for the Status window, and " + k(AscendClient.achievementsKey) + " for your Achievements (Common to Mythic).",
						"- Kill monsters to level up. Each level gives 5 stat points and fully heals you.",
						"- Do the Daily Quest every Minecraft day.",
						"- Follow a light beam in the sky to your first Gate.",
				}),
				new Chapter("Stats", new String[]{
						"Spend points in the Status window (" + status + "): press + next to a stat (Shift for 5), or Auto for a build that suits your class. \"Reset points\" refunds them any time.",
						"- Strength: attack damage and physical skills.",
						"- Agility: move and attack speed, longer Overdrive, a longer dash.",
						"- Vitality: max health.",
						"- Intelligence: max mana, mana regen, shorter cooldowns, magic damage.",
						"- Sense: crit chance. Crits deal +50%.",
						"## Ranks",
						"E (Lv 1), D (Lv 8), C (Lv 15), B (Lv 25), A (Lv 40), S (Lv 60), National Level (Lv 80). Gates, keys and events open up as your rank rises.",
				}),
				new Chapter("Mana and skills", new String[]{
						"Your sword still matters, but skills are where the power is. Skills cost MP: the blue bar above your hotbar. It refills by itself (faster with Intelligence).",
						"## Your skills",
						"- " + od + " Overdrive (Lv 5): a speed burst that grows with your level.",
						"- " + a + " class skill A (after the Job Change at Lv 10).",
						"- " + b + " class skill B (Lv 15).",
						"- " + c + " Ultimate (Lv 25): no mana; it charges a gold gauge as you fight.",
						"- " + auth + " Ruler's Authority (Lv 30): lift every enemy around you, then slam them down.",
						"The skill bar shows each skill's cooldown, its MP cost (red when you can't afford it) and a lock with the level it unlocks at.",
						"## Getting mana back",
						"- Mana Shards (from Mana Ore): right-click for +20 MP.",
						"- Mana Potions (glass bottle + 3 shards) and Mana Crystals (full mana).",
						"## Limit Break (Lv 20, passive)",
						"Below 25% health you get Strength, Speed, Regeneration and Resistance for 12 s, every 3 minutes. The screen edges glow red.",
				}),
				new Chapter("Dodging", new String[]{
						"Press " + dash + " to dash the way you're moving (forward if you stand still). It costs 5 MP, has a 1.5 s cooldown, and you can't be hit during the dash.",
						"## Perfect Dodge",
						"Dash right as an attack lands. If it would have hit you, time slows for a moment, the dash's mana comes back, and your next hit within 3 seconds is a sure crit.",
						"Watch for bosses' glowing warning circles: dash out of them as the hit comes down.",
				}),
				new Chapter("Classes", new String[]{
						"At Lv 10 open the Status window and press Job Change. Pick a class, then survive the 3-wave Temple of Trials.",
						"- Blade Master: Dash Slash, Thousand Cuts, Heaven Splitter. +15% damage.",
						"- Archmage: Flame Lance, Chain Lightning, Meteor. +30% mana, faster regen.",
						"- Assassin: Stealth (first hit x3), Shadow Step, Phantom Dance. Backstabs +80%.",
						"- Shadow Sovereign: Arise raises the monsters you kill as your shadow soldiers. Shadow Exchange summons or recalls them, and " + army + " opens the Shadow Army screen.",
						"Want another class? /ascend job reset, then take the trial again.",
						"## Rank passives",
						"Each class gets three more passives: at A-Rank (Lv 40), S-Rank (Lv 60) and National Level (Lv 80). See them in Status > Skills > Passives.",
						"## Awakening",
						"Your Ultimate (" + c + ") gauge fills as you fight. When it's full you can awaken for a burst of power and a finisher.",
				}),
				new Chapter("Daily Quest", new String[]{
						"Every Minecraft day: kill monsters, run, and mine blocks. Check it in Status > Quest.",
						"Finishing it gives XP, 3 stat points, 100 Gold and full health.",
						"## The Penalty Zone",
						"Skip it after playing at least 15 minutes of that day and the System drags you into the Penalty Zone: survive 90 seconds. An op can turn this off with /ascend config penalty false.",
				}),
				new Chapter("Gates", new String[]{
						"Gates are portals to dungeons. In the Overworld one opens 120-250 blocks away every so often, with a beam of light in the sky in its rank colour (blue E to gold S, red for Red Gates).",
						"- Gate Compass (a compass with 4 Mana Shards): hold it and an arrow points to the nearest Gate.",
						"- Walk into the portal. Each room locks until you clear it, then the boss waits at the end.",
						"- Clearing it gives XP, Gold and chests, and an exit portal opens.",
						"- A fatal blow inside a Gate doesn't kill you: the System pulls you out at low health and you keep your items.",
						"## Kinds of Gates",
						"- Red Gates lock you in, are tougher, and pay double.",
						"- Infernal Gates open in the Nether from Lv 15: demons, and x1.5 rewards.",
						"- Leave a Gate open for 3 days and its monsters break out (Dungeon Break).",
						"- An Instance Dungeon Key (Shop) opens a Gate of your rank right in front of you.",
						"A closed Gate leaves a crater of Gate Scar Stone with Mana Ore in it.",
				}),
				new Chapter("Hunter Association", new String[]{
						"Some villages have a Hunter Association office. Talk to its staff:",
						"- Clerk: three bounties a day for Gold and XP. Claim them at any Clerk.",
						"- Appraiser: buys your monster materials and appraises the gear in your hand.",
						"- Rank Examiner: certifies your rank once you've reached it, with a reward per rank.",
						"## Other hunters",
						"Parties of hunters wander the Overworld. Right-click one for rumours (the nearest Gate, shrines, lost camps) or to hire them for 10 minutes. From Lv 30 some parties are rogues that hunt you.",
				}),
				new Chapter("The Overworld", new String[]{
						"- Gate-touched monsters: at night about 1 in 4 zombies, skeletons, spiders and creepers glow with blue cracks. Tougher, but x1.5 XP and Gold and they can drop Mana Shards.",
						"- Red Moon: about one night in ten the moon turns red. Gates surge, crimson monsters keep coming, and kills pay +50%. Survive till dawn for a reward.",
						"- System shrines: right-click the Monolith for a 5-minute blessing and +1 stat point (first 10 shrines).",
						"- Abandoned Hunter camps: a supply chest, and monsters crawl out of the Gate Scar when you arrive.",
						"- The Double Dungeon (Lv 30+): a rare temple deep underground. Obey the Commandments: kneel (sneak) on the prayer tiles, hit the musicians in the order they play, and survive the statues.",
						"- Your rival, Ren, challenges you at Lv 12, 25, 40 and 60.",
				}),
				new Chapter("Gear and Gold", new String[]{
						"Gold comes from kills, quests, bounties and Gates.",
						"- Shop (Status > Shop): potions, totems, stat elixirs, Dungeon Keys and the realm keys.",
						"- Forge (Status > Forge): turn monster materials into weapons, armour, relics and accessories beyond vanilla limits.",
						"- Accessories: a ring and an amulet slot in the Status tab.",
						"- Titles (Status > Titles): earned by playing; equip one for bonus stats.",
						"- Trophies: bosses drop statues of themselves for your base.",
				}),
				new Chapter("The Abyss", new String[]{
						"At Lv 15 the System gives you the Abyss Key (also in the Shop). Right-click it to open an Abyss Gate, then walk in.",
						"An open alien land under an aurora sky. Monsters are much tougher (one in five is an Elite) and give 3x XP and Gold.",
						"- Abyssal Ore (diamond pickaxe) gives Abyss Shards for the Forge.",
						"- Each biome's monsters drop their own material for relic weapons and Abyssal gear.",
						"- Boss lairs hide across the land.",
						"- Each land has a rarer variant: Prism Shardlands, Rift Glacier, Glowcap Grove and Bone Hollows.",
				}),
				new Chapter("The Domain", new String[]{
						"At Lv 50 you receive the Monarch Key. It opens a gate to the Monarchs' Domain: floating islands under an eclipse in three regions (Demon Wastes, Frozen Kingdom, Celestial Highlands).",
						"The hardest monsters in the game, 5x XP. Each region has a guardian and a throne where its Monarch awakens when you step on it.",
						"Defeat all three Monarchs for the King of Monarchs title.",
				}),
				new Chapter("Nether and End", new String[]{
						"- Demon Castle (Nether): a fortress over the lava sea. The Demon King waits on the top floor (Lv 45+).",
						"- Shadow Sanctum (outer End): the Shadow Echo kneels at its altar (Lv 55+). Shadow Ruins float nearby.",
						"- The Ender Dragon is stronger now, scaled to the strongest hunter in the End.",
				}),
				new Chapter("Parties & World Bosses", new String[]{
						"## Parties",
						"Up to 4 hunters. /ascend party invite <name> (they click Accept), /ascend party leave, kick <name>, list.",
						"- Party members can't hurt each other.",
						"- When a member kills a monster, everyone in the party within 48 blocks gets 60% of its XP and Gold too.",
						"- Party members' health and distance show on the left of your screen.",
						"## World bosses",
						"## The Final Quest: Kamish",
						"Status > Quest > Final Quest lists every great threat: an S-Rank Gate, a Red Gate, the three Monarchs, the Ender Dragon, the Demon King, the Shadow Echo, the five Abyss lair bosses and the three Domain guardians.",
						"- Clear them all and you get the Calamity Key. No time limit: use it when you're ready. It opens a Calamity Gate to the Rift Throne.",
						"- On the Throne, walk toward the throne and Kamish rises. Leave through the portal at the south end (or the key) any time; a fatal blow there pulls you out instead of killing you.",
						"- Beat it and Kamish comes back to hunt you in the Overworld every 5 levels, stronger each time. It stays out even if you log off. Leave the Overworld to escape it until you're ready. (/ascend worldboss where)",
						"- It grows stronger the more hunters fight it, so bring a party.",
						"- Everyone who deals at least 1% of its health gets huge XP and Gold, 5 stat points, Essence, Prismatic Cores, gear and the Calamity Breaker title.",
						"- Form 1, the Rift Calamity: Rift Slam, Rift Meteors, Claw Rend (a glowing line, then it lunges down it), Shard Barrage, Rift Eruption (rings bursting outward), Tail Sweep and Rift Hounds.",
						"- Below 55% it AWAKENS: rift wings, burning claws, harder hits. New moves: Rift Breath (a sweeping beam), Sky Crash (it flies up and lands on you), Calamity Pull, Wing Tempest and Shard Storm.",
						"- Below 20% the rift collapses: it attacks every few seconds and sends rings of fire racing outward. Dash through them.",
				}),
				new Chapter("Settings", new String[]{
						"Open Settings from this Guide or the Status window.",
						"- Screen effects: Off, Low, Medium or High (dodge and crit flashes, glows, slow motion). Also /ascend fx.",
						"- Turn off the heartbeat sound, camera shake, slow motion, the tutorial tracker, the skill bar or Ascend's music.",
						"- Skip or restart the System Tutorial.",
						"All Ascend keys can be changed in Options > Controls > Key Binds > Ascend.",
				}),
		};
	}

	@Override
	protected void init() {
		fit(W, H);
		left = (vw - W) / 2;
		top = (vh - H) / 2;
		Chapter[] all = chapters();
		chapter = Math.max(0, Math.min(chapter, all.length - 1));
		for (int i = 0; i < all.length; i++) {
			final int c = i;
			Ui.SysButton b = addRenderableWidget(new Ui.SysButton(left + 6, top + 26 + i * 16, NAV - 8, 15, all[i].name(), () -> {
				chapter = c;
				scroll = 0;
				clearWidgets();
				init();
			}, BLUE, true));
			b.selected = chapter == i;
		}
		addRenderableWidget(new Ui.SysButton(left + W - 120, top + H - 20, 56, 14, "Settings",
				() -> Minecraft.getInstance().setScreen(new SettingsScreen(this)), BLUE, false));
		addRenderableWidget(new Ui.SysButton(left + W - 60, top + H - 20, 52, 14, "Close", this::onClose, BLUE, false));
		layout(all[chapter]);
	}

	private void layout(Chapter ch) {
		lines.clear();
		int width = W - NAV - 22;
		for (String p : ch.body()) {
			if (p.startsWith("## ")) {
				for (FormattedCharSequence s : font.split(Component.literal(p.substring(3)), width)) lines.add(new Line(s, GOLD, 0, 6));
			} else if (p.startsWith("- ")) {
				boolean first = true;
				for (FormattedCharSequence s : font.split(Component.literal(p.substring(2)), width - 10)) {
					lines.add(new Line(s, WHITE, first ? -1 : 10, first ? 2 : 0));
					first = false;
				}
			} else {
				boolean first = true;
				for (FormattedCharSequence s : font.split(Component.literal(p), width)) {
					lines.add(new Line(s, WHITE, 0, first ? 4 : 0));
					first = false;
				}
			}
		}
	}

	private int contentHeight() {
		int hgt = 0;
		for (Line l : lines) hgt += 10 + l.gapBefore();
		return hgt;
	}

	private int viewH() {
		return H - 26 - 26;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		scroll = Math.max(0, Math.min(Math.max(0, contentHeight() - viewH()), scroll - sy * 20));
		return true;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(g, mouseX, mouseY, partialTick);
		Ui.window(g, font, left, top, W, H);
	}

	@Override
	protected void renderScaled(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderScaled(g, mouseX, mouseY, partialTick);
		Chapter[] all = chapters();
		Ui.glowText(g, font, "HUNTER'S GUIDE", left + W / 2, top + 8, BLUE);
		g.fill(left + NAV + 2, top + 24, left + NAV + 3, top + H - 24, Ui.alpha(0x60, BLUE));
		int x = left + NAV + 12, y0 = top + 26;
		g.drawString(font, all[chapter].name().toUpperCase(), x, y0, BLUE);
		int clipTop = y0 + 14, clipBottom = top + H - 26;
		g.enableScissor(real(left + NAV + 4), real(clipTop), real(left + W - 4), real(clipBottom));
		// (the scissor ignores the pose's scale, so it gets real GUI coordinates)
		int y = clipTop - (int) scroll;
		for (Line l : lines) {
			y += l.gapBefore();
			if (y > clipTop - 12 && y < clipBottom + 2) {
				if (l.indent() < 0) {
					g.drawString(font, "•", x, y, BLUE);
					g.drawString(font, l.text(), x + 10, y, l.color());
				} else g.drawString(font, l.text(), x + l.indent(), y, l.color());
			}
			y += 10;
		}
		g.disableScissor();
		int ch = contentHeight(), vh = clipBottom - clipTop;
		if (ch > vh) { // scroll bar
			int barH = Math.max(12, vh * vh / ch);
			int barY = clipTop + (int) ((vh - barH) * (scroll / (ch - vh)));
			g.fill(left + W - 6, clipTop, left + W - 4, clipBottom, 0x30FFFFFF);
			g.fill(left + W - 6, barY, left + W - 4, barY + barH, Ui.alpha(0xB0, BLUE));
			g.drawString(font, "scroll for more", left + NAV + 12, top + H - 18, GREY);
		}
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (AscendClient.guideKey.matches(keyCode, scanCode)) {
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
