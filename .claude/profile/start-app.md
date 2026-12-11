# Profile of /wh:start-app

## Services
— (no service: the game client runs the integrated server) [session]

## Client
Open: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew runClient` — a Minecraft 26.4 window through WSLg [session]
Ready when the log prints `Loading Minecraft 26.4 with Fabric Loader` and then the mod's line in the `Loading <n> mods:` list [session]
Stop: close the window, or `kill <pid>` of the Gradle process the session started [session]
Windowless alternative: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew build -q` (compiles and packages only) [ci: build.yml]

## Alternative
—

## State
`run/` (git-ignored): worlds in `run/saves/`, options, logs in `run/logs/latest.log`; nothing deletes it [.gitignore]

## Dev credentials
Offline development account; Realms and online services answer 401, expected [session]

## Signals
`Failed to create backend Vulkan` → WSL2 has no Vulkan device → none, it falls back to OpenGL on `llvmpipe` (slow in a world) [session]
`Failed to load library flite` → narrator library missing → none [session]
`java: command not found` → `JAVA_HOME` prefix missing → `_common § Toolchain` [session]
`runServer` stops at the EULA → the EULA file under `run/` not accepted → the owner's decision [session]
