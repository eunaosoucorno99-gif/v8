package com.mascara.missaomod;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

public class PortalEntidade extends Entity {
    static final String[] RANKS = {"E", "C", "B", "A", "S"};
    static final String[] CODIGOS = {"§a", "§9", "§5", "§6", "§c"};
    private static final Vector3f[] CORES = {new Vector3f(0.2f, 1, 0.3f), new Vector3f(0.2f, 0.4f, 1),
            new Vector3f(0.6f, 0.2f, 1), new Vector3f(1, 0.55f, 0), new Vector3f(1, 0.05f, 0.05f)};
    private int rank;
    java.util.UUID dono;

    public PortalEntidade(EntityType<?> t, Level l) { super(t, l); }

    void definir(int r) {
        rank = r;
        setCustomName(Component.literal(CODIGOS[r] + "Portal Rank " + RANKS[r]));
        setCustomNameVisible(true);
    }

    void definirDono(ServerPlayer p) {
        dono = p.getUUID();
        setCustomName(Component.literal(CODIGOS[rank] + "Portal de " + p.getGameProfile().getName() + " (" + RANKS[rank] + ")"));
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel mundo)) return;
        if (tickCount > 6000) { discard(); return; }
        if (tickCount % 3 != 0) return;
        DustParticleOptions cor = new DustParticleOptions(CORES[rank], 1.5f);
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI / 20 + tickCount * 0.05;
            double r = i % 2 == 0 ? 1 : 0.65;
            mundo.sendParticles(cor, getX() + Math.cos(a) * r, getY() + 1.4 + Math.sin(a) * r * 1.4, getZ(), 1, 0, 0, 0, 0);
        }
        if (tickCount < 40) return;
        for (ServerPlayer p : mundo.getEntitiesOfClass(ServerPlayer.class, getBoundingBox())) {
            if (dono != null && !dono.equals(p.getUUID())) continue;
            if (dono != null) Masmorra.entrouNoPortalNoturno(p);
            if (Masmorra.entrar(p, rank)) { discard(); return; }
        }
    }

    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
