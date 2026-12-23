# Didi Client

A client-side Fabric mod for Minecraft 26.3: a mod menu, a movable HUD buddy and a custom title screen.

- Type `/didi` in chat (or press **Right Shift**) to open the menu. Click a card to toggle it, and `+` (or right click) for its settings.
- The first page is a dashboard for Hypixel SkyBlock: coins and skill XP per hour, your purse, a graph and the time to the next level. It reads the sidebar and the action bar. The clock stops after two minutes without income, and money you take out of the bank does not count.
- **SkyBlock** has panels for your pickaxe ability, powder, mining and pet, boxes with timers on treasure chests you uncovered, outlines on the same ore next to the one you mine, and cards for the pet and loadout menus. One click or number key is one normal click on the menu.
- **Looks** changes the size of the crosshair, how you hold and swing things, and gives you cat parts that only you can see. All of it is off at first and only changes what you see.
- **Move HUD** (the arrows icon at the bottom left) lets you drag the panels and the buddy around.
- Clicks shoot out little buddies, and the mouse pointer is one too. Both can be switched off under Buddy.
- Minecraft's own menus wear the same theme. Theme > Themed menus switches that off.
- Theme > Sizes sets the size of the main menu and the mod menu, from 1 to 4 like Minecraft's GUI Scale. Auto suits the window. Sizes that would not fit the window are not offered.
- Theme > Color theme recolours everything: pick one of seven themes, or mix your own with Custom.
- **Dropdown menu** (the panels icon at the bottom left) shows it as panels instead: drag them by the top, click the top to fold them, right click for settings. **Normal menu** goes back.
- Every screen uses the font from your texture pack, if it has one. High resolution fonts are smoothed, and wide ones shrink to fit.
- Inventories, chests and every other container wear the theme too, and so do the hotbar, hearts, food, armor and XP bar. Each has a switch under In game.
- Buddy > Buddy cursor has the cursor size, and Buddy > Click buddies has how many come out of a click and how big they are.
- Theme > Cream mode makes all of it light: menus, inventories and the HUD. Light text turns dark wherever the background is cream.
- Theme > Animated text sends a wave through the letters in the main menu and the mod menu. It rests while Theme > Animations is off.
- Settings are saved in `config/didiclient.json`.

Needs Java 25, Fabric Loader and Fabric API.

```bash
./gradlew build              # the jar goes to build/libs
./gradlew runClient          # play with the mod
./gradlew runClientGameTest  # click through every screen and take screenshots
```

To measure what the mod costs, replace the `fabric-client-gametest` list in `src/gametest/resources/fabric.mod.json` with `dev.didiclient.test.BenchTest` and run `runClientGameTest`. Look for the `BENCH` lines. Art that does not change every frame belongs in `gui/Art.java`, which paints it once.

Colours in the code are the ones of the Claude theme. Pass them through `Theme.tone` or `Theme.pick` so they follow the theme that was picked.

To add a feature, add it to `Modules.ALL` in `src/client/java/dev/didiclient/client/module/Modules.java`.

The font used by the tests (Poppins) is under the SIL Open Font License, in `src/gametest/resources/resourcepacks/hd_ttf`. It is not in the mod's jar.
