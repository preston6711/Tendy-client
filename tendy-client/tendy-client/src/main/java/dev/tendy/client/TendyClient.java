package dev.tendy.client;

import dev.tendy.client.gui.ClickGuiScreen;
import dev.tendy.client.gui.HudEditorScreen;
import dev.tendy.client.gui.WorldSettingsScreen;
import dev.tendy.client.gui.ReactionScreen;
import dev.tendy.client.mixin.SimpleOptionAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumSet;
import java.util.Set;

public class TendyClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("Tendy Client");
    private static final double FULLBRIGHT_GAMMA = 15.0;

    public static KeyBinding menuKey;
    public static KeyBinding zoomKey;

    private final Set<Module> held = EnumSet.noneOf(Module.class);
    private boolean sprintForced;

    @Override
    public void onInitializeClient() {
        Config.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("tendy", "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.tendy.menu", GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        zoomKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.tendy.zoom", GLFW.GLFW_KEY_C, category));

        Hud.register();

        ClientTickEvents.START_CLIENT_TICK.register(this::tick);

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if (Module.FULLBRIGHT.enabled && gamma(client) > 1.0) {
                setGamma(client, Config.data.previousGamma);
                client.options.write();
            }
            restoreMaxFps(client);
            Spotify.stop();
            Config.save();
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            // Practice stats only count in single-player.
            if (player == client.player && client.isInSingleplayer()
                    && entity instanceof LivingEntity && !player.isSpectator()) {
                Practice.onHit(player.getAttackCooldownProgress(0.5f));
            }
            return ActionResult.PASS;
        });
    }

    private void tick(MinecraftClient client) {
        while (menuKey.wasPressed()) {
            if (client.currentScreen == null) client.setScreen(new ClickGuiScreen());
        }
        Spotify.sync(Module.SPOTIFY.enabled);
        applyBackgroundFps(client);
        if (client.player == null) return;

        pollModuleKeys(client);
        applyFullbright(client);
        applyToggleSprint(client);
        Practice.tick(client);
        Hud.update(client);
    }

    private void pollModuleKeys(MinecraftClient client) {
        for (Module m : Module.values()) {
            boolean down = m.key >= 0 && InputUtil.isKeyPressed(client.getWindow(), m.key);
            if (down && held.add(m) && client.currentScreen == null) {
                activate(client, m);
            } else if (!down) {
                held.remove(m);
            }
        }
    }

    public static void activate(MinecraftClient client, Module m) {
        if (m == Module.REACTION) {
            client.setScreen(new ReactionScreen());
        } else if (m == Module.RESET_LAYOUT) {
            Config.data.columns.clear();
            Config.data.hud.clear();
        } else if (m == Module.EDIT_HUD) {
            client.setScreen(new HudEditorScreen());
        } else if (m == Module.WORLD_SETTINGS) {
            client.setScreen(new WorldSettingsScreen());
        } else {
            m.enabled = !m.enabled;
        }
        Config.save();
    }

    private void applyBackgroundFps(MinecraftClient client) {
        if (Module.BACKGROUND_FPS.enabled && !client.isWindowFocused()) {
            if (Config.data.previousMaxFps == 0) {
                Config.data.previousMaxFps = client.options.getMaxFps().getValue();
                Config.save();
                client.options.getMaxFps().setValue(10);
            }
        } else {
            restoreMaxFps(client);
        }
    }

    private static void restoreMaxFps(MinecraftClient client) {
        if (Config.data.previousMaxFps == 0) return;
        client.options.getMaxFps().setValue(Config.data.previousMaxFps);
        Config.data.previousMaxFps = 0;
        client.options.write();
        Config.save();
    }

    private static double gamma(MinecraftClient client) {
        return client.options.getGamma().getValue();
    }

    @SuppressWarnings("unchecked")
    private static void setGamma(MinecraftClient client, double value) {
        // setValue() rejects anything above 1.0, so write the field directly.
        ((SimpleOptionAccessor<Double>) (Object) client.options.getGamma()).tendy$setRawValue(value);
    }

    private void applyFullbright(MinecraftClient client) {
        if (Module.FULLBRIGHT.enabled) {
            if (gamma(client) != FULLBRIGHT_GAMMA) {
                if (gamma(client) <= 1.0) {
                    Config.data.previousGamma = gamma(client);
                    Config.save();
                }
                setGamma(client, FULLBRIGHT_GAMMA);
            }
        } else if (gamma(client) > 1.0) {
            setGamma(client, Config.data.previousGamma);
        }
    }

    private void applyToggleSprint(MinecraftClient client) {
        // If Minecraft's own sprint mode is already "Toggle", leave it alone.
        boolean force = Module.TOGGLE_SPRINT.enabled && !client.options.getSprintToggled().getValue();
        if (force) {
            client.options.sprintKey.setPressed(true);
            sprintForced = true;
        } else if (sprintForced) {
            client.options.sprintKey.setPressed(false);
            sprintForced = false;
        }
    }
}
