package com.xapc.registry;

import com.xapc.utils.GrenadesAbstractClass;
import com.xapc.utils.MeleeWeaponsAbstractClass;
import com.xapc.utils.WeaponsAbstractClass;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public final class BlockBreakLock {

    private BlockBreakLock() {}

    public static void register() {
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
            boolean isWeapon = held.getItem() instanceof WeaponsAbstractClass
                    || held.getItem() instanceof MeleeWeaponsAbstractClass
                    || held.getItem() instanceof GrenadesAbstractClass;

            return !isWeapon; // false = отменить разрушение блока
        });
    }
}