package com.mascara.missaomod;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;
import java.util.ArrayList;
import java.util.List;

/** Chifres, coroas, asas, cristais e ombreiras dos chefões. */
public class Adornos extends RenderLayer<Zombie, ZombieModel<Zombie>> {
    private record Peca(boolean cabeca, ModelPart parte) {}
    private final List<Peca> pecas = new ArrayList<>();
    private final ResourceLocation textura;

    public Adornos(RenderLayerParent<Zombie, ZombieModel<Zombie>> pai, String nome) {
        super(pai);
        textura = new ResourceLocation(MissaoMod.ID, "textures/entity/adorno_" + nome + ".png");
        boolean chifres = nome.equals("guardiao") || nome.equals("infernal") || nome.equals("colosso");
        boolean coroa = nome.equals("rei_goblin") || nome.equals("guardiao");
        boolean asas = nome.equals("ceifador") || nome.equals("infernal");
        boolean capa = nome.equals("rei_goblin") || nome.equals("necromante");
        for (int l = -1; l <= 1; l += 2) {
            if (chifres) {
                peca(true, false, l * 5, -7, 0, 3, 2, 2, 0);
                peca(true, true, l * 6.5f, -10, 0, 2, 5, 2, l * 0.3f);
            }
            if (asas) {
                peca(false, false, l * 6, 1, 4, 10, 2, 1, -l * 0.6f);
                peca(false, true, l * 9, 4, 4, 6, 9, 1, -l * 0.35f);
            }
            if (nome.equals("colosso") || nome.equals("guardiao") || nome.equals("glacial")) {
                peca(false, false, l * 6.5f, 0, 0, 6, 4, 6, l * 0.15f);
                peca(false, true, l * 7.5f, -3, 0, 2, 4, 2, l * 0.4f);
            }
            if (nome.equals("rei_goblin")) peca(true, false, l * 6, -4, 0, 5, 2, 1, -l * 0.4f);
        }
        if (coroa) {
            peca(true, true, 0, -8.6f, 0, 9, 1, 9, 0);
            for (int x = -3; x <= 3; x += 3) peca(true, true, x, -10.5f, -4, 1, 3, 1, 0);
        }
        if (nome.equals("glacial")) {
            for (int x = -2; x <= 2; x += 2) peca(false, true, x * 1.5f, 1, 4, 2, 7, 2, x * 0.25f);
            peca(true, true, 0, -10, 0, 2, 5, 2, 0);
        }
        if (nome.equals("necromante") || nome.equals("ceifador")) {
            peca(true, false, 0, -9, 1, 9, 3, 8, 0);
            peca(true, true, 0, -11.5f, 3, 4, 3, 4, 0);
        }
        if (capa) peca(false, false, 0, 10, 3.5f, 10, 18, 1, 0);
    }

    private void peca(boolean cabeca, boolean destaque, float x, float y, float z, float w, float h, float d, float giro) {
        MeshDefinition malha = new MeshDefinition();
        malha.getRoot().addOrReplaceChild("p", CubeListBuilder.create().texOffs(0, destaque ? 32 : 0)
                .addBox(-w / 2, -h / 2, -d / 2, w, h, d), PartPose.offsetAndRotation(x, y, z, 0, 0, giro));
        pecas.add(new Peca(cabeca, LayerDefinition.create(malha, 64, 64).bakeRoot().getChild("p")));
    }

    @Override public void render(PoseStack pose, MultiBufferSource buf, int luz, Zombie z, float a, float b, float c,
            float d, float e, float f) {
        if (z.isInvisible()) return;
        var tinta = buf.getBuffer(RenderType.entityCutoutNoCull(textura));
        for (Peca p : pecas) {
            pose.pushPose();
            (p.cabeca() ? getParentModel().head : getParentModel().body).translateAndRotate(pose);
            p.parte().render(pose, tinta, luz, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
