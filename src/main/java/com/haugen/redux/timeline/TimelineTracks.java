package com.haugen.redux.timeline;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.haugen.redux.MinecraftRedux;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

public final class TimelineTracks {
    private static final Map<String, List<Keyframe>> TRACKS = load();

    public static double number(Level level, String track, double fallback) {
        Sample sample = sample(level, track);
        return sample == null ? fallback : Mth.lerp(sample.progress,
                sample.previous.value.getAsDouble(), sample.next.value.getAsDouble());
    }

    public static int color(Level level, String track, int fallback) {
        Sample sample = sample(level, track);
        if (sample == null) return fallback;
        int first = parseColor(sample.previous.value);
        int second = parseColor(sample.next.value);
        if (first == second) return first;
        return interpolateChannel(first, second, 24, sample.progress) << 24
                | interpolateChannel(first, second, 16, sample.progress) << 16
                | interpolateChannel(first, second, 8, sample.progress) << 8
                | interpolateChannel(first, second, 0, sample.progress);
    }

    private static Sample sample(Level level, String track) {
        if (level == null || !level.dimension().equals(Level.OVERWORLD) || level.dimensionType().hasFixedTime()) {
            return null;
        }
        List<Keyframe> frames = TRACKS.get(track);
        if (frames == null || frames.isEmpty()) return null;

        long tick = DayClock.trackTick(level);
        int nextIndex = 0;
        while (nextIndex < frames.size() && frames.get(nextIndex).tick <= tick) {
            nextIndex++;
        }
        Keyframe previous = frames.get(nextIndex == 0 ? frames.size() - 1 : nextIndex - 1);
        Keyframe next = frames.get(nextIndex == frames.size() ? 0 : nextIndex);
        long start = nextIndex == 0 ? previous.tick - DayClock.PERIOD : previous.tick;
        long end = nextIndex == frames.size() ? next.tick + DayClock.PERIOD : next.tick;
        return new Sample(previous, next, (double) (tick - start) / (end - start));
    }

    private static Map<String, List<Keyframe>> load() {
        String path = "/data/minecraft/timeline/day.json";
        try (var stream = TimelineTracks.class.getResourceAsStream(path)) {
            if (stream == null) throw new IOException("Resource not found: " + path);
            var root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String, List<Keyframe>> tracks = new HashMap<>();
            for (var entry : root.getAsJsonObject("tracks").entrySet()) {
                var frames = entry.getValue().getAsJsonObject().getAsJsonArray("keyframes");
                tracks.put(entry.getKey(), frames.asList().stream().map(JsonElement::getAsJsonObject)
                        .map(frame -> new Keyframe(frame.get("ticks").getAsLong(), frame.get("value")))
                        .sorted(Comparator.comparingLong(Keyframe::tick))
                        .toList());
            }
            return Map.copyOf(tracks);
        } catch (IOException | RuntimeException exception) {
            MinecraftRedux.LOGGER.error("Could not load the day timeline", exception);
            return Map.of();
        }
    }

    private static int parseColor(JsonElement value) {
        if (value.getAsJsonPrimitive().isNumber()) return value.getAsInt();
        String text = value.getAsString();
        int color = Integer.parseUnsignedInt(text.substring(1), 16);
        return text.length() == 7 ? color | 0xFF000000 : color;
    }

    private static int interpolateChannel(int first, int second, int shift, double progress) {
        return (int) Math.round(Mth.lerp(progress, first >>> shift & 255, second >>> shift & 255));
    }

    private record Keyframe(long tick, JsonElement value) {}
    private record Sample(Keyframe previous, Keyframe next, double progress) {}

    private TimelineTracks() {}
}
