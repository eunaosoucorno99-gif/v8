package com.mascara.missaomod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class TelaRoleta extends Screen {
    static int rank = -1, qual, contagem;
    private static final int[] COR = {0xFFCCCCCC, 0xFF55FF55, 0xFF5599FF, 0xFFBB66FF, 0xFFFFAA00, 0xFFFF5555, 0xFFFF55CC, 0xFFFFFF55};

    public TelaRoleta() { super(Component.literal("Roleta")); }

    static void resultado(int r, int q) { rank = r; qual = q; contagem = 50; }

    @Override protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Girar (1 ficha ou 5 esmeraldas)"), b -> {
            if (contagem == 0) Rede.CANAL.sendToServer(new Rede.Acao(Rede.GIRAR));
        }).bounds(width / 2 - 100, height / 2 + 30, 200, 20).build());
    }

    @Override public void tick() { if (contagem > 0) contagem--; }

    @Override public void render(GuiGraphics g, int mx, int my, float t) {
        renderBackground(g);
        int cx = width / 2, cy = height / 2;
        g.fill(cx - 115, cy - 90, cx + 115, cy + 95, 0xE0141000);
        g.renderOutline(cx - 115, cy - 90, 230, 185, 0xFFFFD43B);
        g.drawCenteredString(font, "【 ROLETA 】  Fichas: " + (TelaSistema.v.length > 7 ? TelaSistema.v[7] : 0), cx, cy - 80, 0xFFFFD43B);
        if (rank >= 0) {
            int mostra = contagem > 0 ? (contagem / 2) % 8 : rank;
            g.drawCenteredString(font, "Rank " + Ranks.NOMES[mostra], cx, cy - 55, COR[mostra]);
            if (contagem == 0) {
                ItemStack s = new ItemStack(qual == 0 ? Ranks.ESPADAS.get(rank).get() : Ranks.ARMADURAS.get(rank).get(qual - 1).get());
                g.renderItem(s, cx - 8, cy - 40);
                g.drawCenteredString(font, s.getHoverName(), cx, cy - 20, COR[rank]);
            }
        }
        g.drawCenteredString(font, "E 43%  C 25%  B 15%  A 9%", cx, cy + 62, 0xFFAAAAAA);
        g.drawCenteredString(font, "S 5%  SS 2%  SS+ 0,9%  SSS+ 0,1%", cx, cy + 76, 0xFFAAAAAA);
        super.render(g, mx, my, t);
    }

    @Override public boolean isPauseScreen() { return false; }
}
