package com.example.client.zero;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

public class ClickGui extends Screen {
	private static Category selected = Category.COMBAT;
	private static Module current;
	private static int listScroll = 0;
	private static int setScroll = 0;
	private static int listMax = 0;
	private static int setMax = 0;

	private static final int PANEL = 0xF00D0D12;
	private static final int ROW = 0xFF1B1B23;
	private static final int ROW_SEL = 0xFF272733;
	private static final int ACCENT = 0xFF5B8CFF;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int DIM = 0xFF9A9AA8;
	private static final int OFF = 0xFF3A3A46;

	private int top, bottom, sbW, listX, listW, stX, stW;

	public ClickGui() {
		super(Component.literal("Zero Client"));
	}

	@Override
	protected void init() {
		top = 8;
		bottom = this.height - 8;
		sbW = 62;
		stW = Math.max(110, Math.min(160, this.width / 3));
		stX = this.width - 8 - stW;
		listX = 8 + sbW + 4;
		listW = Math.max(60, stX - 4 - listX);
	}

	private void drawSwitch(GuiGraphics g, int x, int y, boolean on) {
		g.fill(x, y, x + 16, y + 8, on ? ACCENT : OFF);
		int kx = on ? x + 9 : x + 1;
		g.fill(kx, y + 1, kx + 6, y + 7, TEXT);
	}

	private void scroll(boolean isList, int d) {
		if (isList) listScroll = Mth.clamp(listScroll + d, 0, listMax);
		else setScroll = Mth.clamp(setScroll + d, 0, setMax);
	}

	private boolean arrows(GuiGraphics g, int x, boolean isList, double mx, double my, boolean click) {
		int y = bottom - 14;
		if (g != null) {
			g.fill(x, y, x + 14, y + 12, OFF);
			g.drawString(this.font, "^", x + 4, y + 2, TEXT);
			g.fill(x + 16, y, x + 30, y + 12, OFF);
			g.drawString(this.font, "v", x + 20, y + 2, TEXT);
		}
		if (click && my >= y && my < y + 12) {
			if (mx >= x && mx < x + 14) {
				scroll(isList, -30);
				return true;
			}
			if (mx >= x + 16 && mx < x + 30) {
				scroll(isList, 30);
				return true;
			}
		}
		return false;
	}

	private boolean sidebar(GuiGraphics g, double mx, double my, boolean click) {
		int y = top + 6;
		for (Category c : Category.values()) {
			if (g != null) {
				if (c == selected) g.fill(10, y, 8 + sbW, y + 16, 0xFF26263A);
				g.drawString(this.font, c.label, 14, y + 4, c == selected ? ACCENT : DIM);
			}
			if (click && mx >= 10 && mx <= 8 + sbW && my >= y && my < y + 16) {
				selected = c;
				listScroll = 0;
				return true;
			}
			y += 18;
		}
		return false;
	}

	private boolean list(GuiGraphics g, double mx, double my, boolean click) {
		int start = top + 6 - listScroll;
		int y = start;
		boolean handled = false;
		boolean inPanel = my >= top && my <= bottom && mx >= listX && mx <= listX + listW;
		if (g != null) g.enableScissor(listX, top, listX + listW, bottom);
		for (Module m : ModuleManager.MODULES) {
			if (m.category != selected) continue;
			if (g != null) {
				g.fill(listX, y, listX + listW, y + 20, m == current ? ROW_SEL : ROW);
				if (m.isEnabled()) g.fill(listX, y, listX + 2, y + 20, ACCENT);
				g.drawString(this.font, this.font.plainSubstrByWidth(m.name, listW - 34), listX + 6, y + 2, TEXT);
				g.drawString(this.font, this.font.plainSubstrByWidth(m.description(), listW - 34), listX + 6, y + 11, DIM);
				drawSwitch(g, listX + listW - 22, y + 6, m.isEnabled());
			}
			if (click && inPanel && !handled && my >= y && my < y + 20) {
				if (mx >= listX + listW - 28) {
					m.toggle();
				} else {
					current = m;
					setScroll = 0;
				}
				handled = true;
			}
			y += 22;
		}
		if (g != null) g.disableScissor();
		listMax = Math.max(0, (y - start) - (bottom - top - 12));
		return handled;
	}

