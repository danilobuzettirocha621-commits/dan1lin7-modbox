package com.danilo.client.gui;

import com.danilo.client.module.Config;
import com.danilo.client.module.Module;
import com.danilo.client.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class SettingsScreen extends Screen {
    private static final int ROW = 26, PW = 372;
    /** Modulos que da para ver mudando ao vivo no jogo (o fundo da foto some e o painel vai pro lado). */
    private static final Set<String> LIVE = Set.of("viewmodel", "mira", "outline", "numdano",
            "aureola", "asas", "coroa", "aura", "orbes", "chifres", "orelhas", "lowhp", "hitcolor", "fogobaixo", "marcas");

    private static class Row {
        Setting s, g, b;      // g e b so existem nas linhas de cor
        String label;
        boolean color;
    }

    private final Screen parent;
    private final Module mod;
    private final List<Row> rows = new ArrayList<>();
    private final long openTime = System.currentTimeMillis();
    private Setting dragging;
    private double scroll = 0;

    public SettingsScreen(Screen parent, Module mod) {
        super(Text.literal(mod.name));
        this.parent = parent;
        this.mod = mod;
        List<Setting> all = new ArrayList<>();
        for (Setting s : mod.settings) if (!s.hidden) all.add(s);
        for (int i = 0; i < all.size(); i++) {
            Setting s = all.get(i);
            Row r = new Row();
            r.s = s;
            if (!s.bool && i + 2 < all.size() && s.key.endsWith("r")) {
                String p = s.key.substring(0, s.key.length() - 1);
                Setting g = all.get(i + 1), b = all.get(i + 2);
                if (g.key.equals(p + "g") && b.key.equals(p + "b")) {
                    r.g = g; r.b = b; r.color = true;
                    int c = s.name.indexOf(": ");
                    r.label = c > 0 ? s.name.substring(0, c) : s.name;
                    i += 2;
                }
            }
            rows.add(r);
        }
    }

    private boolean live() {
        return (mod.category.equals("HUD") || LIVE.contains(mod.id)) && MinecraftClient.getInstance().world != null;
    }

    private int px() { return live() ? width - PW - 24 : (width - PW) / 2; }
    private int top() { return 56; }
    private int bottom() { return height - 46; }
    private int rowY(int i) { return top() + 6 + i * ROW - (int) scroll; }
    private int sliderX() { return px() + 138; }
    private int sliderW() { return 96; }
    private int minusX() { return px() + 240; }
    private int valueX() { return px() + 258; }
    private int plusX() { return px() + 332; }
    private int toggleX() { return px() + PW - 48; }
    private int swatchX() { return px() + PW - 104; }
    private int maxScroll() { return Math.max(0, (rows.size() + 1) * ROW + 12 - (bottom() - top())); }

    private static String clip(net.minecraft.client.font.TextRenderer tr, String s, int max) {
        if (tr.getWidth(s) <= max) return s;
        while (s.length() > 1 && tr.getWidth(s + "..") > max) s = s.substring(0, s.length() - 1);
        return s + "..";
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        float ease = Ui.ease(openTime, 250f);
        boolean live = live();
        if (!live) Ui.background(ctx, width, height, mx, my, 1f, true);
        int pa = live ? 190 : Math.max(Ui.panelAlpha(), 60);
        int top = 12 + (int) ((1f - ease) * 14);
        Ui.rrect(ctx, px() - 10, top, PW + 20, height - 12 - top, Ui.argb(pa, 0x0A0C10));
        Ui.rborder(ctx, px() - 10, top, PW + 20, height - 12 - top, 0x33FFFFFF);
        ctx.fill(px() - 8, top, px() + PW + 8, top + 1, Ui.ORANGE);

        Ui.rrect(ctx, px() + 2, top + 10, 30, 30, Ui.argb(0x55, Ui.ORANGE));
        Ui.icon(ctx, mod.id, px() + 6, top + 14, 22, Ui.light());
        ctx.drawText(textRenderer, clip(textRenderer, mod.name, PW - 120), px() + 40, top + 14, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, live ? "ao vivo: veja a mudanca no jogo" : mod.category, px() + 40, top + 26,
                live ? 0xFF9CE03C : 0xFF6C727C, false);

        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        ctx.enableScissor(px() - 10, top(), px() + PW + 10, bottom());

        int y0 = rowY(0);
        hoverRow(ctx, mx, my, y0);
        ctx.drawText(textRenderer, "Ativado", px() + 10, y0 + 7, 0xFFFFFFFF, true);
        Ui.toggle(ctx, toggleX(), y0 + 3, 38, 16, mod.enabled ? 1f : 0f);

        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            Setting s = r.s;
            int y = rowY(i + 1);
            hoverRow(ctx, mx, my, y);
            ctx.drawText(textRenderer, clip(textRenderer, r.color ? r.label : s.name, 128), px() + 10, y + 7, 0xFFD6D9DE, true);
            if (r.color) {
                int col = 0xFF000000 | (s.i() << 16) | (r.g.i() << 8) | r.b.i();
                boolean hv = Ui.in(mx, my, swatchX(), y + 2, 96, 18);
                Ui.rrect(ctx, swatchX(), y + 2, 96, 18, col);
                Ui.rborder(ctx, swatchX(), y + 2, 96, 18, hv ? 0xFFFFFFFF : 0x66FFFFFF);
                int lum = (s.i() * 3 + r.g.i() * 6 + r.b.i()) / 10;
                ctx.drawCenteredTextWithShadow(textRenderer, String.format("#%06X", col & 0xFFFFFF), swatchX() + 48, y + 7,
                        lum > 140 ? 0xFF000000 : 0xFFFFFFFF);
            } else if (s.bool) {
                Ui.toggle(ctx, toggleX(), y + 3, 38, 16, s.b() ? 1f : 0f);
            } else {
                int sx = sliderX(), sw = sliderW();
                Ui.rrect(ctx, sx, y + 8, sw, 6, 0x66000000);
                double frac = (s.value - s.min) / (s.max - s.min);
                int fx = (int) (sx + sw * frac);
                if (fx - sx > 2) Ui.rrect(ctx, sx, y + 8, fx - sx, 6, Ui.ORANGE);
                Ui.rrect(ctx, fx - 4, y + 5, 8, 12, dragging == s ? Ui.light() : 0xFFFFFFFF);
                miniButton(ctx, mx, my, minusX(), y + 3, "-");
                miniButton(ctx, mx, my, plusX(), y + 3, "+");
                String val = clip(textRenderer, s.display(), 70);
                ctx.drawCenteredTextWithShadow(textRenderer, val, valueX() + 37, y + 7, s.value != s.def ? Ui.light() : 0xFFFFFFFF);
            }
        }
        ctx.disableScissor();

        int by = height - 36;
        Ui.button(ctx, textRenderer, px(), by, 120, 20, "Resetar modulo", true, Ui.in(mx, my, px(), by, 120, 20), 0);
        Ui.button(ctx, textRenderer, px() + PW - 100, by, 100, 20, "Voltar", true, Ui.in(mx, my, px() + PW - 100, by, 100, 20), Ui.ORANGE);
        ctx.drawCenteredTextWithShadow(textRenderer, "Roda do mouse muda o valor  -  botao direito volta ao padrao",
                px() + PW / 2, by - 12 + 0, 0xFF6C727C);
    }

    private void miniButton(DrawContext ctx, int mx, int my, int x, int y, String t) {
        boolean hv = Ui.in(mx, my, x, y, 16, 16);
        Ui.rrect(ctx, x, y, 16, 16, hv ? 0x66FFFFFF : 0x33FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, t, x + 8, y + 4, 0xFFFFFFFF);
    }

    private void hoverRow(DrawContext ctx, int mx, int my, int y) {
        boolean hov = Ui.in(mx, my, px(), y, PW, ROW - 2) && my >= top() && my <= bottom();
        if (hov) Ui.rrect(ctx, px(), y, PW, ROW - 2, 0x14FFFFFF);
    }

    private void applySlider(Setting s, double mx) {
        double frac = (mx - sliderX()) / sliderW();
        frac = Math.max(0, Math.min(1, frac));
        s.set(s.min + frac * (s.max - s.min));
    }

    private void nudge(Setting s, int dir) {
        double st = s.step > 0 ? s.step : (s.max - s.min) / 20.0;
        if (hasShiftDown()) st *= 5;
        s.set(s.value + dir * st);
    }

    private void resetModule() {
        mod.reset();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int by = height - 36;
        if (Ui.in(mx, my, px() + PW - 100, by, 100, 20)) { close(); return true; }
        if (Ui.in(mx, my, px(), by, 120, 20)) { resetModule(); return true; }
        if (my < top() || my > bottom()) return super.mouseClicked(mx, my, button);

        if (Ui.in(mx, my, toggleX() - 4, rowY(0), 46, 22)) { mod.enabled = !mod.enabled; return true; }

        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            Setting s = r.s;
            int y = rowY(i + 1);
            if (r.color) {
                if (Ui.in(mx, my, swatchX(), y + 2, 96, 18)) {
                    if (button == 1) { s.set(s.def); r.g.set(r.g.def); r.b.set(r.b.def); }
                    else client.setScreen(new ColorPickerScreen(this, r.label, s, r.g, r.b, live()));
                    return true;
                }
            } else if (s.bool) {
                if (Ui.in(mx, my, toggleX() - 4, y, 46, 22)) { s.set(s.b() ? 0 : 1); return true; }
            } else {
                if (Ui.in(mx, my, minusX(), y + 3, 16, 16)) { nudge(s, -1); return true; }
                if (Ui.in(mx, my, plusX(), y + 3, 16, 16)) { nudge(s, 1); return true; }
                if (Ui.in(mx, my, sliderX() - 6, y, sliderW() + 12, 22)) {
                    if (button == 1) { s.set(s.def); return true; }
                    dragging = s;
                    applySlider(s, mx);
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging != null) { applySlider(dragging, mx); return true; }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        // roda sobre uma opcao numerica = muda o valor; fora disso rola a lista
        if (mx >= px() && mx < px() + PW && my >= top() && my <= bottom()) {
            for (int i = 0; i < rows.size(); i++) {
                Row r = rows.get(i);
                if (r.color || r.s.bool) continue;
                int y = rowY(i + 1);
                if (Ui.in(mx, my, sliderX() - 6, y, plusX() + 22 - sliderX() + 6, 22)) {
                    nudge(r.s, amount > 0 ? 1 : -1);
                    return true;
                }
            }
        }
        scroll = Math.max(0, Math.min(scroll - amount * 20, maxScroll()));
        return true;
    }

    @Override
    public void close() { client.setScreen(parent); }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
