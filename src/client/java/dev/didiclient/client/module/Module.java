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
	/** False for modules that are only a place for settings. */
	public final boolean toggles;
	private boolean enabled;

	public Module(String id, String name, String description, Category category, boolean enabled, Setting... settings) {
		this(id, name, description, category, true, enabled, settings);
	}

	/** Just settings, with nothing to switch on or off. */
	public static Module settings(String id, String name, String description, Category category, Setting... settings) {
		return new Module(id, name, description, category, false, true, settings);
	}

	private Module(String id, String name, String description, Category category, boolean toggles, boolean enabled, Setting... settings) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
		this.toggles = toggles;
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
		if (this.toggles) json.addProperty("enabled", this.enabled);
		for (Setting setting : this.settings) json.add(setting.name(), setting.save());
	}

	public void read(JsonObject json) {
		if (this.toggles && json.has("enabled")) this.enabled = json.get("enabled").getAsBoolean();

		for (Setting setting : this.settings) {
			if (json.has(setting.name())) setting.load(json.get(setting.name()));
		}
	}
}
