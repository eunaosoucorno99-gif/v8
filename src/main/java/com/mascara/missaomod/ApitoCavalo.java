package com.mascara.missaomod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Chama o seu cavalo selado. */
public class ApitoCavalo extends Item {
    public ApitoCavalo() { super(new Item.Properties().stacksTo(1)); }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player jogador, InteractionHand mao) {
        ItemStack s = jogador.getItemInHand(mao);
        if (jogador instanceof ServerPlayer p) {
            var d = Missoes.dados(p);
            var antigo = d.hasUUID("cavalo") ? p.serverLevel().getEntity(d.getUUID("cavalo")) : null;
            if (antigo instanceof Horse h && h.isAlive()) {
                h.teleportTo(p.getX() + 1, p.getY(), p.getZ() + 1);
            } else {
                Horse h = EntityType.HORSE.create(level);
                if (h != null) {
                    h.moveTo(p.getX() + 1, p.getY(), p.getZ() + 1, p.getYRot(), 0);
                    h.setTamed(true);
                    h.setOwnerUUID(p.getUUID());
                    h.equipSaddle(SoundSource.NEUTRAL);
                    h.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.3);
                    h.setPersistenceRequired();
                    level.addFreshEntity(h);
                    d.putUUID("cavalo", h.getUUID());
                }
            }
            p.getCooldowns().addCooldown(this, 100);
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }
}
