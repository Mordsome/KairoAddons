package dev.mordo.kairo.addons.overload;

import dev.mordo.kairo.api.AddonRegistrar;
import dev.mordo.kairo.api.KairoAddon;

/**
 * Kairo addon "Overload": printed-ephemera maximalism. One class, {@link OverloadTheme}, is both the menu look and the
 * HUD look (same id, so Kairo shows it as one theme); it also draws the main menu's sticker wall, the start-up screen
 * and repaints Minecraft's own GUI images.
 */
public final class Overload implements KairoAddon {
	@Override
	public void register(AddonRegistrar kairo) {
		OverloadTheme theme = new OverloadTheme();
		kairo.menuLook(theme);
		kairo.hudLook(theme);
	}
}
