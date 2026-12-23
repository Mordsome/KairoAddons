package dev.mordo.kairo.addons.backgrounds;

import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.core.settings.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** The backgrounds: each is a shader (shaders/backdrop) and, where something has to be remembered, a little moving here. */
final class Scenes {
	private Scenes() {
	}

	static List<Scene> all() {
		return List.of(new Water(), new FirefliesScene(), new Constellations(), new Blocks(), new Paint(), new Fireworks(), new Aurora(),
			new Rain(), new DayNight(), new Aquarium(), new LavaLamp(), new Space(), new Music(), new Seasons());
	}

	static final class Water extends Scene {
		private final BooleanSetting colour = yourColour(false);
		private final SliderSetting ripples = percent("ripples", "Ripples", 1, 0.2, 2);

		Water() {
			super("water", "Water", 0x35C2D6, 0x7FE3E8, 0x1B7FA6, 0xB8F2EE);
		}

		@Override
		public void frame(Frame frame) {
			frame.options(on(colour), ripples.floatValue(), 0, 0);
		}
	}

	static final class FirefliesScene extends Scene {
		private final BooleanSetting colour = yourColour(false);
		private final SliderSetting many = add(new SliderSetting("many", "Fireflies", 28, 6, Fireflies.MOST, 1));
		private final Fireflies flies = new Fireflies();

		FirefliesScene() {
			super("fireflies", "Fireflies", 0xCDF25A, 0x4FBFA5, 0xE8F7B0, 0x2F8F86);
		}

		@Override
		public void frame(Frame frame) {
			flies.frame(frame, many.intValue());
			frame.options(on(colour), many.intValue(), 0, 0);
		}
	}

	static final class Constellations extends Scene {
		private static final int STARS = 64;
		private static final int LINES = 32;
		private final BooleanSetting colour = yourColour(false);
		private final SliderSetting many = add(new SliderSetting("many", "Stars", 42, 16, 52, 1));
		private final SliderSetting reach = percent("reach", "Lines reach", 0.5, 0.2, 1);
		private final float[] x = new float[STARS];
		private final float[] y = new float[STARS];
		private final float[] bright = new float[STARS];
		/** Stars you added with a click: the newest twelve stay. */
		private final ArrayDeque<float[]> own = new ArrayDeque<>();
		private boolean placed;

		Constellations() {
			super("constellations", "Constellations", 0x7D9BFF, 0xC3D2FF, 0x9A7BFF, 0xFFD0E0);
		}

