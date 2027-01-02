package com.xapc.mixin.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.InputStream;

@Mixin(LoadingOverlay.class)
public class LoadingOverlayMixin {

    @Shadow
    private float currentProgress;

    @Unique
    private static final Identifier XAPC_LOGO = Identifier.fromNamespaceAndPath("xapc", "loading_logo");

    @Unique
    private static boolean xapc$logoTried = false;
    @Unique
    private static boolean xapc$logoReady = false;

    // ресурсы мода на этом этапе ещё не загружены, поэтому читаем картинку прямо из jar
    @Unique
    private static void xapc$loadLogo() {
        if (xapc$logoTried) return;
        xapc$logoTried = true;
        try (InputStream in = LoadingOverlayMixin.class.getResourceAsStream(
                "/assets/minecraft/textures/gui/title/mojangstudios.png")) {
            if (in == null) return;
            NativeImage image = NativeImage.read(in);
            Minecraft.getInstance().getTextureManager()
                    .register(XAPC_LOGO, new DynamicTexture(() -> "xapc_loading_logo", image));
            xapc$logoReady = true;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // рисуем поверх ванильного экрана: сама логика загрузки не отменяется
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void xapc$drawOver(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        xapc$loadLogo();
        if (!xapc$logoReady) return;

        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        graphics.fill(0, 0, width, height, ARGB.color(255, 16, 16, 16));

        // картинка 1024x324, на маленьком окне уменьшаем
        int logoWidth = Math.min(360, width - 20);
        int logoHeight = logoWidth * 324 / 1024;
        int x = (width - logoWidth) / 2;
        int y = height / 2 - logoHeight / 2 - 20;
        graphics.blit(RenderPipelines.GUI_TEXTURED, XAPC_LOGO, x, y, 0.0F, 0.0F,
                logoWidth, logoHeight, logoWidth, logoHeight, ARGB.color(255, 255, 255, 255));

        // полоска загрузки
        int barWidth = 120;
        int barHeight = 10;
        int barX = (width - barWidth) / 2;
        int barY = (int) (height * 0.8325) - barHeight / 2;
        graphics.fill(barX - 1, barY - 1, barX + barWidth + 1, barY + barHeight + 1, ARGB.color(255, 255, 255, 255));
        graphics.fill(barX, barY, barX + barWidth, barY + barHeight, ARGB.color(255, 16, 16, 16));
        int filled = (int) ((barWidth - 2) * Math.max(0.0F, Math.min(1.0F, currentProgress)));
        graphics.fill(barX + 1, barY + 1, barX + 1 + filled, barY + barHeight - 1, ARGB.color(255, 255, 255, 255));
    }
}
