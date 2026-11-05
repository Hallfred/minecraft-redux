package com.haugen.redux.datagen;

import com.google.common.hash.Hashing;
import com.google.gson.*;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/** One cache owner per generated file, with deterministic merging of shared tags and translations. */
final class ReduxDataProvider implements DataProvider {
    private final FabricDataOutput output;
    private final List<DataProvider> providers;

    ReduxDataProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        this.output = output;
        providers = List.of(new ReduxContentPurgeProvider(output), new ReduxModelProvider(output),
                new ReduxLanguageProvider(output, registries), new ReduxBlockTagProvider(output, registries),
                new ReduxItemTagProvider(output, registries), new ReduxLootTableProvider(output, registries),
                new ReduxRecipeProvider(output, registries), new ReduxFeatureProvider(output, registries),
                new ReduxTerrainProvider(output), new ReduxThemedDataProvider(output), new ReduxFoodProvider(output));
    }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        Map<Path, byte[]> files = new TreeMap<>();
        CachedOutput collect = (path, bytes, hash) -> {
            synchronized (files) {
                files.compute(path, (k, previous) -> previous == null ? bytes : merge(path, previous, bytes));
            }
        };
        CompletableFuture<?> future = CompletableFuture.completedFuture(null);
        for (var provider : providers) future = future.thenCompose(ignored -> provider.run(collect));
        return future.thenRun(() -> {
            try {
                for (var file : files.entrySet()) {
                    byte[] bytes = file.getValue();
                    Path relative = output.getOutputFolder().relativize(file.getKey());
                    Path authored = output.getOutputFolder().resolveSibling("resources").resolve(relative);
                    if (relative.toString().replace('\\', '/').contains("/tags/") && Files.isRegularFile(authored))
                        bytes = merge(file.getKey(), Files.readAllBytes(authored), bytes);
                    cache.writeIfNeeded(file.getKey(), bytes, Hashing.sha256().hashBytes(bytes));
                }
            } catch (IOException exception) { throw new UncheckedIOException(exception); }
            ReduxWorldgenValidation.verify(output.getOutputFolder());
            ReduxAnimationValidation.verify();
        });
    }

    private static byte[] merge(Path path, byte[] previous, byte[] next) {
        if (Arrays.equals(previous, next)) return next;
        String name = path.toString().replace('\\', '/');
        if (!name.endsWith(".json")) throw new IllegalStateException("Conflicting generated asset: " + path);
        var first = JsonParser.parseString(new String(previous, StandardCharsets.UTF_8)).getAsJsonObject();
        var second = JsonParser.parseString(new String(next, StandardCharsets.UTF_8)).getAsJsonObject();
        if (first.equals(second)) return next;
        if (name.contains("/lang/")) {
            for (var entry : second.entrySet()) {
                if (first.has(entry.getKey()) && !first.get(entry.getKey()).equals(entry.getValue()))
                    throw new IllegalStateException("Conflicting translation: " + entry.getKey());
                first.add(entry.getKey(), entry.getValue());
            }
        } else if (name.contains("/tags/")) {
            var values = first.getAsJsonArray("values");
            for (var value : second.getAsJsonArray("values")) if (!values.contains(value)) values.add(value);
            if (second.has("replace") && second.get("replace").getAsBoolean()) first.addProperty("replace", true);
        } else throw new IllegalStateException("Conflicting generated JSON: " + path);
        return (new GsonBuilder().setPrettyPrinting().create().toJson(first) + "\n").getBytes(StandardCharsets.UTF_8);
    }

    @Override public String getName() { return "Minecraft Redux complete data"; }
}
