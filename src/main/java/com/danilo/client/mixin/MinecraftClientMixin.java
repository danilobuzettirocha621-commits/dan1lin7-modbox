package com.danilo.client.mixin;

import com.danilo.client.render.AutoClicker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    /** Segurando o botao lateral: quebra o bloco da mira (mesmo com alguem na frente). */
    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void danilo$web(boolean breaking, CallbackInfo ci) {
        MinecraftClient mc = (MinecraftClient) (Object) this;
        if (AutoClicker.breakBlock(mc)) { ci.cancel(); return; }
        if (AutoClicker.protectWeb(mc)) {
            if (mc.interactionManager != null) mc.interactionManager.cancelBlockBreaking();
            ci.cancel();
        }
    }

    /** Clique na teia: so a animacao, sem comecar a quebrar. */
    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void danilo$hitWeb(CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient mc = (MinecraftClient) (Object) this;
        if (!AutoClicker.protectWeb(mc)) return;
        mc.player.swingHand(Hand.MAIN_HAND);
        cir.setReturnValue(false);
    }
}
