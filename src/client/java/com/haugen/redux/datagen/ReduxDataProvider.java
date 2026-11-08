package com.haugen.redux.datagen;

import com.google.gson.*;
import com.haugen.redux.worldgen.StructurePieceRoles;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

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
        ReduxResourceValidation.verify();
        var contributions = new ResourceContributions();
        CompletableFuture<?> future = CompletableFuture.completedFuture(null);
        for (var provider : providers)
            future = future.thenCompose(ignored -> provider.run(contributions.owner(provider.getName())));
        return future.thenRun(() -> {
            try {
                Path generated = output.getOutputFolder();
                Path authoredRoot = generated.resolveSibling("resources");
                for (var path : contributions.paths()) {
                    String name = generated.relativize(path).toString().replace('\\', '/');
                    String prefix = "data/minecraft-redux/structure/";
                    if (name.startsWith(prefix + "village/") && name.endsWith(".nbt")) {
                        var id = com.haugen.redux.MinecraftRedux.id(name.substring(prefix.length(), name.length() - 4));
                        if (!StructurePieceRoles.declares(id))
                            throw new IllegalStateException("Missing explicit piece role: " + id);
                    }
                }
                for (var root : List.of(authoredRoot)) {
                    Path templates = root.resolve("data/minecraft-redux/structure/village");
                    if (!Files.isDirectory(templates)) continue;
                    try (var files = Files.walk(templates)) {
                        for (var template : files.filter(path -> path.toString().endsWith(".nbt")).toList()) {
                            String relative = templates.relativize(template).toString().replace('\\', '/');
                            var id = com.haugen.redux.MinecraftRedux.id("village/" + relative.substring(0, relative.length() - 4));
                            if (!StructurePieceRoles.declares(id))
                                throw new IllegalStateException("Missing explicit piece role: " + id);
                        }
                    }
                }
                for (Path path : contributions.files().keySet()) {
                    Path relative = generated.relativize(path);
                    Path authored = authoredRoot.resolve(relative);
                    if (Files.isRegularFile(authored)) {
                        if (!relative.toString().replace('\\', '/').contains("/tags/"))
                            throw new IllegalStateException("Authored and generated owners overlap: " + relative);
                        try (var reader = Files.newBufferedReader(authored)) {
                            contributions.add("authored:" + relative, path, JsonParser.parseReader(reader).getAsJsonObject());
                        }
                    }
                }
                var writes = new ArrayList<CompletableFuture<?>>();
                contributions.writeBinaries(cache, generated, authoredRoot);
                contributions.files().forEach((path, json) -> writes.add(DataProvider.saveStable(cache, json, path)));
                writes.add(DataProvider.saveStable(cache, GenerationInputs.snapshot(generated.toAbsolutePath().getParent().getParent().getParent()),
                        generated.resolve("redux/datagen-inputs.json")));
                CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new)).join();
            } catch (IOException exception) { throw new UncheckedIOException(exception); }
            ReduxWorldgenValidation.verify(output.getOutputFolder());
            ReduxAnimationValidation.verify();
        });
    }

    @Override public String getName() { return "Minecraft Redux complete data"; }
}
