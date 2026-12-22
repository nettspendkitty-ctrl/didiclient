package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import net.minecraft.util.Util;

/** A number that glides to its target at the same speed whatever the frame rate. */
public final class Anim {
	private float value;
	private long last;

	public Anim(float value) {
		this.value = value;
	}

	/** Moves towards the target and returns the new value. Higher speeds arrive sooner. */
	public float to(float target, float speed) {
		long now = Util.getMillis();
		float seconds = Math.min(0.1f, (now - this.last) / 1000f);
		this.last = now;
		this.value += (target - this.value) * (1 - (float) Math.exp(-seconds * speed));

		if (!Modules.ANIMATIONS.enabled() || Math.abs(target - this.value) < 0.005f) this.value = target;
		return this.value;
	}

	public float to(boolean on, float speed) {
		return this.to(on ? 1 : 0, speed);
	}

	public float get() {
		return this.value;
	}

	/** Progress from 0 to 1 of something that began at {@code start} and waits {@code delay} ms first. */
	public static float progress(long start, int delay, int duration) {
		if (!Modules.ANIMATIONS.enabled()) return 1;
		return Math.clamp((Util.getMillis() - start - delay) / (float) duration, 0f, 1f);
	}

	public static float easeOut(float t) {
		float left = 1 - t;
		return 1 - left * left * left;
	}

	/** Goes a little past the end and settles back. */
	public static float overshoot(float t) {
		float left = t - 1;
		return 1 + 2.70158f * left * left * left + 1.70158f * left * left;
	}

	public static float bounce(float t) {
		if (t < 1 / 2.75f) return 7.5625f * t * t;
		if (t < 2 / 2.75f) return 7.5625f * (t -= 1.5f / 2.75f) * t + 0.75f;
		if (t < 2.5f / 2.75f) return 7.5625f * (t -= 2.25f / 2.75f) * t + 0.9375f;
		return 7.5625f * (t -= 2.625f / 2.75f) * t + 0.984375f;
	}
}
