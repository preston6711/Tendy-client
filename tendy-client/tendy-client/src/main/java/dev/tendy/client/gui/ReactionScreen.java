package dev.tendy.client.gui;

import dev.tendy.client.Config;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.concurrent.ThreadLocalRandom;

/** Click when the screen changes colour. Measures your own reaction time. */
public class ReactionScreen extends Screen {
    private static long best = Long.MAX_VALUE;
    private static long total;
    private static int rounds;

    private long goAt;
    private String message = "Click to start";
    private boolean waiting;

    public ReactionScreen() {
        super(Text.literal("Reaction Trainer"));
    }

    private boolean ready() {
        return waiting && System.nanoTime() >= goAt;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, ready() ? Config.accent() : 0xD0000000);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        String text = ready() ? "CLICK!" : waiting ? "Wait for the colour..." : message;
        context.drawCenteredTextWithShadow(textRenderer, text, width / 2, height / 2 - 10, 0xFFFFFFFF);
        if (rounds > 0) {
            context.drawCenteredTextWithShadow(textRenderer,
                    "Best " + best + " ms   Average " + total / rounds + " ms   Rounds " + rounds,
                    width / 2, height / 2 + 8, 0xFFAAAAAA);
        }
        context.drawCenteredTextWithShadow(textRenderer, "Esc to leave", width / 2, height - 14, 0xFFAAAAAA);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (!waiting) {
            waiting = true;
            goAt = System.nanoTime() + ThreadLocalRandom.current().nextLong(1500, 4500) * 1_000_000L;
        } else if (ready()) {
            long ms = (System.nanoTime() - goAt) / 1_000_000L;
            best = Math.min(best, ms);
            total += ms;
            rounds++;
            waiting = false;
            message = ms + " ms. Click to go again";
        } else {
            waiting = false;
            message = "Too early. Click to try again";
        }
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
