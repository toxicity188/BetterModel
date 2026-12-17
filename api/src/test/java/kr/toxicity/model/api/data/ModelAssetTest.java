/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data;

import com.google.gson.JsonParseException;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.BetterModelConfig;
import kr.toxicity.model.api.BetterModelEvaluator;
import kr.toxicity.model.api.BetterModelPlatform;
import kr.toxicity.model.api.animation.AnimationModifier;
import kr.toxicity.model.api.animation.AnimationStateHandler;
import kr.toxicity.model.api.animation.keyframe.Keyframe;
import kr.toxicity.model.api.animation.keyframe.KeyframeRuntimeContext;
import kr.toxicity.model.api.bone.BoneMovement;
import kr.toxicity.model.api.data.raw.ModelAnimation;
import kr.toxicity.model.api.data.raw.ModelData;
import kr.toxicity.model.api.data.raw.ModelKeyframe;
import kr.toxicity.model.api.data.raw.ModelLoadResult;
import kr.toxicity.model.api.exception.ModelParseException;
import kr.toxicity.model.api.exception.ModelReadException;
import kr.toxicity.model.api.exception.UnsupportedModelElementException;
import kr.toxicity.model.api.manager.ModelManager;
import kr.toxicity.model.api.manager.ScriptManager;
import kr.toxicity.model.api.platform.PlatformAdapter;
import kr.toxicity.model.api.platform.PlatformItemStack;
import kr.toxicity.model.api.script.AnimationScript;
import kr.toxicity.model.api.script.TimeScript;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class ModelAssetTest {

    private static final byte[] MODEL = """
        {"meta":{"format_version":"4.0"},"resolution":{"width":16,"height":16},
         "elements":[],"outliner":[],"textures":[]}
        """.getBytes(StandardCharsets.UTF_8);

    private final HashMap<String, ModelImporter> importers = new HashMap<>();

    private final List<String> signals = new ArrayList<>();

    @BeforeEach
    void registerPlatform() {
        var manager = proxy(ModelManager.class, (instance, method, args) ->
            method.getName().equals("importer") ? importers.get(args[0]) : null);
        var scripts = proxy(ScriptManager.class, (_, _, args) ->
            args[0] instanceof String signal && signal.startsWith("signal:")
                ? AnimationScript.of(_ -> signals.add(signal))
                : null);
        var config = proxy(BetterModelConfig.class, (_, method, _) -> switch (method.getName()) {
            case "enableStrictLoading" -> false;
            case "lerpFrameTime" -> 1;
            default -> null;
        });
        var evaluator = proxy(BetterModelEvaluator.class, (_, _, args) -> Keyframe.of(Float.parseFloat((String) args[0])));
        var air = proxy(PlatformItemStack.class, (_, _, _) -> null);
        var adapter = proxy(PlatformAdapter.class, (_, _, _) -> air);
        BetterModel.register(proxy(BetterModelPlatform.class, (instance, method, args) -> switch (method.getName()) {
            case "adapter" -> adapter;
            case "manager" -> args[0] == ScriptManager.class ? scripts : manager;
            case "config" -> config;
            case "evaluator" -> evaluator;
            default -> null;
        }));
    }

    @Test
    void preservesBlockbenchTimeAndLengthKeys() {
        var animation = ModelData.GSON.fromJson("""
            {"name":"move","uuid":"00000000-0000-0000-0000-000000000001","length":0.21}
            """, ModelAnimation.class);
        var keyframe = ModelData.GSON.fromJson("""
            {"time":0.06,"data_points":[]}
            """, ModelKeyframe.class);
        assertEquals(0.21F, animation.second());
        assertEquals(0.06F, keyframe.second());
        assertEquals(0.21F, ModelData.GSON.toJsonTree(animation).getAsJsonObject().get("length").getAsFloat());
        assertEquals(0.06F, ModelData.GSON.toJsonTree(keyframe).getAsJsonObject().get("time").getAsFloat());
    }

    @Test
    void preservesSampleTimesWeightsAndEffects() {
        var model = animatedModel("""
            {"name":"move","length":0.21,"blend_weight":"query.anim_time","animators":{
                "00000000-0000-0000-0000-000000000001":{"name":"root","keyframes":[
                    {"channel":"position","time":0,"interpolation":"step","data_points":[{"x":16}]},
                    {"channel":"position","time":0.2,"data_points":[{"x":32}]}
                ]},
                "effects":{"keyframes":[{"channel":"timeline","time":0.06,"data_points":[{"script":"signal:ready"}]}]}
            }}
            """);
        var animation = model.loadBlueprint("synthetic", true).blueprint().animations().get("move");
        assertEquals(0.2F, animation.second());
        var frames = animation.animator().values().iterator().next().keyframe();
        assertEquals(5, frames.size());
        for (int i = 0; i < frames.size(); i++) {
            var frame = frames.get(i);
            var pose = frame.animate(KeyframeRuntimeContext.empty(), new BoneMovement(), new BoneMovement());
            assertEquals(i == 0 ? 0F : 0.05F, frame.second(), 1E-6F);
            assertEquals(i == 4 ? 0.4F : i * 0.05F, pose.position().x, 1E-6F);
            assertEquals(i == 4, frame.skipInterpolation());
        }
        var script = animation.script();
        assertNotNull(script);
        assertEquals(0.21F, script.second());
        assertEquals(List.of(0F, 0.05F, 0.15F), script.scripts().stream().map(TimeScript::second).toList());
    }

    @Test
    void mergesPlaybackTicksButKeepsContinuousSamplesAndEffectOrder() {
        var model = animatedModel("""
            {"name":"move","length":0.1,"animators":{
                "00000000-0000-0000-0000-000000000001":{"name":"root","keyframes":[
                    {"channel":"position","time":0.04,"data_points":[{"x":16}]},
                    {"channel":"position","time":0.06,"data_points":[{"x":48}]}
                ]},
                "effects":{"keyframes":[
                    {"channel":"timeline","time":0.06,"data_points":[{"script":"signal:c"}]},
                    {"channel":"timeline","time":0.04,"data_points":[{"script":"signal:a\\nsignal:b"}]},
                    {"channel":"timeline","time":0.1,"data_points":[{"script":"signal:d"}]}
                ]}
            }}
            """);
        var animation = model.loadBlueprint("synthetic", true).blueprint().animations().get("move");
        var frames = animation.animator().values().iterator().next().keyframe();
        assertEquals(3, frames.size());
        assertEquals(1, frames.get(1).tick());
        assertEquals(1, frames.getLast().tick());
        var pose = frames.get(1).animate(KeyframeRuntimeContext.empty(), new BoneMovement(), new BoneMovement());
        assertEquals(2F, pose.position().x, 1E-6F);

        var script = animation.script();
        assertNotNull(script);
        assertEquals(List.of(0, 1, 1), script.scripts().stream().map(TimeScript::tick).toList());
        var state = new AnimationStateHandler<>(TimeScript.EMPTY, (previous, _) -> {
            if (previous != null) previous.accept(null);
        });
        var modifier = AnimationModifier.DEFAULT;
        state.addAnimation("move", script.iterator(modifier), modifier, () -> {});
        state.tick();
        state.tick();
        assertTrue(signals.isEmpty());
        state.tick();
        assertEquals(List.of("signal:a", "signal:b", "signal:c"), signals);
        state.tick();
        assertEquals(List.of("signal:a", "signal:b", "signal:c", "signal:d"), signals);
    }

    @Test
    void appliesNumericWeightsToFixedAndTimeDependentChannels() {
        var model = animatedModel("""
            {"name":"pose","length":0.2,"blend_weight":0.5,"animators":{
                "00000000-0000-0000-0000-000000000001":{"name":"root","rotation_global":true,"keyframes":[
                    {"channel":"rotation","time":0,"data_points":[{"x":120,"z":60}]},
                    {"channel":"position","time":0,"data_points":[{"x":"query.life_time"}]}
                ]}
            }}
            """);
        var animation = model.loadBlueprint("synthetic", true).blueprint().animations().get("pose");
        var frames = animation.animator().values().iterator().next().keyframe();
        var elapsedSeconds = 0F;
        for (var frame : frames.progresses()) {
            elapsedSeconds += frame.second();
            var pose = frame.animate(KeyframeRuntimeContext.empty(), new BoneMovement(), new BoneMovement());
            assertTrue(frame.globalRotation());
            assertEquals(60F, pose.rawRotation().x);
            assertEquals(-30F, pose.rawRotation().z);
            assertEquals(elapsedSeconds / 32F, pose.position().x, 1E-6F);
        }
        assertEquals(0.2F, elapsedSeconds);
    }

    @Test
    void reportsEveryFailedAnimationUnlessStrict() {
        var animations = IntStream.range(0, 256)
            .mapToObj(i -> """
                {"name":"bad%d","length":0,"animators":{
                    "00000000-0000-0000-0000-000000000001":{"name":"root","keyframes":[
                        {"channel":"position","time":0,"data_points":[{"x":"invalid"}]}
                    ]}
                }}
                """.formatted(i))
            .collect(Collectors.joining(","));
        var model = animatedModel(animations);
        assertEquals(256, model.loadBlueprint("synthetic", false).errors().size());
        assertThrows(NumberFormatException.class, () -> model.loadBlueprint("synthetic", true));
    }

    private static ModelData animatedModel(String animations) {
        return ModelData.GSON.fromJson("""
            {"meta":{"format_version":"4.0"},"resolution":{"width":16,"height":16},"elements":[],"textures":[],
             "outliner":[{"name":"root","uuid":"00000000-0000-0000-0000-000000000001","children":[]}],
             "animations":[%s]}
            """.formatted(animations), ModelData.class);
    }

    @Test
    void defaultsUnspecifiedExtensionsToBbmodel() {
        ModelAsset.StreamSupplier supplier = () -> new ByteArrayInputStream(MODEL);
        assertEquals("bbmodel", ModelAsset.of("model", MODEL).extension());
        assertEquals("bbmodel", ModelAsset.of("model", supplier).extension());
        assertEquals("bbmodel", ModelAsset.of("model", MODEL.length, supplier).extension());
        assertEquals("bbmodel", new ModelAsset("model", "model", MODEL.length, supplier).extension());
    }

    @Test
    void acceptsExplicitExtensionsForBytesAndStreams() {
        ModelAsset.StreamSupplier supplier = () -> new ByteArrayInputStream(MODEL);
        assertEquals("custom", ModelAsset.of("model", "CUSTOM", MODEL).extension());
        assertEquals("custom", ModelAsset.of("model", "CUSTOM", supplier).extension());
        assertEquals("custom", ModelAsset.of("model", "CUSTOM", MODEL.length, supplier).extension());
    }

    @Test
    void infersFileAndPathExtensions(@TempDir Path directory) throws IOException {
        var path = Files.write(directory.resolve("model.CUSTOM"), MODEL);
        assertEquals("custom", ModelAsset.of(path).extension());
        assertEquals("custom", ModelAsset.of(path.toFile()).extension());
        assertEquals("model", ModelAsset.of(path).name());
        var noExtension = Files.write(directory.resolve("model"), MODEL);
        assertEquals("bbmodel", ModelAsset.of(noExtension).extension());
        assertEquals("bbmodel", ModelAsset.of(noExtension.toFile()).extension());
    }

    @Test
    void dispatchesToRegisteredImporterWithoutParsingJson() {
        var asset = ModelAsset.of("model", "CUSTOM", new byte[]{1, 2, 3});
        var expected = ModelImporter.BBMODEL.load(ModelAsset.of("model", MODEL));
        importers.put("custom", source -> {
            assertSame(asset, source);
            return expected;
        });
        assertSame(expected, asset.toResult());
    }

    @Test
    void fallsBackToBuiltInBbmodelForUnknownExtension() {
        importers.put("bbmodel", _ -> fail("Unknown extensions must use the built-in importer"));
        ModelLoadResult result = ModelAsset.of("model", "unknown", MODEL).toResult();
        assertEquals("model", result.blueprint().name());
        assertTrue(result.errors().isEmpty());
    }

    @Test
    void closesDefaultImporterStreamAndPreservesParseFailure() {
        var closed = new AtomicBoolean();
        var asset = ModelAsset.of("model", () -> new ByteArrayInputStream(new byte[]{'{'}) {
            @Override
            public void close() throws IOException {
                closed.set(true);
                super.close();
            }
        });
        var exception = assertThrows(ModelParseException.class, asset::toResult);
        assertInstanceOf(JsonParseException.class, exception.getCause());
        assertEquals("Unable to parse this json asset: model", exception.getMessage());
        assertTrue(closed.get());
    }

    @Test
    void preservesReadFailureWhenOpeningAsset() {
        var failure = new IOException("Cannot open model");
        var asset = ModelAsset.of("model", () -> {
            throw failure;
        });
        var exception = assertThrows(ModelReadException.class, asset::toResult);
        assertSame(failure, exception.getCause());
        assertTrue(exception.getMessage().contains(asset.name()));
    }

    @Test
    void reportsMissingFileAsReadFailure(@TempDir Path directory) {
        var path = directory.resolve("missing.bbmodel");
        var exception = assertThrows(ModelReadException.class, () -> ModelAsset.of(path));
        assertInstanceOf(IOException.class, exception.getCause());
        assertTrue(exception.getMessage().contains(path.toString()));
    }

    @Test
    void reportsMalformedOutlinerAsParseFailure() {
        var asset = ModelAsset.of("model", """
            {"outliner":[[]]}
            """.getBytes(StandardCharsets.UTF_8));
        var exception = assertThrows(ModelParseException.class, asset::toResult);
        assertInstanceOf(JsonParseException.class, exception.getCause());
        assertTrue(exception.getCause().getMessage().contains("outliner"));
    }

    @Test
    void distinguishesUnsupportedElementsFromParseFailures() {
        var asset = ModelAsset.of("model", """
            {"elements":[{"type":"unknown_element"}]}
            """.getBytes(StandardCharsets.UTF_8));
        var exception = assertThrows(UnsupportedModelElementException.class, asset::toResult);
        assertTrue(exception.getMessage().contains("unknown_element"));
    }

    @Test
    void doesNotFallbackAfterRegisteredImporterFails() {
        var failure = new IllegalStateException("Custom importer failed");
        importers.put("custom", _ -> { throw failure; });
        assertSame(failure, assertThrows(IllegalStateException.class,
            () -> ModelAsset.of("model", "custom", MODEL).toResult()));
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler);
    }
}
