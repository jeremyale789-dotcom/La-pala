package com.capijt.pala;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Dibuja cajas texturizadas. */
final class Cubo {
    static ResourceLocation textura(String n) {
        return ResourceLocation.fromNamespaceAndPath(PalaMod.ID, "textures/entity/" + n + ".png");
    }

    static void caja(PoseStack pose, VertexConsumer v, float x0, float y0, float z0,
                     float x1, float y1, float z1, int luz, int color) {
        PoseStack.Pose p = pose.last();
        cara(p, v, luz, color, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        cara(p, v, luz, color, 0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        cara(p, v, luz, color, 1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        cara(p, v, luz, color, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        cara(p, v, luz, color, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        cara(p, v, luz, color, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
    }

    private static void cara(PoseStack.Pose p, VertexConsumer v, int luz, int color,
                             float nx, float ny, float nz, float... q) {
        float[] uv = {0, 1, 1, 1, 1, 0, 0, 0};
        for (int i = 0; i < 4; i++)
            v.addVertex(p.pose(), q[i * 3], q[i * 3 + 1], q[i * 3 + 2])
                    .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, 255)
                    .setUv(uv[i * 2], uv[i * 2 + 1]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(luz).setNormal(p, nx, ny, nz);
    }
}
