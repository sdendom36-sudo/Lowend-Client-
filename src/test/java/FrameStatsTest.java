import dev.lowend.client.metrics.FrameStats;
import java.util.Arrays;

public class FrameStatsTest {
    static void near(double actual, double expected) {
        if (Math.abs(actual - expected) > 0.01) throw new AssertionError(actual + " != " + expected);
    }

    public static void main(String[] args) {
        long[] f = new long[200];
        Arrays.fill(f, 10_000_000L);          // 198 frames at 10 ms
        f[3] = f[90] = 50_000_000L;           // 2 stutters at 50 ms
        long[] copy = f.clone();
        FrameStats s = FrameStats.of(f, 200, new long[200]);
        near(s.avgFps(), 200 / 2.08);
        near(s.low1Fps(), 20);
        near(s.p99Ms(), 10);
        near(s.stdDevMs(), Math.sqrt(0.01 * 0.99) * 40);
        if (!Arrays.equals(f, copy)) throw new AssertionError("input modified");
        near(FrameStats.of(f, 1, new long[1]).avgFps(), 100);
        near(FrameStats.of(f, 0, new long[0]).avgFps(), 0);
        System.out.println("FrameStats: all tests passed");
    }
}
