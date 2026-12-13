package com.danilo.client.render;

import com.danilo.client.module.Modules;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Lista de capas: as 14 que vem no mod + as suas (arquivos .png na pasta config/danilo-capes). */
public class CapeManager {
    public static class Cape {
        public String label;
        public Identifier tex;
        public int texW = 256, texH = 128;
        public boolean custom;

        /** Regiao da parte de fora da capa (a que aparece nas costas), em pixels da textura. */
        public int u() { return texW / 64; }
        public int v() { return texW / 64; }
        public int rw() { return 10 * (texW / 64); }
        public int rh() { return 16 * (texW / 64); }
    }

    private static final String[][] BUILTIN = {
            {"eclipse", "Eclipse"}, {"aurora", "Aurora"}, {"sunset", "Por do sol"}, {"neon", "Neon"},
            {"galaxia", "Galaxia"}, {"fogo", "Fogo"}, {"gelo", "Gelo"}, {"sakura", "Sakura"},
            {"matrix", "Matrix"}, {"dragao", "Dragao"}, {"ouro", "Ouro Real"}, {"vazio", "Vazio"},
            {"arcoiris", "Arco-iris"}, {"danilo", "Danilo"},
            {"jesus", "Jesus"}, {"ezpreta", "EZ Preta"}};

    public static final List<Cape> LIST = new ArrayList<>();
    private static final List<Identifier> DYNAMIC = new ArrayList<>();
    private static boolean ready = false;

    public static Path dir() {
        Path p = FabricLoader.getInstance().getConfigDir().resolve("danilo-capes");
        try { Files.createDirectories(p); } catch (Exception ignored) {}
        return p;
    }

    public static void ensure() { if (!ready) reload(); }

    /** (Re)monta a lista. Chame so na thread principal do jogo. */
    public static void reload() {
        MinecraftClient mc = MinecraftClient.getInstance();
        for (Identifier id : DYNAMIC) {
            try { mc.getTextureManager().destroyTexture(id); } catch (Exception ignored) {}
        }
        DYNAMIC.clear();
        LIST.clear();
        for (String[] b : BUILTIN) {
            Cape c = new Cape();
            c.label = b[1];
            c.tex = new Identifier("danilo", "textures/cape/" + b[0] + ".png");
            LIST.add(c);
        }
        try (var stream = Files.list(dir())) {
            List<Path> files = new ArrayList<>();
            stream.forEach(files::add);
            files.sort((a, b) -> a.getFileName().toString().compareToIgnoreCase(b.getFileName().toString()));
            for (Path f : files) {
                if (LIST.size() >= 60) break;
                String n = f.getFileName().toString();
                if (!n.toLowerCase().endsWith(".png")) continue;
                try {
                    if (Files.size(f) > 3_000_000) continue;
                    NativeImage img;
                    try (InputStream in = Files.newInputStream(f)) { img = NativeImage.read(in); }
                    int w = img.getWidth(), h = img.getHeight();
                    // formato de capa: largura multipla de 64 e altura = metade da largura
                    if (w < 64 || w > 2048 || w % 64 != 0 || h != w / 2) { img.close(); continue; }
                    Identifier id = mc.getTextureManager().registerDynamicTexture("danilo_cape",
                            new NativeImageBackedTexture(img));
                    DYNAMIC.add(id);
                    Cape c = new Cape();
                    c.label = n.substring(0, n.length() - 4);
                    if (c.label.length() > 14) c.label = c.label.substring(0, 14);
                    c.tex = id; c.texW = w; c.texH = h; c.custom = true;
                    LIST.add(c);
                } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}
        ready = true;
    }

    public static int index() {
        ensure();
        int i = Modules.CAPE.i("capa");
        return i >= 0 && i < LIST.size() ? i : 0;
    }

    public static Cape current() {
        ensure();
        return LIST.isEmpty() ? null : LIST.get(index());
    }
}
