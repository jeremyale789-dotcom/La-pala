package com.capijt.pala;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Vector3f;

/** Dibuja una pala de netherite gigante y la anima según la habilidad. */
public class PalaRenderer extends EntityRenderer<PalaBoss> {
    private static final ResourceLocation METAL = Cubo.textura("metal"), MADERA = Cubo.textura("madera"),
            OJO = Cubo.textura("ojo"), ROCA = Cubo.textura("roca");
    // Hoja de la pala: {medio ancho, desde, hasta}
    private static final float[][] HOJA = {{1.3F, -0.9F, 0.4F}, {1.15F, -1.6F, -0.9F}, {0.85F, -2.1F, -1.6F}, {0.45F, -2.5F, -2.1F}};

    public PalaRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 1.8F;
    }

    private void modelo(PalaBoss e, PoseStack pose, MultiBufferSource buf, int luz) {
        VertexConsumer v = buf.getBuffer(RenderType.entityCutoutNoCull(MADERA));
        Cubo.caja(pose, v, -0.18F, 0.9F, -0.18F, 0.18F, 3.1F, 0.18F, luz, 0xFFFFFF);
        Cubo.caja(pose, v, -0.75F, 3.1F, -0.22F, 0.75F, 3.45F, 0.22F, luz, 0xFFFFFF);
        v = buf.getBuffer(RenderType.entityCutoutNoCull(METAL));
        for (float[] h : HOJA) Cubo.caja(pose, v, -h[0], h[1], -0.22F, h[0], h[2], 0.22F, luz, 0xFFFFFF);
        Cubo.caja(pose, v, -0.4F, 0.4F, -0.3F, 0.4F, 1.1F, 0.3F, luz, 0xFFFFFF);
        for (int lado = -1; lado <= 1; lado += 2) // cuernos
            Cubo.caja(pose, v, lado * 1.3F - 0.2F, -0.1F, -0.25F, lado * 1.3F + 0.2F, 1.0F, 0.25F, luz, 0xB0A080);
        v = buf.getBuffer(RenderType.eyes(OJO));
        for (int lado = -1; lado <= 1; lado += 2)
            Cubo.caja(pose, v, lado * 0.55F - 0.3F, -0.35F, -0.27F, lado * 0.55F + 0.3F, 0.0F, 0.27F, 0xF000F0, 0xFFE040);
    }

    @Override
    public void render(PalaBoss e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        int h = e.habilidad();
        float t = e.tiempo() + partial;
        float edad = e.tickCount + partial;
        Vector3f fuera = e.lanzada();

        float alto = 2.8F + Mth.sin(edad * 0.08F) * 0.2F;
        float giro = 0, inclinacion = 0;
        if (h == PalaBoss.GOLPE) inclinacion = t < 20 ? -t * 2.5F : 90;
        if (h == PalaBoss.TERREMOTO) {
            alto += t < 80 ? t / 30F : 0;
            inclinacion = t < 80 ? -t / 2 : 0;
        }
        if (h == PalaBoss.REMOLINO && t > 20) giro = t * 45;
        if (h == PalaBoss.EXCAVAR) {
            float hundido = t < 20 ? t * 0.4F : t < 50 ? 9 : Math.max(0, 9 - (t - 50) * 1.5F);
            if (e.fase() > 1 && t > 60) hundido = t < 70 ? (t - 60) : t < 85 ? 9 : Math.max(0, 9 - (t - 85) * 1.5F);
            alto -= hundido;
        }
        if (h == PalaBoss.APARECER) alto -= Math.max(0, 6 - t * 0.15F);
        if (h == PalaBoss.CAMBIO) giro = t * 24;
        if (e.deathTime > 0) {
            inclinacion = Math.min(90, e.deathTime * 1.5F);
            alto -= e.deathTime * 0.02F;
        }
        boolean volando = fuera.lengthSquared() > 0.01F;
        float ladeo = Mth.sin(edad * 0.06F) * 6, estira = 1;
        if (h == 0 && e.walkAnimation.speed(partial) > 0.1F) { // camina a saltos
            float salto = Math.abs(Mth.sin(edad * 0.3F));
            alto += salto * 1.2F;
            inclinacion = 18;
            estira = 0.85F + salto * 0.25F;
        }
        if (h == PalaBoss.PIEDRA) { // clava la pala, saca la roca y la lanza
            inclinacion = t < 10 ? t * 9 : t < 30 ? 90 - (t - 10) * 4.5F : t < 36 ? -(t - 30) * 15 : 0;
            alto -= t < 10 ? t * 0.15F : t < 30 ? 1.5F - (t - 10) * 0.075F : 0;
        }
        if (h == PalaBoss.GOLPE) { // voltereta y mazazo
            inclinacion = t < 20 ? -t * 18 : 90;
            alto += t < 20 ? Mth.sin(t / 20 * Mth.PI) * 3 : 0;
        }
        if (h == PalaBoss.ONDA) ladeo = t < 20 ? -t * 3 : Math.min(70, -60 + (t - 20) * 25);
        if (h == PalaBoss.LLUVIA || h == PalaBoss.TOPOS) {
            alto += Math.abs(Mth.sin(t * 0.35F)) * 1.8F;
            giro = Mth.sin(t * 0.4F) * 40;
        }
        if (h == PalaBoss.GRIETAS) { // taladro
            giro = t * 30;
            alto -= Math.min(1.5F, t / 20);
        }
        if (h == PalaBoss.BUMERAN && !volando) giro = t * 36;
        if (h == PalaBoss.FOSA) { ladeo = Mth.sin(t * 0.5F) * 30; giro = t * 18; }
        if (h == PalaBoss.GOLPE && t > 20 && t < 28 || h == PalaBoss.EXCAVAR && t > 50 && t < 58) estira = 0.7F;

        pose.pushPose();
        pose.translate(fuera.x, alto + fuera.y, fuera.z);
        pose.mulPose(Axis.YP.rotationDegrees((volando ? edad * 50 : -yaw) + giro));
        pose.mulPose(Axis.XP.rotationDegrees(inclinacion));
        pose.mulPose(Axis.ZP.rotationDegrees(ladeo));
        float escala = e.fase() == 3 ? 1.25F : 1F;
        pose.scale(escala * (2 - estira), escala * estira, escala * (2 - estira));
        modelo(e, pose, buffers, light);
        pose.popPose();
        Vector3f piedra = e.roca();
        if (piedra.lengthSquared() > 0.01F) {
            pose.pushPose();
            pose.translate(piedra.x, piedra.y, piedra.z);
            pose.mulPose(Axis.XP.rotationDegrees(edad * 12));
            pose.mulPose(Axis.YP.rotationDegrees(edad * 9));
            Cubo.caja(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(ROCA)), -0.7F, -0.7F, -0.7F, 0.7F, 0.7F, 0.7F, light, 0xFFFFFF);
            pose.popPose();
        }
        // Rocas que orbitan: más en cada fase
        int rocas = e.fase() * 3 - 3;
        for (int i = 0; i < rocas; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(edad * 4 + i * 360F / rocas));
            pose.translate(3.2, 2.5 + Mth.sin(edad * 0.1F + i), 0);
            pose.mulPose(Axis.XP.rotationDegrees(edad * 7 + i * 40));
            Cubo.caja(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(ROCA)), -0.3F, -0.3F, -0.3F, 0.3F, 0.3F, 0.3F, light, 0xFFFFFF);
            pose.popPose();
        }
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    public boolean shouldRender(PalaBoss e, Frustum f, double x, double y, double z) { return true; }

    @Override
    public ResourceLocation getTextureLocation(PalaBoss e) { return InventoryMenu.BLOCK_ATLAS; }
}
