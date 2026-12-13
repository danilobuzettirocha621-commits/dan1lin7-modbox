package com.danilo.client.gui;

import com.danilo.client.module.Modules;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;
import net.minecraft.util.Identifier;

public class Ui {
    public static final Identifier BG = new Identifier("danilo", "textures/gui/menu_bg.png");
    public static final int BG_W = 1503, BG_H = 838;
    public static final int GREEN = 0xFF86D12B;
    /** Cor principal do menu (muda em "Fundo do Menu" > Cor do menu). */
    public static int ORANGE = 0xFFF08A24;
    private static final int[] THEMES = {0xF08A24, 0x9B5CFF, 0x3D8BFF, 0x35C76F, 0xE8414B, 0xFF5FA8, 0xD9DEE8};
    private static final int[] HUD_COLORS = {0xFFFFFF, 0xFFA23A, 0xB58CFF, 0x66B3FF, 0x6BE675, 0xFF6B6B, 0xFF8AC4};

    public static void refreshTheme() {
        ORANGE = 0xFF000000 | THEMES[Math.max(0, Math.min(THEMES.length - 1, Modules.MENUBG.i("tema")))];
    }

    /** Versao clara da cor principal. */
    public static int light() { return lerp(ORANGE, 0xFFFFFFFF, 0.35f); }