	private boolean settings(GuiGraphics g, double mx, double my, boolean click) {
		if (current == null) {
			if (g != null) g.drawString(this.font, "Tap a module", stX + 8, top + 8, DIM);
			return false;
		}
		int x = stX + 8;
		int w = stW - 16;
		int start = top + 8 - setScroll;
		int y = start;
		boolean handled = false;
		boolean inPanel = my >= top && my <= bottom && mx >= stX && mx <= stX + stW;
		if (g != null) {
			g.enableScissor(stX, top, stX + stW, bottom);
			g.drawString(this.font, current.name, x, y, TEXT);
		}
		y += 13;
		for (FormattedCharSequence line : this.font.split(Component.literal(current.description()), w)) {
			if (g != null) g.drawString(this.font, line, x, y, DIM);
			y += 9;
		}
		y += 6;
		for (Setting s : current.settings) {
			switch (s.type) {
				case HEADER: {
					y += 4;
					if (g != null) g.drawString(this.font, s.name, x, y, ACCENT);
					y += 12;
					break;
				}
				case BOOL: {
					if (g != null) {
						g.drawString(this.font, this.font.plainSubstrByWidth(s.name, w - 22), x, y + 1, TEXT);
						drawSwitch(g, x + w - 16, y, s.on);
					}
					if (click && inPanel && !handled && my >= y - 1 && my < y + 12) {
						s.on = !s.on;
						handled = true;
					}
					y += 15;
					break;
				}
				case NUMBER: {
					if (g != null) {
						g.drawString(this.font, this.font.plainSubstrByWidth(s.name, w - 40), x, y, TEXT);
						String v = s.valueText();
						g.drawString(this.font, v, x + w - this.font.width(v), y, DIM);
						g.fill(x, y + 13, x + w, y + 16, OFF);
						int fw = (int) (w * s.fraction());
						g.fill(x, y + 13, x + fw, y + 16, ACCENT);
						g.fill(x + fw - 2, y + 11, x + fw + 2, y + 18, TEXT);
					}
					if (click && inPanel && !handled && my >= y + 8 && my < y + 22) {
						s.setFraction((mx - x) / w);
						handled = true;
					}
					y += 25;
					break;
				}
				case MODE: {
					if (g != null) g.drawString(this.font, s.name, x, y, TEXT);
					int n = s.options.length;
					int segW = w / n;
					for (int i = 0; i < n; i++) {
						int sx = x + i * segW;
						if (g != null) {
							g.fill(sx, y + 11, sx + segW - 1, y + 24, i == s.index ? ACCENT : ROW);
							g.drawString(this.font, this.font.plainSubstrByWidth(s.options[i], segW - 4), sx + 2, y + 14, TEXT);
						}
						if (click && inPanel && !handled && mx >= sx && mx < sx + segW && my >= y + 11 && my < y + 24) {
							s.index = i;
							handled = true;
						}
					}
					y += 30;
					break;
				}
			}
		}
		if (g != null) g.disableScissor();
		setMax = Math.max(0, (y - start) - (bottom - top - 16));
		return handled;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, this.width, this.height, 0xAA000000);
		g.fill(8, top, 8 + sbW, bottom, PANEL);
		g.fill(listX - 2, top, stX - 2, bottom, PANEL);
		g.fill(stX, top, stX + stW, bottom, PANEL);
		sidebar(g, 0, 0, false);
		list(g, 0, 0, false);
		settings(g, 0, 0, false);
		g.drawString(this.font, "Zero Client", 12, bottom - 12, ACCENT);
		arrows(g, listX + listW - 34, true, 0, 0, false);
		arrows(g, stX + stW - 34, false, 0, 0, false);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		if (arrows(null, listX + listW - 34, true, mx, my, true)) return true;
		if (arrows(null, stX + stW - 34, false, mx, my, true)) return true;
		if (!sidebar(null, mx, my, true) && !list(null, mx, my, true)) settings(null, mx, my, true);
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
		int d = (int) (-scrollY * 14);
		if (mx >= stX) scroll(false, d);
		else scroll(true, d);
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
			}
