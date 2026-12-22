package dev.didiclient.client.module;

import java.util.List;

/** One adjustable value shown when a module's card is opened in the menu. */
public sealed interface Setting {
	String name();

	final class Toggle implements Setting {
		private final String name;
		public boolean value;

		public Toggle(String name, boolean value) {
			this.name = name;
			this.value = value;
		}

		@Override
		public String name() {
			return this.name;
		}
	}

	/** One pick out of a short list. */
	final class Choice implements Setting {
		private final String name;
		public final List<String> options;
		private volatile int index;

		public Choice(String name, String... options) {
			this.name = name;
			this.options = List.of(options);
		}

		@Override
		public String name() {
			return this.name;
		}

		public String get() {
			return this.options.get(this.index);
		}

		/** Ignores names that are not in the list, such as from another version's config. */
		public void set(String option) {
			int found = this.options.indexOf(option);
			if (found >= 0) this.index = found;
		}

		public void step(int by) {
			this.index = Math.floorMod(this.index + by, this.options.size());
		}
	}

	final class Slider implements Setting {
		private final String name;
		public final int min;
		public final int max;
		public final int step;
		private int value;

		public Slider(String name, int value, int min, int max, int step) {
			this.name = name;
			this.min = min;
			this.max = max;
			this.step = step;
			this.value = value;
		}

		@Override
		public String name() {
			return this.name;
		}

		public int get() {
			return this.value;
		}

		public void set(int value) {
			int stepped = this.min + Math.round((value - this.min) / (float) this.step) * this.step;
			this.value = Math.clamp(stepped, this.min, this.max);
		}

		public float fraction() {
			return (this.value - this.min) / (float) (this.max - this.min);
		}

		public void setFraction(double fraction) {
			this.set((int) Math.round(this.min + Math.clamp(fraction, 0, 1) * (this.max - this.min)));
		}
	}
}
