package com.danilo.client.module;

import java.util.ArrayList;
import java.util.List;

public class Modules {
    public static final List<Module> ALL = new ArrayList<>();

    public static final Module VIEWMODEL = reg(new Module("viewmodel", "Viewmodel", "PvP", true)
            .add(Setting.num("x", "Posicao X", 0, -1.5, 1.5, 0.05))
            .add(Setting.num("y", "Posicao Y", 0, -1.5, 1.5, 0.05))
            .add(Setting.num("z", "Posicao Z", 0, -1.5, 1.5, 0.05))
            .add(Setting.num("escala", "Tamanho (aumentar / diminuir)", 1, 0.1, 3, 0.05))
            .add(Setting.num("rx", "Rotacao X", 0, -180, 180, 1))
            .add(Setting.num("ry", "Rotacao Y", 0, -180, 180, 1))
            .add(Setting.num("rz", "Rotacao Z", 0, -180, 180, 1))
            .add(Setting.bool("esquerda", "Aplicar na mao esquerda", true)));

    // ---------- Combate automatico (desligado por padrao) ----------
    public static final Module AUTOCLICK = reg(new Module("autoclick", "Autoclicker", "PvP", false)
            .add(Setting.num("cps", "Cliques por segundo", 14.5, 14, 15, 0.5))
            .add(Setting.bool("blocos", "Parar ao mirar em bloco", true)));

    public static final Module WEB = reg(new Module("teia", "Quebrar teia (botao lateral)", "PvP", true)
            .add(Setting.bool("ferramenta", "Pegar espada/tesoura sozinho", true)));

    public static final Module MARKS = reg(new Module("marcas", "Marcas de hit", "PvP", true)
            .add(Setting.num("tipo", "Formato", 0, 0, 2, 1).labels("Corte", "X", "Ponto"))
            .add(Setting.num("qtd", "Marcas por hit", 3, 1, 8, 1))
            .add(Setting.num("tamanho", "Tamanho", 1, 0.5, 2.5, 0.1))
            .add(Setting.num("duracao", "Duracao (segundos)", 6, 1, 30, 1))
            .add(Setting.num("r", "Cor: vermelho", 220, 0, 255, 1))
            .add(Setting.num("g", "Cor: verde", 20, 0, 255, 1))
            .add(Setting.num("b", "Cor: azul", 30, 0, 255, 1)));

    public static final Module AUTOTEXT = reg(new Module("autotexto", "Auto Texto", "PvP", true));

    // ---------- HUD ----------
    public static final Module FPS = reg(hud("fps", "FPS", 1, 1, true));
    public static final Module CPS = reg(hud("cps", "CPS", 1, 5.5, true));
    public static final Module PING = reg(hud("ping", "Ping", 1, 10, true));
    public static final Module COORDS = reg(hud("coords", "Coordenadas", 1, 14.5, false));
    public static final Module CLOCK = reg(hud("relogio", "Relogio", 1, 19, false));
    public static final Module ARMOR = reg(hud("armadura", "Armadura", 1, 30, true));
    public static final Module EFFECTS = reg(hud("efeitos", "Efeitos de pocao", 82, 2, false));
    public static final Module KEYS = reg(hud("keys", "Keystrokes", 1, 58, false));
    public static final Module ITEMS = reg(hud("itens", "Contador de itens", 92, 30, false)
            .add(Setting.bool("totem", "Totem", true))
            .add(Setting.bool("gapple", "Maca dourada", true))
            .add(Setting.bool("perola", "Perola", true))
            .add(Setting.bool("pocao", "Pocao arremessavel", true))
            .add(Setting.bool("cristal", "Cristal", false)));

    public static final Module SPEED = reg(hud("velocidade", "Velocidade", 1, 23.5, false));
    public static final Module RAM = reg(hud("ram", "Memoria (RAM)", 1, 28, false));
    public static final Module HELD = reg(hud("itemmao", "Item na mao", 40, 90, false));
    public static final Module GAMETIME = reg(hud("horajogo", "Hora do jogo", 1, 32.5, false));
    public static final Module SERVER = reg(hud("servidor", "Servidor", 1, 37, false));


