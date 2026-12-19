package com.ascend.client;

import com.ascend.Formulas;
import com.ascend.Job;
import com.ascend.PlayerData;
import com.ascend.Titles;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Draws the HUD (status, trackers, skill bar, screen tints) and the blue System pop-ups. */
public final class Hud {
	private Hud() {}

	private static final long READABLE_MS = 5000;
	private static final int MAX_MESSAGES = 4;
	private static final List<Msg> MESSAGES = new ArrayList<>();

	private record Msg(String title, String body, int color, long start) {}

	public static void push(String title, String body, int color) {
		MESSAGES.add(new Msg(title, body, color, System.currentTimeMillis()));
		while (MESSAGES.size() > MAX_MESSAGES) MESSAGES.remove(0);
		// every System pop-up is also kept in chat, so you can scroll back to it (T)
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui != null) {
			int c = color & 0xFFFFFF;
			mc.gui.getChat().addMessage(net.minecraft.network.chat.Component.literal(title).withStyle(st -> st.withColor(c).withBold(true))
					.append(net.minecraft.network.chat.Component.literal(" " + body).withStyle(st -> st.withColor(0xDDDDDD).withBold(false))));
		}
	}

	/** How long a pop-up stays: it unfolds, types itself out, then stays readable for 5 seconds before fading. */
	private static long life(Msg m) {
		return 180 + m.body().length() * 14L + READABLE_MS + 500;
	}

	public static void render(GuiGraphics g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui) return;
		Font font = mc.font;
		int w = g.guiWidth(), h = g.guiHeight();
		if (!ClientState.ready) lastLevel = -1;
		if (ClientState.ready) {
			drawStateGlow(g, mc, w, h);
			if (!mc.getDebugOverlay().showDebugScreen()) {
				long now = System.currentTimeMillis();
				if (now < infoUntil) { // the full info panel, for 5 s after Tab (or a level-up)
					float a = Math.min(1f, Math.min((now - infoShownAt) / 150f, (infoUntil - now) / 400f));
					if (statusH > 0) Ui.panel(g, 2, 2, STATUS_W, statusH, Theme.now().accent(), 0.55f * a);
					widest = 0;
					statusH = drawStatus(g, font, mc) - 2 + 3;
					STATUS_W = Math.max(110, widest + 4);
				} else {
					drawMini(g, font);
				}
			}
			drawHealth(g, font, mc, w, h);
			drawGateCompass(g, font, mc, w);
			if (ClientState.d.option(com.ascend.PlayerData.OPT_HIDE_SKILLBAR)) drawSkillBar(g, font, mc, w, h);
			drawTutorial(g, font, w, h);
			drawParty(g, font, w, h);
			drawSpeedLines(g, mc, w, h);
			drawAwakening(g, font, w, h);
			drawImpact(g, w, h);
			drawScreenFx(g, font, w, h);
			drawLetterbox(g, w, h);
			drawLevelUp(g, font, w, h);
		}
		drawMessages(g, font, w, h);
		if (ClientState.ready) drawAchievementToasts(g, font, w);
	}

	// ---------------------------------------------------------------- 2.25 skill bar

	private static final net.minecraft.resources.ResourceLocation[] SHARED = {com.ascend.Ascend.id("textures/gui/skills/overdrive.png"),
			com.ascend.Ascend.id("textures/gui/skills/authority.png")};
	private static final net.minecraft.resources.ResourceLocation LOCKED = com.ascend.Ascend.id("textures/gui/skills/locked.png");

	private static net.minecraft.resources.ResourceLocation skillIcon(com.ascend.PlayerData d, int slot) {
		if (slot == com.ascend.Formulas.OVERDRIVE) return SHARED[0];
		if (slot == com.ascend.Formulas.AUTHORITY) return SHARED[1];
		if (d.job() == com.ascend.Job.NONE) return LOCKED;
		return com.ascend.Ascend.id("textures/gui/skills/" + d.job().id + "_" + slot + ".png");
	}

	/**
	 * Five skill slots to the right of the hotbar (above it on narrow screens): the skill's icon, its key,
	 * a cooldown sweep with seconds left, its MP cost (red when you can't afford it), the Ultimate gauge,
	 * and a lock with the unlock level for skills you don't have yet.
	 */
	private static void drawSkillBar(GuiGraphics g, Font font, Minecraft mc, int w, int h) {
		if (!ClientState.ready || mc.options.hideGui || mc.player.isSpectator()) return;
		var d = ClientState.d;
		int size = 20, gap = 2, n = com.ascend.Formulas.SLOTS;
		int total = n * (size + gap) - gap;
		int x0 = w / 2 + 91 + 8, y0 = h - 22 + 1;
		if (x0 + total > w - 2) { // not enough room beside the hotbar: sit just above its right half
			x0 = w / 2 + 91 - total;
			y0 = h - 22 - 30 - size;
		}
		int[] order = {com.ascend.Formulas.SKILL_A, com.ascend.Formulas.SKILL_B, com.ascend.Formulas.ULTIMATE, com.ascend.Formulas.OVERDRIVE, com.ascend.Formulas.AUTHORITY};
		long time = mc.level == null ? 0 : mc.level.getGameTime();
		for (int i = 0; i < n; i++) {
			int slot = order[i];
			int x = x0 + i * (size + gap), y = y0;
			boolean unlocked = com.ascend.Formulas.unlocked(d, slot);
			int classColor = slot >= com.ascend.Formulas.SKILL_A && slot <= com.ascend.Formulas.ULTIMATE && d.job() != com.ascend.Job.NONE ? d.job().color : 0xFF4FC3F7;
			g.fill(x, y, x + size, y + size, 0xA0101018);
			int border = unlocked ? classColor : 0xFF505060;
			if (slot == com.ascend.Formulas.ULTIMATE && unlocked && d.ult >= 100) // ready: pulsing gold frame
				border = (time / 4) % 2 == 0 ? 0xFFFFD27A : 0xFFFFF0B0;
			g.fill(x, y, x + size, y + 1, border);
			g.fill(x, y + size - 1, x + size, y + size, border);
			g.fill(x, y, x + 1, y + size, border);
			g.fill(x + size - 1, y, x + size, y + size, border);
			boolean running = (slot == com.ascend.Formulas.OVERDRIVE && d.overdrive > 0) || (slot == com.ascend.Formulas.SKILL_A && d.stealth > 0)
					|| (slot == com.ascend.Formulas.ULTIMATE && d.domain > 0);
			if (running) { // pulsing gold edges while the skill is active
				int ga = 90 + (int) (80 * Math.sin(System.currentTimeMillis() / 120.0));
				g.fill(x - 1, y - 2, x + size + 1, y, Ui.alpha(ga, 0xFFE066));
				g.fill(x - 1, y + size, x + size + 1, y + size + 2, Ui.alpha(ga, 0xFFE066));
			}
			com.mojang.blaze3d.systems.RenderSystem.enableBlend();
			g.blit(unlocked ? skillIcon(d, slot) : LOCKED, x + 2, y + 2, 0, 0, 16, 16, 16, 16);
			if (!unlocked) {
				g.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0x80000000);
				small(g, font, "Lv" + com.ascend.Formulas.unlockLevel(slot), x + 2, y + size - 7, 0xFFB0B0C0);
			} else if (slot == com.ascend.Formulas.ULTIMATE) {
				int fill = (int) ((size - 2) * Math.min(1f, d.ult / 100f));
				if (d.awaken > 0) fill = size - 2;
				g.fill(x + 1, y + size - 1 - fill, x + size - 1, y + size - 1, d.awaken > 0 ? 0x50FF6060 : 0x40FFD27A);
				if (d.ult < 100 && d.awaken <= 0) small(g, font, (int) d.ult + "%", x + 2, y + size - 7, 0xFFFFD27A);
			} else {
				int cd = d.cooldown[slot];
				int max = Math.max(1, com.ascend.Formulas.cooldownTicks(d, slot));
				if (cd > 0) { // cooldown sweep from the top, with seconds left
					int cover = (int) Math.ceil((size - 2) * Math.min(1f, cd / (float) max));
					g.fill(x + 1, y + 1, x + size - 1, y + 1 + cover, 0xB0000000);
					String sec = cd >= 20 ? String.valueOf((cd + 19) / 20) : String.format("%.1f", cd / 20f);
					g.drawCenteredString(font, sec, x + size / 2, y + 6, 0xFFFFFFFF);
				}
				int cost = com.ascend.Formulas.manaCost(d, slot);
				boolean poor = d.mana < cost;
				if (poor && cd <= 0) g.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0x502040A0);
				small(g, font, String.valueOf(cost), x + size - 2 - (int) (font.width(String.valueOf(cost)) * 0.5f), y + size - 6, poor ? 0xFFFF6060 : 0xFF8FD0FF);
			}
			// key letter in the top-left corner
			String key = AscendClient.keyName(AscendClient.SKILL_KEYS[slot]);
			if (key.length() > 2) key = key.substring(0, 1);
			small(g, font, key, x + 2, y + 2, 0xFFFFFFFF);
		}
	}

	/** Half-size text. */
	private static void small(GuiGraphics g, Font font, String s, int x, int y, int color) {
		g.pose().pushPose();
		g.pose().translate(x, y, 200);
		g.pose().scale(0.5f, 0.5f, 1f);
		g.drawString(font, s, 0, 0, color, true);
		g.pose().popPose();
	}

	/** 2.21: holding a Gate Compass shows an arrow at the top of the screen that turns toward the nearest open Gate. */
	private static void drawGateCompass(GuiGraphics g, Font font, Minecraft mc, int w) {
		var p = mc.player;
		boolean held = p.getMainHandItem().is(com.ascend.Content.GATE_COMPASS) || p.getOffhandItem().is(com.ascend.Content.GATE_COMPASS);
		if (!held || ClientState.inst != null || ClientState.realm != null) return;
		int cx = w / 2, cy = 34;
		if (ClientState.gate == null || !(mc.level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD) || mc.level.dimension().equals(net.minecraft.world.level.Level.NETHER))) {
			float spin = (System.currentTimeMillis() % 1000) / 1000f * 360f;
			arrow(g, cx, cy, spin, 0xFF8899AA);
			g.drawCenteredString(font, "no Gate open", cx, cy + 16, 0xFF8899AA);
			return;
		}
		var t = ClientState.gate;
		int rank = Math.min(5, t.getInt("rank"));
		int col = t.getBoolean("infernal") ? 0xFFFF6A1E : Formulas.gateColor(rank, t.getBoolean("red"));
		double dx = t.getInt("x") + 0.5 - p.getX(), dz = t.getInt("z") + 0.5 - p.getZ();
		double dist = Math.hypot(dx, dz);
		// world angle to the gate, relative to where the player looks (0 = straight ahead)
		float target = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
		float rel = net.minecraft.util.Mth.wrapDegrees(target - p.getYRot());
		if (dist < 4) rel = (System.currentTimeMillis() % 800) / 800f * 360f;
		arrow(g, cx, cy, rel, col);
		String label = (t.getBoolean("infernal") ? "Infernal Gate " : "Gate ") + Formulas.GATE_LETTER[rank] + Formulas.stars(t.getInt("tier")) + (t.getBoolean("red") ? " RED" : "") + "  " + (int) dist + "m";
		g.drawCenteredString(font, label, cx, cy + 16, col);
	}

	/** A simple arrow made of rotated fills, pointing up when deg = 0. */
	private static void arrow(GuiGraphics g, int cx, int cy, float deg, int col) {
		var pose = g.pose();
		pose.pushPose();
		pose.translate(cx, cy, 0);
		pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(deg));
		g.fill(-2, -3, 2, 10, col);            // shaft
		for (int i = 0; i < 7; i++) g.fill(-i, -10 + i, i + 1, -9 + i, col); // head
		pose.popPose();
	}

	private static int STATUS_W = 150, statusH, widest;
	private static long infoUntil, infoShownAt;

	/** Show the info panel for 5 seconds (Tab, level-ups). */
	public static void showInfo() {
		long now = System.currentTimeMillis();
		if (now >= infoUntil) infoShownAt = now;
		infoUntil = now + 5000;
	}

	/** While the panel is hidden: just your level and a slim MP bar in the corner. */
	private static void drawMini(GuiGraphics g, Font font) {
		PlayerData d = ClientState.d;
		int x = 5, y = 5;
		String lv = "Lv " + d.level;
		g.drawString(font, lv, x, y, 0xFFFFFFFF);
		int bx = x + font.width(lv) + 5, bw = 60;
		Ui.bar(g, bx, y + 2, bw, 4, d.mana / d.maxMana(), 0xFF4FC3F7);
		g.drawString(font, (int) d.mana + " MP", bx + bw + 4, y, 0xFF9FDFFF);
		if (d.points > 0) { // a small reminder, the full line is in the panel
			int a = 150 + (int) (105 * Math.sin(System.currentTimeMillis() / 220.0));
			g.drawString(font, "+" + d.points, bx + bw + 8 + font.width((int) d.mana + " MP"), y, Ui.alpha(a, 0xFFC94A));
		}
	}

	// 2.37 health bar state: what the bar shows (eases), the white "damage trail", and when you were last hurt / healed
	private static float hpShown = -1f, hpTrail = -1f, hpMaxLast;
	private static long hurtAt, healAt, hpLast;

	/**
	 * Health as a System bar with numbers (replaces the vanilla hearts, which overflow with lots of max health).
	 * 2.37: a cut-corner glossy bar framed in the place's colour, a white damage trail that drains after a hit, a green
	 * shimmer when you heal, a heartbeat pulse under 25%, and a glowing aura in your class colour while Awakened.
	 */
	private static void drawHealth(GuiGraphics g, Font font, Minecraft mc, int w, int h) {
		var p = mc.player;
		if (p == null || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return;
		int x = w / 2 - 91, y = h - 39, bw = 81, bh = 9;
		float max = p.getMaxHealth(), hp = Math.min(max, p.getHealth()), abs = p.getAbsorptionAmount();
		float frac = Math.max(0f, Math.min(1f, hp / max));
		int col = p.hasEffect(net.minecraft.world.effect.MobEffects.WITHER) ? 0x4A4A4A
				: p.hasEffect(net.minecraft.world.effect.MobEffects.POISON) ? 0x6AA82A
				: p.isFullyFrozen() ? 0x8AD8FF : 0xE0383C;
		long now = net.minecraft.Util.getMillis();
		float dt = hpLast == 0 ? 0f : Math.min(0.1f, (now - hpLast) / 1000f);
		hpLast = now;
		if (hpShown < 0 || p.isDeadOrDying() || max != hpMaxLast) hpShown = hpTrail = frac;   // (max health changed: no fake damage)
		hpMaxLast = max;
		if (frac < hpShown - 0.001f) {            // hurt: the bar drops at once, the trail stays behind for a moment
			hurtAt = now;
			hpShown = frac;
		} else if (frac > hpShown + 0.001f) {     // healed: the bar eases up
			if (frac - hpShown > 0.004f && now - healAt > 300) healAt = now;
			hpShown = Math.min(frac, hpShown + Math.max(0.6f * dt, (frac - hpShown) * (1f - (float) Math.exp(-dt * 6))));
		}
		if (hpTrail < hpShown) hpTrail = hpShown;
		else if (now - hurtAt > 450) hpTrail = Math.max(hpShown, hpTrail - dt * Math.max(0.35f, (hpTrail - hpShown) * 3f));

		var d = ClientState.d;
		boolean awake = d.awaken > 0;
		int frame = awake ? d.job().color & 0xFFFFFF : Theme.now().accent() & 0xFFFFFF;
		boolean low = frac < 0.25f && frac > 0;
		double beat = low ? Math.pow(Math.max(0, Math.sin(now / 1000.0 * 7.5)), 8) : 0;
		if (low) frame = Ui.mix(frame, 0xFF3030, 0.5f + 0.5f * (float) beat);
		float hurtFlash = Math.max(0f, 1f - (now - hurtAt) / 160f);

		// awakened: a breathing aura in the class colour, with sparks drifting up off the bar
		if (awake) {
			float pulse = 0.6f + 0.4f * (float) Math.sin(now / 1000.0 * 5);
			for (int i = 4; i >= 1; i--) {
				Ui.cutOutline(g, x - 1 - i, y - 1 - i, bw + 2 + 2 * i, bh + 2 + 2 * i, 2 + i, Ui.alpha((int) ((150 - i * 32) * pulse), frame));
			}
			for (int i = 0; i < 7; i++) {
				double ph = ((now / 1000.0) * (0.8 + (i % 3) * 0.3) + i * 0.37) % 1.0;
				int sx = x + (int) (((i * 53) % 97) / 97.0 * bw), sy = y - 1 - (int) (ph * 9);
				g.fill(sx, sy, sx + 1, sy + 1, Ui.alpha((int) (220 * (1 - ph)), Ui.lighten(frame, 0.4f)));
			}
		}
		// frame: cut corners, dark backing, a hairline in the place's colour (red heartbeat when low, white flash when hit)
		int line = Ui.mix(awake ? Ui.lighten(frame, 0.25f) : frame, 0xFFFFFF, hurtFlash * 0.8f);
		Ui.cutFill(g, x - 2, y - 2, bw + 4, bh + 4, 2, 0xD00A0C12, 0xD0040508);
		Ui.cutOutline(g, x - 2, y - 2, bw + 4, bh + 4, 2, Ui.alpha(awake ? 255 : (int) (170 + 85 * Math.max(hurtFlash, (float) beat)), line));
		g.fill(x - 2, y + bh / 2 - 1, x - 1, y + bh / 2 + 2, Ui.alpha(255, Ui.lighten(line, 0.3f)));   // little side notches
		g.fill(x + bw + 1, y + bh / 2 - 1, x + bw + 2, y + bh / 2 + 2, Ui.alpha(255, Ui.lighten(line, 0.3f)));
		// track
		g.fillGradient(x, y, x + bw, y + bh, Ui.alpha(255, Ui.darken(col, 0.78f)), Ui.alpha(255, Ui.darken(col, 0.88f)));
		int fillW = Math.round(bw * hpShown), trailW = Math.round(bw * hpTrail), realW = Math.round(bw * frac);
		// damage trail: the white chunk you just lost, draining away
		if (trailW > fillW) {
			float fade = now - hurtAt < 450 ? 1f : 0.75f;
			g.fillGradient(x + fillW, y, x + trailW, y + bh, Ui.alpha((int) (235 * fade), 0xFFF4F0), Ui.alpha((int) (200 * fade), 0xE8C8C0));
		}
		// fill: glossy gradient, highlight line, heartbeat brightening when low
		if (fillW > 0) {
			int c = low ? Ui.mix(col, 0xFF8080, (float) beat * 0.6f) : col;
			g.fillGradient(x, y, x + fillW, y + bh, Ui.alpha(255, Ui.lighten(c, 0.1f)), Ui.alpha(255, Ui.darken(c, 0.28f)));
			g.fill(x, y, x + fillW, y + 1, Ui.alpha(110, Ui.lighten(c, 0.7f)));
			if (fillW < bw) g.fill(x + fillW - 1, y - 1, x + fillW + 1, y + bh + 1, Ui.alpha(210, Ui.lighten(c, 0.6f)));   // bright end cap
		}
		// healing: the part being refilled glows green, and a shimmer sweeps across the bar
		if (realW > fillW) g.fill(x + fillW, y, x + realW, y + bh, 0x907CFF9A);
		long sinceHeal = now - healAt;
		if (sinceHeal < 600 && fillW > 2) {
			int sx = x + (int) (sinceHeal / 600f * (fillW + 12)) - 6;
			for (int i = 0; i < 6; i++) {
				int xx = sx + i;
				if (xx >= x && xx < x + fillW) g.fill(xx, y, xx + 1, y + bh, Ui.alpha(150 - Math.abs(i - 3) * 40, 0xC8FFD8));
			}
		}
		// awakened: a bright sheen keeps sliding along the bar
		if (awake && fillW > 2) {
			int sx = x + (int) ((now % 1400) / 1400f * (fillW + 20)) - 10;
			for (int i = 0; i < 8; i++) {
				int xx = sx + i;
				if (xx >= x && xx < x + fillW) g.fill(xx, y, xx + 1, y + bh, Ui.alpha(110 - Math.abs(i - 4) * 25, Ui.lighten(frame, 0.6f)));
			}
		}
		for (int i = 1; i < 10; i++) g.fill(x + bw * i / 10, y + bh - 3, x + bw * i / 10 + 1, y + bh, 0x50000000);   // 10% ticks
		if (abs > 0) {
			int aw = (int) (bw * Math.min(1f, abs / max));
			g.fillGradient(x, y + bh - 2, x + aw, y + bh, 0xFFFFE27A, 0xFFE0A830);
		}
		String t = (int) Math.ceil(hp) + (abs > 0 ? "+" + (int) Math.ceil(abs) : "") + " / " + (int) Math.ceil(max);
		g.pose().pushPose();
		g.pose().translate(x + bw / 2f, y + 1.5f, 0);
		g.pose().scale(0.75f, 0.75f, 1);
		g.drawString(font, t, -font.width(t) / 2, 0, 0xFFFFFFFF, true);
		g.pose().popPose();
	}

	/** drawString that also remembers how wide the status block got, so the panel behind it fits. */
	private static void txt(GuiGraphics g, Font font, String text, int x, int y, int color) {
		g.drawString(font, text, x, y, color);
		widest = Math.max(widest, x + font.width(text));
	}

	// ---------------------------------------------------------------- anime effects

	private static long impactAt;
	private static int impactKind;
	private static float impactStrength;

	/** An impact frame: a quick flash, darkened edges and burst lines. */
	public static void impact(int kind, float strength) {
		long now = System.currentTimeMillis();
		// a weaker hit doesn't cut off a stronger one that is still playing
		if (now - impactAt < 200 && strength < impactStrength) return;
		impactAt = now;
		impactKind = kind;
		impactStrength = Math.min(1f, strength);
		if (strength >= 0.5f && fx() > 0) {
			ClientState.shakeTicks = Math.max(ClientState.shakeTicks, 4);
			ClientState.shakeStrength = Math.max(ClientState.shakeStrength, strength * 0.8f);
		}
	}

	private static void drawImpact(GuiGraphics g, int w, int h) {
		long age = System.currentTimeMillis() - impactAt;
		if (impactAt == 0 || age > 320 || fx() <= 0) return;
		float s = impactStrength * fx();
		int color = switch (impactKind) {
			case 2 -> 0xFF3030;
			case 3 -> 0xA060FF;
			default -> 0xFFFFFF;
		};
		// 1) flash
		float flash = Math.max(0f, 1f - age / 110f);
		if (flash > 0) g.fill(0, 0, w, h, Ui.alpha((int) (85 * s * flash), color));
		// 2) contrast vignette (the "impact frame")
		float vig = Math.max(0f, 1f - age / 260f) * s;
		int band = Math.max(8, Math.min(w, h) / 6);
		g.fillGradient(0, 0, w, band, Ui.alpha((int) (150 * vig), 0), 0);
		g.fillGradient(0, h - band, w, h, 0, Ui.alpha((int) (150 * vig), 0));
		// 3) burst lines flying outward from the centre
		float out = age / 320f;
		int lines = 10 + (int) (8 * s);
		float diag = (float) Math.sqrt(w * w + h * h) / 2f;
		var pose = g.pose();
		for (int i = 0; i < lines; i++) {
			float ang = (float) (i * Math.PI * 2 / lines + (impactAt % 997) * 0.01);
			float r0 = diag * (0.18f + 0.55f * out), r1 = r0 + diag * (0.12f + 0.1f * s);
			pose.pushPose();
			pose.translate(w / 2f, h / 2f, 0);
			pose.mulPose(com.mojang.math.Axis.ZP.rotation(ang));
			int a = (int) (200 * s * (1f - out));
			g.fillGradient(-1, (int) r0, 1, (int) r1, Ui.alpha(0, color), Ui.alpha(a, color));
			pose.popPose();
		}
	}

	/** Overdrive: speed lines streaming past the edges of the screen while you run. */
	private static void drawSpeedLines(GuiGraphics g, Minecraft mc, int w, int h) {
		if (ClientState.d.overdrive <= 0 || mc.player == null) return;
		double speed = mc.player.getDeltaMovement().horizontalDistance();
		if (speed < 0.18) return;
		float s = (float) Math.min(1.0, (speed - 0.18) / 0.35);
		long frame = System.currentTimeMillis() / 45; // re-randomise ~22 times a second
		java.util.Random r = new java.util.Random(frame);
		float diag = (float) Math.sqrt(w * w + h * h) / 2f;
		var pose = g.pose();
		int lines = 18 + (int) (14 * s);
		for (int i = 0; i < lines; i++) {
			float ang = r.nextFloat() * (float) Math.PI * 2;
			float r0 = diag * (0.62f + r.nextFloat() * 0.15f), r1 = diag * 1.05f;
			int a = (int) ((50 + r.nextInt(60)) * s);
			pose.pushPose();
			pose.translate(w / 2f, h / 2f, 0);
			pose.mulPose(com.mojang.math.Axis.ZP.rotation(ang));
			g.fillGradient(0, (int) r0, 1 + r.nextInt(2), (int) r1, Ui.alpha(0, 0xDFF6FF), Ui.alpha(a, 0xDFF6FF));
			pose.popPose();
		}
	}

	// ---------------------------------------------------------------- level-up splash

	private static int lastLevel = -1;
	private static long levelUpAt;

	private static void drawLevelUp(GuiGraphics g, Font font, int w, int h) {
		int lv = ClientState.d.level;
		if (lastLevel >= 0 && lv > lastLevel) {
			levelUpAt = System.currentTimeMillis();
			showInfo();
		}
		lastLevel = lv;
		long age = System.currentTimeMillis() - levelUpAt;
		if (levelUpAt == 0 || age > 2600) return;
		float in = Math.min(1f, age / 220f), out = age > 2000 ? 1f - (age - 2000) / 600f : 1f;
		float a = Math.max(0f, Math.min(in, out));
		int cy = (int) (h * 0.30);
		// light beam that sweeps open
		int beam = (int) (w * 0.5f * Math.min(1f, age / 400f));
		g.fillGradient(w / 2 - beam, cy - 2, w / 2, cy + 22, Ui.alpha(0, 0xFFC94A), Ui.alpha((int) (90 * a), 0xFFC94A));
		g.fillGradient(w / 2, cy - 2, w / 2 + beam, cy + 22, Ui.alpha((int) (90 * a), 0xFFC94A), Ui.alpha(0, 0xFFC94A));
		g.fill(w / 2 - beam, cy - 3, w / 2 + beam, cy - 2, Ui.alpha((int) (220 * a), 0xFFF2B0));
		g.fill(w / 2 - beam, cy + 22, w / 2 + beam, cy + 23, Ui.alpha((int) (220 * a), 0xFFF2B0));
		// big text that pops in
		float pop = age < 220 ? 1.6f - 0.6f * (age / 220f) : 1f;
		var pose = g.pose();
		pose.pushPose();
		pose.translate(w / 2f, cy + 1, 0);
		pose.scale(2.4f * pop, 2.4f * pop, 1f);
		String text = "LEVEL UP!";
		g.drawString(font, text, -font.width(text) / 2, 0, Ui.alpha((int) (255 * a), 0xFFD84A), true);
		pose.popPose();
		String sub = "Lv " + lv + "   +" + Formulas.POINTS_PER_LEVEL + " stat points";
		g.drawString(font, sub, w / 2 - font.width(sub) / 2, cy + 28, Ui.alpha((int) (255 * a), 0xFFFFFF), true);
		// rising sparks
		for (int i = 0; i < 14; i++) {
			double seed = i * 37.17;
			int sx = w / 2 + (int) (Math.sin(seed) * beam * 0.9);
			int sy = cy + 20 - (int) ((age / 9 + seed * 7) % 60);
			g.fill(sx, sy, sx + 2, sy + 2, Ui.alpha((int) (200 * a), i % 2 == 0 ? 0xFFE27A : 0xFFFFFF));
		}
	}

	// ---------------------------------------------------------------- top-left status

	private static int drawStatus(GuiGraphics g, Font font, Minecraft mc) {
		PlayerData d = ClientState.d;
		int x = 7, y = 7, barW = 100;

		String lv = "Lv " + d.level + "  ";
		txt(g, font, lv, x, y, 0xFFFFFFFF);
		txt(g, font, Formulas.rank(d.level), x + font.width(lv), y, Formulas.rankColor(d.level));
		if (d.job() != Job.NONE) {
			int jx = x + font.width(lv + Formulas.rank(d.level) + "  ");
			txt(g, font, d.job().displayName, jx, y, d.job().color);
		}
		y += 11;
		Titles.Title title = Titles.byId(d.title);
		if (title != null) {
			txt(g, font, "「" + title.name() + "」", x, y, 0xFFFFC94A);
			y += 11;
		}

		Ui.bar(g, x, y, barW, 3, d.xp / (float) Formulas.xpToNext(d.level), 0xFFFFC94A);
		txt(g, font, (int) (100f * d.xp / Formulas.xpToNext(d.level)) + "%", x + barW + 4, y - 2, 0xFFE8C468);
		y += 6;
		float maxMana = d.maxMana();
		Ui.bar(g, x, y, barW, 4, d.mana / maxMana, 0xFF4FC3F7);
		txt(g, font, (int) d.mana + " MP", x + barW + 4, y - 1, 0xFF9FDFFF);
		y += 10;
		txt(g, font, d.gold + " Gold", x, y, 0xFFE8C468);
		y += 13;

		// daily quest
		if (!d.questDone && d.questDay >= 0) {
			txt(g, font, "Daily Quest", x, y, 0xFF4FC3F7);
			y += 10;
			y = questLine(g, font, x, y, "Kill monsters", d.questKills, Formulas.questKills(d.level));
			y = questLine(g, font, x, y, "Run (m)", (int) d.questMeters, Formulas.questMeters(d.level));
			y = questLine(g, font, x, y, "Mine blocks", d.questBlocks, Formulas.questBlocks(d.level));
			y += 3;
		}

		// where you are / nearest gate
		boolean abyss = mc.level != null && mc.level.dimension().location().toString().equals("ascend:abyss");
		if (ClientState.inst != null) {
			var t = ClientState.inst;
			String kind = t.getString("kind");
			if (kind.equals("GATE")) {
				String rank = Formulas.gateName(Math.min(5, t.getInt("rank")), t.getInt("tier")) + (t.getBoolean("red") ? " Red" : "") + " Gate";
				String status = t.getBoolean("cleared") ? "CLEARED" : "rooms " + t.getInt("roomsCleared") + "/" + t.getInt("rooms");
				txt(g, font, rank + ": " + status, x, y, Formulas.gateColor(Math.min(5, t.getInt("rank")), t.getBoolean("red")));
			} else if (kind.equals("PENALTY")) {
				txt(g, font, "PENALTY ZONE: survive " + Math.max(0, t.getInt("timer") / 20) + "s", x, y, 0xFFFF5A5A);
			} else {
				txt(g, font, "Job Change Trial: wave " + t.getInt("wave") + "/3", x, y, 0xFFB07CFF);
			}
			y += 11;
		} else if (ClientState.realm != null) {
			var t = ClientState.realm;
			String region = t.contains("region") ? t.getString("region") : "Monarchs' Domain";
			txt(g, font, region.toUpperCase() + "  (5x XP)", x, y, t.contains("color") ? t.getInt("color") : 0xFFFFD27A);
			y += 11;
			if (t.contains("throne")) {
				int rest = t.getInt("restMinutes");
				String status = t.getBoolean("fighting") ? "  FIGHTING" : rest > 0 ? "  resting " + (rest / 60) + "h " + (rest % 60) + "m"
						: t.getBoolean("slain") ? "  (defeated, ready)" : "";
				txt(g, font, "Throne: " + t.getString("throne") + Formulas.stars(t.getInt("tier")), x, y, t.getInt("throneColor"));
				y += 10;
				txt(g, font, "  " + t.getInt("dist") + "m " + t.getString("dir") + status, x, y, 0xFFCCCCCC);
				y += 11;
			}
			txt(g, font, "Monarchs slain: " + Integer.bitCount(t.getInt("slainMask")) + "/3", x, y, 0xFFFFD27A);
			y += 11;
		} else if (abyss) {
			txt(g, font, "THE ABYSS  (3x XP)", x, y, 0xFFB07CFF);
			y += 11;
		} else if (ClientState.gate != null) {
			var t = ClientState.gate;
			int rank = Math.min(5, t.getInt("rank"));
			String text = (t.getBoolean("infernal") ? "Infernal Gate " : "Gate ") + Formulas.GATE_LETTER[rank] + Formulas.stars(t.getInt("tier")) + (t.getBoolean("red") ? " (RED)" : "") + ": " + t.getInt("dist") + "m " + t.getString("dir")
					+ " (" + t.getInt("x") + ", " + t.getInt("z") + ")";
			txt(g, font, text, x, y, t.getBoolean("infernal") ? 0xFFFF6A1E : Formulas.gateColor(rank, t.getBoolean("red")));
			y += 11;
		}

		if (d.points > 0) {
			int a = 150 + (int) (105 * Math.sin(System.currentTimeMillis() / 220.0));
			txt(g, font, "+" + d.points + " stat points [" + AscendClient.keyName(AscendClient.statusKey) + "]", x, y, Ui.alpha(a, 0xFFC94A));
			y += 10;
		}
		return y;
	}

	private static int questLine(GuiGraphics g, Font font, int x, int y, String label, int have, int need) {
		boolean done = have >= need;
		txt(g, font, (done ? "✔ " : "  ") + label + " " + Math.min(have, need) + "/" + need, x, y, done ? 0xFF6BFF8E : 0xFFCCCCCC);
		return y + 10;
	}

	static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int color) {
		frac = Math.max(0, Math.min(1, frac));
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xAA000000);
		g.fill(x, y, x + Math.round(w * frac), y + h, color);
	}

	/** While awakened: a timer above the hotbar (the class-coloured edge glow comes from drawStateGlow). */
	private static void drawAwakening(GuiGraphics g, Font font, int w, int h) {
		PlayerData d = ClientState.d;
		if (d.awaken <= 0) return;
		int c = d.job().color & 0xFFFFFF; // (the edge glow is drawn by drawStateGlow)
		String t = com.ascend.Ultimates.awakeningName(d.job()).toUpperCase() + "  " + (d.awaken + 19) / 20 + "s";
		Ui.glowText(g, font, t, w / 2, h - 62, Ui.alpha(255, c));
		int bw = 90, bx = w / 2 - bw / 2, by = h - 52;
		Ui.bar(g, bx, by, bw, 3, d.burst / 100f, 0xFF000000 | c);
		if (d.burst >= 100 && (System.currentTimeMillis() / 250) % 2 == 0) {
			String f = "FINISHER READY: press " + AscendClient.keyName(AscendClient.SKILL_KEYS[Formulas.ULTIMATE]);
			g.drawCenteredString(font, f, w / 2, by + 6, 0xFFFFFFFF);
		}
	}

	// ---------------------------------------------------------------- 2.36 achievement toasts

	private record Toast(com.ascend.Achievements.Ach ach, long start) {}

	private static final java.util.ArrayDeque<com.ascend.Achievements.Ach> TOAST_QUEUE = new java.util.ArrayDeque<>();
	private static Toast toast;
	private static long TOAST_MS = 4800;

	public static void achievement(String id) {
		var a = com.ascend.Achievements.BY_ID.get(id);
		if (a != null) TOAST_QUEUE.add(a);
	}

	/** One toast at a time, top right: it slides in, the badge flashes in the rarity colour, then it slides out. */
	private static void drawAchievementToasts(GuiGraphics g, Font font, int w) {
		long now = System.currentTimeMillis();
		if (toast != null && now - toast.start() > TOAST_MS) toast = null;
		if (toast == null && !TOAST_QUEUE.isEmpty()) {
			TOAST_MS = TOAST_QUEUE.size() > 2 ? 2600 : 4800; // a backlog (e.g. a first login) goes faster
			toast = new Toast(TOAST_QUEUE.poll(), now);
			var r = toast.ach().rarity();
			var mc = Minecraft.getInstance();
			boolean big = r.ordinal() >= com.ascend.Achievements.Rarity.EPIC.ordinal();
			mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
					big ? net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,
					big ? 1f : 1.6f, big ? 0.7f : 0.45f));
		}
		if (toast == null) return;
		long age = now - toast.start();
		var a = toast.ach();
		var r = a.rarity();
		int tw = Math.max(170, Math.max(font.width(a.name()), font.width(a.desc()) * 3 / 4) + 44), th = 36;
		float in = Math.min(1f, age / 260f), out = age > TOAST_MS - 400 ? (TOAST_MS - age) / 400f : 1f;
		float k = Math.max(0f, Math.min(in, out));
		float ease = 1 - (1 - k) * (1 - k);
		int x = w - (int) ((tw + 6) * ease), y = 6;
		Ui.panel(g, x, y, tw, th, r.color, 0.85f * k);
		if (age < 400) g.fill(x, y, x + tw, y + th, Ui.alpha((int) (120 * (1 - age / 400f)), r.color)); // the flash
		AchievementsScreen.medal(g, a, x + 3, y + 3, 30, true, now);
		int ta = Math.max(5, (int) (255 * k));
		g.drawString(font, "ACHIEVEMENT UNLOCKED  \u00B7  " + r.label.toUpperCase(), x + 34, y + 4, Ui.alpha(ta, r.color));
		g.drawString(font, a.name(), x + 34, y + 14, Ui.alpha(ta, 0xFFFFFF));
		var pose = g.pose();
		pose.pushPose();
		pose.translate(x + 34, y + 25, 0);
		pose.scale(0.75f, 0.75f, 1f);
		g.drawString(font, a.desc(), 0, 0, Ui.alpha(ta, 0xB8C8D8));
		pose.popPose();
	}

	// ---------------------------------------------------------------- 2.32 party health bars

	private static String party = "";

	public static void partyData(String data) {
		party = data == null ? "" : data;
	}

	/** Party members on the left, a third of the way down: name, level, health bar, distance. */
	private static void drawParty(GuiGraphics g, Font font, int w, int h) {
		if (party.isEmpty() || Minecraft.getInstance().screen != null) return;
		String[] rows = party.split(";");
		int x = 4, y = (int) (h * 0.34f);
		for (String row : rows) {
			String[] f = row.split("\\|");
			if (f.length < 6) continue;
			int hp = Integer.parseInt(f[1]), max = Math.max(1, Integer.parseInt(f[2])), dist = Integer.parseInt(f[5]);
			int color = Integer.parseInt(f[4]);
			Ui.panel(g, x, y, 92, 22, Theme.now().accent(), 0.45f);
			g.drawString(font, f[0], x + 3, y + 2, 0xFF000000 | (color == 0xAAAAAA ? 0xFFFFFF : color));
			String lv = "Lv " + f[3];
			g.drawString(font, lv, x + 89 - font.width(lv), y + 2, 0xFF9AA8B8);
			float frac = hp / (float) max;
			Ui.bar(g, x + 3, y + 13, 60, 4, frac, Ui.trail("party:" + f[0], frac), frac < 0.25f ? 0xFFFF4040 : 0xFF6BFF8E, 10);
			String dm = dist < 0 ? "far" : dist + "m";
			var pose = g.pose();
			pose.pushPose();
			pose.translate(x + 66, y + 12, 0);
			pose.scale(0.75f, 0.75f, 1f);
			g.drawString(font, dm, 0, 0, 0xFFB8C8D8);
			pose.popPose();
			y += 25;
		}
	}

	// ---------------------------------------------------------------- 2.28 tutorial tracker

	private static int tutShownStep = -1;
	private static long tutStepAt;

	private static String keys(String s) {
		return s.replace("{status}", AscendClient.keyName(AscendClient.statusKey)).replace("{guide}", AscendClient.keyName(AscendClient.guideKey))
				.replace("{dash}", AscendClient.keyName(AscendClient.dashKey))
				.replace("{overdrive}", AscendClient.keyName(AscendClient.SKILL_KEYS[com.ascend.Formulas.OVERDRIVE]))
				.replace("{skill_a}", AscendClient.keyName(AscendClient.SKILL_KEYS[com.ascend.Formulas.SKILL_A]));
	}

	/** The current System Tutorial step, on the right side of the screen (hidden in Settings or once done). */
	private static void drawTutorial(GuiGraphics g, Font font, int w, int h) {
		PlayerData d = ClientState.d;
		if (d.tutStep < 0 || d.tutStep >= com.ascend.Tutorial.DONE || !d.option(com.ascend.PlayerData.OPT_HIDE_TUTORIAL)) return;
		if (Minecraft.getInstance().screen != null) return;
		long now = System.currentTimeMillis();
		if (tutShownStep != d.tutStep) {
			tutShownStep = d.tutStep;
			tutStepAt = now;
		}
		com.ascend.Tutorial.Step step = com.ascend.Tutorial.STEPS[d.tutStep];
		int bw = Math.min(150, w / 4), x = w - bw - 4, y = (int) (h * 0.30f);
		var hint = font.split(net.minecraft.network.chat.Component.literal(keys(step.hint())), bw - 8);
		var title = font.split(net.minecraft.network.chat.Component.literal(keys(step.title())), bw - 8);
		int rows = Math.min(5, hint.size());
		int bh = 14 + title.size() * 10 + rows * 9 + (step.need() > 1 ? 8 : 0) + 4 + 10;
		float slide = Math.min(1f, (now - tutStepAt) / 250f);
		x += (int) ((1f - slide) * (bw + 8));
		Ui.panel(g, x, y, bw, bh, Theme.now().accent(), 0.55f);
		g.drawString(font, "TUTORIAL " + (d.tutStep + 1) + "/" + com.ascend.Tutorial.DONE, x + 4, y + 3, 0xFF4FC3F7);
		int ty = y + 14;
		for (var line : title) {
			g.drawString(font, line, x + 4, ty, 0xFFFFFFFF);
			ty += 10;
		}
		var pose = g.pose();
		pose.pushPose();
		pose.translate(x + 4, ty, 0);
		pose.scale(0.85f, 0.85f, 1f);
		for (int i = 0; i < rows; i++) g.drawString(font, hint.get(i), 0, Math.round(i * 9 / 0.85f), 0xFFB8C8D8);
		pose.popPose();
		ty += rows * 9;
		if (step.need() > 1) {
			Ui.bar(g, x + 4, ty + 2, bw - 8, 3, Math.min(1f, d.tutCount / (float) step.need()), 0xFF4FC3F7);
			ty += 8;
		}
		// 2.38: hold-to-skip hint, which fills up while the key is held
		int hold = AscendClient.skipHold;
		String skip = hold > 0 ? (hold >= 30 ? "Skipping..." : "Keep holding to skip") : "Hold " + AscendClient.keyName(AscendClient.skipTutorialKey) + " to skip tutorial";
		if (hold > 0) g.fill(x + 1, ty + 2, x + 1 + (int) ((bw - 2) * Math.min(1f, hold / 30f)), ty + 11, Ui.alpha(70, 0xFF6B6B));
		pose.pushPose();
		pose.translate(x + 4, ty + 3, 0);
		pose.scale(0.75f, 0.75f, 1f);
		g.drawString(font, skip, 0, 0, hold > 0 ? 0xFFFFB0B0 : 0xFF8090A0);
		pose.popPose();
	}

	// ---------------------------------------------------------------- 2.27 screen effects

	/** The player's /ascend fx setting as a strength: off 0, low 0.5, medium 0.8 (default), high 1. */
	static float fx() {
		return switch (ClientState.d.fxLevel) {
			case 0 -> 0f;
			case 1 -> 0.5f;
			case 3 -> 1f;
			default -> 0.8f;
		};
	}

	/** A soft glow along all four edges of the screen, fading inward; the middle of the screen stays clear. */
	private static void edgeGlow(GuiGraphics g, int w, int h, int rgb, float alpha, int band) {
		if (alpha < 2 || band <= 0) return;
		rgb &= 0xFFFFFF;
		for (int i = 0; i < band; i++) {
			float f = 1f - i / (float) band;
			int a = (int) (alpha * f * f);
			if (a <= 0) break;
			int c = (Math.min(255, a) << 24) | rgb;
			g.fill(0, i, w, i + 1, c);
			g.fill(0, h - i - 1, w, h - i, c);
			g.fill(i, 0, i + 1, h, c);
			g.fill(w - i - 1, 0, w - i, h, c);
		}
	}

	private static long dodgeAt, perfectAt, critAt, bossAt, lastBeat;
	private static float critStrength;

	/** Dodge / Perfect Dodge / crit / boss kill, sent by the server (Fx.SCREEN_*). */
	public static void screenFx(int kind, float strength) {
		if (fx() <= 0) return;
		long now = System.currentTimeMillis();
		switch (kind) {
			case com.ascend.Fx.SCREEN_DODGE -> dodgeAt = now;
			case com.ascend.Fx.SCREEN_PERFECT_DODGE -> {
				perfectAt = now;
				dodgeAt = 0;
			}
			case com.ascend.Fx.SCREEN_CRIT -> {
				if (now - critAt < 280) { // multi-hit skills: one flash, not a strobe
					critStrength = Math.max(critStrength, strength);
					return;
				}
				critAt = now;
				critStrength = Math.min(1f, strength);
				if (ClientState.shakeTicks <= 0) ClientState.shakeStrength = 0;
				ClientState.shakeTicks = Math.max(ClientState.shakeTicks, 3);
				ClientState.shakeStrength = Math.max(ClientState.shakeStrength, 0.22f * fx());
			}
			case com.ascend.Fx.SCREEN_BOSS_KILL -> bossAt = now;
			default -> {}
		}
	}

	private static int classColor() {
		PlayerData d = ClientState.d;
		return d.job() == Job.NONE ? 0xFFE27A : d.job().color & 0xFFFFFF;
	}

	private static void drawScreenFx(GuiGraphics g, Font font, int w, int h) {
		float k = fx();
		if (k <= 0) return;
		long now = System.currentTimeMillis();
		int band = Math.max(14, Math.min(w, h) / 6);
		var pose = g.pose();

		// Alt dodge: a quick cool-white rim and wind streaks pulling in from the sides
		long age = now - dodgeAt;
		if (dodgeAt != 0 && age < 280) {
			float t = age / 280f, a = 1f - t;
			edgeGlow(g, w, h, 0xCFF4FF, 90 * k * a, band * 2 / 3);
			java.util.Random r = new java.util.Random(dodgeAt);
			for (int i = 0; i < 14; i++) {
				int y = (int) (h * (0.12f + 0.76f * r.nextFloat()));
				int len = (int) (w * (0.05f + 0.09f * r.nextFloat()) * (1f - t * 0.6f));
				int c = Ui.alpha((int) ((90 + r.nextInt(80)) * k * a), 0xEFFBFF);
				if (i % 2 == 0) g.fill(0, y, len, y + 1, c);
				else g.fill(w - len, y, w, y + 1, c);
			}
		}

		// Perfect Dodge: cool-blue edges and a faint wash while time slows, and the call-out
		age = now - perfectAt;
		if (perfectAt != 0 && age < 1400) {
			float in = Math.min(1f, age / 90f), out = age > 1000 ? 1f - (age - 1000) / 400f : 1f;
			float a = Math.max(0f, Math.min(in, out));
			g.fill(0, 0, w, h, Ui.alpha((int) (24 * k * a), 0x2050A0));
			edgeGlow(g, w, h, 0x7FD8FF, 125 * k * a, band);
			float pop = age < 160 ? 1.45f - 0.45f * (age / 160f) : 1f;
			if (a < 0.03f) a = 0; // (text with alpha under 4 would draw fully opaque)
			int ty = (int) (h * 0.30f);
			pose.pushPose();
			pose.translate(w / 2f, ty, 0);
			pose.scale(1.7f * pop, 1.7f * pop, 1f);
			String t = "PERFECT DODGE";
			if (a > 0) g.drawString(font, t, -font.width(t) / 2, 0, Ui.alpha(Math.max(5, (int) (255 * a)), 0xBFF0FF), true);
			pose.popPose();
			String sub = "next hit: sure crit";
			if (a > 0) g.drawString(font, sub, w / 2 - font.width(sub) / 2, ty + 17, Ui.alpha(Math.max(5, (int) (220 * a)), 0xFFFFFF), true);
		}

		// crit: a class-coloured burst at the edges and a small CRITICAL by the crosshair
		age = now - critAt;
		if (critAt != 0 && age < 260) {
			float t = age / 260f, a = 1f - t;
			int c = classColor();
			edgeGlow(g, w, h, c, 105 * k * (0.5f + 0.5f * critStrength) * a, band * 3 / 4);
			float diag = (float) Math.sqrt(w * w + h * h) / 2f;
			for (int i = 0; i < 10; i++) {
				float ang = (float) (i * Math.PI * 2 / 10 + (critAt % 613) * 0.01);
				float r0 = diag * (0.80f + 0.08f * t), r1 = r0 + diag * 0.14f;
				pose.pushPose();
				pose.translate(w / 2f, h / 2f, 0);
				pose.mulPose(com.mojang.math.Axis.ZP.rotation(ang));
				g.fillGradient(-1, (int) r0, 1, (int) r1, Ui.alpha(0, c), Ui.alpha((int) (170 * k * a), c));
				pose.popPose();
			}
		}
		if (critAt != 0 && age < 420) {
			float a = age > 260 ? 1f - (age - 260) / 160f : 1f;
			float pop = age < 90 ? 1.35f - 0.35f * (age / 90f) : 1f;
			pose.pushPose();
			pose.translate(w / 2f + 14, h / 2f - 16 - age / 60f, 0);
			pose.scale(pop, pop, 1f);
			if (a > 0.03f) g.drawString(font, "CRITICAL", 0, 0, Ui.alpha(Math.max(5, (int) (255 * a)), classColor()), true);
			pose.popPose();
		}

		// boss kill: a white flash, then warm edges while time slows (the server adds the letterbox)
		age = now - bossAt;
		if (bossAt != 0 && age < 2000) {
			float flash = Math.max(0f, 1f - age / 260f);
			if (flash > 0) g.fill(0, 0, w, h, Ui.alpha((int) (115 * k * flash), 0xFFFFFF));
			float a = age < 1400 ? Math.min(1f, age / 120f) : 1f - (age - 1400) / 600f;
			edgeGlow(g, w, h, 0xFFE9B0, 110 * k * a, band);
		}
	}

	/** While a power is active, a soft glow in its colour at the edges; under 25% HP, red edges that beat like a heart. */
	private static void drawStateGlow(GuiGraphics g, Minecraft mc, int w, int h) {
		float k = fx();
		if (k <= 0) return;
		PlayerData d = ClientState.d;
		long now = System.currentTimeMillis();
		int band = Math.max(14, Math.min(w, h) / 7);
		int color = -1;
		float base = 0, speed = 300;
		if (d.limitBreak > 0) { color = 0xFF2A2A; base = 80; speed = 160; }
		else if (d.awaken > 0) { color = d.job().color & 0xFFFFFF; base = 70; }
		else if (d.domain > 0) { color = 0x7A3CFF; base = 70; }
		else if (d.stealth > 0) { color = 0x0A0A1E; base = 120; speed = 600; }
		else if (d.overdrive > 0) { color = 0x4FC3F7; base = 40; speed = 250; }
		if (color >= 0) edgeGlow(g, w, h, color, base * k * (0.8f + 0.2f * (float) Math.sin(now / speed)), band);

		if (mc.player == null || mc.player.isCreative() || mc.player.isSpectator() || !mc.player.isAlive()) return;
		float hp = mc.player.getHealth() / Math.max(1f, mc.player.getMaxHealth());
		if (hp >= 0.25f) return;
		long period = hp < 0.1f ? 620 : 900; // faster close to death
		float ph = (now % period) / (float) period;
		float beat = Math.max(bump(ph, 0f), 0.7f * bump(ph, 0.18f)); // lub-dub
		float danger = 1f - hp / 0.25f;
		edgeGlow(g, w, h, 0xB00000, (45 + 55 * danger) * k * (0.45f + 0.55f * beat), band);
		long idx = now / period;
		if (d.fxLevel >= 2 && d.option(com.ascend.PlayerData.OPT_NO_HEARTBEAT) && idx != lastBeat && !mc.isPaused()) {
			lastBeat = idx;
			mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.WARDEN_HEARTBEAT, 1f, 0.3f * k));
		}
	}

	private static float bump(float ph, float at) {
		float x = (ph - at) / 0.09f;
		return x < 0 || x > 1 ? 0 : (float) Math.sin(x * Math.PI);
	}

	private static long letterboxUntil, letterboxStart;

	public static void letterbox(int ticks) {
		long now = System.currentTimeMillis();
		if (now <= letterboxUntil) { // already showing: just keep them up longer
			letterboxUntil = Math.max(letterboxUntil, now + ticks * 50L);
			return;
		}
		letterboxStart = now;
		letterboxUntil = now + ticks * 50L;
	}

	/** Cinematic black bars during finishers. */
	private static void drawLetterbox(GuiGraphics g, int w, int h) {
		long now = System.currentTimeMillis();
		if (now > letterboxUntil + 300) return;
		float in = Math.min(1f, (now - letterboxStart) / 250f);
		float out = now > letterboxUntil ? 1f - (now - letterboxUntil) / 300f : 1f;
		int bar = (int) (h * 0.11f * Math.min(in, out));
		g.fill(0, 0, w, bar, 0xFF000000);
		g.fill(0, h - bar, w, h, 0xFF000000);
	}

	// ---------------------------------------------------------------- System pop-ups

	private static void drawMessages(GuiGraphics g, Font font, int screenW, int screenH) {
		long now = System.currentTimeMillis();
		MESSAGES.removeIf(m -> now - m.start() > life(m));
		int y = (int) (screenH * 0.22); // below boss bars
		for (Msg m : MESSAGES) {
			long age = now - m.start();
			float alpha = Math.min(1f, age / 150f);
			if (age > life(m) - 500) alpha = (life(m) - age) / 500f;
			if (alpha < 0.05f) continue;

			int boxW = Math.min(screenW - 20, Math.max(font.width(m.title()), font.width(m.body())) + 28);
			int boxH = 28;
			int x = (screenW - boxW) / 2;
			int by = y - (int) ((1 - Math.min(1f, age / 150f)) * 10);

			// the window "unfolds" horizontally, then the text types itself out
			float open = Math.min(1f, age / 180f);
			int ow = Math.max(8, (int) (boxW * (1 - (1 - open) * (1 - open))));
			int ox = (screenW - ow) / 2;
			Ui.panel(g, ox, by, ow, boxH, m.color(), alpha);
			g.fill(ox + 3, by + 4, ox + 5, by + boxH - 4, withAlpha(m.color(), alpha)); // accent stripe
			if (open >= 1f) {
				int chars = (int) Math.min(m.body().length(), Math.max(0, age - 180) / 14);
				String body = m.body().substring(0, chars);
				Ui.glowText(g, font, m.title(), screenW / 2, by + 4, withAlpha(m.color(), alpha));
				g.drawString(font, body, (screenW - font.width(m.body())) / 2, by + 16, withAlpha(0xFFFFFFFF, alpha), true);
				if (chars < m.body().length() && (now / 120) % 2 == 0) {
					int cx = (screenW - font.width(m.body())) / 2 + font.width(body);
					g.fill(cx + 1, by + 16, cx + 2, by + 24, withAlpha(m.color(), alpha));
				}
			}
			y += boxH + 4;
		}
	}

	private static int withAlpha(int argb, float alpha) {
		int a = (int) (((argb >>> 24) & 0xFF) * alpha);
		return (Math.max(5, a) << 24) | (argb & 0xFFFFFF);
	}
}
