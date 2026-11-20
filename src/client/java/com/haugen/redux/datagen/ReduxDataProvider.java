package com.haugen.redux.datagen;

import com.google.common.hash.HashCode;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.worldgen.StructurePieceRoles;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentSkipListMap;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import org.apache.commons.io.FileUtils;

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
        Path generated = output.getOutputFolder();
        Path authored = generated.resolveSibling("resources");
        Path project = generated.toAbsolutePath().getParent().getParent().getParent();
        Map<String, String> inputs;
        try {
            inputs = GenerationInputs.snapshot(project);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        var contributions = new ResourceContributions();
        CompletableFuture<?> future = CompletableFuture.completedFuture(null);
        for (var provider : providers)
            future = future.thenCompose(ignored -> provider.run(contributions.owner(provider.getName())));
        return future.thenRun(() -> {
            try (var staging = new StagedOutput(generated, project.resolve("build"))) {
                validateContributions(contributions, generated, authored);
                contributions.writeBinaries(staging, generated, authored);
                var writes = new ArrayList<CompletableFuture<?>>();
                contributions.files().forEach((path, json) -> writes.add(DataProvider.saveStable(staging, json, path)));
                var manifest = new JsonObject();
                inputs.forEach(manifest::addProperty);
                Path manifestPath = generated.resolve("redux/datagen-inputs.json");
                writes.add(DataProvider.saveStable(staging, manifest, manifestPath));
                CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new)).join();
                ReduxWorldgenValidation.verify(staging.root, authored, project.resolve("build/reports/continents"));
                ReduxAnimationValidation.verify();
                if (!GenerationInputs.snapshot(project).equals(inputs))
                    throw new IllegalStateException("Datagen inputs changed during generation. Rerun runDatagen.");
                staging.publish(cache, manifestPath);
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        });
    }

    private static void validateContributions(ResourceContributions contributions, Path generated, Path authored) throws IOException {
        String structurePrefix = "data/minecraft-redux/structure/";
        for (var path : contributions.paths()) {
            String name = generated.relativize(path).toString().replace('\\', '/');
            if (name.startsWith(structurePrefix + "village/") && name.endsWith(".nbt"))
                requirePieceRole(name.substring(structurePrefix.length(), name.length() - 4));
        }
        Path templates = authored.resolve(structurePrefix + "village");
        if (Files.isDirectory(templates)) {
            try (var files = Files.walk(templates)) {
                for (var template : files.filter(path -> path.toString().endsWith(".nbt")).toList()) {
                    String relative = templates.relativize(template).toString().replace('\\', '/');
                    requirePieceRole("village/" + relative.substring(0, relative.length() - 4));
                }
            }
        }
        for (Path path : contributions.files().keySet()) {
            Path relative = generated.relativize(path);
            Path source = authored.resolve(relative);
            if (!Files.isRegularFile(source)) continue;
            if (!relative.toString().replace('\\', '/').contains("/tags/"))
                throw new IllegalStateException("Authored and generated owners overlap: " + relative);
            try (var reader = Files.newBufferedReader(source)) {
                contributions.add("authored:" + relative, path, JsonParser.parseReader(reader).getAsJsonObject());
            }
        }
    }

    private static void requirePieceRole(String path) {
        var id = MinecraftRedux.id(path);
        if (!StructurePieceRoles.declares(id)) throw new IllegalStateException("Missing explicit piece role: " + id);
    }

    private static final class StagedOutput implements CachedOutput, AutoCloseable {
        private final Path generated;
        private final Path root;
        private final Map<Path, HashCode> hashes = new ConcurrentSkipListMap<>();

        StagedOutput(Path generated, Path build) throws IOException {
            this.generated = generated.toAbsolutePath().normalize();
            root = Files.createTempDirectory(Files.createDirectories(build), "datagen-");
        }

        @Override public void writeIfNeeded(Path path, byte[] bytes, HashCode hash) {
            Path staged = stagedPath(path);
            try {
                Files.createDirectories(staged.getParent());
                Files.write(staged, bytes);
                hashes.put(path, hash);
            } catch (IOException exception) {
                // saveStable logs checked I/O failures without failing its future.
                throw new UncheckedIOException("Could not stage " + path, exception);
            }
        }

        private Path stagedPath(Path path) {
            Path target = path.toAbsolutePath().normalize();
            if (!target.startsWith(generated) || target.equals(generated))
                throw new IllegalArgumentException("Output is outside the generated tree: " + path);
            return root.resolve(generated.relativize(target));
        }

        void publish(CachedOutput cache, Path manifest) throws IOException {
            for (var entry : hashes.entrySet()) {
                if (!entry.getKey().equals(manifest))
                    cache.writeIfNeeded(entry.getKey(), Files.readAllBytes(stagedPath(entry.getKey())), entry.getValue());
            }
            cache.writeIfNeeded(manifest, Files.readAllBytes(stagedPath(manifest)), hashes.get(manifest));
        }

        @Override public void close() throws IOException {
            FileUtils.deleteDirectory(root.toFile());
        }
    }

    @Override public String getName() { return "Minecraft Redux complete data"; }
}