    // ---------- HUD de combate ----------
    public static final Module COMBO = reg(hud("combo", "Combo", 40, 60, false)
            .add(Setting.num("tempo", "Zera depois de (segundos)", 3, 1, 10, 0.5)));
    public static final Module REACH = reg(hud("reach", "Reach (distancia do hit)", 40, 64, false));
    public static final Module TARGET = reg(hud("alvo", "Target HUD", 62, 50, true)
            .add(Setting.bool("cabeca", "Mostrar a cabeca (skin)", true))
            .add(Setting.bool("armadura", "Mostrar armadura", true))
            .add(Setting.bool("distancia", "Mostrar distancia", true))
            .add(Setting.num("tempo", "Some depois de (segundos)", 4, 1, 15, 1)));
    public static final Module COOLDOWN = reg(hud("cooldown", "Cooldowns", 1, 66, false)
            .add(Setting.bool("perola", "Perola", true))
            .add(Setting.bool("chorus", "Chorus fruit", true))
            .add(Setting.bool("escudo", "Escudo", true))
            .add(Setting.bool("sempre", "Mostrar mesmo sem cooldown", false)));
    public static final Module STATE = reg(hud("estado", "Estado (correndo, agachado)", 1, 71, false));
    public static final Module KILLS = reg(hud("kills", "Kills", 40, 68, false));
    public static final Module TIMER = reg(hud("timer", "Tempo em combate", 40, 72, false)
            .add(Setting.num("limite", "Some depois de (segundos)", 10, 3, 30, 1)));
    public static final Module BIOME = reg(hud("bioma", "Bioma e luz", 1, 75, false));

    // ---------- PvP ----------
    public static final Module CROSSHAIR = reg(new Module("mira", "Mira", "PvP", false)
            .add(Setting.num("tamanho", "Tamanho", 6, 1, 20, 1))
            .add(Setting.num("espaco", "Espaco no meio", 3, 0, 10, 1))
            .add(Setting.num("grossura", "Grossura", 1, 1, 4, 1))
            .add(Setting.num("r", "Cor: vermelho", 255, 0, 255, 1))
            .add(Setting.num("g", "Cor: verde", 255, 0, 255, 1))
            .add(Setting.num("b", "Cor: azul", 255, 0, 255, 1))
            .add(Setting.bool("ponto", "Ponto no centro", true))
            .add(Setting.bool("contorno", "Contorno preto", true))
            .add(Setting.bool("cor_alvo", "Fica vermelha ao mirar em alguem", true)));

    public static final Module SPRINT = reg(new Module("sprint", "Sprint automatico", "PvP", false));

    public static final Module ZOOM = reg(new Module("zoom", "Zoom (tecla C)", "PvP", true)
            .add(Setting.num("fator", "Forca do zoom", 4, 1.5, 10, 0.5)));

    public static final Module LOWFIRE = reg(new Module("fogobaixo", "Fogo baixo", "PvP", true)
            .add(Setting.num("baixar", "Quanto baixar", 0.3, 0.05, 0.6, 0.05)));

    public static final Module NOHURT = reg(new Module("semtremor", "Sem tremor de dano", "PvP", false));
    public static final Module NOBOB = reg(new Module("sembalanco", "Sem balanco ao andar", "PvP", false));


