package dev.tendy.client.mixin;

import dev.tendy.client.Config;
import dev.tendy.client.Module;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tints the horizon to match the sky. Water, lava and powder snow are left alone. */
@Mixin(FogRenderer.class)
public class FogRendererMixin {
    @Inject(method = "getFogColor", at = @At("RETURN"))
    private void tendy$horizonColour(Camera camera, float tickProgress, ClientWorld world, int viewDistance,
                                     float skyDarkness, CallbackInfoReturnable<Vector4f> cir) {
        if (!Module.SKY.enabled || world.getRegistryKey() != World.OVERWORLD) return;
        CameraSubmersionType type = camera.getSubmersionType();
        if (type == CameraSubmersionType.WATER || type == CameraSubmersionType.LAVA
                || type == CameraSubmersionType.POWDER_SNOW) return;
        int rgb = Config.data.skyColour;
        Vector4f colour = cir.getReturnValue();
        colour.set((rgb >> 16 & 0xFF) / 255f, (rgb >> 8 & 0xFF) / 255f, (rgb & 0xFF) / 255f, colour.w);
    }
}