		@Override
		public void frame(Frame frame) {
			if (!placed) {
				placed = true;
				random.setSeed(11);
				// Spread out: each new star is the farthest of a few tries.
				for (int i = 0; i < STARS; i++) {
					float best = -1;
					for (int k = 0; k < 9; k++) {
						float tx = random.nextFloat();
						float ty = random.nextFloat();
						float d = 9;
						for (int j = 0; j < i; j++) {
							d = Math.min(d, (float) Math.hypot((tx - x[j]) * 1.78f, ty - y[j]));
						}
						if (d > best) {
							best = d;
							x[i] = tx;
							y[i] = ty;
						}
					}
					bright[i] = 0.45f + 0.55f * random.nextFloat() * random.nextFloat();
				}
			}
			for (float[] click : frame.clicks()) {
				own.addFirst(new float[]{click[0] / frame.aspect(), click[1], 0});
				if (own.size() > 12) {
					own.removeLast();
				}
			}
			int n = 0;
			float[] px = new float[STARS];
			float[] py = new float[STARS];
			float t = frame.time();
			for (int i = 0; i < many.intValue(); i++) {
				px[n] = (x[i] + 0.006f * (float) Math.sin(t * 0.11 + i)) * frame.aspect();
				py[n] = y[i] + 0.008f * (float) Math.cos(t * 0.09 + i * 1.7);
				frame.data(n, px[n], py[n], bright[i], 0);
				n++;
			}
			for (float[] star : own) {
				star[2] = Math.min(1, star[2] + frame.delta() * 2);
				px[n] = star[0] * frame.aspect();
				py[n] = star[1];
				frame.data(n, px[n], py[n], star[2], 1);
				n++;
			}
			// Lines between neighbours: the ones nearest the mouse (all over the sky while everything stands still).
			float far = 0.12f + reach.floatValue() * 0.42f;
			List<float[]> lines = new ArrayList<>();
			for (int i = 0; i < n; i++) {
				for (int j = i + 1; j < n; j++) {
					float d = (float) Math.hypot(px[i] - px[j], py[i] - py[j]);
					if (d > 0.21f) {
						continue;
					}
					float mx = (px[i] + px[j]) / 2 - frame.mouseX();
					float my = (py[i] + py[j]) / 2 - frame.mouseY();
					float away = frame.reduceMotion() ? d : (float) Math.hypot(mx, my);
					if (frame.reduceMotion() || away < far * 1.7f) {
						lines.add(new float[]{away, i, j});
					}
				}
			}
			lines.sort((a, b) -> Float.compare(a[0], b[0]));
			int count = Math.min(LINES, lines.size());
			for (int k = 0; k < count; k++) {
				int i = (int) lines.get(k)[1];
				int j = (int) lines.get(k)[2];
				frame.data(STARS + k, px[i], py[i], px[j], py[j]);
			}
			frame.options(on(colour), n, count, far);
		}
	}

	/** Which of Minecraft's blocks the wall is made of. The pictures are read from the game, so a resource pack's show. */
	enum Wall implements EnumSetting.Labeled {
		STONE("Stone", new String[]{"stone", "stone", "andesite", "stone", "tuff", "cobblestone"},
			new String[]{"coal_ore", "iron_ore", "gold_ore", "diamond_ore", "emerald_ore", "lapis_ore"}),
		DEEPSLATE("Deepslate", new String[]{"deepslate", "deepslate", "tuff", "deepslate", "cobbled_deepslate"},
			new String[]{"deepslate_iron_ore", "deepslate_gold_ore", "deepslate_redstone_ore", "deepslate_diamond_ore", "deepslate_lapis_ore"}),
		NETHER("Nether", new String[]{"netherrack", "netherrack", "blackstone", "netherrack", "basalt_side"},
			new String[]{"nether_quartz_ore", "nether_gold_ore", "glowstone", "gilded_blackstone"}),
		END("End", new String[]{"end_stone", "end_stone", "end_stone_bricks", "end_stone", "purpur_block"}, new String[]{"obsidian", "crying_obsidian"}),
		WOOD("Wood", new String[]{"oak_planks", "spruce_planks", "birch_planks", "dark_oak_planks", "cherry_planks"}, new String[]{"bookshelf"});

		private final String label;
		private final String[] common;
		private final String[] ores;

		Wall(String label, String[] common, String[] ores) {
			this.label = label;
			this.common = common;
			this.ores = ores;
		}

		@Override
		public String label() {
			return label;
		}
	}

	static final class Blocks extends Scene {
		private static final int MOST = 64;
		private final EnumSetting<Wall> wall = add(new EnumSetting<>("wall", "Blocks", Wall.STONE));
		private final SliderSetting back = add(new SliderSetting("back", "Blocks come back after", 8, 2, 30, 1).unit(" s"));
		private final SliderSetting rows = add(new SliderSetting("rows", "Rows of blocks", 10, 6, 18, 1));
		/** Column, row, seconds since it broke, its number. Newest first. */
		private final ArrayDeque<float[]> broken = new ArrayDeque<>();
		private int number;
		private int lastRows;

		Blocks() {
			super("blocks", "Block wall", 0xA9A9A9, 0x5ECFD6, 0xE8C35A, 0xC98F6B);
		}

