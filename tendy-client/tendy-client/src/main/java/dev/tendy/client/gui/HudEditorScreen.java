package dev.tendy.client.gui;

import dev.tendy.client.Config;
import dev.tendy.client.Hud;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Drag the HUD widgets that are currently switched on. */
public class HudEditorScreen extends Screen {
    private String dragging;
    private int dragX;
    private int dragY;

    public HudEditorScreen() {
        super(Text.literal("Move HUD"));
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x40000000);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int colour = Config.accent();
        for (int[] b : Hud.bounds.values()) {
            context.fill(b[0], b[1], b[0] + b[2], b[1] + 1, colour);
            context.fill(b[0], b[1] + b[3] - 1, b[0] + b[2], b[1] + b[3], colour);
            context.fill(b[0], b[1], b[0] + 1, b[1] + b[3], colour);
            context.fill(b[0] + b[2] - 1, b[1], b[0] + b[2], b[1] + b[3], colour);
        }
        context.drawCenteredTextWithShadow(textRenderer, "Drag an outlined item. Esc to finish",
                width / 2, height / 4, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        for (var entry : Hud.bounds.entrySet()) {
            int[] b = entry.getValue();
            if (click.x() >= b[0] && click.x() < b[0] + b[2] && click.y() >= b[1] && click.y() < b[1] + b[3]) {
                dragging = entry.getKey();
                dragX = (int) click.x() - b[0];
                dragY = (int) click.y() - b[1];
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging == null) return super.mouseDragged(click, offsetX, offsetY);
        Config.data.hud.put(dragging, new int[] {(int) click.x() - dragX, (int) click.y() - dragY});
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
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
