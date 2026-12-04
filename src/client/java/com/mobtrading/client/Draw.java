package com.mobtrading.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Thin wrapper over the GUI draw API. UNVERIFIED for 26.1.2: if a name does not compile, adjust it here
 * (older equivalents: GuiGraphics.fill / drawString / renderItem / renderItemDecorations /
 * setTooltipForNextFrame).
 */
final class Draw {
	private Draw() {}

	static void fill(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int argb) {
		g.fill(x0, y0, x1, y1, argb);
	}

	static void text(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int argb, boolean shadow) {
		g.text(font, text, x, y, argb, shadow);
	}

	static void item(GuiGraphicsExtractor g, Font font, ItemStack stack, int x, int y) {
		g.item(stack, x, y);
		g.itemDecorations(font, stack, x, y);
	}

	static void tooltip(GuiGraphicsExtractor g, Font font, ItemStack stack, int x, int y) {
		g.setTooltipForNextFrame(font, stack, x, y);
	}

	/** Vanilla-style raised grey panel. */
	static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		fill(g, x, y, x + w, y + h, 0xFF000000);
		fill(g, x + 1, y + 1, x + w - 1, y + h - 1, 0xFFFFFFFF);
		fill(g, x + 2, y + 2, x + w - 1, y + h - 1, 0xFF555555);
		fill(g, x + 2, y + 2, x + w - 2, y + h - 2, 0xFFC6C6C6);
	}

	/** Vanilla-style sunken inventory slot (18x18). */
	static void slot(GuiGraphicsExtractor g, int x, int y) {
		fill(g, x, y, x + 18, y + 18, 0xFF373737);
		fill(g, x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
		fill(g, x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
	}

	/** Right-pointing trade arrow, 16x9, drawn from rectangles. */
	static void arrow(GuiGraphicsExtractor g, int x, int y, int argb) {
		fill(g, x, y + 3, x + 10, y + 6, argb);
		fill(g, x + 10, y, x + 11, y + 9, argb);
		fill(g, x + 11, y + 1, x + 12, y + 8, argb);
		fill(g, x + 12, y + 2, x + 13, y + 7, argb);
		fill(g, x + 13, y + 3, x + 14, y + 6, argb);
		fill(g, x + 14, y + 4, x + 15, y + 5, argb);
	}
}
