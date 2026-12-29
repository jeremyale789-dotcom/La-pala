package com.capijt.pala;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = PalaMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class Cliente {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(PalaMod.PALA.get(), PalaRenderer::new);
        e.registerEntityRenderer(PalaMod.TOPO.get(), TopoRenderer::new);
        e.registerEntityRenderer(PalaMod.ROCA.get(), RocaRenderer::new);
    }
}
