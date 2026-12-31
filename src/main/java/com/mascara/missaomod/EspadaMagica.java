package com.mascara.missaomod;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;

public class EspadaMagica extends SwordItem {
    public static final int SOL = 0, GELO = 1, FOGO = 2, VOID = 3;
    final int tipo;

    public EspadaMagica(int tipo) { this(tipo, 8, -2.8f); }

    public EspadaMagica(int tipo, int dano, float velocidade) {
        super(Tiers.NETHERITE, dano, velocidade, new Item.Properties().fireResistant());
        this.tipo = tipo;
    }

    static void efeito(int tipo, LivingEntity alvo, int estagio) {
        int t = 60 * estagio;
        switch (tipo) {
            case 0 -> alvo.addEffect(new MobEffectInstance(MobEffects.GLOWING, t));
            case 1 -> { alvo.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, t, estagio)); alvo.setTicksFrozen(200); }
            case 2 -> alvo.setSecondsOnFire(3 * estagio);
            case 3 -> alvo.addEffect(new MobEffectInstance(MobEffects.WITHER, t, estagio - 1));
            case 4 -> { alvo.setDeltaMovement(alvo.getDeltaMovement().add(0, 0.5, 0)); alvo.hurtMarked = true; }
            case 5 -> alvo.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, t, 1));
            default -> alvo.addEffect(new MobEffectInstance(MobEffects.POISON, t, estagio - 1));
        }
    }

    static ParticleOptions particula(int tipo) {
        return switch (tipo) {
            case 1 -> ParticleTypes.SNOWFLAKE;
            case 2 -> ParticleTypes.FLAME;
            case 3 -> ParticleTypes.REVERSE_PORTAL;
            case 4 -> ParticleTypes.CRIT;
            case 5 -> ParticleTypes.ENCHANTED_HIT;
            case 6 -> ParticleTypes.HAPPY_VILLAGER;
            default -> ParticleTypes.END_ROD;
        };
    }

    @Override public boolean hurtEnemy(ItemStack s, LivingEntity alvo, LivingEntity quem) {
        if (quem instanceof net.minecraft.server.level.ServerPlayer p) efeito(tipo, alvo, Sistema.estagio(p));
        return super.hurtEnemy(s, alvo, quem);
    }
}
