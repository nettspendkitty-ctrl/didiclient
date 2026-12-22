package dev.didiclient.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import dev.didiclient.client.gui.DropdownScreen;
import dev.didiclient.client.module.Module;
import dev.didiclient.client.module.Modules;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Reads and writes every module's state to config/didiclient.json. */
public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("didiclient.json");

	private static final String PANELS = "dropdown_panels";

	private Config() {
	}

	public static void load() {
		if (!Files.exists(FILE)) return;

		try {
			JsonObject root = GSON.fromJson(Files.readString(FILE), JsonObject.class);
			if (root == null) return;

			for (Module module : Modules.ALL) {
				if (root.get(module.id) instanceof JsonObject json) module.read(json);
			}

			if (root.get(PANELS) instanceof JsonObject json) DropdownScreen.read(json);
		} catch (IOException | RuntimeException e) {
			DidiClient.LOGGER.warn("Could not read {}, using defaults", FILE, e);
		}
	}

	public static void save() {
		JsonObject root = new JsonObject();

		for (Module module : Modules.ALL) {
			JsonObject json = new JsonObject();
			module.write(json);
			root.add(module.id, json);
		}

		JsonObject panels = new JsonObject();
		DropdownScreen.write(panels);
		root.add(PANELS, panels);

		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(root));
		} catch (IOException e) {
			DidiClient.LOGGER.warn("Could not save {}", FILE, e);
		}
	}
}
