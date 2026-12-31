package com.mascara.missaomod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Classe e raça sorteadas. No save: índice + 1 (0 = ainda não tem). */
public class Classes {
    record Tipo(String nome, int vida, double forca, double velocidade, int armadura, int peso) {}

    static final Tipo[] CLASSES = {
        new Tipo("Explorador", 2, 0, 0.01, 0, 18), new Tipo("Caçador", 0, 2, 0.01, 0, 16),
        new Tipo("Cavaleiro", 4, 1, 0, 4, 13), new Tipo("Sombrio", 0, 3, 0.015, 0, 9),
        new Tipo("Monarca", 10, 5, 0.015, 4, 2), new Tipo("Guerreiro", 4, 3, 0, 0, 14),
        new Tipo("Assassino", -2, 4, 0.02, 0, 10), new Tipo("Tanque", 12, 0, -0.01, 6, 10),
        new Tipo("Mago", 0, 1, 0, 0, 8)
    };
    static final Tipo[] RACAS = {
        new Tipo("Humano", 2, 1, 0.005, 1, 26), new Tipo("Goblin", -4, 0, 0.025, 0, 16),
        new Tipo("Gigante", 14, 4, -0.01, 0, 8), new Tipo("Elfo", 0, 0, 0.015, 0, 16),
        new Tipo("Anão", 4, 1, -0.005, 5, 16), new Tipo("Orc", 6, 3, 0, 1, 14),
        new Tipo("Vampiro", 2, 3, 0.01, 0, 4)
    };
    static final String[] HABILIDADES = {"Fôlego (regeneração)", "Sumiço (invisível e veloz)", "Fúria gigante (força)",
            "Sentidos (visão, salto e velocidade)", "Pele de pedra (resistência)", "Grito de guerra (força)", "Sede (cura e força)"};

    static int indice(ServerPlayer p, String chave) { return Missoes.dados(p).getInt(chave) - 1; }
    static int poder(ServerPlayer p) { return indice(p, "classe") == 8 ? 12 : 0; }

    private static int sortear(ServerPlayer p, Tipo[] lista) {
        int total = 0;
        for (Tipo t : lista) total += t.peso();
        int n = p.getRandom().nextInt(total), i = 0;
        while (n >= lista[i].peso()) n -= lista[i++].peso();
        return i;
    }

    /** Antes de confirmar é de graça; depois custa 1 ficha. */
    static void girar(ServerPlayer p, boolean classe, boolean raca) {
        var d = Missoes.dados(p);
        if (d.getBoolean("classe_ok")) {
            if (d.getInt("fichas") < 1) { Missoes.falar(p, "Trocar de classe ou raça custa 1 ficha."); return; }
            d.putInt("fichas", d.getInt("fichas") - 1);
        }
        if (classe) d.putInt("classe", sortear(p, CLASSES) + 1);
        if (raca) d.putInt("raca", sortear(p, RACAS) + 1);
        aplicar(p);
        enviar(p, false);
        Sistema.enviar(p);
    }

    static void confirmar(ServerPlayer p) {
        var d = Missoes.dados(p);
        if (d.getInt("classe") > 0 && d.getInt("raca") > 0) d.putBoolean("classe_ok", true);
    }

    static void enviar(ServerPlayer p, boolean abrir) {
        Rede.enviarPara(p, new Rede.ClasseRaca(indice(p, "classe"), indice(p, "raca"), abrir));
    }

    static void aplicar(ServerPlayer p) {
        int c = indice(p, "classe"), r = indice(p, "raca");
        Tipo a = c >= 0 ? CLASSES[c % CLASSES.length] : null, b = r >= 0 ? RACAS[r % RACAS.length] : null;
        double vida = (a == null ? 0 : a.vida()) + (b == null ? 0 : b.vida());
        double forca = (a == null ? 0 : a.forca()) + (b == null ? 0 : b.forca());
        double vel = (a == null ? 0 : a.velocidade()) + (b == null ? 0 : b.velocidade());
        double arm = (a == null ? 0 : a.armadura()) + (b == null ? 0 : b.armadura());
        Missoes.modificar(p, Attributes.MAX_HEALTH, "cr_vida", vida, vida != 0);
        Missoes.modificar(p, Attributes.ATTACK_DAMAGE, "cr_forca", forca, forca != 0);
        Missoes.modificar(p, Attributes.MOVEMENT_SPEED, "cr_vel", vel, vel != 0);
        Missoes.modificar(p, Attributes.ARMOR, "cr_arm", arm, arm != 0);
    }

    private static void efeito(ServerPlayer p, net.minecraft.world.effect.MobEffect e, int nivel) {
        p.addEffect(new MobEffectInstance(e, 200, nivel));
    }

    static void habilidadeRacial(ServerPlayer p) {
        int r = indice(p, "raca");
        if (r < 0) { Missoes.falar(p, "Sorteie uma raça primeiro."); return; }
        var d = Missoes.dados(p);
        long agora = p.level().getGameTime(), resta = d.getLong("cd_raca") - agora;
        if (resta > 0 && resta <= 900) { Missoes.falar(p, "Habilidade em recarga: " + resta / 20 + " s."); return; }
        d.putLong("cd_raca", agora + 900);
        switch (r) {
            case 1 -> { efeito(p, MobEffects.INVISIBILITY, 0); efeito(p, MobEffects.MOVEMENT_SPEED, 2); }
            case 2 -> { efeito(p, MobEffects.DAMAGE_BOOST, 2); efeito(p, MobEffects.DAMAGE_RESISTANCE, 0); }
            case 3 -> { efeito(p, MobEffects.NIGHT_VISION, 0); efeito(p, MobEffects.JUMP, 1); efeito(p, MobEffects.MOVEMENT_SPEED, 1); }
            case 4 -> { efeito(p, MobEffects.DAMAGE_RESISTANCE, 2); efeito(p, MobEffects.DIG_SPEED, 1); }
            case 5 -> efeito(p, MobEffects.DAMAGE_BOOST, 1);
            case 6 -> { p.heal(10); efeito(p, MobEffects.DAMAGE_BOOST, 0); efeito(p, MobEffects.REGENERATION, 0); }
            default -> efeito(p, MobEffects.REGENERATION, 1);
        }
        Missoes.falar(p, "§a" + HABILIDADES[r] + "!");
    }
}
