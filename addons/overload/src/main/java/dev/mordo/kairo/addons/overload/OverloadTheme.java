package dev.mordo.kairo.addons.overload;

import dev.mordo.kairo.addons.overload.Ink.Accent;
import dev.mordo.kairo.addons.overload.Ink.Ornaments;
import dev.mordo.kairo.addons.overload.Ink.Selected;
import dev.mordo.kairo.api.HudLook;
import dev.mordo.kairo.api.MenuLook;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.Edition;
import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.core.settings.SliderSetting;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

/**
 * Overload: a wall of stickers on a shipping crate. Surfaces are white cards with ink frames and hard offset shadows
 * (no blur, no glow, square corners), a whole menu is a sheet of paper, and the picked item is a solid block in the
 * accent (or in ink). The loudness is all decoration around the edges ({@link Wall}); what you click or read stays
 * clean.
 */
final class OverloadTheme implements MenuLook, HudLook {
	static final String ID = "overload";

	/** What a surface is, read from the tint Kairo gives it (see {@link #kind}). */
	private enum Kind { WINDOW, THIN, FIELD, PICKED, HOVER, PLAIN }

	private final EnumSetting<Accent> accent = new EnumSetting<>("overload_accent", "Accent", Accent.ACID)
		.description("The one loud colour: picked items, shadows of hovered things, bars, stickers and tape all change together")
		.visibleWhen(OverloadTheme::inUse);
	private final EnumSetting<Selected> selected = new EnumSetting<>("overload_selected", "Selected item", Selected.ACID)
		.description("Acid block: the picked item is filled with the accent, with dark text. Black block: it is filled with ink, with text in the accent")
		.visibleWhen(() -> inUse() && perSurfaceText());
	private final EnumSetting<Ornaments> ornaments = new EnumSetting<>("overload_ornaments", "Ornaments", Ornaments.FEW)
		.description("Full wall: the whole sticker kit. A few: a checker strip, chevrons, tape and one warning tag. Clean: layout, type and hard shadows only")
		.visibleWhen(OverloadTheme::inUse);
	private final SliderSetting depth = new SliderSetting("overload_shadow_depth", "Shadow depth", 4, 0, 8, 1).unit("px")
		.description("How far the hard shadows sit from cards and buttons (whole menus get a little more)")
		.visibleWhen(OverloadTheme::inUse);
	private final BooleanSetting scrolling = new BooleanSetting("overload_scrolling_chevrons", "Moving chevrons", false)
		.description("The chevron strips slide slowly to the right (never with Reduce motion)")
		.visibleWhen(OverloadTheme::inUse);
	private final BooleanSetting boot = new BooleanSetting("overload_boot_screen", "Start-up screen", true)
		.description("The loading screen in Overload's style: paper, a big word, a checker strip and a block progress bar")
		.visibleWhen(OverloadTheme::inUse);

	/** The accent the repainted images were made with (read on the game's thread, used on Kairo's repaint thread). */
	private volatile int repaintAccent = Ink.ACID;

	static boolean inUse() {
		ClientSettings s = ClientSettings.INSTANCE;
		return s.menuLook.get().equals(ID) || s.hudLook.get().equals(ID);
	}

	@Override
	public String id() {
		return ID;
	}

	@Override
	public String name() {
		return "Overload";
	}

	@Override
	public List<Setting<?>> settings() {
		return List.of(accent, selected, ornaments, depth, scrolling, boot);
	}

	int accent() {
		Accent a = accent.get();
		return (a == Accent.KAIRO ? Theme.accent() : a.color) | 0xFF000000;
	}

	private boolean black() {
		return selected.get() == Selected.BLACK && perSurfaceText();
	}

	private float scroll() {
		return scrolling.isOn() && !Animation.reduceMotion() ? (System.nanoTime() / 1e9f) * 5 % 1000 : 0;
	}

	// ---- reading a surface ----

