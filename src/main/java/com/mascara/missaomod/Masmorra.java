package com.mascara.missaomod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class Masmorra {
    static final ResourceKey<Level> MUNDO = ResourceKey.create(Registries.DIMENSION,
            new ResourceLocation(MissaoMod.ID, "masmorra"));

    static boolean entrar(ServerPlayer p, int rank) {
        ServerLevel m = p.server.getLevel(MUNDO);
        if (m == null || p.level().dimension() == MUNDO) return false;
        if (p.level().getDifficulty() == Difficulty.PEACEFUL) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("Saia do modo pacífico para entrar."), true);
            return false;
        }
        CompoundTag d = Missoes.dados(p);
        d.putString("volta_mundo", p.level().dimension().location().toString());
        d.putDouble("volta_x", p.getX());
        d.putDouble("volta_y", p.getY());
        d.putDouble("volta_z", p.getZ());

        int cx = Math.floorMod(p.getUUID().hashCode(), 2000) * 64;
        construir(m, cx);
        for (Mob velho : m.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(cx - 15, 60, -13, cx + 15, 75, 80)))
            velho.discard();
        p.teleportTo(m, cx + 0.5, 64, -6.5, 0, 0);

        int total = 0;
        EntityType<?>[] comuns = {EntityType.ZOMBIE, EntityType.SPIDER, EntityType.SKELETON, EntityType.HUSK};
        for (int sala = 0; sala < 2; sala++) {
            int z = sala == 0 ? 3 : 30;
            for (int i = 0; i < 1 + rank; i++) total += criar(p, m, rank >= 2 ? MissaoMod.ORC.get() : MissaoMod.GOBLIN.get(), cx, z);
            for (int i = 0; i < 3 + rank * 2; i++) total += criar(p, m, comuns[p.getRandom().nextInt(Math.min(4, 2 + rank))], cx, z);
        }
        int missao = d.getInt("missao");
        if (d.getBoolean("aceita") && !d.getBoolean("feita") && missao >= 0) {
            Missoes.Missao alvo = Missoes.LISTA[missao];
            for (int i = d.getInt("progresso"); i < alvo.qtd(); i++) total += criar(p, m, alvo.alvo(), cx, i % 2 == 0 ? 3 : 30);
        }
        // última sala: somente o chefão
        EntityType<?>[] chefes = {MissaoMod.GUARDIAO.get(), MissaoMod.GLACIAL.get(), MissaoMod.INFERNAL.get(), MissaoMod.CEIFADOR.get(),
                MissaoMod.REI_GOBLIN.get(), MissaoMod.NECROMANTE.get(), MissaoMod.COLOSSO.get()};
        EntityType<?> chefe = rank < 2 ? EntityType.VINDICATOR : chefes[p.getRandom().nextInt(chefes.length)];
        total += chefe(p, m, chefe, cx, rank);
        d.putInt("restam", total);
        d.putInt("rank", rank);
        d.putBoolean("na_masmorra", true);
        Missoes.falar(p, "Portal Rank " + PortalEntidade.RANKS[rank] + ": derrote " + total + " inimigos.");
        return true;
    }

    private static boolean dentro(int x, int z) {
        return x * x + z * z <= 100 || x * x + (z - 30) * (z - 30) <= 100 || x * x + (z - 63) * (z - 63) <= 169
                || Math.abs(x) <= 2 && z >= 0 && z <= 63;
    }

    /** Sala redonda, corredor, sala redonda, corredor e a arena do chefão. */
    private static void construir(ServerLevel m, int cx) {
        BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos();
        for (int x = -15; x <= 15; x++) for (int z = -12; z <= 78; z++) {
            boolean livre = dentro(x, z);
            boolean borda = !livre && (dentro(x + 1, z) || dentro(x - 1, z) || dentro(x, z + 1) || dentro(x, z - 1)
                    || dentro(x + 1, z + 1) || dentro(x - 1, z - 1) || dentro(x + 1, z - 1) || dentro(x - 1, z + 1));
            if (!livre && !borda) continue;
            boolean luz = Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0;
            for (int y = 63; y <= 72; y++) {
                boolean solido = borda || y == 63 || y == 72;
                m.setBlock(b.set(cx + x, y, z), (!solido ? Blocks.AIR : luz || borda && y == 66 && Math.floorMod(x + z, 6) == 0
                        ? Blocks.SEA_LANTERN : z > 49 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.DEEPSLATE_BRICKS).defaultBlockState(), 2);
            }
        }
    }

    private static int criar(ServerPlayer p, ServerLevel m, EntityType<?> tipo, int cx, int z) {
        if (!(tipo.create(m) instanceof Mob mob)) return 0;
        mob.moveTo(cx - 6 + p.getRandom().nextInt(13), 64, z - 4 + p.getRandom().nextInt(9), 180, 0);
        mob.finalizeSpawn(m, m.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
        return soltar(p, m, mob);
    }

    private static int chefe(ServerPlayer p, ServerLevel m, EntityType<?> tipo, int cx, int rank) {
        if (!(tipo.create(m) instanceof Mob mob)) return 0;
        mob.moveTo(cx + 0.5, 64, 66.5, 180, 0);
        mob.finalizeSpawn(m, m.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
        double[] vida = {60, 90, 150, 280, 420};
        mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(vida[rank]);
        mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(6 + rank * 2);
        mob.setHealth((float) vida[rank]);
        if (rank < 3) mob.getPersistentData().putBoolean("mm_fraco", true);
        if (rank < 2) mob.setCustomName(net.minecraft.network.chat.Component.literal("§9Capitão do Portal"));
        return soltar(p, m, mob);
    }

    /** Os inimigos ficam parados até você chegar perto. */
    private static int soltar(ServerPlayer p, ServerLevel m, Mob mob) {
        mob.setPersistenceRequired();
        mob.getPersistentData().putUUID("mm_dono", p.getUUID());
        mob.getPersistentData().putBoolean("mm_dorme", true);
        mob.setNoAi(true);
        return m.addFreshEntity(mob) ? 1 : 0;
    }

    private static void acordar(ServerPlayer p) {
        for (Mob mob : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(14),
                x -> x.getPersistentData().getBoolean("mm_dorme"))) {
            mob.getPersistentData().putBoolean("mm_dorme", false);
            mob.setNoAi(false);
            mob.setTarget(p);
        }
    }

    /** O portal da noite já vem com a missão da máscara aceita. */
    static void entrouNoPortalNoturno(ServerPlayer p) {
        if (p.level().getDifficulty() == Difficulty.PEACEFUL) return;
        Missoes.dados(p).putLong("noite_feita", p.level().getDayTime() / 24000L);
        if (Missoes.usando(p) && !Missoes.emAndamento(Missoes.dados(p))) Missoes.aceitar(p);
    }

    /** À noite, abre um portal com o seu nome ao lado da cama onde está o seu spawn. */
    private static void portalNoturno(ServerPlayer p) {
        ServerLevel m = p.serverLevel();
        BlockPos cama = p.getRespawnPosition();
        if (cama == null || p.getRespawnDimension() != Level.OVERWORLD || m.dimension() != Level.OVERWORLD) return;
        long hora = m.getDayTime() % 24000L, dia = m.getDayTime() / 24000L;
        CompoundTag d = Missoes.dados(p);
        if (hora < 13000 || hora > 23000 || d.contains("noite_feita") && d.getLong("noite_feita") == dia) return;
        if (cama.distSqr(p.blockPosition()) > 48 * 48 || !(m.getBlockState(cama).getBlock() instanceof net.minecraft.world.level.block.BedBlock)) return;
        var perto = new net.minecraft.world.phys.AABB(cama).inflate(6);
        if (!m.getEntitiesOfClass(PortalEntidade.class, perto, x -> p.getUUID().equals(x.dono)).isEmpty()) return;
        for (int dist = 2; dist <= 4; dist++) {
            for (net.minecraft.core.Direction lado : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos q = cama.relative(lado, dist);
                if (!m.getBlockState(q).getCollisionShape(m, q).isEmpty()
                        || !m.getBlockState(q.above()).getCollisionShape(m, q.above()).isEmpty()) continue;
                PortalEntidade portal = new PortalEntidade(MissaoMod.PORTAL.get(), m);
                portal.definir(sortearRank(p));
                portal.definirDono(p);
                portal.setPos(q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
                m.addFreshEntity(portal);
                Missoes.falar(p, "§dSeu portal da noite se abriu ao lado da cama.");
                return;
            }
        }
    }

    static void sair(ServerPlayer p) {
        CompoundTag d = Missoes.dados(p);
        d.putBoolean("na_masmorra", false);
        ServerLevel destino = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(d.getString("volta_mundo"))));
        if (destino == null) destino = p.server.overworld();
        p.teleportTo(destino, d.getDouble("volta_x"), d.getDouble("volta_y"), d.getDouble("volta_z"), p.getYRot(), 0);
    }

    static void abrirPortal(ServerLevel mundo, double x, double y, double z, int rank) {
        PortalEntidade portal = new PortalEntidade(MissaoMod.PORTAL.get(), mundo);
        portal.definir(rank);
        portal.setPos(x, y, z);
        mundo.addFreshEntity(portal);
    }

    static int sortearRank(ServerPlayer p) {
        int n = p.getRandom().nextInt(100);
        return n < 35 ? 0 : n < 60 ? 1 : n < 80 ? 2 : n < 93 ? 3 : 4;
    }

    @SubscribeEvent
    public void morte(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            if (p.level().dimension() != MUNDO) return;
            // morrer no portal não mata: você é expulso e não perde os itens
            e.setCanceled(true);
            p.setHealth(p.getMaxHealth() / 2);
            p.clearFire();
            p.invulnerableTime = 60;
            CompoundTag dd = Missoes.dados(p);
            dd.putBoolean("na_masmorra", false);
            dd.putInt("sair_em", 0);
            dd.putBoolean("expulsar", true);
            return;
        }
        CompoundTag t = e.getEntity().getPersistentData();
        if (!t.hasUUID("mm_dono") || e.getEntity().getServer() == null) return;
        ServerPlayer p = e.getEntity().getServer().getPlayerList().getPlayer(t.getUUID("mm_dono"));
        if (p == null) return;
        CompoundTag d = Missoes.dados(p);
        if (!d.getBoolean("na_masmorra")) return;
        d.putInt("restam", d.getInt("restam") - 1);
        p.displayClientMessage(net.minecraft.network.chat.Component.literal("Restam " + d.getInt("restam")), true);
        if (d.getInt("restam") <= 0) d.putInt("sair_em", 100);
    }

    @SubscribeEvent
    public void teleporte(EntityTeleportEvent.EnderEntity e) {
        if (e.getEntityLiving().getPersistentData().hasUUID("mm_dono")) e.setCanceled(true);
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !p.isAlive()) return;
        CompoundTag d = Missoes.dados(p);
        if (p.tickCount % 10 == 0 && p.level().dimension() == MUNDO) acordar(p);
        if (d.getBoolean("expulsar")) {
            d.putBoolean("expulsar", false);
            sair(p);
            Missoes.falar(p, "§cVocê falhou no portal.");
            return;
        }
        if (d.getInt("sair_em") > 0) {
            d.putInt("sair_em", d.getInt("sair_em") - 1);
            if (d.getInt("sair_em") == 0 && p.level().dimension() == MUNDO) {
                int rank = d.getInt("rank");
                sair(p);
                Sistema.ganharXp(p, 100 * (rank + 1) * (rank + 1));
                ItemStack premio = new ItemStack(rank >= 3 ? Items.DIAMOND : Items.GOLD_INGOT, 2 + rank);
                if (!p.addItem(premio)) p.drop(premio, false);
                ItemStack moedas = new ItemStack(Items.EMERALD, (rank + 1) * 3);
                if (!p.addItem(moedas)) p.drop(moedas, false);
                if (rank >= 2) d.putInt("fichas", d.getInt("fichas") + 1);
                Missoes.falar(p, "§aPortal concluído!");
            }
            return;
        }
        if (p.tickCount % 100 == 0) portalNoturno(p);
        // um portal novo a cada 5 minutos
        if (p.level().dimension() == Level.OVERWORLD && p.tickCount % 20 == 0) {
            long agora = p.level().getGameTime();
            if (!d.contains("prox_portal")) d.putLong("prox_portal", agora + 1200);
            if (agora >= d.getLong("prox_portal")) {
                d.putLong("prox_portal", agora + 6000);
                double a = p.getRandom().nextDouble() * Math.PI * 2;
                int x = (int) Math.floor(p.getX() + Math.cos(a) * 14), z = (int) Math.floor(p.getZ() + Math.sin(a) * 14);
                int y = p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                abrirPortal(p.serverLevel(), x + 0.5, y, z + 0.5, sortearRank(p));
                Missoes.falar(p, "§dUm portal se abriu (x " + x + ", y " + y + ", z " + z + ").");
            }
        }
    }
}
