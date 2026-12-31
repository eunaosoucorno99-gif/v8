package com.mascara.missaomod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** /mascara pontos|nivel|fichas <quantidade> */
public class Comandos {
    @SubscribeEvent
    public void registrar(RegisterCommandsEvent e) {
        var raiz = Commands.literal("mascara")
                .requires(s -> s.hasPermission(2) || !s.getServer().isDedicatedServer());
        for (String nome : new String[]{"pontos", "nivel", "fichas"}) {
            raiz.then(Commands.literal(nome).then(Commands.argument("quantidade", IntegerArgumentType.integer(1, 500))
                    .executes(c -> {
                        dar(c.getSource().getPlayerOrException(), nome, IntegerArgumentType.getInteger(c, "quantidade"));
                        return 1;
                    })));
        }
        e.getDispatcher().register(raiz);
    }

    private static void dar(ServerPlayer p, String nome, int qtd) {
        var d = Missoes.dados(p);
        if (nome.equals("nivel")) {
            int antes = Sistema.nivel(p), depois = Math.min(100, antes + qtd);
            d.putInt("nivel", depois);
            d.putInt("pontos", d.getInt("pontos") + 3 * (depois - antes));
        } else {
            d.putInt(nome, d.getInt(nome) + qtd);
        }
        Sistema.enviar(p);
        Missoes.falar(p, "Adicionado: " + qtd + " (" + nome + ").");
    }
}
