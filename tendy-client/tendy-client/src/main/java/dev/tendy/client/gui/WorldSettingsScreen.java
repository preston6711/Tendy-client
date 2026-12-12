package dev.tendy.client.gui;

import dev.tendy.client.Config;
import dev.tendy.client.Module;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Sky colour presets and RGB sliders, plus a time-of-day slider. */
public class WorldSettingsScreen extends Screen {
    private static final int[] PRESETS =
            {0x8A4FFF, 0xFF6FB5, 0xFF7A3D, 0xE0303A, 0x22C7A9, 0x3D7BFF, 0x0B0B2A, 0x78A7FF};
    private static final String[] NAMES = {"Red", "Green", "Blue", "Time"};
    private static final int WIDTH = 200;

    private int slider = -1;

    public WorldSettingsScreen() {
        super(Text.literal("Colour & Time"));
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return height / 2 - 60;
    }

    private int sliderY(int index) {
        return top() + 36 + index * 20;
    }

    private static int value(int index) {
        return index == 3 ? Config.data.worldTime : (Config.data.skyColour >> (16 - 8 * index)) & 0xFF;
    }

    private static int max(int index) {
        return index == 3 ? 24000 : 255;
    }

    private void set(double mouseX) {
        double part = Math.max(0, Math.min(1, (mouseX - left()) / WIDTH));
        int value = (int) Math.round(part * max(slider));
        if (slider == 3) {
            Config.data.worldTime = value;
            Module.TIME.enabled = true;
        } else {
            int shift = 16 - 8 * slider;
            Config.data.skyColour = (Config.data.skyColour & ~(0xFF << shift)) | (value << shift);
            Module.SKY.enabled = true;
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Only the panel is shaded so the sky stays visible while you choose.
        context.fill(left() - 8, top() - 18, left() + WIDTH + 8, top() + 118, 0xD0000000);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.drawCenteredTextWithShadow(textRenderer, "Sky colour and time", width / 2, top() - 12, 0xFFFFFFFF);
        int swatch = WIDTH / PRESETS.length;
        for (int i = 0; i < PRESETS.length; i++) {
            int x = left() + i * swatch;
            context.fill(x + 2, top() + 4, x + swatch - 2, top() + 24, 0xFF000000 | PRESETS[i]);
        }
        for (int i = 0; i < NAMES.length; i++) {
            int y = sliderY(i);
            context.fill(left(), y, left() + WIDTH, y + 16, 0xFF222222);
            context.fill(left(), y, left() + WIDTH * value(i) / max(i), y + 16, Config.accent());
            context.drawCenteredTextWithShadow(textRenderer, NAMES[i] + ": " + value(i), width / 2, y + 4, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int swatch = WIDTH / PRESETS.length;
        int index = (int) Math.floor((click.x() - left()) / swatch);
        if (click.y() >= top() + 4 && click.y() < top() + 24 && index >= 0 && index < PRESETS.length) {
            Config.data.skyColour = PRESETS[index];
            Module.SKY.enabled = true;
            return true;
        }
        for (int i = 0; i < NAMES.length; i++) {
            if (click.x() >= left() && click.x() <= left() + WIDTH
                    && click.y() >= sliderY(i) && click.y() < sliderY(i) + 16) {
                slider = i;
                set(click.x());
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (slider < 0) return super.mouseDragged(click, offsetX, offsetY);
        set(click.x());
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        slider = -1;
        return super.mouseReleased(click);
    }

    @Override
    public void close() {
        Config.save();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
