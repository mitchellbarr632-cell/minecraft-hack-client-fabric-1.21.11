# Personal Client (Fabric, Minecraft 1.21.11)

A utility client for your own worlds and servers where you have permission.

## Build without installing anything
1. Create a new empty GitHub repository and upload everything in this folder (keep the `.github` folder).
2. Open the **Actions** tab. The `build` workflow runs on every push (or press **Run workflow**).
3. When it finishes, open the run and download the **personalclient-jar** artifact. Unzip it.
4. Put `personalclient-1.0.0.jar` (not the `-sources` one) in `.minecraft/mods` next to **Fabric API 0.141.6+1.21.11**, with Fabric Loader 0.18.2 or newer on your profile.

If the build fails, open the failed run, copy the red error lines and send them to me. This code has not been compiled yet, so expect a few small fixes.

## Using it
- **P** opens the menu. Click a module to expand its settings, the switch toggles it.
- Click the key box next to a module, press any key to bind it. Backspace or right-click clears it. Esc cancels.
- Search box at the top finds modules by name.
- Settings are saved to `config/personalclient.json` when the menu closes and when the game exits.

## Commands (client-side only)
- `/sus` or `/sus list` shows flagged chunks, `/sus clear` rescans.
- `/waypoint add <name>`, `/waypoint remove <name>`, `/waypoint list`.

## Notes
- X-Ray hooks vanilla's chunk mesher, so it will not work together with Sodium or similar renderers.
- Freecam keeps your body still by releasing the movement keys each tick; on a server your character stands where you left it.
- The Sus Chunk Detector can only see chunks your client has loaded, so it never reaches beyond your render distance.
