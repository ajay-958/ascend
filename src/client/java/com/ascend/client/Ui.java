package com.ascend.client;

import com.ascend.Ascend;
import com.ascend.Formulas;
import com.ascend.PlayerData;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** The "System window" look: glassy blue panels, bracket corners, glossy bars, skill icons and styled buttons. */
public final class Ui {
	private Ui() {}

	public static final int BLUE = 0xFF4FC3F7;

	// ---------------------------------------------------------------- 2.37 theming

	/** The theme of the System window being drawn right now; null while the HUD draws (it keeps the classic look). */
	static Theme T = null;
	/** Bars fill up from empty when a window opens (1 = full value). */
	static float fillK = 1f;
	/** The window's unfold reveal, in real screen pixels (-1 = none). Set by FitScreen, applied by window(). */
	static int revealY0 = -1, revealY1 = -1;
	static boolean revealOn = false;

	static Theme th() {
		return T != null ? T : Theme.SYSTEM;
	}

	/** The accent colour of the place you're in: what screens use instead of a fixed blue. */
	static int accent() {
		return T != null ? T.accent() : Theme.now().accent();
	}

	static int rgb(int argb) {
		return argb & 0xFFFFFF;
	}

	static int alpha(int a, int rgb) {
		return (Mth.clamp(a, 0, 255) << 24) | (rgb & 0xFFFFFF);
	}

	static int mix(int a, int b, float f) {
		int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
		int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
		return ((int) (ar + (br - ar) * f) << 16) | ((int) (ag + (bg - ag) * f) << 8) | (int) (ab + (bb - ab) * f);
	}

	private static int mixArgb(int a, int b, float f) {
		int aa = (a >>> 24), ba = (b >>> 24);
		return ((int) (aa + (ba - aa) * f) << 24) | mix(a, b, f);
	}

	static float ease(float t) {
		t = Mth.clamp(t, 0f, 1f);
		return 1f - (1f - t) * (1f - t) * (1f - t);
	}

	/** A scissor given in the current (possibly scaled) GUI coordinates. */
	static void scissor(GuiGraphics g, int x0, int y0, int x1, int y1) {
		var m = g.pose().last().pose();
		g.enableScissor(Math.round(x0 * m.m00() + m.m30()), Math.round(y0 * m.m11() + m.m31()),
				Math.round(x1 * m.m00() + m.m30()), Math.round(y1 * m.m11() + m.m31()));
	}

	/** A floating System window. Inside System screens it gets the themed, cut-corner frame. */
	static void panel(GuiGraphics g, int x, int y, int w, int h, int accent, float opacity) {
		if (T != null) {
			framed(g, x, y, w, h, accent, opacity);
			return;
		}
		int a = Math.round(255 * opacity);
		int c = rgb(accent);
		g.fill(x + 3, y + 3, x + w + 3, y + h + 3, alpha(a * 40 / 100, 0));                     // drop shadow
		g.fillGradient(x, y, x + w, y + h, alpha(a * 94 / 100, 0x0E1D36), alpha(a * 94 / 100, 0x050A14));
		g.fillGradient(x + 1, y + 1, x + w - 1, y + Math.min(14, h / 3), alpha(a * 22 / 100, c), alpha(0, c)); // top glow
		for (int yy = y + 3; yy < y + h - 2; yy += 3) g.fill(x + 1, yy, x + w - 1, yy + 1, alpha(a * 3 / 100, c)); // scanlines
		g.renderOutline(x, y, w, h, alpha(a * 55 / 100, c));
		g.renderOutline(x + 2, y + 2, w - 4, h - 4, alpha(a * 14 / 100, c));
		brackets(g, x - 1, y - 1, w + 2, h + 2, Math.min(12, Math.min(w, h) / 3), alpha(a, c));
	}

	static void panel(GuiGraphics g, int x, int y, int w, int h, int accent) {
		panel(g, x, y, w, h, accent, 1f);
	}

