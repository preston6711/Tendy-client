package dev.tendy.client;

public enum Module {
    FPS("HUD", "FPS"),
    PING("HUD", "Ping"),
    COORDS("HUD", "Coordinates"),
    ARMOUR("HUD", "Armour HUD"),
    POTIONS("HUD", "Potion Timers"),
    TOTEMS("HUD", "Totem Count"),
    KEYSTROKES("HUD", "Keystrokes"),
    CPS("HUD", "CPS"),
    SPOTIFY("HUD", "Spotify Lyrics"),
    SATURATION("HUD", "Saturation"),
    BLOCK_INFO("HUD", "Block Info"),
    LIGHT("HUD", "Light Level"),
    DEATH_POINT("HUD", "Death Point"),
    EDIT_HUD("HUD", "Move HUD"),

    ZOOM("Camera", "Zoom"),
    FULLBRIGHT("Camera", "Fullbright"),
    LOW_FIRE("Camera", "Low Fire"),
    LOW_SHIELD("Camera", "Low Shield"),

    SKY("World", "Sky Colour"),
    TIME("World", "Time Changer"),
    NO_WEATHER("World", "No Weather"),
    WORLD_SETTINGS("World", "Colour & Time"),

    TOGGLE_SPRINT("QoL", "Toggle Sprint"),
    CROSSHAIR("QoL", "Crosshair"),

    BACKGROUND_FPS("QoL", "Background FPS"),
    COMBO("QoL", "Combo Counter"),
    REACTION("QoL", "Reaction Test"),

    RESET_LAYOUT("Client", "Reset Layout");

    public final String category;
    public final String label;
    public boolean enabled;
    /** GLFW key code, or -1 for no keybind. */
    public int key = -1;

    Module(String category, String label) {
        this.category = category;
        this.label = label;
    }

    /** Actions run once when clicked instead of staying on. */
    public boolean isAction() {
        return this == REACTION || this == EDIT_HUD || this == WORLD_SETTINGS || this == RESET_LAYOUT;
    }
}
