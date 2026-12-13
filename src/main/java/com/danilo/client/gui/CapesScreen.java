package com.danilo.client.gui;

import com.danilo.client.module.Config;
import com.danilo.client.module.Modules;
import com.danilo.client.render.CapeManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.List;

public class CapesScreen extends Screen {
    private static final int CW = 74, CHH = 118, GAP = 8;

    private final Screen parent;
    private final long openTime = System.currentTimeMillis();
    private double scroll = 0;
    private String status = "";
    private long statusAt = 0;

    public CapesScreen(Screen parent) {
        super(Text.literal("Capas"));
        this.parent = parent;
    }

    @Override
    protected void init() { CapeManager.ensure(); }

    private int pw() { return Math.min(560, width - 16); }
    private int px() { return (width - pw()) / 2; }
    private int ph() { return height - 24; }
    private int cols() { return Math.max(1, (pw() - 24 + GAP) / (CW + GAP)); }
    private int gridX() { return px() + (pw() - (cols() * (CW + GAP) - GAP)) / 2; }
    private int viewTop() { return 12 + 62; }
    private int viewBottom() { return 12 + ph() - 52; }
    private int cardX(int i) { return gridX() + (i % cols()) * (CW + GAP); }
    private int cardY(int i) { return viewTop() + 4 + (i / cols()) * (CHH + GAP) - (int) scroll; }
    private int maxScroll() {
        int rows = (CapeManager.LIST.size() + cols() - 1) / cols();
        return Math.max(0, rows * (CHH + GAP) + 8 - (viewBottom() - viewTop()));
    }

    private void say(String s) { status = s; statusAt = System.currentTimeMillis(); }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        float ease = Ui.ease(openTime, 250f);
        Ui.background(ctx, width, height, mx, my, 1f, true);
        int pa = Math.max(Ui.panelAlpha(), 60);
        int py = 12 + (int) ((1f - ease) * 14);
        Ui.rrect(ctx, px(), py, pw(), ph(), Ui.argb(pa, 0x0A0C10));
        Ui.rborder(ctx, px(), py, pw(), ph(), 0x33FFFFFF);
        ctx.fill(px() + 2, py, px() + pw() - 2, py + 1, Ui.ORANGE);

        Ui.icon(ctx, "capa", px() + 12, py + 11, 20, Ui.light());
        ctx.drawText(textRenderer, "CAPAS", px() + 38, py + 12, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, "so voce ve  -  aparece em 3a pessoa (F5)", px() + 38, py + 24, 0xFF6C727C, false);
        ctx.drawText(textRenderer, "Usar capa", px() + pw() - 12 - 38 - 8 - textRenderer.getWidth("Usar capa"), py + 17, 0xFFD6D9DE, false);
        Ui.toggle(ctx, px() + pw() - 50, py + 14, 38, 16, Modules.CAPE.enabled ? 1f : 0f);
        ctx.fill(px() + 10, py + 44, px() + pw() - 10, py + 45, 0x22FFFFFF);

        List<CapeManager.Cape> list = CapeManager.LIST;
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        int sel = CapeManager.index();

        ctx.enableScissor(px() + 4, viewTop() + (py - 12) - 4, px() + pw() - 4, viewBottom());
        for (int i = 0; i < list.size(); i++) {
            CapeManager.Cape c = list.get(i);
            int x = cardX(i), y = cardY(i) + (py - 12);
            if (y + CHH < viewTop() || y > viewBottom()) continue;
            boolean hv = Ui.in(mx, my, x, y, CW, CHH) && my >= viewTop() && my <= viewBottom();
            boolean act = i == sel && Modules.CAPE.enabled;
            Ui.rrect(ctx, x, y, CW, CHH, hv ? 0x66222B35 : Ui.argb(Math.min(255, pa + 40), 0x10131A));
            Ui.rborder(ctx, x, y, CW, CHH, act ? Ui.ORANGE : (hv ? 0x66FFFFFF : 0x18FFFFFF));
            ctx.drawTexture(c.tex, x + 12, y + 8, 50, 80, (float) c.u(), (float) c.v(), c.rw(), c.rh(), c.texW, c.texH);
            String name = c.label;
            ctx.drawCenteredTextWithShadow(textRenderer, name, x + CW / 2, y + 94, act ? Ui.light() : 0xFFFFFFFF);
            if (c.custom) ctx.drawCenteredTextWithShadow(textRenderer, "sua", x + CW / 2, y + 105, 0xFF86D12B);
            else if (act) ctx.drawCenteredTextWithShadow(textRenderer, "em uso", x + CW / 2, y + 105, 0xFF86D12B);
        }
        ctx.disableScissor();

        int by = py + ph() - 30;
        int bw = (pw() - 24 - 16) / 3;
        Ui.button(ctx, textRenderer, px() + 12, by, bw, 20, "Abrir pasta de capas", true, Ui.in(mx, my, px() + 12, by, bw, 20), 0);
        Ui.button(ctx, textRenderer, px() + 20 + bw, by, bw, 20, "Recarregar", true, Ui.in(mx, my, px() + 20 + bw, by, bw, 20), 0);
        Ui.button(ctx, textRenderer, px() + 28 + bw * 2, by, bw, 20, "Voltar", true, Ui.in(mx, my, px() + 28 + bw * 2, by, bw, 20), Ui.ORANGE);

        String msg = (System.currentTimeMillis() - statusAt < 4500 && !status.isEmpty()) ? status
                : "Sua capa: coloque um .png de capa (64x32, 128x64, 256x128...) na pasta.";
        ctx.drawCenteredTextWithShadow(textRenderer, msg, width / 2, py + ph() - 44, 0xFF8A8F98);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int py = 12;
        int by = py + ph() - 30, bw = (pw() - 24 - 16) / 3;
        if (Ui.in(mx, my, px() + pw() - 50, py + 14, 38, 16)) { Modules.CAPE.enabled = !Modules.CAPE.enabled; return true; }
        if (Ui.in(mx, my, px() + 12, by, bw, 20)) {
            try { Util.getOperatingSystem().open(CapeManager.dir().toFile()); say("Pasta aberta."); }
            catch (Exception e) { say("Nao consegui abrir a pasta."); }
            return true;
        }
        if (Ui.in(mx, my, px() + 20 + bw, by, bw, 20)) {
            CapeManager.reload();
            say("Capas recarregadas: " + CapeManager.LIST.size());
            return true;
        }
        if (Ui.in(mx, my, px() + 28 + bw * 2, by, bw, 20)) { close(); return true; }
        if (my >= viewTop() && my <= viewBottom()) {
            for (int i = 0; i < CapeManager.LIST.size(); i++) {
                if (Ui.in(mx, my, cardX(i), cardY(i), CW, CHH)) {
                    Modules.CAPE.get("capa").set(i);
                    Modules.CAPE.enabled = true;
                    say("Capa escolhida: " + CapeManager.LIST.get(i).label);
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        scroll = Math.max(0, Math.min(scroll - amount * 30, maxScroll()));
        return true;
    }

    @Override
    public void close() { client.setScreen(parent); }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
