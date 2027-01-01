package com.xapc.utils;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.UUID;

/**
 * Общая утилита для проставления UUID владельца предмета в CUSTOM_DATA стека.
 * Используется рендерерами (MeleeWeaponRenderer, GenericWeaponRenderer, GenericGrenadeRenderer)
 * чтобы определить getInstanceId() для СТОРОННИХ (не локальных) игроков — без этого тега
 * рендерер не может понять, кому принадлежит стек, и откатывается на UUID локального игрока,
 * что приводит к рассинхрону моделей/анимаций при смене оружия у других игроков.
 */
public final class ItemOwnerUtil {

    private ItemOwnerUtil() {}

    public static void tagOwner(ItemStack stack, UUID uuid) {
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putLong("xapc_owner_msb", uuid.getMostSignificantBits());
        tag.putLong("xapc_owner_lsb", uuid.getLeastSignificantBits());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }
}