package dev.mordo.kairo.addons.overload;

import java.util.Arrays;
import java.util.Map;

/**
 * Repaints Minecraft's own GUI images (Kairo reads them from the game and offers each one; nothing of Minecraft's
 * is shipped here). Container backgrounds and other grey GUI pieces become white cards with ink edges and paper
 * slots; the hotbar becomes an ink bar with an accent selection, the experience bar a row of accent blocks, and the
 * buttons white with an ink frame (accent when highlighted). HUD icons (hearts, hunger...) and toasts stay as they are.
 *
 * <p>The set of images changed is the same for every accent, so changing the accent goes straight to the GPU.
 */
final class Repaint {
	/** Minecraft's GUI greys, and what they become. White highlights and black outlines stay. */
	private static final Map<Integer, Integer> GREYS = Map.of(
		0xC6C6C6, Ink.WHITE & 0xFFFFFF,       // the face of a window
		0xDBDBDB, Ink.WHITE & 0xFFFFFF,       // its lighter parts
		0x555555, Ink.INK & 0xFFFFFF,         // the dark bottom-right edge: a hard shadow
		0x373737, Ink.INK & 0xFFFFFF,         // a slot's dark top-left edge
		0x8B8B8B, Ink.PAPER_DARK & 0xFFFFFF); // a slot's inside

	private Repaint() {
	}

	static boolean repaint(int accent, String path, int[] px, int w, int h) {
		String sprite = path.startsWith("textures/gui/sprites/") ? path.substring("textures/gui/sprites/".length()) : null;
		if (sprite != null) {
			switch (sprite) {
				case "hud/hotbar.png" -> {
					hotbar(px, w, h);
					return true;
				}
				case "hud/hotbar_selection.png" -> {
					selection(accent, px, w, h);
					return true;
				}
				case "hud/hotbar_offhand_left.png", "hud/hotbar_offhand_right.png" -> {
					offhand(px, w, h);
					return true;
				}
				case "hud/experience_bar_background.png", "hud/locator_bar_background.png" -> {
					track(px, w, h);
					return true;
				}
				case "hud/experience_bar_progress.png" -> {
					blocks(accent, px, w, h);
					return true;
				}
				case "widget/button.png", "widget/button_highlighted.png", "widget/button_disabled.png" -> {
					button(accent, px, w, h, sprite.endsWith("highlighted.png"), sprite.endsWith("disabled.png"));
					return true;
				}
				default -> {
				}
			}
			if (sprite.startsWith("toast/") || sprite.startsWith("hud/")) {
				return false;
			}
		}
		return greys(px);
	}

	private static boolean greys(int[] px) {
		boolean changed = false;
		for (int i = 0; i < px.length; i++) {
			if (px[i] >>> 24 < 250) {
				continue;
			}
			Integer to = GREYS.get(px[i] & 0xFFFFFF);
			if (to != null) {
				px[i] = 0xFF000000 | to;
				changed = true;
			}
		}
		return changed;
	}

	// ---- drawn anew ----

	private static void fill(int[] px, int w, int x, int y, int fw, int fh, int colour) {
		for (int j = Math.max(0, y); j < y + fh; j++) {
			for (int i = Math.max(0, x); i < Math.min(w, x + fw); i++) {
				if (j * w + i < px.length) {
					px[j * w + i] = colour;
				}
			}
		}
	}

	private static void frame(int[] px, int w, int x, int y, int fw, int fh, int t, int colour) {
		fill(px, w, x, y, fw, t, colour);
		fill(px, w, x, y + fh - t, fw, t, colour);
		fill(px, w, x, y, t, fh, colour);
		fill(px, w, x + fw - t, y, t, fh, colour);
	}

	/** The hotbar: an ink bar, each slot outlined a little lighter. */
	private static void hotbar(int[] px, int w, int h) {
		fill(px, w, 0, 0, w, h, 0xE60B0B0B);
		frame(px, w, 0, 0, w, h, 1, Ink.INK);
		for (int i = 0; i < 9; i++) {
			frame(px, w, 1 + i * 20, 1, 20, Math.min(20, h - 2), 1, 0xFF2E2E2E);
		}
	}

	/** The picked slot: a thick accent frame with an ink line inside it, see-through in the middle. */
	private static void selection(int accent, int[] px, int w, int h) {
		Arrays.fill(px, 0);
		frame(px, w, 0, 0, w, h, 2, 0xFF000000 | accent);
		frame(px, w, 2, 2, w - 4, h - 4, 1, Ink.INK);
	}

	private static void offhand(int[] px, int w, int h) {
		Arrays.fill(px, 0);
		int bw = Math.min(w, 24);
		fill(px, w, 0, 0, bw, h, 0xE60B0B0B);
		frame(px, w, 0, 0, bw, h, 1, Ink.INK);
		frame(px, w, 2, 2, bw - 4, h - 4, 1, 0xFF2E2E2E);
	}

	/** The experience bar's track: ink. */
	private static void track(int[] px, int w, int h) {
		fill(px, w, 0, 0, w, h, Ink.INK);
	}

	/** Progress as 24 separate accent blocks. */
	private static void blocks(int accent, int[] px, int w, int h) {
		Arrays.fill(px, 0);
		int inner = w - 2;
		for (int i = 0; i < 24; i++) {
			int x0 = 1 + i * inner / 24;
			int x1 = 1 + (i + 1) * inner / 24 - 1;
			fill(px, w, x0, 1, Math.max(1, x1 - x0), Math.max(1, h - 2), 0xFF000000 | accent);
		}
	}

	/** A button (Minecraft stretches it by its borders): white with an ink frame, thicker along the bottom and right. */
	private static void button(int accent, int[] px, int w, int h, boolean highlighted, boolean disabled) {
		int face = disabled ? Ink.PAPER_DARK : highlighted ? 0xFF000000 | accent : Ink.WHITE;
		int edge = disabled ? Ink.GREY : Ink.INK;
		fill(px, w, 0, 0, w, h, face);
		frame(px, w, 0, 0, w, h, 1, edge);
		fill(px, w, 0, h - 2, w, 2, edge);
		fill(px, w, w - 2, 0, 2, h, edge);
	}
}
