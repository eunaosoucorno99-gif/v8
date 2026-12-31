package com.mascara.missaomod;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

/** Estado das armas gigantes. Fica salvo no jogador, então não se perde. */
public class Armas {
    static final int TOTAL = 7;
    static final String[] NOMES = {"Sol", "Gelo", "Fogo", "Void", "Machado", "Lança", "Arco"};
    static final int RECARGA = 340; // 17 segundos

    static Item item(int t) {
        return switch (t) {
            case 1 -> MissaoMod.ESPADA_GELO.get();
            case 2 -> MissaoMod.ESPADA_FOGO.get();
            case 3 -> MissaoMod.ESPADA_VOID.get();
            case 4 -> MissaoMod.MACHADO.get();
            case 5 -> MissaoMod.LANCA.get();
            case 6 -> MissaoMod.ARCO.get();
            default -> MissaoMod.ESPADA_SOL.get();
        };
    }

    static int tipoDe(Item i) {
        for (int t = 0; t < TOTAL; t++) if (item(t) == i) return t;
        return -1;
    }

    static int possui(ServerPlayer p) {
        int mascara = 0;
        for (int t = 0; t < TOTAL; t++) if (p.getInventory().countItem(item(t)) > 0) mascara |= 1 << t;
        return mascara;
    }

    static boolean ativas(ServerPlayer p) { return Missoes.dados(p).getBoolean("armas_ativas"); }

    static int selecionada(ServerPlayer p) {
        int s = Missoes.dados(p).getInt("arma_sel") - 1;
        return s >= 0 && ativas(p) && (possui(p) & 1 << s) != 0 ? s : -1;
    }

    static void sincronizar(ServerPlayer p) {
        Rede.CANAL.send(PacketDistributor.ALL.noArg(),
                new Rede.ArmasEstado(p.getUUID(), possui(p), selecionada(p), ativas(p)));
    }

    static void alternar(ServerPlayer p) {
        if (possui(p) == 0) { Missoes.falar(p, "Derrote um chefão para ganhar uma arma gigante."); return; }
        var d = Missoes.dados(p);
        d.putBoolean("armas_ativas", !d.getBoolean("armas_ativas"));
        d.putInt("arma_sel", 0);
        sincronizar(p);
    }

    static void escolher(ServerPlayer p, int t) {
        if (t < 0 || t >= TOTAL || (possui(p) & 1 << t) == 0) return;
        var d = Missoes.dados(p);
        d.putBoolean("armas_ativas", true);
        d.putInt("arma_sel", t + 1);
        sincronizar(p);
    }

    static void disparar(ServerPlayer p) {
        int t = selecionada(p);
        if (t < 0) return;
        var d = Missoes.dados(p);
        long agora = p.level().getGameTime();
        if (d.getLong("proximo_tiro") > agora && d.getLong("proximo_tiro") - agora <= 20) return;
        d.putLong("proximo_tiro", agora + 20);
        EspadaVoadora.lancar(p, t);
        p.level().playSound(null, p.blockPosition(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1f, 0.6f);
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 10 == 0) sincronizar(p);
        if (p.tickCount % 5 == 0 && ativas(p) && possui(p) != 0) {
            DustParticleOptions luz = new DustParticleOptions(new org.joml.Vector3f(1f, 0.85f, 0.3f), 1f);
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12;
                p.serverLevel().sendParticles(luz, p.getX() + Math.cos(a) * 1.6, p.getY() + 0.1,
                        p.getZ() + Math.sin(a) * 1.6, 1, 0, 0, 0, 0);
            }
        }
    }
}
