package com.danilo.client.gui;

import com.danilo.client.module.Config;
import com.danilo.client.module.Module;
import com.danilo.client.module.Modules;
import com.danilo.client.module.Profiles;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MenuScreen extends Screen {
    // filtros (0-3) e telas separadas (4 = Capas, 5 = Profiles, 6 = Otimizar)
    private static final String[] NAV = {"Todos", "HUD", "PvP", "Cosmetics", "Capas", "Profiles", "Otimizar"};
    private static final String[] NAV_ICON = {"cat_all", "cat_hud", "cat_pvp", "cat_cosmetics", "cat_capes", "cat_profiles", "otimizar"};
    private static final String[] CATS = {"All", "HUD", "PvP", "Cosmetics"};
    private static final int GAP = 8, CH = 56, NAV_H = 24, HEAD = 46;
    private static int lastTab = 0;

    private final long openTime = System.currentTimeMillis();
    private final Map<Module, Float> hov = new HashMap<>();
    private final Map<Module, Float> on = new HashMap<>();
    private int tab = lastTab;
    private float navSel = lastTab;
    private double scroll = 0, scrollTarget = 0;
    private String query = "";
    private int px, py, pw, ph;

    public MenuScreen() {
        super(Text.literal("Danilo Client"));
    }

    private int sb() { return pw >= 420 ? 118 : 40; }
    private boolean compact() { return sb() < 100; }
    private int mx0() { return px + sb() + 10; }
    private int mw() { return pw - sb() - 20; }

    private void layout(float ease) {
        pw = Math.min(580, Math.max(340, (int) (width * 0.68f)));
        pw = Math.min(pw, width - 16);
        int pos = width < 440 ? 1 : Modules.MENUBG.i("posicao");
        int slide = (int) ((1f - ease) * 30);
        px = pos == 0 ? 14 - slide : (pos == 2 ? width - pw - 14 + slide : (width - pw) / 2);
        ph = Math.min(height - 20, 390);
        py = (height - ph) / 2 + (pos == 1 ? (int) ((1f - ease) * 18) : 0);
    }

    private List<Module> visible() {
        List<Module> list = new ArrayList<>();
        String q = query.toLowerCase();
        for (Module m : Modules.ALL) {
            if (tab > 0 && !m.category.equals(CATS[tab])) continue;
            if (!q.isEmpty() && !m.name.toLowerCase().contains(q) && !m.id.contains(q)) continue;
            list.add(m);
        }
        return list;
    }

    private int cols() { return mw() >= 420 ? 3 : (mw() >= 270 ? 2 : 1); }
    private int cw() { return (mw() - GAP * (cols() - 1)) / cols(); }
    private int cx(int i) { return mx0() + (i % cols()) * (cw() + GAP); }
    private int viewTop() { return py + HEAD + 4; }
    private int viewBottom() { return py + ph - 8; }
    private int cy(int i) { return viewTop() + 4 + (i / cols()) * (CH + GAP) - (int) scroll; }

    private int maxScroll(int count) {
        int rows = (count + cols() - 1) / cols();
        int content = rows * (CH + GAP) + 8;
        return Math.max(0, content - (viewBottom() - viewTop()));
    }

    private int navGap() { return ph < HEAD + 7 * 27 + 40 ? 1 : 3; }
    private int navY(int i) { return py + HEAD + 8 + i * (NAV_H + navGap()) + (i >= 4 ? 7 : 0); }

    // barra de cima: busca e botao de editar o HUD
    private int editW() { return 78; }
    private int editX() { return px + pw - editW() - 10; }
    private int searchW() { return Math.min(150, pw - editW() - 130); }
    private int searchX() { return editX() - searchW() - 6; }

    private static String clip(net.minecraft.client.font.TextRenderer tr, String s, int max) {
        if (tr.getWidth(s) <= max) return s;
        while (s.length() > 1 && tr.getWidth(s + "..") > max) s = s.substring(0, s.length() - 1);
        return s + "..";
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        float ease = Ui.ease(openTime, 380f);
        layout(ease);
        Ui.background(ctx, width, height, mx, my, ease, false);
        MatrixStack ms = ctx.getMatrices();
        int pa = Ui.panelAlpha();
        int glass = Math.min(235, pa + 135);

        // janela
        Ui.shadow(ctx, px, py, pw, ph, 12);
        Ui.vround(ctx, px, py, pw, ph, 12, Ui.argb(glass, 0x12151E), Ui.argb(Math.min(245, glass + 15), 0x080A0F));
        Ui.ring(ctx, px, py, pw, ph, 12, 0x26FFFFFF);

        // cabecalho: logo, busca, editar HUD
        Ui.vround(ctx, px + 10, py + 10, 26, 26, 8, Ui.light(), Ui.lerp(Ui.ORANGE, 0xFF000000, 0.25f));
        ms.push();
        ms.translate(px + 18.5f, py + 16, 0);
        ms.scale(1.7f, 1.7f, 1f);
        ctx.drawText(textRenderer, "D", 0, 0, 0xFFFFFFFF, true);
        ms.pop();
        if (searchX() > px + 130) {
            ctx.drawText(textRenderer, "DANILO", px + 43, py + 14, 0xFFFFFFFF, true);
            ctx.drawText(textRenderer, "CLIENT", px + 43, py + 25, Ui.ORANGE, false);
        }
        int sx = searchX(), sy = py + 13;
        Ui.round(ctx, sx, sy, searchW(), 20, 10, 0x60000000);
        Ui.ring(ctx, sx, sy, searchW(), 20, 10, query.isEmpty() ? 0x1EFFFFFF : Ui.argb(0xB0, Ui.ORANGE));
        boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
        String shown = query.isEmpty() ? "Digite para buscar" : clip(textRenderer, query, searchW() - 22) + (blink ? "|" : "");
        ctx.drawText(textRenderer, clip(textRenderer, shown, searchW() - 14), sx + 9, sy + 6, query.isEmpty() ? 0xFF6D7380 : 0xFFFFFFFF, false);

        boolean eh = Ui.in(mx, my, editX(), sy, editW(), 20);
        Ui.vround(ctx, editX(), sy, editW(), 20, 10, eh ? Ui.light() : Ui.ORANGE, Ui.lerp(Ui.ORANGE, 0xFF000000, eh ? 0.05f : 0.2f));
        ctx.drawCenteredTextWithShadow(textRenderer, "Editar HUD", editX() + editW() / 2, sy + 6, 0xFFFFFFFF);
        ctx.fill(px + 10, py + HEAD - 1, px + pw - 10, py + HEAD, 0x18FFFFFF);

        // navegacao
        navSel += (Math.min(tab, 3) - navSel) * 0.25f;
        int selY = navY(0) + Math.round(navSel * (NAV_H + navGap()));
        Ui.round(ctx, px + 8, selY, sb() - 12, NAV_H, 8, Ui.argb(0x48, Ui.ORANGE));
        Ui.round(ctx, px + 8, selY + 6, 3, NAV_H - 12, 1, Ui.ORANGE);
        for (int i = 0; i < NAV.length; i++) {
            int y = navY(i);
            boolean act = i == tab, hv = Ui.in(mx, my, px + 8, y, sb() - 12, NAV_H);
            if (!act && hv) Ui.round(ctx, px + 8, y, sb() - 12, NAV_H, 8, 0x1CFFFFFF);
            int col = act ? 0xFFFFFFFF : (hv ? 0xFFE0E3E8 : 0xFF8D94A1);
            Ui.icon(ctx, NAV_ICON[i], px + (compact() ? sb() / 2 - 6 : 16), y + 4, 16, act ? Ui.light() : col);
            if (!compact()) ctx.drawText(textRenderer, NAV[i], px + 39, y + 8, col, false);
        }
        ctx.fill(px + 14, navY(4) - 5, px + sb() - 8, navY(4) - 4, 0x1EFFFFFF);
        if (!compact() && navY(NAV.length - 1) + NAV_H + 24 < py + ph) {
            String prof = Profiles.current == null ? "sem profile" : Profiles.current;
            ctx.drawText(textRenderer, clip(textRenderer, prof, sb() - 24), px + 14, py + ph - 18, 0xFF6C727C, false);
        }

        // cartoes
        List<Module> list = visible();
        scrollTarget = Math.max(0, Math.min(scrollTarget, maxScroll(list.size())));
        scroll += (scrollTarget - scroll) * 0.3;

        ctx.enableScissor(mx0() - 3, viewTop(), mx0() + mw() + 3, viewBottom());
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int x = cx(i), y = cy(i), w = cw();
            if (y + CH < viewTop() - 4 || y > viewBottom()) continue;

            float appear = Math.max(0f, Math.min(1f, (System.currentTimeMillis() - openTime - i * 22L) / 260f));
            appear = 1f - (1f - appear) * (1f - appear);

            boolean hovered = Ui.in(mx, my, x, y, w, CH) && my >= viewTop() && my <= viewBottom();
            float h0 = hov.getOrDefault(m, 0f);
            h0 += ((hovered ? 1f : 0f) - h0) * 0.3f;
            hov.put(m, h0);
            float o0 = on.getOrDefault(m, m.enabled ? 1f : 0f);
            o0 += ((m.enabled ? 1f : 0f) - o0) * 0.25f;
            on.put(m, o0);

            int yy = y - Math.round(h0 * 2) + Math.round((1f - appear) * 10);
            int base = Ui.lerp(0x1AFFFFFF, 0x2CFFFFFF, h0);
            int tintTop = Ui.lerp(base, Ui.argb(0x58 + (int) (h0 * 20), Ui.ORANGE), o0);
            Ui.vround(ctx, x, yy, w, CH, 9, Ui.fade(tintTop, appear), Ui.fade(base, appear));
            Ui.ring(ctx, x, yy, w, CH, 9, Ui.fade(Ui.lerp(0x16FFFFFF, Ui.argb(0xC0, Ui.ORANGE), Math.max(h0 * 0.8f, o0 * 0.55f)), appear));
            if (appear < 0.2f) continue;

            Ui.round(ctx, x + 8, yy + 8, 26, 26, 8, Ui.lerp(0x38000000, Ui.ORANGE, o0));
            Ui.icon(ctx, m.id, x + 12, yy + 12, 18, Ui.lerp(0xFFA0A6AF, 0xFFFFFFFF, o0));

            // nome em ate duas linhas
            List<net.minecraft.text.OrderedText> lines = textRenderer.wrapLines(Text.literal(m.name), w - 46);
            int n = Math.min(2, lines.size());
            for (int k = 0; k < n; k++)
                ctx.drawText(textRenderer, lines.get(k), x + 40, yy + (n == 1 ? 17 : 11) + k * 10,
                        Ui.lerp(0xFFB9BFC9, 0xFFFFFFFF, o0), true);

            Ui.toggle(ctx, x + 8, yy + CH - 17, 26, 12, o0);
            ctx.drawText(textRenderer, m.enabled ? "Ligado" : "Desligado", x + 40, yy + CH - 15,
                    Ui.lerp(0xFF6D7380, Ui.light(), o0), false);
            boolean hg = Ui.in(mx, my, x + w - 24, y + CH - 21, 20, 18);
            Ui.round(ctx, x + w - 24, yy + CH - 21, 18, 16, 5, hg ? Ui.argb(0x90, Ui.ORANGE) : 0x20FFFFFF);
            Ui.icon(ctx, "gear", x + w - 21, yy + CH - 19, 12, hg ? 0xFFFFFFFF : 0xFFB0B5BE);
        }
        ctx.disableScissor();

        if (list.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, "Nada encontrado", mx0() + mw() / 2, py + 90, 0xFF7C828B);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        layout(1f);
        if (Ui.in(mx, my, editX(), py + 13, editW(), 20)) { client.setScreen(new HudEditorScreen(this)); return true; }
        for (int i = 0; i < NAV.length; i++) {
            if (Ui.in(mx, my, px + 8, navY(i), sb() - 12, NAV_H)) {
                if (i == 4) client.setScreen(new CapesScreen(this));
                else if (i == 5) client.setScreen(new ProfilesScreen(this));
                else if (i == 6) client.setScreen(new OptimizeScreen(this));
                else { tab = i; lastTab = i; scroll = 0; scrollTarget = 0; }
                return true;
            }
        }
        if (my < viewTop() || my > viewBottom() || mx < mx0() || mx > mx0() + mw())
            return super.mouseClicked(mx, my, button);
        List<Module> list = visible();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int x = cx(i), y = cy(i), w = cw();
            if (!Ui.in(mx, my, x, y, w, CH)) continue;
            boolean gear = Ui.in(mx, my, x + w - 24, y + CH - 21, 20, 18);
            if (gear || button == 1) {
                client.setScreen(m == Modules.CAPE ? new CapesScreen(this)
                        : m == Modules.AUTOTEXT ? new AutoTextScreen(this) : new SettingsScreen(this, m));
            } else {
                m.enabled = !m.enabled;
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        scrollTarget = Math.max(0, Math.min(scrollTarget - amount * 30, maxScroll(visible().size())));
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (chr >= 32 && chr != 127 && query.length() < 24) {
            query += chr;
            scroll = 0; scrollTarget = 0;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) {
            query = query.substring(0, query.length() - 1);
            scroll = 0; scrollTarget = 0;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