		@Override
		public @Nullable BufferedImage image() {
			// Every wall in one picture, one row each, so changing the blocks needs no new one.
			var resources = Minecraft.getInstance().getResourceManager();
			Wall[] walls = Wall.values();
			BufferedImage all = new BufferedImage(16 * 12, 16 * walls.length, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = all.createGraphics();
			boolean any = false;
			for (int row = 0; row < walls.length; row++) {
				int column = 0;
				for (String[] names : new String[][]{walls[row].common, walls[row].ores}) {
					for (String name : names) {
						var resource = resources.getResource(Identifier.withDefaultNamespace("textures/block/" + name + ".png"));
						if (resource.isPresent()) {
							try (InputStream in = resource.get().open()) {
								BufferedImage texture = ImageIO.read(in);
								// Animated ones are a strip: the first square. Sharper packs are scaled to 16 pixels.
								int side = Math.min(texture.getWidth(), texture.getHeight());
								g.drawImage(texture, column * 16, row * 16, column * 16 + 16, row * 16 + 16, 0, 0, side, side, null);
								any = true;
							} catch (Exception e) {
								// a broken picture in a pack: that block stays dark
							}
						}
						column++;
					}
				}
			}
			g.dispose();
			return any ? all : null;
		}

		@Override
		public void frame(Frame frame) {
			int many = rows.intValue();
			if (many != lastRows) {
				lastRows = many;
				broken.clear();
			}
			for (float[] b : broken) {
				b[2] += frame.delta();
			}
			float gone = back.floatValue();
			broken.removeIf(b -> b[2] > gone + 0.5f);
			for (float[] click : frame.clicks()) {
				float column = (float) Math.floor((click[0] + frame.time() * 0.004f) * many);
				float row = (float) Math.floor(click[1] * many);
				if (broken.stream().noneMatch(b -> b[0] == column && b[1] == row)) {
					number = number % 999 + 1;
					broken.addFirst(new float[]{column, row, 0, number});
					if (broken.size() > MOST) {
						broken.removeLast();
					}
				}
			}
			int i = 0;
			for (float[] b : broken) {
				frame.data(i, b[0], b[1], b[2], b[3]);
				if (i < 6) {
					frame.data(80 + i, b[0], b[1], b[2], b[3]);
				}
				i++;
			}
			Wall now = wall.get();
			frame.data(95, now.ordinal(), 0, 0, 0);
			frame.options(now.common.length, now.ores.length, many, gone);
		}
	}

	static final class Paint extends Scene {
		private static final int POINTS = 80;
		private final BooleanSetting rainbow = add(new BooleanSetting("rainbow", "Rainbow", true).description("Off: shades of your colour"));
		private final SliderSetting stays = add(new SliderSetting("stays", "Paint stays", 6, 2, 14, 1).unit(" s"));
		private final SliderSetting width = percent("width", "Brush", 1, 0.5, 2);
		/** x, y, age, colour, 1 = a new stroke starts at the next point. Newest first. */
		private final ArrayDeque<float[]> points = new ArrayDeque<>();
		private float idle = 9;
		private float ownTime;

		Paint() {
			super("paint", "Paint", 0xFF6FB5, 0x6FD3FF, 0xFFD166, 0x9B7BFF);
		}

