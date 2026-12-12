package dev.tendy.client.mixin;

import dev.tendy.client.Module;
import dev.tendy.client.TendyClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void tendy$zoom(Camera camera, float tickProgress, boolean changingFov,
                            CallbackInfoReturnable<Float> cir) {
        if (changingFov && Module.ZOOM.enabled && TendyClient.zoomKey.isPressed()) {
            cir.setReturnValue(cir.getReturnValueF() / 4.0f);
        }
    }
}
