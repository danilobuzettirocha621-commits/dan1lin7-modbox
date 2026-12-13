package com.danilo.client.gui;

import com.danilo.client.module.Config;
import com.danilo.client.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

/** Seletor de cor: quadrado de cor, barra de matiz, cores prontas e codigo hex. */
public class ColorPickerScreen extends Screen {
    private static final int PW = 220, PH = 250, SVW = 140, SVH = 110, HUEW = 14;
    private static final int[] PRESETS = {
            0xFFFFFF, 0xB0B5BE, 0x5A5F68, 0x000000, 0xFF3B3B, 0xFF8A24, 0xFFD23F, 0x86D12B,
            0x2BD9A0, 0x2BD3FF, 0x3B82FF, 0x7A5CFF, 0xC45CFF, 0xFF5CB8, 0xFFB066, 0x8B5A2B};

    private final Screen parent;
    private final Setting sr, sg, sb;
    private final String label;
    private final boolean live;
    private float h, s, v;
    private int drag = 0;                 // 1 = quadrado, 2 = matiz
    private TextFieldWidget hex;
    private boolean updatingHex = false;

    public ColorPickerScreen(Screen parent, String label, Setting r, Setting g, Setting b, boolean live) {
        super(Text.literal(label));
        this.parent = parent; this.label = label; this.sr = r; this.sg = g; this.sb = b; this.live = live;
        float[] hsv = rgbToHsv(r.i(), g.i(), b.i());
        h = hsv[0]; s = hsv[1]; v = hsv[2];
    }

    private static float[] rgbToHsv(int r, int g, int b) {
        float rf = r / 255f, gf = g / 255f, bf = b / 255f;
        float max = Math.max(rf, Math.max(gf, bf)), min = Math.min(rf, Math.min(gf, bf)), d = max - min;
        float hh = 0;
        if (d > 1e-5f) {
            if (max == rf) hh = ((gf - bf) / d) % 6f;
            else if (max == gf) hh = (bf - rf) / d + 2f;
            else hh = (rf - gf) / d + 4f;
            hh /= 6f;
            if (hh < 0) hh += 1f;
        }
        return new float[]{hh, max <= 0 ? 0 : d / max, max};
    }

    private int px() { return live ? width - PW - 20 : (width - PW) / 2; }
    private int py() { return Math.max(8, (height - PH) / 2); }
    private int svX() { return px() + 12; }
    private int svY() { return py() + 40; }
    private int hueX() { return svX() + SVW + 10; }

    private int rgb() { return MathHelper.hsvToRgb(h, s, v) & 0xFFFFFF; }

    private void apply() {
        int c = rgb();
        sr.set((c >> 16) & 255); sg.set((c >> 8) & 255); sb.set(c & 255);
        syncHex();
    }

    private void syncHex() {
        if (hex == null) return;
        updatingHex = true;
        hex.setText(String.format("#%06X", rgb()));
        updatingHex = false;
    }

    @Override
    protected void init() {
        hex = new TextFieldWidget(textRenderer, px() + 12, py() + 164, 74, 18, Text.literal("Hex"));
        hex.setMaxLength(7);
        hex.setChangedListener(t -> {
            if (updatingHex) return;
            String x = t.startsWith("#") ? t.substring(1) : t;
            if (x.length() != 6) return;
            try {
                int c = Integer.parseInt(x, 16);
                float[] hsv = rgbToHsv((c >> 16) & 255, (c >> 8) & 255, c & 255);
                h = hsv[0]; s = hsv[1]; v = hsv[2];
                int cc = rgb();
                sr.set((cc >> 16) & 255); sg.set((cc >> 8) & 255); sb.set(cc & 255);
            } catch (NumberFormatException ignored) {}
        });
        addDrawableChild(hex);
        syncHex();
    }

    private void pickSv(double mx, double my) {
        s = (float) MathHelper.clamp((mx - svX()) / (SVW - 1), 0, 1);
        v = 1f - (float) MathHelper.clamp((my - svY()) / (SVH - 1), 0, 1);
        apply();
    }

