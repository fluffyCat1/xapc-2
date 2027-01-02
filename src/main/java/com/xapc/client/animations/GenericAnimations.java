package com.xapc.client.animations;

import com.xapc.client.ClientAnimationSetup;
import com.xapc.utils.AnimatedHoldable;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranimcore.animation.RawAnimation;
import net.minecraft.world.item.Item;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class GenericAnimations {

    private static final int EQUIP_WAIT_TICKS = 10;
    private static final Map<UUID, Item> LAST_ITEM = new HashMap<>();
    private static final Map<UUID, Integer> WAIT_TICKS = new HashMap<>();

    public static void clientPlayerTick(Player player) {
        if (!(player instanceof AbstractClientPlayer clientPlayer)) return;

        PlayerAnimationController controller = (PlayerAnimationController) PlayerAnimationAccess
                .getPlayerAnimationLayer(clientPlayer, ClientAnimationSetup.BASE_LAYER_ID);
        if (controller == null) return;

        ItemStack stack = clientPlayer.getItemBySlot(EquipmentSlot.MAINHAND);

        // после смены предмета ждём equip с сервера и не запускаем idle раньше него
        Item item = clientPlayer.getMainHandItem().getItem();
        if (LAST_ITEM.put(clientPlayer.getUUID(), item) != item) {
            WAIT_TICKS.put(clientPlayer.getUUID(), EQUIP_WAIT_TICKS);
        }
        if (!(stack.getItem() instanceof AnimatedHoldable holdable)) {
            if (!ClientAnimationSetup.isRolling(controller)) controller.stop();
            return;
        }

        RawAnimation idle = ClientAnimationSetup.getIdle3rdAnimation(clientPlayer);
        RawAnimation current = controller.getTriggeredAnimation();

        int wait = WAIT_TICKS.getOrDefault(clientPlayer.getUUID(), 0);
        if (wait > 0) {
            WAIT_TICKS.put(clientPlayer.getUUID(), wait - 1);
            return;
        }

        // запускаем idle, если ничего не играет или остался idle от прошлого оружия
        if (!controller.isActive()
                || (ClientAnimationSetup.isIdle(current) && !current.equals(idle))) {
            ClientAnimationSetup.playWithFade(controller, idle);
        }
    }
}