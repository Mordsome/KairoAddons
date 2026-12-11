package dev.mordo.kairo.addons.overload;

import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Overload's ornament kit: small printed pieces (checker strips, chevrons, barcodes, tape, tags, stickers, marks).
 * All of them are static drawings with hard edges and no glow; they are only ever drawn behind things you click,
 * never on top of them. {@code o} is the opacity (menus fade in and out).
 */
final class Kit {
	private Kit() {
	}

	// ---- basics ----

	/** A filled rectangle with float coordinates. */
	static void box(GuiGraphicsExtractor g, float x, float y, float w, float h, int colour) {
		if (w > 0 && h > 0 && (colour >>> 24) != 0) {
			Shapes.rect(g, x, y, w, h, 0, colour);
		}
	}

	/** A square-cornered frame {@code t} thick, drawn inside the rectangle. */
	static void frame(GuiGraphicsExtractor g, float x, float y, float w, float h, float t, int colour) {
		t = Math.min(t, Math.min(w, h) / 2);
		box(g, x, y, w, t, colour);
		box(g, x, y + h - t, w, t, colour);
		box(g, x, y + t, t, h - 2 * t, colour);
		box(g, x + w - t, y + t, t, h - 2 * t, colour);
	}

	/** A card: a hard offset shadow, a fill and an ink frame. */
	static void card(GuiGraphicsExtractor g, float x, float y, float w, float h, int fill, int shadow, float depth, float border, float o) {
		if (depth > 0) {
			box(g, x + depth, y + depth, w, h, Ink.a(shadow, o));
		}
		box(g, x, y, w, h, Ink.a(fill, o));
		frame(g, x, y, w, h, border, Ink.a(Ink.INK, o));
	}

	static void text(GuiGraphicsExtractor g, Typeface face, String text, float x, float cy, float size, int colour, Fonts.Align align, float tracking) {
		Fonts.draw(g, face, text, x, cy, size, colour, align, tracking, false);
	}

	/** Draws {@code body} turned by {@code degrees} around {@code (cx, cy)} (body draws around 0, 0). */
	static void turned(GuiGraphicsExtractor g, float cx, float cy, float degrees, Runnable body) {
		g.pose().pushMatrix();
		try {
			g.pose().translate(cx, cy);
			g.pose().rotate((float) Math.toRadians(degrees));
			body.run();
		} finally {
			g.pose().popMatrix();
		}
	}

	/** One tile of paper's dot grid (24 x 24 cells), made once in the game; nothing is shipped. */
	private static final Identifier DOTS = Identifier.fromNamespaceAndPath("kairo-addon-overload", "paper_dots");
	private static final int CELL = 11;
	private static final int TILE = CELL * 24;
	private static boolean dotsReady;

	/**
	 * Paper's faint dot grid: one dot every 11 units, ink at 12%. Drawn as a few tiles of one small texture (a dot per
	 * rectangle would be thousands of draws a frame on a big menu).
	 */
	static void dots(GuiGraphicsExtractor g, float x, float y, float w, float h, float o) {
		if (o <= 0.01f) {
			return;
		}
		if (!dotsReady) {
			NativeImage image = new NativeImage(TILE, TILE, true);
			for (int j = 0; j < TILE; j++) {
				for (int i = 0; i < TILE; i++) {
					image.setPixel(i, j, i % CELL == 0 && j % CELL == 0 ? 0x1F0B0B0B : 0);
				}
			}
			Minecraft.getInstance().getTextureManager().register(DOTS, new DynamicTexture(() -> "overload paper dots", image));
			dotsReady = true;
		}
		int x0 = Math.round(x);
		int y0 = Math.round(y);
		int x1 = Math.round(x + w);
		int y1 = Math.round(y + h);
		int colour = Ink.a(0xFFFFFF, o);
		for (int ty = y0; ty < y1; ty += TILE) {
			for (int tx = x0; tx < x1; tx += TILE) {
				int tw = Math.min(TILE, x1 - tx);
				int th = Math.min(TILE, y1 - ty);
				g.blit(RenderPipelines.GUI_TEXTURED, DOTS, tx, ty, 0, 0, tw, th, tw, th, TILE, TILE, colour);
			}
		}
	}

	// ---- the ornaments ----

