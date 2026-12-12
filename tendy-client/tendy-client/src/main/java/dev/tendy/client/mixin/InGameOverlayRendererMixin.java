package dev.tendy.client.mixin;

import dev.tendy.client.Module;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameOverlayRenderer.class)
public class InGameOverlayRendererMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"))
    private static void tendy$lowerFire(MatrixStack matrices, VertexConsumerProvider consumers, Sprite sprite,
                                        CallbackInfo ci) {
        matrices.push();
        if (Module.LOW_FIRE.enabled) matrices.translate(0.0f, -0.25f, 0.0f);
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void tendy$restoreFire(MatrixStack matrices, VertexConsumerProvider consumers, Sprite sprite,
                                          CallbackInfo ci) {
        matrices.pop();
    }
}