		@Override
		public void frame(Frame frame) {
			float dt = frame.delta();
			float life = stays.floatValue();
			if (frame.reduceMotion()) {
				points.clear();
				for (int i = 0; i < 60; i++) {
					float a = i * 0.11f;
					points.addLast(new float[]{frame.aspect() * (0.5f + 0.36f * (float) Math.sin(a)), 0.5f + 0.3f * (float) Math.sin(a * 2), life * i / 85f, i / 60f});
				}
			} else {
				for (float[] p : points) {
					p[2] += dt;
				}
				points.removeIf(p -> p[2] > life);
				float x = frame.mouseX();
				float y = frame.mouseY();
				float[] last = points.peekFirst();
				idle += dt;
				float gap = last == null ? 1 : (float) Math.hypot(x - last[0], y - last[1]);
				boolean brushing = idle > 3;
				if (lastX != x || lastY != y) {
					lastX = x;
					lastY = y;
					if (frame.time() > 0.3f) {
						idle = 0;
						brushing = false;
					}
				}
				if (brushing) {
					// Nobody paints: a slow brush of its own.
					ownTime += dt * 0.55f;
					x = frame.aspect() * (0.5f + 0.34f * (float) (Math.sin(ownTime) + 0.25 * Math.sin(ownTime * 2.7)));
					y = 0.5f + 0.28f * (float) (Math.sin(ownTime * 1.7 + 0.6) + 0.2 * Math.cos(ownTime * 3.1));
					gap = last == null ? 1 : (float) Math.hypot(x - last[0], y - last[1]);
				}
				if ((idle == 0 || brushing) && gap > 0.022f) {
					// A jump (the mouse took over, or came back) starts a new stroke instead of a line across the screen.
					boolean jump = last == null || gap > 0.3f;
					points.addFirst(new float[]{x, y, 0, Math.max(0.001f, (frame.time() * 0.07f) % 1) * (jump ? -1 : 1)});
					if (points.size() > POINTS) {
						points.removeLast();
					}
				}
			}
			int i = 0;
			for (float[] p : points) {
				frame.data(i++, p[0], p[1], 1 - p[2] / life, p[3]);
			}
			frame.options(on(rainbow), points.size(), 0.03f * width.floatValue(), 0);
		}

		private float lastX = -1;
		private float lastY = -1;
	}

	static final class Fireworks extends Scene {
		private static final int MOST = 10;
		private final BooleanSetting colour = yourColour(false);
		private final BooleanSetting alone = add(new BooleanSetting("alone", "Some on their own", true).description("Off: only where you click"));
		private final List<float[]> bursts = new ArrayList<>();
		private float next = 0.5f;

		Fireworks() {
			super("fireworks", "Fireworks", 0xFFB454, 0xFF6F91, 0x6FB8FF, 0xB48CFF);
		}

		private void launch(float x, float y, float after) {
			if (bursts.size() >= MOST) {
				bursts.removeFirst();
			}
			bursts.add(new float[]{Math.max(0.001f, x), Math.min(y, 0.66f), after, random.nextFloat()});
		}

		@Override
		public void frame(Frame frame) {
			if (frame.reduceMotion()) {
				float a = frame.aspect();
				frame.data(0, a * 0.3f, 0.3f, 0.85f, 0.08f);
				frame.data(1, a * 0.68f, 0.24f, 0.65f, 0.55f);
				frame.data(2, a * 0.5f, 0.48f, 0.5f, 0.83f);
			} else {
				for (float[] b : bursts) {
					b[2] += frame.delta();
				}
				bursts.removeIf(b -> b[2] > 3.3f);
				for (float[] click : frame.clicks()) {
					launch(click[0], click[1], -0.75f);
				}
				next -= frame.delta();
				if (next <= 0) {
					next = between(1.6f, 3.6f) * (frame.fewerFlashes() ? 2 : 1);
					if (alone.isOn() && bursts.size() < MOST - 3) {
						launch(between(0.12f, 0.88f) * frame.aspect(), between(0.12f, 0.45f), -0.75f);
					}
				}
				for (int i = 0; i < bursts.size(); i++) {
					float[] b = bursts.get(i);
					frame.data(i, b[0], b[1], b[2], b[3]);
				}
			}
			frame.options(on(colour), 0, 0, 0);
		}
	}

	static final class Aurora extends Scene {
		private final BooleanSetting colour = yourColour(false);
		private final SliderSetting strength = percent("strength", "Lights", 1, 0.3, 1.6);

		Aurora() {
			super("aurora", "Northern lights", 0x3FE08C, 0x8E5BE0, 0x9FF2C6, 0x4FA3C9);
		}

