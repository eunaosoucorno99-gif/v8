package com.mascara.missaomod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class TelaSistema extends Screen {
    static int[] v = {1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1};
    private static final int AMARELO = 0xFFFFD43B, CLARO = 0xFFFFF3B0, FRACO = 0xFF8A7426;
    private static final String[] NOMES = {"Força", "Agilidade", "Vitalidade", "Poder das espadas"};
    private int x, y;

    public TelaSistema() { super(Component.literal("Sistema")); }

    @Override protected void init() {
        x = width / 2 - 110;
        y = height / 2 - 105;
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal("Roleta"),
                b -> minecraft.setScreen(new TelaRoleta())).bounds(x + 150, y + 24, 60, 16).build());
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal("Classe/Raça"),
                b -> minecraft.setScreen(new TelaClasse())).bounds(x + 130, y + 140, 80, 16).build());
    }

    @Override public void render(GuiGraphics g, int mx, int my, float t) {
        renderBackground(g);
        g.fill(x, y, x + 220, y + 210, 0xE0141000);
        g.renderOutline(x, y, 220, 210, AMARELO);
        g.renderOutline(x + 3, y + 3, 214, 204, FRACO);
        g.drawCenteredString(font, "【 STATUS 】", width / 2, y + 10, AMARELO);
        int nivel = v[0];
        String titulo = nivel >= 20 ? "Monarca" : nivel >= 10 ? "Caçador" : "Iniciante";
        g.drawString(font, "Nível " + nivel + "   " + titulo, x + 12, y + 28, CLARO);
        g.fill(x + 12, y + 42, x + 208, y + 48, 0xFF3A3000);
        g.fill(x + 12, y + 42, x + 12 + Math.min(196, 196 * v[1] / (nivel * 50)), y + 48, AMARELO);
        g.drawString(font, "XP " + v[1] + " / " + nivel * 50, x + 12, y + 52, FRACO);
        for (int i = 0; i < 4; i++) {
            int ly = y + 68 + i * 18;
            g.drawString(font, NOMES[i] + ": " + v[3 + i], x + 12, ly + 3, CLARO);
            if (v[2] > 0 && v[3 + i] < 30) {
                g.renderOutline(x + 192, ly, 14, 14, AMARELO);
                g.drawCenteredString(font, "+", x + 199, ly + 3, AMARELO);
            }
        }
        g.drawString(font, "Pontos livres: " + v[2], x + 12, y + 142, AMARELO);
        g.drawString(font, "Habilidade das espadas: tecla Z", x + 12, y + 160, CLARO);
        int est = nivel >= 20 ? 3 : nivel >= 10 ? 2 : 1;
        g.drawString(font, "Evolução das espadas: " + "★".repeat(est) + "☆".repeat(3 - est), x + 12, y + 174, CLARO);
        g.drawString(font, est == 3 ? "Evolução máxima" : "Próxima no nível " + est * 10, x + 12, y + 188, FRACO);
        // subpainel das guildas, no cantinho
        int sx = Math.min(x + 224, width - 98);
        g.fill(sx, y, sx + 96, y + 100, 0xE0141000);
        g.renderOutline(sx, y, 96, 100, FRACO);
        g.drawString(font, "Guildas", sx + 6, y + 5, AMARELO);
        for (int i = 0; i < 3 && v.length > 10; i++) {
            int rel = v[8 + i], ly = y + 18 + i * 27;
            g.drawString(font, NpcGuilda.NOMES[i], sx + 6, ly, rel < 0 ? 0xFFFF5555 : CLARO);
            g.fill(sx + 6, ly + 11, sx + 90, ly + 15, 0xFF3A3000);
            g.fill(sx + 6, ly + 11, sx + 6 + 84 * Math.abs(rel) / 100, ly + 15, rel < 0 ? 0xFFFF3030 : 0xFF55DD55);
            g.drawString(font, rel < 0 ? "Muito ruim " + rel : "Amizade " + rel, sx + 6, ly + 17, rel < 0 ? 0xFFFF5555 : FRACO);
        }
        super.render(g, mx, my, t);
    }

    @Override public boolean mouseClicked(double mx, double my, int botao) {
        for (int i = 0; i < 4; i++) {
            int ly = y + 68 + i * 18;
            if (botao == 0 && mx >= x + 192 && mx < x + 206 && my >= ly && my < ly + 14) {
                Rede.CANAL.sendToServer(new Rede.Acao(Rede.GASTAR + i));
                return true;
            }
        }
        return super.mouseClicked(mx, my, botao);
    }

    @Override public boolean isPauseScreen() { return false; }
}
