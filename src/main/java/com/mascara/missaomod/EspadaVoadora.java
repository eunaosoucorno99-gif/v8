package com.mascara.missaomod;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;
import java.util.*;

/** Só existe enquanto a arma está voando depois de disparada. */
public class EspadaVoadora extends Entity {
    private static final EntityDataAccessor<Integer> TIPO = SynchedEntityData.defineId(EspadaVoadora.class, EntityDataSerializers.INT);
    private UUID dono;
    private int voo;
    private Vec3 direcao = Vec3.ZERO;
    private final Set<Integer> atingidos = new HashSet<>();

    public EspadaVoadora(EntityType<?> tipo, Level level) {
        super(tipo, level);
        noPhysics = true;
    }

    int tipo() { return entityData.get(TIPO); }

    static void lancar(ServerPlayer p, int tipo) {
        Vec3 olho = p.getEyePosition();
        Vec3 alvo = p.pick(48, 1f, false).getLocation();
        EntityHitResult mob = ProjectileUtil.getEntityHitResult(p.level(), p, olho, alvo,
                new AABB(olho, alvo).inflate(1), x -> x instanceof LivingEntity l && Sistema.inimigo(p, l));
        if (mob != null) alvo = mob.getEntity().getBoundingBox().getCenter();
        Vec3 inicio = olho.add(p.getLookAngle().scale(1.5)).add(0, -0.4, 0);
        Vec3 d = alvo.subtract(inicio).normalize();
        EspadaVoadora e = new EspadaVoadora(MissaoMod.VOADORA.get(), p.level());
        e.dono = p.getUUID();
        e.direcao = d;
        e.entityData.set(TIPO, tipo);
        e.moveTo(inicio.x, inicio.y - 0.5, inicio.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)),
                (float) Math.toDegrees(-Math.atan2(d.y, d.horizontalDistance())));
        p.level().addFreshEntity(e);
    }

    private void ferir(ServerPlayer p, AABB area) {
        int est = Sistema.estagio(p);
        for (LivingEntity x : level().getEntitiesOfClass(LivingEntity.class, area, alvo -> Sistema.inimigo(p, alvo))) {
            if (atingidos.add(x.getId())
                    && x.hurt(damageSources().playerAttack(p), 10f + 6f * est + Sistema.pontosEm(p, 3) * 0.5f))
                EspadaMagica.efeito(tipo(), x, est);
        }
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        ServerPlayer p = dono == null ? null : getServer().getPlayerList().getPlayer(dono);
        if (p == null || p.level() != level()) { discard(); return; }
        boolean bateu = false;
        for (int i = 0; i < 3 && !bateu; i++) {
            Vec3 de = position().add(0, 0.5, 0);
            BlockHitResult bloco = level().clip(new ClipContext(de, de.add(direcao), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            bateu = bloco.getType() != HitResult.Type.MISS;
            setPos(position().add(direcao));
            ferir(p, getBoundingBox().inflate(0.6));
        }
        ParticleOptions rastro = EspadaMagica.particula(tipo());
        p.serverLevel().sendParticles(rastro, getX(), getY() + 0.5, getZ(), 6, 0.2, 0.2, 0.2, 0.02);
        if (bateu || ++voo >= 16) {
            ferir(p, getBoundingBox().inflate(3));
            p.serverLevel().sendParticles(rastro, getX(), getY() + 0.5, getZ(), 80, 1, 1, 1, 0.15);
            level().playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6f, 1.3f);
            discard();
        }
    }

    @Override protected void defineSynchedData() { entityData.define(TIPO, 0); }
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
