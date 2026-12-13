package com.danilo.client.render;

import com.danilo.client.DaniloClient;
import com.danilo.client.mixin.MinecraftClientAccessor;
import com.danilo.client.module.Modules;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/** Autoclicker do botao esquerdo e quebra de teia no botao lateral. */
public class AutoClicker {
    private static double acc = 0;
    private static int savedSlot = -1;

    /** Roda no comeco de cada tick (20 por segundo). */
    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) { acc = 0; savedSlot = -1; return; }

        boolean breaking = breakHeld(mc);
        if (!breaking && savedSlot >= 0) {          // soltou o botao lateral: volta o item
            mc.player.getInventory().selectedSlot = savedSlot;
            savedSlot = -1;
        }

        if (!Modules.AUTOCLICK.enabled || breaking || mc.currentScreen != null
                || !mc.options.attackKey.isPressed() || mc.player.isUsingItem()) { acc = 0; return; }
        if (Modules.AUTOCLICK.b("blocos") && mc.crosshairTarget != null
                && mc.crosshairTarget.getType() == HitResult.Type.BLOCK && !aimingWeb(mc)) { acc = 0; return; }

        // soma cps/20 por tick: da exatamente a quantidade escolhida a cada segundo
        acc += Modules.AUTOCLICK.f("cps") / 20.0;
        while (acc >= 1.0) {
            acc -= 1.0;
            // segurando o botao, o jogo trava 10 ticks depois de errar um golpe; libera
            ((MinecraftClientAccessor) mc).danilo$setAttackCooldown(0);
            KeyBinding.onKeyPressed(KeyBindingHelper.getBoundKeyOf(mc.options.attackKey));
            Cps.click(0);
        }
    }

    private static boolean aimingWeb(MinecraftClient mc) {
        return mc.world != null && mc.crosshairTarget instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK
                && mc.world.getBlockState(hit.getBlockPos()).isOf(Blocks.COBWEB);
    }

    /** Com o autoclicker ligado, o botao esquerdo bate na teia mas nao quebra (quebrar e so no lateral). */
    public static boolean protectWeb(MinecraftClient mc) {
        return mc.player != null && Modules.AUTOCLICK.enabled && aimingWeb(mc);
    }

    private static boolean breakHeld(MinecraftClient mc) {
        return Modules.WEB.enabled && mc.currentScreen == null && DaniloClient.breakKey.isPressed();
    }

    /** Devolve true se cuidou da quebra neste tick. */
    public static boolean breakBlock(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return false;
        if (!breakHeld(mc) || mc.player.isUsingItem()) return false;
        HitResult hr = mc.player.raycast(mc.interactionManager.getReachDistance(), 1f, false);
        if (!(hr instanceof BlockHitResult hit) || hr.getType() != HitResult.Type.BLOCK) return false;
        BlockState state = mc.world.getBlockState(hit.getBlockPos());
        if (state.isAir()) return false;

        if (Modules.WEB.b("ferramenta")) {
            int best = mc.player.getInventory().selectedSlot;
            float speed = mc.player.getInventory().getStack(best).getMiningSpeedMultiplier(state);
            for (int i = 0; i < 9; i++) {
                float s = mc.player.getInventory().getStack(i).getMiningSpeedMultiplier(state);
                if (s > speed) { speed = s; best = i; }
            }
            if (best != mc.player.getInventory().selectedSlot) {
                if (savedSlot < 0) savedSlot = mc.player.getInventory().selectedSlot;
                mc.player.getInventory().selectedSlot = best;
            }
        }
        if (mc.interactionManager.updateBlockBreakingProgress(hit.getBlockPos(), hit.getSide())) {
            mc.particleManager.addBlockBreakingParticles(hit.getBlockPos(), hit.getSide());
            mc.player.swingHand(Hand.MAIN_HAND);
        }
        return true;
    }
}
