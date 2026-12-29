package com.capijt.pala;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = PalaMod.ID, value = Dist.CLIENT)
public class Teclas {
    @SubscribeEvent
    public static void tecla(InputEvent.Key e) {
        while (Cliente.MODO.consumeClick()) {
            var p = Minecraft.getInstance().player;
            if (p != null) p.connection.sendCommand("pala modo");
        }
    }
}
