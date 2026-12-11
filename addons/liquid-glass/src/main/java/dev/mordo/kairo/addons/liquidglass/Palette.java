package dev.mordo.kairo.addons.liquidglass;

import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.render.Colors;

/**
 * The colours of the glass's gradients and of the main menu background: a deep base gradient (dark enough that
 * Kairo's light text reads on it) and three bright blobs that the glass bends.
 */
enum Palette implements EnumSetting.Labeled {
	AURORA("Aurora", 0xFF14205A, 0xFF4A1E73, new int[]{0xFF2EC5FF, 0xFFFF5FA2, 0xFF7C5CFF}),
	SUNSET("Sunset", 0xFF2E1240, 0xFF7A2A12, new int[]{0xFFFF8A3D, 0xFFFF4F8B, 0xFFFFC857}),
	LAGOON("Lagoon", 0xFF082F3C, 0xFF0B4F3F, new int[]{0xFF2EF2C2, 0xFF3DA5FF, 0xFFB6F36B}),
	LILAC("Lilac", 0xFF2A1F4D, 0xFF5B2B5E, new int[]{0xFFC59BFF, 0xFFFF9BD2, 0xFF8FB8FF}),
	ACCENT("Your colour", 0, 0, null);

	private final String label;
	private final int top;
	private final int bottom;
	private final int[] blobs;

	Palette(String label, int top, int bottom, int[] blobs) {
		this.label = label;
		this.top = top;
		this.bottom = bottom;
		this.blobs = blobs;
	}

	@Override
	public String label() {
		return label;
	}

	/** The background's top colour. */
	int top() {
		return this == ACCENT ? Colors.lerp(Theme.accent() | 0xFF000000, 0xFF000000, 0.78f) : top;
	}

	/** The background's bottom colour. */
	int bottom() {
		return this == ACCENT ? Colors.lerp(Theme.accent() | 0xFF000000, 0xFF140A28, 0.7f) : bottom;
	}

	/** Blob {@code i} (0 to 2): bright colours for the background and the glass's gradient tint. */
	int blob(int i) {
		if (this == ACCENT) {
			int a = Theme.accent() | 0xFF000000;
			return switch (i) {
				case 0 -> a;
				case 1 -> Colors.lerp(a, 0xFFFFFFFF, 0.35f);
				default -> Colors.lerp(a, 0xFFFF5FA2, 0.45f);
			};
		}
		return blobs[i];
	}
}