		@Override
		public void frame(Frame frame) {
			frame.options(on(colour), strength.floatValue(), 0, 0);
		}
	}

	static final class Rain extends Scene {
		private static final int PLACES = 90;
		private final BooleanSetting colour = yourColour(false);
		private final SliderSetting rain = percent("rain", "Rain", 0.6, 0.1, 1);
		private final SliderSetting stays = add(new SliderSetting("stays", "Wiped glass stays clear", 7, 2, 20, 1).unit(" s"));
		private final ArrayDeque<float[]> wiped = new ArrayDeque<>();

		Rain() {
			super("rain", "Rainy window", 0xFFB066, 0x7DB9FF, 0xFF7A6B, 0x9FB4D6);
		}

		@Override
		public void frame(Frame frame) {
			for (float[] w : wiped) {
				w[2] += frame.delta();
			}
			wiped.removeIf(w -> w[2] > stays.floatValue());
			float[] last = wiped.peekFirst();
			if (!frame.reduceMotion() && frame.time() > 0.3f) {
				float x = frame.mouseX();
				float y = frame.mouseY();
				float gap = last == null ? 1 : (float) Math.hypot(x - last[0], y - last[1]);
				if (gap <= 0.03f && last != null) {
					last[2] = Math.min(last[2], 0.3f); // held here: it stays clear
				} else {
					int steps = last == null || gap > 0.5f ? 1 : Math.min(12, (int) Math.ceil(gap / 0.035f));
					for (int i = 1; i <= steps; i++) {
						float f = i / (float) steps;
						wiped.addFirst(steps == 1 ? new float[]{x, y, 0}
							: new float[]{last[0] + (x - last[0]) * f, last[1] + (y - last[1]) * f, 0});
					}
					while (wiped.size() > PLACES) {
						wiped.removeLast();
					}
				}
			}
			int i = 0;
			for (float[] w : wiped) {
				frame.data(i++, w[0], w[1], Math.min(1, (1 - w[2] / stays.floatValue()) * 2.2f), 0);
			}
			frame.options(rain.floatValue(), i, on(colour), 0);
		}
	}

	enum Clock implements EnumSetting.Labeled {
		YOURS("Your clock"), FAST("A day in two minutes"), MORNING("Always morning"), NOON("Always day"), EVENING("Always evening"), NIGHT("Always night");

		private final String label;

