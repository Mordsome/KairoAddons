package dev.mordo.kairo.addons.backgrounds;

import dev.mordo.kairo.api.AddonRegistrar;
import dev.mordo.kairo.api.MenuBackdrops;
import dev.mordo.kairo.core.MainMenuSettings;
import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.core.settings.Choice;
import dev.mordo.kairo.core.settings.ChoiceSetting;
import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.core.settings.SliderSetting;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The backgrounds on Kairo's windows (Mods, Cosmetics, Look...), the ring, and the menus of a world. */
final class OnMenus implements MenuBackdrops {
	private static final String OFF = "off";
	private static final String SAME = "same";

	private enum Where implements EnumSetting.Labeled {
		WINDOW("Window"), SCREEN("Whole screen");

		private final String label;

		Where(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	private final List<Setting<?>> settings = new ArrayList<>();
	private final Map<String, ChoiceSetting> pages = new LinkedHashMap<>();
	private final AddonRegistrar kairo;
	private final ChoiceSetting windows;
	private final EnumSetting<Where> where;
	private final SliderSetting clear;
	private final BooleanSetting each;
	private final ChoiceSetting ring;
	private final ChoiceSetting pause;
	private final ChoiceSetting inventory;

	OnMenus(AddonRegistrar kairo) {
		this.kairo = kairo;
		windows = add(choice("windows", "Kairo's windows", OFF, "Nothing").description("Mods, Cosmetics, Look, Settings and the others, in a world too"));
		where = add(new EnumSetting<>("windows_where", "Show it", Where.WINDOW).<EnumSetting<Where>>visibleWhen(this::anyWindow));
		clear = add(new SliderSetting("windows_clear", "How clear", 0.5, 0.1, 0.8, 0.05).percent().<SliderSetting>visibleWhen(this::anyWindow))
			.description("Lower is easier to read");
		each = add(new BooleanSetting("windows_each", "Choose for each window", false));
		page("mods", "Mods");
		page("cosmetics", "Cosmetics");
		page("look", "Look");
		page("visuals", "Visuals");
		page("settings", "Settings");
		page("pvp", "PvP options");
		page("screenshots", "Screenshots");
		ring = add(choice("ring", "Right Shift ring", OFF, "Nothing").description("Behind the ring, or the menu Right Shift opens"));
		pause = add(choice("pause", "Pause menu", OFF, "Nothing").description("And the options you open from it"));
		inventory = add(choice("inventory", "Inventory and chests", OFF, "Nothing").description("You won't see the world while one is open"));
	}

	List<Setting<?>> settings() {
		return settings;
	}

	private boolean anyWindow() {
		return !windows.get().equals(OFF) || each.isOn();
	}

	private void page(String id, String name) {
		pages.put(id, add(choice("window_" + id, name, SAME, "Same as the others").<ChoiceSetting>visibleWhen(each::isOn)));
	}

	private <S extends Setting<?>> S add(S setting) {
		settings.add(setting);
		return setting;
	}

	/** Kairo's or Minecraft's own panorama turns with the camera behind the menus, so it can't be on one. */
	private ChoiceSetting choice(String id, String name, String first, String firstName) {
		return new ChoiceSetting(id, name, first, () -> {
			List<Choice> choices = new ArrayList<>();
			choices.add(Choice.of(first, firstName));
			if (first.equals(SAME)) {
				choices.add(Choice.of(OFF, "Nothing"));
			}
			choices.add(Choice.of(MAIN, "The main menu's"));
			kairo.backgrounds().stream().filter(c -> !c.id().equals(MainMenuSettings.VANILLA_BACKGROUND)).forEach(choices::add);
			return choices;
		});
	}

	private static @Nullable String chosen(ChoiceSetting setting) {
		return setting.get().equals(OFF) ? null : setting.get();
	}

	@Override
	public @Nullable String page(String page) {
		ChoiceSetting own = pages.get(page);
		if (own == null) {
			return chosen(ring);
		}
		return each.isOn() && !own.get().equals(SAME) ? chosen(own) : chosen(windows);
	}

	@Override
	public @Nullable String inWorld(Screen screen) {
		if (screen instanceof AbstractContainerScreen<?>) {
			return chosen(inventory);
		}
		return screen instanceof PauseScreen || screen instanceof OptionsScreen || screen instanceof OptionsSubScreen
			|| screen instanceof PackSelectionScreen ? chosen(pause) : null;
	}

	@Override
	public boolean wholeScreen() {
		return where.get() == Where.SCREEN;
	}

	@Override
	public float clearness() {
		return clear.floatValue();
	}
}
