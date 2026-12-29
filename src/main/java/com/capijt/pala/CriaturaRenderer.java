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
    private static final int[] BRILLO = {0xFF3030, 0xFFB000, 0xFFF060, 0x70E0FF, 0xFFA030, 0x60FF80};
    private static final float[][][] MODELOS = {
        { // topo
            {-0.38F,0.14F,-0.45F,0.38F,0.66F,0.20F,0,0},
            {-0.32F,0.64F,-0.35F,0.32F,0.76F,0.08F,0,0},
            {-0.30F,0.16F,0.20F,0.30F,0.60F,0.55F,0,0},
            {-0.14F,0.20F,0.55F,0.14F,0.42F,0.72F,0,0},
            {-0.09F,0.28F,0.72F,0.09F,0.42F,0.82F,0,1},
            {-0.06F,0.20F,-0.70F,0.06F,0.30F,-0.45F,0,1},
            {0.14F,0.46F,0.55F,0.22F,0.54F,0.58F,0,2},
            {-0.22F,0.46F,0.55F,-0.14F,0.54F,0.58F,0,2},
            {0.20F,0.60F,0.22F,0.32F,0.72F,0.34F,0,1},
            {-0.32F,0.60F,0.22F,-0.20F,0.72F,0.34F,0,1},
            {0.34F,0.00F,0.15F,0.62F,0.20F,0.45F,1,0},
            {-0.62F,0.00F,0.15F,-0.34F,0.20F,0.45F,2,0},
            {0.38F,0.00F,0.45F,0.43F,0.07F,0.62F,1,1},
            {-0.43F,0.00F,0.45F,-0.38F,0.07F,0.62F,2,1},
            {0.48F,0.00F,0.45F,0.53F,0.07F,0.62F,1,1},
            {-0.53F,0.00F,0.45F,-0.48F,0.07F,0.62F,2,1},
            {0.20F,0.00F,-0.40F,0.42F,0.20F,-0.15F,2,0},
            {-0.42F,0.00F,-0.40F,-0.20F,0.20F,-0.15F,1,0}},
        { // larva
            {-0.30F,0.02F,0.20F,0.30F,0.46F,0.55F,0,0},
            {-0.40F,0.00F,-0.12F,0.40F,0.58F,0.20F,1,0},
            {-0.34F,0.00F,-0.44F,0.34F,0.48F,-0.12F,2,0},
            {-0.26F,0.00F,-0.72F,0.26F,0.36F,-0.44F,1,0},
            {-0.14F,0.00F,-0.94F,0.14F,0.22F,-0.72F,2,0},
            {-0.20F,0.58F,-0.04F,0.20F,0.68F,0.12F,1,1},
            {-0.16F,0.48F,-0.36F,0.16F,0.58F,-0.20F,2,1},
            {-0.10F,0.36F,-0.64F,0.10F,0.46F,-0.52F,1,1},
            {0.08F,0.28F,0.55F,0.18F,0.38F,0.58F,0,2},
            {-0.18F,0.28F,0.55F,-0.08F,0.38F,0.58F,0,2},
            {0.14F,0.02F,0.55F,0.24F,0.14F,0.74F,0,1},
            {-0.24F,0.02F,0.55F,-0.14F,0.14F,0.74F,0,1},
            {0.14F,0.46F,0.34F,0.19F,0.72F,0.39F,0,1},
            {-0.19F,0.46F,0.34F,-0.14F,0.72F,0.39F,0,1}},
        { // escarabajo
            {-0.55F,0.30F,-0.60F,0.55F,0.72F,0.25F,0,0},
            {-0.45F,0.72F,-0.50F,0.45F,0.86F,0.15F,0,0},
            {-0.34F,0.24F,0.25F,0.34F,0.60F,0.60F,0,0},
            {-0.05F,0.72F,-0.55F,0.05F,0.90F,0.15F,0,1},
            {-0.07F,0.50F,0.60F,0.07F,0.66F,0.82F,0,1},
            {-0.06F,0.66F,0.72F,0.06F,1.02F,0.84F,0,1},
            {-0.16F,0.94F,0.72F,0.16F,1.02F,0.84F,0,1},
            {-0.20F,0.62F,-0.80F,0.20F,0.74F,-0.60F,0,1},
            {0.14F,0.42F,0.60F,0.26F,0.52F,0.63F,0,2},
            {-0.26F,0.42F,0.60F,-0.14F,0.52F,0.63F,0,2},
            {0.22F,0.24F,0.58F,0.32F,0.34F,0.85F,0,1},
            {-0.32F,0.24F,0.58F,-0.22F,0.34F,0.85F,0,1},
            {0.25F,0.86F,-0.30F,0.37F,0.92F,-0.18F,0,2},
            {-0.37F,0.86F,-0.30F,-0.25F,0.92F,-0.18F,0,2},
            {0.50F,0.00F,0.12F,0.82F,0.34F,0.26F,1,0},
            {-0.82F,0.00F,0.12F,-0.50F,0.34F,0.26F,2,0},
            {0.50F,0.00F,-0.20F,0.85F,0.34F,-0.06F,2,0},
            {-0.85F,0.00F,-0.20F,-0.50F,0.34F,-0.06F,1,0},
            {0.50F,0.00F,-0.52F,0.82F,0.34F,-0.38F,1,0},
            {-0.82F,0.00F,-0.52F,-0.50F,0.34F,-0.38F,2,0}},
        { // minero
            {-0.26F,0.72F,-0.15F,0.26F,1.38F,0.15F,0,0},
            {-0.28F,0.72F,-0.17F,0.28F,0.84F,0.17F,0,1},
            {-0.23F,1.38F,-0.23F,0.23F,1.80F,0.23F,0,0},
            {-0.29F,1.76F,-0.29F,0.29F,1.94F,0.29F,0,1},
            {-0.36F,1.76F,-0.36F,0.36F,1.81F,0.36F,0,1},
            {-0.08F,1.82F,0.29F,0.08F,1.93F,0.34F,0,2},
            {-0.20F,0.82F,-0.34F,0.20F,1.30F,-0.15F,0,1},
            {-0.17F,1.42F,0.23F,0.17F,1.52F,0.27F,0,1},
            {0.05F,1.58F,0.23F,0.16F,1.66F,0.25F,0,2},
            {-0.16F,1.58F,0.23F,-0.05F,1.66F,0.25F,0,2},
            {0.04F,0.18F,-0.11F,0.22F,0.72F,0.11F,1,0},
            {-0.22F,0.18F,-0.11F,-0.04F,0.72F,0.11F,2,0},
            {0.03F,0.00F,-0.13F,0.23F,0.18F,0.19F,1,1},
            {-0.23F,0.00F,-0.13F,-0.03F,0.18F,0.19F,2,1},
            {-0.46F,0.72F,-0.11F,-0.27F,1.36F,0.11F,2,0},
            {0.27F,0.72F,-0.11F,0.46F,1.36F,0.11F,1,0},
            {0.32F,0.68F,0.10F,0.42F,0.78F,0.95F,1,1},
            {0.12F,0.66F,0.85F,0.62F,0.80F,0.98F,1,1},
            {0.10F,0.56F,0.87F,0.18F,0.70F,0.96F,1,1},
            {0.56F,0.56F,0.87F,0.64F,0.70F,0.96F,1,1}},
        { // lampara
            {-0.24F,0.32F,-0.24F,0.24F,0.80F,0.24F,0,2},
            {-0.38F,0.82F,-0.38F,0.38F,0.96F,0.38F,0,0},
            {-0.28F,0.96F,-0.28F,0.28F,1.08F,0.28F,0,0},
            {-0.38F,0.14F,-0.38F,0.38F,0.30F,0.38F,0,0},
            {-0.12F,0.00F,-0.12F,0.12F,0.14F,0.12F,0,1},
            {-0.05F,1.08F,-0.05F,0.05F,1.34F,0.05F,0,1},
            {-0.14F,1.30F,-0.05F,0.14F,1.38F,0.05F,0,1},
            {0.26F,0.30F,0.26F,0.34F,0.82F,0.34F,0,0},
            {-0.34F,0.30F,0.26F,-0.26F,0.82F,0.34F,0,0},
            {0.26F,0.30F,-0.34F,0.34F,0.82F,-0.26F,0,0},
            {-0.34F,0.30F,-0.34F,-0.26F,0.82F,-0.26F,0,0},
            {0.50F,0.46F,-0.07F,0.64F,0.82F,0.07F,1,0},
            {-0.64F,0.46F,-0.07F,-0.50F,0.82F,0.07F,2,0},
            {0.54F,0.24F,-0.05F,0.60F,0.46F,0.05F,1,1},
            {-0.60F,0.24F,-0.05F,-0.54F,0.46F,0.05F,2,1}},
        { // golem
            {-0.70F,1.05F,-0.42F,0.70F,2.00F,0.42F,0,0},
            {-0.45F,0.82F,-0.30F,0.45F,1.05F,0.30F,0,0},
            {-0.32F,2.00F,-0.08F,0.32F,2.48F,0.46F,0,0},
            {-0.36F,2.34F,0.40F,0.36F,2.46F,0.54F,0,0},
            {-0.16F,1.30F,0.42F,0.16F,1.66F,0.47F,0,2},
            {-0.72F,2.00F,-0.45F,-0.30F,2.14F,0.30F,0,1},
            {0.35F,2.00F,-0.40F,0.70F,2.10F,0.20F,0,1},
            {-0.50F,2.10F,-0.35F,-0.30F,2.55F,-0.15F,0,0},
            {0.30F,1.60F,-0.62F,0.55F,2.30F,-0.42F,0,0},
            {0.08F,2.18F,0.46F,0.20F,2.28F,0.49F,0,2},
            {-0.20F,2.18F,0.46F,-0.08F,2.28F,0.49F,0,2},
            {0.12F,0.00F,-0.26F,0.56F,0.85F,0.26F,1,0},
            {-0.56F,0.00F,-0.26F,-0.12F,0.85F,0.26F,2,0},
            {0.10F,0.00F,-0.30F,0.60F,0.22F,0.38F,1,0},
            {-0.60F,0.00F,-0.30F,-0.10F,0.22F,0.38F,2,0},
            {-1.12F,1.50F,-0.32F,-0.70F,2.12F,0.32F,2,0},
            {-1.08F,0.95F,-0.22F,-0.76F,1.50F,0.22F,2,0},
            {-1.22F,0.30F,-0.34F,-0.66F,0.95F,0.34F,2,0},
            {0.70F,1.50F,-0.32F,1.12F,2.12F,0.32F,1,0},
            {0.76F,0.95F,-0.22F,1.08F,1.50F,0.22F,1,0},
            {0.66F,0.30F,-0.34F,1.22F,0.95F,0.34F,1,0}}};

    public CriaturaRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0.5F; }

    @Override
    public void render(Criatura e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int luz) {
        if (e.isInvisible()) return;
        int t = e.tipo();
        float edad = e.tickCount + partial;
        float paso = Mth.sin(e.walkAnimation.position(partial) * 0.9F) * Math.min(1, e.walkAnimation.speed(partial)) * 35;
        int color = e.hurtTime > 0 ? 0xFF6060 : 0xFFFFFF;
        pose.pushPose();
        if (t == 4) pose.translate(0, 0.4 + Mth.sin(edad * 0.1F) * 0.25, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot)));
        for (int material = 0; material < 3; material++) {
            RenderType tipo = material == 0 ? RenderType.entityCutoutNoCull(getTextureLocation(e))
                    : material == 1 ? RenderType.entityCutoutNoCull(Cubo.textura(NOMBRES[t] + "_det"))
                    : RenderType.eyes(Cubo.textura("luz"));
            VertexConsumer v = buf.getBuffer(tipo);
            for (float[] c : MODELOS[t]) {
                if ((int) c[7] != material) continue;
                pose.pushPose();
                if (c[6] != 0) { // gira desde la parte superior de la pieza
                    float ang = (c[6] == 1 ? paso : -paso) + Mth.sin(edad * 0.12F + c[6] * 3) * 5;
                    float eje = t == 1 ? 0 : c[4];
                    if (t == 1) pose.translate(0, Math.abs(Mth.sin(edad * 0.2F + c[2] * 4)) * 0.08, 0); // la larva ondula
                    else {
                        pose.translate(0, eje, (c[2] + c[5]) / 2);
                        pose.mulPose(Axis.XP.rotationDegrees(ang));
                        pose.translate(0, -eje, -(c[2] + c[5]) / 2);
                    }
                }
                Cubo.pieza(pose, v, c, material == 2 ? 0xF000F0 : luz, material == 2 ? BRILLO[t] : color);
                pose.popPose();
            }
        }
        pose.popPose();
        super.render(e, yaw, partial, pose, buf, luz);
    }

    @Override public ResourceLocation getTextureLocation(Criatura e) { return Cubo.textura(NOMBRES[e.tipo()]); }
}
