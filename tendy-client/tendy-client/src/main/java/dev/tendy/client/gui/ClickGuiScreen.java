package dev.tendy.client.gui;

import dev.tendy.client.Config;
import dev.tendy.client.Module;
import dev.tendy.client.TendyClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ClickGuiScreen extends Screen {
    private static final int HEADER = 16;
    private static final int ROW = 15;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int PANEL = 0xD0000000;
    private static final int HOVER = 0x20FFFFFF;

    private final Map<String, List<Module>> columns = new LinkedHashMap<>();
    private String dragging;
    private int dragX;
    private int dragY;
    private Module binding;

    public ClickGuiScreen() {
        super(Text.literal("Tendy Client"));
        for (Module m : Module.values()) {
            columns.computeIfAbsent(m.category, k -> new ArrayList<>()).add(m);
        }
    }

    private int spacing() {
        return Math.min(115, (width - 8) / columns.size());
    }

    private int columnWidth() {
        return spacing() - 6;
    }

    private int[] position(String category) {
        int[] saved = Config.data.columns.get(category);
        if (saved != null) {
            return new int[] {clamp(saved[0], width - columnWidth()), clamp(saved[1], height - HEADER)};
        }
        int index = new ArrayList<>(columns.keySet()).indexOf(category);
        int left = (width - spacing() * columns.size()) / 2 + 3;
        return new int[] {left + index * spacing(), 6};
    }

    private static int clamp(int value, int max) {
        return Math.max(0, Math.min(value, max));
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x60000000);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int w = columnWidth();
        int accent = Config.accent();
        for (var column : columns.entrySet()) {
            int[] pos = position(column.getKey());
            int x = pos[0];
            int y = pos[1];
            int bottom = y + HEADER + column.getValue().size() * ROW;

            context.fill(x, y, x + w, bottom, PANEL);
            context.drawCenteredTextWithShadow(textRenderer, column.getKey(), x + w / 2, y + 4, WHITE);
            context.fill(x, y + HEADER - 1, x + w, y + HEADER, accent);
            context.fill(x, y + HEADER, x + 1, bottom, accent);

            int rowY = y + HEADER;
            for (Module m : column.getValue()) {
                if (inside(mouseX, mouseY, x, rowY, w, ROW)) context.fill(x + 1, rowY, x + w, rowY + ROW, HOVER);
                String label = m == binding ? "Press a key..." : m.label;
                context.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, rowY + 4,
                        m.enabled ? accent : WHITE);
                if (m != binding && m.key >= 0 && inside(mouseX, mouseY, x, rowY, w, ROW)) {
                    String key = InputUtil.Type.KEYSYM.createFromCode(m.key).getLocalizedText().getString();
                    context.drawCenteredTextWithShadow(textRenderer, "Key: " + key,
                            width / 2, height - 24, WHITE);
                }
                rowY += ROW;
            }
        }
        context.drawCenteredTextWithShadow(textRenderer,
                "Left-click: toggle   Right-click: keybind   Drag a title to move",
                width / 2, height - 12, 0xFFAAAAAA);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int w = columnWidth();
        for (var column : columns.entrySet()) {
            int[] pos = position(column.getKey());
            if (inside(click.x(), click.y(), pos[0], pos[1], w, HEADER)) {
                dragging = column.getKey();
                dragX = (int) click.x() - pos[0];
                dragY = (int) click.y() - pos[1];
                return true;
            }
            int rowY = pos[1] + HEADER;
            for (Module m : column.getValue()) {
                if (inside(click.x(), click.y(), pos[0], rowY, w, ROW)) {
                    if (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) binding = m;
                    else if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) TendyClient.activate(client, m);
                    return true;
                }
                rowY += ROW;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging == null) return super.mouseDragged(click, offsetX, offsetY);
        Config.data.columns.put(dragging, new int[] {(int) click.x() - dragX, (int) click.y() - dragY});
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (binding != null) {
            // Escape clears the keybind.
            binding.key = input.key() == GLFW.GLFW_KEY_ESCAPE ? -1 : input.key();
            binding = null;
            Config.save();
            return true;
        }
        if (TendyClient.menuKey.matchesKey(input)) {
            close();
            return true;
        }
        return super.keyPressed(input);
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
