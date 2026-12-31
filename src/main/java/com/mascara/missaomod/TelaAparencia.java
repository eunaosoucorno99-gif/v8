package com.mascara.missaomod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

public class TelaAparencia extends Screen {
    private int[] v;

    public TelaAparencia() { super(Component.literal("Criar personagem")); }

    @Override protected void init() {
        if (v == null) v = Visual.DADOS.getOrDefault(minecraft.player.getUUID(), new int[]{1, 0, 0, 1, 1}).clone();
        Visual.definir(minecraft.player.getUUID(), v);
        for (int i = 0; i < 5; i++) {
            final int n = i;
            int y = height / 2 - 70 + i * 26;
            addRenderableWidget(Button.builder(Component.literal("<"), b -> mudar(n, -1)).bounds(width / 2, y, 20, 20).build());
            addRenderableWidget(Button.builder(Component.literal(">"), b -> mudar(n, 1)).bounds(width / 2 + 120, y, 20, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Confirmar"), b -> onClose())
                .bounds(width / 2 + 20, height / 2 + 66, 100, 20).build());
    }

    private void mudar(int i, int passo) {
        v[i] = Math.floorMod(v[i] + passo, Visual.LIMITES[i]);
        Visual.definir(minecraft.player.getUUID(), v);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float t) {
        renderBackground(g);
        g.fill(width / 2 - 130, height / 2 - 100, width / 2 + 150, height / 2 + 96, 0xE0141000);
        g.renderOutline(width / 2 - 130, height / 2 - 100, 280, 196, 0xFFFFD43B);
        g.drawCenteredString(font, "Crie seu personagem", width / 2, height / 2 - 90, 0xFFFFD43B);
        for (int i = 0; i < 5; i++)
            g.drawCenteredString(font, Visual.OPCOES[i] + " " + (v[i] + 1), width / 2 + 70, height / 2 - 64 + i * 26, 0xFFFFF3B0);
        int px = width / 2 - 65, py = height / 2 + 75;
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, px, py, 70, px - mx, py - 100 - my, minecraft.player);
        super.render(g, mx, my, t);
    }

    @Override public void onClose() {
        Rede.CANAL.sendToServer(new Rede.SalvarAparencia(v));
        super.onClose();
    }

    @Override public boolean isPauseScreen() { return false; }
}
