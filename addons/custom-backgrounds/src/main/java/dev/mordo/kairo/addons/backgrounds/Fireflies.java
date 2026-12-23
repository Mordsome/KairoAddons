package dev.mordo.kairo.addons.backgrounds;

import dev.mordo.kairo.api.Backdrop;

import java.util.Random;

/** Up to 40 fireflies: they drift, gather round the mouse and scatter from a click. */
final class Fireflies {
	static final int MOST = 40;
	private static final float MARGIN = 0.05f;

	private final float[] x = new float[MOST];
	private final float[] y = new float[MOST];
	private final float[] vx = new float[MOST];
	private final float[] vy = new float[MOST];
	private final float[] phase = new float[MOST];
	private final float[] size = new float[MOST];
	private boolean placed;

	void frame(Backdrop.Frame frame, int many) {
		if (!placed) {
			placed = true;
			Random random = new Random(7);
			for (int i = 0; i < MOST; i++) {
				x[i] = random.nextFloat() * frame.aspect();
				y[i] = 0.4f + random.nextFloat() * 0.55f;
				phase[i] = random.nextFloat() * 100;
				size[i] = 0.7f + random.nextFloat() * 0.9f;
			}
		}
		float dt = frame.delta();
		float t = frame.time();
		for (int i = 0; i < Math.min(many, MOST); i++) {
			float p = phase[i];
			vx[i] += (float) (Math.sin(t * 0.7 + p) + Math.sin(t * 1.9 + p * 2.3) * 0.6) * 0.09f * dt;
			vy[i] += (float) (Math.cos(t * 0.8 + p * 1.7) + Math.sin(t * 2.3 + p) * 0.5) * 0.07f * dt;
			if (dt > 0) {
				float dx = frame.mouseX() - x[i];
				float dy = frame.mouseY() - y[i];
				float d = (float) Math.hypot(dx, dy) + 0.001f;
				if (d < 0.42f) {
					// Towards the mouse, then round it, never onto it.
					float pull = d > 0.09f ? 0.2f : -0.35f;
					vx[i] += (dx / d * pull - dy / d * 0.09f) * dt;
					vy[i] += (dy / d * pull + dx / d * 0.09f) * dt;
				}
				for (float[] click : frame.clicks()) {
					float cx = x[i] - click[0];
					float cy = y[i] - click[1];
					float c = (float) Math.hypot(cx, cy) + 0.02f;
					float push = 0.9f * (float) Math.exp(-c * c * 9);
					vx[i] += cx / c * push;
					vy[i] += cy / c * push;
				}
			}
			float drag = (float) Math.exp(-dt * 1.5);
			vx[i] *= drag;
			vy[i] *= drag;
			// Back in from the edges, and gently out of the sky.
			vy[i] += (y[i] < 0.28f ? 0.12f : y[i] > 0.96f ? -0.2f : 0) * dt;
			vx[i] += (x[i] < MARGIN ? 0.2f : x[i] > frame.aspect() - MARGIN ? -0.2f : 0) * dt;
			x[i] += vx[i] * dt;
			y[i] += vy[i] * dt;
			float blink = (float) Math.sin(t * (0.9 + (p % 1) * 0.8) + p);
			frame.data(i, x[i], y[i], 0.12f + 0.88f * Math.max(0, blink * 0.75f + 0.3f), size[i]);
		}
	}
}
