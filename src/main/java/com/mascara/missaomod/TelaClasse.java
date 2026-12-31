package com.mascara.missaomod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class TelaClasse extends Screen {
    static int classe = -1, raca = -1;
    static boolean abrir;

    public TelaClasse() { super(Component.literal("Classe e raça")); }

    private void botao(String texto, int acao, int x, int y, int w) {
        addRenderableWidget(Button.builder(Component.literal(texto), b -> Rede.CANAL.sendToServer(new Rede.Acao(acao)))
                .bounds(x, y, w, 20).build());
    }

    @Override protected void init() {
        int cx = width / 2, cy = height / 2;
        botao("Girar classe", Rede.GIRAR_CLASSE, cx - 130, cy + 30, 120);
        botao("Girar raça", Rede.GIRAR_RACA, cx + 10, cy + 30, 120);
        botao("Girar as duas", Rede.GIRAR_AMBAS, cx - 130, cy + 56, 120);
        addRenderableWidget(Button.builder(Component.literal("Confirmar"), b -> onClose())
                .bounds(cx + 10, cy + 56, 120, 20).build());
    }

    private void coluna(GuiGraphics g, int x, String titulo, Classes.Tipo t) {
        int cy = height / 2;
        g.fill(x - 62, cy - 70, x + 62, cy + 24, 0xE0141000);
        g.renderOutline(x - 62, cy - 70, 124, 94, 0xFFFFD43B);
        g.drawCenteredString(font, titulo, x, cy - 63, 0xFFFFD43B);
        g.drawCenteredString(font, t == null ? "?" : t.nome(), x, cy - 48, 0xFFFFFFFF);
        if (t == null) return;
        g.drawCenteredString(font, "Vida " + (t.vida() >= 0 ? "+" : "") + t.vida() / 2.0 + " ♥", x, cy - 30, 0xFFFFF3B0);
        g.drawCenteredString(font, "Força +" + t.forca(), x, cy - 18, 0xFFFFF3B0);
        g.drawCenteredString(font, "Velocidade " + Math.round(t.velocidade() * 1000) + "%", x, cy - 6, 0xFFFFF3B0);
        g.drawCenteredString(font, "Armadura +" + t.armadura(), x, cy + 6, 0xFFFFF3B0);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float t) {
        renderBackground(g);
        int cx = width / 2, cy = height / 2;
        g.drawCenteredString(font, "【 DESPERTAR 】", cx, cy - 85, 0xFFFFD43B);
        coluna(g, cx - 70, "CLASSE", classe < 0 ? null : Classes.CLASSES[classe]);
        coluna(g, cx + 70, "RAÇA", raca < 0 ? null : Classes.RACAS[raca]);
        if (raca >= 0) g.drawCenteredString(font, "Tecla B: " + Classes.HABILIDADES[raca], cx, cy + 84, 0xFFAAAAAA);
        super.render(g, mx, my, t);
    }

    @Override public void onClose() {
        Rede.CANAL.sendToServer(new Rede.Acao(Rede.CONFIRMAR));
        super.onClose();
    }

    @Override public boolean isPauseScreen() { return false; }
}
