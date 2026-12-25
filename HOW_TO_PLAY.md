# Wild West mod, stage 1 (Minecraft 26.4.1, Fabric)

## Build it
1. Install Java 25 (JDK) and IntelliJ IDEA.
2. Unzip, open the folder in IntelliJ, and wait for Gradle to finish loading (the first time is slow).
3. In the Terminal tab run `gradlew.bat build` (Windows) or `./gradlew build` (Mac/Linux).
4. Your mod is `build/libs/wildwest-1.0.0.jar` (not the "sources" one).

## Install it
Use a Fabric 26.4.1 profile in CurseForge or Lunar Client. Add the jar and Fabric API.
(Lunar's Fabric add-on already includes Fabric API.)

## Play
- Craft the workbench at a crafting table: 2 iron ingots across the top, 4 planks below.
- Right-click the workbench holding:
  - gunpowder: 8 bullets (1 iron, 1 gunpowder)
  - an iron ingot: revolver (4 iron, 2 planks)
  - planks: rifle (6 iron, 3 planks)
- Right-click to shoot. An empty gun reloads on right-click; sneak + right-click reloads early.
- The bar under a gun shows the ammo left.
