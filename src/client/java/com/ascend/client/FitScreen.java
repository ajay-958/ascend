package com.ascend.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A screen with a fixed design size that shrinks itself to fit small windows or big GUI scales.
 * Subclasses lay out in "virtual" coordinates (vw x vh) and draw in renderScaled().
 */
public abstract class FitScreen extends Screen {
	protected float s = 1f;
	protected int vw, vh;
	/** 2.37: the place's look, picked when the window opens. */
	protected Theme theme = Theme.now();
	private int designW, designH;
	private long openedAt, closeAt;
	private boolean closing, closed;
	private static final float OPEN_MS = 230f, CLOSE_MS = 150f;

	protected FitScreen(Component title) {
		super(title);
	}

	/** Call at the start of init() with the size the layout needs. */
	protected void fit(int designW, int designH) {
		this.designW = designW;
		this.designH = designH;
		if (openedAt == 0) {
			openedAt = net.minecraft.Util.getMillis();
			Ui.SysButton.UNDERLINE.clear();   // a fresh window: tab underlines start where they are
		}
		s = Math.min(1f, Math.min((height - 24f) / designH, (width - 8f) / designW));
		vw = Math.round(width / s);
		vh = Math.round(height / s);
	}

	@Override
	public final void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		long now = net.minecraft.Util.getMillis();
		float e;   // 0 = folded shut, 1 = fully open
		if (closing) {
			float p = (now - closeAt) / CLOSE_MS;
			if (p >= 1f) {
				if (!closed) {
					closed = true;
					finishClose();
				}
				return;
			}
			e = 1f - p * p;
		} else e = Ui.ease((now - openedAt) / OPEN_MS);
		int rw = width, rh = height;
		int cy = height / 2, half = Math.max(1, Math.round(designH * s / 2f * e + 2));
		Ui.T = theme;
		Ui.fillK = closing ? 1f : Ui.ease((now - openedAt - 80) / 480f);
		Ui.revealY0 = e < 1f ? cy - half : -1;
		Ui.revealY1 = cy + half;
		Ui.revealOn = false;
		g.pose().pushPose();
		g.pose().scale(s, s, 1f);
		width = vw;
		height = vh;
		try {
			renderScaled(g, closing ? -1000 : (int) (mouseX / s), closing ? -1000 : (int) (mouseY / s), partialTick);
		} finally {
			width = rw;
			height = rh;
			g.pose().popPose();
		}
		try {
			renderUnscaled(g, mouseX, mouseY, partialTick);
		} finally {
			if (Ui.revealOn) g.disableScissor();
			Ui.revealOn = false;
			Ui.revealY0 = -1;
			Ui.T = null;
			Ui.fillK = 1f;
		}
		if (e < 1f) {   // the scan lines at the edges of the unfolding window
			int x0 = Math.round((width - designW * s) / 2f) - 6, x1 = Math.round((width + designW * s) / 2f) + 6;
			int c = theme.accent() & 0xFFFFFF;
			float glow = 1f - e;
			for (int yy : new int[]{cy - half, cy + half - 1}) {
				g.fill(x0, yy - 2, x1, yy + 3, Ui.alpha((int) (45 * glow), c));
				g.fill(x0, yy, x1, yy + 1, Ui.alpha((int) (255 * Math.min(1f, glow * 1.6f)), Ui.lighten(c, 0.5f)));
			}
		}
	}

	/** 2.37: windows fold shut with a short animation; the real close happens after it. */
	@Override
	public void onClose() {
		if (closing) return;
		if (minecraft == null || minecraft.level == null) {
			finishClose();
			return;
		}
		closing = true;
		closeAt = net.minecraft.Util.getMillis();
	}

	/** What closing actually does (default: back to the game). Screens with a parent override this. */
	protected void finishClose() {
		super.onClose();
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (closing) return true;
		return super.keyPressed(key, scan, mods);
	}

	/** Normal rendering, in virtual coordinates. */
	protected void renderScaled(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick);
	}

	/** Things that must be drawn in real screen coordinates (e.g. scissored entity previews). */
	protected void renderUnscaled(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
	}

	/** Virtual -> real screen coordinate. */
	protected int real(int v) {
		return Math.round(v * s);
	}

	@Override
	public boolean mouseClicked(double x, double y, int button) {
		if (closing) return true;
		return super.mouseClicked(x / s, y / s, button);
	}

	@Override
	public boolean mouseReleased(double x, double y, int button) {
		return super.mouseReleased(x / s, y / s, button);
	}

	@Override
	public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
		return super.mouseDragged(x / s, y / s, button, dx / s, dy / s);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		return super.mouseScrolled(x / s, y / s, sx, sy);
	}

	@Override
	public void mouseMoved(double x, double y) {
		super.mouseMoved(x / s, y / s);
	}
}
