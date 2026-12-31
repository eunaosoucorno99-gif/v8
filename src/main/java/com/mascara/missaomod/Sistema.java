package com.mascara.missaomod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public class Sistema {
    static final String[] ATRIBUTOS = {"forca", "agilidade", "vitalidade", "poder"};

    static int nivel(ServerPlayer p) { return Math.max(1, Missoes.dados(p).getInt("nivel")); }
    static int estagio(ServerPlayer p) { int n = nivel(p); return n >= 20 ? 3 : n >= 10 ? 2 : 1; }
    static int pontosEm(ServerPlayer p, int i) { return Missoes.dados(p).getInt(ATRIBUTOS[i]); }

    static void ganharXp(ServerPlayer p, int xp) {
        CompoundTag d = Missoes.dados(p);
        if (!d.getString("guilda").isEmpty()) xp += xp / 4;
        int n = nivel(p), total = d.getInt("xp") + xp;
        while (n < 100 && total >= n * 50) {
            total -= n * 50;
            n++;
            d.putInt("pontos", d.getInt("pontos") + 3);
            d.putInt("fichas", d.getInt("fichas") + 1);
            Missoes.falar(p, "§eSUBIU DE NÍVEL! Nível " + n);
            if (n == 10 || n == 20) Missoes.falar(p, "§eSuas espadas evoluíram!");
            p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1f);
        }
        if (n >= 100) total = 0;
        d.putInt("nivel", n);
        d.putInt("xp", total);
        enviar(p);
    }

    static void gastar(ServerPlayer p, int i) {
        CompoundTag d = Missoes.dados(p);
        if (d.getInt("pontos") <= 0 || pontosEm(p, i) >= 30) return;
        d.putInt("pontos", d.getInt("pontos") - 1);
        d.putInt(ATRIBUTOS[i], pontosEm(p, i) + 1);
        aplicar(p);
        enviar(p);
    }

    static void enviar(ServerPlayer p) {
        CompoundTag d = Missoes.dados(p);
        int[] v = {nivel(p), d.getInt("xp"), d.getInt("pontos"), pontosEm(p, 0), pontosEm(p, 1), pontosEm(p, 2), pontosEm(p, 3), d.getInt("fichas"),
                Relacoes.valor(p, 0), Relacoes.valor(p, 1), Relacoes.valor(p, 2), Classes.indice(p, "classe"), Classes.indice(p, "raca")};
        Rede.CANAL.send(PacketDistributor.PLAYER.with(() -> p), new Rede.Estado(v));
    }

    static void aplicar(ServerPlayer p) {
        Classes.aplicar(p);
        Missoes.modificar(p, Attributes.ATTACK_DAMAGE, "sis_forca", pontosEm(p, 0) * 0.5, pontosEm(p, 0) > 0);
        Missoes.modificar(p, Attributes.MOVEMENT_SPEED, "sis_agi", pontosEm(p, 1) * 0.001, pontosEm(p, 1) > 0);
        Missoes.modificar(p, Attributes.MAX_HEALTH, "sis_vit", pontosEm(p, 2), pontosEm(p, 2) > 0);
    }

    static boolean inimigo(ServerPlayer p, LivingEntity x) {
        return x != p && x.isAlive() && !x.isAlliedTo(p) && !(x instanceof ArmorStand) && !(x instanceof NpcGuilda)
                && !(x instanceof TamableAnimal t && t.isOwnedBy(p));
    }

    static void habilidade(ServerPlayer p) {
        int tipo = Armas.selecionada(p);
        if (tipo < 0) tipo = Armas.tipoDe(p.getMainHandItem().getItem());
        if (tipo < 0) { Missoes.falar(p, "Segure uma arma gigante ou escolha uma (V)."); return; }
        CompoundTag d = Missoes.dados(p);
        long agora = p.level().getGameTime();
        long resta = d.getLong("cd_" + tipo) - agora;
        if (resta > 0 && resta <= Armas.RECARGA) return;
        d.putLong("cd_" + tipo, agora + Armas.RECARGA);
        Rede.enviarPara(p, new Rede.Recarga(tipo, Armas.RECARGA));

        int est = estagio(p);
        Vec3 olhar = p.getLookAngle();
        Vec3 olho = p.getEyePosition();
        boolean linha = tipo == 0 || tipo == 5;   // Sol e Lança
        boolean cone = tipo == 2;                 // Fogo
        Vec3 centro = tipo == 6 ? p.pick(32, 1f, false).getLocation() : p.position(); // Arco: chuva onde você olha
        double raio = linha ? 14 + 4 * est : tipo == 6 ? 4 + est : 5 + 2 * est;
        var area = new net.minecraft.world.phys.AABB(centro, centro).inflate(raio);
        for (LivingEntity x : p.level().getEntitiesOfClass(LivingEntity.class, area, alvo -> inimigo(p, alvo))) {
            Vec3 ate = x.getBoundingBox().getCenter().subtract(olho);
            double frente = ate.dot(olhar);
            if (linha && (frente < 0 || ate.subtract(olhar.scale(frente)).length() > 1.5 + x.getBbWidth())) continue;
            if (cone && ate.normalize().dot(olhar) < 0.5) continue;
            x.hurt(p.damageSources().playerAttack(p), 8f * est + (pontosEm(p, 3) + Classes.poder(p)) * 0.5f);
            EspadaMagica.efeito(tipo, x, est);
            if (tipo == 3) {
                x.setDeltaMovement(p.position().subtract(x.position()).normalize().scale(1.2).add(0, 0.3, 0));
                x.hurtMarked = true;
            }
        }
        var mundo = p.serverLevel();
        var part = EspadaMagica.particula(tipo);
        if (linha || cone) {
            for (int i = 2; i < raio; i++) {
                Vec3 q = olho.add(olhar.scale(i));
                double espalha = cone ? i * 0.25 : 0.15;
                mundo.sendParticles(part, q.x, q.y - 0.3, q.z, 12, espalha, espalha, espalha, 0.01);
            }
        } else {
            mundo.sendParticles(part, centro.x, centro.y + (tipo == 6 ? 4 : 1), centro.z, 300,
                    raio / 2, tipo == 6 ? 2 : 0.5, raio / 2, 0.05);
        }
        p.playNotifySound(SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1f, 0.6f);
    }

    @SubscribeEvent
    public void morte(LivingDeathEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() != p)
            ganharXp(p, Math.max(1, (int) (e.getEntity().getMaxHealth() / 2)));
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p && p.tickCount % 20 == 0) aplicar(p);
    }
}
