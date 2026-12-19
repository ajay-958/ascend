package com.ascend.client;

import com.ascend.Shadows;
import com.ascend.net.Payloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * 2.25: the Shadow Army screen (G, Shadow Sovereign only). Your soldiers with grade and level; orders
 * (Follow / Guard / Hunt), summon or recall the army, rename or release a soldier.
 */
public class ShadowArmyScreen extends FitScreen {
	private static final int W = 320, H = 232, ROW = 14, ROWS = 9;
	private int left, top, scroll, selected = -1;
	private EditBox nameBox;
	private final Ui.SysButton[] orders = new Ui.SysButton[3];

	public ShadowArmyScreen() {
		super(Component.literal("Shadow Army"));
	}

	private List<String> army() {
		return ClientState.d.shadows;
	}

	private void send(int action, int index, String text) {
		ClientPlayNetworking.send(new Payloads.ArmyAction(action, index, text));
	}

	@Override
	protected void init() {
		fit(W, H + 14);
		left = (vw - W) / 2;
		top = (vh - H) / 2 + 6;
		int acc = theme.accent();
		String[] names = {"Follow", "Guard", "Hunt"};
		for (int i = 0; i < 3; i++) {
			final int order = i;
			orders[i] = addRenderableWidget(new Ui.SysButton(left + 8 + i * 62, top + 22, 58, 16, names[i], () -> {
				send(0, order, "");
				ClientState.d.shadowOrder = order;
			}, acc, true));
		}
		addRenderableWidget(new Ui.SysButton(left + W - 128, top + 22, 58, 16, "Summon", () -> send(3, 0, ""), acc, false));
		addRenderableWidget(new Ui.SysButton(left + W - 66, top + 22, 58, 16, "Recall", () -> send(4, 0, ""), acc, false));
		nameBox = addRenderableWidget(new EditBox(font, left + 8, top + H - 26, 150, 16, Component.literal("Name")));
		nameBox.setMaxLength(16);
		nameBox.setHint(Component.literal("New name..."));
		addRenderableWidget(new Ui.SysButton(left + 164, top + H - 26, 70, 16, "Rename", () -> {
			if (selected >= 0 && selected < army().size()) send(1, selected, nameBox.getValue());
		}, acc, false));
		addRenderableWidget(new Ui.SysButton(left + 240, top + H - 26, 72, 16, "Release", () -> {
			if (selected >= 0 && selected < army().size()) {
				send(2, selected, "");
				selected = -1;
			}
		}, 0xFFFF6B6B, false));
	}

	@Override
	protected void renderScaled(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderScaled(g, mouseX, mouseY, partialTick);
		var d = ClientState.d;
		int cap = com.ascend.Formulas.shadowCapacity(d.level) + d.echoesAbsorbed * 2;
		long commanders = army().stream().filter(s -> Shadows.Entry.parse(s).tier >= 2).count();
		g.drawString(font, "Shadow Army  " + army().size() + "/" + cap + "   Commanders " + commanders + "/" + Shadows.commanderLimit(d.level), left + 8, top + 8, theme.text());
		for (int i = 0; i < 3; i++) orders[i].selected = d.shadowOrder == i;
		int listTop = top + 46;
		g.fill(left + 6, listTop - 2, left + W - 6, listTop + ROWS * ROW + 2, 0x80000000);
		if (army().isEmpty()) {
			g.drawCenteredString(font, "No soldiers yet. Kill monsters, then use Arise (Z).", left + W / 2, listTop + 50, theme.muted());
		}
		for (int r = 0; r < ROWS; r++) {
			int i = scroll + r;
			if (i >= army().size()) break;
			Shadows.Entry en = Shadows.Entry.parse(army().get(i));
			int y = listTop + r * ROW;
			boolean hover = mouseX >= left + 6 && mouseX < left + W - 6 && mouseY >= y && mouseY < y + ROW;
			if (i == selected) g.fill(left + 6, y, left + W - 6, y + ROW, Ui.alpha(0x60, theme.accent()));
			else if (hover) g.fill(left + 6, y, left + W - 6, y + ROW, 0x30FFFFFF);
			int col = en.tier >= 2 ? 0xFFFFD27A : en.tier == 1 ? 0xFFE0A0FF : 0xFFB8B0D8;
			String grade = en.grade(d.level);
			g.drawString(font, grade, left + 10, y + 3, col);
			String who = en.nick.isEmpty() ? en.baseName() : en.nick + " §7(" + en.baseName() + ")";
			g.drawString(font, who, left + 86, y + 3, 0xFFFFFFFF);
			String lvl = "Lv " + en.level(d.level);
			g.drawString(font, lvl, left + W - 12 - font.width(lvl), y + 3, 0xFF8FD0FF);
		}
		if (army().size() > ROWS) g.drawString(font, (scroll + 1) + "-" + Math.min(army().size(), scroll + ROWS) + " of " + army().size() + " (scroll)",
				left + 8, listTop + ROWS * ROW + 6, theme.muted());
		g.drawString(font, "Kills level them up. Lv 25: promotion. Bosses: Commanders.",
				left + 8, top + H - 40, theme.muted(), false);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(g, mouseX, mouseY, partialTick);
		Ui.window(g, font, left, top, W, H);
	}

	@Override
	public boolean mouseClicked(double rx, double ry, int button) {
		double mx = rx / s, my = ry / s;
		int listTop = top + 46;
		if (mx >= left + 6 && mx < left + W - 6 && my >= listTop && my < listTop + ROWS * ROW) {
			int i = scroll + (int) ((my - listTop) / ROW);
			if (i < army().size()) {
				selected = i;
				Shadows.Entry en = Shadows.Entry.parse(army().get(i));
				nameBox.setValue(en.nick);
				return true;
			}
		}
		return super.mouseClicked(rx, ry, button);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		scroll = Math.max(0, Math.min(Math.max(0, army().size() - ROWS), scroll - (int) Math.signum(dy)));
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
