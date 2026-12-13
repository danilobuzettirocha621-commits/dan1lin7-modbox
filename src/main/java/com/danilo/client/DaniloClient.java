package com.danilo.client;

import com.danilo.client.gui.HudEditorScreen;
import com.danilo.client.module.AutoText;
import com.danilo.client.module.Config;
import com.danilo.client.module.Modules;
import com.danilo.client.module.Profiles;
import com.danilo.client.render.AutoClicker;
import com.danilo.client.render.BlockOutline;
import com.danilo.client.render.CapeManager;
import com.danilo.client.render.Combat;
import com.danilo.client.render.Cosmetics;
import com.danilo.client.render.HitColor;
import com.danilo.client.render.HudRender;
import com.danilo.client.render.WorldRender;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class DaniloClient implements ClientModInitializer {
    public static KeyBinding openMenu;
    public static KeyBinding zoomKey;
    public static KeyBinding nextProfile, prevProfile;
    public static KeyBinding breakKey;
    private static Boolean savedBob = null;

    @Override
    public void onInitializeClient() {
        Config.load();
        AutoText.load();
        openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.danilo.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "key.categories.danilo"));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.danilo.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.categories.danilo"));

        nextProfile = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.danilo.next_profile", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "key.categories.danilo"));
        prevProfile = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.danilo.prev_profile", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "key.categories.danilo"));
        // botao lateral de cima do mouse (da para trocar em Opcoes > Controles)
        breakKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.danilo.break", InputUtil.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_5, "key.categories.danilo"));
        Combat.init();
        ClientTickEvents.START_CLIENT_TICK.register(AutoClicker::tick);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new HudEditorScreen(null));
            }
            while (nextProfile.wasPressed()) switchProfile(client, 1);
            while (prevProfile.wasPressed()) switchProfile(client, -1);
            Cosmetics.tick(client);
            Combat.tick(client);
            HitColor.tick(client);
            tickFeatures(client);
            AutoText.tick(client);
        });

        WorldRenderEvents.AFTER_ENTITIES.register(WorldRender::render);
        WorldRenderEvents.BLOCK_OUTLINE.register(BlockOutline::on);
        HudRenderCallback.EVENT.register((ctx, td) -> {
            // no editor, a propria tela desenha o HUD por cima do escurecido
            if (!(MinecraftClient.getInstance().currentScreen instanceof HudEditorScreen)) HudRender.render(ctx, td);
        });
    }

    private static void switchProfile(MinecraftClient c, int dir) {
        if (c.player == null) return;
        String n = Profiles.cycle(dir);
        c.inGameHud.setOverlayMessage(Text.literal(n == null ? "Nenhum profile salvo" : "Profile: " + n), false);
    }

    private static void tickFeatures(MinecraftClient c) {
        if (c.player == null || c.world == null) return;

        // sprint automatico
        if (Modules.SPRINT.enabled && c.options.forwardKey.isPressed() && !c.player.isSneaking()
                && !c.player.horizontalCollision && !c.player.isUsingItem()
                && c.player.getHungerManager().getFoodLevel() > 6) {
            c.player.setSprinting(true);
        }

        // sem balanco ao andar
        if (Modules.NOBOB.enabled) {
            if (savedBob == null) savedBob = c.options.getBobView().getValue();
            c.options.getBobView().setValue(false);
        } else if (savedBob != null) {
            c.options.getBobView().setValue(savedBob);
            savedBob = null;
        }

        // hora do dia (so visual, no seu cliente)
        if (Modules.TIME.enabled) {
            int idx = Math.max(0, Math.min(Modules.TIME_VALUES.length - 1, Modules.TIME.i("periodo")));
            c.world.setTimeOfDay(Modules.TIME_VALUES[idx]);
        }
    }
}
