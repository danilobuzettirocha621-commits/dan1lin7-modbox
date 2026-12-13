package com.danilo.client.gui;

import com.danilo.client.module.Config;
import com.danilo.client.module.Module;
import com.danilo.client.module.Modules;
import com.danilo.client.render.HudRender;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Map;

/**
 * Editor do HUD no estilo Feather: arraste os blocos, puxe o canto para aumentar,
 * X desliga, engrenagem abre as opcoes, e o botao MODS no meio abre o menu.
 */
public class HudEditorScreen extends Screen {
    private static final int HANDLE = 9, SNAP = 4;

    private final Screen parent;
    private Module selected, dragging, resizing;
    private double grabX, grabY, startScale, startWidth;
    private int guideX = -1, guideY = -1;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("Editar HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() { HudRender.editing = true; }

    // ---------- areas clicaveis ----------
    private int[] closeBtn(int[] b) { return new int[]{Math.min(width - HANDLE, b[0] + b[2] - 3), Math.max(0, b[1] - 6)}; }
    private int[] gearBtn(int[] b) { return new int[]{Math.max(0, b[0] - 6), Math.max(0, b[1] - 6)}; }
    private int[] sizeBtn(int[] b) {
        return new int[]{Math.min(width - HANDLE, b[0] + b[2] - 3), Math.min(height - HANDLE, b[1] + b[3] - 3)};
    }

    private static boolean on(double mx, double my, int[] p) { return Ui.in(mx, my, p[0], p[1], HANDLE, HANDLE); }

    private Module at(double mx, double my) {
        Module found = null;                 // o ultimo desenhado fica por cima
        for (Map.Entry<Module, int[]> e : HudRender.BOUNDS.entrySet()) {
            int[] b = e.getValue();
            if (Ui.in(mx, my, b[0], b[1], b[2], b[3]) || on(mx, my, closeBtn(b)) || on(mx, my, gearBtn(b))
                    || on(mx, my, sizeBtn(b))) found = e.getKey();
        }
        return found;
    }

    private boolean onMods(double mx, double my) { return Ui.in(mx, my, width / 2 - 50, height / 2 - 13, 100, 26); }
    private boolean onReset(double mx, double my) { return Ui.in(mx, my, width / 2 - 36, height / 2 + 18, 72, 14); }

    // ---------- desenho ----------
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        Ui.refreshTheme();
        ctx.fill(0, 0, width, height, 0x66000000);

        boolean mh = onMods(mx, my) && dragging == null;
        Ui.shadow(ctx, width / 2 - 50, height / 2 - 13, 100, 26, 8);
        Ui.vround(ctx, width / 2 - 50, height / 2 - 13, 100, 26, 8, mh ? Ui.light() : Ui.ORANGE,
                Ui.lerp(Ui.ORANGE, 0xFF000000, mh ? 0.1f : 0.3f));
        ctx.drawCenteredTextWithShadow(textRenderer, "MODS", width / 2, height / 2 - 4, 0xFFFFFFFF);
        Ui.round(ctx, width / 2 - 36, height / 2 + 18, 72, 14, 6, onReset(mx, my) ? 0x60FFFFFF : 0x30000000);
        ctx.drawCenteredTextWithShadow(textRenderer, "Resetar", width / 2, height / 2 + 21, 0xFFC8CDD6);

        HudRender.render(ctx, delta);

        Module hover = dragging != null ? dragging : resizing != null ? resizing : at(mx, my);
        for (Map.Entry<Module, int[]> e : HudRender.BOUNDS.entrySet()) {
            int[] b = e.getValue();
            boolean active = e.getKey() == hover || e.getKey() == selected;
            Ui.round(ctx, b[0] - 1, b[1] - 1, b[2] + 2, b[3] + 2, 3, active ? Ui.argb(0x38, Ui.ORANGE) : 0x14FFFFFF);
            ctx.drawBorder(b[0] - 1, b[1] - 1, b[2] + 2, b[3] + 2, active ? Ui.ORANGE : 0x70FFFFFF);
        }
        int[] b = hover == null ? (selected == null ? null : HudRender.BOUNDS.get(selected)) : HudRender.BOUNDS.get(hover);
        if (b != null && dragging == null) {
            handle(ctx, mx, my, closeBtn(b), "x", 0xFFE5484D);
            int[] g = gearBtn(b);
            handle(ctx, mx, my, g, "", 0xFF2A303C);
            Ui.icon(ctx, "gear", g[0] + 1, g[1] + 1, HANDLE - 2, 0xFFFFFFFF);
            handle(ctx, mx, my, sizeBtn(b), "", Ui.ORANGE);
        }

        if (guideX >= 0) ctx.fill(guideX, 0, guideX + 1, height, Ui.argb(0xC0, Ui.ORANGE));
        if (guideY >= 0) ctx.fill(0, guideY, width, guideY + 1, Ui.argb(0xC0, Ui.ORANGE));
    }

