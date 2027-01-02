package com.xapc.client;

import com.xapc.client.keybinds.XapcKeybinds;
import com.xapc.client.net.ClientNetworkingInit;
import com.xapc.client.net.ReloadSoundPacketHandler;
import com.xapc.client.net.TracerBeamPacketHandler;
import com.xapc.client.render.CharacterRenderer;
import com.xapc.client.render.GenericGrenadeEntityRenderer;
import com.xapc.client.render.TracerRenderer;
import com.xapc.client.sound.AirSoundHandler;
import com.xapc.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class XapcClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.GENERIC_GRENADE, GenericGrenadeEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.CHARACTER, CharacterRenderer::new);
        ClientAnimationSetup.register();
        ClientTickHandler.register();
        ClientNetworkingInit.register();
        TracerBeamPacketHandler.register();
        TracerRenderer.register();
        ReloadSoundPacketHandler.register();
        SpeedBlurHandler.register();
        AirSoundHandler.register();
        XapcKeybinds.register();
        ClientRoll.register();
        JumpMomentum.register();
        com.xapc.client.animations.LegAnimations.register();
    }
}