package com.danilo.client.render;

import com.danilo.client.module.Module;
import com.danilo.client.module.Modules;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Estado de combate: combo, reach, kills, alvo, numeros de dano, efeitos de hit e de kill (tudo so visual/informativo). */
public class Combat {
    public static int combo, kills;
    public static double reach = 0;
    public static LivingEntity target;
    public static long lastHit, lastHurt;
    private static boolean killHandled = true;
    private static float lastPlayerHp = -1;
    private static int tickCount;

    private static final Map<UUID, Float> HP = new HashMap<>();
    private static final int LIFE = 32;

    private static class FloatText {
        double x, y, z; String text; int color; int age;
    }
    private static final List<FloatText> TEXTS = new ArrayList<>();

    private static final ParticleEffect[] HIT_FX = {
            ParticleTypes.CRIT, ParticleTypes.ENCHANTED_HIT, ParticleTypes.HEART,
            ParticleTypes.FLAME, ParticleTypes.TOTEM_OF_UNDYING, ParticleTypes.ELECTRIC_SPARK};
    private static final ParticleEffect[] KILL_FX = {
            ParticleTypes.TOTEM_OF_UNDYING, ParticleTypes.FLAME, ParticleTypes.SOUL,
            ParticleTypes.EXPLOSION, ParticleTypes.ELECTRIC_SPARK, ParticleTypes.FIREWORK};
    private static final SoundEvent[] SOUNDS = {
            SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundEvents.ENTITY_PLAYER_LEVELUP,
            SoundEvents.ENTITY_ARROW_HIT_PLAYER, SoundEvents.ENTITY_ITEM_PICKUP,
            SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT};

