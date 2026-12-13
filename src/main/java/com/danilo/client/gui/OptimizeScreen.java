package com.danilo.client.gui;

import com.danilo.client.module.Config;
import com.danilo.client.module.Module;
import com.danilo.client.module.Modules;
import com.danilo.client.module.Optimizer;
import com.danilo.client.render.HudRender;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Aba de otimizacao: botoes de 1 clique e cada opcao separada. */
public class OptimizeScreen extends Screen {
    private static class Item {
        String name;
        Supplier<String> value;
        Runnable next;
    }

    private final Screen parent;
    private final List<Item> items = new ArrayList<>();
    private final long openTime = System.currentTimeMillis();
    private String status = "";
    private double scroll = 0;

    public OptimizeScreen(Screen parent) {
        super(Text.literal("Otimizar"));
        this.parent = parent;
        GameOptions o = MinecraftClient.getInstance().options;
        item("Distancia de renderizacao", () -> o.getViewDistance().getValue() + " chunks", () -> {
            int v = o.getViewDistance().getValue();
            o.getViewDistance().setValue(v >= 16 ? 4 : v + 2);
        });
        item("Graficos", () -> o.getGraphicsMode().getValue() == GraphicsMode.FAST ? "Rapido" : "Bonito", () ->
                o.getGraphicsMode().setValue(o.getGraphicsMode().getValue() == GraphicsMode.FAST ? GraphicsMode.FANCY : GraphicsMode.FAST));
        item("Particulas", () -> {
            ParticlesMode p = o.getParticles().getValue();
            return p == ParticlesMode.ALL ? "Todas" : p == ParticlesMode.DECREASED ? "Menos" : "Minimo";
        }, () -> o.getParticles().setValue(ParticlesMode.values()[(o.getParticles().getValue().ordinal() + 1) % 3]));
        item("Nuvens", () -> o.getCloudRenderMode().getValue() == CloudRenderMode.OFF ? "Desligadas" : "Ligadas", () ->
                o.getCloudRenderMode().setValue(o.getCloudRenderMode().getValue() == CloudRenderMode.OFF ? CloudRenderMode.FAST : CloudRenderMode.OFF));
        item("Sombras de entidades", () -> onOff(o.getEntityShadows().getValue()), () ->
                o.getEntityShadows().setValue(!o.getEntityShadows().getValue()));
        item("Iluminacao suave", () -> onOff(o.getAo().getValue()), () -> o.getAo().setValue(!o.getAo().getValue()));
        item("VSync", () -> onOff(o.getEnableVsync().getValue()), () -> o.getEnableVsync().setValue(!o.getEnableVsync().getValue()));
        module("Sem chuva", Modules.NORAIN);
        module("Fogo baixo", Modules.LOWFIRE);
        module("Sem tremor de dano", Modules.NOHURT);
        module("Sem balanco ao andar", Modules.NOBOB);
        module("FOV fixo", Modules.FOVFIX);
        module("Particulas de cosmetico (brilhos)", Modules.SPARKLES);
        module("Aura no chao", Modules.AURA);
        module("Orbes girando", Modules.ORBS);
    }

    private static String onOff(boolean b) { return b ? "Ligado" : "Desligado"; }

    private void item(String name, Supplier<String> value, Runnable next) {
        Item i = new Item();
        i.name = name; i.value = value;
        i.next = () -> {
            next.run();
            MinecraftClient mc = MinecraftClient.getInstance();
            mc.options.write();
            mc.worldRenderer.reload();
        };
        items.add(i);
    }

    private void module(String name, Module m) {
        Item i = new Item();
        i.name = name;
        i.value = () -> onOff(m.enabled);
        i.next = () -> m.enabled = !m.enabled;
        items.add(i);
    }

    private int pw() { return Math.min(440, width - 16); }
    private int px() { return (width - pw()) / 2; }
    private int listTop() { return 96; }
    private int listBottom() { return height - 56; }
    private int maxScroll() { return Math.max(0, items.size() * 22 - (listBottom() - listTop())); }
    private int bw() { return (pw() - 36) / 3; }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        float ease = Ui.ease(openTime, 250f);
        Ui.background(ctx, width, height, mx, my, 1f, true);
        int top = 12 + (int) ((1f - ease) * 14);
        Ui.shadow(ctx, px(), top, pw(), height - 12 - top, 10);
        Ui.round(ctx, px(), top, pw(), height - 12 - top, 10, 0xD80B0E14);
        Ui.ring(ctx, px(), top, pw(), height - 12 - top, 10, 0x2AFFFFFF);

        Ui.round(ctx, px() + 12, top + 10, 30, 30, 8, Ui.argb(0x55, Ui.ORANGE));
        Ui.icon(ctx, "otimizar", px() + 16, top + 14, 22, Ui.light());
        ctx.drawText(textRenderer, "OTIMIZAR", px() + 50, top + 14, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, HudRender.fps() + " FPS agora", px() + 50, top + 27, 0xFF9CE03C, false);

        String[] top3 = {"FPS MAXIMO", "Equilibrado", "Voltar ao antigo"};
        for (int i = 0; i < 3; i++) {
            int x = px() + 12 + i * (bw() + 6);
            boolean en = i < 2 || Optimizer.canRestore();
            Ui.button(ctx, textRenderer, x, 62, bw(), 24, top3[i], en, en && Ui.in(mx, my, x, 62, bw(), 24),
                    i == 0 ? Ui.ORANGE : 0xF0222834);
        }

        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        ctx.enableScissor(px(), listTop(), px() + pw(), listBottom());
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            int y = listTop() + i * 22 - (int) scroll;
            boolean hv = Ui.in(mx, my, px() + 12, y, pw() - 24, 20) && my >= listTop() && my <= listBottom();
            Ui.round(ctx, px() + 12, y, pw() - 24, 20, 6, hv ? 0x30FFFFFF : 0x14FFFFFF);
            ctx.drawText(textRenderer, it.name, px() + 20, y + 6, 0xFFE2E5EB, false);
            String v = it.value.get();
            ctx.drawText(textRenderer, v, px() + pw() - 20 - textRenderer.getWidth(v), y + 6, Ui.light(), false);
        }
        ctx.disableScissor();

        ctx.drawCenteredTextWithShadow(textRenderer, status.isEmpty() ? "Dica: o mod Sodium junto com este aumenta muito o FPS." : status,
                width / 2, height - 50, 0xFF8A8F98);
        Ui.button(ctx, textRenderer, width / 2 - 60, height - 36, 120, 20, "Voltar", true,
                Ui.in(mx, my, width / 2 - 60, height - 36, 120, 20), 0xF0222834);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (Ui.in(mx, my, width / 2 - 60, height - 36, 120, 20)) { close(); return true; }
        for (int i = 0; i < 3; i++) {
            if (!Ui.in(mx, my, px() + 12 + i * (bw() + 6), 62, bw(), 24)) continue;
            if (i < 2) {
                Optimizer.preset(i);
                status = "Pronto! Configuracoes aplicadas.";
            } else if (Optimizer.canRestore()) {
                status = Optimizer.restore() ? "Video voltou como estava." : "Nao consegui restaurar.";
            }
            return true;
        }
        if (my >= listTop() && my <= listBottom()) {
            for (int i = 0; i < items.size(); i++) {
                int y = listTop() + i * 22 - (int) scroll;
                if (Ui.in(mx, my, px() + 12, y, pw() - 24, 20)) { items.get(i).next.run(); return true; }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        scroll = Math.max(0, Math.min(scroll - amount * 22, maxScroll()));
        return true;
    }

    @Override
    public void close() { client.setScreen(parent); }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