	private static boolean coloured(int argb) {
		int r = argb >> 16 & 0xFF;
		int g = argb >> 8 & 0xFF;
		int b = argb & 0xFF;
		return Colors.alpha(argb) > 30 && Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) >= 24;
	}

	private static float luminance(int argb) {
		return ((argb >> 16 & 0xFF) * 0.3f + (argb >> 8 & 0xFF) * 0.59f + (argb & 0xFF) * 0.11f) / 255f;
	}

	/**
	 * Kairo says what a surface is through its tint: faint white for a resting control, stronger for a hovered one,
	 * the accent for a picked one, dark and solid for something sunk in or a popup.
	 */
	private static Kind kind(float w, float h, int tint, int stroke) {
		if (w > 400 && h > 240) {
			return Kind.WINDOW;
		}
		if (Math.min(w, h) < 4) {
			return Kind.THIN;
		}
		return kind(tint, stroke);
	}

	private static Kind kind(int tint, int stroke) {
		// Kairo tints its resting glass with the player's theme colour, so "coloured" alone doesn't mean picked:
		// compare with that resting tint and with the accent colours instead.
		int base = Theme.glassTint();
		float strength = Colors.alpha(tint) / 255f;
		boolean litEdge = coloured(stroke) && Colors.alpha(stroke) > 90;
		if (distance(tint, base) <= 24 && Math.abs(Colors.alpha(tint) - Colors.alpha(base)) <= 26) {
			return litEdge ? Kind.HOVER : Kind.PLAIN;
		}
		if (!coloured(tint) && strength > 0.5f && luminance(tint) < 0.25f) {
			return Kind.FIELD;
		}
		int toAccent = Math.min(distance(tint, Theme.accent()), distance(tint, Theme.pvpAccent()));
		if (strength >= 0.3f && coloured(tint) && toAccent < distance(tint, base)) {
			return Kind.PICKED;
		}
		return litEdge ? Kind.HOVER : Kind.PLAIN;
	}

	/** How far apart two colours are (the largest difference of their red, green and blue). */
	private static int distance(int a, int b) {
		return Math.max(Math.abs((a >> 16 & 0xFF) - (b >> 16 & 0xFF)),
			Math.max(Math.abs((a >> 8 & 0xFF) - (b >> 8 & 0xFF)), Math.abs((a & 0xFF) - (b & 0xFF))));
	}

	/** The hard shadow's offset for a surface of this size. */
	private float shadow(float w, float h) {
		float d = depth.floatValue();
		float min = Math.min(w, h);
		return d * (min >= 18 ? 0.75f : min >= 10 ? 0.5f : 0.3f);
	}

	private static float border(float w, float h) {
		float min = Math.min(w, h);
		return min >= 14 ? 1.5f : 1;
	}

	// ---- text ----

	@Override
	public int textColor() {
		return Ink.INK;
	}

	/**
	 * The text colour on a surface Kairo drew with this tint and stroke (asked by Kairo versions that have it; see
	 * {@link #perSurfaceText}): light on the ring's ink chips, the accent on a black picked block, ink everywhere else.
	 */
	public int textColorOn(int tint, int stroke) {
		if (ringShown()) {
			return LIGHT;
		}
		return black() && kind(tint, stroke) == Kind.PICKED ? accent() : Ink.INK;
	}

	/** Whether Kairo asks for text per surface ({@link #textColorOn}; after 0.4.0): needed for the black block. */
	static boolean perSurfaceText() {
		return kairoAtLeast("0.4.1");
	}

	// ---- the ring ----

	/** Light text, as Kairo's ring writes it. */
	private static final int LIGHT = 0xFFF4F8FB;
	/** The ring is about this big (Kairo's ring segments reach 262 units; the Theme picture's ring is far smaller). */
	private static final float RING_SIZE = 150;
	/**
	 * When the ring's segments were last drawn. The ring draws its segments, then its mode pill and key hints, all in
	 * light text (Kairo 0.4.0 writes the ring's text in a fixed light colour); while it is on screen those chips are
	 * drawn in ink too. A menu's backdrop, a menu window or the main menu ends it.
	 */
	private long ringAt;

	private boolean ringShown() {
		return ringAt != 0 && System.nanoTime() - ringAt < 120_000_000L;
	}

	// ---- menus ----

	@Override
	public void panel(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int tint, int stroke, float strokeWidth, float opacity) {
		int acc = accent();
		Kind kind = kind(w, h, tint, stroke);
		float o = opacity;
		if (kind == Kind.WINDOW) {
			ringAt = 0;
		} else if (ringShown()) {
			// A chip on the ring page (the mode pill, a key hint): ink with light text, like the segments.
			boolean lit = kind == Kind.PICKED || kind == Kind.HOVER;
			if (lit) {
				Kit.box(g, x + 2, y + 2, w, h, Ink.a(acc, o));
			}
			Kit.box(g, x, y, w, h, Ink.a(Ink.INK, 0.94f * o));
			Kit.frame(g, x, y, w, h, 1, Ink.a(lit ? acc : 0xFF3A3A3A, o));
			return;
		}
		switch (kind) {
			case WINDOW -> {
				float d = depth.floatValue() * 1.5f;
				Kit.box(g, x + d, y + d, w, h, Ink.a(Ink.INK, o));
				Kit.box(g, x, y, w, h, Ink.a(Ink.PAPER, o));
				Kit.dots(g, x, y, w, h, o);
				Kit.frame(g, x, y, w, h, 2, Ink.a(Ink.INK, o));
				Wall.window(g, x, y, w, h, ornaments.get(), acc, o);
			}
			case THIN -> {
				boolean lit = coloured(tint) || coloured(stroke);
				float strength = Colors.alpha(tint) / 255f;
				Kit.box(g, x, y, w, h, lit ? Ink.a(acc, o) : Ink.a(Ink.INK, Math.clamp(strength * 3, 0.25f, 1f) * o));
			}
			case FIELD -> {
				boolean popup = w >= 80 && h >= 40;
				Kit.card(g, x, y, w, h, Ink.WHITE, Ink.INK, popup ? shadow(w, h) : 0, border(w, h), o);
			}
			case PICKED -> {
				if (black()) {
					Kit.card(g, x, y, w, h, Ink.INK, acc, shadow(w, h), border(w, h), o);
				} else {
					Kit.card(g, x, y, w, h, acc, Ink.INK, shadow(w, h), border(w, h), o);
				}
			}
			case HOVER -> Kit.card(g, x, y, w, h, Ink.WHITE, acc, shadow(w, h), border(w, h), o);
			case PLAIN -> Kit.card(g, x, y, w, h, Ink.WHITE, Ink.INK, shadow(w, h), border(w, h), o);
		}
	}

	@Override
	public void sector(GuiGraphicsExtractor g, float cx, float cy, float innerR, float outerR, float midAngle, float halfAngle, float gap,
					   float cornerRadius, int tint, int stroke, float strokeWidth, float opacity) {
		int acc = accent();
		Kind kind = kind(tint, stroke);
		if (outerR >= RING_SIZE) {
			ringAt = System.nanoTime();
		}
		// The ring opens over the world and its labels are light: ink segments (as the doc's in-game panels), the
		// focused one with a thick accent edge and a deeper accent shadow.
		boolean lit = kind == Kind.PICKED || kind == Kind.HOVER;
		float d = depth.floatValue() * (lit ? 1.1f : 0.6f);
		if (d > 0) {
			Shapes.sector(g, cx + d, cy + d, innerR, outerR, midAngle, halfAngle, gap, 0, Ink.a(lit ? acc : Ink.INK, opacity), 0, 0);
		}
		Shapes.sector(g, cx, cy, innerR, outerR, midAngle, halfAngle, gap, 0, Ink.a(Ink.INK, 0.94f * opacity),
			Ink.a(lit ? acc : 0xFF3A3A3A, opacity), lit ? 3 : 1.5f);
	}

	@Override
	public void backdrop(GuiGraphicsExtractor g, float opacity, float dim, float vignette) {
		ringAt = 0;
		Wall.backdrop(g, opacity, dim, ornaments.get(), accent(), scroll());
	}

	@Override
	public boolean desktop(GuiGraphicsExtractor g, int width, int height) {
		ringAt = 0;
		Wall.desktop(g, width, height, ornaments.get(), accent(), scroll());
		return true;
	}

	// ---- start-up screen ----

	@Override
	public int loadingBackground() {
		return boot.isOn() ? Ink.PAPER & 0xFFFFFF : 0;
	}

	@Override
	public boolean loading(GuiGraphicsExtractor g, int width, int height, float progress, float alpha) {
		if (!boot.isOn()) {
			return false;
		}
		int acc;
		try {
			acc = accent();
		} catch (Throwable t) {
			acc = Ink.ACID; // the very first loading screen can come before the player's accent is known
		}
		Boot.draw(g, width, height, progress, alpha, acc);
		return true;
	}

	// ---- Minecraft's own images ----

	@Override
	public boolean repaints() {
		return true;
	}

	@Override
	public String repaintKey() {
		int acc = accent();
		repaintAccent = acc;
		return Integer.toHexString(acc);
	}

	@Override
	public boolean repaint(String path, int[] argb, int width, int height) {
		return Repaint.repaint(repaintAccent, path, argb, width, height);
	}

	// ---- HUD ----

	@Override
	public void box(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int fill, int accentColour, float seed, float pressed) {
		// In the game the boxes are ink with a hard accent shadow (paper would fight the picture). HUD text is light.
		int acc = accent.get() == Accent.KAIRO ? accentColour | 0xFF000000 : accent();
		float strength = Colors.alpha(fill) == 0 ? pressed : Math.max(0.8f, Colors.alpha(fill) / 255f);
		if (strength <= 0.01f) {
			return;
		}
		float d = Math.clamp(Math.min(w, h) * 0.12f, 1, 2.5f) * (depth.floatValue() > 0 ? 1 : 0) * (1 - 0.6f * pressed);
		if (d > 0) {
			// Only the parts of the shadow that show (right and bottom), so it never tints a see-through box.
			Kit.box(g, x + w, y + d, d, h, Ink.a(acc, strength));
			Kit.box(g, x + d, y + h, w - d, d, Ink.a(acc, strength));
		}
		int body = Colors.lerp(Ink.INK, Colors.lerp(Ink.INK, fill | 0xFF000000, 0.6f), pressed);
		float see = Colors.alpha(fill) == 0 ? 0.92f : 0.82f + 0.15f * Colors.alpha(fill) / 255f;
		Kit.box(g, x, y, w, h, Ink.a(body, see * strength));
		if (pressed > 0.01f) {
			Kit.frame(g, x, y, w, h, 1, Ink.a(acc, pressed * strength));
		}
	}

	// ---- about this Kairo ----

	static String edition() {
		return Edition.isVoid() ? "KAIRO VOID" : "KAIRO";
	}

	static String kairoVersion() {
		return FabricLoader.getInstance().getModContainer("kairo")
			.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
	}

	private static Boolean blackCache;

	private static boolean kairoAtLeast(String version) {
		if (blackCache == null) {
			try {
				Version want = Version.parse(version);
				blackCache = FabricLoader.getInstance().getModContainer("kairo")
					.map(c -> c.getMetadata().getVersion().compareTo(want) >= 0).orElse(false);
			} catch (Exception e) {
				blackCache = false;
			}
		}
		return blackCache;
	}
}
