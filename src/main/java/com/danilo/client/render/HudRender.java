package com.danilo.client.render;

import com.danilo.client.gui.Ui;
import com.danilo.client.module.Module;
import com.danilo.client.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class HudRender {
    private static int frames, fps;
    private static long lastFps = System.currentTimeMillis();
    private static final float[] KEY_ANIM = new float[7];
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    /** Onde cada bloco foi desenhado: {x, y, largura, altura}. Usado pelo editor. */
    public static final java.util.Map<Module, int[]> BOUNDS = new java.util.LinkedHashMap<>();
    /** true enquanto o editor esta aberto: mostra tudo, mesmo vazio. */
    public static boolean editing = false;

    public static int fps() { return fps; }

    public static void render(DrawContext ctx, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.hudHidden) return;

        long now = System.currentTimeMillis();
        frames++;
        if (now - lastFps >= 1000) { fps = frames; frames = 0; lastFps = now; }

        Ui.refreshTheme();
        TextRenderer tr = mc.textRenderer;
        BOUNDS.clear();
        if (Modules.FPS.enabled) text(ctx, tr, Modules.FPS, fps + " FPS");
        if (Modules.CPS.enabled) text(ctx, tr, Modules.CPS, "CPS: " + Cps.left() + " | " + Cps.right());
        if (Modules.PING.enabled) text(ctx, tr, Modules.PING, ping(mc) + " ms");
        if (Modules.COORDS.enabled) {
            String dir = mc.player.getHorizontalFacing().asString();
            text(ctx, tr, Modules.COORDS, "XYZ: " + (int) Math.floor(mc.player.getX()) + " "
                    + (int) Math.floor(mc.player.getY()) + " " + (int) Math.floor(mc.player.getZ()) + " (" + dir + ")");
        }
        if (Modules.CLOCK.enabled) text(ctx, tr, Modules.CLOCK, LocalTime.now().format(TIME_FMT));
        if (Modules.SPEED.enabled) {
            double sp = Math.hypot(mc.player.getX() - mc.player.prevX, mc.player.getZ() - mc.player.prevZ) * 20.0;
            text(ctx, tr, Modules.SPEED, String.format(java.util.Locale.ROOT, "%.1f blocos/s", sp));
        }
        if (Modules.RAM.enabled) {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) / 1048576L, max = rt.maxMemory() / 1048576L;
            text(ctx, tr, Modules.RAM, "RAM: " + used + "/" + max + " MB");
        }
        if (Modules.HELD.enabled) {
            ItemStack hand = mc.player.getMainHandStack();
            if (!hand.isEmpty() || editing) {
                String t = hand.isEmpty() ? "Item na mao" : hand.getName().getString();
                if (hand.isDamageable()) t += " (" + (hand.getMaxDamage() - hand.getDamage()) + "/" + hand.getMaxDamage() + ")";
                text(ctx, tr, Modules.HELD, t);
            }
        }
        if (Modules.GAMETIME.enabled) {
            long t = mc.world.getTimeOfDay();
            long day = t / 24000L + 1, tod = t % 24000L;
            long hour = (tod / 1000L + 6) % 24, min = (tod % 1000L) * 60L / 1000L;
            text(ctx, tr, Modules.GAMETIME, String.format(java.util.Locale.ROOT, "Dia %d  %02d:%02d", day, hour, min));
        }
        if (Modules.SERVER.enabled) {
            String sv = mc.getCurrentServerEntry() == null ? "Um jogador" : mc.getCurrentServerEntry().address;
            text(ctx, tr, Modules.SERVER, sv);
        }
        if (Modules.COMBO.enabled && (Combat.combo > 0 || editing))
            text(ctx, tr, Modules.COMBO, "Combo: " + (Combat.combo > 0 ? Combat.combo : 5));
        if (Modules.REACH.enabled && (Combat.reach > 0 || editing))
            text(ctx, tr, Modules.REACH, String.format(java.util.Locale.ROOT, "Reach: %.2f", Combat.reach > 0 ? Combat.reach : 3.0));
        if (Modules.KILLS.enabled) text(ctx, tr, Modules.KILLS, "Kills: " + Combat.kills);
        if (Modules.TIMER.enabled) {
            long since = System.currentTimeMillis() - Math.max(Combat.lastHit, Combat.lastHurt);
            if (since < Modules.TIMER.f("limite") * 1000L || editing)
                text(ctx, tr, Modules.TIMER, String.format(java.util.Locale.ROOT, "Combate: %.1fs", editing ? 3.2f : since / 1000f));
        }
        if (Modules.STATE.enabled) {
            String st = mc.player.getAbilities().flying ? "Voando" : mc.player.isSwimming() ? "Nadando"
                    : mc.player.isSneaking() ? "Agachado" : mc.player.isSprinting() ? "Correndo"
                    : !mc.player.isOnGround() ? "No ar" : "Andando";
            text(ctx, tr, Modules.STATE, "[" + st + "]");
        }
        if (Modules.BIOME.enabled) {
            BlockPos bp = mc.player.getBlockPos();
            String biome = mc.world.getBiome(bp).getKey().map(k -> k.getValue().getPath()).orElse("?");
            text(ctx, tr, Modules.BIOME, biome.replace('_', ' ') + "  |  luz " + mc.world.getLightLevel(bp));
        }
        if (Modules.TARGET.enabled) targetHud(ctx, tr, mc);
        if (Modules.COOLDOWN.enabled) cooldowns(ctx, tr, mc, tickDelta);
        if (Modules.LOWHP.enabled) lowHp(ctx, mc);
        if (Modules.ARMOR.enabled) armor(ctx, tr, mc);
        if (Modules.EFFECTS.enabled) effects(ctx, tr, mc);
        if (Modules.ITEMS.enabled) items(ctx, tr, mc);
        if (Modules.KEYS.enabled) keys(ctx, tr, mc);
        if (Modules.CROSSHAIR.enabled && mc.currentScreen == null
                && mc.options.getPerspective().isFirstPerson()) crosshair(ctx);
    }

    // ---------- novos HUDs de PvP ----------
    private static void targetHud(DrawContext ctx, TextRenderer tr, MinecraftClient mc) {
        Module m = Modules.TARGET;
        LivingEntity t = Combat.hudTarget(mc);
        if (t == null && editing) t = mc.player;
        if (t == null) return;
        boolean head = m.b("cabeca") && t instanceof AbstractClientPlayerEntity;
        int w = 132, h = 38, tx = head ? 38 : 6;
        begin(ctx, m, w, h);
        if (m.b("fundo")) { Ui.round(ctx, 0, 0, w, h, 6, 0xA6000000); Ui.round(ctx, 2, 6, 2, h - 12, 1, Ui.ORANGE); }
        if (head) {
            AbstractClientPlayerEntity ap = (AbstractClientPlayerEntity) t;
            ctx.drawTexture(ap.getSkinTexture(), 5, 5, 28, 28, 8f, 8f, 8, 8, 64, 64);
            ctx.drawTexture(ap.getSkinTexture(), 5, 5, 28, 28, 40f, 8f, 8, 8, 64, 64);
        }
        String name = t.getName().getString();
        while (name.length() > 3 && tr.getWidth(name) > w - tx - 6) name = name.substring(0, name.length() - 1);
        ctx.drawText(tr, name, tx, 5, 0xFFFFFFFF, true);

        float max = Math.max(1f, t.getMaxHealth());
        float pct = MathHelper.clamp(t.getHealth() / max, 0f, 1f);
        int bx1 = tx, bx2 = w - 6, by1 = 16, by2 = 25;
        ctx.fill(bx1 - 1, by1 - 1, bx2 + 1, by2 + 1, 0xFF000000);
        ctx.fill(bx1, by1, bx2, by2, 0xFF1C1C1C);
        int fx = bx1 + (int) ((bx2 - bx1) * pct);
        if (fx > bx1) ctx.fillGradient(bx1, by1, fx, by2, 0xFF7CFF7C, 0xFF28B93C);
        String hp = String.valueOf((int) Math.ceil(t.getHealth()));
        ctx.drawText(tr, hp, (bx1 + bx2) / 2 - tr.getWidth(hp) / 2, by1 + 1, 0xFF000000, false);

        StringBuilder info = new StringBuilder();
        if (m.b("armadura") && t.getArmor() > 0) info.append("Armadura ").append(t.getArmor());
        if (m.b("distancia")) {
            if (info.length() > 0) info.append("  ");
            info.append(String.format(java.util.Locale.ROOT, "%.1fm", Math.sqrt(t.squaredDistanceTo(mc.player))));
        }
        if (info.length() > 0) ctx.drawText(tr, info.toString(), tx, 28, 0xFFB8BDC6, false);
        end(ctx);
    }

    private static void cooldowns(DrawContext ctx, TextRenderer tr, MinecraftClient mc, float td) {
        Module m = Modules.COOLDOWN;
        Object[][] defs = {{"perola", Items.ENDER_PEARL}, {"chorus", Items.CHORUS_FRUIT}, {"escudo", Items.SHIELD}};
        List<Object[]> rows = new ArrayList<>();
        for (Object[] d : defs) {
            if (!m.b((String) d[0])) continue;
            float p = mc.player.getItemCooldownManager().getCooldownProgress((Item) d[1], td);
            if (p > 0f || m.b("sempre") || editing) rows.add(new Object[]{d[1], p});
        }
        if (rows.isEmpty()) return;
        int w = 66, h = rows.size() * 18 + 2;
        begin(ctx, m, w, h);
        if (m.b("fundo")) Ui.round(ctx, 0, 0, w, h, 5, 0x8C000000);
        for (int i = 0; i < rows.size(); i++) {
            float p = (Float) rows.get(i)[1];
            ctx.drawItem(new ItemStack((Item) rows.get(i)[0]), 2, i * 18 + 2);
            ctx.fill(22, i * 18 + 8, 62, i * 18 + 12, 0x88000000);
            int len = (int) (40 * (1f - p));
            if (len > 0) ctx.fill(22, i * 18 + 8, 22 + len, i * 18 + 12, p > 0f ? Ui.ORANGE : 0xFF86D12B);
        }
        end(ctx);
    }

    /** Bordas vermelhas pulsando quando sua vida esta baixa. */
    private static void lowHp(DrawContext ctx, MinecraftClient mc) {
        Module m = Modules.LOWHP;
        float hp = mc.player.getHealth();
        float limit = m.f("limite");
        if (hp > limit || hp <= 0f || mc.player.isCreative() || mc.player.isSpectator()) return;
        float need = MathHelper.clamp((limit - hp + 1f) / limit, 0.25f, 1f);
        float pulse = 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 220.0);
        int a = (int) (m.f("forca") * need * pulse);
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        int band = Math.max(20, sh / 4);
        ctx.fillGradient(0, 0, sw, band, Ui.argb(a, 0xE01010), 0x00E01010);
        ctx.fillGradient(0, sh - band, sw, sh, 0x00E01010, Ui.argb(a, 0xE01010));
        int strips = 18, sideW = Math.max(18, sw / 8), step = Math.max(1, sideW / strips);
        for (int i = 0; i < strips; i++) {
            float k = 1f - i / (float) strips;
            int al = (int) (a * k * k);
            ctx.fill(i * step, 0, (i + 1) * step, sh, Ui.argb(al, 0xE01010));
            ctx.fill(sw - (i + 1) * step, 0, sw - i * step, sh, Ui.argb(al, 0xE01010));
        }
    }

    private static int ping(MinecraftClient mc) {
        if (mc.getNetworkHandler() == null) return 0;
        PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        return e == null ? 0 : e.getLatency();
    }

    /** Posiciona e escala o bloco na tela. Empilha a matriz; chame end() depois. */
    private static void begin(DrawContext ctx, Module m, int w, int h) {
        float sc = m.f("escala");
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        int x = Math.round(m.f("x") / 100f * sw), y = Math.round(m.f("y") / 100f * sh);
        x = Math.max(0, Math.min(x, (int) (sw - w * sc)));
        y = Math.max(0, Math.min(y, (int) (sh - h * sc)));
        BOUNDS.put(m, new int[]{x, y, (int) Math.ceil(w * sc), (int) Math.ceil(h * sc)});
        MatrixStack ms = ctx.getMatrices();
        ms.push();
        ms.translate(x, y, 0);
        ms.scale(sc, sc, 1f);
    }

    private static void end(DrawContext ctx) { ctx.getMatrices().pop(); }

    private static void text(DrawContext ctx, TextRenderer tr, Module m, String s) {
        int w = tr.getWidth(s) + 12, h = 16;
        begin(ctx, m, w, h);
        if (m.b("fundo")) Ui.round(ctx, 0, 0, w, h, 5, 0x8C000000);
        ctx.drawText(tr, s, 6, 4, Ui.hudColor(m.i("cor")), true);
        end(ctx);
    }

    private static void armor(DrawContext ctx, TextRenderer tr, MinecraftClient mc) {
        Module m = Modules.ARMOR;
        List<ItemStack> list = new ArrayList<>();
        for (int i = 3; i >= 0; i--) {
            ItemStack st = mc.player.getInventory().getArmorStack(i);
            if (!st.isEmpty()) list.add(st);
        }
        if (list.isEmpty() && editing) {
            list.add(new ItemStack(Items.DIAMOND_HELMET));
            list.add(new ItemStack(Items.DIAMOND_CHESTPLATE));
            list.add(new ItemStack(Items.DIAMOND_LEGGINGS));
            list.add(new ItemStack(Items.DIAMOND_BOOTS));
        }
        if (list.isEmpty()) return;
        int w = 46, h = list.size() * 18 + 2;
        begin(ctx, m, w, h);
        if (m.b("fundo")) Ui.round(ctx, 0, 0, w, h, 5, 0x8C000000);
        for (int j = 0; j < list.size(); j++) {
            ItemStack st = list.get(j);
            ctx.drawItem(st, 2, j * 18 + 2);
            if (st.isDamageable()) {
                int left = st.getMaxDamage() - st.getDamage();
                float pct = left / (float) st.getMaxDamage();
                int col = 0xFF000000 | MathHelper.hsvToRgb(pct * 0.33f, 0.8f, 1f);
                ctx.drawText(tr, String.valueOf(left), 22, j * 18 + 6, col, true);
            }
        }
        end(ctx);
    }

    private static void effects(DrawContext ctx, TextRenderer tr, MinecraftClient mc) {
        Module m = Modules.EFFECTS;
        List<String> lines = new ArrayList<>();
        for (StatusEffectInstance e : mc.player.getStatusEffects()) {
            String name = e.getEffectType().getName().getString();
            if (e.getAmplifier() > 0) name += " " + (e.getAmplifier() + 1);
            int sec = e.getDuration() / 20;
            String time = (e.getDuration() < 0 || sec > 3600) ? "**" : String.format("%d:%02d", sec / 60, sec % 60);
            lines.add(name + "  " + time);
        }
        if (lines.isEmpty() && editing) lines.add("Velocidade 2  1:30");
        if (lines.isEmpty()) return;
        int w = 0;
        for (String l : lines) w = Math.max(w, tr.getWidth(l));
        w += 8;
        int h = lines.size() * 11 + 4;
        begin(ctx, m, w, h);
        if (m.b("fundo")) Ui.round(ctx, 0, 0, w, h, 5, 0x8C000000);
        for (int i = 0; i < lines.size(); i++) ctx.drawText(tr, lines.get(i), 4, 3 + i * 11, Ui.hudColor(m.i("cor")), true);
        end(ctx);
    }

    private static void items(DrawContext ctx, TextRenderer tr, MinecraftClient mc) {
        Module m = Modules.ITEMS;
        Object[][] defs = {
                {"totem", Items.TOTEM_OF_UNDYING}, {"gapple", Items.GOLDEN_APPLE},
                {"perola", Items.ENDER_PEARL}, {"pocao", Items.SPLASH_POTION}, {"cristal", Items.END_CRYSTAL}};
        List<Item> list = new ArrayList<>();
        for (Object[] d : defs) if (m.b((String) d[0])) list.add((Item) d[1]);
        if (list.isEmpty()) return;
        int w = 46, h = list.size() * 18 + 2;
        begin(ctx, m, w, h);
        if (m.b("fundo")) Ui.round(ctx, 0, 0, w, h, 5, 0x8C000000);
        for (int i = 0; i < list.size(); i++) {
            int n = mc.player.getInventory().count(list.get(i));
            ctx.drawItem(new ItemStack(list.get(i)), 2, i * 18 + 2);
            ctx.drawText(tr, "x" + n, 22, i * 18 + 6, n > 0 ? 0xFFFFFFFF : 0xFF777777, true);
        }
        end(ctx);
    }

    private static void keys(DrawContext ctx, TextRenderer tr, MinecraftClient mc) {
        Module m = Modules.KEYS;
        GameOptions o = mc.options;
        boolean[] down = {o.forwardKey.isPressed(), o.leftKey.isPressed(), o.backKey.isPressed(),
                o.rightKey.isPressed(), o.attackKey.isPressed(), o.useKey.isPressed(), o.jumpKey.isPressed()};
        int[][] box = {{23, 0, 20, 20}, {0, 22, 20, 20}, {23, 22, 20, 20}, {46, 22, 20, 20},
                {0, 44, 32, 24}, {34, 44, 32, 24}, {0, 70, 66, 12}};
        String[] label = {"W", "A", "S", "D", "LMB", "RMB", ""};
        begin(ctx, m, 66, 82);
        for (int i = 0; i < 7; i++) {
            KEY_ANIM[i] += ((down[i] ? 1f : 0f) - KEY_ANIM[i]) * 0.35f;
            float a = KEY_ANIM[i];
            int x = box[i][0], y = box[i][1], w = box[i][2], h = box[i][3];
            Ui.round(ctx, x, y, w, h, 4, Ui.lerp(0x8C000000, Ui.argb(0xE6, Ui.ORANGE), a));
            int tc = Ui.lerp(Ui.hudColor(m.i("cor")), 0xFFFFFFFF, a);
            if (i < 4) {
                ctx.drawText(tr, label[i], x + (w - tr.getWidth(label[i])) / 2, y + 6, tc, false);
            } else if (i < 6) {
                ctx.drawText(tr, label[i], x + (w - tr.getWidth(label[i])) / 2, y + 3, tc, false);
                String c = String.valueOf(i == 4 ? Cps.left() : Cps.right());
                ctx.drawText(tr, c, x + (w - tr.getWidth(c)) / 2, y + 13, tc, false);
            } else {
                ctx.fill(x + 16, y + 5, x + w - 16, y + 7, tc);
            }
        }
        end(ctx);
    }

    private static void crosshair(DrawContext ctx) {
        Module m = Modules.CROSSHAIR;
        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
        int size = m.i("tamanho"), gap = m.i("espaco"), t = m.i("grossura");
        int col = 0xFF000000 | (m.i("r") << 16) | (m.i("g") << 8) | m.i("b");
        if (m.b("cor_alvo") && MinecraftClient.getInstance().crosshairTarget instanceof EntityHitResult) col = 0xFFFF3C3C;
        boolean outline = m.b("contorno");
        int x0 = cx - t / 2, y0 = cy - t / 2;
        int[][] arms = {
                {x0, y0 - gap - size, x0 + t, y0 - gap},                 // cima
                {x0, y0 + t + gap, x0 + t, y0 + t + gap + size},         // baixo
                {x0 - gap - size, y0, x0 - gap, y0 + t},                 // esquerda
                {x0 + t + gap, y0, x0 + t + gap + size, y0 + t}};        // direita
        if (outline) {
            for (int[] a : arms) ctx.fill(a[0] - 1, a[1] - 1, a[2] + 1, a[3] + 1, 0xFF000000);
            if (m.b("ponto")) ctx.fill(x0 - 1, y0 - 1, x0 + t + 1, y0 + t + 1, 0xFF000000);
        }
        for (int[] a : arms) ctx.fill(a[0], a[1], a[2], a[3], col);
        if (m.b("ponto")) ctx.fill(x0, y0, x0 + t, y0 + t, col);
    }
}
