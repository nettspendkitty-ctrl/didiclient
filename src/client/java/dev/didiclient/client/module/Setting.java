package dev.didiclient.client.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

/** One adjustable value shown when a module is opened in the menu. */
public sealed interface Setting {
	String name();

	JsonElement save();

	void load(JsonElement json);

	/** Some settings only matter together with another one. */
	default boolean visible() {
		return true;
	}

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

		@Override
		public JsonElement save() {
			return new JsonPrimitive(this.value);
		}

		@Override
		public void load(JsonElement json) {
			this.value = json.getAsBoolean();
		}
	}

	final class Slider implements Setting {
		private final String name;
		public final int min;
		public final int max;
		public final int step;
		private int value;
		private IntSupplier limit;
		private IntFunction<String> label = String::valueOf;
		private BooleanSupplier when = () -> true;

		public Slider(String name, int value, int min, int max, int step) {
			this.name = name;
			this.min = min;
			this.max = max;
			this.step = step;
			this.value = value;
			this.limit = () -> max;
		}

		/** The highest value on offer right now. A higher one that was picked earlier is kept for later. */
		public Slider limit(IntSupplier limit) {
			this.limit = limit;
			return this;
		}

		public Slider label(IntFunction<String> label) {
			this.label = label;
			return this;
		}

		public Slider when(BooleanSupplier when) {
			this.when = when;
			return this;
		}

		@Override
		public String name() {
			return this.name;
		}

		@Override
		public boolean visible() {
			return this.when.getAsBoolean();
		}

		public int get() {
			return this.value;
		}

		public String shown() {
			return this.label.apply(Math.min(this.value, this.limit.getAsInt()));
		}

		public void set(int value) {
			int stepped = this.min + Math.round((value - this.min) / (float) this.step) * this.step;
			this.value = Math.clamp(stepped, this.min, this.max);
		}

		public float fraction() {
			return Math.min(1, (this.value - this.min) / (float) (this.limit.getAsInt() - this.min));
		}

		public void setFraction(double fraction) {
			this.set((int) Math.round(this.min + Math.clamp(fraction, 0, 1) * (this.limit.getAsInt() - this.min)));
		}

		@Override
		public JsonElement save() {
			return new JsonPrimitive(this.value);
		}

		@Override
		public void load(JsonElement json) {
			this.set(json.getAsInt());
		}
	}

	/** A row of colours to pick from. */
	final class Swatches implements Setting {
		public record Swatch(String name, IntSupplier color) {
		}

		private final String name;
		public final List<Swatch> options;
		private Swatch value;

		public Swatches(String name, Swatch... options) {
			this.name = name;
			this.options = List.of(options);
			this.value = options[0];
		}

		@Override
		public String name() {
			return this.name;
		}

		public Swatch get() {
			return this.value;
		}

		public void set(Swatch value) {
			this.value = value;
		}

		@Override
		public JsonElement save() {
			return new JsonPrimitive(this.value.name);
		}

		@Override
		public void load(JsonElement json) {
			String saved = json.getAsString();
			this.options.stream().filter(option -> option.name.equals(saved)).findFirst().ifPresent(this::set);
		}
	}
}
