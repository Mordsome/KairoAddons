package dev.mordo.kairo.addons.overload;

import dev.mordo.kairo.addons.overload.Ink.Ornaments;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Where the ornaments go: the main menu's sticker wall, the strips around a menu opened over the world, and the
 * pieces stuck to the corners of a whole menu window. Everything sits along the edges and corners and is drawn
 * before (so under) every button and line of text.
 */
final class Wall {
	private Wall() {
	}

	/** The main menu (and every menu opened from it): paper with a dot grid, and the stickers. */
	static void desktop(GuiGraphicsExtractor g, int w, int h, Ornaments level, int accent, float scroll) {
		g.fill(0, 0, w, h, Ink.PAPER);
		Kit.dots(g, 0, 0, w, h, 1);
		if (level == Ornaments.CLEAN) {
			return;
		}
		float m = 8;
		boolean full = level == Ornaments.FULL;
		boolean roomy = w >= 400 && h >= 230;

		// Along the bottom: a thin checker strip, the full width (under the main menu's footer line, not behind it).
		float cell = 3;
		Kit.checker(g, 0, h - cell * 2, w, cell, 1);
		// Top left: a chevron strip.
		float top = full ? 14 : m;
		Kit.chevrons(g, m, top + 6, Math.min(140, w * 0.25f), 12, accent, scroll, 1);
		// Bottom right: one warning tag.
		Kit.turned(g, w - m - 62, h - 36, 4, () -> Kit.warningTag(g, 112, "WARNING: LOUD UI.", "NO HACKS. JUST LOOKS.", 1));
		if (!full) {
			return;
		}

		// The rest of the kit, in the gaps the main menu leaves: the top strip, the middle column, the corners.
		Kit.spectrum(g, 0, 0, w, 3, 1);
		Kit.cutLine(g, m, 8, Math.min(180, w * 0.3f), 1);
		Kit.registration(g, w - m - 4, top + 6, 3.5f, 1);
		Kit.registration(g, m + 4, h - 50, 3.5f, 1);
		Kit.ruler(g, m, h - 40, 42, 3, 1);
		Kit.swatches(g, m, h - 36, 7, 1);
		if (roomy) {
			float mid = w * 0.5f;
			Kit.globeSticker(g, mid - 10, h * 0.27f, 17, accent, 1);
			Kit.turned(g, mid + 34, h * 0.27f + 18, -6, () -> Kit.pill(g, "be loud", accent, 1));
			Kit.labelCard(g, mid - 56, h * 0.43f, 112, "SYSTEM LABEL", new String[][]{
				{"CLIENT", OverloadTheme.edition()},
				{"BUILD", OverloadTheme.kairoVersion()},
				{"GAME", "26.3"},
				{"LOOK", "OVERLOAD"}}, accent, 1);
			Kit.turned(g, mid - 52, h * 0.43f - 2, -7, () -> Kit.tape(g, 60, "LOOK SYNC 100%", accent, 1));
			Kit.turned(g, mid - 12, h * 0.79f, 5, () -> Kit.pinkTag(g, "PACK 001", 1));
			Kit.barcode(g, mid + 42, h - 42, 22, 14, "26.3", 1);
		}
	}

	/** Behind a menu opened over the world: the game stays visible under ink; strips only along the edges. */
	static void backdrop(GuiGraphicsExtractor g, float opacity, float dim, Ornaments level, int accent, float scroll) {
		int w = g.guiWidth();
		int h = g.guiHeight();
		g.fill(0, 0, w, h, Ink.a(Ink.INK, Math.clamp(opacity * (0.5f + dim * 0.35f), 0f, 0.88f)));
		if (level == Ornaments.CLEAN) {
			return;
		}
		float cell = 4;
		Kit.checker(g, 0, h - cell * 2, w, cell, opacity);
		Kit.chevrons(g, 8, 10, Math.min(120, w * 0.2f), 10, accent, scroll, opacity);
		if (level == Ornaments.FULL) {
			Kit.spectrum(g, 0, 0, w, 2, opacity);
			Kit.registration(g, w - 12, 10, 3, opacity * 0.9f);
		}
	}

	/** The pieces stuck to a whole menu window: tape over its top right corner, and with the full wall more. */
	static void window(GuiGraphicsExtractor g, float x, float y, float w, float h, Ornaments level, int accent, float o) {
		if (level == Ornaments.CLEAN) {
			return;
		}
		// Menu units are finer than GUI pixels on big windows: grow the pieces with the window.
		float k = Math.clamp(w / 800, 1f, 2.5f);
		Kit.turned(g, x + w - 40 * k, y, -7, () -> {
			g.pose().scale(k, k);
			Kit.tape(g, 80, "LOOK SYNC 100%", accent, o);
		});
		if (level == Ornaments.FULL) {
			Kit.registration(g, x - 8 * k, y - 8 * k, 3 * k, o);
			Kit.registration(g, x + w + 8 * k, y + h + 8 * k, 3 * k, o);
			Kit.turned(g, x + 12 * k, y + h - 2, 4, () -> {
				g.pose().scale(k, k);
				Kit.pinkTag(g, "26.3", o);
			});
		}
	}
}
