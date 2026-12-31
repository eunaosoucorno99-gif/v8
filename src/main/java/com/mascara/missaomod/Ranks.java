package com.mascara.missaomod;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.RegistryObject;
import java.util.ArrayList;
import java.util.List;

public class Ranks {
    static final String[] IDS = {"e", "c", "b", "a", "s", "ss", "ssp", "sssp"};
    static final String[] NOMES = {"E", "C", "B", "A", "S", "SS", "SS+", "SSS+"};
    static final int[] CHANCE = {430, 250, 150, 90, 50, 20, 9, 1}; // em 1000
    static final ArmorItem.Type[] PECAS = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
    static final String[] NOME_PECA = {"elmo", "traje", "calca", "botas"};
    static final List<RegistryObject<Item>> ESPADAS = new ArrayList<>();
    static final List<List<RegistryObject<Item>>> ARMADURAS = new ArrayList<>();
    private static final int[][] DEFESA = {{1,3,2,1}, {2,4,3,1}, {2,5,4,2}, {2,6,5,2}, {3,8,6,3}, {3,8,6,3}, {4,9,7,4}, {5,10,8,5}};
    private static final int[] DANO = {1, 3, 4, 6, 8, 10, 13, 18};

    static final String[] TEMA_IDS = {"explorador", "cacador", "cavaleiro", "sombrio", "monarca"};
    static final int[] TEMA_NIVEL = {1, 5, 10, 20, 30};
    static final int[] TEMA_PRECO = {4, 8, 14, 24, 40};
    static final List<List<RegistryObject<Item>>> TEMAS = new ArrayList<>();

    static void registrar() {
        for (int t = 0; t < TEMA_IDS.length; t++) {
            final int tema = t;
            List<RegistryObject<Item>> conjunto = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                final int peca = i;
                conjunto.add(MissaoMod.ITENS.register(NOME_PECA[i] + "_" + TEMA_IDS[t],
                        () -> new RoupaItem(new Traje(tema), PECAS[peca], new Item.Properties())));
            }
            TEMAS.add(conjunto);
        }
        for (int r = 0; r < 8; r++) {
            final int rank = r;
            ESPADAS.add(MissaoMod.ITENS.register("lamina_" + IDS[r], () -> new SwordItem(Tiers.DIAMOND, DANO[rank] - 3, -2.4f, new Item.Properties()) {
                @Override public boolean isFoil(ItemStack s) { return rank >= 6; }
            }));
            List<RegistryObject<Item>> conjunto = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                final int peca = i;
                conjunto.add(MissaoMod.ITENS.register(NOME_PECA[i] + "_" + IDS[r],
                        () -> new RoupaItem(new Material(rank), PECAS[peca], new Item.Properties())));
            }
            ARMADURAS.add(conjunto);
        }
    }

    record Material(int r) implements ArmorMaterial {
        public int getDurabilityForType(ArmorItem.Type t) { return 200 + r * 400; }
        public int getDefenseForType(ArmorItem.Type t) {
            return DEFESA[r][t == ArmorItem.Type.HELMET ? 0 : t == ArmorItem.Type.CHESTPLATE ? 1 : t == ArmorItem.Type.LEGGINGS ? 2 : 3];
        }
        public int getEnchantmentValue() { return 10 + r * 2; }
        public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_IRON; }
        public Ingredient getRepairIngredient() { return Ingredient.of(Items.DIAMOND); }
        public String getName() { return MissaoMod.ID + ":rank_" + IDS[r]; }
        public float getToughness() { return r >= 7 ? 4 : r >= 6 ? 3 : r >= 5 ? 2 : 0; }
        public float getKnockbackResistance() { return r >= 7 ? 0.1f : 0; }
    }

    record Traje(int t) implements ArmorMaterial {
        public int getDurabilityForType(ArmorItem.Type tipo) { return 180 + t * 450; }
        public int getDefenseForType(ArmorItem.Type tipo) {
            int[] linha = DEFESA[new int[]{0, 1, 3, 4, 6}[t]];
            return linha[tipo == ArmorItem.Type.HELMET ? 0 : tipo == ArmorItem.Type.CHESTPLATE ? 1 : tipo == ArmorItem.Type.LEGGINGS ? 2 : 3];
        }
        public int getEnchantmentValue() { return 12; }
        public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        public Ingredient getRepairIngredient() { return Ingredient.of(Items.LEATHER); }
        public String getName() { return MissaoMod.ID + ":" + TEMA_IDS[t]; }
        public float getToughness() { return t >= 3 ? 2 : 0; }
        public float getKnockbackResistance() { return 0; }
    }

    static int contar(net.minecraft.server.level.ServerPlayer p, Item item) { return p.getInventory().countItem(item); }

    /** Roleta: usa uma ficha ou 5 esmeraldas. */
    static void girar(net.minecraft.server.level.ServerPlayer p) {
        var d = Missoes.dados(p);
        if (d.getInt("fichas") > 0) d.putInt("fichas", d.getInt("fichas") - 1);
        else if (contar(p, Items.EMERALD) >= 5)
            p.getInventory().clearOrCountMatchingItems(s -> s.is(Items.EMERALD), 5, p.inventoryMenu.getCraftSlots());
        else { Missoes.falar(p, "Você precisa de 1 ficha ou 5 esmeraldas."); return; }
        int n = p.getRandom().nextInt(1000), rank = 0;
        while (n >= CHANCE[rank]) n -= CHANCE[rank++];
        int qual = p.getRandom().nextInt(5); // 0 = arma, 1..4 = armadura
        Item item = qual == 0 ? ESPADAS.get(rank).get() : ARMADURAS.get(rank).get(qual - 1).get();
        ItemStack premio = new ItemStack(item);
        if (!p.addItem(premio)) p.drop(premio, false);
        Rede.enviarPara(p, new Rede.Resultado(rank, qual));
        Sistema.enviar(p);
    }
}
