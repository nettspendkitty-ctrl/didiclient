# Didi Client

A client-side Fabric mod for Minecraft 26.3: a mod menu, a movable HUD buddy and a custom title screen.

- Type `/didi` in chat (or press **Right Shift**) to open the menu. Click a card to toggle it, and `+` (or right click) for its settings.
- **Move buddy** in the menu lets you drag the HUD buddy around.
- Clicks shoot out little buddies, and the mouse pointer is one too. Both can be switched off under Buddy.
- Minecraft's own menus wear the same theme. Theme > Themed menus switches that off.
- Menus size themselves to the window. Theme > Auto scale has the size slider; switch it off to follow Minecraft's GUI Scale.
- Every screen uses the font from your texture pack, if it has one. High resolution fonts are smoothed, and wide ones shrink to fit.
- Inventories, chests and every other container wear the theme too, and so do the hotbar, hearts, food, armor and XP bar. Each has a switch under In game.
- Buddy > Buddy cursor has the cursor size.
- Theme > Cream mode makes all of it light: menus, inventories and the HUD. Light text turns dark wherever the background is cream.
- Settings are saved in `config/didiclient.json`.

Needs Java 25, Fabric Loader and Fabric API.

```bash
./gradlew build              # the jar goes to build/libs
./gradlew runClient          # play with the mod
./gradlew runClientGameTest  # click through every screen and take screenshots
```

To measure what the mod costs, replace the `fabric-client-gametest` list in `src/gametest/resources/fabric.mod.json` with `dev.didiclient.test.BenchTest` and run `runClientGameTest`. Look for the `BENCH` lines. Art that does not change every frame belongs in `gui/Art.java`, which paints it once.

To add a feature, add it to `Modules.ALL` in `src/client/java/dev/didiclient/client/module/Modules.java`.

The font used by the tests (Poppins) is under the SIL Open Font License, in `src/gametest/resources/resourcepacks/hd_ttf`. It is not in the mod's jar.
