package com.mascara.missaomod;

import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;

public class ArcoMagico extends BowItem {
    public ArcoMagico() { super(new Item.Properties().stacksTo(1).fireResistant()); }

    @Override public AbstractArrow customArrow(AbstractArrow flecha) {
        flecha.setBaseDamage(5);
        return flecha;
    }
}
