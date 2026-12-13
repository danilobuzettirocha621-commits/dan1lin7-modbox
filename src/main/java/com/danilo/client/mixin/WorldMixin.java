package com.danilo.client.mixin;

import com.danilo.client.module.Modules;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public class WorldMixin {
    /** Tira a chuva so da sua tela (o servidor continua igual). */
    @Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true, require = 0)
    private void danilo$rain(float delta, CallbackInfoReturnable<Float> cir) {
        if (Modules.NORAIN.enabled && ((World) (Object) this).isClient()) cir.setReturnValue(0f);
    }

    @Inject(method = "getThunderGradient", at = @At("HEAD"), cancellable = true, require = 0)
    private void danilo$thunder(float delta, CallbackInfoReturnable<Float> cir) {
        if (Modules.NORAIN.enabled && ((World) (Object) this).isClient()) cir.setReturnValue(0f);
    }
}
