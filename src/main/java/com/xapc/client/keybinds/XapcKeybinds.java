package com.xapc.client.keybinds;

import com.xapc.client.render.ClassSelectScreen;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class XapcKeybinds {

    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("xapc", "main"));

    public static final KeyMapping OPEN_CLASS_MENU = KeyMappingHelper.registerKeyMapping(
            new KeyMapping(
                    "key.xapc.open_class_menu",
                    InputConstants.Type.KEYSYM,
                    GLFW.GLFW_KEY_V,
                    CATEGORY
            )
    );

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_CLASS_MENU.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new ClassSelectScreen());
                }
            }
        });
    }
}