	private static final ResourceLocation GRAIN = Ascend.id("textures/gui/theme/grain.png");
	private static final ResourceLocation SMOKE = Ascend.id("textures/gui/theme/smoke.png");
	private static final ResourceLocation CRACKS = Ascend.id("textures/gui/theme/cracks.png");

	/** The premium frame: cut corners, soft outer glow, themed gradient, fine grain, double hairline border. */
	static void framed(GuiGraphics g, int x, int y, int w, int h, int accent, float opacity) {
		if (revealY0 >= 0 && !revealOn) {   // the first System panel of the frame starts the unfold reveal
			g.enableScissor(-10000, revealY0, 20000, revealY1);
			revealOn = true;
		}
		Theme t = th();
		int a = Math.round(255 * opacity);
		int c = rgb(accent);
		int k = Math.max(2, Math.min(6, Math.min(w, h) / 8));
		cutFill(g, x + 3, y + 4, w, h, k, alpha(a * 45 / 100, 0), alpha(a * 45 / 100, 0));               // shadow
		for (int i = 3; i >= 1; i--) cutOutline(g, x - i, y - i, w + 2 * i, h + 2 * i, k + i, alpha(a * (5 + (3 - i) * 7) / 100, c)); // glow
		cutFill(g, x, y, w, h, k, alpha(a * 95 / 100, t.bgTop()), alpha(a * 96 / 100, t.bgBot()));
		g.fillGradient(x + k, y + 1, x + w - k, y + Math.min(18, h / 3), alpha(a * 18 / 100, c), alpha(0, c)); // top sheen
		if (w * h > 6000) {                                                                                       // grain
			RenderSystem.enableBlend();
			g.setColor(1f, 1f, 1f, opacity);
			for (int gx = x + 1; gx < x + w - 1; gx += 64) {
				for (int gy = y + k; gy < y + h - k; gy += 64) {
					int tw = Math.min(64, x + w - 1 - gx), tht = Math.min(64, y + h - k - gy);
					g.blit(GRAIN, gx, gy, tw, tht, 0f, 0f, tw, tht, 64, 64);
				}
			}
			g.setColor(1f, 1f, 1f, 1f);
			RenderSystem.disableBlend();
		}
		for (int yy = y + 4; yy < y + h - 3; yy += 4) g.fill(x + 1, yy, x + w - 1, yy + 1, alpha(a * 2 / 100, c)); // faint scanlines
		cutOutline(g, x, y, w, h, k, alpha(a * 62 / 100, c));
		cutOutline(g, x + 2, y + 2, w - 4, h - 4, Math.max(1, k - 1), alpha(a * 15 / 100, c));
		// bright cut corners with short stubs (the anime HUD signature, cut-corner edition)
		int len = Math.min(14, Math.min(w, h) / 4), bright = alpha(a, Ui.lighten(c, 0.15f));
		for (int i = 0; i <= k; i++) {
			g.fill(x + k - i - 1, y + i - 1, x + k - i + 1, y + i + 1, bright);
			g.fill(x + w - k + i - 1, y + i - 1, x + w - k + i + 1, y + i + 1, bright);
			g.fill(x + k - i - 1, y + h - i - 1, x + k - i + 1, y + h - i + 1, bright);
			g.fill(x + w - k + i - 1, y + h - i - 1, x + w - k + i + 1, y + h - i + 1, bright);
		}
		g.fill(x + k, y - 1, x + k + len, y + 1, bright);
		g.fill(x - 1, y + k, x + 1, y + k + len, bright);
		g.fill(x + w - k - len, y - 1, x + w - k, y + 1, bright);
		g.fill(x + w - 1, y + k, x + w + 1, y + k + len, bright);
		g.fill(x + k, y + h - 1, x + k + len, y + h + 1, bright);
		g.fill(x - 1, y + h - k - len, x + 1, y + h - k, bright);
		g.fill(x + w - k - len, y + h - 1, x + w - k, y + h + 1, bright);
		g.fill(x + w - 1, y + h - k - len, x + w + 1, y + h - k, bright);
	}

