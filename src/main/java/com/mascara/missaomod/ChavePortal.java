package com.mascara.missaomod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** No mundo normal abre um portal; dentro da masmorra, abandona. */
public class ChavePortal extends Item {
    public ChavePortal() { super(new Item.Properties().stacksTo(16)); }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player jogador, InteractionHand mao) {
        ItemStack s = jogador.getItemInHand(mao);
        if (jogador instanceof ServerPlayer p) {
            if (level.dimension() == Masmorra.MUNDO) {
                Missoes.dados(p).putInt("sair_em", 0);
                Masmorra.sair(p);
            } else {
                Vec3 q = p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(4));
                Masmorra.abrirPortal(p.serverLevel(), q.x, q.y, q.z, Masmorra.sortearRank(p));
                s.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }
}
