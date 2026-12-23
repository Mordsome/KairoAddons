package dev.mordo.kairo.addons.backgrounds;

import dev.mordo.kairo.api.AddonRegistrar;
import dev.mordo.kairo.api.KairoAddon;
import dev.mordo.kairo.core.settings.Choice;
import dev.mordo.kairo.core.settings.ChoiceSetting;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.main.MainMenuScreen;
import dev.mordo.kairo.gui.main.MainMenuSettingsScreen;
import dev.mordo.kairo.gui.menu.MenuScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Custom Backgrounds: 14 moving scenes, the player's own pictures, and a background per menu. */
public final class CustomBackgrounds implements KairoAddon {
	private static final String SAME = "same";

	/** What the menu before this one had: a question box over Multiplayer keeps Multiplayer's background. */
	private @Nullable ChoiceSetting last;

	@Override
	public void register(AddonRegistrar kairo) {
		for (Scene scene : Scenes.all()) {
			kairo.backdrop(scene);
		}
		kairo.backdrop(new YourPictures());

		ChoiceSetting singleplayer = choice(kairo, "singleplayer", "Singleplayer");
		ChoiceSetting multiplayer = choice(kairo, "multiplayer", "Multiplayer");
		ChoiceSetting options = choice(kairo, "options", "Options");
		ChoiceSetting kairoMenu = choice(kairo, "kairo", "Behind Kairo's menu").description("When you open it from the main menu");
		singleplayer.description("The main menu's own background is in its settings: the gear on the main menu");
		OnMenus menus = new OnMenus(kairo);
		List<Setting<?>> page = new ArrayList<>(menus.settings());
		page.addAll(List.of(singleplayer, multiplayer, options, kairoMenu));
		kairo.visualsTab("Backgrounds", Icon.IMAGE, page);
		kairo.menuBackdrops(menus);

		kairo.backgroundFor(screen -> {
			if (screen instanceof SelectWorldScreen || screen instanceof CreateWorldScreen) {
				last = singleplayer;
			} else if (screen instanceof JoinMultiplayerScreen) {
				last = multiplayer;
			} else if (screen instanceof OptionsScreen || screen instanceof OptionsSubScreen || screen instanceof PackSelectionScreen) {
				last = options;
			} else if (screen instanceof MenuScreen) {
				last = kairoMenu;
			} else if (main(screen)) {
				last = null;
			}
			return last == null || last.get().equals(SAME) ? null : last.get();
		});
	}

	private static boolean main(Screen screen) {
		return screen instanceof TitleScreen || screen instanceof MainMenuScreen || screen instanceof MainMenuSettingsScreen;
	}

	private static ChoiceSetting choice(AddonRegistrar kairo, String id, String name) {
		return new ChoiceSetting(id, name, SAME, () -> {
			List<Choice> choices = new ArrayList<>();
			choices.add(Choice.of(SAME, "Same as the main menu"));
			choices.addAll(kairo.backgrounds());
			return choices;
		});
	}
}
