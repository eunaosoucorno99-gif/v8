package com.mascara.missaomod;

import net.minecraft.server.level.ServerPlayer;

/** Amizade com cada guilda, de -100 a 100. */
public class Relacoes {
    static int valor(ServerPlayer p, int g) { return Missoes.dados(p).getInt("rel_" + g); }

    static void mudar(ServerPlayer p, int g, int delta) {
        if (g < 0 || g > 2) return;
        int antes = valor(p, g), depois = Math.max(-100, Math.min(100, antes + delta));
        if (antes == depois) return;
        Missoes.dados(p).putInt("rel_" + g, depois);
        p.displayClientMessage(net.minecraft.network.chat.Component.literal(
                (delta > 0 ? "§a" : "§c") + NpcGuilda.NOMES[g] + ": " + depois), true);
        if (antes >= 0 && depois < 0) Missoes.falar(p, "§cSua relação com " + NpcGuilda.NOMES[g] + " está muito ruim. Eles vão atacar!");
        Sistema.enviar(p);
    }
}