    public static final Module DAMAGE = reg(new Module("numdano", "Numeros de dano", "PvP", true)
            .add(Setting.num("tamanho", "Tamanho", 1, 0.5, 3, 0.1))
            .add(Setting.num("subida", "Altura que sobe", 1, 0.3, 3, 0.1))
            .add(Setting.num("distancia", "Distancia maxima", 40, 8, 100, 4))
            .add(Setting.num("estilo", "Cor do dano", 0, 0, 1, 1).labels("Cor fixa", "Muda com o dano (amarelo a vermelho)"))
            .add(Setting.num("dr", "Cor do dano: vermelho", 255, 0, 255, 1))
            .add(Setting.num("dg", "Cor do dano: verde", 64, 0, 255, 1))
            .add(Setting.num("db", "Cor do dano: azul", 64, 0, 255, 1))
            .add(Setting.bool("cura", "Mostrar cura", true))
            .add(Setting.num("hr", "Cor da cura: vermelho", 91, 0, 255, 1))
            .add(Setting.num("hg", "Cor da cura: verde", 224, 0, 255, 1))
            .add(Setting.num("hb", "Cor da cura: azul", 91, 0, 255, 1))
            .add(Setting.bool("paredes", "Ver pelas paredes", false)));
    public static final Module OUTLINE = reg(new Module("outline", "Contorno do bloco", "PvP", false)
            .add(Setting.num("grossura", "Grossura da linha", 2, 1, 10, 1))
            .add(Setting.num("r", "Cor: vermelho", 240, 0, 255, 1))
            .add(Setting.num("g", "Cor: verde", 138, 0, 255, 1))
            .add(Setting.num("b", "Cor: azul", 36, 0, 255, 1))
            .add(Setting.num("a", "Opacidade da linha", 255, 30, 255, 5))
            .add(Setting.num("fundo", "Preenchimento", 40, 0, 200, 5))
            .add(Setting.bool("arco", "Cor arco-iris", false)));
    public static final Module LOWHP = reg(new Module("lowhp", "Alerta de vida baixa", "PvP", true)
            .add(Setting.num("limite", "Avisar com ate (vida)", 6, 2, 12, 1))
            .add(Setting.num("forca", "Forca do vermelho", 150, 40, 255, 5)));
    public static final Module SWING = reg(new Module("swing", "Velocidade do swing", "PvP", false)
            .add(Setting.num("duracao", "Duracao do balanco (ticks)", 6, 2, 20, 1)));
    public static final Module FOVFIX = reg(new Module("fov", "FOV fixo (sem efeito de sprint)", "PvP", false));
    public static final Module NORAIN = reg(new Module("semchuva", "Sem chuva", "PvP", false));

    // ---------- Cosmetics ----------
    public static final Module HALO = reg(new Module("aureola", "Aureola", "Cosmetics", false)
            .add(Setting.num("raio", "Tamanho", 0.28, 0.15, 0.7, 0.01))
            .add(Setting.num("altura", "Altura", 0.3, 0.05, 1, 0.05))
            .add(Setting.num("r", "Cor: vermelho", 255, 0, 255, 1))
            .add(Setting.num("g", "Cor: verde", 200, 0, 255, 1))
            .add(Setting.num("b", "Cor: azul", 40, 0, 255, 1))
            .add(Setting.bool("arco", "Cor arco-iris", false))
            .add(Setting.bool("outros", "Mostrar nos outros jogadores", false)));

    public static final Module WINGS = reg(new Module("asas", "Asas", "Cosmetics", false)
            .add(Setting.num("tamanho", "Tamanho", 1, 0.5, 2.5, 0.1))
            .add(Setting.num("batida", "Velocidade das asas", 3, 0, 10, 0.5))
            .add(Setting.num("r", "Cor: vermelho", 120, 0, 255, 1))
            .add(Setting.num("g", "Cor: verde", 200, 0, 255, 1))
            .add(Setting.num("b", "Cor: azul", 255, 0, 255, 1))
            .add(Setting.bool("arco", "Cor arco-iris", false))
            .add(Setting.bool("outros", "Mostrar nos outros jogadores", false)));

    public static final Module ANGEL = reg(new Module("asasanjo", "Asas de Anjo", "Cosmetics", false)
            .add(Setting.num("tamanho", "Tamanho", 0.75, 0.4, 1.6, 0.05))
            .add(Setting.num("batida", "Velocidade da batida (0 = paradas)", 1, 0, 5, 0.5))
            .add(Setting.num("r", "Cor: vermelho", 255, 0, 255, 1))
            .add(Setting.num("g", "Cor: verde", 255, 0, 255, 1))
            .add(Setting.num("b", "Cor: azul", 255, 0, 255, 1))
            .add(Setting.bool("brilho", "Pontas azuladas brilhantes", true))
            .add(Setting.bool("borda", "Osso dourado", true))
            .add(Setting.bool("arco", "Cor arco-iris", false))
            .add(Setting.bool("outros", "Mostrar nos outros jogadores", false)));

    public static final Module CROWN = reg(new Module("coroa", "Coroa", "Cosmetics", false)
            .add(Setting.num("tamanho", "Tamanho", 1, 0.5, 2, 0.1))
            .add(Setting.num("r", "Cor: vermelho", 255, 0, 255, 1))
            .add(Setting.num("g", "Cor: verde", 200, 0, 255, 1))
            .add(Setting.num("b", "Cor: azul", 40, 0, 255, 1))
            .add(Setting.bool("arco", "Cor arco-iris", false))
            .add(Setting.bool("outros", "Mostrar nos outros jogadores", false)));