    public static int hudColor(int idx) {
        if (idx >= HUD_COLORS.length) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000f;
            return 0xFF000000 | net.minecraft.util.math.MathHelper.hsvToRgb(hue, 0.55f, 1f);
        }
        return 0xFF000000 | HUD_COLORS[Math.max(0, idx)];
    }

    public static float ease(long start, float ms) {
        float p = Math.min(1f, (System.currentTimeMillis() - start) / ms);
        return 1f - (1f - p) * (1f - p) * (1f - p);
    }

    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (a >>> 24) & 255, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = (b >>> 24) & 255, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    public static int argb(int alpha, int rgb) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0xFFFFFF);
    }

    /** Opacidade do painel (0-255), conforme "Transparencia do painel" do Fundo do Menu. */
    public static int panelAlpha() {
        return (int) (255 * (1f - Modules.MENUBG.f("vidro") / 100f));
    }

    /** Retangulo arredondado e suave. */
    public static void rrect(DrawContext c, int x, int y, int w, int h, int color) {
        round(c, x, y, w, h, 5, color);
    }

    /** Borda fina que combina com o rrect. */
    public static void rborder(DrawContext c, int x, int y, int w, int h, int color) {
        ring(c, x, y, w, h, 5, color);
    }

    public static void round(DrawContext c, int x, int y, int w, int h, int r, int color) {
        vround(c, x, y, w, h, r, color, color);
    }

    private static int scale() {
        return Math.max(1, (int) net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaleFactor());
    }

    /** Quanto a linha "i" do canto entra para dentro. */
    private static double inset(int r, int i) {
        double d = r - i - 0.5;
        return r - Math.sqrt(Math.max(0, r * (double) r - d * d));
    }

    private static void quad(BufferBuilder bb, Matrix4f m, int x1, int y1, int x2, int y2, int top, int bottom) {
        if (x2 <= x1 || y2 <= y1) return;
        vertex(bb, m, x1, y2, bottom);
        vertex(bb, m, x2, y2, bottom);
        vertex(bb, m, x2, y1, top);
        vertex(bb, m, x1, y1, top);
    }

    private static void vertex(BufferBuilder bb, Matrix4f m, int x, int y, int c) {
        bb.vertex(m, x, y, 0).color((c >> 16) & 255, (c >> 8) & 255, c & 255, (c >>> 24) & 255).next();
    }

    private static void span(BufferBuilder bb, Matrix4f m, int x1, int x2, int y, double in, int color) {
        int full = (int) Math.ceil(in);
        quad(bb, m, x1 + full, y, x2 - full, y + 1, color, color);
        float frac = (float) (full - in);
        if (frac > 0.05f && full > 0) {
            int soft = fade(color, frac);
            quad(bb, m, x1 + full - 1, y, x1 + full, y + 1, soft, soft);
            quad(bb, m, x2 - full, y, x2 - full + 1, y + 1, soft, soft);
        }
    }

    /** Comeca um desenho em pixels reais da tela. */
    private static BufferBuilder begin(DrawContext c, int s) {
        c.draw();
        c.getMatrices().push();
        c.getMatrices().scale(1f / s, 1f / s, 1f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        BufferBuilder bb = Tessellator.getInstance().getBuffer();
        bb.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        return bb;
    }

    private static void finish(DrawContext c, BufferBuilder bb) {
        BufferRenderer.drawWithGlobalProgram(bb.end());
        RenderSystem.enableCull();
        c.getMatrices().pop();
    }

    /** Retangulo arredondado com degrade de cima para baixo (cantos lisos). */
    public static void vround(DrawContext c, int x, int y, int w, int h, int r, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        int s = scale();
        int px = x * s, py = y * s, pw = w * s, ph = h * s;
        int pr = Math.max(0, Math.min(r * s, Math.min(pw, ph) / 2));
        BufferBuilder bb = begin(c, s);
        Matrix4f m = c.getMatrices().peek().getPositionMatrix();
        for (int i = 0; i < pr; i++) {
            double in = inset(pr, i);
            span(bb, m, px, px + pw, py + i, in, lerp(top, bottom, i / (float) ph));
            span(bb, m, px, px + pw, py + ph - 1 - i, in, lerp(top, bottom, (ph - 1 - i) / (float) ph));
        }
        quad(bb, m, px, py + pr, px + pw, py + ph - pr, lerp(top, bottom, pr / (float) ph),
                lerp(top, bottom, (ph - pr) / (float) ph));
        finish(c, bb);
    }

    /** Contorno arredondado fino. */
    public static void ring(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 2 || h <= 2 || (color >>> 24) == 0) return;
        int s = scale();
        int px = x * s, py = y * s, pw = w * s, ph = h * s;
        int pr = Math.max(0, Math.min(r * s, Math.min(pw, ph) / 2));
        int t = Math.max(1, s / 2);
        int edge = Math.max(pr, t);
        BufferBuilder bb = begin(c, s);
        Matrix4f m = c.getMatrices().peek().getPositionMatrix();
        for (int i = 0; i < edge; i++) {
            int outer = (int) Math.round(i < pr ? inset(pr, i) : 0);
            for (int yy : new int[]{py + i, py + ph - 1 - i}) {
                if (i < t) {
                    quad(bb, m, px + outer, yy, px + pw - outer, yy + 1, color, color);
                } else {
                    int inner = t + (int) Math.round(i - t < pr - t ? inset(pr - t, i - t) : 0);
                    inner = Math.max(inner, outer + 1);
                    quad(bb, m, px + outer, yy, px + inner, yy + 1, color, color);
                    quad(bb, m, px + pw - inner, yy, px + pw - outer, yy + 1, color, color);
                }
            }
        }
        quad(bb, m, px, py + edge, px + t, py + ph - edge, color, color);
        quad(bb, m, px + pw - t, py + edge, px + pw, py + ph - edge, color, color);
        finish(c, bb);
    }

    /** Sombra macia atras de um painel. */
    public static void shadow(DrawContext c, int x, int y, int w, int h, int r) {
        for (int i = 6; i >= 1; i--) round(c, x - i, y - i + 2, w + i * 2, h + i * 2, r + i, 0x0E000000);
    }

    /** Fundo da tela: foto do Madara com leve zoom e movimento do mouse. */
    public static void background(DrawContext ctx, int w, int h, int mx, int my, float open, boolean extraDark) {
        refreshTheme();
        ctx.fill(0, 0, w, h, 0xFF000000);
        // atras: a mesma foto preenchendo a tela, bem escura, so para nao sobrar barra preta
        double cover = Math.max(w / (double) BG_W, h / (double) BG_H);
        int cw = (int) Math.ceil(BG_W * cover), ch = (int) Math.ceil(BG_H * cover);
        ctx.drawTexture(BG, (w - cw) / 2, (h - ch) / 2, cw, ch, 0f, 0f, BG_W, BG_H, BG_W, BG_H);
        ctx.fill(0, 0, w, h, 0xCC000000);
        // na frente: a foto INTEIRA, sem cortar, sem zoom e sem mexer com o mouse
        double fit = Math.min(w / (double) BG_W, h / (double) BG_H);
        int dw = (int) Math.round(BG_W * fit), dh = (int) Math.round(BG_H * fit);
        ctx.drawTexture(BG, (w - dw) / 2, (h - dh) / 2, dw, dh, 0f, 0f, BG_W, BG_H, BG_W, BG_H);
        int base = (int) (255 * Modules.MENUBG.f("escuro") / 100f);
        if (extraDark) base = Math.min(255, base + 15);
        ctx.fillGradient(0, 0, w, h, argb((int) (base * 0.35f), 0), argb((int) (base * 1.1f), 0));
    }
    // ---------- icones e controles ----------
    private static final String[] ICON_IDS = {"alvo", "armadura", "asas", "aura", "aureola", "back", "bioma", "brilhos", "capa", "cat_all", "cat_capes", "cat_cosmetics", "cat_hud", "cat_profiles", "cat_pvp", "chifres", "clima", "combo", "cooldown", "coords", "coroa", "cps", "efeitos", "estado", "fita", "fogobaixo", "fov", "fps", "fundo", "gear", "hitbox", "hitcolor", "hiteffect", "hitsound", "hora", "horajogo", "itemmao", "itens", "keys", "killeffect", "kills", "lowhp", "mira", "numdano", "orbes", "orelhas", "outline", "ping", "ram", "rastro", "reach", "relogio", "sembalanco", "semchuva", "semtremor", "servidor", "sprint", "swing", "timer", "velocidade", "vida", "viewmodel", "zoom", "autoclick", "teia", "marcas", "otimizar", "autotexto"};
    private static final java.util.Map<String, Integer> ICON_INDEX = new java.util.HashMap<>();
    private static final Identifier ICON_ATLAS = new Identifier("danilo", "textures/gui/danilo_icons.png");
    private static final int ICON_COLS = 8, ICON_ROWS = 9;

    /** Icone desenhado (branco) pintado com a cor dada. Todos os icones ficam numa imagem so. */
    public static void icon(DrawContext c, String id, int x, int y, int size, int argb) {
        if (ICON_INDEX.isEmpty()) for (int i = 0; i < ICON_IDS.length; i++) ICON_INDEX.put(ICON_IDS[i], i);
        Integer idx = ICON_INDEX.get(id);
        if (idx == null && id.equals("asasanjo")) idx = ICON_INDEX.get("asas");
        if (idx == null) return;
        float a = ((argb >>> 24) & 255) / 255f, r = ((argb >> 16) & 255) / 255f,
                g = ((argb >> 8) & 255) / 255f, b = (argb & 255) / 255f;
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(r, g, b, a);
        c.drawTexture(ICON_ATLAS, x, y, size, size, (idx % ICON_COLS) * 64f, (idx / ICON_COLS) * 64f, 64, 64,
                ICON_COLS * 64, ICON_ROWS * 64);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    /** Botao liga/desliga (t = 0..1 anima entre desligado e ligado). */
    public static void toggle(DrawContext c, int x, int y, int w, int h, float t) {
        round(c, x, y, w, h, h / 2, lerp(0xD0343A46, ORANGE, t));
        int k = h - 4;
        int kx = x + 2 + Math.round(t * (w - k - 4));
        round(c, kx, y + 2, k, k, k / 2, lerp(0xFFC3C8D2, 0xFFFFFFFF, t));
    }

    /** Multiplica a opacidade de uma cor. */
    public static int fade(int argb, float f) {
        int a = (int) (((argb >>> 24) & 255) * Math.max(0f, Math.min(1f, f)));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    /** Botao simples com cantos cortados. */
    public static void button(DrawContext c, net.minecraft.client.font.TextRenderer tr, int x, int y, int w, int h,
                              String label, boolean enabled, boolean hover, int color) {
        int base = color != 0 ? color : argb(Math.min(255, panelAlpha() + 90), 0x2A2F38);
        int col = !enabled ? 0x55262A31 : (hover ? lerp(base, 0xFFFFFFFF, 0.14f) : base);
        rrect(c, x, y, w, h, col);
        c.drawCenteredTextWithShadow(tr, label, x + w / 2, y + (h - 8) / 2, enabled ? 0xFFFFFFFF : 0xFF666B73);
    }

    public static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