    private void handle(DrawContext ctx, int mx, int my, int[] p, String label, int color) {
        boolean hv = on(mx, my, p);
        Ui.round(ctx, p[0], p[1], HANDLE, HANDLE, 3, hv ? Ui.lerp(color, 0xFFFFFFFF, 0.3f) : color);
        if (!label.isEmpty()) ctx.drawText(textRenderer, label, p[0] + 2, p[1], 0xFFFFFFFF, false);
    }

    // ---------- mouse ----------
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        Module m = at(mx, my);
        if (m == null) {
            selected = null;
            if (onMods(mx, my)) client.setScreen(parent != null ? parent : new MenuScreen());
            else if (onReset(mx, my)) reset();
            return true;
        }
        selected = m;
        int[] b = HudRender.BOUNDS.get(m);
        if (on(mx, my, closeBtn(b))) {
            m.enabled = false;
            selected = null;
        } else if (button == 1 || on(mx, my, gearBtn(b))) {
            HudRender.editing = false;
            client.setScreen(new SettingsScreen(this, m));
        } else if (on(mx, my, sizeBtn(b))) {
            resizing = m;
            startScale = m.f("escala");
            startWidth = b[2];
        } else {
            dragging = m;
            grabX = mx - b[0];
            grabY = my - b[1];
        }
        return true;
    }

    private void reset() {
        for (Module m : Modules.ALL) {
            if (!m.category.equals("HUD")) continue;
            m.get("x").value = m.get("x").def;
            m.get("y").value = m.get("y").def;
            m.get("escala").value = m.get("escala").def;
        }
    }

    /** Devolve a posicao grudada na linha mais perto; snapped[0] recebe a linha (ou -1). */
    private double snap(double pos, int size, int screen, boolean horizontal, int[] snapped) {
        double best = SNAP, result = pos;
        snapped[0] = -1;
        java.util.List<Integer> lines = new java.util.ArrayList<>();
        lines.add(2);
        lines.add(screen / 2);
        lines.add(screen - 2);
        for (Map.Entry<Module, int[]> e : HudRender.BOUNDS.entrySet()) {
            if (e.getKey() == dragging) continue;
            int[] o = e.getValue();
            int start = horizontal ? o[0] : o[1], len = horizontal ? o[2] : o[3];
            lines.add(start);
            lines.add(start + len / 2);
            lines.add(start + len);
        }
        for (int line : lines) {
            for (double anchor : new double[]{0, size / 2.0, size}) {
                double d = line - (pos + anchor);
                if (Math.abs(d) < best) {
                    best = Math.abs(d);
                    result = pos + d;
                    snapped[0] = Math.min(screen - 1, line);
                }
            }
        }
        return result;
    }

    private void place(Module m, int[] b, double x, double y) {
        x = Math.max(0, Math.min(width - b[2], x));
        y = Math.max(0, Math.min(height - b[3], y));
        m.get("x").set(x * 100.0 / width);
        m.get("y").set(y * 100.0 / height);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (resizing != null) {
            int[] b = HudRender.BOUNDS.get(resizing);
            if (b != null) resizing.get("escala").set(startScale * Math.max(1, mx - b[0]) / startWidth);
            return true;
        }
        if (dragging == null) return false;
        int[] b = HudRender.BOUNDS.get(dragging);
        if (b == null) return true;
        int[] gx = new int[1], gy = new int[1];
        double x = snap(mx - grabX, b[2], width, true, gx);
        double y = snap(my - grabY, b[3], height, false, gy);
        guideX = gx[0];
        guideY = gy[0];
        place(dragging, b, x, y);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        resizing = null;
        guideX = guideY = -1;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        Module m = at(mx, my);
        if (m != null) {
            selected = m;
            m.get("escala").set(m.f("escala") + (amount > 0 ? 0.1 : -0.1));
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) { client.setScreen(null); return true; }
        int[] b = selected == null ? null : HudRender.BOUNDS.get(selected);
        if (b != null) {
            int ax = keyCode == GLFW.GLFW_KEY_LEFT ? -1 : keyCode == GLFW.GLFW_KEY_RIGHT ? 1 : 0;
            int ay = keyCode == GLFW.GLFW_KEY_UP ? -1 : keyCode == GLFW.GLFW_KEY_DOWN ? 1 : 0;
            if (ax != 0 || ay != 0) { place(selected, b, b[0] + ax, b[1] + ay); return true; }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() { client.setScreen(parent); }

    @Override
    public void removed() {
        HudRender.editing = false;
        Config.save();
    }

    @Override
    public boolean shouldPause() { return false; }
}