    public static final Module AURA = reg(new Module("aura", "Aura no chao", "Cosmetics", true)
            .add(Setting.num("raio", "Tamanho", 1, 0.5, 3, 0.1))
            .add(Setting.num("aneis", "Aneis", 2, 1, 4, 1))
            .add(Setting.num("vel", "Velocidade", 1, 0.2, 4, 0.1))
            .add(Setting.num("r", "Cor: vermelho", 140, 0, 255, 1))
            .add(Setting.num("g", "Cor: verde", 90, 0, 255, 1))
            .add(Setting.num("b", "Cor: azul", 255, 0, 255, 1))
            .add(Setting.bool("arco", "Cor arco-iris", true))
            .add(Setting.bool("outros", "Mostrar nos outros jogadores", false)));

    public static final Module ORBS = reg(new Module("orbes", "Orbes girando", "Cosmetics", true)
            .add(Setting.num("qtd", "Quantidade", 3, 1, 8, 1))
            .add(Setting.num("raio", "Distancia", 0.9, 0.5, 2, 0.05))
            .add(Setting.num("vel", "Velocidade", 1.5, 0.2, 5, 0.1))
            .add(Setting.num("tamanho", "Tamanho", 1, 0.5, 2.5, 0.1))
            .add(Setting.num("r", "Cor: vermelho", 255, 0, 255, 1))
            .add(Setting.num("g", "Cor: verde", 120, 0, 255, 1))
            .add(Setting.num("b", "Cor: azul", 255, 0, 255, 1))
            .add(Setting.bool("arco", "Cor arco-iris", true))
            .add(Setting.bool("outros", "Mostrar nos outros jogadores", false)));

    public static final Module RIBBON = reg(new Module("fita", "Rastro arco-iris", "Cosmetics", false)
            .add(Setting.num("tamanho", "Comprimento", 30, 10, 80, 1))
            .add(Setting.num("altura", "Largura da fita", 0.5, 0.1, 1.2, 0.05))
            .add(Setting.num("r", "Cor: vermelho", 255, 0, 255, 1))
            .add(Setting.num("g", "Cor: verde", 255, 0, 255, 1))
            .add(Setting.num("b", "Cor: azul", 255, 0, 255, 1))
            .add(Setting.bool("arco", "Cor arco-iris", true)));

    public static final Module TRAIL = reg(new Module("rastro", "Rastro (particulas)", "Cosmetics", false)
            .add(Setting.num("tipo", "Tipo", 0, 0, 7, 1)
                    .labels("Fogo", "Brilho", "Coracao", "Fogo azul", "Notas", "Nuvem", "Critico", "Dragao"))
            .add(Setting.num("qtd", "Quantidade", 3, 1, 10, 1))
            .add(Setting.num("altura", "Altura", 0.1, 0, 1.8, 0.1)));

    public static final Module SPARKLES = reg(new Module("brilhos", "Brilhos", "Cosmetics", true)
            .add(Setting.num("tipo", "Tipo", 0, 0, 5, 1)
                    .labels("Brilho", "Verde", "Encantado", "Glow", "Faisca", "Cera"))
            .add(Setting.num("qtd", "Quantidade", 4, 1, 12, 1)));

    public static final Module WEATHER = reg(new Module("clima", "Clima de particulas", "Cosmetics", false)
            .add(Setting.num("tipo", "Tipo", 0, 0, 3, 1).labels("Neve", "Folhas de cerejeira", "Cinzas", "Esporos"))
            .add(Setting.num("densidade", "Quantidade", 3, 1, 10, 1))
            .add(Setting.num("raio", "Area", 8, 3, 16, 1)));

    public static final Module TIME = reg(new Module("hora", "Hora do dia", "Cosmetics", false)
            .add(Setting.num("periodo", "Periodo", 0, 0, 5, 1)
                    .labels("Dia", "Meio-dia", "Por do sol", "Noite", "Meia-noite", "Amanhecer")));


    public static final Module CAPE = reg(new Module("capa", "Capa", "Cosmetics", true)
            .add(Setting.num("capa", "Capa escolhida", 0, 0, 63, 1).hide()));

