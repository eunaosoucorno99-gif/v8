package com.mascara.missaomod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Entrada no mundo e sincronização da aparência. */
public class Jogador {
    static int[] aparencia(ServerPlayer p) { return Missoes.dados(p).getIntArray("aparencia"); }

    static void salvar(ServerPlayer p, int[] v) {
        if (v.length != 5) return;
        Missoes.dados(p).putIntArray("aparencia", v);
        Rede.CANAL.send(net.minecraftforge.network.PacketDistributor.ALL.noArg(), new Rede.Aparencia(p.getUUID(), v, false));
        Classes.enviar(p, !Missoes.dados(p).getBoolean("classe_ok")); // depois da aparência vem o sorteio
    }

    @SubscribeEvent
    public void entrou(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        for (ServerPlayer outro : p.server.getPlayerList().getPlayers())
            if (outro != p && aparencia(outro).length == 5)
                Rede.enviarPara(p, new Rede.Aparencia(outro.getUUID(), aparencia(outro), false));
        if (aparencia(p).length == 5) salvar(p, aparencia(p));
        else Rede.enviarPara(p, new Rede.Aparencia(p.getUUID(), new int[0], true));
        if (!Missoes.dados(p).getBoolean("ganhou_mapa")) {
            Missoes.dados(p).putBoolean("ganhou_mapa", true);
            p.addItem(new ItemStack(MissaoMod.MAPA.get()));
            p.addItem(new ItemStack(MissaoMod.APITO.get()));
        }
    }
}
