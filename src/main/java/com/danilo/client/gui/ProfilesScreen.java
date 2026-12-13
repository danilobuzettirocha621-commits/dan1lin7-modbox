package com.danilo.client.gui;

import com.danilo.client.module.Config;
import com.danilo.client.module.Profiles;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class ProfilesScreen extends Screen {
    private static final int ROW = 30, PY = 12;

    private static class Btn {
        int x, y, w, h;
        String label;
        boolean enabled;
        int color;
        Runnable action;
    }

    private final Screen parent;
    private final long openTime = System.currentTimeMillis();
    private TextFieldWidget nameField, authorField;
    private List<Profiles.Info> infos = new ArrayList<>();
    private int sel = -1;
    private double scroll = 0;
    private String status = "";
    private boolean statusOk = true;
    private long statusAt = 0;
    private int confirm = 0;     // 1 = apagar, 2 = resetar tudo

    public ProfilesScreen(Screen parent) {
        super(Text.literal("Profiles"));
        this.parent = parent;
    }

    private int pw() { return Math.min(560, width - 16); }
    private int px() { return (width - pw()) / 2; }
    private int ph() { return height - 24; }
    private int listX() { return px() + 12; }
    private int listY() { return PY + 100; }
    private int listW() { return (int) ((pw() - 36) * 0.50); }
    private int listBottom() { return PY + ph() - 40; }
    private int colX() { return listX() + listW() + 12; }
    private int colW() { return pw() - 24 - listW() - 12; }

    @Override
    protected void init() {
        infos = Profiles.list();
        int half = (pw() - 24 - 100 - 8) / 2;
        nameField = new TextFieldWidget(textRenderer, px() + 12, PY + 52, half + 20, 18, Text.literal("Nome"));
        nameField.setMaxLength(24);
        authorField = new TextFieldWidget(textRenderer, px() + 12 + half + 28, PY + 52, half - 20, 18, Text.literal("Autor"));
        authorField.setMaxLength(24);
        addDrawableChild(nameField);
        addDrawableChild(authorField);
        setInitialFocus(nameField);
    }

    private void say(String msg, boolean ok) { status = msg; statusOk = ok; statusAt = System.currentTimeMillis(); }

    private void refresh(String select) {
        infos = Profiles.list();
        sel = -1;
        if (select != null) for (int i = 0; i < infos.size(); i++) if (infos.get(i).name.equals(select)) sel = i;
        confirm = 0;
    }

    private String selected() { return sel >= 0 && sel < infos.size() ? infos.get(sel).name : null; }

    private Btn btn(int x, int y, int w, String label, boolean enabled, int color, Runnable action) {
        Btn b = new Btn();
        b.x = x; b.y = y; b.w = w; b.h = 20;
        b.label = label; b.enabled = enabled; b.color = color; b.action = action;
        return b;
    }

    private List<Btn> buttons() {
        List<Btn> l = new ArrayList<>();
        boolean has = selected() != null;
        int cx = colX(), cw = colW(), y = listY();
        int hw = (cw - 6) / 2;
        l.add(btn(px() + pw() - 12 - 100, PY + 51, 100, "Salvar novo", true, 0xE086D12B, this::doCreate));
        l.add(btn(cx, y, cw, "Carregar", has, Ui.argb(0xE0, Ui.ORANGE), this::doLoad));
        l.add(btn(cx, y + 26, hw, "Atualizar", has, 0, this::doOverwrite));
        l.add(btn(cx + hw + 6, y + 26, hw, "Renomear", has, 0, this::doRename));
        l.add(btn(cx, y + 52, hw, "Duplicar", has, 0, this::doDuplicate));
        l.add(btn(cx + hw + 6, y + 52, hw, "Favorito", has, 0, this::doFav));
        l.add(btn(cx, y + 82, cw, "Copiar codigo (enviar)", has, 0, this::doCopy));
        l.add(btn(cx, y + 108, cw, "Importar (codigo ou link)", true, 0, this::doImport));
        l.add(btn(cx, y + 138, hw, "Desfazer", Profiles.canUndo(), 0, this::doUndo));
        l.add(btn(cx + hw + 6, y + 138, hw, confirm == 1 ? "Confirmar?" : "Apagar", has,
                confirm == 1 ? 0xE0D03030 : 0, this::doDelete));
        l.add(btn(cx, y + 164, hw, "Abrir pasta", true, 0, this::doFolder));
        l.add(btn(cx + hw + 6, y + 164, hw, confirm == 2 ? "Confirmar?" : "Resetar tudo", true,
                confirm == 2 ? 0xE0D03030 : 0, this::doReset));
        l.add(btn(width / 2 - 45, PY + ph() - 28, 90, "Voltar", true, Ui.argb(0xE0, Ui.ORANGE), this::close));
        return l;
    }

    private void doCreate() {
        String n = Profiles.clean(nameField.getText());
        if (n == null) { say("Digite um nome para o profile.", false); return; }
        if (Profiles.exists(n)) { say("Esse nome ja existe. Use Atualizar ou outro nome.", false); return; }
        if (Profiles.save(n, authorField.getText())) { refresh(n); say("Profile salvo: " + n, true); }
        else say("Nao deu para salvar.", false);
    }

    private void doLoad() {
        String n = selected();
        if (n != null && Profiles.load(n)) say("Carregado: " + n + "  (Desfazer volta ao que estava)", true);
        else say("Nao deu para carregar.", false);
    }

    private void doOverwrite() {
        String n = selected();
        if (n != null && Profiles.save(n, authorField.getText())) { refresh(n); say("Atualizado com as opcoes de agora: " + n, true); }
        else say("Nao deu para salvar.", false);
    }

    private void doRename() {
        String n = selected(), to = Profiles.clean(nameField.getText());
        if (n == null) return;
        if (to == null) { say("Digite o nome novo na caixa de cima.", false); return; }
        if (Profiles.rename(n, to)) { refresh(to); say("Renomeado para: " + to, true); }
        else say("Nao deu para renomear (esse nome ja existe?).", false);
    }

    private void doDuplicate() {
        String n = Profiles.duplicate(selected());
        if (n != null) { refresh(n); say("Copia criada: " + n, true); }
        else say("Nao deu para duplicar.", false);
    }

    private void doFav() {
        String n = selected();
        if (n != null && Profiles.toggleFav(n)) { refresh(n); say("Favorito atualizado.", true); }
    }

    private void doCopy() {
        String code = Profiles.export(selected());
        if (code == null) { say("Nao deu para gerar o codigo.", false); return; }
        client.keyboard.setClipboard(code);
        say("Codigo copiado! Cole no Discord para enviar.", true);
    }

    private void doImport() {
        String clip = client.keyboard.getClipboard();
        if (clip == null) clip = "";
        clip = clip.trim();
        String wanted = nameField.getText();
        if (clip.regionMatches(true, 0, "http", 0, 4)) {
            say("Baixando...", true);
            final String url = clip;
            Profiles.importUrl(url, wanted, name -> client.execute(() -> {
                if (name == null) say("Nao deu para baixar. Use um link https com um codigo DAN1: ou um profile.", false);
                else { refresh(name); say("Baixado como: " + name, true); }
            }));
            return;
        }
        String n = Profiles.importText(clip, wanted);
        if (n == null) { say("Copie primeiro um codigo (comeca com DAN1:) ou um link https.", false); return; }
        refresh(n);
        say("Importado como: " + n, true);
    }

    private void doUndo() {
        if (Profiles.undo()) { refresh(null); say("Voltou para o que estava antes de carregar.", true); }
    }

    private void doDelete() {
        String n = selected();
        if (n == null) return;
        if (confirm != 1) { confirm = 1; say("Clique de novo para apagar.", false); return; }
        Profiles.delete(n);
        refresh(null);
        say("Profile apagado.", true);
    }

    private void doReset() {
        if (confirm != 2) { confirm = 2; say("Isso volta TUDO para o padrao. Clique de novo para confirmar.", false); return; }
        Config.resetAll();
        confirm = 0;
        say("Tudo voltou para o padrao. (Desfazer nao se aplica aqui)", true);
    }

    private void doFolder() {
        try { Util.getOperatingSystem().open(Profiles.dir().toFile()); }
        catch (Exception e) { say("Nao consegui abrir a pasta.", false); }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        float ease = Ui.ease(openTime, 250f);
        Ui.background(ctx, width, height, mx, my, 1f, true);
        int pa = Math.max(Ui.panelAlpha(), 60);
        int py = PY + (int) ((1f - ease) * 14);
        Ui.rrect(ctx, px(), py, pw(), ph(), Ui.argb(pa, 0x0A0C10));
        Ui.rborder(ctx, px(), py, pw(), ph(), 0x33FFFFFF);
        ctx.fill(px() + 2, py, px() + pw() - 2, py + 1, Ui.ORANGE);

        Ui.icon(ctx, "cat_profiles", px() + 12, py + 10, 20, Ui.light());
        ctx.drawText(textRenderer, "PROFILES", px() + 38, py + 12, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, "salve, troque e envie suas configuracoes", px() + 38, py + 24, 0xFF6C727C, false);
        String cur = Profiles.current == null ? "nenhum carregado" : "atual: " + Profiles.current;
        ctx.drawText(textRenderer, cur, px() + pw() - 12 - textRenderer.getWidth(cur), py + 14, 0xFF8A8F98, false);
        ctx.fill(px() + 10, py + 40, px() + pw() - 10, py + 41, 0x22FFFFFF);

        ctx.drawText(textRenderer, "Nome", nameField.getX(), py + 42 + 0, 0xFFB0B5BE, false);
        ctx.drawText(textRenderer, "Autor (opcional)", authorField.getX(), py + 42 + 0, 0xFFB0B5BE, false);
        ctx.drawText(textRenderer, "Profiles salvos  (" + infos.size() + ")", listX(), listY() - 12, 0xFFB0B5BE, false);

        // lista
        Ui.rrect(ctx, listX(), listY(), listW(), listBottom() - listY(), 0x55000000);
        int maxScroll = Math.max(0, infos.size() * ROW - (listBottom() - listY() - 4));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yy");
        ctx.enableScissor(listX(), listY(), listX() + listW(), listBottom());
        for (int i = 0; i < infos.size(); i++) {
            Profiles.Info in = infos.get(i);
            int y = listY() + 2 + i * ROW - (int) scroll;
            if (y + ROW < listY() || y > listBottom()) continue;
            boolean hov = Ui.in(mx, my, listX(), y, listW(), ROW - 2) && my >= listY() && my <= listBottom();
            boolean cur2 = in.name.equals(Profiles.current);
            if (i == sel) Ui.rrect(ctx, listX() + 2, y, listW() - 4, ROW - 2, Ui.argb(0x99, Ui.ORANGE));
            else if (hov) Ui.rrect(ctx, listX() + 2, y, listW() - 4, ROW - 2, 0x33FFFFFF);
            Ui.icon(ctx, "vida", listX() + 8, y + 8, 12, in.fav ? 0xFFFFC53D : 0x44FFFFFF);
            String nm = in.name + (cur2 ? "  (em uso)" : "");
            ctx.drawText(textRenderer, nm, listX() + 26, y + 5, cur2 ? 0xFF9CE03C : 0xFFFFFFFF, true);
            StringBuilder sub = new StringBuilder();
            if (!in.author.isEmpty()) sub.append("por ").append(in.author).append("  -  ");
            sub.append(in.enabled).append(" modulos");
            if (in.created > 0) sub.append("  -  ").append(fmt.format(new Date(in.created)));
            String subs = sub.toString();
            while (subs.length() > 4 && textRenderer.getWidth(subs) > listW() - 34) subs = subs.substring(0, subs.length() - 1);
            ctx.drawText(textRenderer, subs, listX() + 26, y + 17, i == sel ? 0xFFFFE2C2 : 0xFF7C828B, false);
        }
        if (infos.isEmpty()) {
            ctx.drawText(textRenderer, "Nenhum profile ainda.", listX() + 8, listY() + 8, 0xFF7C828B, false);
            ctx.drawText(textRenderer, "Escreva um nome e clique", listX() + 8, listY() + 22, 0xFF7C828B, false);
            ctx.drawText(textRenderer, "em Salvar novo.", listX() + 8, listY() + 33, 0xFF7C828B, false);
        }
        ctx.disableScissor();

        // botoes
        for (Btn b : buttons()) {
            boolean hov = b.enabled && Ui.in(mx, my, b.x, b.y, b.w, b.h);
            Ui.button(ctx, textRenderer, b.x, b.y, b.w, b.h, b.label, b.enabled, hov, b.color);
        }
        String selDesc = selected() == null ? "Clique em um profile da lista." : "Selecionado: " + selected();
        ctx.drawText(textRenderer, selDesc, colX(), listY() + 190, 0xFF8A8F98, false);
        ctx.drawText(textRenderer, "Trocar rapido: Controles > Danilo Client", colX(), listY() + 202, 0xFF6C727C, false);

        super.render(ctx, mx, my, delta);   // caixas de texto

        if (nameField.getText().isEmpty() && !nameField.isFocused())
            ctx.drawText(textRenderer, "ex: meu-pvp", nameField.getX() + 4, nameField.getY() + 5, 0xFF666B73, false);
        if (authorField.getText().isEmpty() && !authorField.isFocused())
            ctx.drawText(textRenderer, "seu nome", authorField.getX() + 4, authorField.getY() + 5, 0xFF666B73, false);
        if (!status.isEmpty() && System.currentTimeMillis() - statusAt < 6000) {
            ctx.drawCenteredTextWithShadow(textRenderer, status, width / 2, PY + ph() - 40,
                    statusOk ? 0xFF86D12B : 0xFFFF7070);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Btn b : buttons()) {
            if (b.enabled && Ui.in(mx, my, b.x, b.y, b.w, b.h)) { b.action.run(); return true; }
        }
        if (Ui.in(mx, my, listX(), listY(), listW(), listBottom() - listY())) {
            int idx = (int) ((my - listY() - 2 + scroll) / ROW);
            if (idx >= 0 && idx < infos.size()) {
                if (mx < listX() + 24) {                      // estrelinha = favorito
                    String n = infos.get(idx).name;
                    Profiles.toggleFav(n);
                    refresh(n);
                    return true;
                }
                sel = idx;
                confirm = 0;
                nameField.setText(infos.get(idx).name);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        scroll -= amount * 20;
        return true;
    }

    @Override
    public void close() { client.setScreen(parent); }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
