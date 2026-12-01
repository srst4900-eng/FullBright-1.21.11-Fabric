package com.example.client.zero;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ClickGui extends Screen {
	private static final int HEAD = 14;
	private static final int ROW = 14;

	public ClickGui() {
		super(Component.literal("Zero Client"));
	}

	private int panelWidth() {
		return Math.min(100, (this.width - 10) / Category.values().length - 4);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, this.width, this.height, 0x88000000);
		int pw = panelWidth();
		int x = 6;
		for (Category c : Category.values()) {
			g.fill(x, 20, x + pw, 20 + HEAD, 0xFF1E6FD9);
			g.drawString(this.font, c.label, x + 4, 24, 0xFFFFFFFF);
			int y = 20 + HEAD;
			for (Module m : ModuleManager.MODULES) {
				if (m.category != c) continue;
				g.fill(x, y, x + pw, y + ROW, m.isEnabled() ? 0xFF2E8B57 : 0xFF222222);
				g.drawString(this.font, m.name, x + 4, y + 3, 0xFFFFFFFF);
				y += ROW;
			}
			x += pw + 4;
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			int pw = panelWidth();
			int x = 6;
			for (Category c : Category.values()) {
				int y = 20 + HEAD;
				for (Module m : ModuleManager.MODULES) {
					if (m.category != c) continue;
					if (event.x() >= x && event.x() <= x + pw && event.y() >= y && event.y() <= y + ROW) {
						m.toggle();
						return true;
					}
					y += ROW;
				}
				x += pw + 4;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
        }
