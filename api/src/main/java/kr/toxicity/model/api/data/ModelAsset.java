/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data;

import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.data.raw.ModelLoadResult;
import kr.toxicity.model.api.exception.ModelParseException;
import kr.toxicity.model.api.exception.ModelReadException;
import kr.toxicity.model.api.exception.UnsupportedModelElementException;
import kr.toxicity.model.api.manager.ModelManager;
import kr.toxicity.model.api.util.PackUtil;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Represents a raw model asset that can be loaded into the engine.
 * <p>
 * An asset is identified and ordered by its pack name, even when extensions differ.
 * This record encapsulates the source of the model data (e.g., a file or stream), its name, and metadata.
 * It provides methods to load and parse the model data into a usable format.
 * </p>
 * <p>Example: {@code ModelAsset.of("model", "custom", bytes).toResult()}.</p>
 *
 * @param rawName the original raw name or path of the asset
 * @param name the sanitized, pack-compliant name of the asset
 * @param extension the model extension without a leading dot, matched without case sensitivity
 * @param sizeAssume the estimated size of the asset in bytes (0 if unknown)
 * @param supplier a supplier that opens a fresh input stream for each load
 * @since 2.0.0
 */
public record ModelAsset(
    String rawName,
    String name,
    String extension,
    long sizeAssume,
    StreamSupplier supplier
) implements Comparable<ModelAsset> {

    /**
     * Internal constructor for ModelAsset.
     */
    @ApiStatus.Internal
    public ModelAsset {
        extension = extension.toLowerCase(Locale.ROOT);
    }

    /**
     * Creates an asset using the default {@code bbmodel} extension.
     * <p>Example: {@code new ModelAsset("model", "model", bytes.length, supplier)}.</p>
     *
     * @param rawName the original raw name or path
     * @param name the pack-compliant model name
     * @param sizeAssume the estimated size in bytes
     * @param supplier the stream supplier
     * @since 3.7.0
     */
    @ApiStatus.Internal
    public ModelAsset(String rawName, String name, long sizeAssume, StreamSupplier supplier) {
        this(rawName, name, "bbmodel", sizeAssume, supplier);
    }

    /**
     * Creates a new ModelAsset from a name and byte array using the default {@code bbmodel} extension.
     *
     * @param name the name of the asset
     * @param bytes model data retained by reference for subsequent loads
     * @return the created asset
     * @throws IllegalArgumentException if the name is not pack-compliant
     * @since 2.0.0
     */
    @Contract("_, _ -> new")
    public static ModelAsset of(String name, byte[] bytes) {
        return of(name, bytes.length, () -> new ByteArrayInputStream(bytes));
    }

    /**
     * Creates a new ModelAsset from a name and stream supplier using the default {@code bbmodel} extension.
     *
     * @param name the name of the asset
     * @param supplier the stream supplier
     * @return the created asset
     * @throws IllegalArgumentException if the name is not pack-compliant
     * @since 2.0.0
     */
    @Contract("_, _ -> new")
    public static ModelAsset of(String name, StreamSupplier supplier) {
        return of(name, 0, supplier); // Unknown size
    }

    /**
     * Creates a new ModelAsset from a name, stream supplier, and estimated size using the default {@code bbmodel} extension.
     *
     * @param name the name of the asset
     * @param sizeAssume the estimated size in bytes
     * @param supplier the stream supplier
     * @return the created asset
     * @throws IllegalArgumentException if the name is not pack-compliant
     * @since 2.0.0
     */
    @Contract("_, _, _ -> new")
    public static ModelAsset of(String name, long sizeAssume, StreamSupplier supplier) {
        return of(name, "bbmodel", sizeAssume, supplier);
    }

    /**
     * Creates an asset from bytes with an explicit extension.
     * <p>Example: {@code ModelAsset.of("model", "custom", bytes)}.</p>
     *
     * @param name the pack-compliant model name
     * @param extension the extension without a leading dot
     * @param bytes the model data
     * @return the created asset
     * @throws IllegalArgumentException if the name is not pack-compliant
     * @since 3.7.0
     */
    @Contract("_, _, _ -> new")
    public static ModelAsset of(String name, String extension, byte[] bytes) {
        return of(name, extension, bytes.length, () -> new ByteArrayInputStream(bytes));
    }

    /**
     * Creates an asset from a stream supplier with an explicit extension.
     * <p>Example: {@code ModelAsset.of("model", "custom", supplier)}.</p>
     *
     * @param name the pack-compliant model name
     * @param extension the extension without a leading dot
     * @param supplier the stream supplier
     * @return the created asset
     * @throws IllegalArgumentException if the name is not pack-compliant
     * @since 3.7.0
     */
    @Contract("_, _, _ -> new")
    public static ModelAsset of(String name, String extension, StreamSupplier supplier) {
        return of(name, extension, 0, supplier);
    }

    /**
     * Creates an asset with an explicit extension and estimated size.
     * <p>Example: {@code ModelAsset.of("model", "custom", size, supplier)}.</p>
     *
     * @param name the pack-compliant model name
     * @param extension the extension without a leading dot
     * @param sizeAssume the estimated size in bytes
     * @param supplier the stream supplier
     * @return the created asset
     * @throws IllegalArgumentException if the name is not pack-compliant
     * @since 3.7.0
     */
    @Contract("_, _, _, _ -> new")
    public static ModelAsset of(String name, String extension, long sizeAssume, StreamSupplier supplier) {
        PackUtil.assertPackName(name);
        return new ModelAsset(name, name, extension, sizeAssume, supplier);
    }

    /**
     * Creates a new ModelAsset from a file, inferring its extension or using {@code bbmodel} when absent.
     *
     * @param file the source file
     * @return the created asset
     * @since 2.0.0
     */
    @Contract("_ -> new")
    public static ModelAsset of(File file) {
        return new ModelAsset(file.getPath(), nameWithoutExtension(file.getName()), extension(file.getName()), file.length(), () -> new FileInputStream(file));
    }

    /**
     * Creates a new ModelAsset from a path, inferring its extension or using {@code bbmodel} when absent.
     *
     * @param path the source path
     * @return the created asset
     * @throws ModelReadException if the file size cannot be read
     * @since 2.0.0
     */
    @Contract("_ -> new")
    public static ModelAsset of(Path path) {
        try {
            return new ModelAsset(path.toString(), nameWithoutExtension(path.getFileName().toString()), extension(path.getFileName().toString()), Files.size(path), () -> Files.newInputStream(path));
        } catch (IOException e) {
            throw new ModelReadException("Unable to read the size of model asset: " + path, e);
        }
    }

    private static String nameWithoutExtension(String name) {
        var index = name.lastIndexOf('.');
        return PackUtil.toPackName(index > 0 ? name.substring(0, index) : name);
    }

    private static String extension(String name) {
        var index = name.lastIndexOf('.');
        return index > 0 && index < name.length() - 1 ? name.substring(index + 1) : "bbmodel";
    }

    /**
     * Loads this asset using its registered extension importer, or the built-in bbmodel importer if none is registered.
     * Exceptions from a registered importer propagate unchanged.
     * <p>Example: {@code ModelAsset.of(path).toResult()}.</p>
     *
     * @return the result of the load operation
     * @throws ModelReadException if the built-in importer cannot read the asset
     * @throws ModelParseException if the built-in importer cannot parse the JSON
     * @throws UnsupportedModelElementException if the built-in importer finds an unsupported element
     * @since 2.0.0
     */
    public ModelLoadResult toResult() {
        var importer = BetterModel.platform().manager(ModelManager.class).importer(extension);
        return (importer != null ? importer : ModelImporter.BBMODEL).load(this);
    }

    @Override
    public int compareTo(ModelAsset o) {
        return name.compareTo(o.name);
    }

    @Override
    public boolean equals(@Nullable Object o) {
        if (!(o instanceof ModelAsset that)) return false;
        return name.equals(that.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public String toString() {
        return rawName;
    }

    /**
     * A functional interface for supplying an input stream.
     *
     * @since 2.0.0
     */
    public interface StreamSupplier {
        /**
         * Gets the input stream.
         *
         * @return the input stream
         * @throws IOException if an I/O error occurs
         * @since 2.0.0
         */
        InputStream get() throws IOException;
    }
}
