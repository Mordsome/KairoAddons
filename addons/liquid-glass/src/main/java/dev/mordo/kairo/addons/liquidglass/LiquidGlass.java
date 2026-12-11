package dev.mordo.kairo.addons.liquidglass;

import dev.mordo.kairo.api.AddonRegistrar;
import dev.mordo.kairo.api.KairoAddon;

/**
 * Kairo addon "Liquid Glass": one class, {@link GlassTheme}, is both the menu look and the HUD look (same id, so Kairo
 * shows it as one theme). Built on Kairo 0.4.1's liquid-glass helper and pointer.
 */
public final class LiquidGlass implements KairoAddon {
	@Override
	public void register(AddonRegistrar kairo) {
		GlassTheme theme = new GlassTheme();
		kairo.menuLook(theme);
		kairo.hudLook(theme);
	}
}
