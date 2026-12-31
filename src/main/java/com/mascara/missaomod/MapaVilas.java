package com.mascara.missaomod;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** Vira um mapa do tesouro com a vila do mod mais próxima marcada. */
public class MapaVilas extends Item {
    public MapaVilas() { super(new Item.Properties()); }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player jogador, InteractionHand mao) {
        ItemStack s = jogador.getItemInHand(mao);
        if (jogador instanceof ServerPlayer p) {
            if (level.dimension() != Level.OVERWORLD) {
                Missoes.falar(p, "O mapa só funciona no mundo normal.");
                return InteractionResultHolder.fail(s);
            }
            BlockPos v = Vilas.maisProxima(p.serverLevel(), p.blockPosition());
            ItemStack mapa = MapItem.create(level, v.getX(), v.getZ(), (byte) 3, true, true);
            MapItem.renderBiomePreviewMap(p.serverLevel(), mapa);
            MapItemSavedData.addTargetDecoration(mapa, v, "+", MapDecoration.Type.RED_X);
            mapa.setHoverName(Component.literal("Vila: x " + v.getX() + ", z " + v.getZ()));
            s.shrink(1);
            if (!p.addItem(mapa)) p.drop(mapa, false);
            Missoes.falar(p, "Vila marcada em x " + v.getX() + ", z " + v.getZ() + ".");
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }
}
