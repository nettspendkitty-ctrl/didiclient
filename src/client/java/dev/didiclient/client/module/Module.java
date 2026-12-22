package dev.didiclient.client.module;

import com.google.gson.JsonObject;
import java.util.List;

/** Something that can be switched on and off in the menu. */
public class Module {
	public final String id;
	public final String name;
	public final String description;
	public final Category category;
	public final List<Setting> settings;
	private boolean enabled;

	public Module(String id, String name, String description, Category category, boolean enabled, Setting... settings) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
		this.enabled = enabled;
		this.settings = List.of(settings);
	}

	public boolean enabled() {
		return this.enabled;
	}

	public void toggle() {
		this.enabled = !this.enabled;
	}

	public void write(JsonObject json) {
		json.addProperty("enabled", this.enabled);

		for (Setting setting : this.settings) {
			switch (setting) {
				case Setting.Toggle toggle -> json.addProperty(toggle.name(), toggle.value);
				case Setting.Choice choice -> json.addProperty(choice.name(), choice.get());
				case Setting.Slider slider -> json.addProperty(slider.name(), slider.get());
			}
		}
	}

	public void read(JsonObject json) {
		if (json.has("enabled")) this.enabled = json.get("enabled").getAsBoolean();

		for (Setting setting : this.settings) {
			if (!json.has(setting.name())) continue;

			switch (setting) {
				case Setting.Toggle toggle -> toggle.value = json.get(toggle.name()).getAsBoolean();
				case Setting.Choice choice -> choice.set(json.get(choice.name()).getAsString());
				case Setting.Slider slider -> slider.set(json.get(slider.name()).getAsInt());
			}
		}
	}
}
