package com.mascara.missaomod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Missoes {
    record Missao(EntityType<?> alvo, int qtd, String nome) {}

    static final Missao[] LISTA = {
        new Missao(EntityType.ZOMBIE, 10, "zumbis"), new Missao(EntityType.SKELETON, 8, "esqueletos"),
        new Missao(EntityType.SPIDER, 5, "aranhas"), new Missao(EntityType.ENDERMAN, 3, "endermen"),
        new Missao(EntityType.HUSK, 8, "zumbis do deserto")
    };
    // as quatro primeiras recompensas são permanentes, as outras se repetem
    static final String[] CHAVES = {"vida", "velocidade", "forca", "armadura"};
    static final String[] PREMIOS = {"+10 corações", "velocidade", "+4 de dano", "+6 de armadura",
            "500 de XP do Sistema", "15 esmeraldas", "2 fichas da roleta"};
    static final String[] CUSTOS = {"seu MEDO (escuridão e sussurros)", "2 corações", "5 níveis de XP",
            "um pouco de lentidão", "quase toda a sua fome", "5 esmeraldas"};
    static final int PERIODO = 6000; // 5 minutos

    static CompoundTag dados(Player p) {
        CompoundTag raiz = p.getPersistentData();
        CompoundTag salvo = raiz.getCompound(Player.PERSISTED_NBT_TAG);
        raiz.put(Player.PERSISTED_NBT_TAG, salvo);
        CompoundTag d = salvo.getCompound("missaomod");
        salvo.put("missaomod", d);
        return d;
    }

    static long hoje(ServerPlayer p) { return p.server.overworld().getGameTime() / PERIODO; }
    static boolean usando(Player p) { return p.getItemBySlot(EquipmentSlot.HEAD).is(MissaoMod.MASCARA.get()); }
    static void falar(Player p, String s) { p.sendSystemMessage(Component.literal("§8[§6Máscara§8] §f" + s)); }
    static boolean emAndamento(CompoundTag d) { return d.getBoolean("aceita") && !d.getBoolean("feita"); }

    /** Sorteia uma missão nova a cada 5 minutos (se não houver uma em andamento). */
    static void atualizar(ServerPlayer p) {
        CompoundTag d = dados(p);
        if (emAndamento(d) || d.contains("dia") && d.getLong("dia") == hoje(p)) return;
        List<Integer> premios = new ArrayList<>();
        for (int i = 0; i < PREMIOS.length; i++)
            if (i >= 4 || !d.getBoolean("ganhou_" + CHAVES[i])) premios.add(i);
        if (premios.size() > 1) premios.remove(Integer.valueOf(d.getInt("premio")));
        d.putLong("dia", hoje(p));
        d.putBoolean("aceita", false);
        d.putBoolean("feita", false);
        d.putInt("progresso", 0);
        d.putInt("missao", p.getRandom().nextInt(LISTA.length));
        d.putInt("premio", premios.get(p.getRandom().nextInt(premios.size())));
        d.putInt("custo", p.getRandom().nextInt(CUSTOS.length));
        ver(p);
    }

    static void ver(ServerPlayer p) {
        if (!usando(p)) { falar(p, "Coloque a máscara primeiro."); return; }
        CompoundTag d = dados(p);
        if (!d.contains("dia")) { atualizar(p); return; }
        Missao m = LISTA[Math.floorMod(d.getInt("missao"), LISTA.length)];
        String estado = d.getBoolean("feita") ? "§aConcluída."
                : d.getBoolean("aceita") ? "§eProgresso: " + d.getInt("progresso") + "/" + m.qtd()
                : "§7Aperte K para aceitar.";
        falar(p, "Dentro dos portais, mate " + m.qtd() + " " + m.nome() + ". Ganha: " + PREMIOS[d.getInt("premio")]
                + ". Custo: " + CUSTOS[d.getInt("custo")] + ". " + estado);
    }

    static void aceitar(ServerPlayer p) {
        if (!usando(p)) { falar(p, "Coloque a máscara primeiro."); return; }
        atualizar(p);
        CompoundTag d = dados(p);
        if (d.getBoolean("aceita")) { ver(p); return; }
        switch (d.getInt("custo")) {
            case 0 -> d.putLong("medo_ate", p.level().getGameTime() + PERIODO);
            case 1 -> d.putBoolean("pagou_vida_max", true);
            case 2 -> {
                if (p.experienceLevel < 5) { falar(p, "Você precisa de 5 níveis de XP."); return; }
                p.giveExperienceLevels(-5);
            }
            case 3 -> d.putBoolean("pagou_lento", true);
            case 4 -> p.getFoodData().setFoodLevel(Math.min(p.getFoodData().getFoodLevel(), 4));
            default -> {
                if (p.getInventory().countItem(Items.EMERALD) < 5) { falar(p, "Você precisa de 5 esmeraldas."); return; }
                p.getInventory().clearOrCountMatchingItems(s -> s.is(Items.EMERALD), 5, p.inventoryMenu.getCraftSlots());
            }
        }
        d.putBoolean("aceita", true);
        aplicar(p);
        falar(p, "Pacto feito. Agora entre num portal para cumprir.");
    }

    private static void premiar(ServerPlayer p) {
        CompoundTag d = dados(p);
        int premio = d.getInt("premio");
        if (premio < 4) {
            d.putBoolean("ganhou_" + CHAVES[premio], true);
            aplicar(p);
            if (premio == 0) p.setHealth(p.getMaxHealth());
        } else if (premio == 4) {
            Sistema.ganharXp(p, 500);
        } else if (premio == 5) {
            ItemStack s = new ItemStack(Items.EMERALD, 15);
            if (!p.addItem(s)) p.drop(s, false);
        } else {
            d.putInt("fichas", d.getInt("fichas") + 2);
        }
        falar(p, "§aMissão concluída! Recompensa: " + PREMIOS[premio]);
    }

    @SubscribeEvent
    public void morte(LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        CompoundTag d = dados(p);
        if (!emAndamento(d) || p.level().dimension() != Masmorra.MUNDO) return;
        Missao m = LISTA[Math.floorMod(d.getInt("missao"), LISTA.length)];
        if (e.getEntity().getType() != m.alvo()) return;
        d.putInt("progresso", d.getInt("progresso") + 1);
        if (d.getInt("progresso") >= m.qtd()) {
            d.putBoolean("feita", true);
            premiar(p);
        } else {
            p.displayClientMessage(Component.literal(d.getInt("progresso") + "/" + m.qtd()), true);
        }
    }

    static void modificar(ServerPlayer p, Attribute a, String nome, double valor, boolean ativo) {
        AttributeInstance inst = p.getAttribute(a);
        if (inst == null) return;
        UUID id = UUID.nameUUIDFromBytes(nome.getBytes());
        AttributeModifier atual = inst.getModifier(id);
        if (atual != null && (!ativo || atual.getAmount() != valor)) { inst.removeModifier(id); atual = null; }
        if (ativo && atual == null)
            inst.addPermanentModifier(new AttributeModifier(id, nome, valor, AttributeModifier.Operation.ADDITION));
    }

    static void aplicar(ServerPlayer p) {
        CompoundTag d = dados(p);
        modificar(p, Attributes.MAX_HEALTH, "mm_vida", 20, d.getBoolean("ganhou_vida"));
        modificar(p, Attributes.MOVEMENT_SPEED, "mm_vel", 0.02, d.getBoolean("ganhou_velocidade"));
        modificar(p, Attributes.ATTACK_DAMAGE, "mm_forca", 4, d.getBoolean("ganhou_forca"));
        modificar(p, Attributes.ARMOR, "mm_armadura", 6, d.getBoolean("ganhou_armadura"));
        modificar(p, Attributes.MAX_HEALTH, "mm_preco_vida", -4, d.getBoolean("pagou_vida_max"));
        modificar(p, Attributes.MOVEMENT_SPEED, "mm_preco_vel", -0.01, d.getBoolean("pagou_lento"));
    }

    /** Dica no canto da tela quando a vida está baixa. */
    private static void dica(ServerPlayer p) {
        if (p.getHealth() > p.getMaxHealth() * 0.35f) return;
        Monster perto = null;
        for (Monster m : p.level().getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(8), LivingEntity::isAlive))
            if (perto == null || m.distanceToSqr(p) < perto.distanceToSqr(p)) perto = m;
        if (perto == null) return;
        String texto = perto.getType() == EntityType.CREEPER ? "Afaste-se agora!"
                : perto.hurtTime > 0 ? "Bata neste momento!"
                : perto.distanceTo(p) < 3 ? (p.getOffhandItem().is(Items.SHIELD) ? "Defenda!" : "Esquive!")
                : "Recupere a vida antes de avançar.";
        Rede.enviarPara(p, new Rede.Dica(texto));
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        aplicar(p);
        if (usando(p)) {
            atualizar(p);
            if (p.tickCount % 60 == 0) dica(p);
        }
        String guilda = dados(p).getString("guilda");
        var bonus = guilda.equals("Aurora") ? MobEffects.DAMAGE_BOOST : guilda.equals("Lobos de Gelo") ? MobEffects.DAMAGE_RESISTANCE
                : guilda.equals("Abismo") ? MobEffects.MOVEMENT_SPEED : null;
        if (bonus != null) p.addEffect(new MobEffectInstance(bonus, 240, 0, true, false));
        if (dados(p).getLong("medo_ate") > p.level().getGameTime() && p.getRandom().nextInt(30) == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120));
            p.playNotifySound(SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 1f, 1f);
        }
    }
}
