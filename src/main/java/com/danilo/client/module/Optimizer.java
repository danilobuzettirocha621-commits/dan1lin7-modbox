package com.danilo.client.module;

import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.option.ParticlesMode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Ajusta as opcoes de video do jogo para mais FPS, guardando o que estava antes. */
public class Optimizer {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("danilo-video-antigo.json");

    private static GameOptions o() { return MinecraftClient.getInstance().options; }

    private static Map<String, Double> snapshot() {
        GameOptions o = o();
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("view", (double) o.getViewDistance().getValue());
        m.put("sim", (double) o.getSimulationDistance().getValue());
        m.put("graphics", (double) o.getGraphicsMode().getValue().ordinal());
        m.put("clouds", (double) o.getCloudRenderMode().getValue().ordinal());
        m.put("particles", (double) o.getParticles().getValue().ordinal());
        m.put("ao", o.getAo().getValue() ? 1.0 : 0.0);
        m.put("blend", (double) o.getBiomeBlendRadius().getValue());
        m.put("shadows", o.getEntityShadows().getValue() ? 1.0 : 0.0);
        m.put("entity", o.getEntityDistanceScaling().getValue());
        m.put("maxfps", (double) o.getMaxFps().getValue());
        m.put("vsync", o.getEnableVsync().getValue() ? 1.0 : 0.0);
        m.put("distortion", o.getDistortionEffectScale().getValue());
        m.put("fovfx", o.getFovEffectScale().getValue());
        return m;
    }

    private static void apply(Map<String, Double> m) {
        GameOptions o = o();
        if (m.containsKey("view")) o.getViewDistance().setValue(m.get("view").intValue());
        if (m.containsKey("sim")) o.getSimulationDistance().setValue(m.get("sim").intValue());
        if (m.containsKey("graphics")) o.getGraphicsMode().setValue(pick(GraphicsMode.values(), m.get("graphics")));
        if (m.containsKey("clouds")) o.getCloudRenderMode().setValue(pick(CloudRenderMode.values(), m.get("clouds")));
        if (m.containsKey("particles")) o.getParticles().setValue(pick(ParticlesMode.values(), m.get("particles")));
        if (m.containsKey("ao")) o.getAo().setValue(m.get("ao") > 0.5);
        if (m.containsKey("blend")) o.getBiomeBlendRadius().setValue(m.get("blend").intValue());
        if (m.containsKey("shadows")) o.getEntityShadows().setValue(m.get("shadows") > 0.5);
        if (m.containsKey("entity")) o.getEntityDistanceScaling().setValue(m.get("entity"));
        if (m.containsKey("maxfps")) o.getMaxFps().setValue(m.get("maxfps").intValue());
        if (m.containsKey("vsync")) o.getEnableVsync().setValue(m.get("vsync") > 0.5);
        if (m.containsKey("distortion")) o.getDistortionEffectScale().setValue(m.get("distortion"));
        if (m.containsKey("fovfx")) o.getFovEffectScale().setValue(m.get("fovfx"));
        o.write();
        MinecraftClient.getInstance().worldRenderer.reload();
    }

    private static <T> T pick(T[] all, double i) {
        return all[Math.max(0, Math.min(all.length - 1, (int) i))];
    }

    private static void backup() {
        try {
            if (!Files.exists(FILE)) Files.writeString(FILE, Config.GSON.toJson(snapshot()));
        } catch (Exception ex) {
            System.err.println("[DaniloClient] erro ao guardar o video antigo: " + ex);
        }
    }

    /** level 0 = FPS maximo, 1 = equilibrado. */
    public static void preset(int level) {
        backup();
        boolean max = level == 0;
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("view", max ? 6.0 : 10.0);
        m.put("sim", 5.0);
        m.put("graphics", (double) GraphicsMode.FAST.ordinal());
        m.put("clouds", (double) CloudRenderMode.OFF.ordinal());
        m.put("particles", (double) (max ? ParticlesMode.MINIMAL : ParticlesMode.DECREASED).ordinal());
        m.put("ao", max ? 0.0 : 1.0);
        m.put("blend", 0.0);
        m.put("shadows", 0.0);
        m.put("entity", max ? 0.75 : 1.0);
        m.put("maxfps", 260.0);
        m.put("vsync", 0.0);
        m.put("distortion", 0.0);
        m.put("fovfx", 0.0);
        apply(m);
        Modules.NORAIN.enabled = true;
        Modules.LOWFIRE.enabled = true;
        Modules.NOHURT.enabled = true;
        Config.save();
    }

    public static boolean canRestore() { return Files.exists(FILE); }

    public static boolean restore() {
        try {
            Map<String, Double> m = Config.GSON.fromJson(Files.readString(FILE),
                    new TypeToken<Map<String, Double>>() {}.getType());
            apply(m);
            Files.delete(FILE);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
