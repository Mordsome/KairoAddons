package dev.mordo.kairo.addons.backgrounds;

import dev.mordo.kairo.api.Backdrop;
import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.core.settings.SliderSetting;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** What every background here shares: its name, its options and its colours. */
abstract class Scene implements Backdrop {
	private final String id;
	private final String name;
	private final List<Integer> colours;
	private final List<Setting<?>> settings = new ArrayList<>();
	final Random random = new Random();

	Scene(String id, String name, Integer... colours) {
		this.id = id;
		this.name = name;
		this.colours = List.of(colours);
	}

	@Override
	public String id() {
		return id;
	}

	@Override
	public String name() {
		return name;
	}

	@Override
	public List<Integer> colours() {
		return colours;
	}

	@Override
	public List<Setting<?>> settings() {
		return settings;
	}

	final <S extends Setting<?>> S add(S setting) {
		settings.add(setting);
		return setting;
	}

	final BooleanSetting yourColour(boolean on) {
		return add(new BooleanSetting("your_colour", "In your colour", on).description("Uses the colour you picked in Look → Colour"));
	}

	final SliderSetting percent(String id, String name, double value, double min, double max) {
		return add(new SliderSetting(id, name, value, min, max, 0.05).percent());
	}

	static float on(BooleanSetting setting) {
		return setting.isOn() ? 1 : 0;
	}

	float between(float low, float high) {
		return low + random.nextFloat() * (high - low);
	}
}
