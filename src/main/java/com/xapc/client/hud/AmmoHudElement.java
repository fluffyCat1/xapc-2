package com.xapc.client.hud;

import com.xapc.client.ClientAmmoStorage;
import com.xapc.client.ClientGrenadeStorage;
import com.xapc.utils.GrenadesAbstractClass;
import com.xapc.utils.WeaponsAbstractClass;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;

public class AmmoHudElement implements HudElement {

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null || mc.options.hideGui) return;

        // в виде от третьего лица игра не рисует прицел, рисуем свой
        int cx = graphics.guiWidth() / 2;
        int cy = graphics.guiHeight() / 2;
        graphics.fill(cx - 4, cy, cx + 5, cy + 1, 0xFFFFFFFF);
        graphics.fill(cx, cy - 4, cx + 1, cy, 0xFFFFFFFF);
        graphics.fill(cx, cy + 1, cx + 1, cy + 5, 0xFFFFFFFF);

        ItemStack mainHand = mc.player.getMainHandItem();
        String ammoText = null;
        if (mainHand.getItem() instanceof WeaponsAbstractClass weapon) {
            int ammo = ClientAmmoStorage.get(mc.player.getUUID(), weapon.getMaxAmmo());
            ammoText = ammo + " / " + weapon.getMaxAmmo();
        }

        GrenadesAbstractClass grenadeItem = findGrenadeItem(mc);
        String grenadeText = null;
        if (grenadeItem != null) {
            int grenades = ClientGrenadeStorage.get(mc.player.getUUID());
            grenadeText = grenades + " / " + grenadeItem.getMaxGrenades();
        }

        if (ammoText == null && grenadeText == null) return;

        int x = graphics.guiWidth() - 10;
        int y = graphics.guiHeight() - 50;

        if (ammoText != null) {
            drawLine(graphics, mc, ammoText, x, y);
            y -= 22;
        }

        if (grenadeText != null) {
            drawGrenadeLine(graphics, mc, grenadeItem.getDefaultInstance(), grenadeText, x, y);
        }
    }

    private void drawLine(GuiGraphicsExtractor graphics, Minecraft mc, String text, int rightX, int y) {
        int textWidth = mc.font.width(text);
        int x = rightX - textWidth;

        graphics.fill(x - 5, y - 5, x + textWidth + 5, y + 15, 0x80000000);
        graphics.nextStratum();
        graphics.text(mc.font, text, x, y, 0xFFFFFFFF, false);
    }

    private void drawGrenadeLine(GuiGraphicsExtractor graphics, Minecraft mc, ItemStack grenadeStack, String text, int rightX, int y) {
        float iconScale = 1.5F;
        int iconSize = Math.round(16 * iconScale);
        int iconGap = -4;
        int padding = 6;

        int boxRight = rightX - iconSize - iconGap;
        int textWidth = mc.font.width(text);
        int textX = boxRight - textWidth;

        int iconX = boxRight + iconGap;
        int iconY = y - 3;

        // рамка охватывает и текст, и иконку с одинаковым паддингом
        int frameLeft = textX - padding;
        int frameRight = iconX + iconSize + padding - iconGap; // компенсируем перекрытие иконки с рамкой
        int frameTop = y - padding;
        int frameBottom = y + 9 + padding; // 9 — примерная высота строки шрифта

        graphics.fill(frameLeft, frameTop, frameRight, frameBottom, 0x80000000);
        graphics.nextStratum();
        graphics.text(mc.font, text, textX, y, 0xFFFFFFFF, false);

        graphics.pose().pushMatrix();
        graphics.pose().translate(iconX, iconY);
        graphics.pose().scale(iconScale, iconScale);
        graphics.item(grenadeStack, 0, 0);
        graphics.pose().popMatrix();
    }

    private GrenadesAbstractClass findGrenadeItem(Minecraft mc) {
        for (ItemStack stack : mc.player.getInventory().getNonEquipmentItems()) {
            if (stack.getItem() instanceof GrenadesAbstractClass grenade) {
                return grenade;
            }
        }
        return null;
    }
}