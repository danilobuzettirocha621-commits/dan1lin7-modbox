package com.danilo.client.gui;

import com.danilo.client.module.AutoText;
import com.danilo.client.module.Config;
import com.danilo.client.module.Modules;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class AutoTextScreen extends Screen {
    private final Screen parent;
    private int waiting = -1;      // linha esperando a tecla

    public AutoTextScreen(Screen parent) {
        super(Text.literal("Auto Texto"));
        this.parent = parent;
    }

    private int pw() { return Math.min(440, width - 16); }
    private int px() { return (width - pw()) / 2; }
    private int rowY(int i) { return 50 + i * 22; }

    @Override
    protected void init() {
        for (int i = 0; i < AutoText.SLOTS; i++) {
            AutoText.Entry e = AutoText.LIST.get(i);
            TextFieldWidget f = new TextFieldWidget(textRenderer, px() + 104, rowY(i), pw() - 116, 18, Text.literal("Texto"));
            f.setMaxLength(256);
            f.setText(e.text);
            f.setChangedListener(s -> e.text = s);
            addDrawableChild(f);
        }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        Ui.background(ctx, width, height, mx, my, 1f, true);
        Ui.shadow(ctx, px(), 10, pw(), height - 20, 10);
        Ui.round(ctx, px(), 10, pw(), height - 20, 10, 0xD80B0E14);
        Ui.ring(ctx, px(), 10, pw(), height - 20, 10, 0x2AFFFFFF);
        Ui.icon(ctx, "autotexto", px() + 12, 18, 20, Ui.light());
        ctx.drawText(textRenderer, "AUTO TEXTO", px() + 38, 19, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, "escolha a tecla e escreva a mensagem ou /comando", px() + 38, 31, 0xFF8A8F98, false);

        for (int i = 0; i < AutoText.SLOTS; i++) {
            AutoText.Entry e = AutoText.LIST.get(i);
            String label = waiting == i ? "> aperte <" : e.key < 32 ? "Sem tecla"
                    : InputUtil.Type.KEYSYM.createFromCode(e.key).getLocalizedText().getString();
            Ui.button(ctx, textRenderer, px() + 12, rowY(i) - 1, 86, 20, textRenderer.trimToWidth(label, 80), true,
                    Ui.in(mx, my, px() + 12, rowY(i) - 1, 86, 20), waiting == i ? Ui.ORANGE : 0xF0222834);
        }
        Ui.button(ctx, textRenderer, width / 2 - 60, height - 34, 120, 20, "Voltar", true,
                Ui.in(mx, my, width / 2 - 60, height - 34, 120, 20), Ui.ORANGE);
        super.render(ctx, mx, my, delta);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (Ui.in(mx, my, width / 2 - 60, height - 34, 120, 20)) { close(); return true; }
        for (int i = 0; i < AutoText.SLOTS; i++) {
            if (Ui.in(mx, my, px() + 12, rowY(i) - 1, 86, 20)) {
                if (button == 1) AutoText.LIST.get(i).key = -1;
                waiting = button == 1 ? -1 : i;
                setFocused(null);
                return true;
            }
        }
        waiting = -1;
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (waiting >= 0) {
            AutoText.LIST.get(waiting).key = keyCode == GLFW.GLFW_KEY_ESCAPE ? -1 : keyCode;
            waiting = -1;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        return waiting >= 0 || super.charTyped(chr, modifiers);
    }

    @Override
    public void close() { client.setScreen(parent); }

    @Override
    public void removed() {
        AutoText.save();
        Config.save();
    }

    @Override
    public boolean shouldPause() { return false; }
}
