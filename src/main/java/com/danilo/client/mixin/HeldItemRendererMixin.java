package com.danilo.client.mixin;

import com.danilo.client.module.Module;
import com.danilo.client.module.Modules;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void danilo$pre(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                            float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                            VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        matrices.push();
        Module m = Modules.VIEWMODEL;
        if (!m.enabled) return;
        boolean off = hand == Hand.OFF_HAND;
        if (off && !m.b("esquerda")) return;
        float side = off ? -1f : 1f;
        matrices.translate(m.f("x") * side, m.f("y"), m.f("z"));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(m.f("rx")));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(m.f("ry") * side));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(m.f("rz") * side));
        float s = m.f("escala");
        matrices.scale(s, s, s);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void danilo$post(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                             float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                             VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        matrices.pop();
    }
}
