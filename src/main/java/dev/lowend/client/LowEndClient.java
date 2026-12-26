package dev.lowend.client;

import dev.lowend.client.metrics.FrameStats;
import java.util.Locale;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LowEndClient implements ClientModInitializer {
    static final Logger LOG = LoggerFactory.getLogger("lowend");

    private final long[] window = new long[600], scratch = new long[600];
    private final Benchmark benchmark = new Benchmark();
    private int next, filled;
    private long lastFrame, lastText;
    private String line1 = "", line2 = "";

    @Override
    public void onInitializeClient() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lowend.benchmark", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F8, "category.lowend"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.world == null) {
                if (benchmark.running()) benchmark.cancel(client, "left the world");
                lastFrame = 0;
                return;
            }
            while (key.wasPressed()) benchmark.toggle(client);
            if (!benchmark.running()) return;
            if (client.currentScreen != null || !client.isWindowFocused()
                    || client.options.hudHidden || client.getDebugHud().shouldShowDebugHud()) {
                benchmark.cancel(client, "menu, F1, F3 or lost focus");
            } else {
                benchmark.sampleHeap(usedHeap());
            }
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> render(context));
    }

    private void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        long now = System.nanoTime();
        long delta = now - lastFrame;
        boolean first = lastFrame == 0;
        lastFrame = now;
        if (!first) {
            window[next] = delta;
            next = (next + 1) % window.length;
            filled = Math.min(filled + 1, window.length);
            benchmark.frame(client, now, delta);
        }
        if (client.options.hudHidden || client.getDebugHud().shouldShowDebugHud()) return;

        // Rebuild the text twice a second, not every frame.
        if (now - lastText >= 500_000_000L) {
            lastText = now;
            FrameStats s = FrameStats.of(window, filled, scratch);
            line1 = String.format(Locale.ROOT, "%d FPS | 1%% low %.0f | p99 %.1f ms",
                    client.getCurrentFps(), s.low1Fps(), s.p99Ms());
            line2 = String.format(Locale.ROOT, "Java heap %d / %d MB%s",
                    usedHeap() >> 20, Runtime.getRuntime().maxMemory() >> 20,
                    benchmark.running() ? " | BENCHMARK" : "");
        }
        context.drawTextWithShadow(client.textRenderer, line1, 4, 4, 0xFF00E5FF);
        context.drawTextWithShadow(client.textRenderer, line2, 4, 15, 0xFF4F9DFF);
    }

    private static long usedHeap() {
        Runtime r = Runtime.getRuntime();
        return r.totalMemory() - r.freeMemory();
    }
}
