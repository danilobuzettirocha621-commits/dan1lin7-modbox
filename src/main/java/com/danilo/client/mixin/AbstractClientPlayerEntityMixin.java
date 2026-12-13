package com.danilo.client.mixin;

import com.danilo.client.module.Modules;
import com.danilo.client.render.CapeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
public class AbstractClientPlayerEntityMixin {
    /** Troca a capa so do seu proprio personagem. */
    @Inject(method = "getCapeTexture", at = @At("HEAD"), cancellable = true, require = 0)
    private void danilo$cape(CallbackInfoReturnable<Identifier> cir) {
        if (!Modules.CAPE.enabled) return;
        if ((Object) this != MinecraftClient.getInstance().player) return;
        CapeManager.Cape c = CapeManager.current();
        if (c != null) cir.setReturnValue(c.tex);
    }

    @Inject(method = "canRenderCapeTexture", at = @At("HEAD"), cancellable = true, require = 0)
    private void danilo$canCape(CallbackInfoReturnable<Boolean> cir) {
        if (Modules.CAPE.enabled && (Object) this == MinecraftClient.getInstance().player) cir.setReturnValue(true);
    }
}