    private void pickHue(double my) {
        h = (float) MathHelper.clamp((my - svY()) / (SVH - 1), 0, 0.999);
        apply();
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        if (!live || MinecraftClient.getInstance().world == null) Ui.background(ctx, width, height, mx, my, 1f, true);
        int pa = Math.max(Ui.panelAlpha(), live ? 150 : 60);
        int x0 = px(), y0 = py();
        Ui.rrect(ctx, x0, y0, PW, PH, Ui.argb(pa, 0x0A0C10));
        Ui.rborder(ctx, x0, y0, PW, PH, 0x33FFFFFF);
        ctx.fill(x0 + 2, y0, x0 + PW - 2, y0 + 1, Ui.ORANGE);
        ctx.drawText(textRenderer, label, x0 + 12, y0 + 14, 0xFFFFFFFF, true);
        ctx.fill(x0 + 10, y0 + 30, x0 + PW - 10, y0 + 31, 0x22FFFFFF);

        // quadrado: coluna a coluna (esquerda = branco, direita = cor cheia; embaixo = preto)
        for (int i = 0; i < SVW; i++) {
            int top = 0xFF000000 | (MathHelper.hsvToRgb(h, i / (float) (SVW - 1), 1f) & 0xFFFFFF);
            ctx.fillGradient(svX() + i, svY(), svX() + i + 1, svY() + SVH, top, 0xFF000000);
        }
        int mxp = svX() + Math.round(s * (SVW - 1)), myp = svY() + Math.round((1f - v) * (SVH - 1));
        ctx.fill(mxp - 4, myp - 4, mxp + 5, myp + 5, 0xFF000000);
        ctx.fill(mxp - 3, myp - 3, mxp + 4, myp + 4, 0xFFFFFFFF);
        ctx.fill(mxp - 2, myp - 2, mxp + 3, myp + 3, 0xFF000000 | rgb());

        // barra de matiz
        for (int j = 0; j < SVH; j++)
            ctx.fill(hueX(), svY() + j, hueX() + HUEW, svY() + j + 1, 0xFF000000 | (MathHelper.hsvToRgb(j / (float) (SVH - 1), 1f, 1f) & 0xFFFFFF));
        int hy = svY() + Math.round(h * (SVH - 1));
        ctx.fill(hueX() - 2, hy - 1, hueX() + HUEW + 2, hy + 2, 0xFFFFFFFF);

        // cor atual + hex
        ctx.fill(x0 + 12, y0 + 156 - 20, x0 + 12 + SVW + 10 + HUEW, y0 + 156 - 4, 0xFF000000 | rgb());
        ctx.drawText(textRenderer, "Hex", x0 + 92, y0 + 169, 0xFF8A8F98, false);
        ctx.drawText(textRenderer, "R " + ((rgb() >> 16) & 255) + "  G " + ((rgb() >> 8) & 255) + "  B " + (rgb() & 255),
                x0 + 118, y0 + 169, 0xFFB0B5BE, false);

        // cores prontas
        for (int i = 0; i < PRESETS.length; i++) {
            int cx = x0 + 12 + (i % 8) * 24, cy = y0 + 192 + (i / 8) * 20;
            boolean hv = Ui.in(mx, my, cx, cy, 20, 16);
            Ui.rrect(ctx, cx, cy, 20, 16, 0xFF000000 | PRESETS[i]);
            if (hv) Ui.rborder(ctx, cx - 1, cy - 1, 22, 18, 0xFFFFFFFF);
        }
        ctx.drawCenteredTextWithShadow(textRenderer, "Clique fora do painel ou aperte Esc para voltar", x0 + PW / 2, y0 + PH + 6, 0xFF8A8F98);
        super.render(ctx, mx, my, delta);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (Ui.in(mx, my, svX(), svY(), SVW, SVH)) { drag = 1; pickSv(mx, my); return true; }
        if (Ui.in(mx, my, hueX() - 2, svY(), HUEW + 4, SVH)) { drag = 2; pickHue(my); return true; }
        for (int i = 0; i < PRESETS.length; i++) {
            int cx = px() + 12 + (i % 8) * 24, cy = py() + 192 + (i / 8) * 20;
            if (Ui.in(mx, my, cx, cy, 20, 16)) {
                float[] hsv = rgbToHsv((PRESETS[i] >> 16) & 255, (PRESETS[i] >> 8) & 255, PRESETS[i] & 255);
                h = hsv[0]; s = hsv[1]; v = hsv[2];
                apply();
                return true;
            }
        }
        if (!Ui.in(mx, my, px(), py(), PW, PH)) { close(); return true; }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (drag == 1) { pickSv(mx, my); return true; }
        if (drag == 2) { pickHue(my); return true; }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        drag = 0;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public void close() { client.setScreen(parent); }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
