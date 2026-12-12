package dev.tendy.client.mixin;

import dev.tendy.client.Config;
import dev.tendy.client.Module;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRendering.class)
public class SkyRenderingMixin {
    @Inject(method = "updateRenderState", at = @At("TAIL"))
    private void tendy$skyColour(ClientWorld world, float tickProgress, Camera camera, SkyRenderState state,
                                 CallbackInfo ci) {
        if (Module.SKY.enabled && world.getRegistryKey() == World.OVERWORLD) {
            state.skyColor = 0xFF000000 | Config.data.skyColour;
        }
    }
}
