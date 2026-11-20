package com.haugen.redux.datagen;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** An exact input manifest detects additions, edits and deletions without trusting old merged outputs. */
public final class GenerationInputs {
    public static final List<String> DIRECTORIES = List.of(
            "src/main/resources", "src/main/java", "src/client/java/com/haugen/redux/datagen");
    public static final List<String> FILES = List.of(
            "build.gradle", "buildSrc/build.gradle", "scripts/generate-advancements.mjs");
    private static final Pattern TEXT = Pattern.compile(".*\\.(java|json|mcmeta|properties|txt|gradle|mjs|accesswidener)$");

    public static Map<String, String> snapshot(Path project) throws IOException {
        MessageDigest sha256;
        try {
            sha256 = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
        var hashes = new TreeMap<String, String>();
        for (String source : DIRECTORIES) {
            Path root = project.resolve(source);
            var filesByPath = new TreeMap<String, String>();
            try (var files = Files.walk(root)) {
                for (var file : files.filter(Files::isRegularFile).toList())
                    filesByPath.put(project.relativize(file).toString().replace('\\', '/'), digest(sha256, file));
            }
            var summary = new StringBuilder();
            filesByPath.forEach((path, hash) -> summary.append(path).append((char) 0).append(hash).append('\n'));
            hashes.put(source, hash(sha256, summary.toString().getBytes(StandardCharsets.UTF_8)));
        }
        for (String source : FILES)
            hashes.put(source, digest(sha256, project.resolve(source)));
        return hashes;
    }

    private static String digest(MessageDigest sha256, Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        if (TEXT.matcher(file.getFileName().toString()).matches())
            bytes = new String(bytes, StandardCharsets.UTF_8).replace("\r\n", "\n").getBytes(StandardCharsets.UTF_8);
        return hash(sha256, bytes);
    }

    private static String hash(MessageDigest sha256, byte[] bytes) {
        return HexFormat.of().formatHex(sha256.digest(bytes));
    }

    private GenerationInputs() {}
}
