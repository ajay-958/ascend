package com.ascend.client;

import com.ascend.Achievements;
import com.ascend.Achievements.Ach;
import com.ascend.Achievements.Category;
import com.ascend.Achievements.Rarity;
import com.ascend.PlayerData;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.36: the Achievements window (O), in the same System style as the Status window. Category tabs along the top,
 * a summary strip (overall % and a medal per rarity that also filters by rarity), and a grid of achievement cards:
 * a hexagonal medal framed in the rarity's colour with the category's emblem (a lock while it's locked), the name,
 * what to do, and a progress bar. Hover a card for its reward. Scroll with the mouse wheel.
 */
public class AchievementsScreen extends FitScreen {
	private static final int W = 384, H = 304, CARD_H = 46, GAP = 6;
	private final int BLUE = theme.accent(), WHITE = theme.text(), GREY = theme.muted();
	private static final String[] TABS = {"All", "Progress", "Combat", "Gates", "Bosses", "World", "Gear"};
	private static final String[] EMBLEM = {"progress", "combat", "gates", "bosses", "world", "gear"};
	private static int tab = 0;       // 0 = all, else Category ordinal + 1
	private static int rarity = -1;   // -1 = every rarity
	private static int filter = 0;    // 0 all, 1 unlocked, 2 locked
	private int left, top;
	private double scroll;
	private final long opened = System.currentTimeMillis();

	public AchievementsScreen() {
		super(Component.literal("Achievements"));
	}

	static ResourceLocation tex(String name) {
		return com.ascend.Ascend.id("textures/gui/achievements/" + name + ".png");
	}

	/** A hexagonal medal: the rarity frame, and the category emblem (or a lock). */
	static void medal(GuiGraphics g, Ach a, int x, int y, int size, boolean done, long now) {
		Rarity r = a.rarity();
		RenderSystem.enableBlend();
		float b = done ? 1f : 0.42f;
		if (done && r.ordinal() >= Rarity.LEGENDARY.ordinal()) b = 0.9f + 0.1f * (float) Math.sin(now / 300.0); // a slow shimmer
		g.setColor(b, b, b, 1f);
		g.blit(tex("frame_" + r.name().toLowerCase()), x, y, size, size, 0f, 0f, 64, 64, 64, 64);
		g.setColor(1f, 1f, 1f, 1f);
		int e = size * 5 / 8, o = (size - e) / 2;
		g.blit(tex(done ? "emblem_" + EMBLEM[a.cat().ordinal()] : "emblem_lock"), x + o, y + o, e, e, 0f, 0f, 64, 64, 64, 64);
		RenderSystem.disableBlend();
	}

	private List<Ach> shown() {
		PlayerData d = ClientState.d;
		List<Ach> out = new ArrayList<>();
		for (Ach a : Achievements.ALL) {
			if (tab > 0 && a.cat().ordinal() != tab - 1) continue;
			if (rarity >= 0 && a.rarity().ordinal() != rarity) continue;
			boolean done = a.done(d);
			if ((filter == 1 && !done) || (filter == 2 && done)) continue;
			out.add(a);
		}
		// unlocked first, then by rarity, then the closest to done
		out.sort((x, y) -> {
			int dx = x.done(d) ? 0 : 1, dy = y.done(d) ? 0 : 1;
			if (dx != dy) return dx - dy;
			if (x.rarity() != y.rarity()) return x.rarity().ordinal() - y.rarity().ordinal();
			return Float.compare(y.progress(d) / (float) y.target(), x.progress(d) / (float) x.target());
		});
		return out;
	}

	private void rebuild() {
		scroll = 0;
		clearWidgets();
		init();
	}

	@Override
	protected void init() {
		fit(W, H);
		left = (vw - W) / 2;
		top = (vh - H) / 2;
		int tw = (W - 16) / TABS.length;
		for (int i = 0; i < TABS.length; i++) {
			final int t = i;
			Ui.SysButton b = addRenderableWidget(new Ui.SysButton(left + 8 + i * tw, top + 8, tw - 2, 16, TABS[i], () -> {
				tab = t;
				rebuild();
			}, BLUE, true));
			b.selected = tab == i;
		}
		// rarity medals double as filters (click again to clear)
		for (Rarity r : Rarity.values()) {
			final int k = r.ordinal();
			Ui.SysButton b = addRenderableWidget(new Ui.SysButton(medalX(k), top + 31, 30, 30, "", () -> {
				rarity = rarity == k ? -1 : k;
				rebuild();
			}, r.color, true));
			b.selected = rarity == k;
		}
		String[] f = {"All", "Unlocked", "Locked"};
		for (int i = 0; i < 3; i++) {
			final int k = i;
			Ui.SysButton b = addRenderableWidget(new Ui.SysButton(left + 10 + i * 54, top + H - 19, 52, 13, f[i], () -> {
				filter = k;
				rebuild();
			}, BLUE, true));
			b.selected = filter == i;
		}
	}

	private int medalX(int k) {
		return left + W - 10 - (Rarity.values().length - k) * 34;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		int rows = (shown().size() + 1) / 2;
		int content = rows * (CARD_H + GAP), view = gridBottom() - gridTop();
		scroll = Math.max(0, Math.min(Math.max(0, content - view), scroll - sy * 26));
		return true;
	}

	private int gridTop() {
		return top + 68;
	}

	private int gridBottom() {
		return top + H - 24;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(g, mouseX, mouseY, partialTick);
		Ui.window(g, font, left, top, W, H);
		String who = minecraft != null && minecraft.player != null ? minecraft.player.getName().getString() + "'s Achievements" : "";
		g.drawString(font, who, left + W - 8 - font.width(who), top - 10, Ui.alpha(0x88, GREY));
		g.fillGradient(left + 8, top + 26, left + W / 2, top + 27, Ui.alpha(0x10, BLUE), Ui.alpha(0xAA, BLUE));
		g.fillGradient(left + W / 2, top + 26, left + W - 8, top + 27, Ui.alpha(0xAA, BLUE), Ui.alpha(0x10, BLUE));
	}

	@Override
	protected void renderScaled(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderScaled(g, mouseX, mouseY, partialTick);
		PlayerData d = ClientState.d;
		long now = System.currentTimeMillis();
		int done = Achievements.doneCount(d), all = Achievements.ALL.size();

		// ---- summary: the overall percentage, a bar, and a medal per rarity
		String pct = Math.round(100f * done / all) + "%";
		var pose = g.pose();
		pose.pushPose();
		pose.translate(left + 14, top + 34, 0);
		pose.scale(2f, 2f, 1f);
		g.drawString(font, pct, 0, 0, 0xFFFFFFFF, true);
		pose.popPose();
		int sx = left + 18 + font.width(pct) * 2;
		g.drawString(font, "ACHIEVEMENTS", sx, top + 33, BLUE);
		g.drawString(font, done + " / " + all + " unlocked", sx, top + 44, GREY);
		Ui.bar(g, sx, top + 55, medalX(0) - sx - 10, 4, done / (float) all, BLUE);
		for (Rarity r : Rarity.values()) {
			int have = 0, tot = 0;
			for (Ach a : Achievements.ALL) if (a.rarity() == r) {
				tot++;
				if (a.done(d)) have++;
			}
			int mx = medalX(r.ordinal());
			RenderSystem.enableBlend();
			float b = have > 0 ? 1f : 0.45f;
			g.setColor(b, b, b, 1f);
			g.blit(tex("frame_" + r.name().toLowerCase()), mx + 4, top + 31, 22, 22, 0f, 0f, 64, 64, 64, 64);
			g.setColor(1f, 1f, 1f, 1f);
			RenderSystem.disableBlend();
			String c = have + "/" + tot;
			pose.pushPose();
			pose.translate(mx + 15 - font.width(c) * 0.75f / 2, top + 53, 0);
			pose.scale(0.75f, 0.75f, 1f);
			g.drawString(font, c, 0, 0, have == tot ? r.color : Ui.alpha(200, r.color), true);
			pose.popPose();
		}
		String title = (rarity >= 0 ? Rarity.values()[rarity].label + " " : "") + (tab == 0 ? "ALL" : Category.values()[tab - 1].label.toUpperCase());
		g.drawString(font, title, left + 10, top + 64 - 2, Ui.alpha(150, 0x9AA8B8));

		// ---- the grid of cards
		List<Ach> list = shown();
		int gx = left + 10, gTop = gridTop(), gBottom = gridBottom(), cw = (W - 20 - GAP) / 2;
		g.enableScissor(real(gx - 3), real(gTop), real(left + W - 6), real(gBottom));
		Ach hover = null;
		for (int i = 0; i < list.size(); i++) {
			int cx = gx + (i % 2) * (cw + GAP), cy = gTop + 2 + (i / 2) * (CARD_H + GAP) - (int) scroll;
			if (cy + CARD_H < gTop || cy > gBottom) continue;
			Ach a = list.get(i);
			boolean ok = a.done(d);
			boolean over = mouseX >= cx && mouseX < cx + cw && mouseY >= cy && mouseY < cy + CARD_H && mouseY >= gTop && mouseY < gBottom;
			if (over) hover = a;
			card(g, a, cx, cy, cw, ok, over, now);
		}
		g.disableScissor();
		if (list.isEmpty()) g.drawCenteredString(font, "Nothing here yet.", left + W / 2, gTop + 40, GREY);
		int rows = (list.size() + 1) / 2, content = rows * (CARD_H + GAP), view = gBottom - gTop;
		if (content > view) {
			int barH = Math.max(14, view * view / content);
			int barY = gTop + (int) ((view - barH) * (scroll / (content - view)));
			g.fill(left + W - 6, gTop, left + W - 4, gBottom, 0x30FFFFFF);
			g.fill(left + W - 6, barY, left + W - 4, barY + barH, Ui.alpha(0xB0, BLUE));
		}
		g.drawString(font, "Hover a card for its reward", left + W - 10 - font.width("Hover a card for its reward"), top + H - 16, Ui.alpha(140, 0x9AA8B8));
		if (hover != null) tooltip(g, hover, mouseX, mouseY, d);
	}

	private void card(GuiGraphics g, Ach a, int x, int y, int w, boolean ok, boolean over, long now) {
		Rarity r = a.rarity();
		int c = r.color & 0xFFFFFF;
		// body: dark glass, tinted by rarity once unlocked; a brighter edge on hover
		g.fillGradient(x, y, x + w, y + CARD_H, Ui.alpha(ok ? 70 : 30, c), Ui.alpha(ok ? 18 : 8, c));
		g.fill(x, y, x + w, y + CARD_H, 0x70050A14);
		g.renderOutline(x, y, w, CARD_H, Ui.alpha(over ? 230 : ok ? 150 : 55, c));
		g.fill(x, y, x + 2, y + CARD_H, Ui.alpha(ok ? 255 : 90, c)); // a rarity stripe on the left edge
		if (ok) Ui.brackets(g, x - 1, y - 1, w + 2, CARD_H + 2, 6, Ui.alpha(200, c));
		medal(g, a, x + 5, y + 6, 34, ok, now);
		int tx = x + 44, tw = w - 50;
		g.drawString(font, a.name(), tx, y + 5, ok ? r.color : 0xFFB8C2D0);
		String rl = r.label.toUpperCase();
		var pose = g.pose();
		pose.pushPose();
		pose.translate(x + w - 4 - font.width(rl) * 0.7f, y + 6, 0);
		pose.scale(0.7f, 0.7f, 1f);
		g.drawString(font, rl, 0, 0, Ui.alpha(ok ? 255 : 150, c));
		pose.popPose();
		List<FormattedCharSequence> lines = font.split(Component.literal(a.desc()), (int) (tw / 0.8f));
		pose.pushPose();
		pose.translate(tx, y + 16, 0);
		pose.scale(0.8f, 0.8f, 1f);
		for (int i = 0; i < Math.min(2, lines.size()); i++) g.drawString(font, lines.get(i), 0, i * 10, ok ? 0xFFC8D8E8 : GREY);
		pose.popPose();
		if (ok) {
			g.drawString(font, "✔ UNLOCKED", tx, y + CARD_H - 11, 0xFF6BFF8E);
		} else {
			int pv = ClientState.d == null ? 0 : a.progress(ClientState.d);
			String ps = a.target() > 1 ? pv + "/" + a.target() : "Locked";
			Ui.bar(g, tx, y + CARD_H - 8, tw - font.width(ps) - 6, 3, pv / (float) a.target(), r.color);
			g.drawString(font, ps, x + w - 5 - font.width(ps), y + CARD_H - 11, GREY);
		}
	}

	private void tooltip(GuiGraphics g, Ach a, int mx, int my, PlayerData d) {
		Rarity r = a.rarity();
		List<Component> lines = new ArrayList<>();
		lines.add(Component.literal(a.name()).withStyle(s -> s.withColor(r.color & 0xFFFFFF).withBold(true)));
		lines.add(Component.literal(r.label + "  ·  " + a.cat().label).withStyle(s -> s.withColor(0x9AA8B8)));
		lines.add(Component.literal(a.desc()).withStyle(s -> s.withColor(0xE8F4FF)));
		if (!a.done(d) && a.target() > 1) lines.add(Component.literal("Progress: " + a.progress(d) + " / " + a.target()).withStyle(s -> s.withColor(BLUE & 0xFFFFFF)));
		lines.add(Component.literal("Reward: " + r.gold + " Gold, " + r.xp + " XP").withStyle(s -> s.withColor(0xFFC94A)));
		lines.add(Component.literal(a.done(d) ? "✔ Unlocked" : "Locked").withStyle(s -> s.withColor(a.done(d) ? 0x6BFF8E : 0x9AA8B8)));
		g.renderComponentTooltip(font, lines, mx, my);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (AscendClient.achievementsKey.matches(keyCode, scanCode)) {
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
