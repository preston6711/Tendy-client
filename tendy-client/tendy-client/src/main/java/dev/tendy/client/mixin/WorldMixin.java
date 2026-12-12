package dev.tendy.client.mixin;

import dev.tendy.client.Module;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public class WorldMixin {
    @Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true)
    private void tendy$noWeather(float tickProgress, CallbackInfoReturnable<Float> cir) {
        // Only the client's copy of the world; a single-player server keeps its weather.
        if (Module.NO_WEATHER.enabled && (Object) this instanceof ClientWorld) cir.setReturnValue(0.0f);
    }
}
