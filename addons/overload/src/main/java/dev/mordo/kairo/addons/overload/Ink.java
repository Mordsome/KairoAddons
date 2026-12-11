package dev.mordo.kairo.addons.overload;

import dev.mordo.kairo.core.settings.EnumSetting;

/** Overload's palette: warm paper, near-black ink, white, one recolourable accent and three small sticker colours. */
final class Ink {
	static final int PAPER = 0xFFF2EDE6;
	/** Paper a step darker: slot insides, disabled buttons. */
	static final int PAPER_DARK = 0xFFE4DDD2;
	static final int INK = 0xFF0B0B0B;
	static final int WHITE = 0xFFFFFFFF;
	static final int ACID = 0xFFB8F000;
	static final int PINK = 0xFFFF4FA3;
	static final int WARNING = 0xFFFFE500;
	static final int ORANGE = 0xFFFF8A1F;
	static final int RED = 0xFFE5352B;
	static final int CYAN = 0xFF00E5FF;
	static final int GREY = 0xFF9A948C;

	/** The accent: every acid thing (selections, shadows, bars, stickers) recolours together. */
	enum Accent implements EnumSetting.Labeled {
		ACID("Acid", Ink.ACID),
		PINK("Pink", Ink.PINK),
		YELLOW("Yellow", Ink.WARNING),
		ORANGE("Orange", Ink.ORANGE),
		KAIRO("Your colour", 0);

		private final String label;
		final int color;

		Accent(String label, int color) {
			this.label = label;
			this.color = color;
		}

		@Override
		public String label() {
			return label;
		}
	}

	/** How a picked item looks. */
	enum Selected implements EnumSetting.Labeled {
		ACID("Acid block"),
		BLACK("Black block");

		private final String label;

		Selected(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	/** How many ornaments: the whole kit, a few, or none. */
	enum Ornaments implements EnumSetting.Labeled {
		FULL("Full wall"),
		FEW("A few"),
		CLEAN("Clean");

		private final String label;

		Ornaments(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	private Ink() {
	}

	/** {@code rgb} at {@code alpha} (0 to 1). */
	static int a(int rgb, float alpha) {
		return Math.round(Math.clamp(alpha, 0f, 1f) * 255) << 24 | (rgb & 0xFFFFFF);
	}
}
