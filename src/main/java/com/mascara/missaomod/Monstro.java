package com.mascara.missaomod;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Goblins, orcs e ogros. */
public class Monstro extends Zombie {
    public Monstro(EntityType<? extends Zombie> tipo, Level level) { super(tipo, level); }

    @Override public boolean isBaby() { return false; }
    @Override protected boolean isSunSensitive() { return false; }
    @Override protected boolean convertsInWater() { return false; }
    @Override public boolean startRiding(Entity e, boolean forcar) { return false; }

    @Override protected void dropCustomDeathLoot(DamageSource s, int saque, boolean porJogador) {
        if (random.nextInt(3) == 0) spawnAtLocation(new ItemStack(Items.EMERALD, 1 + random.nextInt(2)));
    }
}