    public static final Module HORNS = reg(new Module("chifres", "Chifres", "Cosmetics", false)
            .add(Setting.num("tamanho", "Tamanho", 1, 0.5, 2.5, 0.1))
            .add(Setting.num("r", "Cor: vermelho", 220, 0, 255, 1))
            .add(Setting.num("g", "Cor: verde", 30, 0, 255, 1))
            .add(Setting.num("b", "Cor: azul", 40, 0, 255, 1))
            .add(Setting.bool("arco", "Cor arco-iris", false))
            .add(Setting.bool("outros", "Mostrar nos outros jogadores", false)));

    public static final Module EARS = reg(new Module("orelhas", "Orelhas de gato", "Cosmetics", false)
            .add(Setting.num("tamanho", "Tamanho", 1, 0.5, 2.5, 0.1))
            .add(Setting.num("r", "Cor: vermelho", 255, 0, 255, 1))
            .add(Setting.num("g", "Cor: verde", 150, 0, 255, 1))
            .add(Setting.num("b", "Cor: azul", 200, 0, 255, 1))
            .add(Setting.bool("arco", "Cor arco-iris", false))
            .add(Setting.bool("outros", "Mostrar nos outros jogadores", false)));

    public static final Module HITFX = reg(new Module("hiteffect", "Efeito ao bater", "Cosmetics", false)
            .add(Setting.num("tipo", "Tipo", 0, 0, 5, 1)
                    .labels("Critico", "Encantado", "Coracao", "Fogo", "Totem", "Faisca"))
            .add(Setting.num("qtd", "Quantidade", 8, 1, 30, 1)));

    public static final Module HITSND = reg(new Module("hitsound", "Som ao bater", "Cosmetics", false)
            .add(Setting.num("tipo", "Som", 0, 0, 5, 1)
                    .labels("Orb de XP", "Level up", "Flecha", "Pegar item", "Ametista", "Critico"))
            .add(Setting.num("volume", "Volume", 60, 5, 100, 5))
            .add(Setting.num("tom", "Tom", 1.2, 0.5, 2, 0.1)));

    public static final Module HITCOLOR = reg(new Module("hitcolor", "Cor do hit (flash ao tomar dano)", "Cosmetics", false)
            .add(Setting.num("r", "Cor: vermelho", 255, 0, 255, 1))
            .add(Setting.num("g", "Cor: verde", 0, 0, 255, 1))
            .add(Setting.num("b", "Cor: azul", 0, 0, 255, 1))
            .add(Setting.num("a", "Forca da cor", 178, 40, 255, 5)));

    public static final Module KILLFX = reg(new Module("killeffect", "Efeito de kill", "Cosmetics", false)
            .add(Setting.num("tipo", "Tipo", 0, 0, 5, 1)
                    .labels("Totem", "Fogo", "Alma", "Explosao", "Faiscas", "Fogos de artificio"))
            .add(Setting.num("qtd", "Quantidade", 30, 5, 80, 5)));

    public static final Module MENUBG = reg(new Module("fundo", "Fundo do Menu", "Cosmetics", true)
            .add(Setting.num("escuro", "Escurecimento da foto", 10, 0, 80, 5))
            .add(Setting.num("vidro", "Transparencia do painel", 88, 30, 100, 2))
            .add(Setting.num("posicao", "Posicao do painel", 0, 0, 2, 1).labels("Esquerda", "Centro", "Direita"))
            .add(Setting.num("tema", "Cor do menu", 0, 0, 6, 1)
                    .labels("Laranja", "Roxo", "Azul", "Verde", "Vermelho", "Rosa", "Branco")));

    public static final long[] TIME_VALUES = {1000, 6000, 12500, 14000, 18000, 23000};

    private static Module hud(String id, String name, double x, double y, boolean enabled) {
        return new Module(id, name, "HUD", enabled)
                .add(Setting.num("x", "Posicao horizontal (%)", x, 0, 100, 0.1))
                .add(Setting.num("y", "Posicao vertical (%)", y, 0, 100, 0.1))
                .add(Setting.num("escala", "Tamanho", 1, 0.5, 2.5, 0.1))
                .add(Setting.bool("fundo", "Fundo escuro", true))
                .add(Setting.num("cor", "Cor do texto", 0, 0, 7, 1)
                        .labels("Branco", "Laranja", "Roxo", "Azul", "Verde", "Vermelho", "Rosa", "Arco-iris"));
    }

    private static Module reg(Module m) { ALL.add(m); return m; }
}
