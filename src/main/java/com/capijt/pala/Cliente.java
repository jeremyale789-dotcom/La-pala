package com.capijt.pala;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = PalaMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class Cliente {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(PalaMod.PALA.get(), PalaRenderer::new);
        for (var tipo : PalaMod.CRIATURAS) e.registerEntityRenderer(tipo.get(), CriaturaRenderer::new);
        e.registerEntityRenderer(PalaMod.EFECTO.get(), EfectoRenderer::new);
        e.registerEntityRenderer(PalaMod.SALA.get(), NoopRenderer::new);
        e.registerEntityRenderer(PalaMod.ROCA.get(), RocaRenderer::new);
    }

    static final KeyMapping MODO = new KeyMapping("key.pala.modo", GLFW.GLFW_KEY_Z, "key.categories.pala");

    @SubscribeEvent
    public static void teclas(RegisterKeyMappingsEvent e) { e.register(MODO); }
}
