package com.mascara.missaomod;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod(MissaoMod.ID)
public class MissaoMod {
    public static final String ID = "missaomod";
    static final DeferredRegister<Item> ITENS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    static final DeferredRegister<EntityType<?>> ENTIDADES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);

    public static final RegistryObject<EntityType<Chefao>> GUARDIAO = chefe("guardiao");
    public static final RegistryObject<EntityType<Chefao>> CEIFADOR = chefe("ceifador");
    public static final RegistryObject<EntityType<EspadaVoadora>> VOADORA = ENTIDADES.register("espada_voadora",
            () -> EntityType.Builder.<EspadaVoadora>of(EspadaVoadora::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f).noSave().clientTrackingRange(8).updateInterval(1).build("espada_voadora"));

    public static final RegistryObject<Item> MASCARA = ITENS.register("mascara",
            () -> new RoupaItem(new MaterialMascara(), ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> CASACO = ITENS.register("casaco",
            () -> new RoupaItem(new MaterialMascara(), ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> CALCA = ITENS.register("calca",
            () -> new RoupaItem(new MaterialMascara(), ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> ESPADA_SOL = ITENS.register("espada_sol",
            () -> new EspadaMagica(EspadaMagica.SOL));
    public static final RegistryObject<Item> ESPADA_GELO = ITENS.register("espada_gelo",
            () -> new EspadaMagica(EspadaMagica.GELO));
    public static final RegistryObject<Item> ESPADA_FOGO = ITENS.register("espada_fogo",
            () -> new EspadaMagica(EspadaMagica.FOGO));
    public static final RegistryObject<Item> ESPADA_VOID = ITENS.register("espada_void",
            () -> new EspadaMagica(EspadaMagica.VOID));
    public static final RegistryObject<Item> OVO_GUARDIAO = ITENS.register("ovo_guardiao",
            () -> new ForgeSpawnEggItem(GUARDIAO, 0x222222, 0xFFD070, new Item.Properties()));
    public static final RegistryObject<Item> OVO_CEIFADOR = ITENS.register("ovo_ceifador",
            () -> new ForgeSpawnEggItem(CEIFADOR, 0x111111, 0x9040FF, new Item.Properties()));

    public static final RegistryObject<EntityType<Chefao>> GLACIAL = chefe("glacial");
    public static final RegistryObject<EntityType<Chefao>> INFERNAL = chefe("infernal");
    public static final RegistryObject<Item> OVO_GLACIAL = ITENS.register("ovo_glacial",
            () -> new ForgeSpawnEggItem(GLACIAL, 0x204060, 0x90E8FF, new Item.Properties()));
    public static final RegistryObject<Item> OVO_INFERNAL = ITENS.register("ovo_infernal",
            () -> new ForgeSpawnEggItem(INFERNAL, 0x401000, 0xFF7020, new Item.Properties()));

    public static final RegistryObject<EntityType<NpcGuilda>> NPC = ENTIDADES.register("npc_guilda",
            () -> EntityType.Builder.<NpcGuilda>of(NpcGuilda::new, MobCategory.MISC).sized(0.6f, 1.95f).build("npc_guilda"));
    public static final RegistryObject<EntityType<PortalEntidade>> PORTAL = ENTIDADES.register("portal",
            () -> EntityType.Builder.<PortalEntidade>of(PortalEntidade::new, MobCategory.MISC)
                    .sized(1.4f, 2.8f).noSave().clientTrackingRange(8).build("portal"));
    public static final RegistryObject<Item> CHAVE = ITENS.register("chave_portal", ChavePortal::new);
    public static final RegistryObject<Item> GUILDA_AURORA = ITENS.register("guilda_aurora", () -> new Acampamento(0));
    public static final RegistryObject<Item> GUILDA_LOBOS = ITENS.register("guilda_lobos", () -> new Acampamento(1));
    public static final RegistryObject<Item> GUILDA_ABISMO = ITENS.register("guilda_abismo", () -> new Acampamento(2));

    public static final RegistryObject<Item> MAPA = ITENS.register("mapa_vilas", MapaVilas::new);
    public static final RegistryObject<Item> APITO = ITENS.register("apito_cavalo", ApitoCavalo::new);

    public static final RegistryObject<EntityType<Chefao>> REI_GOBLIN = chefe("rei_goblin");
    public static final RegistryObject<EntityType<Chefao>> NECROMANTE = chefe("necromante");
    public static final RegistryObject<EntityType<Chefao>> COLOSSO = chefe("colosso");
    public static final RegistryObject<EntityType<Monstro>> GOBLIN = monstro("goblin", 0.5f, 1.2f);
    public static final RegistryObject<EntityType<Monstro>> ORC = monstro("orc", 0.75f, 2.4f);
    public static final RegistryObject<EntityType<Monstro>> OGRO = monstro("ogro", 1.0f, 3.2f);
    public static final RegistryObject<Item> MACHADO = ITENS.register("machado_gigante", () -> new EspadaMagica(4, 11, -3.1f));
    public static final RegistryObject<Item> LANCA = ITENS.register("lanca_gigante", () -> new EspadaMagica(5, 7, -2.3f));
    public static final RegistryObject<Item> ARCO = ITENS.register("arco_gigante", ArcoMagico::new);
    public static final RegistryObject<Item> OVO_REI_GOBLIN = ovo("ovo_rei_goblin", REI_GOBLIN, 0x3A6B2A, 0xFFD040);
    public static final RegistryObject<Item> OVO_NECROMANTE = ovo("ovo_necromante", NECROMANTE, 0x202830, 0x60FFB0);
    public static final RegistryObject<Item> OVO_COLOSSO = ovo("ovo_colosso", COLOSSO, 0x505860, 0xFF8040);
    public static final RegistryObject<Item> OVO_GOBLIN = ovo("ovo_goblin", GOBLIN, 0x5A9A3A, 0x402810);
    public static final RegistryObject<Item> OVO_ORC = ovo("ovo_orc", ORC, 0x3E6E46, 0x801810);
    public static final RegistryObject<Item> OVO_OGRO = ovo("ovo_ogro", OGRO, 0x8A7A50, 0x403020);

    private static <T extends net.minecraft.world.entity.Mob> RegistryObject<Item> ovo(String nome,
            RegistryObject<EntityType<T>> tipo, int c1, int c2) {
        return ITENS.register(nome, () -> new ForgeSpawnEggItem(tipo, c1, c2, new Item.Properties()));
    }

    private static RegistryObject<EntityType<Monstro>> monstro(String nome, float largura, float altura) {
        return ENTIDADES.register(nome, () -> EntityType.Builder.<Monstro>of(Monstro::new, MobCategory.MONSTER)
                .sized(largura, altura).clientTrackingRange(8).build(nome));
    }

    private static RegistryObject<EntityType<Chefao>> chefe(String nome) {
        return ENTIDADES.register(nome, () -> EntityType.Builder.<Chefao>of(Chefao::new, MobCategory.MONSTER)
                .sized(1.2f, 3.9f).fireImmune().build(nome));
    }

    public MissaoMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        Ranks.registrar();
        ITENS.register(bus);
        ENTIDADES.register(bus);
        bus.addListener(this::atributos);
        bus.addListener(this::aba);
        Rede.registrar();
        MinecraftForge.EVENT_BUS.register(new Missoes());
        MinecraftForge.EVENT_BUS.register(new Sistema());
        MinecraftForge.EVENT_BUS.register(new Masmorra());
        MinecraftForge.EVENT_BUS.register(new Vilas());
        MinecraftForge.EVENT_BUS.register(new Jogador());
        MinecraftForge.EVENT_BUS.register(new Armas());
        MinecraftForge.EVENT_BUS.register(new Comandos());
        bus.addListener(this::nascimento);
    }

    private void atributos(EntityAttributeCreationEvent e) {
        e.put(GUARDIAO.get(), Zombie.createAttributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.ARMOR, 8).add(Attributes.KNOCKBACK_RESISTANCE, 1).build());
        for (var tipo : java.util.List.of(GLACIAL, INFERNAL))
            e.put(tipo.get(), Zombie.createAttributes().add(Attributes.MAX_HEALTH, 250).add(Attributes.ATTACK_DAMAGE, 12)
                    .add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 1).build());
        e.put(NPC.get(), net.minecraft.world.entity.Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 5).build());
        for (var tipo : java.util.List.of(REI_GOBLIN, NECROMANTE, COLOSSO))
            e.put(tipo.get(), Zombie.createAttributes().add(Attributes.MAX_HEALTH, 260).add(Attributes.ATTACK_DAMAGE, 12)
                    .add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 1).build());
        e.put(GOBLIN.get(), Zombie.createAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.MOVEMENT_SPEED, 0.32).build());
        e.put(ORC.get(), Zombie.createAttributes().add(Attributes.MAX_HEALTH, 36).add(Attributes.ATTACK_DAMAGE, 6).build());
        e.put(OGRO.get(), Zombie.createAttributes().add(Attributes.MAX_HEALTH, 80).add(Attributes.ATTACK_DAMAGE, 9)
                .add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).build());
        e.put(CEIFADOR.get(), Zombie.createAttributes().add(Attributes.MAX_HEALTH, 300).add(Attributes.ATTACK_DAMAGE, 14)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.KNOCKBACK_RESISTANCE, 1).build());
    }

    private void nascimento(net.minecraftforge.event.entity.SpawnPlacementRegisterEvent e) {
        for (var tipo : java.util.List.of(GOBLIN, ORC, OGRO))
            e.register(tipo.get(), net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                    net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    private void aba(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.COMBAT) {
            e.accept(MASCARA); e.accept(CASACO); e.accept(CALCA); e.accept(ESPADA_SOL); e.accept(ESPADA_GELO); e.accept(ESPADA_FOGO); e.accept(ESPADA_VOID); e.accept(OVO_GLACIAL); e.accept(OVO_INFERNAL); e.accept(CHAVE); e.accept(GUILDA_AURORA); e.accept(GUILDA_LOBOS); e.accept(GUILDA_ABISMO); e.accept(MAPA); e.accept(APITO); e.accept(MACHADO); e.accept(LANCA); e.accept(ARCO);
            for (var o : java.util.List.of(OVO_REI_GOBLIN, OVO_NECROMANTE, OVO_COLOSSO, OVO_GOBLIN, OVO_ORC, OVO_OGRO)) e.accept(o);
            Ranks.TEMAS.forEach(c -> c.forEach(i -> e.accept(i.get())));
            Ranks.ESPADAS.forEach(i -> e.accept(i.get()));
            Ranks.ARMADURAS.forEach(c -> c.forEach(i -> e.accept(i.get())));
            e.accept(OVO_GUARDIAO); e.accept(OVO_CEIFADOR);
        }
    }

    static class MaterialMascara implements ArmorMaterial {
        public int getDurabilityForType(ArmorItem.Type t) { return 500; }
        public int getDefenseForType(ArmorItem.Type t) { return 2; }
        public int getEnchantmentValue() { return 15; }
        public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        public Ingredient getRepairIngredient() { return Ingredient.of(Items.OBSIDIAN); }
        public String getName() { return ID + ":mascara"; }
        public float getToughness() { return 0; }
        public float getKnockbackResistance() { return 0; }
    }
}
