package com.mascara.missaomod;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Aparência: desenha uma skin gerada por cima da skin original. Só roda no cliente. */
public class Visual {
    static final int[] PELES = {0xFFE0C4, 0xF1C7A0, 0xD9A074, 0xB97F55, 0x8D5A3B, 0x5C3A28, 0x8FC98F, 0x9BB7E8};
    static final int[] OLHOS = {0x4A2C16, 0x2060C0, 0x208040, 0x808890, 0xC02020, 0xE0B000};
    static final int[] CABELOS = {0x151515, 0x4B2E1A, 0xA8682E, 0xE8C860, 0xB03020, 0xE8E8E8, 0x6040B0};
    static final String[] OPCOES = {"Pele", "Olhos", "Boca", "Cabelo", "Cor do cabelo"};
    static final int[] LIMITES = {8, 6, 4, 5, 7};

    static final Map<UUID, int[]> DADOS = new HashMap<>();
    private static final Map<UUID, ResourceLocation> TEXTURAS = new HashMap<>();
    static boolean abrirTela;

    private static final int S = 4; // resolução 4x (256 x 256)

    static void definir(UUID id, int[] v) {
        if (v.length != 5) return;
        var mundo = Minecraft.getInstance().level;
        boolean fino = mundo != null && mundo.getPlayerByUUID(id) instanceof AbstractClientPlayer j && "slim".equals(j.getModelName());
        int braco = fino ? 3 : 4;
        NativeImage img = new NativeImage(64 * S, 64 * S, true);
        int pele = PELES[Math.floorMod(v[0], 8)], olho = OLHOS[Math.floorMod(v[1], 6)], cabelo = CABELOS[Math.floorMod(v[4], 7)];
        caixa(img, 0, 0, 8, 8, 8, pele);
        caixa(img, 16, 16, 8, 12, 4, pele);
        caixa(img, 40, 16, braco, 12, 4, pele);
        caixa(img, 32, 48, braco, 12, 4, pele);
        caixa(img, 0, 16, 4, 12, 4, pele);
        caixa(img, 16, 48, 4, 12, 4, pele);

        // rosto (a frente da cabeça vai de 32 a 63 em alta resolução)
        int sombra = tom(pele, 0.82f), labio = tom(pele, 0.62f);
        int[] olhosX = {36, 52};
        for (int k = 0; k < 2; k++) {
            int x = olhosX[k], iris = k == 0 ? x + 4 : x;
            ret(img, x, 44, 8, 2, tom(cabelo, 0.8f));   // sobrancelha
            ret(img, x, 48, 8, 5, 0xF6F6F6);
            ret(img, iris, 48, 4, 5, olho);
            ret(img, iris + 1, 50, 2, 2, 0x101010);
            ret(img, iris + 1, 49, 1, 1, 0xFFFFFF);     // brilho
            ret(img, x, 47, 8, 1, tom(pele, 0.55f));    // pálpebra
        }
        ret(img, 46, 53, 4, 2, sombra);                  // nariz
        switch (Math.floorMod(v[2], 4)) {
            case 0 -> ret(img, 44, 58, 8, 1, labio);
            case 1 -> { ret(img, 44, 59, 8, 1, labio); ret(img, 42, 58, 2, 1, labio); ret(img, 52, 58, 2, 1, labio); }
            case 2 -> ret(img, 42, 58, 12, 2, labio);
            default -> { ret(img, 44, 57, 8, 4, 0x3A1515); ret(img, 45, 57, 6, 1, 0xF0F0F0); }
        }

        // cabelo: pintado na cabeça e repetido na camada externa para dar volume
        int estilo = Math.floorMod(v[3], 5); // careca, curto, longo, franja, moicano
        if (estilo > 0) {
            for (int u = 0; u <= 32; u += 32) {
                if (estilo == 4) {
                    mechas(img, u + 11, 0, 2, 8, cabelo);
                    mechas(img, u + 11, 8, 2, 2, cabelo);
                    mechas(img, u + 27, 8, 2, 6, cabelo);
                    continue;
                }
                int lado = estilo == 2 ? 8 : 3;
                mechas(img, u + 8, 0, 8, 8, cabelo);
                mechas(img, u, 8, 8, lado, cabelo);
                mechas(img, u + 16, 8, 8, lado, cabelo);
                mechas(img, u + 24, 8, 8, estilo == 2 ? 8 : 5, cabelo);
                for (int col = 0; col < 8 * S; col++) { // franja irregular
                    int alt = (estilo == 3 ? 10 : 4) + (col * 7 % 11) / 3;
                    for (int lin = 0; lin < alt; lin++)
                        ret(img, (u + 8) * S + col, 8 * S + lin, 1, 1, tom(cabelo, 0.85f + (col * 5 % 7) * 0.05f));
                }
            }
        }
        ResourceLocation local = new ResourceLocation(MissaoMod.ID, "dinamica/" + id.toString().replace("-", ""));
        Minecraft.getInstance().getTextureManager().register(local, new DynamicTexture(img));
        TEXTURAS.put(id, local);
        DADOS.put(id, v.clone());
    }

