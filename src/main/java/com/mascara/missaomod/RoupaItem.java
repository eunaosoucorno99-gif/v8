package com.mascara.missaomod;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import java.util.function.Consumer;

/** Armadura com modelo mais justo ao corpo que o padrão. */
public class RoupaItem extends ArmorItem {
    public RoupaItem(ArmorMaterial m, ArmorItem.Type tipo, Item.Properties p) { super(m, tipo, p); }

    @Override public void initializeClient(Consumer<IClientItemExtensions> consumidor) {
        consumidor.accept(new IClientItemExtensions() {
            private HumanoidModel<LivingEntity> modelo;

            @Override public HumanoidModel<?> getHumanoidArmorModel(LivingEntity e, ItemStack s,
                    EquipmentSlot slot, HumanoidModel<?> original) {
                if (modelo == null) {
                    float folga = slot == EquipmentSlot.HEAD ? 0.65f : slot == EquipmentSlot.CHEST ? 0.35f
                            : slot == EquipmentSlot.LEGS ? 0.2f : 0.4f;
                    modelo = new HumanoidModel<>(LayerDefinition.create(
                            HumanoidModel.createMesh(new CubeDeformation(folga), 0f), 64, 32).bakeRoot());
                }
                return modelo;
            }
        });
    }
}
