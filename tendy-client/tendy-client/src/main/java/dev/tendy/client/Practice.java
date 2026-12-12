package dev.tendy.client;

import net.minecraft.client.MinecraftClient;

/** Single-player hit and combo statistics. It only observes; it never clicks or aims. */
public final class Practice {
    private static final long COMBO_TIMEOUT_MS = 3000;

    public static int combo;
    public static int best;
    public static int lastCharge;
    private static long lastHit;

    static void onHit(float charge) {
        combo++;
        best = Math.max(best, combo);
        lastCharge = Math.round(charge * 100);
        lastHit = System.currentTimeMillis();
    }

    static void tick(MinecraftClient client) {
        boolean wasHurt = client.player.hurtTime > 0;
        if (wasHurt || System.currentTimeMillis() - lastHit > COMBO_TIMEOUT_MS) combo = 0;
    }
}
