package com.haugen.redux.datagen;

import com.google.common.hash.Hashing;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeMap;

/** An exact input manifest detects additions, edits and deletions without trusting old merged outputs. */
final class GenerationInputs {
    static JsonObject snapshot(Path project) throws IOException {
        var hashes = new TreeMap<String, String>();
        for (String source : new String[]{"src/main/resources", "src/main/java", "src/client/java/com/haugen/redux/datagen"}) {
            Path root = project.resolve(source);
            var filesByPath = new TreeMap<String, String>();
            try (var files = Files.walk(root)) {
                for (var file : files.filter(Files::isRegularFile).toList())
                    filesByPath.put(project.relativize(file).toString().replace('\\', '/'), digest(file));
            }
            var summary = new StringBuilder();
            filesByPath.forEach((path, hash) -> summary.append(path).append((char) 0).append(hash).append('\n'));
            hashes.put(source, Hashing.sha256().hashString(summary, java.nio.charset.StandardCharsets.UTF_8).toString());
        }
        for (String source : new String[]{"build.gradle", "scripts/generate-advancements.mjs"})
            hashes.put(source, digest(project.resolve(source)));
        var json = new JsonObject();
        hashes.forEach(json::addProperty);
        return json;
    }

    private static String digest(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        if (file.toString().matches(".*\\.(java|json|mcmeta|properties|txt|gradle|mjs|accesswidener)$"))
            bytes = new String(bytes, java.nio.charset.StandardCharsets.UTF_8).replace("\r\n", "\n")
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return Hashing.sha256().hashBytes(bytes).toString();
    }

    private GenerationInputs() {}
}
