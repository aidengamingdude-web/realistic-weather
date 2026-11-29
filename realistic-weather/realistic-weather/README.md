# Realistic Weather (Fabric, Minecraft 1.21)

Build: install JDK 21, then in this folder run `gradle wrapper` once (or copy the wrapper from the
Fabric example mod), then `./gradlew build`. The jar lands in `build/libs/`.
Drop it in `mods/` with Fabric Loader 0.16+ and Fabric API for 1.21.

Features
- Wind: slowly shifting direction and strength (`/wind` shows it). Airborne players get pushed in storms.
- Wind-blown rain droplets and ground mist (client-side particles).
- Cold rain: exposed players in cold biomes slowly chill (frost overlay and slowdown, no damage).
- Thunderstorms add extra lightning strikes near players.
- Rain speeds up crop growth on rained-on crops.

Tuning constants are at the top of RealisticWeather.java.
