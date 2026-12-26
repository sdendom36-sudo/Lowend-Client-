package dev.lowend.client.metrics;

import java.util.Arrays;

/** Frame-time statistics. Pure Java, so it can be tested without Minecraft. */
public record FrameStats(int frames, double avgFps, double low1Fps, double p99Ms, double stdDevMs) {
    /**
     * @param nanos   frame durations; only the first {@code count} are read
     * @param scratch work array of at least {@code count}, overwritten
     */
    public static FrameStats of(long[] nanos, int count, long[] scratch) {
        if (count <= 0) return new FrameStats(0, 0, 0, 0, 0);
        System.arraycopy(nanos, 0, scratch, 0, count);
        Arrays.sort(scratch, 0, count);
        double total = 0;
        for (int i = 0; i < count; i++) total += scratch[i];
        double mean = total / count;
        double squares = 0;
        for (int i = 0; i < count; i++) squares += (scratch[i] - mean) * (scratch[i] - mean);
        // 1% low: the frame rate over the slowest 1% of frames (at least one frame).
        int slow = Math.max(1, (int) Math.ceil(count / 100.0));
        double slowTotal = 0;
        for (int i = count - slow; i < count; i++) slowTotal += scratch[i];
        int p99 = Math.max(0, (int) Math.ceil(count * 0.99) - 1);
        return new FrameStats(count, 1e9 / mean, 1e9 * slow / slowTotal,
                scratch[p99] / 1e6, Math.sqrt(squares / count) / 1e6);
    }
}
