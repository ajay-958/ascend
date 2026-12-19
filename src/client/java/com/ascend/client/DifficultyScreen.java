package com.ascend.client;

import com.ascend.Difficulty;
import com.ascend.PlayerData;
import com.ascend.net.Payloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * 2.39: choose your difficulty. Shown once when you first join (it can't be skipped), and from Settings to change it
 * (once per in-game day). Every player picks their own.
 */
public class DifficultyScreen extends FitScreen {
	private static final int W = 404, H = 262, CW = 92, CH = 150, GAP = 6;
	private static final String[][] LINES = {
			{"Monster HP  0.7x", "Damage taken  0.6x", "Rewards  0.8x", "Keep items + XP", "when you die"},
			{"Monster HP  1x", "Damage taken  1x", "Rewards  1x", "The balance the", "mod is made for"},
			{"Monster HP  1.5x", "Damage taken  1.4x", "Rewards  1.3x", "Elites more often", "More Red Gates"},
			{"Monster HP  2.2x", "Damage taken  1.9x", "Rewards  1.7x", "Elites, Red Gates", "Bosses faster"},
	};
	private static final String[] BLURB = {"For the story", "The intended hunt", "For veterans", "Arise."};
	private final Screen parent;
	private final boolean first;
	private int left, top, pick;
	private boolean hardcore;

	public DifficultyScreen(Screen parent) {
		super(Component.literal("Difficulty"));
		this.parent = parent;
		PlayerData d = ClientState.d;
		first = d.difficulty < 0;
		pick = first ? 1 : d.difficulty;
		hardcore = d.hardcore;
	}

	@Override
	protected void init() {
		fit(W, H);
		left = (vw - W) / 2;
		top = (vh - H) / 2;
		int acc = theme.accent();
		PlayerData d = ClientState.d;
		if (first) {
			Ui.SysButton hc = addRenderableWidget(new Ui.SysButton(left + 12, top + H - 30, 150, 18, "Hardcore: " + (hardcore ? "ON" : "Off"), () -> {
				hardcore = !hardcore;
				if (hardcore) pick = 3;
				rebuild();
			}, 0xFFFF3C5A, false));
			hc.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
					"Monarch difficulty with one life. If you die, your level, class, stats and gear progress reset. Can't be turned off later.")));
		}
		boolean locked = !first && d.hardcore;
		String label = first ? "Begin" : locked ? "Locked (Hardcore)" : pick == d.difficulty ? "Close" : "Change to " + Difficulty.NAMES[pick];
		Ui.SysButton go = addRenderableWidget(new Ui.SysButton(left + W - 142, top + H - 30, 130, 18, label, this::confirm,
				first || pick != d.difficulty ? Difficulty.COLORS[pick] : acc, false));
		go.active = !locked;
	}

	private void rebuild() {
		clearWidgets();
		init();
	}

	private void confirm() {
		PlayerData d = ClientState.d;
		if (first || pick != d.difficulty) {
			ClientPlayNetworking.send(new Payloads.SetOption(4, pick | (first && hardcore ? 8 : 0)));
			if (first) {   // shown at once; the server confirms with the next sync
				d.difficulty = pick;
				d.hardcore = hardcore;
			}
		}
		onClose();
	}

	private int cardX(int i) {
		return left + (W - (CW * 4 + GAP * 3)) / 2 + i * (CW + GAP);
	}

	private int cardY() {
		return top + 52;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(g, mouseX, mouseY, partialTick);
		Ui.window(g, font, left, top, W, H);
		for (int i = 0; i < 4; i++) {
			int x = cardX(i), y = cardY();
			boolean hover = mouseX >= x && mouseX < x + CW && mouseY >= y && mouseY < y + CH;
			boolean sel = i == pick;
			boolean blocked = hardcore && i != 3;
			Ui.panel(g, x, y, CW, CH, Difficulty.COLORS[i], blocked ? 0.35f : sel ? 1f : hover ? 0.85f : 0.6f);
			if (sel) g.fillGradient(x + 1, y + 1, x + CW - 1, y + CH - 1, Ui.alpha(0x40, Difficulty.COLORS[i]), 0);
		}
	}

	@Override
	protected void renderScaled(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderScaled(g, mouseX, mouseY, partialTick);
		PlayerData d = ClientState.d;
		Ui.glowText(g, font, first ? "SELECT DIFFICULTY" : "DIFFICULTY", left + W / 2, top + 10, theme.accent());
		String sub = first ? "Just for you: each player picks their own. You can change it later in Settings."
				: d.hardcore ? "Hardcore can't be changed." : "Current: " + Difficulty.NAMES[Math.max(0, d.difficulty)] + ". You can change once per in-game day.";
		small(g, sub, left + W / 2, top + 26, theme.muted());
		if (first) small(g, "Monsters near you, your Gates and your bosses follow it. In a party, Gates use the leader's.",
				left + W / 2, top + 37, Ui.alpha(0xB0, theme.muted()));
		for (int i = 0; i < 4; i++) {
			int x = cardX(i), y = cardY();
			int c = Difficulty.COLORS[i];
			boolean dim = hardcore && i != 3;
			g.drawCenteredString(font, Component.literal(Difficulty.NAMES[i].toUpperCase()).withStyle(net.minecraft.ChatFormatting.BOLD), x + CW / 2, y + 10, dim ? 0xFF667080 : c);
			small(g, BLURB[i], x + CW / 2, y + 25, dim ? 0xFF556070 : 0xFFB8C4D0);
			g.fill(x + 10, y + 37, x + CW - 10, y + 38, Ui.alpha(dim ? 40 : 110, c));
			for (int l = 0; l < LINES[i].length; l++) {
				int col = l < 3 ? 0xFFE8EEF4 : Ui.alpha(255, Ui.lighten(c & 0xFFFFFF, 0.35f));
				if (dim) col = 0xFF5A6470;
				g.pose().pushPose();
				g.pose().translate(x + 8, y + 46 + l * 13 + (l >= 3 ? 6 : 0), 0);
				g.pose().scale(0.8f, 0.8f, 1f);
				g.drawString(font, LINES[i][l], 0, 0, col);
				g.pose().popPose();
			}
			if (i == pick) g.drawCenteredString(font, "▶ SELECTED ◀", x + CW / 2, y + CH - 16, c);
			else if (!first && i == d.difficulty) g.drawCenteredString(font, "current", x + CW / 2, y + CH - 16, 0xFF8090A0);
		}
		if (hardcore) g.drawCenteredString(font, "HARDCORE: Monarch, one life. Death resets your System.", left + W / 2, top + H - 46, 0xFFFF6B7E);
	}

	/** Centred text at 80% size. */
	private void small(GuiGraphics g, String text, int cx, int y, int color) {
		g.pose().pushPose();
		g.pose().translate(cx, y, 0);
		g.pose().scale(0.8f, 0.8f, 1f);
		g.drawCenteredString(font, text, 0, 0, color);
		g.pose().popPose();
	}

	@Override
	public boolean mouseClicked(double rx, double ry, int button) {
		double mx = rx / s, my = ry / s;
		boolean locked = !first && ClientState.d.hardcore;
		for (int i = 0; i < 4; i++) {
			int x = cardX(i), y = cardY();
			if (!locked && mx >= x && mx < x + CW && my >= y && my < y + CH && !(hardcore && i != 3)) {
				pick = i;
				Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
						net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.2f));
				rebuild();
				return true;
			}
		}
		return super.mouseClicked(rx, ry, button);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return !first;   // the first time, a choice must be made
	}

	@Override
	protected void finishClose() {
		Minecraft.getInstance().setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
