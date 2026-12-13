package com.danilo.client.render;

import com.danilo.client.module.Module;
import com.danilo.client.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;

import java.lang.reflect.Field;

/** Troca a cor do flash que aparece no corpo de quem leva dano (so no seu jogo). */
public class HitColor {
    private static Field field;
    private static boolean searched;
    private static int lastKey = -1;       // -1 = padrao do jogo (vermelho)

    public static void tick(MinecraftClient mc) {
        Module m = Modules.HITCOLOR;
        int key = m.enabled ? ((m.i("a") << 24) ^ (m.i("r") << 16) ^ (m.i("g") << 8) ^ m.i("b")) | 1 : -1;
        if (key == lastKey) return;
        try {
            OverlayTexture ot = mc.gameRenderer.getOverlayTexture();
            if (!searched) {
                searched = true;
                // procura pelo tipo (o nome do campo muda de versao para versao)
                for (Field f : OverlayTexture.class.getDeclaredFields()) {
                    if (f.getType() == NativeImageBackedTexture.class) { f.setAccessible(true); field = f; }
                }
            }
            if (field == null) { lastKey = key; return; }
            NativeImageBackedTexture tex = (NativeImageBackedTexture) field.get(ot);
            NativeImage img = tex.getImage();
            if (img == null) return;
            int a = 178, r = 255, g = 0, b = 0;
            if (m.enabled) { a = m.i("a"); r = m.i("r"); g = m.i("g"); b = m.i("b"); }
            int abgr = (a << 24) | (b << 16) | (g << 8) | r;
            for (int y = 0; y < 8; y++)
                for (int x = 0; x < 16; x++) img.setColor(x, y, abgr);
            tex.upload();
            lastKey = key;
        } catch (Throwable t) {
            lastKey = key;
        }
    }
}
