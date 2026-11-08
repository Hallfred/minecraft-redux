package com.haugen.redux.datagen;

import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.data.CachedOutput;

/** Each adapter declares its owner; only tags and translations compose across owners. */
final class ResourceContributions {
    private record Entry(String owner, JsonObject json) {}
    private final Map<Path, Entry> entries = new TreeMap<>();
    private record Binary(String owner, byte[] bytes) {}
    private final Map<Path, Binary> binaries = new TreeMap<>();

    CachedOutput owner(String owner) {
        return (path, bytes, hash) -> {
            if (path.toString().endsWith(".json"))
                add(owner, path, JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject());
            else addBinary(owner, path, bytes);
        };
    }

    private synchronized void addBinary(String owner, Path path, byte[] bytes) {
        var previous = binaries.putIfAbsent(path, new Binary(owner, bytes.clone()));
        if (previous != null) throw conflict(path, previous.owner(), owner, "exclusive resource");
    }

    void writeBinaries(CachedOutput output, Path generated, Path authored) throws java.io.IOException {
        for (var entry : binaries.entrySet()) {
            if (java.nio.file.Files.isRegularFile(authored.resolve(generated.relativize(entry.getKey()))))
                throw new IllegalStateException("Authored and generated owners overlap: " + entry.getKey());
            output.writeIfNeeded(entry.getKey(), entry.getValue().bytes(),
                    com.google.common.hash.Hashing.sha256().hashBytes(entry.getValue().bytes()));
        }
    }

    Set<Path> paths() {
        var paths = new java.util.TreeSet<>(entries.keySet());
        paths.addAll(binaries.keySet());
        return Collections.unmodifiableSet(paths);
    }

    synchronized void add(String owner, Path path, JsonObject next) {
        var previous = entries.get(path);
        if (previous == null) {
            entries.put(path, new Entry(owner, next.deepCopy()));
            return;
        }
        String name = path.toString().replace('\\', '/');
        var first = previous.json();
        if (name.contains("/lang/")) {
            next.entrySet().forEach(entry -> {
                if (first.has(entry.getKey()) && !first.get(entry.getKey()).equals(entry.getValue()))
                    throw conflict(path, previous.owner(), owner, entry.getKey());
                first.add(entry.getKey(), entry.getValue().deepCopy());
            });
        } else if (name.contains("/tags/")) {
            var values = first.getAsJsonArray("values");
            for (var value : next.getAsJsonArray("values")) if (!values.contains(value)) values.add(value.deepCopy());
            if (next.has("replace") && next.get("replace").getAsBoolean()) first.addProperty("replace", true);
        } else {
            throw conflict(path, previous.owner(), owner, "exclusive resource");
        }
    }

    Map<Path, JsonObject> files() {
        var files = new TreeMap<Path, JsonObject>();
        entries.forEach((path, entry) -> files.put(path, entry.json().deepCopy()));
        return files;
    }

    private static IllegalStateException conflict(Path path, String first, String second, String detail) {
        return new IllegalStateException("Conflicting " + detail + " at " + path + ": " + first + " and " + second);
    }
}
