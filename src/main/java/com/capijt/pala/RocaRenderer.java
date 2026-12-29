package com.capijt.pala;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RocaRenderer extends EntityRenderer<Roca> {
    private static final ResourceLocation TEX = Cubo.textura("roca");
    public RocaRenderer(EntityRendererProvider.Context c) { super(c); }

    @Override
    public void render(Roca e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int luz) {
        pose.pushPose();
        pose.translate(0, 0.6, 0);
        pose.mulPose(Axis.XP.rotationDegrees((e.tickCount + partial) * 18));
        pose.mulPose(Axis.YP.rotationDegrees(e.getId() * 37));
        Cubo.caja(pose, buf.getBuffer(RenderType.entityCutoutNoCull(TEX)), -0.6F, -0.5F, -0.55F, 0.6F, 0.5F, 0.55F, luz, 0xFFFFFF);
        pose.popPose();
    }

    @Override public ResourceLocation getTextureLocation(Roca e) { return TEX; }
}
