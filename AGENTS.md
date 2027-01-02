# BetterModel Agent Guide

This guide applies repository-wide unless a more specific `AGENTS.md` applies.
Use the [README](README.md) for supported features and the [developer guide](docs/api/README.md) for caller-facing contracts.

BetterModel imports Blockbench assets, generates resource packs without requiring core shaders, and renders models with packet-based `item_display` entities.
Keep model preparation in the import and reload path. Avoid repeating it per tick or per viewer.
Preserve animation, Molang, IK, skin, armor and entity synchronization behavior when changing shared rendering code.

## Shared conventions

- Apply [code formatting](.agents/skills/code-formatting/SKILL.md) together with [Java style](.agents/skills/java-code-style/SKILL.md) or [Kotlin style](.agents/skills/kotlin-code-style/SKILL.md) when writing, reviewing or modifying code. Use Kotlin style for Gradle Kotlin DSL.
- Use the configured Java 25 toolchain and the `kr.toxicity.model` package root with existing module suffixes. Keep production sources under `api/` Java-only, including its subprojects. Prefer Kotlin elsewhere. Retain Java for interop such as loaders, mixins and accessors. New language stacks and code generators require an explicit request.
- Preserve public signatures, semantics, serialized data, configuration keys and command contracts. Prefer deprecation with a transition period. Document impact, migration and versioning intent for breaking changes.
- For cross-platform changes, define any required contract in the narrowest applicable API, implement shared behavior in core and bind each affected runtime. Keep platform-specific fixes local.

## Build projects

### Root `:` and `buildSrc/`

- [settings.gradle.kts](settings.gradle.kts) defines membership and renames selected projects. Use the Gradle paths below for tasks. `:platform` and `:nms` group their children. Put implementation in the children.
- The [root build](build.gradle.kts) coordinates documentation and the Paper test server. `buildSrc/` is a separate build for convention plugins. Reuse standard, publish, Bukkit, plugin and paperweight conventions before adding project-local build logic.
- Manage dependencies in [the version catalog](gradle/libs.versions.toml). Check [gradle.properties](gradle.properties) for project and Minecraft versions and [Extensions.kt](buildSrc/src/main/kotlin/Extensions.kt) for the toolchain and supported versions. Keep compile visibility, runtime provisioning and jar contents consistent.

## API projects

### `api/` · `:bettermodel-api`

- Owns the `BetterModel` facade, `BetterModelPlatform`, manager interfaces, platform abstractions and the `NMS` contract. Keep Bukkit, loader and version-specific implementation types out of generic signatures. Treat `@ApiStatus.Internal` on packages, enclosing types and members as an engine boundary.
- Keep shared parsing, blueprints, animation logic, renderer factories, render pipelines and trackers here. Use `ModelAsset.of` for assets. Let renderer factories manage tracker registration. For an entity, `create` replaces a tracker and `getOrCreate` may reuse one. Only close a tracker you own.
- Follow existing Java idioms. Prefer records for value groups, `of` factories for direct construction and builders for optional settings. Preserve paired lookups such as `model` returning `Optional` and nullable `modelOrNull`. Preserve live views versus snapshots.
- Apply JetBrains `@NotNull` and `@Nullable` to applicable Java declarations, including internal methods and record components. Leave generic arguments unannotated at every depth. BetterModel treats them as non-null.
- Write English public Javadoc with usage examples. Preserve existing `@since` values and use `project_version` in `gradle.properties` for new API introductions. Use established terms such as Molang, `item_display` and packet-based rendering.
- Define unchecked domain exceptions here and reuse them in implementations. Adding a checked exception to public API requires an explicit request.

### `api/bukkit-api/` · `:bettermodel-api:bettermodel-bukkit-api`

Extends the shared API with `BetterModelBukkit`, `BukkitAdapter.adapt`, Bukkit wrappers, scheduler and event bridge contracts.
Keep Bukkit conversions here. Leave plugin lifecycle, optional integrations and version selection to Bukkit core.

### `api/mod-api/` · `:bettermodel-api:bettermodel-mod-api`

Extends the shared API with `BetterModelMod`, `ModAdapter.adapt`, Minecraft wrappers and `ModModelScheduler`.
Use the configured NeoForm types for native Minecraft interop. Keep Fabric lifecycle callbacks and mixins in the Fabric distribution.

## Runtime projects

### `core/` · `:bettermodel-core`

- Implements shared managers, evaluator, event bus, configuration, commands, scripts, profiles, skins and resource pack I/O against the generic API. Keep server-specific registrations in runtime adapters.
- Follow `ModelManagerImpl` for import changes. It discovers assets, fires `ModelAssetsEvent`, selects importers by extension and builds renderers from blueprints. Preserve separate model and player limb lookups. Contribute pack entries through `PackZipper`.
- Follow `GlobalManager.start`, `reload(pipeline, zipper)` and `end`. Platform entry points drive these calls. Preserve manager order, reload exclusion, start/end callbacks and scoped cleanup with `ReloadPipeline.use`. Register new shared managers in both runtimes.
- Keep defaults in `core/src/main/resources/config.yml` aligned with `PluginConfiguration`, the config implementation and API accessors. Preserve user values through the existing Gaml update policy and `config-version`.
- Keep shared Ordel behavior in `CommandBuilder.kt` and localized Lexel messages in `lang.yml`. Preserve placeholders, locale fallback and language reload. Bind native arguments and permissions in the appropriate adapter.
- Reuse Kotlin manager objects, narrow extension functions and Java interface overrides. Preserve nullable results and resource lifetimes across the Java boundary.

### `core/bukkit-core/` · `:bettermodel-core:bettermodel-bukkit-core`

