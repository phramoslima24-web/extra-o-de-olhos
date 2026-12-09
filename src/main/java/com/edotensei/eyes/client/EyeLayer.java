package com.edotensei.eyes.client;

import com.edotensei.eyes.ClientEyeCache;
import com.edotensei.eyes.Eye;
import com.edotensei.eyes.EyeType;
import com.edotensei.eyes.NarutoBridge;
import com.edotensei.eyes.PlayerEyes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Camada de render dos olhos, INDEPENDENTE para cada lado. Usa a mesma geometria e as mesmas texturas
 * do Narutoto, mas desenha cada metade do rosto (metade esquerda/direita da textura) separadamente.
 * Substitui as camadas Byakugan/Sharingan/Mangekyo/Eterno do Narutoto (ver EyeClientEvents).
 */
public class EyeLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation BYAKUGAN = new ResourceLocation("narutoto", "textures/entities/byakugan2.png");
    private static final ResourceLocation SHARINGAN = new ResourceLocation("narutoto", "textures/entities/two_sharingan.png");
    private static final ResourceLocation MANGEKYO_SASUKE = new ResourceLocation("narutoto", "textures/entities/mangekyou_sasuke.png");
    private static final ResourceLocation MANGEKYO_OBITO = new ResourceLocation("narutoto", "textures/entities/mangekyou_obito.png");
    private static final ResourceLocation ETERNAL = new ResourceLocation("narutoto", "textures/entities/eternal_sasuke.png");
    private static final ResourceLocation RINNEGAN = new ResourceLocation("narutoto", "textures/entities/rinnegan2.png");
    private static final ResourceLocation SOCKET = new ResourceLocation("edotensei", "textures/entity/eye_socket.png");

    public EyeLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player == null || player.isInvisible()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && player.isInvisibleTo(mc.player)) return;
        PlayerEyes eyes = ClientEyeCache.get(player.getUUID());
        if (eyes == null) return;

        Object vars = NarutoBridge.vars(player);
        boolean byakuganActive = NarutoBridge.getDouble(vars, "if_byakugan", 0.0D) == 1.0D;
        int form = (int) NarutoBridge.getDouble(vars, "if_sharigan", 0.0D);
        double pos = NarutoBridge.getDouble(vars, "sharingan_position", 1.0D);
        float yOffset = pos == 0.0D ? -0.3F : pos == 2.0D ? -0.2F : -0.25F;

        ResourceLocation leftTex = textureFor(eyes.left, byakuganActive, form);
        ResourceLocation rightTex = textureFor(eyes.right, byakuganActive, form);
        if (leftTex == null && rightTex == null) return;

        poseStack.pushPose();
        getParentModel().head.translateAndRotate(poseStack);
        poseStack.translate(0.0D, 0.0D, -0.27D);
        poseStack.translate(0.0D, yOffset, 0.0D);
        // No espaco do modelo, +X e o lado ESQUERDO do personagem: metade direita da textura = olho esquerdo
        if (rightTex != null) drawHalf(poseStack, buffer, packedLight, rightTex, false);
        if (leftTex != null) drawHalf(poseStack, buffer, packedLight, leftTex, true);
        poseStack.popPose();
    }

    /** Textura a desenhar para um olho, ou null para manter o olho original da skin. */
    @Nullable
    private static ResourceLocation textureFor(Eye eye, boolean byakuganActive, int form) {
        switch (eye.type) {
            case REMOVED:
                return SOCKET;
            case BYAKUGAN:
                return byakuganActive ? BYAKUGAN : null;
            case SHARINGAN:
            case MANGEKYO:
            case ETERNAL:
            case RINNEGAN: {
                if (form < 1 || form > 4) return null;
                int level = Math.min(eye.type.level, form);
                if (level >= 4) return RINNEGAN;
                if (level >= 3) return ETERNAL;
                if (level == 2) {
                    String owner = eye.owner.toLowerCase();
                    if ("obito".equals(owner)) return MANGEKYO_OBITO;
                    if ("sasuke".equals(owner)) return MANGEKYO_SASUKE;
                }
                return SHARINGAN;
            }
            default:
                return null;
        }
    }

    private void drawHalf(PoseStack poseStack, MultiBufferSource buffer, int packedLight, ResourceLocation texture, boolean leftEye) {
        float halfW = 2.1F;
        float halfH = 2.1F;
        float x0 = leftEye ? 0.0F : -halfW;
        float x1 = leftEye ? halfW : 0.0F;
        float u0 = leftEye ? 0.5F : 0.0F;
        float u1 = leftEye ? 1.0F : 0.5F;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        PoseStack.Pose last = poseStack.last();
        Matrix4f pose = last.pose();
        Matrix3f normal = last.normal();
        int overlay = OverlayTexture.NO_OVERLAY;
        vc.vertex(pose, x0, halfH, 0.0F).color(255, 255, 255, 255).uv(u0, 1.0F).overlayCoords(overlay).uv2(packedLight).normal(normal, 0.0F, 0.0F, -1.0F).endVertex();
        vc.vertex(pose, x1, halfH, 0.0F).color(255, 255, 255, 255).uv(u1, 1.0F).overlayCoords(overlay).uv2(packedLight).normal(normal, 0.0F, 0.0F, -1.0F).endVertex();
        vc.vertex(pose, x1, -halfH, 0.0F).color(255, 255, 255, 255).uv(u1, 0.0F).overlayCoords(overlay).uv2(packedLight).normal(normal, 0.0F, 0.0F, -1.0F).endVertex();
        vc.vertex(pose, x0, -halfH, 0.0F).color(255, 255, 255, 255).uv(u0, 0.0F).overlayCoords(overlay).uv2(packedLight).normal(normal, 0.0F, 0.0F, -1.0F).endVertex();
    }
}
