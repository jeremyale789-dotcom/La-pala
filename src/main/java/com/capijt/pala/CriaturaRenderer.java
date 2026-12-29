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

/** Modelos propios hechos de cajas: {x0,y0,z0,x1,y1,z1,animación}. */
public class CriaturaRenderer extends EntityRenderer<Criatura> {
    private static final String[] NOMBRES = {"topo", "larva", "escarabajo", "minero", "lampara", "golem"};
    private static final float[][][] MODELOS = {
        { // topo
            {-.35F,.15F,-.4F,.35F,.65F,.3F,0}, {-.22F,.2F,.3F,.22F,.5F,.6F,0},
            {-.55F,0,.05F,-.3F,.2F,.45F,1}, {.3F,0,.05F,.55F,.2F,.45F,2},
            {-.35F,0,-.4F,-.15F,.2F,-.15F,2}, {.15F,0,-.4F,.35F,.2F,-.15F,1}},
        { // larva
            {-.3F,0,.1F,.3F,.45F,.5F,0}, {-.36F,0,-.3F,.36F,.55F,.08F,1}, {-.28F,0,-.65F,.28F,.4F,-.32F,2},
            {-.16F,0,-.9F,.16F,.25F,-.67F,1}, {-.25F,.4F,.35F,-.15F,.65F,.45F,0}, {.15F,.4F,.35F,.25F,.65F,.45F,0}},
        { // escarabajo
            {-.55F,.25F,-.55F,.55F,.75F,.3F,0}, {-.3F,.25F,.3F,.3F,.55F,.65F,0}, {-.07F,.5F,.6F,.07F,.95F,.75F,0},
            {-.8F,0,.15F,-.5F,.35F,.3F,1}, {.5F,0,.15F,.8F,.35F,.3F,2}, {-.8F,0,-.2F,-.5F,.35F,-.05F,2},
            {.5F,0,-.2F,.8F,.35F,-.05F,1}, {-.8F,0,-.55F,-.5F,.35F,-.4F,1}, {.5F,0,-.55F,.8F,.35F,-.4F,2}},
        { // minero
            {-.25F,.7F,-.14F,.25F,1.35F,.14F,0}, {-.24F,1.4F,-.24F,.24F,1.85F,.24F,0}, {-.3F,1.82F,-.3F,.3F,1.98F,.3F,0},
            {-.23F,0,-.1F,-.05F,.7F,.1F,1}, {.05F,0,-.1F,.23F,.7F,.1F,2}, {-.45F,.7F,-.1F,-.27F,1.35F,.1F,2},
            {.27F,.7F,-.1F,.45F,1.35F,.1F,1}, {.3F,.65F,.1F,.42F,.77F,.9F,1}, {.12F,.62F,.8F,.6F,.8F,.95F,1}},
        { // lámpara
            {-.3F,.25F,-.3F,.3F,.85F,.3F,0}, {-.38F,.85F,-.38F,.38F,1F,.38F,0}, {-.38F,.12F,-.38F,.38F,.25F,.38F,0},
            {-.06F,1F,-.06F,.06F,1.3F,.06F,0}, {-.65F,.3F,-.08F,-.5F,.75F,.08F,1}, {.5F,.3F,-.08F,.65F,.75F,.08F,2}},
        { // gólem
            {-.7F,1F,-.4F,.7F,2F,.4F,0}, {-.35F,2F,-.3F,.35F,2.6F,.35F,0}, {-.55F,2F,-.45F,-.35F,2.35F,-.15F,0},
            {-.55F,0,-.25F,-.1F,1F,.25F,1}, {.1F,0,-.25F,.55F,1F,.25F,2},
            {-1.15F,.45F,-.3F,-.72F,1.95F,.3F,2}, {.72F,.45F,-.3F,1.15F,1.95F,.3F,1}}};

    public CriaturaRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0.5F; }

    @Override
    public void render(Criatura e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int luz) {
        if (e.isInvisible()) return;
        int t = e.tipo();
        float edad = e.tickCount + partial;
        float paso = Mth.sin(e.walkAnimation.position(partial) * 0.9F) * Math.min(1, e.walkAnimation.speed(partial)) * 35;
        VertexConsumer v = buf.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(e)));
        int color = e.hurtTime > 0 ? 0xFF6060 : 0xFFFFFF;
        pose.pushPose();
        if (t == 4) pose.translate(0, 0.4 + Mth.sin(edad * 0.1F) * 0.25, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot)));
        for (float[] c : MODELOS[t]) {
            pose.pushPose();
            if (c[6] != 0) { // gira desde la parte superior de la pieza
                float ang = (c[6] == 1 ? paso : -paso) + Mth.sin(edad * 0.12F + c[6] * 3) * 6;
                pose.translate(0, c[4], (c[2] + c[5]) / 2);
                pose.mulPose(Axis.XP.rotationDegrees(ang));
                pose.translate(0, -c[4], -(c[2] + c[5]) / 2);
            }
            Cubo.caja(pose, v, c[0], c[1], c[2], c[3], c[4], c[5], luz, color);
            pose.popPose();
        }
        pose.popPose();
        super.render(e, yaw, partial, pose, buf, luz);
    }

    @Override public ResourceLocation getTextureLocation(Criatura e) { return Cubo.textura(NOMBRES[e.tipo()]); }
}