	/** 7. Checker strip: two rows of black and white squares. */
	static void checker(GuiGraphicsExtractor g, float x, float y, float w, float cell, float o) {
		box(g, x, y, w, cell * 2, Ink.a(Ink.WHITE, o));
		int ink = Ink.a(Ink.INK, o);
		int n = (int) Math.ceil(w / cell);
		for (int i = 0; i < n; i++) {
			float cw = Math.min(cell, x + w - (x + i * cell));
			box(g, x + i * cell, y + (i % 2 == 0 ? 0 : cell), cw, cell, ink);
		}
	}

	/**
	 * The chevron strip ({@code >>>>>>>>}) in the accent, tightly packed. {@code scroll} moves it along by that many
	 * units (0 for still); it is clipped to {@code w}.
	 */
	static void chevrons(GuiGraphicsExtractor g, float x, float cy, float w, float size, int accent, float scroll, float o) {
		float step = size * 0.62f;
		int n = (int) (w / step);
		float shift = step == 0 ? 0 : scroll % step;
		int colour = Ink.a(accent, o);
		for (int i = 0; i < n; i++) {
			float px = x + i * step + shift;
			if (px + step > x + w) {
				continue;
			}
			chevron(g, px, cy, size * 0.5f, colour);
		}
	}

	/** One thick chevron, {@code size} tall, its point on the right. */
	static void chevron(GuiGraphicsExtractor g, float x, float cy, float size, int colour) {
		float t = Math.max(1, size * 0.28f);
		float half = size / 2;
		Shapes.line(g, x, cy - half, x + half, cy, t, colour);
		Shapes.line(g, x + half, cy, x, cy + half, t, colour);
	}

	/** 1. Barcode: bars of different widths from a fixed pattern, optionally with digits under them. */
	static void barcode(GuiGraphicsExtractor g, float x, float y, float w, float h, String digits, float o) {
		int ink = Ink.a(Ink.INK, o);
		long seed = 0x5DEECE66DL ^ digits.hashCode();
		float px = x;
		boolean bar = true;
		float barsH = digits.isEmpty() ? h : h * 0.72f;
		while (px < x + w) {
			seed = seed * 6364136223846793005L + 1442695040888963407L;
			float bw = 0.6f + ((seed >>> 33) % 3) * 0.6f;
			if (bar) {
				box(g, px, y, Math.min(bw, x + w - px), barsH, ink);
			}
			px += bw;
			bar = !bar;
		}
		if (!digits.isEmpty()) {
			text(g, Typeface.MONO_BOLD, digits, x + w / 2, y + h * 0.88f, h * 0.2f, ink, Fonts.Align.CENTER, 0.6f);
		}
	}

	/** 2. Spectrum bar: a thin strip of hard colour bands. */
	static void spectrum(GuiGraphicsExtractor g, float x, float y, float w, float h, float o) {
		int[] bands = {Ink.RED, Ink.ORANGE, Ink.WARNING, Ink.ACID, Ink.CYAN, 0xFF3D5AFE, Ink.PINK};
		float bw = w / bands.length;
		for (int i = 0; i < bands.length; i++) {
			box(g, x + i * bw, y, bw + 0.5f, h, Ink.a(bands[i], o));
		}
	}

	/** 2. Cut line: a dashed rule with a little pair of scissors at its start. */
	static void cutLine(GuiGraphicsExtractor g, float x, float y, float w, float o) {
		int ink = Ink.a(Ink.INK, o);
		// Scissors: two rings and two crossing blades.
		Shapes.ring(g, x + 2, y - 2, 1.8f, 0.9f, ink);
		Shapes.ring(g, x + 2, y + 2, 1.8f, 0.9f, ink);
		Shapes.line(g, x + 3.2f, y - 1.2f, x + 9, y + 1.5f, 1, ink);
		Shapes.line(g, x + 3.2f, y + 1.2f, x + 9, y - 1.5f, 1, ink);
		for (float px = x + 12; px < x + w; px += 6) {
			box(g, px, y - 0.5f, Math.min(3.5f, x + w - px), 1, ink);
		}
	}

