package dev.tendy.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Hud {
    private static final int WHITE = 0xFFFFFFFF;
    private static final int PANEL = 0x90000000;
    private static final EquipmentSlot[] ARMOUR =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Where each widget was last drawn: {x, y, width, height}. Used by the HUD editor. */
    public static final Map<String, int[]> bounds = new LinkedHashMap<>();
    private static List<String> info = List.of();
    private static List<String> effects = List.of();
    private static final Deque<Long> leftClicks = new ArrayDeque<>();
    private static final Deque<Long> rightClicks = new ArrayDeque<>();
    private static boolean leftWasDown;
    private static boolean rightWasDown;
    private static BlockPos deathPos;
    private static String deathDimension;

    static void register() {
        HudElementRegistry.addLast(Identifier.of("tendy", "hud"), (context, tickCounter) -> render(context));
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (context, tickCounter) -> {
            if (Module.CROSSHAIR.enabled) crosshair(context);
            else vanilla.render(context, tickCounter);
        });
    }

    private static void crosshair(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!client.options.getPerspective().isFirstPerson()) return;
        int x = context.getScaledWindowWidth() / 2;
        int y = context.getScaledWindowHeight() / 2;
        int colour = Config.accent();
        context.fill(x - 6, y, x - 2, y + 1, colour);
        context.fill(x + 3, y, x + 7, y + 1, colour);
        context.fill(x, y - 6, x + 1, y - 2, colour);
        context.fill(x, y + 3, x + 1, y + 7, colour);
    }

    /** Builds the HUD text once per tick rather than on every frame. */
    static void update(MinecraftClient client) {
        List<String> lines = new ArrayList<>();
        if (Module.FPS.enabled) lines.add("FPS: " + client.getCurrentFps());
        if (Module.PING.enabled && client.getNetworkHandler() != null) {
            PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            if (entry != null) lines.add("Ping: " + entry.getLatency() + " ms");
        }
        if (Module.COORDS.enabled) {
            lines.add(String.format("XYZ: %.1f %.1f %.1f (%s)", client.player.getX(), client.player.getY(),
                    client.player.getZ(), client.player.getHorizontalFacing().asString()));
        }
        if (Module.TOTEMS.enabled) lines.add("Totems: " + countTotems(client));
        if (Module.CPS.enabled) lines.add("CPS: " + leftClicks.size() + " | " + rightClicks.size());
        if (Module.COMBO.enabled && client.isInSingleplayer()) {
            lines.add("Combo: " + Practice.combo + " (best " + Practice.best + ")");
            lines.add("Last hit charge: " + Practice.lastCharge + "%");
        }
        if (Module.SATURATION.enabled) {
            var hunger = client.player.getHungerManager();
            lines.add(String.format("Food: %d/20  Saturation: %.1f",
                    hunger.getFoodLevel(), hunger.getSaturationLevel()));
        }
        if (Module.BLOCK_INFO.enabled && client.crosshairTarget instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK) {
            var block = client.world.getBlockState(hit.getBlockPos()).getBlock();
            lines.add("Block: " + block.getName().getString());
        }
        if (Module.LIGHT.enabled) {
            lines.add("Block light: " + client.world.getLightLevel(LightType.BLOCK, client.player.getBlockPos()));
        }
        // Remembered even while the module is off, so it can be turned on after respawning.
        if (client.player.isDead()) {
            deathPos = client.player.getBlockPos();
            deathDimension = client.world.getRegistryKey().getValue().getPath();
        }
        if (Module.DEATH_POINT.enabled && deathPos != null) {
            lines.add(String.format("Died at %d %d %d (%s)",
                    deathPos.getX(), deathPos.getY(), deathPos.getZ(), deathDimension));
        }
        info = lines;

        List<String> active = new ArrayList<>();
        if (Module.POTIONS.enabled) {
            for (StatusEffectInstance effect : client.player.getStatusEffects()) {
                int seconds = effect.getDuration() / 20;
                String time = effect.isInfinite() ? "\u221e" : String.format("%d:%02d", seconds / 60, seconds % 60);
                active.add(effect.getEffectType().value().getName().getString()
                        + (effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "") + " " + time);
            }
        }
        effects = active;
    }

    private static void countClicks(MinecraftClient client) {
        long now = System.currentTimeMillis();
        boolean left = client.options.attackKey.isPressed();
        boolean right = client.options.useKey.isPressed();
        if (left && !leftWasDown) leftClicks.add(now);
        if (right && !rightWasDown) rightClicks.add(now);
        leftWasDown = left;
        rightWasDown = right;
        while (!leftClicks.isEmpty() && now - leftClicks.peek() > 1000) leftClicks.remove();
        while (!rightClicks.isEmpty() && now - rightClicks.peek() > 1000) rightClicks.remove();
    }

    /** Returns the widget's top-left corner, kept on screen, and records its bounds. */
    private static int[] place(DrawContext context, String name, int x, int y, int width, int height) {
        int[] saved = Config.data.hud.get(name);
        if (saved != null) {
            x = saved[0];
            y = saved[1];
        }
        x = Math.max(0, Math.min(x, context.getScaledWindowWidth() - width));
        y = Math.max(0, Math.min(y, context.getScaledWindowHeight() - height));
        bounds.put(name, new int[] {x, y, width, height});
        return new int[] {x, y};
    }

    private static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        bounds.clear();
        if (client.player == null || client.options.hudHidden) return;
        countClicks(client);

        int screenWidth = context.getScaledWindowWidth();
        int screenHeight = context.getScaledWindowHeight();

        if (!info.isEmpty()) textBlock(context, "Info", info, 4, 4);
        if (!effects.isEmpty()) textBlock(context, "Potions", effects, screenWidth, 56);
        if (Module.ARMOUR.enabled) {
            int[] at = place(context, "Armour", screenWidth / 2 + 98, screenHeight - 28, 102, 28);
            armour(context, client, at[0], at[1]);
        }
        if (Module.KEYSTROKES.enabled) {
            int[] at = place(context, "Keystrokes", 4, screenHeight / 2, 58, 78);
            keystrokes(context, client, at[0], at[1]);
        }
        if (Module.SPOTIFY.enabled) lyrics(context, client, screenWidth, screenHeight);
    }

    private static void textBlock(DrawContext context, String name, List<String> lines, int x, int y) {
        var font = MinecraftClient.getInstance().textRenderer;
        int width = 0;
        for (String line : lines) width = Math.max(width, font.getWidth(line) + 4);
        int[] at = place(context, name, x, y, width, lines.size() * 12);
        int lineY = at[1] + 2;
        for (String line : lines) {
            context.fill(at[0], lineY - 2, at[0] + font.getWidth(line) + 4, lineY + 10, PANEL);
            context.drawTextWithShadow(font, line, at[0] + 2, lineY, WHITE);
            lineY += 12;
        }
    }

    private static void lyrics(DrawContext context, MinecraftClient client, int screenWidth, int screenHeight) {
        var font = client.textRenderer;
        int width = 220;
        int[] at = place(context, "Lyrics", (screenWidth - width) / 2, screenHeight - 110, width, 46);
        context.fill(at[0], at[1], at[0] + width, at[1] + 46, PANEL);
        context.fill(at[0], at[1], at[0] + 1, at[1] + 46, Config.accent());

        Spotify.Track track = Spotify.track;
        List<Spotify.Line> lines = Spotify.lyrics;
        String previous = "";
        String current = Spotify.status;
        String next = "";
        if (track != null && !lines.isEmpty()) {
            long now = track.now();
            int index = -1;
            while (index + 1 < lines.size() && lines.get(index + 1).timeMs() <= now) index++;
            previous = index > 0 ? lines.get(index - 1).text() : "";
            current = index >= 0 ? lines.get(index).text() : track.artist() + " - " + track.title();
            next = index + 1 < lines.size() ? lines.get(index + 1).text() : "";
        } else if (track != null) {
            previous = track.artist() + " - " + track.title();
        }
        int centre = at[0] + width / 2;
        context.drawCenteredTextWithShadow(font, font.trimToWidth(previous, width - 8), centre, at[1] + 5, 0xFF999999);
        context.drawCenteredTextWithShadow(font, font.trimToWidth(current, width - 8), centre, at[1] + 19, WHITE);
        context.drawCenteredTextWithShadow(font, font.trimToWidth(next, width - 8), centre, at[1] + 33, 0xFF999999);
    }

    private static int countTotems(MinecraftClient client) {
        var inventory = client.player.getInventory();
        int count = 0;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isOf(Items.TOTEM_OF_UNDYING)) count += stack.getCount();
        }
        return count;
    }

    private static void armour(DrawContext context, MinecraftClient client, int x, int y) {
        for (EquipmentSlot slot : ARMOUR) {
            ItemStack stack = client.player.getEquippedStack(slot);
            if (stack.isEmpty()) continue;
            context.drawItem(stack, x, y);
            if (stack.isDamageable()) {
                int percent = 100 * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage();
                int colour = percent > 50 ? 0xFF55FF55 : percent > 20 ? 0xFFFFFF55 : 0xFFFF5555;
                context.drawCenteredTextWithShadow(client.textRenderer, percent + "%", x + 8, y + 18, colour);
            }
            x += 26;
        }
    }

    private static void keystrokes(DrawContext context, MinecraftClient client, int left, int top) {
        var o = client.options;
        key(context, "W", o.forwardKey, left + 20, top, 18);
        key(context, "A", o.leftKey, left, top + 20, 18);
        key(context, "S", o.backKey, left + 20, top + 20, 18);
        key(context, "D", o.rightKey, left + 40, top + 20, 18);
        key(context, "LMB", o.attackKey, left, top + 40, 28);
        key(context, "RMB", o.useKey, left + 30, top + 40, 28);
        key(context, "SPACE", o.jumpKey, left, top + 60, 58);
    }

    private static void key(DrawContext context, String name, KeyBinding binding, int x, int y, int width) {
        context.fill(x, y, x + width, y + 18, binding.isPressed() ? Config.accent() : PANEL);
        context.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, name,
                x + width / 2, y + 5, WHITE);
    }
}
