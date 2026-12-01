package com.example.client.zero;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ClickGui extends Screen {
	private static final int HEAD = 14;
	private static final int ROW = 14;
	private static Module expanded;

	public ClickGui() {
		super(Component.literal("Zero Client"));
	}

	private int panelWidth() {
		return Math.min(100, (this.width - 10) / Category.values().length - 4);
	}

	private boolean inside(double mx, double my, int x, int y, int w) {
		return mx >= x && mx <= x + w && my >= y && my < y + ROW;
	}

	private boolean walk(GuiGraphics g, double mx, double my, int button, boolean click) {
		int pw = panelWidth();
		int x = 6;
		for (Category c : Category.values()) {
			if (g != null) {
				g.fill(x, 20, x + pw, 20 + HEAD, 0xFF1E6FD9);
				g.drawString(this.font, c.label, x + 4, 24, 0xFFFFFFFF);
			}
			int y = 20 + HEAD;
			for (Module m : ModuleManager.MODULES) {
				if (m.category != c) continue;
				if (g != null) {
					g.fill(x, y, x + pw, y + ROW, m.isEnabled() ? 0xFF2E8B57 : 0xFF222222);
					String arrow = m.settings.isEmpty() ? "" : (m == expanded ? "v" : ">");
					g.drawString(this.font, this.font.plainSubstrByWidth(m.name, pw - 16), x + 4, y + 3, 0xFFFFFFFF);
					g.drawString(this.font, arrow, x + pw - 9, y + 3, 0xFFFFFF55);
				}
				if (click && inside(mx, my, x, y, pw)) {
					boolean onArrow = !m.settings.isEmpty() && mx >= x + pw - 14;
					if (button == 1 || onArrow) {
						expanded = (expanded == m) ? null : m;
					} else if (button == 0) {
						m.toggle();
					}
					return true;
				}
				y += ROW;
				if (m == expanded) {
					for (Setting s : m.settings) {
						if (g != null) {
							g.fill(x, y, x + pw, y + ROW, 0xFF3A3A3A);
							if (s.type == Setting.Type.NUMBER) {
								g.drawString(this.font, "-", x + 3, y + 3, 0xFFFF5555);
								g.drawString(this.font, "+", x + pw - 8, y + 3, 0xFF55FF55);
								g.drawString(this.font, this.font.plainSubstrByWidth(s.label(), pw - 24), x + 12, y + 3, 0xFFFFFFFF);
							} else {
								g.drawString(this.font, this.font.plainSubstrByWidth(s.label(), pw - 8), x + 4, y + 3, 0xFFFFFFFF);
							}
						}
						if (click && inside(mx, my, x, y, pw)) {
							if (s.type == Setting.Type.BOOL) s.on = !s.on;
							else if (s.type == Setting.Type.MODE) s.next();
							else if (mx < x + pw / 2.0) s.dec();
							else s.inc();
							return true;
						}
						y += ROW;
					}
				}
			}
			x += pw + 4;
		}
		return false;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, this.width, this.height, 0x88000000);
		walk(g, 0, 0, 0, false);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		walk(null, event.x(), event.y(), event.button(), true);
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