	/** 3. Label card: white, an ink header strip with a title, then key-value rows with dotted leaders. */
	static void labelCard(GuiGraphicsExtractor g, float x, float y, float w, String title, String[][] rows, int accent, float o) {
		float head = 11;
		float row = 9;
		float h = head + rows.length * row + 5;
		card(g, x, y, w, h, Ink.WHITE, Ink.INK, 3, 1.5f, o);
		box(g, x, y, w, head, Ink.a(Ink.INK, o));
		text(g, Typeface.MONO_BOLD, title, x + 5, y + head / 2, 6, Ink.a(accent, o), Fonts.Align.LEFT, 0.5f);
		int ink = Ink.a(Ink.INK, o);
		for (int i = 0; i < rows.length; i++) {
			float cy = y + head + 4 + i * row + row / 2 - 1;
			String key = rows[i][0];
			String value = rows[i][1];
			text(g, Typeface.MONO_BOLD, key, x + 5, cy, 5.5f, ink, Fonts.Align.LEFT, 0.3f);
			text(g, Typeface.MONO_MEDIUM, value, x + w - 5, cy, 5.5f, ink, Fonts.Align.RIGHT, 0.3f);
			float from = x + 6 + Fonts.width(Typeface.MONO_BOLD, key, 5.5f, 0.3f) + 2;
			float to = x + w - 6 - Fonts.width(Typeface.MONO_MEDIUM, value, 5.5f, 0.3f) - 2;
			for (float px = from; px < to; px += 2.5f) {
				box(g, px, cy + 1.5f, 0.8f, 0.8f, Ink.a(Ink.INK, 0.5f * o));
			}
		}
	}

	/** 4. Warning tag: yellow, ink-framed, a triangle and a short joke. Drawn around (0, 0); turn it with {@link #turned}. */
	static void warningTag(GuiGraphicsExtractor g, float w, String line1, String line2, float o) {
		float h = 26;
		float x = -w / 2;
		float y = -h / 2;
		card(g, x, y, w, h, Ink.WARNING, Ink.INK, 2.5f, 1.5f, o);
		int ink = Ink.a(Ink.INK, o);
		// The triangle with its exclamation mark.
		float tx = x + 12;
		Shapes.triangle(g, tx, y + h / 2 + 1, 15, (float) (-Math.PI / 2), ink);
		Shapes.triangle(g, tx, y + h / 2 + 1.8f, 9, (float) (-Math.PI / 2), Ink.a(Ink.WARNING, o));
		box(g, tx - 0.6f, y + h / 2 - 2.2f, 1.2f, 3.4f, ink);
		box(g, tx - 0.6f, y + h / 2 + 2.2f, 1.2f, 1.2f, ink);
		text(g, Typeface.MONO_BOLD, line1, x + 23, y + 9, 5.5f, ink, Fonts.Align.LEFT, 0.3f);
		text(g, Typeface.MONO_MEDIUM, line2, x + 23, y + 18, 5, ink, Fonts.Align.LEFT, 0.3f);
	}

	/** 5. Text sticker: an accent pill with a halo and a short word. Drawn around (0, 0). */
	static void pill(GuiGraphicsExtractor g, String word, int accent, float o) {
		float w = Fonts.width(Typeface.OUTFIT_BOLD, word, 8, -0.2f) + 14;
		float h = 14;
		Shapes.rect(g, -w / 2 - 2, -h / 2 - 2, w + 4, h + 4, h / 2 + 2, Ink.a(accent, 0.5f * o));
		Shapes.rect(g, -w / 2, -h / 2, w, h, h / 2, Ink.a(accent, o), Ink.a(Ink.INK, o), 1.5f);
		text(g, Typeface.OUTFIT_BOLD, word, 0, 0, 8, Ink.a(Ink.INK, o), Fonts.Align.CENTER, -0.2f);
	}

	/** 5. Icon sticker: an accent blob with a halo holding an ink wireframe globe. */
	static void globeSticker(GuiGraphicsExtractor g, float cx, float cy, float r, int accent, float o) {
		Shapes.circle(g, cx, cy, r + 2.5f, Ink.a(accent, 0.5f * o));
		Shapes.circle(g, cx, cy, r, Ink.a(accent, o), Ink.a(Ink.INK, o), 1.5f);
		globe(g, cx, cy, r * 0.66f, Ink.a(Ink.INK, o), 1.3f);
	}

	/** A wireframe globe: an outline, two meridians, the equator and two latitudes. */
	static void globe(GuiGraphicsExtractor g, float cx, float cy, float r, int colour, float t) {
		Shapes.ring(g, cx, cy, r, t, colour);
		for (float squash : new float[]{0.45f, 0.02f}) {
			g.pose().pushMatrix();
			try {
				g.pose().translate(cx, cy);
				g.pose().scale(Math.max(squash, 0.02f), 1);
				if (squash > 0.1f) {
					Shapes.ring(g, 0, 0, r, t / squash, colour);
				}
			} finally {
				g.pose().popMatrix();
			}
		}
		Shapes.line(g, cx, cy - r, cx, cy + r, t, colour);
		Shapes.line(g, cx - r, cy, cx + r, cy, t, colour);
		float ly = r * 0.55f;
		float lx = (float) Math.sqrt(r * r - ly * ly);
		Shapes.line(g, cx - lx, cy - ly, cx + lx, cy - ly, t * 0.8f, colour);
		Shapes.line(g, cx - lx, cy + ly, cx + lx, cy + ly, t * 0.8f, colour);
	}

