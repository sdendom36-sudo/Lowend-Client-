# LowEnd Client (step 1: measurement)

Minecraft 1.21.4, Fabric, Java 21.

**Status:** the statistics code is unit tested. The mod has NOT yet been compiled against Minecraft or run in game.
This step adds no FPS optimization of its own.

## Build
Either install JDK 21 and Gradle 9.9.4 and run `gradle build`, or push this folder (as the repository root)
to GitHub and download the `lowend-client` artifact from the Actions tab.
The jar to install is `build/libs/lowend-client-0.1.0.jar` (not a `-sources` jar).

## Install
1. Install Fabric Loader for 1.21.4, using a separate game folder.
2. `python3 tools/fetch_mods.py <that folder>/mods` (downloads Fabric API and the six optimization mods).
3. Copy the LowEnd jar into the same `mods` folder.

On a 4 GB PC, start with `-Xmx1536M` in the launcher and close other programs.

## Verify step 1
- Two HUD lines appear at the top left; the FPS matches F3.
- F8 starts a benchmark; after 70 s a row appears in `lowend-benchmarks.csv` in the game folder.
- Opening a menu during a run cancels it.

## Benchmark procedure
- Same copy of one world, same spawn point, time and weather: `/gamerule doDaylightCycle false`,
  `/gamerule doWeatherCycle false`, `/time set noon`, `/weather clear`.
- Same resolution and video settings, VSync off, same Max Framerate, charger plugged in.
- Restart the game, join, wait 1 minute, press F8, follow the same path.
- 3 runs without the optimization mods (Fabric API + LowEnd only), 3 runs with them; compare medians.

Not measured yet: chunk loading speed, total process memory (the HUD shows Java heap only), CPU use.
