package com.capijt.pala;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SilverfishRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Silverfish;

public class TopoRenderer extends SilverfishRenderer {
    private static final ResourceLocation TEX = Cubo.textura("topo");
    public TopoRenderer(EntityRendererProvider.Context c) { super(c); }
    @Override public ResourceLocation getTextureLocation(Silverfish e) { return TEX; }
}
