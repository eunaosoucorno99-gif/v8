package com.mascara.missaomod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class Chefao extends Zombie {
    private final ServerBossEvent barra = new ServerBossEvent(Component.empty(),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

    public Chefao(EntityType<? extends Zombie> tipo, Level level) {
        super(tipo, level);
        xpReward = 100;
    }

    @Override public boolean startRiding(net.minecraft.world.entity.Entity e, boolean forcar) { return false; }
    @Override public boolean isBaby() { return false; }
    @Override protected boolean isSunSensitive() { return false; }
    @Override protected boolean convertsInWater() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }

    private int espera = 80, preparo, golpe;
    private net.minecraft.world.phys.Vec3 marca = net.minecraft.world.phys.Vec3.ZERO;
    private static final String[] NOMES_GOLPE = {"Pancada no chão!", "Investida!", "Chuva maldita!", "Reforços!", "Roubo de vida!"};

    private int[] repertorio() {
        var t = getType();
        if (t == MissaoMod.GUARDIAO.get()) return new int[]{0, 1, 2};
        if (t == MissaoMod.CEIFADOR.get()) return new int[]{1, 4, 2};
        if (t == MissaoMod.GLACIAL.get()) return new int[]{0, 2};
        if (t == MissaoMod.INFERNAL.get()) return new int[]{2, 1, 0};
        if (t == MissaoMod.REI_GOBLIN.get()) return new int[]{3, 1, 0};
        if (t == MissaoMod.NECROMANTE.get()) return new int[]{3, 4, 2};
        return new int[]{0, 1};
    }

    private net.minecraft.core.particles.ParticleOptions brilho() {
        var t = getType();
        if (t == MissaoMod.GLACIAL.get()) return net.minecraft.core.particles.ParticleTypes.SNOWFLAKE;
        if (t == MissaoMod.INFERNAL.get()) return net.minecraft.core.particles.ParticleTypes.FLAME;
        if (t == MissaoMod.CEIFADOR.get() || t == MissaoMod.NECROMANTE.get())
            return net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME;
        return net.minecraft.core.particles.ParticleTypes.CRIT;
    }

    private void atingir(net.minecraft.server.level.ServerLevel m, net.minecraft.world.phys.Vec3 centro, double raio, float dano) {
        for (ServerPlayer p : m.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(centro, centro).inflate(raio))) {
            if (p.distanceToSqr(centro) > raio * raio || !p.hurt(damageSources().mobAttack(this), dano)) continue;
            if (getType() == MissaoMod.GLACIAL.get()) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
            if (getType() == MissaoMod.INFERNAL.get()) p.setSecondsOnFire(4);
        }
    }

    /** Todo golpe avisa antes, para dar tempo de desviar. */
    private void atacar() {
        if (!(level() instanceof net.minecraft.server.level.ServerLevel m)) return;
        var alvo = getTarget();
        if (preparo > 0) {
            preparo--;
            var onde = golpe == 2 || golpe == 1 ? marca : position();
            double raio = golpe == 0 ? 6 : 3;
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                m.sendParticles(brilho(), onde.x + Math.cos(a) * raio, onde.y + 0.2, onde.z + Math.sin(a) * raio, 1, 0, 0, 0, 0);
            }
            if (preparo == 0) executar(m);
            return;
        }
        if (alvo == null || --espera > 0) return;
        int[] r = repertorio();
        golpe = r[random.nextInt(r.length)];
        marca = alvo.position();
        preparo = 30;
        espera = getHealth() < getMaxHealth() / 2 ? 60 : 110; // fica mais agressivo com pouca vida
        for (ServerPlayer p : m.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(30)))
            p.displayClientMessage(Component.literal("§c" + NOMES_GOLPE[golpe]), true);
    }

    private void executar(net.minecraft.server.level.ServerLevel m) {
        float forca = (float) getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        if (golpe == 0) {
            atingir(m, position(), 6, forca);
            m.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, getX(), getY() + 0.3, getZ(), 12, 3, 0.2, 3, 0);
        } else if (golpe == 1) {
            var rumo = marca.subtract(position()).normalize().scale(1.8);
            setDeltaMovement(rumo.x, 0.35, rumo.z);
            hurtMarked = true;
            atingir(m, marca, 3, forca);
        } else if (golpe == 2) {
            atingir(m, marca, 3, forca * 0.9f);
            m.sendParticles(brilho(), marca.x, marca.y + 2, marca.z, 150, 1.5, 2, 1.5, 0.05);
        } else if (golpe == 3) {
            if (m.getEntitiesOfClass(Monstro.class, getBoundingBox().inflate(16)).size() < 4) {
                for (int i = -1; i <= 1; i += 2) {
                    Monstro g = MissaoMod.GOBLIN.get().create(m);
                    if (g == null) continue;
                    g.moveTo(getX() + i * 2, getY(), getZ(), getYRot(), 0);
                    g.setTarget(getTarget());
                    m.addFreshEntity(g);
                }
            }
        } else {
            atingir(m, position(), 7, forca * 0.6f);
            heal(getMaxHealth() * 0.06f);
        }
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        playSound(net.minecraft.sounds.SoundEvents.RAVAGER_ROAR, 1f, 0.8f);
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        atacar();
        barra.setName(getDisplayName());
        barra.setProgress(getHealth() / getMaxHealth());
    }

    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); barra.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); barra.removePlayer(p); }

    @Override protected void dropCustomDeathLoot(DamageSource s, int looting, boolean porJogador) {
        var espada = getType() == MissaoMod.GUARDIAO.get() ? MissaoMod.ESPADA_SOL
                : getType() == MissaoMod.GLACIAL.get() ? MissaoMod.ESPADA_GELO
                : getType() == MissaoMod.INFERNAL.get() ? MissaoMod.ESPADA_FOGO
                : getType() == MissaoMod.REI_GOBLIN.get() ? MissaoMod.MACHADO
                : getType() == MissaoMod.NECROMANTE.get() ? MissaoMod.ARCO
                : getType() == MissaoMod.COLOSSO.get() ? MissaoMod.LANCA : MissaoMod.ESPADA_VOID;
        // versão enfraquecida (rank B) só solta a espada às vezes
        if (getPersistentData().getBoolean("mm_fraco") && random.nextInt(4) != 0) return;
        ItemStack premio = new ItemStack(espada.get());
        // chefão de portal: a espada vai direto para o inventário de quem entrou
           if (getPersistentData().hasUUID("mm_dono")
                   if (getPersistentData().hasUUID("mm_dono") && level().getServer() != null) {
         ServerPlayer p = level().getServer().getPlayerList().getPlayer(getPersistentData().getUUID("mm_dono"));
         if (p != null && p.addItem(premio)) return;
     }
        spawnAtLocation(premio);
    }
}
