# Importers, animation scripts and resource packs

[API index](README.md) · [Event contexts](events.md#where-handlers-run)

Register extensions after BetterModel initializes, before the reload that will use them. If the initial load has finished, contribute assets on the next reload. These examples assume an enabled `ModelEventApplication owner`. Keep the subscription handles for teardown.

## Import a model

[ModelImporter](../../api/src/main/java/kr/toxicity/model/api/data/ModelImporter.java) is a functional interface introduced in 3.7.0. Its `load(ModelAsset)` method returns a `ModelLoadResult` with a blueprint and diagnostics. If your files already contain BBModel JSON under a different extension, register the built-in importer for that extension.

```java
var models = BetterModel.platform().manager(ModelManager.class);
models.addImporter("costume", ModelImporter.BBMODEL);
```

For a custom format, pass a `Function` that converts the asset to BBModel JSON bytes. This keeps the original model key and lets the built-in importer handle parsing and validation.

```java
static void registerDecoder(Function<ModelAsset, byte[]> decode) {
    var models = BetterModel.platform().manager(ModelManager.class);
    models.addImporter("outfit", asset -> {
        var json = decode.apply(asset);
        return ModelImporter.BBMODEL.load(ModelAsset.of(asset.name(), json));
    });
}
```

Imports can run in parallel, so the decoder must be thread-safe. Close any streams you open with `asset.supplier().get()` and include the asset name when reporting read or parse failures. Calling `asset.toResult()` on the same asset inside its importer would call that importer recursively.

The built-in importer closes its stream and distinguishes `ModelReadException`, `ModelParseException` and unsupported elements. Delegate to it where possible. The underlying `ModelBlueprint` is internal.

- Use an extension without the leading dot. Registration and lookup are case-insensitive. Re-registering a key replaces its importer. `bbmodel` and `ajmodel` initially use `ModelImporter.BBMODEL`. `models.importer("missing")` returns `null`.
- The directory scan skips files with unregistered extensions. For an asset you supply directly, `toResult()` falls back to the built-in importer if the extension is unknown. It never retries when a registered importer throws.
- Registration and asset construction defer reading the contents. `ModelAsset.of(path)` checks the file size and derives the key and extension. The byte array and stream overloads default to `bbmodel`. Return a fresh stream for each request and leave captured bytes unchanged.

## Add an in-memory asset

Given BBModel data in `byte[] bytes`, add the asset each time BetterModel collects player models. This example uses the `costume` extension registered above.

```java
var asset = ModelAsset.of("festival", "costume", bytes);
var assets = BetterModel.eventBus().subscribe(owner, ModelAssetsEvent.class, event -> {
    if (event.type() == ModelRenderer.Type.PLAYER) {
        event.addAsset(asset);
    }
});
```

Use `GENERAL` for `models/` and `PLAYER` for `players/`. The set returned by `event.assets()` is mutable during collection. Don't keep or modify it after dispatch. `addAsset` throws `IllegalArgumentException` if the set already contains that name, even under a different extension.

During import, read `ModelImportedEvent.renderer()` directly. The catalog may not contain the new renderer yet. After a successful reload, look it up with `BetterModel.limb("festival")`. See [ModelAssetTest](../../api/src/test/java/kr/toxicity/model/api/data/ModelAssetTest.java) and [ModelImporterRegistryTest](../../core/src/test/kotlin/kr/toxicity/model/manager/ModelImporterRegistryTest.kt).

## Add a timeline action

Register the builder before BetterModel parses the animations. The builder takes a nullable argument and metadata, then returns an `AnimationScript` that runs later on the tracker. To tint the weapon, put `flash:weapon{color=998877}` on the timeline. The color value is decimal.

```java
var scripts = BetterModel.platform().manager(ScriptManager.class);
scripts.addBuilder("flash", data -> {
    var part = data.args();
    var color = data.metadata().asNumber("color");
    if (part == null || color == null) return AnimationScript.EMPTY;
    var selection = BonePredicate.name(part).notSet();
    var tint = TrackerUpdateAction.tint(color.intValue());
    return AnimationScript.of(model -> model.update(tint, selection));
});
var parsed = scripts.build("flash:weapon{color=998877}");
```

Builder names must match `[a-z]+`. Registering a name again replaces its builder. The parser accepts `name` followed by an optional `:argument` and optional `{key=value;key=value}` metadata.

`build` returns null for an unknown name or invalid syntax. A registered builder can return `AnimationScript.EMPTY` for input it can't use. Treat the metadata map as unmodifiable. Numeric and boolean conversions can return null.

A script created with `AnimationScript.of(action)` runs its consumer in the playback context. With `AnimationScript.of(true, action)`, the tracker schedules the consumer through `location().task` without waiting for it to finish.

`TimeScript.afterTicks` preserves the integer interval. `afterSeconds` converts seconds to playback ticks. In this revision, scripts don't run during per-player playback or when the effective override flag is set.

| Built-in timeline text | Effect |
| --- | --- |
| `signal:impact` | Emits `AnimationSignalEvent` with the signal for players in the pipeline. |
| `texture{part=coat;texture=skin:winter;children=true}` | Selects a named variation on the coat branch. |
| `updatetexture{command=shuffle}` | Shuffles slots across the model. Use `command=init` to reset. |

The texture actions use the [3.9.0 visual API](visuals.md). See [ScriptManagerImpl](../../core/src/main/kotlin/kr/toxicity/model/manager/ScriptManagerImpl.kt) for the parser syntax.

Importer and script registrations have no unregister handle. Avoid capturing short-lived plugin instances in long-lived builders.

## Contribute pack files

During `PluginStartReloadEvent`, add files to the current reload's zipper. Have the PNG bytes ready before the event and discard your reference to the zipper afterward.

```java
var pack = BetterModel.eventBus().subscribe(owner, PluginStartReloadEvent.class, event -> {
    var namespace = event.zipper().assets().bettermodel();
    namespace.textures().resolve("festival").add("badge.png", png.length, () -> png);
});
```

`assets()` selects the default overlay. Use `bettermodel()` for the configured namespace or `minecraft()` for the vanilla namespace.

Paths start under `assets/<namespace>/`. The `textures()` builder starts at `textures/item/`, `models()` at `models/` and `items()` at `items/`. This example adds `textures/item/festival/badge.png`. A texture alone doesn't define an item. [FightTester](../../test-plugin/src/main/java/kr/toxicity/model/test/FightTester.java) adds all three kinds of files.

`resolve` creates a child builder. For each path in an overlay, `add` keeps the first resource registered. The size is an estimate in bytes. The supplier may run later, during packing. Avoid reading world state or relying on a stream that might already be closed.

Use `zipper.overlay(...)` for a specific overlay. Leave the internal `PackZipper.build()` step to BetterModel.

Inspect `PluginEndReloadEvent.result()` for the outcome. `ReloadResult.Success` exposes `firstLoad()`, `packResult()` and timings in milliseconds. `Failure` carries the exception. A direct `platform.reload()` call can also return `OnReload.INSTANCE` while another reload is active, without starting a second event cycle.

See [PackBuilder](../../api/src/main/java/kr/toxicity/model/api/pack/PackBuilder.java), [PackNamespace](../../api/src/main/java/kr/toxicity/model/api/pack/PackNamespace.java), [pack generation](../../core/src/main/kotlin/kr/toxicity/model/util/Packs.kt) and [PacksTest](../../core/src/test/kotlin/kr/toxicity/model/util/PacksTest.kt).

---

[Previous](events.md) · [API index](README.md)