		Clock(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	static final class DayNight extends Scene {
		private final EnumSetting<Clock> clock = add(new EnumSetting<>("clock", "Time of day", Clock.YOURS));

		DayNight() {
			super("day-night", "Day and night", 0xFF9A5A, 0x6FB4EE, 0x7FB08A, 0x8A7FD0);
		}

		@Override
		public void frame(Frame frame) {
			float hour = switch (clock.get()) {
				case YOURS -> LocalTime.now().toSecondOfDay() / 3600f;
				case FAST -> (8 + frame.time() / 5) % 24;
				case MORNING -> 7.2f;
				case NOON -> 13;
				case EVENING -> 17.7f;
				case NIGHT -> 23;
			};
			frame.options(hour, 0, 0, 0);
		}
	}

	static final class Aquarium extends Scene {
		private static final int MOST = 14;
		private static final int FOOD = 12;
		private final BooleanSetting colour = yourColour(false);
		private final SliderSetting many = add(new SliderSetting("many", "Fish", 9, 2, MOST, 1));
		private final float[] x = new float[MOST];
		private final float[] y = new float[MOST];
		private final float[] angle = new float[MOST];
		private final float[] speed = new float[MOST];
		private final float[] size = new float[MOST];
		private final float[] goalX = new float[MOST];
		private final float[] goalY = new float[MOST];
		private final List<float[]> food = new ArrayList<>();
		private boolean placed;

		Aquarium() {
			super("aquarium", "Aquarium", 0x2FA9C4, 0xFF8A4C, 0xFFD27A, 0x6FE0D0);
		}

		private void newGoal(int i, float aspect) {
			goalX[i] = between(0.06f, 0.94f) * aspect;
			goalY[i] = between(0.12f, 0.82f);
		}

		@Override
		public void frame(Frame frame) {
			float a = frame.aspect();
			float dt = frame.delta();
			if (!placed) {
				placed = true;
				for (int i = 0; i < MOST; i++) {
					x[i] = between(0.08f, 0.92f) * a;
					y[i] = between(0.15f, 0.8f);
					angle[i] = random.nextBoolean() ? 0 : (float) Math.PI;
					// Small ones first: they are far away, the big ones swim in front.
					size[i] = 0.02f + 0.032f * i / (MOST - 1f);
					newGoal(i, a);
				}
			}
			for (float[] click : frame.clicks()) {
				for (int k = 0; k < 3; k++) {
					if (food.size() >= FOOD) {
						food.removeFirst();
					}
					food.add(new float[]{click[0] + between(-0.025f, 0.025f), click[1] + between(-0.015f, 0.015f), 0});
				}
			}
			for (float[] f : food) {
				f[1] = Math.min(0.94f, f[1] + 0.035f * dt);
				f[2] += dt;
			}
			food.removeIf(f -> f[2] > 14);
			int count = many.intValue();
			for (int s = 0; s < count; s++) {
				int i = count == 1 ? MOST - 1 : s * (MOST - 1) / (count - 1);
				float gx = goalX[i];
				float gy = goalY[i];
				float fast = 0.055f + 0.02f * (i % 3);
				float[] snack = null;
				float best = 0.75f;
				for (float[] f : food) {
					float d = (float) Math.hypot(f[0] - x[i], f[1] - y[i]);
					if (d < best) {
						best = d;
						snack = f;
					}
				}
				if (snack != null) {
					gx = snack[0];
					gy = snack[1];
					fast = 0.24f;
				}
				float dx = gx - x[i];
				float dy = gy - y[i];
				if (Math.hypot(dx, dy) < (snack != null ? size[i] * 0.9f + 0.006f : 0.06f)) {
					if (snack != null) {
						food.remove(snack);
					}
					newGoal(i, a);
				}
				// The mouse makes them shy, unless there's food.
				if (snack == null && dt > 0) {
					float mx = x[i] - frame.mouseX();
					float my = y[i] - frame.mouseY();
					if (Math.hypot(mx, my) < 0.13) {
						dx = mx;
						dy = my * 0.6f;
						fast = 0.22f;
					}
				}
				float want = (float) Math.atan2(dy * 0.75f, dx);
				float turn = (float) Math.atan2(Math.sin(want - angle[i]), Math.cos(want - angle[i]));
				angle[i] += turn * Math.min(1, dt * (snack != null ? 5 : 2.4f));
				speed[i] += (fast - speed[i]) * Math.min(1, dt * 2.5f);
				x[i] = Math.clamp(x[i] + (float) Math.cos(angle[i]) * speed[i] * dt, 0.02f, a - 0.02f);
				y[i] = Math.clamp(y[i] + (float) Math.sin(angle[i]) * speed[i] * dt, 0.06f, 0.9f);
				// They turn round rather than stand on their heads: at most a gentle tilt up or down.
				float tilt = Math.clamp((float) Math.atan2(Math.sin(angle[i]), Math.abs(Math.cos(angle[i])) + 0.35), -0.6f, 0.6f);
				frame.data(s, x[i], y[i], Math.cos(angle[i]) < 0 ? (float) Math.PI - tilt : tilt, size[i]);
			}
			for (int i = 0; i < food.size(); i++) {
				float[] f = food.get(i);
				frame.data(14 + i, f[0], f[1], Math.min(1, 14 - f[2]), 0);
			}
			frame.options(count, food.size(), on(colour), 0);
		}
	}

	static final class LavaLamp extends Scene {
		private static final int MOST = 16;
		private final BooleanSetting colour = yourColour(true);
		private final SliderSetting many = add(new SliderSetting("many", "Blobs", 11, 4, MOST, 1));
		private final SliderSetting speed = percent("speed", "Speed", 1, 0.3, 2.5);
		private final float[] x = new float[MOST];
		private final float[] y = new float[MOST];
		private final float[] vx = new float[MOST];
		private final float[] vy = new float[MOST];
		private final float[] heat = new float[MOST];
		private final float[] size = new float[MOST];
		private boolean placed;

		LavaLamp() {
			super("lava-lamp", "Lava lamp", 0xFF6A3A, 0xD9306E, 0xFFB36B, 0x8E2F6B);
		}

		@Override
		public void frame(Frame frame) {
			float a = frame.aspect();
			if (!placed) {
				placed = true;
				random.setSeed(5);
				for (int i = 0; i < MOST; i++) {
					x[i] = a * ((i * 0.618f + 0.2f) % 1 * 0.86f + 0.07f);
					y[i] = between(0.1f, 0.95f);
					heat[i] = random.nextFloat();
					size[i] = 0.05f + 0.055f * random.nextFloat();
				}
			}
			float dt = frame.delta() * speed.floatValue();
			for (int i = 0; i < many.intValue(); i++) {
				// Warm at the bottom, cool at the top: warm wax rises.
				heat[i] = Math.clamp(heat[i] + (y[i] - 0.5f) * 0.22f * dt, 0, 1);
				vy[i] += (0.5f - heat[i]) * 0.075f * dt;
				vx[i] += (float) Math.sin(frame.time() * 0.21 + i * 2.1) * 0.006f * dt;
				float mx = x[i] - frame.mouseX();
				float my = y[i] - frame.mouseY();
				float d = (float) Math.hypot(mx, my) + 0.01f;
				if (d < 0.25f && dt > 0) {
					vx[i] += mx / d * 0.07f * dt;
					vy[i] += my / d * 0.07f * dt;
					heat[i] = Math.min(1, heat[i] + 0.1f * dt);
				}
				for (float[] click : frame.clicks()) {
					float cx = x[i] - click[0];
					float cy = y[i] - click[1];
					float c = (float) Math.hypot(cx, cy) + 0.03f;
					float push = 0.22f * (float) Math.exp(-c * c * 14);
					vx[i] += cx / c * push;
					vy[i] += cy / c * push;
				}
				float drag = (float) Math.exp(-dt * 0.8);
				vx[i] *= drag;
				vy[i] *= drag;
				vx[i] += (x[i] < 0.05f ? 0.05f : x[i] > a - 0.05f ? -0.05f : 0) * dt;
				x[i] += vx[i] * dt;
				y[i] = Math.clamp(y[i] + vy[i] * dt, -0.02f, 1.02f);
				frame.data(i, x[i], y[i], size[i], heat[i]);
			}
			frame.options(many.intValue(), on(colour), 0, 0);
		}
	}

	static final class Space extends Scene {
		private final BooleanSetting colour = yourColour(false);
		private final SliderSetting speed = percent("speed", "Speed", 1, 0.2, 3);
		/** Where each planet is on its way past (0 far away, 1 gone), its side, its height, its colour. */
		private final float[][] planets = {{0.62f, 0.55f, -0.22f, 0.07f}, {0.28f, -0.62f, 0.12f, 0.62f}, {0f, 0.35f, 0.32f, 0.36f}};
		private float flown;
		private float boost;

		Space() {
			super("space", "Deep space", 0x7C6BFF, 0xE05A9E, 0x6FC7FF, 0xFFC48A);
		}

		@Override
		public void frame(Frame frame) {
			float dt = frame.delta();
			if (!frame.clicks().isEmpty()) {
				boost = 1;
			}
			boost *= (float) Math.exp(-dt * 1.3);
			float step = dt * speed.floatValue() * (1 + boost * 7);
			flown = (flown + step * 0.018f) % 7000;
			for (int i = 0; i < planets.length; i++) {
				float[] p = planets[i];
				p[0] += step * 0.0085f;
				if (p[0] >= 1) {
					p[0] = 0;
					p[1] = between(0.25f, 0.75f) * (random.nextBoolean() ? 1 : -1);
					p[2] = between(-0.4f, 0.4f);
					p[3] = random.nextFloat();
				}
				float near = 0.12f / (1.06f - p[0]);
				float x = frame.aspect() / 2 + p[1] * near * frame.aspect() * 0.95f;
				float y = 0.5f + p[2] * near * 1.6f;
				frame.data(i, x, y, 0.105f * near, p[3]);
			}
			frame.options(flown, boost, on(colour), 0);
		}
	}

	static final class Music extends Scene {
		private final BooleanSetting rainbow = add(new BooleanSetting("rainbow", "Rainbow", false).description("Off: shades of your colour"));
		private final SliderSetting strength = percent("strength", "Movement", 1, 0.3, 2);
		private final float[] level = new float[32];
		private float ownTime;

		Music() {
			super("music", "Music waves", 0x6F8CFF, 0xFF6FC0, 0x5FE0D8, 0xB08CFF);
			rainbow.description("Off: shades of your colour. The waves follow what your PC plays with the Music addon (Windows); without it they sway on their own");
		}

		@Override
		public void frame(Frame frame) {
			float dt = frame.delta();
			float[] heard = frame.music();
			float t = frame.time();
			for (int i = 0; i < 32; i++) {
				float want;
				if (heard != null) {
					want = heard[i];
				} else {
					want = 0.2f + 0.16f * (float) (Math.sin(t * 0.9 + i * 0.45) + 0.7 * Math.sin(t * 1.4 - i * 0.8));
				}
				want = Math.clamp(want * strength.floatValue(), 0, 1);
				// Up quickly, down slowly.
				float rate = frame.reduceMotion() ? 1 : Math.min(1, dt * (want > level[i] ? 16 : 5));
				level[i] += (want - level[i]) * rate;
			}
			float bass = 0;
			float middle = 0;
			float treble = 0;
			for (int i = 0; i < 32; i++) {
				if (i < 6) {
					bass += level[i] / 6;
				} else if (i < 18) {
					middle += level[i] / 12;
				} else {
					treble += level[i] / 14;
				}
			}
			ownTime += dt * (0.55f + bass * 0.9f);
			for (int i = 0; i < 8; i++) {
				frame.data(i, level[i * 4], level[i * 4 + 1], level[i * 4 + 2], level[i * 4 + 3]);
			}
			frame.data(8, bass, middle, treble, frame.reduceMotion() ? 3 : ownTime);
			frame.options(on(rainbow), 0, 0, 0);
		}
	}

	enum Season implements EnumSetting.Labeled {
		TODAY("Today's"), SPRING("Spring"), SUMMER("Summer"), AUTUMN("Autumn"), WINTER("Winter");

		private final String label;

		Season(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	static final class Seasons extends Scene {
		private final EnumSetting<Season> season = add(new EnumSetting<>("season", "Season", Season.TODAY)
			.<EnumSetting<Season>>description("Today's follows the date (northern half of the world)"));
		private final SliderSetting air = percent("air", "Petals, leaves and snow", 1, 0, 2);

		Seasons() {
			super("seasons", "Seasons", 0xF0A6BE, 0x7FBF6A, 0xE8964A, 0xA9C6DE);
		}

		@Override
		public void frame(Frame frame) {
			int now = season.get() == Season.TODAY ? (LocalDate.now().getMonthValue() + 9) % 12 / 3 : season.get().ordinal() - 1;
			frame.options(now, air.floatValue(), 0, 0);
		}
	}
}
