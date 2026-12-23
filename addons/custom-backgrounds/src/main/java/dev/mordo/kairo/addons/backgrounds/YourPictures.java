package dev.mordo.kairo.addons.backgrounds;

import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.core.settings.Choice;
import dev.mordo.kairo.core.settings.ChoiceSetting;
import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.core.settings.SliderSetting;
import dev.mordo.kairo.gui.FilePicker;
import dev.mordo.kairo.render.background.Backgrounds;
import dev.mordo.kairo.render.background.MenuBackground;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** The player's own pictures and GIFs: one of them or all in turn, with depth, a slow pan and weather in front. */
final class YourPictures extends Scene {
	private static final String ALL = "all";

	enum Weather implements EnumSetting.Labeled {
		NONE("Nothing"), RAIN("Rain"), SNOW("Snow"), FIREFLIES("Fireflies"), PETALS("Petals"), DUST("Dust in the light");

		private final String label;

		Weather(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	private final ChoiceSetting which = add(new ChoiceSetting("which", "Picture", ALL, YourPictures::choices)
		.browseWith("Add a picture or GIF…", done -> FilePicker.importInto(MenuBackground.folder(), "Images and GIFs", "png;jpg;jpeg;bmp;gif", file -> {
			Backgrounds.rescanSoon();
			done.accept("image:" + file.getFileName());
		})));
	private final SliderSetting every = add(new SliderSetting("every", "New picture every", 20, 5, 300, 5).unit(" s")
		.<SliderSetting>visibleWhen(() -> which.get().equals(ALL)));
	private final BooleanSetting shuffle = add(new BooleanSetting("shuffle", "In any order", false)
		.<BooleanSetting>visibleWhen(() -> which.get().equals(ALL)));
	private final SliderSetting depth = percent("depth", "Moves with your mouse", 0.6, 0, 1.5);
	private final BooleanSetting pan = add(new BooleanSetting("pan", "Slow pan", true));
	private final EnumSetting<Weather> weather = add(new EnumSetting<>("weather", "In front of it", Weather.NONE));
	private final SliderSetting much = add(new SliderSetting("much", "How much", 0.5, 0.1, 1, 0.05).percent()
		.<SliderSetting>visibleWhen(() -> weather.get() != Weather.NONE));

	private final Fireflies flies = new Fireflies();
	private @Nullable Path shown;
	private float since;

	YourPictures() {
		super("your-pictures", "Your pictures");
	}

	private static List<Backgrounds.Entry> files() {
		return Backgrounds.list().stream().filter(e -> e.kind() == Backgrounds.Kind.IMAGE || e.kind() == Backgrounds.Kind.GIF).toList();
	}

	private static List<Choice> choices() {
		List<Choice> choices = new ArrayList<>();
		choices.add(Choice.of(ALL, "All, one after another"));
		for (Backgrounds.Entry entry : files()) {
			choices.add(Choice.of(entry.id(), entry.label()));
		}
		return choices;
	}

	@Override
	public @Nullable Path picture() {
		return shown;
	}

	private void choose(float delta) {
		List<Backgrounds.Entry> files = files();
		if (files.isEmpty()) {
			shown = null;
			return;
		}
		if (!which.get().equals(ALL)) {
			for (Backgrounds.Entry entry : files) {
				if (entry.id().equals(which.get())) {
					shown = entry.path();
					return;
				}
			}
		}
		int at = -1;
		for (int i = 0; i < files.size(); i++) {
			if (files.get(i).path().equals(shown)) {
				at = i;
			}
		}
		since += delta;
		if (at < 0) {
			shown = files.get(shuffle.isOn() ? random.nextInt(files.size()) : 0).path();
			since = 0;
		} else if (since > every.floatValue() && files.size() > 1) {
			since = 0;
			int next = shuffle.isOn() ? (at + 1 + random.nextInt(files.size() - 1)) % files.size() : (at + 1) % files.size();
			shown = files.get(next).path();
		}
	}

	@Override
	public void frame(Frame frame) {
		choose(frame.delta());
		if (weather.get() == Weather.FIREFLIES) {
			flies.frame(frame, (int) (8 + much.floatValue() * 32));
		}
		frame.options(depth.floatValue(), weather.get().ordinal(), much.floatValue(), pan.isOn() ? 1 : 0);
	}
}
