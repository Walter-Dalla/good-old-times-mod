# Profile of /wh:implementation

## Commands
build: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew build -q` [ci: build.yml]
suite: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew test -q` [build.gradle]
typecheck: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew compileJava compileClientJava -q` [build.gradle]
service: —
health: —

## Build
The `build` key of § Commands; it also runs `test` [ci: build.yml]
First build in a new worktree downloads and prepares Minecraft into the worktree's `.gradle/` (about a minute) [session]

## Tests
Area: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew test --tests "<filter>" -q` [gradle: test task]
Suite: the `suite` key of § Commands. No test exists yet (`test NO-SOURCE`): the first task that adds logic adds the JUnit setup with it [session]

## Checks
The `typecheck` key — per item [build.gradle]
The `build` key — end of lane and final QA [ci: build.yml]
`scripts/mc-api.sh show <Class>` — before using any Minecraft or Fabric API not already used in `src/` [CLAUDE.md]

## Disposable service
—

## Contract
Registry ids (`<modid>:<path>` of blocks, items, block entities, menus, recipe types), saved block-entity and component data, recipe JSON formats and `src/main/resources/fabric.mod.json`: changing one breaks existing worlds [owner]
No contract fixture yet: `—`

## Union files
`src/main/resources/assets/*/lang/*.json` `src/main/resources/fabric.mod.json` [owner]

## Protected files
`CLAUDE.md`, `.claude/`, `docs/fabric-delta/`, `docs/design/`, `docs/modpack/README.md`, `docs/GLOSSARIO.md`, `gradle.properties`, `scripts/` [owner]

## Enricher reading
Always: `CLAUDE.md`, `docs/fabric-delta/README.md`, `docs/design/energia.md` [CLAUDE.md]
Task touches an API area: the version file of that area in `docs/fabric-delta/`, then `scripts/mc-api.sh` [CLAUDE.md]
Task recreates original behaviour: the mod's folder in `.reference/ftb-retro/decompiled-named/`, read as spec; the plan states behaviour in its own words, never pasted code [docs/modpack/README.md]
Rendering in the world: `.reference/primers/26.4.md` first [docs/fabric-delta/26.4.md]

## Visual or e2e QA
— (`./gradlew runClient` opens a window through WSLg on software rendering; manual, the owner's) [session]

## Closing docs
API difference found: `docs/fabric-delta/` in the same commit as the fix [CLAUDE.md]
Design decision or open point: `docs/design/` [docs]
Behaviour spec of an original mod: `docs/modpack/` [docs/modpack/README.md]
Glossary: `docs/GLOSSARIO.md` [docs]
Feature map: — (created with the first feature, `/wh:adopt sources`)
Changelog: —

## Report
`docs/reports/<date>-<slug>.md` [default]

## Models
—

## Worktree commands
—
