package dev.mordo.kairo.addons.liquidglass;

import dev.mordo.kairo.api.HudLook;
import dev.mordo.kairo.api.MenuLook;
import dev.mordo.kairo.api.Pointer;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.core.settings.SliderSetting;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

import java.util.List;

/**
 * Liquid glass: every panel and control is a piece of thick glass that bends the blurred world behind it near its
 * edges (with a thin rainbow fringe), is tinted with a soft gradient instead of a flat colour, catches a bright rim
 * and a glow from the cursor, and stretches a little while it is held. Drawn with Kairo's {@link Shapes#liquidGlass}
 * (Kairo 0.4.1); the cursor and the held button come from Kairo's {@link Pointer}.
 */
final class GlassTheme implements MenuLook, HudLook {
	static final String ID = "liquid-glass";

	private enum Kind { WINDOW, THIN, FIELD, PICKED, HOVER, PLAIN }

	private final BooleanSetting menus = new BooleanSetting("liquidglass_menus", "Kairo's menus", true)
		.description("Kairo's menus, controls and the ring in liquid glass (off: Kairo's own glass)")
		.visibleWhen(GlassTheme::inUse);
	private final BooleanSetting minecraft = new BooleanSetting("liquidglass_minecraft", "Minecraft's buttons", true)
		.description("Minecraft's own buttons, sliders and fields (pause menu, options) in liquid glass too")
		.visibleWhen(GlassTheme::inUse);
	private final BooleanSetting background = new BooleanSetting("liquidglass_background", "Main menu background", true)
		.description("A colourful gradient with soft blobs behind the main menu, for the glass to bend (off: the panorama)")
		.visibleWhen(GlassTheme::inUse);
	private final BooleanSetting hud = new BooleanSetting("liquidglass_hud", "Glass HUD boxes", false)
		.description("The boxes behind HUD mods and keys as glass with a gradient and a rim (in game there is nothing blurred to bend)")
		.visibleWhen(GlassTheme::inUse);
	private final EnumSetting<Palette> colours = new EnumSetting<>("liquidglass_colours", "Colours", Palette.AURORA)
		.description("The gradients in the glass and the main menu background")
		.visibleWhen(GlassTheme::inUse);
	private final SliderSetting bend = new SliderSetting("liquidglass_bend", "Bending", 0.6, 0.0, 1.0, 0.05).percent()
		.description("How strongly the glass bends what is behind it near its edges")
		.visibleWhen(GlassTheme::inUse);
	private final SliderSetting fringe = new SliderSetting("liquidglass_fringe", "Rainbow edge", 0.5, 0.0, 1.0, 0.05).percent()
		.description("How far the colours split apart where the glass bends")
		.visibleWhen(GlassTheme::inUse);
	private final BooleanSetting cursor = new BooleanSetting("liquidglass_cursor", "Cursor light", true)
		.description("The rims light up from where your cursor is, and the glass under it glows softly")
		.visibleWhen(GlassTheme::inUse);
	private final BooleanSetting stretch = new BooleanSetting("liquidglass_stretch", "Stretch when held", true)
		.description("A button you hold squishes, stretches and leans towards where you drag, and wobbles back when let go (never with Reduce motion)")
		.visibleWhen(GlassTheme::inUse);
	private final BooleanSetting clickRelease = new BooleanSetting("liquidglass_click_release", "Click on release", true)
		.description("Buttons act when you let go of the mouse over them, not when you press, so you can squish and stretch them first (drag off to cancel)")
		.visibleWhen(() -> inUse() && kairoAtLeast("0.4.2"));
	private final BooleanSetting pills = new BooleanSetting("liquidglass_pills", "Rounder buttons", true)
		.description("Buttons, tabs and chips get fully round ends, like drops of glass")
		.visibleWhen(GlassTheme::inUse);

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
		return "Liquid Glass";
	}

	@Override
	public List<Setting<?>> settings() {
		return List.of(colours, bend, fringe, cursor, stretch, clickRelease, pills, menus, minecraft, background, hud);
	}

	/**
	 * Asked by Kairo 0.4.2 and newer: while this look is in use, controls act when the left button is released over
	 * them, so a held control can be squished and stretched first.
	 */
	public boolean clickOnRelease() {
		return clickRelease.isOn();
	}

	private static final java.util.Map<String, Boolean> VERSIONS = new java.util.concurrent.ConcurrentHashMap<>();

	/** True if the Kairo in use is at least {@code version} (read from Fabric Loader). */
	static boolean kairoAtLeast(String version) {
		return VERSIONS.computeIfAbsent(version, v -> {
			try {
				net.fabricmc.loader.api.Version want = net.fabricmc.loader.api.Version.parse(v);
				return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kairo")
					.map(c -> c.getMetadata().getVersion().compareTo(want) >= 0).orElse(false);
			} catch (Exception e) {
				return false;
			}
		});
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

	private static int distance(int a, int b) {
		return Math.max(Math.abs((a >> 16 & 0xFF) - (b >> 16 & 0xFF)),
			Math.max(Math.abs((a >> 8 & 0xFF) - (b >> 8 & 0xFF)), Math.abs((a & 0xFF) - (b & 0xFF))));
	}

	private static Kind kind(float w, float h, int tint, int stroke) {
		if (w > 400 && h > 240) {
			return Kind.WINDOW;
		}
		if (Math.min(w, h) < 4) {
			return Kind.THIN;
		}
		return kind(tint, stroke);
	}

	/** Kairo tints its resting glass with the theme colour: compare with that, and with the accent, to read a surface. */
	private static Kind kind(int tint, int stroke) {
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

	/** True while one of Minecraft's own screens (pause menu, options...) is open. */
	private static boolean minecraftScreen() {
		Screen screen = Minecraft.getInstance().gui.screen();
		return screen != null && screen.getClass().getName().startsWith("net.minecraft.");
	}

	private static int a(int rgb, float alpha) {
		return Math.round(Math.clamp(alpha, 0f, 1f) * 255) << 24 | (rgb & 0xFFFFFF);
	}

	// ---- the cursor ----

	/** {@code (gx, gy)} in GUI pixels, in the units {@code g} draws in now; null if the pose can't be turned round. */
	private static Vector2f local(GuiGraphicsExtractor g, float gx, float gy) {
		Matrix3x2f m = new Matrix3x2f(g.pose());
		if (Math.abs(m.determinant()) < 1e-6f) {
			return null;
		}
		return m.invert().transformPosition(new Vector2f(gx, gy));
	}

	/** How far {@code p} is from the rectangle (0 inside). */
	private static float away(Vector2f p, float x, float y, float w, float h) {
		float dx = Math.max(Math.max(x - p.x, 0), p.x - (x + w));
		float dy = Math.max(Math.max(y - p.y, 0), p.y - (y + h));
		return (float) Math.sqrt(dx * dx + dy * dy);
	}

	// ---- menus ----

	@Override
	public void panel(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int tint, int stroke, float strokeWidth, float opacity) {
		if (minecraftScreen() ? !minecraft.isOn() : !menus.isOn()) {
			Shapes.kairoGlass(g, x, y, w, h, radius, tint, stroke, strokeWidth, opacity);
			return;
		}
		Kind kind = kind(w, h, tint, stroke);
		if (kind == Kind.THIN) {
			Shapes.rect(g, x, y, w, h, radius, Colors.multiplyAlpha(tint, opacity));
			return;
		}
		boolean control = kind == Kind.PLAIN || kind == Kind.HOVER || kind == Kind.PICKED;
		float r = control && pills.isOn() && h <= 44 ? Math.min(w, h) / 2 : Math.max(radius, kind == Kind.WINDOW ? 22 : radius);

		// Held: a spring pulls the glass into a squished, stretched, leaning shape towards the drag, and lets it wobble
		// back when let go (only the glass; Kairo's hit area stays where it is).
		boolean held = false;
		boolean moved = false;
		if (control && stretch.isOn() && !Animation.reduceMotion() && w < 400 && h < 120) {
			float[] target = null;
			if (Pointer.down()) {
				Vector2f down = local(g, Pointer.downX(), Pointer.downY());
				held = down != null && away(down, x, y, w, h) == 0;
				if (held) {
					target = shape(g, down, w, h);
				}
			}
			Jelly.State s = jelly.step(Jelly.key(x, y, w, h, g.pose().m20(), g.pose().m21()), target, System.nanoTime());
			if (s != null) {
				moved = true;
				float cx = x + w / 2;
				float cy = y + h / 2;
				g.pose().pushMatrix();
				g.pose().translate(cx + s.ox(), cy + s.oy());
				g.pose().mul(new Matrix3x2f(1, 0, -s.lean(), 1, 0, 0));
				g.pose().scale(Math.max(0.5f, s.sx()), Math.max(0.5f, s.sy()));
				g.pose().translate(-cx, -cy);
			}
		}
		try {
			Shapes.liquidGlass(g, x, y, w, h, r, style(g, kind, x, y, w, h, held), opacity);
		} finally {
			if (moved) {
				g.pose().popMatrix();
			}
		}
	}

	private final Jelly jelly = new Jelly();

	/**
	 * The shape a held control is pulled into: squished on press, stretched along the drag, shifted a little after the
	 * cursor, and leaning with it (its top follows the cursor, its bottom lags). Stretch, shift and lean.
	 */
	private static float[] shape(GuiGraphicsExtractor g, Vector2f down, float w, float h) {
		Vector2f now = local(g, Pointer.x(), Pointer.y());
		float dx = now == null ? 0 : now.x - down.x;
		float dy = now == null ? 0 : now.y - down.y;
		// It never grows past its own edges (Kairo clips scrolling lists there): pressing squishes it in, and the drag
		// pulls it back out along the drag while the other side thins, shifted into the room the squish left.
		float ax = Math.min(1, Math.abs(dx) / w * 1.5f);
		float ay = Math.min(1, Math.abs(dy) / h * 1.5f);
		float sx = 0.95f + 0.05f * ax - 0.03f * ay;
		float sy = 0.88f + 0.12f * ay - 0.06f * ax;
		float ox = Math.clamp(dx * 0.3f, -(1 - sx) * w / 2, (1 - sx) * w / 2);
		float oy = Math.clamp(dy * 0.3f, -(1 - sy) * h / 2, (1 - sy) * h / 2);
		float lean = Math.clamp(dx / Math.max(h, 1) * 0.06f, -0.1f, 0.1f);
		return new float[]{sx, sy, ox, oy, lean};
	}

	/** The glass for one kind of surface, lit from the cursor. */
	private Shapes.LiquidGlass style(GuiGraphicsExtractor g, Kind kind, float x, float y, float w, float h, boolean held) {
		Palette p = colours.get();
		int acc = Theme.accent() | 0xFF000000;
		float b = bend.floatValue();
		float f = fringe.floatValue();
		float lx = Float.NaN;
		float ly = Float.NaN;
		float near = 0;
		if (cursor.isOn()) {
			Vector2f m = local(g, Pointer.x(), Pointer.y());
			if (m != null) {
				float d = away(m, x, y, w, h);
				if (d < 160) {
					lx = m.x;
					ly = m.y;
				}
				near = Math.clamp(1 - d / 24, 0f, 1f);
			}
		}
		return switch (kind) {
			case WINDOW -> new Shapes.LiquidGlass(a(Colors.lerp(p.top(), 0xFF000000, 0.15f), 0.62f), a(p.bottom(), 0.72f),
				0x45FFFFFF, 1, 16 * b, 22, 0.8f * f, 0.55f, lx, ly, 0.08f * near, 0xFFFFFFFF);
			case FIELD -> new Shapes.LiquidGlass(a(0xFF0A0E18, 0.72f), a(0xFF0A0E18, 0.84f),
				0x30FFFFFF, 1, 4 * b, 6, 0.3f * f, 0.35f, lx, ly, 0, 0);
			case PICKED -> new Shapes.LiquidGlass(a(Colors.lerp(acc, 0xFFFFFFFF, 0.3f), 0.62f), a(Colors.lerp(acc, p.bottom(), 0.35f), 0.62f),
				a(Colors.lerp(acc, 0xFFFFFFFF, 0.55f), 0.9f), 1, 10 * b, 11, f, 1, lx, ly, 0.15f + 0.4f * near + (held ? 0.2f : 0), 0xFFFFFFFF);
			case HOVER -> new Shapes.LiquidGlass(a(Colors.lerp(p.top(), 0xFFFFFFFF, 0.4f), 0.5f), a(Colors.lerp(p.bottom(), acc, 0.4f), 0.55f),
				0x80FFFFFF, 1, 10 * b, 11, f, 0.85f, lx, ly, 0.45f * near + (held ? 0.2f : 0), Colors.lerp(acc, 0xFFFFFFFF, 0.5f));
			default -> new Shapes.LiquidGlass(a(Colors.lerp(p.top(), 0xFFFFFFFF, 0.25f), 0.45f), a(Colors.lerp(p.bottom(), p.blob(0), 0.15f), 0.52f),
				0x50FFFFFF, 1, 9 * b, 10, f, 0.6f, lx, ly, 0.35f * near + (held ? 0.2f : 0), 0xFFFFFFFF);
		};
	}

	@Override
	public void sector(GuiGraphicsExtractor g, float cx, float cy, float innerR, float outerR, float midAngle, float halfAngle, float gap,
					   float cornerRadius, int tint, int stroke, float strokeWidth, float opacity) {
		if (!menus.isOn()) {
			Shapes.kairoGlassSector(g, cx, cy, innerR, outerR, midAngle, halfAngle, gap, cornerRadius, tint, stroke, strokeWidth, opacity);
			return;
		}
		Kind kind = kind(tint, stroke);
		// A segment's box, roughly, for the cursor's distance: the ring around the centre.
		float size = outerR * 2;
		Shapes.LiquidGlass glass = style(g, kind == Kind.FIELD ? Kind.PLAIN : kind, cx - outerR, cy - outerR, size, size, false);
		float edge = Math.min(16, (outerR - innerR) * 0.35f);
		glass = new Shapes.LiquidGlass(glass.tintTop(), glass.tintBottom(), glass.stroke(), glass.strokeWidth(),
			glass.refraction() * 1.3f, edge, glass.dispersion(), glass.rim(), glass.lightX(), glass.lightY(),
			kind == Kind.PICKED || kind == Kind.HOVER ? Math.max(glass.glow(), 0.3f) : 0, glass.glowColor());
		Shapes.liquidGlassSector(g, cx, cy, innerR, outerR, midAngle, halfAngle, gap, Math.max(cornerRadius, 8), glass, opacity);
	}

	@Override
	public void backdrop(GuiGraphicsExtractor g, float opacity, float dim, float vignette) {
		Shapes.kairoBackdrop(g, opacity, dim, vignette);
		if (menus.isOn()) {
			Palette p = colours.get();
			Shapes.gradientRect(g, 0, 0, g.guiWidth(), g.guiHeight(), 0, a(p.top(), 0.16f * opacity), a(p.bottom(), 0.26f * opacity));
		}
	}

	@Override
	public boolean desktop(GuiGraphicsExtractor g, int width, int height) {
		if (!background.isOn()) {
			return false;
		}
		Palette p = colours.get();
		Shapes.gradientRect(g, 0, 0, width, height, 0, p.top(), p.bottom());
		// Three soft blobs drifting very slowly (still with Reduce motion).
		double t = Animation.reduceMotion() ? 0 : System.nanoTime() / 1e9;
		float[][] at = {{0.22f, 0.30f, 0.55f}, {0.78f, 0.62f, 0.6f}, {0.55f, 0.18f, 0.45f}};
		for (int i = 0; i < 3; i++) {
			float s = Math.min(width, height) * at[i][2];
			float bx = width * (at[i][0] + 0.06f * (float) Math.sin(t * 0.05 + i * 2.1));
			float by = height * (at[i][1] + 0.05f * (float) Math.cos(t * 0.04 + i * 1.3));
			Shapes.shadow(g, bx - s / 2, by - s / 2, s, s, s / 2, s * 0.45f, a(p.blob(i), 0.55f));
		}
		return true;
	}

	// ---- HUD ----

	@Override
	public void box(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int fill, int accent, float seed, float pressed) {
		if (!hud.isOn()) {
			Shapes.rect(g, x, y, w, h, radius, fill);
			return;
		}
		float alpha = Colors.alpha(fill) / 255f;
		if (alpha <= 0.01f && pressed <= 0.01f) {
			return;
		}
		int body = fill | 0xFF000000;
		float strength = Math.max(alpha, pressed * 0.6f);
		Shapes.LiquidGlass glass = new Shapes.LiquidGlass(a(Colors.lerp(body, 0xFFFFFFFF, 0.18f), strength), a(body, strength),
			0x55FFFFFF, 0.8f, 0, 0, 0, 0.7f, Float.NaN, Float.NaN, 0.5f * pressed, accent | 0xFF000000);
		Shapes.liquidGlass(g, x, y, w, h, Math.max(radius, Math.min(Math.min(w, h) * 0.3f, 6)), glass, 1);
	}
}
