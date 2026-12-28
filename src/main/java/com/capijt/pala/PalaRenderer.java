package com.capijt.pala;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;

/** Dibuja una pala de netherite gigante y la anima según la habilidad. */
public class PalaRenderer extends EntityRenderer<PalaBoss> {
    private final ItemRenderer items;

    public PalaRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        items = ctx.getItemRenderer();
        shadowRadius = 1.5F;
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
        if (h == PalaBoss.EXCAVAR) alto -= t < 20 ? t * 0.3F : t < 50 ? 8 : Math.max(0, 6 - (t - 50));
        if (h == PalaBoss.APARECER) alto -= Math.max(0, 6 - t * 0.15F);
        if (h == PalaBoss.CAMBIO) giro = t * 24;
        if (e.deathTime > 0) {
            inclinacion = Math.min(90, e.deathTime * 1.5F);
            alto -= e.deathTime * 0.02F;
        }
        boolean volando = fuera.lengthSquared() > 0.01F;

        pose.pushPose();
        pose.translate(fuera.x, alto + fuera.y, fuera.z);
        pose.mulPose(Axis.YP.rotationDegrees((volando ? edad * 50 : -yaw) + giro));
        pose.mulPose(Axis.XP.rotationDegrees(inclinacion));
        pose.mulPose(Axis.ZP.rotationDegrees(-135)); // hoja hacia abajo
        pose.scale(4.5F, 4.5F, 4.5F);
        items.renderStatic(new ItemStack(Items.NETHERITE_SHOVEL), ItemDisplayContext.NONE,
                e.fase() == 3 ? 0xF000F0 : light, OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), e.getId());
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    public boolean shouldRender(PalaBoss e, Frustum f, double x, double y, double z) { return true; }

    @Override
    public ResourceLocation getTextureLocation(PalaBoss e) { return InventoryMenu.BLOCK_ATLAS; }
}
