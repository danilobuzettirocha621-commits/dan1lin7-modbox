package com.danilo.client.mixin;

import com.danilo.client.render.Zoom;
import com.danilo.client.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void danilo$zoom(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Double> cir) {
        if (!changingFov) return;
        double v = cir.getReturnValueD();
        // FOV fixo: ignora o aumento de FOV de sprint, velocidade e pocoes
        if (Modules.FOVFIX.enabled) v = MinecraftClient.getInstance().options.getFov().getValue();
        float f = Zoom.factor();
        if (f > 1.0001f) v = v / f;
        if (v != cir.getReturnValueD()) cir.setReturnValue(v);
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void danilo$noHurtTilt(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (Modules.NOHURT.enabled) ci.cancel();
    }
}
