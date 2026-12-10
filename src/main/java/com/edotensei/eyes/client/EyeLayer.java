package com.edotensei.eyes.client;

import com.edotensei.eyes.ClientEyeCache;
import com.edotensei.eyes.Eye;
import com.edotensei.eyes.EyeType;
import com.edotensei.eyes.MangekyouBridge;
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

    // Texturas do addon Mangekyou: recortes so dos olhos (154x95 da textura 1500x1500 do Narutoto), mesma geometria dele
    private static final float STRIP_HALF = 2.1F;
    private static final float STRIP_U0 = 673F / 1500F, STRIP_U1 = 827F / 1500F, STRIP_V0 = 725F / 1500F, STRIP_V1 = 820F / 1500F;
    /** Quem tem textura de Mangekyou / Mangekyou Eterno no addon (o Rinne so tem a comum). */
    private static final java.util.Set<String> STRIP_OWNERS = java.util.Set.of("itachi", "shisui", "madara", "sasuke", "obito");
    /** Quem tem versao "cega" (Izanagi/Izanami). */
    private static final java.util.Set<String> BLIND_OWNERS = java.util.Set.of("itachi", "shisui", "madara");

    /** Textura de um olho e se ela e um recorte (Mangekyou) ou o rosto inteiro (Narutoto). */
    private static final class Tex {
        final ResourceLocation location;
        final boolean strip;

        Tex(ResourceLocation location, boolean strip) {
            this.location = location;
            this.strip = strip;
        }
    }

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

        // Addon Mangekyou (opcional): implante ativo e cegueira, para desenhar o Mangekyou de cada personagem
        String implant = MangekyouBridge.clientImplantId(player.getUUID());
        int blindMask = implant == null ? 0 : MangekyouBridge.clientBlind(player.getUUID());
        String blindOwner = blindMask == 0 ? null : MangekyouBridge.clientBlindOwnerId(player.getUUID());

        Tex leftTex = textureFor(eyes.left, byakuganActive, form, implant, (blindMask & 1) != 0, blindOwner);
        Tex rightTex = textureFor(eyes.right, byakuganActive, form, implant, (blindMask & 2) != 0, blindOwner);
        if (leftTex == null && rightTex == null) return;

        poseStack.pushPose();
        getParentModel().head.translateAndRotate(poseStack);
        poseStack.translate(0.0D, 0.0D, -0.27D);
        poseStack.translate(0.0D, yOffset, 0.0D);
        // No espaco do modelo, +X e o lado ESQUERDO do personagem: metade direita da textura = olho esquerdo
        if (rightTex != null) drawEye(poseStack, buffer, packedLight, rightTex, false);
        if (leftTex != null) drawEye(poseStack, buffer, packedLight, leftTex, true);
        poseStack.popPose();
    }

    private void drawEye(PoseStack poseStack, MultiBufferSource buffer, int packedLight, Tex tex, boolean leftEye) {
        if (tex.strip) drawStripHalf(poseStack, buffer, packedLight, tex.location, leftEye);
        else drawHalf(poseStack, buffer, packedLight, tex.location, leftEye);
    }

    /** Textura de um olho Mangekyou/Eterno do addon Mangekyou, ou null se nao houver. */
    @Nullable
    private static Tex mangekyouTexture(String id, boolean eternal, boolean blind, @Nullable String blindOwner) {
        if (id == null || !STRIP_OWNERS.contains(id)) return null;
        String who = id;
        if (blind) {
            String owner = blindOwner != null && BLIND_OWNERS.contains(blindOwner) ? blindOwner : id;
            if (BLIND_OWNERS.contains(owner)) who = owner + "_blind";
        }
        String base = eternal ? "textures/entity/mangekyou_eternal_" : "textures/entity/mangekyou_eyes_";
        return new Tex(new ResourceLocation(MangekyouBridge.MOD_ID, base + who + ".png"), true);
    }

    /** Textura a desenhar para um olho, ou null para manter o olho original da skin. */
    @Nullable
    private static Tex textureFor(Eye eye, boolean byakuganActive, int form, @Nullable String implant, boolean blind, @Nullable String blindOwner) {
        switch (eye.type) {
            case REMOVED:
                return new Tex(SOCKET, false);
            case BYAKUGAN:
                return byakuganActive ? new Tex(BYAKUGAN, false) : null;
            case SHARINGAN:
            case MANGEKYO:
            case ETERNAL:
            case RINNEGAN: {
                if (form < 1 || form > 4) return null;
                int level = Math.min(eye.type.level, form);
                if (level >= 4) return new Tex(RINNEGAN, false);
                if (level >= 3) {
                    // Eterno: com o addon Mangekyou, a textura Eterna do DONO do olho (ou do implante ativo)
                    Tex mk = null;
                    String eternalOwner = eye.owner.toLowerCase();
                    if (MangekyouBridge.isLoaded() && STRIP_OWNERS.contains(eternalOwner)) {
                        mk = mangekyouTexture(eternalOwner, true, blind, blindOwner);
                    }
                    if (mk == null) mk = mangekyouTexture(implant, true, blind, blindOwner);
                    return mk != null ? mk : new Tex(ETERNAL, false);
                }
                if (level == 2) {
                    String owner = eye.owner.toLowerCase();
                    // olho extraido de Itachi / Shisui / Madara: textura do Mangekyou dele (por olho)
                    if (MangekyouBridge.isLoaded() && ("itachi".equals(owner) || "shisui".equals(owner) || "madara".equals(owner))) {
                        Tex mk = mangekyouTexture(owner, false, blind, blindOwner);
                        if (mk != null) return mk;
                    }
                    // Implante do addon Mangekyou ativo (sorteio, item ou olho de Sasuke): desenha o implante, como o addon fazia
                    if ("rinne".equals(implant)) {
                        return new Tex(new ResourceLocation(MangekyouBridge.MOD_ID, "textures/entity/mangekyou_eyes_rinne.png"), true);
                    }
                    Tex active = mangekyouTexture(implant, false, blind, blindOwner);
                    if (active != null) return active;
                    if ("obito".equals(owner)) return new Tex(MANGEKYO_OBITO, false);
                    if ("sasuke".equals(owner)) return new Tex(MANGEKYO_SASUKE, false);
                }
                return new Tex(SHARINGAN, false);
            }
            default:
                return null;
        }
    }

    /** Metade de um recorte do Mangekyou (mesma geometria da camada do addon, so que por olho). */
    private void drawStripHalf(PoseStack poseStack, MultiBufferSource buffer, int packedLight, ResourceLocation texture, boolean leftEye) {
        float xl = -STRIP_HALF + STRIP_U0 * 2 * STRIP_HALF;
        float xr = -STRIP_HALF + STRIP_U1 * 2 * STRIP_HALF;
        float xm = (xl + xr) / 2F;
        float yt = -STRIP_HALF + STRIP_V0 * 2 * STRIP_HALF;
        float yb = -STRIP_HALF + STRIP_V1 * 2 * STRIP_HALF;
        float x0 = leftEye ? xm : xl;
        float x1 = leftEye ? xr : xm;
        float u0 = leftEye ? 0.5F : 0.0F;
        float u1 = leftEye ? 1.0F : 0.5F;
        float z = -0.0005F; // um pouco na frente do quadro
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        PoseStack.Pose last = poseStack.last();
        Matrix4f pose = last.pose();
        Matrix3f normal = last.normal();
        int overlay = OverlayTexture.NO_OVERLAY;
        vc.vertex(pose, x0, yb, z).color(255, 255, 255, 255).uv(u0, 1.0F).overlayCoords(overlay).uv2(packedLight).normal(normal, 0.0F, 0.0F, -1.0F).endVertex();
        vc.vertex(pose, x1, yb, z).color(255, 255, 255, 255).uv(u1, 1.0F).overlayCoords(overlay).uv2(packedLight).normal(normal, 0.0F, 0.0F, -1.0F).endVertex();
        vc.vertex(pose, x1, yt, z).color(255, 255, 255, 255).uv(u1, 0.0F).overlayCoords(overlay).uv2(packedLight).normal(normal, 0.0F, 0.0F, -1.0F).endVertex();
        vc.vertex(pose, x0, yt, z).color(255, 255, 255, 255).uv(u0, 0.0F).overlayCoords(overlay).uv2(packedLight).normal(normal, 0.0F, 0.0F, -1.0F).endVertex();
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
