package com.danilo.client.render;

import com.danilo.client.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

import java.util.ArrayDeque;
import java.util.concurrent.ThreadLocalRandom;

public class Cosmetics {
    private static final ParticleEffect[] TRAIL = {
            ParticleTypes.FLAME, ParticleTypes.END_ROD, ParticleTypes.HEART, ParticleTypes.SOUL_FIRE_FLAME,
            ParticleTypes.NOTE, ParticleTypes.CLOUD, ParticleTypes.CRIT, ParticleTypes.DRAGON_BREATH};
    private static final ParticleEffect[] SPARK = {
            ParticleTypes.END_ROD, ParticleTypes.HAPPY_VILLAGER, ParticleTypes.ENCHANT,
            ParticleTypes.GLOW, ParticleTypes.ELECTRIC_SPARK, ParticleTypes.WAX_ON};
    private static final ParticleEffect[] WEATHER = {
            ParticleTypes.SNOWFLAKE, ParticleTypes.CHERRY_LEAVES, ParticleTypes.ASH, ParticleTypes.SPORE_BLOSSOM_AIR};

    /** Posicoes recentes do jogador (para a fita arco-iris): {x, y, z}. */
    public static final ArrayDeque<double[]> HISTORY = new ArrayDeque<>();

    public static void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) { HISTORY.clear(); return; }
        ClientPlayerEntity p = mc.player;
        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        // fita
        if (Modules.RIBBON.enabled) {
            double[] last = HISTORY.peekLast();
            if (last != null) {
                double dx = p.getX() - last[0], dy = p.getY() - last[1], dz = p.getZ() - last[2];
                if (dx * dx + dy * dy + dz * dz > 64) HISTORY.clear();   // teleporte
            }
            HISTORY.addLast(new double[]{p.getX(), p.getY(), p.getZ()});
            int max = Modules.RIBBON.i("tamanho");
            while (HISTORY.size() > max) HISTORY.pollFirst();
        } else if (!HISTORY.isEmpty()) {
            HISTORY.clear();
        }

        // rastro de particulas
        if (Modules.TRAIL.enabled) {
            double dx = p.getX() - p.prevX, dz = p.getZ() - p.prevZ;
            if (dx * dx + dz * dz > 0.0001 || !p.isOnGround()) {
                int type = Math.max(0, Math.min(TRAIL.length - 1, Modules.TRAIL.i("tipo")));
                double h = Modules.TRAIL.f("altura");
                for (int i = 0; i < Modules.TRAIL.i("qtd"); i++) {
                    double vx = type == 4 ? rnd.nextDouble() : 0;   // notas: cor
                    mc.world.addParticle(TRAIL[type],
                            p.getX() + (rnd.nextDouble() - 0.5) * 0.4, p.getY() + h + rnd.nextDouble() * 0.2,
                            p.getZ() + (rnd.nextDouble() - 0.5) * 0.4, vx, 0.02, 0);
                }
            }
        }

        // brilhos em volta do corpo
        if (Modules.SPARKLES.enabled) {
            int type = Math.max(0, Math.min(SPARK.length - 1, Modules.SPARKLES.i("tipo")));
            for (int i = 0; i < Modules.SPARKLES.i("qtd"); i++) {
                if (rnd.nextInt(2) != 0) continue;
                mc.world.addParticle(SPARK[type],
                        p.getX() + (rnd.nextDouble() - 0.5) * 1.4, p.getY() + rnd.nextDouble() * 2.0,
                        p.getZ() + (rnd.nextDouble() - 0.5) * 1.4, 0, 0.02, 0);
            }
        }

        // clima (cai em volta de voce, aparece na 1a pessoa)
        if (Modules.WEATHER.enabled) {
            int type = Math.max(0, Math.min(WEATHER.length - 1, Modules.WEATHER.i("tipo")));
            double r = Modules.WEATHER.f("raio");
            for (int i = 0; i < Modules.WEATHER.i("densidade"); i++) {
                mc.world.addParticle(WEATHER[type],
                        p.getX() + (rnd.nextDouble() * 2 - 1) * r, p.getY() + 1.5 + rnd.nextDouble() * 4,
                        p.getZ() + (rnd.nextDouble() * 2 - 1) * r, 0, -0.02, 0);
            }
        }
    }
}