	/** 6. Pink tag: rounded, a white barcode strip and a label. Drawn around (0, 0). */
	static void pinkTag(GuiGraphicsExtractor g, String label, float o) {
		float w = Math.max(54, Fonts.width(Typeface.OUTFIT_BOLD, label, 9, -0.3f) + 16);
		float h = 30;
		Shapes.rect(g, -w / 2 + 2.5f, -h / 2 + 2.5f, w, h, 5, Ink.a(Ink.INK, o));
		Shapes.rect(g, -w / 2, -h / 2, w, h, 5, Ink.a(Ink.PINK, o), Ink.a(Ink.INK, o), 1.5f);
		// A punched hole.
		Shapes.circle(g, -w / 2 + 6, -h / 2 + 6, 1.8f, Ink.a(Ink.PAPER, o), Ink.a(Ink.INK, o), 1);
		text(g, Typeface.OUTFIT_BOLD, label, 0, -h / 2 + 11, 9, Ink.a(Ink.WHITE, o), Fonts.Align.CENTER, -0.3f);
		box(g, -w / 2 + 6, h / 2 - 11, w - 12, 7, Ink.a(Ink.WHITE, o));
		barcode(g, -w / 2 + 8, h / 2 - 10, w - 16, 5, "", o);
	}

	/** 8. Swatches: grey step squares from white to ink. */
	static void swatches(GuiGraphicsExtractor g, float x, float y, float size, float o) {
		for (int i = 0; i < 6; i++) {
			int v = 255 - i * 255 / 5;
			int c = 0xFF000000 | v << 16 | v << 8 | v;
			box(g, x + i * size, y, size, size, Ink.a(c, o));
		}
		frame(g, x, y, size * 6, size, 0.8f, Ink.a(Ink.INK, o));
	}

	/** 8. Ruler: tick marks along a line, a long one every fifth. */
	static void ruler(GuiGraphicsExtractor g, float x, float y, float w, float step, float o) {
		int ink = Ink.a(Ink.INK, o);
		box(g, x, y, w, 0.8f, ink);
		int n = (int) (w / step);
		for (int i = 0; i <= n; i++) {
			float len = i % 5 == 0 ? 5 : 2.5f;
			box(g, x + i * step, y - len, 0.8f, len, ink);
		}
	}

	/** 9. Registration mark: a circle with a crosshair. */
	static void registration(GuiGraphicsExtractor g, float cx, float cy, float r, float o) {
		int ink = Ink.a(Ink.INK, o);
		Shapes.ring(g, cx, cy, r, 0.9f, ink);
		box(g, cx - r - 2.5f, cy - 0.4f, 2 * r + 5, 0.8f, ink);
		box(g, cx - 0.4f, cy - r - 2.5f, 0.8f, 2 * r + 5, ink);
	}

	/** 11. Tape: a see-through accent strip with a short status line. Drawn around (0, 0); turn it with {@link #turned}. */
	static void tape(GuiGraphicsExtractor g, float w, String status, int accent, float o) {
		float h = 12;
		box(g, -w / 2, -h / 2, w, h, Ink.a(accent, 0.88f * o));
		text(g, Typeface.MONO_BOLD, status, 0, 0, 5.5f, Ink.a(Ink.INK, o), Fonts.Align.CENTER, 0.5f);
	}

	/** 12. Outline-double word: an accent copy offset behind the solid ink one. */
	static void doubleWord(GuiGraphicsExtractor g, String word, float x, float cy, float size, int accent, float o) {
		float off = Math.max(1, size * 0.06f);
		text(g, Typeface.OUTFIT_BOLD, word, x + off, cy + off, size, Ink.a(accent, o), Fonts.Align.LEFT, -size * 0.03f);
		text(g, Typeface.OUTFIT_BOLD, word, x, cy, size, Ink.a(Ink.INK, o), Fonts.Align.LEFT, -size * 0.03f);
	}
}
