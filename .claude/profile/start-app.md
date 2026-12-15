# Profile of /wh:start-app

## Services
— (no service: the game client runs the integrated server) [session]

## Client
Default: play on Windows, not in WSL (WSLg on `llvmpipe` is too slow to play) [owner]
Open: (1) `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew build -q` → `build/libs/good-old-times-1.0.0.jar`; (2) remove any older `good-old-times-*.jar` from `/mnt/c/Users/walter/curseforge/minecraft/Instances/good-old-times/mods/` and copy the new one there (check with `sha1sum` on both); (3) the owner clicks **Play** on the `good-old-times` profile in CurseForge: the session does not launch it [owner]
Profile `good-old-times`: Minecraft 26.4, Fabric Loader 0.20.1; `fabric-api-*-26.4.jar` in its mods folder is managed by CurseForge, do not touch it [session]
Ready when the owner reports the game is open; log at `/mnt/c/Users/walter/curseforge/minecraft/Instances/good-old-times/logs/latest.log` (the mod's line in `Loading <n> mods:`) [session]
Stop: the owner closes the game [owner]
Windowless alternative: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew build -q` (compiles and packages only) [ci: build.yml]

## Alternative
Inside WSL, only when asked: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew runClient` in the background — a Minecraft 26.4 window through WSLg; ready when the log prints `Loading Minecraft 26.4 with Fabric Loader` and the mod's line in `Loading <n> mods:`; stop with `kill <pid>` of the Gradle process the session started; state in `run/` (§ State) [session]

## State
`run/` (git-ignored): worlds in `run/saves/`, options, logs in `run/logs/latest.log`; nothing deletes it [.gitignore]

## Dev credentials
Offline development account; Realms and online services answer 401, expected [session]

## Signals
`Failed to create backend Vulkan` → WSL2 has no Vulkan device → none, it falls back to OpenGL on `llvmpipe` (slow in a world) [session]
`Failed to load library flite` → narrator library missing → none [session]
`java: command not found` → `JAVA_HOME` prefix missing → `_common § Toolchain` [session]
`runServer` stops at the EULA → the EULA file under `run/` not accepted → the owner's decision [session]
