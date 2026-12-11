package dev.mordo.kairo.addons.liquidglass;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * The wobble of held glass: each control that is (or was just) held has a small spring for its stretch, its shift and
 * its lean. While held, the spring pulls towards the shape the drag asks for; when let go, back to rest, overshooting a
 * little so it settles like a drop. Only drawing: nothing here touches where a control can be clicked.
 */
final class Jelly {
	/** How stiff the spring is, and how quickly it calms down (low enough for a visible wobble). */
	private static final float STIFFNESS = 240;
	private static final float DAMPING = 11;

	/** One control's spring: stretch x/y, shift x/y and lean, each with its speed. */
	static final class State {
		final float[] value = {1, 1, 0, 0, 0};
		final float[] speed = new float[5];
		long last;

		float sx() {
			return value[0];
		}

		float sy() {
			return value[1];
		}

		float ox() {
			return value[2];
		}

		float oy() {
			return value[3];
		}

		float lean() {
			return value[4];
		}
	}

	private static final float[] REST = {1, 1, 0, 0, 0};

	private final Map<Long, State> states = new HashMap<>();
	private long lastSweep;

	/**
	 * Moves control {@code key}'s spring one frame towards {@code target} (or rest when null). Returns its state, or null
	 * when it is at rest and not held (draw it unchanged).
	 */
	State step(long key, float[] target, long now) {
		State s = states.get(key);
		if (s == null) {
			if (target == null) {
				return null;
			}
			s = new State();
			s.last = now;
			states.put(key, s);
		}
		float dt = Math.clamp((now - s.last) / 1e9f, 0f, 1 / 30f);
		s.last = now;
		float[] goal = target == null ? REST : target;
		boolean still = target == null;
		for (int i = 0; i < 5; i++) {
			float force = (goal[i] - s.value[i]) * STIFFNESS - s.speed[i] * DAMPING;
			s.speed[i] += force * dt;
			s.value[i] += s.speed[i] * dt;
			if (Math.abs(goal[i] - s.value[i]) > 0.002f || Math.abs(s.speed[i]) > 0.01f) {
				still = false;
			}
		}
		if (still) {
			states.remove(key);
			return null;
		}
		sweep(now);
		return s;
	}

	/** Forgets controls not drawn for a while (closed pages). */
	private void sweep(long now) {
		if (now - lastSweep < 1_000_000_000L) {
			return;
		}
		lastSweep = now;
		for (Iterator<State> it = states.values().iterator(); it.hasNext(); ) {
			if (now - it.next().last > 1_000_000_000L) {
				it.remove();
			}
		}
	}

	/** A key for a control: where it sits (coarsely in x, so a hover or press shift keeps the same key) and its size. */
	static long key(float x, float y, float w, float h, float poseX, float poseY) {
		long k = Math.round(x / 24);
		k = k * 31 + Math.round(y);
		k = k * 31 + Math.round(w);
		k = k * 31 + Math.round(h);
		k = k * 31 + Math.round(poseX);
		return k * 31 + Math.round(poseY);
	}
}
