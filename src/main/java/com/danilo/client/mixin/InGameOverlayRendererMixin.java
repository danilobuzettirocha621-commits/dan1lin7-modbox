package com.danilo.client.mixin;

import com.danilo.client.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameOverlayRenderer.class)
public class InGameOverlayRendererMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"), require = 0)
    private static void danilo$firePre(MinecraftClient client, MatrixStack matrices, CallbackInfo ci) {
        matrices.push();
        if (Modules.LOWFIRE.enabled) matrices.translate(0, -Modules.LOWFIRE.f("baixar"), 0);
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"), require = 0)
    private static void danilo$firePost(MinecraftClient client, MatrixStack matrices, CallbackInfo ci) {
        matrices.pop();
    }
}
