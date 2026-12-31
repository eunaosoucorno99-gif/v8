package com.mascara.missaomod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

public class NpcGuilda extends PathfinderMob implements Merchant {
    static final String[] PAPEIS = {"§aVendedor de Comida", "§cVendedor de Armas", "§dVendedor de Roupas", "§eMestre de Missões"};
    private Player cliente;
    private MerchantOffers ofertas;
    static final String[] NOMES = {"Aurora", "Lobos de Gelo", "Abismo"};
    static final String[] BONUS = {"Força", "Resistência", "Velocidade"};
    private static final EntityDataAccessor<Integer> GUILDA = SynchedEntityData.defineId(NpcGuilda.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CHEFE = SynchedEntityData.defineId(NpcGuilda.class, EntityDataSerializers.BOOLEAN);

    public NpcGuilda(EntityType<? extends PathfinderMob> t, Level l) {
        super(t, l);
        setInvulnerable(true);
        setPersistenceRequired();
    }

    int guilda() { return entityData.get(GUILDA); }
    boolean chefe() { return entityData.get(CHEFE); }

    void definir(int g, boolean chefe) {
        entityData.set(GUILDA, g);
        entityData.set(CHEFE, chefe);
        setCustomName(Component.literal(g >= 3 ? PAPEIS[g - 3] : (chefe ? "§6Chefe da guilda " : "Membro: ") + NOMES[g]));
        setCustomNameVisible(true);
    }

    private long ultimoGolpe;

    /** Não morre, mas guarda rancor de quem bate. */
    @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource fonte, float dano) {
        if (!level().isClientSide && guilda() < 3 && fonte.getEntity() instanceof ServerPlayer p
                && level().getGameTime() - ultimoGolpe > 10) {
            ultimoGolpe = level().getGameTime();
            Relacoes.mudar(p, guilda(), chefe() ? -30 : -15);
            level().broadcastEntityEvent(this, (byte) 2);
        }
        return false;
    }

    private boolean odeia(LivingEntity e) {
        return guilda() < 3 && e instanceof ServerPlayer p && Relacoes.valor(p, guilda()) < 0;
    }

    @Override public void aiStep() {
        updateSwingTime();
        super.aiStep();
        if (!level().isClientSide && getTarget() != null && !odeia(getTarget())) setTarget(null);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 0.7, true));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::odeia));
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.6));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.6) {
            @Override public boolean canUse() { return !chefe() && guilda() < 3 && super.canUse(); }
        });
    }

    @Override protected InteractionResult mobInteract(Player jogador, InteractionHand mao) {
        if (mao != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (jogador instanceof ServerPlayer p) {
            if (guilda() == 6) { Secundarias.falarCom(p, -1); return InteractionResult.SUCCESS; }
            if (guilda() >= 3) {
                ofertas = null; // o estoque depende do seu nível
                setTradingPlayer(p);
                openTradingScreen(p, getDisplayName(), 1);
                return InteractionResult.SUCCESS;
            }
            CompoundTag d = Missoes.dados(p);
            String nome = NOMES[guilda()];
            boolean aliado = d.getString("guilda").equals(nome);
            if (!chefe()) {
                Secundarias.falarCom(p, guilda()); // ajudar melhora a relação
            } else if (Relacoes.valor(p, guilda()) < 0) {
                Missoes.falar(p, "§cNão aceitamos quem nos agride. Ajude nossos membros primeiro.");
            } else if (aliado) {
                Missoes.falar(p, "Você já é da " + nome + ". Vá limpar uns portais!");
            } else {
                d.putString("guilda", nome);
                Missoes.falar(p, "§aBem-vindo à guilda " + nome + "! Bônus: " + BONUS[guilda()] + " e +25% de XP.");
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private static void venda(MerchantOffers o, Item moeda, int preco, Item item, int qtd) {
        o.add(new MerchantOffer(new ItemStack(moeda, preco), new ItemStack(item, qtd), 999, 0, 0f));
    }

    @Override public MerchantOffers getOffers() {
        if (ofertas != null) return ofertas;
        ofertas = new MerchantOffers();
        Item esm = Items.EMERALD;
        if (guilda() == 3) {
            venda(ofertas, Items.WHEAT, 16, esm, 1);
            venda(ofertas, Items.ROTTEN_FLESH, 24, esm, 1);
            venda(ofertas, esm, 1, Items.BREAD, 6);
            venda(ofertas, esm, 2, Items.COOKED_BEEF, 5);
            venda(ofertas, esm, 2, Items.GOLDEN_CARROT, 3);
            venda(ofertas, esm, 8, Items.GOLDEN_APPLE, 1);
        } else if (guilda() == 4) {
            venda(ofertas, Items.IRON_INGOT, 4, esm, 1);
            venda(ofertas, esm, 4, Ranks.ESPADAS.get(0).get(), 1);
            venda(ofertas, esm, 10, Ranks.ESPADAS.get(1).get(), 1);
            venda(ofertas, esm, 22, Ranks.ESPADAS.get(2).get(), 1);
            venda(ofertas, esm, 8, Items.BOW, 1);
            venda(ofertas, esm, 1, Items.ARROW, 16);
        } else if (guilda() == 5) {
            for (int r = 0; r < 2; r++) for (var peca : Ranks.ARMADURAS.get(r)) venda(ofertas, esm, 3 + r * 5, peca.get(), 1);
            int nivel = cliente instanceof ServerPlayer s ? Sistema.nivel(s) : 1;
            for (int t = 0; t < Ranks.TEMAS.size(); t++) {
                if (nivel < Ranks.TEMA_NIVEL[t]) continue;
                for (var peca : Ranks.TEMAS.get(t)) venda(ofertas, esm, Ranks.TEMA_PRECO[t], peca.get(), 1);
            }
            venda(ofertas, esm, 2, MissaoMod.MAPA.get(), 1);
            venda(ofertas, esm, 5, MissaoMod.APITO.get(), 1);
            venda(ofertas, esm, 6, MissaoMod.CHAVE.get(), 1);
        }
        return ofertas;
    }
    @Override public void setTradingPlayer(Player p) { cliente = p; }
    @Override public Player getTradingPlayer() { return cliente; }
    @Override public void overrideOffers(MerchantOffers o) { ofertas = o; }
    @Override public void notifyTrade(MerchantOffer o) { o.increaseUses(); }
    @Override public void notifyTradeUpdated(ItemStack s) {}
    @Override public int getVillagerXp() { return 0; }
    @Override public void overrideXp(int xp) {}
    @Override public boolean showProgressBar() { return false; }
    @Override public SoundEvent getNotifyTradeSound() { return SoundEvents.VILLAGER_YES; }
    public boolean isClientSide() { return level().isClientSide; }

    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(GUILDA, 0);
        entityData.define(CHEFE, false);
    }
    @Override public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("guilda", guilda());
        t.putBoolean("chefe", chefe());
    }
    @Override public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        definir(Math.floorMod(t.getInt("guilda"), 7), t.getBoolean("chefe"));
    }
}
