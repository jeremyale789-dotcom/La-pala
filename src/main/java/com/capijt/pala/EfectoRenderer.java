package com.capijt.pala;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class EfectoRenderer extends EntityRenderer<Efecto> {
    private static final ResourceLocation AVISO = Cubo.textura("aviso"), ONDA = Cubo.textura("onda"),
            PUA = Cubo.textura("pua"), LUZ = Cubo.textura("luz");

    public EfectoRenderer(EntityRendererProvider.Context c) { super(c); }

    @Override
    public boolean shouldRender(Efecto e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) { return true; }

    @Override
    public void render(Efecto e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int luz) {
        float t = e.tickCount + partial, r = e.radio();
        int color = e.color(), brillo = 0xF000F0;
        VertexConsumer v = buf.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(e)));
        pose.pushPose();
        switch (e.tipo()) {
            case 0 -> { // disco de aviso que gira y late
                float s = r * (1 + Mth.sin(t * 0.5F) * 0.05F);
                pose.mulPose(Axis.YP.rotationDegrees(t * 4));
                Cubo.caja(pose, v, -s, 0.04F, -s, s, 0.05F, s, brillo, color);
            }
            case 1 -> { // onda de bloques
                float actual = Math.min(r, t * 0.75F);
                int n = (int) Mth.clamp(actual * 3, 8, 48);
                for (int i = 0; i < n; i++) {
                    pose.pushPose();
                    pose.mulPose(Axis.YP.rotationDegrees(i * 360F / n));
                    Cubo.caja(pose, v, actual - 0.35F, 0, -0.35F, actual + 0.35F, 0.55F + Mth.sin(t + i) * 0.2F, 0.35F, luz, color);
                    pose.popPose();
                }
            }
            case 2 -> { // púas que brotan
                float alto = Mth.sin(Math.min(1, t / 14F) * Mth.PI) * 2.2F;
                for (int i = 0; i < 9; i++) {
                    float a = i * 2.4F, d = r * Mth.sqrt(i / 9F);
                    float x = Mth.cos(a) * d, z = Mth.sin(a) * d;
                    Cubo.caja(pose, v, x - 0.25F, 0, z - 0.25F, x + 0.25F, alto * 0.6F, z + 0.25F, luz, color);
                    Cubo.caja(pose, v, x - 0.1F, alto * 0.6F, z - 0.1F, x + 0.1F, alto, z + 0.1F, luz, color);
                }
            }
            default -> { // pilar de luz
                float ancho = r * Math.max(0.1F, 1 - t / 25F);
                pose.mulPose(Axis.YP.rotationDegrees(t * 12));
                Cubo.caja(pose, v, -ancho, 0, -ancho, ancho, 12, ancho, brillo, color);
            }
        }
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(Efecto e) {
        return switch (e.tipo()) { case 0 -> AVISO; case 1 -> ONDA; case 2 -> PUA; default -> LUZ; };
    }
}