    private static int tom(int rgb, float f) {
        int r = Math.min(255, (int) ((rgb >> 16 & 0xFF) * f));
        int g = Math.min(255, (int) ((rgb >> 8 & 0xFF) * f));
        int b = Math.min(255, (int) ((rgb & 0xFF) * f));
        return r << 16 | g << 8 | b;
    }

    /** Retângulo em pixels da textura grande. */
    private static void ret(NativeImage img, int x, int y, int w, int h, int rgb) {
        int abgr = 0xFF000000 | (rgb & 0xFF) << 16 | (rgb & 0xFF00) | (rgb >> 16 & 0xFF);
        for (int i = x; i < x + w; i++) for (int j = y; j < y + h; j++) img.setPixelRGBA(i, j, abgr);
    }

    /** Uma face sombreada: clara em cima, escura embaixo e nas bordas (coordenadas 64x64). */
    private static void face(NativeImage img, int x, int y, int w, int h, int rgb) {
        int lx = w * S, ly = h * S;
        for (int i = 0; i < lx; i++) for (int j = 0; j < ly; j++) {
            float f = 1.06f - 0.14f * j / ly;
            if (i == 0 || i == lx - 1) f *= 0.93f;
            f += ((i * 31 + j * 17) % 5 - 2) * 0.006f;
            ret(img, x * S + i, y * S + j, 1, 1, tom(rgb, f));
        }
    }

    /** As seis faces de um cubo no formato de skin. */
    private static void caixa(NativeImage img, int u, int v, int w, int h, int d, int rgb) {
        face(img, u + d, v, w, d, tom(rgb, 1.04f));
        face(img, u + d + w, v, w, d, tom(rgb, 0.85f));
        face(img, u, v + d, d, h, tom(rgb, 0.94f));
        face(img, u + d, v + d, w, h, rgb);
        face(img, u + d + w, v + d, d, h, tom(rgb, 0.94f));
        face(img, u + 2 * d + w, v + d, w, h, tom(rgb, 0.9f));
    }

    private static void mechas(NativeImage img, int x, int y, int w, int h, int rgb) {
        for (int i = 0; i < w * S; i++) for (int j = 0; j < h * S; j++) {
            float f = 0.85f + ((i * 5) % 7) * 0.05f - 0.12f * j / (h * S);
            ret(img, x * S + i, y * S + j, 1, 1, tom(rgb, f));
        }
    }

    static class Camada extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Camada(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> pai) { super(pai); }
        @Override public void render(PoseStack pose, MultiBufferSource buf, int luz, AbstractClientPlayer p,
                float a, float b, float c, float d, float e, float f) {
            ResourceLocation tex = TEXTURAS.get(p.getUUID());
            if (tex == null || p.isInvisible()) return;
            getParentModel().renderToBuffer(pose, buf.getBuffer(RenderType.entityCutoutNoCull(tex)), luz,
                    LivingEntityRenderer.getOverlayCoords(p, 0), 1, 1, 1, 1);
            // volume do cabelo
            ModelPart chapeu = getParentModel().hat;
            boolean antes = chapeu.visible;
            chapeu.visible = true;
            chapeu.render(pose, buf.getBuffer(RenderType.entityCutoutNoCull(tex)), luz,
                    LivingEntityRenderer.getOverlayCoords(p, 0));
            chapeu.visible = antes;
        }
    }

    @Mod.EventBusSubscriber(modid = MissaoMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Registro {
        @SubscribeEvent public static void camadas(EntityRenderersEvent.AddLayers e) {
            for (String nome : e.getSkins()) {
                PlayerRenderer r = e.getSkin(nome);
                if (r != null) r.addLayer(new Camada(r));
            }
        }
    }

    @Mod.EventBusSubscriber(modid = MissaoMod.ID, value = Dist.CLIENT)
    public static class Eventos {
        // esconde a segunda camada (roupa) da skin original
        @SubscribeEvent public static void antes(RenderPlayerEvent.Pre e) {
            if (!TEXTURAS.containsKey(e.getEntity().getUUID())) return;
            PlayerModel<AbstractClientPlayer> m = e.getRenderer().getModel();
            m.hat.visible = m.jacket.visible = m.leftSleeve.visible = m.rightSleeve.visible = false;
            m.leftPants.visible = m.rightPants.visible = false;
        }

        // braço em primeira pessoa
        @SubscribeEvent public static void braco(RenderArmEvent e) {
            ResourceLocation tex = TEXTURAS.get(e.getPlayer().getUUID());
            if (tex == null) return;
            var r = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e.getPlayer());
            PlayerModel<AbstractClientPlayer> m = r.getModel();
            m.attackTime = 0;
            m.crouching = false;
            m.swimAmount = 0;
            m.setupAnim(e.getPlayer(), 0, 0, 0, 0, 0);
            ModelPart parte = e.getArm() == HumanoidArm.RIGHT ? m.rightArm : m.leftArm;
            parte.visible = true;
            parte.xRot = 0;
            parte.render(e.getPoseStack(), e.getMultiBufferSource().getBuffer(RenderType.entitySolid(tex)),
                    e.getPackedLight(), OverlayTexture.NO_OVERLAY);
            e.setCanceled(true);
        }

        @SubscribeEvent public static void sair(ClientPlayerNetworkEvent.LoggingOut e) {
            DADOS.clear();
            TEXTURAS.clear();
            abrirTela = false;
        }
    }
}
