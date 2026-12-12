package dev.tendy.client.mixin;

import dev.tendy.client.Config;
import dev.tendy.client.Module;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Changes the time of day you see. The server's time is untouched. */
@Mixin(ClientWorld.class)
public class ClientWorldMixin {
    @ModifyVariable(method = "setTime", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private long tendy$timeOfDay(long timeOfDay) {
        return Module.TIME.enabled ? Config.data.worldTime : timeOfDay;
    }

    @ModifyVariable(method = "setTime", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean tendy$freezeTime(boolean shouldTick) {
        return !Module.TIME.enabled && shouldTick;
    }
}
