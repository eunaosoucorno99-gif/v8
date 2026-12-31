package com.mascara.missaomod;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public class Cliente {
    static final KeyMapping VER = tecla("ver", GLFW.GLFW_KEY_J);
    static final KeyMapping ACEITAR = tecla("aceitar", GLFW.GLFW_KEY_K);
    static final KeyMapping ESPADAS = tecla("espadas", GLFW.GLFW_KEY_R);
    static final KeyMapping CONTROLE = tecla("seletor", GLFW.GLFW_KEY_V);

    static final KeyMapping PAINEL = tecla("painel", GLFW.GLFW_KEY_O);
    static final KeyMapping HABILIDADE = tecla("habilidade", GLFW.GLFW_KEY_Z);

    static final KeyMapping APARENCIA = tecla("aparencia", GLFW.GLFW_KEY_U);

    static final KeyMapping RACIAL = tecla("racial", GLFW.GLFW_KEY_B);

    static KeyMapping tecla(String nome, int codigo) {
        return new KeyMapping("key.missaomod." + nome, InputConstants.Type.KEYSYM, codigo, "key.categories.missaomod");
    }

    @Mod.EventBusSubscriber(modid = MissaoMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Registro {
        @SubscribeEvent public static void teclas(RegisterKeyMappingsEvent e) {
            e.register(VER); e.register(ACEITAR); e.register(ESPADAS); e.register(CONTROLE); e.register(PAINEL); e.register(HABILIDADE); e.register(APARENCIA); e.register(RACIAL);
        }
        @SubscribeEvent public static void renderizadores(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(MissaoMod.GUARDIAO.get(), c -> new RenderChefao(c, "guardiao"));
            e.registerEntityRenderer(MissaoMod.CEIFADOR.get(), c -> new RenderChefao(c, "ceifador"));
            e.registerEntityRenderer(MissaoMod.GLACIAL.get(), c -> new RenderChefao(c, "glacial"));
            e.registerEntityRenderer(MissaoMod.INFERNAL.get(), c -> new RenderChefao(c, "infernal"));
            e.registerEntityRenderer(MissaoMod.NPC.get(), RenderNpc::new);
            e.registerEntityRenderer(MissaoMod.REI_GOBLIN.get(), c -> new RenderChefao(c, "rei_goblin"));
            e.registerEntityRenderer(MissaoMod.NECROMANTE.get(), c -> new RenderChefao(c, "necromante"));
            e.registerEntityRenderer(MissaoMod.COLOSSO.get(), c -> new RenderChefao(c, "colosso"));
            e.registerEntityRenderer(MissaoMod.GOBLIN.get(), c -> new RenderMonstro(c, "goblin", 0.6f));
            e.registerEntityRenderer(MissaoMod.ORC.get(), c -> new RenderMonstro(c, "orc", 1.25f));
            e.registerEntityRenderer(MissaoMod.OGRO.get(), c -> new RenderMonstro(c, "ogro", 1.65f));
            e.registerEntityRenderer(MissaoMod.PORTAL.get(), NoopRenderer::new);
            e.registerEntityRenderer(MissaoMod.VOADORA.get(), RenderEspada::new);
        }
    }

    @Mod.EventBusSubscriber(modid = MissaoMod.ID, value = Dist.CLIENT)
    public static class Entrada {
        @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            while (VER.consumeClick()) enviar(Rede.VER);
            while (ACEITAR.consumeClick()) enviar(Rede.ACEITAR);
            while (ESPADAS.consumeClick()) enviar(Rede.ALTERNAR);
            while (HABILIDADE.consumeClick()) enviar(Rede.HABILIDADE);
            while (CONTROLE.consumeClick()) mc.setScreen(new TelaEspadas());
            while (PAINEL.consumeClick()) { enviar(Rede.PEDIR); mc.setScreen(new TelaSistema()); }
            while (RACIAL.consumeClick()) enviar(Rede.RACA_HAB);
            if (TelaClasse.abrir && mc.screen == null && !Visual.abrirTela) { TelaClasse.abrir = false; mc.setScreen(new TelaClasse()); }
            while (APARENCIA.consumeClick()) mc.setScreen(new TelaAparencia());
            if (Visual.abrirTela && mc.screen == null) { Visual.abrirTela = false; mc.setScreen(new TelaAparencia()); }
        }
        // com a arma escolhida: botão direito mira, ataque dispara
        @SubscribeEvent public static void clique(InputEvent.InteractionKeyMappingTriggered e) {
            if (!ArmasCliente.selecionada()) return;
            boolean usando = Minecraft.getInstance().options.keyUse.isDown();
            if (e.isUseItem() || (e.isAttack() && usando)) {
                if (e.isAttack()) { enviar(Rede.DISPARAR); ArmasCliente.disparou(); }
                e.setSwingHand(false);
                e.setCanceled(true);
            }
        }
        static void enviar(int tipo) { Rede.CANAL.sendToServer(new Rede.Acao(tipo)); }
    }

    static class RenderChefao extends ZombieRenderer {
        private final ResourceLocation textura;
        RenderChefao(EntityRendererProvider.Context c, String nome) {
            super(c);
            textura = new ResourceLocation(MissaoMod.ID, "textures/entity/" + nome + ".png");
            addLayer(new Adornos(this, nome));
        }
        @Override public ResourceLocation getTextureLocation(Zombie z) { return textura; }
        @Override protected void scale(Zombie z, PoseStack pose, float t) { pose.scale(2f, 2f, 2f); }
    }

    static class RenderMonstro extends ZombieRenderer {
        private final ResourceLocation textura;
        private final float tamanho;
        RenderMonstro(EntityRendererProvider.Context c, String nome, float tamanho) {
            super(c);
            this.tamanho = tamanho;
            textura = new ResourceLocation(MissaoMod.ID, "textures/entity/" + nome + ".png");
        }
        @Override public ResourceLocation getTextureLocation(Zombie z) { return textura; }
        @Override protected void scale(Zombie z, PoseStack pose, float t) { pose.scale(tamanho, tamanho, tamanho); }
    }

    static class RenderNpc extends HumanoidMobRenderer<NpcGuilda, HumanoidModel<NpcGuilda>> {
        RenderNpc(EntityRendererProvider.Context c) {
            super(c, new HumanoidModel<>(c.bakeLayer(ModelLayers.PLAYER)), 0.5f);
        }
        @Override public ResourceLocation getTextureLocation(NpcGuilda n) {
            return new ResourceLocation(MissaoMod.ID, "textures/entity/guilda_" + n.guilda() + (n.chefe() ? "_chefe" : "") + ".png");
        }
    }

    static class RenderEspada extends EntityRenderer<EspadaVoadora> {
        RenderEspada(EntityRendererProvider.Context c) { super(c); }

        @Override public void render(EspadaVoadora e, float yaw, float t, PoseStack pose, MultiBufferSource buf, int luz) {
            pose.pushPose();
            pose.translate(0, 0.5, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
            pose.mulPose(Axis.XP.rotationDegrees(e.getXRot() + 90));
            pose.mulPose(Axis.ZP.rotationDegrees(45));
            pose.scale(1.8f, 1.8f, 1.8f);
            Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(Armas.item(e.tipo())), ItemDisplayContext.NONE,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buf, e.level(), e.getId());
            pose.popPose();
        }

        @Override public ResourceLocation getTextureLocation(EspadaVoadora e) { return TextureAtlas.LOCATION_BLOCKS; }
    }
}
