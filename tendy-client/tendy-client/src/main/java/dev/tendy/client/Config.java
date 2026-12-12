package dev.tendy.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class Config {
    public static final class Data {
        public Map<String, Boolean> enabled = new HashMap<>();
        public Map<String, Integer> keys = new HashMap<>();
        /** Dragged column positions: category -> {x, y}. */
        public Map<String, int[]> columns = new HashMap<>();
        /** Menu highlight colour, ARGB hex. */
        public String accent = "FF7B16D9";
        public double previousGamma = 0.5;
        /** Dragged HUD positions: widget name -> {x, y}. */
        public Map<String, int[]> hud = new HashMap<>();
        public int skyColour = 0x8A4FFF;
        public int worldTime = 18000;
        /** Frame limit to restore after Background FPS lowers it; 0 when not lowered. */
        public int previousMaxFps = 0;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("tendy-client.json");
    public static Data data = new Data();

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            Data loaded = GSON.fromJson(Files.readString(FILE), Data.class);
            if (loaded != null) data = loaded;
        } catch (IOException | RuntimeException e) {
            TendyClient.LOGGER.warn("Could not read config, using defaults", e);
        }
        for (Module m : Module.values()) {
            m.enabled = !m.isAction() && data.enabled.getOrDefault(m.name(), false);
            m.key = data.keys.getOrDefault(m.name(), -1);
        }
    }

    public static void save() {
        for (Module m : Module.values()) {
            data.enabled.put(m.name(), m.enabled);
            data.keys.put(m.name(), m.key);
        }
        try {
            Files.writeString(FILE, GSON.toJson(data));
        } catch (IOException e) {
            TendyClient.LOGGER.warn("Could not save config", e);
        }
    }

    public static int accent() {
        try {
            return (int) Long.parseLong(data.accent, 16);
        } catch (NumberFormatException e) {
            return 0xFF7B16D9;
        }
    }
}
