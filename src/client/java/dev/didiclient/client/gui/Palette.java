package dev.didiclient.client.gui;

/**
 * Turns the colours everything was designed in (terracotta) into those of another theme. It works in OKLCH, where
 * lightness is what the eye sees, so whatever was readable in one theme is readable in all of them.
 */
public record Palette(float lightness, float chroma, float hue) {
	private static final Palette DESIGN = of(Theme.ACCENT);

	/** The theme whose main colour is this one. */
	public static Palette of(int color) {
		float[] lab = lab(color);
		return new Palette(lab[0], (float) Math.hypot(lab[1], lab[2]), (float) Math.atan2(lab[2], lab[1]));
	}

	/** Colour in degrees, the others from 0 to 100. The range leaves out what dark text could not be read on. */
	public static Palette custom(int color, int strength, int brightness) {
		return new Palette(0.58f + brightness / 100f * 0.28f, strength / 100f * 0.2f, (float) Math.toRadians(color));
	}

	public int accent() {
		return this.tone(Theme.ACCENT);
	}

	/** The same shade in this theme. Greys stay grey, and the alpha is left alone. */
	public int tone(int color) {
		if (this.equals(DESIGN)) return color;
		float[] lab = lab(color);
		float strength = (float) Math.hypot(lab[1], lab[2]) / DESIGN.chroma;
		float turned = (float) Math.atan2(lab[2], lab[1]) + this.hue - DESIGN.hue;
		float light = lab[0] + (this.lightness - DESIGN.lightness) * Math.min(1, strength);
		return color & 0xFF000000 | rgb(light, strength * this.chroma, turned);
	}

	public int[] tone(int... colors) {
		int[] toned = new int[colors.length];
		for (int i = 0; i < colors.length; i++) toned[i] = this.tone(colors[i]);
		return toned;
	}

	private static float[] lab(int color) {
		float r = linear(color >> 16 & 0xFF);
		float g = linear(color >> 8 & 0xFF);
		float b = linear(color & 0xFF);
		float l = (float) Math.cbrt(0.4122214708f * r + 0.5363325363f * g + 0.0514459929f * b);
		float m = (float) Math.cbrt(0.2119034982f * r + 0.6806995451f * g + 0.1073969566f * b);
		float s = (float) Math.cbrt(0.0883024619f * r + 0.2817188376f * g + 0.6299787005f * b);
		return new float[] {
				0.2104542553f * l + 0.7936177850f * m - 0.0040720468f * s,
				1.9779984951f * l - 2.4285922050f * m + 0.4505937099f * s,
				0.0259040371f * l + 0.7827717662f * m - 0.8086757660f * s};
	}

	private static int rgb(float light, float chroma, float hue) {
		// Screens cannot show every strong colour, so it gets weaker until this one can be shown.
		for (float c = chroma; ; c = c < 0.004f ? 0 : c * 0.95f) {
			float a = c * (float) Math.cos(hue);
			float b = c * (float) Math.sin(hue);
			float l = cube(light + 0.3963377774f * a + 0.2158037573f * b);
			float m = cube(light - 0.1055613458f * a - 0.0638541728f * b);
			float s = cube(light - 0.0894841775f * a - 1.2914855480f * b);
			float red = 4.0767416621f * l - 3.3077115913f * m + 0.2309699292f * s;
			float green = -1.2684380046f * l + 2.6097574011f * m - 0.3413193965f * s;
			float blue = -0.0041960863f * l - 0.7034186147f * m + 1.7076147010f * s;
			boolean shown = Math.min(red, Math.min(green, blue)) > -0.002f && Math.max(red, Math.max(green, blue)) < 1.002f;
			if (shown || c == 0) return channel(red) << 16 | channel(green) << 8 | channel(blue);
		}
	}

	private static float cube(float value) {
		return value * value * value;
	}

	private static float linear(int channel) {
		float value = channel / 255f;
		return value <= 0.04045f ? value / 12.92f : (float) Math.pow((value + 0.055f) / 1.055f, 2.4);
	}

	private static int channel(float linear) {
		float value = Math.clamp(linear, 0f, 1f);
		return Math.round(255 * (value <= 0.0031308f ? value * 12.92f : 1.055f * (float) Math.pow(value, 1 / 2.4) - 0.055f));
	}
}