    public static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient) onAttack(entity);
            return ActionResult.PASS;
        });
    }

    private static void onAttack(Entity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || !(e instanceof LivingEntity le) || !le.isAlive()) return;
        long now = System.currentTimeMillis();

        // distancia do hit (do olho ate o ponto que a mira pegou)
        if (mc.crosshairTarget instanceof EntityHitResult ehr && ehr.getEntity() == e) {
            reach = ehr.getPos().distanceTo(mc.player.getCameraPosVec(1f));
        } else {
            reach = Math.sqrt(le.squaredDistanceTo(mc.player));
        }

        target = le;
        killHandled = false;
        boolean lands = le.hurtTime == 0;           // fora da janela em que o alvo nao toma dano
        lastHit = now;
        if (lands) {
            combo++;
            if (Modules.HITFX.enabled) hitFx(mc, le);
            if (Modules.HITSND.enabled) hitSound(mc);
            if (Modules.MARKS.enabled) HitMarks.add(mc, le);
        }
    }

    private static void hitFx(MinecraftClient mc, LivingEntity le) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        int type = Math.max(0, Math.min(HIT_FX.length - 1, Modules.HITFX.i("tipo")));
        int n = Modules.HITFX.i("qtd");
        for (int i = 0; i < n; i++) {
            mc.world.addParticle(HIT_FX[type],
                    le.getX() + (r.nextDouble() - 0.5) * le.getWidth(), le.getY() + le.getHeight() * (0.3 + r.nextDouble() * 0.6),
                    le.getZ() + (r.nextDouble() - 0.5) * le.getWidth(),
                    (r.nextDouble() - 0.5) * 0.4, r.nextDouble() * 0.3, (r.nextDouble() - 0.5) * 0.4);
        }
    }

    private static void hitSound(MinecraftClient mc) {
        int t = Math.max(0, Math.min(SOUNDS.length - 1, Modules.HITSND.i("tipo")));
        mc.world.playSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), SOUNDS[t], SoundCategory.PLAYERS,
                Modules.HITSND.f("volume") / 100f, Modules.HITSND.f("tom"), false);
    }

    private static void killFx(MinecraftClient mc, LivingEntity le) {
        if (!Modules.KILLFX.enabled) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        int type = Math.max(0, Math.min(KILL_FX.length - 1, Modules.KILLFX.i("tipo")));
        int n = Modules.KILLFX.i("qtd");
        for (int i = 0; i < n; i++) {
            mc.world.addParticle(KILL_FX[type],
                    le.getX() + (r.nextDouble() - 0.5) * 0.6, le.getY() + le.getHeight() * 0.5 + r.nextDouble() * 0.4,
                    le.getZ() + (r.nextDouble() - 0.5) * 0.6,
                    (r.nextDouble() - 0.5) * 0.7, r.nextDouble() * 0.6, (r.nextDouble() - 0.5) * 0.7);
        }
    }

    public static void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) {
            combo = 0; kills = 0; target = null; HP.clear(); TEXTS.clear(); lastPlayerHp = -1;
            return;
        }
        long now = System.currentTimeMillis();
        tickCount++;

        // combo zera quando voce leva dano ou fica parado
        float hp = mc.player.getHealth();
        if (lastPlayerHp > 0 && hp < lastPlayerHp - 0.01f) { combo = 0; lastHurt = now; }
        lastPlayerHp = hp;
        if (combo > 0 && now - lastHit > Modules.COMBO.f("tempo") * 1000L) combo = 0;

        // kill
        if (target != null && !killHandled && now - lastHit < 8000
                && (target.isDead() || target.getHealth() <= 0f || target.isRemoved())) {
            killHandled = true;
            kills++;
            killFx(mc, target);
        }
        if (target != null && target.isRemoved() && now - lastHit > 8000) target = null;

        // numeros de dano
        if (Modules.DAMAGE.enabled) {
            double maxD = Modules.DAMAGE.f("distancia");
            ThreadLocalRandom r = ThreadLocalRandom.current();
            for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
                if (p == mc.player) continue;
                float h = p.getHealth() + p.getAbsorptionAmount();
                Float prev = HP.put(p.getUuid(), h);
                if (prev == null) continue;
                float diff = h - prev;
                if (p.squaredDistanceTo(mc.player) > maxD * maxD) continue;
                boolean dmg = diff < -0.05f, heal = diff > 0.5f && Modules.DAMAGE.b("cura");
                if (!dmg && !heal) continue;
                FloatText t = new FloatText();
                t.x = p.getX() + (r.nextDouble() - 0.5) * 0.5;
                t.y = p.getY() + p.getHeight() + 0.2;
                t.z = p.getZ() + (r.nextDouble() - 0.5) * 0.5;
                t.text = (dmg ? "-" : "+") + fmt(Math.abs(diff));
                Module dm = Modules.DAMAGE;
                if (dmg && dm.i("estilo") == 1) {
                    float k = Math.max(0f, Math.min(1f, (Math.abs(diff) - 1f) / 9f));
                    t.color = MathHelper.hsvToRgb(0.16f * (1f - k), 0.85f, 1f);
                } else if (dmg) {
                    t.color = (dm.i("dr") << 16) | (dm.i("dg") << 8) | dm.i("db");
                } else {
                    t.color = (dm.i("hr") << 16) | (dm.i("hg") << 8) | dm.i("hb");
                }
                TEXTS.add(t);
            }
            if (TEXTS.size() > 40) TEXTS.subList(0, TEXTS.size() - 40).clear();
            if (tickCount % 200 == 0 && HP.size() > 150) HP.clear();
        } else if (!TEXTS.isEmpty()) {
            TEXTS.clear();
        }
        for (int i = TEXTS.size() - 1; i >= 0; i--) {
            if (++TEXTS.get(i).age > LIFE) TEXTS.remove(i);
        }
    }

    private static String fmt(float v) {
        return v >= 10 || Math.abs(v - Math.round(v)) < 0.05 ? String.valueOf(Math.round(v))
                : String.format(Locale.ROOT, "%.1f", v);
    }

    /** Alvo para o Target HUD: quem esta na mira, ou o ultimo que voce bateu (por alguns segundos). */
    public static LivingEntity hudTarget(MinecraftClient mc) {
        if (mc.crosshairTarget instanceof EntityHitResult ehr && ehr.getEntity() instanceof LivingEntity le && le.isAlive())
            return le;
        long keep = (long) (Modules.TARGET.f("tempo") * 1000L);
        if (target != null && target.isAlive() && System.currentTimeMillis() - lastHit < keep
                && target.squaredDistanceTo(mc.player) < 40 * 40) return target;
        return null;
    }

    // ---------- numeros de dano no mundo ----------
    public static void renderTexts(MinecraftClient mc, MatrixStack ms, Vec3d cam, float td) {
        if (TEXTS.isEmpty() || !Modules.DAMAGE.enabled) return;
        Module m = Modules.DAMAGE;
        TextRenderer tr = mc.textRenderer;
        VertexConsumerProvider.Immediate imm = mc.getBufferBuilders().getEntityVertexConsumers();
        boolean through = m.b("paredes");
        if (through) RenderSystem.disableDepthTest(); else RenderSystem.enableDepthTest();
        TextRenderer.TextLayerType layer = through ? TextRenderer.TextLayerType.SEE_THROUGH : TextRenderer.TextLayerType.NORMAL;

        for (FloatText t : TEXTS) {
            float prog = Math.min(1f, (t.age + td) / LIFE);
            double y = t.y + (1 - (1 - prog) * (1 - prog)) * m.f("subida");
            int alpha = prog < 0.65f ? 255 : Math.max(12, (int) (255 * (1f - prog) / 0.35f));
            ms.push();
            ms.translate(t.x - cam.x, y - cam.y, t.z - cam.z);
            ms.multiply(mc.getEntityRenderDispatcher().getRotation());
            float s = 0.03f * m.f("tamanho") * (prog < 0.12f ? 0.6f + prog * 3.3f : 1f);
            ms.scale(-s, -s, s);
            Matrix4f mat = ms.peek().getPositionMatrix();
            tr.draw(t.text, -tr.getWidth(t.text) / 2f, 0, (alpha << 24) | t.color, true, mat, imm, layer, 0, 0xF000F0);
            imm.draw();
            ms.pop();
        }
        RenderSystem.enableDepthTest();
    }
}
