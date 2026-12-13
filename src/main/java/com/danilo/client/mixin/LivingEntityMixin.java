package com.danilo.client.mixin;

import com.danilo.client.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    /** Velocidade da animacao do swing (so visual, so o seu personagem). */
    @Inject(method = "getHandSwingDuration", at = @At("HEAD"), cancellable = true, require = 0)
    private void danilo$swing(CallbackInfoReturnable<Integer> cir) {
        if (Modules.SWING.enabled && (Object) this == MinecraftClient.getInstance().player)
            cir.setReturnValue(Modules.SWING.i("duracao"));
    }
}
