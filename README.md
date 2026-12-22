# Didi Client

A client-side Fabric mod for Minecraft 26.3: a mod menu, a movable HUD and a custom title screen.

- **Right Shift** opens the menu. Click a card to toggle it, and `+` (or right click) for its settings.
- **Move HUD** in the menu lets you drag HUD elements around.
- Clicks shoot out little buddies, and the mouse pointer is one too. Both can be switched off under Theme.
- Settings are saved in `config/didiclient.json`.

Needs Java 25, Fabric Loader and Fabric API.

```bash
./gradlew build              # the jar goes to build/libs
./gradlew runClient          # play with the mod
./gradlew runClientGameTest  # click through every screen and take screenshots
```

To add a feature, add it to `Modules.ALL` in `src/client/java/dev/didiclient/client/module/Modules.java`.
