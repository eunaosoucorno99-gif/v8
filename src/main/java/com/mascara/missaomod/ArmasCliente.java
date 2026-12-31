package com.mascara.missaomod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Desenha as armas e o HUD. Nada aqui depende de entidades, então elas não somem. */
public class ArmasCliente {
    static final Map<UUID, Rede.ArmasEstado> ESTADOS = new HashMap<>();
    private static final long[] FIM = new long[Armas.TOTAL];
    private static long escondeAte, dicaAte;
    private static String textoDica = "";

    static long agora() { var m = Minecraft.getInstance().level; return m == null ? 0 : m.getGameTime(); }

    static void estado(Rede.ArmasEstado e) { ESTADOS.put(e.id(), e); }
    static void recarga(int tipo, int ticks) { if (tipo >= 0 && tipo < Armas.TOTAL) FIM[tipo] = agora() + ticks; }
    static void dica(String t) { textoDica = t; dicaAte = agora() + 50; }
    static void disparou() { escondeAte = agora() + 16; }

    static Rede.ArmasEstado meu() {
        var p = Minecraft.getInstance().player;
        return p == null ? null : ESTADOS.get(p.getUUID());
    }
    static boolean selecionada() { var e = meu(); return e != null && e.selecionada() >= 0; }

    private static void desenhar(PoseStack pose, MultiBufferSource buf, int tipo, int id) {
        Minecraft mc = Minecraft.getInstance();
        mc.getItemRenderer().renderStatic(new ItemStack(Armas.item(tipo)), ItemDisplayContext.NONE,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buf, mc.level, id);
    }

    /** Armas em leque nas costas, presas ao modelo do jogador. */
    static class Costas extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Costas(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> pai) { super(pai); }

        @Override public void render(PoseStack pose, MultiBufferSource buf, int luz, AbstractClientPlayer p,
                float a, float b, float c, float d, float e, float f) {
            Rede.ArmasEstado s = ESTADOS.get(p.getUUID());
            if (s == null || !s.ativas() || p.isInvisible()) return;
            List<Integer> tipos = new ArrayList<>();
            for (int t = 0; t < Armas.TOTAL; t++)
                if ((s.possui() & 1 << t) != 0 && t != s.selecionada()) tipos.add(t);
            if (tipos.isEmpty()) return;
            int quantas = Math.max(4, tipos.size());
            for (int i = 0; i < quantas; i++) {
                double desvio = i - (quantas - 1) / 2.0;
                pose.pushPose();
                getParentModel().body.translateAndRotate(pose);
                pose.translate(desvio * 0.42, Math.abs(desvio) * 0.07 - 0.15, 0.45 + i * 0.012);
                pose.mulPose(Axis.ZP.rotationDegrees(180));
                pose.mulPose(Axis.ZP.rotationDegrees(45 + (float) desvio * 20));
                pose.scale(1.7f, 1.7f, 1.7f);
                desenhar(pose, buf, tipos.get(i % tipos.size()), p.getId() + i);
                pose.popPose();
            }
        }
    }

    private static void icone(GuiGraphics g, int tipo, int x, int y) {
        g.renderItem(new ItemStack(Armas.item(tipo)), x - 8, y - 8);
    }

    private static void hud(GuiGraphics g, int largura, int altura) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (dicaAte > agora()) {
            int w = mc.font.width(textoDica);
            g.fill(largura - w - 14, 6, largura - 4, 22, 0xC0140A00);
            g.drawString(mc.font, textoDica, largura - w - 9, 10, 0xFFFFD43B);
        }
        Rede.ArmasEstado s = meu();
        if (s == null) return;
        int x = largura - 18;
        for (int t = 0; t < Armas.TOTAL; t++) {
            if ((s.possui() & 1 << t) == 0) continue;
            int y = altura - 20;
            long resta = Math.max(0, FIM[t] - agora());
            if (resta > Armas.RECARGA) resta = 0;
            g.fill(x - 10, y - 10, x + 10, y + 10, s.selecionada() == t ? 0xC0604800 : 0x90000000);
            icone(g, t, x, y);
            // anel: enche enquanto a habilidade recarrega
            float pronto = 1f - resta / (float) Armas.RECARGA;
            for (int i = 0; i < 40; i++) {
                double a = i / 40.0 * Math.PI * 2 - Math.PI / 2;
                int px = x + (int) Math.round(Math.cos(a) * 13), py = y + (int) Math.round(Math.sin(a) * 13);
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(px - 1, py - 1, px + 1, py + 1, i < pronto * 40 ? 0xFFFFD43B : 0xFF444444);
                g.pose().popPose();
            }
            if (resta > 0) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.drawCenteredString(mc.font, String.valueOf((resta + 19) / 20), x, y - 4, 0xFFFFFFFF);
                g.pose().popPose();
            }
            x -= 30;
        }
    }

    @Mod.EventBusSubscriber(modid = MissaoMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Registro {
        @SubscribeEvent public static void camadas(EntityRenderersEvent.AddLayers e) {
            for (String nome : e.getSkins()) {
                PlayerRenderer r = e.getSkin(nome);
                if (r != null) r.addLayer(new Costas(r));
            }
        }
        @SubscribeEvent public static void overlay(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("armas", (gui, g, parcial, w, h) -> hud(g, w, h));
        }
    }

    @Mod.EventBusSubscriber(modid = MissaoMod.ID, value = Dist.CLIENT)
    public static class Eventos {
        // arma escolhida flutuando à frente
        @SubscribeEvent public static void mundo(RenderLevelStageEvent e) {
            if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            float t = e.getPartialTick();
            Vec3 camera = e.getCamera().getPosition();
            var buf = mc.renderBuffers().bufferSource();
            for (AbstractClientPlayer p : mc.level.players()) {
                Rede.ArmasEstado s = ESTADOS.get(p.getUUID());
                if (s == null || s.selecionada() < 0) continue;
                boolean eu = p == mc.player;
                if (eu && escondeAte > agora()) continue;
                boolean mira = eu && mc.screen == null && mc.options.keyUse.isDown();
                float yaw = p.getViewYRot(t), pitch = mira ? p.getViewXRot(t) : 0;
                Vec3 olhar = Vec3.directionFromRotation(pitch, yaw);
                Vec3 direita = Vec3.directionFromRotation(0, yaw + 90);
                Vec3 pos = p.getEyePosition(t).add(olhar.scale(2.6)).add(direita.scale(mira ? 0.9 : 1.4))
                        .add(0, mira ? -0.5 : -0.7, 0);
                PoseStack pose = e.getPoseStack();
                pose.pushPose();
                pose.translate(pos.x - camera.x, pos.y - camera.y, pos.z - camera.z);
                pose.mulPose(Axis.YP.rotationDegrees(-yaw));
                pose.mulPose(Axis.XP.rotationDegrees(pitch + 90));
                pose.mulPose(Axis.ZP.rotationDegrees(45));
                pose.scale(1.5f, 1.5f, 1.5f);
                desenhar(pose, buf, s.selecionada(), p.getId());
                pose.popPose();
            }
            buf.endBatch();
        }

        @SubscribeEvent public static void sair(ClientPlayerNetworkEvent.LoggingOut e) {
            ESTADOS.clear();
            Arrays.fill(FIM, 0);
            escondeAte = 0;
            dicaAte = 0;
        }
    }
}
