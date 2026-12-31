package com.mascara.missaomod;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Cria o chefe e três membros de uma guilda. */
public class Acampamento extends Item {
    private final int guilda;
    public Acampamento(int guilda) { super(new Item.Properties()); this.guilda = guilda; }

    @Override public InteractionResult useOn(UseOnContext c) {
        if (!c.getLevel().isClientSide) {
            var base = c.getClickedPos().above();
            for (int i = 0; i < 4; i++) {
                NpcGuilda n = new NpcGuilda(MissaoMod.NPC.get(), c.getLevel());
                n.definir(guilda, i == 0);
                n.setPos(base.getX() + 0.5 + (i == 0 ? 0 : (i - 2) * 2), base.getY(), base.getZ() + 0.5 + (i == 0 ? 0 : 2));
                c.getLevel().addFreshEntity(n);
            }
            c.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
    }
}
