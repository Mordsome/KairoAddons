package dev.mordo.kairo.addons.overload;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Overload's loading screen: paper, a spectrum strip along the top, OVERLOAD in big block letters with an accent copy
 * behind it, an accent slab with a small line under it, a progress bar of 24 blocks with a hard shadow, and a checker
 * strip along the bottom. Nothing moves except the real progress.
 *
 * <p>Drawn with filled rectangles only: the very first loading screen comes before any of Kairo's shapes, shaders or
 * fonts (and Minecraft's own font) are loaded.
 */
final class Boot {
	/** A 5 x 7 block font for the few letters the screen needs (rows top to bottom). */
	private static final String[] GLYPHS = {
		"O", "01110100011000110001100011000101110",
		"V", "10001100011000110001100010101000100",
		"E", "11111100001000011110100001000011111",
		"R", "11110100011000111110101001001010001",
		"L", "10000100001000010000100001000011111",
		"A", "01110100011000111111100011000110001",
		"D", "11110100011000110001100011000111110",
		"K", "10001100101010011000101001001010001",
		"I", "11111001000010000100001000010011111",
		"N", "10001110011010110011100011000110001",
		"G", "01110100011000010111100011000101111",
		"2", "01110100010000100010001000100011111",
		"6", "00110010001000011110100011000101110",
		"3", "11110000010000101110000010000111110",
		".", "00000000000000000000000000110001100",
		">", "11000011000011000011001100110011000",
		" ", "00000000000000000000000000000000000",
	};

	private Boot() {
	}

	static void draw(GuiGraphicsExtractor g, int width, int height, float progress, float alpha, int accent) {
		int ink = Ink.a(Ink.INK, alpha);
		int acc = Ink.a(accent, alpha);

		// The spectrum strip along the top.
		int[] bands = {Ink.RED, Ink.ORANGE, Ink.WARNING, Ink.ACID, Ink.CYAN, 0xFF3D5AFE, Ink.PINK};
		int stripH = Math.max(2, height / 120);
		for (int i = 0; i < bands.length; i++) {
			g.fill(i * width / bands.length, 0, (i + 1) * width / bands.length, stripH, Ink.a(bands[i], alpha));
		}

		// The word, with its accent copy behind.
		String word = "OVERLOAD";
		int u = Math.max(2, height / 64);
		while (u > 1 && textWidth(word, u) > width * 0.86f) {
			u--;
		}
		int wordW = textWidth(word, u);
		int wx = (width - wordW) / 2;
		int wy = height / 2 - 7 * u - u * 3;
		int off = Math.max(1, u / 2 + 1);
		text(g, word, wx + off, wy + off, u, acc);
		text(g, word, wx, wy, u, ink);

		// The slab under it, with a small line in ink.
		int su = Math.max(1, u / 3);
		String line = "KAIRO >> LOADING";
		int lineW = textWidth(line, su);
		int slabW = Math.max(lineW + su * 8, wordW / 2);
		int slabH = 7 * su + su * 4;
		int sx = (width - slabW) / 2;
		int sy = wy + 7 * u + u * 2;
		g.fill(sx, sy, sx + slabW, sy + slabH, acc);
		text(g, line, sx + (slabW - lineW) / 2, sy + su * 2, su, ink);

		// The progress bar: 24 blocks, a hard ink shadow, square corners.
		int barW = Math.min(width / 2, Math.max(wordW, 120));
		int barH = Math.max(8, u * 2 + 4);
		int bx = (width - barW) / 2;
		int by = sy + slabH + u * 3;
		int frame = Math.max(1, u / 3);
		int shadow = Math.max(2, u);
		g.fill(bx + shadow, by + shadow, bx + barW + shadow, by + barH + shadow, ink);
		g.fill(bx, by, bx + barW, by + barH, Ink.a(Ink.WHITE, alpha));
		g.fill(bx, by, bx + barW, by + frame, ink);
		g.fill(bx, by + barH - frame, bx + barW, by + barH, ink);
		g.fill(bx, by, bx + frame, by + barH, ink);
		g.fill(bx + barW - frame, by, bx + barW, by + barH, ink);
		int inner = barW - frame * 2 - 2;
		int blocks = Math.round(Math.clamp(progress, 0f, 1f) * 24);
		for (int i = 0; i < blocks; i++) {
			int x0 = bx + frame + 1 + i * inner / 24;
			int x1 = bx + frame + 1 + (i + 1) * inner / 24 - 1;
			g.fill(x0, by + frame + 1, Math.max(x0 + 1, x1), by + barH - frame - 1, acc);
		}

		// The checker strip along the bottom.
		int cell = Math.max(4, height / 48);
		g.fill(0, height - cell * 2, width, height, Ink.a(Ink.WHITE, alpha));
		for (int i = 0; i * cell < width; i++) {
			int cy = height - cell * 2 + (i % 2 == 0 ? 0 : cell);
			g.fill(i * cell, cy, Math.min(width, (i + 1) * cell), cy + cell, ink);
		}
	}

	private static int textWidth(String text, int u) {
		return text.length() * 6 * u - u;
	}

	private static void text(GuiGraphicsExtractor g, String text, int x, int y, int u, int colour) {
		for (int c = 0; c < text.length(); c++) {
			String bits = glyph(text.charAt(c));
			int gx = x + c * 6 * u;
			for (int row = 0; row < 7; row++) {
				for (int col = 0; col < 5; col++) {
					if (bits.charAt(row * 5 + col) == '1') {
						g.fill(gx + col * u, y + row * u, gx + (col + 1) * u, y + (row + 1) * u, colour);
					}
				}
			}
		}
	}

	private static String glyph(char c) {
		for (int i = 0; i < GLYPHS.length; i += 2) {
			if (GLYPHS[i].charAt(0) == c) {
				return GLYPHS[i + 1];
			}
		}
		return GLYPHS[GLYPHS.length - 1];
	}
}