- `BetterModelPlugin` owns shared plugin lifecycle, reload and command registration lifetime. `BetterModelProperties` selects NMS, scheduler and managers. Keep shared player/entity handling, Bukkit events, `bukkitCommands()` and optional integrations here.
- Preserve Folia selection of `PaperScheduler` and the normal `BukkitScheduler` path. Guard optional hooks in `CompatibilityManager` before touching optional classes.
- Keep the Libby library list and relocations in sync with plugin conventions. Ordel and Lexel load at runtime. Check both Bukkit distributions for missing or duplicate classes.

### `purpur/` · `:purpur`

Bukkit core shades this optional integration and starts `PurpurHook` only on Purpur.
Keep Purpur API access here. Preserve the config-controlled AFK viewer filter on both entity and dummy trackers.

### `nms/*` · Bukkit version adapters

Each child implements the shared `NMS` contract against its paperweight development bundle.
Keep packet bundling, display metadata, hitboxes and native wrappers equivalent across versions unless Minecraft requires a difference.
Use the dispatch in `BetterModelProperties` as the runtime reference.

| Gradle project | Minecraft versions |
| --- | --- |
| `:nms:v1_21_R3` | 1.21.4 |
| `:nms:v1_21_R4` | 1.21.5 |
| `:nms:v1_21_R5` | 1.21.6–1.21.8 |
| `:nms:v1_21_R6` | 1.21.9–1.21.10 |
| `:nms:v1_21_R7` | 1.21.11 |
| `:nms:v26_R1` | 26.1–26.1.2 |
| `:nms:v26_R2` | 26.2 |
| `:nms:v26_R4` | 26.3, 26.4, 26.4.1 |

For a version change, check `MinecraftVersion`, Gradle settings, supported versions, adapter build, dispatch and both plugin packaging lists.
The fallback to `Latest` warns about untested versions. It does not establish support.
Check Fabric's independent `BetterModelNMSImpl` when changing the shared interface.

## Distributions and consumers

### `platform/paper/` · `:platform:bettermodel-paper`

`BetterModelPaper` binds `OrdelPaper` to shared Bukkit commands. `BetterModelLoader` reads the generated `paper-library` resource.
Keep loader metadata and generated dependencies aligned. Shade the standard NMS artifacts.

### `platform/spigot/` · `:platform:bettermodel-spigot`

`BetterModelSpigot` binds `OrdelBukkit` using the Adventure platform and disables itself on Paper.
Keep Spigot metadata and dependency loading compatible with that runtime. Shade `reobf` artifacts for 1.21.x and standard artifacts for 26.x.

### `platform/fabric/` · `:platform:bettermodel-fabric`

`BetterModelFabricImpl` binds the mod API and shared core to Fabric lifecycle events, commands, scheduler and native Minecraft code.
Keep mixins and accessors aligned with `bettermodel.mixins.json`. Preserve the Polymer pack integration and initial reload behavior.
Check Loom `include` entries against generated mod metadata. Use `src/testmod` for Fabric integration examples.

### `test-plugin/` · `:test-plugin`

This Java consumer compiles against the generic and Bukkit APIs with `compileOnly` and depends on BetterModel at runtime.
Exercise public integration patterns here. Keep engine internals out of examples. The root `runServer` task loads it with the Paper distribution.

## Event and scheduling contracts

- Follow [events and scheduling](docs/api/events.md). Subscribe to the exact event class with an active owner. Handlers run in the caller's context. Cancel synchronously and unregister outside dispatch.
- Use the owning entity or region scheduler for server access. Keep background work thread-safe. Tracker queues can pause without viewers, so keep cleanup independent of those queues.

## Verification by change

Use the Gradle Wrapper (`./gradlew` or `.\gradlew` on Windows). Run the smallest relevant checks first.

- For shared logic, run `:bettermodel-api:test` or `:bettermodel-core:test`. Cover changed behavior through the normal entry point. Existing examples include `ModelAssetTest`, `ModelImporterRegistryTest`, `PacksTest` and `VersionsTest`.
- For API changes, run the affected project's `javadoc`, compile affected implementations and check `:test-plugin:compileJava` for Bukkit consumers. Use `:platform:bettermodel-fabric:compileKotlin` for mod consumers.
- For adapters and packaging, run affected NMS `compileKotlin` tasks, `:platform:bettermodel-paper:shadowJar`, `:platform:bettermodel-spigot:shadowJar` or `:platform:bettermodel-fabric:build`. Inspect jar contents with `jar tf` and smoke-test changed runtime behavior on the affected server.
- Use `build` for repository-wide checks and `javadocJar` for aggregate docs. Run `git diff --check`. Report build checks and runtime verification separately.

## Shared caches and local verification

Use the inherited `GRADLE_USER_HOME` or the Gradle default for all agents and builds. Keep project caches separate. Never create a Gradle home or dependency mirror per agent or retry. Wait for conflicting writers. Never clear a shared cache or stop unrelated daemons to release a lock.

Reuse `run/` for the configured server. For manual compatibility checks, use one directory per platform and version under `run/verification/`. Swap test inputs after shutdown instead of cloning servers for each comparison in `.gradle/bm-ordel/`.

Keep disposable outputs in `build/`. Save evidence under the Git-ignored `run/evidence/<case>/<trial>/` at the repository root. Before `clean`, check affected outputs and move required logs, settings and worlds outside them. Verify saved files before cleanup. Never share writable worlds between running servers.

Versioned server JARs may be hard-linked within this checkout. Treat them as immutable. Replace a changed JAR with a new file instead of writing in place. Never link writable state or files across repositories.
