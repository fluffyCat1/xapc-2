package com.xapc.client.render;

import com.xapc.match.PlayerClass;
import com.xapc.net.Package.SelectClassPacket;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.Button;
import com.xapc.entity.CharacterEntity;
import com.xapc.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class ClassSelectScreen extends Screen {

    private float rotation = 0f;
    private CharacterEntity previewEntity;
    private float tickAccumulator = 0f;

    public ClassSelectScreen() {
        super(Component.literal("Выбор класса"));
    }

    @Override
    protected void init() {
        super.init();
        addClassButtons();
        if (this.previewEntity == null && this.minecraft.level != null) {
            this.previewEntity = new CharacterEntity(ModEntities.CHARACTER, this.minecraft.level);
        }
    }

    private void addClassButtons() {
        int y = this.height / 2 - (PlayerClass.values().length * 24) / 2;
        for (PlayerClass playerClass : PlayerClass.values()) {
            this.addRenderableWidget(Button.builder(Component.literal(playerClass.title), button -> {
                ClientPlayNetworking.send(new SelectClassPacket(playerClass.id));
                this.onClose();
            }).bounds(20, y, 110, 20).build());
            y += 24;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        if (this.previewEntity != null) {
            this.previewEntity.tickCount++;
        }

        rotation += partialTick * -0.5f;
        tickAccumulator += partialTick;
        while (tickAccumulator >= 1.0f) {
            if (this.previewEntity != null) {
                this.previewEntity.tickCount++;
            }
            tickAccumulator -= 5.0f;
        }

        int centerX = this.width / 2;
        int centerY = this.height / 2;
        int size = 90;

        extractCharacterPreview(graphics, centerX, centerY, size, rotation);
    }

    private void extractCharacterPreview(GuiGraphicsExtractor graphics, int centerX, int centerY, int size, float rotationDeg) {
        if (this.previewEntity == null) return;

        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        EntityRenderer<? super CharacterEntity, ?> renderer = dispatcher.getRenderer(this.previewEntity);
        EntityRenderState renderState = renderer.createRenderState(this.previewEntity, 1.0F);
        renderState.shadowPieces.clear();
        renderState.outlineColor = 0;

        Quaternionf rotationQuat = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf yRotation = new Quaternionf().rotateY(rotationDeg * ((float) Math.PI / 180F));
        rotationQuat.mul(yRotation);

        Vector3f translation = new Vector3f(0.0F, renderState.boundingBoxHeight / 2.0F, 0.0F);

        int halfW = size / 2;
        int x0 = centerX - halfW;
        int x1 = centerX + halfW;
        int y0 = centerY - (int)(size * 2.7f); // больше места сверху
        int y1 = centerY + (int)(size * 2.5f);

        graphics.entity(renderState, (float) size, translation, rotationQuat, yRotation, x0, y0, x1, y1);
    }
}