package com.danilo.client.module;

import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Auto Texto: uma tecla manda uma mensagem ou comando no chat (uma vez por aperto). */
public class AutoText {
    public static final int SLOTS = 8;

    public static class Entry {
        public int key = -1;
        public String text = "";
    }

    public static final List<Entry> LIST = new ArrayList<>();
    private static final boolean[] wasDown = new boolean[SLOTS];
    private static long lastSend = 0;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("danilo-autotexto.json");

    public static void load() {
        LIST.clear();
        try {
            if (Files.exists(FILE)) {
                List<Entry> saved = Config.GSON.fromJson(Files.readString(FILE), new TypeToken<List<Entry>>() {}.getType());
                if (saved != null) for (Entry e : saved) if (e != null && LIST.size() < SLOTS) {
                    if (e.text == null) e.text = "";
                    LIST.add(e);
                }
            }
        } catch (Exception ex) {
            System.err.println("[DaniloClient] erro ao ler auto texto: " + ex);
        }
        while (LIST.size() < SLOTS) LIST.add(new Entry());
    }

    public static void save() {
        try {
            Files.writeString(FILE, Config.GSON.toJson(LIST));
        } catch (Exception ex) {
            System.err.println("[DaniloClient] erro ao salvar auto texto: " + ex);
        }
    }

    public static void tick(MinecraftClient mc) {
        long window = mc.getWindow().getHandle();
        for (int i = 0; i < LIST.size() && i < SLOTS; i++) {
            Entry e = LIST.get(i);
            boolean down = e.key >= 32 && InputUtil.isKeyPressed(window, e.key);
            boolean pressed = down && !wasDown[i];
            wasDown[i] = down;
            if (!pressed || !Modules.AUTOTEXT.enabled || mc.currentScreen != null || mc.player == null) continue;
            String t = e.text.trim();
            long now = System.currentTimeMillis();
            if (t.isEmpty() || now - lastSend < 500) continue;     // evita kick por spam
            lastSend = now;
            if (t.startsWith("/")) mc.player.networkHandler.sendChatCommand(t.substring(1));
            else mc.player.networkHandler.sendChatMessage(t);
        }
    }
}