	/** A rectangle with its four corners cut at 45 degrees, filled with a vertical gradient. */
	static void cutFill(GuiGraphics g, int x, int y, int w, int h, int k, int top, int bot) {
		for (int i = 0; i < k; i++) {
			g.fill(x + k - i, y + i, x + w - k + i, y + i + 1, mixArgb(top, bot, i / (float) h));
			g.fill(x + k - i, y + h - 1 - i, x + w - k + i, y + h - i, mixArgb(top, bot, (h - 1 - i) / (float) h));
		}
		g.fillGradient(x, y + k, x + w, y + h - k, mixArgb(top, bot, k / (float) h), mixArgb(top, bot, (h - k) / (float) h));
	}

	static void cutOutline(GuiGraphics g, int x, int y, int w, int h, int k, int col) {
		g.fill(x + k, y, x + w - k, y + 1, col);
		g.fill(x + k, y + h - 1, x + w - k, y + h, col);
		g.fill(x, y + k, x + 1, y + h - k, col);
		g.fill(x + w - 1, y + k, x + w, y + h - k, col);
		for (int i = 1; i < k; i++) {
			g.fill(x + k - i, y + i, x + k - i + 1, y + i + 1, col);
			g.fill(x + w - 1 - k + i, y + i, x + w - k + i, y + i + 1, col);
			g.fill(x + k - i, y + h - 1 - i, x + k - i + 1, y + h - i, col);
			g.fill(x + w - 1 - k + i, y + h - 1 - i, x + w - k + i, y + h - i, col);
		}
	}

