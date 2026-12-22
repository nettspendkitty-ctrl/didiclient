# Didi Client

A client-side Fabric mod for Minecraft 26.3: a mod menu, a movable HUD buddy and a custom title screen.

- Type `/didi` in chat (or press **Right Shift**) to open the menu. Click a card to toggle it, and `+` (or right click) for its settings.
- **Move buddy** in the menu lets you drag the HUD buddy around.
- Clicks shoot out little buddies, and the mouse pointer is one too. Both can be switched off under Buddy.
- Minecraft's own menus wear the same theme. Theme > Themed menus switches that off.
- Menus size themselves to the window. Theme > Auto scale has the size slider; switch it off to follow Minecraft's GUI Scale.
- Settings are saved in `config/didiclient.json`.

Needs Java 25, Fabric Loader and Fabric API.

```bash
./gradlew build              # the jar goes to build/libs
./gradlew runClient          # play with the mod
./gradlew runClientGameTest  # click through every screen and take screenshots
```

To add a feature, add it to `Modules.ALL` in `src/client/java/dev/didiclient/client/module/Modules.java`.
