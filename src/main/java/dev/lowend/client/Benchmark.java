package dev.lowend.client;

import dev.lowend.client.metrics.FrameStats;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.lwjgl.opengl.GL11;

/** 10 s warm-up, then 60 s of recorded frames, appended to a CSV file. */
final class Benchmark {
    private static final long WARMUP = 10_000_000_000L, LENGTH = 60_000_000_000L;
    private static final int CAPACITY = 200_000;
    private static final String HEADER = "time,frames,avg_fps,low1_fps,p99_ms,stddev_ms,heap_avg_mb,heap_peak_mb,"
            + "render_distance,simulation_distance,max_fps,vsync,gpu,mods\n";

    private long[] frames;
    private int count, heapSamples;
    private long start, heapSum, heapPeak;

    boolean running() { return frames != null; }

    void toggle(MinecraftClient client) {
        if (running()) { cancel(client, "stopped by you"); return; }
        frames = new long[CAPACITY];
        count = heapSamples = 0;
        heapSum = heapPeak = 0;
        start = System.nanoTime();
        say(client, "Benchmark: 10 s warm-up, then 60 s. Keep the same camera path each run.");
    }

    void cancel(MinecraftClient client, String reason) {
        frames = null;
        say(client, "Benchmark cancelled (" + reason + "). Nothing was saved.");
    }

    void frame(MinecraftClient client, long now, long delta) {
        if (!running() || now - start < WARMUP) return;
        if (count == CAPACITY) { cancel(client, "too many frames; set Max Framerate to 250 or lower"); return; }
        frames[count++] = delta;
        if (now - start >= WARMUP + LENGTH) finish(client);
    }

    /** Called once per tick. */
    void sampleHeap(long usedBytes) {
        if (!running() || System.nanoTime() - start < WARMUP) return;
        heapSum += usedBytes;
        heapSamples++;
        heapPeak = Math.max(heapPeak, usedBytes);
    }

    private void finish(MinecraftClient client) {
        FrameStats s = FrameStats.of(frames, count, new long[count]);
        frames = null;
        String mods = List.of("sodium", "lithium", "ferritecore", "immediatelyfast", "entityculling", "dynamic_fps")
                .stream().filter(FabricLoader.getInstance()::isModLoaded).collect(Collectors.joining(" "));
        String gpu = String.valueOf(GL11.glGetString(GL11.GL_RENDERER)).replace('"', '\'');
        String row = String.format(Locale.ROOT, "%s,%d,%.1f,%.1f,%.2f,%.2f,%d,%d,%d,%d,%d,%b,\"%s\",%s%n",
                LocalDateTime.now(), s.frames(), s.avgFps(), s.low1Fps(), s.p99Ms(), s.stdDevMs(),
                heapSum / Math.max(1, heapSamples) >> 20, heapPeak >> 20,
                client.options.getViewDistance().getValue(), client.options.getSimulationDistance().getValue(),
                client.options.getMaxFps().getValue(), client.options.getEnableVsync().getValue(), gpu, mods);
        Path file = FabricLoader.getInstance().getGameDir().resolve("lowend-benchmarks.csv");
        try {
            if (Files.notExists(file)) Files.writeString(file, HEADER);
            Files.writeString(file, row, StandardOpenOption.APPEND);
            say(client, String.format(Locale.ROOT, "Saved: avg %.0f FPS, 1%% low %.0f FPS", s.avgFps(), s.low1Fps()));
        } catch (IOException e) {
            LowEndClient.LOG.error("Could not write {}", file, e);
            say(client, "Could not save the benchmark: " + e.getMessage());
        }
    }

    private static void say(MinecraftClient client, String message) {
        if (client.player != null) client.player.sendMessage(Text.literal(message), false);
    }
}
