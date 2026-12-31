package com.mascara.missaomod;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

public class Rede {
    static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MissaoMod.ID, "rede"), () -> "2", "2"::equals, "2"::equals);
    static final int VER = 0, ACEITAR = 1, ALTERNAR = 2, HABILIDADE = 5, PEDIR = 6,
            GASTAR = 7, DISPARAR = 11, ESCOLHER = 12, GIRAR = 20, RACA_HAB = 21, GIRAR_CLASSE = 22, GIRAR_RACA = 23, GIRAR_AMBAS = 24, CONFIRMAR = 25; // 7..10 atributos, 12..18 armas

    record Acao(int tipo) {}
    record Estado(int[] v) {}
    record Aparencia(UUID id, int[] v, boolean abrir) {}
    record SalvarAparencia(int[] v) {}
    record Resultado(int rank, int qual) {}
    record ArmasEstado(UUID id, int possui, int selecionada, boolean ativas) {}
    record Recarga(int tipo, int ticks) {}
    record Dica(String texto) {}
    record ClasseRaca(int classe, int raca, boolean abrir) {}

    static void enviarPara(ServerPlayer p, Object msg) {
        CANAL.send(PacketDistributor.PLAYER.with(() -> p), msg);
    }

    private static int proximo = 0;

    /** Registra uma mensagem que o servidor manda para o cliente. */
    private static <T> void paraCliente(Class<T> classe, BiConsumer<T, FriendlyByteBuf> escrever,
                                        Function<FriendlyByteBuf, T> ler, Consumer<T> tratar) {
        CANAL.registerMessage(proximo++, classe, escrever, ler, (m, ctx) -> {
            ctx.get().enqueueWork(() -> tratar.accept(m));
            ctx.get().setPacketHandled(true);
        });
    }

    private static <T> void paraServidor(Class<T> classe, BiConsumer<T, FriendlyByteBuf> escrever,
                                         Function<FriendlyByteBuf, T> ler, BiConsumer<T, ServerPlayer> tratar) {
        CANAL.registerMessage(proximo++, classe, escrever, ler, (m, ctx) -> {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null) tratar.accept(m, p);
            });
            ctx.get().setPacketHandled(true);
        });
    }

    static void registrar() {
        paraServidor(Acao.class, (m, b) -> b.writeVarInt(m.tipo()), b -> new Acao(b.readVarInt()), (m, p) -> {
            int t = m.tipo();
            if (t == VER) Missoes.ver(p);
            else if (t == ACEITAR) Missoes.aceitar(p);
            else if (t == ALTERNAR) Armas.alternar(p);
            else if (t == HABILIDADE) Sistema.habilidade(p);
            else if (t == PEDIR) Sistema.enviar(p);
            else if (t >= GASTAR && t < GASTAR + 4) Sistema.gastar(p, t - GASTAR);
            else if (t == DISPARAR) Armas.disparar(p);
            else if (t >= ESCOLHER && t < ESCOLHER + Armas.TOTAL) Armas.escolher(p, t - ESCOLHER);
            else if (t == GIRAR) Ranks.girar(p);
            else if (t == RACA_HAB) Classes.habilidadeRacial(p);
            else if (t == GIRAR_CLASSE) Classes.girar(p, true, false);
            else if (t == GIRAR_RACA) Classes.girar(p, false, true);
            else if (t == GIRAR_AMBAS) Classes.girar(p, true, true);
            else if (t == CONFIRMAR) Classes.confirmar(p);
        });
        paraServidor(SalvarAparencia.class, (m, b) -> b.writeVarIntArray(m.v()),
                b -> new SalvarAparencia(b.readVarIntArray(8)), (m, p) -> Jogador.salvar(p, m.v()));
        paraCliente(Estado.class, (m, b) -> b.writeVarIntArray(m.v()), b -> new Estado(b.readVarIntArray()),
                m -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TelaSistema.v = m.v()));
        paraCliente(Aparencia.class,
                (m, b) -> { b.writeUUID(m.id()); b.writeVarIntArray(m.v()); b.writeBoolean(m.abrir()); },
                b -> new Aparencia(b.readUUID(), b.readVarIntArray(), b.readBoolean()),
                m -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                    if (m.abrir()) Visual.abrirTela = true; else Visual.definir(m.id(), m.v());
                }));
        paraCliente(Resultado.class, (m, b) -> { b.writeVarInt(m.rank()); b.writeVarInt(m.qual()); },
                b -> new Resultado(b.readVarInt(), b.readVarInt()),
                m -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TelaRoleta.resultado(m.rank(), m.qual())));
        paraCliente(ArmasEstado.class,
                (m, b) -> { b.writeUUID(m.id()); b.writeVarInt(m.possui()); b.writeVarInt(m.selecionada()); b.writeBoolean(m.ativas()); },
                b -> new ArmasEstado(b.readUUID(), b.readVarInt(), b.readVarInt(), b.readBoolean()),
                m -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ArmasCliente.estado(m)));
        paraCliente(Recarga.class, (m, b) -> { b.writeVarInt(m.tipo()); b.writeVarInt(m.ticks()); },
                b -> new Recarga(b.readVarInt(), b.readVarInt()),
                m -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ArmasCliente.recarga(m.tipo(), m.ticks())));
        paraCliente(ClasseRaca.class,
                (m, b) -> { b.writeVarInt(m.classe()); b.writeVarInt(m.raca()); b.writeBoolean(m.abrir()); },
                b -> new ClasseRaca(b.readVarInt(), b.readVarInt(), b.readBoolean()),
                m -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                    TelaClasse.classe = m.classe();
                    TelaClasse.raca = m.raca();
                    if (m.abrir()) TelaClasse.abrir = true;
                }));
        paraCliente(Dica.class, (m, b) -> b.writeUtf(m.texto()), b -> new Dica(b.readUtf()),
                m -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ArmasCliente.dica(m.texto())));
    }
}