	/**
	 * The main System window: the themed frame, the place's animated backdrop, corner ornaments, the emblem and the
	 * "SYSTEM" label. Screens call this first thing; it also starts the unfold reveal.
	 */
	static void window(GuiGraphics g, Font font, int x, int y, int w, int h) {
		Theme t = th();
		framed(g, x, y, w, h, t.accent(), 1f);
		if (ClientState.d.fxLevel > 0) backdrop(g, t, x, y, w, h);
		// trim diamonds on the top and bottom edge
		int cx = x + w / 2, trim = t.trim();
		for (int i = -2; i <= 2; i++) {
			int half = 2 - Math.abs(i);
			g.fill(cx - half, y + i, cx + half + 1, y + i + 1, alpha(255, trim));
			g.fill(cx - half, y + h - 1 + i, cx + half + 1, y + h + i, alpha(255, trim));
		}
		g.fill(cx - 22, y, cx - 4, y + 1, alpha(200, trim));
		g.fill(cx + 5, y, cx + 23, y + 1, alpha(200, trim));
		// corner ornaments: the same piece turned for each corner
		for (int q = 0; q < 4; q++) {
			int ox = q == 0 || q == 3 ? x : x + w, oy = q < 2 ? y : y + h;
			g.pose().pushPose();
			g.pose().translate(ox, oy, 0);
			g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(90 * q));
			tinted(g, t.corner('a'), -1, -1, 22, t.accent(), 1f);
			tinted(g, t.corner('b'), -1, -1, 22, t.trim(), 1f);
			g.pose().popPose();
		}
		tinted(g, t.emblem(), x + 6, y - 12, 10, t.accent(), 1f);
		g.drawString(font, "SYSTEM", x + 19, y - 10, alpha(0xCC, t.accent()));
	}

	static void tinted(GuiGraphics g, ResourceLocation tex, int x, int y, int size, int color, float a) {
		RenderSystem.enableBlend();
		g.setColor(((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f, a);
		g.blit(tex, x, y, size, size, 0f, 0f, 64, 64, 64, 64);
		g.setColor(1f, 1f, 1f, 1f);
		RenderSystem.disableBlend();
	}

	private static float hash(int i, int salt) {
		int n = i * 374761393 + salt * 668265263;
		n = (n ^ (n >>> 13)) * 1274126177;
		return ((n ^ (n >>> 16)) & 0xFFFFFF) / (float) 0x1000000;
	}

	/** Quiet animated backdrops for some places. Everything is a pure function of the clock: no state, no cost. */
	static void backdrop(GuiGraphics g, Theme t, int x, int y, int w, int h) {
		double now = (net.minecraft.Util.getMillis() % 3_600_000L) / 1000.0;
		int acc = rgb(t.accent()), trim = rgb(t.trim());
		int x0 = x + 3, x1 = x + w - 3, y0 = y + 3, y1 = y + h - 3, iw = x1 - x0, ih = y1 - y0;
		int many = ClientState.d.fxLevel >= 2 ? 1 : 0;
		switch (t.fx()) {
			case EMBERS -> {
				int heat = (int) (16 + 7 * Math.sin(now * 1.6));
				g.fillGradient(x0, y + h * 3 / 5, x1, y1, alpha(0, acc), alpha(heat, acc));
				int n = 18 + many * 12;
				for (int i = 0; i < n; i++) {
					double speed = 10 + hash(i, 1) * 18;
					double p = (now * speed / ih + hash(i, 3)) % 1.0;
					int px = x0 + (int) (hash(i, 2) * iw + Math.sin(now * 1.4 + i * 1.7) * 4 + p * 10 * (hash(i, 4) - 0.5));
					int py = y1 - 1 - (int) (p * (ih - 2));
					if (px < x0 || px >= x1 - 1) continue;
					double life = (1 - p) * (0.65 + 0.35 * Math.sin(now * 9 + i));
					int sz = hash(i, 5) < 0.3 ? 2 : 1;
					g.fill(px, py, px + sz, py + sz, alpha((int) (210 * life), p < 0.35 ? trim : acc));
				}
			}
			case STARS -> {
				int n = 26 + many * 14;
				for (int i = 0; i < n; i++) {
					int px = x0 + (int) ((hash(i, 2) * iw + now * (0.6 + hash(i, 6) * 1.4)) % iw);
					int py = y0 + (int) (hash(i, 3) * ih);
					double tw = Math.pow(Math.max(0, Math.sin(now * (0.7 + hash(i, 4) * 1.8) + i * 7)), 3);
					int al = (int) (40 + 170 * tw), col = mix(trim, 0xFFFFFF, 0.4f);
					g.fill(px, py, px + 1, py + 1, alpha(al, col));
					if (hash(i, 5) < 0.18) {
						g.fill(px - 1, py, px, py + 1, alpha(al / 2, col));
						g.fill(px + 1, py, px + 2, py + 1, alpha(al / 2, col));
						g.fill(px, py - 1, px + 1, py, alpha(al / 2, col));
						g.fill(px, py + 1, px + 1, py + 2, alpha(al / 2, col));
					}
				}
				int cycle = (int) (now / 9);
				double ph = (now % 9) / 9;
				if (ph < 0.09) {                                                                 // a shooting star now and then
					double q = ph / 0.09;
					int sx = x0 + iw / 2 + (int) (hash(cycle, 7) * iw / 2), sy = y0 + 6 + (int) (hash(cycle, 8) * ih / 3);
					for (int j = 0; j < 14; j++) {
						double qq = q - j * 0.012;
						if (qq < 0) break;
						int px = sx - (int) (qq * 90), py = sy + (int) (qq * 40);
						if (px > x0 && px < x1 && py < y1) g.fill(px, py, px + 1, py + 1, alpha(220 - j * 15, 0xFFFFFF));
					}
				}
			}
			case BUBBLES -> {
				for (int b = 0; b < 3; b++) {                                                     // slow caustic bands
					int by = y0 + (int) ((now * 5 + b * ih / 3.0) % ih);
					int top = Math.max(y0, by - 8), bot = Math.min(y1, by + 8);
					if (bot - top > 2) {
						g.fillGradient(x0, top, x1, by, alpha(0, acc), alpha(12, acc));
						g.fillGradient(x0, by, x1, bot, alpha(12, acc), alpha(0, acc));
					}
				}
				int n = 12 + many * 8;
				for (int i = 0; i < n; i++) {
					double speed = 6 + hash(i, 1) * 10;
					double p = (now * speed / ih + hash(i, 3)) % 1.0;
					int px = x0 + 2 + (int) (hash(i, 2) * (iw - 6) + Math.sin(now * 1.1 + i) * 3);
					int py = y1 - 4 - (int) (p * (ih - 6));
					int al = (int) (150 * Math.sin(Math.PI * p));
					int col = mix(acc, trim, 0.5f);
					if (hash(i, 5) < 0.45) {
						g.fill(px + 1, py, px + 2, py + 1, alpha(al, col));
						g.fill(px, py + 1, px + 1, py + 2, alpha(al, col));
						g.fill(px + 2, py + 1, px + 3, py + 2, alpha(al, col));
						g.fill(px + 1, py + 2, px + 2, py + 3, alpha(al, col));
					} else g.fill(px, py, px + 1, py + 1, alpha(al, col));
				}
			}
			case SMOKE -> {
				scissor(g, x0, y0, x1, y1);
				for (int i = 0; i < 7; i++) {
					int size = 70 + (int) (hash(i, 1) * 50);
					double sp = 3 + hash(i, 2) * 5;
					int bx = x0 - size + (int) ((hash(i, 3) * (iw + size) + now * sp) % (iw + size));
					boolean low = i % 3 != 0;
					int by = low ? y1 - size / 2 - (int) (hash(i, 4) * 30) : y0 - size / 3 + (int) (hash(i, 4) * 16);
					float al = 0.13f + 0.05f * (float) Math.sin(now * 0.7 + i);
					tintedBig(g, SMOKE, bx, by, size, i % 2 == 0 ? acc : 0x000000, i % 2 == 0 ? al : al * 2.2f);
				}
				scissorOff(g);
				for (int i = 0; i < 6 + many * 4; i++) {                                         // a few gold motes
					double p = (now * (4 + hash(i, 1) * 5) / ih + hash(i, 3)) % 1.0;
					int px = x0 + (int) (hash(i, 2) * iw), py = y1 - 2 - (int) (p * (ih - 4));
					g.fill(px, py, px + 1, py + 1, alpha((int) (190 * Math.sin(Math.PI * p)), trim));
				}
			}
			case CRACKS, ASH -> {
				boolean cracks = t.fx() == Theme.Fx.CRACKS;
				double beat = Math.pow(Math.max(0, Math.sin(now * 2.4)), 6) + 0.6 * Math.pow(Math.max(0, Math.sin(now * 2.4 - 0.5)), 8);
				if (cracks) {
					scissor(g, x0, y0, x1, y1);
					float al = 0.10f + 0.28f * (float) beat;
					tintedBig(g, CRACKS, x0 - 6, y1 - 118, 124, acc, al);
					g.pose().pushPose();
					g.pose().translate(x1 + 6, y0, 0);
					g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(180));
					tintedBig(g, CRACKS, 0, -118, 124, acc, al * 0.8f);
					g.pose().popPose();
					scissorOff(g);
				}
				int edge = (int) (10 + 22 * beat);                                                // a red pulse from the edges
				g.fillGradient(x0, y0, x1, y0 + 18, alpha(edge, acc), alpha(0, acc));
				g.fillGradient(x0, y1 - 18, x1, y1, alpha(0, acc), alpha(edge, acc));
				int n = 16 + many * 10;
				for (int i = 0; i < n; i++) {                                                     // falling ash, a few sparks
					double sp = 7 + hash(i, 1) * 10;
					double p = (now * sp / ih + hash(i, 3)) % 1.0;
					int px = x0 + (int) (hash(i, 2) * iw + Math.sin(now * 0.9 + i) * 5), py = y0 + 1 + (int) (p * (ih - 3));
					if (px < x0 || px >= x1) continue;
					boolean spark = hash(i, 5) < 0.3;
					int al = (int) ((spark ? 200 : 120) * Math.sin(Math.PI * p));
					g.fill(px, py, px + 1, py + (spark ? 1 : 2), alpha(al, spark ? trim : 0x3A3436));
				}
			}
			default -> { }
		}
	}

	private static void scissorOff(GuiGraphics g) {
		g.disableScissor();
	}

	private static void tintedBig(GuiGraphics g, ResourceLocation tex, int x, int y, int size, int color, float a) {
		int n = tex == CRACKS ? 128 : 64;
		RenderSystem.enableBlend();
		g.setColor(((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f, Mth.clamp(a, 0f, 1f));
		g.blit(tex, x, y, size, size, 0f, 0f, n, n, n, n);
		g.setColor(1f, 1f, 1f, 1f);
		RenderSystem.disableBlend();
	}

	/** Bright L-shaped corners, the anime HUD signature. */
	static void brackets(GuiGraphics g, int x, int y, int w, int h, int len, int color) {
		int r = x + w, b = y + h;
		g.fill(x, y, x + len, y + 2, color);
		g.fill(x, y, x + 2, y + len, color);
		g.fill(r - len, y, r, y + 2, color);
		g.fill(r - 2, y, r, y + len, color);
		g.fill(x, b - 2, x + len, b, color);
		g.fill(x, b - len, x + 2, b, color);
		g.fill(r - len, b - 2, r, b, color);
		g.fill(r - 2, b - len, r, b, color);
	}

	/**
	 * 2.38: every bar in the mod (HP, MP, XP, Burst, party, tutorial, quests, boss bars, window bars) is drawn here, so
	 * they all look the same as the HP bar: a dark cut-corner backing with a hairline frame in the place's colour, a
	 * dark track, a glossy fill with a bright end cap, and 10% ticks.
	 */
	static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int color) {
		bar(g, x, y, w, h, frac, -1f, color, 10);
	}

	/** trail: a white "just lost" section up to this fraction (-1 = none). ticks: how many segments to mark. */
	static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, float trail, int color, int ticks) {
		frac = Mth.clamp(frac, 0f, 1f) * fillK;
		int c = rgb(color);
		int frame = rgb(T != null ? T.accent() : Theme.now().accent());
		int o = h >= 5 ? 2 : 1, k = h >= 5 ? 2 : 1;
		cutFill(g, x - o, y - o, w + 2 * o, h + 2 * o, k, 0xD00A0C12, 0xD0040508);
		cutOutline(g, x - o, y - o, w + 2 * o, h + 2 * o, k, alpha(170, frame));
		g.fillGradient(x, y, x + w, y + h, alpha(255, darken(c, 0.78f)), alpha(255, darken(c, 0.88f)));
		int fw = Math.round(w * frac);
		if (trail > frac) {
			int tw = Math.round(w * Math.min(1f, trail));
			g.fillGradient(x + fw, y, x + tw, y + h, alpha(235, 0xFFF4F0), alpha(200, 0xE8DCD6));
		}
		if (fw > 0) {
			g.fillGradient(x, y, x + fw, y + h, alpha(255, lighten(c, 0.1f)), alpha(255, darken(c, 0.28f)));
			if (h >= 3) g.fill(x, y, x + fw, y + 1, alpha(110, lighten(c, 0.7f)));
			if (fw < w) g.fill(x + fw - 1, y - 1, x + fw + 1, y + h + 1, alpha(210, lighten(c, 0.6f)));
		}
		if (ticks > 1 && w >= 40) {
			int th = Math.max(1, (h + 1) / 3);   // short marks along the bottom, like the HP bar
			for (int i = 1; i < ticks; i++) g.fill(x + w * i / ticks, y + h - th, x + w * i / ticks + 1, y + h, 0x50000000);
		}
	}

	private static final Map<Object, float[]> TRAILS = new HashMap<>();

	/** The damage trail for a bar keyed by anything: follows the value up at once, lags behind on the way down. */
	static float trail(Object key, float frac) {
		long now = net.minecraft.Util.getMillis();
		float[] t = TRAILS.get(key);
		if (t == null || now - (long) t[2] > 2000) {
			if (TRAILS.size() > 64) TRAILS.clear();
			TRAILS.put(key, new float[]{frac, frac, now, now});
			return frac;
		}
		float dt = Math.min(0.1f, (now - (long) t[2]) / 1000f);
		t[2] = now;
		if (frac < t[1] - 0.001f) t[3] = now;          // just took damage
		t[1] = frac;
		if (t[0] < frac) t[0] = frac;
		else if (now - (long) t[3] > 450) t[0] = Math.max(frac, t[0] - dt * Math.max(0.35f, (t[0] - frac) * 3f));
		return t[0];
	}

	private static final int[] BOSS_COLORS = {0xFF5AC8, 0x4FA8FF, 0xE0383C, 0x5ADC5A, 0xFFD23C, 0xA060FF, 0xE8E8F0};

	/** Vanilla boss bars (ours, the Wither, the Ender Dragon) in the same style, with notches and a damage trail. */
	public static void bossBar(GuiGraphics g, int x, int y, net.minecraft.world.BossEvent e) {
		float p = e.getProgress();
		int notches = switch (e.getOverlay()) {
			case NOTCHED_6 -> 6;
			case NOTCHED_10 -> 10;
			case NOTCHED_12 -> 12;
			case NOTCHED_20 -> 20;
			default -> 10;
		};
		bar(g, x, y, 182, 5, p, trail(e.getId(), p), 0xFF000000 | BOSS_COLORS[e.getColor().ordinal() % BOSS_COLORS.length], notches);
	}

	static int lighten(int rgb, float f) {
		int r = (rgb >> 16) & 0xFF, gg = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
		return ((int) (r + (255 - r) * f) << 16) | ((int) (gg + (255 - gg) * f) << 8) | (int) (b + (255 - b) * f);
	}

	static int darken(int rgb, float f) {
		int r = (rgb >> 16) & 0xFF, gg = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
		return ((int) (r * (1 - f)) << 16) | ((int) (gg * (1 - f)) << 8) | (int) (b * (1 - f));
	}

	/** Text with a soft coloured glow behind it. */
	static void glowText(GuiGraphics g, Font font, String text, int cx, int y, int color) {
		int glow = alpha(70, rgb(color));
		for (int[] o : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
			g.drawString(font, text, cx - font.width(text) / 2 + o[0], y + o[1], glow, false);
		}
		g.drawString(font, text, cx - font.width(text) / 2, y, color, true);
	}

	// ---------------------------------------------------------------- skill icons

	private static final Map<String, ResourceLocation> ICONS = new HashMap<>();

	static ResourceLocation icon(String id) {
		return ICONS.computeIfAbsent(id, k -> Ascend.id("textures/gui/skills/" + k + ".png"));
	}

	/** Icon id for a skill slot: "Sovereign's Domain" -> sovereign_domain. */
	static String iconId(PlayerData d, int slot) {
		if (!Formulas.unlocked(d, slot)) return "locked";
		if (slot == Formulas.OVERDRIVE) return "overdrive";
		if (slot == Formulas.AUTHORITY) return "authority";
		return d.job().iconIds()[slot - Formulas.SKILL_A];
	}

	static void drawIcon(GuiGraphics g, String id, int x, int y, int size, float brightness) {
		RenderSystem.enableBlend();
		g.setColor(brightness, brightness, brightness, 1f);
		g.blit(icon(id), x, y, size, size, 0f, 0f, 32, 32, 32, 32);
		g.setColor(1f, 1f, 1f, 1f);
		RenderSystem.disableBlend();
	}

	// ---------------------------------------------------------------- buttons

	/** A System-styled button. Tabs draw as tabs, with the selected one lit up. Hover and selection ease in and out. */
	public static class SysButton extends Button {
		private final int accent;
		private final boolean tab;
		boolean selected;
		private float hov, sel;
		private long last;
		/** Per tab row (keyed by y): where the sliding underline is, so it glides between tabs. */
		static final Map<Integer, float[]> UNDERLINE = new HashMap<>();

		SysButton(int x, int y, int w, int h, String label, Runnable action, int accent, boolean tab) {
			super(x, y, w, h, Component.literal(label), b -> action.run(), DEFAULT_NARRATION);
			this.accent = accent;
			this.tab = tab;
		}

		@Override
		protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
			Font font = Minecraft.getInstance().font;
			int x = getX(), y = getY(), w = getWidth(), h = getHeight();
			int c = rgb(accent);
			Theme t = th();
			boolean hover = isHoveredOrFocused() && active;
			long now = System.nanoTime();
			float dt = last == 0 ? 1f : Math.min(0.1f, (now - last) / 1e9f);
			last = now;
			float k = 1f - (float) Math.exp(-dt * 16f);
			hov += ((hover ? 1f : 0f) - hov) * k;
			sel += ((selected ? 1f : 0f) - sel) * k;
			if (tab) {
				g.fill(x, y, x + w, y + h, alpha((int) (0x60 + 40 * hov), mix(0x000000, c, 0.18f * hov)));
				if (sel > 0.01f) g.fillGradient(x, y, x + w, y + h, alpha((int) (150 * sel), c), alpha((int) (36 * sel), c));
				g.fill(x, y + h - 1, x + w, y + h, alpha(70, c));
				if (selected) {
					float[] u = UNDERLINE.computeIfAbsent(y, key -> new float[]{x, w, 0});
					long ms = net.minecraft.Util.getMillis();
					float udt = u[2] == 0 ? 1f : Math.min(0.1f, (ms - u[2]) / 1000f);
					u[2] = ms;
					float uk = 1f - (float) Math.exp(-udt * 18f);
					if (Math.abs(u[0] - x) > 400) u[0] = x;
					u[0] += (x - u[0]) * uk;
					u[1] += (w - u[1]) * uk;
					int ux = Math.round(u[0]), uw = Math.round(u[1]);
					g.fill(ux - 1, y + h - 3, ux + uw + 1, y + h + 1, alpha(60, c));
					g.fill(ux, y + h - 2, ux + uw, y + h, alpha(255, lighten(c, 0.2f)));
				}
				int tc = 0xFF000000 | mix(mix(rgb(t.muted()), c, 0.25f), 0xFFFFFF, Math.max(sel, hov * 0.7f));
				g.drawCenteredString(font, getMessage(), x + w / 2, y + (h - 8) / 2, tc);
				return;
			}
			if (!active) {
				g.fill(x, y, x + w, y + h, 0x50000000);
				g.renderOutline(x, y, w, h, 0x60808080);
				g.drawCenteredString(font, getMessage(), x + w / 2, y + (h - 8) / 2, 0xFF667080);
				return;
			}
			if (hov > 0.02f) g.renderOutline(x - 1, y - 1, w + 2, h + 2, alpha((int) (70 * hov), c));      // soft glow
			g.fillGradient(x, y, x + w, y + h, alpha((int) (55 + 75 * hov), c), alpha((int) (30 + 50 * hov), darken(c, 0.3f)));
			g.renderOutline(x, y, w, h, alpha((int) (170 + 85 * hov), c));
			g.fill(x + 1, y + 1, x + w - 1, y + 2, alpha((int) (25 + 100 * hov), 0xFFFFFF));
			int tc = 0xFF000000 | mix(mix(rgb(t.text()), c, 0.12f), 0xFFFFFF, hov);
			g.drawCenteredString(font, getMessage(), x + w / 2, y + (h - 8) / 2, tc);
		}
	}
}
