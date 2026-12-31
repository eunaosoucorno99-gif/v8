package com.mascara.missaomod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.*;

public class TelaEspadas extends Screen {
    private final List<Integer> tipos = new ArrayList<>();

    public TelaEspadas() { super(Component.literal("Espadas")); }

    @Override protected void init() {
        tipos.clear();
        for (int t = 0; t < Armas.TOTAL; t++)
            if (minecraft.player.getInventory().countItem(Armas.item(t)) > 0) tipos.add(t);
    }

    private int esquerda() { return width / 2 - tipos.size() * 28; }

    @Override public void render(GuiGraphics g, int mx, int my, float t) {
        renderBackground(g);
        int y = height / 2 - 35;
        g.drawCenteredString(font, tipos.isEmpty() ? "Você não tem espadas gigantes" : "Escolha sua arma", width / 2, y - 16, 0xFFFFD43B);
        for (int i = 0; i < tipos.size(); i++) {
            int x = esquerda() + i * 56 + 3;
            boolean em = mx >= x && mx < x + 52 && my >= y && my < y + 70;
            g.fill(x, y, x + 52, y + 70, em ? 0xF0403300 : 0xE0141000);
            g.renderOutline(x, y, 52, 70, 0xFFFFD43B);
            ItemStack s = new ItemStack(Armas.item(tipos.get(i)));
            g.pose().pushPose();
            g.pose().translate(x + 2, y + 6, 0);
            g.pose().scale(3, 3, 1);
            g.renderItem(s, 0, 0);
            g.pose().popPose();
            g.drawCenteredString(font, Armas.NOMES[tipos.get(i)], x + 26, y + 58, 0xFFFFF3B0);
        }
        super.render(g, mx, my, t);
    }

    @Override public boolean mouseClicked(double mx, double my, int botao) {
        int y = height / 2 - 35;
        for (int i = 0; i < tipos.size(); i++) {
            int x = esquerda() + i * 56 + 3;
            if (botao == 0 && mx >= x && mx < x + 52 && my >= y && my < y + 70) {
                Rede.CANAL.sendToServer(new Rede.Acao(Rede.ESCOLHER + tipos.get(i)));
                onClose();
                return true;
            }
        }
        return super.mouseClicked(mx, my, botao);
    }

    @Override public boolean isPauseScreen() { return false; }
}
